package com.contamovil.feature.contabilidad.ui

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarioMensualTest {
    @Test
    fun febreroBisiestoTieneVeintinueveDiasYDesplazamientoCorrecto() {
        val celdas = celdasMes(YearMonth.of(2024, 2))
        assertEquals(3, celdas.indexOfFirst { it != null })
        assertEquals(29, celdas.count { it != null })
        assertEquals(32, celdas.size)
        assertEquals(LocalDate.of(2024, 2, 1), celdas[3])
        assertEquals(LocalDate.of(2024, 2, 29), celdas.last())
    }

    @Test
    fun mesQueComienzaEnDomingoNoDesplazaLaPrimeraSemana() {
        val celdas = celdasMes(YearMonth.of(2024, 9))
        assertEquals(6, celdas.indexOfFirst { it != null })
        assertEquals(LocalDate.of(2024, 9, 1), celdas[6])
        assertEquals(30, celdas.count { it != null })
        assertEquals(36, celdas.size)
        assertEquals(LocalDate.of(2024, 9, 30), celdas.last())
    }

    @Test
    fun mesQueComienzaEnLunesUsaLaPrimeraColumna() {
        val celdas = celdasMes(YearMonth.of(2024, 4))
        assertEquals(LocalDate.of(2024, 4, 1), celdas.first())
        assertEquals(30, celdas.count { it != null })
    }
}
