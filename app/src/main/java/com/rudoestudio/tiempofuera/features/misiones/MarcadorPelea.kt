package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EstallidoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoQueCabe
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.TonoPiel
import com.rudoestudio.tiempofuera.domain.misiones.ImpactoPuno
import com.rudoestudio.tiempofuera.domain.misiones.PeleaMision
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import com.rudoestudio.tiempofuera.features.ligas.PunoLuchador
import com.rudoestudio.tiempofuera.features.ligas.SpriteLuchador
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// La misión como pelea (M16.4). En iOS: `MarcadorPeleaView.swift`.

/**
 * Lo que comparten la misión (publica su avance), el marcador (lo dibuja) y la escena del K.O.,
 * que va encima de toda la pantalla. En iOS: `ProgresoPeleaKey` + el estado de `PeleaMisionView`.
 */
@Stable
internal class EstadoPelea {
    /** Cuánto daño lleva el rival, de 0 a 1. */
    var progreso by mutableFloatStateOf(0f)

    /** El rival está en el centro de la pantalla: en el marcador queda su hueco. */
    var koEnCentro by mutableStateOf(false)

    /** Ya pasó por la escena: en el marcador se queda noqueado. */
    var koMostrado by mutableStateOf(false)

    /** Centro del rival en el marcador: de ahí sale hacia la escena y ahí regresa. */
    var lugarRival by mutableStateOf<Offset?>(null)

    val ko: Boolean get() = progreso >= 1f
}

/** `null` si la misión no se pelea. Con pelea, el marcador reemplaza su título. En iOS: `enPelea`. */
internal val LocalPelea = compositionLocalOf<EstadoPelea?> { null }

/** Cada misión publica aquí su avance; sin pelea no hace nada. En iOS: `.progresoPelea(_:)`. */
@Composable
internal fun PublicarProgresoPelea(progreso: Float) {
    val pelea = LocalPelea.current ?: return
    SideEffect { pelea.progreso = progreso.coerceIn(0f, 1f) }
}

private val SPRITE_MARCADOR = 96.dp
private val SPRITE_ESCENA = 190.dp
private const val DURACION_GOLPE_MS = 500
private const val DURACION_ESCENA_MS = 3_200L
private val PistaVida = Color(0xFFD9D9D9)

/** Valor en [ms] de una animación por tramos rectos: pares (momento, valor) en orden. */
internal fun porTramos(ms: Float, vararg tramos: Pair<Float, Float>): Float {
    if (ms <= tramos.first().first) return tramos.first().second
    tramos.toList().zipWithNext { (t0, v0), (t1, v1) -> if (ms <= t1) return v0 + (v1 - v0) * ((ms - t0) / (t1 - t0)) }
    return tramos.last().second
}

/**
 * Arriba de la misión: el rival del cartel con su vida. Cada avance es un puñetazo tuyo que se la
 * baja; al terminar queda noqueado. En iOS: `MarcadorPeleaView`.
 */
@Composable
internal fun MarcadorPelea(rival: Luchador, objetivo: String, tono: TonoPiel, pelea: EstadoPelea, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    val vida = 1f - pelea.progreso
    val noqueado = pelea.ko && pelea.koMostrado
    val golpes = PeleaMision.golpes(pelea.progreso)
    val vidaEnBarra by animateFloatAsState(vida, tween(350, delayMillis = 140, easing = EaseOut), label = "vida")
    val color = if (vida <= PeleaMision.VIDA_BAJA) ColoresTF.Rojo else ColoresTF.Verde

    // Solo pega cuando el avance sube; al restar una repetición la vida regresa sin golpe.
    var golpesPrevios by remember { mutableIntStateOf(golpes) }
    var impacto by remember { mutableStateOf(ImpactoPuno.siguiente(null)) }
    val golpe = remember { Animatable(DURACION_GOLPE_MS.toFloat()) }
    LaunchedEffect(golpes) {
        val sube = golpes > golpesPrevios
        golpesPrevios = golpes
        if (!sube) return@LaunchedEffect
        impacto = ImpactoPuno.siguiente(impacto)
        haptics.impacto(EstiloImpacto.MEDIO)
        golpe.snapTo(0f)
        golpe.animateTo(DURACION_GOLPE_MS.toFloat(), tween(DURACION_GOLPE_MS, easing = LinearEasing))
    }
    LaunchedEffect(pelea.ko) { if (pelea.ko) haptics.notificacion(TipoNotificacion.EXITO) }
    // Todo el marcador tiembla cuando el rival regresa noqueado.
    val temblor = remember { Animatable(510f) }
    LaunchedEffect(noqueado) {
        if (!noqueado) return@LaunchedEffect
        temblor.snapTo(0f)
        temblor.animateTo(510f, tween(510, easing = LinearEasing))
    }

    Column(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Pelea contra ${rival.nombre}. $objetivo"
            stateDescription = if (pelea.ko) "Rival noqueado" else "Vida del rival: ${(vida * 100).roundToInt()} %"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().graphicsLayer {
                translationX = porTramos(temblor.value, 120f to 0f, 160f to -8f, 210f to 7f, 260f to -4f, 510f to 0f) * density
            },
            contentAlignment = Alignment.CenterStart,
        ) {
            // Como en los juegos de pelea: el nombre y la barra salen de detrás del luchador.
            Column(Modifier.padding(start = SPRITE_MARCADOR - 30.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextoContorno(rival.nombre, pirata(28), ColoresTF.Blanco, color, 3.dp, Modifier.padding(start = 40.dp), maxLineas = 1)
                Box(Modifier.fillMaxWidth().height(20.dp).clip(remember { ParalelogramoShape(10.dp) }).background(PistaVida)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(vidaEnBarra.coerceIn(0f, 1f)).background(color))
                }
            }
            Box(
                Modifier.size(SPRITE_MARCADOR).onGloballyPositioned { pelea.lugarRival = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) },
                contentAlignment = Alignment.Center,
            ) {
                if (!pelea.koEnCentro) {
                    RivalMarcador(rival.imagen, noqueado, { golpe.value })
                    PunoMarcador(impacto, tono, { golpe.value })
                }
            }
        }
        TextoQueCabe(
            if (pelea.ko) "¡GANASTE LA PELEA!" else objetivo.uppercase(),
            arvo(13), if (pelea.ko) ColoresTF.AzulNoche else ColoresTF.Blanco,
            Modifier
                .background(if (pelea.ko) ColoresTF.Amarillo else ColoresTF.AzulNoche, remember { ParalelogramoShape(8.dp) })
                .padding(horizontal = 16.dp, vertical = 5.dp),
        )
    }
}

/** El rival: al recibir el golpe se sacude y destella; noqueado, se cae con sus estrellitas. */
@Composable
private fun RivalMarcador(imagen: String, noqueado: Boolean, golpe: () -> Float) {
    val caida by animateFloatAsState(if (noqueado) 1f else 0f, spring(0.5f, 250f), label = "caida")
    SpriteLuchador(
        imagen, SPRITE_MARCADOR, herido = noqueado,
        modifier = Modifier
            .graphicsLayer {
                rotationZ = -18f - 22f * caida
                translationX = (porTramos(golpe(), 130f to 0f, 180f to -10f, 250f to 5f, 450f to 0f) - 8f * caida) * density
                translationY = 8f * caida * density
            }
            .destello { porTramos(golpe(), 130f to 0f, 160f to 0.6f, 360f to 0f) },
    )
    AnimatedVisibility(noqueado, Modifier.offset(y = (-48).dp), enter = fadeIn(), exit = fadeOut()) { EstrellasMareo(26.dp, 14.dp) }
}

/** El puño entra desde tu lado, pega con un estallido y se va. En iOS: `puno`. */
@Composable
private fun PunoMarcador(impacto: ImpactoPuno, tono: TonoPiel, golpe: () -> Float) {
    val estallido = remember { EstallidoShape(9, 0.55f) }
    Box(Modifier.offset(impacto.x.dp, impacto.y.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.requiredSize(70.dp).graphicsLayer {
                val fuerza = porTramos(golpe(), 120f to 0f, 160f to 1f, 380f to 0f)
                rotationZ = impacto.giroEstallido
                scaleX = 0.4f + fuerza * 0.8f
                scaleY = scaleX
                alpha = fuerza
            }.background(ColoresTF.Amarillo, estallido),
            contentAlignment = Alignment.Center,
        ) { Box(Modifier.size(38.dp).background(Color.White, estallido)) }
        PunoLuchador(
            tono, esDerecho = true, tamano = 64.dp,
            modifier = Modifier.graphicsLayer {
                val ms = golpe()
                val x = porTramos(ms, 0f to 90f, 140f to 10f, 260f to 6f, 440f to 40f)
                translationX = x * cos(impacto.anguloEntrada) * density
                translationY = x * sin(impacto.anguloEntrada) * density
                rotationZ = impacto.giroPuno
                scaleX = porTramos(ms, 0f to 0.6f, 140f to 1.25f, 260f to 1f, 440f to 0.8f)
                scaleY = scaleX
                alpha = porTramos(ms, 0f to 0f, 40f to 1f, 280f to 1f, 440f to 0f)
            },
        )
    }
}

/** Aclara el dibujo sin salirse de su silueta. En iOS: `.brightness(_:)`. */
private fun Modifier.destello(fuerza: () -> Float) = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val f = fuerza()
        if (f > 0f) drawRect(Color.White, alpha = f.coerceAtMost(1f), blendMode = BlendMode.SrcAtop)
    }

/** Estrellitas dando vueltas sobre la cabeza del noqueado. En iOS: `EstrellasMareo`. */
@Composable
private fun EstrellasMareo(radio: Dp, estrella: Dp) {
    val giro by rememberInfiniteTransition(label = "mareo")
        .animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2_618, easing = LinearEasing)), label = "giro")
    val forma = remember { EstallidoShape(5, 0.45f) }
    Box(contentAlignment = Alignment.Center) {
        repeat(3) { i ->
            val angulo = giro + i * (2 * PI / 3).toFloat()
            Box(
                Modifier
                    .zIndex(sin(angulo))
                    .graphicsLayer {
                        translationX = cos(angulo) * radio.toPx()
                        translationY = sin(angulo) * radio.toPx() * 0.27f
                        scaleX = 0.8f + 0.25f * sin(angulo)
                        scaleY = scaleX
                    }
                    .size(estrella)
                    .background(ColoresTF.AzulNoche, forma)
                    .padding(1.5.dp)
                    .background(ColoresTF.Amarillo, forma),
            )
        }
    }
}

// region Escena del K.O.

/**
 * Al noquear al rival, la escena: viaja al centro de la pantalla, cae y regresa al marcador. Si te
 * rendiste, el noqueado eres tú y al terminar se cierra la misión. Va encima de todo, también del
 * botón de regresar. En iOS: `PeleaMisionView`.
 */
@Composable
internal fun EscenasPelea(pelea: EstadoPelea, rival: Luchador, usuarioImagen: String, rendido: Boolean, alSonarCampana: () -> Unit, alSalir: () -> Unit) {
    LaunchedEffect(pelea.ko, rendido) {
        if (!pelea.ko || rendido || pelea.koMostrado) return@LaunchedEffect
        // Primero termina el último puñetazo y se vacía la barra.
        delay(600)
        pelea.koEnCentro = true
    }
    when {
        rendido -> EscenaKO(usuarioImagen, "¡TE NOQUEARON!", ColoresTF.Rojo, origen = null, alSonarCampana, alSalir)
        pelea.koEnCentro -> EscenaKO(
            rival.imagen, "¡${rival.nombre} FUERA DE COMBATE!", ColoresTF.Amarillo, pelea.lugarRival, alSonarCampana,
        ) {
            pelea.koMostrado = true
            pelea.koEnCentro = false
        }
    }
}

/**
 * Se oscurece todo, una franja inclinada barre la pantalla, el luchador recibe el golpe y cae; luego
 * el sello K.O. sacude todo y salen las estrellitas y la leyenda. Dura 3.2 s o hasta un toque. Con
 * [origen] viaja desde ahí y regresa; sin él, solo aparece. En iOS: `EscenaKOView`.
 */
@Composable
private fun EscenaKO(imagen: String, leyenda: String, color: Color, origen: Offset?, alSonarCampana: () -> Unit, alCerrar: () -> Unit) {
    val haptics = LocalHaptics.current
    // fondo, franja, golpe, sello, leyenda
    var piezas by remember { mutableIntStateOf(0) }
    var saliendo by remember { mutableStateOf(false) }
    var centro by remember { mutableStateOf<Offset?>(null) }
    val viaje = remember { Animatable(0f) }
    val sacudida = remember { Animatable(0f) }
    val brillo = remember { Animatable(0f) }

    fun cerrar() {
        saliendo = true
    }
    LaunchedEffect(Unit) {
        alSonarCampana()
        launch { viaje.animateTo(1f, spring(0.78f, 130f)) }
        launch { delay(DURACION_ESCENA_MS); cerrar() }
        listOf(0L, 120L, 380L, 550L, 180L).forEachIndexed { i, retardo ->
            delay(retardo)
            piezas = i + 1
            when (i) {
                1 -> launch { delay(200); haptics.impacto(EstiloImpacto.FUERTE) }
                2 -> {
                    haptics.impacto(EstiloImpacto.FUERTE)
                    launch { brillo.snapTo(0.8f); brillo.animateTo(0f, tween(250, easing = LinearEasing)) }
                }
                3 -> haptics.impacto(EstiloImpacto.FUERTE)
            }
        }
        listOf(14f, -12f, 8f, -5f, 0f).forEach { sacudida.animateTo(it, tween(50, easing = LinearEasing)) }
    }
    LaunchedEffect(saliendo) {
        if (!saliendo) return@LaunchedEffect
        if (origen != null) viaje.animateTo(0f, spring(0.9f, 200f, visibilityThreshold = 0.01f))
        alCerrar()
    }

    fun visible(i: Int) = piezas > i && (!saliendo || origen == null)
    val fondo by animateFloatAsState(if (visible(0)) 0.6f else 0f, tween(250), label = "fondo")
    val franja by animateFloatAsState(if (visible(1)) 1f else 0f, spring(0.8f, 385f), label = "franja")
    val caida by animateFloatAsState(if (piezas > 2) 1f else 0f, spring(0.5f, 320f), label = "caida")
    val sello by animateFloatAsState(if (visible(3)) 1f else 0f, spring(0.5f, 440f), label = "sello")
    val texto by animateFloatAsState(if (visible(4)) 1f else 0f, spring(0.7f, 320f), label = "leyenda")

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = fondo))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = ::cerrar)
            .clearAndSetSemantics {
                contentDescription = leyenda
                role = Role.Button
                onClick("Continuar") { cerrar(); true }
            }
            .graphicsLayer { translationX = sacudida.value * density },
        contentAlignment = Alignment.Center,
    ) {
        FranjaKO(color, franja)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(SPRITE_ESCENA)
                    .onGloballyPositioned { centro = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }
                    .graphicsLayer {
                        val v = viaje.value
                        val destino = centro
                        if (origen != null && destino != null) {
                            val menor = SPRITE_MARCADOR / SPRITE_ESCENA
                            translationX = (origen.x - destino.x) * (1 - v)
                            translationY = (origen.y - destino.y) * (1 - v)
                            scaleX = menor + (1 - menor) * v
                        } else {
                            scaleX = 0.3f + 0.7f * v
                            alpha = if (origen != null) 0f else v.coerceIn(0f, 1f)
                        }
                        scaleY = scaleX
                    },
                contentAlignment = Alignment.Center,
            ) {
                SpriteLuchador(
                    imagen, SPRITE_ESCENA, herido = piezas > 2,
                    modifier = Modifier
                        .graphicsLayer {
                            rotationZ = -10f - 30f * caida
                            translationX = -10f * caida * density
                            translationY = 12f * caida * density
                        }
                        .destello { brillo.value },
                )
                androidx.compose.animation.AnimatedVisibility(visible(4), Modifier.offset(y = (-95).dp), enter = fadeIn(), exit = fadeOut()) {
                    EstrellasMareo(62.dp, 26.dp)
                }
                EstampaKO(140.dp, Modifier.offset(84.dp, 64.dp).graphicsLayer {
                    // Cae como sello, de grande a su tamaño; al irse se encoge con el luchador.
                    scaleX = if (saliendo) sello else 2.2f - 1.2f * sello
                    scaleY = scaleX
                    alpha = sello.coerceIn(0f, 1f)
                })
            }
            TextoContorno(
                leyenda, pirata(30), ColoresTF.Blanco, Color.Black, 2.5.dp, alineacion = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp).graphicsLayer {
                    rotationZ = -4f
                    scaleX = 0.5f + 0.5f * texto
                    scaleY = scaleX
                    alpha = texto.coerceIn(0f, 1f)
                },
            )
        }
    }
}

/**
 * Banda inclinada más ancha que la pantalla que entra barriendo de izquierda a derecha: sombra dura,
 * color y dos filetes blancos, como de campeonato. En iOS: `FranjaKO`.
 */
@Composable
private fun FranjaKO(color: Color, avance: Float) {
    Box(
        Modifier.requiredSize(1100.dp, 240.dp).rotate(-8f).graphicsLayer {
            transformOrigin = TransformOrigin(0f, 0.5f)
            scaleX = avance
        },
    ) {
        Box(Modifier.fillMaxSize().offset(y = 12.dp).background(Color.Black))
        Box(Modifier.fillMaxSize().background(color))
        listOf(Alignment.TopCenter, Alignment.BottomCenter).forEach {
            Box(Modifier.align(it).padding(vertical = 14.dp).fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.75f)))
        }
    }
}

/** El sello rojo. En iOS: `EstampaKO`. */
@Composable
private fun EstampaKO(tamano: Dp, modifier: Modifier) {
    val forma = remember { EstallidoShape(12, 0.7f) }
    Box(modifier.requiredSize(tamano).rotate(-12f), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().offset((-3).dp, 4.dp).background(ColoresTF.AzulNoche, forma))
        Box(Modifier.fillMaxSize().background(ColoresTF.Rojo, forma))
        TextoContorno("K.O.", pirata(52), ColoresTF.Blanco, ColoresTF.AzulNoche, 3.5.dp, maxLineas = 1)
    }
}

// endregion

/** Para ver el puñetazo y el K.O.: cada toque es una repetición. */
@Preview(heightDp = 800)
@Composable
private fun PeleaPreview() = TiempoFueraTheme {
    val pelea = remember { EstadoPelea() }
    val rival = DatosPreview.ligas.first().luchadorEstrella
    Box(Modifier.fillMaxSize().background(ColoresTF.FondoMisiones).clickable { pelea.progreso = (pelea.progreso + 0.2f).coerceAtMost(1f) }) {
        MarcadorPelea(rival, "Haz 5 lagartijas", TonoPiel.CLARO, pelea, Modifier.padding(20.dp))
        EscenasPelea(pelea, rival, "Ringo", rendido = false, {}, {})
    }
}
