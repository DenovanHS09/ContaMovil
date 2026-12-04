package com.contamovil.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.dao.NuevoAsiento
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComprobanteDaoInstrumentedTest {
    private lateinit var db: AppDatabase

    @Before
    fun crearBase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun cerrarBase() = db.close()

    private suspend fun crearCuentas(): Pair<Long, Long> {
        val debe = db.cuentaDao().insertar(
            CuentaEntity(codigo = "101", nombre = "Caja", tipo = TipoCuenta.ACTIVO)
        )
        val haber = db.cuentaDao().insertar(
            CuentaEntity(codigo = "401", nombre = "Ingresos", tipo = TipoCuenta.INGRESO)
        )
        return debe to haber
    }

    private fun lineas(debe: Long, haber: Long) = listOf(
        NuevoAsiento(debe, 15000L, 0L, "Entrada"),
        NuevoAsiento(haber, 0L, 15000L, "Contrapartida")
    )

    @Test
    fun anularConservaAsientosYNoReutilizaNumero() = runBlocking {
        val (debe, haber) = crearCuentas()
        val primero = db.comprobanteDao().crear(20000L, "Comprobante uno", lineas(debe, haber))
        val asientosAntes = db.comprobanteDao().asientosDe(primero)
        assertEquals(2, asientosAntes.size)

        assertEquals(1, db.comprobanteDao().anular(primero, 123456L, "Anulación de prueba"))
        assertEquals(asientosAntes, db.comprobanteDao().asientosDe(primero))

        val segundo = db.comprobanteDao().crear(20001L, "Comprobante dos", lineas(debe, haber))
        assertEquals(2, db.comprobanteDao().obtener(segundo)?.numero)
        assertEquals(1, db.comprobanteDao().obtener(primero)?.numero)
    }

    @Test
    fun edicionCorrectaConservaNumeroYActualizaLineas() = runBlocking {
        val (debe, haber) = crearCuentas()
        val id = db.comprobanteDao().crear(20000L, "Original", lineas(debe, haber))
        val numeroOriginal = db.comprobanteDao().obtener(id)!!.numero
        val nuevasLineas = listOf(
            NuevoAsiento(debe, 25000L, 0L, "Importe actualizado"),
            NuevoAsiento(haber, 0L, 25000L, "Contrapartida actualizada")
        )

        db.comprobanteDao().actualizar(id, 20003L, "Editado", nuevasLineas)

        val actualizado = db.comprobanteDao().obtener(id)!!
        assertEquals(numeroOriginal, actualizado.numero)
        assertEquals("Editado", actualizado.concepto)
        assertEquals(20003L, actualizado.fecha)
        assertEquals(nuevasLineas.map { it.debito to it.credito }, db.comprobanteDao().asientosDe(id).map { it.debito to it.credito })
    }

    @Test
    fun edicionFallidaNoDestruyeCabeceraNiAsientos() = runBlocking {
        val (debe, haber) = crearCuentas()
        val id = db.comprobanteDao().crear(20000L, "Original", lineas(debe, haber))
        val cabeceraAntes = db.comprobanteDao().obtener(id)
        val asientosAntes = db.comprobanteDao().asientosDe(id)

        // Fuerza un fallo de SQLite después de actualizar la cabecera y borrar las líneas.
        // La transacción debe restaurar ambas operaciones.
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER rechazar_asiento_actualizacion BEFORE INSERT ON asientos " +
                "BEGIN SELECT RAISE(ABORT, 'fallo de prueba'); END"
        )
        val error = runCatching {
            db.comprobanteDao().actualizar(
                id, 20002L, "Cambio que debe revertirse",
                listOf(NuevoAsiento(debe, 22000L, 0L, "Debe nuevo"), NuevoAsiento(haber, 0L, 22000L, "Haber nuevo"))
            )
        }

        assertTrue(error.isFailure)
        assertEquals(cabeceraAntes, db.comprobanteDao().obtener(id))
        assertEquals(asientosAntes, db.comprobanteDao().asientosDe(id))
    }

    @Test
    fun informesExcluyenComprobantesAnulados() = runBlocking {
        val (debe, haber) = crearCuentas()
        val vigente = db.comprobanteDao().crear(20000L, "Vigente", lineas(debe, haber))
        val anulado = db.comprobanteDao().crear(20001L, "Anulado", lineas(debe, haber))
        db.comprobanteDao().anular(anulado, 123456L, "Prueba")

        val diario = db.informeDao().diario(0L, 30000L)
        val mayor = db.informeDao().mayor(debe, 0L, 30000L)
        val balance = db.informeDao().balance(0L, 30000L)
        val saldoAnterior = db.informeDao().saldoAnterior(debe, 30000L)
        assertTrue(diario.isNotEmpty())
        assertTrue(diario.all { it.comprobanteId == vigente })
        assertFalse(diario.any { it.comprobanteId == anulado })
        assertEquals(1, mayor.size)
        assertEquals(15000L, saldoAnterior)
        assertEquals(2, balance.size)
        assertTrue(balance.all { it.debitos == 15000L || it.creditos == 15000L })
        assertNotNull(db.comprobanteDao().obtener(anulado))
        assertEquals(2, db.comprobanteDao().asientosDe(anulado).size)
    }
}
