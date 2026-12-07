package com.contamovil.core.database.security

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import java.io.File
import java.security.SecureRandom
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifica la integración real entre Room 2 y SQLCipher sin utilizar
 * AppDatabase.NOMBRE ni modificar la base de datos de la aplicación.
 */
@RunWith(AndroidJUnit4::class)
class RoomSqlCipherIntegrationInstrumentedTest {

    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var databaseFile: File
    private var database: AppDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "room-sqlcipher-test-${System.nanoTime()}.db"
        databaseFile = context.getDatabasePath(databaseName)
        deleteDatabaseFiles()
        System.loadLibrary("sqlcipher")
    }

    @After
    fun tearDown() {
        database?.close()
        database = null
        deleteDatabaseFiles()
    }

    @Test
    fun roomPuedeEscribirCerrarYReabrirBaseCifrada() = runBlocking {
        val key = newDatabaseKey()
        val original = CuentaEntity(
            codigo = "T-101",
            nombre = "Cuenta protegida",
            tipo = TipoCuenta.ACTIVO
        )

        database = openRoomDatabase(key)
        val insertedId = database!!.cuentaDao().insertar(original)
        val inserted = database!!.cuentaDao().obtener(insertedId)

        assertNotNull("Room debe recuperar el registro insertado", inserted)
        assertEquals(original.codigo, inserted?.codigo)
        assertEquals(original.nombre, inserted?.nombre)

        database!!.close()
        database = null

        assertTrue("Room debe haber creado el archivo de base de datos", databaseFile.isFile)
        assertTrue("La base cifrada no debe estar vacía", databaseFile.length() > 0L)
        assertEncryptedHeader(databaseFile)

        database = openRoomDatabase(key)
        val recovered = database!!.cuentaDao().obtener(insertedId)

        assertNotNull("Los datos deben sobrevivir al cierre y reapertura", recovered)
        assertEquals(original.codigo, recovered?.codigo)
        assertEquals(original.nombre, recovered?.nombre)

        val sqlDatabase = database!!.openHelper.writableDatabase
        sqlDatabase.query("PRAGMA user_version").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(AppDatabase.VERSION, cursor.getInt(0))
        }
        sqlDatabase.query("PRAGMA integrity_check").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("ok", cursor.getString(0))
        }
        sqlDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            assertFalse("La base no debe contener errores de claves foráneas", cursor.moveToFirst())
        }
    }

    @Test
    fun roomRechazaClaveIncorrectaYLaClaveCorrectaSigueFuncionando() = runBlocking {
        val correctKey = newDatabaseKey()
        val wrongKey = newDatabaseKey()
        val insertedId: Long

        database = openRoomDatabase(correctKey)
        insertedId = database!!.cuentaDao().insertar(
            CuentaEntity(
                codigo = "T-202",
                nombre = "Dato que debe permanecer",
                tipo = TipoCuenta.PASIVO
            )
        )
        database!!.close()
        database = null

        val openingWithWrongKey = runCatching {
            openRoomDatabase(wrongKey).also { wrongDatabase ->
                try {
                    runBlocking { wrongDatabase.cuentaDao().listarTodas() }
                } finally {
                    wrongDatabase.close()
                }
            }
        }
        assertTrue(
            "Room debe fallar al abrir/consultar con una clave incorrecta",
            openingWithWrongKey.isFailure
        )

        database = openRoomDatabase(correctKey)
        val recovered = database!!.cuentaDao().obtener(insertedId)
        assertNotNull("La base debe seguir siendo accesible con su clave original", recovered)
        assertEquals("Dato que debe permanecer", recovered?.nombre)
    }

    private fun openRoomDatabase(rawKey: ByteArray): AppDatabase {
        val passphrase = rawKey.toHex().toByteArray(StandardCharsets.UTF_8)
        val factory = SupportOpenHelperFactory(passphrase)

        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .openHelperFactory(factory)
            .allowMainThreadQueries()
            .build()
    }

    private fun newDatabaseKey(): ByteArray =
        ByteArray(32).also { SecureRandom().nextBytes(it) }

    /**
     * Debe coincidir con la representación usada por DatabaseEncryptionMigrator:
     * clave binaria de 32 bytes -> hexadecimal en mayúsculas -> UTF-8.
     */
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

    private fun assertEncryptedHeader(file: File) {
        val header = ByteArray(16)
        file.inputStream().use { input ->
            assertEquals(header.size, input.read(header))
        }
        val plaintextHeader = "SQLite format 3\u0000".toByteArray(StandardCharsets.US_ASCII)
        assertFalse(
            "El archivo gestionado por Room debe estar cifrado",
            header.copyOf(plaintextHeader.size).contentEquals(plaintextHeader)
        )
    }

    private fun deleteDatabaseFiles() {
        context.deleteDatabase(databaseName)
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            File(databaseFile.absolutePath + suffix).delete()
        }
    }
}
