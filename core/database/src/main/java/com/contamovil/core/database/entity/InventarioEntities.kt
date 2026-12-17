package com.contamovil.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cantidades expresadas en milésimas de unidad; importes monetarios en centavos CUP. */
@Entity(
    tableName = "productos",
    foreignKeys = [ForeignKey(entity = CuentaEntity::class, parentColumns = ["id"], childColumns = ["cuentaContableId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["codigo"], unique = true), Index("nombre"), Index("cuentaContableId")]
)
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val descripcion: String? = null,
    val unidadMedida: String,
    val permiteFraccion: Boolean = false,
    /** Cuenta hoja elegida del plan contable; nullable para conservar productos históricos previos a v13. */
    val cuentaContableId: Long? = null,
    val activo: Boolean = true,
    val creadoEn: Long,
    val actualizadoEn: Long? = null
)

@Entity(tableName = "almacenes", indices = [Index(value = ["codigo"], unique = true), Index("nombre")])
data class AlmacenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val descripcion: String? = null,
    val ubicacion: String? = null,
    val activo: Boolean = true,
    val creadoEn: Long,
    val actualizadoEn: Long? = null
)

@Entity(
    tableName = "existencias",
    foreignKeys = [
        ForeignKey(entity = ProductoEntity::class, parentColumns = ["id"], childColumns = ["productoId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = AlmacenEntity::class, parentColumns = ["id"], childColumns = ["almacenId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index(value = ["productoId", "almacenId"], unique = true), Index("almacenId")]
)
data class ExistenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productoId: Long,
    val almacenId: Long,
    /** Cantidad disponible en milésimas de unidad. */
    val cantidadMilli: Long = 0,
    val minimoMilli: Long = 0,
    /** Costo promedio ponderado legado, en centavos CUP por unidad completa. */
    val costoPromedioCentavos: Long = 0,
    /** Cantidad en escala moderna de 5 decimales (unidad × 100000). */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val cantidadE5: Long = 0,
    /** Mínimo en escala moderna de 5 decimales (unidad × 100000). */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val minimoE5: Long = 0,
    /** Costo promedio moderno en microcentavos por unidad (1e-6 de centavo). */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val costoPromedioMicroCentavos: Long = 0,
    val actualizadoEn: Long
)

@Entity(
    tableName = "clientes_inventario",
    indices = [Index(value = ["identificacion"], unique = true), Index("nombre"), Index("activo")]
)
data class ClienteInventarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val identificacion: String? = null,
    val nombre: String,
    val telefono: String? = null,
    val correo: String? = null,
    val direccion: String? = null,
    val observaciones: String? = null,
    val activo: Boolean = true,
    val creadoEn: Long,
    val actualizadoEn: Long? = null
)

@Entity(tableName = "listas_precios", indices = [Index(value = ["codigo"], unique = true), Index("activo")])
data class ListaPrecioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val nombre: String,
    val descripcion: String? = null,
    val moneda: String = "CUP",
    val activaDesde: Long? = null,
    val activaHasta: Long? = null,
    val activo: Boolean = true,
    val creadoEn: Long
)

@Entity(
    tableName = "precios_productos",
    foreignKeys = [
        ForeignKey(entity = ProductoEntity::class, parentColumns = ["id"], childColumns = ["productoId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ListaPrecioEntity::class, parentColumns = ["id"], childColumns = ["listaPrecioId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["listaPrecioId", "productoId", "vigenteDesde"], unique = true),
        Index("productoId"), Index("vigenteDesde")
    ]
)
data class PrecioProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listaPrecioId: Long,
    val productoId: Long,
    /** Precio de venta unitario en centavos CUP. */
    val precioCentavos: Long,
    /** Costo unitario aplicado como referencia histórica, en centavos CUP. */
    val costoReferenciaCentavos: Long? = null,
    /** Vigencia expresada como día de época (LocalDate.toEpochDay). */
    val vigenteDesde: Long,
    val vigenteHasta: Long? = null,
    val creadoEn: Long
)

@Entity(
    tableName = "movimientos_inventario",
    foreignKeys = [
        ForeignKey(entity = AlmacenEntity::class, parentColumns = ["id"], childColumns = ["almacenOrigenId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = AlmacenEntity::class, parentColumns = ["id"], childColumns = ["almacenDestinoId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ClienteInventarioEntity::class, parentColumns = ["id"], childColumns = ["clienteId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ComprobanteEntity::class, parentColumns = ["id"], childColumns = ["comprobanteId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ConceptoInventarioEntity::class, parentColumns = ["id"], childColumns = ["conceptoId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["numero"], unique = true),
        Index("fecha"), Index("tipo"), Index("almacenOrigenId"), Index("almacenDestinoId"),
        Index("clienteId"), Index(value = ["comprobanteId"], unique = true),
        Index(value = ["numeroControl"], unique = true), Index("conceptoId")
    ]
)
data class MovimientoInventarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: Long,
    /** ENTRADA, SALIDA, AJUSTE_POSITIVO, AJUSTE_NEGATIVO o TRANSFERENCIA. */
    val tipo: String,
    /** Día de época. */
    val fecha: Long,
    val almacenOrigenId: Long? = null,
    val almacenDestinoId: Long? = null,
    val clienteId: Long? = null,
    /** Un comprobante contable solo puede quedar asociado a un movimiento. */
    val comprobanteId: Long? = null,
    val referencia: String? = null,
    val observaciones: String? = null,
    val creadoEn: Long,
    /** Identificador visible independiente del secuencial interno. */
    val numeroControl: String? = null,
    val conceptoId: Long? = null
)

@Entity(
    tableName = "detalles_movimiento_inventario",
    foreignKeys = [
        ForeignKey(entity = MovimientoInventarioEntity::class, parentColumns = ["id"], childColumns = ["movimientoId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = ProductoEntity::class, parentColumns = ["id"], childColumns = ["productoId"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("movimientoId"), Index("productoId")]
)
data class DetalleMovimientoInventarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val movimientoId: Long,
    val productoId: Long,
    /** Cantidad positiva en milésimas de unidad. */
    val cantidadMilli: Long,
    /** Costo unitario legado aplicado a esta operación, en centavos CUP por unidad. */
    val costoUnitarioCentavos: Long,
    val precioUnitarioCentavos: Long? = null,
    /** Cantidad moderna en escala de cinco decimales. */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val cantidadE5: Long = 0,
    /** Costo unitario moderno en microcentavos por unidad. */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val costoUnitarioMicroCentavos: Long = 0
)


/** Conceptos configurables: su categoría determina el tipo de movimiento. */
@Entity(
    tableName = "conceptos_inventario",
    indices = [Index(value = ["categoria", "descripcion"], unique = true), Index("activo")]
)
data class ConceptoInventarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** ENTRADA, SALIDA, AJUSTE_POSITIVO, AJUSTE_NEGATIVO o TRANSFERENCIA. */
    val categoria: String,
    val descripcion: String,
    val activo: Boolean = true,
    val creadoEn: Long,
    val actualizadoEn: Long? = null
)

/** Única fila persistente para la fecha operativa monotónica del inventario. */
@Entity(tableName = "inventario_configuracion")
data class FechaOperativaInventarioEntity(
    @PrimaryKey val id: Int = 1,
    /** Día de época; solo puede avanzar y nunca superar el día local actual. */
    val fechaOperativa: Long,
    val actualizadoEn: Long
)
