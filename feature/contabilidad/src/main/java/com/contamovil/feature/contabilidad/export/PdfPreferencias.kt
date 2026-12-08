package com.contamovil.feature.contabilidad.export

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val PDF_CLASICA = "clasica"
const val PDF_INSTITUCIONAL = "institucional"
const val PDF_COMPACTA = "compacta"
const val PDF_A4 = "a4"
const val PDF_CARTA = "carta"
const val PDF_VERTICAL = "vertical"
const val PDF_HORIZONTAL = "horizontal"

data class PdfConfig(
    val plantilla: String = PDF_CLASICA,
    val mostrarLogo: Boolean = true,
    val mostrarDireccion: Boolean = true,
    val tamanoPapel: String = PDF_A4,
    val orientacion: String = PDF_HORIZONTAL
)

/** Preferencias de presentación PDF; se guardan separadas de la información contable. */
object PdfPreferencias {
    private const val PREFS = "contamovil_pdf"
    private const val KEY_PLANTILLA = "plantilla"
    private const val KEY_LOGO = "mostrar_logo"
    private const val KEY_DIRECCION = "mostrar_direccion"
    private const val KEY_PAPEL = "tamano_papel"
    private const val KEY_ORIENTACION = "orientacion"

    var config by mutableStateOf(PdfConfig())
        private set

    fun cargar(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        config = PdfConfig(
            plantilla = prefs.getString(KEY_PLANTILLA, PDF_CLASICA) ?: PDF_CLASICA,
            mostrarLogo = prefs.getBoolean(KEY_LOGO, true),
            mostrarDireccion = prefs.getBoolean(KEY_DIRECCION, true),
            tamanoPapel = prefs.getString(KEY_PAPEL, PDF_A4) ?: PDF_A4,
            orientacion = prefs.getString(KEY_ORIENTACION, PDF_HORIZONTAL) ?: PDF_HORIZONTAL
        )
    }

    fun guardarPlantilla(context: Context, valor: String) =
        actualizar(context, config.copy(plantilla = valor), KEY_PLANTILLA, valor)

    fun guardarMostrarLogo(context: Context, valor: Boolean) =
        actualizar(context, config.copy(mostrarLogo = valor), KEY_LOGO, valor)

    fun guardarMostrarDireccion(context: Context, valor: Boolean) =
        actualizar(context, config.copy(mostrarDireccion = valor), KEY_DIRECCION, valor)

    fun guardarTamanoPapel(context: Context, valor: String) =
        actualizar(context, config.copy(tamanoPapel = valor), KEY_PAPEL, valor)

    fun guardarOrientacion(context: Context, valor: String) =
        actualizar(context, config.copy(orientacion = valor), KEY_ORIENTACION, valor)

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
