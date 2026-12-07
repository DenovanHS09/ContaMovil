package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseRecoveryInstrumentedTest {

    private lateinit var context: Context
    private lateinit var plaintext: File
    private lateinit var active: File
    private val recovery = lazy { EncryptedDatabaseRecovery(context) }
    private var snapshot: File? = null
    private val migrator = DatabaseEncryptionMigrator()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        clearRecoveryState()
        plaintext = File(context.cacheDir, "encrypted-recovery-source.db")
        active = File(context.cacheDir, "encrypted-recovery-active.db")
        deleteDatabaseFiles(plaintext)
        deleteDatabaseFiles(active)
    }

    @After
    fun tearDown() {
        snapshot?.let(::deleteDatabaseFiles)
        deleteDatabaseFiles(plaintext)
        deleteDatabaseFiles(active)
        clearRecoveryState()
    }

    @Test
    fun recoveryRestoresEncryptedSnapshotAfterInterruptedReplacement() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        assertTrue(snapshot!!.isFile && snapshot!!.length() > 0L)
        assertEncrypted(snapshot!!, key)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")
        assertEquals("estado-nuevo", readActiveValue(key))

        assertTrue(manager.recoverPending(active, key))
        assertEquals("estado-original", readActiveValue(key))
        assertFalse("La marca debe retirarse tras validar la recuperación", pendingMarkerExists())
        assertFalse("La copia temporal debe eliminarse tras completar la recuperación", snapshot!!.exists())
        snapshot = null
    }

    @Test
    fun sidecarCleanupFailure_keepsMarkerAndSnapshotForRetry() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")

        // Un directorio no vacío simula un archivo auxiliar que el sistema no permite eliminar.
        val blockingSidecar = File(active.absolutePath + "-wal")
        assertTrue(blockingSidecar.mkdirs())
        File(blockingSidecar, "bloqueo").writeText("ocupado")

        var failed = false
        try {
            manager.recoverPending(active, key)
        } catch (_: IOException) {
            failed = true
        }

        assertTrue("La limpieza del sidecar debe informar el fallo", failed)
        assertTrue("El marcador debe conservarse para reintentar", pendingMarkerExists())
        assertTrue("La instantánea debe conservarse para reintentar", snapshot!!.isFile)
        assertTrue(
            "El reemplazo atómico debe haber instalado la instantánea válida",
            active.readBytes().contentEquals(snapshot!!.readBytes())
        )

        assertTrue("Debe poder retirarse el bloqueo simulado", blockingSidecar.deleteRecursively())

        assertTrue("La recuperación debe poder reintentarse", manager.recoverPending(active, key))
        assertEquals("estado-original", readActiveValue(key))
        assertFalse("El marcador debe retirarse tras completar el reintento", pendingMarkerExists())
        assertFalse("La instantánea debe eliminarse tras completar el reintento", snapshot!!.exists())
        snapshot = null
    }

    @Test
    fun incorrectKeyDoesNotReplaceActiveDatabaseOrDiscardRecoveryData() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")
        val activeBytesBeforeWrongKey = active.readBytes()
        createSidecars()
        val wrongKey = newKey()

        var failed = false
        try {
            manager.recoverPending(active, wrongKey)
        } catch (_: IOException) {
            failed = true
        }

        assertTrue("La clave incorrecta debe impedir la recuperación", failed)
        assertTrue(
            "El archivo activo no debe modificarse",
            activeBytesBeforeWrongKey.contentEquals(active.readBytes())
        )
        assertTrue("La marca debe conservarse para reintentar", pendingMarkerExists())
        assertTrue("La copia cifrada debe conservarse para reintentar", snapshot!!.isFile)
        assertSidecarsExist()

        assertTrue(manager.recoverPending(active, key))
        assertEquals("estado-original", readActiveValue(key))
        assertSidecarsRemoved()
        snapshot = null
    }

    @Test
    fun corruptedSnapshotDoesNotReplaceActiveDatabaseOrDiscardRecoveryData() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")
        val activeBytesBeforeRecovery = active.readBytes()

        val corruptedBytes = snapshot!!.readBytes()
        corruptedBytes[corruptedBytes.lastIndex] =
            (corruptedBytes.last().toInt() xor 0x01).toByte()
        snapshot!!.writeBytes(corruptedBytes)

        var failed = false
        try {
            manager.recoverPending(active, key)
        } catch (_: IOException) {
            failed = true
        }

        assertTrue("Una instantánea alterada debe rechazarse", failed)
        assertTrue(
            "La base activa debe permanecer intacta si la instantánea no se autentica",
            activeBytesBeforeRecovery.contentEquals(active.readBytes())
        )
        assertTrue("La marca debe conservarse para diagnóstico o reintento", pendingMarkerExists())
        assertTrue("La instantánea alterada no debe eliminarse automáticamente", snapshot!!.isFile)
    }

    @Test
    fun missingSnapshotKeepsActiveDatabaseAndPendingMarker() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")
        val activeBytesBeforeRecovery = active.readBytes()
        assertTrue(snapshot!!.delete())

        var failed = false
        try {
            manager.recoverPending(active, key)
        } catch (_: IOException) {
            failed = true
        }

        assertTrue("La recuperación debe fallar si falta la instantánea", failed)
        assertTrue(
            "La base activa no debe cambiar cuando falta la instantánea",
            activeBytesBeforeRecovery.contentEquals(active.readBytes())
        )
        assertTrue("La marca pendiente debe conservarse", pendingMarkerExists())
    }

    @Test
    fun pendingRecoveryCanBeCompletedByNewManagerInstance() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val firstManager = recovery.value
        snapshot = firstManager.createRollbackSnapshot(active, key, 9)
        firstManager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-nuevo")
        assertEquals("estado-nuevo", readActiveValue(key))

        // Una instancia nueva comprueba que la recuperación depende de los
        // archivos persistidos y no del estado en memoria de la instancia anterior.
        val restartedManager = EncryptedDatabaseRecovery(context)
        assertTrue(restartedManager.recoverPending(active, key))

        assertEquals("estado-original", readActiveValue(key))
        assertFalse("La marca debe retirarse tras recuperar", pendingMarkerExists())
        assertFalse("La instantánea debe retirarse tras recuperar", snapshot!!.exists())
        snapshot = null
    }

    @Test
    fun recoveryRestoresSnapshotAfterAnotherEncryptedFileWasInstalled() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        val replacementPlaintext = File(context.cacheDir, "encrypted-recovery-replacement-plain.db")
        val replacementEncrypted = File(context.cacheDir, "encrypted-recovery-replacement.db")
        deleteDatabaseFiles(replacementPlaintext)
        deleteDatabaseFiles(replacementEncrypted)
        try {
            FrameworkSQLiteDatabase.openOrCreateDatabase(replacementPlaintext.absolutePath, null).use { db ->
                db.execSQL("CREATE TABLE recovery_test (id INTEGER PRIMARY KEY, value TEXT NOT NULL)")
                db.execSQL("INSERT INTO recovery_test (id, value) VALUES (1, 'estado-reemplazo')")
                db.version = 9
            }
            migrator.convert(replacementPlaintext, replacementEncrypted, key, 9)
            replacementEncrypted.copyTo(active, overwrite = true)

            assertEquals("estado-reemplazo", readActiveValue(key))
            assertTrue(manager.recoverPending(active, key))
            assertEquals("estado-original", readActiveValue(key))
            assertFalse(pendingMarkerExists())
            assertFalse(snapshot!!.exists())
            snapshot = null
        } finally {
            deleteDatabaseFiles(replacementPlaintext)
            deleteDatabaseFiles(replacementEncrypted)
        }
    }

    @Test
    fun completeReplacementRemovesMarkerAndSnapshotOnlyAfterCallerValidation() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        val manager = recovery.value
        snapshot = manager.createRollbackSnapshot(active, key, 9)
        manager.markRecoveryPending(snapshot!!, 9)

        updateActiveValue(key, "estado-validado")
        assertEquals("estado-validado", readActiveValue(key))

        manager.completeReplacement()

        assertFalse("La marca debe retirarse al confirmar el reemplazo", pendingMarkerExists())
        assertFalse("La copia anterior debe eliminarse al confirmar el reemplazo", snapshot!!.exists())
        assertEquals("El reemplazo validado debe permanecer instalado", "estado-validado", readActiveValue(key))
        snapshot = null
    }

    @Test
    fun recoverPendingWithoutMarkerIsIdempotent() {
        val key = newKey()
        createPlaintextDatabase()
        migrator.convert(plaintext, active, key, 9)

        assertFalse(recovery.value.recoverPending(active, key))
        assertEquals("estado-original", readActiveValue(key))
        assertFalse(pendingMarkerExists())
    }

    /**
     * Cada prueba usa el mismo noBackupFilesDir de la aplicación instrumentada.
     * Eliminar solo los archivos SQLCipher deja la marca persistente y contamina
     * las pruebas siguientes; limpiar el directorio dedicado a recovery aísla
     * tanto ejecuciones consecutivas como reintentos del workflow.
     */
    private fun clearRecoveryState() {
        val directory = File(
            context.noBackupFilesDir,
            "database-security/encrypted-recovery"
        )
        if (directory.exists()) {
            assertTrue(
                "Debe poder limpiarse el estado de recuperación de la prueba",
                directory.deleteRecursively()
            )
        }
    }

    private fun createPlaintextDatabase() {
        FrameworkSQLiteDatabase.openOrCreateDatabase(plaintext.absolutePath, null).use { db ->
            db.execSQL("CREATE TABLE recovery_test (id INTEGER PRIMARY KEY, value TEXT NOT NULL)")
            db.execSQL("INSERT INTO recovery_test (id, value) VALUES (1, 'estado-original')")
            db.version = 9
        }
    }

    private fun updateActiveValue(key: ByteArray, value: String) {
        openEncrypted(active, key, SQLCipherDatabase.OPEN_READWRITE).use { db ->
            db.execSQL("UPDATE recovery_test SET value = ?", arrayOf(value))
        }
    }

    private fun readActiveValue(key: ByteArray): String {
        return openEncrypted(active, key, SQLCipherDatabase.OPEN_READONLY).use { db ->
            db.rawQuery(
                "SELECT value FROM recovery_test WHERE id = 1",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                cursor.getString(0)
            }
        }
    }

    private fun assertEncrypted(file: File, key: ByteArray) {
        val header = ByteArray("SQLite format 3\u0000".length)
        file.inputStream().use { assertEquals(header.size, it.read(header)) }
        assertFalse(
            header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
        )
        openEncrypted(file, key, SQLCipherDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("PRAGMA integrity_check", emptyArray<String>()).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0))
            }
        }
    }

    private fun openEncrypted(
        file: File,
        key: ByteArray,
        flags: Int
    ): SQLCipherDatabase {
        return SQLCipherDatabase.openDatabase(
            file.absolutePath,
            key.toHex().toByteArray(Charsets.UTF_8),
            null,
            flags,
            null
        )
    }

    private fun newKey(): ByteArray =
        ByteArray(32).also { SecureRandom().nextBytes(it) }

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

    private fun pendingMarkerExists(): Boolean {
        val directory = File(context.noBackupFilesDir, "database-security/encrypted-recovery")
        return File(directory, "pending-recovery-v1.marker").exists()
    }

    private fun createSidecars() {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            File(active.absolutePath + suffix).writeText("sidecar-anterior")
        }
    }

    private fun assertSidecarsExist() {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            assertTrue("Debe conservarse $suffix ante una clave incorrecta", File(active.absolutePath + suffix).exists())
        }
    }

    private fun assertSidecarsRemoved() {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            assertFalse("Debe retirarse $suffix tras instalar la copia", File(active.absolutePath + suffix).exists())
        }
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        File(file.absolutePath + "-wal").deleteRecursively()
        File(file.absolutePath + "-shm").deleteRecursively()
        File(file.absolutePath + "-journal").deleteRecursively()
    }
}
