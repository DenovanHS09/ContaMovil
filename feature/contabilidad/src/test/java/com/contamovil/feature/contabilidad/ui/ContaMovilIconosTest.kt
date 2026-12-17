package com.contamovil.feature.contabilidad.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ContaMovilIconosTest {
    @Test
    fun tokensLegacySeResuelvenEnTabler() {
        assertEquals("file-invoice", tokenContaMovilIcon("invoice").name)
        assertEquals("package", tokenContaMovilIcon("inventory").name)
        assertEquals("users", tokenContaMovilIcon("people").name)
        assertEquals("credit-card", tokenContaMovilIcon("payments").name)
        assertEquals("settings", tokenContaMovilIcon("settings").name)
        assertEquals("grip-vertical", tokenContaMovilIcon("grip-vertical").name)
        assertEquals("arrow-left", tokenContaMovilIcon("back").name)
        assertEquals("grid", tokenContaMovilIcon("clave-desconocida").name)
    }

    @Test
    fun conceptosPrincipalesTienenIconosDistintos() {
        val conceptos = listOf(
            "accounting" to "calculator",
            "invoice" to "file-invoice",
            "inventory" to "package",
            "warehouse" to "building-warehouse",
            "receipt" to "receipt",
            "company" to "building",
            "factory" to "building-factory",
            "assets" to "briefcase",
            "document" to "file-text",
            "analytics" to "chart-bar"
        )

        conceptos.forEach { (concepto, iconoEsperado) ->
            assertEquals(iconoEsperado, tokenContaMovilIcon(concepto).name)
        }
        assertEquals(
            "Los conceptos funcionales distintos no deben compartir icono",
            conceptos.size,
            conceptos.map { tokenContaMovilIcon(it.first).name }.distinct().size
        )
    }
}
