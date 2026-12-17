package com.contamovil.feature.contabilidad.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ContaMovilContrasteTest {

    @Test
    fun paletasQuantumCumplenContrasteAAEnPrimariosYContenedores() {
        val paletas = listOf(
            PALETA_QUANTUM,
            PALETA_TURQUESA,
            PALETA_AZUL,
            PALETA_VIOLETA,
            PALETA_VERDE
        )
        paletas.forEach { nombre ->
            val acentos = acentosParaPaleta(nombre)
            assertRatio("$nombre claro: texto sobre primario", textoSobrePrimarioClaro(nombre), acentos.primarioClaro)
            assertRatio("$nombre claro: texto de contenedor", acentos.textoContenedorClaro, acentos.contenedorClaro)
            assertRatio("$nombre oscuro: texto sobre primario", Color(0xFF111827), acentos.primarioOscuro)
            assertRatio("$nombre oscuro: texto de contenedor", acentos.textoContenedorOscuro, acentos.contenedorOscuro)
        }
    }

    @Test
    fun temasBaseYAltoContrasteCumplenContrasteAA() {
        val esquemas = listOf(
            "claro" to ContaMovilLightColors,
            "oscuro" to ContaMovilDarkColors,
            "alto contraste claro" to esquemaAltoContrasteClaro(ContaMovilLightColors),
            "alto contraste oscuro" to esquemaAltoContrasteOscuro(ContaMovilDarkColors)
        )
        esquemas.forEach { (nombre, esquema) -> comprobarEsquema(nombre, esquema) }
    }

    private fun comprobarEsquema(nombre: String, esquema: ColorScheme) {
        val parejas = listOf(
            "primario" to (esquema.onPrimary to esquema.primary),
            "contenedor primario" to (esquema.onPrimaryContainer to esquema.primaryContainer),
            "secundario" to (esquema.onSecondary to esquema.secondary),
            "contenedor secundario" to (esquema.onSecondaryContainer to esquema.secondaryContainer),
            "terciario" to (esquema.onTertiary to esquema.tertiary),
            "contenedor terciario" to (esquema.onTertiaryContainer to esquema.tertiaryContainer),
            "error" to (esquema.onError to esquema.error),
            "contenedor de error" to (esquema.onErrorContainer to esquema.errorContainer),
            "fondo" to (esquema.onBackground to esquema.background),
            "superficie" to (esquema.onSurface to esquema.surface),
            "variante de superficie" to (esquema.onSurfaceVariant to esquema.surfaceVariant)
        )
        parejas.forEach { (etiqueta, colores) ->
            assertRatio("$nombre / $etiqueta", colores.first, colores.second)
        }
    }

    private fun assertRatio(label: String, foreground: Color, background: Color) {
        val ratio = contraste(foreground, background)
        assertTrue("$label debe alcanzar 4.5:1; resultado: $ratio", ratio >= 4.5)
    }

    private fun contraste(foreground: Color, background: Color): Double {
        val l1 = luminancia(foreground)
        val l2 = luminancia(background)
        val max = maxOf(l1, l2)
        val min = minOf(l1, l2)
        return (max + 0.05) / (min + 0.05)
    }

    private fun luminancia(color: Color): Double {
        fun canal(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * canal(color.red) +
            0.7152 * canal(color.green) +
            0.0722 * canal(color.blue)
    }
}
