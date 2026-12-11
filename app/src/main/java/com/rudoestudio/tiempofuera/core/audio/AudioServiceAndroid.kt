package com.rudoestudio.tiempofuera.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.staticCompositionLocalOf
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Sonidos cortos con `SoundPool`: se cargan una vez al arrancar y suenan sin retraso.
 * Respeta el volumen de "juego" del teléfono (en silencio no suena) y no corta la música del
 * usuario, como la categoría `.ambient` de iOS. En iOS: `AudioService` (AVAudioPlayer).
 */
@Singleton
class AudioServiceAndroid @Inject constructor(
    @ApplicationContext contexto: Context,
) : AudioService {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    /** Las versiones de cada sonido, ya cargadas en el pool. */
    private val cargados: Map<Sonido, List<Int>> = Sonido.entries.associateWith { s ->
        s.recursos.map { pool.load(contexto, recursoRaw(it), 1) }
    }

    private val ultimaVersion = mutableMapOf<Sonido, Int>()

    // Si todavía no termina de cargar, `play` regresa 0 y no suena: no pasa nada.
    override fun reproducir(sonido: Sonido, variante: Int?) {
        val versiones = cargados.getValue(sonido)
        val indice = synchronized(ultimaVersion) {
            Sonido.elegirVersion(versiones.size, variante, ultimaVersion[sonido], Random::nextInt)
                .also { ultimaVersion[sonido] = it }
        }
        val volumen = if (sonido.variaVolumen) 0.8f + Random.nextFloat() * 0.2f else 1f
        if (pool.play(versiones[indice], volumen, volumen, 1, 0, 1f) == 0) {
            AppLogger.warning("No se pudo reproducir ${sonido.recursos[indice]}.")
        }
    }

    companion object {
        /** `R.raw.<nombre>`: los nombres de [Sonido.recursos] son los que deja `importar_assets_ios.py`. */
        fun recursoRaw(nombre: String): Int = R.raw::class.java.getField(nombre).getInt(null)
    }
}

/**
 * El [AudioService] para usar desde Compose (botones y animaciones sin ViewModel), como el
 * `AudioService.shared` de iOS. Lo provee `MainActivity`; en ViewModels se inyecta con Hilt.
 * Sin proveer (previews, galería en Android Studio) no suena nada.
 */
val LocalAudio = staticCompositionLocalOf<AudioService> { SinSonido }

private object SinSonido : AudioService {
    override fun reproducir(sonido: Sonido, variante: Int?) = Unit
}
