package com.contamovil.feature.contabilidad.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class AparienciaPreferenciasTest {

    @Test
    fun quantumIsTheDefaultPaletteForNewInstallations() {
        assertEquals(PALETA_QUANTUM, AparienciaConfig().paleta)
    }

    @Test
    fun previouslyAvailablePalettesKeepTheirIdentifiers() {
        assertEquals("turquesa", PALETA_TURQUESA)
        assertEquals("azul", PALETA_AZUL)
        assertEquals("violeta", PALETA_VIOLETA)
        assertEquals("verde", PALETA_VERDE)
    }

    @Test
    fun existingAppearanceDefaultsRemainStable() {
        val config = AparienciaConfig()
        assertEquals(TEMA_SISTEMA, config.tema)
        assertEquals(TEXTO_SISTEMA, config.escalaTexto)
        assertEquals(FUENTE_MANROPE, config.familiaFuente)
    }
}
