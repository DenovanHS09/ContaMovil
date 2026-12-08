package com.contamovil.core.database.security

import com.contamovil.core.database.AppDatabase

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase

/**
 * Inspecciona una base y los artefactos de clave sin modificar ninguno.
 *
 * La instancia debe ejecutarse durante el arranque, antes de que Room u otro
 * proceso mantenga abierta la base. SQLCIPHER solo se declara cuando la clave
 * local abre la base y supera integridad, claves foráneas y versión.
 *
 * Acepta las versiones de esquema que la aplicación todavía puede migrar
 * mediante Room, no únicamente la versión más reciente.
 *
 * No detecta ni recupera marcadores de rollback: el llamador debe suministrar
 * ese estado a [inspect] después de consultar el mecanismo de restauración.
 */
class DatabaseStartupInspector(
    context: Context,
    private val keyManager: DatabaseKeyManager = DatabaseKeyManager(context),
    private val expectedVersion: Int = DATABASE_VERSION,
    private val minimumSupportedVersion: Int = MINIMUM_SUPPORTED_DATABASE_VERSION
) {
    private val pendingKeyFile = File(
        context.noBackupFilesDir,
        "database-security/database-key-v1.tmp"
    )

    init {
        require(expectedVersion > 0) {
            "La versión esperada de la base de datos debe ser positiva."
        }
        require(minimumSupportedVersion in 1..expectedVersion) {
            "El intervalo de versiones compatibles de la base de datos no es válido."
        }
    }

    /**
     * Devuelve los estados observados. No crea claves, no recupera temporales,
     * no elimina archivos y abre las bases únicamente en modo de solo lectura.
     */
    fun inspect(
        databaseFile: File,
        rollbackPending: Boolean = false
    ): DatabaseStartupInspection {
        val keyInspection = inspectKeyMaterial()
        val databaseInspection = try {
            inspectDatabase(
                databaseFile = databaseFile,
                databaseKey = keyInspection.key
            )
        } finally {
            keyInspection.key?.fill(0)
        }

        return DatabaseStartupInspection(
            snapshot = DatabaseStartupSnapshot(
                database = databaseInspection.state,
                key = keyInspection.state,
                rollbackPending = rollbackPending
            ),
            databaseDetail = databaseInspection.detail,
            keyDetail = keyInspection.detail
        )
    }

    private fun inspectKeyMaterial(): KeyInspection {
        // Un temporal indica que la creación de clave pudo interrumpirse.
        // No se promueve ni se elimina desde una inspección.
        if (pendingKeyFile.exists()) {
            return KeyInspection(
                state = DatabaseKeyState.UNAVAILABLE,
                key = null,
                detail = "Existe un temporal de clave pendiente; requiere recuperación controlada."
            )
        }

        return try {
            val key = keyManager.readDatabaseKey()
            if (key == null) {
                KeyInspection(
                    state = DatabaseKeyState.ABSENT,
                    key = null,
                    detail = "No se encontró archivo de clave ni clave maestra asociada."
                )
            } else if (key.size != KEY_SIZE_BYTES) {
                key.fill(0)
                KeyInspection(
                    state = DatabaseKeyState.UNAVAILABLE,
                    key = null,
                    detail = "La clave recuperada tiene una longitud inesperada."
                )
            } else {
                KeyInspection(
                    state = DatabaseKeyState.AVAILABLE,
                    key = key,
                    detail = "El archivo de clave pudo autenticarse y recuperarse."
                )
            }
        } catch (exception: Exception) {
            KeyInspection(
                state = DatabaseKeyState.UNAVAILABLE,
                key = null,
                detail = "El material de clave existe, pero no pudo recuperarse de forma segura."
            )
        }
    }

    private fun inspectDatabase(
        databaseFile: File,
        databaseKey: ByteArray?
    ): DatabaseInspection {
        if (!databaseFile.exists()) {
            return DatabaseInspection(
                DatabaseFileState.ABSENT,
                "El archivo de base de datos no existe."
            )
        }

        if (!databaseFile.isFile || !databaseFile.canRead()) {
            return DatabaseInspection(
                DatabaseFileState.UNKNOWN,
                "La ruta no es un archivo legible."
            )
        }

        if (databaseFile.length() == 0L) {
            return DatabaseInspection(
                DatabaseFileState.EMPTY,
                "El archivo existe, pero está vacío."
            )
        }

        val header = readHeader(databaseFile)
            ?: return DatabaseInspection(
                DatabaseFileState.UNKNOWN,
                "No se pudo leer completamente la cabecera."
            )

        if (header.contentEquals(SQLITE_HEADER_BYTES)) {
            return if (validatePlaintextDatabase(databaseFile)) {
                DatabaseInspection(
                    DatabaseFileState.SQLITE_PLAINTEXT,
                    "La cabecera, integridad, claves foráneas y versión Room son válidas."
                )
            } else {
                DatabaseInspection(
                    DatabaseFileState.UNKNOWN,
                    "Tiene cabecera SQLite, pero falló su validación de solo lectura."
                )
            }
        }

        if (databaseKey == null) {
            return DatabaseInspection(
                DatabaseFileState.UNKNOWN,
                "La cabecera no es SQLite convencional y no hay una clave recuperable para validar SQLCipher."
            )
        }

        return if (validateSqlCipherDatabase(databaseFile, databaseKey)) {
            DatabaseInspection(
                DatabaseFileState.SQLCIPHER,
                "La base abrió con la clave local y superó las comprobaciones SQLCipher."
            )
        } else {
            DatabaseInspection(
                DatabaseFileState.UNKNOWN,
                "La base no pudo autenticarse y validarse con la clave local."
            )
        }
    }

    private fun readHeader(file: File): ByteArray? {
        if (file.length() < SQLITE_HEADER_BYTES.size) return null
        val header = ByteArray(SQLITE_HEADER_BYTES.size)
        return try {
            file.inputStream().use { input ->
                var offset = 0
                while (offset < header.size) {
                    val count = input.read(header, offset, header.size - offset)
                    if (count < 0) return null
                    offset += count
                }
            }
            header
        } catch (exception: IOException) {
            null
        }
    }

    private fun validatePlaintextDatabase(file: File): Boolean {
        return try {
            val database = FrameworkSQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                FrameworkSQLiteDatabase.OPEN_READONLY
            )
            database.use {
                assertIntegrity(
                    it.rawQuery("PRAGMA integrity_check", null)
                )
                assertNoForeignKeyErrors(
                    it.rawQuery("PRAGMA foreign_key_check", null)
                )
                isSupportedRoomVersion(
                    readUserVersion(it.rawQuery("PRAGMA user_version", null))
                )
            }
        } catch (exception: Exception) {
            false
        }
    }

    private fun validateSqlCipherDatabase(
        file: File,
        databaseKey: ByteArray
    ): Boolean {
        return try {
            System.loadLibrary(SQLCIPHER_LIBRARY)
            val keyHex = databaseKey.toHex()
            val database = SQLCipherDatabase.openDatabase(
                file.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLCipherDatabase.OPEN_READONLY,
                null
            )
            database.use {
                assertIntegrity(
                    it.rawQuery(
                        "PRAGMA cipher_integrity_check",
                        emptyArray<String>()
                    ),
                    allowEmpty = true
                )
                assertIntegrity(
                    it.rawQuery(
                        "PRAGMA integrity_check",
                        emptyArray<String>()
                    )
                )
                assertNoForeignKeyErrors(
                    it.rawQuery(
                        "PRAGMA foreign_key_check",
                        emptyArray<String>()
                    )
                )
                isSupportedRoomVersion(
                    readUserVersion(
                        it.rawQuery(
                            "PRAGMA user_version",
                            emptyArray<String>()
                        )
                    )
                )
            }
        } catch (exception: Exception) {
            false
        }
    }

    private fun isSupportedRoomVersion(version: Int): Boolean =
        version in minimumSupportedVersion..expectedVersion

    private fun assertIntegrity(
        cursor: Cursor,
        allowEmpty: Boolean = false
    ) {
        cursor.use {
            if (!it.moveToFirst()) {
                if (allowEmpty) return
                throw IOException("La comprobación de integridad no devolvió resultados.")
            }
            do {
                if (!it.getString(0).equals("ok", ignoreCase = true)) {
                    throw IOException("La comprobación de integridad falló.")
                }
            } while (it.moveToNext())
        }
    }

    private fun assertNoForeignKeyErrors(cursor: Cursor) {
        cursor.use {
            if (it.moveToFirst()) {
                throw IOException("La base contiene errores de claves foráneas.")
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

    private data class KeyInspection(
        val state: DatabaseKeyState,
        val key: ByteArray?,
        val detail: String
    )

    private data class DatabaseInspection(
        val state: DatabaseFileState,
        val detail: String
    )

    companion object {
        private const val DATABASE_VERSION = AppDatabase.VERSION
        private const val MINIMUM_SUPPORTED_DATABASE_VERSION = 1
        private const val KEY_SIZE_BYTES = 32
        private const val SQLCIPHER_LIBRARY = "sqlcipher"
        private val SQLITE_HEADER_BYTES =
            "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    }
}

/** Resultado de observación; no representa una decisión de arranque. */
data class DatabaseStartupInspection(
    val snapshot: DatabaseStartupSnapshot,
    val databaseDetail: String,
    val keyDetail: String
)
