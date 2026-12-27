package com.contamovil.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.MIGRACION_1_2
import com.contamovil.core.database.MIGRACION_2_3
import com.contamovil.core.database.MIGRACION_3_4
import com.contamovil.core.database.MIGRACION_4_5
import com.contamovil.core.database.MIGRACION_5_6
import com.contamovil.core.database.MIGRACION_6_7
import com.contamovil.core.database.MIGRACION_7_8
import com.contamovil.core.database.MIGRACION_8_9
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import com.contamovil.core.database.security.DatabaseEncryptionMigrator
import com.contamovil.core.database.security.DatabaseKeyManager
import com.contamovil.core.database.security.DatabaseMigrationTransaction
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class DatabaseStartupRoomProviderInstrumentedTest {

    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var databaseFile: File

    private val securityDirectory: File
        get() = File(context.noBackupFilesDir, "database-security")

    private val keyAlias = "com.contamovil.database.master.v1"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        clearKeyMaterial()
        databaseName = "startup-room-provider-${System.nanoTime()}.db"
        databaseFile = context.getDatabasePath(databaseName)
        deleteDatabaseFiles(databaseFile)
    }

    @After
    fun tearDown() {
        deleteDatabaseFiles(databaseFile)
        clearKeyMaterial()
    }

    @Test
    fun baseAusenteSeInicializaCifradaConSQLCipher() {
        val database = DatabaseStartupRoomProvider(context, databaseName).open()
        try {
            assertTrue(database.openHelper.writableDatabase.isOpen)
            assertEquals(AppDatabase.VERSION, database.openHelper.writableDatabase.version)
            assertTrue(databaseFile.isFile)
        } finally {
            database.close()
        }

        val header = ByteArray("SQLite format 3\u0000".length)
        databaseFile.inputStream().use { assertEquals(header.size, it.read(header)) }
        assertFalse(header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)))
        assertTrue(File(securityDirectory, "database-key-v1.bin").isFile)
    }

    @Test
    fun baseSQLiteExistenteSeMigraASQLCipherYConservaDatos() = runBlocking {
        val existingDatabase = createRoomDatabase()
        try {
            existingDatabase.cuentaDao().insertar(
                CuentaEntity(
                    codigo = "STARTUP-101",
                    nombre = "Cuenta conservada",
                    tipo = TipoCuenta.ACTIVO
                )
            )
        } finally {
            existingDatabase.close()
        }

        val database = DatabaseStartupRoomProvider(context, databaseName).open()
        try {
            val accounts = database.cuentaDao().listarTodas()
            assertEquals(1, accounts.size)
            assertEquals("STARTUP-101", accounts.single().codigo)
            assertEquals("Cuenta conservada", accounts.single().nombre)
        } finally {
            database.close()
        }
        val header = ByteArray("SQLite format 3\u0000".length)
        databaseFile.inputStream().use { assertEquals(header.size, it.read(header)) }
        assertFalse(header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun recuperaRollbackPendienteAntesDeAbrirRoom() = runBlocking {
        val existingDatabase = createRoomDatabase()
        try {
            existingDatabase.cuentaDao().insertar(
                CuentaEntity(
                    codigo = "ROLLBACK-101",
                    nombre = "Cuenta original",
                    tipo = TipoCuenta.ACTIVO
                )
            )
        } finally {
            existingDatabase.close()
        }
        deleteSidecars(databaseFile)

        val staging = File(databaseFile.parentFile, databaseFile.name + ".staging-test")
        staging.writeText("candidata incompleta")
        val transaction = DatabaseMigrationTransaction(databaseFile.parentFile!!)
        transaction.beginSwap(databaseFile, staging)

        val database = DatabaseStartupRoomProvider(context, databaseName).open()
        try {
            val accounts = database.cuentaDao().listarTodas()
            assertEquals(1, accounts.size)
            assertEquals("ROLLBACK-101", accounts.single().codigo)
            assertFalse(transaction.hasPendingRecoveryArtifacts())
            assertFalse(staging.exists())
        } finally {
            database.close()
        }
    }

    @Test
    fun formatoDesconocidoFallaCerradoYConservaBytes() {
        val original = "archivo-desconocido-no-eliminar".toByteArray()
        databaseFile.writeBytes(original)

        val failure = runCatching {
            DatabaseStartupRoomProvider(context, databaseName).open()
        }.exceptionOrNull()

        assertTrue("El arranque debe detenerse ante un formato desconocido.", failure is IOException)
        assertTrue(original.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun baseSQLCipherValidadaSeAbreConLaClaveLocalExistente() {
        createRoomDatabase().close()
        deleteSidecars(databaseFile)

        val keyManager = DatabaseKeyManager(context)
        val key = keyManager.createDatabaseKey()
        val encrypted = File(databaseFile.parentFile, databaseFile.name + ".encrypted-test")
        try {
            DatabaseEncryptionMigrator().convert(databaseFile, encrypted, key, AppDatabase.VERSION)
        } finally {
            key.fill(0)
        }

        assertTrue(databaseFile.delete())
        assertTrue(encrypted.renameTo(databaseFile))
        val database = DatabaseStartupRoomProvider(context, databaseName).open()
        try {
            assertTrue(database.openHelper.writableDatabase.isOpen)
        } finally {
            database.close()
        }

        assertTrue(File(securityDirectory, "database-key-v1.bin").isFile)
    }

    @Test
    fun claveLocalNoCoincidenteDetieneArranqueYConservaLaBaseCifrada() {
        createRoomDatabase().close()
        val keyManager = DatabaseKeyManager(context)
        val localKey = keyManager.createDatabaseKey()
        val unrelatedKey = ByteArray(32).also(SecureRandom()::nextBytes)
        val encrypted = File(databaseFile.parentFile, databaseFile.name + ".wrong-key-test")
        try {
            DatabaseEncryptionMigrator().convert(
                source = databaseFile,
                destination = encrypted,
                databaseKey = unrelatedKey,
                expectedVersion = AppDatabase.VERSION
            )
        } finally {
            localKey.fill(0)
            unrelatedKey.fill(0)
        }

        assertTrue(databaseFile.delete())
        assertTrue(encrypted.renameTo(databaseFile))
        val original = databaseFile.readBytes()

        val failure = runCatching {
            DatabaseStartupRoomProvider(context, databaseName).open()
        }.exceptionOrNull()

        assertTrue("Una clave local que no abre la base debe detener el arranque.", failure is IOException)
        assertTrue("La base cifrada debe conservar todos sus bytes.", original.contentEquals(databaseFile.readBytes()))
        assertTrue("El archivo de clave no debe eliminarse ante una discrepancia.", File(securityDirectory, "database-key-v1.bin").isFile)
    }

    private fun createRoomDatabase(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(
                MIGRACION_1_2,
                MIGRACION_2_3,
                MIGRACION_3_4,
                MIGRACION_4_5,
                MIGRACION_5_6,
                MIGRACION_6_7,
                MIGRACION_7_8,
                MIGRACION_8_9
            )
            .build()
            .also { it.openHelper.writableDatabase }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        deleteSidecars(file)
    }

    private fun deleteSidecars(file: File) {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            File(file.absolutePath + suffix).delete()
        }
    }

    private fun clearKeyMaterial() {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (store.containsAlias(keyAlias)) store.deleteEntry(keyAlias)
        if (securityDirectory.exists()) securityDirectory.deleteRecursively()
    }
}
