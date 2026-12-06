package com.rudoestudio.tiempofuera.features.ligas

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.domain.luchadores.OjosLuchador
import com.rudoestudio.tiempofuera.domain.luchadores.TonoPiel
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador

// Piezas de la pelea de barrera (M15.7, iOS 1.2) que también usan la lucha ganada y la perdida.

/** El ícono de cada tipo. En iOS: `TipoLuchador.nombreIcono`. */
@get:DrawableRes
internal val TipoLuchador.icono: Int
    get() = when (this) {
        TipoLuchador.PIEDRA -> R.drawable.tipo_roca_icon
        TipoLuchador.PAPEL -> R.drawable.tipo_papel_icon
        TipoLuchador.TIJERA -> R.drawable.tipo_tijeras_icon
        TipoLuchador.VERSATIL -> R.drawable.tipo_versatil_icon
    }

/** El sprite de un luchador por el nombre de su imagen de iOS (con skin o sin ella). */
@DrawableRes
internal fun spriteDe(imagen: String): Int =
    AssetsIos.imagen(imagen) ?: AssetsIos.imagen(imagen.substringBefore('_')) ?: R.drawable.ringo

/** Tiñe la cara de rojo, como `.colorMultiply(Color(red: 1, green: 0.45, blue: 0.45))` de iOS. */
private val CaraRoja = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(1f, 0.45f, 0.45f, 1f) })

/** Cada X con su tamaño y giro, como el estilo irregular de la app. Fijo por ojo: siempre igual. */
private val IrregularidadTache = listOf(1.15f to -10f, 0.85f to 12f, 1f to 4f)

/**
 * El sprite del luchador (cuadrado, [tamano] de lado); herido, con la cara roja y una X en cada
 * ojo. En la pantalla de derrota solo van las X ([caraRoja] en falso). En iOS: `SpriteLuchador`.
 */
@Composable
internal fun SpriteLuchador(imagen: String, tamano: Dp, modifier: Modifier = Modifier, herido: Boolean = false, caraRoja: Boolean = true) {
    Box(modifier.size(tamano)) {
        Image(
            ImageBitmap.imageResource(spriteDe(imagen)), null,
            contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
            colorFilter = if (herido && caraRoja) CaraRoja else null,
            modifier = Modifier.size(tamano),
        )
        val escala = tamano / OjosLuchador.LADO_SPRITE
        OjosLuchador.de(imagen).ojos.forEachIndexed { i, (x, y) ->
            val (crece, giro) = IrregularidadTache[i % IrregularidadTache.size]
            val alto = escala * OjosLuchador.ALTO_TACHE * crece
            // El asset tal cual, con su proporción de 43 × 45 y su propio contorno.
            val ancho = alto * 43f / 45f
            AnimatedVisibility(
                herido,
                Modifier.offset(escala * x - ancho / 2, escala * y - alto / 2),
                enter = scaleIn(spring(0.5f, Spring.StiffnessMedium), initialScale = 1.6f) + fadeIn(),
                exit = fadeOut(),
            ) {
                Image(painterResource(R.drawable.xmark_blanca), null, Modifier.size(ancho, alto).rotate(giro))
            }
        }
    }
}

/**
 * Puño de pixel art con el tono de piel del luchador. El asset es su puño izquierdo; el derecho
 * es el mismo en espejo. En iOS: `PunoLuchador`.
 */
@Composable
internal fun PunoLuchador(tono: TonoPiel, esDerecho: Boolean, tamano: Dp, modifier: Modifier = Modifier) {
    Image(
        ImageBitmap.imageResource(if (tono == TonoPiel.OSCURO) R.drawable.punio_b else R.drawable.punio_a), null,
        contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
        modifier = modifier
            .size(tamano)
            .graphicsLayer { if (esDerecho) scaleX = -1f },
    )
}

/**
 * La mano que enseña qué tocar en los tutoriales: se acerca con [acercamiento] (0…1) y se cierra
 * al presionar. En iOS: `PunoDemo`.
 */
@Composable
internal fun PunoDemo(acercamiento: Double, presionando: Boolean, modifier: Modifier = Modifier) {
    val tamano = 110.dp
    Image(
        ImageBitmap.imageResource(if (presionando) R.drawable.mano_b else R.drawable.mano_a), null,
        contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
        modifier = modifier
            // Siempre a su tamaño: va encima de botones más bajos que ella (en iOS, un overlay).
            .requiredSize(tamano)
            .graphicsLayer {
                rotationZ = -20f
                translationX = ((1 - acercamiento) * 40).toFloat() * density
                translationY = ((1 - acercamiento) * 50 + if (presionando) 6 else 0).toFloat() * density
                alpha = acercamiento.toFloat().coerceIn(0f, 1f)
            },
    )
}

/** Cómo entra cada pieza de las pantallas de lucha. En iOS: `EntradaLucha`. */
internal enum class EntradaLucha {
    /** Se infla desde el centro, con rebote. */
    POP,

    /** Fade con una leve subida, para textos. */
    APARECE,

    /** Cae desde grande, como sello: para los títulos. */
    SELLO,
}

/** En iOS: `.entrada(_:visible:)` (ResumenLucha.swift). */
internal fun Modifier.entrada(estilo: EntradaLucha, visible: Boolean): Modifier = composed {
    val v by animateFloatAsState(
        if (visible) 1f else 0f,
        if (estilo == EntradaLucha.APARECE) tween(450, easing = FastOutSlowInEasing) else spring(0.55f, Spring.StiffnessMediumLow),
        label = "entrada",
    )
    graphicsLayer {
        val inicial = when (estilo) {
            EntradaLucha.POP -> 0.001f
            EntradaLucha.APARECE -> 0.92f
            EntradaLucha.SELLO -> 2.6f
        }
        val escala = inicial + (1 - inicial) * v
        scaleX = escala
        scaleY = escala
        alpha = v.coerceIn(0f, 1f)
        if (estilo == EntradaLucha.APARECE) translationY = (1 - v) * 18 * density
    }
}

/** Color de la barra de vida: verde casi llena, amarilla a media vida y roja al final. En iOS: `MinijuegoBarreraView.colorVida`. */
internal fun colorVida(vida: Double): Color = when {
    // Umbrales lejos de 1/3 y 2/3 para que `1 - 1/3` no se cuente como llena.
    vida > 0.7 -> ColoresTF.Verde
    vida > 0.4 -> ColoresTF.Amarillo
    else -> ColoresTF.Rojo
}

/** Lo que te dice el rival abajo; cambia en cada round. En iOS: `MinijuegoBarreraView.burlas`. */
internal val BurlasPelea = listOf(
    "¡Lero lero, candelero!\nMucho ladra, poco muerdes.",
    "¿Eso es todo?\nMi abuelita pega más fuerte.",
    "¡Ni me despeinaste!\nÉchale más ganas.",
    "Más lento que la fila\nde las tortillas.",
    "¡Ándale, ándale!\nQue no tengo todo el día.",
    "Te voy a dejar como\ntamal sin hoja.",
)

@Composable
internal fun AparecerConPop(visible: Boolean, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    AnimatedVisibility(visible, modifier, enter = scaleIn(initialScale = 0.4f) + fadeIn(), exit = scaleOut(targetScale = 0.4f) + fadeOut()) { contenido() }
}
