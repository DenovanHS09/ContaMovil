package com.contamovil

import android.app.DatePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.contamovil.core.database.dao.ExistenciaResumen
import com.contamovil.feature.contabilidad.ui.ContaMovilEmptyState
import com.contamovil.core.database.entity.AlmacenEntity
import com.contamovil.core.database.entity.ListaPrecioEntity
import com.contamovil.core.database.entity.PrecioProductoEntity
import com.contamovil.feature.contabilidad.export.Celda
import com.contamovil.feature.contabilidad.export.Columna
import com.contamovil.feature.contabilidad.export.FilaReporte
import com.contamovil.feature.contabilidad.export.PDF_A4
import com.contamovil.feature.contabilidad.export.PDF_CARTA
import com.contamovil.feature.contabilidad.export.PDF_CLASICA
import com.contamovil.feature.contabilidad.export.PDF_COMPACTA
import com.contamovil.feature.contabilidad.export.PDF_INSTITUCIONAL
import com.contamovil.feature.contabilidad.export.PDF_VERTICAL
import com.contamovil.feature.contabilidad.export.PDF_HORIZONTAL
import com.contamovil.feature.contabilidad.export.PdfPreferencias
import com.contamovil.feature.contabilidad.export.PdfWriter
import com.contamovil.feature.contabilidad.export.Reporte
import com.contamovil.feature.contabilidad.ui.PerfilEmpresarialViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import java.time.LocalDate
import java.math.BigDecimal

@Composable
fun ExistenciasHistoricasScreen(
    almacenes: List<AlmacenEntity>,
    existenciasActuales: List<ExistenciaResumen>,
    listasPrecios: List<ListaPrecioEntity>,
    precios: List<PrecioProductoEntity>,
    onEditarMinimo: (ExistenciaResumen) -> Unit,
    vm: InventariosViewModel,
    perfilVm: PerfilEmpresarialViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val historicas by vm.existenciasHistoricas.collectAsState()
    val perfil by perfilVm.ui.collectAsState()
    val pdf = PdfPreferencias.config
    LaunchedEffect(context) { PdfPreferencias.cargar(context) }
    var mostrarPersonalizacion by rememberSaveable { mutableStateOf(false) }
    var listaMenu by rememberSaveable { mutableStateOf(false) }
    var listaPrecioId by rememberSaveable { mutableStateOf<Long?>(null) }
    var fechaCorte by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var almacenId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectorAlmacen by remember { mutableStateOf(false) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var agruparPorAlmacen by rememberSaveable { mutableStateOf(true) }

    val listasDisponibles = listasPrecios.filter { lista ->
        lista.activo &&
            (lista.activaDesde == null || lista.activaDesde <= fechaCorte) &&
            (lista.activaHasta == null || lista.activaHasta >= fechaCorte)
    }
    LaunchedEffect(listasDisponibles, listaPrecioId) {
        if (listasDisponibles.none { it.id == listaPrecioId }) {
            listaPrecioId = listasDisponibles.firstOrNull()?.id
        }
    }
    val listaSeleccionada = listasDisponibles.firstOrNull { it.id == listaPrecioId }
    fun precioVigente(productoId: Long): Long? = listaSeleccionada?.let { lista ->
        precios.asSequence()
            .filter { it.listaPrecioId == lista.id && it.productoId == productoId }
            .filter { it.vigenteDesde <= fechaCorte && (it.vigenteHasta == null || it.vigenteHasta >= fechaCorte) }
            .maxByOrNull { it.vigenteDesde }?.precioCentavos
    }
    fun valorExistencia(precioCentavos: Long, cantidadE5: Long): Long =
        BigDecimal.valueOf(precioCentavos).multiply(BigDecimal.valueOf(cantidadE5))
            .divide(BigDecimal.valueOf(100_000L), 0, java.math.RoundingMode.HALF_UP).longValueExact()
    fun dinero(cantidadCentavos: Long): String =
        BigDecimal.valueOf(cantidadCentavos, 2).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()

    LaunchedEffect(fechaCorte, almacenId) {
        vm.consultarExistenciasHistoricas(fechaCorte, almacenId)
    }

    val filasFiltradas = remember(historicas, busqueda, agruparPorAlmacen) {
        val termino = busqueda.trim().lowercase()
        historicas.filter { termino.isBlank() || it.codigo.lowercase().contains(termino) || it.producto.lowercase().contains(termino) || it.almacen.lowercase().contains(termino) }
            .let { filas -> if (agruparPorAlmacen) filas.sortedWith(compareBy<ExistenciaHistorica> { it.almacen.lowercase() }.thenBy { it.producto.lowercase() }) else filas.sortedBy { it.producto.lowercase() } }
    }
    val fechaTexto = LocalDate.ofEpochDay(fechaCorte).toString()
    val almacenTexto = almacenes.firstOrNull { it.id == almacenId }?.nombre ?: "Todos los almacenes"
    fun crearReporte(): Reporte {
        val valores = filasFiltradas.map { fila ->
            val precio = precioVigente(fila.productoId)
            val total = precio?.let { valorExistencia(it, fila.cantidadE5) }
            precio to total
        }
        val totalValorizado = valores.mapNotNull { it.second }.sum()
        val filasPdf = filasFiltradas.mapIndexed { index, fila ->
            val (precio, total) = valores[index]
            FilaReporte(
                listOf(
                    Celda(fila.codigo),
                    Celda(fila.producto),
                    Celda(fila.almacen),
                    Celda(BigDecimal.valueOf(fila.cantidadE5, 5).stripTrailingZeros().toPlainString()),
                    Celda(precio?.let(::dinero) ?: "—"),
                    Celda(total?.let(::dinero) ?: "—")
                )
            )
        }.toMutableList()
        if (valores.any { it.second != null }) {
            filasPdf += FilaReporte(
                listOf(Celda(""), Celda(""), Celda(""), Celda(""), Celda("Total valorizado"),
                    Celda(dinero(totalValorizado))),
                negrita = true, lineaArriba = true
            )
        }
        val identidad = perfil
        val preferencias = PdfPreferencias.config
        return Reporte(
            hoja = "Existencias",
            titulo = "Informe de existencias",
            lineasInfo = listOf(
                "Fecha de corte: $fechaTexto",
                "Almacén: $almacenTexto",
                "Lista de precios: ${listaSeleccionada?.let { "${it.nombre} · ${it.moneda}" } ?: "Sin lista seleccionada"}",
                "Precios vigentes a la fecha de corte · Importes en CUP"
            ),
            columnas = listOf(
                Columna("Código", 48f),
                Columna("Producto", 160f),
                Columna("Almacén", 105f),
                Columna("Cantidad", 72f, derecha = true),
                Columna("Precio unitario", 82f, derecha = true),
                Columna("Valor total", 82f, derecha = true)
            ),
            filas = filasPdf,
            nombreArchivo = "contamovil-existencias-${fechaTexto.replace("-", "")}",
            generado = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
            nombreEmpresa = identidad.nombre.takeIf { it.isNotBlank() },
            direccionEmpresa = if (preferencias.mostrarDireccion) identidad.direccion.takeIf { it.isNotBlank() } else null,
            logoEmpresa = if (preferencias.mostrarLogo) identidad.logo else null,
            plantillaPdf = preferencias.plantilla,
            tamanoPapel = preferencias.tamanoPapel,
            orientacionPdf = preferencias.orientacion
        )
    }

    val exportar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val reporte = crearReporte()
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    PdfWriter.escribir(reporte, output)
                } ?: error("No se pudo abrir el destino del PDF.")
            }.onSuccess {
                Toast.makeText(context, "Informe PDF guardado.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, it.message ?: "No se pudo crear el PDF.", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CONSULTA DE EXISTENCIAS", style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                androidx.compose.material3.OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Buscar producto, código o almacén") }
                )
                OutlinedButton(
                    onClick = { agruparPorAlmacen = !agruparPorAlmacen },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (agruparPorAlmacen) "Agrupación: almacén" else "Agrupación: producto") }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val fecha = LocalDate.ofEpochDay(fechaCorte)
                            DatePickerDialog(
                                context,
                                { _, year, month, day -> fechaCorte = LocalDate.of(year, month + 1, day).toEpochDay() },
                                fecha.year, fecha.monthValue - 1, fecha.dayOfMonth
                            ).apply { datePicker.maxDate = LocalDate.now().toEpochDay() * 86_400_000L }.show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Corte: $fechaTexto") }
                    OutlinedButton(
                        onClick = { selectorAlmacen = true },
                        modifier = Modifier.weight(1f)
                    ) { Text(almacenTexto, maxLines = 1) }
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = selectorAlmacen,
                    onDismissRequest = { selectorAlmacen = false }
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Todos los almacenes") },
                        onClick = { almacenId = null; selectorAlmacen = false }
                    )
                    almacenes.forEach { almacen ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(almacen.nombre) },
                            onClick = { almacenId = almacen.id; selectorAlmacen = false }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { listaMenu = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Lista de precios: ${listaSeleccionada?.nombre ?: "Sin lista disponible"}") }
                androidx.compose.material3.DropdownMenu(
                    expanded = listaMenu,
                    onDismissRequest = { listaMenu = false }
                ) {
                    listasDisponibles.forEach { lista ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text("${lista.nombre} · ${lista.moneda}") },
                            onClick = { listaPrecioId = lista.id; listaMenu = false }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportar.launch("Existencias_$fechaTexto.pdf") },
                        modifier = Modifier.weight(1f),
                        enabled = !perfil.cargando && filasFiltradas.isNotEmpty()
                    ) { Text("Exportar PDF") }
                    OutlinedButton(
                        onClick = { mostrarPersonalizacion = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Personalizar PDF") }
                }
                OutlinedButton(
                    onClick = { fechaCorte = LocalDate.now().toEpochDay(); almacenId = null; busqueda = ""; agruparPorAlmacen = true; listaPrecioId = null },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Restablecer filtros") }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "${filasFiltradas.size} registros · $almacenTexto · corte $fechaTexto",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        if (filasFiltradas.isEmpty()) {
            ContaMovilEmptyState(
                title = "Sin existencias en esta fecha",
                description = "No hay saldos positivos para el almacén y la fecha seleccionados.",
                icon = "inventory"
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filasFiltradas, key = { _, fila -> "${fila.productoId}-${fila.almacenId}" }) { index, fila ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val claveActual = if (agruparPorAlmacen) fila.almacen else fila.producto
                        val claveAnterior = filasFiltradas.getOrNull(index - 1)?.let {
                            if (agruparPorAlmacen) it.almacen else it.producto
                        }
                        if (index == 0 || claveActual != claveAnterior) {
                            Text(
                                if (agruparPorAlmacen) "ALMACÉN · $claveActual" else "PRODUCTO · $claveActual",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(fila.producto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${fila.codigo} · ${fila.almacen} · ${fila.unidadMedida}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "Existencia al corte: ${BigDecimal.valueOf(fila.cantidadE5, 5).stripTrailingZeros().toPlainString()} ${fila.unidadMedida}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            precioVigente(fila.productoId)?.let { precio ->
                                Text("Precio unitario: ${dinero(precio)} CUP · Valor de existencia: ${dinero(valorExistencia(precio, fila.cantidadE5))} CUP",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } ?: Text("Sin precio vigente en la lista seleccionada",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (fechaCorte == LocalDate.now().toEpochDay()) {
                                val actual = existenciasActuales.firstOrNull {
                                    it.productoId == fila.productoId && it.almacenId == fila.almacenId
                                }
                                if (actual != null) {
                                    Text("Mínimo: ${BigDecimal.valueOf(actual.minimoE5, 5).stripTrailingZeros().toPlainString()}",
                                        style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(onClick = { onEditarMinimo(actual) }) { Text("Configurar mínimo") }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }

    if (mostrarPersonalizacion) {
        AlertDialog(
            onDismissRequest = { mostrarPersonalizacion = false },
            title = { Text("Personalizar PDF de existencias") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tamaño de papel", style = MaterialTheme.typography.titleSmall)
                    listOf(PDF_A4 to "A4", PDF_CARTA to "Carta").forEach { (valor, etiqueta) ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = pdf.tamanoPapel == valor,
                                onClick = { PdfPreferencias.guardarTamanoPapel(context, valor) })
                            Text(etiqueta)
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("Orientación", style = MaterialTheme.typography.titleSmall)
                    listOf(PDF_VERTICAL to "Vertical", PDF_HORIZONTAL to "Horizontal").forEach { (valor, etiqueta) ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = pdf.orientacion == valor,
                                onClick = { PdfPreferencias.guardarOrientacion(context, valor) })
                            Text(etiqueta)
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Text("Plantilla", style = MaterialTheme.typography.titleSmall)
                    listOf(
                        PDF_CLASICA to "Clásica",
                        PDF_INSTITUCIONAL to "Institucional",
                        PDF_COMPACTA to "Compacta"
                    ).forEach { (valor, etiqueta) ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            RadioButton(selected = pdf.plantilla == valor,
                                onClick = { PdfPreferencias.guardarPlantilla(context, valor) })
                            Text(etiqueta)
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = pdf.mostrarLogo,
                            onCheckedChange = { PdfPreferencias.guardarMostrarLogo(context, it) })
                        Text("Mostrar logotipo de la empresa")
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = pdf.mostrarDireccion,
                            onCheckedChange = { PdfPreferencias.guardarMostrarDireccion(context, it) })
                        Text("Mostrar dirección de la empresa")
                    }
                    Text("El nombre y el logotipo se toman de Empresa → Perfil empresarial. Estas preferencias son compartidas con los PDF de Contabilidad.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = { mostrarPersonalizacion = false }) { Text("Listo") }
            }
        )
    }
}


    filas: List<ExistenciaHistorica>,
    fecha: String,
    almacen: String,
    output: java.io.OutputStream
) {
    val documento = PdfDocument()
    val ancho = 595
    val alto = 842
    val titulo = Paint().apply { textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val subtitulo = Paint().apply { textSize = 10f; typeface = Typeface.DEFAULT }
    val cabecera = Paint().apply { textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val cuerpo = Paint().apply { textSize = 9f; typeface = Typeface.DEFAULT }
    var paginaNumero = 1
    var pagina = documento.startPage(PdfDocument.PageInfo.Builder(ancho, alto, paginaNumero).create())
    var y = 46f

    fun encabezado() {
        pagina.canvas.drawText("CONTAMOVIL · EXISTENCIAS", 36f, y, titulo)
        y += 24f
        pagina.canvas.drawText("Fecha de corte: $fecha", 36f, y, subtitulo)
        y += 15f
        pagina.canvas.drawText("Almacén: $almacen", 36f, y, subtitulo)
        y += 24f
        pagina.canvas.drawText("Código", 36f, y, cabecera)
        pagina.canvas.drawText("Producto", 110f, y, cabecera)
        pagina.canvas.drawText("Almacén", 330f, y, cabecera)
        pagina.canvas.drawText("Cantidad", 475f, y, cabecera)
        y += 12f
        pagina.canvas.drawLine(36f, y, 559f, y, cuerpo)
        y += 16f
    }
    encabezado()
    filas.forEach { fila ->
        if (y > 790f) {
            documento.finishPage(pagina)
            paginaNumero += 1
            pagina = documento.startPage(PdfDocument.PageInfo.Builder(ancho, alto, paginaNumero).create())
            y = 46f
            encabezado()
        }
        val producto = if (fila.producto.length > 34) fila.producto.take(31) + "…" else fila.producto
        val almacenFila = if (fila.almacen.length > 22) fila.almacen.take(19) + "…" else fila.almacen
        val cantidad = BigDecimal.valueOf(fila.cantidadE5, 5).stripTrailingZeros().toPlainString()
        pagina.canvas.drawText(fila.codigo.take(12), 36f, y, cuerpo)
        pagina.canvas.drawText(producto, 110f, y, cuerpo)
        pagina.canvas.drawText(almacenFila, 330f, y, cuerpo)
        pagina.canvas.drawText(cantidad, 475f, y, cuerpo)
        y += 18f
    }
    if (filas.isEmpty()) pagina.canvas.drawText("Sin existencias para los filtros seleccionados.", 36f, y, cuerpo)
    documento.finishPage(pagina)
    try { documento.writeTo(output) } finally { documento.close() }
}
