package com.contamovil.core.database.security

import android.content.Context
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.contamovil.core.database.MIGRACION_9_10
import com.contamovil.core.database.MIGRACION_10_11
import com.contamovil.core.database.MIGRACION_11_12
import com.contamovil.core.database.MIGRACION_12_13
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.AppDatabase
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
    private val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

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
        backupPassword.fill(Char.MIN_VALUE)
        databaseKey.fill(0)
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
        assertTrue("La contraseña entregada debe limpiarse.", password.all { it == Char.MIN_VALUE })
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
    fun cicloCmbkV13_exportaImportaYRoomReabreInventarioCompleto() {
        val sourceRoom = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            sqliteSource.absolutePath
        ).allowMainThreadQueries().build()

        try {
            val database = sourceRoom.openHelper.writableDatabase
            database.execSQL(
                "INSERT INTO productos (id,codigo,nombre,descripcion,unidadMedida,permiteFraccion,activo,creadoEn,actualizadoEn) " +
                    "VALUES (1,'P-11','Arroz',NULL,'kg',1,1,1000,NULL)"
            )
            database.execSQL(
                "INSERT INTO almacenes (id,codigo,nombre,descripcion,ubicacion,activo,creadoEn,actualizadoEn) " +
                    "VALUES (1,'A-11','Almacén principal',NULL,NULL,1,1000,NULL)"
            )
            database.execSQL(
                "INSERT INTO conceptos_inventario (id,categoria,descripcion,activo,creadoEn,actualizadoEn) " +
                    "VALUES (1,'ENTRADA','Compra a proveedor',1,1000,NULL)"
            )
            database.execSQL(
                "INSERT INTO movimientos_inventario " +
                    "(id,numero,tipo,fecha,almacenOrigenId,almacenDestinoId,clienteId,comprobanteId,referencia,observaciones,creadoEn,numeroControl,conceptoId) " +
                    "VALUES (1,15,'ENTRADA',22000,NULL,1,NULL,NULL,'FAC-15','Entrada de inventario v13',1001,'00015',1)"
            )
            database.execSQL(
                "INSERT INTO detalles_movimiento_inventario " +
                    "(id,movimientoId,productoId,cantidadMilli,costoUnitarioCentavos,precioUnitarioCentavos,cantidadE5,costoUnitarioMicroCentavos) " +
                    "VALUES (1,1,1,850000,1478,NULL,85000000,1477647059)"
            )
            database.execSQL(
                "INSERT INTO existencias " +
                    "(id,productoId,almacenId,cantidadMilli,minimoMilli,costoPromedioCentavos,actualizadoEn,cantidadE5,minimoE5,costoPromedioMicroCentavos) " +
                    "VALUES (1,1,1,850000,0,1478,1002,85000000,0,1477647059)"
            )
            database.execSQL(
                "INSERT INTO inventario_configuracion (id,fechaOperativa,actualizadoEn) VALUES (1,22000,1003)"
            )
        } finally {
            sourceRoom.close()
        }

        migrator.convert(sqliteSource, encryptedSource, databaseKey, 13)
        val exportPassword = backupPassword.copyOf()
        val exported = exporter.exportBackup(
            encryptedSource,
            portableBackup,
            exportPassword,
            databaseKey,
            13
        )
        assertEquals(13, exported.schemaVersion)
        assertTrue(exportPassword.all { it == Char.MIN_VALUE })

        val destinationEncrypted = File(directory, "imported-encrypted.db")
        val destinationKey = ByteArray(32).also(SecureRandom()::nextBytes)
        try {
            val importPassword = backupPassword.copyOf()
            val imported = PortableBackupImporter(context, backupCipher, migrator).importBackup(
                portableBackup,
                destinationEncrypted,
                importPassword,
                destinationKey,
                13
            )
            assertEquals(13, imported.schemaVersion)
            assertTrue(importPassword.all { it == Char.MIN_VALUE })

            migrator.exportPlaintext(
                destinationEncrypted,
                decryptedBackup,
                destinationKey,
                13
            )

            // Reabrir con Room comprueba también el identity hash y el esquema v13,
            // no solo que el contenedor CMBK descifre bytes válidos.
            val restoredRoom = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                decryptedBackup.absolutePath
            ).allowMainThreadQueries().build()
            try {
                val restored = restoredRoom.openHelper.writableDatabase
                assertEquals(13, restored.version)
                restored.query(
                    "SELECT m.numeroControl,c.descripcion,d.cantidadE5,e.costoPromedioMicroCentavos " +
                        "FROM movimientos_inventario m " +
                        "JOIN conceptos_inventario c ON c.id=m.conceptoId " +
                        "JOIN detalles_movimiento_inventario d ON d.movimientoId=m.id " +
                        "JOIN existencias e ON e.productoId=d.productoId AND e.almacenId=m.almacenDestinoId " +
                        "WHERE m.id=1"
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("00015", cursor.getString(0))
                    assertEquals("Compra a proveedor", cursor.getString(1))
                    assertEquals(85000000L, cursor.getLong(2))
                    assertEquals(1477647059L, cursor.getLong(3))
                }
                restored.query(
                    "SELECT fechaOperativa FROM inventario_configuracion WHERE id=1"
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(22000L, cursor.getLong(0))
                }
                restored.query("PRAGMA foreign_key_check").use { cursor ->
                    assertFalse("El inventario restaurado debe conservar sus claves foráneas.", cursor.moveToFirst())
                }
                restored.query("PRAGMA integrity_check").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("ok", cursor.getString(0))
                }
            } finally {
                restoredRoom.close()
            }
        } finally {
            destinationKey.fill(0)
        }
    }

    @Test
    fun cicloCmbkV9_restauracionAntiguaMigraRoomHastaV13() {
        val legacyName = "portable-v9-${System.nanoTime()}.db"
        val legacyDatabase = migrationHelper.createDatabase(legacyName, 9)
        legacyDatabase.execSQL(
            "INSERT INTO cuentas (id,codigo,nombre,tipo,naturaleza,nivel,cuentaPadreId,aceptaMovimientos,activa,codigoHasta) " +
                "VALUES (1,'101','Caja histórica','ACTIVO','DEUDORA',3,NULL,1,1,NULL)"
        )
        legacyDatabase.execSQL(
            "INSERT INTO comprobantes (id,numero,fecha,concepto,creadoEn,modificadoEn,anuladoEn,motivoAnulacion) " +
                "VALUES (1,27,21000,'Comprobante anterior a inventarios',2000,NULL,NULL,NULL)"
        )
        legacyDatabase.close()

        val legacyPlaintext = context.getDatabasePath(legacyName)
        val legacyEncrypted = File(directory, "legacy-v9-encrypted.db")
        val restoredEncrypted = File(directory, "restored-v9-encrypted.db")
        val restoredPlaintext = File(directory, "restored-v9.db")
        val portable = File(directory, "legacy-v9.cmbk")
        val originKey = ByteArray(32).also(SecureRandom()::nextBytes)
        val destinationKey = ByteArray(32).also(SecureRandom()::nextBytes)

        try {
            migrator.convert(legacyPlaintext, legacyEncrypted, originKey, 9)
            val exported = exporter.exportBackup(
                legacyEncrypted, portable, backupPassword.copyOf(), originKey, 9
            )
            assertEquals(9, exported.schemaVersion)

            val imported = PortableBackupImporter(context, backupCipher, migrator).importBackup(
                portable, restoredEncrypted, backupPassword.copyOf(), destinationKey, 13
            )
            assertEquals(9, imported.schemaVersion)

            migrator.exportPlaintext(restoredEncrypted, restoredPlaintext, destinationKey, 9)
            val restoredRoom = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                restoredPlaintext.absolutePath
            )
                .addMigrations(MIGRACION_9_10, MIGRACION_10_11, MIGRACION_11_12, MIGRACION_12_13)
                .allowMainThreadQueries()
                .build()
            try {
                val restored = restoredRoom.openHelper.writableDatabase
                assertEquals(13, restored.version)
                restored.query("SELECT codigo,nombre FROM cuentas WHERE id=1").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("101", cursor.getString(0))
                    assertEquals("Caja histórica", cursor.getString(1))
                }
                restored.query("SELECT numero,concepto FROM comprobantes WHERE id=1").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(27L, cursor.getLong(0))
                    assertEquals("Comprobante anterior a inventarios", cursor.getString(1))
                }
                restored.query(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN " +
                        "('productos','almacenes','existencias','conceptos_inventario','inventario_configuracion')"
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(5, cursor.getInt(0))
                }
                restored.query("PRAGMA foreign_key_check").use { cursor ->
                    assertFalse("La restauración antigua debe conservar las claves foráneas.", cursor.moveToFirst())
                }
                restored.query("PRAGMA integrity_check").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("ok", cursor.getString(0))
                }
            } finally {
                restoredRoom.close()
            }
        } finally {
            originKey.fill(0)
            destinationKey.fill(0)
            context.deleteDatabase(legacyName)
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

        assertTrue(password.all { it == Char.MIN_VALUE })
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

        assertTrue(password.all { it == Char.MIN_VALUE })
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
        assertTrue(password.all { it == Char.MIN_VALUE })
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
        assertTrue("La contraseña debe limpiarse incluso si falla la validación inicial.", password.all { it == Char.MIN_VALUE })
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
