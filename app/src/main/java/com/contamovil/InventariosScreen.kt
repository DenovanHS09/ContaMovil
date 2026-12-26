package com.contamovil

import android.app.DatePickerDialog as PlatformDatePickerDialog

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.feature.contabilidad.ui.ContaMovilIcon
import com.contamovil.feature.contabilidad.ui.ContaMovilDialog
import com.contamovil.feature.contabilidad.ui.ContaMovilEmptyState
import com.contamovil.feature.contabilidad.ui.ContaMovilRikkaCard
import com.contamovil.feature.contabilidad.export.PdfPreferencias
import com.contamovil.feature.contabilidad.export.PDF_A4
import com.contamovil.feature.contabilidad.export.PDF_CARTA
import com.contamovil.feature.contabilidad.export.PDF_CLASICA
import com.contamovil.feature.contabilidad.export.PDF_INSTITUCIONAL
import com.contamovil.feature.contabilidad.export.PDF_COMPACTA
import com.contamovil.feature.contabilidad.export.PDF_VERTICAL
import com.contamovil.feature.contabilidad.export.PDF_HORIZONTAL
import com.contamovil.core.database.dao.CuentaDao
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.dao.AlmacenInventarioDao
import com.contamovil.core.database.dao.ClienteInventarioDao
import com.contamovil.core.database.dao.ConceptoInventarioDao
import com.contamovil.core.database.dao.ExistenciaInventarioDao
import com.contamovil.core.database.dao.MovimientoInventarioDao
import com.contamovil.core.database.dao.MovimientoInventarioConDetalles
import com.contamovil.core.database.dao.NuevaLineaMovimiento
import com.contamovil.core.database.dao.NuevoMovimientoInventario
import com.contamovil.core.database.dao.ProductoInventarioDao
import com.contamovil.core.database.dao.PrecioInventarioDao
import com.contamovil.core.database.entity.AlmacenEntity
import com.contamovil.core.database.entity.ClienteInventarioEntity
import com.contamovil.core.database.entity.ConceptoInventarioEntity
import com.contamovil.core.database.entity.ListaPrecioEntity
import com.contamovil.core.database.entity.PrecioProductoEntity
import com.contamovil.core.database.entity.ProductoEntity
import com.contamovil.core.database.inventory.InventarioPrecision
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExistenciaHistorica(
    val productoId: Long,
    val codigo: String,
    val producto: String,
    val unidadMedida: String,
    val almacenId: Long,
    val almacen: String,
    val cantidadE5: Long,
    val minimoE5: Long,
    val costoPromedioMicroCentavos: Long
)

data class LineaMovimientoFormulario(
    val id: Int,
    val productoId: Long? = null,
    val cantidad: String = "1",
    val costo: String = "0"
)

@HiltViewModel
class InventariosViewModel @Inject constructor(
    private val cuentaDao: CuentaDao,
    private val productosDao: ProductoInventarioDao,
    private val almacenesDao: AlmacenInventarioDao,
    private val existenciasDao: ExistenciaInventarioDao,
    private val clientesDao: ClienteInventarioDao,
    private val preciosDao: PrecioInventarioDao,
    private val movimientosDao: MovimientoInventarioDao,
    private val conceptosDao: ConceptoInventarioDao,
    private val fechaOperativaDao: com.contamovil.core.database.dao.FechaOperativaInventarioDao
) : ViewModel() {
    val cuentas = cuentaDao.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val productos = productosDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val almacenes = almacenesDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val existencias = existenciasDao.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val bajoMinimo = existenciasDao.observarBajoMinimo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val clientes = clientesDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val listasPrecios = preciosDao.observarListas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val precios = preciosDao.observarTodosLosPrecios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val movimientos = movimientosDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val conceptos = conceptosDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _movimientoDetalle = MutableStateFlow<MovimientoInventarioConDetalles?>(null)
    val movimientoDetalle: StateFlow<MovimientoInventarioConDetalles?> = _movimientoDetalle

    fun abrirDetalleMovimiento(movimientoId: Long) {
        _movimientoDetalle.value = null
        viewModelScope.launch {
            _movimientoDetalle.value = runCatching {
                movimientosDao.obtenerConDetalles(movimientoId)
            }.getOrNull()
        }
    }

    fun cerrarDetalleMovimiento() {
        _movimientoDetalle.value = null
    }

    private val _existenciasHistoricas = MutableStateFlow<List<ExistenciaHistorica>>(emptyList())
    val existenciasHistoricas: StateFlow<List<ExistenciaHistorica>> = _existenciasHistoricas

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje
    private val _fechaOperativa = MutableStateFlow<Long?>(null)
    val fechaOperativa: StateFlow<Long?> = _fechaOperativa

    init {
        viewModelScope.launch {
            try {
                _fechaOperativa.value = fechaOperativaDao.obtenerOInicializar(LocalDate.now().toEpochDay())
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo inicializar la fecha operativa."
            }
        }
    }

    fun limpiarMensaje() { _mensaje.value = null }

    fun avanzarFechaOperativa(nuevaFecha: Long) {
        viewModelScope.launch {
            try {
                fechaOperativaDao.avanzar(nuevaFecha, LocalDate.now().toEpochDay())
                _fechaOperativa.value = fechaOperativaDao.obtener()
                _mensaje.value = "Fecha operativa actualizada."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo actualizar la fecha operativa."
            }
        }
    }

    fun editarProducto(producto: ProductoEntity, codigo: String, nombre: String, unidad: String, permiteFraccion: Boolean) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank() && unidad.isNotBlank()) { "Completa código, nombre y unidad." }
                productosDao.actualizar(producto.copy(codigo=codigo.trim(), nombre=nombre.trim(),
                    unidadMedida=unidad.trim(), permiteFraccion=permiteFraccion, actualizadoEn=System.currentTimeMillis()))
                _mensaje.value = "Producto actualizado. La cuenta contable histórica se conserva."
            } catch (e: Exception) { _mensaje.value = e.message ?: "No se pudo actualizar el producto." }
        }
    }
    fun cambiarEstadoProducto(producto: ProductoEntity) {
        viewModelScope.launch {
            try {
                val ahora=System.currentTimeMillis()
                val filas=if(producto.activo) productosDao.desactivar(producto.id,ahora) else productosDao.activar(producto.id,ahora)
                check(filas==1); _mensaje.value=if(producto.activo) "Producto desactivado." else "Producto activado."
            } catch(e:Exception){ _mensaje.value=e.message ?: "No se pudo cambiar el estado del producto." }
        }
    }
    fun editarAlmacen(almacen: AlmacenEntity, codigo:String, nombre:String, ubicacion:String) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank()) { "Completa código y nombre." }
                almacenesDao.actualizar(almacen.copy(codigo=codigo.trim(),nombre=nombre.trim(),
                    ubicacion=ubicacion.trim().ifBlank{null},actualizadoEn=System.currentTimeMillis()))
                _mensaje.value="Almacén actualizado."
            } catch(e:Exception){ _mensaje.value=e.message ?: "No se pudo actualizar el almacén." }
        }
    }
    fun cambiarEstadoAlmacen(almacen:AlmacenEntity) {
        viewModelScope.launch {
            try {
                val ahora=System.currentTimeMillis()
                val filas=if(almacen.activo) almacenesDao.desactivar(almacen.id,ahora) else almacenesDao.activar(almacen.id,ahora)
                check(filas==1); _mensaje.value=if(almacen.activo) "Almacén desactivado." else "Almacén activado."
            } catch(e:Exception){ _mensaje.value=e.message ?: "No se pudo cambiar el estado del almacén." }
        }
    }
    fun editarConcepto(concepto:ConceptoInventarioEntity, descripcion:String) {
        viewModelScope.launch {
            try {
                require(descripcion.isNotBlank()) { "Escribe la descripción." }
                conceptosDao.actualizar(concepto.copy(descripcion=descripcion.trim(),actualizadoEn=System.currentTimeMillis()))
                _mensaje.value="Concepto actualizado; su categoría histórica se conserva."
            } catch(e:Exception){ _mensaje.value=e.message ?: "No se pudo actualizar el concepto." }
        }
    }
    fun cambiarEstadoConcepto(concepto:ConceptoInventarioEntity) {
        viewModelScope.launch {
            try {
                val ahora=System.currentTimeMillis()
                val filas=if(concepto.activo) conceptosDao.desactivar(concepto.id,ahora) else conceptosDao.activar(concepto.id,ahora)
                check(filas==1); _mensaje.value=if(concepto.activo) "Concepto desactivado." else "Concepto activado."
            } catch(e:Exception){ _mensaje.value=e.message ?: "No se pudo cambiar el estado del concepto." }
        }
    }

    fun crearProducto(codigo: String, nombre: String, unidad: String, permiteFraccion: Boolean, cuentaId: Long) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank() && unidad.isNotBlank()) {
                    "Completa el código, nombre y unidad de medida."
                }
                val cuenta = requireNotNull(cuentaDao.obtener(cuentaId)) { "Selecciona una cuenta contable válida." }
                require(cuenta.activa && cuenta.aceptaMovimientos) {
                    "La cuenta seleccionada está inactiva o no admite movimientos."
                }
                productosDao.insertar(
                    ProductoEntity(
                        codigo = codigo.trim(),
                        nombre = nombre.trim(),
                        unidadMedida = unidad.trim(),
                        permiteFraccion = permiteFraccion,
                        cuentaContableId = cuentaId,
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Producto registrado."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el producto. Comprueba que el código no esté repetido."
            }
        }
    }

    fun crearAlmacen(codigo: String, nombre: String, ubicacion: String) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank()) {
                    "Completa el código y nombre del almacén."
                }
                almacenesDao.insertar(
                    AlmacenEntity(
                        codigo = codigo.trim(),
                        nombre = nombre.trim(),
                        ubicacion = ubicacion.trim().ifBlank { null },
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Almacén registrado."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el almacén. Comprueba que el código no esté repetido."
            }
        }
    }

    fun registrarMovimiento(
        tipo: String,
        conceptoId: Long?,
        lineas: List<LineaMovimientoFormulario>,
        origenId: Long?,
        destinoId: Long?,
        numeroControl: String
    ) {
        viewModelScope.launch {
            try {
                require(numeroControl.isNotBlank()) { "Escribe el número de control del movimiento." }
                require(numeroControl.trim().length <= 64) { "El número de control no puede superar 64 caracteres." }
                require(conceptoId != null) { "Selecciona un concepto para el movimiento." }
                require(conceptos.value.any { it.id == conceptoId && it.activo && it.categoria == tipo }) {
                    "El concepto seleccionado no está activo o no corresponde a esta operación."
                }
                require(lineas.isNotEmpty()) { "Agrega al menos un producto al movimiento." }
                val lineasNuevas = lineas.mapIndexed { index, linea ->
                    val productoId = requireNotNull(linea.productoId) {
                        "Línea ${index + 1}: selecciona un producto."
                    }
                    val ficha = productos.value.firstOrNull { it.id == productoId }
                        ?: throw IllegalArgumentException("Línea ${index + 1}: el producto ya no está disponible.")
                    val cantidadE5 = InventarioPrecision.cantidadEscalada(
                        BigDecimal(linea.cantidad.replace(',', '.'))
                    )
                    require(ficha.permiteFraccion || cantidadE5 % InventarioPrecision.QUANTITY_SCALE == 0L) {
                        "Línea ${index + 1}: este producto solo admite cantidades enteras."
                    }
                    val valorTotalCentavos = if (tipo == "ENTRADA" || tipo == "AJUSTE_POSITIVO") {
                        BigDecimal(linea.costo.replace(',', '.'))
                            .multiply(BigDecimal(100))
                            .setScale(0, RoundingMode.HALF_UP)
                            .longValueExact()
                    } else null
                    require(valorTotalCentavos == null || valorTotalCentavos >= 0L) {
                        "Línea ${index + 1}: el valor total no puede ser negativo."
                    }
                    NuevaLineaMovimiento(
                        productoId = productoId,
                        cantidadMilli = cantidadE5 / 100L,
                        costoUnitarioCentavos = 0L,
                        cantidadE5 = cantidadE5,
                        valorTotalCentavos = valorTotalCentavos
                    )
                }
                require(lineasNuevas.map { it.productoId }.distinct().size == lineasNuevas.size) {
                    "No repitas un producto en el mismo movimiento; consolida sus cantidades."
                }
                movimientosDao.registrar(
                    NuevoMovimientoInventario(
                        tipo = tipo,
                        fecha = requireNotNull(_fechaOperativa.value) {
                            "La fecha operativa todavía se está inicializando. Inténtalo de nuevo."
                        },
                        almacenOrigenId = origenId,
                        almacenDestinoId = destinoId,
                        conceptoId = conceptoId,
                        numeroControl = numeroControl.trim(),
                        lineas = lineasNuevas
                    )
                )
                _mensaje.value = "Movimiento registrado correctamente."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el movimiento."
            }
        }
    }


    fun consultarExistenciasHistoricas(fechaCorte: Long, almacenId: Long?) {
        viewModelScope.launch {
            try {
                require(fechaCorte <= LocalDate.now().toEpochDay()) {
                    "La fecha de corte no puede superar el día actual."
                }
                val actuales = existenciasDao.observarTodas().first()
                // El ledger viene ordenado de más reciente a más antiguo. Partimos del saldo
                // actual y revertimos cada operación posterior a la fecha de corte.
                val ledger = movimientosDao.obtenerTodosConDetalles()
                val cantidades = mutableMapOf<Pair<Long, Long>, Long>()
                val costosMicro = mutableMapOf<Pair<Long, Long>, Long>()
                val minimos = mutableMapOf<Pair<Long, Long>, Long>()
                val claves = linkedSetOf<Pair<Long, Long>>()

                actuales.forEach { fila ->
                    val clave = fila.productoId to fila.almacenId
                    cantidades[clave] = if (fila.cantidadE5 != 0L) fila.cantidadE5
                        else Math.multiplyExact(fila.cantidadMilli, 100L)
                    val costoActual = if (fila.costoPromedioMicroCentavos != 0L) {
                        fila.costoPromedioMicroCentavos
                    } else {
                        Math.multiplyExact(fila.costoPromedioCentavos, 1_000_000L)
                    }
                    costosMicro[clave] = costoActual
                    minimos[clave] = fila.minimoE5
                    claves += clave
                }

                fun costoRegistrado(detalle: com.contamovil.core.database.entity.DetalleMovimientoInventarioEntity): Long =
                    if (detalle.costoUnitarioMicroCentavos != 0L) detalle.costoUnitarioMicroCentavos
                    else Math.multiplyExact(detalle.costoUnitarioCentavos, 1_000_000L)

                fun revertirEntrada(clave: Pair<Long, Long>, cantidad: Long, costoEntrada: Long) {
                    val cantidadPosterior = cantidades[clave] ?: 0L
                    val cantidadAnterior = Math.subtractExact(cantidadPosterior, cantidad)
                    require(cantidadAnterior >= 0L) {
                        "El historial de existencias contiene una entrada que no puede revertirse."
                    }
                    val costoPosterior = costosMicro[clave] ?: 0L
                    val costoAnterior = if (cantidadAnterior == 0L) {
                        0L
                    } else {
                        val valorPosterior = BigInteger.valueOf(cantidadPosterior)
                            .multiply(BigInteger.valueOf(costoPosterior))
                        val valorEntrada = BigInteger.valueOf(cantidad)
                            .multiply(BigInteger.valueOf(costoEntrada))
                        val valorAnterior = valorPosterior.subtract(valorEntrada)
                        require(valorAnterior.signum() >= 0) {
                            "No se pudo reconstruir el costo histórico de una entrada."
                        }
                        val divisor = BigInteger.valueOf(cantidadAnterior)
                        val partes = valorAnterior.divideAndRemainder(divisor)
                        (if (partes[1].shiftLeft(1) >= divisor) partes[0].add(BigInteger.ONE)
                        else partes[0]).longValueExact()
                    }
                    cantidades[clave] = cantidadAnterior
                    costosMicro[clave] = costoAnterior
                }

                fun revertirSalida(clave: Pair<Long, Long>, cantidad: Long, costoMovimiento: Long) {
                    val cantidadPosterior = cantidades[clave] ?: 0L
                    cantidades[clave] = Math.addExact(cantidadPosterior, cantidad)
                    // Si la salida agotó el saldo, el costo promedio actual quedó en cero;
                    // el detalle conserva el costo que tenía el almacén antes de agotarse.
                    if (cantidadPosterior == 0L) costosMicro[clave] = costoMovimiento
                }

                ledger.forEach { registro ->
                    val mov = registro.movimiento
                    registro.detalles.forEach { detalle ->
                        val cantidad = if (detalle.cantidadE5 != 0L) detalle.cantidadE5
                            else Math.multiplyExact(detalle.cantidadMilli, 100L)
                        val costo = costoRegistrado(detalle)
                        when (mov.tipo) {
                            "ENTRADA", "AJUSTE_POSITIVO" -> mov.almacenDestinoId?.let {
                                claves += detalle.productoId to it
                            }
                            "SALIDA", "AJUSTE_NEGATIVO" -> mov.almacenOrigenId?.let {
                                claves += detalle.productoId to it
                            }
                            "TRANSFERENCIA" -> {
                                mov.almacenOrigenId?.let { claves += detalle.productoId to it }
                                mov.almacenDestinoId?.let { claves += detalle.productoId to it }
                            }
                        }
                        if (mov.fecha <= fechaCorte) return@forEach
                        when (mov.tipo) {
                            "ENTRADA", "AJUSTE_POSITIVO" -> {
                                val destino = requireNotNull(mov.almacenDestinoId)
                                revertirEntrada(detalle.productoId to destino, cantidad, costo)
                            }
                            "SALIDA", "AJUSTE_NEGATIVO" -> {
                                val origen = requireNotNull(mov.almacenOrigenId)
                                revertirSalida(detalle.productoId to origen, cantidad, costo)
                            }
                            "TRANSFERENCIA" -> {
                                val origen = requireNotNull(mov.almacenOrigenId)
                                val destino = requireNotNull(mov.almacenDestinoId)
                                revertirSalida(detalle.productoId to origen, cantidad, costo)
                                revertirEntrada(detalle.productoId to destino, cantidad, costo)
                            }
                        }
                    }
                }

                val productosPorId = productos.value.associateBy { it.id }
                val almacenesPorId = almacenes.value.associateBy { it.id }
                _existenciasHistoricas.value = claves.asSequence()
                    .filter { almacenId == null || it.second == almacenId }
                    .mapNotNull { clave ->
                        val cantidad = cantidades[clave] ?: 0L
                        if (cantidad <= 0L) return@mapNotNull null
                        val producto = productosPorId[clave.first] ?: return@mapNotNull null
                        val almacen = almacenesPorId[clave.second] ?: return@mapNotNull null
                        ExistenciaHistorica(
                            productoId = producto.id,
                            codigo = producto.codigo,
                            producto = producto.nombre,
                            unidadMedida = producto.unidadMedida,
                            almacenId = almacen.id,
                            almacen = almacen.nombre,
                            cantidadE5 = cantidad,
                            minimoE5 = minimos[clave] ?: 0L,
                            costoPromedioMicroCentavos = costosMicro[clave] ?: 0L
                        )
                    }
                    .sortedWith(compareBy<ExistenciaHistorica> { it.almacen.lowercase() }.thenBy { it.producto.lowercase() })
                    .toList()
            } catch (e: Exception) {
                _existenciasHistoricas.value = emptyList()
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudieron reconstruir las existencias para esa fecha."
            }
        }
    }

    fun crearConcepto(categoria: String, descripcion: String) {
        viewModelScope.launch {
            try {
                val categorias = setOf("ENTRADA", "SALIDA", "AJUSTE_POSITIVO", "AJUSTE_NEGATIVO", "TRANSFERENCIA")
                require(categoria in categorias) { "Selecciona una categoría válida." }
                require(descripcion.isNotBlank()) { "Escribe la descripción del concepto." }
                conceptosDao.insertar(
                    ConceptoInventarioEntity(
                        categoria = categoria,
                        descripcion = descripcion.trim(),
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Concepto registrado."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el concepto. Comprueba que no esté repetido."
            }
        }
    }

    fun crearCliente(nombre: String, identificacion: String, telefono: String) {
        viewModelScope.launch {
            try {
                require(nombre.isNotBlank()) { "El nombre del cliente es obligatorio." }
                clientesDao.insertar(
                    ClienteInventarioEntity(
                        nombre = nombre.trim(),
                        identificacion = identificacion.trim().ifBlank { null },
                        telefono = telefono.trim().ifBlank { null },
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Cliente registrado."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el cliente. Comprueba la identificación."
            }
        }
    }

    fun crearListaPrecio(codigo: String, nombre: String) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank()) {
                    "Completa el código y nombre de la lista."
                }
                preciosDao.insertarLista(
                    ListaPrecioEntity(
                        codigo = codigo.trim(),
                        nombre = nombre.trim(),
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Lista de precios creada."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo crear la lista. Comprueba el código."
            }
        }
    }

    fun registrarPrecio(listaId: Long?, productoId: Long?, valor: String) {
        viewModelScope.launch {
            try {
                val lista = requireNotNull(listaId) { "Selecciona una lista de precios." }
                val producto = requireNotNull(productoId) { "Selecciona un producto." }
                val centavos = BigDecimal(valor.replace(',', '.'))
                    .multiply(BigDecimal(100))
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact()
                require(centavos >= 0L) { "El precio no puede ser negativo." }
                val hoy = LocalDate.now().toEpochDay()
                preciosDao.registrarPrecioSinSolapamiento(
                    PrecioProductoEntity(
                        listaPrecioId = lista,
                        productoId = producto,
                        precioCentavos = centavos,
                        vigenteDesde = hoy,
                        creadoEn = System.currentTimeMillis()
                    )
                )
                _mensaje.value = "Precio registrado y agregado al historial."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el precio."
            }
        }
    }

    fun actualizarMinimo(productoId: Long, almacenId: Long, valor: String) {
        viewModelScope.launch {
            try {
                val minimoE5 = BigDecimal(valor.replace(',', '.'))
                    .multiply(BigDecimal(InventarioPrecision.QUANTITY_SCALE))
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact()
                require(minimoE5 >= 0L) { "El mínimo no puede ser negativo." }
                existenciasDao.actualizarMinimo(
                    productoId, almacenId, minimoE5, minimoE5 / 100L, System.currentTimeMillis()
                ).also { filas ->
                    check(filas == 1) { "No se encontró el saldo que deseas actualizar." }
                }
                _mensaje.value = "Mínimo de existencias actualizado."
            } catch (e: Exception) {                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo actualizar el mínimo."
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventariosScreen(
    onVolverPanel: (() -> Unit)? = null,
    vm: InventariosViewModel = hiltViewModel()
) {
    val cuentas by vm.cuentas.collectAsState()
    val productos by vm.productos.collectAsState()
    val almacenes by vm.almacenes.collectAsState()
    val existencias by vm.existencias.collectAsState()
    val bajoMinimo by vm.bajoMinimo.collectAsState()
    val movimientos by vm.movimientos.collectAsState()
    val clientes by vm.clientes.collectAsState()
    val listasPrecios by vm.listasPrecios.collectAsState()
    val precios by vm.precios.collectAsState()
    val mensaje by vm.mensaje.collectAsState()
    val fechaOperativa by vm.fechaOperativa.collectAsState()
    val conceptos by vm.conceptos.collectAsState()
    val movimientoDetalle by vm.movimientoDetalle.collectAsState()
    var pestana by rememberSaveable { mutableStateOf("Resumen") }
    var configuracionPestana by rememberSaveable { mutableStateOf("Inicio") }
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(context) { PdfPreferencias.cargar(context) }
    var mostrarCincoDecimales by rememberSaveable { mutableStateOf(context.getSharedPreferences("inventario_formato", android.content.Context.MODE_PRIVATE).getBoolean("mostrar_cinco", true)) }
    var dialogoProducto by rememberSaveable { mutableStateOf(false) }
    var dialogoAlmacen by rememberSaveable { mutableStateOf(false) }
    var dialogoMovimiento by rememberSaveable { mutableStateOf(false) }
    var dialogoCliente by rememberSaveable { mutableStateOf(false) }
    var dialogoListaPrecio by rememberSaveable { mutableStateOf(false) }
    var dialogoPrecio by rememberSaveable { mutableStateOf(false) }
    var dialogoConcepto by rememberSaveable { mutableStateOf(false) }
    var editarMinimo by remember { mutableStateOf<com.contamovil.core.database.dao.ExistenciaResumen?>(null) }
    var productoEnEdicion by remember { mutableStateOf<ProductoEntity?>(null) }
    var almacenEnEdicion by remember { mutableStateOf<AlmacenEntity?>(null) }
    var conceptoEnEdicion by remember { mutableStateOf<ConceptoInventarioEntity?>(null) }

    InventarioFormato.mostrarCincoDecimales = mostrarCincoDecimales

    val pestanas = listOf("Resumen", "Movimientos", "Existencias", "Configuración")
    val descripcionesPestana = mapOf(
        "Resumen" to "Indicadores generales, productos, almacenes y alertas de existencias.",
        "Movimientos" to "Registra entradas, salidas, ajustes y transferencias; consulta el historial.",
        "Existencias" to "Consulta saldos por almacén y fecha, y genera informes valorizados en PDF.",
        "Configuración" to "Administra productos, almacenes, conceptos y preferencias de cantidades."
    )

    Scaffold(
        topBar = {
            Column {
                if (onVolverPanel != null) {
                    androidx.compose.material3.Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onVolverPanel) {
                                ContaMovilIcon(
                                    "back",
                                    modifier = Modifier.size(19.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                    contentDescription = "Volver a módulos"
                                )
                            }
                            Text(
                                "Inventarios",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                ScrollableTabRow(
                    selectedTabIndex = pestanas.indexOf(pestana),
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    edgePadding = 8.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                ) {
                    pestanas.forEach { item ->
                        Tab(
                            selected = pestana == item,
                            onClick = { pestana = item },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = {
                                ContaMovilIcon(
                                    when (item) {
                                        "Resumen" -> "analytics"
                                        "Movimientos" -> "refresh"
                                        "Existencias" -> "inventory"
                                        else -> "settings"
                                    },
                                    modifier = Modifier.size(20.dp),
                                    tint = if (pestana == item) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    secondaryTint = MaterialTheme.colorScheme.secondary,
                                    contentDescription = null
                                )
                            },
                            text = {
                                Text(
                                    item,
                                    fontWeight = if (pestana == item) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).pointerInput(pestana) {
                var desplazamiento = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount -> desplazamiento += dragAmount; change.consume() },
                    onDragEnd = {
                        if (desplazamiento <= -64f) pestana = when (pestana) {
                            "Resumen" -> "Movimientos"
                            "Movimientos" -> "Existencias"
                            "Existencias" -> "Configuración"
                            else -> "Configuración"
                        } else if (desplazamiento >= 64f) pestana = when (pestana) {
                            "Configuración" -> "Existencias"
                            "Existencias" -> "Movimientos"
                            "Movimientos" -> "Resumen"
                            else -> "Resumen"
                        }
                    }
                )
            },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                    Text(
                        pestana,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        descripcionesPestana[pestana].orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
            }
            when (pestana) {
                "Resumen" -> ResumenInventario(
                    productos.size, almacenes.size, existencias.size, bajoMinimo.size,
                    existencias, onMovimiento = { dialogoMovimiento = true }
                )
                "Movimientos" -> MovimientosOperativosScreen(
                    movimientos = movimientos,
                    fechaOperativa = fechaOperativa,
                    onCambiarFecha = vm::avanzarFechaOperativa,
                    onNuevoMovimiento = { dialogoMovimiento = true },
                    onAbrirDetalle = vm::abrirDetalleMovimiento
                )
                "Existencias" -> ExistenciasHistoricasScreen(
                    almacenes = almacenes,
                    existenciasActuales = existencias,
                    onEditarMinimo = { editarMinimo = it },
                    vm = vm
                )
                "Configuración" -> {
                    val opciones = listOf(
                        Triple("Productos", "inventory", "Catálogo, unidades y cuentas contables."),
                        Triple("Almacenes", "warehouse", "Administra ubicaciones y estados de almacén."),
                        Triple("Conceptos", "document", "Define las categorías de las operaciones."),
                        Triple("Formato", "palette", "Preferencias de presentación de cantidades.") ,
                        Triple("PDF", "document", "Plantilla, papel, orientación y datos empresariales del informe.")
                    )
                    if (configuracionPestana == "Inicio") {
                        Surface(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 5.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ) {
                            LazyColumn {
                                items(opciones, key = { it.first }) { (titulo, icono, descripcion) ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { configuracionPestana = titulo }
                                            .padding(horizontal = 13.dp, vertical = 9.dp),
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            androidx.compose.foundation.layout.Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                                ContaMovilIcon(
                                                    icono, Modifier.size(20.dp),
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    secondaryTint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        ContaMovilIcon("chevron-right", Modifier.size(19.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (titulo != opciones.last().first) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { configuracionPestana = "Inicio" }) {
                                    ContaMovilIcon("back", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.size(6.dp))
                                    Text("Configuración")
                                }
                                Text(" / $configuracionPestana", fontWeight = FontWeight.SemiBold)
                            }
                            when (configuracionPestana) {
                                "Productos" -> CatalogoProductos(productos, cuentas, onAgregar = { dialogoProducto = true }, onEditar = { productoEnEdicion = it }, onCambiarEstado = vm::cambiarEstadoProducto)
                                "Almacenes" -> CatalogoAlmacenes(almacenes, onAgregar = { dialogoAlmacen = true }, onEditar = { almacenEnEdicion = it }, onCambiarEstado = vm::cambiarEstadoAlmacen)
                                "Conceptos" -> ConceptosInventarioScreen(
                                    conceptos = conceptos,
                                    onAgregar = { dialogoConcepto = true },
                                    onEditar = { conceptoEnEdicion = it },
                                    onCambiarEstado = vm::cambiarEstadoConcepto
                                )
                                "PDF" -> PreferenciasPdfInventarioScreen()
                                "Formato" -> FormatoInventarioScreen(mostrarCincoDecimales) { valor ->
                                    mostrarCincoDecimales = valor
                                    context.getSharedPreferences("inventario_formato", android.content.Context.MODE_PRIVATE)
                                        .edit().putBoolean("mostrar_cinco", valor).apply()
                                }
                                else -> configuracionPestana = "Inicio"
                            }
                        }
                    }
                }
            }
        }
    }

    if (dialogoProducto) {
        ProductoDialog(
            cuentas = cuentas.filter { it.activa && it.aceptaMovimientos },
            onCerrar = { dialogoProducto = false },
            onGuardar = { codigo, nombre, unidad, fraccion, cuentaId ->
                vm.crearProducto(codigo, nombre, unidad, fraccion, cuentaId)
                dialogoProducto = false
            }
        )
    }
    if (dialogoConcepto) {
        ConceptoInventarioDialog(
            onCerrar = { dialogoConcepto = false },
            onGuardar = { categoria, descripcion ->
                vm.crearConcepto(categoria, descripcion)
                dialogoConcepto = false
            }
        )
    }
    if (dialogoAlmacen) {
        AlmacenDialog(
            onCerrar = { dialogoAlmacen = false },
            onGuardar = { codigo, nombre, ubicacion ->
                vm.crearAlmacen(codigo, nombre, ubicacion)
                dialogoAlmacen = false
            }
        )
    }

    productoEnEdicion?.let { producto ->
        EditarProductoDialog(producto, onCerrar = { productoEnEdicion = null }) { codigo, nombre, unidad, fraccion ->
            vm.editarProducto(producto, codigo, nombre, unidad, fraccion); productoEnEdicion = null
        }
    }
    almacenEnEdicion?.let { almacen ->
        EditarAlmacenDialog(almacen, onCerrar = { almacenEnEdicion = null }) { codigo, nombre, ubicacion ->
            vm.editarAlmacen(almacen, codigo, nombre, ubicacion); almacenEnEdicion = null
        }
    }
    conceptoEnEdicion?.let { concepto ->
        EditarConceptoDialog(concepto, onCerrar = { conceptoEnEdicion = null }) { descripcion ->
            vm.editarConcepto(concepto, descripcion); conceptoEnEdicion = null
        }
    }

    if (editarMinimo != null) {
        editarMinimo?.let { fila ->
            MinimoDialog(
                existencia = fila,
                onCerrar = { editarMinimo = null },
                onGuardar = { valor ->
                    vm.actualizarMinimo(fila.productoId, fila.almacenId, valor)
                    editarMinimo = null
                }
            )
        }
    }
    if (dialogoMovimiento) {
        MovimientoDialog(
            productos = productos.filter { it.activo },
            almacenes = almacenes.filter { it.activo },
            conceptos = conceptos.filter { it.activo },
            onCerrar = { dialogoMovimiento = false },
            onGuardar = { tipo, conceptoId, lineas, origen, destino, numeroControl ->
                vm.registrarMovimiento(tipo, conceptoId, lineas, origen, destino, numeroControl)
                dialogoMovimiento = false
            }
        )
    }
    if (dialogoCliente) {
        ClienteDialog(
            onCerrar = { dialogoCliente = false },
            onGuardar = { nombre, identificacion, telefono ->
                vm.crearCliente(nombre, identificacion, telefono)
                dialogoCliente = false
            }
        )
    }
    if (dialogoListaPrecio) {
        ListaPrecioDialog(
            onCerrar = { dialogoListaPrecio = false },
            onGuardar = { codigo, nombre ->
                vm.crearListaPrecio(codigo, nombre)
                dialogoListaPrecio = false
            }
        )
    }
    if (dialogoPrecio) {
        PrecioDialog(
            listas = listasPrecios.filter { it.activo },
            productos = productos.filter { it.activo },
            onCerrar = { dialogoPrecio = false },
            onGuardar = { lista, producto, valor ->
                vm.registrarPrecio(lista, producto, valor)
                dialogoPrecio = false
            }
        )
    }
    if (mensaje != null) {
        ContaMovilDialog(
            onDismissRequest = vm::limpiarMensaje,
            title = { Text("Inventarios") },
            text = { Text(mensaje.orEmpty()) },
            confirmButton = {
                TextButton(onClick = vm::limpiarMensaje) { Text("Aceptar") }
            }
        )
    }
    movimientoDetalle?.let { detalle ->
        MovimientoDetalleDialog(
            detalle = detalle,
            productos = productos,
            almacenes = almacenes,
            conceptos = conceptos,
            onCerrar = vm::cerrarDetalleMovimiento
        )
    }
}

@Composable
private fun ResumenInventario(
    totalProductos: Int,
    totalAlmacenes: Int,
    totalSaldos: Int,
    alertas: Int,
    existencias: List<com.contamovil.core.database.dao.ExistenciaResumen>,
    onMovimiento: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ContaMovilRikkaCard(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ContaMovilIcon(
                            "inventory",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            secondaryTint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "CONTROL DE INVENTARIO",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f)
                        )
                    }
                    Text(
                        "Todo bajo control.",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Consulta existencias, registra operaciones y detecta faltantes.",
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onMovimiento,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        ContaMovilIcon(
                            "add",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Registrar movimiento", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorInventario("Productos", totalProductos.toString(), Modifier.weight(1f))
                IndicadorInventario("Almacenes", totalAlmacenes.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorInventario("Saldos", totalSaldos.toString(), Modifier.weight(1f))
                IndicadorInventario("Bajo mínimo", alertas.toString(), Modifier.weight(1f),
                    alerta = alertas > 0)
            }
        }
        item {
            val valorNumerador = existencias.fold(BigInteger.ZERO) { total, fila ->
                total.add(
                    BigInteger.valueOf(fila.cantidadE5)
                        .multiply(BigInteger.valueOf(fila.costoPromedioMicroCentavos))
                )
            }
            val divisor = BigInteger.valueOf(InventarioPrecision.QUANTITY_SCALE)
                .multiply(BigInteger.valueOf(InventarioPrecision.MICRO_CENTAVOS_PER_CENTAVO))
            val partes = valorNumerador.divideAndRemainder(divisor)
            val valorInventario = (if (partes[1].shiftLeft(1) >= divisor) partes[0].add(BigInteger.ONE) else partes[0])
                .longValueExact()
            IndicadorInventario(
                "Valoración estimada",
                "${dineroTexto(valorInventario)} CUP",
                Modifier.fillMaxWidth()
            )
        }
        item {
            Text("Existencias recientes", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
        }
        if (existencias.isEmpty()) {
            item { TextoVacio("Todavía no hay existencias. Registra un producto, un almacén y una entrada.") }
        } else {
            items(existencias.take(30), key = { "${it.productoId}-${it.almacenId}" }) { fila ->
                ExistenciaCard(fila)
            }
        }
    }
}

@Composable
private fun IndicadorInventario(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    alerta: Boolean = false
) {
    ContaMovilRikkaCard(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alerta) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (alerta) MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                titulo.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (alerta) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                valor,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (alerta) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = if (alerta) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50)
            ) {}
        }
    }
}

@Composable
private fun CatalogoProductos(
    productos: List<ProductoEntity>,
    cuentas: List<CuentaEntity>,
    onAgregar: () -> Unit,
    onEditar: (ProductoEntity) -> Unit,
    onCambiarEstado: (ProductoEntity) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth().height(42.dp)) { Text("Nuevo producto") }
        Spacer(Modifier.height(6.dp))
        if (productos.isEmpty()) TextoVacio("Registra el catálogo de productos para comenzar.")
        else LazyColumn(
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(productos, key = { it.id }) { producto ->
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                ContaMovilIcon("package", Modifier.size(19.dp), MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(producto.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${producto.codigo} · ${producto.unidadMedida}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val cuenta = cuentas.firstOrNull { it.id == producto.cuentaContableId }
                            Text(
                                cuenta?.let { "Cuenta: ${it.codigo} · ${it.nombre}" } ?: "Cuenta contable pendiente de asignar",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(if (producto.activo) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall,
                                color = if (producto.activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            TextButton(onClick = { onEditar(producto) }) { Text("Editar") }
                            TextButton(onClick = { onCambiarEstado(producto) }) { Text(if(producto.activo) "Desactivar" else "Activar") }
                        }
                    }
                    if (producto != productos.lastOrNull()) HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp, end = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogoAlmacenes(
    almacenes: List<AlmacenEntity>,
    onAgregar: () -> Unit,
    onEditar: (AlmacenEntity) -> Unit,
    onCambiarEstado: (AlmacenEntity) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(10.dp)) {
        Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth().height(42.dp)) { Text("Nuevo almacén") }
        Spacer(Modifier.height(6.dp))
        if (almacenes.isEmpty()) TextoVacio("Registra al menos un almacén para controlar las existencias.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            items(almacenes, key = { it.id }) { almacen ->
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(modifier = Modifier.size(36.dp), shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                            androidx.compose.foundation.layout.Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                ContaMovilIcon("warehouse", Modifier.size(19.dp), MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(almacen.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${almacen.codigo} · ${almacen.ubicacion ?: "Sin ubicación"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (almacen.activo) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall,
                                color = if (almacen.activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            TextButton(onClick = { onEditar(almacen) }) { Text("Editar") }
                            TextButton(onClick = { onCambiarEstado(almacen) }) { Text(if(almacen.activo) "Desactivar" else "Activar") }
                        }
                    }
                    if (almacen != almacenes.lastOrNull()) HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp, end = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExistenciasScreen(
    existencias: List<com.contamovil.core.database.dao.ExistenciaResumen>,
    onEditarMinimo: (com.contamovil.core.database.dao.ExistenciaResumen) -> Unit
) {
    if (existencias.isEmpty()) {
        TextoVacio("Las existencias aparecerán cuando registres entradas de productos.")
    } else {
        LazyColumn(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(existencias, key = { "${it.productoId}-${it.almacenId}" }) { fila ->
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExistenciaCard(fila)
                    OutlinedButton(
                        onClick = { onEditarMinimo(fila) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Configurar mínimo") }
                }
            }
        }
    }
}

@Composable
private fun MinimoDialog(
    existencia: com.contamovil.core.database.dao.ExistenciaResumen,
    onCerrar: () -> Unit,
    onGuardar: (String) -> Unit
) {
    var valor by rememberSaveable(existencia.productoId, existencia.almacenId) {
        mutableStateOf(cantidadTextoE5(existencia.minimoE5))
    }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Existencia mínima") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${existencia.producto} · ${existencia.almacen}")
                OutlinedTextField(
                    value = valor,
                    onValueChange = { valor = it },
                    label = { Text("Cantidad mínima") },
                    singleLine = true
                )
            }
        },
        confirmButton = { Button(onClick = { onGuardar(valor) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun ClientesScreen(
    clientes: List<ClienteInventarioEntity>,
    onAgregar: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth()) { Text("Nuevo cliente") }
        Spacer(Modifier.height(10.dp))
        if (clientes.isEmpty()) TextoVacio("Registra clientes para asociarlos a las operaciones comerciales.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(clientes, key = { it.id }) { cliente ->
                ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(cliente.nombre, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text(cliente.identificacion ?: "Sin identificación",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!cliente.telefono.isNullOrBlank()) Text(cliente.telefono.orEmpty())
                    }
                }
            }
        }
    }
}

@Composable
private fun PreciosScreen(
    listas: List<ListaPrecioEntity>,
    precios: List<PrecioProductoEntity>,
    productos: List<ProductoEntity>,
    onNuevaLista: () -> Unit,
    onNuevoPrecio: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onNuevaLista, modifier = Modifier.fillMaxWidth()) {
                Text("Crear lista de precios")
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onNuevoPrecio,
                enabled = listas.any { it.activo } && productos.any { it.activo },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Asignar precio a producto") }
        }
        item { Text("Listas", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (listas.isEmpty()) item { TextoVacio("Todavía no hay listas de precios.") }
        else items(listas, key = { "lista-${it.id}" }) { lista ->
            ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(lista.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("${lista.codigo} · ${lista.moneda}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { HorizontalDivider() }
        item { Text("Historial de precios", modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (precios.isEmpty()) item { TextoVacio("Los precios registrados se conservarán con su fecha de vigencia.") }
        else items(precios, key = { "precio-${it.id}" }) { precio ->
            val producto = productos.firstOrNull { it.id == precio.productoId }?.nombre ?: "Producto"
            val lista = listas.firstOrNull { it.id == precio.listaPrecioId }?.nombre ?: "Lista"
            ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(producto, fontWeight = FontWeight.SemiBold)
                    Text(lista, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${dineroTexto(precio.precioCentavos)} CUP · desde ${fechaInventarioTexto(precio.vigenteDesde)}")
                }
            }
        }
    }}

@Composable
private fun ClienteDialog(
    onCerrar: () -> Unit,
    onGuardar: (String, String, String) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var identificacion by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo cliente") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(identificacion, { identificacion = it }, label = { Text("Identificación (opcional)") }, singleLine = true)
                OutlinedTextField(telefono, { telefono = it }, label = { Text("Teléfono (opcional)") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { onGuardar(nombre, identificacion, telefono) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun ListaPrecioDialog(
    onCerrar: () -> Unit,
    onGuardar: (String, String) -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nueva lista de precios") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código") }, singleLine = true)
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { onGuardar(codigo, nombre) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun PrecioDialog(
    listas: List<ListaPrecioEntity>,
    productos: List<ProductoEntity>,
    onCerrar: () -> Unit,
    onGuardar: (Long?, Long?, String) -> Unit
) {
    var listaId by rememberSaveable { mutableStateOf<Long?>(null) }
    var productoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var valor by rememberSaveable { mutableStateOf("") }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Asignar precio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectorIdInventario(
                    "Lista", listas.firstOrNull { it.id == listaId }?.nombre ?: "Seleccionar lista",
                    listas.map { it.id to it.nombre }, { listaId = it }
                )
                SelectorIdInventario(
                    "Producto", productos.firstOrNull { it.id == productoId }?.nombre ?: "Seleccionar producto",
                    productos.map { it.id to it.nombre }, { productoId = it }
                )
                OutlinedTextField(valor, { valor = it }, label = { Text("Precio unitario (CUP)") }, singleLine = true)
                Text("El precio comienza a regir desde hoy. No se permiten períodos solapados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onGuardar(listaId, productoId, valor) }) { Text("Guardar precio") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun MovimientosOperativosScreen(
    movimientos: List<com.contamovil.core.database.entity.MovimientoInventarioEntity>,
    fechaOperativa: Long?,
    onCambiarFecha: (Long) -> Unit,
    onNuevoMovimiento: () -> Unit,
    onAbrirDetalle: (Long) -> Unit
) {
    val context = LocalContext.current
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("Todos") }
    val filtros = listOf("Todos", "Entradas", "Salidas", "Ajustes", "Transferencias")
    val filtrados = remember(movimientos, busqueda, filtro) {
        val termino = busqueda.trim().lowercase()
        movimientos.filter { movimiento ->
            val tipo = movimiento.tipo
            val coincideTipo = when (filtro) {
                "Entradas" -> tipo == "ENTRADA"
                "Salidas" -> tipo == "SALIDA"
                "Ajustes" -> tipo.startsWith("AJUSTE")
                "Transferencias" -> tipo == "TRANSFERENCIA"
                else -> true
            }
            val coincideTexto = termino.isBlank() ||
                movimiento.numeroControl.orEmpty().lowercase().contains(termino) ||
                movimiento.numero.toString().contains(termino) ||
                tipo.replace('_', ' ').lowercase().contains(termino)
            coincideTipo && coincideTexto
        }
    }

    Column(Modifier.fillMaxSize()) {
        ContaMovilRikkaCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("FECHA OPERATIVA", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            fechaOperativa?.let { fechaInventarioTexto(it) } ?: "Preparando fecha…",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val inicial = fechaOperativa ?: LocalDate.now().toEpochDay()
                            val fecha = LocalDate.ofEpochDay(inicial)
                            PlatformDatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    onCambiarFecha(LocalDate.of(year, month + 1, day).toEpochDay())
                                },
                                fecha.year, fecha.monthValue - 1, fecha.dayOfMonth
                            ).apply {
                                datePicker.minDate = inicial * 86_400_000L
                                datePicker.maxDate = LocalDate.now().toEpochDay() * 86_400_000L
                            }.show()
                        },
                        enabled = fechaOperativa != null
                    ) { Text("Cambiar") }
                }
                Text(
                    "Fecha aplicada a los nuevos movimientos · solo permite avanzar hasta hoy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Button(
            onClick = onNuevoMovimiento,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(44.dp),
            enabled = fechaOperativa != null
        ) {
            ContaMovilIcon("add", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.size(8.dp))
            Text("Nuevo movimiento", fontWeight = FontWeight.SemiBold)
        }
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            singleLine = true,
            label = { Text("Buscar por control, número o tipo") }
        )
        ScrollableTabRow(
            selectedTabIndex = filtros.indexOf(filtro).coerceAtLeast(0),
            edgePadding = 12.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            filtros.forEach { opcion ->
                Tab(
                    selected = filtro == opcion,
                    onClick = { filtro = opcion },
                    text = {
                        Text(
                            opcion,
                            fontWeight = if (filtro == opcion) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Text("Historial de movimientos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${filtrados.size} registros", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HistorialMovimientos(filtrados, onAbrirDetalle)
    }
}

@Composable
private fun HistorialMovimientos(
    movimientos: List<com.contamovil.core.database.entity.MovimientoInventarioEntity>,
    onAbrirDetalle: (Long) -> Unit
) {
    if (movimientos.isEmpty()) {
        TextoVacio("Los movimientos de entrada, salida, ajustes y transferencias aparecerán aquí.")
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(movimientos, key = { it.id }) { movimiento ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onAbrirDetalle(movimiento.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Control ${movimiento.numeroControl ?: "—"} · Sec. #${movimiento.numero}",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(movimiento.tipo.replace('_', ' '),
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Text(fechaInventarioTexto(movimiento.fecha),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun MovimientoDetalleDialog(
    detalle: MovimientoInventarioConDetalles,
    productos: List<ProductoEntity>,
    almacenes: List<AlmacenEntity>,
    conceptos: List<ConceptoInventarioEntity>,
    onCerrar: () -> Unit
) {
    val movimiento = detalle.movimiento
    val concepto = conceptos.firstOrNull { it.id == movimiento.conceptoId }?.descripcion ?: "Concepto no disponible"
    val origen = almacenes.firstOrNull { it.id == movimiento.almacenOrigenId }?.nombre
    val destino = almacenes.firstOrNull { it.id == movimiento.almacenDestinoId }?.nombre
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Detalle de operación", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Control ${movimiento.numeroControl ?: "—"} · Sec. #${movimiento.numero}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onCerrar) { Text("Cerrar") }
                }
                HorizontalDivider()
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(movimiento.tipo.replace('_', ' '), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Fecha: ${fechaInventarioTexto(movimiento.fecha)}")
                            Text("Concepto: $concepto")
                            origen?.let { Text("Almacén de origen: $it") }
                            destino?.let { Text("Almacén de destino: $it") }
                            movimiento.referencia?.takeIf { it.isNotBlank() }?.let { Text("Referencia: $it") }
                            movimiento.observaciones?.takeIf { it.isNotBlank() }?.let { Text("Observaciones: $it") }
                        }
                    }
                    Text("PRODUCTOS DE LA OPERACIÓN", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    detalle.detalles.forEachIndexed { index, linea ->
                        val producto = productos.firstOrNull { it.id == linea.productoId }
                        val cantidadE5 = if (linea.cantidadE5 != 0L) linea.cantidadE5 else linea.cantidadMilli * 100L
                        ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("${index + 1}. ${producto?.nombre ?: "Producto no disponible"}",
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(producto?.codigo ?: "Código no disponible",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall)
                                Text("Cantidad: ${BigDecimal.valueOf(cantidadE5, 5).stripTrailingZeros().toPlainString()} ${producto?.unidadMedida.orEmpty()}",
                                    fontWeight = FontWeight.Bold)
                                Text("Costo unitario aplicado: ${dineroTexto(linea.costoUnitarioCentavos)} CUP",
                                    style = MaterialTheme.typography.bodySmall)
                                linea.precioUnitarioCentavos?.let {
                                    Text("Precio unitario registrado: ${dineroTexto(it)} CUP",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Text("${detalle.detalles.size} línea(s) de producto",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ExistenciaCard(fila: com.contamovil.core.database.dao.ExistenciaResumen) {
    val bajo = fila.cantidadE5 <= fila.minimoE5
    ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(fila.producto, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Text("${fila.codigo} · ${fila.almacen}",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Disponible: ${cantidadTextoE5(fila.cantidadE5)} ${fila.unidadMedida}")
                Text(if (bajo) "Bajo mínimo" else "Normal",
                    color = if (bajo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium)
            }
            Text("Mínimo: ${cantidadTextoE5(fila.minimoE5)} · Costo medio: ${dineroTexto(InventarioPrecision.costoEnCentavos(fila.costoPromedioMicroCentavos))} CUP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TextoVacio(texto: String) {
    ContaMovilEmptyState(
        title = "Sin registros",
        description = texto,
        icon = "inventory"
    )
}

@Composable
private fun ProductoDialog(
    cuentas: List<CuentaEntity>,
    onCerrar: () -> Unit,
    onGuardar: (String, String, String, Boolean, Long) -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var unidad by rememberSaveable { mutableStateOf("unidad") }
    var fraccion by rememberSaveable { mutableStateOf(false) }
    var cuentaId by rememberSaveable { mutableStateOf<Long?>(null) }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código") }, singleLine = true)
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(unidad, { unidad = it }, label = { Text("Unidad de medida") }, singleLine = true)
                SelectorIdInventario(
                    "Cuenta contable",
                    cuentas.firstOrNull { it.id == cuentaId }?.let { "${it.codigo} · ${it.nombre}" } ?: "Seleccionar cuenta hoja",
                    cuentas.map { it.id to "${it.codigo} · ${it.nombre}" },
                    { cuentaId = it }
                )
                Row {
                    TextButton(onClick = { fraccion = !fraccion }) {
                        Text(if (fraccion) "✓ Permite fracciones" else "Permite fracciones")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { cuentaId?.let { onGuardar(codigo, nombre, unidad, fraccion, it) } }, enabled = cuentaId != null && codigo.isNotBlank() && nombre.isNotBlank() && unidad.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun AlmacenDialog(
    onCerrar: () -> Unit,
    onGuardar: (String, String, String) -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var ubicacion by rememberSaveable { mutableStateOf("") }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo almacén") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código") }, singleLine = true)
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(ubicacion, { ubicacion = it }, label = { Text("Ubicación (opcional)") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { onGuardar(codigo, nombre, ubicacion) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

@Composable
private fun MovimientoDialog(
    productos: List<ProductoEntity>,
    almacenes: List<AlmacenEntity>,
    conceptos: List<ConceptoInventarioEntity>,
    onCerrar: () -> Unit,
    onGuardar: (String, Long, List<LineaMovimientoFormulario>, Long?, Long?, String) -> Unit
) {
    val categorias = listOf(
        "ENTRADA" to "Entrada",
        "SALIDA" to "Salida",
        "AJUSTE_POSITIVO" to "Ajuste (+)",
        "AJUSTE_NEGATIVO" to "Ajuste (-)",
        "TRANSFERENCIA" to "Transferencia"
    )
    var numeroControl by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf("ENTRADA") }
    var conceptoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var origenId by rememberSaveable { mutableStateOf<Long?>(null) }
    var destinoId by rememberSaveable { mutableStateOf<Long?>(null) }
    val conceptosTipo = conceptos.filter { it.activo && it.categoria == tipo }
    val conceptoSeleccionado = conceptosTipo.firstOrNull { it.id == conceptoId }
    val lineas = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateListOf(LineaMovimientoFormulario(1))
    }
    var siguienteId by remember { mutableStateOf(2) }
    val necesitaOrigen = tipo in setOf("SALIDA", "AJUSTE_NEGATIVO", "TRANSFERENCIA")
    val necesitaDestino = tipo in setOf("ENTRADA", "AJUSTE_POSITIVO", "TRANSFERENCIA")
    val puedeRegistrar = numeroControl.isNotBlank() &&
        conceptoSeleccionado?.activo == true &&
        (!necesitaOrigen || origenId != null) &&
        (!necesitaDestino || destinoId != null) &&
        lineas.isNotEmpty() && lineas.all { it.productoId != null }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Nuevo movimiento", style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold)
                        Text("Registro operativo · Fecha de la jornada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onCerrar) { Text("Cerrar") }
                }
                HorizontalDivider()
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TIPO DE OPERACIÓN", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    ScrollableTabRow(
                        selectedTabIndex = categorias.indexOfFirst { it.first == tipo }.coerceAtLeast(0),
                        edgePadding = 0.dp
                    ) {
                        categorias.forEach { (clave, etiqueta) ->
                            Tab(
                                selected = tipo == clave,
                                onClick = {
                                    tipo = clave
                                    conceptoId = null
                                    origenId = null
                                    destinoId = null
                                },
                                text = { Text(etiqueta, fontWeight = if (tipo == clave) FontWeight.Bold else FontWeight.Medium) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = numeroControl,
                        onValueChange = { numeroControl = it.take(64) },
                        label = { Text("Número de control") },
                        supportingText = { Text("Se conserva como texto, incluidos los ceros iniciales.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (conceptosTipo.isEmpty()) {
                        Text(
                            "No hay conceptos activos para esta operación. Configúralos en Inventarios → Configuración → Conceptos.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        SelectorIdInventario(
                            "Concepto",
                            conceptoSeleccionado?.descripcion ?: "Seleccionar concepto",
                            conceptosTipo.map { it.id to it.descripcion },
                            { conceptoId = it }
                        )
                    }
                    if (necesitaOrigen) {
                        SelectorIdInventario(
                            "Almacén de origen",
                            almacenes.firstOrNull { it.id == origenId }?.nombre ?: "Seleccionar origen",
                            almacenes.map { it.id to it.nombre },
                            { origenId = it }
                        )
                    }
                    if (necesitaDestino) {
                        SelectorIdInventario(
                            "Almacén de destino",
                            almacenes.firstOrNull { it.id == destinoId }?.nombre ?: "Seleccionar destino",
                            almacenes.map { it.id to it.nombre },
                            { destinoId = it }
                        )
                    }
                    Text("PRODUCTOS", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    lineas.forEachIndexed { index, linea ->
                        ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text("Línea ${index + 1}", fontWeight = FontWeight.SemiBold)
                                    if (lineas.size > 1) {
                                        TextButton(onClick = { lineas.removeAt(index) }) { Text("Quitar") }
                                    }
                                }
                                SelectorIdInventario(
                                    "Producto",
                                    productos.firstOrNull { it.id == linea.productoId }?.let { "${it.codigo} · ${it.nombre}" }
                                        ?: "Seleccionar producto",
                                    productos.map { it.id to "${it.codigo} · ${it.nombre}" },
                                    { id -> lineas[index] = linea.copy(productoId = id) }
                                )
                                OutlinedTextField(
                                    value = linea.cantidad,
                                    onValueChange = { lineas[index] = linea.copy(cantidad = it) },
                                    label = { Text("Cantidad") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (tipo in setOf("ENTRADA", "AJUSTE_POSITIVO")) {
                                    val costoUnitarioCalculado = runCatching {
                                        val cantidad = BigDecimal(linea.cantidad.replace(',', '.'))
                                        require(cantidad.signum() > 0)
                                        BigDecimal(linea.costo.replace(',', '.'))
                                            .divide(cantidad, 5, RoundingMode.HALF_UP)
                                            .stripTrailingZeros().toPlainString()
                                    }.getOrDefault("")
                                    OutlinedTextField(
                                        value = linea.costo,
                                        onValueChange = { lineas[index] = linea.copy(costo = it) },
                                        label = { Text("Valor total (CUP)") },
                                        supportingText = { Text("Importe total; se contabiliza redondeado a centavos.") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = costoUnitarioCalculado,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Costo unitario calculado (CUP)") },
                                        supportingText = { Text("Calculado según cantidad e importe total, hasta cinco decimales.") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { lineas.add(LineaMovimientoFormulario(siguienteId++)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = productos.isNotEmpty()
                    ) { Text("Añadir producto") }
                    Text(
                        "Las transferencias se registran en una sola operación y conservan el costo promedio del almacén de origen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, androidx.compose.ui.Alignment.End)
                ) {
                    TextButton(onClick = onCerrar) { Text("Cancelar") }
                    Button(
                        onClick = {
                            val concepto = conceptoId ?: return@Button
                            onGuardar(
                                tipo, concepto, lineas.toList(),
                                if (necesitaOrigen) origenId else null,
                                if (necesitaDestino) destinoId else null,
                                numeroControl
                            )
                        },
                        enabled = puedeRegistrar
                    ) { Text("Registrar movimiento") }
                }
            }
        }
    }
}

@Composable
private fun SelectorInventario(
    etiqueta: String,
    valor: String,
    opciones: List<String>,
    onSeleccionar: (String) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        OutlinedButton(onClick = { expandido = true }, modifier = Modifier.fillMaxWidth()) {
            Text(valor)
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = { onSeleccionar(opcion); expandido = false }
                )
            }
        }
    }
}

@Composable
private fun SelectorIdInventario(
    etiqueta: String,
    valor: String,
    opciones: List<Pair<Long, String>>,
    onSeleccionar: (Long) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        OutlinedButton(onClick = { expandido = true }, modifier = Modifier.fillMaxWidth()) {
            Text(valor)
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { (id, texto) ->
                DropdownMenuItem(
                    text = { Text(texto) },
                    onClick = { onSeleccionar(id); expandido = false }
                )
            }
        }
    }
}

private fun fechaInventarioTexto(fechaEpochDay: Long): String =
    LocalDate.ofEpochDay(fechaEpochDay).format(DateTimeFormatter.ofPattern("dd/MM/uuuu"))

private fun cantidadTexto(milli: Long): String = BigDecimal.valueOf(milli, 3).stripTrailingZeros().toPlainString()

private fun cantidadTextoE5(escala: Long): String {
    val valor = BigDecimal.valueOf(escala, 5)
    return if (InventarioFormato.mostrarCincoDecimales) valor.stripTrailingZeros().toPlainString()
    else valor.setScale(2, RoundingMode.HALF_UP).toPlainString()
}

private object InventarioFormato { var mostrarCincoDecimales: Boolean = true }

private fun dineroTexto(centavos: Long): String =
    BigDecimal.valueOf(centavos, 2).setScale(2, RoundingMode.HALF_UP).toPlainString()

@Composable
private fun ConceptosInventarioScreen(
    conceptos: List<ConceptoInventarioEntity>,
    onAgregar: () -> Unit,
    onEditar: (ConceptoInventarioEntity) -> Unit,
    onCambiarEstado: (ConceptoInventarioEntity) -> Unit
) {
    val categorias = listOf(
        "ENTRADA" to "Entrada",
        "SALIDA" to "Salida",
        "AJUSTE_POSITIVO" to "Ajuste (+)",
        "AJUSTE_NEGATIVO" to "Ajuste (-)",
        "TRANSFERENCIA" to "Transferencia"
    )
    var categoria by rememberSaveable { mutableStateOf("ENTRADA") }
    val filtrados = conceptos.filter { it.categoria == categoria }
    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = categorias.indexOfFirst { it.first == categoria }.coerceAtLeast(0),
            edgePadding = 12.dp
        ) {
            categorias.forEach { (clave, titulo) ->
                Tab(
                    selected = categoria == clave,
                    onClick = { categoria = clave },
                    text = { Text(titulo, fontWeight = if (categoria == clave) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth()) {
                ContaMovilIcon(
                    "add",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.size(8.dp))
                Text("Nuevo concepto")
            }
            Spacer(Modifier.height(10.dp))
            if (filtrados.isEmpty()) {
                TextoVacio("Todavía no hay conceptos para esta operación.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtrados, key = { it.id }) { concepto ->
                        ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Text(concepto.descripcion, fontWeight = FontWeight.SemiBold)
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                    Text(if (concepto.activo) "Activo" else "Inactivo", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row { TextButton(onClick={onEditar(concepto)}) { Text("Editar") }; TextButton(onClick={onCambiarEstado(concepto)}) { Text(if(concepto.activo) "Desactivar" else "Activar") } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConceptoInventarioDialog(
    onCerrar: () -> Unit,
    onGuardar: (String, String) -> Unit
) {
    val categorias = listOf(
        "ENTRADA" to "Entrada",
        "SALIDA" to "Salida",
        "AJUSTE_POSITIVO" to "Ajuste (+)",
        "AJUSTE_NEGATIVO" to "Ajuste (-)",
        "TRANSFERENCIA" to "Transferencia"
    )
    var categoria by rememberSaveable { mutableStateOf("ENTRADA") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    ContaMovilDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo concepto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("La categoría determina el tipo de movimiento.")
                categorias.forEach { (clave, titulo) ->
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = categoria == clave,
                            onClick = { categoria = clave }
                        )
                        Text(titulo, fontWeight = if (categoria == clave) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Descripción del concepto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGuardar(categoria, descripcion) },
                enabled = descripcion.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}


@Composable
private fun EditarProductoDialog(producto: ProductoEntity, onCerrar: () -> Unit, onGuardar: (String,String,String,Boolean)->Unit) {
    var codigo by rememberSaveable(producto.id) { mutableStateOf(producto.codigo) }
    var nombre by rememberSaveable(producto.id) { mutableStateOf(producto.nombre) }
    var unidad by rememberSaveable(producto.id) { mutableStateOf(producto.unidadMedida) }
    var fraccion by rememberSaveable(producto.id) { mutableStateOf(producto.permiteFraccion) }
    ContaMovilDialog(onDismissRequest=onCerrar,title={Text("Editar producto")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(codigo,{codigo=it},label={Text("Código")},singleLine=true)
            OutlinedTextField(nombre,{nombre=it},label={Text("Nombre")},singleLine=true)
            OutlinedTextField(unidad,{unidad=it},label={Text("Unidad de medida")},singleLine=true)
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(checked=fraccion,onCheckedChange={fraccion=it})
                Text("Permite cantidades fraccionarias")
            }
            Text("La cuenta contable asociada se conserva para proteger el historial.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(onClick={onGuardar(codigo,nombre,unidad,fraccion)}){Text("Guardar")}},dismissButton={TextButton(onClick=onCerrar){Text("Cancelar")}})
}
@Composable
private fun EditarAlmacenDialog(almacen: AlmacenEntity, onCerrar:()->Unit, onGuardar:(String,String,String)->Unit) {
    var codigo by rememberSaveable(almacen.id){mutableStateOf(almacen.codigo)}
    var nombre by rememberSaveable(almacen.id){mutableStateOf(almacen.nombre)}
    var ubicacion by rememberSaveable(almacen.id){mutableStateOf(almacen.ubicacion.orEmpty())}
    ContaMovilDialog(onDismissRequest=onCerrar,title={Text("Editar almacén")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedTextField(codigo,{codigo=it},label={Text("Código")},singleLine=true)
            OutlinedTextField(nombre,{nombre=it},label={Text("Nombre")},singleLine=true)
            OutlinedTextField(ubicacion,{ubicacion=it},label={Text("Ubicación")},singleLine=true)
        }
    },confirmButton={TextButton(onClick={onGuardar(codigo,nombre,ubicacion)}){Text("Guardar")}},dismissButton={TextButton(onClick=onCerrar){Text("Cancelar")}})
}
@Composable
private fun EditarConceptoDialog(concepto:ConceptoInventarioEntity,onCerrar:()->Unit,onGuardar:(String)->Unit){
    var descripcion by rememberSaveable(concepto.id){mutableStateOf(concepto.descripcion)}
    ContaMovilDialog(onDismissRequest=onCerrar,title={Text("Editar concepto")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("Categoría: ${concepto.categoria}. Se conserva para no reinterpretar movimientos anteriores.")
            OutlinedTextField(descripcion,{descripcion=it},label={Text("Descripción")},singleLine=true)
        }
    },confirmButton={TextButton(onClick={onGuardar(descripcion)}){Text("Guardar")}},dismissButton={TextButton(onClick=onCerrar){Text("Cancelar")}})
}


@Composable
private fun PreferenciasPdfInventarioScreen() {
    val context = LocalContext.current
    val pdf = PdfPreferencias.config
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Personalización de informes PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Estas preferencias se comparten con los informes de Contabilidad e Inventarios.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tamaño de papel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                listOf(PDF_A4 to "A4", PDF_CARTA to "Carta").forEach { (valor, etiqueta) ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(
                            selected = pdf.tamanoPapel == valor,
                            onClick = { PdfPreferencias.guardarTamanoPapel(context, valor) }
                        )
                        Text(etiqueta)
                    }
                }
                HorizontalDivider()
                Text("Orientación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                listOf(PDF_VERTICAL to "Vertical", PDF_HORIZONTAL to "Horizontal").forEach { (valor, etiqueta) ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(
                            selected = pdf.orientacion == valor,
                            onClick = { PdfPreferencias.guardarOrientacion(context, valor) }
                        )
                        Text(etiqueta)
                    }
                }
                HorizontalDivider()
                Text("Plantilla", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                listOf(
                    PDF_CLASICA to "Clásica",
                    PDF_INSTITUCIONAL to "Institucional",
                    PDF_COMPACTA to "Compacta"
                ).forEach { (valor, etiqueta) ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(
                            selected = pdf.plantilla == valor,
                            onClick = { PdfPreferencias.guardarPlantilla(context, valor) }
                        )
                        Text(etiqueta)
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = pdf.mostrarLogo,
                        onCheckedChange = { PdfPreferencias.guardarMostrarLogo(context, it) }
                    )
                    Text("Mostrar logotipo de la empresa")
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(
                        checked = pdf.mostrarDireccion,
                        onCheckedChange = { PdfPreferencias.guardarMostrarDireccion(context, it) }
                    )
                    Text("Mostrar dirección de la empresa")
                }
            }
        }
        Text("El nombre y el logotipo se toman de Empresa → Perfil empresarial.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FormatoInventarioScreen(mostrarCincoDecimales: Boolean, onCambiar: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ContaMovilRikkaCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Precisión de cantidades", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("La cantidad se conserva internamente con cinco decimales. Esta opción solo cambia su presentación.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(if (mostrarCincoDecimales) "Mostrar valor completo" else "Redondear a 2 decimales", fontWeight = FontWeight.SemiBold)
                        Text(if (mostrarCincoDecimales) "Ejemplo: 12,34567" else "Ejemplo: 12,35",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = mostrarCincoDecimales, onCheckedChange = onCambiar)
                }
            }
        }
    }
}
