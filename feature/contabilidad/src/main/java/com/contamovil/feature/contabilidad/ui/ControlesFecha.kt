package com.contamovil.feature.contabilidad.ui

import com.contamovil.feature.contabilidad.data.FORMATO_FECHA
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val FORMATO_CALENDARIO = FORMATO_FECHA

internal fun celdasMes(mes: YearMonth): List<LocalDate?> {
    val desplazamiento = mes.atDay(1).dayOfWeek.value - 1
    return List(desplazamiento) { null } + (1..mes.lengthOfMonth()).map { mes.atDay(it) }
}

@Composable
fun CampoFechaCalendario(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    var mostrarCalendario by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        modifier = modifier,
        trailingIcon = {
            IconButton(enabled = enabled, onClick = { mostrarCalendario = true }) {
                ContaMovilIcon("calendar", Modifier.size(22.dp), MaterialTheme.colorScheme.primary,
                    contentDescription = "Abrir calendario")
            }
        }
    )
    if (mostrarCalendario) {
        val inicial = remember(value) {
            try { LocalDate.parse(value, FORMATO_CALENDARIO) }
            catch (_: DateTimeParseException) { LocalDate.now() }
        }
        CalendarioMensualDialog(
            fechaInicial = inicial,
            onSeleccionar = {
                onValueChange(it.format(FORMATO_CALENDARIO))
                mostrarCalendario = false
            },
            onCerrar = { mostrarCalendario = false }
        )
    }
}

@Composable
fun CalendarioMensualDialog(
    fechaInicial: LocalDate,
    onSeleccionar: (LocalDate) -> Unit,
    onCerrar: () -> Unit
) {
    var mes by remember(fechaInicial) { mutableStateOf(YearMonth.from(fechaInicial)) }
    val hoy = LocalDate.now()
    val celdas = celdasMes(mes)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { mes = mes.minusMonths(1) }) { Text("‹") }
                Text(
                    mes.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es")))
                        .replaceFirstChar { it.titlecase(Locale("es")) },
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { mes = mes.plusMonths(1) }) { Text("›") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    listOf("L", "M", "X", "J", "V", "S", "D").forEach {
                        Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                celdas.chunked(7).forEach { semana ->
                    Row(Modifier.fillMaxWidth()) {
                        semana.forEach { fecha ->
                            if (fecha == null) {
                                Text("", modifier = Modifier.weight(1f).padding(vertical = 9.dp))
                            } else {
                                val seleccionada = fecha == fechaInicial
                                Text(
                                    fecha.dayOfMonth.toString(),
                                    modifier = Modifier.weight(1f).padding(2.dp)
                                        .clip(CircleShape)
                                        .background(if (seleccionada) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surface)
                                        .clickable { onSeleccionar(fecha) }
                                        .padding(vertical = 9.dp),
                                    textAlign = TextAlign.Center,
                                    color = when {
                                        seleccionada -> MaterialTheme.colorScheme.onPrimary
                                        fecha == hoy -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        repeat(7 - semana.size) {
                            Text("", modifier = Modifier.weight(1f).padding(vertical = 9.dp))
                        }
                    }
                }
                TextButton(onClick = { mes = YearMonth.from(hoy); onSeleccionar(hoy) },
                    modifier = Modifier.align(Alignment.End)) { Text("Hoy") }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } }
    )
}

@Composable
fun BotonVolverCircular(onClick: () -> Unit, descripcion: String = "Volver") {
    TextButton(onClick = onClick, shape = CircleShape,
        modifier = Modifier.size(44.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = descripcion }) {
        ContaMovilIcon("back", Modifier.size(22.dp),
            MaterialTheme.colorScheme.onSurfaceVariant, contentDescription = descripcion, strokeWidth = 2.2.dp)
    }
}
