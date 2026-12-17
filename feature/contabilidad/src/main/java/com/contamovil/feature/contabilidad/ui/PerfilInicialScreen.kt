package com.contamovil.feature.contabilidad.ui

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.contamovil.core.database.entity.TitularidadEntidad

@Composable
fun PerfilInicialScreen(vm: PerfilInicialViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsState()
    val opciones = when (s.titularidad) {
        TitularidadEntidad.ESTATAL -> listOf("EMPRESA_ESTATAL" to "Empresa estatal", "MIPYME_ESTATAL" to "MIPYME estatal", "OTRA_ESTATAL" to "Otra entidad estatal")
        TitularidadEntidad.PRIVADA -> listOf("MIPYME_PRIVADA" to "MIPYME privada", "EMPRESA_PRIVADA_MAS_100" to "Empresa privada con más de 100 trabajadores", "OTRA_PRIVADA" to "Otra entidad privada")
        TitularidadEntidad.MIXTA -> listOf("MIPYME_MIXTA" to "MIPYME mixta", "EMPRESA_MIXTA" to "Otra empresa mixta")
        TitularidadEntidad.ORGANIZACIONES -> listOf("ENTIDAD_ORGANIZACION" to "Entidad de organización política, de masas o social")
        else -> listOf("TCP" to "Trabajador por cuenta propia")
    }
    val titulares = listOf(
        TitularidadEntidad.ESTATAL to "Estatal",
        TitularidadEntidad.PRIVADA to "Privada",
        TitularidadEntidad.MIXTA to "Mixta",
        TitularidadEntidad.ORGANIZACIONES to "Organizaciones políticas, de masas y sociales",
        TitularidadEntidad.PERSONA_NATURAL to "Persona natural"
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ContaMovilIcon("company", modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary, secondaryTint = MaterialTheme.colorScheme.secondary)
                    Text("CONFIGURACIÓN INICIAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
                Text("Configuremos tu negocio", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "Estos datos identifican la entidad y permiten preparar la configuración contable. Las asignaciones normativas que aún requieren comprobación quedarán pendientes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ContaMovilRikkaCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Identidad", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    OutlinedTextField(
                        value = s.nombre, onValueChange = vm::nombre,
                        label = { Text("Nombre o razón social *") }, modifier = Modifier.fillMaxWidth(),
                        isError = s.nombre.isBlank() && s.error != null,
                        supportingText = if (s.nombre.isBlank() && s.error != null) {{ Text("Escribe el nombre del negocio.") }} else null,
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = s.direccion, onValueChange = vm::direccion,
                        label = { Text("Dirección del negocio") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            ContaMovilRikkaCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Titularidad", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    titulares.forEach { (valor, etiqueta) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.titularidad(valor) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = s.titularidad == valor, onClick = { vm.titularidad(valor) })
                            Text(etiqueta, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            ContaMovilRikkaCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Forma jurídica o categoría", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    opciones.forEach { (valor, etiqueta) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.forma(valor) }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = s.forma == valor, onClick = { vm.forma(valor) })
                            Text(etiqueta, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (s.titularidad == TitularidadEntidad.ESTATAL) {
                        OutlinedTextField(
                            value = s.organismo, onValueChange = vm::organismo,
                            label = { Text("Ministerio u organismo") }, modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = s.actividad, onValueChange = vm::actividad,
                        label = { Text("Actividad económica principal") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            ContaMovilRikkaCard(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Asignación contable inicial", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        when (s.forma) {
                            "EMPRESA_ESTATAL" -> "Se identifica el nomenclador empresarial (Res. 494/2016 y 407/2019). La asignación queda provisional hasta validar las adecuaciones de la entidad."
                            "MIPYME_PRIVADA" -> "Se identifica como referencia el nomenclador empresarial. La variante patrimonial queda pendiente de validación."
                            "TCP" -> "No se asigna automáticamente un nomenclador empresarial. El régimen específico debe determinarse según la normativa aplicable."
                            else -> "La asignación del nomenclador queda pendiente de documentación normativa específica."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            s.error?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { vm.guardar { } },
                enabled = !s.guardando && s.nombre.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (s.guardando) "Guardando…" else "Guardar perfil y continuar") }
            Text(
                "El logotipo, los datos adicionales y la configuración detallada podrán completarse posteriormente desde Ajustes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
