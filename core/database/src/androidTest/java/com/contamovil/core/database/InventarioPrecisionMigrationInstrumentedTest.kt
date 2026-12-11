package com.contamovil.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InventarioPrecisionMigrationInstrumentedTest {

    @Test
    fun migracionV11AV12_convierteCantidadesYCostoSinPerderValor() {
        withLegacyDatabase { db ->
            db.execSQL("INSERT INTO existencias VALUES (1, 850000, 1250, 1478)")
            db.execSQL("INSERT INTO detalles_movimiento_inventario VALUES (1, 850000, 1478)")

            db.beginTransaction()
            try {
                MIGRACION_11_12.migrate(db)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }

            db.query("SELECT cantidadE5,minimoE5,costoPromedioMicroCentavos FROM existencias WHERE id=1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(85_000_000L, cursor.getLong(0))
                assertEquals(125_000L, cursor.getLong(1))
                assertEquals(1_478_000_000L, cursor.getLong(2))
            }
            db.query("SELECT cantidadE5,costoUnitarioMicroCentavos FROM detalles_movimiento_inventario WHERE id=1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(85_000_000L, cursor.getLong(0))
                assertEquals(1_478_000_000L, cursor.getLong(1))
            }
        }
    }

    @Test
    fun migracionV11AV12_siHayDesbordamientoRevierteTodaLaOperacion() {
        withLegacyDatabase { db ->
            db.execSQL("INSERT INTO existencias VALUES (1, 1, 0, 9223372036854775807)")
            db.execSQL("INSERT INTO detalles_movimiento_inventario VALUES (1, 1, 1)")

            db.beginTransaction()
            val failure = runCatching { MIGRACION_11_12.migrate(db) }
            db.endTransaction()

            assertTrue("La migración debe rechazar el desbordamiento.", failure.isFailure)
            db.query("PRAGMA table_info(existencias)").use { cursor ->
                var foundModernColumn = false
                while (cursor.moveToNext()) {
                    if (cursor.getString(1) == "cantidadE5") foundModernColumn = true
                }
                assertEquals("La transacción debe retirar también las columnas añadidas.", false, foundModernColumn)
            }
        }
    }

    @Test
    fun migracionV11AV12_rechazaDesbordamientoEnDetalleYValoresNegativos() {
        withLegacyDatabase { db ->
            db.execSQL("INSERT INTO existencias VALUES (1, 1, 0, 1)")
            db.execSQL("INSERT INTO detalles_movimiento_inventario VALUES (1, 9223372036854775807, 1)")
            db.beginTransaction()
            val detailOverflow = runCatching { MIGRACION_11_12.migrate(db) }
            db.endTransaction()
            assertTrue("La conversión de cantidades de detalle debe detectar overflow.", detailOverflow.isFailure)

            db.execSQL("DELETE FROM existencias")
            db.execSQL("DELETE FROM detalles_movimiento_inventario")
            db.execSQL("INSERT INTO existencias VALUES (1, -1, 0, 1)")
            db.beginTransaction()
            val negativeValue = runCatching { MIGRACION_11_12.migrate(db) }
            db.endTransaction()
            assertTrue("La migración debe rechazar cantidades históricas negativas.", negativeValue.isFailure)
        }
    }

    private fun withLegacyDatabase(block: (SupportSQLiteDatabase) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "inventory-v11-" + System.nanoTime() + ".db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE existencias (" +
                                "id INTEGER PRIMARY KEY, cantidadMilli INTEGER NOT NULL, " +
                                "minimoMilli INTEGER NOT NULL, costoPromedioCentavos INTEGER NOT NULL)"
                        )
                        db.execSQL(
                            "CREATE TABLE detalles_movimiento_inventario (" +
                                "id INTEGER PRIMARY KEY, cantidadMilli INTEGER NOT NULL, " +
                                "costoUnitarioCentavos INTEGER NOT NULL)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        try {
            block(helper.writableDatabase)
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }
}
