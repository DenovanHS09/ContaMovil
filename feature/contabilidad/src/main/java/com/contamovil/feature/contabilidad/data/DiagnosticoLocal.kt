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
    private const val APP_PACKAGE_PREFIX = "com.contamovil."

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
        escribir(context, entrada(System.currentTimeMillis(), evento, componente))
    }

    /**
     * Registra únicamente el tipo de excepción y el primer marco perteneciente a ContaMovil.
     * Nunca lee ni persiste Throwable.message, causas encadenadas ni la traza completa.
     */
    fun registrarExcepcion(context: Context, evento: Evento, error: Throwable, componente: String) {
        val tipo = identificadorSeguro(error.javaClass.simpleName, permitirPunto = false, maximo = 48)
            .ifBlank { "excepcion_desconocida" }
        val origen = runCatching {
            error.stackTrace.firstOrNull { it.className.startsWith(APP_PACKAGE_PREFIX) }
                ?.let { marco ->
                    val clase = identificadorSeguro(marco.className, permitirPunto = true, maximo = 96)
                    val metodo = identificadorSeguro(marco.methodName, permitirPunto = false, maximo = 48)
                    listOf(clase, metodo).filter { it.isNotBlank() }.joinToString("#")
                }
        }.getOrNull().orEmpty().ifBlank { "origen_no_disponible" }
        escribir(context, entradaExcepcion(System.currentTimeMillis(), evento, componente, tipo, origen))
    }

    private fun escribir(context: Context, linea: String) {
        synchronized(lock) {
            try {
                val file = File(context.noBackupFilesDir, FILE_NAME)
                file.parentFile?.mkdirs()
                file.appendText(linea)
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
        val seguro = sanearComponente(componente)
        return "$timestamp\t${evento.code}\t$seguro\n"
    }

    internal fun entradaExcepcion(
        timestamp: Long,
        evento: Evento,
        componente: String,
        tipoExcepcion: String,
        origen: String
    ): String {
        val tipoSeguro = identificadorSeguro(tipoExcepcion, permitirPunto = false, maximo = 48)
            .ifBlank { "excepcion_desconocida" }
        val origenSeguro = identificadorSeguro(origen, permitirPunto = true, maximo = 145)
            .ifBlank { "origen_no_disponible" }
        return "$timestamp\t${evento.code}\t${sanearComponente(componente)}\t$tipoSeguro\t$origenSeguro\n"
    }

    private fun sanearComponente(componente: String): String =
        componente.lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-' }
            .take(32)
            .ifBlank { "general" }

    private fun identificadorSeguro(valor: String, permitirPunto: Boolean, maximo: Int): String =
        valor.filter {
            it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' ||
                it == '_' || (permitirPunto && (it == '.' || it == '#'))
        }.take(maximo)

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
