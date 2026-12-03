package com.contamovil.feature.contabilidad.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActualizadorGitHubTest {

    private fun v(texto: String): VersionNumerica =
        requireNotNull(VersionNumerica.interpretar(texto)) { "No se pudo interpretar $texto" }

    private fun publicacion(
        tag: String,
        preliminar: Boolean = false,
        verificable: Boolean = true
    ) = PublicacionContaMovil(
        tag = tag,
        nombre = tag,
        fecha = "01/12/2026",
        notas = "Notas",
        preliminar = preliminar,
        apkUrl = if (verificable) "https://github.com/x/y/releases/download/$tag/app.apk" else "",
        apkNombre = if (verificable) "app.apk" else "",
        apkBytes = if (verificable) 5_000_000L else -1L,
        checksumUrl = if (verificable) "https://github.com/x/y/releases/download/$tag/app.apk.sha256" else ""
    )

    /* ---- Comparación de versiones ---- */

    @Test
    fun etiquetasEquivalentesSonIguales() {
        assertEquals(0, v("v0.8").compareTo(v("0.8.0")))
        assertEquals(0, v("v0.8.0").compareTo(v("0.8.0")))
        assertEquals(0, v("V1.2").compareTo(v("1.2.0.0")))
    }

    @Test
    fun comparacionEsNumericaYNoAlfabetica() {
        assertTrue(v("0.10.0") > v("0.9.0"))
        assertTrue(v("0.8.10") > v("0.8.9"))
        assertTrue(v("1.0") > v("0.99.99"))
    }

    @Test
    fun preliminarEsInferiorALaVersionEstable() {
        assertTrue(v("0.8.0-beta.1") < v("0.8.0"))
        assertTrue(v("0.8.0-rc1") < v("0.8.0"))
        assertTrue(v("0.8.0-beta.10") > v("0.8.0-beta.2"))
        assertTrue(v("0.8.0-rc1") > v("0.8.0-beta3"))
        assertTrue(v("0.8.0-beta") > v("0.7.9"))
    }

    @Test
    fun textoNoInterpretableDevuelveNull() {
        assertNull(VersionNumerica.interpretar(null))
        assertNull(VersionNumerica.interpretar(""))
        assertNull(VersionNumerica.interpretar("latest"))
        assertNull(VersionNumerica.interpretar("nightly-2026"))
        assertNull(VersionNumerica.interpretar("v"))
        assertNull(VersionNumerica.interpretar("0.8.0+build5"))
        assertNull(VersionNumerica.interpretar("desconocida"))
    }

    /* ---- Selección de candidatos ---- */

    @Test
    fun noSeOfreceVersionIgualOInferior() {
        val lista = listOf(publicacion("v0.8.0"), publicacion("v0.7.0"), publicacion("v0.8"))
        assertNull(elegirActualizacion(lista, true, v("0.8.0")))
    }

    @Test
    fun canalEstableIgnoraPreliminares() {
        val lista = listOf(publicacion("v0.9.0-beta.1", preliminar = true), publicacion("v0.8.1"))
        assertEquals("v0.8.1", elegirActualizacion(lista, false, v("0.8.0"))?.tag)
    }

    @Test
    fun canalPreliminarIncluyePreliminaresYEstables() {
        val lista = listOf(publicacion("v0.9.0-beta.1", preliminar = true), publicacion("v0.8.1"))
        assertEquals("v0.9.0-beta.1", elegirActualizacion(lista, true, v("0.8.0"))?.tag)
    }

    @Test
    fun seElegeLaVersionMasAltaNoLaPrimera() {
        val lista = listOf(publicacion("v0.8.1"), publicacion("v0.10.0"), publicacion("v0.9.0"))
        assertEquals("v0.10.0", elegirActualizacion(lista, false, v("0.8.0"))?.tag)
    }

    @Test
    fun publicacionesSinArchivosVerificablesNoSeOfrecen() {
        val lista = listOf(publicacion("v0.9.0", verificable = false))
        assertNull(elegirActualizacion(lista, true, v("0.8.0")))
    }

    @Test
    fun sinVersionInstaladaInterpretableNoSeOfreceNada() {
        val lista = listOf(publicacion("v0.9.0"))
        assertNull(elegirActualizacion(lista, true, null))
    }

    @Test
    fun etiquetasNoInterpretablesSeOmiten() {
        val lista = listOf(publicacion("latest"), publicacion("v0.9.0"))
        assertEquals("v0.9.0", elegirActualizacion(lista, false, v("0.8.0"))?.tag)
    }

    /* ---- Checksum ---- */

    private val sha = "a".repeat(64)

    @Test
    fun extraeChecksumConFormatoSha256sum() {
        assertEquals(sha, extraerSha256("$sha  app.apk\n", "app.apk"))
        assertEquals(sha, extraerSha256("${sha.uppercase()} *app.apk", "app.apk"))
    }

    @Test(expected = IllegalStateException::class)
    fun checksumParaOtroArchivoSeRechaza() {
        extraerSha256("$sha  otro.apk\n", "app.apk")
    }

    @Test(expected = IllegalStateException::class)
    fun checksumMalFormadoSeRechaza() {
        extraerSha256("no-es-un-hash  app.apk\n", "app.apk")
    }

    @Test(expected = IllegalStateException::class)
    fun checksumVacioSeRechaza() {
        extraerSha256("", "app.apk")
    }

    /* ---- HTTP Range ---- */

    @Test
    fun contentRangeValidoSeInterpreta() {
        val rango = interpretarContentRange("bytes 1000-9999/10000")
        assertNotNull(rango)
        assertEquals(1000L, rango!!.inicio)
        assertEquals(9999L, rango.fin)
        assertEquals(10000L, rango.total)
    }

    @Test
    fun contentRangeInvalidoDevuelveNull() {
        assertNull(interpretarContentRange(null))
        assertNull(interpretarContentRange("bytes */10000"))
        assertNull(interpretarContentRange("bytes 5-3/10"))
        assertNull(interpretarContentRange("bytes 0-10/10"))
        assertNull(interpretarContentRange("items 0-9/10"))
    }

    /* ---- Formato ---- */

    @Test
    fun fechaIsoSeFormateaComoDiaMesAnio() {
        assertEquals("20/11/2026", formatoFecha("2026-11-20T10:15:00Z"))
        assertEquals("", formatoFecha(""))
    }

    @Test
    fun markdownSeLimpiaSinPerderTexto() {
        val limpio = limpiarMarkdown("## Novedades\n**Nuevo** actualizador con `Range`\n\n\n\nFin")
        assertEquals("Novedades\nNuevo actualizador con Range\n\nFin", limpio)
    }

    @Test
    fun vinetasDeMarkdownSeConviertenEnPuntos() {
        assertEquals("• Uno\n• Dos", limpiarMarkdown("- Uno\n* Dos"))
    }

    @Test
    fun descripcionCortaTomaElTextoDespuesDelGuionDelNombre() {
        assertEquals(
            "Anulación de comprobantes",
            descripcionCorta("ContaMovil 0.7.1 – Anulación de comprobantes", "ContaMovil 0.7.1 – Otro texto")
        )
    }

    @Test
    fun descripcionCortaUsaLaPrimeraLineaDeNotasSinRepetirElNombre() {
        assertEquals(
            "Rediseño integral",
            descripcionCorta("ContaMovil 0.7.0", "ContaMovil 0.7.0 – Rediseño integral\n\n• Detalle")
        )
        assertEquals(
            "Detalle",
            descripcionCorta("ContaMovil 0.5", "ContaMovil 0.5\n• Detalle")
        )
        assertEquals("", descripcionCorta("ContaMovil 0.5", ""))
    }

    @Test
    fun notasSinTituloRepetidoSoloQuitaLaLineaIgualAlNombre() {
        assertEquals(
            "• Uno",
            notasSinTituloRepetido("ContaMovil 0.7.1\n\n• Uno", "ContaMovil 0.7.1")
        )
        val conTexto = "ContaMovil 0.7.0 – Rediseño\n• Uno"
        assertEquals(conTexto, notasSinTituloRepetido(conTexto, "ContaMovil 0.7.0"))
        assertEquals("ContaMovil 0.5", notasSinTituloRepetido("ContaMovil 0.5", "ContaMovil 0.5"))
    }
}
