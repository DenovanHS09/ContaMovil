package com.contamovil.feature.contabilidad.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Preferencias visuales persistentes e independientes de los datos contables. */
data class AparienciaConfig(
    val tema: String = TEMA_SISTEMA,
    val escalaTexto: String = TEXTO_SISTEMA,
    val familiaFuente: String = FUENTE_MANROPE,
    val paleta: String = PALETA_QUANTUM
)

const val TEMA_SISTEMA = "sistema"
const val TEMA_CLARO = "claro"
const val TEMA_OSCURO = "oscuro"
const val TEXTO_SISTEMA = "sistema"
const val FUENTE_ROBOTO = "roboto"
const val FUENTE_MANROPE = "manrope"
const val FUENTE_GOOGLE_SANS_FLEX = "google_sans_flex"
const val FUENTE_INTER = "inter"
const val FUENTE_SOURCE_SANS_PRO = "source_sans_pro"
const val FUENTE_SERIF = "serif"
const val FUENTE_MONO = "mono"
const val PALETA_QUANTUM = "quantum"
const val PALETA_TURQUESA = "turquesa"
const val PALETA_AZUL = "azul"
const val PALETA_VIOLETA = "violeta"
const val PALETA_VERDE = "verde"

object AparienciaPreferencias {
    private const val PREFS = "contamovil_apariencia"
    private const val KEY_TEMA = "tema"
    private const val KEY_TEXTO = "escala_texto"
    private const val KEY_FUENTE = "familia_fuente"
    private const val KEY_PALETA = "paleta"

    var config by mutableStateOf(AparienciaConfig())
        private set

    fun cargar(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        config = AparienciaConfig(
            tema = p.getString(KEY_TEMA, TEMA_SISTEMA) ?: TEMA_SISTEMA,
            escalaTexto = p.getString(KEY_TEXTO, TEXTO_SISTEMA) ?: TEXTO_SISTEMA,
            familiaFuente = p.getString(KEY_FUENTE, FUENTE_MANROPE) ?: FUENTE_MANROPE,
            paleta = p.getString(KEY_PALETA, PALETA_QUANTUM) ?: PALETA_QUANTUM
        )
    }

    fun guardarTema(context: Context, valor: String) = actualizar(context, config.copy(tema = valor), KEY_TEMA, valor)
    fun guardarTexto(context: Context, valor: String) = actualizar(context, config.copy(escalaTexto = valor), KEY_TEXTO, valor)
    fun guardarFuente(context: Context, valor: String) = actualizar(context, config.copy(familiaFuente = valor), KEY_FUENTE, valor)
    fun guardarPaleta(context: Context, valor: String) = actualizar(context, config.copy(paleta = valor), KEY_PALETA, valor)

    private fun actualizar(context: Context, nuevo: AparienciaConfig, clave: String, valor: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(clave, valor).apply()
        config = nuevo
    }
}
