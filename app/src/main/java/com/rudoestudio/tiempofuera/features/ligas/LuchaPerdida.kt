package com.rudoestudio.tiempofuera.features.ligas

import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import com.rudoestudio.tiempofuera.features.recompensas.FilaPremiosLucha
import com.rudoestudio.tiempofuera.features.recompensas.LuchadorConPuno
import com.rudoestudio.tiempofuera.features.recompensas.PremioEnergia
import com.rudoestudio.tiempofuera.features.recompensas.PremioPuntosPoder
import com.rudoestudio.tiempofuera.features.recompensas.TextoTituloLucha
import kotlinx.coroutines.delay

private enum class PiezaDerrota { LUCHADOR, KO, TITULO, RESUMEN, PREMIO1, PREMIO2, BURLA, BOTON }

/** Cada pieza espera su retardo DESPUÉS de la anterior. En iOS: el `guion` de `LuchaPerdidaView`. */
private val GuionDerrota = listOf(100L, 450L, 350L, 350L, 150L, 150L, 250L, 300L)

/**
 * "DERROTA" (iOS 1.2): tu luchador cae, le sale el KO, el resumen en ceros y lo que puedes hacer:
 * volver a intentar (gasta un intento), pasar con medio premio (la constancia ya abrió la
 * barrera) o salir. En iOS: `LuchaPerdidaView`.
 */
@Composable
internal fun LuchaPerdida(
    imagen: String,
    burla: String,
    puedeReintentar: Boolean,
    alPasar: () -> Unit,
    alReintentar: () -> Unit,
    alSalir: () -> Unit,
    alSonarKo: () -> Unit,
) {
    val haptics = LocalHaptics.current
    var visibles by remember { mutableIntStateOf(0) }
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        GuionDerrota.forEachIndexed { i, retardo ->
            delay(retardo)
            visibles = i + 1
            when (PiezaDerrota.entries[i]) {
                PiezaDerrota.KO -> {
                    alSonarKo()
                    haptics.impacto(EstiloImpacto.FUERTE)
                }
                PiezaDerrota.TITULO -> {
                    haptics.notificacion(TipoNotificacion.ERROR)
                    // Temblor corto de toda la pantalla cuando cae el título.
                    listOf(14f, -12f, 8f, 0f).forEach { sacudida.animateTo(it, tween(40, easing = LinearEasing)) }
                }
                else -> Unit
            }
        }
    }
    fun visible(p: PiezaDerrota) = visibles > p.ordinal
    val caida by animateFloatAsState(if (visible(PiezaDerrota.LUCHADOR)) 1f else 0f, spring(0.5f), label = "caida")

    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        FondoTienda()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
                .graphicsLayer { translationX = sacudida.value * density },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().height(50.dp)) {
                BotonRegresar(alSalir, Modifier.semantics { contentDescription = "Salir de la pelea" })
            }
            Spacer(Modifier.weight(1f))
            // Cae desde arriba y rebota en el piso; con el golpe le salen las X.
            LuchadorConPuno(
                imagen,
                Modifier.graphicsLayer {
                    rotationZ = 25 * (1 - caida)
                    translationY = -600 * (1 - caida) * density
                },
                herido = visible(PiezaDerrota.KO), puno = visible(PiezaDerrota.KO),
            )
            TextoTituloLucha("DERROTA", 96, Modifier.offset(y = (-44).dp).rotate(-3f).entrada(EntradaLucha.SELLO, visible(PiezaDerrota.TITULO)))
            Column(
                Modifier.offset(y = (-32).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                EtiquetaIrregular("Resumen", Modifier.entrada(EntradaLucha.APARECE, visible(PiezaDerrota.RESUMEN)))
                FilaPremiosLucha(Modifier.alpha(if (visible(PiezaDerrota.RESUMEN)) 1f else 0f)) {
                    PremioPuntosPoder(0, Modifier.entrada(EntradaLucha.POP, visible(PiezaDerrota.PREMIO1)))
                    PremioEnergia(0, Modifier.entrada(EntradaLucha.POP, visible(PiezaDerrota.PREMIO2)))
                }
                Text(
                    if (puedeReintentar) burla.replace("\n", " ")
                    else "Ya no quedan intentos hoy. Vuelve mañana o completa una misión para ganar uno extra.",
                    style = TextStyle(fontFamily = Arvo, fontSize = 16.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp).entrada(EntradaLucha.APARECE, visible(PiezaDerrota.BURLA)),
                )
            }
            Spacer(Modifier.weight(1f))
            val listo = visible(PiezaDerrota.BOTON)
            Column(
                Modifier.padding(bottom = 8.dp).entrada(EntradaLucha.POP, listo),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (puedeReintentar) {
                    BotonL(ColoresTF.Naranja, "Volver a intentar", alTocar = alReintentar, habilitado = listo)
                    Text(
                        "Pasar con medio premio",
                        style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp, textDecoration = TextDecoration.Underline),
                        color = ColoresTF.Blanco,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clickable(enabled = listo, role = Role.Button, onClick = alPasar)
                            .padding(8.dp),
                    )
                } else {
                    BotonL(ColoresTF.Verde, "PASAR CON MEDIO PREMIO", alTocar = alPasar, habilitado = listo)
                }
            }
        }
    }
}
