package com.contamovil.feature.contabilidad.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavegacionPrincipalTest {

    @Test
    fun visibleOnConfiguredMainSections() {
        assertTrue(
            debeMostrarNavegacionPrincipal(
                perfilCargado = true,
                perfilConfigurado = true,
                bienvenidaVisible = false,
                eleccionInicioVisible = false,
                pantallaInterna = false
            )
        )
    }

    @Test
    fun hiddenUntilProfileIsReadyAndConfigured() {
        assertFalse(
            debeMostrarNavegacionPrincipal(
                perfilCargado = false,
                perfilConfigurado = false,
                bienvenidaVisible = false,
                eleccionInicioVisible = false,
                pantallaInterna = false
            )
        )
        assertFalse(
            debeMostrarNavegacionPrincipal(
                perfilCargado = true,
                perfilConfigurado = false,
                bienvenidaVisible = false,
                eleccionInicioVisible = false,
                pantallaInterna = false
            )
        )
    }

    @Test
    fun hiddenDuringWelcomeAndInitialRestoreChoice() {
        assertFalse(
            debeMostrarNavegacionPrincipal(
                perfilCargado = true,
                perfilConfigurado = true,
                bienvenidaVisible = true,
                eleccionInicioVisible = false,
                pantallaInterna = false
            )
        )
        assertFalse(
            debeMostrarNavegacionPrincipal(
                perfilCargado = true,
                perfilConfigurado = true,
                bienvenidaVisible = false,
                eleccionInicioVisible = true,
                pantallaInterna = false
            )
        )
    }

    @Test
    fun hiddenInsideNestedWorkflows() {
        assertFalse(
            debeMostrarNavegacionPrincipal(
                perfilCargado = true,
                perfilConfigurado = true,
                bienvenidaVisible = false,
                eleccionInicioVisible = false,
                pantallaInterna = true
            )
        )
    }
}
