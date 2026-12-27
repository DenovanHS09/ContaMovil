package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.AppDatabase
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseStartupInspectorInstrumentedTest {

    private lateinit var context: Context
    private lateinit var inspector: DatabaseStartupInspector
    private lateinit var keyManager: DatabaseKeyManager

    private val databaseFile: File
        get() = File(context.cacheDir, "startup-inspector-test.db")

    private val encryptedFile: File
        get() = File(context.cacheDir, "startup-inspector-encrypted.db")

    private val securityDirectory: File
        get() = File(context.noBackupFilesDir, "database-security")

    private val keyFile: File
        get() = File(securityDirectory, "database-key-v1.bin")

    private val temporaryKeyFile: File
        get() = File(securityDirectory, "database-key-v1.tmp")

    private val keyAlias = "com.contamovil.database.master.v1"
    private val migrator = DatabaseEncryptionMigrator()

    @Before
    fun preparar() {
        context = ApplicationProvider.getApplicationContext()
        limpiar()
        keyManager = DatabaseKeyManager(context)
        inspector = DatabaseStartupInspector(context, keyManager)
    }

    @After
    fun limpiarDespues() {
        limpiar()
    }

    @Test
    fun baseAusenteYClaveAusenteSeIdentificanSinCrearArchivos() {
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseFileState.ABSENT, result.snapshot.database)
        assertEquals(DatabaseKeyState.ABSENT, result.snapshot.key)
        assertFalse(databaseFile.exists())
        assertFalse(keyFile.exists())
    }

    @Test
    fun archivoVacioSeClasificaComoVacio() {
        databaseFile.writeBytes(byteArrayOf())
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseFileState.EMPTY, result.snapshot.database)
        assertEquals(DatabaseKeyState.ABSENT, result.snapshot.key)
        assertTrue(databaseFile.exists())
        assertEquals(0L, databaseFile.length())
    }

    @Test
    fun sqliteValidoSeIdentificaEnSoloLecturaYConservaBytes() {
        crearBaseSQLite(databaseFile)
        val original = databaseFile.readBytes()
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseFileState.SQLITE_PLAINTEXT, result.snapshot.database)
        assertEquals(DatabaseKeyState.ABSENT, result.snapshot.key)
        assertTrue(original.contentEquals(databaseFile.readBytes()))
    }

    @Test
    fun sqliteConTodasLasVersionesRoomAnterioresSoportadasSeIdentifica() {
        for (version in 1 until AppDatabaseVersion.CURRENT) {
            val legacyFile = File(context.cacheDir, "startup-inspector-v$version.db")
            eliminarArchivos(legacyFile)
            try {
                crearBaseSQLite(legacyFile, version)
                val result = inspector.inspect(legacyFile)
                assertEquals(
                    "La versión Room $version debe seguir siendo reconocible para migrarla.",
                    DatabaseFileState.SQLITE_PLAINTEXT,
                    result.snapshot.database
                )
            } finally {
                eliminarArchivos(legacyFile)
            }
        }
    }

    @Test
    fun sqliteConVersionPosteriorNoCompatibleSeClasificaComoDesconocido() {
        crearBaseSQLite(databaseFile, AppDatabaseVersion.CURRENT + 1)
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseFileState.UNKNOWN, result.snapshot.database)
        assertTrue(databaseFile.exists())
    }

    @Test
    fun sqlCipherConVersionRoomAnteriorSoportadaSeIdentifica() {
        crearBaseSQLite(databaseFile, 4)
        val key = keyManager.createDatabaseKey()
        try {
            migrator.convert(databaseFile, encryptedFile, key, 4)
            val result = inspector.inspect(encryptedFile)
            assertEquals(DatabaseFileState.SQLCIPHER, result.snapshot.database)
            assertEquals(DatabaseKeyState.AVAILABLE, result.snapshot.key)
        } finally {
            key.fill(0)
        }
    }

    @Test
    fun archivoConCabeceraSqlitePeroContenidoInvalidoEsDesconocido() {
        databaseFile.writeBytes(
            "SQLite format 3\u0000contenido-invalido".toByteArray(Charsets.US_ASCII)
        )
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseFileState.UNKNOWN, result.snapshot.database)
        assertEquals(DatabaseKeyState.ABSENT, result.snapshot.key)
    }

    @Test
    fun baseSqlCipherSeReconoceSoloConClaveValidaEIntegridadCorrecta() {
        crearBaseSQLite(databaseFile)
        val key = keyManager.createDatabaseKey()
        try {
            migrator.convert(databaseFile, encryptedFile, key, AppDatabase.VERSION)
            val original = encryptedFile.readBytes()
            val result = inspector.inspect(encryptedFile)
            assertEquals(DatabaseFileState.SQLCIPHER, result.snapshot.database)
            assertEquals(DatabaseKeyState.AVAILABLE, result.snapshot.key)
            assertTrue(original.contentEquals(encryptedFile.readBytes()))
        } finally {
            key.fill(0)
        }
    }

    @Test
    fun baseCifradaConClaveLocalIncorrectaPermaneceDesconocida() {
        crearBaseSQLite(databaseFile)
        keyManager.createDatabaseKey()
        migrator.convert(databaseFile, encryptedFile, generarClave(), AppDatabase.VERSION)
        val original = encryptedFile.readBytes()
        val result = inspector.inspect(encryptedFile)
        assertEquals(DatabaseFileState.UNKNOWN, result.snapshot.database)
        assertEquals(DatabaseKeyState.AVAILABLE, result.snapshot.key)
        assertTrue(original.contentEquals(encryptedFile.readBytes()))
    }

    @Test
    fun baseCifradaSinClaveNoSeAdivinaPorSuCabecera() {
        crearBaseSQLite(databaseFile)
        migrator.convert(databaseFile, encryptedFile, generarClave(), AppDatabase.VERSION)
        val result = inspector.inspect(encryptedFile)
        assertEquals(DatabaseFileState.UNKNOWN, result.snapshot.database)
        assertEquals(DatabaseKeyState.ABSENT, result.snapshot.key)
    }

    @Test
    fun temporalDeClaveImpideDeclararClaveAusente() {
        securityDirectory.mkdirs()
        temporaryKeyFile.writeBytes(byteArrayOf(1, 2, 3))
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseKeyState.UNAVAILABLE, result.snapshot.key)
        assertTrue(temporaryKeyFile.exists())
    }

    @Test
    fun archivoDeClaveCorruptoSeClasificaComoNoDisponible() {
        keyManager.createDatabaseKey()
        keyFile.writeBytes(byteArrayOf(9, 8, 7))
        val result = inspector.inspect(databaseFile)
        assertEquals(DatabaseKeyState.UNAVAILABLE, result.snapshot.key)
        assertTrue(keyFile.exists())
    }

    @Test
    fun rollbackPendienteSePropagaSinEjecutarRecuperacion() {
        val result = inspector.inspect(databaseFile, rollbackPending = true)
        assertTrue(result.snapshot.rollbackPending)
        assertEquals(
            DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
            DatabaseStartupCoordinator().decide(result.snapshot).action
        )
        assertFalse(databaseFile.exists())
    }

    private fun crearBaseSQLite(file: File, version: Int = AppDatabaseVersion.CURRENT) {
        val database = FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null)
        database.use {
            it.execSQL("CREATE TABLE prueba (id INTEGER PRIMARY KEY, valor TEXT NOT NULL)")
            it.execSQL("INSERT INTO prueba (id, valor) VALUES (1, 'dato')")
            it.version = version
        }
    }

    private fun generarClave(): ByteArray =
        ByteArray(32).also { SecureRandom().nextBytes(it) }

    private fun limpiar() {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (store.containsAlias(keyAlias)) store.deleteEntry(keyAlias)
        if (securityDirectory.exists()) securityDirectory.deleteRecursively()
        eliminarArchivos(databaseFile)
        eliminarArchivos(encryptedFile)
    }

    private fun eliminarArchivos(file: File) {
        file.delete()
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    private object AppDatabaseVersion {
        const val CURRENT = AppDatabase.VERSION
    }
}
