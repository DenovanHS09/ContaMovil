package com.contamovil.feature.contabilidad.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticoLocalTest {
    @Test
    fun entradaContieneSoloTimestampCodigoYComponenteSaneado() {
        val linea = DiagnosticoLocal.entrada(
            1234L,
            DiagnosticoLocal.Evento.STORAGE_WRITE_FAILED,
            "Comprobantes/Guardar usuario@example.com"
        )
        assertEquals("1234\tstorage_write_failed\tcomprobantesguardarusuarioexampl\n", linea)
        assertEquals(32, linea.substringAfterLast('\t').trim().length)
        assertFalse(linea.contains("@"))
        assertFalse(linea.contains("/"))
    }

    @Test
    fun componenteVacioUsaCategoriaGeneral() {
        assertTrue(
            DiagnosticoLocal.entrada(1L, DiagnosticoLocal.Evento.APP_UNCAUGHT, " !!! ")
                .endsWith("\tgeneral\n")
        )
    }

    @Test
    fun eventosSonCodigosCerradosSinMensajesLibres() {
        assertEquals(
            setOf("app_uncaught", "app_startup_failed", "storage_write_failed", "storage_cancelled", "restore_failed",
                "network_unavailable", "network_request_failed"),
            DiagnosticoLocal.Evento.entries.map { it.code }.toSet()
        )
    }
}
