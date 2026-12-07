
package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseKeyManagerInstrumentedTest {

    private lateinit var context: Context
    private lateinit var manager: DatabaseKeyManager

    private val securityDirectory: File
        get() = File(
            context.noBackupFilesDir,
            "database-security"
        )

    private val keyFile: File
        get() = File(
            securityDirectory,
            "database-key-v1.bin"
        )

    private val temporaryFile: File
        get() = File(
            securityDirectory,
            "database-key-v1.tmp"
        )

    private val keyAlias =
        "com.contamovil.database.master.v1"

    private val testDatabase: File
        get() = File(
            context.cacheDir,
            "recovery-test.db"
        )

    private val encryptedTestDatabase: File
        get() = File(
            context.cacheDir,
            "recovery-test-encrypted.db"
        )

    @Before
    fun preparar() {
        context = ApplicationProvider.getApplicationContext()
        limpiarEstado()
        manager = DatabaseKeyManager(context)
    }

    @After
    fun limpiar() {
        limpiarEstado()
    }

    @Test
    fun claveInexistenteDevuelveNull() {
        assertNull(manager.readDatabaseKey())
    }

    @Test
    fun crearClaveGenera256Bits() {
        val key = manager.createDatabaseKey()

        assertEquals(32, key.size)
        assertTrue(keyFile.exists())
    }

    @Test
    fun recuperarClaveConservaElMismoValor() {
        val original = manager.createDatabaseKey()

        val recuperada = manager.readDatabaseKey()

        assertNotNull(recuperada)
        assertArrayEquals(original, recuperada)
    }

    @Test
    fun nuevaInstanciaRecuperaLaClave() {
        val original = manager.createDatabaseKey()

        val nuevoManager = DatabaseKeyManager(context)

        val recuperada = nuevoManager.readDatabaseKey()

        assertNotNull(recuperada)
        assertArrayEquals(original, recuperada)
    }

    @Test
    fun crearClaveDosVecesDebeFallar() {
        manager.createDatabaseKey()

        assertIOException {
            manager.createDatabaseKey()
        }
    }

    @Test
    fun archivoAlteradoDebeRechazarse() {
        manager.createDatabaseKey()

        val contenido = keyFile.readBytes()

        contenido[contenido.lastIndex] =
            (contenido.last().toInt() xor 0x01).toByte()

        keyFile.writeBytes(contenido)

        assertIOException {
            manager.readDatabaseKey()
        }
    }

    @Test
    fun claveMaestraAusenteDebeRechazarse() {
        manager.createDatabaseKey()

        val keyStore = loadAndroidKeyStore()
        keyStore.deleteEntry(keyAlias)

        assertIOException {
            manager.readDatabaseKey()
        }
    }

    @Test
    fun archivoAusenteConClaveMaestraDebeRechazarse() {
        manager.createDatabaseKey()

        assertTrue(keyFile.delete())

        assertIOException {
            manager.readDatabaseKey()
        }
    }

    /**
     * Dos instancias concurrentes no deben crear
     * dos claves diferentes.
     */
    @Test
    fun dosInstanciasConcurrentesNoCreanDosClaves() {
        val manager1 = DatabaseKeyManager(context)
        val manager2 = DatabaseKeyManager(context)

        val inicio = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)

        try {
            val tareas = listOf(manager1, manager2).map { gestor ->
                executor.submit<Boolean> {
                    inicio.await()

                    try {
                        val clave = gestor.createDatabaseKey()
                        clave.fill(0)
                        true
                    } catch (exception: IOException) {
                        false
                    }
                }
            }

            inicio.countDown()

            val resultados = tareas.map {
                it.get(30, TimeUnit.SECONDS)
            }

            assertEquals(
                1,
                resultados.count { it }
            )

            assertNotNull(manager1.readDatabaseKey())

        } finally {
            executor.shutdownNow()
        }
    }

    /**
     * Un archivo temporal completo y autenticable
     * debe poder recuperarse sin cambiar la clave.
     */
    @Test
    fun recuperarArchivoTemporalCompletoConservaLaClave() {
        escribirBaseSQLiteDePrueba()

        val original = manager.createDatabaseKey()

        assertTrue(keyFile.renameTo(temporaryFile))

        assertFalse(keyFile.exists())
        assertTrue(temporaryFile.exists())

        val recuperada =
            manager.recoverInterruptedCreation(testDatabase)

        assertNotNull(recuperada)
        assertArrayEquals(original, recuperada)
        assertTrue(keyFile.exists())
        assertFalse(temporaryFile.exists())

        val lecturaPosterior = manager.readDatabaseKey()

        assertArrayEquals(original, lecturaPosterior)
    }

    /**
     * Un temporal corrupto no debe producir una clave
     * incorrecta. Si la base sigue siendo SQLite sin cifrar,
     * se permite limpiar la creación incompleta.
     */
    @Test
    fun temporalCorruptoSeRechazaYPermiteReiniciarCreacion() {
        escribirBaseSQLiteDePrueba()

        manager.createDatabaseKey()

        assertTrue(keyFile.renameTo(temporaryFile))

        val contenido = temporaryFile.readBytes()

        contenido[contenido.lastIndex] =
            (contenido.last().toInt() xor 0x01).toByte()

        temporaryFile.writeBytes(contenido)

        val recuperada =
            manager.recoverInterruptedCreation(testDatabase)

        assertNull(recuperada)
        assertFalse(temporaryFile.exists())
        assertFalse(keyFile.exists())
        assertFalse(loadAndroidKeyStore().containsAlias(keyAlias))

        val nuevaClave = manager.createDatabaseKey()

        assertEquals(32, nuevaClave.size)
        assertTrue(keyFile.exists())
    }

    /**
     * Una clave maestra huérfana puede eliminarse
     * únicamente si la base está identificada como SQLite
     * sin cifrar.
     */
    @Test
    fun claveMaestraHuerfanaSeRecuperaConBaseSinCifrar() {
        escribirBaseSQLiteDePrueba()

        manager.createDatabaseKey()

        assertTrue(keyFile.delete())

        assertTrue(
            loadAndroidKeyStore().containsAlias(keyAlias)
        )

        val recuperada =
            manager.recoverInterruptedCreation(testDatabase)

        assertNull(recuperada)

        assertFalse(
            loadAndroidKeyStore().containsAlias(keyAlias)
        )

        val nuevaClave = manager.createDatabaseKey()

        assertEquals(32, nuevaClave.size)
        assertTrue(keyFile.exists())
    }

    /**
     * Si la base ya está cifrada y falta el archivo protegido,
     * no se debe eliminar la clave maestra ni permitir reiniciar
     * la creación con una clave diferente.
     */
    @Test
    fun baseCifradaConArchivoDeClaveAusenteConservaClaveMaestra() {
        val originalKey = manager.createDatabaseKey()
        crearBaseSQLiteValida(testDatabase)

        DatabaseEncryptionMigrator().convert(
            testDatabase,
            encryptedTestDatabase,
            originalKey,
            9
        )

        val bytesBeforeRecovery = encryptedTestDatabase.readBytes()
        assertTrue(keyFile.delete())
        assertTrue(loadAndroidKeyStore().containsAlias(keyAlias))

        assertIOException {
            manager.recoverInterruptedCreation(encryptedTestDatabase)
        }

        assertTrue(
            "La clave maestra no debe eliminarse si la base está cifrada",
            loadAndroidKeyStore().containsAlias(keyAlias)
        )
        assertFalse(
            "No debe generarse un archivo de clave sustituto",
            keyFile.exists()
        )
        assertTrue(
            "La base cifrada debe permanecer intacta",
            bytesBeforeRecovery.contentEquals(encryptedTestDatabase.readBytes())
        )
        assertFalse(temporaryFile.exists())
    }

    /**
     * Una creación de clave interrumpida no puede limpiarse
     * cuando el archivo de base ya está cifrado: el temporal
     * y la clave maestra deben conservarse para diagnóstico.
     */
    @Test
    fun baseCifradaConTemporalValidoConservaTemporalYClaveMaestra() {
        val originalKey = manager.createDatabaseKey()
        crearBaseSQLiteValida(testDatabase)
        DatabaseEncryptionMigrator().convert(
            testDatabase,
            encryptedTestDatabase,
            originalKey,
            9
        )
        val encryptedBytes = encryptedTestDatabase.readBytes()

        assertTrue(keyFile.renameTo(temporaryFile))
        assertFalse(keyFile.exists())
        assertTrue(temporaryFile.isFile)
        assertTrue(loadAndroidKeyStore().containsAlias(keyAlias))

        assertIOException {
            manager.recoverInterruptedCreation(encryptedTestDatabase)
        }

        assertTrue("El temporal válido debe conservarse", temporaryFile.isFile)
        assertTrue("La clave maestra debe conservarse", loadAndroidKeyStore().containsAlias(keyAlias))
        assertFalse("No debe crearse una clave definitiva nueva", keyFile.exists())
        assertTrue(
            "La base cifrada no debe modificarse",
            encryptedBytes.contentEquals(encryptedTestDatabase.readBytes())
        )
    }

    /**
     * Incluso si el temporal está dañado, no puede eliminarse
     * mientras no se haya demostrado que la base es plaintext.
     */
    @Test
    fun baseCifradaConTemporalCorruptoConservaTemporalYClaveMaestra() {
        val originalKey = manager.createDatabaseKey()
        crearBaseSQLiteValida(testDatabase)
        DatabaseEncryptionMigrator().convert(
            testDatabase,
            encryptedTestDatabase,
            originalKey,
            9
        )
        val encryptedBytes = encryptedTestDatabase.readBytes()

        assertTrue(keyFile.renameTo(temporaryFile))
        val temporaryBytes = temporaryFile.readBytes()
        temporaryBytes[temporaryBytes.lastIndex] =
            (temporaryBytes.last().toInt() xor 0x01).toByte()
        temporaryFile.writeBytes(temporaryBytes)

        assertIOException {
            manager.recoverInterruptedCreation(encryptedTestDatabase)
        }

        assertTrue("El temporal corrupto debe conservarse para diagnóstico", temporaryFile.isFile)
        assertTrue("La clave maestra debe conservarse", loadAndroidKeyStore().containsAlias(keyAlias))
        assertFalse("No debe crearse una clave definitiva nueva", keyFile.exists())
        assertTrue(
            "La base cifrada no debe modificarse",
            encryptedBytes.contentEquals(encryptedTestDatabase.readBytes())
        )
    }

    /**
     * Un archivo de base vacío no demuestra que sea SQLite
     * sin cifrar. Debe impedir limpiar una clave maestra huérfana.
     */
    @Test
    fun archivoVacioImpideRecuperacionYConservaClaveMaestra() {
        manager.createDatabaseKey()

        assertTrue(keyFile.delete())
        assertTrue(testDatabase.createNewFile())

        assertIOException {
            manager.recoverInterruptedCreation(testDatabase)
        }

        assertTrue(
            loadAndroidKeyStore().containsAlias(keyAlias)
        )
        assertFalse(keyFile.exists())
    }

    /**
     * Un archivo de base desconocido debe impedir
     * la recuperación y conservar la clave maestra.
     */
    @Test
    fun formatoDesconocidoImpideRecuperacionYConservaClaveMaestra() {
        manager.createDatabaseKey()

        assertTrue(keyFile.delete())

        testDatabase.writeBytes(
            "CONTENIDO-DESCONOCIDO".toByteArray()
        )

        assertIOException {
            manager.recoverInterruptedCreation(testDatabase)
        }

        assertTrue(
            loadAndroidKeyStore().containsAlias(keyAlias)
        )

        assertFalse(keyFile.exists())
    }

    /**
     * Si ya existe un archivo definitivo válido,
     * la recuperación debe conservarlo incluso si
     * no puede identificar el archivo de base.
     */
    @Test
    fun claveDefinitivaExistenteNuncaSeReemplaza() {
        val original = manager.createDatabaseKey()

        testDatabase.writeBytes(
            "CONTENIDO-DESCONOCIDO".toByteArray()
        )

        val recuperada =
            manager.recoverInterruptedCreation(testDatabase)

        assertArrayEquals(original, recuperada)
        assertTrue(keyFile.exists())
    }

    /**
     * Una instalación sin base ni archivos de clave
     * no tiene una creación interrumpida que recuperar.
     */
    @Test
    fun recuperacionSinArchivosDevuelveNull() {
        val recuperada =
            manager.recoverInterruptedCreation(testDatabase)

        assertNull(recuperada)
        assertFalse(keyFile.exists())
        assertFalse(temporaryFile.exists())
    }

    private fun escribirBaseSQLiteDePrueba() {
        testDatabase.writeBytes(
            "SQLite format 3\u0000".toByteArray(
                Charsets.US_ASCII
            )
        )
    }

    private fun crearBaseSQLiteValida(file: File) {
        FrameworkSQLiteDatabase.openOrCreateDatabase(
            file.absolutePath,
            null
        ).use { database ->
            database.execSQL(
                "CREATE TABLE recovery_test (id INTEGER PRIMARY KEY, value TEXT NOT NULL)"
            )
            database.execSQL(
                "INSERT INTO recovery_test (id, value) VALUES (1, 'dato-original')"
            )
            database.version = 9
        }
    }

    private fun loadAndroidKeyStore(): KeyStore {
        return KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
        }
    }

    private fun assertIOException(block: () -> Unit) {
        var fallo = false

        try {
            block()
        } catch (exception: IOException) {
            fallo = true
        }

        assertTrue(
            "Se esperaba una IOException",
            fallo
        )
    }

    private fun limpiarEstado() {
        val keyStore = loadAndroidKeyStore()

        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }

        if (::context.isInitialized) {
            if (securityDirectory.exists()) {
                securityDirectory.deleteRecursively()
            }

            if (testDatabase.exists()) {
                testDatabase.delete()
            }

            if (encryptedTestDatabase.exists()) {
                encryptedTestDatabase.delete()
            }
        }
    }
}
