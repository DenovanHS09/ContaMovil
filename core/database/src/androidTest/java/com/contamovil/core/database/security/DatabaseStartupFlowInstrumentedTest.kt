package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseStartupFlowInstrumentedTest {

    private lateinit var context: Context
    private lateinit var databaseFile: File
    private lateinit var flow: DatabaseStartupFlow

    @Before
    fun preparar() {
        context = ApplicationProvider.getApplicationContext()
        databaseFile = File(context.cacheDir, "startup-flow-test.db")
        eliminar(databaseFile)
        flow = DatabaseStartupFlow(
            inspector = DatabaseStartupInspector(context),
            rollbackPendingProvider = { _ -> false }
        )
    }

    @Test
    fun baseAusenteYClaveAusentePermiteInicializacionControlada() {
        val result = flow.assess(databaseFile)

        assertEquals(
            DatabaseStartupAction.INITIALIZE_NEW_DATABASE,
            result.decision.action
        )
        assertEquals(DatabaseFileState.ABSENT, result.inspection?.snapshot?.database)
        assertFalse(databaseFile.exists())
    }

    @Test
    fun sqliteValidoSeInspeccionaYPreparaSinModificarBytes() {
        crearBaseSQLite(databaseFile)
        val original = databaseFile.readBytes()

        val result = flow.assess(databaseFile)

        assertEquals(
            DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
            result.decision.action
        )
        assertEquals(DatabaseFileState.SQLITE_PLAINTEXT, result.inspection?.snapshot?.database)
        assertTrue(original.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun archivoVacioSeDetieneYSeConserva() {
        databaseFile.writeBytes(byteArrayOf())
        val result = flow.assess(databaseFile)

        assertEquals(
            DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
            result.decision.action
        )
        assertEquals(DatabaseFileState.EMPTY, result.inspection?.snapshot?.database)
        assertTrue(databaseFile.exists())
        assertEquals(0L, databaseFile.length())
    }

    @Test
    fun rollbackPendienteTienePrioridadYOmiteLaInspeccion() {
        val contenido = "archivo-en-sustitucion".toByteArray()
        databaseFile.writeBytes(contenido)
        val startupFlow = DatabaseStartupFlow(
            inspector = DatabaseStartupInspector(context),
            rollbackPendingProvider = { _ -> true }
        )

        val result = startupFlow.assess(databaseFile)

        assertEquals(
            DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
            result.decision.action
        )
        assertNull(result.inspection)
        assertTrue(contenido.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun errorAlConsultarRollbackFallaCerradoSinInspeccionar() {
        val contenido = "no-tocar".toByteArray()
        databaseFile.writeBytes(contenido)
        val startupFlow = DatabaseStartupFlow(
            inspector = DatabaseStartupInspector(context),
            rollbackPendingProvider = { _ -> throw IllegalStateException("preferencias no disponibles") }
        )

        var failure: IOException? = null
        try {
            startupFlow.assess(databaseFile)
        } catch (exception: IOException) {
            failure = exception
        }

        assertTrue("El flujo debe detenerse ante un estado de rollback indeterminado.", failure != null)
        assertTrue(contenido.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun formatoDesconocidoSeDetieneSinEliminarElArchivo() {
        val contenido = "formato-desconocido".toByteArray()
        databaseFile.writeBytes(contenido)

        val result = flow.assess(databaseFile)

        assertEquals(
            DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
            result.decision.action
        )
        assertEquals(DatabaseFileState.UNKNOWN, result.inspection?.snapshot?.database)
        assertTrue(contenido.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun temporalDeClaveSeConservaYBloqueaPreparacionDeSQLite() {
        crearBaseSQLite(databaseFile)
        val databaseBytes = databaseFile.readBytes()
        val keyTemporaryFile = File(
            context.noBackupFilesDir,
            "database-security/database-key-v1.tmp"
        )
        val keyTemporaryBytes = "clave-pendiente-no-promover".toByteArray()
        keyTemporaryFile.parentFile?.mkdirs()
        keyTemporaryFile.writeBytes(keyTemporaryBytes)

        try {
            val result = flow.assess(databaseFile)

            assertEquals(
                DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
                result.decision.action
            )
            assertEquals(DatabaseKeyState.UNAVAILABLE, result.inspection?.snapshot?.key)
            assertTrue(databaseBytes.contentEquals(databaseFile.readBytes()))
            assertTrue(keyTemporaryFile.exists())
            assertTrue(keyTemporaryBytes.contentEquals(keyTemporaryFile.readBytes()))
        } finally {
            keyTemporaryFile.delete()
        }
    }

    private fun crearBaseSQLite(file: File) {
        val database = FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null)
        database.use {
            it.execSQL("CREATE TABLE prueba (id INTEGER PRIMARY KEY, valor TEXT NOT NULL)")
            it.execSQL("INSERT INTO prueba (id, valor) VALUES (1, 'dato')")
            it.version = 9
        }
    }

    private fun eliminar(file: File) {
        file.delete()
        File(file.absolutePath + "-wal").delete()
        File(file.absolutePath + "-shm").delete()
        File(file.absolutePath + "-journal").delete()
    }
}
