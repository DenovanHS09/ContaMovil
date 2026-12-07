package com.contamovil.core.database.security

import java.io.File
import java.io.IOException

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

            // convert valida SQLite de origen y SQLCipher de destino; no toca el origen.
            migrator.convert(
                source = canonicalActive,
                destination = candidate,
                databaseKey = key,
                expectedVersion = expectedVersion
            )
            stagingCreated = true

            // Segunda validación explícita antes del reemplazo.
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
    }
}
