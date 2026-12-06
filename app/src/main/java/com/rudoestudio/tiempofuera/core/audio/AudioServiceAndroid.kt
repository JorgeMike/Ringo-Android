package com.rudoestudio.tiempofuera.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Sonidos cortos con `SoundPool`: se cargan una vez y suenan sin retraso. Respeta el volumen
 * de "juego" del teléfono (en silencio no suena). En iOS: `AudioService` (AVAudioPlayer).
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

    private val campana = pool.load(contexto, R.raw.campana_ringo, 1)
    private val campanaRound = pool.load(contexto, R.raw.campana_corta, 1)
    private val golpe = pool.load(contexto, R.raw.foley_combat_stylized_fist_punch_03, 1)
    private val golpeRecibido = pool.load(contexto, R.raw.foley_combat_stylized_fist_punch_08, 1)
    private val combo = pool.load(contexto, R.raw.foley_combat_kung_fu_sequence_hits_01, 1)
    private val subidaNivel = pool.load(contexto, R.raw.subida_nivel, 1)
    private val luchaGanada = pool.load(contexto, R.raw.lucha_ganada, 1)

    // Si todavía no termina de cargar, `play` regresa 0 y no suena: no pasa nada.
    private fun sonar(id: Int, volumen: Float = 1f) {
        pool.play(id, volumen, volumen, 1, 0, 1f)
    }

    /** Los que suenan muy seguido cambian un poco de volumen cada vez para no cansar (como iOS). */
    private fun volumenVariado() = 0.8f + Random.nextFloat() * 0.2f

    override fun reproducirCampanaRingo() = sonar(campana)

    override fun reproducirCampanaRound() = sonar(campanaRound)

    override fun reproducirGolpe() = sonar(golpe, volumenVariado())

    override fun reproducirGolpeRecibido() = sonar(golpeRecibido, volumenVariado())

    override fun reproducirCombo() = sonar(combo)

    override fun reproducirSubidaNivel() = sonar(subidaNivel)

    override fun reproducirLuchaGanada() = sonar(luchaGanada)
}
