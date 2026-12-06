package com.contamovil.core.database.security

import android.content.Context
import java.io.File
import java.io.IOException

/**
 * Exporta una base SQLCipher independiente a un respaldo portátil CMBK v2.
 *
 * El contenido SQLite sin cifrar solo se materializa temporalmente en el
 * directorio privado de caché. El archivo CMBK resultante se cifra con la
 * contraseña portátil y no depende de la clave local del dispositivo.
 *
 * Esta clase no abre ni sustituye Room, no administra claves y no modifica
 * el flujo de respaldo actual de RespaldoManager.
 */
class PortableBackupExporter(
    context: Context,
    private val backupCipher: BackupFileCipher = BackupFileCipher(),
    private val encryptionMigrator: DatabaseEncryptionMigrator = DatabaseEncryptionMigrator()
) {

    private val temporaryDirectory = context.cacheDir

    /**
     * Convierte [source] a un respaldo CMBK v2 en [destination].
     *
     * La base SQLCipher se valida antes de exportar. El SQLite intermedio se
     * valida por integridad y claves foráneas antes de cifrarlo con CMBK.
     * La clave local pertenece al llamador y no se modifica; [password] se
     * limpia siempre, incluso si falla una validación inicial.
     */
    @Throws(IOException::class)
    fun exportBackup(
        source: File,
        destination: File,
        password: CharArray,
        databaseKey: ByteArray,
        expectedVersion: Int
    ): BackupMetadata {
        var plaintext: File? = null
        var failure: Throwable? = null

        try {
            require(databaseKey.size == DATABASE_KEY_SIZE) {
                "La clave local SQLCipher debe tener 256 bits."
            }
            require(expectedVersion > 0) {
                "La versión del esquema no es válida."
            }

            if (!source.isFile || !source.canRead() || source.length() == 0L) {
                throw IOException("La base SQLCipher de origen no existe o no se puede leer.")
            }
            if (source.canonicalFile == destination.canonicalFile) {
                throw IOException("La base de origen y el respaldo no pueden ser el mismo archivo.")
            }
            if (destination.exists()) {
                throw IOException("El archivo de respaldo ya existe y no será sobrescrito.")
            }
            val destinationDirectory = destination.parentFile
                ?: throw IOException("No se encontró la carpeta de destino.")
            if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
                throw IOException("No se pudo preparar la carpeta de destino.")
            }
            if (!destinationDirectory.isDirectory) {
                throw IOException("La carpeta de destino no es válida.")
            }

            val temporary = File.createTempFile(
                "contamovil-exportacion-portatil-",
                ".db",
                temporaryDirectory
            )
            plaintext = temporary

            if (!temporary.delete()) {
                throw IOException("No se pudo preparar el archivo temporal privado.")
            }

            // SQLCipher valida la clave, integridad y versión antes de exportar.
            // La exportación restaura user_version y valida SQLite/FK.
            encryptionMigrator.exportPlaintext(
                source = source,
                destination = temporary,
                databaseKey = databaseKey,
                expectedVersion = expectedVersion
            )

            val plaintextLength = temporary.length()
            if (plaintextLength <= 0L) {
                throw IOException("La exportación SQLite temporal quedó vacía.")
            }

            // CMBK v2 autentica su cabecera y cada bloque mediante AES-GCM.
            backupCipher.encrypt(
                source = temporary,
                destination = destination,
                password = password,
                schemaVersion = expectedVersion
            )

            if (!destination.isFile || destination.length() <= 0L) {
                throw IOException("No se pudo completar el respaldo portátil.")
            }

            return BackupMetadata(
                schemaVersion = expectedVersion,
                plaintextLength = plaintextLength
            )
        } catch (exception: Throwable) {
            failure = exception
            when (exception) {
                is IOException -> throw exception
                is IllegalArgumentException -> throw exception
                is Error -> throw exception
                else -> throw IOException("No se pudo exportar la base SQLCipher a CMBK.", exception)
            }
        } finally {
            password.fill('\u0000')
            plaintext?.let { temporary ->
                try {
                    deleteTemporaryDatabase(temporary)
                } catch (cleanupFailure: IOException) {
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

    private fun deleteTemporaryDatabase(file: File) {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(file.absolutePath + suffix)
            if (sidecar.exists() && !sidecar.delete() && sidecar.exists()) {
                throw IOException("No se pudo eliminar el archivo temporal ${sidecar.name}.")
            }
        }
        if (file.exists() && !file.delete() && file.exists()) {
            throw IOException("No se pudo eliminar el SQLite temporal descifrado.")
        }
    }

    private companion object {
        const val DATABASE_KEY_SIZE = 32
    }
}
