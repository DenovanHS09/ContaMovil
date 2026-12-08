package com.contamovil

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.collectAsState
import com.contamovil.feature.contabilidad.ui.AjustesScreen
import com.contamovil.feature.contabilidad.ui.ContabilidadScreen
import com.contamovil.feature.contabilidad.ui.PerfilInicialScreen
import com.contamovil.feature.contabilidad.ui.PerfilInicialViewModel

private const val PREFS_BIENVENIDA = "contamovil_inicio"
private const val KEY_BIENVENIDA_VISTA = "bienvenida_vista"

@Composable
fun ContaMovilRoot() {
    var moduloSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var ajustesAbiertos by rememberSaveable { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val perfilVm: PerfilInicialViewModel = hiltViewModel()
    val perfil by perfilVm.perfil.collectAsState()
    val perfilCargado by perfilVm.perfilCargado.collectAsState()
    var mostrarBienvenida by rememberSaveable {
        mutableStateOf(
            !context.getSharedPreferences(PREFS_BIENVENIDA, Context.MODE_PRIVATE)
                .getBoolean(KEY_BIENVENIDA_VISTA, false)
        )
    }

    fun cerrarBienvenida() {
        context.getSharedPreferences(PREFS_BIENVENIDA, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BIENVENIDA_VISTA, true).apply()
        mostrarBienvenida = false
    }

    BackHandler(enabled = mostrarBienvenida || ajustesAbiertos || moduloSeleccionado != null || !confirmarSalida) {
        when {
            mostrarBienvenida -> cerrarBienvenida()
            confirmarSalida -> confirmarSalida = false
            ajustesAbiertos -> ajustesAbiertos = false
            moduloSeleccionado != null -> moduloSeleccionado = null
            else -> confirmarSalida = true
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            !perfilCargado -> {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            }
            perfil == null -> PerfilInicialScreen(vm = perfilVm)
            ajustesAbiertos -> AjustesScreen(onVerBienvenida = { mostrarBienvenida = true })
            moduloSeleccionado == "contabilidad" -> ContabilidadScreen(
                onVolverPanel = { moduloSeleccionado = null }
            )
            else -> PanelModulosScreen(
                onAbrirContabilidad = { moduloSeleccionado = "contabilidad" },
                onAbrirAjustes = { ajustesAbiertos = true }
            )
        }
    }

    if (mostrarBienvenida) {
        BienvenidaContaMovil(onContinuar = { cerrarBienvenida() })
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

@Composable
private fun BienvenidaContaMovil(onContinuar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onContinuar,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Bienvenido a ContaMovil", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Tu espacio de gestión contable",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "ContaMovil es una aplicación Android para organizar la información contable de una entidad y facilitar el trabajo diario desde el teléfono."
                )
                Text("¿Qué puedes hacer?")
                Text("• Configurar el perfil de tu empresa o actividad.")
                Text("• Administrar cuentas y registrar comprobantes contables.")
                Text("• Consultar diarios, mayores, balances e informes.")
                Text("• Proteger y trasladar tus datos mediante respaldos cifrados.")
                Spacer(Modifier.height(2.dp))
                Text(
                    "Al continuar, podrás configurar directamente tu negocio. Después accederás al espacio de trabajo y a los módulos disponibles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onContinuar) { Text("Configurar mi negocio") }
        }
    )
}
