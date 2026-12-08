package com.contamovil.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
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
}
