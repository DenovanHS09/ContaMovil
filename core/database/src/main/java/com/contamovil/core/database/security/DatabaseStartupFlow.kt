package com.contamovil.core.database.security

import java.io.File
import java.io.IOException

/**
 * Integra la observación read-only de la base y la clave con la decisión de arranque.
 *
 * Este flujo no ejecuta la acción decidida, no recupera transacciones, no crea claves
 * y no abre Room. El proveedor debe consultar únicamente si existe una restauración
 * pendiente. Si no puede determinarlo, el flujo falla cerrado y no inspecciona archivos.
 *
 * Se mantiene deliberadamente fuera de DatabaseModule hasta completar las pruebas
 * y una fase posterior de integración controlada.
 */
class DatabaseStartupFlow(
    private val inspector: DatabaseStartupInspector,
    private val coordinator: DatabaseStartupCoordinator = DatabaseStartupCoordinator(),
    private val rollbackPendingProvider: () -> Boolean
) {

    /**
     * Evalúa el estado seguro de arranque sin modificar la base ni sus artefactos.
     *
     * Cuando hay rollback pendiente se omite incluso la inspección de la base:
     * el archivo podría estar en mitad de una sustitución y debe recuperarse primero.
     */
    @Throws(IOException::class)
    fun assess(databaseFile: File): DatabaseStartupAssessment {
        val rollbackPending = try {
            rollbackPendingProvider()
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo determinar si existe una recuperación pendiente; se detiene el arranque.",
                exception
            )
        }

        if (rollbackPending) {
            val snapshot = DatabaseStartupSnapshot(
                database = DatabaseFileState.UNKNOWN,
                key = DatabaseKeyState.UNAVAILABLE,
                rollbackPending = true
            )
            return DatabaseStartupAssessment(
                inspection = null,
                decision = coordinator.decide(snapshot)
            )
        }

        val inspection = try {
            inspector.inspect(databaseFile, rollbackPending = false)
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo inspeccionar la base de datos de forma segura; se detiene el arranque.",
                exception
            )
        }

        return DatabaseStartupAssessment(
            inspection = inspection,
            decision = coordinator.decide(inspection.snapshot)
        )
    }
}

/** Resultado de evaluación. Una inspección nula significa que había rollback pendiente. */
data class DatabaseStartupAssessment(
    val inspection: DatabaseStartupInspection?,
    val decision: DatabaseStartupDecision
)
