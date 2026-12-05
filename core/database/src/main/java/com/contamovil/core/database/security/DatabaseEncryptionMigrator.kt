
package com.contamovil.core.database.security

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteException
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
        private const val DATABASE_VERSION = 9
        private const val SQLITE_HEADER = "SQLite format 3\u0000"
        private const val ENCRYPTED_DATABASE_ALIAS = "encrypted"
        private const val KEY_SIZE_BYTES = 32
        private const val SQLCIPHER_LIBRARY = "sqlcipher"
    }

    /**
     * Convierte [source] en una base cifrada ubicada en [destination].
     *
     * [databaseKey] debe ser la clave aleatoria de 256 bits
     * recuperada mediante DatabaseKeyManager.
     *
     * [expectedVersion] corresponde a la versión del esquema Room.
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

        validatePlaintextDatabase(
            source,
            expectedVersion
        )

        var destinationCreatedByThisCall = false
        var database: SQLCipherDatabase? = null
        var attached = false

        try {
            /*
             * Se crea físicamente el archivo antes de ATTACH.
             * Esto evita que SQLCipher intente abrir un destino
             * inexistente durante la exportación.
             *
             * createNewFile() también protege frente a una
             * creación concurrente del mismo destino.
             */
            destinationCreatedByThisCall = destination.createNewFile()

            if (!destinationCreatedByThisCall) {
                throw IOException(
                    "No se pudo crear el archivo de destino."
                )
            }

            /*
             * SQLCipher debe cargarse antes de utilizar
             * cualquiera de sus clases.
             */
            System.loadLibrary(SQLCIPHER_LIBRARY)

            /*
             * La base de origen es SQLite convencional.
             * Se abre sin clave para conservar su contenido.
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
             * Adjuntar el archivo de destino utilizando la
             * clave SQLCipher en formato hexadecimal.
             */
            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedDestination'
                AS $ENCRYPTED_DATABASE_ALIAS
                KEY "x'$keyHex'"
                """.trimIndent()
            )

            attached = true

            /*
             * Exportar esquema, tablas, índices, disparadores
             * y datos a la base cifrada.
             */
            database.rawExecSQL(
                "SELECT sqlcipher_export('$ENCRYPTED_DATABASE_ALIAS')"
            )

            database.rawExecSQL(
                "DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS"
            )

            attached = false

            /*
             * Cerrar la conexión de exportación antes de abrir
             * el archivo cifrado de forma independiente.
             */
            database.close()
            database = null

            /*
             * Asignar la versión Room desde una conexión nueva.
             * No se utiliza PRAGMA encrypted.user_version.
             */
            val encryptedDatabase = SQLCipherDatabase.openDatabase(
                destination.absolutePath,
                "x'$keyHex'".toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            encryptedDatabase.use {
                it.setVersion(expectedVersion)
            }

            /*
             * La conversión solo se considera válida después
             * de superar todas las comprobaciones posteriores.
             */
            validateEncryptedDatabase(
                destination,
                databaseKey,
                expectedVersion
            )

        } catch (exception: Exception) {
            /*
             * El archivo original nunca se elimina ni modifica.
             * Solo se limpia el destino creado por esta llamada.
             */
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
     * Comprueba que el origen es SQLite convencional,
     * íntegro y con la versión de esquema esperada.
     */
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
                database.rawQuery(
                    "PRAGMA integrity_check",
                    null
                ),
                "La base SQLite original está dañada."
            )

            assertNoForeignKeyErrors(
                database.rawQuery(
                    "PRAGMA foreign_key_check",
                    null
                )
            )

            val version = readUserVersion(
                database.rawQuery(
                    "PRAGMA user_version",
                    null
                )
            )

            if (version != expectedVersion) {
                throw IOException(
                    "Versión Room inesperada: $version. " +
                        "Se esperaba $expectedVersion."
                )
            }
        }
    }

    /**
     * Comprueba la integridad de la base cifrada,
     * sus claves foráneas y la versión del esquema.
     */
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
                "x'$keyHex'".toByteArray(Charsets.UTF_8),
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
            /*
             * cipher_integrity_check puede devolver cero filas
             * cuando no encuentra errores. Ese resultado también
             * se considera correcto.
             */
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
