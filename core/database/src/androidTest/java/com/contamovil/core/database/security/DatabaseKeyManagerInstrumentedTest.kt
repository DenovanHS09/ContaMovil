
package com.contamovil.core.database.security

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.KeyStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    private val keyAlias =
        "com.contamovil.database.master.v1"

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

    /**
     * Una instalación sin clave debe devolver null.
     */
    @Test
    fun claveInexistenteDevuelveNull() {
        assertNull(manager.readDatabaseKey())
    }

    /**
     * La clave generada debe tener 256 bits.
     */
    @Test
    fun crearClaveGenera256Bits() {
        val key = manager.createDatabaseKey()

        assertEquals(32, key.size)
        assertNotNull(key)
        assertEquals(true, keyFile.exists())
    }

    /**
     * La clave recuperada debe coincidir con la original.
     */
    @Test
    fun recuperarClaveConservaElMismoValor() {
        val original = manager.createDatabaseKey()

        val recuperada = manager.readDatabaseKey()

        assertNotNull(recuperada)
        assertArrayEquals(original, recuperada)
    }

    /**
     * Una nueva instancia del gestor debe recuperar
     * la misma clave protegida.
     */
    @Test
    fun nuevaInstanciaRecuperaLaClave() {
        val original = manager.createDatabaseKey()

        val nuevoManager = DatabaseKeyManager(context)

        val recuperada = nuevoManager.readDatabaseKey()

        assertNotNull(recuperada)
        assertArrayEquals(original, recuperada)
    }

    /**
     * No se debe permitir sobrescribir una clave existente.
     */
    @Test
    fun crearClaveDosVecesDebeFallar() {
        manager.createDatabaseKey()

        var fallo = false

        try {
            manager.createDatabaseKey()
        } catch (exception: IOException) {
            fallo = true
        }

        assertEquals(true, fallo)
    }

    /**
     * Alterar el archivo protegido debe provocar
     * un error de autenticación AES-GCM.
     */
    @Test
    fun archivoAlteradoDebeRechazarse() {
        manager.createDatabaseKey()

        val contenido = keyFile.readBytes()

        contenido[contenido.lastIndex] =
            (contenido.last().toInt() xor 0x01).toByte()

        keyFile.writeBytes(contenido)

        var fallo = false

        try {
            manager.readDatabaseKey()
        } catch (exception: Exception) {
            fallo = true
        }

        assertEquals(true, fallo)
    }

    /**
     * Si desaparece la clave maestra de Android Keystore,
     * no se debe generar otra automáticamente.
     */
    @Test
    fun claveMaestraAusenteDebeRechazarse() {
        manager.createDatabaseKey()

        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)
        keyStore.deleteEntry(keyAlias)

        var fallo = false

        try {
            manager.readDatabaseKey()
        } catch (exception: IOException) {
            fallo = true
        }

        assertEquals(true, fallo)
    }

    /**
     * Si existe una clave maestra pero falta el archivo
     * protegido, el gestor debe detectar la inconsistencia.
     */
    @Test
    fun archivoAusenteConClaveMaestraDebeRechazarse() {
        manager.createDatabaseKey()

        assertEquals(true, keyFile.delete())

        var fallo = false

        try {
            manager.readDatabaseKey()
        } catch (exception: IOException) {
            fallo = true
        }

        assertEquals(true, fallo)
    }

    /**
     * Limpieza aislada del almacenamiento de pruebas.
     */
    private fun limpiarEstado() {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }

        if (::context.isInitialized && securityDirectory.exists()) {
            securityDirectory.deleteRecursively()
        }
    }
}
