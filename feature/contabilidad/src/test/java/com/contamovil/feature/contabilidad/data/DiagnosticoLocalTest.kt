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
    fun excepcionRegistraTipoYOrigenSinMensajeLibre() {
        val linea = DiagnosticoLocal.entradaExcepcion(
            5678L,
            DiagnosticoLocal.Evento.APP_UNCAUGHT,
            "app",
            "IllegalStateException",
            "com.contamovil.feature.HomeScreen#render"
        )

        assertEquals(
            "5678\tapp_uncaught\tapp\tIllegalStateException\tcom.contamovil.feature.HomeScreen#render\n",
            linea
        )
    }

    @Test
    fun metadatosDeExcepcionSeSaneanYNoIncluyenTextoLibre() {
        val mensajePrivado = "token=secreto / cuenta 12345"
        val error = IllegalStateException(mensajePrivado)
        error.stackTrace = arrayOf(
            StackTraceElement("com.contamovil.feature.HomeScreen", "render/usuario", "HomeScreen.kt", 42)
        )
        val origen = error.stackTrace.first().let {
            "${it.className}#${it.methodName}"
        }
        val linea = DiagnosticoLocal.entradaExcepcion(
            1L,
            DiagnosticoLocal.Evento.APP_UNCAUGHT,
            "app",
            error.javaClass.simpleName,
            origen
        )

        assertTrue(linea.contains("\tIllegalStateException\t"))
        assertTrue(linea.contains("com.contamovil.feature.HomeScreen#renderusuario"))
        assertFalse(linea.contains(mensajePrivado))
        assertFalse(linea.contains("12345"))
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
