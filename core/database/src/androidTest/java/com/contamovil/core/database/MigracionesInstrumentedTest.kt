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
}
