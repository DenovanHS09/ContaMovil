package com.contamovil

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.InventariosScreen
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
    var abrirRespaldos by rememberSaveable { mutableStateOf(false) }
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
    var mostrarEleccionInicio by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(mostrarBienvenida, perfilCargado, perfil, ajustesAbiertos) {
        if (!mostrarBienvenida && perfilCargado && perfil == null && !ajustesAbiertos) {
            mostrarEleccionInicio = true
        }
    }

    fun cerrarBienvenida() {
        context.getSharedPreferences(PREFS_BIENVENIDA, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BIENVENIDA_VISTA, true).apply()
        mostrarBienvenida = false
    }

    BackHandler(
        enabled = mostrarBienvenida || mostrarEleccionInicio || ajustesAbiertos ||
            moduloSeleccionado != null || !confirmarSalida
    ) {
        when {
            mostrarBienvenida -> cerrarBienvenida()
            mostrarEleccionInicio -> mostrarEleccionInicio = false
            confirmarSalida -> confirmarSalida = false
            ajustesAbiertos -> {
                ajustesAbiertos = false
                abrirRespaldos = false
            }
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
            mostrarBienvenida || mostrarEleccionInicio -> {
                // No mostrar el asistente empresarial detrás de los diálogos iniciales.
            }
            ajustesAbiertos -> AjustesScreen(
                onVerBienvenida = { mostrarBienvenida = true },
                abrirRespaldosInicial = abrirRespaldos
            )
            perfil == null -> PerfilInicialScreen(vm = perfilVm)
            moduloSeleccionado == "contabilidad" -> ContabilidadScreen(
                onVolverPanel = { moduloSeleccionado = null }
            )
            moduloSeleccionado == "inventarios" -> InventariosScreen(
                onVolverPanel = { moduloSeleccionado = null }
            )
            else -> PanelModulosScreen(
                onAbrirContabilidad = { moduloSeleccionado = "contabilidad" },
                onAbrirInventarios = { moduloSeleccionado = "inventarios" },
                onAbrirAjustes = { ajustesAbiertos = true }
            )
        }
    }

    if (mostrarBienvenida) {
        BienvenidaContaMovil(onContinuar = { cerrarBienvenida() })
    }

    if (mostrarEleccionInicio) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("¿Cómo deseas comenzar?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Puedes configurar una entidad nueva o recuperar la información de un respaldo CMBK.")
                    Text(
                        "Si eliges restaurar, podrás seleccionar el archivo y continuar con la validación y contraseña.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarEleccionInicio = false }) {
                    Text("Es mi primera vez")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarEleccionInicio = false
                    abrirRespaldos = true
                    ajustesAbiertos = true
                }) {
                    Text("Tengo un respaldo")
                }
            }
        )
    }

    if ( (mostrarBienvenida || mostrarEleccionInicio).not() && confirmarSalida) {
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
                    "Tu información contable, organizada y protegida",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "ContaMovil te ayuda a organizar la información contable de tu entidad desde el teléfono."
                )
                Text("Desde sus módulos podrás:")
                Text("• Configurar los datos de tu negocio.")
                Text("• Administrar cuentas y registrar comprobantes.")
                Text("• Consultar diarios, mayores, balances e informes.")
                Text("• Crear copias cifradas para proteger y trasladar tus datos.")
                Spacer(Modifier.height(2.dp))
                Text(
                    "Al continuar, elegirás si vas a configurar una entidad por primera vez o recuperar una copia de seguridad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onContinuar) { Text("Continuar") }
        }
    )
}
