package com.contamovil.core.database.security

/**
 * Describe el formato de la base activa después de una inspección externa.
 *
 * SQLCIPHER solo debe utilizarse cuando un verificador haya confirmado que la
 * base abre y supera sus comprobaciones con la clave candidata.
 */
enum class DatabaseFileState {
    ABSENT,
    SQLITE_PLAINTEXT,
    SQLCIPHER,
    EMPTY,
    UNKNOWN
}

/**
 * Estado observado de los artefactos que protegen la clave local.
 *
 * UNAVAILABLE incluye archivo ausente con alias huérfano, archivo corrupto
 * o imposibilidad de recuperar la clave desde Android Keystore.
 */
enum class DatabaseKeyState {
    ABSENT,
    AVAILABLE,
    UNAVAILABLE
}

/**
 * Decisión pura del coordinador. No abre bases, crea claves ni modifica archivos.
 */
enum class DatabaseStartupAction {
    RECOVER_PENDING_ROLLBACK,
    INITIALIZE_NEW_DATABASE,
    OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
    OPEN_SQLCIPHER,
    STOP_AND_PRESERVE_STATE
}

data class DatabaseStartupSnapshot(
    val database: DatabaseFileState,
    val key: DatabaseKeyState,
    val rollbackPending: Boolean
)

data class DatabaseStartupDecision(
    val action: DatabaseStartupAction,
    val reason: String
)

/**
 * Evalúa el estado observado y devuelve el único siguiente paso permitido.
 *
 * Esta clase no ejecuta la acción. Una base SQLite válida con una clave local
 * autenticada puede reanudar la migración interrumpida usando esa misma clave;
 * nunca se descarta ni se sustituye material de clave en este caso.
 */
class DatabaseStartupCoordinator {

    fun decide(snapshot: DatabaseStartupSnapshot): DatabaseStartupDecision {
        if (snapshot.rollbackPending) {
            return DatabaseStartupDecision(
                action = DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
                reason = "Hay una restauración o sustitución pendiente; debe resolverse antes de abrir Room."
            )
        }

        return when (snapshot.database) {
            DatabaseFileState.ABSENT -> when (snapshot.key) {
                DatabaseKeyState.ABSENT -> DatabaseStartupDecision(
                    DatabaseStartupAction.INITIALIZE_NEW_DATABASE,
                    "No existe base ni material de clave; se permite una inicialización controlada."
                )
                DatabaseKeyState.AVAILABLE,
                DatabaseKeyState.UNAVAILABLE -> stop(
                    "No existe base, pero hay material de clave previo o inconsistente; debe investigarse antes de inicializar."
                )
            }

            DatabaseFileState.SQLITE_PLAINTEXT -> when (snapshot.key) {
                DatabaseKeyState.ABSENT,
                DatabaseKeyState.AVAILABLE -> DatabaseStartupDecision(
                    DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
                    if (snapshot.key == DatabaseKeyState.AVAILABLE) {
                        "La base SQLite es válida y la clave local está autenticada; puede reanudarse la migración con la misma clave."
                    } else {
                        "La base se identificó como SQLite convencional y no hay material de clave previo."
                    }
                )
                DatabaseKeyState.UNAVAILABLE -> stop(
                    "La base es SQLite convencional, pero el material de clave es inconsistente; se conserva todo para diagnóstico."
                )
            }

            DatabaseFileState.SQLCIPHER -> when (snapshot.key) {
                DatabaseKeyState.AVAILABLE -> DatabaseStartupDecision(
                    DatabaseStartupAction.OPEN_SQLCIPHER,
                    "La base cifrada fue validada con la clave disponible."
                )
                DatabaseKeyState.ABSENT,
                DatabaseKeyState.UNAVAILABLE -> stop(
                    "La base cifrada no tiene una clave local recuperable; conservar todos los archivos y permitir recuperación."
                )
            }

            DatabaseFileState.EMPTY -> stop(
                "El archivo está vacío; no demuestra que sea una base nueva ni que pueda descartarse."
            )

            DatabaseFileState.UNKNOWN -> stop(
                "El formato de la base no pudo identificarse; conservar la base y los artefactos de clave."
            )
        }
    }

    private fun stop(reason: String) = DatabaseStartupDecision(
        action = DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
        reason = reason
    )
}
