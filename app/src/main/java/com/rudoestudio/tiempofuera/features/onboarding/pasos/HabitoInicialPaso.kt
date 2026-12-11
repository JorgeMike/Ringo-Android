package com.rudoestudio.tiempofuera.features.onboarding.pasos

import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.ligas.Liga
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.features.ligas.TarjetaLiga
import com.rudoestudio.tiempofuera.features.onboarding.HabitoInicialViewModel

/**
 * Paso 15: ¿qué hábitos quieres formar? Las ligas de las divisiones que eligió salen marcadas;
 * las que no elija quedan bloqueadas y puede abrirlas cuando quiera (M15.6). En iOS:
 * `HabitoInicialView` (iOS 1.2). El rediseño de los paneles va con M15.3.
 */
@Composable
fun HabitoInicialPaso(viewModel: HabitoInicialViewModel, divisiones: Set<DivisionMision>, alContinuar: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(divisiones) { viewModel.cargar(divisiones) }
    val desplazamiento = rememberScrollState()

    FondoOnboarding {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                Modifier.padding(top = 24.dp, start = 12.dp, end = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TituloGrande("¿Qué hábitos quieres formar?", 34, Modifier.semantics { heading() }, alineacion = TextAlign.Center)
                TextoPaso("Elige uno o varios. Los demás quedan bloqueados y podrás abrirlos cuando quieras.", tamano = 15)
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .desvanecidoInferior(desplazamiento.canScrollForward)
                    .verticalScroll(desplazamiento)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                estado.ligas.forEach { liga -> OpcionHabito(liga, liga.id in estado.seleccion) { viewModel.alternar(liga) } }
            }
            val n = estado.seleccion.size
            TextoPaso(
                when (n) {
                    0 -> "Elige al menos un hábito."
                    1 -> "1 hábito elegido"
                    else -> "$n hábitos elegidos"
                },
                tamano = 14,
            )
            BotonL(
                ColoresTF.Amarillo, "¡A ENTRENAR!",
                alTocar = { viewModel.guardar(alContinuar) },
                habilitado = estado.puedeContinuar,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }

    AlertaRingo(
        visible = estado.error != null,
        titulo = "Algo salió mal",
        mensaje = recordarUltimo(estado.error).orEmpty(),
        alCerrar = viewModel::limpiarError,
    )
}

/** La misma tarjeta de la lista de ligas: a color y con palomita si está elegida. */
@Composable
private fun OpcionHabito(liga: Liga, elegida: Boolean, alTocar: () -> Unit) {
    val haptics = LocalHaptics.current
    val audio = LocalAudio.current
    val escala by animateFloatAsState(if (elegida) 1f else 0.96f, spring(0.6f), label = "escala")
    Box(
        Modifier
            .clickable(role = Role.Button, onClick = { audio.reproducir(Sonido.CLIC); haptics.impacto(EstiloImpacto.LIGERO); alTocar() })
            .semantics(mergeDescendants = true) {
                selected = elegida
                stateDescription = if (elegida) "Elegido" else "No elegido"
            },
    ) {
        TarjetaLiga(
            liga, rachaDias = 0, bloqueada = false, alTocar = null,
            modifier = Modifier
                .graphicsLayer { scaleX = escala; scaleY = escala; alpha = if (elegida) 1f else 0.7f }
                .saturacion(if (elegida) 1f else 0f),
        )
        AnimatedVisibility(
            elegida,
            Modifier.align(Alignment.TopEnd).padding(end = 24.dp).offset(y = 22.dp),
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Image(
                painterResource(R.drawable.check), null,
                Modifier
                    .background(ColoresTF.Verde, CircleShape)
                    .border(3.dp, ColoresTF.AzulNoche, CircleShape)
                    .padding(8.dp)
                    .size(34.dp),
            )
        }
    }
}
