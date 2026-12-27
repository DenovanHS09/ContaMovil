package com.contamovil.feature.contabilidad.ui

import androidx.compose.animation.animateContentSize

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.contamovil.core.database.entity.InstrumentoNorma
import com.contamovil.core.database.entity.NormaEntity
import java.time.LocalDate
import java.time.format.DateTimeParseException

private fun etiqueta(nombre: String): String = nombre.lowercase().replace('_', ' ')

private fun estadoNormaUi(nombre: String): String = when (nombre) {
    "VIGENTE" -> "Vigente"
    "MODIFICADA" -> "Modificada"
    "DEROGADA" -> "Derogada"
    "VIGENCIA_TEMPORAL_CERRADA" -> "Vigencia temporal concluida"
    "SIN_VERIFICAR" -> "Vigencia sin verificar"
    else -> etiqueta(nombre).replaceFirstChar { it.uppercase() }
}

private fun verificacionNormaUi(nombre: String): String = when (nombre) {
    "TEXTO_OFICIAL_LEIDO" -> "Texto oficial leído"
    "TEXTO_PARCIAL" -> "Texto oficial parcial"
    "SOLO_FICHA_GACETA" -> "Solo ficha de Gaceta"
    "SOLO_REFERENCIA_EN_OTRA_NORMA" -> "Referencia en otra norma"
    "SOLO_DOCUMENTO_INFORMATIVO" -> "Documento informativo"
    "SIN_VERIFICAR" -> "Sin verificar"
    else -> etiqueta(nombre).replaceFirstChar { it.uppercase() }
}

private fun estadoCuentaUi(nombre: String): String = when (nombre) {
    "CONFIRMADO" -> "Confirmado"
    "PENDIENTE_INTERPRETACION" -> "Pendiente de interpretación"
    "PENDIENTE_VERIFICACION" -> "Pendiente de verificación"
    else -> etiqueta(nombre).replaceFirstChar { it.uppercase() }
}

private fun instrumentoNormaUi(nombre: String): String = when (nombre) {
    "NOMENCLADOR_EMPRESARIAL" -> "Nomenclador de cuentas empresarial"
    "NOMENCLADOR_PRESUPUESTADO" -> "Nomenclador presupuestado"
    "CLASIFICADOR_OBJETO_GASTO" -> "Clasificador por objeto del gasto"
    "PROFORMAS_ESTADOS_FINANCIEROS" -> "Proformas de estados financieros"
    "NORMA_CONTABLE" -> "Norma de contabilidad"
    "SISTEMA_CONTABILIDAD_GUBERNAMENTAL" -> "Contabilidad gubernamental"
    "TENEDURIA_LIBROS" -> "Teneduría de libros"
    else -> "Otra disposición relacionada"
}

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

@Composable
private fun EstadoCargaNormativa() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        CircularProgressIndicator()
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
            Modifier.padding(padding).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Marco normativo", "Cambios", "Cuenta", "Trazabilidad", "Auditoría").forEachIndexed { i, titulo ->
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

private fun ambitoNorma(n: NormaEntity): String = when {
    n.instrumento == InstrumentoNorma.NOMENCLADOR_EMPRESARIAL -> "Empresarial"
    n.codigo == "RES-351-2021" -> "MIPYMES"
    n.codigo == "RES-346-2021" || n.codigo == "RES-272-2024" -> "Cuenta propia"
    n.instrumento == InstrumentoNorma.CLASIFICADOR_OBJETO_GASTO ||
        n.instrumento == InstrumentoNorma.NOMENCLADOR_PRESUPUESTADO ||
        n.instrumento == InstrumentoNorma.SISTEMA_CONTABILIDAD_GUBERNAMENTAL -> "Presupuesto"
    n.instrumento == InstrumentoNorma.TENEDURIA_LIBROS -> "Teneduría"
    else -> "Relacionadas"
}

@Composable
private fun NormasVista(vm: NormativaViewModel) {
    val normas by vm.normas.collectAsStateWithLifecycle()
    var busqueda by rememberSaveable { mutableStateOf("") }
    var ambito by rememberSaveable { mutableStateOf("Todos") }
    val ambitos = listOf("Todos", "Empresarial", "MIPYMES", "Cuenta propia", "Presupuesto", "Teneduría", "Relacionadas")
    val listaNormas = normas.orEmpty()
    val filtradas = listaNormas.filter { n ->
        (ambito == "Todos" || ambitoNorma(n) == ambito) &&
            (busqueda.isBlank() || listOf(
                n.codigo, "${n.numero}/${n.anio}", n.titulo, n.gaceta,
                n.identificador.orEmpty(), n.observaciones.orEmpty()
            ).any { it.contains(busqueda.trim(), ignoreCase = true) })
    }

    if (normas == null) {
        EstadoCargaNormativa()
    } else if (listaNormas.isEmpty()) {
        ContaMovilEmptyState("Sin disposiciones registradas", "No hay disposiciones normativas cargadas en la base de datos.", icon = "document")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item {
                ContaMovilScreenHeader(
                    "Marco contable cubano",
                    "Nomencladores, clasificadores y disposiciones relacionadas, separados por ámbito de aplicación."
                )
                Spacer(Modifier.height(8.dp))
                ContaMovilInfoCard {
                    Text("Criterio de aplicación", style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text(
                        "La Res. 494/2016, modificada por la 407/2019, constituye la referencia empresarial. " +
                            "Las MIPYMES la utilizan por la Res. 351/2021. El régimen de trabajadores por cuenta propia " +
                            "cambió con la Res. 272/2024 y no debe confundirse con el nomenclador empresarial.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ContaMovilStatusLabel("Empresarial", emphasized = true)
                        ContaMovilStatusLabel("MIPYMES")
                        ContaMovilStatusLabel("TCP")
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Buscar resolución, número o contenido") }
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ambitos.forEach { opcion ->
                        FilterChip(
                            selected = ambito == opcion,
                            onClick = { ambito = opcion },
                            label = { Text(opcion) }
                        )
                    }
                }
                Text(
                    "${filtradas.size} disposiciones · ${listaNormas.count { it.estado.name == "VIGENTE" }} registradas como vigentes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(filtradas, key = { it.id }) { n ->
                var expandida by rememberSaveable(n.id) { mutableStateOf(false) }
                val fuente = n.gaceta + (n.identificador?.let { " ($it)" } ?: "")
                ContaMovilActionCard(
                    modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expandida) "Ficha expandida" else "Ficha contraída" },
                    onClick = { expandida = !expandida }
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text("Resolución ${n.numero}/${n.anio}", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            ContaMovilStatusLabel(ambitoNorma(n), emphasized = ambitoNorma(n) == "Empresarial")
                        }
                        Text(n.titulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${estadoNormaUi(n.estado.name)} · ${verificacionNormaUi(n.verificacion.name)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = when (n.estado.name) {
                                "VIGENTE" -> MaterialTheme.colorScheme.primary
                                "DEROGADA" -> MaterialTheme.colorScheme.error
                                "VIGENCIA_TEMPORAL_CERRADA" -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.secondary
                            }
                        )
                        Text(
                            if (expandida) "Ocultar ficha" else "Ver ficha completa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (expandida) {
                            androidx.compose.material3.HorizontalDivider()
                            Text("Tipo de disposición: ${instrumentoNormaUi(n.instrumento.name)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Fuente oficial: $fuente", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Fechas — firma: ${fechaUi(n.fechaFirma)} · publicación: ${fechaUi(n.fechaPublicacion)} · vigencia: ${fechaUi(n.fechaVigencia)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            n.derogadaPorCodigo?.let { Text("Derogada por: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                            n.observaciones?.takeIf { it.isNotBlank() }?.let {
                                Text("Alcance y observaciones: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
            if (filtradas.isEmpty()) {
                item { ContaMovilEmptyState("No hay resultados", "Prueba otra búsqueda o selecciona otro ámbito.", icon = "search") }
            }
        }
    }
}


@Composable
private fun CambiosVista(vm: NormativaViewModel) {
    val cambios by vm.cambios.collectAsStateWithLifecycle()
    val lista = cambios
    if (lista == null) {
        EstadoCargaNormativa()
    } else if (lista.isEmpty()) {
        ContaMovilEmptyState("Sin cambios registrados", "Las modificaciones del nomenclador aparecerán aquí cuando existan registros.", icon = "document")
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(lista, key = { it.id }) { c ->
                val pendiente = c.estado.name.startsWith("PENDIENTE")
                ContaMovilRikkaOutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "${c.normaCodigo} · cuenta ${c.cuentaCodigo}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(etiqueta(c.tipoCambio.name))
                        Text(
                            "Estado: ${estadoCuentaUi(c.estado.name)}",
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
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(lista, key = { it.id }) { v ->
                    val pendiente = v.estadoNormativo.name.startsWith("PENDIENTE")
                    var expandida by rememberSaveable(v.id) { mutableStateOf(false) }
                    val variante = v.variante?.let { " · ${etiqueta(it)}" } ?: ""
                    ContaMovilActionCard(
                        modifier = Modifier.fillMaxWidth().semantics {
                            stateDescription = if (expandida) "Detalle de cuenta expandido" else "Detalle de cuenta contraído"
                        },
                        onClick = { expandida = !expandida }
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(10.dp).animateContentSize(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                "${v.cuentaCodigo} · ${v.denominacion}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${etiqueta(v.naturaleza.name)} · grupo ${v.grupo} · subgrupo ${v.subgrupo}$variante",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Norma: ${v.normaOrigenCodigo} · ${estadoCuentaUi(v.estadoNormativo.name)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (pendiente) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                if (expandida) "Ocultar detalle" else "Ver uso y funcionamiento",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (expandida) {
                                androidx.compose.material3.HorizontalDivider()
                                Text(
                                    "Vigencia: desde ${fechaUi(v.vigenteDesde, "origen")} · hasta ${fechaUi(v.vigenteHasta, "actual")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                v.usoContenido?.let { Text("Uso: $it", style = MaterialTheme.typography.bodyMedium) }
                                v.funcionamientoDebitos?.let { Text("Débitos: $it", style = MaterialTheme.typography.bodyMedium) }
                                v.funcionamientoCreditos?.let { Text("Créditos: $it", style = MaterialTheme.typography.bodyMedium) }
                                v.observaciones?.let { Text("Observaciones: $it", style = MaterialTheme.typography.bodySmall) }
                            }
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
    val lista = revisiones
    if (lista == null) {
        EstadoCargaNormativa()
    } else if (lista.isEmpty()) {
        ContaMovilEmptyState("Sin revisiones registradas", "Cada corrección de datos normativos quedará anotada aquí junto con su valor anterior.", icon = "document")
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(lista, key = { it.id }) { r ->
                ContaMovilRikkaOutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
    ContaMovilRikkaOutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("$titulo (${elementos.size})", style = MaterialTheme.typography.titleSmall)
            elementos.take(30).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (elementos.size > 30) {
                Text("… y ${elementos.size - 30} más", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
