package com.rudoestudio.tiempofuera.di

import com.rudoestudio.tiempofuera.BuildConfig
import com.rudoestudio.tiempofuera.core.audio.AudioServiceAndroid
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.core.hapticos.HapticServiceAndroid
import com.rudoestudio.tiempofuera.core.notificaciones.NotificationServiceAndroid
import com.rudoestudio.tiempofuera.data.carrera.RastreadorCarreraAndroid
import com.rudoestudio.tiempofuera.domain.misiones.RastreadorCarrera
import com.rudoestudio.tiempofuera.domain.bloqueo.CobraProteccionApagada
import com.rudoestudio.tiempofuera.domain.luchadores.CalculadorDeNivel
import com.rudoestudio.tiempofuera.domain.luchadores.NivelPoderCalculator
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import com.rudoestudio.tiempofuera.domain.servicios.HapticService
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Singleton
import kotlin.random.Random

/** Servicios del sistema (en iOS: los `*Service` que arma `AppContainer`). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ServiciosModule {

    @Binds
    abstract fun haptic(impl: HapticServiceAndroid): HapticService

    @Binds
    abstract fun notificaciones(impl: NotificationServiceAndroid): NotificationService

    @Binds
    abstract fun audio(impl: AudioServiceAndroid): AudioService

    @Binds
    abstract fun rastreadorCarrera(impl: RastreadorCarreraAndroid): RastreadorCarrera

    companion object {
        /** La hora y el día del teléfono. Los tests pasan un `Clock` fijo. */
        @Provides
        fun reloj(): Clock = Clock.systemDefaultZone()

        /** Los sorteos (misiones, luchadores). Los tests pasan una semilla fija. */
        @Provides
        fun azar(): Random = Random.Default

        @Provides
        fun calculadorDeNivel(): CalculadorDeNivel = NivelPoderCalculator()

        /** Solo la versión publicada cobra la racha al apagar la protección (M3.12). */
        @Provides
        @CobraProteccionApagada
        fun cobraProteccionApagada(): Boolean = !BuildConfig.DEBUG

        @Provides
        @Singleton
        @AlcanceApp
        fun alcanceApp(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
