package com.contamovil

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.contamovil.feature.contabilidad.ui.ContabilidadScreen

/** Navegación raíz: panel de módulos y entrada a cada módulo funcional. */
@Composable
fun ContaMovilRoot() {
    var moduloSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = moduloSeleccionado != null) {
        moduloSeleccionado = null
    }

    when (moduloSeleccionado) {
        "contabilidad" -> ContabilidadScreen(
            onVolverPanel = { moduloSeleccionado = null }
        )
        else -> PanelModulosScreen(
            onAbrirContabilidad = { moduloSeleccionado = "contabilidad" }
        )
    }
}
