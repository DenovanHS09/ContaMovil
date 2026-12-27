package com.contamovil.feature.contabilidad.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.contamovil.feature.contabilidad.data.nombreVisible
import com.contamovil.feature.contabilidad.data.DiagnosticoLocal
import com.contamovil.feature.contabilidad.export.PDF_CLASICA
import com.contamovil.feature.contabilidad.export.PDF_COMPACTA
import com.contamovil.feature.contabilidad.export.PDF_INSTITUCIONAL
import com.contamovil.feature.contabilidad.export.PDF_A4
import com.contamovil.feature.contabilidad.export.PDF_CARTA
import com.contamovil.feature.contabilidad.export.PDF_VERTICAL
import com.contamovil.feature.contabilidad.export.PDF_HORIZONTAL
import com.contamovil.feature.contabilidad.export.PdfPreferencias
import com.contamovil.feature.contabilidad.ui.theme.AparienciaPreferencias
import com.contamovil.feature.contabilidad.ui.theme.TEMA_SISTEMA
import com.contamovil.feature.contabilidad.ui.theme.TEMA_CLARO
import com.contamovil.feature.contabilidad.ui.theme.TEMA_OSCURO
import com.contamovil.feature.contabilidad.ui.theme.TEXTO_SISTEMA
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_ROBOTO
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_MANROPE
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_GOOGLE_SANS_FLEX
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_INTER
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_SOURCE_SANS_PRO
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_SERIF
import com.contamovil.feature.contabilidad.ui.theme.FUENTE_MONO
import com.contamovil.feature.contabilidad.ui.theme.PALETA_QUANTUM
import com.contamovil.feature.contabilidad.ui.theme.PALETA_TURQUESA
import com.contamovil.feature.contabilidad.ui.theme.PALETA_AZUL
import com.contamovil.feature.contabilidad.ui.theme.PALETA_VIOLETA
import com.contamovil.feature.contabilidad.ui.theme.PALETA_VERDE
import com.contamovil.feature.contabilidad.ui.theme.PERFIL_PROFESIONAL
import com.contamovil.feature.contabilidad.ui.theme.PERFIL_ALTO_CONTRASTE
import com.contamovil.feature.contabilidad.ui.theme.PERFIL_PERSONALIZADO
import com.contamovil.feature.contabilidad.ui.theme.DENSIDAD_COMODA
import com.contamovil.feature.contabilidad.ui.theme.DENSIDAD_COMPACTA
import com.contamovil.feature.contabilidad.ui.theme.fuentePrevisualizacion
import android.net.Uri
import android.content.Context
import android.provider.DocumentsContract
import android.widget.Toast
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter


/**
 * Elimina únicamente el documento vacío creado por ACTION_CREATE_DOCUMENT.
 * Si no se puede confirmar que está vacío, se conserva por seguridad.
 */
private fun eliminarDocumentoVacio(context: Context, uri: Uri): Boolean {
    return try {
        val longitud = context.contentResolver
            .openAssetFileDescriptor(uri, "r")
            ?.use { it.length }
            ?: return false

        if (longitud != 0L) return false

        DocumentsContract.deleteDocument(context.contentResolver, uri)
    } catch (_: Exception) {
        false
    }
}

private const val SIETE_DIAS_MS = 7L * 24 * 60 * 60 * 1000
private const val EMPRESA = "Empresa"
private const val APARIENCIA = "Apariencia"
private const val CONTABILIDAD = "Configuración contable"
private const val INFORMES = "Informes y documentos"
private const val ACTUALIZACIONES = "Actualizaciones"
private const val RESPALDOS = "Datos y respaldos"
private const val ACERCA = "Acerca de ContaMovil"

private data class CategoriaAjustes(val titulo: String, val descripcion: String, val icono: String)
private val categoriasAjustes = listOf(
    CategoriaAjustes(EMPRESA, "Perfil, identidad y clasificación empresarial", "company"),
    CategoriaAjustes(APARIENCIA, "Tema, tamaño de texto y tipografía", "palette"),
    CategoriaAjustes(ACTUALIZACIONES, "Versiones estables, preliminares y novedades", "refresh"),
    CategoriaAjustes(RESPALDOS, "Crear y restaurar copias de seguridad", "backup"),
    CategoriaAjustes(ACERCA, "Información de la aplicación y del proyecto", "info")
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun AjustesCategoriaScreen(
    categoria: String,
    onVerNormativa: () -> Unit,
    onEditarPerfil: () -> Unit,
    modifier: Modifier = Modifier,
    onVerBienvenida: () -> Unit = {},
    abrirSelectorRestauracion: Boolean = false,
    vm: AjustesViewModel = hiltViewModel()
) {
    var verLicencias by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = verLicencias) { verLicencias = false }
    val ui by vm.ui.collectAsStateWithLifecycle()
    BackHandler(enabled = ui.trabajando) { }
    val tipo by vm.tipoEntidad.collectAsStateWithLifecycle()
    val planVm: PlanCuentasViewModel = hiltViewModel()
    val tipoPlan by planVm.tipoEntidad.collectAsStateWithLifecycle()
    var mostrarSelectorNomenclador by rememberSaveable { mutableStateOf(false) }
    val perfil by vm.perfilCompleto.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resumenDiagnostico = remember(categoria) {
        if (categoria == ACERCA) DiagnosticoLocal.resumen(context) else ""
    }
    val exportarDiagnostico = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val correcto = DiagnosticoLocal.exportar(context, uri)
            Toast.makeText(
                context,
                if (correcto) "Registro técnico exportado." else "No se pudo exportar el registro técnico.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    val apariencia = AparienciaPreferencias.config
    var destinoRespaldo by remember { mutableStateOf<Uri?>(null) }
    var mostrarClaveExportacion by remember { mutableStateOf(false) }
    var claveExportacion by remember { mutableStateOf("") }
    var confirmarClaveExportacion by remember { mutableStateOf("") }
    var mostrarClaveRestauracion by remember { mutableStateOf(false) }
    var claveRestauracion by remember { mutableStateOf("") }
    var errorClave by remember { mutableStateOf<String?>(null) }

    fun cancelarExportacion() {
        val destino = destinoRespaldo
        val eliminado = destino == null || eliminarDocumentoVacio(context, destino)
        mostrarClaveExportacion = false
        destinoRespaldo = null
        claveExportacion = ""
        confirmarClaveExportacion = ""
        errorClave = null
        if (!eliminado) {
            Toast.makeText(
                context,
                "No se pudo eliminar el archivo vacío. Comprueba la ubicación y elimínalo manualmente si sigue allí.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val crearArchivo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        uri ->
        if (uri != null) {
            destinoRespaldo = uri
            claveExportacion = ""
            confirmarClaveExportacion = ""
            errorClave = null
            mostrarClaveExportacion = true
        }
    }
    val abrirArchivo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        uri -> if (uri != null) vm.pedirRestaurar(uri)
    }
    var selectorRestauracionIniciado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(abrirSelectorRestauracion, categoria) {
        if (abrirSelectorRestauracion && categoria == RESPALDOS && !selectorRestauracionIniciado) {
            selectorRestauracionIniciado = true
            abrirArchivo.launch(arrayOf("*/*"))
        }
    }
    val desactualizado = ui.ultimoRespaldo == 0L || System.currentTimeMillis() - ui.ultimoRespaldo > SIETE_DIAS_MS
    val escalaEspaciado = LocalContaMovilSpacingScale.current

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp * escalaEspaciado), verticalArrangement = Arrangement.spacedBy(8.dp * escalaEspaciado)) {
        when (categoria) {
            APARIENCIA -> {
                Text(
                    "Personaliza el aspecto de la aplicación. Los cambios se guardan automáticamente y se aplican a todos los módulos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Perfil visual", style = MaterialTheme.typography.titleMedium)
                        Text("Elige una configuración inicial o personaliza cada opción por separado.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(
                            PERFIL_PROFESIONAL to ("Profesional" to "Quantum, Manrope y densidad cómoda"),
                            PERFIL_ALTO_CONTRASTE to ("Alto contraste" to "Texto y controles con contraste reforzado"),
                            PERFIL_PERSONALIZADO to ("Personalizado" to "Conserva tus elecciones individuales")
                        ).forEach { (valor, detalle) ->
                            Row(Modifier.fillMaxWidth().clickable { AparienciaPreferencias.guardarPerfil(context, valor) }
                                .padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = apariencia.perfil == valor,
                                    onClick = { AparienciaPreferencias.guardarPerfil(context, valor) })
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(detalle.first, style = MaterialTheme.typography.bodyMedium)
                                    Text(detalle.second, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Densidad de interfaz", style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(DENSIDAD_COMODA to "Cómoda", DENSIDAD_COMPACTA to "Compacta").forEach { (valor, etiqueta) ->
                                OutlinedButton(
                                    onClick = { AparienciaPreferencias.guardarDensidad(context, valor) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (apariencia.densidad == valor) "✓ $etiqueta" else etiqueta)
                                }
                            }
                        }
                        Text("La densidad compacta reduce ligeramente los espacios de las vistas adaptadas sin reducir los objetivos táctiles ni el tamaño de letra elegido.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { AparienciaPreferencias.restaurarPredeterminados(context) },
                            modifier = Modifier.align(Alignment.End)) {
                            Text("Restaurar apariencia predeterminada")
                        }
                    }
                }
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Tema", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                TEMA_SISTEMA to "Sistema",
                                TEMA_CLARO to "Claro",
                                TEMA_OSCURO to "Oscuro"
                            ).forEach { (valor, etiqueta) ->
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { AparienciaPreferencias.guardarTema(context, valor) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (apariencia.tema == valor) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(3) { indice ->
                                                Surface(
                                                    modifier = Modifier.weight(1f).height(18.dp),
                                                    color = when (valor) {
                                                        TEMA_OSCURO -> listOf(
                                                            androidx.compose.ui.graphics.Color(0xFF111827),
                                                            androidx.compose.ui.graphics.Color(0xFF24C6D9),
                                                            androidx.compose.ui.graphics.Color(0xFF34445D)
                                                        )[indice]
                                                        TEMA_CLARO -> listOf(
                                                            androidx.compose.ui.graphics.Color(0xFFE8EEF5),
                                                            androidx.compose.ui.graphics.Color(0xFF24C6D9),
                                                            androidx.compose.ui.graphics.Color(0xFFDCE4EF)
                                                        )[indice]
                                                        else -> listOf(
                                                            MaterialTheme.colorScheme.surface,
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.colorScheme.surfaceVariant
                                                        )[indice]
                                                    },
                                                    shape = MaterialTheme.shapes.small
                                                ) {}
                                            }
                                        }
                                        Text(etiqueta, style = MaterialTheme.typography.labelLarge)
                                        RadioButton(selected = apariencia.tema == valor,
                                            onClick = { AparienciaPreferencias.guardarTema(context, valor) })
                                    }
                                }
                            }
                        }
                    }
                }
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Paleta de color", style = MaterialTheme.typography.titleMedium)
                        listOf(
                            PALETA_QUANTUM to ("Quantum" to androidx.compose.ui.graphics.Color(0xFF24C6D9)),
                            PALETA_TURQUESA to ("Turquesa" to androidx.compose.ui.graphics.Color(0xFF087F7B)),
                            PALETA_AZUL to ("Azul" to androidx.compose.ui.graphics.Color(0xFF2864B4)),
                            PALETA_VIOLETA to ("Violeta" to androidx.compose.ui.graphics.Color(0xFF7867F5)),
                            PALETA_VERDE to ("Verde" to androidx.compose.ui.graphics.Color(0xFF477A39))
                        ).chunked(3).forEach { fila ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                fila.forEach { (valor, detalle) ->
                                    Column(Modifier.weight(1f).clickable { AparienciaPreferencias.guardarPaleta(context, valor) }
                                        .padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth().height(28.dp),
                                            color = detalle.second,
                                            shape = MaterialTheme.shapes.small
                                        ) {}
                                        RadioButton(selected = apariencia.paleta == valor,
                                            onClick = { AparienciaPreferencias.guardarPaleta(context, valor) })
                                        Text(detalle.first, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tamaño del texto", style = MaterialTheme.typography.titleMedium)
                        listOf(
                            TEXTO_SISTEMA to "Sistema", "muy_pequeno" to "Muy pequeño",
                            "pequeno" to "Pequeño", "normal" to "Normal",
                            "grande" to "Grande", "muy_grande" to "Muy grande"
                        ).chunked(2).forEach { fila ->
                            Row(Modifier.fillMaxWidth()) {
                                fila.forEach { (valor, etiqueta) ->
                                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = apariencia.escalaTexto == valor,
                                            onClick = { AparienciaPreferencias.guardarTexto(context, valor) })
                                        Text(etiqueta, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (fila.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Tipografía", style = MaterialTheme.typography.titleMedium)
                        Text("Vista previa: Aa Bb Cc · 0123456789",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary)
                        listOf(
                            FUENTE_MANROPE to "Manrope",
                            FUENTE_ROBOTO to "Roboto",
                            FUENTE_GOOGLE_SANS_FLEX to "Google Sans Flex",
                            FUENTE_INTER to "Inter",
                            FUENTE_SOURCE_SANS_PRO to "Source Sans Pro",
                            FUENTE_SERIF to "Serif",
                            FUENTE_MONO to "Monoespaciada"
                        ).chunked(2).forEach { fila ->
                            Row(Modifier.fillMaxWidth()) {
                                fila.forEach { (valor, etiqueta) ->
                                    Row(Modifier.weight(1f).clickable {
                                        AparienciaPreferencias.guardarFuente(context, valor)
                                    }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = apariencia.familiaFuente == valor,
                                            onClick = { AparienciaPreferencias.guardarFuente(context, valor) })
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(etiqueta, style = MaterialTheme.typography.bodySmall)
                                            Text("Aa 123", fontFamily = fuentePrevisualizacion(valor),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                if (fila.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        Text("La muestra superior refleja la tipografía seleccionada en toda la aplicación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            EMPRESA -> {
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Perfil empresarial", style = MaterialTheme.typography.titleMedium)
                    Text(perfil?.nombreNegocio?.takeIf { it.isNotBlank() } ?: "Sin nombre configurado")
                    Text(perfil?.let { p -> listOfNotNull(p.formaJuridica, p.titularidad, p.organismo).joinToString(" · ").ifBlank { "Clasificación pendiente" } } ?: "Completa los datos de tu entidad.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onEditarPerfil, modifier = Modifier.fillMaxWidth()) { Text("Editar perfil empresarial") }
                    Text(tipo?.let { "Compatibilidad contable anterior: ${it.nombreVisible()}." }.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } }
            }
            CONTABILIDAD -> {
                ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Plan de cuentas y nomenclador", style = MaterialTheme.typography.titleMedium)
                    Text("La carga del nomenclador se administra desde aquí. La selección depende del perfil empresarial y no sustituye la verificación de las normas aplicables.")
                    OutlinedButton(onClick = { mostrarSelectorNomenclador = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Seleccionar o cargar nomenclador")
                    }
                    OutlinedButton(onClick = onVerNormativa, modifier = Modifier.fillMaxWidth()) { Text("Consultar normativa y revisiones") }
                } }
                Text("La asignación del plan contable debe respetar la clasificación del perfil empresarial y la documentación normativa verificada.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            INFORMES -> {
                val pdf = PdfPreferencias.config
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Personaliza la presentación de los informes PDF. El nombre y el logotipo se toman del perfil empresarial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tamaño de papel", style = MaterialTheme.typography.titleMedium)
                            listOf(PDF_A4 to "A4", PDF_CARTA to "Carta").forEach { (valor, etiqueta) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = pdf.tamanoPapel == valor, onClick = { PdfPreferencias.guardarTamanoPapel(context, valor) })
                                    Text(etiqueta, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Orientación", style = MaterialTheme.typography.titleMedium)
                            listOf(PDF_VERTICAL to "Vertical", PDF_HORIZONTAL to "Horizontal").forEach { (valor, etiqueta) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = pdf.orientacion == valor, onClick = { PdfPreferencias.guardarOrientacion(context, valor) })
                                    Text(etiqueta, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Plantilla PDF", style = MaterialTheme.typography.titleMedium)
                            listOf(
                                PDF_CLASICA to ("Clásica" to "Presentación sobria y tradicional."),
                                PDF_INSTITUCIONAL to ("Institucional" to "Identidad visual destacada y acento de color."),
                                PDF_COMPACTA to ("Compacta" to "Encabezados y tipografía reducidos para aprovechar el espacio.")
                            ).forEach { (valor, detalle) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = pdf.plantilla == valor,
                                        onClick = { PdfPreferencias.guardarPlantilla(context, valor) }
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(detalle.first, style = MaterialTheme.typography.bodyLarge)
                                        Text(detalle.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Elementos del encabezado", style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = pdf.mostrarLogo,
                                    onCheckedChange = { PdfPreferencias.guardarMostrarLogo(context, it) }
                                )
                                Text("Mostrar logotipo del perfil")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = pdf.mostrarDireccion,
                                    onCheckedChange = { PdfPreferencias.guardarMostrarDireccion(context, it) }
                                )
                                Text("Mostrar dirección de la empresa")
                            }
                        }
                    }
                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Identidad empresarial", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Completa el nombre, la dirección y el logotipo desde Empresa → Perfil empresarial. Los cambios se aplicarán a las próximas exportaciones PDF; Excel conserva su estructura de datos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            ACTUALIZACIONES -> ActualizadorGitHub()
            RESPALDOS -> {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Row(
                            Modifier.fillMaxWidth().padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ContaMovilIcon("backup", Modifier.size(28.dp), MaterialTheme.colorScheme.onPrimaryContainer,
                                contentDescription = "Protección de información")
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Protege tu información", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    "Guarda una copia de tus cuentas y comprobantes fuera del teléfono para poder recuperarlos si cambias de equipo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Estado de las copias", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    color = if (desactualizado) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        if (ui.ultimoRespaldo == 0L) "Sin copia" else if (desactualizado) "Recomendado actualizar" else "Al día",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (desactualizado) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text("Última copia", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (ui.ultimoRespaldo == 0L) "Todavía no has creado un respaldo" else Instant.ofEpochMilli(ui.ultimoRespaldo).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy · HH:mm")),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Se recomienda crear una copia después de registrar operaciones importantes y conservarla en otro dispositivo o almacenamiento seguro.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("Crear una copia", style = MaterialTheme.typography.titleMedium)
                            Text("Genera un archivo con la información contable actual. Podrás guardarlo en el teléfono, una memoria o una ubicación en la nube.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { crearArchivo.launch("contamovil-respaldo-${LocalDate.now()}.cmbk") },
                                enabled = !ui.trabajando,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Crear respaldo ahora") }
                        }
                    }

                    ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("Restaurar una copia", style = MaterialTheme.typography.titleMedium)
                            Text("Selecciona un respaldo válido para reemplazar los datos actuales. Antes de hacerlo, ContaMovil conserva una copia interna de seguridad.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = { abrirArchivo.launch(arrayOf("*/*")) },
                                enabled = !ui.trabajando,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Seleccionar archivo para restaurar") }
                            Text("Importante: la restauración sustituye las cuentas y los comprobantes actuales por los del archivo seleccionado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    if (ui.trabajando) {
                        ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.padding(2.dp))
                                    Text("Procesando operación…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Text("No cierres ContaMovil hasta que finalice.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                    ui.mensaje?.let { mensaje ->
                        val esError = mensaje.contains("no se pudo", ignoreCase = true) || mensaje.contains("falló", ignoreCase = true) || mensaje.contains("no se completó", ignoreCase = true)
                        ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer)) {
                            Text(
                                mensaje,
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
            ACERCA -> {
                if (verLicencias) {
                    LicenciasCodigoAbiertoScreen(onVolver = { verLicencias = false })
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContaMovilRikkaCard(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "ContaMovil",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "Gestión contable y empresarial desde Android",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f))
                                Text(
                                    "Una herramienta para organizar cuentas, registrar comprobantes, consultar diarios y balances, preparar informes y proteger la información mediante respaldos cifrados.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val version = rememberVersionApp()
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        "Versión $version",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                Modifier.fillMaxWidth().padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Un proyecto en evolución", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ContaMovil es desarrollado por Daniel Antonio García Gutiérrez. Su objetivo es ofrecer una experiencia contable móvil clara, segura y útil para el trabajo diario.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Gracias por utilizar ContaMovil y contribuir a que el proyecto siga creciendo.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        ContaMovilRikkaCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                Modifier.fillMaxWidth().padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text("Información y recursos", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(onClick = onVerBienvenida, modifier = Modifier.fillMaxWidth()) {
                                    Text("Consultar bienvenida y guía de uso")
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    Modifier.fillMaxWidth().clickable { verLicencias = true }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Licencias de Código Abierto", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Componentes, atribuciones y licencias de terceros.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ContaMovilIcon("chevron-right", Modifier.size(22.dp), MaterialTheme.colorScheme.onSurfaceVariant,
                                    contentDescription = "Abrir licencias")
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text("Diagnóstico técnico", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Registro local de eventos técnicos para ayudar a resolver problemas. No contiene datos contables ni contraseñas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(resumenDiagnostico, style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = { exportarDiagnostico.launch("contamovil-diagnostico.txt") },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Exportar registro técnico") }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    "Repositorio: github.com/DenovanHS09/ContaMovil",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (ui.trabajando) {
        ContaMovilDialog(
            onDismissRequest = { },
            title = { Text("Procesando respaldo") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("No cierres la aplicación mientras se completa la operación.")
                }
            },
            confirmButton = { }
        )
    }

    if (ui.pendiente != null && !mostrarClaveRestauracion) {
        ContaMovilDialog(onDismissRequest = { vm.cancelarRestaurar() }, title = { Text("¿Restaurar respaldo?") },
            text = { Text("Se reemplazarán TODOS los datos actuales (cuentas y comprobantes) por los del respaldo. Antes se guardará una copia interna de tus datos actuales. Necesitarás la contraseña con la que se creó el archivo.") },
            confirmButton = { TextButton(onClick = {
                claveRestauracion = ""
                errorClave = null
                mostrarClaveRestauracion = true
            }) { Text("Continuar") } },
            dismissButton = { TextButton(onClick = { vm.cancelarRestaurar() }) { Text("Cancelar") } })
    }

    if (mostrarClaveExportacion) {
        ContaMovilDialog(
            onDismissRequest = { cancelarExportacion() },
            title = { Text("Proteger respaldo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Crea una contraseña de 12 a 1024 caracteres. La necesitarás para restaurar esta copia en cualquier dispositivo.")
                    OutlinedTextField(
                        value = claveExportacion,
                        onValueChange = { claveExportacion = it; errorClave = null },
                        label = { Text("Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmarClaveExportacion,
                        onValueChange = { confirmarClaveExportacion = it; errorClave = null },
                        label = { Text("Confirmar contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorClave?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        claveExportacion.length !in 12..1024 ->
                            errorClave = "La contraseña debe tener entre 12 y 1024 caracteres."
                        claveExportacion != confirmarClaveExportacion ->
                            errorClave = "Las contraseñas no coinciden."
                        destinoRespaldo == null ->
                            errorClave = "No se encontró el destino del respaldo."
                        else -> {
                            val password = claveExportacion.toCharArray()
                            val destino = destinoRespaldo!!
                            claveExportacion = ""
                            confirmarClaveExportacion = ""
                            destinoRespaldo = null
                            mostrarClaveExportacion = false
                            errorClave = null
                            vm.exportar(destino, password)
                        }
                    }
                }) { Text("Crear respaldo cifrado") }
            },
            dismissButton = {
                TextButton(onClick = { cancelarExportacion() }) { Text("Cancelar") }
            }
        )
    }

    if (mostrarClaveRestauracion) {
        ContaMovilDialog(
            onDismissRequest = {
                mostrarClaveRestauracion = false
                claveRestauracion = ""
                errorClave = null
                vm.cancelarRestaurar()
            },
            title = { Text("Desbloquear respaldo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Introduce la contraseña utilizada al crear el archivo CMBK.")
                    OutlinedTextField(
                        value = claveRestauracion,
                        onValueChange = { claveRestauracion = it; errorClave = null },
                        label = { Text("Contraseña del respaldo") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorClave?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (claveRestauracion.length !in 12..1024) {
                        errorClave = "La contraseña debe tener entre 12 y 1024 caracteres."
                    } else {
                        val password = claveRestauracion.toCharArray()
                        claveRestauracion = ""
                        mostrarClaveRestauracion = false
                        errorClave = null
                        vm.confirmarRestaurar(password)
                    }
                }) { Text("Descifrar y restaurar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarClaveRestauracion = false
                    claveRestauracion = ""
                    errorClave = null
                    vm.cancelarRestaurar()
                }) { Text("Cancelar") }
            }
        )
    }
    ui.reinicio?.let { mensaje ->
        ContaMovilDialog(onDismissRequest = {}, title = { Text("Reinicio necesario") }, text = { Text(mensaje) },
            confirmButton = { TextButton(onClick = { vm.reiniciar() }) { Text("Reiniciar app") } })
    }

    if (mostrarSelectorNomenclador) {
        SelectorTipoEntidadDialog(
            titulo = "Nomenclador de cuentas",
            explicacion = "Selecciona la variante correspondiente a tu entidad. Si existen operaciones contables, la aplicación impedirá cambiar la variante para proteger la integridad de los registros.",
            actual = tipoPlan,
            textoConfirmar = "Cargar nomenclador",
            onElegir = {
                planVm.cargarNomenclador(it)
                mostrarSelectorNomenclador = false
            },
            onCerrar = { mostrarSelectorNomenclador = false }
        )
    }
}


@Composable
private fun LicenciasCodigoAbiertoScreen(onVolver: () -> Unit) {
    val context = LocalContext.current
    var licenciaSeleccionadaId by rememberSaveable { mutableStateOf<String?>(null) }
    data class LicenciaUi(
        val id: String,
        val nombre: String,
        val componentes: String,
        val archivo: String,
        val url: String
    )
    val uriHandler = LocalUriHandler.current
    val licencias = listOf(
        LicenciaUi(
            "MIT", "MIT License · ContaMovil", "Código fuente de ContaMovil.",
            "licenses/MIT-LICENSE.txt",
            "https://github.com/DenovanHS09/ContaMovil/blob/main/LICENSE"
        ),
        LicenciaUi(
            "Tabler", "MIT License · Tabler Icons",
            "Iconografía Tabler Outline/Filled distribuida mediante RikkaIcons.",
            "licenses/Tabler-MIT.txt",
            "https://github.com/tabler/tabler-icons/blob/main/LICENSE"
        ),
        LicenciaUi(
            "Apache", "Apache License 2.0",
            "RikkaUI Foundation/Components 0.3.0; RikkaIcons Core, Tokens Core y Pack Tabler 0.1.0; AndroidX Core KTX 1.15.0, Activity Compose 1.9.3, Lifecycle 2.8.7, Jetpack Compose UI/Animation/Material 3 (BOM 2025.12.00), Room 2.8.5, AndroidX SQLite 2.6.2, Hilt 2.58, Hilt Navigation Compose 1.2.0, Kotlin 2.3.20 y Coroutines 1.9.0.",
            "licenses/Apache-2.0.txt",
            "https://www.apache.org/licenses/LICENSE-2.0"
        ),
        LicenciaUi(
            "BSD", "BSD 3-Clause · Zetetic LLC",
            "SQLCipher for Android 4.17.0, utilizado para el cifrado de la base de datos.",
            "licenses/BSD-3-Clause-Zetetic.txt",
            "https://github.com/sqlcipher/sqlcipher-android"
        ),
        LicenciaUi(
            "GoogleSans", "SIL Open Font License 1.1 · Google Sans Flex",
            "Familia tipográfica incluida en la aplicación.",
            "licenses/Google-Sans-Flex-OFL.txt",
            "https://github.com/googlefonts/googlesans-flex"
        ),
        LicenciaUi(
            "Inter", "SIL Open Font License 1.1 · Inter",
            "Familia tipográfica incluida en la aplicación.",
            "licenses/Inter-OFL.txt",
            "https://github.com/rsms/inter"
        ),
        LicenciaUi(
            "Manrope", "SIL Open Font License 1.1 · Manrope",
            "Familia tipográfica incluida en la aplicación.",
            "licenses/Manrope-OFL.txt",
            "https://github.com/google/fonts/tree/main/ofl/manrope"
        ),
        LicenciaUi(
            "SourceSans", "SIL Open Font License 1.1 · Source Sans Pro",
            "Familia tipográfica incluida en la aplicación.",
            "licenses/Source-Sans-Pro-OFL.txt",
            "https://github.com/adobe-fonts/source-sans"
        ),
        LicenciaUi(
            "SQLite", "SQLite · Dominio público",
            "Motor SQLite integrado; no requiere una licencia de copyright. AndroidX SQLite se reconoce bajo Apache 2.0.",
            "licenses/SQLite-Public-Domain.txt",
            "https://www.sqlite.org/copyright.html"
        )
    )
    ContaMovilDialog(
        onDismissRequest = onVolver,
        title = { Text("Licencias de código abierto") },
        text = {
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "Selecciona un componente para consultar el texto íntegro de su licencia. Los avisos se incluyen con la aplicación para poder consultarlos sin conexión.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                licencias.forEachIndexed { index, licencia ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { licenciaSeleccionadaId = licencia.id }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                licencia.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                licencia.componentes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Proyecto y licencia original",
                                modifier = Modifier.clickable {
                                    runCatching { uriHandler.openUri(licencia.url) }
                                }.padding(top = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        ContaMovilIcon(
                            "chevron-right",
                            Modifier.size(20.dp),
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            contentDescription = "Leer licencia"
                        )
                    }
                    if (index < licencias.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
                Text(
                    "Se muestran las licencias del código de la aplicación, bibliotecas incorporadas, iconos y tipografías. Las dependencias usadas únicamente para pruebas o compilación no forman parte del APK distribuido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onVolver) { Text("Cerrar") }
        }
    )

    val licenciaSeleccionada = licencias.firstOrNull { it.id == licenciaSeleccionadaId }
    licenciaSeleccionada?.let { licencia ->
        val texto = remember(licencia.archivo) {
            runCatching {
                context.assets.open(licencia.archivo).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrElse {
                "No se pudo cargar el texto legal incluido: ${it.message ?: "error de lectura"}"
            }
        }
        ContaMovilDialog(
            onDismissRequest = { licenciaSeleccionadaId = null },
            title = { Text(licencia.nombre) },
            text = {
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        texto,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { licenciaSeleccionadaId = null }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
private fun rememberVersionApp(): String {
    val context = LocalContext.current
    return androidx.compose.runtime.remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida" }
        catch (_: Exception) { "desconocida" }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    onVerBienvenida: () -> Unit = {},
    abrirRespaldosInicial: Boolean = false,
    onMostrarNavegacionPrincipal: (Boolean) -> Unit = {}
) {
    var categoria by rememberSaveable { mutableStateOf<String?>(if (abrirRespaldosInicial) RESPALDOS else null) }
    var verNormativa by rememberSaveable { mutableStateOf(false) }
    var editarPerfil by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = categoria != null || verNormativa || editarPerfil) {
        when { verNormativa -> verNormativa = false; editarPerfil -> editarPerfil = false; else -> categoria = null }
    }
    LaunchedEffect(categoria, verNormativa, editarPerfil) {
        onMostrarNavegacionPrincipal(categoria == null && !verNormativa && !editarPerfil)
    }
    when {
        editarPerfil -> PerfilEmpresarialScreen(onVolver = { editarPerfil = false })
        verNormativa -> NormativaScreen(onVolver = { verNormativa = false })
        else -> Scaffold(topBar = {
            TopAppBar(title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        ContaMovilIcon(
                            when (categoria) {
                                null -> "settings"
                                EMPRESA -> "company"
                                APARIENCIA -> "palette"
                                ACTUALIZACIONES -> "refresh"
                                RESPALDOS -> "backup"
                                ACERCA -> "info"
                                else -> "settings"
                            },
                            modifier = Modifier.padding(8.dp).size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            secondaryTint = MaterialTheme.colorScheme.secondary,
                            contentDescription = null
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(categoria ?: "Configuración", fontWeight = FontWeight.Bold)
                        if (categoria == null) {
                            Text(
                                "Personaliza y administra tu aplicación",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }, navigationIcon = {
                if (categoria != null) BotonVolverCircular(onClick = { categoria = null })
            })
        }) { padding ->
            Crossfade(targetState = categoria, label = "ajustes-categoria") { categoriaActual ->
                if (categoriaActual == null) {
                Column(
                    Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Organiza y personaliza ContaMovil desde estas categorías.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val grupos = listOf(
                        "General" to categoriasAjustes.filter { it.titulo == EMPRESA || it.titulo == APARIENCIA },
                        "Datos y sistema" to categoriasAjustes.filter { it.titulo == ACTUALIZACIONES || it.titulo == RESPALDOS || it.titulo == ACERCA }
                    )
                    grupos.forEach { (tituloGrupo, elementos) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                tituloGrupo,
                                modifier = Modifier.padding(start = 8.dp),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Column {
                                    elementos.forEachIndexed { index, item ->
                                        Row(
                                            Modifier.fillMaxWidth().clickable {
                                                if (item.titulo == EMPRESA) editarPerfil = true else categoria = item.titulo
                                            }.padding(horizontal = 13.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                Modifier.size(40.dp).clip(CircleShape)
                                                    .background(
                                                        if (index % 2 == 0) MaterialTheme.colorScheme.primaryContainer
                                                        else MaterialTheme.colorScheme.secondaryContainer
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                ContaMovilIcon(
                                                    item.icono,
                                                    Modifier.size(21.dp),
                                                    if (index % 2 == 0) MaterialTheme.colorScheme.onPrimaryContainer
                                                    else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    contentDescription = item.titulo,
                                                    strokeWidth = 1.9.dp
                                                )
                                            }
                                            Column(
                                                Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(item.titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    item.descripcion,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            ContaMovilIcon(
                                                "chevron-right",
                                                Modifier.size(20.dp),
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (index < elementos.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 65.dp, end = 14.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                AjustesCategoriaScreen(categoria = categoriaActual,
                    onVerNormativa = { verNormativa = true },
                    onEditarPerfil = { editarPerfil = true },
                    onVerBienvenida = onVerBienvenida,
                    modifier = Modifier.padding(padding),
                    abrirSelectorRestauracion = abrirRespaldosInicial && categoriaActual == RESPALDOS)
                }
            }
        }
    }
}


/** Preferencias exclusivas del módulo Contabilidad. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AjustesContabilidadScreen() {
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    var verNormativa by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = categoria != null || verNormativa) {
        if (verNormativa) verNormativa = false else categoria = null
    }
    Scaffold(topBar = {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        ContaMovilIcon(
                            if (categoria == INFORMES) "document" else "accounting",
                            modifier = Modifier.padding(8.dp).size(22.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            secondaryTint = MaterialTheme.colorScheme.secondary,
                            contentDescription = null
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(categoria ?: "Ajustes de Contabilidad", fontWeight = FontWeight.Bold)
                        if (categoria == null) {
                            Text(
                                "Preferencias del módulo contable",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            navigationIcon = {
                if (categoria != null) BotonVolverCircular(onClick = { categoria = null })
            }
        )
    }) { padding ->
        if (categoria == null) {
            Column(
                Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Configura únicamente las opciones propias del módulo Contabilidad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Contabilidad y documentos",
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column {
                        listOf(
                            Triple(CONTABILIDAD, "Plan de cuentas, nomencladores y normativa", "accounting"),
                            Triple(INFORMES, "Formato, orientación y presentación de informes PDF", "document")
                        ).forEachIndexed { index, (titulo, descripcion, icono) ->
                            Row(
                                Modifier.fillMaxWidth().clickable { categoria = titulo }
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .background(
                                            if (index == 0) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ContaMovilIcon(
                                        icono, Modifier.size(21.dp),
                                        if (index == 0) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                        secondaryTint = MaterialTheme.colorScheme.secondary,
                                        contentDescription = titulo
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                ContaMovilIcon("chevron-right", Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (index == 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 65.dp, end = 14.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        } else if (verNormativa) {
            NormativaScreen(onVolver = { verNormativa = false })
        } else {
            AjustesCategoriaScreen(
                categoria = categoria!!,
                onVerNormativa = { verNormativa = true },
                onEditarPerfil = { },
                modifier = Modifier.padding(padding)
            )
        }
    }
}
