package com.contamovil

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.contamovil.feature.contabilidad.ui.ContaMovilDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.feature.contabilidad.ui.ContaMovilIcon
import com.contamovil.feature.contabilidad.ui.AjustesScreen
import com.contamovil.feature.contabilidad.ui.ContabilidadScreen
import com.contamovil.feature.contabilidad.ui.PerfilInicialScreen
import com.contamovil.feature.contabilidad.ui.PerfilInicialViewModel
import com.contamovil.feature.contabilidad.ui.debeMostrarNavegacionPrincipal

private const val PREFS_BIENVENIDA = "contamovil_inicio"
private const val KEY_BIENVENIDA_VISTA = "bienvenida_vista"
private const val SECCION_INICIO = "inicio"
private const val SECCION_CONTABILIDAD = "contabilidad"
private const val SECCION_INVENTARIOS = "inventarios"
private const val SECCION_MAS = "mas"

@Composable
fun ContaMovilRoot() {
    var seccionSeleccionada by rememberSaveable { mutableStateOf(SECCION_INICIO) }
    var destinoContabilidad by rememberSaveable { mutableStateOf<String?>(null) }
    var abrirRespaldos by rememberSaveable { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    var mostrarBarraPrincipal by rememberSaveable { mutableStateOf(true) }
    val saveableStateHolder = rememberSaveableStateHolder()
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

    LaunchedEffect(mostrarBienvenida, perfilCargado, perfil, seccionSeleccionada) {
        if (!mostrarBienvenida && perfilCargado && perfil == null &&
            seccionSeleccionada != SECCION_MAS
        ) {
            mostrarEleccionInicio = true
        }
    }

    fun seleccionarSeccion(seccion: String) {
        seccionSeleccionada = seccion
        mostrarBarraPrincipal = true
    }

    fun cerrarBienvenida() {
        context.getSharedPreferences(PREFS_BIENVENIDA, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_BIENVENIDA_VISTA, true).apply()
        mostrarBienvenida = false
    }

    BackHandler(
        enabled = mostrarBienvenida || mostrarEleccionInicio ||
            seccionSeleccionada != SECCION_INICIO || !confirmarSalida
    ) {
        when {
            mostrarBienvenida -> cerrarBienvenida()
            mostrarEleccionInicio -> mostrarEleccionInicio = false
            confirmarSalida -> confirmarSalida = false
            seccionSeleccionada != SECCION_INICIO -> seleccionarSeccion(SECCION_INICIO)
            else -> confirmarSalida = true
        }
    }

    val barraPrincipalVisible = debeMostrarNavegacionPrincipal(
        perfilCargado = perfilCargado,
        perfilConfigurado = perfil != null,
        bienvenidaVisible = mostrarBienvenida,
        eleccionInicioVisible = mostrarEleccionInicio,
        pantallaInterna = !mostrarBarraPrincipal
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Scaffold(
            bottomBar = {
                if (barraPrincipalVisible) {
                    val colores = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 3.dp
                    ) {
                        NavigationBarItem(
                            selected = seccionSeleccionada == SECCION_INICIO,
                            onClick = { seleccionarSeccion(SECCION_INICIO) },
                            icon = { ContaMovilIcon("analytics", tint = if (seccionSeleccionada == SECCION_INICIO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            label = { Text("Inicio", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = colores
                        )
                        NavigationBarItem(
                            selected = seccionSeleccionada == SECCION_CONTABILIDAD,
                            onClick = { destinoContabilidad = null; seleccionarSeccion(SECCION_CONTABILIDAD) },
                            icon = { ContaMovilIcon("accounting", tint = if (seccionSeleccionada == SECCION_CONTABILIDAD) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            label = { Text("Contabilidad", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = colores
                        )
                        NavigationBarItem(
                            selected = seccionSeleccionada == SECCION_INVENTARIOS,
                            onClick = { seleccionarSeccion(SECCION_INVENTARIOS) },
                            icon = { ContaMovilIcon("inventory", tint = if (seccionSeleccionada == SECCION_INVENTARIOS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            label = { Text("Inventarios", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = colores
                        )
                        NavigationBarItem(
                            selected = seccionSeleccionada == SECCION_MAS,
                            onClick = { seleccionarSeccion(SECCION_MAS) },
                            icon = { ContaMovilIcon("settings", tint = if (seccionSeleccionada == SECCION_MAS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                            label = { Text("Más", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = colores
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    !perfilCargado -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                    mostrarBienvenida || mostrarEleccionInicio -> Unit
                    seccionSeleccionada == SECCION_MAS -> {
                        saveableStateHolder.SaveableStateProvider(SECCION_MAS) {
                            AjustesScreen(
                                onVerBienvenida = { mostrarBienvenida = true },
                                abrirRespaldosInicial = abrirRespaldos,
                                onMostrarNavegacionPrincipal = { mostrarBarraPrincipal = it }
                            )
                        }
                    }
                    perfil == null -> PerfilInicialScreen(vm = perfilVm)
                    else -> saveableStateHolder.SaveableStateProvider(seccionSeleccionada) {
                        when (seccionSeleccionada) {
                            SECCION_CONTABILIDAD -> ContabilidadScreen(
                                destinoInicial = destinoContabilidad,
                                onMostrarNavegacionPrincipal = { mostrarBarraPrincipal = it }
                            )
                            SECCION_INVENTARIOS -> InventariosScreen()
                            else -> PanelModulosScreen(onAbrirDestino = { destino -> when (destino) { "inventarios" -> seleccionarSeccion(SECCION_INVENTARIOS); "ajustes" -> seleccionarSeccion(SECCION_MAS); else -> { destinoContabilidad = destino; seleccionarSeccion(SECCION_CONTABILIDAD) } } })
                        }
                    }
                }
            }
        }
    }

    if (mostrarBienvenida) {
        BienvenidaContaMovil(onContinuar = { cerrarBienvenida() })
    }

    if (mostrarEleccionInicio) {
        ContaMovilDialog(
            onDismissRequest = { },
            title = { Text("¿Cómo deseas comenzar?") },
            text = {
                androidx.compose.foundation.layout.Column {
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
                    seleccionarSeccion(SECCION_MAS)
                    mostrarBarraPrincipal = false
                }) {
                    Text("Tengo un respaldo")
                }
            }
        )
    }

    if (!mostrarBienvenida && !mostrarEleccionInicio && confirmarSalida) {
        ContaMovilDialog(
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
    ContaMovilDialog(
        onDismissRequest = onContinuar,
        title = {
            androidx.compose.foundation.layout.Column {
                Text("Bienvenido a ContaMovil", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Tu información contable, organizada y protegida",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("ContaMovil te ayuda a organizar la información contable de tu entidad desde el teléfono.")
                Text("Desde sus módulos podrás:")
                Text("• Configurar los datos de tu negocio.")
                Text("• Administrar cuentas y registrar comprobantes.")
                Text("• Consultar diarios, mayores, balances e informes.")
                Text("• Crear copias cifradas para proteger y trasladar tus datos.")
                Text(
                    "Al continuar, elegirás si vas a configurar una entidad por primera vez o recuperar una copia de seguridad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onContinuar) { Text("Continuar") } }
    )
}
