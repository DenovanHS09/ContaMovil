package com.contamovil.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import com.contamovil.core.database.security.DatabaseEncryptionMigrationOrchestrator
import com.contamovil.core.database.security.DatabaseMigrationCheckpoint
import com.contamovil.core.database.security.DatabaseMigrationTransaction
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

/**
 * Pruebas integrales SQLite -> SQLCipher -> Room.
 * Todas las bases y claves son temporales; no se conecta con Hilt ni con
 * la base activa de ContaMovil.
 */
@RunWith(AndroidJUnit4::class)
class SqlCipherEndToEndMigrationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val migrations
        get() = arrayOf(
            MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5,
            MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8, MIGRACION_8_9
        )

    private fun newKey(seed: Int): ByteArray =
        ByteArray(32) { index -> (seed + index + 1).toByte() }

    private fun ByteArray.toSqlCipherPassphrase(): ByteArray {
        val alphabet = "0123456789ABCDEF"
        return buildString(size * 2) {
            for (byte in this@toSqlCipherPassphrase) {
                val value = byte.toInt() and 0xFF
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0F])
            }
        }.toByteArray(Charsets.UTF_8)
    }

    private fun createPlaintextRoom(file: File): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
            .addMigrations(*migrations)
            .allowMainThreadQueries()
            .build()

    private fun openEncryptedRoom(file: File, key: ByteArray): Pair<AppDatabase, ByteArray> {
        System.loadLibrary("sqlcipher")
        val passphrase = key.toSqlCipherPassphrase()
        val factory: SupportSQLiteOpenHelper.Factory = SupportOpenHelperFactory(passphrase)
        val database = Room.databaseBuilder(context, AppDatabase::class.java, file.absolutePath)
            .openHelperFactory(factory)
            .addMigrations(*migrations)
            .allowMainThreadQueries()
            .build()
        return database to passphrase
    }

    private fun createSandbox(label: String): File {
        val directory = File(context.cacheDir, "sqlcipher-e2e-$label")
        directory.deleteRecursively()
        check(directory.mkdirs())
        return directory
    }

    private fun insertSampleAccount(database: AppDatabase) = runBlocking {
        database.cuentaDao().insertar(
            CuentaEntity(
                codigo = "E2E-101",
                nombre = "Cuenta de prueba integral",
                tipo = TipoCuenta.ACTIVO
            )
        )
    }

    private fun sha256(file: File): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes())

    @Test
    fun migracionCompletaConservaDatosYRoomAbreLaBaseCifrada() {
        val directory = createSandbox("success")
        val active = File(directory, "contamovil-test.db")
        val key = newKey(17)
        try {
            val plaintextRoom = createPlaintextRoom(active)
            try {
                insertSampleAccount(plaintextRoom)
            } finally {
                plaintextRoom.close()
            }
            assertTrue(active.isFile)

            DatabaseEncryptionMigrationOrchestrator().migrate(
                active = active,
                databaseKey = key,
                expectedVersion = AppDatabase.VERSION
            )

            assertTrue("El archivo activo debe existir", active.isFile)
            val header = ByteArray(16)
            active.inputStream().use { assertEquals(16, it.read(header)) }
            assertFalse(
                "La cabecera SQLite en claro debe desaparecer",
                header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
            )

            val (encryptedRoom, passphrase) = openEncryptedRoom(active, key)
            try {
                val accounts = runBlocking { encryptedRoom.cuentaDao().listarTodas() }
                assertEquals(1, accounts.size)
                assertEquals("E2E-101", accounts.single().codigo)
                assertEquals("Cuenta de prueba integral", accounts.single().nombre)
            } finally {
                encryptedRoom.close()
                passphrase.fill(0)
            }

            assertFalse(File(directory, "contamovil-test.db.sqlcipher-rollback").exists())
            assertFalse(File(directory, "contamovil-sqlcipher-migration-v1.properties").exists())
        } finally {
            key.fill(0)
            directory.deleteRecursively()
        }
    }

    @Test
    fun falloTrasInstalarStagingRestauraLaBaseSQLiteOriginal() {
        val directory = createSandbox("rollback")
        val active = File(directory, "contamovil-test.db")
        val key = newKey(37)
        try {
            val plaintextRoom = createPlaintextRoom(active)
            try {
                insertSampleAccount(plaintextRoom)
            } finally {
                plaintextRoom.close()
            }
            val originalDigest = sha256(active)
            var failureInjected = false

            val orchestrator = DatabaseEncryptionMigrationOrchestrator(
                transactionFactory = { transactionDirectory ->
                    DatabaseMigrationTransaction(transactionDirectory) { checkpoint ->
                        if (checkpoint == DatabaseMigrationCheckpoint.STAGING_INSTALLED && !failureInjected) {
                            failureInjected = true
                            throw IllegalStateException("Fallo controlado de prueba")
                        }
                    }
                }
            )

            val result = runCatching {
                orchestrator.migrate(active, key, AppDatabase.VERSION)
            }

            assertTrue("La prueba debe inyectar el fallo", failureInjected)
            assertTrue("La migración debe informar el fallo", result.isFailure)
            assertTrue("La base original debe restaurarse", active.isFile)
            assertTrue(
                "El contenido original debe permanecer idéntico",
                originalDigest.contentEquals(sha256(active))
            )

            val restoredRoom = createPlaintextRoom(active)
            try {
                val accounts = runBlocking { restoredRoom.cuentaDao().listarTodas() }
                assertEquals(1, accounts.size)
                assertEquals("E2E-101", accounts.single().codigo)
                assertEquals("Cuenta de prueba integral", accounts.single().nombre)
            } finally {
                restoredRoom.close()
            }

            assertFalse(File(directory, "contamovil-test.db.sqlcipher-rollback").exists())
            assertFalse(File(directory, "contamovil-test.db.sqlcipher-staging").exists())
            assertFalse(File(directory, "contamovil-sqlcipher-migration-v1.properties").exists())
        } finally {
            key.fill(0)
            directory.deleteRecursively()
        }
    }
}
