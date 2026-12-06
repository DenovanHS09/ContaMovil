package com.contamovil.core.database

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.system.Os
import com.contamovil.core.database.security.BackupFileCipher
import androidx.room.Room
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.exitProcess

/**
 * Respaldo y restauración de la base de datos completa.
 *
 * Las copias se generan con VACUUM INTO: SQLite produce una instantánea coherente
 * aunque existan escrituras concurrentes. No se vuelve al método inseguro de copiar
 * directamente el archivo principal después de un checkpoint del WAL.
 */
@Singleton
class RespaldoManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase
) {
    private val prefs: SharedPreferences
        get() = context.getSharedPreferences("respaldo", Context.MODE_PRIVATE)

    /** Serializa exportaciones y restauraciones iniciadas desde esta pantalla. */
    private val mantenimiento = Mutex()
    private val cifradorRespaldos = BackupFileCipher()

    /** Momento (ms) del último respaldo creado, o 0 si no hay ninguno. */
    fun ultimoRespaldo(): Long = prefs.getLong("ultimo", 0L)

    fun baseAbierta(): Boolean = db.isOpen

    /** Crea una instantánea consistente y la entrega cifrada en formato CMBK v2. */
    suspend fun exportar(destino: Uri, password: CharArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            mantenimiento.withLock {
                runCatching {
                    val temporal = File.createTempFile("contamovil-respaldo-", ".db", context.cacheDir)
                    val cifrado = File.createTempFile("contamovil-respaldo-", ".cmbk", context.cacheDir)
                    try {
                        temporal.delete()
                        cifrado.delete()
                        crearCopiaConsistente(temporal)
                        validar(temporal)

                        val versionEsquema = SQLiteDatabase.openDatabase(
                            temporal.path, null, SQLiteDatabase.OPEN_READONLY
                        ).use { it.version }
                        check(versionEsquema == AppDatabase.VERSION) {
                            "La copia no corresponde a la versión actual del esquema de ContaMovil."
                        }

                        cifradorRespaldos.encrypt(temporal, cifrado, password, versionEsquema)
                        val tamanoEsperado = cifrado.length()
                        check(tamanoEsperado > 0L) { "El respaldo cifrado quedó vacío." }
                        val copiados = context.contentResolver.openOutputStream(destino, "wt")?.use { salida ->
                            cifrado.inputStream().use { entrada -> entrada.copyTo(salida) }
                        } ?: error("No se pudo abrir el archivo de destino.")

                        check(copiados == tamanoEsperado) {
                            "La copia quedó incompleta. Comprueba el espacio disponible e inténtalo de nuevo."
                        }
                        prefs.edit().putLong("ultimo", System.currentTimeMillis()).apply()
                    } finally {
                        temporal.delete()
                        eliminarArchivosAuxiliares(temporal)
                        cifrado.delete()
                    }
                }
            }
        } finally {
            password.fill('\\u0000')
        }
    }

    /**
     * Sustituye la base actual por el respaldo [origen].
     * La copia anterior se conserva hasta que Room abre y valida la restaurada.
     * Si algo falla después de cerrar la base, se recupera la copia anterior.
     */
    suspend fun restaurar(origen: Uri, password: CharArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            mantenimiento.withLock {
                runCatching {
                val importado = File.createTempFile("contamovil-importado-", ".db", context.cacheDir)
                val cifrado = File.createTempFile("contamovil-importado-", ".cmbk", context.cacheDir)
                val actual = context.getDatabasePath(AppDatabase.NOMBRE)
                var preparado: File? = null
                var previo: File? = null
                var baseCerrada = false

                try {
                    try {
                        val directorioDb = actual.parentFile
                            ?: error("No se encontró la carpeta privada de la base de datos.")
                        val archivoPreparado = File.createTempFile(
                            "contamovil-restaurando-", ".db", directorioDb
                        )
                        preparado = archivoPreparado

                        context.contentResolver.openInputStream(origen)?.use { entrada ->
                            cifrado.outputStream().use { salida -> entrada.copyTo(salida) }
                        } ?: error("No se pudo leer el archivo seleccionado.")

                        // El contenido solo se instala después de autenticar y descifrar CMBK v2.
                        importado.delete()
                        val metadatos = cifradorRespaldos.decrypt(cifrado, importado, password)
                        check(importado.length() == metadatos.plaintextLength) {
                            "La longitud del respaldo descifrado no coincide con sus metadatos."
                        }
                        val versionArchivo = SQLiteDatabase.openDatabase(
                            importado.path, null, SQLiteDatabase.OPEN_READONLY
                        ).use { it.version }
                        check(versionArchivo == metadatos.schemaVersion) {
                            "La versión del esquema no coincide con los metadatos autenticados del respaldo."
                        }

                        // Validación previa: nunca se toca la base actual con un archivo inválido.
                        validar(importado)
                        check(actual.exists()) {
                            "No se encontró la base de datos actual para crear la copia de seguridad previa."
                        }

                        // Respaldo de rollback consistente, no una copia directa del archivo activo.
                        previo = File.createTempFile(
                            "contamovil-previo-restauracion-", ".db", context.filesDir
                        ).also {
                            it.delete()
                            crearCopiaConsistente(it)
                            validar(it)
                        }
                        importado.copyTo(archivoPreparado, overwrite = true)

                        // Marca persistente: si Android cierra el proceso durante el reemplazo,
                        // DatabaseModule recuperará esta copia antes de abrir Room.
                        marcarRollbackPendiente(checkNotNull(previo))

                        // Desde aquí cualquier error obliga a recuperar [previo].
                        db.close()
                        baseCerrada = true
                        eliminarArchivosAuxiliares(actual)
                        // rename(2) sustituye el archivo en una sola operación atómica
                        // porque ambos archivos están en el directorio privado de bases de datos.
                        Os.rename(archivoPreparado.path, actual.path)

                        // La instancia Hilt cerrada no se reutiliza. Una instancia Room
                        // temporal valida el esquema, las migraciones y la integridad real.
                        validarAperturaConRoom()

                        // Solo se elimina el rollback después de validar Room y limpiar la marca.
                        limpiarMarcaRollbackPendiente()
                        previo?.delete()
                    } catch (fallo: Throwable) {
                        var rollbackConfirmado = false
                        if (baseCerrada) {
                            try {
                                val copiaPrevia = previo
                                    ?: error("No existe una copia previa para recuperar los datos.")
                                check(copiaPrevia.exists()) { "La copia previa no está disponible." }
                                val directorioDb = actual.parentFile
                                    ?: error("No se encontró la carpeta privada para recuperar la base.")
                                val recuperacion = File.createTempFile(
                                    "contamovil-recuperacion-", ".db", directorioDb
                                )
                                try {
                                    copiaPrevia.copyTo(recuperacion, overwrite = true)
                                    eliminarArchivosAuxiliares(actual)
                                    // También el rollback se instala mediante reemplazo atómico.
                                    Os.rename(recuperacion.path, actual.path)
                                } finally {
                                    recuperacion.delete()
                                    eliminarArchivosAuxiliares(recuperacion)
                                }

                                // La recuperación solo se considera completada si una instancia
                                // Room independiente vuelve a abrir la base anterior.
                                validarAperturaConRoom()
                                limpiarMarcaRollbackPendiente()
                                copiaPrevia.delete()
                                rollbackConfirmado = true
                            } catch (errorRecuperacion: Throwable) {
                                fallo.addSuppressed(errorRecuperacion)
                                throw IllegalStateException(
                                    "La restauración falló y no se pudo confirmar la recuperación automática. " +
                                        "La copia anterior se conserva y se intentará recuperar al iniciar la app. Reinicia la aplicación.",
                                    fallo
                                )
                            }
                        }
                        if (rollbackConfirmado) {
                            throw IllegalStateException(
                                "La restauración no se completó. Los datos anteriores se recuperaron correctamente; " +
                                    "reinicia la aplicación.",
                                fallo
                            )
                        }
                        throw fallo
                    }
                } finally {
                    importado.delete()
                    eliminarArchivosAuxiliares(importado)
                    cifrado.delete()
                    preparado?.delete()
                    preparado?.let(::eliminarArchivosAuxiliares)
                    // Si el cierre no llegó a ocurrir, la base original sigue activa.
                    // Solo se borra el rollback si también se pudo retirar la marca persistente.
                    if (!baseCerrada) {
                        val marcaRetirada = runCatching {
                            prefs.edit().remove(PREF_RESTAURACION_PENDIENTE).commit()
                        }.getOrDefault(false)
                        if (marcaRetirada) previo?.delete()
                    }
                }
                    Unit
                }
            }
        } finally {
            password.fill('\\u0000')
        }
    }

    private fun marcarRollbackPendiente(archivo: File) {
        check(prefs.edit().putString(PREF_RESTAURACION_PENDIENTE, archivo.absolutePath).commit()) {
            "No se pudo proteger la copia anterior antes de restaurar."
        }
    }

    private fun limpiarMarcaRollbackPendiente() {
        check(prefs.edit().remove(PREF_RESTAURACION_PENDIENTE).commit()) {
            "No se pudo confirmar el cierre seguro de la restauración."
        }
    }

    /** Cierra la app y la vuelve a abrir, para cargar la base restaurada. */
    fun reiniciarApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(intent)
        }
        exitProcess(0)
    }

    /**
     * SQLite crea una instantánea aislada y consistente, incorporando correctamente
     * las páginas que puedan residir en WAL. Requiere SQLite 3.27.0 o posterior.
     */
    private fun crearCopiaConsistente(destino: File) {
        val base = db.openHelper.writableDatabase
        val versionSQLite = base.query("SELECT sqlite_version()").use { cursor ->
            check(cursor.moveToFirst()) { "No se pudo determinar la versión de SQLite." }
            cursor.getString(0)
        }
        check(versionSQLiteCumple(versionSQLite, 3, 27, 0)) {
            "La versión SQLite de este dispositivo ($versionSQLite) no permite crear una copia consistente de forma segura. " +
                "No se creó el respaldo para evitar generar un archivo incompleto."
        }

        destino.parentFile?.let { check(it.exists() || it.mkdirs()) { "No se pudo preparar la carpeta temporal." } }
        if (destino.exists() && !destino.delete()) {
            error("No se pudo preparar el archivo temporal de respaldo.")
        }
        val ruta = destino.canonicalPath.replace("'", "''")
        base.execSQL("VACUUM INTO '$ruta'")
        check(destino.isFile && destino.length() > 0L) { "SQLite no pudo completar la copia de seguridad." }
    }

    private fun versionSQLiteCumple(actual: String, mayor: Int, menor: Int, parche: Int): Boolean {
        val numeros = actual.split('.').map { parte -> parte.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val version = (0..2).map { numeros.getOrElse(it) { 0 } }
        val requerida = listOf(mayor, menor, parche)
        for (i in 0..2) {
            if (version[i] != requerida[i]) return version[i] > requerida[i]
        }
        return true
    }

    /** Valida una copia antes de permitir que sustituya la base instalada. */
    private fun validar(archivo: File) {
        check(archivo.isFile && archivo.length() >= 16L) {
            "El archivo no es un respaldo válido de ContaMovil."
        }
        val cabecera = ByteArray(16)
        val leidos = archivo.inputStream().use { entrada ->
            var total = 0
            while (total < cabecera.size) {
                val cantidad = entrada.read(cabecera, total, cabecera.size - total)
                if (cantidad < 0) break
                total += cantidad
            }
            total
        }
        check(leidos == 16 && String(cabecera, Charsets.US_ASCII) == "SQLite format 3\u0000") {
            "El archivo no es un respaldo SQLite válido de ContaMovil."
        }

        val bd = try {
            SQLiteDatabase.openDatabase(archivo.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: Exception) {
            throw IllegalArgumentException("No se pudo abrir el archivo SQLite del respaldo.", e)
        }
        try {
            val version = bd.version
            check(version in 1..AppDatabase.VERSION) {
                if (version > AppDatabase.VERSION) {
                    "El respaldo pertenece a una versión más nueva de ContaMovil. Actualiza la aplicación primero."
                } else {
                    "La versión de la base de datos no es válida."
                }
            }

            val tablas = mutableSetOf<String>()
            bd.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
                while (cursor.moveToNext()) tablas.add(cursor.getString(0))
            }
            check("room_master_table" in tablas) { "El archivo no contiene la identificación de esquema de Room." }

            val columnas = columnasRequeridas(version)
            for ((tabla, requeridas) in columnas) {
                check(tabla in tablas) { "El respaldo no contiene la tabla requerida '$tabla'." }
                val presentes = mutableSetOf<String>()
                bd.rawQuery("PRAGMA table_info(`$tabla`)", null).use { cursor ->
                    while (cursor.moveToNext()) presentes.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
                }
                val faltantes = requeridas - presentes
                check(faltantes.isEmpty()) {
                    "La tabla '$tabla' está incompleta. Faltan columnas: ${faltantes.joinToString()}"
                }
            }

            // Los esquemas 7, 8 y 9 tienen hashes oficiales conservados en el proyecto.
            val hashEsperado = HASH_ROOM_POR_VERSION[version]
            if (hashEsperado != null) {
                val hashReal = bd.rawQuery(
                    "SELECT identity_hash FROM room_master_table WHERE id = 42 LIMIT 1", null
                ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                check(hashReal == hashEsperado) {
                    "El esquema del respaldo no coincide con la versión $version de ContaMovil."
                }
            }

            comprobarIntegridadSQLite(bd)
            comprobarClavesForaneas(bd)
        } finally {
            bd.close()
        }
    }

    /**
     * Abre la base instalada con una instancia Room temporal y las mismas migraciones
     * que utiliza el módulo de base de datos. La instancia Hilt principal permanece
     * cerrada y la aplicación se reinicia después de restaurar.
     */
    private fun validarAperturaConRoom() {
        val verificador = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NOMBRE)
            .addMigrations(
                MIGRACION_1_2, MIGRACION_2_3, MIGRACION_3_4, MIGRACION_4_5, MIGRACION_5_6,
                MIGRACION_6_7, MIGRACION_7_8, MIGRACION_8_9
            )
            .build()
        try {
            validarBaseAbierta(verificador.openHelper.writableDatabase)
        } finally {
            verificador.close()
        }
    }

    /** Después de abrir, Room ya validó el esquema y aplicó las migraciones necesarias. */
    private fun validarBaseAbierta(base: androidx.sqlite.db.SupportSQLiteDatabase) {
        check(base.version == AppDatabase.VERSION) {
            "Room no pudo llevar la base restaurada a la versión ${AppDatabase.VERSION}."
        }
        val integridad = base.query("PRAGMA integrity_check").use { cursor ->
            val resultados = mutableListOf<String>()
            while (cursor.moveToNext()) resultados.add(cursor.getString(0))
            resultados
        }
        check(integridad == listOf("ok")) { "La base restaurada no superó la comprobación de integridad SQLite." }

        val clavesForaneas = base.query("PRAGMA foreign_key_check").use { cursor -> cursor.moveToFirst() }
        check(!clavesForaneas) { "La base restaurada contiene referencias contables inválidas." }
    }

    private fun comprobarIntegridadSQLite(bd: SQLiteDatabase) {
        val resultados = mutableListOf<String>()
        bd.rawQuery("PRAGMA integrity_check", null).use { cursor ->
            while (cursor.moveToNext()) resultados.add(cursor.getString(0))
        }
        check(resultados == listOf("ok")) { "El respaldo está dañado o incompleto." }
    }

    private fun comprobarClavesForaneas(bd: SQLiteDatabase) {
        val tieneErrores = bd.rawQuery("PRAGMA foreign_key_check", null).use { cursor -> cursor.moveToFirst() }
        check(!tieneErrores) { "El respaldo contiene referencias entre tablas que no son válidas." }
    }

    private fun columnasRequeridas(version: Int): Map<String, Set<String>> {
        val requeridas = linkedMapOf(
            "cuentas" to setOf(
                "id", "codigo", "nombre", "tipo", "naturaleza", "nivel", "cuentaPadreId",
                "aceptaMovimientos", "activa"
            )
        )
        if (version >= 2) {
            requeridas["comprobantes"] = setOf("id", "numero", "fecha", "concepto", "creadoEn")
            requeridas["asientos"] = setOf("id", "comprobanteId", "cuentaId", "debito", "credito", "descripcion")
        }
        if (version >= 3) requeridas["cuentas"] = requeridas.getValue("cuentas") + "codigoHasta"
        if (version >= 4) {
            requeridas["normas"] = setOf(
                "id", "codigo", "numero", "anio", "organismo", "titulo", "gaceta", "identificador",
                "fechaFirma", "fechaPublicacion", "fechaVigencia", "instrumento", "estado",
                "derogadaPorCodigo", "verificacion", "observaciones"
            )
            requeridas["cuenta_versiones"] = setOf(
                "id", "cuentaCodigo", "variante", "denominacion", "naturaleza", "grupo", "subgrupo",
                "usoContenido", "funcionamientoDebitos", "funcionamientoCreditos", "normaOrigenCodigo",
                "vigenteDesde", "vigenteHasta", "estadoNormativo", "observaciones"
            )
            requeridas["cambios_normativos"] = setOf(
                "id", "cuentaCodigo", "normaCodigo", "tipoCambio", "valorAnterior", "valorNuevo",
                "estado", "observaciones"
            )
        }
        if (version >= 5) {
            requeridas["perfil_entidad"] = setOf("id", "tipoEntidad", "actualizadoEn")
        }
        if (version >= 6) {
            requeridas["normas_revisiones"] = setOf(
                "id", "clave", "tabla", "registro", "campo", "valorAnterior", "valorNuevo",
                "motivo", "fuente", "aplicadoEn"
            )
        }
        if (version >= 7) requeridas["comprobantes"] = requeridas.getValue("comprobantes") + "modificadoEn"
        if (version >= 8) {
            requeridas["perfil_entidad"] = requeridas.getValue("perfil_entidad") + setOf(
                "nombreNegocio", "direccion", "titularidad", "formaJuridica", "tamano", "organismo",
                "actividadPrincipal", "regimenContable", "nomencladorId", "variantePatrimonial",
                "estadoValidacion", "logo"
            )
        }
        if (version >= 9) {
            requeridas["comprobantes"] = requeridas.getValue("comprobantes") + setOf("anuladoEn", "motivoAnulacion")
        }
        return requeridas
    }

    private fun eliminarArchivosAuxiliares(archivo: File) {
        File(archivo.path + "-wal").delete()
        File(archivo.path + "-shm").delete()
        File(archivo.path + "-journal").delete()
    }

    companion object {
        private const val PREF_RESTAURACION_PENDIENTE = "restauracion_previa_pendiente"

        private val HASH_ROOM_POR_VERSION = mapOf(
            7 to "47e8e9926842efde00323076d55bf44c",
            8 to "57c4e874b3e8dc263f7c779cb7576a82",
            9 to "54cec7f594ef6741bb7e5ffa05fd0bd7"
        )

        /**
         * Recupera la copia anterior si Android terminó el proceso durante una restauración.
         * Se ejecuta antes de construir Room, cuando ningún objeto mantiene abierta la BD.
         */
        fun recuperarRestauracionPendiente(context: Context) {
            val prefs = context.getSharedPreferences("respaldo", Context.MODE_PRIVATE)
            val ruta = prefs.getString(PREF_RESTAURACION_PENDIENTE, null) ?: return
            val respaldo = File(ruta)
            val carpetaPrivada = context.filesDir.canonicalPath + File.separator
            check(respaldo.canonicalPath.startsWith(carpetaPrivada)) {
                "La ruta de recuperación del respaldo no es válida."
            }
            check(respaldo.isFile && respaldo.length() > 0L) {
                "No se encontró la copia anterior necesaria para recuperar la base de datos."
            }
            val baseRespaldo = SQLiteDatabase.openDatabase(
                respaldo.path, null, SQLiteDatabase.OPEN_READONLY
            )
            try {
                check(baseRespaldo.version in 1..AppDatabase.VERSION) {
                    "La copia anterior de recuperación tiene una versión no admitida."
                }
                val integridad = baseRespaldo.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    val resultados = mutableListOf<String>()
                    while (cursor.moveToNext()) resultados.add(cursor.getString(0))
                    resultados
                }
                check(integridad == listOf("ok")) {
                    "La copia anterior de recuperación no superó la comprobación de integridad."
                }
                val clavesForaneas = baseRespaldo.rawQuery("PRAGMA foreign_key_check", null)
                    .use { cursor -> cursor.moveToFirst() }
                check(!clavesForaneas) {
                    "La copia anterior de recuperación contiene referencias inválidas."
                }
            } finally {
                baseRespaldo.close()
            }

            val baseActual = context.getDatabasePath(AppDatabase.NOMBRE)
            val directorioDb = baseActual.parentFile
                ?: error("No se encontró la carpeta privada de la base de datos.")
            val temporal = File.createTempFile("contamovil-recuperacion-inicial-", ".db", directorioDb)
            try {
                respaldo.copyTo(temporal, overwrite = true)
                File(baseActual.path + "-wal").delete()
                File(baseActual.path + "-shm").delete()
                File(baseActual.path + "-journal").delete()
                Os.rename(temporal.path, baseActual.path)
                check(prefs.edit().remove(PREF_RESTAURACION_PENDIENTE).commit()) {
                    "No se pudo confirmar la recuperación de la base de datos."
                }
                respaldo.delete()
            } finally {
                temporal.delete()
                File(temporal.path + "-wal").delete()
                File(temporal.path + "-shm").delete()
                File(temporal.path + "-journal").delete()
            }
        }
    }
}
