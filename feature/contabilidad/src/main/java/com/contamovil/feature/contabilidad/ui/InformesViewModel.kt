package com.contamovil.feature.contabilidad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.core.database.dao.FilaBalance
import com.contamovil.core.database.dao.LineaDiario
import com.contamovil.core.database.dao.LineaMayor
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.TipoCuenta
import com.contamovil.feature.contabilidad.data.CuentaRepository
import com.contamovil.feature.contabilidad.data.FORMATO_FECHA
import com.contamovil.feature.contabilidad.data.InformeRepository
import com.contamovil.feature.contabilidad.data.PerfilRepository
import com.contamovil.feature.contabilidad.export.PdfPreferencias
import com.contamovil.feature.contabilidad.data.SaldosPorNiveles
import com.contamovil.feature.contabilidad.export.Reporte
import com.contamovil.feature.contabilidad.export.ReporteBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

data class MayorFila(val linea: LineaMayor, val saldo: Long)

data class MayorUi(
    val saldoAnterior: Long,
    val filas: List<MayorFila>,
    val totalDebitos: Long,
    val totalCreditos: Long,
    val saldoFinal: Long
)

data class PuntoEvolucion(val periodo: String, val ingresos: Long, val gastos: Long, val resultado: Long)
data class ComparacionEconomica(val actual: ResumenEconomico, val anterior: ResumenEconomico)

@HiltViewModel
class InformesViewModel @Inject constructor(
    private val repo: InformeRepository,
    cuentasRepo: CuentaRepository,
    perfilRepo: PerfilRepository
) : ViewModel() {

    private val hoy = LocalDate.now()

    private val _desde = MutableStateFlow(LocalDate.of(hoy.year, 1, 1).format(FORMATO_FECHA))
    val desde: StateFlow<String> = _desde

    private val _hasta = MutableStateFlow(hoy.format(FORMATO_FECHA))
    val hasta: StateFlow<String> = _hasta

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _diario = MutableStateFlow<List<LineaDiario>>(emptyList())
    val diario: StateFlow<List<LineaDiario>> = _diario

    private val _mayor = MutableStateFlow<MayorUi?>(null)
    val mayor: StateFlow<MayorUi?> = _mayor

    private val _balance = MutableStateFlow<List<FilaBalance>>(emptyList())
    val balance: StateFlow<List<FilaBalance>> = _balance
    private val _resumenPanorama = MutableStateFlow(ResumenEconomico.VACIO)
    val resumenPanorama: StateFlow<ResumenEconomico> = _resumenPanorama
    private val _comparacionPanorama = MutableStateFlow<ComparacionEconomica?>(null)
    val comparacionPanorama: StateFlow<ComparacionEconomica?> = _comparacionPanorama
    private val _evolucionPanorama = MutableStateFlow<List<PuntoEvolucion>>(emptyList())
    val evolucionPanorama: StateFlow<List<PuntoEvolucion>> = _evolucionPanorama
    private val _panoramaCargando = MutableStateFlow(false)
    val panoramaCargando: StateFlow<Boolean> = _panoramaCargando
    private val _errorPanorama = MutableStateFlow<String?>(null)
    val errorPanorama: StateFlow<String?> = _errorPanorama
    private var panoramaConsultaId = 0L

    private val _saldos = MutableStateFlow<SaldosPorNiveles?>(null)
    val saldos: StateFlow<SaldosPorNiveles?> = _saldos

    /** Período (día epoch desde, hasta) de la última consulta válida: es el que llevan los informes exportados. */
    private var rangoConsultado: Pair<Long, Long>? = null

    private val _cuentaMayor = MutableStateFlow<CuentaEntity?>(null)
    val cuentaMayor: StateFlow<CuentaEntity?> = _cuentaMayor

    private val cuentasRepoFuente = cuentasRepo
    val cuentas: StateFlow<List<CuentaEntity>> = cuentasRepo.cuentas
        .map { lista -> lista.filter { it.aceptaMovimientos } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val perfil = perfilRepo.perfil.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    fun setDesde(v: String) { _desde.value = v }
    fun setHasta(v: String) { _hasta.value = v }
    fun elegirCuentaMayor(c: CuentaEntity) { _cuentaMayor.value = c }

    private fun parseFecha(texto: String): Long? = try {
        LocalDate.parse(texto.trim(), FORMATO_FECHA).toEpochDay()
    } catch (e: DateTimeParseException) {
        null
    }

    /** Recalcula el informe de la vista indicada: 0 = diario, 1 = mayor, 2 = balance, 3 = saldos por niveles. */
    fun actualizar(vista: Int) {
        val d = parseFecha(_desde.value)
        val h = parseFecha(_hasta.value)
        if (d == null || h == null) {
            _error.value = "Fecha inválida. Usa el formato dd/mm/aaaa"
            return
        }
        if (h < d) {
            _error.value = "La fecha final no puede ser anterior a la inicial"
            return
        }
        _error.value = null
        rangoConsultado = d to h

        viewModelScope.launch {
            when (vista) {
                0 -> _diario.value = repo.diario(d, h)
                1 -> {
                    val cuenta = _cuentaMayor.value
                    _mayor.value = if (cuenta == null) null else construirMayor(cuenta.id, d, h)
                }
                2 -> _balance.value = repo.balance(d, h)
                else -> _saldos.value = repo.saldosPorNiveles(d, h)
            }
        }
    }

    /**
     * Actualiza el panorama, compara contra el período anterior de igual duración
     * y genera una evolución mensual (máximo 12 puntos).
     */
    fun actualizarPanorama(desde: LocalDate, hasta: LocalDate) {
        if (hasta.isBefore(desde)) {
            _errorPanorama.value = "La fecha final no puede ser anterior a la inicial."
            return
        }
        val consultaId = ++panoramaConsultaId
        _panoramaCargando.value = true
        _errorPanorama.value = null
        viewModelScope.launch {
            try {
                val cuentasCalculo = cuentasRepoFuente.cuentas.first()
                    .filter { it.aceptaMovimientos }
                val filasActuales = repo.balance(desde.toEpochDay(), hasta.toEpochDay())
                val resumenActual = ResumenEconomico.calcular(filasActuales, cuentasCalculo)
                val dias = java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) + 1
                val hastaAnterior = desde.minusDays(1)
                val desdeAnterior = hastaAnterior.minusDays(dias - 1)
                val filasAnteriores = repo.balance(desdeAnterior.toEpochDay(), hastaAnterior.toEpochDay())
                val resumenAnterior = ResumenEconomico.calcular(filasAnteriores, cuentasCalculo)
                val meses = generateSequence(YearMonth.from(desde)) { it.plusMonths(1) }
                    .takeWhile { !it.isAfter(YearMonth.from(hasta)) }
                    .toList().takeLast(12)
                val puntos = meses.map { mes ->
                    val inicioMes = maxOf(desde, mes.atDay(1))
                    val finMes = minOf(hasta, mes.atEndOfMonth())
                    val filasMes = repo.balance(inicioMes.toEpochDay(), finMes.toEpochDay())
                    val resumenMes = ResumenEconomico.calcular(filasMes, cuentasCalculo)
                    PuntoEvolucion(
                        periodo = mes.month.getDisplayName(TextStyle.SHORT, Locale("es"))
                            .replaceFirstChar { it.uppercase(Locale("es")) } + " " + mes.year,
                        ingresos = resumenMes.ingresos,
                        gastos = resumenMes.gastos,
                        resultado = resumenMes.resultado
                    )
                }
                if (consultaId == panoramaConsultaId) {
                    rangoConsultado = desde.toEpochDay() to hasta.toEpochDay()
                    _desde.value = desde.format(FORMATO_FECHA)
                    _hasta.value = hasta.format(FORMATO_FECHA)
                    _balance.value = filasActuales
                    _resumenPanorama.value = resumenActual
                    _comparacionPanorama.value = ComparacionEconomica(resumenActual, resumenAnterior)
                    _evolucionPanorama.value = puntos
                }
            } catch (e: Exception) {
                if (consultaId == panoramaConsultaId) {
                    _errorPanorama.value = e.message?.takeIf { it.isNotBlank() }
                        ?: "No se pudo actualizar el panorama económico."
                }
            } finally {
                if (consultaId == panoramaConsultaId) _panoramaCargando.value = false
            }
        }
    }

    /**
     * Informe de la vista indicada, listo para exportar, con los mismos datos y período de la última consulta.
     * Devuelve null si aún no hay nada que exportar.
     */
    fun reporte(vista: Int, nivelSaldos: Int, ocultarVacias: Boolean): Reporte? {
        val (d, h) = rangoConsultado ?: return null
        val generado = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
        val reporte = when (vista) {
            0 -> _diario.value.takeIf { it.isNotEmpty() }?.let { ReporteBuilder.diario(it, d, h, generado) }
            1 -> {
                val cuenta = _cuentaMayor.value
                val mayor = _mayor.value
                if (cuenta == null || mayor == null) null
                else ReporteBuilder.mayor("${cuenta.codigo} ${cuenta.nombre}", mayor, d, h, generado)
            }
            2 -> _balance.value.takeIf { it.isNotEmpty() }?.let { ReporteBuilder.balance(it, d, h, generado) }
            else -> _saldos.value?.takeIf { it.nodos.isNotEmpty() }
                ?.let { ReporteBuilder.saldos(it, nivelSaldos, ocultarVacias, d, h, generado) }
        } ?: return null

        val identidad = perfil.value
        val pdf = PdfPreferencias.config
        return reporte.copy(
            nombreEmpresa = identidad?.nombreNegocio?.takeIf { it.isNotBlank() },
            direccionEmpresa = if (pdf.mostrarDireccion) identidad?.direccion else null,
            logoEmpresa = if (pdf.mostrarLogo) identidad?.logo else null,
            plantillaPdf = pdf.plantilla,
            tamanoPapel = pdf.tamanoPapel,
            orientacionPdf = pdf.orientacion
        )
    }

    private suspend fun construirMayor(cuentaId: Long, desde: Long, hasta: Long): MayorUi {
        val anterior = repo.saldoAnterior(cuentaId, desde)
        var saldo = anterior
        val filas = repo.mayor(cuentaId, desde, hasta).map { l ->
            saldo += l.debito - l.credito
            MayorFila(l, saldo)
        }
        return MayorUi(
            saldoAnterior = anterior,
            filas = filas,
            totalDebitos = filas.sumOf { it.linea.debito },
            totalCreditos = filas.sumOf { it.linea.credito },
            saldoFinal = saldo
        )
    }
}
