package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteException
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
class DatabaseEncryptionMigrationOrchestratorInstrumentedTest {

    private lateinit var context: Context
    private lateinit var directory: File
    private lateinit var active: File
    private val key = ByteArray(32).also { SecureRandom().nextBytes(it) }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        directory = File(context.cacheDir, "migration-orchestrator-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        active = File(directory, "contamovil.db")
        createPlaintextDatabase(active)
    }

    @After
    fun tearDown() {
        key.fill(0)
        directory.deleteRecursively()
    }

    @Test
    fun migracionCompletaInstalaSqlCipherYRetiraRollbackAlFinal() {
        DatabaseEncryptionMigrationOrchestrator().migrate(active, key, 9)

        assertTrue(active.isFile && active.length() > 0L)
        assertFalse("No debe quedar el staging", staging().exists())
        assertFalse("No debe quedar rollback tras confirmar", rollback().exists())
        assertFalse("No debe quedar marcador tras confirmar", marker().exists())
        assertNoSidecars(active)
        assertNoSidecars(staging())

        val database = openEncrypted(active, key)
        database.use {
            it.rawQuery(
                "SELECT nombre FROM cuentas WHERE id = 1",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Caja de migración", cursor.getString(0))
            }
            it.rawQuery("PRAGMA user_version", emptyArray<String>()).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(9, cursor.getInt(0))
            }
            it.rawQuery("PRAGMA integrity_check", emptyArray<String>()).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0))
            }
            it.rawQuery("PRAGMA foreign_key_check", emptyArray<String>()).use { cursor ->
                assertFalse(cursor.moveToFirst())
            }
        }

        var plaintextOpenFailed = false
        try {
            FrameworkSQLiteDatabase.openDatabase(
                active.absolutePath,
                null,
                FrameworkSQLiteDatabase.OPEN_READONLY
            ).use { it.rawQuery("SELECT name FROM sqlite_master", null).close() }
        } catch (_: SQLiteException) {
            plaintextOpenFailed = true
        }
        assertTrue("El archivo instalado debe estar cifrado", plaintextOpenFailed)
    }

    @Test
    fun eliminaUnicamenteJournalVacioCuandoNoHayOtrosSidecars() {
        val journal = File(active.absolutePath + "-journal")
        journal.createNewFile()
        assertEquals(0L, journal.length())

        DatabaseEncryptionMigrationOrchestrator().removeEmptyJournalSidecar(active)

        assertFalse("El journal vacío debe retirarse", journal.exists())
    }

    @Test
    fun conservaJournalConContenidoYAborta() {
        val journal = File(active.absolutePath + "-journal")
        val contents = byteArrayOf(1, 2, 3, 4)
        journal.writeBytes(contents)

        assertIOException {
            DatabaseEncryptionMigrationOrchestrator().removeEmptyJournalSidecar(active)
        }

        assertTrue("El journal con contenido debe conservarse", journal.exists())
        assertTrue(contents.contentEquals(journal.readBytes()))
    }

    @Test
    fun noRetiraJournalVacioSiExisteWALOSHM() {
        val journal = File(active.absolutePath + "-journal")
        val wal = File(active.absolutePath + "-wal")
        journal.createNewFile()
        wal.writeBytes(byteArrayOf(9))

        assertIOException {
            DatabaseEncryptionMigrationOrchestrator().removeEmptyJournalSidecar(active)
        }

        assertTrue("El journal debe conservarse ante WAL", journal.exists())
        assertTrue("El WAL debe conservarse", wal.exists())
    }

    @Test
    fun origenInvalidoConservaBytesOriginalesYNoDejaArtefactos() {
        val invalid = "ARCHIVO-ORIGINAL-INVALIDO".toByteArray()
        active.writeBytes(invalid)

        assertIOException {
            DatabaseEncryptionMigrationOrchestrator().migrate(active, key, 9)
        }

        assertTrue(invalid.contentEquals(active.readBytes()))
        assertFalse(staging().exists())
        assertFalse(rollback().exists())
        assertFalse(marker().exists())
    }

    @Test
    fun interrupcionTrasInstalarStagingRecuperaLaBaseSQLiteOriginal() {
        val original = active.readBytes()
        val orchestrator = DatabaseEncryptionMigrationOrchestrator(
            transactionFactory = { targetDirectory ->
                DatabaseMigrationTransaction(targetDirectory) { checkpoint ->
                    if (checkpoint == DatabaseMigrationCheckpoint.STAGING_INSTALLED) {
                        throw SimulatedInterruption()
                    }
                }
            }
        )

        assertIOException { orchestrator.migrate(active, key, 9) }

        assertTrue(
            "Debe restaurarse exactamente el archivo SQLite original",
            original.contentEquals(active.readBytes())
        )
        assertTrue("El original debe conservar cabecera SQLite", hasPlaintextHeader(active))
        assertFalse(staging().exists())
        assertFalse(rollback().exists())
        assertFalse(marker().exists())
    }

    private fun createPlaintextDatabase(file: File) {
        FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null).use { database ->
            database.execSQL(
                """
                CREATE TABLE cuentas (
                    id INTEGER PRIMARY KEY,
                    nombre TEXT NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                "INSERT INTO cuentas (id, nombre) VALUES (1, 'Caja de migración')"
            )
            database.version = 9
        }
    }

    private fun openEncrypted(file: File, databaseKey: ByteArray): SQLCipherDatabase {
        val hex = databaseKey.joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        return SQLCipherDatabase.openDatabase(
            file.absolutePath,
            hex.toByteArray(Charsets.UTF_8),
            null,
            SQLCipherDatabase.OPEN_READONLY,
            null
        )
    }

    private fun hasPlaintextHeader(file: File): Boolean {
        val expected = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val actual = ByteArray(expected.size)
        file.inputStream().use { return it.read(actual) == actual.size && actual.contentEquals(expected) }
    }

    private fun assertNoSidecars(file: File) {
        for (suffix in listOf("-wal", "-shm", "-journal")) {
            assertFalse("No debe quedar ${file.name}${suffix}", File(file.absolutePath + suffix).exists())
        }
    }

    private fun staging() = File(directory, "contamovil.db.sqlcipher-staging")
    private fun rollback() = File(directory, "contamovil.db.sqlcipher-rollback")
    private fun marker() = File(directory, "contamovil-sqlcipher-migration-v1.properties")

    private fun assertIOException(block: () -> Unit) {
        var failed = false
        try {
            block()
        } catch (_: IOException) {
            failed = true
        }
        assertTrue("Se esperaba IOException", failed)
    }

    private class SimulatedInterruption : RuntimeException()
}
