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
        assertEquals(PERFIL_PROFESIONAL, config.perfil)
        assertEquals(DENSIDAD_COMPACTA, config.densidad)
    }

    @Test
    fun compactDensityUsesSpacingScaleWithoutChangingPhysicalDisplayDensity() {
        assertEquals(1f, escalaEspaciadoParaDensidad(DENSIDAD_COMODA), 0f)
        assertEquals(0.86f, escalaEspaciadoParaDensidad(DENSIDAD_COMPACTA), 0f)
    }

    @Test
    fun professionalProfileRestoresCoherentDefaults() {
        val inicial = AparienciaConfig(
            tema = TEMA_OSCURO, escalaTexto = "grande", familiaFuente = FUENTE_INTER,
            paleta = PALETA_VIOLETA, densidad = DENSIDAD_COMPACTA,
            perfil = PERFIL_PERSONALIZADO
        )
        val resultado = configuracionParaPerfil(inicial, PERFIL_PROFESIONAL)
        assertEquals(AparienciaConfig(), resultado)
    }

    @Test
    fun highContrastProfileEnablesReadablePreset() {
        val resultado = configuracionParaPerfil(AparienciaConfig(), PERFIL_ALTO_CONTRASTE)
        assertEquals(PERFIL_ALTO_CONTRASTE, resultado.perfil)
        assertEquals("grande", resultado.escalaTexto)
        assertEquals(PALETA_AZUL, resultado.paleta)
        assertEquals(DENSIDAD_COMPACTA, resultado.densidad)
    }

    @Test
    fun customProfileDoesNotOverwriteIndividualChoices() {
        val inicial = AparienciaConfig(
            tema = TEMA_OSCURO, escalaTexto = "muy_grande", familiaFuente = FUENTE_INTER,
            paleta = PALETA_VIOLETA, densidad = DENSIDAD_COMPACTA
        )
        val resultado = configuracionParaPerfil(inicial, PERFIL_PERSONALIZADO)
        assertEquals(inicial.copy(perfil = PERFIL_PERSONALIZADO), resultado)
    }
}
