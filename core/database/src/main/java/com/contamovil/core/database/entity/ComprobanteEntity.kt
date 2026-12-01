package com.contamovil.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cabecera de un comprobante de operaciones. Moneda única: CUP. */
@Entity(
    tableName = "comprobantes",
    indices = [Index(value = ["numero"], unique = true)]
)
data class ComprobanteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: Int,
    /** Fecha como día de época (LocalDate.toEpochDay). */
    val fecha: Long,
    val concepto: String,
    val creadoEn: Long,
    /** Momento (ms) de la última edición; null si nunca se ha editado. */
    val modificadoEn: Long? = null,
    /** Momento (ms) de anulación; null mientras el comprobante está vigente. */
    val anuladoEn: Long? = null,
    /** Motivo obligatorio de la anulación. */
    val motivoAnulacion: String? = null
)
