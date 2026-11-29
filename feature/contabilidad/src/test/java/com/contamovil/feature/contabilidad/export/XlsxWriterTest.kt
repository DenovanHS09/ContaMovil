package com.contamovil.feature.contabilidad.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxWriterTest {

    private fun reporteDePrueba() = Reporte(
        hoja = "Balance", titulo = "Balance de comprobación",
        lineasInfo = listOf("Período: 01/01/2026 al 26/11/2026", "Importes en CUP"),
        columnas = listOf(
            Columna("Código", 50f), Columna("Cuenta", 200f),
            Columna("Saldo final", 80f, derecha = true, esSaldo = true)
        ),
        filas = listOf(
            FilaReporte(listOf(Celda("101"), Celda("Caja & <Banco> \"CUP\""), Celda("1,234.50 D", centavos = 123_450))),
            FilaReporte(listOf(Celda(""), Celda("Totales"), Celda("0.00", centavos = 0)), negrita = true),
            FilaReporte(listOf(Celda("x"), Celda("fecha"), Celda("26/11/2026", fecha = 20_783L)))
        ),
        nombreArchivo = "contamovil-balance-20260101-20261126", generado = "26/11/2026 10:00"
    )

    private fun leerZip(bytes: ByteArray): Map<String, String> {
        val salida = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                salida[e.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        return salida
    }

    private fun generar(r: Reporte): Map<String, String> {
        val b = ByteArrayOutputStream()
        XlsxWriter.escribir(r, b)
        return leerZip(b.toByteArray())
    }

    @Test
    fun contieneLasSeisPartesDelFormato() {
        val partes = generar(reporteDePrueba())
        assertEquals(
            setOf(
                "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml"
            ),
            partes.keys
        )
    }

    @Test
    fun todasLasPartesSonXmlBienFormado() {
        val fabrica = DocumentBuilderFactory.newInstance()
        for ((nombre, contenido) in generar(reporteDePrueba())) {
            val doc = fabrica.newDocumentBuilder().parse(ByteArrayInputStream(contenido.toByteArray()))
            assertTrue("$nombre no es XML válido", doc.documentElement != null)
        }
    }

    @Test
    fun escribeNumerosComoNumerosYEscapaElTexto() {
        val hoja = generar(reporteDePrueba()).getValue("xl/worksheets/sheet1.xml")
        assertTrue(hoja.contains("<v>1234.50</v>"))
        assertTrue(hoja.contains("Caja &amp; &lt;Banco&gt; &quot;CUP&quot;"))
        assertTrue(hoja.contains("<v>46352</v>"))           // 20783 + 25569
        assertTrue(hoja.contains("Columnas de saldo: positivo = deudor (D), negativo = acreedor (A)"))
    }

    @Test
    fun fijaLaFilaDeTitulosYElNombreDeLaHoja() {
        val partes = generar(reporteDePrueba())
        // título + 2 líneas + nota de saldos + "Generado" + fila en blanco -> cabecera en la fila 7
        assertTrue(partes.getValue("xl/worksheets/sheet1.xml").contains("ySplit=\"7\""))
        assertTrue(partes.getValue("xl/workbook.xml").contains("name=\"Balance\""))
    }

    @Test
    fun letrasDeColumna() {
        assertEquals("A", XlsxWriter.letra(0))
        assertEquals("Z", XlsxWriter.letra(25))
        assertEquals("AA", XlsxWriter.letra(26))
        assertEquals("AB", XlsxWriter.letra(27))
    }

    @Test
    fun descartaCaracteresDeControlInvalidos() {
        assertEquals("ab", XlsxWriter.esc("a\u0001b"))
        assertEquals("a\tb", XlsxWriter.esc("a\tb"))
    }
}
