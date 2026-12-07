package com.contamovil.core.database.security

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import java.io.File
import java.io.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTransactionInstrumentedTest {

    private lateinit var context: Context
    private lateinit var directory: File
    private lateinit var active: File
    private lateinit var staging: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        directory = File(context.cacheDir, "migration-transaction-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        active = File(directory, "contamovil.db")
        staging = File(directory, "contamovil-staging.db")
        active.writeBytes(ORIGINAL)
        staging.writeBytes(CANDIDATE)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun swapYConfirmacionRetiranRollbackSoloAlFinal() {
        val transaction = DatabaseMigrationTransaction(directory)

        transaction.beginSwap(active, staging)

        assertTrue(active.exists())
        assertTrue(backup().exists())
        assertFalse(staging.exists())
        assertTrue(active.readBytes().contentEquals(CANDIDATE))
        assertTrue(backup().readBytes().contentEquals(ORIGINAL))

        transaction.commit(active)

        assertTrue(active.readBytes().contentEquals(CANDIDATE))
        assertFalse(backup().exists())
        assertFalse(marker().exists())
    }

    @Test
    fun interrupcionesEnCadaFronteraRecuperanElOriginal() {
        val interruptionPoints = listOf(
            DatabaseMigrationCheckpoint.MARKER_PREPARED,
            DatabaseMigrationCheckpoint.ORIGINAL_MOVED_TO_ROLLBACK,
            DatabaseMigrationCheckpoint.BACKUP_STATE_RECORDED,
            DatabaseMigrationCheckpoint.STAGING_MOVED_TO_ACTIVE,
            DatabaseMigrationCheckpoint.STAGING_INSTALLED
        )

        for (point in interruptionPoints) {
            resetFiles()
            val interrupted = DatabaseMigrationTransaction(directory) {
                if (it == point) throw SimulatedInterruption()
            }

            try {
                interrupted.beginSwap(active, staging)
                throw AssertionError("Se esperaba una interrupción en $point")
            } catch (_: SimulatedInterruption) {
                // Simula que el proceso murió: la recuperación usa otra instancia.
            }

            val result = DatabaseMigrationTransaction(directory).recover()
            assertEquals(
                "Punto de interrupción: $point",
                DatabaseMigrationRecovery.ROLLED_BACK,
                result
            )
            assertTrue("El original debe quedar activo: $point", active.isFile)
            assertTrue("Los bytes originales deben conservarse: $point",
                active.readBytes().contentEquals(ORIGINAL))
            assertFalse("No debe quedar rollback: $point", backup().exists())
            assertFalse("No debe quedar marcador: $point", marker().exists())
        }
    }

    @Test
    fun interrupcionTrasRegistrarCommitConservaLaBaseNueva() {
        val transaction = DatabaseMigrationTransaction(directory)
        transaction.beginSwap(active, staging)

        val interruptedCommit = DatabaseMigrationTransaction(directory) {
            if (it == DatabaseMigrationCheckpoint.COMMIT_RECORDED) {
                throw SimulatedInterruption()
            }
        }

        try {
            interruptedCommit.commit(active)
            throw AssertionError("Se esperaba una interrupción después del commit durable")
        } catch (_: SimulatedInterruption) {
            // El marcador COMMITTED ya es durable.
        }

        assertEquals(
            DatabaseMigrationRecovery.COMMIT_FINALIZED,
            DatabaseMigrationTransaction(directory).recover()
        )
        assertTrue(active.readBytes().contentEquals(CANDIDATE))
        assertFalse(backup().exists())
        assertFalse(marker().exists())
    }

    @Test
    fun interrupcionDuranteRollbackPuedeReintentarseSinPerderElOriginal() {
        val transaction = DatabaseMigrationTransaction(directory)
        transaction.beginSwap(active, staging)

        val interruptedRecovery = DatabaseMigrationTransaction(directory) {
            if (it == DatabaseMigrationCheckpoint.ACTIVE_MOVED_BACK_TO_STAGING) {
                throw SimulatedInterruption()
            }
        }

        try {
            interruptedRecovery.recover()
            throw AssertionError("Se esperaba una interrupción durante rollback")
        } catch (_: SimulatedInterruption) {
            // El marcador ROLLBACK_PENDING permite continuar.
        }

        assertEquals(
            DatabaseMigrationRecovery.ROLLED_BACK,
            DatabaseMigrationTransaction(directory).recover()
        )
        assertTrue(active.readBytes().contentEquals(ORIGINAL))
        assertFalse(backup().exists())
        assertFalse(marker().exists())
    }

    @Test
    fun noIniciaSwapSiHaySidecarWal() {
        val wal = File(active.absolutePath + "-wal")
        wal.writeBytes(byteArrayOf(1, 2, 3))

        assertIOException {
            DatabaseMigrationTransaction(directory).beginSwap(active, staging)
        }

        assertTrue(active.readBytes().contentEquals(ORIGINAL))
        assertTrue(staging.readBytes().contentEquals(CANDIDATE))
        assertFalse(backup().exists())
        assertFalse(marker().exists())
    }

    @Test
    fun noSobrescribeRollbackExistente() {
        backup().writeBytes(PROTECTED)

        assertIOException {
            DatabaseMigrationTransaction(directory).beginSwap(active, staging)
        }

        assertTrue(active.readBytes().contentEquals(ORIGINAL))
        assertTrue(staging.readBytes().contentEquals(CANDIDATE))
        assertTrue(backup().readBytes().contentEquals(PROTECTED))
        assertFalse(marker().exists())
    }

    @Test
    fun marcadorDañadoNoModificaNingunArchivoDeDatos() {
        marker().writeText("format=desconocido\nstate=STAGING_INSTALLED\n")

        assertIOException {
            DatabaseMigrationTransaction(directory).recover()
        }

        assertTrue(active.readBytes().contentEquals(ORIGINAL))
        assertTrue(staging.readBytes().contentEquals(CANDIDATE))
        assertFalse(backup().exists())
        assertTrue(marker().exists())
    }

    @Test
    fun sinMarcadorNoRealizaCambios() {
        assertEquals(
            DatabaseMigrationRecovery.NO_PENDING_TRANSACTION,
            DatabaseMigrationTransaction(directory).recover()
        )
        assertTrue(active.readBytes().contentEquals(ORIGINAL))
        assertTrue(staging.readBytes().contentEquals(CANDIDATE))
    }


    @Test
    fun marcadorTemporalSinRegistroDurableFallaCerradoYConservaArchivos() {
        val temporaryMarker = File(directory, "contamovil-sqlcipher-migration-v1.properties.tmp")
        val temporaryContents = "registro-temporal-incompleto".toByteArray()
        temporaryMarker.writeBytes(temporaryContents)

        assertIOException {
            DatabaseMigrationTransaction(directory).recover()
        }

        assertTrue("El activo debe permanecer intacto", active.readBytes().contentEquals(ORIGINAL))
        assertTrue("El staging debe permanecer intacto", staging.readBytes().contentEquals(CANDIDATE))
        assertFalse("No debe crearse rollback", backup().exists())
        assertTrue("El marcador temporal debe conservarse para diagnóstico", temporaryMarker.exists())
        assertTrue(temporaryContents.contentEquals(temporaryMarker.readBytes()))
    }

    @Test
    fun interrupcionesDuranteRollbackPermitenReintentarEnCadaFrontera() {
        val interruptionPoints = listOf(
            DatabaseMigrationCheckpoint.ROLLBACK_RECORDED,
            DatabaseMigrationCheckpoint.ROLLBACK_RESTORED
        )

        for (point in interruptionPoints) {
            resetFiles()
            DatabaseMigrationTransaction(directory).beginSwap(active, staging)

            val interruptedRecovery = DatabaseMigrationTransaction(directory) {
                if (it == point) throw SimulatedInterruption()
            }

            try {
                interruptedRecovery.recover()
                throw AssertionError("Se esperaba una interrupción en $point")
            } catch (_: SimulatedInterruption) {
                // Simula que el proceso terminó durante la recuperación.
            }

            assertEquals(
                "El estado debe poder recuperarse después de $point",
                DatabaseMigrationRecovery.ROLLED_BACK,
                DatabaseMigrationTransaction(directory).recover()
            )
            assertTrue("El original debe quedar activo: $point", active.readBytes().contentEquals(ORIGINAL))
            assertFalse("No debe quedar rollback: $point", backup().exists())
            assertFalse("No debe quedar staging: $point", staging.exists())
            assertFalse("No debe quedar marcador: $point", marker().exists())
        }
    }

    private fun resetFiles() {
        directory.deleteRecursively()
        assertTrue(directory.mkdirs())
        active = File(directory, "contamovil.db").also { it.writeBytes(ORIGINAL) }
        staging = File(directory, "contamovil-staging.db").also { it.writeBytes(CANDIDATE) }
    }

    private fun backup() = File(directory, "contamovil.db.sqlcipher-rollback")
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

    companion object {
        private val ORIGINAL = "DATABASE-ORIGINAL".toByteArray()
        private val CANDIDATE = "DATABASE-CANDIDATE".toByteArray()
        private val PROTECTED = "ROLLBACK-PROTECTED".toByteArray()
    }
}
