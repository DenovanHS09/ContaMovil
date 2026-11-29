package com.contamovil.feature.contabilidad.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Genera el PDF con el generador nativo de Android (sin dependencias externas): hoja A4 apaisada,
 * tabla con título repetido en cada página, texto que se ajusta a la columna y numeración de páginas.
 */
object PdfWriter {

    private const val ANCHO = 842          // A4 apaisado en puntos
    private const val ALTO = 595
    private const val MARGEN = 32f
    private const val PAD = 3f
    private const val INTERLINEA = 10.5f
    private const val SANGRIA = 8f
    private const val ALTO_PIE = 16f

    private class Medida(
        val fila: FilaReporte?,                 // null = fila de títulos de la tabla
        val lineas: List<List<String>>,         // líneas de texto de cada celda, ya ajustadas
        val alto: Float
    )

    fun escribir(reporte: Reporte, salida: OutputStream) {
        val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8f; color = Color.BLACK; typeface = Typeface.DEFAULT
        }
        val negrita = Paint(normal).apply { typeface = Typeface.DEFAULT_BOLD }
        val titulo = Paint(negrita).apply { textSize = 14f }
        val subtitulo = Paint(normal).apply { textSize = 9f }
        val pequeno = Paint(normal).apply { textSize = 7f; color = Color.DKGRAY }
        val trazo = Paint().apply { color = Color.DKGRAY; strokeWidth = 0.6f }

        val util = ANCHO - 2 * MARGEN
        val suma = reporte.columnas.sumOf { it.ancho.toDouble() }.toFloat()
        val anchos = reporte.columnas.map { it.ancho / suma * util }
        val xs = ArrayList<Float>(anchos.size)
        var acumulado = MARGEN
        for (a in anchos) { xs.add(acumulado); acumulado += a }

        fun medir(celdas: List<String>, paint: Paint, sangria: Int): Medida {
            val lineas = celdas.mapIndexed { i, t ->
                val extra = if (i == reporte.columnaSangria) sangria * SANGRIA else 0f
                ajustar(t, anchos[i] - 2 * PAD - extra, paint)
            }
            val max = lineas.maxOfOrNull { it.size } ?: 1
            return Medida(null, lineas, max * INTERLINEA + 4f)
        }

        val cabecera = medir(reporte.columnas.map { it.titulo }, negrita, 0)
        val medidas = reporte.filas.map { f ->
            val m = medir(f.celdas.map { it.texto }, if (f.negrita) negrita else normal, f.sangria)
            Medida(f, m.lineas, m.alto)
        }

        // Alto del bloque de título: grande en la primera página, línea pequeña en las demás
        val altoTituloPrimera = 14f + 6f + (reporte.lineasInfo.size + 1) * 12f + 6f
        val altoTituloResto = 12f + 4f
        val limite = ALTO - MARGEN - ALTO_PIE

        // Reparto de filas en páginas (se calcula antes de dibujar para conocer el total)
        val paginas = ArrayList<MutableList<Medida>>()
        var actual = ArrayList<Medida>()
        var y = MARGEN + altoTituloPrimera + cabecera.alto
        for (m in medidas) {
            if (y + m.alto > limite && actual.isNotEmpty()) {
                paginas.add(actual)
                actual = ArrayList()
                y = MARGEN + altoTituloResto + cabecera.alto
            }
            actual.add(m)
            y += m.alto
        }
        paginas.add(actual)

        val doc = PdfDocument()
        try {
            paginas.forEachIndexed { i, filas ->
                val pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, i + 1).create())
                val c = pagina.canvas
                var yy = MARGEN

                if (i == 0) {
                    yy += 14f
                    c.drawText(reporte.titulo, MARGEN, yy, titulo)
                    yy += 6f
                    for (linea in reporte.lineasInfo + "Generado: ${reporte.generado}") {
                        yy += 12f
                        c.drawText(linea, MARGEN, yy, subtitulo)
                    }
                    yy += 12f
                    c.drawText("ContaMovil", MARGEN, yy, pequeno)
                    yy += 6f
                } else {
                    yy += 9f
                    c.drawText("${reporte.titulo} (continuación)", MARGEN, yy, pequeno)
                    yy += altoTituloResto - 9f
                }

                // Fila de títulos de la tabla, con línea debajo
                dibujarFila(c, cabecera, reporte, xs, anchos, yy, negrita, 0, derechaTitulos = true)
                yy += cabecera.alto
                c.drawLine(MARGEN, yy - 1f, MARGEN + util, yy - 1f, trazo)

                for (m in filas) {
                    val f = m.fila!!
                    if (f.lineaArriba) c.drawLine(MARGEN, yy, MARGEN + util, yy, trazo)
                    dibujarFila(c, m, reporte, xs, anchos, yy, if (f.negrita) negrita else normal, f.sangria, false)
                    yy += m.alto
                }

                c.drawText(
                    "Página ${i + 1} de ${paginas.size}",
                    ANCHO - MARGEN - pequeno.measureText("Página ${i + 1} de ${paginas.size}"),
                    ALTO - MARGEN + 2f, pequeno
                )
                doc.finishPage(pagina)
            }
            doc.writeTo(salida)
            salida.flush()
        } finally {
            doc.close()
        }
    }

    private fun dibujarFila(
        c: Canvas, m: Medida, reporte: Reporte, xs: List<Float>, anchos: List<Float>,
        y: Float, paint: Paint, sangria: Int, derechaTitulos: Boolean
    ) {
        m.lineas.forEachIndexed { col, lineas ->
            val derecha = reporte.columnas[col].derecha
            val extra = if (col == reporte.columnaSangria && !derechaTitulos) sangria * SANGRIA else 0f
            lineas.forEachIndexed { n, texto ->
                val base = y + 2f + n * INTERLINEA + 8f
                val x = if (derecha) {
                    xs[col] + anchos[col] - PAD - paint.measureText(texto)
                } else {
                    xs[col] + PAD + extra
                }
                c.drawText(texto, x, base, paint)
            }
        }
    }

    /** Parte [texto] en líneas que caben en [ancho], cortando por palabras (o por letras si una palabra no cabe). */
    internal fun ajustar(texto: String, ancho: Float, paint: Paint): List<String> {
        if (texto.isEmpty()) return listOf("")
        val salida = ArrayList<String>()
        var linea = ""
        for (palabra in texto.split(' ')) {
            val prueba = if (linea.isEmpty()) palabra else "$linea $palabra"
            if (paint.measureText(prueba) <= ancho) {
                linea = prueba
                continue
            }
            if (linea.isNotEmpty()) {
                salida.add(linea)
                linea = ""
            }
            var resto = palabra
            while (paint.measureText(resto) > ancho && resto.length > 1) {
                val n = paint.breakText(resto, true, ancho, null).coerceAtLeast(1)
                salida.add(resto.substring(0, n))
                resto = resto.substring(n)
            }
            linea = resto
        }
        salida.add(linea)
        return salida
    }
}
