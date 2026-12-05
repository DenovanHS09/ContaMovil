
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
 *
 * La sustitución atómica y la recuperación ante interrupciones
 * se implementarán en una fase posterior.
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
     * La clave se representa como hexadecimal para utilizarla
     * consistentemente como contraseña SQLCipher.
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

        val keyHex = databaseKey.toHex()
        val databaseKeyPassphrase = keyHex.toByteArray(Charsets.UTF_8)

        var database: SQLCipherDatabase? = null
        var attached = false
        var currentStage = "inicialización de SQLCipher"
        var conversionFailure: IOException? = null

        try {
            System.loadLibrary(SQLCIPHER_LIBRARY)

            currentStage = "apertura de la base SQLite original"

            /*
             * El origen es SQLite convencional.
             * Se abre sin contraseña.
             */
            database = SQLCipherDatabase.openDatabase(
                source.absolutePath,
                ByteArray(0),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            val escapedDestination =
                destination.absolutePath.replace("'", "''")

            /*
             * IMPORTANTE:
             *
             * La clave se utiliza como contraseña hexadecimal
             * tanto en ATTACH como en openDatabase().
             *
             * No se utiliza KEY "x'...'" porque esa sintaxis
             * representa una clave hexadecimal directa y no
             * equivale a entregar esos caracteres como contraseña.
             */
            currentStage = "adjuntar el destino cifrado"

            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedDestination'
                AS $ENCRYPTED_DATABASE_ALIAS
                KEY '$keyHex'
                """.trimIndent()
            )

            attached = true

            /*
             * Exporta tablas, datos, índices y triggers.
             */
            currentStage = "exportación mediante sqlcipher_export"

            database.rawExecSQL(
                "SELECT sqlcipher_export('$ENCRYPTED_DATABASE_ALIAS')"
            )

            /*
             * sqlcipher_export no copia user_version.
             */
            currentStage = "asignación de la versión del esquema"

            database.rawExecSQL(
                "PRAGMA $ENCRYPTED_DATABASE_ALIAS.user_version = $expectedVersion"
            )

            currentStage = "desconexión del destino cifrado"

            database.rawExecSQL(
                "DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS"
            )

            attached = false

        } catch (exception: Exception) {
            conversionFailure = IOException(
                "Falló la conversión durante la fase: $currentStage.",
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

        if (conversionFailure != null) {
            deleteDatabaseFiles(destination)
            throw conversionFailure
        }

        try {
            validateEncryptedDatabase(
                destination,
                databaseKeyPassphrase,
                expectedVersion
            )
        } catch (exception: Exception) {
            deleteDatabaseFiles(destination)

            throw IOException(
                "La base cifrada no superó la validación: " +
                    (exception.message ?: exception.javaClass.simpleName),
                exception
            )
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
     * Comprueba la integridad criptográfica y lógica
     * de la base SQLCipher.
     */
    private fun validateEncryptedDatabase(
        file: File,
        databaseKeyPassphrase: ByteArray,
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

        val database = try {
            SQLCipherDatabase.openDatabase(
                file.absolutePath,
                databaseKeyPassphrase,
                null,
                SQLCipherDatabase.OPEN_READONLY,
                null
            )
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo abrir la base con la contraseña SQLCipher.",
                exception
            )
        }

        database.use {
            /*
             * cipher_integrity_check devuelve una fila por cada
             * error encontrado. Cero filas significa que no
             * se encontraron errores criptográficos.
             */
            assertNoCipherIntegrityErrors(
                database.rawQuery(
                    "PRAGMA cipher_integrity_check",
                    emptyArray<String>()
                )
            )

            /*
             * integrity_check sí debe devolver una fila "ok".
             */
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

    /**
     * PRAGMA cipher_integrity_check devuelve únicamente
     * las incidencias encontradas.
     *
     * Un cursor vacío significa que la comprobación pasó.
     */
    private fun assertNoCipherIntegrityErrors(cursor: Cursor) {
        cursor.use {
            if (it.moveToFirst()) {
                val errors = mutableListOf<String>()

                do {
                    errors.add(it.getString(0))
                } while (it.moveToNext())

                throw IOException(
                    "Falló la comprobación criptográfica SQLCipher: " +
                        errors.joinToString("; ")
                )
            }
        }
    }

    /**
     * Comprueba PRAGMA integrity_check.
     * El resultado correcto es una única fila "ok".
     */
    private fun assertIntegrity(
        cursor: Cursor,
        errorMessage: String
    ) {
        cursor.use {
            if (!it.moveToFirst()) {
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

    /**
     * Elimina el archivo de destino y sus posibles archivos auxiliares.
     */
    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    /**
     * Convierte una clave binaria en hexadecimal.
     */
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
