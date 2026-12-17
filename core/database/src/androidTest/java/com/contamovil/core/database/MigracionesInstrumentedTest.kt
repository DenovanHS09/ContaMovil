package com.contamovil.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigracionesInstrumentedTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migracion7A9ConservaDatosYAgregaCamposDeAnulacion() {
        val nombre = "migracion-7-9"
        helper.createDatabase(nombre, 7).apply {
            execSQL("INSERT INTO cuentas (id,codigo,nombre,tipo,naturaleza,nivel,cuentaPadreId,aceptaMovimientos,activa,codigoHasta) VALUES (1,'101','Caja','ACTIVO','DEUDORA',3,NULL,1,1,NULL)")
            execSQL("INSERT INTO comprobantes (id,numero,fecha,concepto,creadoEn,modificadoEn) VALUES (1,17,20000,'Comprobante histórico',1000,NULL)")
            close()
        }

        val db = helper.runMigrationsAndValidate(nombre, 9, true, MIGRACION_7_8, MIGRACION_8_9)
        db.query("SELECT numero, concepto, anuladoEn, motivoAnulacion FROM comprobantes WHERE id = 1").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(17, cursor.getInt(0))
            assertEquals("Comprobante histórico", cursor.getString(1))
            assertEquals(true, cursor.isNull(2))
            assertEquals(true, cursor.isNull(3))
        }
        db.close()
    }

    @Test
    fun migracion9A10CreaInventariosSinAlterarComprobantesExistentes() {
        val nombre = "migracion-9-10-inventarios"
        val db = helper.createDatabase(nombre, 9)
        db.execSQL("INSERT INTO cuentas (id,codigo,nombre,tipo,naturaleza,nivel,cuentaPadreId,aceptaMovimientos,activa,codigoHasta) VALUES (1,'101','Caja','ACTIVO','DEUDORA',3,NULL,1,1,NULL)")
        db.execSQL("INSERT INTO comprobantes (id,numero,fecha,concepto,creadoEn,modificadoEn,anuladoEn,motivoAnulacion) VALUES (1,27,21000,'Comprobante previo a inventarios',2000,NULL,NULL,NULL)")

        MIGRACION_9_10.migrate(db)

        val tablasEsperadas = setOf(
            "productos", "almacenes", "existencias", "clientes_inventario",
            "listas_precios", "precios_productos", "movimientos_inventario",
            "detalles_movimiento_inventario"
        )
        val tablas = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) tablas += cursor.getString(0)
        }
        assertEquals(true, tablasEsperadas.all { it in tablas })

        db.query("SELECT numero, concepto FROM comprobantes WHERE id = 1").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(27, cursor.getInt(0))
            assertEquals("Comprobante previo a inventarios", cursor.getString(1))
        }

        db.query("PRAGMA foreign_key_list('existencias')").use { cursor ->
            assertEquals(2, cursor.count)
        }
        db.query("PRAGMA foreign_key_check").use { cursor ->
            assertEquals(0, cursor.count)
        }
        db.close()
    }

    @Test
    fun migracion10A11ConservaMovimientosYAgregaConfiguracionMonotonica() {
        val nombre = "migracion-10-11"
        val db = helper.createDatabase(nombre, 9)
        MIGRACION_9_10.migrate(db)
        db.execSQL("INSERT INTO almacenes (id,codigo,nombre,activo,creadoEn) VALUES (1,'A-01','Almacén histórico',1,100)")
        db.execSQL("INSERT INTO movimientos_inventario (id,numero,tipo,fecha,almacenDestinoId,creadoEn) VALUES (1,15,'ENTRADA',21000,1,200)")
        MIGRACION_10_11.migrate(db)

        val tablas = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) tablas += cursor.getString(0)
        }
        assertTrue(tablas.contains("conceptos_inventario"))
        assertTrue(tablas.contains("inventario_configuracion"))
        db.query("SELECT numero, numeroControl, conceptoId FROM movimientos_inventario WHERE id = 1").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(15L, cursor.getLong(0))
            assertTrue(cursor.isNull(1))
            assertTrue(cursor.isNull(2))
        }
        db.query("PRAGMA foreign_key_check").use { cursor -> assertEquals(0, cursor.count) }
        db.close()
    }

    @Test
    fun cadena9A13RoomValidaEsquemaFinalYConservaHistorialDeInventario() {
        val nombre = "migracion-9-13-room-validada"
        val legacy = helper.createDatabase(nombre, 9)
        MIGRACION_9_10.migrate(legacy)
        legacy.execSQL("INSERT INTO almacenes (id,codigo,nombre,activo,creadoEn) VALUES (1,'A-09','Almacén legado',1,900)")
        legacy.execSQL("INSERT INTO movimientos_inventario (id,numero,tipo,fecha,almacenDestinoId,creadoEn) VALUES (1,900,'ENTRADA',22000,1,901)")
        legacy.execSQL(
            "INSERT INTO productos (id,codigo,nombre,descripcion,unidadMedida,permiteFraccion,activo,creadoEn,actualizadoEn) " +
                "VALUES (1,'P-LEG','Producto legado',NULL,'kg',1,1,903,NULL)"
        )
        legacy.execSQL(
            "INSERT INTO existencias (id,productoId,almacenId,cantidadMilli,minimoMilli,costoPromedioCentavos,actualizadoEn) " +
                "VALUES (1,1,1,850000,1250,1478,904)"
        )
        legacy.execSQL(
            "INSERT INTO detalles_movimiento_inventario (id,movimientoId,productoId,cantidadMilli,costoUnitarioCentavos,precioUnitarioCentavos) " +
                "VALUES (1,1,1,850000,1478,NULL)"
        )
        legacy.version = 10
        legacy.close()

        // La apertura con Room ejecuta 10->11, 11->12 y 12->13, y compara el esquema
        // resultante con AppDatabase (incluidos índices, columnas y FK).
        val room = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
            nombre
        )
            .addMigrations(MIGRACION_10_11, MIGRACION_11_12, MIGRACION_12_13)
            .allowMainThreadQueries()
            .build()

        try {
            val database = room.openHelper.writableDatabase
            assertEquals(13, database.version)

            database.query(
                "SELECT numero, tipo, fecha, numeroControl, conceptoId FROM movimientos_inventario WHERE id = 1"
            ).use { cursor ->
                assertEquals(1, cursor.count)
                cursor.moveToFirst()
                assertEquals(900L, cursor.getLong(0))
                assertEquals("ENTRADA", cursor.getString(1))
                assertEquals(22000L, cursor.getLong(2))
                assertTrue(cursor.isNull(3))
                assertTrue(cursor.isNull(4))
            }

            database.execSQL(
                "INSERT INTO conceptos_inventario (id,categoria,descripcion,activo,creadoEn) " +
                    "VALUES (1,'ENTRADA','Compra heredada validada',1,902)"
            )
            database.execSQL("UPDATE movimientos_inventario SET conceptoId = 1 WHERE id = 1")
            database.query(
                "SELECT c.descripcion FROM movimientos_inventario m " +
                    "INNER JOIN conceptos_inventario c ON c.id = m.conceptoId WHERE m.id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Compra heredada validada", cursor.getString(0))
            }
            database.query(
                "SELECT cantidadE5,minimoE5,costoPromedioMicroCentavos FROM existencias WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(85_000_000L, cursor.getLong(0))
                assertEquals(125_000L, cursor.getLong(1))
                assertEquals(1_478_000_000L, cursor.getLong(2))
            }
            database.query(
                "SELECT cantidadE5,costoUnitarioMicroCentavos FROM detalles_movimiento_inventario WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(85_000_000L, cursor.getLong(0))
                assertEquals(1_478_000_000L, cursor.getLong(1))
            }
            database.query("PRAGMA foreign_key_check").use { cursor ->
                assertEquals(0, cursor.count)
            }
        } finally {
            room.close()
            InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(nombre)
        }
    }
}
