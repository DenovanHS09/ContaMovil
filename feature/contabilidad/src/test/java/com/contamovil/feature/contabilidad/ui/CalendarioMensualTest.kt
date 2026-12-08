package com.contamovil.feature.contabilidad.ui

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarioMensualTest {
    @Test
    fun febreroBisiestoTieneVeintinueveDiasYSemanasCompletas() {
        val celdas = celdasMes(YearMonth.of(2024, 2))
        assertEquals(4, celdas.indexOfFirst { it != null })
        assertEquals(29, celdas.count { it != null })
        assertEquals(35, celdas.size)
        assertEquals(LocalDate.of(2024, 2, 1), celdas[4])
        assertEquals(LocalDate.of(2024, 2, 29), celdas.last())
    }

    @Test
    fun mesQueComienzaEnDomingoNoDesplazaLaPrimeraSemana() {
        val celdas = celdasMes(YearMonth.of(2024, 9))
        assertEquals(LocalDate.of(2024, 9, 1), celdas.first())
        assertEquals(30, celdas.count { it != null })
        assertNull(celdas[30])
    }

    @Test
    fun mesQueComienzaEnLunesUsaLaPrimeraColumna() {
        val celdas = celdasMes(YearMonth.of(2024, 4))
        assertEquals(LocalDate.of(2024, 4, 1), celdas.first())
        assertEquals(30, celdas.count { it != null })
    }
}
