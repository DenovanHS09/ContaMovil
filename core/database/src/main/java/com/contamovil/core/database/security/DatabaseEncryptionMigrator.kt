
package com.contamovil.core.database.security

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteException
import com.contamovil.core.database.AppDatabase
import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase

/**
 * Convierte una base SQLite sin cifrar en una base SQLCipher.
 *
 * IMPORTANTE:
 * - No sustituye el archivo original.
 * - No elimina la base de origen.
 * - No modifica la versión del esquema Room.
 * - El destino debe ser un archivo nuevo.
 * - El llamador debe garantizar que Room ha cerrado la base original.
 */
class DatabaseEncryptionMigrator {

    companion object {
        private val DATABASE_VERSION = AppDatabase.VERSION
        private const val SQLITE_HEADER = "SQLite format 3\u0000"
        private const val ENCRYPTED_DATABASE_ALIAS = "encrypted"
        private const val KEY_SIZE_BYTES = 32
        private const val SQLCIPHER_LIBRARY = "sqlcipher"
    }

    /**
     * Convierte [source] en una base cifrada ubicada en [destination].
     */
    @Throws(IOException::class)
    fun convert(
        source: File,
        destination: File,
        databaseKey: ByteArray,
        expectedVersion: Int = DATABASE_VERSION
    ) {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave de base de datos debe tener 256 bits."
        }
        require(expectedVersion > 0) {
            "La versión de la base de datos no es válida."
        }

        if (!source.isFile || source.length() == 0L) {
            throw IOException(
                "La base de datos de origen no existe o está vacía."
            )
        }

        if (source.canonicalFile == destination.canonicalFile) {
            throw IOException(
                "El origen y el destino no pueden ser el mismo archivo."
            )
        }

        if (destination.exists()) {
            throw IOException(
                "El archivo de destino ya existe."
            )
        }

        val destinationDirectory = destination.parentFile
            ?: throw IOException(
                "No se encontró el directorio de destino."
            )

        if (!destinationDirectory.exists() &&
            !destinationDirectory.mkdirs()
        ) {
            throw IOException(
                "No se pudo crear el directorio de destino."
            )
        }

        validatePlaintextDatabase(source, expectedVersion)

        var destinationCreatedByThisCall = false
        var database: SQLCipherDatabase? = null
        var attached = false

        try {
            /*
             * Crear físicamente el destino antes de ATTACH.
             * Evita el error de apertura de archivos inexistentes.
             */
            destinationCreatedByThisCall = destination.createNewFile()

            if (!destinationCreatedByThisCall) {
                throw IOException(
                    "No se pudo crear el archivo de destino."
                )
            }

            System.loadLibrary(SQLCIPHER_LIBRARY)

            /*
             * Abrir la base original sin clave.
             */
            database = SQLCipherDatabase.openDatabase(
                source.absolutePath,
                ByteArray(0),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            val keyHex = databaseKey.toHex()
            val escapedDestination =
                destination.absolutePath.replace("'", "''")

            /*
             * Utilizar la misma contraseña hexadecimal como
             * passphrase tanto en ATTACH como en openDatabase.
             */
            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedDestination'
                AS $ENCRYPTED_DATABASE_ALIAS
                KEY '$keyHex'
                """.trimIndent()
            )

            attached = true

            database.rawExecSQL(
                "SELECT sqlcipher_export('$ENCRYPTED_DATABASE_ALIAS')"
            )

            database.rawExecSQL(
                "DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS"
            )

            attached = false

            database.close()
            database = null

            /*
             * Abrir nuevamente el destino y asignar user_version.
             * Se utiliza PRAGMA porque esta API no expone setVersion().
             */
            val encryptedDatabase = SQLCipherDatabase.openDatabase(
                destination.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            encryptedDatabase.use {
                it.rawExecSQL(
                    "PRAGMA user_version = $expectedVersion"
                )
            }

            validateEncryptedDatabase(
                destination,
                databaseKey,
                expectedVersion
            )

        } catch (exception: Exception) {
            if (destinationCreatedByThisCall) {
                deleteDatabaseFiles(destination)
            }

            throw IOException(
                "Falló la conversión de SQLite a SQLCipher: " +
                    "${exception.javaClass.simpleName}: " +
                    "${exception.message ?: "sin detalles adicionales"}.",
                exception
            )

        } finally {
            if (attached) {
                runCatching {
                    database?.rawExecSQL(
                        "DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS"
                    )
                }
            }

            runCatching {
                database?.close()
            }
        }
    }


    /**
     * Crea una copia SQLCipher independiente sin materializar nunca SQLite en claro.
     *
     * La copia se genera con sqlcipher_export desde la conexión cifrada original,
     * conserva el esquema y se valida antes de considerarse utilizable como rollback.
     * El destino debe ser un archivo nuevo y el llamador debe haber cerrado Room.
     */
    @Throws(IOException::class)
    fun copyEncrypted(
        source: File,
        destination: File,
        databaseKey: ByteArray,
        expectedVersion: Int = DATABASE_VERSION
    ) {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave de base de datos debe tener 256 bits."
        }
        require(expectedVersion > 0) {
            "La versión de la base de datos no es válida."
        }
        if (!source.isFile || source.length() == 0L) {
            throw IOException("La base SQLCipher de origen no existe o está vacía.")
        }
        if (source.canonicalFile == destination.canonicalFile) {
            throw IOException("El origen y el destino no pueden ser el mismo archivo.")
        }
        if (destination.exists()) {
            throw IOException("El archivo de destino ya existe.")
        }
        val destinationDirectory = destination.parentFile
            ?: throw IOException("No se encontró el directorio de destino.")
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw IOException("No se pudo crear el directorio de destino.")
        }

        System.loadLibrary(SQLCIPHER_LIBRARY)
        validateEncryptedDatabase(source, databaseKey, expectedVersion)

        var destinationCreatedByThisCall = false
        var database: SQLCipherDatabase? = null
        var attached = false
        try {
            destinationCreatedByThisCall = destination.createNewFile()
            if (!destinationCreatedByThisCall) {
                throw IOException("No se pudo crear el destino SQLCipher del rollback.")
            }

            val keyHex = databaseKey.toHex()
            database = SQLCipherDatabase.openDatabase(
                source.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            val escapedDestination = destination.absolutePath.replace("'", "''")
            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedDestination'
                AS $ENCRYPTED_DATABASE_ALIAS
                KEY '$keyHex'
                """.trimIndent()
            )
            attached = true
            database.rawExecSQL("SELECT sqlcipher_export('$ENCRYPTED_DATABASE_ALIAS')")
            database.rawExecSQL("DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS")
            attached = false
            database.close()
            database = null

            // sqlcipher_export no conserva user_version en el archivo destino.
            SQLCipherDatabase.openDatabase(
                destination.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            ).use {
                it.rawExecSQL("PRAGMA user_version = $expectedVersion")
            }

            validateEncryptedDatabase(destination, databaseKey, expectedVersion)
        } catch (exception: Exception) {
            if (destinationCreatedByThisCall) {
                deleteDatabaseFiles(destination)
            }
            throw IOException(
                "Falló la copia SQLCipher de rollback: " +
                    "${exception.javaClass.simpleName}: " +
                    "${exception.message ?: "sin detalles adicionales"}.",
                exception
            )
        } finally {
            if (attached) {
                runCatching {
                    database?.rawExecSQL("DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS")
                }
            }
            runCatching { database?.close() }
        }
    }

    /**
     * Exporta una base SQLCipher a SQLite sin cifrar para incorporarla
     * posteriormente a un respaldo portátil CMBK.
     *
     * El archivo de destino debe permanecer en almacenamiento privado temporal
     * y ser cifrado por BackupFileCipher antes de salir del dispositivo.
     * No sustituye ni elimina la base cifrada original.
     */
    @Throws(IOException::class)
    fun exportPlaintext(
        source: File,
        destination: File,
        databaseKey: ByteArray,
        expectedVersion: Int = DATABASE_VERSION
    ) {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave de base de datos debe tener 256 bits."
        }
        require(expectedVersion > 0) {
            "La versión de la base de datos no es válida."
        }
        if (!source.isFile || source.length() == 0L) {
            throw IOException("La base SQLCipher de origen no existe o está vacía.")
        }
        if (source.canonicalFile == destination.canonicalFile) {
            throw IOException("El origen y el destino no pueden ser el mismo archivo.")
        }
        if (destination.exists()) {
            throw IOException("El archivo de destino ya existe.")
        }
        val destinationDirectory = destination.parentFile
            ?: throw IOException("No se encontró el directorio de destino.")
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw IOException("No se pudo crear el directorio de destino.")
        }

        System.loadLibrary(SQLCIPHER_LIBRARY)
        validateEncryptedDatabase(source, databaseKey, expectedVersion)

        var destinationCreatedByThisCall = false
        var database: SQLCipherDatabase? = null
        var attached = false
        try {
            destinationCreatedByThisCall = destination.createNewFile()
            if (!destinationCreatedByThisCall) {
                throw IOException("No se pudo crear el archivo SQLite temporal.")
            }

            System.loadLibrary(SQLCIPHER_LIBRARY)
            val keyHex = databaseKey.toHex()
            database = SQLCipherDatabase.openDatabase(
                source.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            val escapedDestination = destination.absolutePath.replace("'", "''")
            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedDestination'
                AS plaintext
                KEY ''
                """.trimIndent()
            )
            attached = true
            database.rawExecSQL("SELECT sqlcipher_export('plaintext')")
            database.rawExecSQL("DETACH DATABASE plaintext")
            attached = false
            database.close()
            database = null

            // sqlcipher_export no asigna user_version al destino.
            FrameworkSQLiteDatabase.openDatabase(
                destination.absolutePath,
                null,
                FrameworkSQLiteDatabase.OPEN_READWRITE
            ).use { it.version = expectedVersion }

            validatePlaintextDatabase(destination, expectedVersion)
        } catch (exception: Exception) {
            if (destinationCreatedByThisCall) {
                deleteDatabaseFiles(destination)
            }
            throw IOException(
                "Falló la exportación de SQLCipher a SQLite: " +
                    "${exception.javaClass.simpleName}: " +
                    "${exception.message ?: "sin detalles adicionales"}.",
                exception
            )
        } finally {
            if (attached) {
                runCatching { database?.rawExecSQL("DETACH DATABASE plaintext") }
            }
            runCatching { database?.close() }
        }
    }

    /**
     * Valida una base SQLCipher ya cerrada sin modificarla.
     *
     * Se expone para que el orquestador pueda repetir la validación después
     * de instalar el staging como archivo activo.
     */
    @Throws(IOException::class)
    fun validateEncrypted(
        file: File,
        databaseKey: ByteArray,
        expectedVersion: Int = DATABASE_VERSION
    ) {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave de base de datos debe tener 256 bits."
        }
        require(expectedVersion > 0) {
            "La versión de la base de datos no es válida."
        }
        System.loadLibrary(SQLCIPHER_LIBRARY)
        validateEncryptedDatabase(file, databaseKey, expectedVersion)
    }

    private fun validatePlaintextDatabase(
        file: File,
        expectedVersion: Int
    ) {
        val header = ByteArray(SQLITE_HEADER.length)

        file.inputStream().use { input ->
            var offset = 0

            while (offset < header.size) {
                val count = input.read(
                    header,
                    offset,
                    header.size - offset
                )

                if (count < 0) {
                    throw IOException(
                        "No se pudo leer la cabecera SQLite."
                    )
                }

                offset += count
            }
        }

        if (!header.contentEquals(
                SQLITE_HEADER.toByteArray(Charsets.US_ASCII)
            )
        ) {
            throw IOException(
                "El archivo de origen no tiene una cabecera SQLite válida."
            )
        }

        val database = try {
            FrameworkSQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                FrameworkSQLiteDatabase.OPEN_READONLY
            )
        } catch (exception: SQLiteException) {
            throw IOException(
                "No se pudo abrir la base SQLite original.",
                exception
            )
        }

        database.use {
            assertIntegrity(
                database.rawQuery("PRAGMA integrity_check", null),
                "La base SQLite original está dañada."
            )

            assertNoForeignKeyErrors(
                database.rawQuery("PRAGMA foreign_key_check", null)
            )

            val version = readUserVersion(
                database.rawQuery("PRAGMA user_version", null)
            )

            if (version != expectedVersion) {
                throw IOException(
                    "Versión Room inesperada: $version. " +
                        "Se esperaba $expectedVersion."
                )
            }
        }
    }

    private fun validateEncryptedDatabase(
        file: File,
        databaseKey: ByteArray,
        expectedVersion: Int
    ) {
        if (!file.isFile || file.length() == 0L) {
            throw IOException(
                "La base cifrada no existe o está vacía."
            )
        }

        val header = ByteArray(SQLITE_HEADER.length)

        file.inputStream().use { input ->
            val read = input.read(header)

            if (read != header.size) {
                throw IOException(
                    "No se pudo verificar la cabecera cifrada."
                )
            }
        }

        if (header.contentEquals(
                SQLITE_HEADER.toByteArray(Charsets.US_ASCII)
            )
        ) {
            throw IOException(
                "El destino conserva una cabecera SQLite sin cifrar."
            )
        }

        val keyHex = databaseKey.toHex()

        val database = try {
            SQLCipherDatabase.openDatabase(
                file.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READONLY,
                null
            )
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo abrir la base con la clave SQLCipher.",
                exception
            )
        }

        database.use {
            assertIntegrity(
                database.rawQuery(
                    "PRAGMA cipher_integrity_check",
                    emptyArray<String>()
                ),
                "La comprobación criptográfica de SQLCipher falló.",
                allowEmpty = true
            )

            assertIntegrity(
                database.rawQuery(
                    "PRAGMA integrity_check",
                    emptyArray<String>()
                ),
                "La base SQLCipher está dañada."
            )

            assertNoForeignKeyErrors(
                database.rawQuery(
                    "PRAGMA foreign_key_check",
                    emptyArray<String>()
                )
            )

            val version = readUserVersion(
                database.rawQuery(
                    "PRAGMA user_version",
                    emptyArray<String>()
                )
            )

            if (version != expectedVersion) {
                throw IOException(
                    "La versión de la base cifrada es $version; " +
                        "se esperaba $expectedVersion."
                )
            }
        }
    }

    private fun assertIntegrity(
        cursor: Cursor,
        errorMessage: String,
        allowEmpty: Boolean = false
    ) {
        cursor.use {
            if (!it.moveToFirst()) {
                if (allowEmpty) {
                    return
                }

                throw IOException(errorMessage)
            }

            do {
                val result = it.getString(0)

                if (!result.equals("ok", ignoreCase = true)) {
                    throw IOException(
                        "$errorMessage Resultado: $result"
                    )
                }
            } while (it.moveToNext())
        }
    }

    private fun assertNoForeignKeyErrors(cursor: Cursor) {
        cursor.use {
            if (it.moveToFirst()) {
                throw IOException(
                    "Se detectaron errores de integridad referencial."
                )
            }
        }
    }

    private fun readUserVersion(cursor: Cursor): Int {
        cursor.use {
            if (!it.moveToFirst()) {
                throw IOException(
                    "No se pudo leer la versión de la base de datos."
                )
            }

            return it.getInt(0)
        }
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    private fun ByteArray.toHex(): String {
        val alphabet = "0123456789ABCDEF"

        return buildString(size * 2) {
            for (byte in this@toHex) {
                val value = byte.toInt() and 0xFF
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0F])
            }
        }
    }
}
