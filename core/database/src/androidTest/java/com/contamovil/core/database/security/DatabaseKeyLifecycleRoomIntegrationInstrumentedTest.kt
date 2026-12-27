package com.contamovil.core.database.security

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import java.io.File
import java.io.IOException
import java.security.KeyStore
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba el ciclo completo con una clave real protegida por Android Keystore:
 * Room SQLite -> clave persistida -> SQLCipher -> Room SQLCipher tras reinicio.
 *
 * Solo utiliza una base temporal del test. No toca AppDatabase.NOMBRE ni
 * conecta el flujo cifrado con DatabaseModule.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseKeyLifecycleRoomIntegrationInstrumentedTest {

    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var databaseFile: File
    private lateinit var securityDirectory: File
    private val keyAlias = "com.contamovil.database.master.v1"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "managed-room-sqlcipher-${System.nanoTime()}.db"
        databaseFile = context.getDatabasePath(databaseName)
        securityDirectory = File(context.noBackupFilesDir, "database-security")
        clearKeyMaterial()
        deleteDatabaseFiles()
        System.loadLibrary("sqlcipher")
    }

    @After
    fun tearDown() {
        deleteDatabaseFiles()
        clearKeyMaterial()
    }

    @Test
    fun roomConservaDatosConClaveKeystoreTrasMigracionYReinicio() = runBlocking {
        val insertedId = createPlaintextRoomDatabase()
        val manager = DatabaseKeyManager(context)
        val originalKey = manager.createDatabaseKey()

        // Simula el cierre del proceso después de escribir el temporal,
        // pero antes de promoverlo al archivo definitivo.
        val keyFile = File(securityDirectory, "database-key-v1.bin")
        val temporaryFile = File(securityDirectory, "database-key-v1.tmp")
        assertTrue(keyFile.renameTo(temporaryFile))

        val recoveredAfterInterruptedCreation =
            manager.recoverInterruptedCreation(databaseFile)
                ?: throw AssertionError("No se recuperó el archivo temporal de clave.")
        assertArrayEquals(originalKey, recoveredAfterInterruptedCreation)

        DatabaseEncryptionMigrationOrchestrator().migrate(
            active = databaseFile,
            databaseKey = recoveredAfterInterruptedCreation,
            expectedVersion = AppDatabase.VERSION
        )
        recoveredAfterInterruptedCreation.fill(0)
        originalKey.fill(0)

        assertEncryptedHeader(databaseFile)

        // Una instancia nueva simula el proceso posterior a un reinicio.
        val keyAfterRestart = DatabaseKeyManager(context).readDatabaseKey()
            ?: throw AssertionError("La clave protegida no se recuperó tras reiniciar.")

        try {
            assertRoomCanReadEncryptedDatabase(
                insertedId = insertedId,
                expectedName = "Cuenta conservada tras migración",
                databaseKey = keyAfterRestart
            )

            // Cerrar y abrir otra vez comprueba persistencia real, no solo la primera apertura.
            val keyForSecondOpen = DatabaseKeyManager(context).readDatabaseKey()
                ?: throw AssertionError("La clave no sobrevivió a la segunda apertura.")
            try {
                assertRoomCanReadEncryptedDatabase(
                    insertedId = insertedId,
                    expectedName = "Cuenta conservada tras migración",
                    databaseKey = keyForSecondOpen
                )
            } finally {
                keyForSecondOpen.fill(0)
            }
        } finally {
            keyAfterRestart.fill(0)
        }
    }

    @Test
    fun migracionInterrumpidaConservaClaveYPermiteReintentarConRoom() = runBlocking {
        val insertedId = createPlaintextRoomDatabase()
        val manager = DatabaseKeyManager(context)
        val originalKey = manager.createDatabaseKey()

        val interruptedOrchestrator = DatabaseEncryptionMigrationOrchestrator(
            transactionFactory = { directory ->
                DatabaseMigrationTransaction(directory) { checkpoint ->
                    if (checkpoint == DatabaseMigrationCheckpoint.STAGING_INSTALLED) {
                        throw SimulatedInterruption()
                    }
                }
            }
        )

        assertIOException {
            interruptedOrchestrator.migrate(
                active = databaseFile,
                databaseKey = originalKey,
                expectedVersion = AppDatabase.VERSION
            )
        }

        assertTrue("La base debe volver a ser SQLite", hasPlaintextHeader(databaseFile))
        assertFalse("No debe quedar staging", stagingFile().exists())
        assertFalse("No debe quedar rollback", rollbackFile().exists())
        assertFalse("No debe quedar marcador de migración", migrationMarker().exists())

        val keyAfterFailure = DatabaseKeyManager(context).readDatabaseKey()
            ?: throw AssertionError("La interrupción no debe perder la clave protegida.")

        try {
            val assessment = DatabaseStartupFlow(
                inspector = DatabaseStartupInspector(context)
            ).assess(databaseFile)

            assertEquals(
                "La base SQLite válida con clave autenticada debe poder reanudar la migración",
                DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
                assessment.decision.action
            )

            DatabaseEncryptionMigrationOrchestrator().migrate(
                active = databaseFile,
                databaseKey = keyAfterFailure,
                expectedVersion = AppDatabase.VERSION
            )
            assertEncryptedHeader(databaseFile)

            val keyForFinalOpen = DatabaseKeyManager(context).readDatabaseKey()
                ?: throw AssertionError("No se pudo recuperar la clave tras el reintento.")
            try {
                assertRoomCanReadEncryptedDatabase(
                    insertedId = insertedId,
                    expectedName = "Cuenta conservada tras migración",
                    databaseKey = keyForFinalOpen
                )
            } finally {
                keyForFinalOpen.fill(0)
            }
        } finally {
            keyAfterFailure.fill(0)
            originalKey.fill(0)
        }
    }

    private suspend fun createPlaintextRoomDatabase(): Long {
        val database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()

        return try {
            database.cuentaDao().insertar(
                CuentaEntity(
                    codigo = "K-901",
                    nombre = "Cuenta conservada tras migración",
                    tipo = TipoCuenta.ACTIVO
                )
            )
        } finally {
            database.close()
        }
    }

    private suspend fun assertRoomCanReadEncryptedDatabase(
        insertedId: Long,
        expectedName: String,
        databaseKey: ByteArray
    ) {
        val passphrase = databaseKey.toHex().toByteArray(Charsets.UTF_8)
        val database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()

        try {
            val recovered = database.cuentaDao().obtener(insertedId)
            assertEquals(expectedName, recovered?.nombre)

            val sqlDatabase = database.openHelper.writableDatabase
            sqlDatabase.query("PRAGMA user_version").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(AppDatabase.VERSION, cursor.getInt(0))
            }
            sqlDatabase.query("PRAGMA integrity_check").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0))
            }
            sqlDatabase.query("PRAGMA foreign_key_check").use { cursor ->
                assertFalse("No debe haber errores de claves foráneas", cursor.moveToFirst())
            }
        } finally {
            database.close()
            passphrase.fill(0)
        }
    }

    private fun assertEncryptedHeader(file: File) {
        val plaintextHeader = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val actual = ByteArray(plaintextHeader.size)
        file.inputStream().use { input ->
            assertEquals(actual.size, input.read(actual))
        }
        assertFalse(
            "La base migrada no debe conservar la cabecera SQLite en claro",
            actual.contentEquals(plaintextHeader)
        )
    }

    private fun hasPlaintextHeader(file: File): Boolean {
        if (!file.isFile || file.length() == 0L) return false
        val expected = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        val actual = ByteArray(expected.size)
        file.inputStream().use { input ->
            return input.read(actual) == actual.size && actual.contentEquals(expected)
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

    private fun stagingFile() = File(databaseFile.parentFile, databaseFile.name + ".sqlcipher-staging")
    private fun rollbackFile() = File(databaseFile.parentFile, databaseFile.name + ".sqlcipher-rollback")
    private fun migrationMarker() = File(databaseFile.parentFile, "contamovil-sqlcipher-migration-v1.properties")

    private fun deleteDatabaseFiles() {
        context.deleteDatabase(databaseName)
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            File(databaseFile.absolutePath + suffix).delete()
        }
    }

    private fun clearKeyMaterial() {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(keyAlias)) keyStore.deleteEntry(keyAlias)
        File(securityDirectory, "database-key-v1.bin").delete()
        File(securityDirectory, "database-key-v1.tmp").delete()
    }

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
