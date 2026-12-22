package com.rudoestudio.tiempofuera

import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.DefaultLifecycleObserver
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.core.notificaciones.NotificacionMisionEnCurso
import com.rudoestudio.tiempofuera.data.bloqueo.VigilanteProteccionWorker
import com.rudoestudio.tiempofuera.data.racha.FinDeDiaWorker
import com.rudoestudio.tiempofuera.data.sincronizacion.ProgramadorSincronizacion
import com.rudoestudio.tiempofuera.domain.bloqueo.AtenderProteccionUseCase
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import com.rudoestudio.tiempofuera.widget.ActualizadorWidgetRacha
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TiempoFueraApp : Application(), Configuration.Provider {
    @Inject
    lateinit var fabricaWorkers: HiltWorkerFactory

    @Inject
    lateinit var sincronizacion: ProgramadorSincronizacion

    @Inject
    lateinit var atenderProteccion: AtenderProteccionUseCase

    @Inject
    @AlcanceApp
    lateinit var alcance: CoroutineScope

    @Inject
    lateinit var notificacionMision: NotificacionMisionEnCurso

    @Inject
    lateinit var widgetRacha: ActualizadorWidgetRacha

    /** Los workers reciben sus dependencias de Hilt (por eso el manifest apaga el arranque automático). */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(fabricaWorkers).build()

    override fun onCreate() {
        super.onCreate()
        sincronizacion.programarPeriodica()
        VigilanteProteccionWorker.programar(this)
        FinDeDiaWorker.programar(this)
        FinDeDiaWorker.procesarAhora(this)
        notificacionMision.iniciar()
        widgetRacha.iniciar()
        // Al mandar la app a segundo plano se sube el progreso, si cambió (M16.13). Los niveles
        // de luchadores y ligas solo viven aquí hasta subirse: sin esto, reinstalar los perdía.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) = sincronizacion.subirAlSalir()
        })
        // Tras "Forzar detención" no corre nada nuestro hasta que se vuelve a abrir la app.
        alcance.launch { runCatching { atenderProteccion(avisarAtorada = false) }.onFailure { AppLogger.error(it, "TiempoFueraApp") } }
    }
}
