package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseStartupRecoveryIntegrationInstrumentedTest {

    private lateinit var directory: File
    private lateinit var databaseFile: File
    private lateinit var stagingFile: File
    private lateinit var transaction: DatabaseMigrationTransaction
    private lateinit var flow: DatabaseStartupFlow

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        directory = File(context.cacheDir, "startup-recovery-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        databaseFile = File(directory, "contamovil.db")
        stagingFile = File(directory, "contamovil-staging.db")
        transaction = DatabaseMigrationTransaction(directory)
        flow = DatabaseStartupFlow(DatabaseStartupInspector(context))
        createSQLiteDatabase(databaseFile)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun evaluacionDetectaTransaccionPendienteSinEjecutarRecuperacion() {
        stagingFile.writeText("candidata-cifrada")
        transaction.beginSwap(databaseFile, stagingFile)
        val marker = File(directory, MARKER_NAME)
        val backup = File(directory, databaseFile.name + BACKUP_SUFFIX)
        val markerBytes = marker.readBytes()
        val backupBytes = backup.readBytes()
        val activeBytes = databaseFile.readBytes()

        val result = flow.assess(databaseFile)

        assertEquals(DatabaseStartupAction.RECOVER_PENDING_ROLLBACK, result.decision.action)
        assertTrue(marker.exists())
        assertTrue(markerBytes.contentEquals(marker.readBytes()))
        assertTrue(backup.exists())
        assertTrue(backupBytes.contentEquals(backup.readBytes()))
        assertTrue(activeBytes.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun recuperacionIntegradaRestauraSQLiteYDespuesInspeccionaRoom() {
        stagingFile.writeText("candidata-cifrada")
        transaction.beginSwap(databaseFile, stagingFile)

        val result = flow.recoverAndAssess(databaseFile)

        assertEquals(
            DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
            result.decision.action
        )
        assertEquals(DatabaseFileState.SQLITE_PLAINTEXT, result.inspection?.snapshot?.database)
        assertTrue(databaseFile.isFile)
        assertFalse(stagingFile.exists())
        assertFalse(File(directory, databaseFile.name + BACKUP_SUFFIX).exists())
        assertFalse(File(directory, MARKER_NAME).exists())
        assertFalse(File(directory, TEMPORARY_MARKER_NAME).exists())
    }

    @Test
    fun copiaRollbackHuerfanaFallaCerradoYSeConserva() {
        val orphan = File(directory, databaseFile.name + BACKUP_SUFFIX)
        val original = "rollback-sin-marcador".toByteArray()
        orphan.writeBytes(original)
        val databaseBytes = databaseFile.readBytes()

        var failure: IOException? = null
        try {
            flow.recoverAndAssess(databaseFile)
        } catch (exception: IOException) {
            failure = exception
        }

        assertTrue("La copia huérfana debe detener el flujo.", failure != null)
        assertTrue(orphan.exists())
        assertTrue(original.contentEquals(orphan.readBytes()))
        assertTrue(databaseBytes.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun marcadorTemporalAisladoFallaCerradoYSeConserva() {
        val temporary = File(directory, TEMPORARY_MARKER_NAME)
        val original = "marcador-temporal-interrumpido".toByteArray()
        temporary.writeBytes(original)
        val databaseBytes = databaseFile.readBytes()

        var failure: IOException? = null
        try {
            flow.recoverAndAssess(databaseFile)
        } catch (exception: IOException) {
            failure = exception
        }

        assertTrue("El marcador temporal aislado debe detener el flujo.", failure != null)
        assertTrue(temporary.exists())
        assertTrue(original.contentEquals(temporary.readBytes()))
        assertTrue(databaseBytes.contentEquals(databaseFile.readBytes()))
    }

    private fun createSQLiteDatabase(file: File) {
        val database = FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null)
        database.use {
            // Estas PRAGMA devuelven filas; Android requiere rawQuery en lugar de execSQL.
            it.rawQuery("PRAGMA journal_mode=DELETE", null).use { cursor ->
                while (cursor.moveToNext()) {
                    // Consumir el resultado para completar el cambio de journal mode.
                }
            }
            it.execSQL("CREATE TABLE prueba (id INTEGER PRIMARY KEY, valor TEXT NOT NULL)")
            it.execSQL("INSERT INTO prueba (id, valor) VALUES (1, 'dato-original')")
            it.version = 9
            it.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor ->
                while (cursor.moveToNext()) {
                    // Consumir el resultado del checkpoint antes de cerrar la base.
                }
            }
        }

        // La fixture ya está cerrada: retirar únicamente sidecars de esta DB temporal
        // para que beginSwap pruebe el escenario real de archivos completamente cerrados.
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(file.absolutePath + suffix)
            if (sidecar.exists()) {
                assertTrue("No se pudo limpiar el sidecar temporal ${sidecar.name}", sidecar.delete())
            }
        }
    }

    companion object {
        private const val MARKER_NAME = "contamovil-sqlcipher-migration-v1.properties"
        private const val TEMPORARY_MARKER_NAME = "contamovil-sqlcipher-migration-v1.properties.tmp"
        private const val BACKUP_SUFFIX = ".sqlcipher-rollback"
    }
}
