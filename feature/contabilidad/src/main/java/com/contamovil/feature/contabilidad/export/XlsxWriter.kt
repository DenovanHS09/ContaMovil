package com.contamovil.feature.contabilidad.export

import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Escritor mínimo de archivos .xlsx (Office Open XML) sin dependencias externas: un libro con una hoja,
 * texto, números con formato de dos decimales, fechas, negritas, anchos de columna y fila de títulos fija.
 */
object XlsxWriter {

    private const val DECLARACION = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private val CONTENT_TYPES = """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>"""

    private val RELS = """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

    private val WORKBOOK_RELS = """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>"""

    private val STYLES = """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/></numFmts><fonts count="3"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="14"/><name val="Calibri"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills><borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border><border><left/><right/><top/><bottom style="thin"><color auto="1"/></bottom><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="8"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="4" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="4" fontId="1" fillId="0" borderId="0" xfId="0" applyNumberFormat="1" applyFont="1"/><xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1"/><xf numFmtId="0" fontId="1" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right"/></xf><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""

    // Índices de estilo (posición en cellXfs)
    private const val S_NORMAL = 0
    private const val S_NEGRITA = 1
    private const val S_NUM = 2
    private const val S_NUM_NEGRITA = 3
    private const val S_TITULO = 4
    private const val S_CABECERA = 5
    private const val S_CABECERA_DER = 6
    private const val S_FECHA = 7

    /** Días entre 1899-12-30 (origen de Excel) y 1970-01-01. */
    private const val EXCEL_EPOCH_OFFSET = 25569L

    fun escribir(reporte: Reporte, salida: OutputStream) {
        val zip = ZipOutputStream(salida)
        agregar(zip, "[Content_Types].xml", DECLARACION + CONTENT_TYPES)
        agregar(zip, "_rels/.rels", DECLARACION + RELS)
        agregar(zip, "xl/workbook.xml", DECLARACION + libro(reporte.hoja))
        agregar(zip, "xl/_rels/workbook.xml.rels", DECLARACION + WORKBOOK_RELS)
        agregar(zip, "xl/styles.xml", DECLARACION + STYLES)
        agregar(zip, "xl/worksheets/sheet1.xml", DECLARACION + hoja(reporte))
        zip.finish()
        zip.flush()
    }

    private fun agregar(zip: ZipOutputStream, nombre: String, contenido: String) {
        zip.putNextEntry(ZipEntry(nombre))
        zip.write(contenido.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun libro(nombreHoja: String): String {
        val nombre = nombreHoja.replace(Regex("[\\[\\]:*?/\\\\]"), " ").take(31).ifBlank { "Informe" }
        return "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"${esc(nombre)}\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
    }

    private fun hoja(r: Reporte): String {
        val nota = if (r.columnas.any { it.esSaldo }) {
            listOf("Columnas de saldo: positivo = deudor (D), negativo = acreedor (A)")
        } else {
            emptyList()
        }
        val info = r.lineasInfo + nota + "Generado: ${r.generado}"
        val filaCabecera = 1 + info.size + 2
        val sb = StringBuilder(4096)
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        sb.append("<sheetViews><sheetView workbookViewId=\"0\">")
        sb.append("<pane ySplit=\"$filaCabecera\" topLeftCell=\"A${filaCabecera + 1}\" activePane=\"bottomLeft\" state=\"frozen\"/>")
        sb.append("</sheetView></sheetViews><sheetFormatPr defaultRowHeight=\"15\"/><cols>")
        r.columnas.forEachIndexed { i, c ->
            val ancho = maxOf(c.ancho / 5f, c.titulo.length * 1.3f).coerceIn(6f, 60f)
            sb.append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$ancho\" customWidth=\"1\"/>")
        }
        sb.append("</cols><sheetData>")

        var fila = 1
        sb.append("<row r=\"$fila\">").append(texto(letra(0), fila, r.titulo, S_TITULO)).append("</row>")
        for (linea in info) {
            fila++
            sb.append("<row r=\"$fila\">").append(texto(letra(0), fila, linea, S_NORMAL)).append("</row>")
        }
        fila = filaCabecera
        sb.append("<row r=\"$fila\">")
        r.columnas.forEachIndexed { i, c ->
            sb.append(texto(letra(i), fila, c.titulo, if (c.derecha) S_CABECERA_DER else S_CABECERA))
        }
        sb.append("</row>")

        for (f in r.filas) {
            fila++
            sb.append("<row r=\"$fila\">")
            f.celdas.forEachIndexed { i, c ->
                val ref = letra(i)
                when {
                    c.centavos != null ->
                        sb.append(numero(ref, fila, c.centavos, if (f.negrita) S_NUM_NEGRITA else S_NUM))
                    c.fecha != null ->
                        sb.append("<c r=\"$ref$fila\" s=\"$S_FECHA\"><v>${c.fecha + EXCEL_EPOCH_OFFSET}</v></c>")
                    c.texto.isNotEmpty() -> {
                        val sangria = if (i == r.columnaSangria) "   ".repeat(f.sangria) else ""
                        sb.append(texto(ref, fila, sangria + c.texto, if (f.negrita) S_NEGRITA else S_NORMAL))
                    }
                    else -> Unit
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun texto(columna: String, fila: Int, valor: String, estilo: Int): String =
        "<c r=\"$columna$fila\" s=\"$estilo\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${esc(valor)}</t></is></c>"

    private fun numero(columna: String, fila: Int, centavos: Long, estilo: Int): String =
        "<c r=\"$columna$fila\" s=\"$estilo\"><v>${BigDecimal.valueOf(centavos, 2).toPlainString()}</v></c>"

    /** 0 -> A, 25 -> Z, 26 -> AA... */
    internal fun letra(indice: Int): String {
        var n = indice
        val sb = StringBuilder()
        do {
            sb.insert(0, 'A' + n % 26)
            n = n / 26 - 1
        } while (n >= 0)
        return sb.toString()
    }

    internal fun esc(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (ch in s) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\'' -> sb.append("&apos;")
                ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
