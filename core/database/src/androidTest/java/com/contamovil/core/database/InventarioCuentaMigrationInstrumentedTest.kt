package com.contamovil.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InventarioCuentaMigrationInstrumentedTest {

    @Test
    fun migracionV12AV13_agregaCuentaContableNullableYProtegeLaReferencia() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "inventory-account-v12-${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE cuentas (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, codigo TEXT NOT NULL, nombre TEXT NOT NULL)")
                        db.execSQL("CREATE UNIQUE INDEX index_cuentas_codigo ON cuentas(codigo)")
                        db.execSQL("""CREATE TABLE productos (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            codigo TEXT NOT NULL, nombre TEXT NOT NULL, descripcion TEXT,
                            unidadMedida TEXT NOT NULL, permiteFraccion INTEGER NOT NULL,
                            activo INTEGER NOT NULL, creadoEn INTEGER NOT NULL, actualizadoEn INTEGER)""")
                        db.execSQL("CREATE UNIQUE INDEX index_productos_codigo ON productos(codigo)")
                        db.execSQL("CREATE INDEX index_productos_nombre ON productos(nombre)")
                        db.execSQL("INSERT INTO cuentas(id,codigo,nombre) VALUES(1,'101','Inventario')")
                        db.execSQL("INSERT INTO productos(id,codigo,nombre,unidadMedida,permiteFraccion,activo,creadoEn) VALUES(1,'P-1','Producto legado','unidad',0,1,1)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            val db = helper.writableDatabase
            MIGRACION_12_13.migrate(db)
            db.query("SELECT cuentaContableId FROM productos WHERE id=1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
            }
            db.execSQL("UPDATE productos SET cuentaContableId=1 WHERE id=1")
            db.query("SELECT cuentaContableId FROM productos WHERE id=1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(0))
            }
            var foundIndex = false
            db.query("PRAGMA index_list(productos)").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "index_productos_cuentaContableId") foundIndex = true
                }
            }
            assertTrue("Debe existir un índice para la cuenta contable.", foundIndex)
            var foundForeignKey = false
            db.query("PRAGMA foreign_key_list(productos)").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(2) == "cuentas" && cursor.getString(3) == "cuentaContableId") {
                        foundForeignKey = true
                    }
                }
            }
            assertTrue("La cuenta debe conservar integridad referencial.", foundForeignKey)
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
