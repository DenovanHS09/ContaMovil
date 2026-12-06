package com.contamovil.core.database.security

import android.content.Context
import java.io.File
import java.io.IOException

/**
 * Importa un respaldo portátil CMBK en un archivo SQLCipher independiente.
 *
 * El archivo SQLite descifrado solo existe temporalmente en cacheDir privado.
 * La base de destino se crea cifrada con la clave local que entrega el llamador.
 *
 * Esta clase no sustituye la base activa, no conecta SQLCipher a Room y no
 * administra la persistencia de la clave. La instalación y rotación de la clave
 * deben coordinarse con el ciclo de recuperación antes de integrar Room.
 */
class PortableBackupImporter(
    context: Context,
    private val backupCipher: BackupFileCipher = BackupFileCipher(),
    private val encryptionMigrator: DatabaseEncryptionMigrator = DatabaseEncryptionMigrator()
) {

    private val temporaryDirectory = context.cacheDir

    /**
     * Descifra [source], valida los metadatos autenticados y genera [destination]
     * como base SQLCipher usando [databaseKey].
     *
     * [databaseKey] debe ser una clave local nueva de 256 bits, generada y
     * protegida por DatabaseKeyManager en el dispositivo de destino.
     *
     * La versión del esquema del respaldo puede ser anterior a la versión máxima
     * admitida; el llamador deberá aplicar las migraciones Room al instalarla.
     */
    @Throws(IOException::class)
    fun importBackup(
        source: File,
        destination: File,
        password: CharArray,
        databaseKey: ByteArray,
        maxSupportedSchemaVersion: Int
    ): BackupMetadata {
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

        val plaintext = File.createTempFile(
            "contamovil-importacion-portatil-",
            ".db",
            temporaryDirectory
        )

        try {
            if (!plaintext.delete()) {
                throw IOException("No se pudo preparar el archivo temporal privado.")
            }

            // Solo se acepta el contenido después de autenticar todos los bloques CMBK.
            val metadata = backupCipher.decrypt(source, plaintext, password)

            if (metadata.schemaVersion !in 1..maxSupportedSchemaVersion) {
                throw IOException(
                    "El respaldo usa el esquema ${metadata.schemaVersion}, " +
                        "pero esta versión de ContaMovil admite hasta ${maxSupportedSchemaVersion}."
                )
            }

            if (plaintext.length() != metadata.plaintextLength) {
                throw IOException("La longitud del respaldo descifrado no coincide con sus metadatos.")
            }

            // convert valida SQLite, integridad, claves foráneas y user_version antes de cifrar.
            encryptionMigrator.convert(
                source = plaintext,
                destination = destination,
                databaseKey = databaseKey,
                expectedVersion = metadata.schemaVersion
            )

            return metadata
        } finally {
            password.fill('\\u0000')
            plaintext.delete()
            deleteAuxiliaryFiles(plaintext)
        }
    }

    private fun deleteAuxiliaryFiles(file: File) {
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    private companion object {
        const val DATABASE_KEY_SIZE = 32
    }
}
