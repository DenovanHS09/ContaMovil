package com.contamovil.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TipoEntidad {
    MIPYME_PRIVADA,
    MIPYME_ESTATAL,
    TRABAJADOR_CUENTA_PROPIA,
    OTRA_ESTATAL,
    OTRA_NO_ESTATAL
}

/** Clasificación jerárquica de titularidad. Se almacena como texto para facilitar futuras ampliaciones. */
object TitularidadEntidad {
    const val ESTATAL = "ESTATAL"
    const val PRIVADA = "PRIVADA"
    const val MIXTA = "MIXTA"
    const val ORGANIZACIONES = "ORGANIZACIONES"
    const val PERSONA_NATURAL = "PERSONA_NATURAL"
}

object EstadoValidacionPerfil {
    const val CONFIRMADO = "CONFIRMADO"
    const val PROVISIONAL = "PROVISIONAL"
    const val PENDIENTE = "PENDIENTE"
}

/**
 * Perfil único de la contabilidad (id=1).
 * tipoEntidad se conserva por compatibilidad con instalaciones anteriores.
 * Los campos nuevos son opcionales para que la migración no invente información.
 */
@Entity(tableName = "perfil_entidad")
data class PerfilEntidadEntity(
    @PrimaryKey val id: Long = 1,
    val tipoEntidad: TipoEntidad,
    val actualizadoEn: Long,
    val nombreNegocio: String? = null,
    val direccion: String? = null,
    val titularidad: String? = null,
    val formaJuridica: String? = null,
    val tamano: String? = null,
    val organismo: String? = null,
    val actividadPrincipal: String? = null,
    val regimenContable: String? = null,
    val nomencladorId: String? = null,
    val variantePatrimonial: String? = null,
    val estadoValidacion: String = EstadoValidacionPerfil.PENDIENTE,
    val logo: ByteArray? = null
)
