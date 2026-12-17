package com.contamovil.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Relation
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.contamovil.core.database.entity.*
import kotlinx.coroutines.flow.Flow
import java.time.DateTimeException
import java.time.LocalDate
import com.contamovil.core.database.inventory.InventarioPrecision

@Dao
interface ProductoInventarioDao {
    @Query("SELECT * FROM productos ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    fun observarActivos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun obtener(id: Long): ProductoEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(producto: ProductoEntity): Long

    @androidx.room.Update
    suspend fun actualizar(producto: ProductoEntity)

    @Query("UPDATE productos SET activo = 0, actualizadoEn = :ahora WHERE id = :id")
    suspend fun desactivar(id: Long, ahora: Long): Int
    @Query("UPDATE productos SET activo = 1, actualizadoEn = :ahora WHERE id = :id")
    suspend fun activar(id: Long, ahora: Long): Int
}

@Dao
interface AlmacenInventarioDao {
    @Query("SELECT * FROM almacenes ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<AlmacenEntity>>

    @Query("SELECT * FROM almacenes WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    fun observarActivos(): Flow<List<AlmacenEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(almacen: AlmacenEntity): Long

    @androidx.room.Update
    suspend fun actualizar(almacen: AlmacenEntity)

    @Query("UPDATE almacenes SET activo = 0, actualizadoEn = :ahora WHERE id = :id")
    suspend fun desactivar(id: Long, ahora: Long): Int
    @Query("UPDATE almacenes SET activo = 1, actualizadoEn = :ahora WHERE id = :id")
    suspend fun activar(id: Long, ahora: Long): Int
}

data class ExistenciaResumen(
    val productoId: Long,
    val codigo: String,
    val producto: String,
    val unidadMedida: String,
    val almacenId: Long,
    val almacen: String,
    val cantidadMilli: Long,
    val minimoMilli: Long,
    val costoPromedioCentavos: Long,
    val cantidadE5: Long,
    val minimoE5: Long,
    val costoPromedioMicroCentavos: Long
)

@Dao
interface ExistenciaInventarioDao {
    @Query("""
        SELECT e.productoId, p.codigo, p.nombre AS producto, p.unidadMedida,
               e.almacenId, a.nombre AS almacen, e.cantidadMilli, e.minimoMilli,
               e.costoPromedioCentavos, e.cantidadE5, e.minimoE5,
               e.costoPromedioMicroCentavos
        FROM existencias e
        INNER JOIN productos p ON p.id = e.productoId
        INNER JOIN almacenes a ON a.id = e.almacenId
        ORDER BY a.nombre COLLATE NOCASE, p.nombre COLLATE NOCASE
    """)
    fun observarTodas(): Flow<List<ExistenciaResumen>>

    @Query("""
        SELECT e.productoId, p.codigo, p.nombre AS producto, p.unidadMedida,
               e.almacenId, a.nombre AS almacen, e.cantidadMilli, e.minimoMilli,
               e.costoPromedioCentavos, e.cantidadE5, e.minimoE5,
               e.costoPromedioMicroCentavos
        FROM existencias e
        INNER JOIN productos p ON p.id = e.productoId
        INNER JOIN almacenes a ON a.id = e.almacenId
        WHERE e.cantidadE5 <= e.minimoE5
        ORDER BY a.nombre COLLATE NOCASE, p.nombre COLLATE NOCASE
    """)
    fun observarBajoMinimo(): Flow<List<ExistenciaResumen>>

    @Query("SELECT * FROM existencias WHERE productoId = :productoId AND almacenId = :almacenId LIMIT 1")
    suspend fun obtener(productoId: Long, almacenId: Long): ExistenciaEntity?

    @Query("UPDATE existencias SET minimoMilli = :minimoLegacy, minimoE5 = :minimo, actualizadoEn = :ahora WHERE productoId = :productoId AND almacenId = :almacenId AND :minimo >= 0")
    suspend fun actualizarMinimo(productoId: Long, almacenId: Long, minimo: Long, minimoLegacy: Long, ahora: Long): Int
}

@Dao
interface ClienteInventarioDao {
    @Query("SELECT * FROM clientes_inventario ORDER BY nombre COLLATE NOCASE")
    fun observarTodos(): Flow<List<ClienteInventarioEntity>>

    @Query("SELECT * FROM clientes_inventario WHERE activo = 1 ORDER BY nombre COLLATE NOCASE")
    fun observarActivos(): Flow<List<ClienteInventarioEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(cliente: ClienteInventarioEntity): Long

    @androidx.room.Update
    suspend fun actualizar(cliente: ClienteInventarioEntity)

    @Query("UPDATE clientes_inventario SET activo = 0, actualizadoEn = :ahora WHERE id = :id")
    suspend fun desactivar(id: Long, ahora: Long): Int
}

@Dao
abstract class PrecioInventarioDao {
    @Query("SELECT * FROM listas_precios ORDER BY nombre COLLATE NOCASE")
    abstract fun observarListas(): Flow<List<ListaPrecioEntity>>

    @Query("SELECT * FROM listas_precios WHERE id = :id LIMIT 1")
    abstract suspend fun obtenerLista(id: Long): ListaPrecioEntity?

    @Query("SELECT COUNT(*) FROM productos WHERE id = :id AND activo = 1")
    abstract suspend fun contarProductoActivo(id: Long): Int

    @Query("SELECT * FROM precios_productos ORDER BY vigenteDesde DESC, id DESC")
    abstract fun observarTodosLosPrecios(): Flow<List<PrecioProductoEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertarLista(lista: ListaPrecioEntity): Long

    @Query("""
        SELECT * FROM precios_productos
        WHERE listaPrecioId = :listaId AND productoId = :productoId
          AND vigenteDesde <= :fecha
          AND (vigenteHasta IS NULL OR vigenteHasta >= :fecha)
        ORDER BY vigenteDesde DESC LIMIT 1
    """)
    abstract suspend fun precioVigente(listaId: Long, productoId: Long, fecha: Long): PrecioProductoEntity?

    @Query("""
        SELECT * FROM precios_productos
        WHERE listaPrecioId = :listaId AND productoId = :productoId
        ORDER BY vigenteDesde DESC, id DESC
    """)
    abstract fun observarHistorial(listaId: Long, productoId: Long): Flow<List<PrecioProductoEntity>>

    @Query("""
        SELECT COUNT(*) FROM precios_productos
        WHERE listaPrecioId = :listaId AND productoId = :productoId
          AND (:hasta IS NULL OR vigenteDesde <= :hasta)
          AND (vigenteHasta IS NULL OR vigenteHasta >= :desde)
    """)
    abstract suspend fun contarSolapamientos(
        listaId: Long, productoId: Long, desde: Long, hasta: Long?
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertarPrecio(precio: PrecioProductoEntity): Long

    @Transaction
    open suspend fun registrarPrecioSinSolapamiento(precio: PrecioProductoEntity): Long {
        require(precio.precioCentavos >= 0L) { "El precio no puede ser negativo." }
        require(precio.vigenteHasta == null || precio.vigenteHasta >= precio.vigenteDesde) {
            "La fecha final de vigencia no puede ser anterior a la inicial."
        }
        require(contarProductoActivo(precio.productoId) == 1) {
            "El producto no existe o está inactivo."
        }
        val lista = obtenerLista(precio.listaPrecioId)
            ?: throw IllegalArgumentException("La lista de precios no existe.")
        require(lista.activo) { "La lista de precios está inactiva." }
        require(lista.activaDesde == null || precio.vigenteDesde >= lista.activaDesde) {
            "El precio comienza antes de la vigencia de la lista."
        }
        require(lista.activaHasta == null ||
            (precio.vigenteHasta != null && precio.vigenteHasta <= lista.activaHasta)) {
            "El precio excede la vigencia de la lista."
        }
        require(contarSolapamientos(
            precio.listaPrecioId, precio.productoId, precio.vigenteDesde, precio.vigenteHasta
        ) == 0) { "El período se solapa con otro precio de la misma lista y producto." }
        return insertarPrecio(precio)
    }
}

data class NuevaLineaMovimiento(
    val productoId: Long,
    val cantidadMilli: Long,
    val costoUnitarioCentavos: Long,
    val precioUnitarioCentavos: Long? = null,
    val cantidadE5: Long? = null,
    val valorTotalCentavos: Long? = null
)

data class NuevoMovimientoInventario(
    val tipo: String,
    val fecha: Long,
    val almacenOrigenId: Long? = null,
    val almacenDestinoId: Long? = null,
    val clienteId: Long? = null,
    val comprobanteId: Long? = null,
    val referencia: String? = null,
    val observaciones: String? = null,
    val numeroControl: String? = null,
    val conceptoId: Long? = null,
    val lineas: List<NuevaLineaMovimiento>
)

data class MovimientoInventarioConDetalles(
    @Embedded val movimiento: MovimientoInventarioEntity,
    @Relation(parentColumn = "id", entityColumn = "movimientoId")
    val detalles: List<DetalleMovimientoInventarioEntity>
)

@Dao
abstract class MovimientoInventarioDao {
    @Insert
    protected abstract suspend fun insertarCabecera(movimiento: MovimientoInventarioEntity): Long

    @Insert
    protected abstract suspend fun insertarDetalles(detalles: List<DetalleMovimientoInventarioEntity>)

    @Query("SELECT COALESCE(MAX(numero), 0) + 1 FROM movimientos_inventario")
    protected abstract suspend fun siguienteNumero(): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun asegurarExistencia(existencia: ExistenciaEntity): Long

    @Query("SELECT * FROM existencias WHERE productoId = :productoId AND almacenId = :almacenId LIMIT 1")
    protected abstract suspend fun leerExistencia(productoId: Long, almacenId: Long): ExistenciaEntity?

    @Query("""
        UPDATE existencias
        SET cantidadMilli = :cantidadLegacy, costoPromedioCentavos = :costoLegacy,
            cantidadE5 = :cantidadE5, costoPromedioMicroCentavos = :costoMicro, actualizadoEn = :ahora
        WHERE productoId = :productoId AND almacenId = :almacenId
    """)
    protected abstract suspend fun guardarExistencia(
        productoId: Long, almacenId: Long, cantidadLegacy: Long, costoLegacy: Long,
        cantidadE5: Long, costoMicro: Long, ahora: Long
    ): Int

    @Query("SELECT COUNT(*) FROM productos WHERE id IN (:ids) AND activo = 1")
    protected abstract suspend fun contarProductosActivos(ids: List<Long>): Int

    @Query("SELECT permiteFraccion FROM productos WHERE id = :id AND activo = 1")
    protected abstract suspend fun productoPermiteFraccion(id: Long): Boolean?

    @Query("SELECT COUNT(*) FROM almacenes WHERE id = :id AND activo = 1")
    protected abstract suspend fun contarAlmacenActivo(id: Long): Int

    @Query("SELECT COUNT(*) FROM clientes_inventario WHERE id = :id AND activo = 1")
    protected abstract suspend fun contarClienteActivo(id: Long): Int

    @Query("SELECT COUNT(*) FROM comprobantes WHERE id = :id AND anuladoEn IS NULL")
    protected abstract suspend fun contarComprobanteValido(id: Long): Int

    @Query("SELECT COUNT(*) FROM conceptos_inventario WHERE id = :id AND categoria = :categoria AND activo = 1")
    protected abstract suspend fun contarConceptoActivo(id: Long, categoria: String): Int

    /**
     * Registra cabecera, detalles y existencias en una transacción única.
     * Las entradas y transferencias recalculan el costo promedio ponderado;
     * las salidas conservan el costo medio hasta agotar el saldo.
     */
    @Transaction
    open suspend fun registrar(nuevo: NuevoMovimientoInventario): Long {
        val tipos = setOf("ENTRADA", "SALIDA", "AJUSTE_POSITIVO", "AJUSTE_NEGATIVO", "TRANSFERENCIA")
        require(nuevo.tipo in tipos) { "Tipo de movimiento no válido." }
        require(nuevo.lineas.isNotEmpty()) { "El movimiento debe contener al menos un producto." }
        require(nuevo.numeroControl == null || nuevo.numeroControl.trim().isNotEmpty()) {
            "El número de control no puede estar vacío."
        }
        require(nuevo.numeroControl == null || nuevo.numeroControl.trim().length <= 64) {
            "El número de control no puede superar 64 caracteres."
        }
        try {
            LocalDate.ofEpochDay(nuevo.fecha)
        } catch (_: DateTimeException) {
            throw IllegalArgumentException("La fecha del movimiento no es válida.")
        }
        require(nuevo.lineas.map { it.productoId }.distinct().size == nuevo.lineas.size) {
            "No repitas un producto en el mismo movimiento; consolida sus cantidades."
        }
        nuevo.lineas.forEachIndexed { index, linea ->
            val cantidadE5 = linea.cantidadE5 ?: InventarioPrecision.cantidadLegacyAModerno(linea.cantidadMilli)
            require(linea.productoId > 0L && cantidadE5 > 0L) {
                "Línea ${index + 1}: producto o cantidad no válidos."
            }
            val permiteFraccion = productoPermiteFraccion(linea.productoId)
            require(permiteFraccion != null) {
                "Línea ${index + 1}: el producto no existe o está inactivo."
            }
            require(permiteFraccion || cantidadE5 % InventarioPrecision.QUANTITY_SCALE == 0L) {
                "Línea ${index + 1}: el producto solo admite cantidades enteras."
            }
            require(linea.costoUnitarioCentavos >= 0L &&
                (linea.valorTotalCentavos == null || linea.valorTotalCentavos >= 0L) &&
                (linea.precioUnitarioCentavos == null || linea.precioUnitarioCentavos >= 0L)) {
                "Línea ${index + 1}: los importes no pueden ser negativos."
            }
        }
        val ids = nuevo.lineas.map { it.productoId }
        require(contarProductosActivos(ids) == ids.size) { "Hay productos inexistentes o inactivos." }
        nuevo.clienteId?.let {
            require(contarClienteActivo(it) == 1) { "El cliente no existe o está inactivo." }
        }
        nuevo.comprobanteId?.let {
            require(contarComprobanteValido(it) == 1) { "El comprobante no existe o está anulado." }
        }
        nuevo.conceptoId?.let {
            require(contarConceptoActivo(it, nuevo.tipo) == 1) {
                "El concepto no existe, está inactivo o pertenece a otra categoría."
            }
        }

        val necesitaOrigen = nuevo.tipo in setOf("SALIDA", "AJUSTE_NEGATIVO", "TRANSFERENCIA")
        val necesitaDestino = nuevo.tipo in setOf("ENTRADA", "AJUSTE_POSITIVO", "TRANSFERENCIA")
        if (necesitaOrigen) {
            val origen = requireNotNull(nuevo.almacenOrigenId) { "Selecciona el almacén de origen." }
            require(contarAlmacenActivo(origen) == 1) { "El almacén de origen no existe o está inactivo." }
        } else require(nuevo.almacenOrigenId == null) { "Este tipo de movimiento no utiliza almacén de origen." }
        if (necesitaDestino) {
            val destino = requireNotNull(nuevo.almacenDestinoId) { "Selecciona el almacén de destino." }
            require(contarAlmacenActivo(destino) == 1) { "El almacén de destino no existe o está inactivo." }
        } else require(nuevo.almacenDestinoId == null) { "Este tipo de movimiento no utiliza almacén de destino." }
        if (nuevo.tipo == "TRANSFERENCIA") {
            require(nuevo.almacenOrigenId != nuevo.almacenDestinoId) {
                "El origen y el destino deben ser distintos."
            }
        }

        val ahora = System.currentTimeMillis()
        val lineasValidadas = nuevo.lineas.map { linea ->
            val cantidadE5 = linea.cantidadE5 ?: InventarioPrecision.cantidadLegacyAModerno(linea.cantidadMilli)
            var costoMicro = if (linea.valorTotalCentavos != null) {
                InventarioPrecision.costoUnitarioMicroCentavos(linea.valorTotalCentavos, cantidadE5)
            } else InventarioPrecision.costoLegacyAMicroCentavos(linea.costoUnitarioCentavos)
            if (necesitaOrigen) {
                val origen = requireNotNull(nuevo.almacenOrigenId)
                val existencia = leerExistencia(linea.productoId, origen)
                    ?: throw IllegalStateException("No existe saldo del producto en el almacén de origen.")
                require(existencia.cantidadE5 >= cantidadE5) {
                    "Existencia insuficiente para el producto ${linea.productoId} en el almacén de origen."
                }
                costoMicro = existencia.costoPromedioMicroCentavos
            }
            linea.copy(
                cantidadMilli = cantidadE5 / 100L,
                cantidadE5 = cantidadE5,
                costoUnitarioCentavos = InventarioPrecision.costoEnCentavos(costoMicro)
            )
        }

        val numeroSecuencial = siguienteNumero()
        val numeroControl = nuevo.numeroControl?.trim()?.takeIf { it.isNotEmpty() }
            ?: numeroSecuencial.toString().padStart(5, '0')
        val id = insertarCabecera(
            MovimientoInventarioEntity(
                numero = numeroSecuencial,
                tipo = nuevo.tipo,
                fecha = nuevo.fecha,
                almacenOrigenId = nuevo.almacenOrigenId,
                almacenDestinoId = nuevo.almacenDestinoId,
                clienteId = nuevo.clienteId,
                comprobanteId = nuevo.comprobanteId,
                referencia = nuevo.referencia?.trim()?.takeIf { it.isNotEmpty() },
                observaciones = nuevo.observaciones?.trim()?.takeIf { it.isNotEmpty() },
                creadoEn = ahora,
                numeroControl = numeroControl,
                conceptoId = nuevo.conceptoId
            )
        )
        insertarDetalles(lineasValidadas.map { linea ->
            val cantidadE5 = requireNotNull(linea.cantidadE5)
            val costoMicro = if (necesitaOrigen) {
                requireNotNull(leerExistencia(linea.productoId, requireNotNull(nuevo.almacenOrigenId))).costoPromedioMicroCentavos
            } else if (linea.valorTotalCentavos != null) {
                InventarioPrecision.costoUnitarioMicroCentavos(linea.valorTotalCentavos, cantidadE5)
            } else InventarioPrecision.costoLegacyAMicroCentavos(linea.costoUnitarioCentavos)
            DetalleMovimientoInventarioEntity(
                movimientoId = id, productoId = linea.productoId,
                cantidadMilli = linea.cantidadMilli,
                costoUnitarioCentavos = InventarioPrecision.costoEnCentavos(costoMicro),
                precioUnitarioCentavos = linea.precioUnitarioCentavos,
                cantidadE5 = cantidadE5,
                costoUnitarioMicroCentavos = costoMicro
            )
        })

        for (linea in lineasValidadas) {
            val cantidadE5 = requireNotNull(linea.cantidadE5)
            val costoEntradaMicro = if (necesitaOrigen) {
                requireNotNull(leerExistencia(linea.productoId, requireNotNull(nuevo.almacenOrigenId))).costoPromedioMicroCentavos
            } else if (linea.valorTotalCentavos != null) {
                InventarioPrecision.costoUnitarioMicroCentavos(linea.valorTotalCentavos, cantidadE5)
            } else InventarioPrecision.costoLegacyAMicroCentavos(linea.costoUnitarioCentavos)
            if (necesitaOrigen) {
                val origen = requireNotNull(nuevo.almacenOrigenId)
                asegurarExistencia(ExistenciaEntity(productoId = linea.productoId, almacenId = origen, actualizadoEn = ahora))
                val actual = requireNotNull(leerExistencia(linea.productoId, origen))
                val nuevaCantidad = Math.subtractExact(actual.cantidadE5, cantidadE5)
                val nuevoCosto = if (nuevaCantidad == 0L) 0L else actual.costoPromedioMicroCentavos
                check(guardarExistencia(linea.productoId, origen, nuevaCantidad / 100L,
                    InventarioPrecision.costoEnCentavos(nuevoCosto), nuevaCantidad, nuevoCosto, ahora) == 1) {
                    "No se pudo actualizar el almacén de origen."
                }
            }
            if (necesitaDestino) {
                val destino = requireNotNull(nuevo.almacenDestinoId)
                asegurarExistencia(ExistenciaEntity(productoId = linea.productoId, almacenId = destino, actualizadoEn = ahora))
                val actual = requireNotNull(leerExistencia(linea.productoId, destino))
                val nuevaCantidad = Math.addExact(actual.cantidadE5, cantidadE5)
                val nuevoCosto = if (actual.cantidadE5 == 0L) costoEntradaMicro else
                    InventarioPrecision.costoPromedioMicroCentavos(
                        actual.cantidadE5, actual.costoPromedioMicroCentavos, cantidadE5, costoEntradaMicro
                    )
                check(guardarExistencia(linea.productoId, destino, nuevaCantidad / 100L,
                    InventarioPrecision.costoEnCentavos(nuevoCosto), nuevaCantidad, nuevoCosto, ahora) == 1) {
                    "No se pudo actualizar la existencia en el almacén de destino."
                }
            }
        }
        return id
    }

    @Query("SELECT * FROM movimientos_inventario ORDER BY fecha DESC, numero DESC")
    abstract fun observarTodos(): Flow<List<MovimientoInventarioEntity>>

    /** Ledger completo con detalles para reconstruir saldos históricos desde la foto actual. */
    @Transaction
    @Query("SELECT * FROM movimientos_inventario WHERE id = :movimientoId LIMIT 1")
    abstract suspend fun obtenerConDetalles(movimientoId: Long): MovimientoInventarioConDetalles?

    @Transaction
    @Query("SELECT * FROM movimientos_inventario ORDER BY fecha DESC, numero DESC")
    abstract suspend fun obtenerTodosConDetalles(): List<MovimientoInventarioConDetalles>
}


@Dao
abstract class ConceptoInventarioDao {
    @Query("SELECT * FROM conceptos_inventario ORDER BY categoria, descripcion COLLATE NOCASE")
    abstract fun observarTodos(): Flow<List<ConceptoInventarioEntity>>

    @Query("SELECT * FROM conceptos_inventario WHERE categoria = :categoria AND activo = 1 ORDER BY descripcion COLLATE NOCASE")
    abstract fun observarActivos(categoria: String): Flow<List<ConceptoInventarioEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertar(concepto: ConceptoInventarioEntity): Long

    @androidx.room.Update
    abstract suspend fun actualizar(concepto: ConceptoInventarioEntity)

    @Query("UPDATE conceptos_inventario SET activo = 0, actualizadoEn = :ahora WHERE id = :id")
    abstract suspend fun desactivar(id: Long, ahora: Long): Int
    @Query("UPDATE conceptos_inventario SET activo = 1, actualizadoEn = :ahora WHERE id = :id")
    abstract suspend fun activar(id: Long, ahora: Long): Int
}

@Dao
abstract class FechaOperativaInventarioDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertarSiNoExiste(configuracion: FechaOperativaInventarioEntity): Long

    @Query("SELECT fechaOperativa FROM inventario_configuracion WHERE id = 1 LIMIT 1")
    abstract suspend fun obtener(): Long?

    @Query("""
        UPDATE inventario_configuracion
        SET fechaOperativa = :nuevaFecha, actualizadoEn = :ahora
        WHERE id = 1 AND fechaOperativa <= :nuevaFecha AND :nuevaFecha <= :fechaReal
    """)
    protected abstract suspend fun actualizarSiAvanza(nuevaFecha: Long, fechaReal: Long, ahora: Long): Int

    /** Inicializa en el día local actual; nunca crea una fecha retroactiva. */
    @Transaction
    open suspend fun obtenerOInicializar(fechaReal: Long): Long {
        try { LocalDate.ofEpochDay(fechaReal) } catch (_: DateTimeException) {
            throw IllegalArgumentException("La fecha real del dispositivo no es válida.")
        }
        insertarSiNoExiste(FechaOperativaInventarioEntity(
            fechaOperativa = fechaReal, actualizadoEn = System.currentTimeMillis()
        ))
        return checkNotNull(obtener())
    }

    /** La regla se valida en persistencia, no depende de la pantalla. */
    @Transaction
    open suspend fun avanzar(nuevaFecha: Long, fechaReal: Long): Boolean {
        try {
            LocalDate.ofEpochDay(nuevaFecha)
            LocalDate.ofEpochDay(fechaReal)
        } catch (_: DateTimeException) {
            throw IllegalArgumentException("La fecha operativa no es válida.")
        }
        val actual = obtenerOInicializar(fechaReal)
        require(nuevaFecha >= actual) { "La fecha operativa no puede retroceder." }
        require(nuevaFecha <= fechaReal) { "La fecha operativa no puede superar la fecha real del dispositivo." }
        return actualizarSiAvanza(nuevaFecha, fechaReal, System.currentTimeMillis()) == 1
    }
}
