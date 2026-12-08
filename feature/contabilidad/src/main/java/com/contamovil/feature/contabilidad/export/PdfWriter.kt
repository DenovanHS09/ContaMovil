package com.contamovil.feature.contabilidad.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Genera PDF en el tamaño y orientación seleccionados, con encabezados repetidos e identidad empresarial opcional,
 * plantillas de presentación y numeración de páginas. No requiere bibliotecas externas.
 */
object PdfWriter {

    private const val MARGEN = 32f
    private const val PAD = 3f
    private const val SANGRIA = 8f
    private const val ALTO_PIE = 16f

    private class Medida(
        val fila: FilaReporte?,
        val lineas: List<List<String>>,
        val alto: Float
    )

    fun escribir(reporte: Reporte, salida: OutputStream) {
        val papel = if (reporte.tamanoPapel == PDF_CARTA) 612 to 792 else 595 to 842
        val horizontal = reporte.orientacionPdf == PDF_HORIZONTAL
        val ancho = if (horizontal) papel.second else papel.first
        val alto = if (horizontal) papel.first else papel.second
        val compacta = reporte.plantillaPdf == PDF_COMPACTA
        val institucional = reporte.plantillaPdf == PDF_INSTITUCIONAL
        val colorMarca = if (institucional) Color.rgb(8, 127, 123) else Color.BLACK
        val interlinea = if (compacta) 9.5f else 10.5f
        val altoMarca = if (compacta) 32f else 42f
        val empresa = reporte.nombreEmpresa?.takeIf { it.isNotBlank() } ?: "ContaMovil"

        val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = if (compacta) 7f else 8f
            color = Color.BLACK
            typeface = Typeface.DEFAULT
        }
        val negrita = Paint(normal).apply { typeface = Typeface.DEFAULT_BOLD }
        val titulo = Paint(negrita).apply {
            textSize = if (compacta) 12f else 14f
            color = colorMarca
        }
        val subtitulo = Paint(normal).apply { textSize = if (compacta) 8f else 9f }
        val pequeno = Paint(normal).apply { textSize = 7f; color = Color.DKGRAY }
        val marca = Paint(negrita).apply {
            textSize = if (compacta) 9f else 11f
            color = colorMarca
        }
        val trazo = Paint().apply {
            color = if (institucional) colorMarca else Color.DKGRAY
            strokeWidth = if (institucional) 1.2f else 0.6f
        }

        val logoBytes = reporte.logoEmpresa
        val logo: Bitmap? = logoBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }

        val util = ancho - 2 * MARGEN
        val suma = reporte.columnas.sumOf { it.ancho.toDouble() }.toFloat()
        val anchos = reporte.columnas.map { it.ancho / suma * util }
        val xs = ArrayList<Float>(anchos.size)
        var acumulado = MARGEN
        for (a in anchos) {
            xs.add(acumulado)
            acumulado += a
        }

        fun medir(celdas: List<String>, paint: Paint, sangria: Int): Medida {
            val lineas = celdas.mapIndexed { i, texto ->
                val extra = if (i == reporte.columnaSangria) sangria * SANGRIA else 0f
                ajustar(texto, anchos[i] - 2 * PAD - extra, paint)
            }
            val max = lineas.maxOfOrNull { it.size } ?: 1
            return Medida(null, lineas, max * interlinea + 4f)
        }

        val cabecera = medir(reporte.columnas.map { it.titulo }, negrita, 0)
        val medidas = reporte.filas.map { fila ->
            val medida = medir(
                fila.celdas.map { it.texto },
                if (fila.negrita) negrita else normal,
                fila.sangria
            )
            Medida(fila, medida.lineas, medida.alto)
        }

        val altoTituloPrimera = altoMarca + 14f + 6f +
            (reporte.lineasInfo.size + 1) * 12f + 6f
        val altoTituloResto = altoMarca + 7f
        val limite = alto - MARGEN - ALTO_PIE

        val paginas = ArrayList<MutableList<Medida>>()
        var actual = ArrayList<Medida>()
        var y = MARGEN + altoTituloPrimera + cabecera.alto
        for (medida in medidas) {
            if (y + medida.alto > limite && actual.isNotEmpty()) {
                paginas.add(actual)
                actual = ArrayList()
                y = MARGEN + altoTituloResto + cabecera.alto
            }
            actual.add(medida)
            y += medida.alto
        }
        paginas.add(actual)

        val doc = PdfDocument()
        try {
            paginas.forEachIndexed { indice, filas ->
                val pagina = doc.startPage(
                    PdfDocument.PageInfo.Builder(ancho, alto, indice + 1).create()
                )
                val canvas = pagina.canvas
                var yy = MARGEN

                if (indice == 0) {
                    val espacioMarca = if (logo != null) util - 52f else util
                    canvas.drawText(recortar(empresa, marca, espacioMarca), MARGEN, yy + 11f, marca)
                    if (reporte.direccionEmpresa?.isNotBlank() == true) {
                        canvas.drawText(recortar(reporte.direccionEmpresa, subtitulo, espacioMarca), MARGEN, yy + 23f, subtitulo)
                    }
                    if (logo != null && !logo.isRecycled) {
                        val lado = if (compacta) 28f else 36f
                        val destino = RectF(
                            ancho - MARGEN - lado,
                            yy,
                            ancho - MARGEN,
                            yy + lado
                        )
                        canvas.drawBitmap(logo, null, destino, Paint(Paint.ANTI_ALIAS_FLAG))
                    }
                    if (institucional) {
                        canvas.drawLine(MARGEN, yy + altoMarca - 3f, ancho - MARGEN, yy + altoMarca - 3f, trazo)
                    }
                    yy += altoMarca + 14f
                    canvas.drawText(reporte.titulo, MARGEN, yy, titulo)
                    yy += 6f
                    for (linea in reporte.lineasInfo + "Generado: ${reporte.generado}") {
                        yy += 12f
                        canvas.drawText(linea, MARGEN, yy, subtitulo)
                    }
                    yy += 6f
                } else {
                    yy += 9f
                    canvas.drawText(empresa, MARGEN, yy + 2f, marca)
                    if (reporte.direccionEmpresa?.isNotBlank() == true) {
                        canvas.drawText(recortar(reporte.direccionEmpresa, subtitulo, util - if (logo != null) 52f else 0f), MARGEN, yy + 14f, subtitulo)
                    }
                    if (logo != null && !logo.isRecycled) {
                        val lado = if (compacta) 28f else 36f
                        val destino = RectF(
                            ancho - MARGEN - lado,
                            yy - 9f,
                            ancho - MARGEN,
                            yy - 9f + lado
                        )
                        canvas.drawBitmap(logo, null, destino, Paint(Paint.ANTI_ALIAS_FLAG))
                    }
                    if (institucional) {
                        canvas.drawLine(MARGEN, yy + altoMarca - 6f, ancho - MARGEN, yy + altoMarca - 6f, trazo)
                    }
                    yy += altoTituloResto - 9f
                }

                dibujarFila(canvas, cabecera, reporte, xs, anchos, yy, negrita, 0, true, interlinea)
                yy += cabecera.alto
                canvas.drawLine(MARGEN, yy - 1f, MARGEN + util, yy - 1f, trazo)

                for (medida in filas) {
                    val fila = medida.fila!!
                    if (fila.lineaArriba) canvas.drawLine(MARGEN, yy, MARGEN + util, yy, trazo)
                    dibujarFila(
                        canvas, medida, reporte, xs, anchos, yy,
                        if (fila.negrita) negrita else normal,
                        fila.sangria, false, interlinea
                    )
                    yy += medida.alto
                }

                val pie = "Página ${indice + 1} de ${paginas.size}"
                canvas.drawText(
                    pie,
                    ancho - MARGEN - pequeno.measureText(pie),
                    alto - MARGEN + 2f,
                    pequeno
                )
                doc.finishPage(pagina)
            }
            doc.writeTo(salida)
            salida.flush()
        } finally {
            logo?.takeUnless { it.isRecycled }?.recycle()
            doc.close()
        }
    }

    private fun dibujarFila(
        canvas: Canvas,
        medida: Medida,
        reporte: Reporte,
        xs: List<Float>,
        anchos: List<Float>,
        y: Float,
        paint: Paint,
        sangria: Int,
        derechaTitulos: Boolean,
        interlinea: Float
    ) {
        medida.lineas.forEachIndexed { columna, lineas ->
            val derecha = reporte.columnas[columna].derecha
            val extra = if (columna == reporte.columnaSangria && !derechaTitulos) sangria * SANGRIA else 0f
            lineas.forEachIndexed { numeroLinea, texto ->
                val base = y + 2f + numeroLinea * interlinea + 8f
                val x = if (derecha) {
                    xs[columna] + anchos[columna] - PAD - paint.measureText(texto)
                } else {
                    xs[columna] + PAD + extra
                }
                canvas.drawText(texto, x, base, paint)
            }
        }
    }

    private fun recortar(texto: String, paint: Paint, ancho: Float): String {
        if (paint.measureText(texto) <= ancho) return texto
        val limite = paint.breakText(texto, true, ancho, null).coerceAtLeast(1)
        return texto.take((limite - 1).coerceAtLeast(1)).trimEnd() + "…"
    }

    /** Ajusta por palabras y divide palabras largas cuando no caben en la columna. */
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
                val cantidad = paint.breakText(resto, true, ancho, null).coerceAtLeast(1)
                salida.add(resto.substring(0, cantidad))
                resto = resto.substring(cantidad)
            }
            linea = resto
        }
        salida.add(linea)
        return salida
    }
}
