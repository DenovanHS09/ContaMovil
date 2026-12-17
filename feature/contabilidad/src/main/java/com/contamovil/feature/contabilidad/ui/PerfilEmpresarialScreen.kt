package com.contamovil.feature.contabilidad.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.core.database.entity.TitularidadEntidad
import java.io.ByteArrayOutputStream

@Composable
fun PerfilEmpresarialScreen(
    onVolver: () -> Unit,
    vm: PerfilEmpresarialViewModel = hiltViewModel()
) {
    val s by vm.ui.collectAsState()
    val context = LocalContext.current
    val elegirLogo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bitmap != null) {
                    val max = 640
                    val factor = minOf(1f, max.toFloat() / maxOf(bitmap.width, bitmap.height))
                    val ancho = (bitmap.width * factor).toInt().coerceAtLeast(1)
                    val alto = (bitmap.height * factor).toInt().coerceAtLeast(1)
                    val reducido = if (ancho != bitmap.width || alto != bitmap.height)
                        Bitmap.createScaledBitmap(bitmap, ancho, alto, true) else bitmap
                    val salida = ByteArrayOutputStream()
                    reducido.compress(Bitmap.CompressFormat.JPEG, 82, salida)
                    vm.logo(salida.toByteArray())
                    if (reducido !== bitmap) reducido.recycle()
                    bitmap.recycle()
                }
            } catch (_: Exception) {
                // La pantalla conserva el logo anterior si el archivo no puede leerse.
            }
        }
    }

    if (s.cargando) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
        }
        return
    }

    val opciones = when (s.titularidad) {
        TitularidadEntidad.ESTATAL -> listOf("EMPRESA_ESTATAL" to "Empresa estatal", "MIPYME_ESTATAL" to "MIPYME estatal", "OTRA_ESTATAL" to "Otra entidad estatal")
        TitularidadEntidad.PRIVADA -> listOf("MIPYME_PRIVADA" to "MIPYME privada", "EMPRESA_PRIVADA_MAS_100" to "Empresa privada con más de 100 trabajadores", "OTRA_PRIVADA" to "Otra entidad privada")
        TitularidadEntidad.MIXTA -> listOf("MIPYME_MIXTA" to "MIPYME mixta", "EMPRESA_MIXTA" to "Otra empresa mixta")
        TitularidadEntidad.ORGANIZACIONES -> listOf("ENTIDAD_ORGANIZACION" to "Entidad de organización política, de masas o social")
        else -> listOf("TCP" to "Trabajador por cuenta propia")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ContaMovilRikkaCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ContaMovilIcon("company", modifier = Modifier.size(26.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer, secondaryTint = MaterialTheme.colorScheme.secondary)
                    Text("PERFIL DE EMPRESA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
                Text("Perfil empresarial", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    "Configura la identidad de tu entidad. Estos datos podrán utilizarse en documentos, informes y funciones comerciales de ContaMovil.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        ContaMovilSectionHeader("Identidad de la empresa", "Datos generales y actividad económica")
        OutlinedTextField(s.nombre, vm::nombre, label = { Text("Nombre o razón social *") }, modifier = Modifier.fillMaxWidth(), isError = s.nombre.isBlank() && s.error != null, supportingText = if (s.nombre.isBlank() && s.error != null) {{ Text("El nombre o razón social es obligatorio.") }} else null, singleLine = true)
        OutlinedTextField(s.direccion, vm::direccion, label = { Text("Dirección") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(s.actividad, vm::actividad, label = { Text("Actividad económica principal") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(s.tamano, vm::tamano, label = { Text("Tamaño o escala (si aplica)") }, modifier = Modifier.fillMaxWidth())
        if (s.titularidad == TitularidadEntidad.ESTATAL) {
            OutlinedTextField(s.organismo, vm::organismo, label = { Text("Ministerio u organismo") }, modifier = Modifier.fillMaxWidth())
        }

        ContaMovilRikkaCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ContaMovilSectionHeader("Identidad visual", "Logotipo utilizado en el perfil empresarial")
                Text("Logotipo de la empresa", style = MaterialTheme.typography.labelLarge)
                val logoBitmap = s.logo?.let { bytes ->
                    remember(bytes) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }
                }
                if (logoBitmap != null) {
                    Image(
                        logoBitmap.asImageBitmap(),
                        contentDescription = "Logotipo del negocio",
                        modifier = Modifier.size(112.dp)
                    )
                } else {
                    androidx.compose.material3.Surface(
                        modifier = Modifier.size(112.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text("Sin logotipo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedButton(onClick = { elegirLogo.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (s.logo == null) "Seleccionar logotipo" else "Cambiar logotipo")
                }
                if (s.logo != null) {
                    OutlinedButton(
                        onClick = vm::quitarLogo,
                        enabled = !s.guardando,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Quitar logotipo") }
                }
                Text(
                    "El logotipo se almacena en la base de datos local y se incluye en los respaldos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ContaMovilRikkaCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Clasificación de la entidad", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                if (s.clasificacionBloqueada) {
                    Text("Bloqueada porque ya existen operaciones contables. Puedes modificar el nombre, dirección, actividad, organismo y logotipo, pero no la clasificación ni el nomenclador.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Todavía no existen operaciones. Si cambias la clasificación, la asignación normativa volverá a quedar pendiente de validación.", style = MaterialTheme.typography.bodySmall)
                }
                val titulares = listOf(
                    TitularidadEntidad.ESTATAL to "Estatal",
                    TitularidadEntidad.PRIVADA to "Privada",
                    TitularidadEntidad.MIXTA to "Mixta",
                    TitularidadEntidad.ORGANIZACIONES to "Organizaciones políticas, de masas y sociales",
                    TitularidadEntidad.PERSONA_NATURAL to "Persona natural"
                )
                titulares.forEach { (valor, etiqueta) ->
                    Row(Modifier.fillMaxWidth().clickable(enabled = !s.clasificacionBloqueada) { vm.titularidad(valor) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = s.titularidad == valor, onClick = { vm.titularidad(valor) }, enabled = !s.clasificacionBloqueada)
                        Text(etiqueta)
                    }
                }
                Text("Forma jurídica o categoría", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                opciones.forEach { (valor, etiqueta) ->
                    Row(Modifier.fillMaxWidth().clickable(enabled = !s.clasificacionBloqueada) { vm.forma(valor) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = s.forma == valor, onClick = { vm.forma(valor) }, enabled = !s.clasificacionBloqueada)
                        Text(etiqueta)
                    }
                }
            }
        }

        s.error?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error) }
        s.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Button(onClick = { vm.guardar(onVolver) }, enabled = !s.guardando && s.nombre.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (s.guardando) "Guardando…" else "Guardar cambios")
        }
        OutlinedButton(onClick = onVolver, enabled = !s.guardando, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
    }
}
