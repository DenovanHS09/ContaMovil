package com.contamovil.feature.contabilidad.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

enum class Formato(val extension: String, val mime: String) {
    PDF("pdf", "application/pdf"),
    EXCEL("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
}

/** Guarda un informe en el lugar que elija la persona o lo comparte por cualquier app instalada. */
object Exportador {

    private const val CARPETA = "exportaciones"
    private const val UN_DIA_MS = 24L * 60 * 60 * 1000

    fun escribir(reporte: Reporte, formato: Formato, salida: OutputStream) {
        when (formato) {
            Formato.PDF -> PdfWriter.escribir(reporte, salida)
            Formato.EXCEL -> XlsxWriter.escribir(reporte, salida)
        }
    }

    fun nombreArchivo(reporte: Reporte, formato: Formato) = "${reporte.nombreArchivo}.${formato.extension}"

    /** Escribe el informe en [uri] (elegido con el selector de archivos del sistema). */
    suspend fun guardar(context: Context, uri: Uri, reporte: Reporte, formato: Formato): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val salida = context.contentResolver.openOutputStream(uri)
                    ?: error("No se pudo abrir el destino")
                salida.use { escribir(reporte, formato, it) }
            }.isSuccess
        }

    /** Genera el archivo en la caché y devuelve el selector de apps para compartirlo (o null si falla). */
    suspend fun compartir(context: Context, reporte: Reporte, formato: Formato): Intent? =
        withContext(Dispatchers.IO) {
            runCatching {
                val carpeta = File(context.cacheDir, CARPETA).apply { mkdirs() }
                // Limpia exportaciones de más de un día para no acumular archivos en la caché
                carpeta.listFiles()?.forEach {
                    if (System.currentTimeMillis() - it.lastModified() > UN_DIA_MS) it.delete()
                }
                val archivo = File(carpeta, nombreArchivo(reporte, formato))
                archivo.outputStream().use { escribir(reporte, formato, it) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.$CARPETA", archivo)
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = formato.mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, reporte.titulo)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Intent.createChooser(envio, "Compartir informe")
            }.getOrNull()
        }
}
