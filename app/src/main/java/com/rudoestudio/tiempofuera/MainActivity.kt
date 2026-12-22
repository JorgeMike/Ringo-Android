package com.rudoestudio.tiempofuera

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.rudoestudio.tiempofuera.features.pantallachica.PantallaChica
import com.rudoestudio.tiempofuera.features.pantallachica.RingEquivocado
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.core.teclas.TeclaSubirVolumen
import com.rudoestudio.tiempofuera.domain.habitos.BonoHoraDificilUseCase
import com.rudoestudio.tiempofuera.domain.habitos.ProgramarAvisosHabitosUseCase
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarAperturaAppUseCase
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.domain.servicios.HapticService
import com.rudoestudio.tiempofuera.navigation.DeepLink
import com.rudoestudio.tiempofuera.navigation.RootScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    /** Deep link que llegó y la UI todavía no atiende (en iOS: `.onOpenURL`). */
    private val deepLinkPendiente = MutableStateFlow<DeepLink?>(null)

    @Inject
    lateinit var haptics: HapticService

    @Inject
    lateinit var audio: AudioService

    @Inject
    lateinit var bonoHoraDificil: BonoHoraDificilUseCase

    @Inject
    lateinit var registrarApertura: RegistrarAperturaAppUseCase

    @Inject
    @AlcanceApp
    lateinit var alcance: CoroutineScope

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos claros en las barras del sistema: los fondos de la app son colores de
        // marca oscuros (azul, rojo, morado…), aunque el tema de Material sea claro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (savedInstanceState == null) recibir(intent)
        setContent {
            val deepLink by deepLinkPendiente.collectAsState()
            CompositionLocalProvider(LocalHaptics provides haptics, LocalAudio provides audio) {
                TiempoFueraTheme {
                    // Cambia de pantalla sin reiniciar la app (plegables): se vuelve a medir con la configuración.
                    val configuracion = LocalConfiguration.current
                    val pantallaChica = remember(configuracion) { PantallaChica.deLaActividad(this@MainActivity) }
                    Box(Modifier.fillMaxSize()) {
                        RootScreen(
                            deepLinkPendiente = deepLink,
                            alAtenderDeepLink = { deepLinkPendiente.value = null },
                        )
                        if (pantallaChica) RingEquivocado()
                    }
                }
            }
        }
    }

    /** Señal de retención del historial de hábitos (M15.11); en iOS, al pasar a primer plano. */
    override fun onStart() {
        super.onStart()
        alcance.launch { runCatching { registrarApertura() }.onFailure { AppLogger.error(it, "MainActivity") } }
    }

    // launchMode="singleTask": un enlace con la app abierta llega aquí, no a onCreate.
    /** El botón de subir volumen lo puede pedir una pantalla (el contador de acciones). */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && TeclaSubirVolumen.ocupado) {
            // Dejarlo apretado no suma de más: solo cuenta cada vez que se aprieta.
            if (event.repeatCount == 0) TeclaSubirVolumen.atender()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && TeclaSubirVolumen.ocupado) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recibir(intent)
    }

    private fun recibir(intent: Intent?) {
        val link = DeepLink.desde(intent?.dataString) ?: return
        // Desde el aviso de la hora difícil: esa misión paga +50 % de monedas hoy (en iOS: `MainTabView`).
        if (link is DeepLink.IdMision && link.origen == ProgramarAvisosHabitosUseCase.ORIGEN_HORA_DIFICIL) {
            alcance.launch { runCatching { bonoHoraDificil.activar(link.id) }.onFailure { AppLogger.error(it, "MainActivity") } }
        }
        deepLinkPendiente.value = link
    }
}
