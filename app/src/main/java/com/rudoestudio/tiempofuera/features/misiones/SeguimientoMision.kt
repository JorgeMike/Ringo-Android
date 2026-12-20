package com.rudoestudio.tiempofuera.features.misiones

import com.rudoestudio.tiempofuera.domain.misiones.descripcionVisible
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TemporizadorBadges
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.domain.misiones.EstadoSeguimiento
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Cada cuánto se relee el uso de hoy, como iOS. */
private const val INTERVALO_LECTURA_MS = 15_000L

/**
 * Seguimiento de apps (M6.10): un anillo que se llena hacia la próxima recompensa con el uso
 * de las apps educativas, o con el tiempo seguido sin abrir las de distracción. Las vueltas
 * se juntan y se cobran cuando quieras; se puede repetir en el día. En iOS: `TrackingView`.
 */
@Composable
internal fun SeguimientoMision(mision: Mision, estado: EstadoFlujo, viewModel: MisionFlujoViewModel) {
    LaunchedEffect(Unit) {
        while (isActive) {
            viewModel.actualizarSeguimiento()
            delay(INTERVALO_LECTURA_MS)
        }
    }
    val s = estado.seguimiento ?: EstadoSeguimiento()
    val progreso by animateFloatAsState(s.progreso, tween(600, easing = FastOutSlowInEasing), label = "anillo")

    MisionLayout(espaciado = 12.dp, contenido = {
        Titulo("EN LA MIRA", "tus apps")
        TextoContorno(
            mision.descripcionVisible, arvo(18), ColoresTF.Blanco, ColoresTF.Negro, 2.dp,
            alineacion = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp),
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val grosor = 14.dp.toPx()
                val trazo = Stroke(grosor, cap = StrokeCap.Round)
                val margen = grosor / 2
                val lado = Size(size.width - grosor, size.height - grosor)
                val origen = Offset(margen, margen)
                // Guía tenue: marca por dónde se va llenando el anillo.
                drawArc(ColoresTF.Blanco.copy(alpha = 0.2f), 0f, 360f, false, origen, lado, style = Stroke(grosor))
                if (progreso > 0f) drawArc(ColoresTF.Celeste, -90f, 360f * progreso, false, origen, lado, style = trazo)
            }
            ImagenPixel(estado.luchador ?: R.drawable.ringo, 160.dp)
            androidx.compose.animation.AnimatedVisibility(
                s.recompensasPendientes > 0,
                Modifier.align(Alignment.TopEnd),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) { RecompensaVueltas(mision, s.recompensasPendientes, Modifier) }
        }
        // Solo minutos: el seguimiento de apps no cuenta segundos.
        Column(Modifier.offset(y = (-32).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LineaDecorativa(espejada = false)
                TemporizadorBadges("%02d".format(s.segundosAcumulados / 60))
                LineaDecorativa(espejada = true)
            }
            Text(
                if (s.pagaPorNoUsar) "MINUTOS SIN ABRIR TUS APPS" else "MINUTOS DETECTADOS HOY",
                style = arvo(13), color = ColoresTF.Blanco.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        AvisoMisionVista(
            if (s.sinAccesoAlUso) AvisoMision.sinAccesoAlUso else AvisoMision.tracking(s.recompensasPendientes, s.pagaPorNoUsar),
            Modifier.padding(horizontal = 24.dp).padding(top = 8.dp),
        )
        Spacer(Modifier.weight(1f))
    }, acciones = {
        AnimatedVisibility(
            s.completado,
            enter = slideInVertically(spring(0.75f, 400f)) { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            BotonL(
                ColoresTF.Amarillo,
                if (estado.guardando) "GUARDANDO..." else "¡RECLAMAR!",
                alTocar = viewModel::reclamarSeguimiento,
                habilitado = !estado.guardando,
            )
        }
    })
}
