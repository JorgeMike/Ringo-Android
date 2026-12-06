package com.rudoestudio.tiempofuera.features.ligas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import kotlinx.coroutines.delay

/** Qué sonido pide el cartel en cada momento: los toca el `AudioService` del ViewModel. */
enum class SonidoCartel { CHOQUE, LUCHADOR, VS }

private const val ALTO_FRANJA = 290f

/** Una mitad de la franja, recortada por la diagonal que ya trae el arte. En iOS: `MitadDiagonal`. */
private class MitadDiagonal(private val superior: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Generic(
        Path().apply {
            moveTo(0f, size.height)
            lineTo(size.width, 0f)
            if (superior) lineTo(0f, 0f) else lineTo(size.width, size.height)
            close()
        },
    )
}

/**
 * El cartel "VS" antes de la pelea (iOS 1.2): la franja entra partida por los dos lados hasta
 * chocar, los luchadores llegan girando, salen los nombres y cae el "VS" sacudiendo todo. Al
 * terminar abre el minijuego. En iOS: `PresentacionPeleaView`.
 */
@Composable
internal fun PresentacionPelea(usuario: Luchador, rival: Luchador, alSonar: (SonidoCartel) -> Unit, alTerminar: () -> Unit) {
    val haptics = LocalHaptics.current
    // fondo, franja, usuario, rival, nombres, vs
    var piezas by remember { mutableIntStateOf(0) }
    var saliendo by remember { mutableStateOf(false) }
    val sacudida = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        listOf(0L, 120L, 220L, 160L, 180L, 200L).forEachIndexed { i, retardo ->
            delay(retardo)
            piezas = i + 1
            when (i) {
                1 -> {
                    // Campanazo del ring justo cuando las mitades chocan, no cuando arrancan.
                    delay(200)
                    alSonar(SonidoCartel.CHOQUE)
                    haptics.impacto(EstiloImpacto.FUERTE)
                }
                2, 3 -> {
                    alSonar(SonidoCartel.LUCHADOR)
                    haptics.impacto(EstiloImpacto.MEDIO)
                }
                5 -> {
                    alSonar(SonidoCartel.VS)
                    haptics.impacto(EstiloImpacto.FUERTE)
                }
            }
        }
        // El "VS" cae y sacude el cartel.
        listOf(14f, -12f, 8f, -5f, 0f).forEach { sacudida.animateTo(it, tween(50, easing = LinearEasing)) }
        delay(1000)
        saliendo = true
        delay(250)
        alTerminar()
    }
    fun visible(i: Int) = piezas > i
    val fondo by animateFloatAsState(if (visible(0)) 0.6f else 0f, tween(250), label = "fondo")
    val franja by animateFloatAsState(if (visible(1)) 0f else 1f, spring(0.8f, 600f), label = "franja")
    val llegaUsuario by animateFloatAsState(if (visible(2)) 1f else 0f, spring(0.55f, 270f), label = "usuario")
    val llegaRival by animateFloatAsState(if (visible(3)) 1f else 0f, spring(0.55f, 270f), label = "rival")
    val nombres by animateFloatAsState(if (visible(4)) 1f else 0f, spring(0.55f, Spring.StiffnessMediumLow), label = "nombres")
    val vs by animateFloatAsState(if (visible(5)) 1f else 0f, spring(0.5f, Spring.StiffnessMedium), label = "vs")
    val salida by animateFloatAsState(if (saliendo) 1f else 0f, tween(250), label = "salida")
    // Flotan a contratiempo: uno sube mientras el otro baja.
    val flote by rememberInfiniteTransition(label = "flote").animateFloat(-6f, 6f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "y")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = fondo))
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .semantics { contentDescription = "${usuario.nombre} contra ${rival.nombre}" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = sacudida.value * density
                    val e = 1 + 0.25f * salida
                    scaleX = e
                    scaleY = e
                    alpha = 1 - salida
                },
            contentAlignment = Alignment.Center,
        ) {
            // La franja viene partida por su diagonal: cada mitad entra por su lado hasta chocar.
            Box(Modifier.fillMaxWidth().height(ALTO_FRANJA.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                listOf(true, false).forEach { amarilla ->
                    Image(
                        painterResource(R.drawable.fondo_pelea_g), null, contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .requiredSize((ALTO_FRANJA * 461f / 257f).dp, ALTO_FRANJA.dp)
                            .graphicsLayer { translationX = (if (amarilla) -640 else 640) * franja * density }
                            .clip(MitadDiagonal(superior = amarilla)),
                    )
                }
            }
            LuchadorCartel(usuario, espejo = false, Modifier.graphicsLayer {
                rotationZ = -45 + 35 * llegaUsuario
                translationX = (-420 + 332 * llegaUsuario) * density
                translationY = (-70 + flote * if (visible(5)) 1 else 0) * density
            })
            LuchadorCartel(rival, espejo = true, Modifier.graphicsLayer {
                rotationZ = 45 - 37 * llegaRival
                translationX = (420 - 328 * llegaRival) * density
                translationY = (70 - flote * if (visible(5)) 1 else 0) * density
            })
            NombrePelea(usuario.nombre, ColoresTF.Verde, Modifier.offset(82.dp, (-118).dp).graphicsLayer { rotationZ = -4f; scaleX = nombres; scaleY = nombres; alpha = nombres.coerceIn(0f, 1f) })
            NombrePelea(rival.nombre, ColoresTF.Celeste, Modifier.offset((-80).dp, 118.dp).graphicsLayer { rotationZ = -4f; scaleX = nombres; scaleY = nombres; alpha = nombres.coerceIn(0f, 1f) })
            TextoContorno(
                "VS", TextStyle(fontFamily = PirataOne, fontSize = 104.sp), ColoresTF.Blanco, Color.Black, 3.dp,
                Modifier.offset(x = (-10).dp).graphicsLayer {
                    // Cae como sello: de grande a su tamaño.
                    val e = 2.6f - 1.6f * vs
                    scaleX = e
                    scaleY = e
                    rotationZ = -6f
                    alpha = vs.coerceIn(0f, 1f)
                },
            )
        }
    }
}

@Composable
private fun LuchadorCartel(luchador: Luchador, espejo: Boolean, modifier: Modifier) {
    ImagenPixel(spriteDe(luchador.imagen), 180.dp, modifier.graphicsLayer { if (espejo) scaleX = -1f })
}

@Composable
private fun NombrePelea(texto: String, relleno: Color, modifier: Modifier) {
    TextoContorno(
        texto, TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 22.sp),
        ColoresTF.Blanco, relleno, 1.5.dp, modifier, maxLineas = 1,
    )
}
