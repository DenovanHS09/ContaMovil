package com.contamovil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.core.database.dao.AlmacenInventarioDao
import com.contamovil.core.database.dao.ExistenciaInventarioDao
import com.contamovil.core.database.dao.MovimientoInventarioDao
import com.contamovil.core.database.dao.NuevaLineaMovimiento
import com.contamovil.core.database.dao.NuevoMovimientoInventario
import com.contamovil.core.database.dao.ProductoInventarioDao
import com.contamovil.core.database.entity.AlmacenEntity
import com.contamovil.core.database.entity.ProductoEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class InventariosViewModel @Inject constructor(
    private val productosDao: ProductoInventarioDao,
    private val almacenesDao: AlmacenInventarioDao,
    private val existenciasDao: ExistenciaInventarioDao,
    movimientosDao: MovimientoInventarioDao
) : ViewModel() {
    val productos = productosDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val almacenes = almacenesDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val existencias = existenciasDao.observarTodas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val bajoMinimo = existenciasDao.observarBajoMinimo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val movimientos = movimientosDao.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje

    fun limpiarMensaje() { _mensaje.value = null }

    fun crearProducto(codigo: String, nombre: String, unidad: String, permiteFraccion: Boolean) {
        viewModelScope.launch {
            try {
                require(codigo.isNotBlank() && nombre.isNotBlank() && unidad.isNotBlank()) {
                    "Completa el código, nombre y unidad de medida."
                }
                productosDao.insertar(
                    ProductoEntity(
                        codigo = codigo.trim(),
                        nombre = nombre.trim(),
                        unidadMedida = unidad.trim(),
                        permiteFraccion = permiteFraccion,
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
        productoId: Long?,
        cantidad: String,
        costo: String,
        origenId: Long?,
        destinoId: Long?
    ) {
        viewModelScope.launch {
            try {
                val producto = requireNotNull(productoId) { "Selecciona un producto." }
                val cantidadMilli = BigDecimal(cantidad.replace(',', '.'))
                    .multiply(BigDecimal(1_000))
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact()
                require(cantidadMilli > 0L) { "La cantidad debe ser mayor que cero." }
                val ficha = productos.value.firstOrNull { it.id == producto }
                    ?: throw IllegalArgumentException("El producto seleccionado ya no está disponible.")
                require(ficha.permiteFraccion || cantidadMilli % 1_000L == 0L) {
                    "Este producto solo admite cantidades enteras."
                }
                val costoCentavos = if (tipo == "ENTRADA" || tipo == "AJUSTE_POSITIVO") {
                    BigDecimal(costo.replace(',', '.'))
                        .multiply(BigDecimal(100))
                        .setScale(0, RoundingMode.UNNECESSARY)
                        .longValueExact()
                } else 0L
                require(costoCentavos >= 0L) { "El costo no puede ser negativo." }

                movimientosDao.registrar(
                    NuevoMovimientoInventario(
                        tipo = tipo,
                        fecha = LocalDate.now().toEpochDay(),
                        almacenOrigenId = origenId,
                        almacenDestinoId = destinoId,
                        lineas = listOf(
                            NuevaLineaMovimiento(producto, cantidadMilli, costoCentavos)
                        )
                    )
                )
                _mensaje.value = "Movimiento registrado correctamente."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo registrar el movimiento."
            }
        }
    }

    fun actualizarMinimo(productoId: Long, almacenId: Long, valor: String) {
        viewModelScope.launch {
            try {
                val minimo = BigDecimal(valor.replace(',', '.'))
                    .multiply(BigDecimal(1_000))
                    .setScale(0, RoundingMode.UNNECESSARY)
                    .longValueExact()
                require(minimo >= 0L) { "El mínimo no puede ser negativo." }
                existenciasDao.actualizarMinimo(
                    productoId, almacenId, minimo, System.currentTimeMillis()
                ).also { filas ->
                    check(filas == 1) { "No se encontró el saldo que deseas actualizar." }
                }
                _mensaje.value = "Mínimo de existencias actualizado."
            } catch (e: Exception) {
                _mensaje.value = e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo actualizar el mínimo."
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventariosScreen(
    onVolverPanel: () -> Unit,
    vm: InventariosViewModel = hiltViewModel()
) {
    val productos by vm.productos.collectAsState()
    val almacenes by vm.almacenes.collectAsState()
    val existencias by vm.existencias.collectAsState()
    val bajoMinimo by vm.bajoMinimo.collectAsState()
    val movimientos by vm.movimientos.collectAsState()
    val mensaje by vm.mensaje.collectAsState()
    var pestana by rememberSaveable { mutableStateOf("Resumen") }
    var dialogoProducto by rememberSaveable { mutableStateOf(false) }
    var dialogoAlmacen by rememberSaveable { mutableStateOf(false) }
    var dialogoMovimiento by rememberSaveable { mutableStateOf(false) }
    var editarMinimo by remember { mutableStateOf<com.contamovil.core.database.dao.ExistenciaResumen?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Inventarios")
                        Text(
                            "Productos, almacenes y control de existencias",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onVolverPanel) { Text("Volver") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val pestanas = listOf("Resumen", "Productos", "Almacenes", "Existencias", "Movimientos")
            ScrollableTabRow(selectedTabIndex = pestanas.indexOf(pestana)) {
                pestanas.forEach { item ->
                    Tab(
                        selected = pestana == item,
                        onClick = { pestana = item },
                        text = { Text(item) }
                    )
                }
            }
            when (pestana) {
                "Resumen" -> ResumenInventario(
                    productos.size, almacenes.size, existencias.size, bajoMinimo.size,
                    existencias, onMovimiento = { dialogoMovimiento = true }
                )
                "Productos" -> CatalogoProductos(
                    productos, onAgregar = { dialogoProducto = true }
                )
                "Almacenes" -> CatalogoAlmacenes(
                    almacenes, onAgregar = { dialogoAlmacen = true }
                )
                "Existencias" -> ExistenciasScreen(
                    existencias, onEditarMinimo = { editarMinimo = it }
                )
                else -> HistorialMovimientos(movimientos)
            }
        }
    }

    if (dialogoProducto) {
        ProductoDialog(
            onCerrar = { dialogoProducto = false },
            onGuardar = { codigo, nombre, unidad, fraccion ->
                vm.crearProducto(codigo, nombre, unidad, fraccion)
                dialogoProducto = false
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
            onCerrar = { dialogoMovimiento = false },
            onGuardar = { tipo, producto, cantidad, costo, origen, destino ->
                vm.registrarMovimiento(tipo, producto, cantidad, costo, origen, destino)
                dialogoMovimiento = false
            }
        )
    }
    if (mensaje != null) {
        AlertDialog(
            onDismissRequest = vm::limpiarMensaje,
            title = { Text("Inventarios") },
            text = { Text(mensaje.orEmpty()) },
            confirmButton = {
                TextButton(onClick = vm::limpiarMensaje) { Text("Aceptar") }
            }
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
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Control de inventario", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Consulta existencias, registra operaciones y detecta faltantes.",
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Button(onClick = onMovimiento, modifier = Modifier.fillMaxWidth()) {
                        Text("Registrar movimiento")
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
            Text("Existencias recientes", style = MaterialTheme.typography.titleMedium,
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
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (alerta) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (alerta) MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CatalogoProductos(
    productos: List<ProductoEntity>,
    onAgregar: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth()) { Text("Nuevo producto") }
        Spacer(Modifier.height(10.dp))
        if (productos.isEmpty()) TextoVacio("Registra el catálogo de productos para comenzar.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(productos, key = { it.id }) { producto ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(producto.nombre, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text("${producto.codigo} · ${producto.unidadMedida}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (producto.activo) "Activo" else "Inactivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogoAlmacenes(
    almacenes: List<AlmacenEntity>,
    onAgregar: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = onAgregar, modifier = Modifier.fillMaxWidth()) { Text("Nuevo almacén") }
        Spacer(Modifier.height(10.dp))
        if (almacenes.isEmpty()) TextoVacio("Registra al menos un almacén para controlar las existencias.")
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(almacenes, key = { it.id }) { almacen ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(almacen.nombre, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text("${almacen.codigo} · ${almacen.ubicacion ?: "Sin ubicación"}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (almacen.activo) "Activo" else "Inactivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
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
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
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
}

@Composable
private fun MinimoDialog(
    existencia: com.contamovil.core.database.dao.ExistenciaResumen,
    onCerrar: () -> Unit,
    onGuardar: (String) -> Unit
) {
    var valor by rememberSaveable(existencia.productoId, existencia.almacenId) {
        mutableStateOf(cantidadTexto(existencia.minimoMilli))
    }
    AlertDialog(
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
private fun HistorialMovimientos(
    movimientos: List<com.contamovil.core.database.entity.MovimientoInventarioEntity>
) {
    if (movimientos.isEmpty()) {
        TextoVacio("Los movimientos de entrada, salida, ajustes y transferencias aparecerán aquí.")
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(movimientos, key = { it.id }) { movimiento ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Movimiento #${movimiento.numero}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(movimiento.tipo.replace('_', ' '),
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Text(LocalDate.ofEpochDay(movimiento.fecha).toString(),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExistenciaCard(fila: com.contamovil.core.database.dao.ExistenciaResumen) {
    val bajo = fila.cantidadMilli <= fila.minimoMilli
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(fila.producto, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            Text("${fila.codigo} · ${fila.almacen}",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Disponible: ${cantidadTexto(fila.cantidadMilli)} ${fila.unidadMedida}")
                Text(if (bajo) "Bajo mínimo" else "Normal",
                    color = if (bajo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium)
            }
            Text("Mínimo: ${cantidadTexto(fila.minimoMilli)} · Costo medio: ${dineroTexto(fila.costoPromedioCentavos)} CUP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TextoVacio(texto: String) {
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Sin registros", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProductoDialog(
    onCerrar: () -> Unit,
    onGuardar: (String, String, String, Boolean) -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var unidad by rememberSaveable { mutableStateOf("unidad") }
    var fraccion by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(codigo, { codigo = it }, label = { Text("Código") }, singleLine = true)
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(unidad, { unidad = it }, label = { Text("Unidad de medida") }, singleLine = true)
                Row {
                    TextButton(onClick = { fraccion = !fraccion }) {
                        Text(if (fraccion) "✓ Permite fracciones" else "Permite fracciones")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onGuardar(codigo, nombre, unidad, fraccion) }) { Text("Guardar") } },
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
    AlertDialog(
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
    onCerrar: () -> Unit,
    onGuardar: (String, Long?, String, String, Long?, Long?) -> Unit
) {
    var tipo by rememberSaveable { mutableStateOf("ENTRADA") }
    var productoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var origenId by rememberSaveable { mutableStateOf<Long?>(null) }
    var destinoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var cantidad by rememberSaveable { mutableStateOf("1") }
    var costo by rememberSaveable { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Registrar movimiento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectorInventario("Tipo", tipo, listOf(
                    "ENTRADA", "SALIDA", "AJUSTE_POSITIVO", "AJUSTE_NEGATIVO", "TRANSFERENCIA"
                ), { tipo = it })
                SelectorIdInventario("Producto", productos.firstOrNull { it.id == productoId }?.let { "${it.codigo} · ${it.nombre}" }
                    ?: "Seleccionar producto",
                    productos.map { it.id to "${it.codigo} · ${it.nombre}" }, { productoId = it })
                if (tipo in setOf("SALIDA", "AJUSTE_NEGATIVO", "TRANSFERENCIA")) {
                    SelectorIdInventario("Almacén de origen", almacenes.firstOrNull { it.id == origenId }?.nombre
                        ?: "Seleccionar origen", almacenes.map { it.id to it.nombre }, { origenId = it })
                }
                if (tipo in setOf("ENTRADA", "AJUSTE_POSITIVO", "TRANSFERENCIA")) {
                    SelectorIdInventario("Almacén de destino", almacenes.firstOrNull { it.id == destinoId }?.nombre
                        ?: "Seleccionar destino", almacenes.map { it.id to it.nombre }, { destinoId = it })
                }
                OutlinedTextField(cantidad, { cantidad = it }, label = { Text("Cantidad") }, singleLine = true)
                if (tipo in setOf("ENTRADA", "AJUSTE_POSITIVO")) {
                    OutlinedTextField(costo, { costo = it }, label = { Text("Costo unitario (CUP)") }, singleLine = true)
                }
                Text("Usa punto o coma decimal. Las salidas y transferencias toman el costo medio del almacén de origen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(onClick = {
                onGuardar(
                    tipo, productoId, cantidad, costo,
                    if (tipo in setOf("SALIDA", "AJUSTE_NEGATIVO", "TRANSFERENCIA")) origenId else null,
                    if (tipo in setOf("ENTRADA", "AJUSTE_POSITIVO", "TRANSFERENCIA")) destinoId else null
                )
            }) { Text("Registrar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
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

private fun cantidadTexto(milli: Long): String =
    BigDecimal.valueOf(milli, 3).stripTrailingZeros().toPlainString()

private fun dineroTexto(centavos: Long): String =
    BigDecimal.valueOf(centavos, 2).setScale(2, RoundingMode.HALF_UP).toPlainString()
