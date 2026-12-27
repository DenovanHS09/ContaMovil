package com.contamovil.feature.contabilidad.export

import com.contamovil.core.database.dao.FilaBalance
import com.contamovil.core.database.dao.LineaDiario
import com.contamovil.feature.contabilidad.data.FORMATO_FECHA
import com.contamovil.feature.contabilidad.data.SaldosPorNiveles
import com.contamovil.feature.contabilidad.data.formatCentavos
import com.contamovil.feature.contabilidad.data.formatSaldo
import com.contamovil.feature.contabilidad.data.nombreNivel
import com.contamovil.feature.contabilidad.ui.MayorUi
import java.time.LocalDate

/** Columna de una tabla exportable. [ancho] es relativo; [esSaldo] marca columnas con signo (+ deudor / − acreedor). */
data class Columna(
    val titulo: String,
    val ancho: Float,
    val derecha: Boolean = false,
    val esSaldo: Boolean = false
)

/**
 * Una celda. [texto] es lo que se ve en el PDF. En Excel, si hay [centavos] se escribe como número
 * (con signo en las columnas de saldo) y si hay [fecha] (día epoch) como fecha; si no, como texto.
 */
data class Celda(val texto: String, val centavos: Long? = null, val fecha: Long? = null)

data class FilaReporte(
    val celdas: List<Celda>,
    val negrita: Boolean = false,
    val lineaArriba: Boolean = false,
    /** Niveles de sangría en la columna [Reporte.columnaSangria]. */
    val sangria: Int = 0
)

/** Tabla neutral que sirve igual para el PDF y para el Excel. */
data class Reporte(
    val hoja: String,
    val titulo: String,
    val lineasInfo: List<String>,
    val columnas: List<Columna>,
    val filas: List<FilaReporte>,
    val nombreArchivo: String,
    val generado: String,
    val columnaSangria: Int = -1,
    val nombreEmpresa: String? = null,
    val direccionEmpresa: String? = null,
    val logoEmpresa: ByteArray? = null,
    val plantillaPdf: String = PDF_CLASICA,
    val tamanoPapel: String = PDF_A4,
    val orientacionPdf: String = PDF_HORIZONTAL
)

/** Construye los informes exportables a partir de los mismos datos que muestra la pantalla. */
object ReporteBuilder {

    private fun f(d: Long): String = LocalDate.ofEpochDay(d).format(FORMATO_FECHA)
    private fun compacta(d: Long): String = LocalDate.ofEpochDay(d).toString().replace("-", "")

    private fun txt(s: String) = Celda(s)
    private fun vacia() = Celda("")
    private fun fec(d: Long) = Celda(f(d), fecha = d)
    private fun imp(c: Long) = if (c == 0L) vacia() else Celda(formatCentavos(c), centavos = c)
    private fun impSiempre(c: Long) = Celda(formatCentavos(c), centavos = c)
    private fun sal(c: Long) = Celda(formatSaldo(c), centavos = c)

    private fun periodo(desde: Long, hasta: Long) =
        listOf("Período: ${f(desde)} al ${f(hasta)}", "Importes en CUP")

    private fun seguro(texto: String) = texto.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')

    fun diario(lineas: List<LineaDiario>, desde: Long, hasta: Long, generado: String): Reporte {
        val filas = ArrayList<FilaReporte>(lineas.size + 1)
        var anterior: Long? = null
        for (l in lineas) {
            filas += FilaReporte(
                celdas = listOf(
                    fec(l.fecha), txt(l.numero.toString()), txt(l.codigo), txt(l.cuenta),
                    txt(l.concepto), imp(l.debito), imp(l.credito)
                ),
                lineaArriba = anterior != null && anterior != l.comprobanteId
            )
            anterior = l.comprobanteId
        }
        filas += FilaReporte(
            celdas = listOf(
                vacia(), vacia(), vacia(), vacia(), txt("Totales del período"),
                impSiempre(lineas.sumOf { it.debito }), impSiempre(lineas.sumOf { it.credito })
            ),
            negrita = true, lineaArriba = true
        )
        return Reporte(
            hoja = "Diario", titulo = "Libro diario", lineasInfo = periodo(desde, hasta),
            columnas = listOf(
                Columna("Fecha", 52f), Columna("N.º", 30f), Columna("Código", 44f),
                Columna("Cuenta", 150f), Columna("Concepto", 190f),
                Columna("Débito", 70f, derecha = true), Columna("Crédito", 70f, derecha = true)
            ),
            filas = filas, nombreArchivo = "contamovil-diario-${compacta(desde)}-${compacta(hasta)}",
            generado = generado
        )
    }

    fun mayor(cuenta: String, m: MayorUi, desde: Long, hasta: Long, generado: String): Reporte {
        val filas = ArrayList<FilaReporte>(m.filas.size + 2)
        filas += FilaReporte(
            celdas = listOf(vacia(), vacia(), txt("Saldo anterior"), vacia(), vacia(), vacia(), sal(m.saldoAnterior)),
            negrita = true
        )
        for (r in m.filas) {
            filas += FilaReporte(
                listOf(
                    fec(r.linea.fecha), txt(r.linea.numero.toString()), txt(r.linea.concepto),
                    txt(r.linea.descripcion), imp(r.linea.debito), imp(r.linea.credito), sal(r.saldo)
                )
            )
        }
        filas += FilaReporte(
            celdas = listOf(
                vacia(), vacia(), txt("Totales y saldo final"), vacia(),
                impSiempre(m.totalDebitos), impSiempre(m.totalCreditos), sal(m.saldoFinal)
            ),
            negrita = true, lineaArriba = true
        )
        val codigo = cuenta.substringBefore(' ')
        return Reporte(
            hoja = "Mayor", titulo = "Libro mayor",
            lineasInfo = listOf("Cuenta: $cuenta") + periodo(desde, hasta),
            columnas = listOf(
                Columna("Fecha", 52f), Columna("N.º", 30f), Columna("Concepto", 170f),
                Columna("Descripción", 150f), Columna("Débito", 70f, derecha = true),
                Columna("Crédito", 70f, derecha = true), Columna("Saldo", 85f, derecha = true, esSaldo = true)
            ),
            filas = filas,
            nombreArchivo = "contamovil-mayor-${seguro(codigo)}-${compacta(desde)}-${compacta(hasta)}",
            generado = generado
        )
    }

    fun balance(filasBalance: List<FilaBalance>, desde: Long, hasta: Long, generado: String): Reporte {
        val filas = ArrayList<FilaReporte>(filasBalance.size + 1)
        for (b in filasBalance) {
            filas += FilaReporte(
                listOf(
                    txt(b.codigo), txt(b.cuenta), sal(b.saldoInicial), impSiempre(b.debitos),
                    impSiempre(b.creditos), sal(b.saldoInicial + b.debitos - b.creditos)
                )
            )
        }
        val ini = filasBalance.sumOf { it.saldoInicial }
        val deb = filasBalance.sumOf { it.debitos }
        val cre = filasBalance.sumOf { it.creditos }
        filas += FilaReporte(
            listOf(vacia(), txt("Totales"), sal(ini), impSiempre(deb), impSiempre(cre), sal(ini + deb - cre)),
            negrita = true, lineaArriba = true
        )
        return Reporte(
            hoja = "Balance", titulo = "Balance de comprobación", lineasInfo = periodo(desde, hasta),
            columnas = listOf(
                Columna("Código", 50f), Columna("Cuenta", 210f),
                Columna("Saldo inicial", 85f, derecha = true, esSaldo = true),
                Columna("Débitos", 80f, derecha = true), Columna("Créditos", 80f, derecha = true),
                Columna("Saldo final", 85f, derecha = true, esSaldo = true)
            ),
            filas = filas, nombreArchivo = "contamovil-balance-${compacta(desde)}-${compacta(hasta)}",
            generado = generado
        )
    }

    fun saldos(
        datos: SaldosPorNiveles, nivel: Int, ocultarVacias: Boolean,
        desde: Long, hasta: Long, generado: String
    ): Reporte {
        val visibles = datos.nodos.filter { it.nivel <= nivel && !(ocultarVacias && it.sinMovimiento) }
        val filas = ArrayList<FilaReporte>(visibles.size + 2)
        for (n in visibles) {
            filas += FilaReporte(
                celdas = listOf(
                    txt(n.codigo), txt(n.nombre), sal(n.saldoInicial), impSiempre(n.debitos),
                    impSiempre(n.creditos), sal(n.saldoFinal),
                    txt(if (n.saldoContrario) "Saldo contrario" else "")
                ),
                negrita = n.nivel <= 2, sangria = n.nivel - 1
            )
        }
        filas += FilaReporte(
            listOf(
                vacia(), txt("Totales del período"), vacia(), impSiempre(datos.totalDebitos),
                impSiempre(datos.totalCreditos), vacia(), vacia()
            ),
            negrita = true, lineaArriba = true
        )
        filas += FilaReporte(
            listOf(
                vacia(), txt("Control: suma de los saldos de los grupos"), vacia(), vacia(), vacia(),
                sal(datos.sumaSaldos), txt(if (datos.cuadra) "Cuadra" else "No cuadra")
            ),
            negrita = true
        )
        val info = periodo(desde, hasta) + buildList {
            add("Nivel mostrado: ${nombreNivel(nivel)}")
            if (ocultarVacias) add("Solo cuentas con saldo o movimiento")
        }
        return Reporte(
            hoja = "Saldos", titulo = "Saldos por niveles", lineasInfo = info,
            columnas = listOf(
                Columna("Código", 55f), Columna("Cuenta", 190f),
                Columna("Saldo inicial", 80f, derecha = true, esSaldo = true),
                Columna("Débitos", 75f, derecha = true), Columna("Créditos", 75f, derecha = true),
                Columna("Saldo final", 80f, derecha = true, esSaldo = true), Columna("Observación", 85f)
            ),
            filas = filas, columnaSangria = 1,
            nombreArchivo = "contamovil-saldos-${compacta(desde)}-${compacta(hasta)}",
            generado = generado
        )
    }
}
