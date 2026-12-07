package com.contamovil.core.database.security

import android.content.Context
import android.database.Cursor
import android.system.Os
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import net.zetetic.database.sqlcipher.SQLiteDatabase

/**
 * Prepara y recupera copias de rollback cifradas para una futura base SQLCipher.
 *
 * Esta clase es deliberadamente independiente de Room y del flujo SQLite actual.
 * El llamador debe cerrar cualquier conexión que mantenga abierta la base activa
 * antes de sustituir su archivo.
 */
class EncryptedDatabaseRecovery(context: Context) {

    private val recoveryDirectory =
        File(context.noBackupFilesDir, "database-security/encrypted-recovery")

    private val markerFile =
        File(recoveryDirectory, MARKER_NAME)

    companion object {
        private const val SQLCIPHER_LIBRARY = "sqlcipher"
        private const val KEY_SIZE_BYTES = 32
        private const val MARKER_NAME = "pending-recovery-v1.marker"
        private const val MARKER_MAGIC = "CONTAMOVIL_SQLCIPHER_RECOVERY"
        private const val MARKER_VERSION = 1
        private const val SQLITE_HEADER = "SQLite format 3\u0000"
        private val processLock = ReentrantLock()
    }

    /**
     * Crea una instantánea cifrada y validada de [activeDatabase].
     * La copia se guarda en noBackupFilesDir y no contiene una clave distinta:
     * necesita la misma clave local para poder recuperar la base original.
     */
    @Throws(IOException::class)
    fun createRollbackSnapshot(
        activeDatabase: File,
        databaseKey: ByteArray,
        expectedVersion: Int
    ): File = processLock.withLock {
        validateArguments(activeDatabase, databaseKey, expectedVersion)
        if (!activeDatabase.isFile || activeDatabase.length() == 0L) {
            throw IOException("La base SQLCipher activa no existe o está vacía.")
        }
        ensureRecoveryDirectory()

        val snapshot = File(
            recoveryDirectory,
            "rollback-${UUID.randomUUID()}.db"
        )
        try {
            exportEncryptedSnapshot(
                activeDatabase,
                snapshot,
                databaseKey,
                expectedVersion
            )
            snapshot
        } catch (failure: Exception) {
            deleteDatabaseFiles(snapshot)
            if (failure is IOException) throw failure
            throw IOException("No se pudo crear la copia cifrada de recuperación.", failure)
        }
    }

    /**
     * Persiste la intención de recuperación ANTES de reemplazar la base activa.
     * La marca solo contiene el nombre del archivo y la versión, nunca la clave.
     */
    @Throws(IOException::class)
    fun markRecoveryPending(snapshot: File, expectedVersion: Int) =
        processLock.withLock {
            require(expectedVersion > 0) { "La versión de la base de datos no es válida." }
            ensureRecoveryDirectory()
            val safeSnapshot = validateSnapshotLocation(snapshot)
            if (!safeSnapshot.isFile || safeSnapshot.length() == 0L) {
                throw IOException("La copia cifrada de recuperación no está disponible.")
            }
            if (markerFile.exists()) {
                throw IOException("Ya existe una recuperación pendiente.")
            }

            val temporary = File(
                recoveryDirectory,
                "${MARKER_NAME}.tmp"
            )
            val content = listOf(
                MARKER_MAGIC,
                MARKER_VERSION.toString(),
                expectedVersion.toString(),
                safeSnapshot.name
            ).joinToString("\n", postfix = "\n")

            try {
                FileOutputStream(temporary).use { output ->
                    output.write(content.toByteArray(Charsets.UTF_8))
                    output.fd.sync()
                }
                Os.rename(temporary.absolutePath, markerFile.absolutePath)
            } catch (failure: Exception) {
                temporary.delete()
                throw IOException("No se pudo guardar la marca de recuperación.", failure)
            }
        }

    /**
     * Si hay una marca pendiente, valida la copia con la clave local, la instala
     * mediante reemplazo atómico y vuelve a validar el archivo instalado.
     *
     * Devuelve false si no existe una recuperación pendiente. Ante cualquier
     * error conserva la marca y la copia para permitir otro intento.
     */
    @Throws(IOException::class)
    fun recoverPending(
        activeDatabase: File,
        databaseKey: ByteArray
    ): Boolean = processLock.withLock {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave SQLCipher debe tener 256 bits."
        }
        if (!markerFile.exists()) return@withLock false

        val marker = readMarker()
        val snapshot = validateSnapshotLocation(
            File(recoveryDirectory, marker.snapshotName)
        )
        validateEncryptedDatabase(
            snapshot,
            databaseKey,
            marker.expectedVersion
        )

        val parent = activeDatabase.parentFile
            ?: throw IOException("No se encontró la carpeta de la base activa.")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("No se pudo preparar la carpeta de la base activa.")
        }

        val temporary = File.createTempFile(
            "contamovil-sqlcipher-recovery-",
            ".db",
            parent
        )
        try {
            FileOutputStream(temporary).use { output ->
                snapshot.inputStream().use { input -> input.copyTo(output) }
                output.fd.sync()
            }
            // No retirar WAL/journal antes del rename: si la instalación falla,
            // la base activa anterior debe conservar sus archivos auxiliares.
            // La aplicación debe resolver esta marca antes de volver a abrir Room.
            Os.rename(temporary.absolutePath, activeDatabase.absolutePath)
            deleteSidecars(activeDatabase)

            // Si la validación falla, no se elimina la copia ni la marca.
            validateEncryptedDatabase(
                activeDatabase,
                databaseKey,
                marker.expectedVersion
            )

            // Primero se retira la marca; un archivo huérfano es inocuo.
            if (!markerFile.delete() && markerFile.exists()) {
                throw IOException("No se pudo confirmar la recuperación completada.")
            }
            deleteDatabaseFiles(snapshot)
            true
        } catch (failure: Exception) {
            if (failure is IOException) throw failure
            throw IOException(
                "No se pudo recuperar la base SQLCipher. La copia y la marca se conservaron.",
                failure
            )
        } finally {
            deleteDatabaseFiles(temporary)
        }
    }

    /**
     * Confirma que el reemplazo nuevo fue validado por su llamador.
     * Elimina la marca antes de borrar la copia para que un cierre inesperado
     * nunca deje una marca apuntando a un archivo ya eliminado.
     */
    @Throws(IOException::class)
    fun completeReplacement() = processLock.withLock {
        if (!markerFile.exists()) return@withLock
        val marker = readMarker()
        val snapshot = validateSnapshotLocation(
            File(recoveryDirectory, marker.snapshotName)
        )
        if (!markerFile.delete() && markerFile.exists()) {
            throw IOException("No se pudo retirar la marca de recuperación.")
        }
        deleteDatabaseFiles(snapshot)
    }

    private data class RecoveryMarker(
        val expectedVersion: Int,
        val snapshotName: String
    )

    private fun validateArguments(
        source: File,
        key: ByteArray,
        version: Int
    ) {
        require(key.size == KEY_SIZE_BYTES) {
            "La clave SQLCipher debe tener 256 bits."
        }
        require(version > 0) { "La versión de la base de datos no es válida." }
    }

    private fun ensureRecoveryDirectory() {
        if (!recoveryDirectory.exists() && !recoveryDirectory.mkdirs()) {
            throw IOException("No se pudo crear el directorio privado de recuperación.")
        }
        if (!recoveryDirectory.isDirectory) {
            throw IOException("El directorio privado de recuperación no es válido.")
        }
    }

    private fun validateSnapshotLocation(file: File): File {
        val canonicalDirectory = recoveryDirectory.canonicalFile
        val canonicalFile = file.canonicalFile
        if (canonicalFile.parentFile != canonicalDirectory ||
            !canonicalFile.name.matches(Regex("rollback-[0-9a-fA-F-]{36}\\.db"))
        ) {
            throw IOException("La ruta de la copia de recuperación no es válida.")
        }
        return canonicalFile
    }

    private fun exportEncryptedSnapshot(
        source: File,
        destination: File,
        key: ByteArray,
        version: Int
    ) {
        System.loadLibrary(SQLCIPHER_LIBRARY)
        validateEncryptedDatabase(source, key, version)
        if (destination.exists()) {
            throw IOException("El archivo de recuperación ya existe.")
        }

        val keyHex = key.toHex()
        val escapedPath = destination.absolutePath.replace("'", "''")
        var database: SQLiteDatabase? = null
        var attached = false
        var created = false
        try {
            created = destination.createNewFile()
            if (!created) throw IOException("No se pudo crear el archivo de recuperación.")
            database = SQLiteDatabase.openDatabase(
                source.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null
            )
            database.rawExecSQL(
                "ATTACH DATABASE '$escapedPath' AS rollback_copy KEY '$keyHex'"
            )
            attached = true
            database.rawExecSQL("SELECT sqlcipher_export('rollback_copy')")
            database.rawExecSQL("DETACH DATABASE rollback_copy")
            attached = false
            database.close()
            database = null

            // sqlcipher_export no conserva PRAGMA user_version en el destino.
            val exportedDatabase = SQLiteDatabase.openDatabase(
                destination.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null
            )
            exportedDatabase.use {
                it.rawExecSQL("PRAGMA user_version = $version")
            }

            validateEncryptedDatabase(destination, key, version)
        } catch (failure: Exception) {
            if (created) deleteDatabaseFiles(destination)
            if (failure is IOException) throw failure
            throw IOException("Falló la creación de la instantánea SQLCipher.", failure)
        } finally {
            if (attached) {
                runCatching { database?.rawExecSQL("DETACH DATABASE rollback_copy") }
            }
            runCatching { database?.close() }
        }
    }

    private fun validateEncryptedDatabase(
        file: File,
        key: ByteArray,
        expectedVersion: Int
    ) {
        if (!file.isFile || file.length() <= SQLITE_HEADER.length) {
            throw IOException("La copia SQLCipher no existe o está incompleta.")
        }
        val header = ByteArray(SQLITE_HEADER.length)
        file.inputStream().use { input ->
            var offset = 0
            while (offset < header.size) {
                val count = input.read(header, offset, header.size - offset)
                if (count < 0) throw IOException("No se pudo leer la cabecera de la base cifrada.")
                offset += count
            }
        }
        if (header.contentEquals(SQLITE_HEADER.toByteArray(Charsets.US_ASCII))) {
            throw IOException("La copia de recuperación no está cifrada.")
        }

        val keyHex = key.toHex()
        val database = try {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                keyHex.toByteArray(Charsets.UTF_8),
                null,
                SQLiteDatabase.OPEN_READONLY,
                null
            )
        } catch (failure: Exception) {
            throw IOException("No se pudo autenticar la copia SQLCipher.", failure)
        }
        try {
            database.use {
                assertIntegrity(
                    it.rawQuery("PRAGMA integrity_check", emptyArray<String>()),
                    "La copia SQLCipher no superó integrity_check."
                )
                val foreignKeys = it.rawQuery(
                    "PRAGMA foreign_key_check",
                    emptyArray<String>()
                )
                foreignKeys.use { cursor ->
                    if (cursor.moveToFirst()) {
                        throw IOException("La copia SQLCipher contiene errores de claves foráneas.")
                    }
                }
                val version = it.rawQuery(
                    "PRAGMA user_version",
                    emptyArray<String>()
                ).use { cursor ->
                    if (!cursor.moveToFirst()) throw IOException("No se pudo leer la versión del esquema.")
                    cursor.getInt(0)
                }
                if (version != expectedVersion) {
                    throw IOException(
                        "La copia usa el esquema $version; se esperaba $expectedVersion."
                    )
                }
            }
        } catch (failure: Exception) {
            if (failure is IOException) throw failure
            throw IOException(
                "No se pudo validar la integridad de la copia SQLCipher.",
                failure
            )
        }
    }

    private fun assertIntegrity(cursor: Cursor, message: String) {
        cursor.use {
            if (!it.moveToFirst()) throw IOException(message)
            do {
                if (!it.getString(0).equals("ok", ignoreCase = true)) {
                    throw IOException(message)
                }
            } while (it.moveToNext())
        }
    }

    private fun readMarker(): RecoveryMarker {
        val lines = try {
            markerFile.readLines(Charsets.UTF_8)
        } catch (failure: Exception) {
            throw IOException("No se pudo leer la marca de recuperación.", failure)
        }
        if (lines.size != 4 || lines[0] != MARKER_MAGIC ||
            lines[1].toIntOrNull() != MARKER_VERSION
        ) {
            throw IOException("La marca de recuperación tiene un formato no válido.")
        }
        val version = lines[2].toIntOrNull()
            ?: throw IOException("La versión de recuperación no es válida.")
        if (version <= 0) throw IOException("La versión de recuperación no es válida.")
        val name = lines[3]
        if (!name.matches(Regex("rollback-[0-9a-fA-F-]{36}\\.db"))) {
            throw IOException("El nombre de la copia de recuperación no es válido.")
        }
        return RecoveryMarker(version, name)
    }

    private fun deleteSidecars(file: File) {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(file.absolutePath + suffix)
            if (sidecar.exists() && !sidecar.delete() && sidecar.exists()) {
                throw IOException("No se pudo retirar el archivo auxiliar ${sidecar.name}.")
            }
        }
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        deleteSidecars(file)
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
