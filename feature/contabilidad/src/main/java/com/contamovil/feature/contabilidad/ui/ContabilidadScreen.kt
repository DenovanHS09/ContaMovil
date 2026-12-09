package com.contamovil.feature.contabilidad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContabilidadScreen(
    vm: ComprobantesViewModel = hiltViewModel(),
    perfilVm: PerfilInicialViewModel = hiltViewModel(),
    onVolverPanel: (() -> Unit)? = null,
    onMostrarNavegacionPrincipal: (Boolean) -> Unit = {}
) {
    val perfil by perfilVm.perfil.collectAsState()
    val perfilCargado by perfilVm.perfilCargado.collectAsState()
    if (!perfilCargado) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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

    LaunchedEffect(creando) {
        onMostrarNavegacionPrincipal(!creando)
    }

    if (creando) {
        val formulario by vm.form.collectAsState()
        BackHandler(enabled = !formulario.guardando) { creando = false }
        NuevoComprobanteScreen(vm = vm, onTerminar = { creando = false })
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column {
                    if (onVolverPanel != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onVolverPanel) {
                                    ContaMovilIcon("back", tint = MaterialTheme.colorScheme.onSurface, contentDescription = "Volver a módulos")
                                }
                                Text(
                                    text = "Contabilidad",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    ScrollableTabRow(
                        selectedTabIndex = pestana,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 16.dp
                    ) {
                        listOf("Inicio", "Cuentas", "Comprobantes", "Informes", "Ajustes")
                            .forEachIndexed { index, titulo ->
                                Tab(
                                    selected = pestana == index,
                                    onClick = { pestana = index },
                                    text = {
                                        Text(
                                            titulo,
                                            fontWeight = if (pestana == index) FontWeight.Bold else FontWeight.Medium,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                )
                            }
                    }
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
