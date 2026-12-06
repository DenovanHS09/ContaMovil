
package com.contamovil.core.database.security

import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseEncryptionMigratorInstrumentedTest {

    private lateinit var context: Context
    private lateinit var source: File
    private lateinit var destination: File

    private val migrator = DatabaseEncryptionMigrator()

    @Before
    fun preparar() {
        context = ApplicationProvider.getApplicationContext()

        source = File(context.cacheDir, "encryption-source-test.db")
        destination = File(context.cacheDir, "encryption-destination-test.db")

        eliminarArchivos(source)
        eliminarArchivos(destination)
    }

    @After
    fun limpiar() {
        eliminarArchivos(source)
        eliminarArchivos(destination)
    }

    @Test
    fun conversionConservaDatosEsquemaEIntegridad() {
        crearBaseSQLiteValida(source)

        val clave = generarClave()

        migrator.convert(
            source = source,
            destination = destination,
            databaseKey = clave,
            expectedVersion = 9
        )

        assertTrue("El origen debe conservarse", source.exists())
        assertTrue("Debe crearse el destino", destination.exists())
        assertTrue("El destino no puede estar vacío", destination.length() > 0)

        comprobarQueNoEsSQLiteSinCifrar(destination)

        val database = abrirBaseCifrada(destination, clave)

        database.use {
            it.rawQuery(
                "SELECT codigo, nombre FROM cuentas WHERE id = 1",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("101", cursor.getString(0))
                assertEquals("Caja principal", cursor.getString(1))
            }

            it.rawQuery(
                "SELECT numero, concepto FROM comprobantes WHERE id = 1",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(27, cursor.getInt(0))
                assertEquals("Comprobante de prueba", cursor.getString(1))
            }

            it.rawQuery(
                """
                SELECT name
                FROM sqlite_master
                WHERE type = 'index'
                  AND name = 'idx_comprobantes_cuenta'
                """.trimIndent(),
                emptyArray<String>()
            ).use { cursor ->
                assertTrue("Debe conservarse el índice", cursor.moveToFirst())
            }

            it.rawQuery(
                """
                SELECT name
                FROM sqlite_master
                WHERE type = 'trigger'
                  AND name = 'trg_comprobantes_insert'
                """.trimIndent(),
                emptyArray<String>()
            ).use { cursor ->
                assertTrue("Debe conservarse el trigger", cursor.moveToFirst())
            }

            it.rawQuery(
                "PRAGMA user_version",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(9, cursor.getInt(0))
            }

            it.rawQuery(
                "PRAGMA foreign_key_check",
                emptyArray<String>()
            ).use { cursor ->
                assertFalse(
                    "No deben existir errores de claves foráneas",
                    cursor.moveToFirst()
                )
            }
        }
    }

    @Test
    fun baseCifradaNoPuedeAbrirseComoSQLiteConvencional() {
        crearBaseSQLiteValida(source)

        migrator.convert(
            source,
            destination,
            generarClave(),
            9
        )

        var fallo = false

        try {
            val database = FrameworkSQLiteDatabase.openDatabase(
                destination.absolutePath,
                null,
                FrameworkSQLiteDatabase.OPEN_READONLY
            )

            database.use {
                it.rawQuery(
                    "SELECT name FROM sqlite_master",
                    null
                ).use { cursor ->
                    cursor.moveToFirst()
                }
            }
        } catch (exception: SQLiteException) {
            fallo = true
        }

        assertTrue(
            "Una base cifrada no debe poder leerse como SQLite convencional",
            fallo
        )
    }

    @Test
    fun claveIncorrectaImpideLeerLaBaseCifrada() {
        crearBaseSQLiteValida(source)

        val claveCorrecta = generarClave()

        migrator.convert(
            source,
            destination,
            claveCorrecta,
            9
        )

        val claveIncorrecta = generarClave()

        var fallo = false

        try {
            val database = abrirBaseCifrada(
                destination,
                claveIncorrecta
            )

            database.use {
                it.rawQuery(
                    "SELECT name FROM sqlite_master",
                    emptyArray<String>()
                ).use { cursor ->
                    cursor.moveToFirst()
                }
            }
        } catch (exception: Exception) {
            fallo = true
        }

        assertTrue(
            "Una clave incorrecta no debe permitir leer la base",
            fallo
        )
    }

    @Test
    fun origenInvalidoNoDebeCrearDestino() {
        source.writeBytes(
            "ARCHIVO-INVALIDO".toByteArray()
        )

        assertIOException {
            migrator.convert(
                source,
                destination,
                generarClave(),
                9
            )
        }

        assertFalse(destination.exists())
    }

    @Test
    fun destinoExistenteNoDebeSobrescribirse() {
        crearBaseSQLiteValida(source)

        destination.writeBytes(
            "CONTENIDO-PROTEGIDO".toByteArray()
        )

        val contenidoOriginal = destination.readBytes()

        assertIOException {
            migrator.convert(
                source,
                destination,
                generarClave(),
                9
            )
        }

        assertTrue(destination.exists())
        assertTrue(
            contenidoOriginal.contentEquals(destination.readBytes())
        )
    }

    @Test
    fun claveDeLongitudIncorrectaDebeRechazarse() {
        crearBaseSQLiteValida(source)

        assertIllegalArgument {
            migrator.convert(
                source,
                destination,
                ByteArray(16),
                9
            )
        }

        assertFalse(destination.exists())
    }


    @Test
    fun exportacionSqlCipherGeneraSQLitePortatilConDatosYVersion() {
        crearBaseSQLiteValida(source)
        val clave = generarClave()
        migrator.convert(source, destination, clave, 9)

        val portable = File(context.cacheDir, "encryption-portable-${System.nanoTime()}.db")
        try {
            migrator.exportPlaintext(destination, portable, clave, 9)

            assertTrue("Debe generarse el archivo portátil", portable.isFile && portable.length() > 0L)
            val header = ByteArray("SQLite format 3\\u0000".toByteArray(Charsets.US_ASCII).size)
            portable.inputStream().use { assertEquals(header.size, it.read(header)) }
            assertTrue(
                "El archivo exportado debe ser SQLite convencional para cifrarlo después con CMBK",
                header.contentEquals("SQLite format 3\\u0000".toByteArray(Charsets.US_ASCII))
            )

            FrameworkSQLiteDatabase.openDatabase(
                portable.absolutePath, null, FrameworkSQLiteDatabase.OPEN_READONLY
            ).use { db ->
                assertEquals(9, db.version)
                db.rawQuery("SELECT nombre FROM cuentas WHERE id = 1", null).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("Caja principal", cursor.getString(0))
                }
                db.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("ok", cursor.getString(0))
                }
            }
            assertTrue("La base cifrada original debe conservarse", destination.isFile)
        } finally {
            eliminarArchivos(portable)
        }
    }

    @Test
    fun exportacionSqlCipher_conClaveIncorrectaNoDejaArchivoTemporal() {
        crearBaseSQLiteValida(source)
        val clave = generarClave()
        migrator.convert(source, destination, clave, 9)
        val portable = File(context.cacheDir, "encryption-portable-invalid-${System.nanoTime()}.db")

        assertIOException {
            migrator.exportPlaintext(destination, portable, generarClave(), 9)
        }

        assertFalse("No debe quedar un archivo temporal tras fallar la autenticación", portable.exists())
        assertTrue("La base cifrada original debe permanecer intacta", destination.isFile)
    }

    @Test
    fun exportacionSqlCipher_noSobrescribeDestinoExistente() {
        crearBaseSQLiteValida(source)
        val clave = generarClave()
        migrator.convert(source, destination, clave, 9)
        val portable = File(context.cacheDir, "encryption-portable-existing-${System.nanoTime()}.db")
        val contenidoOriginal = "ARCHIVO-PROTEGIDO".toByteArray()
        portable.writeBytes(contenidoOriginal)

        try {
            assertIOException {
                migrator.exportPlaintext(destination, portable, clave, 9)
            }
            assertTrue(contenidoOriginal.contentEquals(portable.readBytes()))
        } finally {
            portable.delete()
        }
    }

    private fun crearBaseSQLiteValida(file: File) {
        val database = FrameworkSQLiteDatabase.openOrCreateDatabase(
            file.absolutePath,
            null
        )

        database.use {
            it.execSQL("PRAGMA foreign_keys = ON")

            it.execSQL(
                """
                CREATE TABLE cuentas (
                    id INTEGER PRIMARY KEY,
                    codigo TEXT NOT NULL UNIQUE,
                    nombre TEXT NOT NULL
                )
                """.trimIndent()
            )

            it.execSQL(
                """
                CREATE TABLE comprobantes (
                    id INTEGER PRIMARY KEY,
                    numero INTEGER NOT NULL,
                    cuentaId INTEGER NOT NULL,
                    concepto TEXT NOT NULL,
                    FOREIGN KEY(cuentaId)
                        REFERENCES cuentas(id)
                        ON DELETE RESTRICT
                )
                """.trimIndent()
            )

            it.execSQL(
                """
                CREATE INDEX idx_comprobantes_cuenta
                ON comprobantes(cuentaId)
                """.trimIndent()
            )

            it.execSQL(
                """
                CREATE TRIGGER trg_comprobantes_insert
                AFTER INSERT ON comprobantes
                BEGIN
                    SELECT 1;
                END
                """.trimIndent()
            )

            it.execSQL(
                "INSERT INTO cuentas (id, codigo, nombre) VALUES (1, '101', 'Caja principal')"
            )

            it.execSQL(
                """
                INSERT INTO comprobantes
                    (id, numero, cuentaId, concepto)
                VALUES
                    (1, 27, 1, 'Comprobante de prueba')
                """.trimIndent()
            )

            it.version = 9
        }
    }

    private fun abrirBaseCifrada(
        file: File,
        key: ByteArray
    ): SQLCipherDatabase {
        val keyHex = key.toHex()

        return SQLCipherDatabase.openDatabase(
            file.absolutePath,
            keyHex.toByteArray(Charsets.UTF_8),
            null,
            SQLCipherDatabase.OPEN_READONLY,
            null
        )
    }

    private fun comprobarQueNoEsSQLiteSinCifrar(file: File) {
        val header = ByteArray(16)

        file.inputStream().use {
            val read = it.read(header)
            assertEquals(header.size, read)
        }

        val sqliteHeader = "SQLite format 3\u0000".toByteArray(
            Charsets.US_ASCII
        )

        assertFalse(
            "El destino no debe conservar la cabecera SQLite convencional",
            header.copyOf(sqliteHeader.size).contentEquals(sqliteHeader)
        )
    }

    private fun generarClave(): ByteArray {
        return ByteArray(32).also {
            SecureRandom().nextBytes(it)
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

    private fun eliminarArchivos(file: File) {
        file.delete()
        File("${file.absolutePath}-wal").delete()
        File("${file.absolutePath}-shm").delete()
        File("${file.absolutePath}-journal").delete()
    }

    private fun assertIOException(block: () -> Unit) {
        var fallo = false

        try {
            block()
        } catch (exception: IOException) {
            fallo = true
        }

        assertTrue("Se esperaba IOException", fallo)
    }

    private fun assertIllegalArgument(block: () -> Unit) {
        var fallo = false

        try {
            block()
        } catch (exception: IllegalArgumentException) {
            fallo = true
        }

        assertTrue("Se esperaba IllegalArgumentException", fallo)
    }
}
