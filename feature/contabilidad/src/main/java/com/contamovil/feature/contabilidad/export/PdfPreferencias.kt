package com.contamovil.feature.contabilidad.export

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val PDF_CLASICA = "clasica"
const val PDF_INSTITUCIONAL = "institucional"
const val PDF_COMPACTA = "compacta"

data class PdfConfig(
    val plantilla: String = PDF_CLASICA,
    val mostrarLogo: Boolean = true,
    val mostrarDireccion: Boolean = true
)

/** Preferencias de presentación PDF; se guardan separadas de la información contable. */
object PdfPreferencias {
    private const val PREFS = "contamovil_pdf"
    private const val KEY_PLANTILLA = "plantilla"
    private const val KEY_LOGO = "mostrar_logo"
    private const val KEY_DIRECCION = "mostrar_direccion"

    var config by mutableStateOf(PdfConfig())
        private set

    fun cargar(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        config = PdfConfig(
            plantilla = prefs.getString(KEY_PLANTILLA, PDF_CLASICA) ?: PDF_CLASICA,
            mostrarLogo = prefs.getBoolean(KEY_LOGO, true),
            mostrarDireccion = prefs.getBoolean(KEY_DIRECCION, true)
        )
    }

    fun guardarPlantilla(context: Context, valor: String) =
        actualizar(context, config.copy(plantilla = valor), KEY_PLANTILLA, valor)

    fun guardarMostrarLogo(context: Context, valor: Boolean) =
        actualizar(context, config.copy(mostrarLogo = valor), KEY_LOGO, valor)

    fun guardarMostrarDireccion(context: Context, valor: Boolean) =
        actualizar(context, config.copy(mostrarDireccion = valor), KEY_DIRECCION, valor)

    private fun actualizar(context: Context, nueva: PdfConfig, clave: String, valor: Any) {
        val editor = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        when (valor) {
            is String -> editor.putString(clave, valor)
            is Boolean -> editor.putBoolean(clave, valor)
        }
        editor.apply()
        config = nueva
    }
}
