package com.contamovil

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import com.contamovil.feature.contabilidad.ui.ContaMovilIcon
import com.contamovil.feature.contabilidad.ui.LocalContaMovilSpacingScale
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class ModuloPanel(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val icono: String,
    val disponible: Boolean
)

private val modulosContaMovil = listOf(
    ModuloPanel("contabilidad", "Contabilidad", "Diario, comprobantes, cuentas, balances y saldos", "accounting", true),
    ModuloPanel("inventarios", "Inventarios", "Productos, existencias, almacenes y movimientos", "inventory", true),
    ModuloPanel("nominas", "Nóminas", "Trabajadores, salarios y nóminas", "people", false),
    ModuloPanel("cobros-pagos", "Cobros y pagos", "Gestión de cobros, pagos y obligaciones", "payments", false),
    ModuloPanel("facturacion", "Facturación", "Ventas, facturas y documentos comerciales", "invoice", false),
    ModuloPanel("produccion", "Producción", "Procesos productivos, órdenes y costos", "factory", false),
    ModuloPanel("activos", "Activos fijos", "Control y depreciación de activos", "assets", false),
    ModuloPanel("gestion", "Gestión empresarial", "Indicadores, análisis y control de gestión", "analytics", false)
)

@Composable
fun PanelModulosScreen(
    onAbrirContabilidad: () -> Unit,
    onAbrirInventarios: () -> Unit,
    onAbrirAjustes: () -> Unit
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp * spacingScale)) {
        Spacer(Modifier.height(12.dp * spacingScale))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("ContaMovil", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Gestión contable y empresarial", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onAbrirAjustes) {
                Icon(Icons.Default.Settings, contentDescription = "Abrir configuración",
                    tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(16.dp * spacingScale))
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tu espacio de trabajo", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Text("Selecciona un módulo para acceder a sus herramientas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("${modulosContaMovil.count { it.disponible }} activo",
                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Módulos de trabajo", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            Text("${modulosContaMovil.size} módulos", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(modulosContaMovil, key = { it.id }) { modulo ->
                val accion = when (modulo.id) {
                    "contabilidad" -> onAbrirContabilidad
                    "inventarios" -> onAbrirInventarios
                    else -> null
                }
                ModuloCard(modulo, if (modulo.disponible) accion else null)
            }
        }
    }
}

@Composable
private fun ModuloCard(modulo: ModuloPanel, onClick: (() -> Unit)?) {
    Card(
        onClick = { onClick?.invoke() },
        enabled = modulo.disponible,
        modifier = Modifier.fillMaxWidth().animateContentSize().semantics {
            stateDescription = if (modulo.disponible) "Disponible" else "Próximamente, no disponible"
        },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modulo.disponible) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (modulo.disponible) 2.dp else 0.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(
                Modifier.size(42.dp),
                shape = RoundedCornerShape(13.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    ContaMovilIcon(modulo.icono, Modifier.size(25.dp), MaterialTheme.colorScheme.onPrimaryContainer,
                        contentDescription = modulo.nombre, strokeWidth = 1.9.dp)
                }
            }
            Text(modulo.nombre, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(modulo.descripcion, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 2)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (modulo.disponible) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
            ) {
                Text(
                    if (modulo.disponible) "Disponible" else "Próximamente",
                    Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (modulo.disponible) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
