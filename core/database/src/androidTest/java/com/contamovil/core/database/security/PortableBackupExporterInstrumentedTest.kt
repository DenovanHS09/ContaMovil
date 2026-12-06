package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PortableBackupExporterInstrumentedTest {

    private lateinit var context: Context
    private lateinit var directory: File
    private lateinit var sqliteSource: File
    private lateinit var encryptedSource: File
    private lateinit var portableBackup: File
    private lateinit var decryptedBackup: File
    private lateinit var exporter: PortableBackupExporter

    private val backupPassword = "ContaMovil-export-2026".toCharArray()
    private lateinit var databaseKey: ByteArray
    private val migrator = DatabaseEncryptionMigrator()
    private val backupCipher = BackupFileCipher()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        directory = File(context.cacheDir, "portable-export-${System.nanoTime()}")
        assertTrue(directory.mkdirs())

        sqliteSource = File(directory, "source.db")
        encryptedSource = File(directory, "source-encrypted.db")
        portableBackup = File(directory, "export.cmbk")
        decryptedBackup = File(directory, "decrypted.db")
        exporter = PortableBackupExporter(context, backupCipher, migrator)
        databaseKey = ByteArray(32).also(SecureRandom()::nextBytes)
    }

    @After
    fun tearDown() {
        backupPassword.fill('\u0000')
        directory.deleteRecursively()
    }

    @Test
    fun exportarBaseSqlCipher_creaCmbkPortableConDatosYMetadatosAutenticados() {
        prepararBaseCifrada()
        val sourceBefore = encryptedSource.readBytes()
        val password = backupPassword.copyOf()

        val metadata = exporter.exportBackup(
            source = encryptedSource,
            destination = portableBackup,
            password = password,
            databaseKey = databaseKey,
            expectedVersion = 9
        )

        assertEquals(9, metadata.schemaVersion)
        assertTrue(metadata.plaintextLength > 0L)
        assertTrue(portableBackup.isFile && portableBackup.length() > 0L)
        assertArrayEquals("La base cifrada de origen no debe modificarse.", sourceBefore, encryptedSource.readBytes())
        assertTrue("La contraseña entregada debe limpiarse.", password.all { it == '\u0000' })
        assertFalse("No debe quedar SQLite temporal descifrado.", quedanTemporalesDescifrados())

        val restoredMetadata = backupCipher.decrypt(
            portableBackup,
            decryptedBackup,
            backupPassword.copyOf()
        )
        assertEquals(9, restoredMetadata.schemaVersion)
        assertEquals(metadata.plaintextLength, restoredMetadata.plaintextLength)

        FrameworkSQLiteDatabase.openDatabase(
            decryptedBackup.absolutePath,
            null,
            FrameworkSQLiteDatabase.OPEN_READONLY
        ).use { database ->
            database.rawQuery(
                "SELECT codigo, nombre FROM cuentas WHERE id = 1",
                null
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("101", cursor.getString(0))
                assertEquals("Caja principal", cursor.getString(1))
            }
            assertEquals(9, database.version)
            database.rawQuery("PRAGMA foreign_key_check", null).use {
                assertFalse("El respaldo no debe contener errores de claves foráneas.", it.moveToFirst())
            }
            database.rawQuery("PRAGMA integrity_check", null).use {
                assertTrue(it.moveToFirst())
                assertEquals("ok", it.getString(0))
            }
        }
    }

    @Test
    fun claveSqlCipherIncorrecta_noCreaRespaldoNiDejaTemporalDescifrado() {
        prepararBaseCifrada()
        val password = backupPassword.copyOf()
        val wrongKey = ByteArray(32).also(SecureRandom()::nextBytes)

        assertIOException {
            exporter.exportBackup(
                encryptedSource,
                portableBackup,
                password,
                wrongKey,
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(portableBackup.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun versionEsperadaIncorrecta_noCreaRespaldo() {
        prepararBaseCifrada()
        val password = backupPassword.copyOf()

        assertIOException {
            exporter.exportBackup(
                encryptedSource,
                portableBackup,
                password,
                databaseKey,
                8
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(portableBackup.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun destinoExistente_noSeSobrescribe() {
        prepararBaseCifrada()
        val protectedContent = "NO-SOBRESCRIBIR".toByteArray()
        val password = backupPassword.copyOf()
        portableBackup.writeBytes(protectedContent)

        assertIOException {
            exporter.exportBackup(
                encryptedSource,
                portableBackup,
                password,
                databaseKey,
                9
            )
        }

        assertArrayEquals(protectedContent, portableBackup.readBytes())
        assertTrue(password.all { it == '\u0000' })
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun claveLocalConLongitudIncorrecta_seRechazaYSeLimpiaLaContrasena() {
        prepararBaseCifrada()
        val password = backupPassword.copyOf()

        var failed = false
        try {
            exporter.exportBackup(
                encryptedSource,
                portableBackup,
                password,
                ByteArray(16),
                9
            )
        } catch (_: IllegalArgumentException) {
            failed = true
        }

        assertTrue("Se esperaba rechazar una clave local que no tenga 256 bits.", failed)
        assertTrue("La contraseña debe limpiarse incluso si falla la validación inicial.", password.all { it == '\u0000' })
        assertFalse(portableBackup.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    private fun prepararBaseCifrada() {
        crearBaseSQLiteValida(sqliteSource)
        migrator.convert(sqliteSource, encryptedSource, databaseKey, 9)
    }

    private fun crearBaseSQLiteValida(file: File) {
        FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null).use { database ->
            database.execSQL("PRAGMA foreign_keys = ON")
            database.execSQL(
                """
                CREATE TABLE cuentas (
                    id INTEGER PRIMARY KEY,
                    codigo TEXT NOT NULL UNIQUE,
                    nombre TEXT NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE comprobantes (
                    id INTEGER PRIMARY KEY,
                    cuentaId INTEGER NOT NULL,
                    concepto TEXT NOT NULL,
                    FOREIGN KEY(cuentaId) REFERENCES cuentas(id)
                )
                """.trimIndent()
            )
            database.execSQL(
                "INSERT INTO cuentas (id, codigo, nombre) VALUES (1, '101', 'Caja principal')"
            )
            database.execSQL(
                "INSERT INTO comprobantes (id, cuentaId, concepto) VALUES (1, 1, 'Asiento de prueba')"
            )
            database.version = 9
        }
    }

    private fun quedanTemporalesDescifrados(): Boolean =
        context.cacheDir.listFiles().orEmpty().any {
            it.name.startsWith("contamovil-exportacion-portatil-")
        }

    private fun assertIOException(block: () -> Unit) {
        var failed = false
        try {
            block()
        } catch (_: IOException) {
            failed = true
        }
        assertTrue("Se esperaba IOException.", failed)
    }
}
