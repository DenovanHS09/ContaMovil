package com.contamovil

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import android.app.Activity
import com.contamovil.feature.contabilidad.ui.AjustesScreen
import com.contamovil.feature.contabilidad.ui.ContabilidadScreen

/** Navegación raíz: módulos, ajustes globales y confirmación de salida. */
@Composable
fun ContaMovilRoot() {
    var moduloSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var ajustesAbiertos by rememberSaveable { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    BackHandler(enabled = ajustesAbiertos || moduloSeleccionado != null || !confirmarSalida) {
        when {
            confirmarSalida -> confirmarSalida = false
            ajustesAbiertos -> ajustesAbiertos = false
            moduloSeleccionado != null -> moduloSeleccionado = null
            else -> confirmarSalida = true
        }
    }

    when {
        ajustesAbiertos -> AjustesScreen()
        moduloSeleccionado == "contabilidad" -> ContabilidadScreen(
            onVolverPanel = { moduloSeleccionado = null }
        )
        else -> PanelModulosScreen(
            onAbrirContabilidad = { moduloSeleccionado = "contabilidad" },
            onAbrirAjustes = { ajustesAbiertos = true }
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Deseas salir de ContaMovil?") },
            text = { Text("Puedes volver a abrir la aplicación cuando lo necesites.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    (context as? Activity)?.finish()
                }) { Text("Salir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") }
            }
        )
    }
}
