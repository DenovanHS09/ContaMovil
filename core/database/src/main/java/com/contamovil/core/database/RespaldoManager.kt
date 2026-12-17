package com.contamovil.core.database

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.system.Os
import com.contamovil.core.database.security.DatabaseEncryptionMigrator
import com.contamovil.core.database.security.DatabaseKeyManager
import com.contamovil.core.database.security.PortableBackupExporter
import com.contamovil.core.database.security.PortableBackupImporter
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
 * Los respaldos portátiles se generan desde SQLCipher mediante sqlcipher_export
 * y se cifran en formato CMBK v2. La restauración importa a un staging SQLCipher,
 * conserva un rollback cifrado y solo sustituye la base tras cerrar Room.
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

    /** Momento (ms) del último respaldo creado, o 0 si no hay ninguno. */
    fun ultimoRespaldo(): Long = prefs.getLong("ultimo", 0L)

    fun baseAbierta(): Boolean = db.isOpen

    /** Exporta la base SQLCipher activa a un respaldo portátil CMBK v2. */
    suspend fun exportar(destino: Uri, password: CharArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            mantenimiento.withLock {
                runCatching {
                    val databaseKey = DatabaseKeyManager(context).readDatabaseKey()
                        ?: error("No se pudo recuperar la clave local de la base de datos.")
                    try {
                        val active = context.getDatabasePath(AppDatabase.NOMBRE)
                        val portableFile = File.createTempFile(
                            "contamovil-respaldo-portatil-", ".cmbk", context.cacheDir
                        )
                        try {
                            check(portableFile.delete()) { "No se pudo preparar el archivo temporal CMBK." }
                            PortableBackupExporter(context).exportBackup(
                                source = active,
                                destination = portableFile,
                                password = password,
                                databaseKey = databaseKey,
                                expectedVersion = AppDatabase.VERSION
                            )

                            val expectedLength = portableFile.length()
                            check(expectedLength > 0L) {
                                "El respaldo portátil quedó vacío."
                            }
                            val copied = context.contentResolver.openOutputStream(destino, "wt")?.use { output ->
                                portableFile.inputStream().use { input -> input.copyTo(output) }
                            } ?: error("No se pudo abrir el archivo de destino.")
                            check(copied == expectedLength) {
                                "La copia quedó incompleta. Comprueba el espacio disponible e inténtalo de nuevo."
                            }
                            prefs.edit().putLong("ultimo", System.currentTimeMillis()).apply()
                        } finally {
                            portableFile.delete()
                        }
                    } finally {
                        databaseKey.fill(0)
                    }
                }
            }
        } finally {
            password.fill('\u0000')
        }
    }

    /**
     * Importa CMBK como SQLCipher y sustituye la base mediante renombrado atómico.
     * La copia previa también se conserva cifrada hasta validar Room con la base nueva.
     */
    suspend fun restaurar(origen: Uri, password: CharArray): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            mantenimiento.withLock {
                runCatching {
                    val actual = context.getDatabasePath(AppDatabase.NOMBRE)
                    val databaseKey = DatabaseKeyManager(context).readDatabaseKey()
                        ?: error("No se pudo recuperar la clave local para restaurar el respaldo.")
                    var portableFile: File? = null
                    var prepared: File? = null
                    var previous: File? = null
                    var baseCerrada = false
                    var rollbackMarked = false

                    try {
                        val databaseDirectory = actual.parentFile
                            ?: error("No se encontró la carpeta privada de la base de datos.")
                        portableFile = File.createTempFile(
                            "contamovil-importacion-portatil-", ".cmbk", context.cacheDir
                        )
                        prepared = File.createTempFile(
                            "contamovil-restaurando-cifrado-", ".db", databaseDirectory
                        ).also { it.delete() }
                        previous = File.createTempFile(
                            "contamovil-previo-cifrado-", ".db", context.filesDir
                        ).also { it.delete() }

                        context.contentResolver.openInputStream(origen)?.use { input ->
                            checkNotNull(portableFile).outputStream().use { output -> input.copyTo(output) }
                        } ?: error("No se pudo leer el archivo seleccionado.")

                        val metadata = PortableBackupImporter(context).importBackup(
                            source = checkNotNull(portableFile),
                            destination = checkNotNull(prepared),
                            password = password,
                            databaseKey = databaseKey,
                            maxSupportedSchemaVersion = AppDatabase.VERSION
                        )
                        check(metadata.schemaVersion in 1..AppDatabase.VERSION) {
                            "El respaldo pertenece a una versión no compatible de ContaMovil."
                        }
                        check(actual.isFile && actual.length() > 0L) {
                            "No se encontró la base actual para crear la copia de seguridad previa."
                        }

                        createEncryptedRollbackSnapshot(
                            source = actual,
                            destination = checkNotNull(previous),
                            databaseKey = databaseKey
                        )
                        marcarRollbackPendiente(checkNotNull(previous))
                        rollbackMarked = true

                        // No se sustituye la base mientras la instancia Hilt la mantiene abierta.
                        db.close()
                        baseCerrada = true
                        Os.rename(checkNotNull(prepared).absolutePath, actual.absolutePath)

                        // El proveedor ejecuta las migraciones Room necesarias y valida SQLCipher.
                        validarAperturaConRoom()
                        limpiarMarcaRollbackPendiente()
                        rollbackMarked = false
                        checkNotNull(previous).delete()
                    } catch (failure: Throwable) {
                        if (baseCerrada) {
                            try {
                                val rollbackFile = checkNotNull(previous) {
                                    "La copia cifrada anterior no está disponible."
                                }
                                check(rollbackFile.isFile && rollbackFile.length() > 0L) {
                                    "La copia cifrada anterior no está disponible."
                                }
                                installDatabaseAtomically(rollbackFile, actual)
                                validarAperturaConRoom()
                                if (rollbackMarked) {
                                    limpiarMarcaRollbackPendiente()
                                    rollbackMarked = false
                                }
                                rollbackFile.delete()
                            } catch (rollbackFailure: Throwable) {
                                failure.addSuppressed(rollbackFailure)
                                throw IllegalStateException(
                                    "La restauración falló y no se pudo confirmar la recuperación automática. " +
                                        "La copia cifrada anterior se conserva; reinicia la aplicación para reintentar.",
                                    failure
                                )
                            }
                            throw IllegalStateException(
                                "La restauración no se completó. Los datos anteriores se recuperaron correctamente; " +
                                    "reinicia la aplicación.",
                                failure
                            )
                        }
                        throw failure
                    } finally {
                        databaseKey.fill(0)
                        portableFile?.delete()
                        prepared?.let {
                            it.delete()
                            eliminarArchivosAuxiliares(it)
                        }
                        // Si no se cerró Room, la base activa no se sustituyó.
                        if (!baseCerrada) {
                            if (rollbackMarked) {
                                runCatching { limpiarMarcaRollbackPendiente() }
                            }
                            previous?.delete()
                        }
                    }
                    Unit
                }
            }
        } finally {
            password.fill('\u0000')
        }
    }

    /**
     * Construye el rollback mediante una copia SQLCipher → SQLCipher.
     * Nunca crea una base SQLite temporal sin cifrar.
     */
    private fun createEncryptedRollbackSnapshot(
        source: File,
        destination: File,
        databaseKey: ByteArray
    ) {
        DatabaseEncryptionMigrator().copyEncrypted(
            source = source,
            destination = destination,
            databaseKey = databaseKey,
            expectedVersion = AppDatabase.VERSION
        )
    }

    private fun installDatabaseAtomically(source: File, destination: File) {
        val directory = destination.parentFile
            ?: error("No se encontró la carpeta privada de la base de datos.")
        val temporary = File.createTempFile(
            "contamovil-recuperacion-cifrada-", ".db", directory
        )
        try {
            source.copyTo(temporary, overwrite = true)
            eliminarArchivosAuxiliares(destination)
            Os.rename(temporary.absolutePath, destination.absolutePath)
        } finally {
            temporary.delete()
            eliminarArchivosAuxiliares(temporary)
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
        val verifier = com.contamovil.core.database.di.DatabaseStartupRoomProvider(context).open()
        try {
            validarBaseAbierta(verifier.openHelper.writableDatabase)
        } finally {
            verifier.close()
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
        if (version >= 10) {
            requeridas["productos"] = setOf(
                "id", "codigo", "nombre", "descripcion", "unidadMedida",
                "permiteFraccion", "activo", "creadoEn", "actualizadoEn"
            )
            requeridas["almacenes"] = setOf(
                "id", "codigo", "nombre", "descripcion", "ubicacion",
                "activo", "creadoEn", "actualizadoEn"
            )
            requeridas["existencias"] = setOf(
                "id", "productoId", "almacenId", "cantidadMilli", "minimoMilli",
                "costoPromedioCentavos", "actualizadoEn"
            )
            requeridas["clientes_inventario"] = setOf(
                "id", "identificacion", "nombre", "telefono", "correo",
                "direccion", "observaciones", "activo", "creadoEn", "actualizadoEn"
            )
            requeridas["listas_precios"] = setOf(
                "id", "codigo", "nombre", "descripcion", "moneda",
                "activaDesde", "activaHasta", "activo", "creadoEn"
            )
            requeridas["precios_productos"] = setOf(
                "id", "listaPrecioId", "productoId", "precioCentavos",
                "costoReferenciaCentavos", "vigenteDesde", "vigenteHasta", "creadoEn"
            )
            requeridas["movimientos_inventario"] = setOf(
                "id", "numero", "tipo", "fecha", "almacenOrigenId", "almacenDestinoId",
                "clienteId", "comprobanteId", "referencia", "observaciones", "creadoEn"
            )
            requeridas["detalles_movimiento_inventario"] = setOf(
                "id", "movimientoId", "productoId", "cantidadMilli",
                "costoUnitarioCentavos", "precioUnitarioCentavos"
            )
        }
        if (version >= 13) {
            requeridas["productos"] = requeridas.getValue("productos") + "cuentaContableId"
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
            val route = prefs.getString(PREF_RESTAURACION_PENDIENTE, null) ?: return
            val backup = File(route)
            val privateDirectory = context.filesDir.canonicalPath + File.separator
            check(backup.canonicalPath.startsWith(privateDirectory)) {
                "La ruta de recuperación del respaldo no es válida."
            }
            check(backup.isFile && backup.length() > 0L) {
                "No se encontró la copia anterior necesaria para recuperar la base de datos."
            }

            // Compatibilidad de recuperación: instalaciones anteriores guardaban
            // el rollback como SQLite; los nuevos rollbacks son SQLCipher.
            val sqliteHeader = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
            val actualHeader = ByteArray(sqliteHeader.size)
            backup.inputStream().use { input ->
                check(input.read(actualHeader) == actualHeader.size) {
                    "No se pudo identificar el formato de la copia anterior."
                }
            }

            if (actualHeader.contentEquals(sqliteHeader)) {
                val plaintextBackup = SQLiteDatabase.openDatabase(
                    backup.path, null, SQLiteDatabase.OPEN_READONLY
                )
                try {
                    check(plaintextBackup.version in 1..AppDatabase.VERSION) {
                        "La copia anterior de recuperación tiene una versión no admitida."
                    }
                    val integrity = plaintextBackup.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                        val results = mutableListOf<String>()
                        while (cursor.moveToNext()) results.add(cursor.getString(0))
                        results
                    }
                    check(integrity == listOf("ok")) {
                        "La copia anterior de recuperación no superó la comprobación de integridad."
                    }
                    val foreignKeyErrors = plaintextBackup.rawQuery("PRAGMA foreign_key_check", null)
                        .use { cursor -> cursor.moveToFirst() }
                    check(!foreignKeyErrors) {
                        "La copia anterior de recuperación contiene referencias inválidas."
                    }
                } finally {
                    plaintextBackup.close()
                }
            } else {
                val databaseKey = DatabaseKeyManager(context).readDatabaseKey()
                    ?: error("No se pudo recuperar la clave local para validar el rollback SQLCipher.")
                try {
                    DatabaseEncryptionMigrator().validateEncrypted(
                        file = backup,
                        databaseKey = databaseKey,
                        expectedVersion = AppDatabase.VERSION
                    )
                } finally {
                    databaseKey.fill(0)
                }
            }

            val active = context.getDatabasePath(AppDatabase.NOMBRE)
            val databaseDirectory = active.parentFile
                ?: error("No se encontró la carpeta privada de la base de datos.")
            val temporary = File.createTempFile(
                "contamovil-recuperacion-inicial-", ".db", databaseDirectory
            )
            try {
                backup.copyTo(temporary, overwrite = true)
                listOf("-wal", "-shm", "-journal").forEach { suffix ->
                    File(active.absolutePath + suffix).delete()
                }
                Os.rename(temporary.absolutePath, active.absolutePath)

                // Valida con el mismo proveedor de producción. Si falla, la marca
                // y la copia previa permanecen para repetir la recuperación.
                val recoveredDatabase =
                    com.contamovil.core.database.di.DatabaseStartupRoomProvider(context).open()
                recoveredDatabase.close()

                check(prefs.edit().remove(PREF_RESTAURACION_PENDIENTE).commit()) {
                    "No se pudo confirmar la recuperación de la base de datos."
                }
                backup.delete()
            } finally {
                temporary.delete()
                listOf("-wal", "-shm", "-journal").forEach { suffix ->
                    File(temporary.absolutePath + suffix).delete()
                }
            }
        }
    }
}
