package com.contamovil.feature.contabilidad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.core.database.entity.PerfilEntidadEntity
import com.contamovil.core.database.entity.TitularidadEntidad
import com.contamovil.feature.contabilidad.data.PerfilRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PerfilEmpresarialUi(
    val cargando: Boolean = true,
    val nombre: String = "",
    val direccion: String = "",
    val titularidad: String = TitularidadEntidad.ESTATAL,
    val forma: String = "EMPRESA_ESTATAL",
    val organismo: String = "",
    val actividad: String = "",
    val tamano: String = "",
    val logo: ByteArray? = null,
    val eliminarLogo: Boolean = false,
    val clasificacionBloqueada: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)

@HiltViewModel
class PerfilEmpresarialViewModel @Inject constructor(
    private val repository: PerfilRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(PerfilEmpresarialUi())
    val ui: StateFlow<PerfilEmpresarialUi> = _ui

    init {
        viewModelScope.launch {
            val perfil = repository.obtenerPerfil()
            val bloqueada = repository.hayOperaciones()
            _ui.update {
                it.copy(
                    cargando = false,
                    nombre = perfil?.nombreNegocio.orEmpty(),
                    direccion = perfil?.direccion.orEmpty(),
                    titularidad = perfil?.titularidad ?: TitularidadEntidad.ESTATAL,
                    forma = perfil?.formaJuridica ?: "EMPRESA_ESTATAL",
                    organismo = perfil?.organismo.orEmpty(),
                    actividad = perfil?.actividadPrincipal.orEmpty(),
                    tamano = perfil?.tamano.orEmpty(),
                    logo = perfil?.logo,
                    clasificacionBloqueada = bloqueada,
                    error = if (perfil == null) "No se encontró un perfil empresarial para editar." else null
                )
            }
        }
    }

    fun nombre(v: String) = _ui.update { it.copy(nombre = v, error = null, mensaje = null) }
    fun direccion(v: String) = _ui.update { it.copy(direccion = v, mensaje = null) }
    fun organismo(v: String) = _ui.update { it.copy(organismo = v, mensaje = null) }
    fun actividad(v: String) = _ui.update { it.copy(actividad = v, mensaje = null) }
    fun tamano(v: String) = _ui.update { it.copy(tamano = v, mensaje = null) }
    fun logo(v: ByteArray?) = _ui.update { it.copy(logo = v, eliminarLogo = false, mensaje = null) }
    fun quitarLogo() = _ui.update { it.copy(logo = null, eliminarLogo = true, mensaje = null) }

    fun titularidad(v: String) = _ui.update {
        if (it.clasificacionBloqueada) it else {
            val forma = when (v) {
                TitularidadEntidad.ESTATAL -> "EMPRESA_ESTATAL"
                TitularidadEntidad.PRIVADA -> "MIPYME_PRIVADA"
                TitularidadEntidad.MIXTA -> "MIPYME_MIXTA"
                TitularidadEntidad.ORGANIZACIONES -> "ENTIDAD_ORGANIZACION"
                else -> "TCP"
            }
            it.copy(titularidad = v, forma = forma, organismo = if (v == TitularidadEntidad.ESTATAL) it.organismo else "", error = null, mensaje = null)
        }
    }

    fun forma(v: String) = _ui.update {
        if (it.clasificacionBloqueada) it else it.copy(forma = v, error = null, mensaje = null)
    }

    fun guardar(onGuardado: () -> Unit) {
        val s = _ui.value
        if (s.nombre.isBlank()) {
            _ui.update { it.copy(error = "El nombre o razón social es obligatorio.") }
            return
        }
        _ui.update { it.copy(guardando = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                val ok = repository.actualizarPerfil(
                    nombre = s.nombre,
                    direccion = s.direccion,
                    titularidad = s.titularidad,
                    formaJuridica = s.forma,
                    organismo = s.organismo,
                    actividad = s.actividad,
                    tamano = s.tamano,
                    logo = s.logo,
                    eliminarLogo = s.eliminarLogo
                )
                if (ok) {
                    _ui.update { it.copy(guardando = false, mensaje = "Perfil empresarial actualizado.") }
                    onGuardado()
                } else {
                    _ui.update {
                        it.copy(
                            guardando = false,
                            error = "No se pudo cambiar la clasificación: existen operaciones contables o falta el perfil."
                        )
                    }
                }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.message ?: "No se pudo guardar el perfil.") }
            }
        }
    }
}
