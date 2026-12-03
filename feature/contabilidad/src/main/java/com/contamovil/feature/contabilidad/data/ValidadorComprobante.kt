package com.contamovil.feature.contabilidad.data

import com.contamovil.core.database.dao.NuevoAsiento
import java.time.DateTimeException
import java.time.LocalDate

/** Reglas contables independientes de la interfaz para validar un comprobante antes de persistirlo. */
object ValidadorComprobante {
    /** Devuelve null si el comprobante es válido o un mensaje comprensible si no lo es. */
    fun validar(fechaEpochDia: Long, concepto: String, lineas: List<NuevoAsiento>): String? {
        try {
            LocalDate.ofEpochDay(fechaEpochDia)
        } catch (_: DateTimeException) {
            return "La fecha del comprobante no es válida"
        }

        if (concepto.isBlank()) return "Escribe el concepto del comprobante"
        if (lineas.size < 2) return "Un comprobante necesita al menos dos líneas"

        var totalDebito = 0L
        var totalCredito = 0L
        for ((indice, linea) in lineas.withIndex()) {
            val numero = indice + 1
            if (linea.cuentaId <= 0L) return "Línea $numero: la cuenta no es válida"
            if (linea.debito < 0L || linea.credito < 0L) {
                return "Línea $numero: los importes no pueden ser negativos"
            }
            val tieneDebito = linea.debito > 0L
            val tieneCredito = linea.credito > 0L
            if (tieneDebito == tieneCredito) {
                return "Línea $numero: debe tener un importe positivo en débito o en crédito, pero no en ambos"
            }
            try {
                totalDebito = Math.addExact(totalDebito, linea.debito)
                totalCredito = Math.addExact(totalCredito, linea.credito)
            } catch (_: ArithmeticException) {
                return "El importe total del comprobante excede el límite permitido"
            }
        }

        if (totalDebito <= 0L || totalCredito <= 0L || totalDebito != totalCredito) {
            return "No cuadra: débitos ${formatCentavos(totalDebito)} y créditos ${formatCentavos(totalCredito)}"
        }
        return null
    }
}
