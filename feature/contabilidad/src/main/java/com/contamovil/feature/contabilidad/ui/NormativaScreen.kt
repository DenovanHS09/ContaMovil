package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contamovil.feature.contabilidad.data.FORMATO_FECHA
import java.time.LocalDate
import java.time.format.DateTimeParseException

private fun etiqueta(nombre: String): String = nombre.lowercase().replace('_', ' ')

private fun fechaUi(iso: String?, vacio: String = "no verificada"): String =
    if (iso == null) {
        vacio
    } else {
        try {
            LocalDate.parse(iso).format(FORMATO_FECHA)
        } catch (e: DateTimeParseException) {
            iso
        }
    }

/** Consulta de solo lectura de la normativa del nomenclador y del historial de cada cuenta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NormativaScreen(onVolver: () -> Unit, vm: NormativaViewModel = hiltViewModel()) {
    var vista by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            ContaMovilIcon(
                                "document",
                                modifier = Modifier.padding(8.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                secondaryTint = MaterialTheme.colorScheme.secondary,
                                contentDescription = null
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("Normativa", modifier = Modifier.semantics { heading() }, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("Nomenclador y revisiones", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        ContaMovilIcon("close", tint = MaterialTheme.colorScheme.onSurface, contentDescription = "Cerrar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Normas", "Cambios", "Cuenta", "Revisiones", "Auditoría").forEachIndexed { i, titulo ->
                    FilterChip(
                        selected = vista == i,
                        onClick = { vista = i },
                        label = {
                            Text(
                                titulo,
                                fontWeight = if (vista == i) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
                            )
                        }
                    )
                }
            }
            when (vista) {
                0 -> NormasVista(vm)
                1 -> CambiosVista(vm)
                2 -> CuentaVista(vm)
                3 -> RevisionesVista(vm)
                else -> AuditoriaVista(vm)
            }
        }
    }
}

@Composable
private fun NormasVista(vm: NormativaViewModel) {
    val normas by vm.normas.collectAsStateWithLifecycle()
    if (normas.isEmpty()) {
        ContaMovilEmptyState("Sin disposiciones disponibles", "No hay disposiciones cargadas o todavía se están consultando.", icon = "document")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(normas, key = { it.id }) { n ->
                var expandida by rememberSaveable(n.id) { mutableStateOf(false) }
                val fuente = n.gaceta + (n.identificador?.let { " ($it)" } ?: "")
                Card(
                    onClick = { expandida = !expandida },
                    modifier = Modifier.fillMaxWidth().semantics {
                        stateDescription = if (expandida) "Detalles visibles" else "Detalles ocultos"
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Resolución ${n.numero}/${n.anio}", style = MaterialTheme.typography.titleMedium)
                        Text(n.titulo, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${etiqueta(n.estado.name)} · Verificación: ${etiqueta(n.verificacion.name)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(if (expandida) "Ocultar detalles ▲" else "Ver fuente, fechas y observaciones ▼", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (expandida) {
                            androidx.compose.material3.HorizontalDivider()
                            Text("Instrumento: ${etiqueta(n.instrumento.name)}", style = MaterialTheme.typography.bodySmall)
                            Text("Fuente: $fuente", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Firma: ${fechaUi(n.fechaFirma)} · Publicación: ${fechaUi(n.fechaPublicacion)} · Vigencia: ${fechaUi(n.fechaVigencia)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            n.derogadaPorCodigo?.let { Text("Derogada por: $it", style = MaterialTheme.typography.bodySmall) }
                            n.observaciones?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CambiosVista(vm: NormativaViewModel) {
    val cambios by vm.cambios.collectAsStateWithLifecycle()
    if (cambios.isEmpty()) {
        Text("Cargando cambios…")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cambios, key = { it.id }) { c ->
                val pendiente = c.estado.name.startsWith("PENDIENTE")
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${c.normaCodigo} · cuenta ${c.cuentaCodigo}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(etiqueta(c.tipoCambio.name))
                        Text(
                            "Estado: ${etiqueta(c.estado.name)}",
                            color = if (pendiente) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        c.valorAnterior?.let { Text("Antes: $it", style = MaterialTheme.typography.bodySmall) }
                        c.valorNuevo?.let { Text("Después: $it", style = MaterialTheme.typography.bodySmall) }
                        c.observaciones?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CuentaVista(vm: NormativaViewModel) {
    val versiones by vm.versiones.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var codigo by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth < 520.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = codigo, onValueChange = { codigo = it },
                        label = { Text("Código") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CampoFechaCalendario(
                        value = fecha, onValueChange = { fecha = it },
                        label = "Vigente al (opcional)",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = codigo, onValueChange = { codigo = it },
                        label = { Text("Código") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CampoFechaCalendario(
                        value = fecha, onValueChange = { fecha = it },
                        label = "Vigente al (opcional)",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Button(onClick = { vm.consultar(codigo, fecha) }, modifier = Modifier.fillMaxWidth()) {
            Text("Consultar (fecha dd/mm/aaaa)")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        val lista = versiones
        if (lista != null && lista.isEmpty()) {
            ContaMovilEmptyState("Sin versiones para esta consulta", "No hay versiones normativas registradas para esa cuenta en la fecha seleccionada.", icon = "search")
        } else if (lista != null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lista, key = { it.id }) { v ->
                    val pendiente = v.estadoNormativo.name.startsWith("PENDIENTE")
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${v.cuentaCodigo} · ${v.denominacion}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            val variante = v.variante?.let { " · ${etiqueta(it)}" } ?: ""
                            Text(
                                "${etiqueta(v.naturaleza.name)} · grupo ${v.grupo} · subgrupo ${v.subgrupo}$variante",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Norma: ${v.normaOrigenCodigo} · desde ${fechaUi(v.vigenteDesde, "origen")} " +
                                    "hasta ${fechaUi(v.vigenteHasta, "actual")}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Estado: ${etiqueta(v.estadoNormativo.name)}",
                                color = if (pendiente) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface
                            )
                            v.usoContenido?.let { Text("Uso: $it", style = MaterialTheme.typography.bodySmall) }
                            v.funcionamientoDebitos?.let { Text("Débitos: $it", style = MaterialTheme.typography.bodySmall) }
                            v.funcionamientoCreditos?.let { Text("Créditos: $it", style = MaterialTheme.typography.bodySmall) }
                            v.observaciones?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RevisionesVista(vm: NormativaViewModel) {
    val revisiones by vm.revisiones.collectAsStateWithLifecycle()
    if (revisiones.isEmpty()) {
        ContaMovilEmptyState("Sin revisiones registradas", "Cada corrección de datos normativos quedará anotada aquí junto con su valor anterior.", icon = "document")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(revisiones, key = { it.id }) { r ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${r.tabla} · ${r.registro}", style = MaterialTheme.typography.titleSmall)
                        Text("Campo: ${r.campo}")
                        Text("Antes: ${r.valorAnterior ?: "(vacío)"}", style = MaterialTheme.typography.bodySmall)
                        Text("Ahora: ${r.valorNuevo ?: "(vacío)"}", style = MaterialTheme.typography.bodySmall)
                        Text("Motivo: ${r.motivo}", style = MaterialTheme.typography.bodySmall)
                        Text("Fuente: ${r.fuente}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditoriaVista(vm: NormativaViewModel) {
    val resultado by vm.auditoria.collectAsStateWithLifecycle()
    val tipo by vm.tipoEntidad.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Compara las cuentas guardadas en el teléfono con el nomenclador " +
                "(variante ${if (tipo == null) "estatal, por defecto" else "de tu tipo de entidad"}). " +
                "Es de solo lectura: no modifica nada."
        )
        Button(onClick = { vm.auditar() }, modifier = Modifier.fillMaxWidth()) { Text("Ejecutar auditoría") }
        val r = resultado
        if (r != null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Cuentas en el teléfono: ${r.totalEnBase} · esperadas: ${r.totalEsperado}")
                        Text(
                            if (r.sinProblemas) "Sin diferencias con el nomenclador ✓"
                            else "Hay diferencias que revisar",
                            color = if (r.sinProblemas) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.error
                        )
                    }
                }
                item { SeccionAuditoria("Faltan en el teléfono", r.faltantes) }
                item { SeccionAuditoria("Del grupo 30 de la otra variante", r.deOtraVariante) }
                item { SeccionAuditoria("Nombre distinto del nomenclador", r.nombresDistintos) }
                item { SeccionAuditoria("Naturaleza distinta", r.naturalezaDistinta) }
                item { SeccionAuditoria("Cuenta madre distinta", r.madreDistinta) }
                item { SeccionAuditoria("Huérfanas (madre inexistente)", r.huerfanas) }
                item { SeccionAuditoria("Códigos duplicados", r.duplicadas) }
                item { SeccionAuditoria("Creadas por ti (informativo)", r.creadasPorTi) }
            }
        }
    }
}

@Composable
private fun SeccionAuditoria(titulo: String, elementos: List<String>) {
    if (elementos.isEmpty()) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$titulo (${elementos.size})", style = MaterialTheme.typography.titleSmall)
            elementos.take(30).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (elementos.size > 30) {
                Text("… y ${elementos.size - 30} más", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
