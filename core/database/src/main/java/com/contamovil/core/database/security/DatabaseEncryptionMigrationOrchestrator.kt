package com.contamovil.core.database.security

import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase

/**
 * Coordina una conversión SQLite -> SQLCipher sin conectarse al arranque de Room.
 *
 * El llamador debe garantizar que no hay conexiones abiertas a [active] y debe
 * proporcionar una clave local ya recuperada de forma segura. Esta clase no
 * crea, recupera ni persiste claves y no integra SQLCipher con Room.
 */
class DatabaseEncryptionMigrationOrchestrator(
    private val migrator: DatabaseEncryptionMigrator = DatabaseEncryptionMigrator(),
    private val transactionFactory: (File) -> DatabaseMigrationTransaction = {
        directory -> DatabaseMigrationTransaction(directory)
    }
) {

    /**
     * Convierte e instala la base cifrada. El archivo original se conserva
     * mediante rollback hasta validar nuevamente el archivo instalado.
     *
     * Si ocurre un error después de comenzar el swap, intenta recuperar la
     * transacción. Si el marcador ya registró COMMITTED, finaliza la limpieza
     * y considera la operación completada.
     */
    @Throws(IOException::class)
    fun migrate(
        active: File,
        databaseKey: ByteArray,
        expectedVersion: Int = DATABASE_VERSION
    ) {
        require(databaseKey.size == KEY_SIZE_BYTES) {
            "La clave de base de datos debe tener 256 bits."
        }
        require(expectedVersion > 0) {
            "La versión de la base de datos no es válida."
        }

        val key = databaseKey.copyOf()
        var stagingCreated = false
        var swapAttempted = false
        var transaction: DatabaseMigrationTransaction? = null
        var staging: File? = null

        try {
            val canonicalActive = active.canonicalFile
            val directory = canonicalActive.parentFile
                ?: throw IOException("La base activa no tiene un directorio válido.")

            if (!directory.isDirectory ||
                !canonicalActive.isFile ||
                canonicalActive.length() == 0L
            ) {
                throw IOException("La base activa no existe, está vacía o no tiene un directorio válido.")
            }

            val pendingTransaction = transactionFactory(directory)
            transaction = pendingTransaction

            when (pendingTransaction.recover()) {
                DatabaseMigrationRecovery.NO_PENDING_TRANSACTION,
                DatabaseMigrationRecovery.ROLLED_BACK -> Unit

                DatabaseMigrationRecovery.COMMIT_FINALIZED -> throw IOException(
                    "Se finalizó una migración anterior; inspeccione el formato actual antes de volver a migrar."
                )
            }

            val candidate = File(
                directory,
                canonicalActive.name + STAGING_SUFFIX
            )
            staging = candidate

            if (candidate.exists() ||
                File(candidate.absolutePath + "-wal").exists() ||
                File(candidate.absolutePath + "-shm").exists() ||
                File(candidate.absolutePath + "-journal").exists()
            ) {
                throw IOException("Ya existe un staging o un archivo auxiliar; se conserva para diagnóstico.")
            }

            // convert valida SQLite de origen y SQLCipher de destino; no sustituye el origen.
            migrator.convert(
                source = canonicalActive,
                destination = candidate,
                databaseKey = key,
                expectedVersion = expectedVersion
            )
            stagingCreated = true

            // Validar el staging antes de prepararlo para el intercambio atómico.
            migrator.validateEncrypted(candidate, key, expectedVersion)

            // Completar WAL y volver a DELETE para que no queden sidecars al cerrar.
            // La base original se abre con passphrase vacía; staging con la clave real.
            prepareForAtomicSwap(canonicalActive, ByteArray(0))

            // El migrador crea y valida SQLCipher usando la clave como passphrase hexadecimal.
            // La preparación debe abrir el staging con exactamente la misma representación.
            val stagingPassphrase = key.toSqlCipherPassphrase()
            try {
                prepareForAtomicSwap(candidate, stagingPassphrase)
            } finally {
                stagingPassphrase.fill(0)
            }

            // Verificar otra vez después del cierre/checkpoint y antes del swap.
            migrator.validateEncrypted(candidate, key, expectedVersion)

            // Desde aquí cualquier fallo requiere recuperar el estado transaccional.
            swapAttempted = true
            pendingTransaction.beginSwap(canonicalActive, candidate)

            // Reabrir y validar el archivo ya instalado antes de retirar rollback.
            migrator.validateEncrypted(canonicalActive, key, expectedVersion)

            pendingTransaction.commit(canonicalActive)
            stagingCreated = false

        } catch (exception: Exception) {
            var recoveryCompleted = !swapAttempted
            var committed = false

            if (swapAttempted) {
                try {
                    when (transaction?.recover()) {
                        DatabaseMigrationRecovery.COMMIT_FINALIZED -> {
                            committed = true
                            recoveryCompleted = true
                        }
                        DatabaseMigrationRecovery.ROLLED_BACK,
                        DatabaseMigrationRecovery.NO_PENDING_TRANSACTION -> {
                            recoveryCompleted = true
                        }
                        null -> Unit
                    }
                } catch (recoveryException: Exception) {
                    exception.addSuppressed(recoveryException)
                }
            }

            if (committed) {
                return
            }

            if (recoveryCompleted && stagingCreated) {
                try {
                    staging?.let(::deleteTemporaryDatabase)
                } catch (cleanupException: Exception) {
                    exception.addSuppressed(cleanupException)
                }
            }

            throw IOException(
                if (swapAttempted) {
                    "La migración SQLCipher no pudo completarse; se intentó recuperar la base original."
                } else {
                    "No se pudo preparar la migración SQLCipher; la base original se conservó."
                },
                exception
            )
        } finally {
            key.fill(0)
        }
    }

    /**
     * Cierra de forma controlada el modo WAL antes de renombrar el archivo.
     * No elimina sidecars: exige checkpoint sin lectores bloqueantes y
     * confirma que el journal mode cambió a DELETE.
     */
    private fun prepareForAtomicSwap(file: File, passphrase: ByteArray) {
        val database = try {
            SQLCipherDatabase.openDatabase(
                file.absolutePath,
                passphrase,
                null,
                SQLCipherDatabase.OPEN_READWRITE,
                null
            )
        } catch (exception: Exception) {
            throw IOException("No se pudo preparar ${file.name} para el intercambio atómico.", exception)
        }

        database.use { db ->
            db.rawQuery(
                "PRAGMA wal_checkpoint(TRUNCATE)",
                emptyArray<String>()
            ).use { cursor ->
                if (!cursor.moveToFirst() || cursor.getInt(0) != 0) {
                    throw IOException("No se pudo completar el checkpoint WAL de ${file.name}.")
                }
            }

            db.rawQuery(
                "PRAGMA journal_mode=DELETE",
                emptyArray<String>()
            ).use { cursor ->
                if (!cursor.moveToFirst() ||
                    !cursor.getString(0).equals("delete", ignoreCase = true)
                ) {
                    throw IOException("No se pudo cambiar el journal mode de ${file.name} a DELETE.")
                }
            }
        }

        removeEmptyJournalSidecar(file)

        val remainingSidecars = existingSidecars(file)
        if (remainingSidecars.isNotEmpty()) {
            val details = remainingSidecars.joinToString(", ") { sidecar ->
                "${sidecar.name} (${sidecar.length()} bytes)"
            }
            throw IOException(
                "Persisten archivos auxiliares junto a ${file.name} después del checkpoint: $details."
            )
        }
    }

    private fun ByteArray.toSqlCipherPassphrase(): ByteArray {
        val alphabet = "0123456789ABCDEF"
        return buildString(size * 2) {
            for (byte in this@toSqlCipherPassphrase) {
                val value = byte.toInt() and 0xFF
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0F])
            }
        }.toByteArray(Charsets.UTF_8)
    }

    private fun existingSidecars(file: File): List<File> =
        SIDECAR_SUFFIXES
            .map { suffix -> File(file.absolutePath + suffix) }
            .filter { it.exists() }

    /**
     * SQLite puede dejar un journal DELETE vacío después de cerrar la conexión.
     * Solo se retira ese artefacto si mide exactamente cero bytes y no hay WAL/SHM.
     * Nunca se eliminan journals con contenido ni otros sidecars.
     */
    internal fun removeEmptyJournalSidecar(file: File) {
        val wal = File(file.absolutePath + "-wal")
        val shm = File(file.absolutePath + "-shm")
        if (wal.exists() || shm.exists()) {
            throw IOException(
                "Persisten archivos WAL/SHM junto a ${file.name}; se conservan sin modificaciones."
            )
        }

        val journal = File(file.absolutePath + "-journal")
        if (!journal.exists()) return

        if (journal.length() != 0L) {
            throw IOException(
                "El journal de ${file.name} contiene datos (${journal.length()} bytes); se conserva."
            )
        }

        if (!journal.delete() || journal.exists()) {
            throw IOException("No se pudo eliminar el journal vacío de ${file.name}.")
        }
    }

    private fun deleteTemporaryDatabase(file: File) {
        for (candidate in listOf(
            file,
            File(file.absolutePath + "-wal"),
            File(file.absolutePath + "-shm"),
            File(file.absolutePath + "-journal")
        )) {
            if (candidate.exists() && !candidate.delete()) {
                throw IOException("No se pudo limpiar el archivo temporal ${candidate.name}.")
            }
        }
    }

    companion object {
        private const val DATABASE_VERSION = 9
        private const val KEY_SIZE_BYTES = 32
        private const val STAGING_SUFFIX = ".sqlcipher-staging"
        private val SIDECAR_SUFFIXES = listOf("-wal", "-shm", "-journal")
    }
}
