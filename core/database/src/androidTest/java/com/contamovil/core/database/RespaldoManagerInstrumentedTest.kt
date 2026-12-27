package com.contamovil.core.database

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import com.contamovil.core.database.di.DatabaseStartupRoomProvider

/**
 * Pruebas de integración del flujo real de RespaldoManager:
 * Room/SQLCipher -> CMBK portátil -> importación SQLCipher -> sustitución atómica.
 */
@RunWith(AndroidJUnit4::class)
class RespaldoManagerInstrumentedTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var manager: RespaldoManager
    private lateinit var testDirectory: File

    private val password = "ContaMovil-Backup-2026".toCharArray()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(AppDatabase.NOMBRE)
        context.getSharedPreferences("respaldo", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        testDirectory = File(context.cacheDir, "respaldo-manager-${System.nanoTime()}")
        assertTrue("No se pudo crear el directorio temporal de pruebas.", testDirectory.mkdirs())

        clearKeyMaterial()
        database = DatabaseStartupRoomProvider(context).open()
        manager = RespaldoManager(context, database)
    }

    @After
    fun tearDown() {
        password.fill('\u0000')
        runCatching { database.close() }
        context.getSharedPreferences("respaldo", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        context.deleteDatabase(AppDatabase.NOMBRE)
        clearKeyMaterial()
        testDirectory.deleteRecursively()
    }

    @Test
    fun exportarYRestaurar_restauraDatosRoomDesdeArchivoCifrado() = runBlocking {
        database.cuentaDao().insertar(
            CuentaEntity(codigo = "1000", nombre = "Caja de prueba", tipo = TipoCuenta.ACTIVO)
        )

        val archivo = File(testDirectory, "contamovil-prueba.cmbk")
        val exportacion = manager.exportar(Uri.fromFile(archivo), password.copyOf())

        assertTrue("La exportación falló: ${exportacion.exceptionOrNull()?.message}", exportacion.isSuccess)
        assertTrue("No se creó el archivo CMBK.", archivo.isFile && archivo.length() > 0L)

        val cabecera = ByteArray(4)
        archivo.inputStream().use { entrada ->
            assertEquals(4, entrada.read(cabecera))
        }
        assertArrayEquals("CMBK".toByteArray(Charsets.US_ASCII), cabecera)
        assertFalse(
            "El respaldo exportado no debe contener la cabecera SQLite en claro.",
            archivo.readBytes().take(16).toByteArray()
                .contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
        )

        // Añadimos un registro posterior al respaldo. Restaurar debe eliminarlo.
        database.cuentaDao().insertar(
            CuentaEntity(codigo = "2000", nombre = "Banco de prueba", tipo = TipoCuenta.ACTIVO)
        )

        val restauracion = manager.restaurar(Uri.fromFile(archivo), password.copyOf())
        assertTrue("La restauración falló: ${restauracion.exceptionOrNull()?.message}", restauracion.isSuccess)
        assertTrue(
            "El rollback no debe dejar temporales SQLite en claro.",
            context.cacheDir.listFiles().orEmpty().none {
                it.name.startsWith("contamovil-rollback-plaintext-")
            }
        )
        assertFalse("La instancia anterior debe quedar cerrada tras restaurar.", manager.baseAbierta())

        // Abrimos una instancia nueva, igual que hará la aplicación después del reinicio.
        val restaurada = DatabaseStartupRoomProvider(context).open()

        try {
            val codigos = restaurada.cuentaDao().listarTodas().map { it.codigo }.sorted()
            assertEquals(listOf("1000"), codigos)
        } finally {
            restaurada.close()
        }
    }

    @Test
    fun restaurar_conContrasenaIncorrecta_noCierraNiModificaLaBaseActual() = runBlocking {
        database.cuentaDao().insertar(
            CuentaEntity(codigo = "1000", nombre = "Caja de prueba", tipo = TipoCuenta.ACTIVO)
        )
        val archivo = File(testDirectory, "contamovil-clave-incorrecta.cmbk")

        val exportacion = manager.exportar(Uri.fromFile(archivo), password.copyOf())
        assertTrue("La exportación falló: ${exportacion.exceptionOrNull()?.message}", exportacion.isSuccess)

        database.cuentaDao().insertar(
            CuentaEntity(codigo = "2000", nombre = "Banco de prueba", tipo = TipoCuenta.ACTIVO)
        )

        val restauracion = manager.restaurar(
            Uri.fromFile(archivo),
            "Esta-no-es-la-clave".toCharArray()
        )

        assertTrue("La restauración debía rechazar la contraseña incorrecta.", restauracion.isFailure)
        assertTrue("La base actual debe permanecer abierta si falla la autenticación.", manager.baseAbierta())
        assertEquals(
            listOf("1000", "2000"),
            database.cuentaDao().listarTodas().map { it.codigo }.sorted()
        )
    }
    private fun clearKeyMaterial() {
        val alias = "com.contamovil.database.master.v1"
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
        File(context.noBackupFilesDir, "database-security").deleteRecursively()
    }

}
