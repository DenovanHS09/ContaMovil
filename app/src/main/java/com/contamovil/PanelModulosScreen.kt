package com.contamovil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.feature.contabilidad.data.formatCentavos
import com.contamovil.feature.contabilidad.ui.ComprobantesViewModel
import com.contamovil.feature.contabilidad.ui.ContaMovilIcon
import com.contamovil.feature.contabilidad.ui.ContaMovilActionCard
import com.contamovil.feature.contabilidad.ui.ContaMovilSurfaceCard
import com.contamovil.feature.contabilidad.ui.ContaMovilRikkaCard
import com.contamovil.feature.contabilidad.ui.LocalContaMovilSpacingScale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Inicio resume flujos locales reales: no inventa importes ni tendencias. */
@Composable
fun PanelModulosScreen(
    onAbrirDestino: (String) -> Unit
) {
    val context = LocalContext.current
    val preferencias = remember { context.getSharedPreferences("contamovil_accesos_inicio", Context.MODE_PRIVATE) }
    val destinos = listOf(
        "contabilidad" to ("Contabilidad" to "accounting"),
        "nuevo_comprobante" to ("Nuevo comprobante" to "invoice"),
        "plan_cuentas" to ("Plan de cuentas" to "accounting"),
        "comprobantes" to ("Comprobantes" to "invoice"),
        "informes" to ("Informes" to "analytics"),
        "inventarios" to ("Inventarios" to "inventory"),
        "ajustes" to ("Configuración" to "settings")
    )
    val predeterminados = listOf("contabilidad", "inventarios", "ajustes")
    var accesos by remember {
        mutableStateOf(preferencias.getString("orden", null)?.split(",")
            ?.filter { id -> destinos.any { it.first == id } }?.distinct()
            ?.takeIf { it.isNotEmpty() } ?: predeterminados)
    }
    var editarAccesos by remember { mutableStateOf(false) }
    var seleccionEditor by remember { mutableStateOf(accesos) }
    val seleccionEditorActual by rememberUpdatedState(seleccionEditor)
    val comprobantesVm: ComprobantesViewModel = hiltViewModel()
    val inventariosVm: InventariosViewModel = hiltViewModel()
    val comprobantes by comprobantesVm.comprobantes.collectAsState()
    val productos by inventariosVm.productos.collectAsState()
    val almacenes by inventariosVm.almacenes.collectAsState()
    val bajoMinimo by inventariosVm.bajoMinimo.collectAsState()
    val spacingScale = LocalContaMovilSpacingScale.current
    val fecha = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))
    ).replaceFirstChar { it.uppercase(Locale("es")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp * spacingScale,
            top = 10.dp * spacingScale,
            end = 14.dp * spacingScale,
            bottom = 16.dp * spacingScale
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp * spacingScale)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                ContaMovilIcon(
                                    "quantum",
                                    modifier = Modifier.size(25.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    secondaryTint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(
                                "CONTA",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF24C6D9),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                "MOVIL",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF7867F5),
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                    Text(
                        "Gestión y control",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            }
            Spacer(Modifier.height(5.dp * spacingScale))
            Text(
                "Inicio",
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Resumen general de la actividad",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(fecha, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                modifier = Modifier.padding(top = 6.dp).size(width = 64.dp, height = 3.dp),
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50)
            ) {}
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IndicadorInicio("COMPROBANTES", comprobantes.size.toString(), "Documentos registrados", "invoice",
                        MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                    IndicadorInicio("PRODUCTOS", productos.size.toString(), "En el catálogo", "inventory",
                        MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IndicadorInicio("ALMACENES", almacenes.size.toString(), "Configurados", "warehouse",
                        MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                    IndicadorInicio("BAJO MÍNIMO", bajoMinimo.size.toString(), "Alertas de existencias", "analytics",
                        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mis accesos", modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground)
                    TextButton(onClick = { seleccionEditor = accesos; editarAccesos = true }) {
                        Text("Personalizar")
                    }
                }
                accesos.chunked(2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        fila.forEach { id ->
                            val destino = destinos.first { it.first == id }.second
                            AccesoInicio(destino.first, destino.second, { onAbrirDestino(id) }, Modifier.weight(1f))
                        }
                        repeat(2 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Actividad reciente",
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Últimos ${minOf(comprobantes.size, 5)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (comprobantes.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(Modifier.padding(13.dp * spacingScale), verticalArrangement = Arrangement.spacedBy(3.dp * spacingScale)) {
                        Text("Todavía no hay actividad contable", fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface)
                        Text("Los comprobantes que registres aparecerán aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(comprobantes.take(5), key = { it.id }) { comprobante ->
                ContaMovilSurfaceCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                ContaMovilIcon("invoice", modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    secondaryTint = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Comprobante #${comprobante.numero}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                comprobante.concepto,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                LocalDate.ofEpochDay(comprobante.fecha).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatCentavos(comprobante.total) + " CUP",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text("Registrado", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }
            }
        }
    }
    if (editarAccesos) {
        AlertDialog(
            onDismissRequest = { editarAccesos = false },
            title = { Text("Personalizar accesos") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Selecciona los accesos y ordénalos arrastrando el asa de cada fila o usando las flechas.")
                    val destinosOrdenados = seleccionEditor.mapNotNull { id ->
                        destinos.firstOrNull { it.first == id }
                    } + destinos.filter { it.first !in seleccionEditor }
                    destinosOrdenados.forEach { (id, destino) ->
                        val activo = id in seleccionEditor
                        var desplazamientoArrastre by remember(id) { mutableStateOf(0f) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = activo,
                                onCheckedChange = { marcado ->
                                    seleccionEditor = if (marcado) (seleccionEditor + id).take(7) else seleccionEditor - id
                                },
                                enabled = activo || seleccionEditor.size < 7
                            )
                            Text(destino.first, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            val posicion = seleccionEditor.indexOf(id)
                            if (posicion >= 0) {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.size(40.dp).pointerInput(id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragEnd = { desplazamientoArrastre = 0f },
                                            onDragCancel = { desplazamientoArrastre = 0f }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            desplazamientoArrastre += dragAmount.y
                                            val paso = 48.dp.toPx()
                                            if (desplazamientoArrastre >= paso) {
                                                val lista = seleccionEditorActual.toMutableList()
                                                val indice = lista.indexOf(id)
                                                if (indice >= 0 && indice < lista.lastIndex) {
                                                    val temporal = lista[indice + 1]
                                                    lista[indice + 1] = lista[indice]
                                                    lista[indice] = temporal
                                                    seleccionEditor = lista
                                                }
                                                desplazamientoArrastre -= paso
                                            } else if (desplazamientoArrastre <= -paso) {
                                                val lista = seleccionEditorActual.toMutableList()
                                                val indice = lista.indexOf(id)
                                                if (indice > 0) {
                                                    val temporal = lista[indice - 1]
                                                    lista[indice - 1] = lista[indice]
                                                    lista[indice] = temporal
                                                    seleccionEditor = lista
                                                }
                                                desplazamientoArrastre += paso
                                            }
                                        }
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    ContaMovilIcon(
                                        "grip-vertical",
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        contentDescription = "Mantener pulsado y arrastrar para ordenar"
                                    )
                                }
                                TextButton(onClick = {
                                    if (posicion > 0) {
                                        val lista = seleccionEditor.toMutableList()
                                        val anterior = lista[posicion - 1]
                                        lista[posicion - 1] = lista[posicion]
                                        lista[posicion] = anterior
                                        seleccionEditor = lista
                                    }
                                }, enabled = posicion > 0) { Text("↑") }
                                TextButton(onClick = {
                                    if (posicion < seleccionEditor.lastIndex) {
                                        val lista = seleccionEditor.toMutableList()
                                        val siguiente = lista[posicion + 1]
                                        lista[posicion + 1] = lista[posicion]
                                        lista[posicion] = siguiente
                                        seleccionEditor = lista
                                    }
                                }, enabled = posicion < seleccionEditor.lastIndex) { Text("↓") }
                            }
                        }
                    }
                    TextButton(onClick = { seleccionEditor = predeterminados }) {
                        Text("Restaurar predeterminados")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    accesos = seleccionEditor
                    preferencias.edit().putString("orden", accesos.joinToString(",")).apply()
                    editarAccesos = false
                }, enabled = seleccionEditor.isNotEmpty()) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { editarAccesos = false }) { Text("Cancelar") } }
        )
    }

}

@Composable
private fun IndicadorInicio(
    titulo: String,
    valor: String,
    detalle: String,
    icono: String,
    fondo: androidx.compose.ui.graphics.Color,
    contenido: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    ContaMovilRikkaCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ContaMovilIcon(icono, modifier = Modifier.size(20.dp), tint = contenido,
                    secondaryTint = MaterialTheme.colorScheme.secondary)
                Text(titulo, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                    color = contenido, maxLines = 1)
            }
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = contenido)
            Text(detalle, style = MaterialTheme.typography.labelSmall, color = contenido.copy(alpha = 0.82f), maxLines = 2)
        }
    }
}

@Composable
private fun AccesoInicio(titulo: String, icono: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ContaMovilActionCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(horizontal = 7.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ContaMovilIcon(icono, modifier = Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary,
                secondaryTint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(4.dp))
            Text(titulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 2, minLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}
