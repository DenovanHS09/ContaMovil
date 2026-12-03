package com.contamovil.feature.contabilidad.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import kotlin.math.roundToInt

private const val REPOSITORIO_API =
    "https://api.github.com/repos/DenovanHS09/ContaMovil/releases?per_page=30"
private const val PREF_ACTUALIZADOR = "contamovil_actualizador"
private const val KEY_PRELIMINARES = "incluir_preliminares"

/** Tamaño mínimo para considerar que un archivo puede ser un APK completo. */
private const val BYTES_MINIMOS_APK = 100_000L

/** Margen de espacio libre exigido además de los bytes que faltan por descargar. */
private const val MARGEN_ESPACIO_BYTES = 8L * 1024L * 1024L

/** Reintentos automáticos consecutivos sin progreso antes de dejar la descarga interrumpida. */
private const val MAX_REINTENTOS_RED = 3

/** Tiempo durante el que se reutiliza la respuesta de la API de GitHub. */
private const val VIGENCIA_CACHE_MS = 60_000L

/** Límite de lectura del archivo .sha256 (debe contener una sola línea). */
private const val MAX_CHARS_CHECKSUM = 16 * 1024

/**
 * Huella SHA-256 del certificado de firma oficial de ContaMovil. Se conserva
 * como referencia fija: además de coincidir con la app instalada, el APK
 * descargado debe estar firmado con este certificado.
 */
private const val CERTIFICADO_OFICIAL_SHA256 =
    "d6e4482e0b926a9850c0480fd549c92cfb44764e7aebb2e0906024e115b5de34"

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

/* ------------------------------------------------------------------------- */
/* Modelos                                                                   */
/* ------------------------------------------------------------------------- */

/**
 * Una publicación de GitHub Releases. Si no tiene APK y checksum utilizables,
 * los campos del archivo quedan vacíos y [verificable] es falso: se muestra en
 * el historial pero nunca se ofrece como actualización instalable.
 */
internal data class PublicacionContaMovil(
    val tag: String,
    val nombre: String,
    val fecha: String,
    val notas: String,
    val preliminar: Boolean,
    val apkUrl: String,
    val apkNombre: String,
    val apkBytes: Long,
    val checksumUrl: String
) {
    val verificable: Boolean
        get() = apkUrl.isNotBlank() &&
            apkNombre.isNotBlank() &&
            checksumUrl.isNotBlank() &&
            apkBytes >= BYTES_MINIMOS_APK
}

/**
 * Versión interpretada numéricamente. Admite "v0.8", "0.8.0", "v0.8.0" y
 * sufijos preliminares como "-beta.2" o "-rc1". Una versión sin sufijo es
 * superior a la misma versión con sufijo preliminar.
 */
internal class VersionNumerica private constructor(
    private val numeros: List<Int>,
    private val sufijo: List<String>?
) : Comparable<VersionNumerica> {

    override fun compareTo(other: VersionNumerica): Int {
        val largo = maxOf(numeros.size, other.numeros.size)
        for (i in 0 until largo) {
            val a = numeros.getOrElse(i) { 0 }
            val b = other.numeros.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }

        val propio = sufijo
        val ajeno = other.sufijo
        if (propio == null && ajeno == null) return 0
        if (propio == null) return 1
        if (ajeno == null) return -1

        val comunes = minOf(propio.size, ajeno.size)
        for (i in 0 until comunes) {
            val resultado = compararToken(propio[i], ajeno[i])
            if (resultado != 0) return resultado
        }
        return propio.size.compareTo(ajeno.size)
    }

    private fun compararToken(a: String, b: String): Int {
        val aNumerico = a[0].isDigit()
        val bNumerico = b[0].isDigit()
        return when {
            aNumerico && bNumerico -> {
                val x = a.trimStart('0')
                val y = b.trimStart('0')
                if (x.length != y.length) x.length.compareTo(y.length) else x.compareTo(y)
            }
            aNumerico -> -1
            bNumerico -> 1
            else -> a.lowercase().compareTo(b.lowercase())
        }
    }

    companion object {
        private val PATRON =
            Regex("^[vV]?(\\d+(?:\\.\\d+){0,3})(?:[-_]?([A-Za-z0-9][A-Za-z0-9._-]*))?$")
        private val TOKENS = Regex("\\d+|[A-Za-z]+")

        /** Devuelve null cuando el texto no puede interpretarse con seguridad. */
        fun interpretar(texto: String?): VersionNumerica? {
            val limpio = texto?.trim() ?: return null
            val coincidencia = PATRON.matchEntire(limpio) ?: return null
            val numeros = coincidencia.groupValues[1].split('.').map {
                it.toIntOrNull() ?: return null
            }
            val sufijo = coincidencia.groups[2]?.value?.let { bruto ->
                TOKENS.findAll(bruto).map { it.value }.toList()
            }
            if (sufijo != null && sufijo.isEmpty()) return null
            return VersionNumerica(numeros, sufijo)
        }
    }
}

/**
 * Filtra candidatos por etiqueta: solo publicaciones verificables, del canal
 * elegido y con versión numérica estrictamente superior a la instalada. Si la
 * versión instalada o la etiqueta no se pueden interpretar, no se ofrece nada.
 * La validación definitiva (versionCode real) se hace con el APK descargado.
 */
internal fun elegirActualizacion(
    publicaciones: List<PublicacionContaMovil>,
    incluirPreliminares: Boolean,
    instalada: VersionNumerica?
): PublicacionContaMovil? {
    if (instalada == null) return null

    return publicaciones
        .filter { it.verificable && (incluirPreliminares || !it.preliminar) }
        .mapNotNull { publicacion ->
            VersionNumerica.interpretar(publicacion.tag)?.let { version -> publicacion to version }
        }
        .filter { (_, version) -> version > instalada }
        .maxByOrNull { (_, version) -> version }
        ?.first
}

/* ------------------------------------------------------------------------- */
/* Utilidades de formato y análisis                                          */
/* ------------------------------------------------------------------------- */

private fun formatoMb(bytes: Long): String =
    if (bytes < 0L) "Tamaño no disponible" else "%.1f MB".format(bytes / 1_048_576.0)

internal fun formatoFecha(iso: String): String {
    val coincidencia = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(iso) ?: return ""
    return "${coincidencia.groupValues[3]}/${coincidencia.groupValues[2]}/${coincidencia.groupValues[1]}"
}

private val REGEX_ENCABEZADO_MARKDOWN = Regex("^\\s{0,3}#{1,6}\\s*")
private val REGEX_SALTOS = Regex("\n{3,}")

internal fun limpiarMarkdown(texto: String): String =
    texto.replace("\r\n", "\n")
        .lines()
        .joinToString("\n") { linea ->
            linea.trimEnd()
                .replace(REGEX_ENCABEZADO_MARKDOWN, "")
                .replace("**", "")
                .replace("`", "")
        }
        .replace(REGEX_SALTOS, "\n\n")
        .trim()

internal fun extraerSha256(texto: String, nombreEsperado: String): String {
    val coincidencia = Regex("(?m)^([a-fA-F0-9]{64})\\s+\\*?(.+?)\\s*$")
        .findAll(texto)
        .firstOrNull { it.groupValues[2].trim() == nombreEsperado }
        ?: error("El archivo SHA-256 no contiene una suma válida para $nombreEsperado.")

    return coincidencia.groupValues[1].lowercase()
}

internal class RangoRespuesta(val inicio: Long, val fin: Long, val total: Long)

/** Interpreta una cabecera "Content-Range: bytes inicio-fin/total". */
internal fun interpretarContentRange(valor: String?): RangoRespuesta? {
    val texto = valor?.trim() ?: return null
    val coincidencia = Regex("^bytes\\s+(\\d+)-(\\d+)/(\\d+)$").matchEntire(texto) ?: return null
    val inicio = coincidencia.groupValues[1].toLongOrNull() ?: return null
    val fin = coincidencia.groupValues[2].toLongOrNull() ?: return null
    val total = coincidencia.groupValues[3].toLongOrNull() ?: return null
    if (fin < inicio || total <= fin) return null
    return RangoRespuesta(inicio, fin, total)
}

private fun descripcionError(e: Throwable): String = when (e) {
    is UnknownHostException -> "no hay conexión con GitHub"
    is SocketTimeoutException -> "la conexión tardó demasiado en responder"
    else -> e.localizedMessage ?: "error desconocido"
}

/* ------------------------------------------------------------------------- */
/* Versión instalada y validación del APK                                    */
/* ------------------------------------------------------------------------- */

@Suppress("DEPRECATION")
private fun versionCodeInstalado(context: Context): Long {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
}

@Suppress("DEPRECATION")
private fun obtenerHuellasCertificado(packageInfo: PackageInfo): Set<String> {
    val bruto = if (Build.VERSION.SDK_INT >= 28) {
        packageInfo.signingInfo?.apkContentsSigners
    } else {
        packageInfo.signatures
    }
    val firmas = bruto ?: error("No se pudo obtener el certificado de firma.")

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
    require(archivo.isFile && archivo.length() >= BYTES_MINIMOS_APK) {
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

    if (CERTIFICADO_OFICIAL_SHA256 !in huellasNuevas) {
        error("El APK no está firmado con el certificado oficial de ContaMovil. Instalación rechazada.")
    }
}

/* ------------------------------------------------------------------------- */
/* Red: HTTPS restringido a hosts de GitHub                                  */
/* ------------------------------------------------------------------------- */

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

private fun urlGitHubPermitida(texto: String): Boolean =
    try {
        validarUrlGitHub(URL(texto))
        true
    } catch (_: Exception) {
        false
    }

/** El servidor no puede continuar la descarga: hay que empezar desde cero. */
private class ReinicioDescargaException(mensaje: String) : Exception(mensaje)

/**
 * Abre una conexión GET siguiendo manualmente un número limitado de
 * redirecciones. Cada destino se valida antes de realizar otra petición.
 * Devuelve la conexión únicamente cuando la respuesta final es HTTP 200 o,
 * si se pidió un rango, HTTP 206. Se pide siempre contenido sin comprimir para
 * que los desplazamientos de HTTP Range correspondan a bytes del archivo.
 */
private fun abrirConexionGitHub(
    urlInicial: String,
    rangoDesde: Long = 0L,
    ifRange: String? = null
): HttpURLConnection {
    var url = URL(urlInicial)

    repeat(6) { intento ->
        validarUrlGitHub(url)

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "ContaMovil-Android")
            setRequestProperty("Accept-Encoding", "identity")
            if (rangoDesde > 0L) {
                setRequestProperty("Range", "bytes=$rangoDesde-")
                if (!ifRange.isNullOrBlank()) {
                    setRequestProperty("If-Range", ifRange)
                }
            }
        }

        val code = try {
            connection.responseCode
        } catch (e: Exception) {
            connection.disconnect()
            throw e
        }

        if (code == HttpURLConnection.HTTP_OK ||
            (rangoDesde > 0L && code == HttpURLConnection.HTTP_PARTIAL)
        ) {
            return connection
        }

        if (code == 416 && rangoDesde > 0L) {
            connection.disconnect()
            throw ReinicioDescargaException("El servidor rechazó continuar la descarga.")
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
            if (code >= 500) {
                throw IOException("GitHub no pudo entregar el archivo en este momento (HTTP $code).")
            }
            error("GitHub no pudo entregar el archivo (HTTP $code).")
        }
    }

    error("Se excedió el límite de redirecciones de GitHub.")
}

private fun descargarTextoVerificacion(urlTexto: String): String {
    val connection = abrirConexionGitHub(urlTexto)

    try {
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { lector ->
            val acumulado = StringBuilder()
            val buffer = CharArray(1024)
            while (true) {
                val leidos = lector.read(buffer)
                if (leidos < 0) break
                acumulado.append(buffer, 0, leidos)
                if (acumulado.length > MAX_CHARS_CHECKSUM) {
                    error("El archivo SHA-256 es demasiado grande y se ha rechazado.")
                }
            }
            acumulado.toString()
        }
    } finally {
        connection.disconnect()
    }
}

/* ------------------------------------------------------------------------- */
/* Consulta de publicaciones                                                 */
/* ------------------------------------------------------------------------- */

private object CacheConsulta {
    private var cuerpo: String? = null
    private var instante = 0L

    @Synchronized
    fun obtener(): String? {
        val guardado = cuerpo ?: return null
        return if (SystemClock.elapsedRealtime() - instante < VIGENCIA_CACHE_MS) guardado else null
    }

    @Synchronized
    fun guardar(nuevo: String) {
        cuerpo = nuevo
        instante = SystemClock.elapsedRealtime()
    }
}

private fun descargarJsonPublicaciones(): String {
    val connection = (URL(REPOSITORIO_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("User-Agent", "ContaMovil-Android")
    }

    try {
        val codigo = connection.responseCode
        if (codigo == 403 || codigo == 429) {
            error("GitHub limitó temporalmente las consultas (HTTP $codigo). Inténtalo más tarde.")
        }
        if (codigo != HttpURLConnection.HTTP_OK) {
            error("GitHub no pudo consultar las publicaciones (HTTP $codigo).")
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

private fun interpretarPublicaciones(json: String): List<PublicacionContaMovil> {
    val releases = JSONArray(json)
    val resultado = mutableListOf<PublicacionContaMovil>()

    for (i in 0 until releases.length()) {
        val release = releases.optJSONObject(i) ?: continue
        if (release.optBoolean("draft", false)) continue

        val tag = release.optString("tag_name")
        if (tag.isBlank()) continue

        val apks = mutableListOf<JSONObject>()
        val checksums = mutableMapOf<String, String>()
        val assets = release.optJSONArray("assets")

        if (assets != null) {
            for (j in 0 until assets.length()) {
                val candidate = assets.optJSONObject(j) ?: continue
                if (candidate.optString("state") != "uploaded") continue
                val name = candidate.optString("name")

                if (name.endsWith(".apk", ignoreCase = true)) {
                    apks += candidate
                } else if (name.endsWith(".apk.sha256", ignoreCase = true)) {
                    val nombreApk = name.substring(0, name.length - ".sha256".length)
                    checksums[nombreApk] = candidate.optString("browser_download_url")
                }
            }
        }

        val apk = apks.firstOrNull { candidato ->
            val checksum = checksums[candidato.optString("name")]
            val urlApk = candidato.optString("browser_download_url")
            !checksum.isNullOrBlank() &&
                urlGitHubPermitida(checksum) &&
                urlGitHubPermitida(urlApk)
        }

        val notas = limpiarMarkdown(release.optString("body"))
            .ifBlank { "Esta publicación no contiene una descripción." }
        val fecha = formatoFecha(
            release.optString("published_at").ifBlank { release.optString("created_at") }
        )

        resultado += PublicacionContaMovil(
            tag = tag,
            nombre = release.optString("name").ifBlank { tag },
            fecha = fecha,
            notas = notas,
            preliminar = release.optBoolean("prerelease", false),
            apkUrl = apk?.optString("browser_download_url").orEmpty(),
            apkNombre = apk?.optString("name").orEmpty(),
            apkBytes = apk?.optLong("size", -1L) ?: -1L,
            checksumUrl = apk?.let { checksums[it.optString("name")] }.orEmpty()
        )
    }

    return resultado
}

/**
 * Devuelve todas las publicaciones no borrador. La respuesta de la API se
 * reutiliza durante un minuto salvo que se fuerce una nueva consulta.
 */
private fun consultarVersiones(forzar: Boolean): List<PublicacionContaMovil> {
    val guardado = if (forzar) null else CacheConsulta.obtener()
    val cuerpo = guardado ?: descargarJsonPublicaciones().also { CacheConsulta.guardar(it) }
    return interpretarPublicaciones(cuerpo)
}

/* ------------------------------------------------------------------------- */
/* Archivos de descarga (.part + metadatos para reanudar)                    */
/* ------------------------------------------------------------------------- */

private class ArchivosDescarga(
    val carpeta: File,
    val destino: File,
    val parcial: File,
    val meta: File
)

private class MetaParcial(val tag: String, val nombre: String, val bytes: Long, val etag: String)

private fun archivosDescarga(context: Context, publicacion: PublicacionContaMovil): ArchivosDescarga {
    val carpeta = File(context.cacheDir, "updates").apply { mkdirs() }
    val seguro = publicacion.apkNombre.replace(Regex("[^A-Za-z0-9._-]"), "_")
    return ArchivosDescarga(
        carpeta = carpeta,
        destino = File(carpeta, seguro),
        parcial = File(carpeta, "$seguro.part"),
        meta = File(carpeta, "$seguro.part.meta")
    )
}

private fun leerMeta(archivo: File): MetaParcial? =
    try {
        val lineas = archivo.readLines(Charsets.UTF_8)
        MetaParcial(lineas[0], lineas[1], lineas[2].toLong(), lineas.getOrElse(3) { "" })
    } catch (_: Exception) {
        null
    }

private fun escribirMeta(archivo: File, publicacion: PublicacionContaMovil, etag: String) {
    val texto = listOf(
        publicacion.tag,
        publicacion.apkNombre,
        publicacion.apkBytes.toString(),
        etag.replace("\n", "").replace("\r", "")
    ).joinToString("\n")
    archivo.writeText(texto, Charsets.UTF_8)
}

private fun eliminarParcial(archivos: ArchivosDescarga) {
    archivos.parcial.delete()
    archivos.meta.delete()
}

/** Un .part solo se reanuda si pertenece exactamente a esta publicación y a este APK. */
private fun parcialCompatible(archivos: ArchivosDescarga, publicacion: PublicacionContaMovil): Boolean {
    if (!archivos.parcial.isFile) return false
    val meta = leerMeta(archivos.meta) ?: return false
    return meta.tag == publicacion.tag &&
        meta.nombre == publicacion.apkNombre &&
        meta.bytes == publicacion.apkBytes
}

private fun bytesParcialesPrevios(context: Context, publicacion: PublicacionContaMovil): Long {
    val archivos = archivosDescarga(context, publicacion)
    if (!parcialCompatible(archivos, publicacion)) {
        eliminarParcial(archivos)
        return 0L
    }
    val longitud = archivos.parcial.length()
    if (longitud <= 0L || longitud > publicacion.apkBytes) {
        eliminarParcial(archivos)
        return 0L
    }
    return longitud
}

private fun longitudParcial(context: Context, publicacion: PublicacionContaMovil): Long {
    val parcial = archivosDescarga(context, publicacion).parcial
    return if (parcial.isFile) parcial.length() else 0L
}

private suspend fun calcularSha256(archivo: File): String {
    val contexto = currentCoroutineContext()
    val digest = MessageDigest.getInstance("SHA-256")
    archivo.inputStream().buffered().use { input ->
        val buffer = ByteArray(32 * 1024)
        while (true) {
            contexto.ensureActive()
            val leidos = input.read(buffer)
            if (leidos < 0) break
            digest.update(buffer, 0, leidos)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/* ------------------------------------------------------------------------- */
/* Descarga con reanudación                                                  */
/* ------------------------------------------------------------------------- */

/** Evita que dos descargas escriban a la vez en la carpeta de actualizaciones. */
private val mutexDescarga = Mutex()

/**
 * Transfiere un tramo del APK al archivo .part. Si [desde] es mayor que cero
 * pide HTTP Range y comprueba que la respuesta sea realmente parcial (206) y
 * con un Content-Range coherente; si el servidor responde con el contenido
 * completo (200), el archivo se reinicia desde cero sin mezclar datos. Una
 * cancelación cierra la conexión de inmediato para no esperar al timeout.
 */
private suspend fun transferirTramo(
    publicacion: PublicacionContaMovil,
    archivos: ArchivosDescarga,
    desde: Long,
    onProgress: (descargados: Long, total: Long) -> Unit,
    onAviso: (String) -> Unit
) {
    val contexto = currentCoroutineContext()
    val total = publicacion.apkBytes
    val etagPrevio = if (desde > 0L) leerMeta(archivos.meta)?.etag.orEmpty() else ""
    val ifRange = etagPrevio.takeIf { it.isNotBlank() && !it.startsWith("W/") }

    val conexion = abrirConexionGitHub(publicacion.apkUrl, desde, ifRange)

    try {
        coroutineScope {
            val vigilante = launch {
                try {
                    awaitCancellation()
                } finally {
                    conexion.disconnect()
                }
            }

            try {
                val anexar: Boolean
                if (desde > 0L && conexion.responseCode == HttpURLConnection.HTTP_PARTIAL) {
                    val rango = interpretarContentRange(conexion.getHeaderField("Content-Range"))
                        ?: throw ReinicioDescargaException("Respuesta de rango no válida.")
                    if (rango.inicio != desde || rango.fin != total - 1L || rango.total != total) {
                        throw ReinicioDescargaException("El rango recibido no coincide con el solicitado.")
                    }
                    anexar = true
                } else {
                    val longitud = conexion.contentLengthLong
                    if (longitud > 0L && longitud != total) {
                        error("El servidor informó un tamaño distinto al publicado por GitHub.")
                    }
                    anexar = false
                    if (desde > 0L) {
                        withContext(Dispatchers.Main) {
                            onAviso("El servidor no admite reanudar; la descarga se reinicia desde cero.")
                        }
                    }
                    escribirMeta(archivos.meta, publicacion, conexion.getHeaderField("ETag").orEmpty())
                }

                var acumulado = if (anexar) desde else 0L
                var ultimoReporte = 0L
                withContext(Dispatchers.Main) { onProgress(acumulado, total) }

                FileOutputStream(archivos.parcial, anexar).buffered().use { salida ->
                    conexion.inputStream.use { entrada ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            contexto.ensureActive()
                            val leidos = entrada.read(buffer)
                            if (leidos < 0) break

                            salida.write(buffer, 0, leidos)
                            acumulado += leidos

                            val ahora = SystemClock.elapsedRealtime()
                            if (ahora - ultimoReporte >= 200L) {
                                ultimoReporte = ahora
                                val actual = acumulado
                                withContext(Dispatchers.Main) { onProgress(actual, total) }
                            }
                        }
                    }
                }

                val finalAcumulado = acumulado
                withContext(Dispatchers.Main) { onProgress(finalAcumulado, total) }
            } finally {
                vigilante.cancel()
            }
        }
    } finally {
        conexion.disconnect()
    }
}

/**
 * Descarga (o reanuda) el APK y lo valida por completo antes de devolverlo:
 * checksum publicado obligatorio, tamaño, SHA-256, paquete, versionCode y
 * certificado. El .part se conserva si la descarga se cancela o se interrumpe
 * por la red, y se elimina si el contenido falla cualquier validación.
 */
private suspend fun descargarApk(
    context: Context,
    publicacion: PublicacionContaMovil,
    onProgress: (descargados: Long, total: Long) -> Unit,
    onVerificando: () -> Unit,
    onAviso: (String) -> Unit
): File = mutexDescarga.withLock {
    withContext(Dispatchers.IO) {
        val contexto = currentCoroutineContext()
        val archivos = archivosDescarga(context, publicacion)
        val total = publicacion.apkBytes

        require(total >= BYTES_MINIMOS_APK) { "La publicación no indica un tamaño de APK válido." }

        // Una descarga anterior no debe interferir con esta: se descartan los demás archivos.
        archivos.carpeta.listFiles()?.forEach { archivo ->
            if (archivo.name != archivos.destino.name &&
                archivo.name != archivos.parcial.name &&
                archivo.name != archivos.meta.name
            ) {
                archivo.delete()
            }
        }
        archivos.destino.delete()
        if (!parcialCompatible(archivos, publicacion)) {
            eliminarParcial(archivos)
        }

        val existentes = if (archivos.parcial.isFile) archivos.parcial.length() else 0L
        val faltante = (total - existentes).coerceAtLeast(0L)
        require(archivos.carpeta.usableSpace > faltante + MARGEN_ESPACIO_BYTES) {
            "No hay espacio suficiente en el dispositivo para descargar la actualización."
        }

        try {
            // El checksum se exige antes de gastar datos: si falta o está mal formado se rechaza ya.
            val checksumPublicado = extraerSha256(
                descargarTextoVerificacion(publicacion.checksumUrl),
                publicacion.apkNombre
            )

            var reintentosSinProgreso = 0
            var reinicios = 0

            while (true) {
                contexto.ensureActive()
                val actual = if (archivos.parcial.isFile) archivos.parcial.length() else 0L

                if (actual > total) {
                    eliminarParcial(archivos)
                    continue
                }
                if (actual == total) break

                try {
                    transferirTramo(publicacion, archivos, actual, onProgress, onAviso)
                    val tras = if (archivos.parcial.isFile) archivos.parcial.length() else 0L
                    if (tras == total) break
                    throw IOException("El servidor cerró la conexión antes de completar la descarga.")
                } catch (e: ReinicioDescargaException) {
                    reinicios++
                    if (reinicios > 1) {
                        error("El servidor no permite continuar la descarga de forma segura.")
                    }
                    eliminarParcial(archivos)
                    withContext(Dispatchers.Main) {
                        onAviso("El servidor no admite reanudar; la descarga se reinicia desde cero.")
                    }
                } catch (e: IOException) {
                    contexto.ensureActive()
                    val tras = if (archivos.parcial.isFile) archivos.parcial.length() else 0L
                    if (tras > actual) reintentosSinProgreso = 0 else reintentosSinProgreso++
                    if (reintentosSinProgreso > MAX_REINTENTOS_RED) throw e

                    withContext(Dispatchers.Main) {
                        onAviso("Conexión inestable: reintentando (${reintentosSinProgreso + 1}/${MAX_REINTENTOS_RED + 1})…")
                    }
                    delay(1_500L * (reintentosSinProgreso + 1))
                }
            }

            withContext(Dispatchers.Main) { onVerificando() }
            contexto.ensureActive()

            if (!archivos.parcial.isFile || archivos.parcial.length() < BYTES_MINIMOS_APK) {
                error("La descarga del APK está incompleta o no es válida.")
            }
            if (archivos.parcial.length() != total) {
                error("El tamaño descargado no coincide con el publicado por GitHub.")
            }

            val checksumCalculado = calcularSha256(archivos.parcial)
            if (!MessageDigest.isEqual(
                    checksumPublicado.toByteArray(Charsets.US_ASCII),
                    checksumCalculado.toByteArray(Charsets.US_ASCII)
                )
            ) {
                error("La verificación SHA-256 ha fallado. El APK no se instalará.")
            }

            contexto.ensureActive()
            validarApkDescargado(context, archivos.parcial)
            contexto.ensureActive()

            if (!archivos.parcial.renameTo(archivos.destino)) {
                error("No se pudo preparar el archivo descargado.")
            }
            archivos.meta.delete()

            archivos.destino
        } catch (cancelada: CancellationException) {
            // Cancelación voluntaria: se conserva el .part para poder reanudar.
            throw cancelada
        } catch (red: IOException) {
            // Interrupción de red o de almacenamiento: se conserva el .part.
            throw red
        } catch (e: Exception) {
            // Contenido inválido o validación fallida: nada de lo descargado es fiable.
            eliminarParcial(archivos)
            archivos.destino.delete()
            throw e
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Instalación                                                               */
/* ------------------------------------------------------------------------- */

private enum class ResultadoInstalacion { PERMISO_REQUERIDO, INSTALADOR_ABIERTO }

private fun instalarApk(context: Context, archivo: File): ResultadoInstalacion {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ResultadoInstalacion.PERMISO_REQUERIDO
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
    return ResultadoInstalacion.INSTALADOR_ABIERTO
}

/* ------------------------------------------------------------------------- */
/* Interfaz                                                                  */
/* ------------------------------------------------------------------------- */

private sealed interface EstadoActualizador {
    object Buscando : EstadoActualizador
    object Actualizada : EstadoActualizador
    object Disponible : EstadoActualizador
    object Descargando : EstadoActualizador
    object Verificando : EstadoActualizador
    object Interrumpida : EstadoActualizador
    object ListoParaInstalar : EstadoActualizador
    class ErrorConsulta(val mensaje: String) : EstadoActualizador
    class ErrorDescarga(val mensaje: String) : EstadoActualizador
}

private fun resumenEstado(estado: EstadoActualizador): String = when (estado) {
    is EstadoActualizador.Buscando -> "Buscando actualizaciones…"
    is EstadoActualizador.Actualizada -> "ContaMovil está actualizada"
    is EstadoActualizador.Disponible -> "Hay una actualización disponible"
    is EstadoActualizador.Descargando -> "Descargando la actualización"
    is EstadoActualizador.Verificando -> "Verificando la descarga"
    is EstadoActualizador.Interrumpida -> "Descarga pendiente"
    is EstadoActualizador.ListoParaInstalar -> "Lista para instalar"
    is EstadoActualizador.ErrorConsulta -> "No se pudo buscar actualizaciones"
    is EstadoActualizador.ErrorDescarga -> "No se pudo completar la descarga"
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
    var estado by remember { mutableStateOf<EstadoActualizador>(EstadoActualizador.Buscando) }
    var oferta by remember { mutableStateOf<PublicacionContaMovil?>(null) }
    var historial by remember { mutableStateOf<List<PublicacionContaMovil>>(emptyList()) }
    var apkListo by remember { mutableStateOf<File?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var bytesDescargados by remember { mutableLongStateOf(0L) }
    var bytesTotales by remember { mutableLongStateOf(-1L) }
    var recarga by remember { mutableIntStateOf(0) }
    var forzarConsulta by remember { mutableStateOf(false) }
    var confirmarDescarga by remember { mutableStateOf(false) }
    var notasExpandidas by remember { mutableStateOf(false) }
    var descargaJob by remember { mutableStateOf<Job?>(null) }

    val textoVersionInstalada = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?: "desconocida"
        } catch (_: Exception) {
            "desconocida"
        }
    }
    val versionInstalada = remember(textoVersionInstalada) {
        VersionNumerica.interpretar(textoVersionInstalada)
    }

    // Búsqueda automática al entrar y al cambiar de canal. Si cambia la clave mientras
    // hay una búsqueda en curso, Compose cancela la anterior: nunca corren dos a la vez.
    LaunchedEffect(incluirPreliminares, recarga) {
        val forzar = forzarConsulta
        forzarConsulta = false
        estado = EstadoActualizador.Buscando
        aviso = null
        oferta = null
        apkListo = null
        notasExpandidas = false

        try {
            val versiones = withContext(Dispatchers.IO) { consultarVersiones(forzar) }
            historial = versiones

            if (versionInstalada == null) {
                estado = EstadoActualizador.ErrorConsulta(
                    "No se pudo interpretar la versión instalada ($textoVersionInstalada). " +
                        "Por seguridad no se ofrecerá ninguna actualización."
                )
                return@LaunchedEffect
            }

            val candidata = elegirActualizacion(versiones, incluirPreliminares, versionInstalada)
            if (candidata == null) {
                estado = EstadoActualizador.Actualizada
                return@LaunchedEffect
            }

            oferta = candidata
            bytesTotales = candidata.apkBytes
            val previos = withContext(Dispatchers.IO) { bytesParcialesPrevios(context, candidata) }
            if (previos > 0L) {
                bytesDescargados = previos
                aviso = "Hay una descarga parcial guardada (${formatoMb(previos)}). Puedes reanudarla."
                estado = EstadoActualizador.Interrumpida
            } else {
                bytesDescargados = 0L
                estado = EstadoActualizador.Disponible
            }
        } catch (cancelada: CancellationException) {
            throw cancelada
        } catch (e: Exception) {
            estado = EstadoActualizador.ErrorConsulta(
                "No se pudo consultar GitHub: ${descripcionError(e)}"
            )
        }
    }

    fun buscarDeNuevo() {
        forzarConsulta = true
        recarga++
    }

    fun iniciarDescarga(publicacion: PublicacionContaMovil) {
        if (descargaJob?.isActive == true) return

        aviso = null
        apkListo = null
        bytesTotales = publicacion.apkBytes
        bytesDescargados = longitudParcial(context, publicacion)
        estado = EstadoActualizador.Descargando

        descargaJob = scope.launch {
            try {
                apkListo = descargarApk(
                    context = context,
                    publicacion = publicacion,
                    onProgress = { actual, total ->
                        bytesDescargados = actual
                        bytesTotales = total
                    },
                    onVerificando = { estado = EstadoActualizador.Verificando },
                    onAviso = { aviso = it }
                )
                aviso = null
                estado = EstadoActualizador.ListoParaInstalar
            } catch (_: CancellationException) {
                bytesDescargados = longitudParcial(context, publicacion)
                aviso = "Descarga cancelada. Se conservaron ${formatoMb(bytesDescargados)} para reanudarla."
                estado = EstadoActualizador.Interrumpida
            } catch (e: IOException) {
                bytesDescargados = longitudParcial(context, publicacion)
                aviso = "Descarga interrumpida: ${descripcionError(e)}. " +
                    "Se conservaron ${formatoMb(bytesDescargados)}; puedes reanudarla."
                estado = EstadoActualizador.Interrumpida
            } catch (e: Exception) {
                apkListo = null
                estado = EstadoActualizador.ErrorDescarga(
                    "No se pudo verificar o descargar el APK: ${descripcionError(e)}"
                )
            } finally {
                descargaJob = null
            }
        }
    }

    fun descartarParcial(publicacion: PublicacionContaMovil) {
        scope.launch {
            withContext(Dispatchers.IO) {
                eliminarParcial(archivosDescarga(context, publicacion))
            }
            bytesDescargados = 0L
            aviso = null
            estado = EstadoActualizador.Disponible
        }
    }

    fun instalar(archivo: File, publicacion: PublicacionContaMovil) {
        scope.launch {
            // Se vuelve a validar justo antes de entregar el APK a Android.
            try {
                withContext(Dispatchers.IO) {
                    check(archivo.isFile && archivo.length() == publicacion.apkBytes) {
                        "El APK descargado ya no está disponible o está incompleto."
                    }
                    validarApkDescargado(context, archivo)
                }
            } catch (cancelada: CancellationException) {
                throw cancelada
            } catch (e: Exception) {
                archivo.delete()
                apkListo = null
                estado = EstadoActualizador.ErrorDescarga(
                    "El APK ya no supera la validación: ${descripcionError(e)}"
                )
                return@launch
            }

            aviso = try {
                when (instalarApk(context, archivo)) {
                    ResultadoInstalacion.PERMISO_REQUERIDO ->
                        "Android necesita tu permiso para instalar desde ContaMovil. " +
                            "Actívalo en los ajustes y vuelve a pulsar «Instalar actualización»."
                    ResultadoInstalacion.INSTALADOR_ABIERTO ->
                        "Se abrió el instalador de Android. ContaMovil no recibe la confirmación " +
                            "del resultado: confirma la instalación en la pantalla de Android."
                }
            } catch (e: ActivityNotFoundException) {
                "No se encontró un instalador de paquetes en este dispositivo."
            } catch (e: SecurityException) {
                "Android no permitió abrir el instalador: ${descripcionError(e)}"
            } catch (e: Exception) {
                "No se pudo iniciar la instalación: ${descripcionError(e)}"
            }
        }
    }

    val ocupado = estado is EstadoActualizador.Descargando || estado is EstadoActualizador.Verificando
    val nombreCanal = if (incluirPreliminares) "preliminar" else "estable"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EncabezadoActualizaciones(textoVersionInstalada, estado)

        val colorTarjeta = when (estado) {
            is EstadoActualizador.ListoParaInstalar -> MaterialTheme.colorScheme.primaryContainer
            is EstadoActualizador.ErrorConsulta,
            is EstadoActualizador.ErrorDescarga -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = colorTarjeta)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val publicacion = oferta

                when (val actual = estado) {
                    is EstadoActualizador.Buscando -> {
                        Text("Buscando actualizaciones", style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            "Consultando las publicaciones de GitHub…",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    is EstadoActualizador.Actualizada -> {
                        Text("Estás al día", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "No hay una versión superior a $textoVersionInstalada en el canal $nombreCanal.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(
                            onClick = { buscarDeNuevo() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Buscar de nuevo")
                        }
                    }

                    is EstadoActualizador.ErrorConsulta -> {
                        Text("No se pudo buscar", style = MaterialTheme.typography.titleMedium)
                        Text(actual.mensaje, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = { buscarDeNuevo() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reintentar")
                        }
                    }

                    else -> {
                        if (publicacion != null) {
                            Text(
                                resumenEstado(actual),
                                style = MaterialTheme.typography.titleMedium
                            )

                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    publicacion.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Insignia(
                                    if (publicacion.preliminar) "Preliminar" else "Estable",
                                    publicacion.preliminar
                                )
                            }
                            Text(
                                "${publicacion.tag} · APK ${formatoMb(publicacion.apkBytes)}",
                                style = MaterialTheme.typography.labelMedium
                            )

                            val notasLargas = publicacion.notas.length > 200 ||
                                publicacion.notas.count { it == '\n' } >= 5
                            Text(
                                publicacion.notas,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = if (notasExpandidas) Int.MAX_VALUE else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (notasLargas) {
                                TextButton(onClick = { notasExpandidas = !notasExpandidas }) {
                                    Text(if (notasExpandidas) "Ver menos" else "Ver más")
                                }
                            }

                            when (actual) {
                                is EstadoActualizador.Disponible -> {
                                    Button(
                                        onClick = { confirmarDescarga = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Descargar actualización")
                                    }
                                    TextButton(
                                        onClick = { buscarDeNuevo() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Volver a buscar")
                                    }
                                }

                                is EstadoActualizador.Interrumpida -> {
                                    BloqueProgreso(bytesDescargados, bytesTotales)
                                    Button(
                                        onClick = { iniciarDescarga(publicacion) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Reanudar descarga")
                                    }
                                    TextButton(
                                        onClick = { descartarParcial(publicacion) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Descartar y empezar de nuevo")
                                    }
                                }

                                is EstadoActualizador.Descargando -> {
                                    BloqueProgreso(bytesDescargados, bytesTotales)
                                    OutlinedButton(
                                        onClick = { descargaJob?.cancel() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cancelar descarga")
                                    }
                                }

                                is EstadoActualizador.Verificando -> {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        "Comprobando SHA-256, paquete, versión y firma del APK…",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    OutlinedButton(
                                        onClick = { descargaJob?.cancel() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cancelar")
                                    }
                                }

                                is EstadoActualizador.ListoParaInstalar -> {
                                    Text(
                                        "El APK se descargó completo y superó todas las comprobaciones: " +
                                            "SHA-256, paquete, versión y certificado.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Button(
                                        onClick = { apkListo?.let { instalar(it, publicacion) } },
                                        enabled = apkListo != null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Instalar actualización")
                                    }
                                }

                                is EstadoActualizador.ErrorDescarga -> {
                                    Text(actual.mensaje, style = MaterialTheme.typography.bodyMedium)
                                    Button(
                                        onClick = { iniciarDescarga(publicacion) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Descargar de nuevo")
                                    }
                                }

                                else -> Unit
                            }
                        }
                    }
                }

                aviso?.let { texto ->
                    Text(texto, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        SelectorCanal(
            incluirPreliminares = incluirPreliminares,
            habilitado = !ocupado,
            onCambio = { nuevo ->
                if (nuevo != incluirPreliminares) {
                    incluirPreliminares = nuevo
                    prefs.edit().putBoolean(KEY_PRELIMINARES, nuevo).apply()
                }
            }
        )

        SeccionHistorial(historial, versionInstalada)
    }

    if (confirmarDescarga) {
        val release = oferta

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
                        val seleccion = oferta ?: return@TextButton
                        iniciarDescarga(seleccion)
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

@Composable
private fun EncabezadoActualizaciones(versionTexto: String, estado: EstadoActualizador) {
    val hayError = estado is EstadoActualizador.ErrorConsulta ||
        estado is EstadoActualizador.ErrorDescarga

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text("Actualizaciones", style = MaterialTheme.typography.titleLarge)
        Text(
            resumenEstado(estado),
            style = MaterialTheme.typography.titleSmall,
            color = if (hayError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Text(
            "Versión instalada: $versionTexto",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BloqueProgreso(descargados: Long, total: Long) {
    val fraccion = if (total > 0L) {
        (descargados.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val porcentaje = (fraccion * 100f).roundToInt()

    Text(
        "$porcentaje% · ${formatoMb(descargados)} / ${formatoMb(total)}",
        style = MaterialTheme.typography.bodyMedium
    )
    LinearProgressIndicator(fraccion, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun Insignia(texto: String, preliminar: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (preliminar) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (preliminar) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }
        )
    }
}

@Composable
private fun BotonCanal(
    texto: String,
    seleccionado: Boolean,
    habilitado: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    if (seleccionado) {
        Button(onClick = onClick, enabled = habilitado, modifier = modifier) { Text(texto) }
    } else {
        OutlinedButton(onClick = onClick, enabled = habilitado, modifier = modifier) { Text(texto) }
    }
}

@Composable
private fun SelectorCanal(
    incluirPreliminares: Boolean,
    habilitado: Boolean,
    onCambio: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Canal de actualizaciones", style = MaterialTheme.typography.titleSmall)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BotonCanal("Estables", !incluirPreliminares, habilitado, Modifier.weight(1f)) {
                    onCambio(false)
                }
                BotonCanal("Preliminares", incluirPreliminares, habilitado, Modifier.weight(1f)) {
                    onCambio(true)
                }
            }
            Text(
                if (incluirPreliminares) {
                    "Se buscarán versiones estables y preliminares (betas y versiones de prueba)."
                } else {
                    "Solo se buscarán versiones estables."
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun SeccionHistorial(
    historial: List<PublicacionContaMovil>,
    instalada: VersionNumerica?
) {
    var visible by remember { mutableStateOf(false) }
    var expandidas by remember { mutableStateOf(setOf<String>()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Historial de versiones",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { visible = !visible }) {
                    Text(if (visible) "Ocultar" else "Ver (${historial.size})")
                }
            }

            if (visible) {
                if (historial.isEmpty()) {
                    Text(
                        "No hay versiones publicadas disponibles.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                historial.forEach { version ->
                    val abierta = version.tag in expandidas
                    val esInstalada = instalada != null &&
                        VersionNumerica.interpretar(version.tag)?.compareTo(instalada) == 0

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                version.nombre,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Insignia(
                                if (version.preliminar) "Preliminar" else "Estable",
                                version.preliminar
                            )
                        }
                        Text(
                            version.tag +
                                " · " + version.fecha.ifBlank { "Fecha no disponible" } +
                                if (esInstalada) " · Instalada" else "",
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (!version.verificable) {
                            Text(
                                "Sin APK y archivo SHA-256 verificables: no se ofrece como instalable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            version.notas,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = if (abierta) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (version.notas.length > 120 || version.notas.count { it == '\n' } >= 3) {
                            TextButton(
                                onClick = {
                                    expandidas = if (abierta) {
                                        expandidas - version.tag
                                    } else {
                                        expandidas + version.tag
                                    }
                                }
                            ) {
                                Text(if (abierta) "Ver menos" else "Ver más")
                            }
                        }
                    }
                }
            }
        }
    }
}
