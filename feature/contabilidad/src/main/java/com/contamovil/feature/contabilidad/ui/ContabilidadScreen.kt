package com.contamovil.feature.contabilidad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun ContabilidadScreen(
    vm: ComprobantesViewModel = hiltViewModel(),
    perfilVm: PerfilInicialViewModel = hiltViewModel(),
    onVolverPanel: (() -> Unit)? = null
) {
    val perfil by perfilVm.perfil.collectAsState()
    val perfilCargado by perfilVm.perfilCargado.collectAsState()
    if (!perfilCargado) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }
    if (perfil == null) {
        PerfilInicialScreen(vm = perfilVm)
        return
    }
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var creando by rememberSaveable { mutableStateOf(false) }

    if (creando) {
        val formulario by vm.form.collectAsState()
        BackHandler(enabled = !formulario.guardando) { creando = false }
        NuevoComprobanteScreen(vm = vm, onTerminar = { creando = false })
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (onVolverPanel != null) {
                    Surface(
                        color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onVolverPanel) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Volver a módulos")
                            }
                            Text(
                                text = "Contabilidad",
                                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 3.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBarItem(
                        selected = pestana == 0,
                        onClick = { pestana = 0 },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Inicio") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = pestana == 1,
                        onClick = { pestana = 1 },
                        icon = { Icon(Icons.Default.Menu, contentDescription = null) },
                        label = { Text("Cuentas") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = pestana == 2,
                        onClick = { pestana = 2 },
                        icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        label = { Text("Comprob.") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = pestana == 3,
                        onClick = { pestana = 3 },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                        label = { Text("Informes") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = pestana == 4,
                        onClick = { pestana = 4 },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Ajustes") },
                        colors = navColors
                    )
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                when (pestana) {
                    0 -> InicioScreen(
                        vm = vm,
                        onCuentas = { pestana = 1 },
                        onNuevo = { vm.nuevo(); creando = true },
                        onInformes = { pestana = 3 }
                    )
                    1 -> PlanCuentasScreen()
                    2 -> ComprobantesScreen(
                        vm = vm,
                        onNuevo = { vm.nuevo(); creando = true },
                        onEditar = { r -> vm.editar(r) { creando = true } }
                    )
                    3 -> InformesScreen()
                    else -> AjustesContabilidadScreen()
                }
            }
        }
    }
}
