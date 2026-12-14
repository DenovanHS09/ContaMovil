package com.contamovil

import android.app.DatePickerDialog
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import java.time.LocalDate
import java.math.BigDecimal

@Composable
fun ExistenciasHistoricasScreen(
    almacenes: List<AlmacenEntity>,
    existenciasActuales: List<ExistenciaResumen>,
    onEditarMinimo: (ExistenciaResumen) -> Unit,
    vm: InventariosViewModel
) {
    val context = LocalContext.current
    val historicas by vm.existenciasHistoricas.collectAsState()
    var fechaCorte by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var almacenId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectorAlmacen by remember { mutableStateOf(false) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var agruparPorAlmacen by rememberSaveable { mutableStateOf(true) }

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
    val exportar = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    crearPdfExistencias(filasFiltradas, fechaTexto, almacenTexto, output)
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { exportar.launch("Existencias_$fechaTexto.pdf") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Exportar PDF") }
                    OutlinedButton(
                        onClick = { fechaCorte = LocalDate.now().toEpochDay(); almacenId = null; busqueda = ""; agruparPorAlmacen = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Restablecer") }
                }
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
}

private fun crearPdfExistencias(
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
