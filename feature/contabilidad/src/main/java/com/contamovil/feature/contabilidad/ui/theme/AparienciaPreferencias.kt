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
    val paleta: String = PALETA_QUANTUM,
    val perfil: String = PERFIL_PROFESIONAL,
    val densidad: String = DENSIDAD_COMPACTA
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
const val PERFIL_PROFESIONAL = "profesional"
const val PERFIL_ALTO_CONTRASTE = "alto_contraste"
const val PERFIL_PERSONALIZADO = "personalizado"
const val DENSIDAD_COMODA = "comoda"
const val DENSIDAD_COMPACTA = "compacta"

/** Cambios de perfil predecibles; Personalizado conserva los ajustes elegidos. */
fun escalaEspaciadoParaDensidad(densidad: String): Float =
    if (densidad == DENSIDAD_COMPACTA) 0.86f else 1f

fun configuracionParaPerfil(actual: AparienciaConfig, perfil: String): AparienciaConfig = when (perfil) {
    PERFIL_PROFESIONAL -> actual.copy(
        perfil = PERFIL_PROFESIONAL, tema = TEMA_SISTEMA, escalaTexto = TEXTO_SISTEMA,
        familiaFuente = FUENTE_MANROPE, paleta = PALETA_QUANTUM, densidad = DENSIDAD_COMPACTA
    )
    PERFIL_ALTO_CONTRASTE -> actual.copy(
        perfil = PERFIL_ALTO_CONTRASTE, tema = TEMA_SISTEMA, escalaTexto = "grande",
        familiaFuente = FUENTE_MANROPE, paleta = PALETA_AZUL, densidad = DENSIDAD_COMPACTA
    )
    else -> actual.copy(perfil = PERFIL_PERSONALIZADO)
}

object AparienciaPreferencias {
    private const val PREFS = "contamovil_apariencia"
    private const val KEY_TEMA = "tema"
    private const val KEY_TEXTO = "escala_texto"
    private const val KEY_FUENTE = "familia_fuente"
    private const val KEY_PALETA = "paleta"
    private const val KEY_PERFIL = "perfil"
    private const val KEY_DENSIDAD = "densidad"

    var config by mutableStateOf(AparienciaConfig())
        private set

    fun cargar(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        config = AparienciaConfig(
            tema = p.getString(KEY_TEMA, TEMA_SISTEMA) ?: TEMA_SISTEMA,
            escalaTexto = p.getString(KEY_TEXTO, TEXTO_SISTEMA) ?: TEXTO_SISTEMA,
            familiaFuente = p.getString(KEY_FUENTE, FUENTE_MANROPE) ?: FUENTE_MANROPE,
            paleta = p.getString(KEY_PALETA, PALETA_QUANTUM) ?: PALETA_QUANTUM,
            perfil = p.getString(KEY_PERFIL, PERFIL_PROFESIONAL) ?: PERFIL_PROFESIONAL,
            densidad = p.getString(KEY_DENSIDAD, DENSIDAD_COMPACTA) ?: DENSIDAD_COMPACTA
        )
    }

    fun guardarTema(context: Context, valor: String) = actualizar(context, config.copy(tema = valor), KEY_TEMA, valor)
    fun guardarTexto(context: Context, valor: String) = actualizar(context, config.copy(escalaTexto = valor), KEY_TEXTO, valor)
    fun guardarFuente(context: Context, valor: String) = actualizar(context, config.copy(familiaFuente = valor), KEY_FUENTE, valor)
    fun guardarPaleta(context: Context, valor: String) = actualizar(context, config.copy(paleta = valor), KEY_PALETA, valor)
    fun guardarDensidad(context: Context, valor: String) = actualizar(context, config.copy(densidad = valor), KEY_DENSIDAD, valor)

    fun guardarPerfil(context: Context, valor: String) {
        val nuevo = configuracionParaPerfil(config, valor)
        guardarCompleto(context, nuevo)
    }

    fun restaurarPredeterminados(context: Context) {
        guardarCompleto(context, AparienciaConfig())
    }

    private fun guardarCompleto(context: Context, nuevo: AparienciaConfig) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TEMA, nuevo.tema)
            .putString(KEY_TEXTO, nuevo.escalaTexto)
            .putString(KEY_FUENTE, nuevo.familiaFuente)
            .putString(KEY_PALETA, nuevo.paleta)
            .putString(KEY_PERFIL, nuevo.perfil)
            .putString(KEY_DENSIDAD, nuevo.densidad)
            .apply()
        config = nuevo
    }

    private fun actualizar(context: Context, nuevo: AparienciaConfig, clave: String, valor: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(clave, valor).putString(KEY_PERFIL, PERFIL_PERSONALIZADO).apply()
        config = nuevo.copy(perfil = PERFIL_PERSONALIZADO)
    }
}
