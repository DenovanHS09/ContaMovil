package com.contamovil.feature.contabilidad.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.content.pm.PackageManager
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.roundToInt

private const val REPOSITORIO_API =
    "https://api.github.com/repos/DenovanHS09/ContaMovil/releases?per_page=30"
private const val PREF_ACTUALIZADOR = "contamovil_actualizador"
private const val KEY_PRELIMINARES = "incluir_preliminares"

/*
 * GitHub entrega los activos de Releases desde github.com y puede redirigir
 * las descargas a sus dominios CDN oficiales. Se permiten únicamente hosts
 * exactos; no se aceptan subdominios arbitrarios ni servidores externos.
 */
private val HOSTS_GITHUB_DESCARGAS = setOf(
    "github.com",
    "release-assets.githubusercontent.com",
    "objects.githubusercontent.com"
)

private data class PublicacionContaMovil(
    val tag: String,
    val nombre: String,
    val notas: String,
    val preliminar: Boolean,
    val apkUrl: String,
    val apkNombre: String,
    val apkBytes: Long,
    val checksumUrl: String
)

private fun formatoMb(bytes: Long): String =
    if (bytes < 0L) "Tamaño no disponible" else "%.1f MB".format(bytes / 1_048_576.0)

@Suppress("DEPRECATION")
private fun versionCodeInstalado(context: Context): Long {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
}


@Suppress("DEPRECATION")
private fun obtenerHuellasCertificado(
    packageInfo: android.content.pm.PackageInfo
): Set<String> {
    val firmas = if (Build.VERSION.SDK_INT >= 28) {
        packageInfo.signingInfo?.apkContentsSigners
    } else {
        packageInfo.signatures
    } ?: error("No se pudo obtener el certificado de firma.")

    if (firmas.isEmpty()) {
        error("El APK no contiene un certificado de firma válido.")
    }

    return firmas.map { firma ->
        MessageDigest.getInstance("SHA-256")
            .digest(firma.toByteArray())
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }.toSet()
}

@Suppress("DEPRECATION")
private fun validarApkDescargado(context: Context, archivo: File) {
    require(archivo.isFile && archivo.length() >= 100_000L) {
        "El archivo APK no existe o está incompleto."
    }

    val packageManager = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        PackageManager.GET_SIGNATURES
    }

    val infoApk = packageManager.getPackageArchiveInfo(archivo.absolutePath, flags)
        ?: error("El archivo descargado no es un APK válido.")

    if (infoApk.packageName != context.packageName) {
        error("El APK pertenece a otra aplicación. Instalación rechazada.")
    }

    val versionCodeNuevo = if (Build.VERSION.SDK_INT >= 28) {
        infoApk.longVersionCode
    } else {
        infoApk.versionCode.toLong()
    }
    val versionCodeActual = versionCodeInstalado(context)

    if (versionCodeNuevo <= versionCodeActual) {
        error("La versión descargada no es superior a la instalada. No se realizará la instalación.")
    }

    val infoInstalada = packageManager.getPackageInfo(context.packageName, flags)
    val huellasNuevas = obtenerHuellasCertificado(infoApk)
    val huellasInstaladas = obtenerHuellasCertificado(infoInstalada)

    if (huellasNuevas != huellasInstaladas) {
        error("El certificado del APK no coincide con el de ContaMovil. Instalación rechazada.")
    }
}


/**
 * Comprueba el protocolo, el puerto y el host de cada URL, incluida cada
 * ubicación de redirección recibida desde el servidor.
 */
private fun validarUrlGitHub(url: URL) {
    require(
        url.protocol.equals("https", ignoreCase = true) &&
            url.host.lowercase() in HOSTS_GITHUB_DESCARGAS &&
            (url.port == -1 || url.port == 443) &&
            url.userInfo == null
    ) {
        "La dirección de descarga no pertenece a un servidor HTTPS autorizado de GitHub."
    }
}

/**
 * Abre una conexión GET siguiendo manualmente un número limitado de
 * redirecciones. Cada destino se valida antes de realizar otra petición.
 * Devuelve la conexión únicamente cuando la respuesta final es HTTP 200.
 */
private fun abrirConexionGitHub(urlInicial: String): HttpURLConnection {
    var url = URL(urlInicial)

    repeat(6) { intento ->
        validarUrlGitHub(url)

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "ContaMovil-Android")
        }

        val code = try {
            connection.responseCode
        } catch (e: Exception) {
            connection.disconnect()
            throw e
        }

        if (code == HttpURLConnection.HTTP_OK) {
            return connection
        }

        if (code == HttpURLConnection.HTTP_MOVED_PERM ||
            code == HttpURLConnection.HTTP_MOVED_TEMP ||
            code == HttpURLConnection.HTTP_SEE_OTHER ||
            code == 307 || code == 308
        ) {
            val location = connection.getHeaderField("Location")
            connection.disconnect()

            if (location.isNullOrBlank() || intento == 5) {
                error("GitHub devolvió una redirección no válida o excedió el límite permitido.")
            }

            val siguienteUrl = URL(url, location)
            validarUrlGitHub(siguienteUrl)
            url = siguienteUrl
        } else {
            connection.disconnect()
            error("GitHub no pudo entregar el archivo (HTTP $code).")
        }
    }

    error("Se excedió el límite de redirecciones de GitHub.")
}

private fun consultarPublicaciones(incluirPreliminares: Boolean): PublicacionContaMovil? {
    val connection = (URL(REPOSITORIO_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("User-Agent", "ContaMovil-Android")
    }

    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            error("GitHub no pudo consultar las publicaciones (HTTP ${connection.responseCode}).")
        }

        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val releases = JSONArray(response)

        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            if (release.optBoolean("draft", false)) continue

            val preliminar = release.optBoolean("prerelease", false)
            if (preliminar && !incluirPreliminares) continue

            val assets = release.optJSONArray("assets") ?: continue
            var apk: org.json.JSONObject? = null
            val checksums = mutableMapOf<String, String>()

            for (j in 0 until assets.length()) {
                val candidate = assets.getJSONObject(j)
                val name = candidate.optString("name")
                if (candidate.optString("state") != "uploaded") continue

                if (name.endsWith(".apk", ignoreCase = true) && apk == null) {
                    apk = candidate
                } else if (name.endsWith(".apk.sha256", ignoreCase = true)) {
                    val nombreApk = name.substring(0, name.length - ".sha256".length)
                    checksums[nombreApk] =
                        candidate.optString("browser_download_url")
                }
            }

            val selected = apk ?: continue
            val checksumUrl = checksums[selected.optString("name")]
                ?.takeIf { it.isNotBlank() } ?: continue

            val tag = release.optString("tag_name")
            return PublicacionContaMovil(
                tag = tag,
                nombre = release.optString("name").ifBlank { tag },
                notas = release.optString("body")
                    .ifBlank { "Esta publicación no contiene una descripción." },
                preliminar = preliminar,
                apkUrl = selected.optString("browser_download_url"),
                apkNombre = selected.optString("name"),
                apkBytes = selected.optLong("size", -1L),
                checksumUrl = checksumUrl
            )
        }

        return null
    } finally {
        connection.disconnect()
    }
}

private fun descargarTextoVerificacion(urlTexto: String): String {
    val connection = abrirConexionGitHub(urlTexto)

    try {
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

private fun extraerSha256(texto: String, nombreEsperado: String): String {
    val coincidencia = Regex("(?m)^([a-fA-F0-9]{64})\\s+\\*?(.+?)\\s*$")
        .findAll(texto)
        .firstOrNull { it.groupValues[2].trim() == nombreEsperado }
        ?: error("El archivo SHA-256 no contiene una suma válida para $nombreEsperado.")

    return coincidencia.groupValues[1].lowercase()
}

private fun calcularSha256(archivo: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    archivo.inputStream().buffered().use { input ->
        val buffer = ByteArray(32 * 1024)
        while (true) {
            val leidos = input.read(buffer)
            if (leidos < 0) break
            digest.update(buffer, 0, leidos)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

private suspend fun descargarApk(
    context: Context,
    publicacion: PublicacionContaMovil,
    onProgress: (descargados: Long, total: Long) -> Unit
): File = withContext(Dispatchers.IO) {
    val coroutineContext = currentCoroutineContext()
    val folder = File(context.cacheDir, "updates").apply { mkdirs() }
    val safeName = publicacion.apkNombre.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val target = File(folder, safeName)
    val partial = File(folder, "$safeName.part")

    partial.delete()
    target.delete()

    val connection = abrirConexionGitHub(publicacion.apkUrl)

    try {
        val total = connection.contentLengthLong.takeIf { it > 0L } ?: publicacion.apkBytes
        var descargados = 0L

        connection.inputStream.use { input ->
            partial.outputStream().buffered().use { output ->
                val buffer = ByteArray(32 * 1024)

                while (true) {
                    coroutineContext.ensureActive()
                    val leidos = input.read(buffer)
                    if (leidos < 0) break

                    output.write(buffer, 0, leidos)
                    descargados += leidos
                    if (descargados % (256L * 1024L) < leidos || leidos < buffer.size) {
                        withContext(Dispatchers.Main) {
                            onProgress(descargados, total)
                        }
                    }
                }
            }
        }

        coroutineContext.ensureActive()
        withContext(Dispatchers.Main) {
            onProgress(descargados, total)
        }

        if (!partial.exists() || partial.length() < 100_000L) {
            error("La descarga del APK está incompleta o no es válida.")
        }

        if (publicacion.apkBytes > 0L && partial.length() != publicacion.apkBytes) {
            error("El tamaño descargado no coincide con el publicado por GitHub.")
        }

        val checksumPublicado = extraerSha256(
            descargarTextoVerificacion(publicacion.checksumUrl),
            publicacion.apkNombre
        )
        val checksumCalculado = calcularSha256(partial)

        if (!MessageDigest.isEqual(
                checksumPublicado.toByteArray(Charsets.US_ASCII),
                checksumCalculado.toByteArray(Charsets.US_ASCII)
            )
        ) {
            error("La verificación SHA-256 ha fallado. El APK no se instalará.")
        }

        coroutineContext.ensureActive()
        validarApkDescargado(context, partial)
        coroutineContext.ensureActive()

        if (!partial.renameTo(target)) {
            error("No se pudo preparar el archivo descargado.")
        }

        target
    } catch (cancelada: CancellationException) {
        partial.delete()
        target.delete()
        throw cancelada
    } catch (e: Exception) {
        partial.delete()
        target.delete()
        throw e
    } finally {
        connection.disconnect()
    }
}

private fun instalarApk(context: Context, archivo: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return
    }

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.exportaciones",
        archivo
    )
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
    val prefs = remember {
        context.getSharedPreferences(PREF_ACTUALIZADOR, Context.MODE_PRIVATE)
    }

    var incluirPreliminares by remember {
        mutableStateOf(prefs.getBoolean(KEY_PRELIMINARES, false))
    }
    var buscando by remember { mutableStateOf(false) }
    var descargando by remember { mutableStateOf(false) }
    var progreso by remember { mutableFloatStateOf(0f) }
    var bytesDescargados by remember { mutableLongStateOf(0L) }
    var bytesTotales by remember { mutableLongStateOf(-1L) }
    var mensaje by remember {
        mutableStateOf("Comprueba si existe una versión nueva publicada en GitHub.")
    }
    var publicacion by remember { mutableStateOf<PublicacionContaMovil?>(null) }
    var apkDescargado by remember { mutableStateOf<File?>(null) }
    var confirmarDescarga by remember { mutableStateOf(false) }
    var descargaJob by remember { mutableStateOf<Job?>(null) }

    val versionInstalada = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?: "desconocida"
        } catch (_: Exception) {
            "desconocida"
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Actualizaciones", style = MaterialTheme.typography.titleLarge)
            Text("Versión instalada: $versionInstalada", style = MaterialTheme.typography.bodyMedium)

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Incluir versiones preliminares", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Betas y versiones de prueba, además de las estables.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = incluirPreliminares,
                    onCheckedChange = {
                        incluirPreliminares = it
                        prefs.edit().putBoolean(KEY_PRELIMINARES, it).apply()
                        publicacion = null
                        apkDescargado = null
                        mensaje = if (it) {
                            "Se buscarán versiones estables y preliminares."
                        } else {
                            "Solo se buscarán versiones estables."
                        }
                    },
                    enabled = !descargando
                )
            }

            Button(
                onClick = {
                    buscando = true
                    publicacion = null
                    apkDescargado = null
                    mensaje = "Consultando GitHub…"

                    scope.launch {
                        try {
                            val resultado = withContext(Dispatchers.IO) {
                                consultarPublicaciones(incluirPreliminares)
                            }

                            publicacion = resultado
                            mensaje = when {
                                resultado == null ->
                                    "No se encontró una publicación con un APK y su archivo SHA-256."
                                else ->
                                    "Se encontró una publicación. La versión y el certificado se comprobarán al descargar el APK."
                            }
                        } catch (e: Exception) {
                            mensaje = "No se pudo consultar GitHub: ${
                                e.localizedMessage ?: "comprueba tu conexión"
                            }"
                        } finally {
                            buscando = false
                        }
                    }
                },
                enabled = !buscando && !descargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buscar actualizaciones")
            }

            if (buscando) {
                Text(
                    "Consultando publicaciones…",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(mensaje, style = MaterialTheme.typography.bodySmall)

            publicacion?.let { release ->
                Text(release.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${release.tag} · ${if (release.preliminar) "Preliminar" else "Estable"}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    "Tamaño del APK: ${formatoMb(release.apkBytes)}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(release.notas, style = MaterialTheme.typography.bodySmall)

                Button(
                    onClick = { confirmarDescarga = true },
                    enabled = !descargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Descargar actualización")
                }
            }

            if (descargando) {
                val porcentaje = if (bytesTotales > 0L) {
                    ((bytesDescargados * 100f) / bytesTotales).roundToInt().coerceIn(0, 100)
                } else {
                    null
                }

                if (porcentaje != null) {
                    Text(
                        "Descargando: $porcentaje% · ${formatoMb(bytesDescargados)} / ${formatoMb(bytesTotales)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(progreso, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        "Descargando: ${formatoMb(bytesDescargados)} · tamaño total desconocido",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                OutlinedButton(
                    onClick = {
                        mensaje = "Cancelando descarga y eliminando el archivo parcial…"
                        descargaJob?.cancel()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancelar descarga")
                }
            }

            apkDescargado?.let { archivo ->
                OutlinedButton(
                    onClick = { instalarApk(context, archivo) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Instalar APK descargado")
                }
            }
        }
    }

    if (confirmarDescarga) {
        val release = publicacion

        AlertDialog(
            onDismissRequest = { confirmarDescarga = false },
            title = { Text("Descargar actualización") },
            text = {
                Text(
                    "Se descargará ${release?.apkNombre ?: "el APK"} " +
                        "(${release?.let { formatoMb(it.apkBytes) } ?: "tamaño desconocido"}). " +
                        "La instalación requerirá tu confirmación en Android."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarDescarga = false
                        val seleccion = publicacion ?: return@TextButton

                        apkDescargado = null
                        progreso = 0f
                        bytesDescargados = 0L
                        bytesTotales = seleccion.apkBytes
                        descargando = true

                        descargaJob = scope.launch {
                            try {
                                apkDescargado = descargarApk(context, seleccion) { actual, total ->
                                    bytesDescargados = actual
                                    bytesTotales = total
                                    if (total > 0L) {
                                        progreso = (actual.toFloat() / total.toFloat())
                                            .coerceIn(0f, 1f)
                                    }
                                }

                                mensaje =
                                    "APK descargado y validado correctamente: SHA-256, paquete, " +
                                    "versión y certificado. Ya puedes instalarlo."
                            } catch (_: CancellationException) {
                                mensaje = "Descarga cancelada."
                            } catch (e: Exception) {
                                apkDescargado = null
                                mensaje = "No se pudo verificar o descargar el APK: ${
                                    e.localizedMessage ?: "error de descarga"
                                }"
                            } finally {
                                descargando = false
                                descargaJob = null
                            }
                        }
                    }
                ) {
                    Text("Descargar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescarga = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
