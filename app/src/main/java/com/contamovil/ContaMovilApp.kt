package com.contamovil

import android.app.Application
import com.contamovil.feature.contabilidad.data.NormativaRepository
import com.contamovil.feature.contabilidad.data.DiagnosticoLocal
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ContaMovilApp : Application() {

    @Inject lateinit var normativa: NormativaRepository

    override fun onCreate() {
        super.onCreate()
        val manejadorAnterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            DiagnosticoLocal.registrarExcepcion(
                this,
                DiagnosticoLocal.Evento.APP_UNCAUGHT,
                error,
                "app"
            )
            if (manejadorAnterior != null) {
                manejadorAnterior.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
        // Carga la normativa y completa las cuentas de la Res. 407/2019 (solo añade; es idempotente)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { normativa.inicializar() }
                .onFailure {
                    DiagnosticoLocal.registrarExcepcion(
                        this@ContaMovilApp,
                        DiagnosticoLocal.Evento.APP_STARTUP_FAILED,
                        it,
                        "normativa"
                    )
                }
        }
    }
}
