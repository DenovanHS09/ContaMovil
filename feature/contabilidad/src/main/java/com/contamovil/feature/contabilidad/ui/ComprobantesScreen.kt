package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contamovil.core.database.dao.ComprobanteResumen
import com.contamovil.core.database.dao.LineaDetalle
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.feature.contabilidad.data.FORMATO_FECHA
import com.contamovil.feature.contabilidad.ui.CampoFechaCalendario
import com.contamovil.feature.contabilidad.data.formatCentavos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private fun fechaTexto(epochDia: Long): String =
    LocalDate.ofEpochDay(epochDia).format(FORMATO_FECHA)

private fun fechaHoraTexto(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))

/** Lista de comprobantes registrados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComprobantesScreen(
    vm: ComprobantesViewModel,
    onNuevo: () -> Unit,
    onEditar: (ComprobanteResumen) -> Unit
) {
    val lista by vm.comprobantes.collectAsStateWithLifecycle()
    var seleccionado by remember { mutableStateOf<ComprobanteResumen?>(null) }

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
                                "receipt",
                                modifier = Modifier.padding(8.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                secondaryTint = MaterialTheme.colorScheme.secondary,
                                contentDescription = null
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("Comprobantes", modifier = Modifier.semantics { heading() }, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("Registro y consulta contable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevo) {
                ContaMovilIcon("add", tint = MaterialTheme.colorScheme.onPrimary, secondaryTint = MaterialTheme.colorScheme.secondary, contentDescription = "Nuevo comprobante")
            }
        }
    ) { padding ->
        if (lista.isEmpty()) {
            Column(Modifier.padding(padding).padding(16.dp)) {
                ContaMovilEmptyState(
                    title = "Todavía no hay comprobantes",
                    description = "Toca + para registrar el primero y comenzar el historial contable.",
                    icon = "receipt"
                )
            }
        } else {
            LazyColumn(
                Modifier.padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(lista, key = { it.id }) { c ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { seleccionado = c },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Comprobante N.º ${c.numero}", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                Text(fechaTexto(c.fecha), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(c.concepto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (c.anuladoEn != null) "ANULADO" else if (c.modificadoEn != null) "Editado" else "Registrado",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (c.anuladoEn != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text("${formatCentavos(c.total)} CUP", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }

    seleccionado?.let { c ->
        DetalleComprobanteDialog(
            vm = vm,
            comprobante = c,
            onCerrar = { seleccionado = null },
            onEditar = { seleccionado = null; onEditar(c) }
        )
    }
}

@Composable
private fun DetalleComprobanteDialog(
    vm: ComprobantesViewModel,
    comprobante: ComprobanteResumen,
    onCerrar: () -> Unit,
    onEditar: () -> Unit
) {
    var lineas by remember { mutableStateOf<List<LineaDetalle>?>(null) }
    var confirmarAnulacion by remember { mutableStateOf(false) }
    var motivoAnulacion by remember { mutableStateOf("") }
    var errorAnulacion by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(comprobante.id) { lineas = vm.detalle(comprobante.id) }

    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Comprobante N.º ${comprobante.numero}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("${fechaTexto(comprobante.fecha)} · ${comprobante.concepto}")
                comprobante.modificadoEn?.let {
                    Text("Modificado: ${fechaHoraTexto(it)}", style = MaterialTheme.typography.bodySmall)
                }
                comprobante.anuladoEn?.let {
                    Text("ANULADO: ${fechaHoraTexto(it)}", color = MaterialTheme.colorScheme.error)
                    Text("Motivo: ${comprobante.motivoAnulacion.orEmpty()}")
                }
                lineas?.forEach { l ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("${l.codigo} ${l.cuenta}")
                            if (l.descripcion.isNotBlank()) {
                                Text(l.descripcion, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(
                            if (l.debito > 0) "D ${formatCentavos(l.debito)}"
                            else "C ${formatCentavos(l.credito)}"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                if (comprobante.anuladoEn == null) {
                    TextButton(onClick = onEditar) { Text("Editar") }
                    TextButton(onClick = { confirmarAnulacion = true }) { Text("Anular") }
                }
                TextButton(onClick = onCerrar) { Text("Cerrar") }
            }
        }
    )

    if (confirmarAnulacion) {
        ContaMovilDialog(
            onDismissRequest = { confirmarAnulacion = false },
            title = { Text("Anular comprobante N.º ${comprobante.numero}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("El comprobante y sus asientos se conservarán en el historial, pero dejarán de afectar los informes contables. Esta acción no se puede deshacer.")
                    OutlinedTextField(
                        value = motivoAnulacion,
                        onValueChange = { motivoAnulacion = it; errorAnulacion = null },
                        label = { Text("Motivo de anulación") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    errorAnulacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (motivoAnulacion.isBlank()) {
                        errorAnulacion = "Debes indicar el motivo de anulación"
                    } else {
                        vm.anular(comprobante.id, motivoAnulacion) { ok, error ->
                            if (ok) { confirmarAnulacion = false; onCerrar() }
                            else errorAnulacion = error
                        }
                    }
                }) { Text("Confirmar anulación") }
            },
            dismissButton = { TextButton(onClick = { confirmarAnulacion = false }) { Text("Cancelar") } }
        )
    }
}

/** Formulario para registrar un comprobante con partida doble. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoComprobanteScreen(vm: ComprobantesViewModel, onTerminar: () -> Unit) {
    val form by vm.form.collectAsStateWithLifecycle()
    val cuentas by vm.cuentasMovimiento.collectAsStateWithLifecycle()
    var lineaEligiendo by remember { mutableStateOf<Int?>(null) }

    val td = form.totalDebito
    val tc = form.totalCredito

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(form.numero?.let { "Editar comprobante N.º $it" } ?: "Nuevo comprobante", modifier = Modifier.semantics { heading() }) },
                navigationIcon = {
                    IconButton(onClick = onTerminar, enabled = !form.guardando) {
                        ContaMovilIcon("close", tint = MaterialTheme.colorScheme.onSurface, contentDescription = "Cancelar")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { vm.guardar(onTerminar) },
                        enabled = !form.guardando
                    ) {
                        Text(if (form.guardando) "Guardando…" else "Guardar")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoFechaCalendario(
                        value = form.fecha,
                        onValueChange = vm::setFecha,
                        label = "Fecha (dd/mm/aaaa)",
                        enabled = !form.guardando,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = form.concepto, onValueChange = vm::setConcepto,
                        label = { Text("Concepto") }, modifier = Modifier.fillMaxWidth(),
                        enabled = !form.guardando
                    )
                }
            }
            items(form.lineas, key = { it.id }) { l ->
                LineaEditor(
                    linea = l,
                    puedeQuitar = form.lineas.size > 2,
                    bloqueada = form.guardando,
                    onElegirCuenta = { lineaEligiendo = l.id },
                    onCambio = vm::cambiarLinea,
                    onQuitar = { vm.quitarLinea(l.id) }
                )
            }
            item {
                TextButton(onClick = vm::agregarLinea, enabled = !form.guardando) { Text("+ Añadir línea") }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Débitos: ${formatCentavos(td)} CUP")
                    Text("Créditos: ${formatCentavos(tc)} CUP")
                    if (td != tc) {
                        Text(
                            "Diferencia: ${formatCentavos(abs(td - tc))} CUP",
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (td > 0) {
                        Text("Cuadra ✓")
                    }
                    form.error?.let {
                        Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item { Spacer(Modifier.padding(24.dp)) }
        }
    }

    lineaEligiendo?.let { id ->
        SelectorCuentaDialog(
            cuentas = cuentas,
            onElegir = { vm.elegirCuenta(id, it); lineaEligiendo = null },
            onCerrar = { lineaEligiendo = null }
        )
    }
}

@Composable
private fun LineaEditor(
    linea: LineaForm,
    puedeQuitar: Boolean,
    bloqueada: Boolean = false,
    onElegirCuenta: () -> Unit,
    onCambio: (LineaForm) -> Unit,
    onQuitar: () -> Unit
) {
    ContaMovilRikkaOutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onElegirCuenta, enabled = !bloqueada, modifier = Modifier.weight(1f)) {
                    Text(
                        linea.cuenta?.let { "${it.codigo} ${it.nombre}" } ?: "Elegir cuenta",
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (puedeQuitar) {
                    IconButton(onClick = onQuitar, enabled = !bloqueada) {
                        ContaMovilIcon("delete", tint = MaterialTheme.colorScheme.error, contentDescription = "Quitar línea")
                    }
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 520.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = linea.debito,
                            onValueChange = {
                                onCambio(linea.copy(debito = it, credito = if (it.isNotBlank()) "" else linea.credito))
                            },
                            label = { Text("Débito") }, singleLine = true, enabled = !bloqueada,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = linea.credito,
                            onValueChange = {
                                onCambio(linea.copy(credito = it, debito = if (it.isNotBlank()) "" else linea.debito))
                            },
                            label = { Text("Crédito") }, singleLine = true, enabled = !bloqueada,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = linea.debito,
                            onValueChange = {
                                onCambio(linea.copy(debito = it, credito = if (it.isNotBlank()) "" else linea.credito))
                            },
                            label = { Text("Débito") }, singleLine = true, enabled = !bloqueada,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = linea.credito,
                            onValueChange = {
                                onCambio(linea.copy(credito = it, debito = if (it.isNotBlank()) "" else linea.debito))
                            },
                            label = { Text("Crédito") }, singleLine = true, enabled = !bloqueada,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            OutlinedTextField(
                value = linea.descripcion,
                onValueChange = { onCambio(linea.copy(descripcion = it)) },
                label = { Text("Descripción (opcional)") }, singleLine = true, enabled = !bloqueada,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun SelectorCuentaDialog(
    cuentas: List<CuentaEntity>,
    onElegir: (CuentaEntity) -> Unit,
    onCerrar: () -> Unit,
    titulo: String = "Elegir cuenta"
) {
    var busqueda by remember { mutableStateOf("") }
    val filtradas = remember(busqueda, cuentas) {
        val q = busqueda.trim()
        if (q.isEmpty()) cuentas
        else cuentas.filter {
            it.codigo.contains(q, ignoreCase = true) || it.nombre.contains(q, ignoreCase = true)
        }
    }

    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column {
                OutlinedTextField(
                    value = busqueda, onValueChange = { busqueda = it },
                    label = { Text("Buscar por código o nombre") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (cuentas.isEmpty()) {
                    Text(
                        "No hay cuentas que admitan movimientos. Carga el nomenclador en la pestaña Cuentas.",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(filtradas, key = { it.id }) { c ->
                        ListItem(
                            modifier = Modifier.clickable { onElegir(c) },
                            overlineContent = { Text(c.codigo) },
                            headlineContent = { Text(c.nombre) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}
