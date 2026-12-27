package com.contamovil.core.database.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseMigrationPendingDetectionInstrumentedTest {

    private lateinit var directory: File
    private lateinit var active: File
    private lateinit var staging: File
    private lateinit var transaction: DatabaseMigrationTransaction

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        directory = File(context.cacheDir, "migration-pending-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        active = File(directory, "contamovil.db").also { it.writeText("base-original") }
        staging = File(directory, "contamovil-staging.db").also { it.writeText("base-candidata") }
        transaction = DatabaseMigrationTransaction(directory)
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun sinMarcadorNiTemporalNoHayRecuperacionPendiente() {
        assertFalse(transaction.hasPendingRecoveryArtifacts())
        assertTrue(active.readText() == "base-original")
        assertTrue(staging.readText() == "base-candidata")
    }

    @Test
    fun marcadorDurableSeDetectaSinInterpretarloNiModificarlo() {
        val marker = File(directory, MARKER_NAME)
        val contents = "registro-dañado-que-debe-conservarse".toByteArray()
        marker.writeBytes(contents)

        assertTrue(transaction.hasPendingRecoveryArtifacts())

        assertTrue(marker.exists())
        assertTrue(contents.contentEquals(marker.readBytes()))
        assertTrue(active.readText() == "base-original")
        assertTrue(staging.readText() == "base-candidata")
    }

    @Test
    fun marcadorTemporalAisladoSeDetectaComoPendienteSinModificarlo() {
        val temporary = File(directory, TEMPORARY_MARKER_NAME)
        val contents = "escritura-interrumpida".toByteArray()
        temporary.writeBytes(contents)

        assertTrue(transaction.hasPendingRecoveryArtifacts())

        assertTrue(temporary.exists())
        assertTrue(contents.contentEquals(temporary.readBytes()))
        assertTrue(active.readText() == "base-original")
        assertTrue(staging.readText() == "base-candidata")
    }

    companion object {
        private const val MARKER_NAME = "contamovil-sqlcipher-migration-v1.properties"
        private const val TEMPORARY_MARKER_NAME = "contamovil-sqlcipher-migration-v1.properties.tmp"
    }
}
