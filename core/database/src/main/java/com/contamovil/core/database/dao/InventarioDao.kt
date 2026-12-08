package com.contamovil.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.contamovil.core.database.entity.*
import kotlinx.coroutines.flow.Flow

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
    val costoPromedioCentavos: Long
)

@Dao
interface ExistenciaInventarioDao {
    @Query("""
        SELECT e.productoId, p.codigo, p.nombre AS producto, p.unidadMedida,
               e.almacenId, a.nombre AS almacen, e.cantidadMilli, e.minimoMilli,
               e.costoPromedioCentavos
        FROM existencias e
        INNER JOIN productos p ON p.id = e.productoId
        INNER JOIN almacenes a ON a.id = e.almacenId
        ORDER BY a.nombre COLLATE NOCASE, p.nombre COLLATE NOCASE
    """)
    fun observarTodas(): Flow<List<ExistenciaResumen>>

    @Query("""
        SELECT e.productoId, p.codigo, p.nombre AS producto, p.unidadMedida,
               e.almacenId, a.nombre AS almacen, e.cantidadMilli, e.minimoMilli,
               e.costoPromedioCentavos
        FROM existencias e
        INNER JOIN productos p ON p.id = e.productoId
        INNER JOIN almacenes a ON a.id = e.almacenId
        WHERE e.cantidadMilli <= e.minimoMilli
        ORDER BY a.nombre COLLATE NOCASE, p.nombre COLLATE NOCASE
    """)
    fun observarBajoMinimo(): Flow<List<ExistenciaResumen>>

    @Query("SELECT * FROM existencias WHERE productoId = :productoId AND almacenId = :almacenId LIMIT 1")
    suspend fun obtener(productoId: Long, almacenId: Long): ExistenciaEntity?

    @Query("UPDATE existencias SET minimoMilli = :minimo, actualizadoEn = :ahora WHERE productoId = :productoId AND almacenId = :almacenId")
    suspend fun actualizarMinimo(productoId: Long, almacenId: Long, minimo: Long, ahora: Long): Int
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
interface PrecioInventarioDao {
    @Query("SELECT * FROM listas_precios ORDER BY nombre COLLATE NOCASE")
    fun observarListas(): Flow<List<ListaPrecioEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarLista(lista: ListaPrecioEntity): Long

    @Query("""
        SELECT * FROM precios_productos
        WHERE listaPrecioId = :listaId AND productoId = :productoId
          AND vigenteDesde <= :fecha
          AND (vigenteHasta IS NULL OR vigenteHasta >= :fecha)
        ORDER BY vigenteDesde DESC LIMIT 1
    """)
    suspend fun precioVigente(listaId: Long, productoId: Long, fecha: Long): PrecioProductoEntity?

    @Query("""
        SELECT * FROM precios_productos
        WHERE listaPrecioId = :listaId AND productoId = :productoId
        ORDER BY vigenteDesde DESC, id DESC
    """)
    fun observarHistorial(listaId: Long, productoId: Long): Flow<List<PrecioProductoEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun registrarPrecio(precio: PrecioProductoEntity): Long
}

data class NuevaLineaMovimiento(
    val productoId: Long,
    val cantidadMilli: Long,
    val costoUnitarioCentavos: Long,
    val precioUnitarioCentavos: Long? = null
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
    val lineas: List<NuevaLineaMovimiento>
)

@Dao
abstract class MovimientoInventarioDao {
    @Insert
    protected abstract suspend fun insertarCabecera(movimiento: MovimientoInventarioEntity): Long

    @Insert
    protected abstract suspend fun insertarDetalles(detalles: List<DetalleMovimientoInventarioEntity>)

    @Query("SELECT COALESCE(MAX(numero), 0) + 1 FROM movimientos_inventario")
    protected abstract suspend fun siguienteNumero(): Long

    @Query("""
        INSERT OR IGNORE INTO existencias
            (productoId, almacenId, cantidadMilli, minimoMilli, costoPromedioCentavos, actualizadoEn)
        VALUES (:productoId, :almacenId, 0, 0, 0, :ahora)
    """)
    protected abstract suspend fun asegurarExistencia(productoId: Long, almacenId: Long, ahora: Long)

    @Query("""
        UPDATE existencias
        SET cantidadMilli = cantidadMilli + :delta, actualizadoEn = :ahora
        WHERE productoId = :productoId AND almacenId = :almacenId
          AND cantidadMilli + :delta >= 0
    """)
    protected abstract suspend fun aplicarVariacion(
        productoId: Long, almacenId: Long, delta: Long, ahora: Long
    ): Int

    @Query("SELECT COUNT(*) FROM productos WHERE id IN (:ids) AND activo = 1")
    protected abstract suspend fun contarProductosActivos(ids: List<Long>): Int

    @Query("SELECT COUNT(*) FROM almacenes WHERE id = :id AND activo = 1")
    protected abstract suspend fun contarAlmacenActivo(id: Long): Int

    /**
     * Registra cabecera, líneas y variaciones de existencias en una sola transacción.
     * Un fallo (incluida una salida superior al saldo) revierte todo el movimiento.
     */
    @Transaction
    open suspend fun registrar(nuevo: NuevoMovimientoInventario): Long {
        val tipos = setOf("ENTRADA", "SALIDA", "AJUSTE_POSITIVO", "AJUSTE_NEGATIVO", "TRANSFERENCIA")
        require(nuevo.tipo in tipos) { "Tipo de movimiento no válido." }
        require(nuevo.lineas.isNotEmpty()) { "El movimiento debe contener al menos un producto." }
        require(nuevo.lineas.map { it.productoId }.distinct().size == nuevo.lineas.size) {
            "No repitas un producto en el mismo movimiento; consolida sus cantidades."
        }
        nuevo.lineas.forEachIndexed { index, linea ->
            require(linea.productoId > 0 && linea.cantidadMilli > 0) { "Línea ${index + 1}: producto o cantidad no válidos." }
            require(linea.costoUnitarioCentavos >= 0 && (linea.precioUnitarioCentavos == null || linea.precioUnitarioCentavos >= 0)) {
                "Línea ${index + 1}: los importes no pueden ser negativos."
            }
        }
        val ids = nuevo.lineas.map { it.productoId }
        require(contarProductosActivos(ids) == ids.size) { "Hay productos inexistentes o inactivos." }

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
            require(nuevo.almacenOrigenId != nuevo.almacenDestinoId) { "El origen y el destino deben ser distintos." }
        }

        val ahora = System.currentTimeMillis()
        val id = insertarCabecera(
            MovimientoInventarioEntity(
                numero = siguienteNumero(),
                tipo = nuevo.tipo,
                fecha = nuevo.fecha,
                almacenOrigenId = nuevo.almacenOrigenId,
                almacenDestinoId = nuevo.almacenDestinoId,
                clienteId = nuevo.clienteId,
                comprobanteId = nuevo.comprobanteId,
                referencia = nuevo.referencia?.trim()?.takeIf { it.isNotEmpty() },
                observaciones = nuevo.observaciones?.trim()?.takeIf { it.isNotEmpty() },
                creadoEn = ahora
            )
        )
        insertarDetalles(nuevo.lineas.map {
            DetalleMovimientoInventarioEntity(
                movimientoId = id,
                productoId = it.productoId,
                cantidadMilli = it.cantidadMilli,
                costoUnitarioCentavos = it.costoUnitarioCentavos,
                precioUnitarioCentavos = it.precioUnitarioCentavos
            )
        })
        for (linea in nuevo.lineas) {
            if (necesitaOrigen) {
                val origen = requireNotNull(nuevo.almacenOrigenId)
                asegurarExistencia(linea.productoId, origen, ahora)
                check(aplicarVariacion(linea.productoId, origen, -linea.cantidadMilli, ahora) == 1) {
                    "Existencia insuficiente para el producto ${linea.productoId} en el almacén de origen."
                }
            }
            if (necesitaDestino) {
                val destino = requireNotNull(nuevo.almacenDestinoId)
                asegurarExistencia(linea.productoId, destino, ahora)
                check(aplicarVariacion(linea.productoId, destino, linea.cantidadMilli, ahora) == 1) {
                    "No se pudo actualizar la existencia en el almacén de destino."
                }
            }
        }
        return id
    }

    @Query("""
        SELECT m.*, a.nombre AS almacenOrigen, d.nombre AS almacenDestino
        FROM movimientos_inventario m
        LEFT JOIN almacenes a ON a.id = m.almacenOrigenId
        LEFT JOIN almacenes d ON d.id = m.almacenDestinoId
        ORDER BY m.fecha DESC, m.numero DESC
    """)
    abstract fun observarTodos(): Flow<List<MovimientoInventarioEntity>>
}
