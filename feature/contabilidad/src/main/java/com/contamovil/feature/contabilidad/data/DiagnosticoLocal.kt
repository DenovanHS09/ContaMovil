package com.contamovil.feature.contabilidad.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.IOException

/** Registro técnico local: solo admite códigos predefinidos y nunca datos del usuario. */
object DiagnosticoLocal {
    private const val FILE_NAME = "diagnostico_tecnico.log"
    private const val MAX_BYTES = 64 * 1024
    private const val MAX_ENTRIES = 500

    enum class Evento(val code: String) {
        APP_UNCAUGHT("app_uncaught"),
        APP_STARTUP_FAILED("app_startup_failed"),
        STORAGE_WRITE_FAILED("storage_write_failed"),
        STORAGE_CANCELLED("storage_cancelled"),
        RESTORE_FAILED("restore_failed"),
        NETWORK_UNAVAILABLE("network_unavailable"),
        NETWORK_REQUEST_FAILED("network_request_failed")
    }

    private val lock = Any()

    fun registrar(context: Context, evento: Evento, componente: String) {
        synchronized(lock) {
            try {
                val file = File(context.noBackupFilesDir, FILE_NAME)
                file.parentFile?.mkdirs()
                file.appendText(entrada(System.currentTimeMillis(), evento, componente))
                limitarTamano(file)
            } catch (_: Exception) {
                // Un fallo del diagnóstico nunca debe afectar a la operación principal.
            }
        }
    }

    fun exportar(context: Context, destino: Uri): Boolean = synchronized(lock) {
        try {
            val file = File(context.noBackupFilesDir, FILE_NAME)
            if (!file.exists()) return@synchronized false
            context.contentResolver.openOutputStream(destino, "w")?.use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            } ?: return@synchronized false
            true
        } catch (_: IOException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun resumen(context: Context): String = synchronized(lock) {
        val file = File(context.noBackupFilesDir, FILE_NAME)
        if (!file.exists()) return@synchronized "Todavía no hay eventos técnicos registrados."
        val lineas = runCatching { file.readLines() }.getOrDefault(emptyList())
        if (lineas.isEmpty()) "Todavía no hay eventos técnicos registrados."
        else "${lineas.size} eventos técnicos · registro local limitado a los últimos ${MAX_ENTRIES}."
    }

    internal fun entrada(timestamp: Long, evento: Evento, componente: String): String {
        val seguro = componente.lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-' }
            .take(32)
            .ifBlank { "general" }
        return "$timestamp\t${evento.code}\t$seguro\n"
    }

    private fun limitarTamano(file: File) {
        if (file.length() <= MAX_BYTES) return
        val lineas = file.readLines().takeLast(MAX_ENTRIES)
        file.writeText(lineas.joinToString(separator = "\n", postfix = if (lineas.isEmpty()) "" else "\n"))
        if (file.length() > MAX_BYTES) {
            val bytes = file.readBytes()
            file.writeBytes(bytes.takeLast(MAX_BYTES).toByteArray())
        }
    }
}
