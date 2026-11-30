package com.contamovil.feature.contabilidad.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val REPOSITORIO_API = "https://api.github.com/repos/DenovanHS09/ContaMovil/releases?per_page=30"
private const val PREF_ACTUALIZADOR = "contamovil_actualizador"
private const val KEY_PRELIMINARES = "incluir_preliminares"

private data class PublicacionContaMovil(
    val tag: String,
    val nombre: String,
    val notas: String,
    val preliminar: Boolean,
    val apkUrl: String,
    val apkNombre: String,
    val versionCode: Long
)


@Suppress("DEPRECATION")
private fun versionCodeInstalado(context: Context): Long {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
}

private fun versionCodeDesdeTag(tag: String): Long {
    val m = Regex("v?(\\d+)\\.(\\d+)(?:\\.(\\d+))?.*").matchEntire(tag) ?: return -1L
    val major = m.groupValues[1].toLongOrNull() ?: return -1L
    val minor = m.groupValues[2].toLongOrNull() ?: return -1L
    val patch = m.groupValues[3].ifBlank { "0" }.toLongOrNull() ?: return -1L
    return major * 1_000_000L + minor * 1_000L + patch
}

private fun consultarPublicaciones(incluirPreliminares: Boolean): PublicacionContaMovil? {
    val connection = (URL(REPOSITORIO_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("User-Agent", "ContaMovil-Android")
    }
    try {
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val releases = JSONArray(response)
        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            if (release.optBoolean("draft", false)) continue
            val preliminar = release.optBoolean("prerelease", false)
            if (preliminar && !incluirPreliminares) continue
            val assets = release.optJSONArray("assets") ?: continue
            var apk: org.json.JSONObject? = null
            for (j in 0 until assets.length()) {
                val candidate = assets.getJSONObject(j)
                val name = candidate.optString("name")
                if (name.endsWith(".apk", ignoreCase = true) && candidate.optString("state") == "uploaded") {
                    apk = candidate
                    break
                }
            }
            val selected = apk ?: continue
            val tag = release.optString("tag_name")
            return PublicacionContaMovil(
                tag = tag,
                nombre = release.optString("name").ifBlank { tag },
                notas = release.optString("body").ifBlank { "Esta publicación no contiene una descripción." },
                preliminar = preliminar,
                apkUrl = selected.optString("browser_download_url"),
                apkNombre = selected.optString("name"),
                versionCode = versionCodeDesdeTag(tag)
            )
        }
        return null
    } finally {
        connection.disconnect()
    }
}

private fun descargarApk(context: Context, publicacion: PublicacionContaMovil): File {
    val folder = File(context.cacheDir, "updates").apply { mkdirs() }
    val target = File(folder, publicacion.apkNombre.replace(Regex("[^A-Za-z0-9._-]"), "_"))
    val connection = (URL(publicacion.apkUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 30000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "ContaMovil-Android")
    }
    try {
        connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
    } finally {
        connection.disconnect()
    }
    if (!target.exists() || target.length() < 100_000L) {
        target.delete()
        error("La descarga del APK está incompleta o no es válida.")
    }
    return target
}

private fun instalarApk(context: Context, archivo: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.exportaciones", archivo)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@Composable
fun ActualizadorGitHub() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences(PREF_ACTUALIZADOR, Context.MODE_PRIVATE) }
    var incluirPreliminares by remember { mutableStateOf(prefs.getBoolean(KEY_PRELIMINARES, false)) }
    var buscando by remember { mutableStateOf(false) }
    var descargando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("Comprueba si existe una versión nueva publicada en GitHub.") }
    var publicacion by remember { mutableStateOf<PublicacionContaMovil?>(null) }
    var apkDescargado by remember { mutableStateOf<File?>(null) }
    var confirmarDescarga by remember { mutableStateOf(false) }
    val versionInstalada = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida" }
        catch (_: Exception) { "desconocida" }
    }
    val codigoInstalado = remember {
        try { versionCodeInstalado(context) } catch (_: Exception) { 0L }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Actualizaciones", style = MaterialTheme.typography.titleLarge)
            Text("Versión instalada: $versionInstalada", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Incluir versiones preliminares", style = MaterialTheme.typography.titleSmall)
                    Text("Betas y versiones de prueba, además de las estables.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = incluirPreliminares, onCheckedChange = {
                    incluirPreliminares = it
                    prefs.edit().putBoolean(KEY_PRELIMINARES, it).apply()
                    publicacion = null
                    apkDescargado = null
                    mensaje = if (it) "Se buscarán versiones estables y preliminares." else "Solo se buscarán versiones estables."
                })
            }
            Button(
                onClick = {
                    buscando = true
                    publicacion = null
                    mensaje = "Consultando GitHub…"
                    scope.launch {
                        try {
                            val resultado = withContext(Dispatchers.IO) { consultarPublicaciones(incluirPreliminares) }
                            publicacion = resultado?.takeIf { it.versionCode > codigoInstalado }
                            mensaje = when {
                                resultado == null -> "No se encontró una publicación con un APK disponible."
                                publicacion == null -> "ContaMovil está actualizada según el canal seleccionado."
                                else -> "Hay una nueva versión disponible. Revisa sus novedades antes de descargarla."
                            }
                        } catch (e: Exception) {
                            mensaje = "No se pudo consultar GitHub: ${e.localizedMessage ?: "comprueba tu conexión"}"
                        } finally { buscando = false }
                    }
                }, enabled = !buscando && !descargando, modifier = Modifier.fillMaxWidth()
            ) { Text("Buscar actualizaciones") }
            if (buscando || descargando) CircularProgressIndicator()
            Text(mensaje, style = MaterialTheme.typography.bodySmall)
            publicacion?.let { release ->
                Text(release.nombre, style = MaterialTheme.typography.titleMedium)
                Text("${release.tag} · ${if (release.preliminar) "Preliminar" else "Estable"}", style = MaterialTheme.typography.labelMedium)
                Text(release.notas, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { confirmarDescarga = true }, enabled = !descargando, modifier = Modifier.fillMaxWidth()) {
                    Text("Descargar actualización")
                }
            }
            apkDescargado?.let { archivo ->
                OutlinedButton(onClick = { instalarApk(context, archivo) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Instalar APK descargado")
                }
            }
        }
    }
    if (confirmarDescarga) {
        AlertDialog(
            onDismissRequest = { confirmarDescarga = false },
            title = { Text("Descargar actualización") },
            text = { Text("Se descargará el APK de ${publicacion?.tag}. La instalación requerirá tu confirmación en Android.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDescarga = false
                    val release = publicacion ?: return@TextButton
                    descargando = true
                    scope.launch {
                        try {
                            apkDescargado = withContext(Dispatchers.IO) { descargarApk(context, release) }
                            mensaje = "Descarga completada. Pulsa Instalar APK descargado para continuar."
                        } catch (e: Exception) {
                            mensaje = "No se pudo descargar el APK: ${e.localizedMessage ?: "error de descarga"}"
                        } finally { descargando = false }
                    }
                }) { Text("Descargar") }
            },
            dismissButton = { TextButton(onClick = { confirmarDescarga = false }) { Text("Cancelar") } }
        )
    }
}
