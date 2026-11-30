package com.contamovil.feature.contabilidad.data

import com.contamovil.core.database.dao.PerfilDao
import com.contamovil.core.database.entity.EstadoValidacionPerfil
import com.contamovil.core.database.entity.PerfilEntidadEntity
import com.contamovil.core.database.entity.TipoEntidad
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PerfilRepository @Inject constructor(private val dao: PerfilDao) {
    val perfil: Flow<PerfilEntidadEntity?> = dao.observar()
    val tipo: Flow<TipoEntidad?> = perfil.map { it?.tipoEntidad }

    suspend fun hayOperaciones(): Boolean =
        dao.contarComprobantes() > 0 || dao.contarAsientos() > 0

    suspend fun guardar(tipo: TipoEntidad): Boolean {
        val anterior = dao.obtener()
        if (anterior != null && anterior.tipoEntidad != tipo && hayOperaciones()) return false
        dao.guardar(
            (anterior ?: PerfilEntidadEntity(tipoEntidad = tipo, actualizadoEn = System.currentTimeMillis()))
                .copy(tipoEntidad = tipo, actualizadoEn = System.currentTimeMillis())
        )
        return true
    }

    suspend fun guardarPerfil(
        nombre: String,
        direccion: String,
        titularidad: String,
        formaJuridica: String,
        tamano: String?,
        organismo: String,
        actividad: String,
        regimen: String,
        nomenclador: String?,
        variante: String?,
        estado: String,
        logo: ByteArray? = null
    ) {
        val tipoCompatibilidad = when {
            formaJuridica == "MIPYME_PRIVADA" -> TipoEntidad.MIPYME_PRIVADA
            formaJuridica == "MIPYME_ESTATAL" || titularidad == "ESTATAL" -> TipoEntidad.MIPYME_ESTATAL
            formaJuridica == "TCP" -> TipoEntidad.TRABAJADOR_CUENTA_PROPIA
            titularidad == "PRIVADA" || titularidad == "MIXTA" ||
                titularidad == "ORGANIZACIONES" -> TipoEntidad.OTRA_NO_ESTATAL
            else -> TipoEntidad.OTRA_ESTATAL
        }
        val anterior = dao.obtener()
        dao.guardar(
            PerfilEntidadEntity(
                tipoEntidad = anterior?.tipoEntidad ?: tipoCompatibilidad,
                actualizadoEn = System.currentTimeMillis(),
                nombreNegocio = nombre.trim(),
                direccion = direccion.trim().ifBlank { null },
                titularidad = titularidad,
                formaJuridica = formaJuridica,
                tamano = tamano,
                organismo = organismo.trim().ifBlank { null },
                actividadPrincipal = actividad.trim().ifBlank { null },
                regimenContable = regimen,
                nomencladorId = nomenclador,
                variantePatrimonial = variante,
                estadoValidacion = estado,
                logo = logo ?: anterior?.logo
            )
        )
    }
}
