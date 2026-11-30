package com.contamovil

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class ModuloPanel(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val simbolo: String,
    val disponible: Boolean
)

private val modulosContaMovil = listOf(
    ModuloPanel(
        id = "contabilidad",
        nombre = "Contabilidad",
        descripcion = "Diario, comprobantes, cuentas, balances y saldos",
        simbolo = "▤",
        disponible = true
    ),
    ModuloPanel(
        id = "inventarios",
        nombre = "Inventarios",
        descripcion = "Existencias, almacenes y movimientos",
        simbolo = "▦",
        disponible = false
    ),
    ModuloPanel(
        id = "nominas",
        nombre = "Nóminas",
        descripcion = "Trabajadores, salarios y nóminas",
        simbolo = "♙",
        disponible = false
    ),
    ModuloPanel(
        id = "cobros-pagos",
        nombre = "Cobros y pagos",
        descripcion = "Gestión de cobros, pagos y obligaciones",
        simbolo = "⇄",
        disponible = false
    ),
    ModuloPanel("facturacion", "Facturación", "Ventas, facturas y documentos comerciales", "▤", false),
    ModuloPanel("compras", "Compras", "Proveedores, pedidos y recepción de mercancías", "🛒", false),
    ModuloPanel("produccion", "Producción", "Procesos productivos, órdenes y costos", "⚙", false),
    ModuloPanel("activos", "Activos fijos", "Control y depreciación de activos", "▣", false),
    ModuloPanel("gestion", "Gestión empresarial", "Indicadores, análisis y control de gestión", "▥", false)
)

@Composable
fun PanelModulosScreen(
    onAbrirContabilidad: () -> Unit,
    onAbrirAjustes: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ContaMovil",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(onClick = onAbrirAjustes) {
                Icon(Icons.Default.Settings, contentDescription = "Abrir configuración", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Gestión contable y empresarial",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Accede a tus herramientas de trabajo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Módulos de trabajo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "${modulosContaMovil.count { it.disponible }} activo · ${modulosContaMovil.count { !it.disponible }} previstos",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(modulosContaMovil, key = { it.id }) { modulo ->
                ModuloCard(
                    modulo = modulo,
                    onClick = if (modulo.disponible) onAbrirContabilidad else null
                )
            }
        }
    }
}

@Composable
private fun ModuloCard(
    modulo: ModuloPanel,
    onClick: (() -> Unit)?
) {
    Card(
        onClick = { onClick?.invoke() },
        enabled = modulo.disponible,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (modulo.disponible) 2.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (modulo.disponible) 1f else 0.62f)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = modulo.simbolo,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (modulo.disponible) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = modulo.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = modulo.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (modulo.disponible) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = if (modulo.disponible) "Disponible" else "Próximamente",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (modulo.disponible) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
