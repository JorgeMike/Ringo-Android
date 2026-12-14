package com.rudoestudio.tiempofuera.features.ligas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Al reclamar un nivel (M9.2): el poder y las monedas vuelan a tu luchador, que se sacude al
 * recibirlos; después sale el festejo. En iOS: `reclamarConMicrointeraccion` de `NivelRowView`.
 */
@Stable
class AnimacionCobro {
    /** Mientras corre, el botón no se puede volver a tocar. */
    var enCurso by mutableStateOf(false)
        private set

    internal val vuelo = Animatable(0f)
    internal val presencia = Animatable(0f)
    internal val escala = Animatable(ESCALA_INICIAL)
    internal val giro = Animatable(0f)

    /**
     * @param cobrar se llama cuando los íconos llegan.
     * @param seCobro espera el resultado; si falló, los íconos se desvanecen sin la sacudida.
     */
    suspend fun correr(cobrar: () -> Unit, seCobro: suspend () -> Boolean, alRecibir: () -> Unit) {
        if (enCurso) return
        enCurso = true
        try {
            vuelo.snapTo(0f)
            giro.snapTo(0f)
            escala.snapTo(ESCALA_INICIAL)
            coroutineScope {
                launch { presencia.animateTo(1f, tween(120)) }
                launch { escala.animateTo(0.82f, spring(0.75f, 438f)) }
                launch { vuelo.animateTo(1f, tween(480, easing = EaseIn)) }
                delay(500)
            }
            cobrar()
            if (seCobro()) {
                alRecibir()
                coroutineScope {
                    val crece = launch { escala.animateTo(1.12f, spring(0.55f, 631f)) }
                    giro.animateTo(7f, tween(90))
                    giro.animateTo(-7f, tween(80, easing = EaseInOut))
                    giro.animateTo(5f, tween(80, easing = EaseInOut))
                    crece.cancel()
                    launch { escala.animateTo(1f, spring(0.5f, 685f)) }
                    launch { giro.animateTo(0f, spring(0.5f, 685f)) }
                    delay(180)
                }
            }
            presencia.animateTo(0f, tween(200))
        } finally {
            enCurso = false
        }
    }

    companion object {
        /** Lo que dura la sacudida: el festejo espera esto después de cobrar. */
        const val SACUDIDA_MS = 430L
        private const val ESCALA_INICIAL = 0.65f
    }
}

/** Los íconos y el luchador encima de la fila. No recibe toques ni se lee en voz alta. */
@Composable
fun VueloDePremios(animacion: AnimacionCobro, recompensa: RecompensaNivel, luchador: Int, par: Boolean, modifier: Modifier = Modifier) {
    if (!animacion.enCurso) return
    BoxWithConstraints(modifier) {
        val destinoX = if (par) maxWidth - 48.dp else 48.dp
        val destinoY = minOf(48.dp, maxHeight / 2)
        val origenX = maxWidth / 2
        listOfNotNull(
            (R.drawable.puntos_poder_icon to origenX - 17.dp).takeIf { recompensa.puntosPoder > 0 },
            (R.drawable.moneda_icon to origenX + 17.dp).takeIf { recompensa.monedas > 0 },
        ).forEach { (icono, x) ->
            Image(
                painterResource(icono), null,
                Modifier
                    .offset(x - 16.dp, destinoY - 16.dp)
                    .size(32.dp)
                    .graphicsLayer {
                        val v = animacion.vuelo.value
                        translationX = (destinoX - x).toPx() * v
                        scaleX = 1 - 0.7f * v
                        scaleY = scaleX
                        alpha = (1 - 0.3f * v) * animacion.presencia.value
                    },
            )
        }
        Box(
            Modifier
                .offset(destinoX - 34.dp, destinoY - 34.dp)
                .size(68.dp)
                .graphicsLayer {
                    scaleX = animacion.escala.value
                    scaleY = scaleX
                    rotationZ = animacion.giro.value
                    alpha = animacion.presencia.value
                },
            contentAlignment = Alignment.Center,
        ) { ImagenPixel(luchador, 68.dp) }
    }
}
