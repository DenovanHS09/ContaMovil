package com.contamovil.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Verifica la integración de Room 2.6.1 con SQLCipher 4.17.0.
 *
 * Estas pruebas usan exclusivamente archivos temporales y claves efímeras.
 * No se conecta esta fábrica con el módulo Hilt ni con la base activa.
 */
@RunWith(AndroidJUnit4::class)
class SqlCipherRoomIntegrationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private data class RoomSession(
        val database: AppDatabase,
        val passphrase: ByteArray
    ) {
        fun close() {
            database.close()
            passphrase.fill(0)
        }
    }

    private fun testKey(seed: Int): ByteArray =
        ByteArray(32) { index -> (seed + index + 1).toByte() }

    /**
     * Debe coincidir con el formato utilizado por DatabaseEncryptionMigrator:
     * los 32 bytes de clave se convierten a hexadecimal ASCII UTF-8.
     */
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

    private fun openEncryptedRoom(name: String, key: ByteArray): RoomSession {
        System.loadLibrary("sqlcipher")
        val passphrase = key.toSqlCipherPassphrase()
        val factory: SupportSQLiteOpenHelper.Factory =
            SupportOpenHelperFactory(passphrase)

        val database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            context.getDatabasePath(name).absolutePath
        )
            .openHelperFactory(factory)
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
            .allowMainThreadQueries()
            .build()

        return RoomSession(database, passphrase)
    }

    private fun deleteDatabase(name: String) {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    @Test
    fun roomCreaEscribeReabreYConservaDatosEnBaseCifrada() = runBlocking {
        val name = "sqlcipher-room-roundtrip.db"
        deleteDatabase(name)
        val key = testKey(11)

        try {
            val first = openEncryptedRoom(name, key)
            first.database.openHelper.writableDatabase
            first.database.cuentaDao().insertar(
                CuentaEntity(
                    codigo = "SQLCIPHER-101",
                    nombre = "Cuenta temporal cifrada",
                    tipo = TipoCuenta.ACTIVO
                )
            )
            first.close()

            val file = context.getDatabasePath(name)
            assertTrue("Room debe crear el archivo cifrado", file.isFile)
            val header = ByteArray("SQLite format 3\u0000".length)
            file.inputStream().use { input ->
                assertEquals(header.size, input.read(header))
            }
            assertFalse(
                "La base no debe conservar la cabecera SQLite en claro",
                header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
            )

            val second = openEncryptedRoom(name, key)
            try {
                val accounts = second.database.cuentaDao().listarTodas()
                assertEquals(1, accounts.size)
                assertEquals("SQLCIPHER-101", accounts.single().codigo)
                assertEquals("Cuenta temporal cifrada", accounts.single().nombre)
            } finally {
                second.close()
            }
        } finally {
            key.fill(0)
            deleteDatabase(name)
        }
    }

    @Test
    fun claveIncorrectaNoPermiteAbrirLaBaseRoomCifrada() {
        val name = "sqlcipher-room-wrong-key.db"
        deleteDatabase(name)
        val correctKey = testKey(31)
        val wrongKey = testKey(91)

        try {
            val original = openEncryptedRoom(name, correctKey)
            original.database.openHelper.writableDatabase
            original.close()

            val incorrect = openEncryptedRoom(name, wrongKey)
            try {
                val result = runCatching {
                    incorrect.database.openHelper.writableDatabase
                }
                assertTrue(
                    "Una clave incorrecta debe impedir la apertura",
                    result.isFailure
                )
            } finally {
                incorrect.close()
            }
        } finally {
            correctKey.fill(0)
            wrongKey.fill(0)
            deleteDatabase(name)
        }
    }

    @Test
    fun migracionesRoom7A9FuncionanSobreSQLCipher() {
        val name = "sqlcipher-room-migration-7-9.db"
        deleteDatabase(name)
        System.loadLibrary("sqlcipher")
        val key = testKey(51)
        val passphrase = key.toSqlCipherPassphrase()

        try {
            val factory: SupportSQLiteOpenHelper.Factory =
                SupportOpenHelperFactory(passphrase)
            val helper = MigrationTestHelper(
                InstrumentationRegistry.getInstrumentation(),
                AppDatabase::class.java,
                emptyList(),
                factory
            )

            helper.createDatabase(name, 7).apply {
                execSQL(
                    "INSERT INTO cuentas " +
                        "(id,codigo,nombre,tipo,naturaleza,nivel,cuentaPadreId," +
                        "aceptaMovimientos,activa,codigoHasta) " +
                        "VALUES (1,'101','Caja','ACTIVO','DEUDORA',3,NULL,1,1,NULL)"
                )
                execSQL(
                    "INSERT INTO comprobantes " +
                        "(id,numero,fecha,concepto,creadoEn,modificadoEn) " +
                        "VALUES (1,17,20000,'Comprobante histórico cifrado',1000,NULL)"
                )
                close()
            }

            val migrated = helper.runMigrationsAndValidate(
                name,
                9,
                true,
                MIGRACION_7_8,
                MIGRACION_8_9
            )
            migrated.query(
                "SELECT numero, concepto, anuladoEn, motivoAnulacion " +
                    "FROM comprobantes WHERE id = 1"
            ).use { cursor ->
                assertEquals(1, cursor.count)
                assertTrue(cursor.moveToFirst())
                assertEquals(17, cursor.getInt(0))
                assertEquals("Comprobante histórico cifrado", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertTrue(cursor.isNull(3))
            }
            migrated.close()
        } finally {
            passphrase.fill(0)
            key.fill(0)
            deleteDatabase(name)
        }
    }
}
