package com.contamovil.core.database.inventory

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/**
 * Exact arithmetic primitives for the inventory v12 precision upgrade.
 *
 * Quantities use 1/100000 of a unit. Monetary unit costs use micro-centavos
 * (one millionth of a centavo) internally; persisted accounting totals remain
 * rounded to whole centavos at the boundary.
 */
object InventarioPrecision {
    const val QUANTITY_SCALE = 100_000L
    const val MICRO_CENTAVOS_PER_CENTAVO = 1_000_000L

    private val quantityScale = BigDecimal.valueOf(QUANTITY_SCALE)
    private val quantityScaleInteger = BigInteger.valueOf(QUANTITY_SCALE)
    private val microCentavosScale = BigInteger.valueOf(MICRO_CENTAVOS_PER_CENTAVO)

    /** Converts a user quantity to five-decimal fixed point without silent rounding. */
    fun cantidadEscalada(cantidad: BigDecimal): Long {
        require(cantidad.signum() > 0) { "La cantidad debe ser mayor que cero." }
        return cantidad.multiply(quantityScale)
            .setScale(0, RoundingMode.UNNECESSARY)
            .longValueExact()
    }

    /** Preserves a legacy thousandth-unit quantity exactly in the new scale. */
    fun cantidadLegacyAModerno(cantidadMilli: Long): Long {
        require(cantidadMilli >= 0L) { "La cantidad histórica no puede ser negativa." }
        return Math.multiplyExact(cantidadMilli, 100L)
    }

    /** Preserves a legacy centavo amount exactly in micro-centavos. */
    fun costoLegacyAMicroCentavos(costoCentavos: Long): Long {
        require(costoCentavos >= 0L) { "El costo histórico no puede ser negativo." }
        return Math.multiplyExact(costoCentavos, MICRO_CENTAVOS_PER_CENTAVO)
    }

    /** Derives unit cost from the entered total, retaining sub-centavo precision. */
    fun costoUnitarioMicroCentavos(valorTotalCentavos: Long, cantidadEscalada: Long): Long {
        require(valorTotalCentavos >= 0L) { "El valor total no puede ser negativo." }
        require(cantidadEscalada > 0L) { "La cantidad debe ser mayor que cero." }
        val numerator = BigInteger.valueOf(valorTotalCentavos)
            .multiply(microCentavosScale)
            .multiply(quantityScaleInteger)
        return dividirRedondeandoMitadArriba(numerator, BigInteger.valueOf(cantidadEscalada))
            .longValueExact()
    }

    /** Weighted average in micro-centavos per unit, rounded only at internal precision. */
    fun costoPromedioMicroCentavos(
        cantidadAnterior: Long,
        costoAnteriorMicroCentavos: Long,
        cantidadEntrada: Long,
        costoEntradaMicroCentavos: Long
    ): Long {
        require(cantidadAnterior >= 0L && cantidadEntrada > 0L) {
            "Las cantidades del promedio ponderado no son válidas."
        }
        require(costoAnteriorMicroCentavos >= 0L && costoEntradaMicroCentavos >= 0L) {
            "Los costos no pueden ser negativos."
        }
        val totalCantidad = Math.addExact(cantidadAnterior, cantidadEntrada)
        val valorAnterior = BigInteger.valueOf(cantidadAnterior)
            .multiply(BigInteger.valueOf(costoAnteriorMicroCentavos))
        val valorEntrada = BigInteger.valueOf(cantidadEntrada)
            .multiply(BigInteger.valueOf(costoEntradaMicroCentavos))
        return dividirRedondeandoMitadArriba(
            valorAnterior.add(valorEntrada),
            BigInteger.valueOf(totalCantidad)
        ).longValueExact()
    }

    /** Converts the internal unit cost to accounting centavos using HALF_UP. */
    fun costoEnCentavos(microCentavos: Long): Long {
        require(microCentavos >= 0L) { "El costo no puede ser negativo." }
        return dividirRedondeandoMitadArriba(
            BigInteger.valueOf(microCentavos),
            microCentavosScale
        ).longValueExact()
    }

    /** Calculates a line total in centavos and rounds once at the accounting boundary. */
    fun importeEnCentavos(cantidadEscalada: Long, costoMicroCentavos: Long): Long {
        require(cantidadEscalada >= 0L && costoMicroCentavos >= 0L) {
            "La cantidad y el costo no pueden ser negativos."
        }
        val numerator = BigInteger.valueOf(cantidadEscalada)
            .multiply(BigInteger.valueOf(costoMicroCentavos))
        val denominator = quantityScaleInteger.multiply(microCentavosScale)
        return dividirRedondeandoMitadArriba(numerator, denominator).longValueExact()
    }

    private fun dividirRedondeandoMitadArriba(
        numerador: BigInteger,
        denominador: BigInteger
    ): BigInteger {
        require(denominador.signum() > 0)
        val partes = numerador.divideAndRemainder(denominador)
        return if (partes[1].shiftLeft(1) >= denominador) {
            partes[0].add(BigInteger.ONE)
        } else {
            partes[0]
        }
    }
}
