package com.contamovil.feature.contabilidad.export

import com.contamovil.core.database.dao.FilaBalance
import com.contamovil.core.database.dao.LineaDiario
import com.contamovil.core.database.dao.LineaMayor
import com.contamovil.feature.contabilidad.data.SaldosNiveles
import com.contamovil.feature.contabilidad.ui.MayorFila
import com.contamovil.feature.contabilidad.ui.MayorUi
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReporteBuilderTest {

    private val desde = 20_454L   // 2026-01-01
    private val hasta = 20_783L   // 2026-11-26

    @Test
    fun diarioIncluyeTotalesYSeparaComprobantes() {
        val lineas = listOf(
            LineaDiario(1, 1, desde, "Compra", "101", "Caja", 10_000, 0),
            LineaDiario(1, 1, desde, "Compra", "405", "Cuentas por Pagar", 0, 10_000),
            LineaDiario(2, 2, desde, "Venta", "101", "Caja", 500, 0),
            LineaDiario(2, 2, desde, "Venta", "900", "Ventas", 0, 500)
        )
        val r = ReporteBuilder.diario(lineas, desde, hasta, "26/11/2026 10:00")
        assertEquals(5, r.filas.size)                        // 4 líneas + totales
        assertEquals(7, r.columnas.size)
        assertTrue(r.filas.all { it.celdas.size == r.columnas.size })
        assertFalse(r.filas[1].lineaArriba)                  // misma partida
        assertTrue(r.filas[2].lineaArriba)                   // cambia el comprobante
        val total = r.filas.last()
        assertEquals(10_500L, total.celdas[5].centavos)
        assertEquals(10_500L, total.celdas[6].centavos)
        assertEquals("contamovil-diario-20260101-20261126", r.nombreArchivo)
    }

    @Test
    fun importesEnCeroSeDejanEnBlancoEnDiario() {
        val r = ReporteBuilder.diario(
            listOf(LineaDiario(1, 1, desde, "X", "101", "Caja", 100, 0)), desde, hasta, "g"
        )
        assertEquals("", r.filas[0].celdas[6].texto)
        assertNull(r.filas[0].celdas[6].centavos)
    }

    @Test
    fun balanceSumaSaldosYSeMantieneCuadrado() {
        val filas = listOf(
            FilaBalance("101", "Caja", 0, 10_000, 2_500),
            FilaBalance("405", "Cuentas por Pagar", 0, 0, 7_500)
        )
        val r = ReporteBuilder.balance(filas, desde, hasta, "g")
        val total = r.filas.last()
        assertEquals(10_000L, total.celdas[3].centavos)
        assertEquals(10_000L, total.celdas[4].centavos)
        assertEquals(0L, total.celdas[5].centavos)           // saldo final total = 0
        assertEquals(7_500L, r.filas[0].celdas[5].centavos)  // saldo deudor positivo
        assertEquals(-7_500L, r.filas[1].celdas[5].centavos) // saldo acreedor negativo
        assertTrue(r.columnas[5].esSaldo)
    }

    @Test
    fun mayorLlevaSaldoAnteriorLineasYSaldoFinal() {
        val m = MayorUi(
            saldoAnterior = 1_000,
            filas = listOf(
                MayorFila(LineaMayor(1, desde, "Compra", "", 500, 0), 1_500),
                MayorFila(LineaMayor(2, desde, "Pago", "Efectivo", 0, 200), 1_300)
            ),
            totalDebitos = 500, totalCreditos = 200, saldoFinal = 1_300
        )
        val r = ReporteBuilder.mayor("101 Efectivo en Caja", m, desde, hasta, "g")
        assertEquals(4, r.filas.size)                        // saldo anterior + 2 líneas + totales
        assertEquals("Saldo anterior", r.filas[0].celdas[2].texto)
        assertEquals(1_300L, r.filas.last().celdas[6].centavos)
        assertEquals("Cuenta: 101 Efectivo en Caja", r.lineasInfo.first())
        assertEquals("contamovil-mayor-101-20260101-20261126", r.nombreArchivo)
    }

    @Test
    fun saldosRespetaNivelFiltroYMarcaElControl() {
        val cuentas = listOf(
            CuentaEntity(id = 1, codigo = "10", nombre = "ACTIVOS", tipo = TipoCuenta.ACTIVO, nivel = 1),
            CuentaEntity(id = 2, codigo = "101", nombre = "Caja", tipo = TipoCuenta.ACTIVO, nivel = 2, cuentaPadreId = 1),
            CuentaEntity(id = 3, codigo = "109", nombre = "Banco", tipo = TipoCuenta.ACTIVO, nivel = 2, cuentaPadreId = 1),
            CuentaEntity(id = 4, codigo = "20", nombre = "PASIVOS", tipo = TipoCuenta.PASIVO, nivel = 1),
            CuentaEntity(id = 5, codigo = "405", nombre = "Por Pagar", tipo = TipoCuenta.PASIVO, nivel = 2, cuentaPadreId = 4)
        )
        val datos = SaldosNiveles.construir(
            cuentas,
            listOf(FilaBalance("101", "Caja", 0, 10_000, 0), FilaBalance("405", "x", 0, 0, 10_000))
        )
        val soloGrupos = ReporteBuilder.saldos(datos, 1, false, desde, hasta, "g")
        assertEquals(2 + 2, soloGrupos.filas.size)           // 2 grupos + totales + control
        val conVacias = ReporteBuilder.saldos(datos, 2, false, desde, hasta, "g")
        assertEquals(5 + 2, conVacias.filas.size)
        val sinVacias = ReporteBuilder.saldos(datos, 2, true, desde, hasta, "g")
        assertEquals(4 + 2, sinVacias.filas.size)            // 109 no tiene movimiento y se oculta
        assertEquals("Cuadra", sinVacias.filas.last().celdas[6].texto)
        assertEquals(1, sinVacias.columnaSangria)
        assertEquals(1, sinVacias.filas.first { it.celdas[0].texto == "101" }.sangria)
        assertTrue(sinVacias.lineasInfo.any { it.contains("Subgrupos") })
    }
}
