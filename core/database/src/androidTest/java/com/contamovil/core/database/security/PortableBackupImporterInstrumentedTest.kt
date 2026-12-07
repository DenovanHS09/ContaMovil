package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PortableBackupImporterInstrumentedTest {

    private lateinit var context: Context
    private lateinit var directory: File
    private lateinit var sqliteSource: File
    private lateinit var sourceEncrypted: File
    private lateinit var backup: File
    private lateinit var destinationEncrypted: File

    private val backupPassword = "ContaMovil-portable-2026".toCharArray()
    private lateinit var originDatabaseKey: ByteArray
    private val migrator = DatabaseEncryptionMigrator()
    private val backupCipher = BackupFileCipher()
    private lateinit var exporter: PortableBackupExporter
    private lateinit var importer: PortableBackupImporter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        directory = File(context.cacheDir, "portable-import-${System.nanoTime()}")
        assertTrue(directory.mkdirs())

        sqliteSource = File(directory, "source.db")
        sourceEncrypted = File(directory, "source-encrypted.db")
        backup = File(directory, "transfer.cmbk")
        destinationEncrypted = File(directory, "destination-encrypted.db")

        exporter = PortableBackupExporter(context, backupCipher, migrator)
        importer = PortableBackupImporter(context, backupCipher, migrator)
    }

    @After
    fun tearDown() {
        backupPassword.fill('\u0000')
        directory.deleteRecursively()
    }

    @Test
    fun importarCmbk_creaBaseCifradaConClaveLocalNuevaYConservaDatos() {
        prepararRespaldoPortatil()

        val claveDispositivoOrigen = originDatabaseKey
        val claveDispositivoDestino = generarClave()
        assertFalse(claveDispositivoOrigen.contentEquals(claveDispositivoDestino))

        val password = backupPassword.copyOf()
        val metadata = importer.importBackup(
            source = backup,
            destination = destinationEncrypted,
            password = password,
            databaseKey = claveDispositivoDestino,
            maxSupportedSchemaVersion = 9
        )

        assertEquals(9, metadata.schemaVersion)
        assertTrue(destinationEncrypted.isFile && destinationEncrypted.length() > 0L)
        assertFalse("La salida no debe tener cabecera SQLite en claro.", tieneCabeceraSQLite(destinationEncrypted))
        assertTrue("El CMBK original debe conservarse.", backup.isFile)
        assertTrue("La base cifrada de origen no debe modificarse.", sourceEncrypted.isFile)
        assertTrue("La contraseña debe limpiarse.", password.all { it == '\u0000' })
        assertFalse("No debe quedar SQLite temporal descifrado.", quedanTemporalesDescifrados())
        assertFalse("No debe quedar staging cifrado tras una importación normal.", quedanTemporalesCifrados())

        abrirCifrada(destinationEncrypted, claveDispositivoDestino).use { database ->
            database.rawQuery(
                "SELECT codigo, nombre FROM cuentas WHERE id = 1",
                emptyArray<String>()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("101", cursor.getString(0))
                assertEquals("Caja principal", cursor.getString(1))
            }
            database.rawQuery("PRAGMA user_version", emptyArray<String>()).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(9, cursor.getInt(0))
            }
            database.rawQuery("PRAGMA foreign_key_check", emptyArray<String>()).use {
                assertFalse("No debe haber errores de claves foráneas.", it.moveToFirst())
            }
        }

        assertFalse(
            "La clave del dispositivo de origen no debe abrir la base importada.",
            puedeAbrir(destinationEncrypted, claveDispositivoOrigen)
        )
    }

    @Test
    fun nuevaImportacion_limpiaTemporalesAbandonadosPeroConservaLosRecientes() {
        prepararRespaldoPortatil()

        val cutoff = System.currentTimeMillis() - 48L * 60L * 60L * 1000L
        val stalePlaintext = File(
            context.cacheDir,
            "contamovil-importacion-portatil-abandonado.db"
        ).apply {
            writeText("temporal descifrado abandonado")
            setLastModified(cutoff)
        }
        val staleEncrypted = File(
            directory,
            "contamovil-importacion-portatil-cifrado-abandonado.db"
        ).apply {
            writeText("staging cifrado abandonado")
            setLastModified(cutoff)
        }
        val recentEncrypted = File(
            directory,
            "contamovil-importacion-portatil-cifrado-reciente.db"
        ).apply {
            writeText("staging reciente")
            setLastModified(System.currentTimeMillis())
        }

        val password = backupPassword.copyOf()
        importer.importBackup(
            backup,
            destinationEncrypted,
            password,
            generarClave(),
            9
        )

        assertFalse("Debe retirar el SQLite dejado por una ejecución anterior.", stalePlaintext.exists())
        assertFalse("Debe retirar el staging cifrado abandonado.", staleEncrypted.exists())
        assertTrue("No debe borrar un temporal reciente que podría pertenecer a otra importación.", recentEncrypted.exists())
        assertTrue("La importación nueva debe completarse.", destinationEncrypted.isFile)
        assertTrue("La contraseña debe limpiarse.", password.all { it == '\u0000' })
        assertFalse("No debe quedar SQLite temporal descifrado.", quedanTemporalesDescifrados())
    }

    @Test
    fun contrasenaIncorrecta_noCreaBaseCifradaNiDejaSQLiteTemporal() {
        prepararRespaldoPortatil()
        val claveDestino = generarClave()
        val contrasenaIncorrecta = "Esta-no-es-la-clave".toCharArray()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                contrasenaIncorrecta,
                claveDestino,
                9
            )
        }

        assertTrue(contrasenaIncorrecta.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
        assertTrue("El CMBK original debe permanecer intacto.", backup.isFile)
    }

    @Test
    fun esquemaMasNuevoQueElAdmitido_seRechazaYSeLimpiaContrasena() {
        crearBaseSQLiteValida(sqliteSource)
        backupCipher.encrypt(sqliteSource, backup, backupPassword.copyOf(), 10)
        val password = backupPassword.copyOf()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun claveLocalInvalida_seRechazaYSeLimpiaContrasena() {
        prepararRespaldoPortatil()
        val password = backupPassword.copyOf()

        assertIllegalArgumentException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                ByteArray(16),
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun versionMaximaInvalida_seRechazaYSeLimpiaContrasena() {
        prepararRespaldoPortatil()
        val password = backupPassword.copyOf()

        assertIllegalArgumentException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                0
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun respaldoInexistente_seRechazaYSeLimpiaContrasena() {
        val password = backupPassword.copyOf()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun respaldoAlterado_seRechazaYSeLimpiaContrasena() {
        prepararRespaldoPortatil()
        val bytes = backup.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        backup.writeBytes(bytes)
        val password = backupPassword.copyOf()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun sqliteInvalidoDentroDeCmbk_seRechazaSinDejarDestinoNiTemporal() {
        sqliteSource.writeBytes("esto no es una base SQLite".toByteArray())
        backupCipher.encrypt(sqliteSource, backup, backupPassword.copyOf(), 9)
        val password = backupPassword.copyOf()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                9
            )
        }

        assertTrue(password.all { it == '\u0000' })
        assertFalse(destinationEncrypted.exists())
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun destinoExistente_noSeSobrescribeYLimpiaContrasena() {
        prepararRespaldoPortatil()
        val contenidoProtegido = "NO-SOBRESCRIBIR".toByteArray()
        destinationEncrypted.writeBytes(contenidoProtegido)
        val password = backupPassword.copyOf()

        assertIOException {
            importer.importBackup(
                backup,
                destinationEncrypted,
                password,
                generarClave(),
                9
            )
        }

        assertArrayEquals(contenidoProtegido, destinationEncrypted.readBytes())
        assertTrue(password.all { it == '\u0000' })
        assertFalse(quedanTemporalesDescifrados())
    }

    @Test
    fun importacionesConcurrentes_alMismoDestinoSoloUnaPuedeInstalarse() {
        prepararRespaldoPortatil()

        val segundoImporter = PortableBackupImporter(context, backupCipher, migrator)
        val start = CountDownLatch(1)
        val finished = CountDownLatch(2)
        val successes = AtomicInteger(0)
        val expectedRejections = AtomicInteger(0)
        val unexpectedFailure = AtomicReference<Throwable?>(null)
        val passwords = listOf(backupPassword.copyOf(), backupPassword.copyOf())

        val importers = listOf(importer, segundoImporter)
        importers.forEachIndexed { index, candidate ->
            Thread {
                try {
                    start.await()
                    candidate.importBackup(
                        backup,
                        destinationEncrypted,
                        passwords[index],
                        generarClave(),
                        9
                    )
                    successes.incrementAndGet()
                } catch (_: IOException) {
                    expectedRejections.incrementAndGet()
                } catch (failure: Throwable) {
                    unexpectedFailure.compareAndSet(null, failure)
                } finally {
                    finished.countDown()
                }
            }.start()
        }

        start.countDown()
        assertTrue("Las importaciones concurrentes deben terminar.", finished.await(60, TimeUnit.SECONDS))
        unexpectedFailure.get()?.let { throw AssertionError("Falló una importación concurrente.", it) }

        assertEquals(1, successes.get())
        assertEquals(1, expectedRejections.get())
        assertTrue("La base instalada debe existir y no estar vacía.", destinationEncrypted.isFile && destinationEncrypted.length() > 0L)
        passwords.forEach { password ->
            assertTrue("Cada contraseña debe limpiarse.", password.all { it == '\\u0000' })
        }
        assertFalse("No debe quedar SQLite temporal descifrado.", quedanTemporalesDescifrados())
        assertFalse("No debe quedar staging cifrado.", quedanTemporalesCifrados())
    }

    private fun prepararRespaldoPortatil() {
        crearBaseSQLiteValida(sqliteSource)
        originDatabaseKey = generarClave()

        migrator.convert(sqliteSource, sourceEncrypted, originDatabaseKey, 9)
        exporter.exportBackup(
            source = sourceEncrypted,
            destination = backup,
            password = backupPassword.copyOf(),
            databaseKey = originDatabaseKey,
            expectedVersion = 9
        )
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

    private fun abrirCifrada(file: File, key: ByteArray): SQLCipherDatabase {
        return SQLCipherDatabase.openDatabase(
            file.absolutePath,
            key.toHex().toByteArray(Charsets.UTF_8),
            null,
            SQLCipherDatabase.OPEN_READONLY,
            null
        )
    }

    private fun puedeAbrir(file: File, key: ByteArray): Boolean =
        try {
            abrirCifrada(file, key).use { database ->
                database.rawQuery("SELECT count(*) FROM cuentas", emptyArray<String>()).use {
                    it.moveToFirst()
                }
            }
            true
        } catch (_: Exception) {
            false
        }

    private fun tieneCabeceraSQLite(file: File): Boolean {
        val header = ByteArray(16)
        file.inputStream().use { assertEquals(16, it.read(header)) }
        return header.contentEquals("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII))
    }

    private fun quedanTemporalesCifrados(): Boolean =
        directory.listFiles().orEmpty().any {
            it.name.startsWith("contamovil-importacion-portatil-cifrado-")
        }

    private fun quedanTemporalesDescifrados(): Boolean =
        context.cacheDir.listFiles().orEmpty().any {
            it.name.startsWith("contamovil-importacion-portatil-") &&
                !it.name.startsWith("contamovil-importacion-portatil-cifrado-")
        }

    private fun generarClave(): ByteArray =
        ByteArray(32).also(SecureRandom()::nextBytes)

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

    private fun assertIOException(block: () -> Unit) {
        var failed = false
        try {
            block()
        } catch (_: IOException) {
            failed = true
        }
        assertTrue("Se esperaba una IOException.", failed)
    }

    private fun assertIllegalArgumentException(block: () -> Unit) {
        var failed = false
        try {
            block()
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue("Se esperaba una IllegalArgumentException.", failed)
    }
}
