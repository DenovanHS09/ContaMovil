package com.contamovil.feature.contabilidad.data

import com.contamovil.core.database.dao.NuevoAsiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ValidadorComprobanteTest {
    private val fecha = LocalDate.of(2026, 12, 3).toEpochDay()
    private val correcto = listOf(
        NuevoAsiento(1, 12500, 0, ""),
        NuevoAsiento(2, 0, 12500, "")
    )

    @Test fun aceptaComprobanteBalanceado() {
        assertNull(ValidadorComprobante.validar(fecha, "Compra", correcto))
    }

    @Test fun rechazaConceptoVacio() {
        assertEquals("Escribe el concepto del comprobante", ValidadorComprobante.validar(fecha, "  ", correcto))
    }

    @Test fun rechazaMenosDeDosLineas() {
        assertEquals("Un comprobante necesita al menos dos líneas", ValidadorComprobante.validar(fecha, "Compra", correcto.take(1)))
    }

    @Test fun rechazaCuentaNoValida() {
        assertEquals("Línea 1: la cuenta no es válida", ValidadorComprobante.validar(fecha, "Compra", correcto.toMutableList().also { it[0] = it[0].copy(cuentaId = 0) }))
    }

    @Test fun rechazaImportesNegativos() {
        assertEquals("Línea 1: los importes no pueden ser negativos", ValidadorComprobante.validar(fecha, "Compra", correcto.toMutableList().also { it[0] = it[0].copy(debito = -1) }))
    }

    @Test fun rechazaLineaConAmbosLados() {
        assertEquals("Línea 1: debe tener un importe positivo en débito o en crédito, pero no en ambos", ValidadorComprobante.validar(fecha, "Compra", correcto.toMutableList().also { it[0] = it[0].copy(credito = 1) }))
    }

    @Test fun rechazaImporteCeroEnAmbosLados() {
        assertEquals("Línea 1: debe tener un importe positivo en débito o en crédito, pero no en ambos", ValidadorComprobante.validar(fecha, "Compra", correcto.toMutableList().also { it[0] = it[0].copy(debito = 0) }))
    }

    @Test fun rechazaDescuadre() {
        val lineas = correcto.toMutableList().also { it[1] = it[1].copy(credito = 12499) }
        assertEquals("No cuadra: débitos 125.00 y créditos 124.99", ValidadorComprobante.validar(fecha, "Compra", lineas))
    }

    @Test fun rechazaSumaQueDesbordaLong() {
        val lineas = listOf(
            NuevoAsiento(1, Long.MAX_VALUE, 0, ""),
            NuevoAsiento(2, Long.MAX_VALUE, 0, ""),
            NuevoAsiento(3, 0, Long.MAX_VALUE, ""),
            NuevoAsiento(4, 0, Long.MAX_VALUE, "")
        )
        assertEquals(
            "El importe total del comprobante excede el límite permitido",
            ValidadorComprobante.validar(fecha, "Compra", lineas)
        )
    }

    @Test fun rechazaFechaFueraDeRango() {
        assertEquals("La fecha del comprobante no es válida", ValidadorComprobante.validar(Long.MAX_VALUE, "Compra", correcto))
    }
}
