package com.contamovil.feature.contabilidad.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.contamovil.core.database.RespaldoManager
import com.contamovil.core.database.entity.TipoEntidad
import com.contamovil.core.database.entity.PerfilEntidadEntity
import com.contamovil.feature.contabilidad.data.PerfilRepository
import com.contamovil.feature.contabilidad.data.DiagnosticoLocal
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AjustesUi(
    val ultimoRespaldo: Long = 0L,
    val trabajando: Boolean = false,
    val mensaje: String? = null,
    /** Archivo elegido que espera la confirmación del usuario para restaurar. */
    val pendiente: Uri? = null,
    /** Si no es null, la app debe cerrarse (la base de datos quedó cerrada). */
    val reinicio: String? = null
)

@HiltViewModel
class AjustesViewModel @Inject constructor(
    private val manager: RespaldoManager,
    private val perfil: PerfilRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _ui = MutableStateFlow(AjustesUi(ultimoRespaldo = manager.ultimoRespaldo()))
    val ui: StateFlow<AjustesUi> = _ui

    val tipoEntidad: StateFlow<TipoEntidad?> = perfil.tipo
        .stateIn<TipoEntidad?>(viewModelScope, SharingStarted.Lazily, null)
    val perfilCompleto: StateFlow<PerfilEntidadEntity?> = perfil.perfil
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun exportar(destino: Uri, password: CharArray) {
        if (_ui.value.trabajando) {
            password.fill('\u0000')
            return
        }
        _ui.update { it.copy(trabajando = true, mensaje = null) }
        viewModelScope.launch {
            val resultado = manager.exportar(destino, password)
            _ui.update {
                it.copy(
                    trabajando = false,
                    ultimoRespaldo = manager.ultimoRespaldo(),
                    mensaje = resultado.fold(
                        onSuccess = { "Respaldo guardado correctamente." },
                        onFailure = { _ ->
                            DiagnosticoLocal.registrar(appContext, DiagnosticoLocal.Evento.STORAGE_WRITE_FAILED, "respaldo_exportar")
                            "No se pudo crear el respaldo. Comprueba el espacio disponible y vuelve a intentarlo."
                        }
                    )
                )
            }
        }
    }

    fun pedirRestaurar(origen: Uri) {
        if (_ui.value.trabajando) return
        _ui.update { it.copy(pendiente = origen, mensaje = null) }
    }

    fun cancelarRestaurar() {
        if (_ui.value.trabajando) return
        _ui.update { it.copy(pendiente = null) }
    }

    fun confirmarRestaurar(password: CharArray) {
        if (_ui.value.trabajando) {
            password.fill('\u0000')
            return
        }
        val origen = _ui.value.pendiente ?: run {
            password.fill('\u0000')
            return
        }
        _ui.update { it.copy(pendiente = null, trabajando = true, mensaje = null) }
        viewModelScope.launch {
            val resultado = manager.restaurar(origen, password)
            _ui.update {
                when {
                    resultado.isSuccess -> it.copy(
                        trabajando = false,
                        reinicio = "Datos restaurados correctamente. La app se reiniciará para cargarlos."
                    )
                    !manager.baseAbierta() -> {
                        DiagnosticoLocal.registrar(appContext, DiagnosticoLocal.Evento.RESTORE_FAILED, "respaldo_restaurar")
                        it.copy(
                            trabajando = false,
                            reinicio = "La base de datos quedó cerrada durante la restauración. Reinicia la aplicación y conserva el archivo de respaldo original."
                        )
                    }
                    else -> {
                        DiagnosticoLocal.registrar(appContext, DiagnosticoLocal.Evento.RESTORE_FAILED, "respaldo_restaurar")
                        it.copy(
                            trabajando = false,
                            mensaje = "No se pudo restaurar el respaldo. Los datos actuales se mantienen si la base de datos sigue abierta. Comprueba la contraseña y la integridad del archivo antes de volver a intentarlo."
                        )
                    }
                }
            }
        }
    }

    fun reiniciar() = manager.reiniciarApp()
}
