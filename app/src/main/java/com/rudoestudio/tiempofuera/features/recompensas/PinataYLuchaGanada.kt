package com.rudoestudio.tiempofuera.features.recompensas

import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.BoxScope
import com.rudoestudio.tiempofuera.domain.carteleras.PremioFuncion
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.features.carteleras.GolpesPinata
import com.rudoestudio.tiempofuera.features.carteleras.diaDePinataNueva
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.rememberGuion
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaIrregular
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private const val GOLPES_PINATA = 5
private val MensajesGolpe = listOf("¡Rómpela!", "¡Así se hace!", "¡Más fuerte!", "¡Ya casi!")
private val ColoresConfeti = listOf(
    Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835), Color(0xFF43A047),
    Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFFEC407A), ColoresTF.Amarillo,
)

private class Confeti(val color: Color, val tamano: Float, val giro: Float, val dx: Float, val dy: Float, val deltaGiro: Float)

/**
 * La piñata (M7.3): varios sobres vienen dentro; cinco golpes y explota en confeti. Cada
 * golpe la voltea, sacude la pantalla y la deja temblando más fuerte. En iOS: `PinataView`
 * + `PinataViewModel`.
 *
 * Con [semanal] es la de la cartelera (M16.5): cuelga con los golpes de otros días, solo se le pega
 * si hay función ganada y cada golpe suelta energía y poder; al quinto salen los sobres.
 */
@Composable
internal fun PinataPantalla(rarezas: List<Rareza>, semanal: PinataSemanalUi? = null, alAbrir: () -> Unit) {
    val audio = LocalAudio.current
    val haptics = LocalHaptics.current
    val alcance = rememberCoroutineScope()
    var golpes by remember { mutableIntStateOf(semanal?.golpesPrevios ?: 0) }
    // En la de la semana: lo que soltó el golpe de hoy; `null` mientras no se le pega.
    var premio by remember { mutableStateOf<PremioFuncion?>(null) }
    var cobrando by remember { mutableStateOf(false) }
    var fallo by remember { mutableStateOf(false) }
    val botin = remember { Animatable(0f) }
    val explotando = if (semanal == null) golpes >= GOLPES_PINATA else premio?.sobresPinata != null
    val giroY = remember { Animatable(0f) }
    val giroZ = remember { Animatable(0f) }
    val empujon = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val sacudida = remember { Animatable(0f) }
    val destello = remember { Animatable(0f) }
    val explosion = remember { Animatable(1f) }
    val onda = remember { Animatable(0f) }
    val vuelo = remember { Animatable(0f) }
    val confeti = remember {
        List(60) {
            Confeti(
                ColoresConfeti.random(), Random.nextFloat() * 12 + 8, Random.nextFloat() * 360,
                Random.nextFloat() * 400 - 200, Random.nextFloat() * 540 - 120, Random.nextFloat() * 1080 - 540,
            )
        }
    }

    // Tiembla sin parar, más rápido y más fuerte con cada golpe.
    val nivel = if (semanal != null && premio == null) 0 else golpes.coerceAtMost(3)
    val temblor = rememberInfiniteTransition(label = "temblor")
    val fase by temblor.animateFloat(-1f, 1f, infiniteRepeatable(tween(listOf(1, 80, 50, 30)[nivel], easing = LinearEasing), RepeatMode.Reverse), label = "fase")
    val amplitud = if (explotando) 0f else listOf(0f, 3f, 7f, 14f)[nivel]

    fun animarGolpe(n: Int, rompe: Boolean) {
        if (rompe) {
            audio.reproducir(Sonido.PINATA_ESTALLIDO)
            haptics.sacudidaFuerte(0.4)
            alcance.launch {
                coroutineScope {
                    launch { destello.snapTo(0.85f); destello.animateTo(0f, tween(400)) }
                    launch { for (x in listOf(22f, -22f, 18f, -14f, 0f)) sacudida.animateTo(x, tween(40)) }
                    launch { onda.snapTo(0f); onda.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
                    launch { explosion.animateTo(1.35f, tween(120)); explosion.animateTo(0f, tween(180)) }
                    launch { giroY.animateTo(360f, tween(300)) }
                    launch { delay(80); vuelo.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
                    if (semanal == null) launch { delay(880); alAbrir() }
                }
            }
            return
        }
        audio.reproducir(Sonido.PINATA_GOLPE, variante = n - 1) // más agudo con cada golpe
        haptics.impacto(EstiloImpacto.FUERTE)
        val lado = if (n % 2 == 0) 1f else -1f
        alcance.launch {
            launch { destello.snapTo(0.4f); destello.animateTo(0f, tween(240)) }
            launch {
                val intensidad = n * 5f + 8f
                for (x in listOf(intensidad, -intensidad, intensidad / 2, 0f)) sacudida.animateTo(x, tween(40))
            }
            launch {
                giroY.animateTo(lado * 60, tween(70))
                giroY.animateTo(-lado * 25, spring(dampingRatio = 0.25f, stiffness = 180f))
                giroY.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 200f))
            }
            launch {
                giroZ.animateTo(lado * 14, tween(70))
                giroZ.animateTo(-lado * 6, spring(dampingRatio = 0.25f, stiffness = 180f))
                giroZ.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 200f))
            }
            launch {
                empujon.animateTo(Offset(lado * 18, -10f), tween(70))
                empujon.animateTo(Offset(-lado * 8, 4f), spring(dampingRatio = 0.25f, stiffness = 180f))
                empujon.animateTo(Offset.Zero, spring(dampingRatio = 0.35f, stiffness = 200f))
            }
        }
    }

    fun golpear() {
        if (semanal == null) {
            if (explotando) return
            golpes++
            animarGolpe(golpes, rompe = golpes >= GOLPES_PINATA)
            return
        }
        if (!semanal.disponible || premio != null || cobrando) return
        cobrando = true
        alcance.launch {
            // Primero se cobra y luego se festeja: si falla, el golpe sigue disponible.
            val cobrado = semanal.cobrar()
            cobrando = false
            fallo = cobrado == null
            if (cobrado == null) return@launch
            premio = cobrado
            golpes = cobrado.golpes.coerceAtMost(GOLPES_PINATA)
            animarGolpe(golpes, rompe = cobrado.sobresPinata != null)
            botin.animateTo(1f, tween(DURACION_BOTIN_MS, easing = LinearEasing))
        }
    }

    Box(Modifier.fillMaxSize().background(ColoresTF.Verde).clipToBounds()) {
        val celeste = ColorFilter.tint(ColoresTF.Celeste)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.estrella_fondo), null, colorFilter = celeste, modifier = Modifier.wrapContentSize(unbounded = true))
            Image(painterResource(R.drawable.estrella2_fondo), null, colorFilter = celeste, modifier = Modifier.wrapContentSize(unbounded = true).offset(40.dp, (-50).dp))
            Image(painterResource(R.drawable.estrella3_fondo), null, colorFilter = celeste, modifier = Modifier.wrapContentSize(unbounded = true).size(1472.dp, 1638.dp).offset(30.dp, (-60).dp))
        }
        Box(Modifier.fillMaxSize().alpha(destello.value).background(Color.White))
        if (explotando) {
            Canvas(Modifier.fillMaxSize()) {
                val origen = Offset(size.width / 2, size.height / 2 - 60.dp.toPx())
                val v = vuelo.value
                confeti.forEach { c ->
                    val centro = origen + Offset(c.dx.dp.toPx() * v, c.dy.dp.toPx() * v)
                    val ancho = c.tamano.dp.toPx()
                    rotate(c.giro + c.deltaGiro * v, centro) {
                        drawRoundRect(
                            c.color.copy(alpha = 1 - v), centro - Offset(ancho / 2, ancho / 4), Size(ancho, ancho / 2), CornerRadius(2.dp.toPx()),
                        )
                    }
                }
                if (onda.value in 0.001f..0.999f) {
                    drawCircle(Color.White.copy(alpha = 0.6f * (1 - onda.value)), 40.dp.toPx() * (0.1f + onda.value * 4.9f), center, style = Stroke(3.dp.toPx()))
                }
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .offset { IntOffset(sacudida.value.dp.roundToPx(), 0) }
                .rotate(sacudida.value / 5),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            when {
                semanal == null || (premio == null && semanal.disponible) -> Titulo("DALE DURO", "¡a la piñata!")
                premio == null -> Titulo("PIÑATA", "de la semana")
                explotando -> Titulo("¡SOBRES!", "de la piñata")
                else -> Titulo("¡TOMA!", "lo que soltó")
            }
            if (semanal == null) TextoContorno(
                "Trae ${rarezas.size} ${if (rarezas.size == 1) "sobre" else "sobres"} adentro",
                arvo(16), ColoresTF.Blanco, Color.Black, 2.dp,
            )
            Spacer(Modifier.weight(1f))
            Box(Modifier.height(300.dp), contentAlignment = Alignment.Center) {
                if (semanal?.rota != true) ImagenPixel(
                    R.drawable.pinata, 240.dp,
                    Modifier
                        .offset { IntOffset((empujon.value.x + fase * amplitud).dp.roundToPx(), empujon.value.y.dp.roundToPx()) }
                        .graphicsLayer {
                            val e = (1 + golpes.coerceAtMost(GOLPES_PINATA - 1) * 0.07f) * explosion.value
                            scaleX = e
                            scaleY = e
                            rotationY = giroY.value
                            rotationZ = giroZ.value
                            cameraDistance = 6 * density
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = "Golpear la piñata") { golpear() },
                    descripcion = "Piñata",
                )
                premio?.let { Botin(it.recompensa, botin.value) }
            }
            Spacer(Modifier.weight(1f))
            val mensaje = when {
                semanal != null -> mensajeSemanal(semanal, premio, golpes, fallo)
                explotando -> "¡BOOM!"
                golpes == 0 -> "¡Toca la piñata para romperla!"
                else -> MensajesGolpe[(golpes - 1).coerceAtMost(MensajesGolpe.lastIndex)]
            }
            val colorMensaje = listOf(ColoresTF.Blanco, ColoresTF.Amarillo, ColoresTF.Naranja, ColoresTF.Rojo)[nivel]
            TextoContorno(
                mensaje, pirata(28), colorMensaje, Color.Black, 4.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        // En la de la semana los golpes de otros días ya cuentan: crecería desde el principio.
                        val e = if (semanal != null) 1f else 1 + golpes.coerceAtMost(4) * 0.12f
                        scaleX = e
                        scaleY = e
                    },
            )
            if (semanal != null) {
                GolpesPinata(golpes, 40.dp, 14.dp, ColoresTF.Amarillo, ColoresTF.Blanco.copy(alpha = 0.25f), Modifier.padding(top = 18.dp))
                // Siempre ocupa su lugar: la piñata no brinca al aparecer.
                val puedeSalir = !semanal.disponible || (premio != null && botin.value >= 1f) || fallo
                BotonL(
                    ColoresTF.Amarillo, if (explotando) "ABRIR SOBRES" else if (premio != null) "¡LISTO!" else "VOLVER",
                    alTocar = { semanal.alCerrar(premio?.sobresPinata.orEmpty()) }, habilitado = puedeSalir,
                    modifier = Modifier.padding(top = 16.dp).alpha(if (puedeSalir) 1f else 0f),
                )
            } else TextoContorno(
                "¡Pégale con ganas!", arvo(18), ColoresTF.Blanco.copy(alpha = 0.7f), Color.Transparent, 0.dp,
                modifier = Modifier.padding(top = 18.dp).alpha(if (golpes > 0 && !explotando) 1f else 0f),
            )
            Spacer(Modifier.weight(1f))
        }
    }
    LaunchedEffect(Unit) { haptics.notificacion(TipoNotificacion.EXITO) }
}

/** La piñata de la cartelera: cómo está y qué hacer al pegarle. [cobrar] regresa `null` si no se pudo. */
internal class PinataSemanalUi(
    val golpesPrevios: Int,
    val disponible: Boolean,
    /** Ya rota esta semana y sin golpe pendiente: no hay nada colgado. */
    val rota: Boolean,
    val cobrar: suspend () -> PremioFuncion?,
    /** Recibe los sobres que soltó, si se rompió. */
    val alCerrar: (List<Rareza>) -> Unit,
)

private fun mensajeSemanal(semanal: PinataSemanalUi, premio: PremioFuncion?, golpes: Int, fallo: Boolean): String = when {
    premio?.sobresPinata != null -> premio.sobresPinata.size.let { "¡Te ${if (it == 1) "salió 1 sobre" else "salieron $it sobres"}!" }
    premio != null -> when (val faltan = GOLPES_PINATA - golpes) {
        0 -> "¡Le atinaste! El ${diaDePinataNueva()} cuelga una nueva."
        1 -> "¡Le atinaste! Te falta 1 golpe."
        else -> "¡Le atinaste! Te faltan $faltan golpes."
    }
    fallo -> "Se resbaló el palo. Intenta de nuevo."
    semanal.rota -> "¡Ya la rompiste esta semana! El ${diaDePinataNueva()} cuelga una nueva."
    semanal.disponible -> "¡Toca la piñata para darle tu golpe!"
    else -> "Gana la función de hoy para darle un golpe."
}

private const val DURACION_BOTIN_MS = 1_400
private const val VUELO_PIEZA_MS = 850f

/**
 * Lo que soltó el golpe: las piezas brotan una tras otra, suben en arco y caen en su contador.
 * [avance] va de 0 a 1 en [DURACION_BOTIN_MS]. En iOS: `botin` + `resumenBotin`.
 */
@Composable
private fun BoxScope.Botin(recompensa: RecompensaMision, avance: Float) {
    val piezas = remember { List(14) { Triple(Random.nextFloat() * 300 - 150, Random.nextFloat() * 120 + 110, Random.nextFloat() * 720 - 360) } }
    val ms = avance * DURACION_BOTIN_MS
    piezas.forEachIndexed { i, (x, alto, giro) ->
        val t = (ms - i * 40) / VUELO_PIEZA_MS
        if (t <= 0f || t >= 1f) return@forEachIndexed
        val poder = i % 2 == 0
        val destinoX = if (poder) -62f else 62f
        val sube = (t / 0.53f).coerceAtMost(1f).let { 1 - (1 - it) * (1 - it) }
        val baja = ((t - 0.53f) / 0.47f).coerceAtLeast(0f).let { it * it }
        Image(
            painterResource(if (poder) R.drawable.puntos_poder_icon else R.drawable.moneda_icon), null,
            Modifier.offset((x * sube + (destinoX - x) * baja).dp, (-alto * sube + (alto + 184) * baja).dp).size(34.dp).rotate(giro * t),
        )
    }
    // El contador aparece justo cuando le llegan las primeras piezas.
    val entrada = ((ms - 550) / 300).coerceIn(0f, 1f)
    Row(
        Modifier.align(Alignment.BottomCenter).offset(y = 56.dp).graphicsLayer {
            alpha = entrada
            scaleX = 0.4f + 0.6f * entrada
            scaleY = scaleX
        },
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        listOf(R.drawable.puntos_poder_icon to recompensa.puntosPoder, R.drawable.moneda_icon to recompensa.monedas).forEach { (icono, valor) ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(icono), null, Modifier.size(36.dp))
                TextoContorno("+${valor ?: 0}", pirata(38), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp)
            }
        }
    }
}

/**
 * "¡Lucha ganada!" (M7.6, rediseñada en iOS 1.2): el fondo entra por capas, cae el título, tu
 * luchador llega en espiral y suelta el puño, y abajo el resumen de lo que ganaste. Los sobres
 * se abren después, en su propia pantalla. En iOS: `LuchaGanadaView`.
 */
@Composable
internal fun LuchaGanadaPantalla(
    recompensa: RecompensaNivel,
    luchador: Luchador,
    alSonarFanfarria: () -> Unit,
    alSonarPuno: () -> Unit,
    alContinuar: () -> Unit,
) {
    val haptics = LocalHaptics.current
    LaunchedEffect(Unit) { alSonarFanfarria() }
    // capa1, capa2, capa3, título, luchador, puño, resumen, premio1, premio2, frase, botón
    val v = rememberGuion(listOf(0, 120, 120, 150, 250, 750, 250, 150, 150, 200, 300))
    LaunchedEffect(v) {
        when (v) {
            4 -> haptics.impacto(EstiloImpacto.FUERTE)
            6 -> {
                alSonarPuno()
                haptics.impacto(EstiloImpacto.FUERTE)
            }
        }
    }
    // Ya entró todo: el luchador se queda flotando, festejando.
    val flote by rememberInfiniteTransition(label = "flote").animateFloat(4f, -6f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "y")
    Box(Modifier.fillMaxSize()) {
        FondoTienda(capasVisibles = minOf(v, 3))
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(50.dp))
            Spacer(Modifier.weight(1f))
            Column(
                Modifier
                    .rotate(-4f)
                    .entrada(EntradaLucha.SELLO, v > 3)
                    .semantics(mergeDescendants = true) { contentDescription = "¡Lucha ganada!" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-42).dp),
            ) {
                TextoTituloLucha("¡Lucha", 64)
                TextoTituloLucha("GANADA!", 84)
            }
            LuchadorConPuno(
                luchador.imagen,
                Modifier
                    .offset(y = (-34).dp)
                    .graphicsLayer { translationY = (if (v > 10) flote else 4f) * density }
                    .espiralAlAparecer(v > 4),
                puno = v > 5,
            )
            Column(
                Modifier.padding(top = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                EtiquetaIrregular("Resumen", Modifier.entrada(EntradaLucha.APARECE, v > 6))
                FilaPremiosLucha(Modifier.alpha(if (v > 6) 1f else 0f)) {
                    if (recompensa.puntosPoder > 0) PremioPuntosPoder(recompensa.puntosPoder, Modifier.entrada(EntradaLucha.POP, v > 7))
                    if (recompensa.monedas > 0) PremioEnergia(recompensa.monedas, Modifier.entrada(EntradaLucha.POP, v > 8))
                }
                Text(
                    "La mera fruta de la piñata.",
                    style = TextStyle(fontFamily = Arvo, fontSize = 16.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp).entrada(EntradaLucha.APARECE, v > 9),
                )
            }
            Spacer(Modifier.weight(1f))
            BotonL(
                ColoresTF.Verde, "Continuar", alTocar = alContinuar, habilitado = v > 10,
                modifier = Modifier.padding(bottom = 8.dp).entrada(EntradaLucha.POP, v > 10).ocultoAlCompartir(),
            )
        }
    }
}

@Preview
@Composable
private fun PinataPreview() = TiempoFueraTheme { PinataPantalla(listOf(Rareza.COMUN, Rareza.RARO, Rareza.EPICO)) {} }

@Preview
@Composable
private fun LuchaGanadaPreview() = TiempoFueraTheme {
    LuchaGanadaPantalla(
        RecompensaNivel(puntosPoder = 120, monedas = 50, sobres = listOf(Rareza.RARO, Rareza.EPICO)),
        DatosPreview.luchadorSeleccionado, {}, {}, {},
    )
}
