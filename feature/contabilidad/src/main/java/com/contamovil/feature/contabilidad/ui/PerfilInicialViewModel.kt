package com.contamovil.feature.contabilidad.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.core.database.entity.EstadoValidacionPerfil
import com.contamovil.core.database.entity.PerfilEntidadEntity
import com.contamovil.core.database.entity.TitularidadEntidad
import com.contamovil.feature.contabilidad.data.PerfilRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PerfilInicialState(
    val nombre: String = "",
    val direccion: String = "",
    val titularidad: String = TitularidadEntidad.ESTATAL,
    val forma: String = "EMPRESA_ESTATAL",
    val organismo: String = "",
    val actividad: String = "",
    val guardando: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class PerfilInicialViewModel @Inject constructor(
    private val repository: PerfilRepository
) : ViewModel() {
    private val _ui = MutableStateFlow(PerfilInicialState())
    val ui: StateFlow<PerfilInicialState> = _ui
    // null puede significar "aún no se ha leído la base de datos" o "no existe perfil".
    // Este estado separado evita mostrar el asistente de configuración durante el arranque.
    private val _perfil = MutableStateFlow<PerfilEntidadEntity?>(null)
    val perfil: StateFlow<PerfilEntidadEntity?> = _perfil

    private val _perfilCargado = MutableStateFlow(false)
    val perfilCargado: StateFlow<Boolean> = _perfilCargado

    init {
        viewModelScope.launch {
            repository.perfil.collect { valor ->
                _perfil.value = valor
                _perfilCargado.value = true
            }
        }
    }

    fun nombre(v: String) = _ui.update { it.copy(nombre = v, error = null) }
    fun direccion(v: String) = _ui.update { it.copy(direccion = v) }
    fun organismo(v: String) = _ui.update { it.copy(organismo = v) }
    fun actividad(v: String) = _ui.update { it.copy(actividad = v) }

    fun titularidad(v: String) = _ui.update {
        val forma = when (v) {
            TitularidadEntidad.ESTATAL -> "EMPRESA_ESTATAL"
            TitularidadEntidad.PRIVADA -> "MIPYME_PRIVADA"
            TitularidadEntidad.MIXTA -> "MIPYME_MIXTA"
            TitularidadEntidad.ORGANIZACIONES -> "ENTIDAD_ORGANIZACION"
            else -> "TCP"
        }
        it.copy(titularidad = v, forma = forma, error = null)
    }

    fun forma(v: String) = _ui.update { it.copy(forma = v, error = null) }

    fun guardar(onListo: () -> Unit) {
        val s = _ui.value
        if (s.nombre.isBlank()) {
            _ui.update { it.copy(error = "Escribe el nombre del negocio.") }
            return
        }
        _ui.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                val regimen: String
                val nomenclador: String?
                val variante: String?
                val validacion: String
                when (s.forma) {
                    "EMPRESA_ESTATAL" -> {
                        regimen = "Contabilidad empresarial"
                        nomenclador = "EMPRESARIAL_494_2016_407_2019"
                        variante = "ESTATAL"
                        validacion = EstadoValidacionPerfil.PROVISIONAL
                    }
                    "MIPYME_PRIVADA" -> {
                        regimen = "Contabilidad empresarial"
                        nomenclador = "EMPRESARIAL_494_2016_407_2019"
                        variante = null
                        validacion = EstadoValidacionPerfil.PROVISIONAL
                    }
                    "TCP" -> {
                        regimen = "Régimen de trabajador por cuenta propia"
                        nomenclador = null
                        variante = null
                        validacion = EstadoValidacionPerfil.PENDIENTE
                    }
                    else -> {
                        regimen = "Régimen contable por validar"
                        nomenclador = null
                        variante = null
                        validacion = EstadoValidacionPerfil.PENDIENTE
                    }
                }
                repository.guardarPerfil(
                    nombre = s.nombre, direccion = s.direccion,
                    titularidad = s.titularidad, formaJuridica = s.forma,
                    tamano = null, organismo = s.organismo, actividad = s.actividad,
                    regimen = regimen, nomenclador = nomenclador, variante = variante,
                    estado = validacion
                )
                _ui.update { it.copy(guardando = false) }
                onListo()
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, error = e.message ?: "No se pudo guardar el perfil.") }
            }
        }
    }
}
