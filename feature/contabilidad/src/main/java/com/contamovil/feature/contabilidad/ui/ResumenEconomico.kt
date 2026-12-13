package com.contamovil.feature.contabilidad.ui

import com.contamovil.core.database.dao.FilaBalance
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta

/** Resumen calculado en centavos enteros, sin conversiones a coma flotante. */
data class ResumenEconomico(
    val ingresos: Long,
    val gastos: Long,
    val resultado: Long,
    val activos: Long,
    val pasivosPatrimonio: Long,
    val totalDebitos: Long,
    val totalCreditos: Long,
    val saldoGlobal: Long,
    val cuentasSinClasificar: Int,
    val balanceCuadra: Boolean
) {
    companion object {
        val VACIO = ResumenEconomico(0, 0, 0, 0, 0, 0, 0, 0, 0, false)

        fun calcular(filas: List<FilaBalance>, cuentas: List<CuentaEntity>): ResumenEconomico {
            if (filas.isEmpty()) return VACIO
            val porCodigo = cuentas.associateBy { it.codigo }
            var ingresos = 0L
            var gastos = 0L
            var activos = 0L
            var pasivosPatrimonio = 0L
            var sinClasificar = 0
            for (fila in filas) {
                val cuenta = porCodigo[fila.codigo]
                if (cuenta == null) {
                    sinClasificar++
                    continue
                }
                val saldoDeudor = fila.saldoInicial + fila.debitos - fila.creditos
                when (cuenta.tipo) {
                    TipoCuenta.INGRESO -> ingresos += fila.creditos - fila.debitos
                    TipoCuenta.GASTO -> gastos += fila.debitos - fila.creditos
                    TipoCuenta.ACTIVO -> activos += saldoDeudor
                    TipoCuenta.PASIVO, TipoCuenta.PATRIMONIO -> pasivosPatrimonio += -saldoDeudor
                    TipoCuenta.PRODUCCION, TipoCuenta.CIERRE -> Unit
                }
            }
            val debitos = filas.sumOf { it.debitos }
            val creditos = filas.sumOf { it.creditos }
            val saldoGlobal = filas.sumOf { it.saldoInicial + it.debitos - it.creditos }
            return ResumenEconomico(
                ingresos, gastos, ingresos - gastos, activos, pasivosPatrimonio,
                debitos, creditos, saldoGlobal, sinClasificar,
                debitos == creditos && saldoGlobal == 0L && sinClasificar == 0
            )
        }
    }
}
