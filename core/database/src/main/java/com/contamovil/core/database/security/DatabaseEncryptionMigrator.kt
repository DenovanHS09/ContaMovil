
package com.contamovil.core.database.security

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase

class DatabaseEncryptionMigrator {

    companion object {
        private const val DATABASE_VERSION = 9
        private const val SQLITE_HEADER = "SQLite format 3\u0000"
        private const val ENCRYPTED_DATABASE_ALIAS = "encrypted"
        private const val KEY_SIZE_BYTES = 32
        private const val SQLCIPHER_LIBRARY = "sqlcipher"
    }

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
            throw IOException("La base de origen no existe o está vacía.")
        }

        if (source.canonicalFile == destination.canonicalFile) {
            throw IOException("El origen y el destino no pueden ser iguales.")
        }

        if (destination.exists()) {
            throw IOException("El destino ya existe.")
        }

        val directory = destination.parentFile
            ?: throw IOException("No se encontró el directorio de destino.")

        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("No se pudo crear el directorio de destino.")
        }

        validatePlaintextDatabase(source, expectedVersion)

        System.loadLibrary(SQLCIPHER_LIBRARY)

        val keyHex = databaseKey.toHex()
        val passphrase = keyHex.toByteArray(Charsets.UTF_8)

        var database: SQLCipherDatabase? = null
        var attached = false
        var currentStage = "apertura del origen"

        try {
            database = SQLCipherDatabase.openDatabase(
                source.absolutePath,
                ByteArray(0),
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            val escapedPath = destination.absolutePath.replace("'", "''")

            currentStage = "adjuntar el destino cifrado"

            database.rawExecSQL(
                """
                ATTACH DATABASE '$escapedPath'
                AS $ENCRYPTED_DATABASE_ALIAS
                KEY '$keyHex'
                """.trimIndent()
            )

            attached = true

            currentStage = "exportación SQLCipher"

            database.rawExecSQL(
                "SELECT sqlcipher_export('$ENCRYPTED_DATABASE_ALIAS')"
            )

            currentStage = "desconexión del destino"

            database.rawExecSQL(
                "DETACH DATABASE $ENCRYPTED_DATABASE_ALIAS"
            )

            attached = false

        } catch (exception: Exception) {
            throw IOException(
                diagnosticMessage(currentStage, exception),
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

        try {
            currentStage = "apertura de la base cifrada para asignar su versión"

            val encryptedDatabase = SQLCipherDatabase.openDatabase(
                destination.absolutePath,
                passphrase,
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )

            encryptedDatabase.use {
                currentStage = "asignación de user_version"
                it.version = expectedVersion
            }

            currentStage = "validación de la base cifrada"

            validateEncryptedDatabase(
                destination,
                passphrase,
                expectedVersion
            )

        } catch (exception: Exception) {
            val message = diagnosticMessage(currentStage, exception)

            deleteDatabaseFiles(destination)

            throw IOException(message, exception)
        }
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
                    throw IOException("Cabecera SQLite incompleta.")
                }

                offset += count
            }
        }

        if (!header.contentEquals(
                SQLITE_HEADER.toByteArray(Charsets.US_ASCII)
            )
        ) {
            throw IOException("El origen no es una base SQLite convencional.")
        }

        val database = FrameworkSQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            FrameworkSQLiteDatabase.OPEN_READONLY
        )

        database.use {
            assertIntegrity(
                it.rawQuery("PRAGMA integrity_check", null),
                "La base SQLite original está dañada."
            )

            assertNoForeignKeyErrors(
                it.rawQuery("PRAGMA foreign_key_check", null)
            )

            val version = readUserVersion(
                it.rawQuery("PRAGMA user_version", null)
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
        passphrase: ByteArray,
        expectedVersion: Int
    ) {
        if (!file.isFile || file.length() == 0L) {
            throw IOException("La base cifrada no existe o está vacía.")
        }

        val header = ByteArray(SQLITE_HEADER.length)

        file.inputStream().use { input ->
            val read = input.read(header)

            if (read != header.size) {
                throw IOException("No se pudo leer la cabecera cifrada.")
            }
        }

        if (header.contentEquals(
                SQLITE_HEADER.toByteArray(Charsets.US_ASCII)
            )
        ) {
            throw IOException("El destino conserva una cabecera SQLite sin cifrar.")
        }

        val database = SQLCipherDatabase.openDatabase(
            file.absolutePath,
            passphrase,
            null,
            SQLCipherDatabase.OPEN_READONLY,
            null
        )

        database.use {
            assertNoCipherIntegrityErrors(
                it.rawQuery(
                    "PRAGMA cipher_integrity_check",
                    emptyArray<String>()
                )
            )

            assertIntegrity(
                it.rawQuery(
                    "PRAGMA integrity_check",
                    emptyArray<String>()
                ),
                "La base SQLCipher está dañada."
            )

            assertNoForeignKeyErrors(
                it.rawQuery(
                    "PRAGMA foreign_key_check",
                    emptyArray<String>()
                )
            )

            val version = readUserVersion(
                it.rawQuery(
                    "PRAGMA user_version",
                    emptyArray<String>()
                )
            )

            if (version != expectedVersion) {
                throw IOException(
                    "Versión cifrada incorrecta: $version. " +
                        "Se esperaba $expectedVersion."
                )
            }
        }
    }

    private fun assertNoCipherIntegrityErrors(cursor: Cursor) {
        cursor.use {
            if (it.moveToFirst()) {
                val errors = mutableListOf<String>()

                do {
                    errors.add(it.getString(0))
                } while (it.moveToNext())

                throw IOException(
                    "Errores de integridad SQLCipher: " +
                        errors.joinToString("; ")
                )
            }
        }
    }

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
                    throw IOException("$errorMessage Resultado: $result")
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
                throw IOException("No se pudo leer user_version.")
            }

            return it.getInt(0)
        }
    }

    private fun diagnosticMessage(
        stage: String,
        exception: Throwable
    ): String {
        val causes = mutableListOf<String>()
        val visited = mutableSetOf<Throwable>()

        var current: Throwable? = exception

        while (current != null && visited.add(current)) {
            val description = buildString {
                append(current.javaClass.name)

                val detail = current.message
                if (!detail.isNullOrBlank()) {
                    append(": ")
                    append(detail)
                }
            }

            causes.add(description)
            current = current.cause
        }

        return buildString {
            append("Falló la conversión durante la fase: ")
            append(stage)
            append(". ")

            if (causes.isNotEmpty()) {
                append("Detalle: ")
                append(causes.joinToString(" -> "))
            }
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
