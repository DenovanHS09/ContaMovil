package com.contamovil.core.database.security

import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Properties

/**
 * Ejecuta el reemplazo de archivos de una migración SQLite -> SQLCipher.
 *
 * Esta clase no abre bases de datos ni valida claves: el llamador debe cerrar
 * todos los handles, validar el staging y validar Room/SQLCipher antes de
 * confirmar. Los archivos activo, staging y rollback deben estar en el mismo
 * directorio privado para que cada rename sea atómico.
 *
 * El rollback se conserva hasta [commit]. Si el proceso se interrumpe, [recover]
 * restaura el original salvo que el marcador durable indique COMMITTED.
 */
class DatabaseMigrationTransaction(
    private val directory: File,
    private val checkpoint: (DatabaseMigrationCheckpoint) -> Unit = {}
) {
    private val marker = File(directory, MARKER_NAME)
    private val markerTemporary = File(directory, MARKER_TEMP_NAME)

    /**
     * Indica si existen artefactos que requieren recuperación.
     *
     * La consulta es estrictamente read-only: considera tanto el marcador durable
     * como su temporal. Un temporal aislado o un marcador dañado también cuentan
     * como pendientes; [recover] realizará después la validación y fallará cerrado
     * si el estado no permite una recuperación segura.
     */
    fun hasPendingRecoveryArtifacts(): Boolean =
        marker.exists() ||
            markerTemporary.exists() ||
            directory.listFiles()?.any { it.isFile && it.name.endsWith(BACKUP_SUFFIX) } == true

    /** Mueve el original a rollback e instala el staging, sin retirar rollback. */
    @Throws(IOException::class)
    fun beginSwap(active: File, staging: File) {
        val paths = validatePaths(active, staging)
        if (!directory.isDirectory) {
            throw IOException("El directorio de la base de datos no existe.")
        }
        if (!paths.active.isFile || paths.active.length() == 0L) {
            throw IOException("La base activa no existe o está vacía.")
        }
        if (!paths.staging.isFile || paths.staging.length() == 0L) {
            throw IOException("El staging no existe o está vacío.")
        }
        ensureNoSidecars(paths.active)
        ensureNoSidecars(paths.staging)
        if (paths.backup.exists()) {
            throw IOException("Ya existe una copia rollback de una migración anterior.")
        }
        if (marker.exists() || markerTemporary.exists()) {
            throw IOException("Existe una transacción anterior pendiente de recuperación.")
        }

        var record = Record(
            state = State.PREPARED,
            active = paths.active,
            staging = paths.staging,
            backup = paths.backup
        )
        writeRecord(record)
        checkpoint(DatabaseMigrationCheckpoint.MARKER_PREPARED)

        rename(paths.active, paths.backup)
        checkpoint(DatabaseMigrationCheckpoint.ORIGINAL_MOVED_TO_ROLLBACK)

        record = record.copy(state = State.BACKUP_CREATED)
        writeRecord(record)
        checkpoint(DatabaseMigrationCheckpoint.BACKUP_STATE_RECORDED)

        rename(paths.staging, paths.active)
        checkpoint(DatabaseMigrationCheckpoint.STAGING_MOVED_TO_ACTIVE)

        record = record.copy(state = State.STAGING_INSTALLED)
        writeRecord(record)
        checkpoint(DatabaseMigrationCheckpoint.STAGING_INSTALLED)
    }

    /**
     * Confirma la migración después de que el llamador haya abierto y validado
     * la base instalada. COMMITTED se escribe durablemente antes de borrar rollback.
     */
    @Throws(IOException::class)
    fun commit(active: File) {
        val record = readRecord()
            ?: throw IOException("No existe una migración pendiente de confirmar.")
        val canonicalActive = active.canonicalFile
        if (record.active != canonicalActive) {
            throw IOException("La base activa no coincide con la transacción pendiente.")
        }
        if (record.state != State.STAGING_INSTALLED ||
            !record.active.isFile ||
            !record.backup.isFile ||
            record.staging.exists()
        ) {
            throw IOException("La transacción no está en un estado válido para confirmar.")
        }

        writeRecord(record.copy(state = State.COMMITTED))
        checkpoint(DatabaseMigrationCheckpoint.COMMIT_RECORDED)
        finishCommitted(record)
    }

    /**
     * Recupera una transacción interrumpida. Si no hay marcador, no modifica nada.
     * Un marcador incompleto o inconsistente provoca fallo cerrado.
     */
    @Throws(IOException::class)
    fun recover(): DatabaseMigrationRecovery {
        if (!marker.exists()) {
            if (markerTemporary.exists()) {
                throw IOException(
                    "Hay un marcador temporal sin registro durable; se requiere diagnóstico."
                )
            }
            return DatabaseMigrationRecovery.NO_PENDING_TRANSACTION
        }

        val record = readRecord()
            ?: throw IOException("El marcador de migración no se pudo leer.")
        // Si una actualización del marcador quedó en el temporal, la operación
        // protegida por el estado anterior no llegó a ejecutarse. El estado durable
        // anterior es suficiente para recuperar de forma conservadora.
        deleteIfExists(markerTemporary)
        return when (record.state) {
            State.PREPARED -> {
                when {
                    record.backup.exists() && !record.active.exists() -> {
                        rollback(record)
                        DatabaseMigrationRecovery.ROLLED_BACK
                    }
                    record.active.exists() && !record.backup.exists() -> {
                        finishUnstarted(record)
                        DatabaseMigrationRecovery.ROLLED_BACK
                    }
                    else -> throw IOException(
                        "El estado PREPARED contiene archivos incompatibles; se conservan para diagnóstico."
                    )
                }
            }
            State.BACKUP_CREATED,
            State.STAGING_INSTALLED,
            State.ROLLBACK_PENDING -> {
                rollback(record)
                DatabaseMigrationRecovery.ROLLED_BACK
            }
            State.COMMITTED -> {
                if (!record.active.isFile) {
                    throw IOException(
                        "La transacción figura como confirmada, pero la base activa no existe."
                    )
                }
                finishCommitted(record)
                DatabaseMigrationRecovery.COMMIT_FINALIZED
            }
        }
    }

    private fun rollback(original: Record) {
        val pending = original.copy(state = State.ROLLBACK_PENDING)
        if (original.state != State.ROLLBACK_PENDING) {
            writeRecord(pending)
            checkpoint(DatabaseMigrationCheckpoint.ROLLBACK_RECORDED)
        }

        if (pending.backup.exists()) {
            if (pending.active.exists()) {
                if (pending.staging.exists()) {
                    throw IOException(
                        "Hay activo, staging y rollback simultáneamente; no se modifica ningún archivo."
                    )
                }
                rename(pending.active, pending.staging)
                checkpoint(DatabaseMigrationCheckpoint.ACTIVE_MOVED_BACK_TO_STAGING)
            }
            rename(pending.backup, pending.active)
            checkpoint(DatabaseMigrationCheckpoint.ROLLBACK_RESTORED)
        } else if (!pending.active.exists()) {
            throw IOException(
                "No existe ni la copia rollback ni una base activa recuperada."
            )
        }

        deleteIfExists(pending.staging)
        clearMarker()
    }

    private fun finishUnstarted(record: Record) {
        // PREPARED durable y sin backup significa que el rename del original no ocurrió.
        deleteIfExists(record.staging)
        clearMarker()
    }

    private fun finishCommitted(record: Record) {
        deleteIfExists(record.backup)
        deleteIfExists(record.staging)
        clearMarker()
    }

    private fun validatePaths(active: File, staging: File): Paths {
        val canonicalDirectory = directory.canonicalFile
        val canonicalActive = active.canonicalFile
        val canonicalStaging = staging.canonicalFile
        val activeParent = canonicalActive.parentFile
        val stagingParent = canonicalStaging.parentFile

        if (activeParent != canonicalDirectory ||
            stagingParent != canonicalDirectory ||
            canonicalActive == canonicalStaging
        ) {
            throw IOException(
                "Activo y staging deben ser archivos distintos dentro del directorio de la base."
            )
        }

        val backup = File(
            canonicalDirectory,
            canonicalActive.name + BACKUP_SUFFIX
        ).canonicalFile
        if (backup == canonicalActive || backup == canonicalStaging) {
            throw IOException("La ruta de rollback no es válida.")
        }
        return Paths(canonicalActive, canonicalStaging, backup)
    }

    private fun readRecord(): Record? {
        if (!marker.isFile) return null
        val properties = Properties()
        try {
            marker.inputStream().use { properties.load(it) }
            if (properties.getProperty("format") != FORMAT_VERSION) {
                throw IOException("Versión del marcador de migración no compatible.")
            }
            val state = State.valueOf(
                properties.getProperty("state")
                    ?: throw IOException("El marcador no contiene estado.")
            )
            val active = File(
                properties.getProperty("active")
                    ?: throw IOException("El marcador no contiene ruta activa.")
            ).canonicalFile
            val staging = File(
                properties.getProperty("staging")
                    ?: throw IOException("El marcador no contiene ruta staging.")
            ).canonicalFile
            val backup = File(
                properties.getProperty("backup")
                    ?: throw IOException("El marcador no contiene ruta rollback.")
            ).canonicalFile
            val canonicalDirectory = directory.canonicalFile
            if (active.parentFile != canonicalDirectory ||
                staging.parentFile != canonicalDirectory ||
                backup.parentFile != canonicalDirectory ||
                backup.name != active.name + BACKUP_SUFFIX ||
                active == staging || active == backup || staging == backup
            ) {
                throw IOException("Las rutas del marcador no pertenecen a la transacción esperada.")
            }
            return Record(state, active, staging, backup)
        } catch (exception: IOException) {
            throw exception
        } catch (exception: Exception) {
            throw IOException("El marcador de migración está dañado.", exception)
        }
    }

    private fun writeRecord(record: Record) {
        if (markerTemporary.exists()) {
            throw IOException("Existe un marcador temporal anterior sin resolver.")
        }
        val properties = Properties().apply {
            setProperty("format", FORMAT_VERSION)
            setProperty("state", record.state.name)
            setProperty("active", record.active.absolutePath)
            setProperty("staging", record.staging.absolutePath)
            setProperty("backup", record.backup.absolutePath)
        }
        if (!markerTemporary.createNewFile()) {
            throw IOException("No se pudo crear el marcador temporal.")
        }
        try {
            FileOutputStream(markerTemporary, false).use { output ->
                properties.store(output, "ContaMovil SQLCipher migration transaction")
                output.fd.sync()
            }
            Os.rename(markerTemporary.absolutePath, marker.absolutePath)
            syncDirectory()
        } catch (exception: Exception) {
            throw IOException("No se pudo persistir el estado de la migración.", exception)
        }
    }

    private fun clearMarker() {
        deleteIfExists(markerTemporary)
        deleteIfExists(marker)
        syncDirectory()
    }

    private fun ensureNoSidecars(file: File) {
        for (suffix in SIDECAR_SUFFIXES) {
            if (File(file.absolutePath + suffix).exists()) {
                throw IOException(
                    "Hay archivos auxiliares SQLite/SQLCipher junto a ${file.name}; cierre y limpie los handles antes del swap."
                )
            }
        }
    }

    private fun rename(source: File, destination: File) {
        if (!source.exists() || destination.exists()) {
            throw IOException("No se puede realizar el reemplazo atómico solicitado.")
        }
        try {
            Os.rename(source.absolutePath, destination.absolutePath)
            syncDirectory()
        } catch (exception: Exception) {
            throw IOException("Falló el rename atómico de ${source.name}.", exception)
        }
    }

    private fun deleteIfExists(file: File) {
        if (file.exists() && !file.delete()) {
            throw IOException("No se pudo retirar el archivo ${file.name}.")
        }
        syncDirectory()
    }

    private fun syncDirectory() {
        var descriptor: java.io.FileDescriptor? = null
        try {
            descriptor = Os.open(
                directory.absolutePath,
                OsConstants.O_RDONLY,
                0
            )
            Os.fsync(descriptor)
        } catch (exception: Exception) {
            throw IOException("No se pudo sincronizar el directorio de la transacción.", exception)
        } finally {
            if (descriptor != null) runCatching { Os.close(descriptor) }
        }
    }

    private data class Paths(
        val active: File,
        val staging: File,
        val backup: File
    )

    private data class Record(
        val state: State,
        val active: File,
        val staging: File,
        val backup: File
    )

    private enum class State {
        PREPARED,
        BACKUP_CREATED,
        STAGING_INSTALLED,
        ROLLBACK_PENDING,
        COMMITTED
    }

    companion object {
        private const val FORMAT_VERSION = "1"
        private const val MARKER_NAME = "contamovil-sqlcipher-migration-v1.properties"
        private const val MARKER_TEMP_NAME = "contamovil-sqlcipher-migration-v1.properties.tmp"
        private const val BACKUP_SUFFIX = ".sqlcipher-rollback"
        private val SIDECAR_SUFFIXES = listOf("-wal", "-shm", "-journal")
    }
}

enum class DatabaseMigrationCheckpoint {
    MARKER_PREPARED,
    ORIGINAL_MOVED_TO_ROLLBACK,
    BACKUP_STATE_RECORDED,
    STAGING_MOVED_TO_ACTIVE,
    STAGING_INSTALLED,
    COMMIT_RECORDED,
    ROLLBACK_RECORDED,
    ACTIVE_MOVED_BACK_TO_STAGING,
    ROLLBACK_RESTORED
}

enum class DatabaseMigrationRecovery {
    NO_PENDING_TRANSACTION,
    ROLLED_BACK,
    COMMIT_FINALIZED
}
