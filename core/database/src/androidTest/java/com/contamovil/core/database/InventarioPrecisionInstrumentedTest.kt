package com.contamovil.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.contamovil.core.database.inventory.InventarioPrecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class InventarioPrecisionInstrumentedTest {

    @Test
    fun cantidadAdmiteCincoDecimalesYRechazaMasPrecision() {
        assertEquals(123_456L, InventarioPrecision.cantidadEscalada(BigDecimal("1.23456")))
        assertEquals(100_000L, InventarioPrecision.cantidadEscalada(BigDecimal("1")))
        assertTrue(runCatching {
            InventarioPrecision.cantidadEscalada(BigDecimal("1.234567"))
        }.isFailure)
        assertTrue(runCatching {
            InventarioPrecision.cantidadEscalada(BigDecimal.ZERO)
        }.isFailure)
    }

    @Test
    fun migracionDeCantidadLegacyConservaMagnitudYDetectaDesbordamiento() {
        assertEquals(123_400L, InventarioPrecision.cantidadLegacyAModerno(1_234L))
        assertEquals(0L, InventarioPrecision.cantidadLegacyAModerno(0L))
        assertTrue(runCatching {
            InventarioPrecision.cantidadLegacyAModerno(Long.MAX_VALUE)
        }.isFailure)
        assertTrue(runCatching {
            InventarioPrecision.cantidadLegacyAModerno(-1L)
        }.isFailure)
    }

    @Test
    fun costoHistoricoSeConvierteSinAlterarSuValorYDetectaDesbordamiento() {
        assertEquals(
            1_200_000_000L,
            InventarioPrecision.costoLegacyAMicroCentavos(1_200L)
        )
        assertTrue(runCatching {
            InventarioPrecision.costoLegacyAMicroCentavos(Long.MAX_VALUE)
        }.isFailure)
        assertTrue(runCatching {
            InventarioPrecision.costoLegacyAMicroCentavos(-1L)
        }.isFailure)
    }

    @Test
    fun costoUnitarioSeDerivaDelTotalSinPerderPrecisionSubcentavo() {
        // 850 kg por 12 560,00 CUP = 14,77647059 CUP/kg.
        val cantidad = InventarioPrecision.cantidadEscalada(BigDecimal("850"))
        val costo = InventarioPrecision.costoUnitarioMicroCentavos(1_256_000L, cantidad)

        assertEquals(1_477_647_059L, costo)
        assertEquals(1_478L, InventarioPrecision.costoEnCentavos(costo))
        assertEquals(1_256_000L, InventarioPrecision.importeEnCentavos(cantidad, costo))
    }

    @Test
    fun promedioPonderadoMantienePrecisionHastaElRedondeoContable() {
        val promedio = InventarioPrecision.costoPromedioMicroCentavos(
            cantidadAnterior = 500_000L,
            costoAnteriorMicroCentavos = 100_000_000L,
            cantidadEntrada = 500_000L,
            costoEntradaMicroCentavos = 200_000_000L
        )
        assertEquals(150_000_000L, promedio)
        assertEquals(150L, InventarioPrecision.costoEnCentavos(promedio))
    }

    @Test
    fun promedioPonderadoEvitaOverflowIntermedioYRechazaCantidadesInvalidas() {
        val promedio = InventarioPrecision.costoPromedioMicroCentavos(
            cantidadAnterior = Long.MAX_VALUE / 4,
            costoAnteriorMicroCentavos = Long.MAX_VALUE / 8,
            cantidadEntrada = Long.MAX_VALUE / 4,
            costoEntradaMicroCentavos = Long.MAX_VALUE / 8
        )
        assertEquals(Long.MAX_VALUE / 8, promedio)
        assertTrue(runCatching {
            InventarioPrecision.costoPromedioMicroCentavos(0L, 0L, 0L, 0L)
        }.isFailure)
    }
}
