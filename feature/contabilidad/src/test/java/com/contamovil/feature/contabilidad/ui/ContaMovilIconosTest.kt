package com.contamovil.feature.contabilidad.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ContaMovilIconosTest {
    @Test
    fun tokensLegacySeResuelvenEnTabler() {
        assertEquals("receipt", tokenContaMovilIcon("invoice").name)
        assertEquals("package", tokenContaMovilIcon("inventory").name)
        assertEquals("users", tokenContaMovilIcon("people").name)
        assertEquals("credit-card", tokenContaMovilIcon("payments").name)
        assertEquals("settings", tokenContaMovilIcon("settings").name)
        assertEquals("arrow-left", tokenContaMovilIcon("back").name)
        assertEquals("grid", tokenContaMovilIcon("clave-desconocida").name)
    }
}
