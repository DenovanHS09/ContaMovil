package com.contamovil.core.database.security

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import android.system.Os
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Importa un respaldo portátil CMBK en un archivo SQLCipher independiente.
 *
 * El SQLite descifrado solo existe temporalmente en cacheDir privado. La base
 * cifrada se construye en el directorio del destino y se publica mediante un
 * renombrado atómico. Un bloqueo de archivo coordina importaciones concurrentes
 * entre hilos y procesos de la aplicación, y evita sobrescribir el destino.
 *
 * Esta clase no sustituye la base activa, no conecta SQLCipher a Room y no
 * administra la persistencia de la clave.
 */
class PortableBackupImporter(
    context: Context,
    private val backupCipher: BackupFileCipher = BackupFileCipher(),
    private val encryptionMigrator: DatabaseEncryptionMigrator = DatabaseEncryptionMigrator()
) {

    private val temporaryDirectory = context.cacheDir

    /**
     * Descifra [source], valida sus metadatos y genera [destination] como base
     * SQLCipher con [databaseKey].
     *
     * Los temporales abandonados por una terminación abrupta se retiran cuando
     * tienen al menos 24 horas. Los archivos recientes no se tocan para evitar
     * interferir con otra importación todavía activa.
     *
     * [password] se limpia incluso si falla una validación inicial o la limpieza.
     */
    @Throws(IOException::class)
    fun importBackup(
        source: File,
        destination: File,
        password: CharArray,
        databaseKey: ByteArray,
        maxSupportedSchemaVersion: Int
    ): BackupMetadata {
        try {
            return processLock.withLock {
                withDestinationLock(destination) {
                    importBackupLocked(
                        source,
                        destination,
                        password,
                        databaseKey,
                        maxSupportedSchemaVersion
                    )
                }
            }
        } finally {
            password.fill('\\u0000')
        }
    }

    @Throws(IOException::class)
    private fun importBackupLocked(
        source: File,
        destination: File,
        password: CharArray,
        databaseKey: ByteArray,
        maxSupportedSchemaVersion: Int
    ): BackupMetadata {
        var plaintext: File? = null
        var encryptedStaging: File? = null
        var failure: Throwable? = null
        var destinationInstalled = false

        try {
            require(databaseKey.size == DATABASE_KEY_SIZE) {
                "La clave local SQLCipher debe tener 256 bits."
            }
            require(maxSupportedSchemaVersion > 0) {
                "La versión máxima del esquema admitida no es válida."
            }

            if (!source.isFile || !source.canRead()) {
                throw IOException("No se puede leer el respaldo CMBK seleccionado.")
            }
            if (source.canonicalFile == destination.canonicalFile) {
                throw IOException("El respaldo y la base de destino no pueden ser el mismo archivo.")
            }
            if (destination.exists()) {
                throw IOException("La base de destino ya existe y no será sobrescrita.")
            }

            val destinationDirectory = destination.parentFile
                ?: throw IOException("No se encontró el directorio de destino.")
            if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
                throw IOException("No se pudo preparar el directorio de destino.")
            }
            if (!destinationDirectory.isDirectory) {
                throw IOException("El directorio de destino no es válido.")
            }

            // Recupera restos de una ejecución anterior sin tocar temporales recientes.
            cleanupStaleArtifacts(temporaryDirectory)
            cleanupStaleArtifacts(destinationDirectory)

            val plaintextFile = File.createTempFile(
                PLAINTEXT_TEMP_PREFIX,
                ".db",
                temporaryDirectory
            )
            plaintext = plaintextFile
            if (!plaintextFile.delete()) {
                throw IOException("No se pudo preparar el archivo temporal privado.")
            }

            val metadata = backupCipher.decrypt(source, plaintextFile, password)

            if (metadata.schemaVersion !in 1..maxSupportedSchemaVersion) {
                throw IOException(
                    "El respaldo usa el esquema ${metadata.schemaVersion}, " +
                        "pero esta versión de ContaMovil admite hasta $maxSupportedSchemaVersion."
                )
            }
            if (plaintextFile.length() != metadata.plaintextLength) {
                throw IOException("La longitud del respaldo descifrado no coincide con sus metadatos.")
            }

            // El staging está junto al destino para garantizar que ambos nombres
            // pertenezcan al mismo sistema de archivos al publicarlo atómicamente.
            val stagingFile = File.createTempFile(
                ENCRYPTED_TEMP_PREFIX,
                ".db",
                destinationDirectory
            )
            encryptedStaging = stagingFile
            if (!stagingFile.delete()) {
                throw IOException("No se pudo preparar el archivo cifrado temporal.")
            }

            encryptionMigrator.convert(
                source = plaintextFile,
                destination = stagingFile,
                databaseKey = databaseKey,
                expectedVersion = metadata.schemaVersion
            )

            // El enlace atómico publica un único archivo. No se permite instalar
            // una base que todavía dependa de WAL/SHM o de un journal lateral.
            listOf("-wal", "-shm", "-journal").forEach { suffix ->
                if (File(stagingFile.absolutePath + suffix).exists()) {
                    throw IOException(
                        "La base cifrada temporal conserva archivos auxiliares y no puede instalarse."
                    )
                }
            }

            // No publicar el destino si el SQLite descifrado no pudo eliminarse.
            deleteTemporaryFiles(plaintextFile)
            plaintext = null

            // El bloqueo exclusivo ya protege la comprobación inicial del destino.
            // El staging comparte directorio/sistema de archivos con el destino:
            // rename(2) publica el archivo completo en una única operación atómica.
            if (destination.exists()) {
                throw IOException("La base de destino ya existe y no será sobrescrita.")
            }
            try {
                Os.rename(stagingFile.absolutePath, destination.absolutePath)
            } catch (exception: ErrnoException) {
                throw IOException(
                    "No se pudo instalar atómicamente la base importada.",
                    exception
                )
            }

            destinationInstalled = true
            return metadata
        } catch (exception: Throwable) {
            failure = exception
            throw exception
        } finally {
            password.fill('\u0000')

            plaintext?.let { temporary ->
                try {
                    deleteTemporaryFiles(temporary)
                } catch (cleanupFailure: IOException) {
                    val originalFailure = failure
                    if (originalFailure != null) {
                        originalFailure.addSuppressed(cleanupFailure)
                    } else {
                        throw cleanupFailure
                    }
                }
            }

            encryptedStaging?.let { temporary ->
                try {
                    deleteTemporaryFiles(temporary)
                } catch (cleanupFailure: IOException) {
                    // Si el enlace ya se publicó, el destino es una base completa.
                    // El staging restante está cifrado y se retirará al vencer 24 h.
                    if (!destinationInstalled) {
                        val originalFailure = failure
                        if (originalFailure != null) {
                            originalFailure.addSuppressed(cleanupFailure)
                        } else {
                            throw cleanupFailure
                        }
                    }
                }
            }
        }
    }

    private fun <T> withDestinationLock(destination: File, block: () -> T): T {
        val canonicalPath = destination.canonicalPath
        val lockName = MessageDigest.getInstance("SHA-256")
            .digest(canonicalPath.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
        val lockFile = File(temporaryDirectory, "contamovil-import-lock-$lockName.lck")
        val channel = FileOutputStream(lockFile, true).channel
        try {
            val lock = channel.lock()
            try {
                return block()
            } finally {
                lock.release()
            }
        } finally {
            channel.close()
        }
    }

    private fun cleanupStaleArtifacts(directory: File) {
        val cutoff = System.currentTimeMillis() - STALE_TEMP_AGE_MILLIS
        val abandoned = directory.listFiles().orEmpty().filter { file ->
            file.isFile &&
                file.name.endsWith(".db") &&
                (file.name.startsWith(PLAINTEXT_TEMP_PREFIX) ||
                    file.name.startsWith(ENCRYPTED_TEMP_PREFIX)) &&
                file.lastModified() in 1..cutoff
        }

        abandoned.forEach(::deleteTemporaryFiles)
    }

    private fun deleteTemporaryFiles(file: File) {
        var failure: IOException? = null

        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(file.absolutePath + suffix)
            if (sidecar.exists() && !sidecar.delete() && sidecar.exists()) {
                val exception = IOException(
                    "No se pudo eliminar el archivo temporal auxiliar ${sidecar.name}."
                )
                if (failure == null) failure = exception else failure?.addSuppressed(exception)
            }
        }

        if (file.exists() && !file.delete() && file.exists()) {
            val exception = IOException("No se pudo eliminar el archivo temporal ${file.name}.")
            if (failure == null) failure = exception else failure?.addSuppressed(exception)
        }

        failure?.let { throw it }
    }

    private companion object {
        val processLock = ReentrantLock()
        const val DATABASE_KEY_SIZE = 32
        const val PLAINTEXT_TEMP_PREFIX = "contamovil-importacion-portatil-"
        const val ENCRYPTED_TEMP_PREFIX = "contamovil-importacion-portatil-cifrado-"
        const val STALE_TEMP_AGE_MILLIS = 24L * 60L * 60L * 1000L
    }
}
