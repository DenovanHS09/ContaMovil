package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.feature.contabilidad.data.formatCentavos
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InicioScreen(
    vm: ComprobantesViewModel,
    onCuentas: () -> Unit,
    onNuevo: () -> Unit,
    onInformes: () -> Unit
) {
    val comprobantes by vm.comprobantes.collectAsStateWithLifecycle()
    val comprobantesVigentes = comprobantes.filter { it.anuladoEn == null }
    val informesVm: InformesViewModel = hiltViewModel()
    val resumen by informesVm.resumenPanorama.collectAsStateWithLifecycle()
    val comparacion by informesVm.comparacionPanorama.collectAsStateWithLifecycle()
    val evolucion by informesVm.evolucionPanorama.collectAsStateWithLifecycle()
    val cargandoPanorama by informesVm.panoramaCargando.collectAsStateWithLifecycle()
    val errorPanorama by informesVm.errorPanorama.collectAsStateWithLifecycle()
    var periodoSeleccionado by rememberSaveable { mutableStateOf("Este año") }
    var desplegarPeriodos by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(periodoSeleccionado) {
        val hoy = LocalDate.now()
        val inicio = when (periodoSeleccionado) {
            "Este mes" -> hoy.withDayOfMonth(1)
            "Mes anterior" -> hoy.withDayOfMonth(1).minusMonths(1)
            "Últimos 12 meses" -> hoy.withDayOfMonth(1).minusMonths(11)
            else -> hoy.withDayOfYear(1)
        }
        val fin = if (periodoSeleccionado == "Mes anterior") {
            hoy.withDayOfMonth(1).minusDays(1)
        } else hoy
        informesVm.actualizarPanorama(inicio, fin)
    }
    val spacingScale = LocalContaMovilSpacingScale.current
    val fecha = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))
    ).replaceFirstChar { it.uppercase(Locale("es")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("CONTAMOVIL", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp * spacingScale))
                Text("Tu contabilidad,\nbajo control", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp * spacingScale))
                Text(fecha, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp * spacingScale)) {
                    Text("COMPROBANTES VIGENTES", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp * spacingScale))
                    Text(comprobantesVigentes.size.toString(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                    Text("Documentos contables registrados", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Panorama económico", modifier = Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.foundation.layout.Box {
                            TextButton(onClick = { desplegarPeriodos = true }) {
                                Text("Período: $periodoSeleccionado")
                            }
                            DropdownMenu(expanded = desplegarPeriodos, onDismissRequest = { desplegarPeriodos = false }) {
                                listOf("Este mes", "Mes anterior", "Este año", "Últimos 12 meses").forEach { opcion ->
                                    DropdownMenuItem(text = { Text(opcion) }, onClick = {
                                        periodoSeleccionado = opcion
                                        desplegarPeriodos = false
                                    })
                                }
                            }
                        }
                        if (cargandoPanorama) LinearProgressIndicator(Modifier.fillMaxWidth())
                        errorPanorama?.let { Text(it, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall) }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text("INGRESOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatCentavos(resumen.ingresos) + " CUP", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("GASTOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatCentavos(resumen.gastos) + " CUP", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text("RESULTADO DEL PERÍODO", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatCentavos(resumen.resultado) + " CUP", style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (resumen.resultado >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("ACTIVOS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatCentavos(resumen.activos) + " CUP", style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Pasivos y patrimonio", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatCentavos(resumen.pasivosPatrimonio) + " CUP", style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (resumen.balanceCuadra) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(if (resumen.balanceCuadra) "Balance equilibrado" else "Revisar balance",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    color = if (resumen.balanceCuadra) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onInformes) { Text("Ver informes") }
                        }
                        comparacion?.let { datos ->
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Comparación con el período anterior",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            ComparacionImporte("Ingresos", datos.actual.ingresos, datos.anterior.ingresos)
                            ComparacionImporte("Gastos", datos.actual.gastos, datos.anterior.gastos)
                            ComparacionImporte("Resultado", datos.actual.resultado, datos.anterior.resultado)
                        }
                        if (evolucion.isNotEmpty()) {
                            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Evolución mensual", style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold)
                            evolucion.forEach { punto ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(punto.periodo, style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Ingresos ${formatCentavos(punto.ingresos)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary)
                                        Text("Gastos ${formatCentavos(punto.gastos)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Text("Resultado ${formatCentavos(punto.resultado)} CUP",
                                        style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Accesos rápidos", modifier = Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp * spacingScale))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAction("Plan de\ncuentas", "accounting", Modifier.weight(1f), onCuentas)
                QuickAction("Nuevo\ncomprobante", "invoice", Modifier.weight(1f), onNuevo)
                QuickAction("Informes", "analytics", Modifier.weight(1f), onInformes)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Actividad reciente", modifier = Modifier.semantics { heading() }, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Últimos cinco", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (comprobantesVigentes.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp * spacingScale)) {
                        Text("Todavía no hay comprobantes", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("Cuando registres uno, aparecerá aquí.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(comprobantesVigentes.take(5), key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Comprobante N.º ${item.numero}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.concepto, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(LocalDate.ofEpochDay(item.fecha).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${formatCentavos(item.total)} CUP", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparacionImporte(etiqueta: String, actual: Long, anterior: Long) {
    val diferencia = actual - anterior
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text((if (diferencia > 0) "+" else "") + formatCentavos(diferencia) + " CUP",
            style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
            color = when {
                diferencia > 0 -> MaterialTheme.colorScheme.primary
                diferencia < 0 -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurface
            })
    }
}

@Composable
private fun QuickAction(label: String, iconName: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 112.dp).padding(vertical = 16.dp, horizontal = 9.dp), verticalArrangement = Arrangement.Center) {
            ContaMovilIcon(iconName, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary, secondaryTint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            Text(label, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
