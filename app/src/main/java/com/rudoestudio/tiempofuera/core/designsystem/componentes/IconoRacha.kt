package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha

/**
 * El fuego de la racha según el día: a color si ya la activaste, gris si no, y con un "!" que
 * late cuando está en peligro. En iOS: `.estadoRacha(_:altoAviso:)` (EstadoRachaModifier).
 */
@Composable
fun IconoRacha(estado: EstadoRacha, modifier: Modifier = Modifier, imagenModifier: Modifier = Modifier, altoAviso: Dp = 30.dp) {
    val saturacion by animateFloatAsState(if (estado == EstadoRacha.ACTIVA) 1f else 0f, tween(400), label = "saturacion")
    val latido = rememberInfiniteTransition(label = "latido")
    val escala by latido.animateFloat(0.9f, 1.15f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "escala")
    Box(modifier.semantics { contentDescription = estado.textoAccesible }) {
        Image(
            painterResource(R.drawable.racha_icon), null, imagenModifier,
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturacion) }),
        )
        // A la izquierda: a la derecha del fuego van el número y los "¡!" de la racha.
        AnimatedVisibility(
            estado == EstadoRacha.EN_PELIGRO,
            Modifier.align(Alignment.TopStart),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Image(
                painterResource(R.drawable.simbolo_exclamacion_amarillo), null,
                Modifier
                    .height(altoAviso)
                    .offset(x = -altoAviso * 0.2f, y = -altoAviso * 0.1f)
                    .rotate(-12f)
                    .graphicsLayer { scaleX = escala; scaleY = escala },
            )
        }
    }
}
