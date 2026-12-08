package com.contamovil.core.database.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseStartupCoordinatorInstrumentedTest {

    private val coordinator = DatabaseStartupCoordinator()

    @Test
    fun rollbackPendienteSiempreTienePrioridad() {
        for (database in DatabaseFileState.values()) {
            for (key in DatabaseKeyState.values()) {
                val decision = coordinator.decide(
                    DatabaseStartupSnapshot(
                        database = database,
                        key = key,
                        rollbackPending = true
                    )
                )

                assertEquals(
                    DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
                    decision.action
                )
            }
        }
    }

    @Test
    fun baseAusenteSinClavePermiteInicializacionControlada() {
        val decision = decide(DatabaseFileState.ABSENT, DatabaseKeyState.ABSENT)

        assertEquals(DatabaseStartupAction.INITIALIZE_NEW_DATABASE, decision.action)
    }

    @Test
    fun baseAusenteConCualquierArtefactoDeClaveSeDetiene() {
        for (key in listOf(DatabaseKeyState.AVAILABLE, DatabaseKeyState.UNAVAILABLE)) {
            assertAction(
                DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
                DatabaseFileState.ABSENT,
                key
            )
        }
    }

    @Test
    fun sqlitePlanoSinClavePuedePrepararseParaMigracion() {
        assertAction(
            DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
            DatabaseFileState.SQLITE_PLAINTEXT,
            DatabaseKeyState.ABSENT
        )
    }

    @Test
    fun sqlitePlanoConClaveAutenticadaPuedeReanudarLaMismaMigracion() {
        assertAction(
            DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION,
            DatabaseFileState.SQLITE_PLAINTEXT,
            DatabaseKeyState.AVAILABLE
        )
    }

    @Test
    fun sqlitePlanoConClaveNoDisponibleSeConserva() {
        assertAction(
            DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
            DatabaseFileState.SQLITE_PLAINTEXT,
            DatabaseKeyState.UNAVAILABLE
        )
    }

    @Test
    fun sqlCipherSoloSeAbreConClaveDisponible() {
        assertAction(
            DatabaseStartupAction.OPEN_SQLCIPHER,
            DatabaseFileState.SQLCIPHER,
            DatabaseKeyState.AVAILABLE
        )

        for (key in listOf(DatabaseKeyState.ABSENT, DatabaseKeyState.UNAVAILABLE)) {
            assertAction(
                DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
                DatabaseFileState.SQLCIPHER,
                key
            )
        }
    }

    @Test
    fun archivoVacioOFormatoDesconocidoSiempreSeConserva() {
        for (database in listOf(DatabaseFileState.EMPTY, DatabaseFileState.UNKNOWN)) {
            for (key in DatabaseKeyState.values()) {
                assertAction(
                    DatabaseStartupAction.STOP_AND_PRESERVE_STATE,
                    database,
                    key
                )
            }
        }
    }

    @Test
    fun cadaDecisionIncluyeUnaRazon() {
        for (database in DatabaseFileState.values()) {
            for (key in DatabaseKeyState.values()) {
                val decision = coordinator.decide(
                    DatabaseStartupSnapshot(database, key, rollbackPending = false)
                )
                assertTrue(decision.reason.isNotBlank())
            }
        }
    }

    private fun decide(
        database: DatabaseFileState,
        key: DatabaseKeyState
    ): DatabaseStartupDecision = coordinator.decide(
        DatabaseStartupSnapshot(database, key, rollbackPending = false)
    )

    private fun assertAction(
        expected: DatabaseStartupAction,
        database: DatabaseFileState,
        key: DatabaseKeyState
    ) {
        assertEquals(expected, decide(database, key).action)
    }
}
