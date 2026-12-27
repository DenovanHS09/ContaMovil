package com.contamovil.feature.contabilidad.ui

import com.contamovil.core.database.dao.FilaBalance
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumenEconomicoTest {
    private val cuentas = listOf(
        CuentaEntity(id = 1, codigo = "101", nombre = "Caja", tipo = TipoCuenta.ACTIVO),
        CuentaEntity(id = 2, codigo = "201", nombre = "Proveedores", tipo = TipoCuenta.PASIVO),
        CuentaEntity(id = 3, codigo = "301", nombre = "Capital", tipo = TipoCuenta.PATRIMONIO),
        CuentaEntity(id = 4, codigo = "401", nombre = "Ventas", tipo = TipoCuenta.INGRESO),
        CuentaEntity(id = 5, codigo = "501", nombre = "Gastos", tipo = TipoCuenta.GASTO)
    )

    @Test fun calculaSaldosRespetandoLaNaturalezaDeCadaCuenta() {
        val filas = listOf(
            FilaBalance("101", "Caja", 0, 15_000, 0),
            FilaBalance("201", "Proveedores", 0, 0, 4_000),
            FilaBalance("301", "Capital", 0, 0, 6_000),
            FilaBalance("401", "Ventas", -2_000, 0, 8_000),
            FilaBalance("501", "Gastos", 2_000, 3_000, 0)
        )
        val r = ResumenEconomico.calcular(filas, cuentas)
        assertEquals(8_000L, r.ingresos)
        assertEquals(3_000L, r.gastos)
        assertEquals(5_000L, r.resultado)
        assertEquals(15_000L, r.activos)
        assertEquals(10_000L, r.pasivosPatrimonio)
        assertEquals(18_000L, r.totalDebitos)
        assertEquals(18_000L, r.totalCreditos)
        assertEquals(0L, r.saldoGlobal)
        assertTrue(r.balanceCuadra)
    }

    @Test fun ingresosYGastosDelPeriodoNoArrastranSaldosDePeriodosAnteriores() {
        val filas = listOf(
            FilaBalance("101", "Caja", 0, 1_000, 300),
            FilaBalance("401", "Ventas", -500, 0, 1_000),
            FilaBalance("501", "Gastos", 500, 300, 0)
        )
        val r = ResumenEconomico.calcular(filas, cuentas)
        assertEquals(1_000L, r.ingresos)
        assertEquals(300L, r.gastos)
        assertEquals(700L, r.resultado)
        assertTrue(r.balanceCuadra)
    }

    @Test fun incorporaSaldosInicialesEnLaConciliacion() {
        val filas = listOf(
            FilaBalance("101", "Caja", 7_000, 1_000, 0),
            FilaBalance("201", "Proveedores", -7_000, 0, 1_000)
        )
        val r = ResumenEconomico.calcular(filas, cuentas)
        assertEquals(8_000L, r.activos)
        assertEquals(8_000L, r.pasivosPatrimonio)
        assertEquals(0L, r.saldoGlobal)
        assertTrue(r.balanceCuadra)
    }

    @Test fun noMarcaComoEquilibradoUnBalanceVacioONoConciliado() {
        assertFalse(ResumenEconomico.calcular(emptyList(), cuentas).balanceCuadra)
        val r = ResumenEconomico.calcular(listOf(FilaBalance("101", "Caja", 0, 100, 0)), cuentas)
        assertFalse(r.balanceCuadra)
    }

    @Test fun identificaCuentasSinClasificarYNoLasOcultaDelControl() {
        val r = ResumenEconomico.calcular(
            listOf(FilaBalance("101", "Caja", 0, 100, 100), FilaBalance("999", "No clasificada", 0, 0, 0)),
            cuentas
        )
        assertEquals(1, r.cuentasSinClasificar)
        assertFalse(r.balanceCuadra)
    }
}
