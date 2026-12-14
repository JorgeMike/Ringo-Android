package com.rudoestudio.tiempofuera.features.onboarding.pasos

import androidx.compose.foundation.layout.size
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja
import com.rudoestudio.tiempofuera.core.designsystem.componentes.rememberGuion
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.features.recompensas.RecompensaFlujo
import com.rudoestudio.tiempofuera.features.recompensas.TextoTituloLucha
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.min

// Pasos 13 y 14 del onboarding: firmar y recompensa. El 15 está en HabitoInicialPaso.kt.

private const val DIAMETRO_BASE = 150f

/**
 * Paso 13: mantener presionada la pantalla para firmar. Un círculo verde crece a jalones
 * (avanza y retrocede un poco, con vibración) hasta llenar la pantalla; al soltar antes,
 * regresa. Mientras espera, dos ondas salen del luchador y la instrucción respira; al firmar
 * cae el sello "¡FIRMADO!". En iOS: `FirmaView` (iOS 1.2).
 */
@Composable
fun FirmaPaso(alContinuar: () -> Unit) {
    val haptics = LocalHaptics.current
    val audio = LocalAudio.current
    val alcance = rememberCoroutineScope()
    val progreso = remember { Animatable(0f) }
    var completada by remember { mutableStateOf(false) }
    var presionando by remember { mutableStateOf(false) }
    var pulso by remember { mutableStateOf<Job?>(null) }
    // Estrellas, título, compromiso, luchador e instrucción entran en orden.
    val visibles = rememberGuion(listOf(150L, 200L, 250L, 200L, 300L))
    val ciclo = rememberInfiniteTransition(label = "firma")
    val y by ciclo.animateFloat(12f, -12f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flote")
    val giro by ciclo.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "giro")
    val fase by ciclo.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ondas")
    val respiro by ciclo.animateFloat(1f, 1.04f, infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "respiro")
    val enEspera = !presionando && !completada && progreso.value == 0f
    val escalaLuchador by animateFloatAsState(if (presionando && !completada) 1.06f else 1f, spring(dampingRatio = 0.5f, stiffness = 400f), label = "presion")

    fun completar() {
        if (completada) return
        pulso?.cancel()
        pulso = null
        completada = true
        audio.reproducir(Sonido.GOLPE)
        haptics.impacto(EstiloImpacto.FUERTE)
        haptics.notificacion(TipoNotificacion.EXITO)
        // Deja ver el sello antes de avanzar.
        alcance.launch { delay(1300); alContinuar() }
    }

    fun iniciarPulso() {
        pulso?.cancel()
        pulso = alcance.launch {
            while (isActive && progreso.targetValue < 1f) {
                haptics.vibrarTick(min(0.4f + progreso.value, 1f))
                launch { progreso.animateTo(min(progreso.value + 0.09f, 1f), spring(dampingRatio = 0.47f, stiffness = 220f)) }
                delay(90)
                if (progreso.targetValue >= 1f) break
                haptics.vibrarRespiracion(0.3f)
                launch { progreso.animateTo((progreso.targetValue - 0.03f).coerceAtLeast(0f), spring(dampingRatio = 0.62f, stiffness = 260f)) }
                delay(90)
            }
            if (isActive && progreso.targetValue >= 1f) completar()
        }
    }

    fun soltar() {
        presionando = false
        if (completada) return
        pulso?.cancel()
        pulso = null
        alcance.launch { progreso.animateTo(0f, tween(350, easing = FastOutSlowInEasing)) }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(ColoresTF.VerdeObscuro)
            .clipToBounds()
            .semantics { customActions = listOf(CustomAccessibilityAction("Firmar compromiso") { completar(); true }) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!completada) { presionando = true; iniciarPulso() }
                    waitForUpOrCancellation()
                    soltar()
                }
            },
    ) {
        val altoPantalla = maxHeight
        val diametroMax = hypot(maxWidth.value, maxHeight.value) * 1.15f
        val diametro = DIAMETRO_BASE + progreso.value * (diametroMax - DIAMETRO_BASE)
        val recorteCirculo = Modifier.drawWithContent {
            val radio = diametro / 2 * density
            val circulo = Path().apply { addOval(Rect(Offset(size.width / 2, size.height / 2), radio)) }
            clipPath(circulo) { this@drawWithContent.drawContent() }
        }
        val luchador = Modifier.offset(y = y.dp).scale(escalaLuchador).entrada(EntradaLucha.POP, visibles >= 4)

        // Estrellas tenues que giran despacio: el fondo nunca está quieto.
        Box(Modifier.fillMaxSize().rotate(giro).entrada(EntradaLucha.POP, visibles >= 1), contentAlignment = Alignment.Center) {
            Estrellas(ColoresTF.Verde.copy(alpha = 0.22f))
        }
        // Las mismas estrellas, brillantes, se revelan con la firma.
        Box(Modifier.fillMaxSize().then(recorteCirculo), contentAlignment = Alignment.Center) {
            Estrellas(ColoresTF.Verde)
        }
        Canvas(Modifier.fillMaxSize()) {
            val base = DIAMETRO_BASE.dp.toPx()
            if (enEspera) {
                // Dos ondas que salen del luchador, desfasadas.
                repeat(2) { i ->
                    val f = (fase + i * 0.5f) % 1f
                    drawCircle(ColoresTF.Verde.copy(alpha = 1f - f), base / 2 * (1 + f * 0.8f), style = Stroke(4.dp.toPx()))
                }
            }
            // Anillo de avance alrededor del luchador.
            if (progreso.value > 0f && !completada) {
                val d = base + 24.dp.toPx()
                drawArc(
                    ColoresTF.Amarillo, -90f, 360f * progreso.value, useCenter = false,
                    topLeft = Offset(center.x - d / 2, center.y - d / 2), size = androidx.compose.ui.geometry.Size(d, d),
                    style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Box(Modifier.fillMaxSize().then(recorteCirculo), contentAlignment = Alignment.Center) {
            ImagenPixel(R.drawable.i_5_kz, 300.dp, luchador)
        }
        ImagenPixel(R.drawable.i_5_kz_hover, 300.dp, Modifier.align(Alignment.Center).then(luchador))

        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // En pantallas bajas sube, para que el compromiso no tape al luchador.
            Box(Modifier.padding(top = (altoPantalla - 720.dp).coerceIn(32.dp, 100.dp)).entrada(EntradaLucha.SELLO, visibles >= 2), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.fondo_titulos2), null)
                TextoConSombra(
                    "¡Todo listo!", pirata(46), Modifier.offset(y = (-5).dp),
                    colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 4.dp), grosor = 2.dp,
                )
            }
            TextoContorno(
                "Me comprometo a usar menos el celular y a entrenar mi hábito todos los días.",
                arvo(15), ColoresTF.Blanco, Color.Transparent, 0.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .entrada(EntradaLucha.APARECE, visibles >= 3)
                    .fondoFranja()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            )
            Spacer(Modifier.weight(1f))
            TextoContorno(
                if (completada) "¡Compromiso firmado!" else "Mantén presionada la pantalla para firmar tu compromiso",
                arvo(24), ColoresTF.Blanco, ColoresTF.Azul, 2.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .scale(if (enEspera) respiro else 1f)
                    .entrada(EntradaLucha.APARECE, visibles >= 5)
                    .padding(bottom = 110.dp),
            )
        }

        AnimatedVisibility(
            completada,
            Modifier.align(Alignment.Center),
            enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 300f), initialScale = 2.6f) + fadeIn(),
        ) {
            TextoTituloLucha("¡FIRMADO!", 84, Modifier.rotate(-8f).semantics { heading() })
        }
    }
}

/** Las tres estrellas del fondo, del color que toque. Miden más que la pantalla a propósito. */
@Composable
private fun Estrellas(color: Color) {
    val filtro = ColorFilter.tint(color)
    // Sin `unbounded`, la caja las encogería al tamaño de la pantalla.
    Image(painterResource(R.drawable.estrella_fondo), null, colorFilter = filtro, modifier = Modifier.wrapContentSize(unbounded = true))
    Image(painterResource(R.drawable.estrella2_fondo), null, colorFilter = filtro, modifier = Modifier.wrapContentSize(unbounded = true).offset(40.dp, (-50).dp))
    Image(painterResource(R.drawable.estrella3_fondo), null, colorFilter = filtro, modifier = Modifier.wrapContentSize(unbounded = true).size(1472.dp, 1638.dp).offset(30.dp, (-60).dp))
}

/**
 * Paso 14: abre un sobre común y el luchador que salga se queda en su colección. Si ya tenía
 * cuenta ([regresa]), el sobre es "por regresar". Los luchadores flotan, cada uno a su ritmo,
 * y el sobre se mece al frente. En iOS: `RecompensaOnboardingView` con
 * `.recompensaFlow(salidaClara: false)` (aquí RecompensaFlujo directo ya no la enseña).
 */
@Composable
fun RecompensaPaso(regresa: Boolean, alContinuar: () -> Unit) {
    var abriendo by rememberSaveable { mutableStateOf(false) }
    if (abriendo) {
        RecompensaFlujo(FlujoRecompensa.SobrePersonaje(Rareza.COMUN), alTerminar = alContinuar)
        return
    }
    val audio = LocalAudio.current
    // Título, izquierdo, derecho, centro, sobre, texto y botón.
    val visibles = rememberGuion(listOf(200L, 250L, 150L, 150L, 300L, 250L, 200L))
    LaunchedEffect(visibles >= 5) { if (visibles >= 5) audio.reproducir(Sonido.SOBRE_CRUJIDO) }
    val ciclo = rememberInfiniteTransition(label = "recompensa")
    fun flote(desfaseMs: Int) = infiniteRepeatable<Float>(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse, StartOffset(desfaseMs))
    val yIzq by ciclo.animateFloat(8f, -8f, flote(400), label = "izq")
    val yDer by ciclo.animateFloat(8f, -8f, flote(800), label = "der")
    val yCentro by ciclo.animateFloat(8f, -8f, flote(0), label = "centro")
    val mecer by ciclo.animateFloat(-6f, 6f, flote(0), label = "sobre")

    BoxWithConstraints(Modifier.fillMaxSize().background(ColoresTF.Celeste).clipToBounds()) {
        Image(
            painterResource(R.drawable.fondo_estrella), null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(maxWidth).height(maxHeight * 1.4f).offset(y = (-220).dp),
        )
        val baja = this.maxHeight < 800.dp
        val escalaGrupo = (this.maxHeight / 800.dp).coerceIn(0.75f, 1f)
        Column(Modifier.fillMaxSize().padding(top = if (baja) 32.dp else 56.dp, bottom = if (baja) 20.dp else 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Titulo(
                if (regresa) "¡Qué bueno" else "¡Felicidades!", if (regresa) "verte!" else "terminaste",
                Modifier.entrada(EntradaLucha.SELLO, visibles >= 1),
            )
            // El sobre cuelga por debajo del grupo: en pantallas bajas el aire va abajo.
            Spacer(Modifier.weight(if (baja) 0.3f else 1f))
            Box(Modifier.padding(top = 15.dp).graphicsLayer { scaleX = escalaGrupo; scaleY = escalaGrupo }, contentAlignment = Alignment.Center) {
                ImagenPixel(
                    R.drawable.flay_fernandez, 160.dp,
                    Modifier.offset(x = (-110).dp, y = yIzq.dp).entrada(EntradaLucha.POP, visibles >= 2).rotate(-15f),
                )
                ImagenPixel(
                    R.drawable.tito_rito, 160.dp,
                    Modifier.offset(x = 110.dp, y = yDer.dp).entrada(EntradaLucha.POP, visibles >= 3).rotate(15f).graphicsLayer { scaleX = -1f },
                )
                // Al centro, encima de los otros dos.
                ImagenPixel(R.drawable.la_viuda, 180.dp, Modifier.offset(y = yCentro.dp).entrada(EntradaLucha.POP, visibles >= 4))
                // El sobre que se va a abrir, al frente.
                Image(
                    painterResource(AssetsIos.imagen(Rareza.COMUN.imagenSobre) ?: R.drawable.pack_comun), null,
                    Modifier
                        .offset(y = 140.dp)
                        .entrada(EntradaLucha.POP, visibles >= 5)
                        .rotate(mecer)
                        .width(130.dp),
                    contentScale = ContentScale.FillWidth,
                )
            }
            Spacer(Modifier.weight(1f))
            TextoContorno(
                if (regresa) "¡Ten un sobre por regresar!" else "Aquí tienes tu primer sobre.",
                arvo(24), ColoresTF.Blanco, ColoresTF.Azul, 2.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp).entrada(EntradaLucha.APARECE, visibles >= 6),
            )
            BotonL(
                ColoresTF.Amarillo, "ABRIR SOBRE",
                alTocar = { if (visibles >= 7) abriendo = true },
                modifier = Modifier.padding(top = 20.dp).entrada(EntradaLucha.POP, visibles >= 7),
            )
        }
    }
}

@Preview(heightDp = 860)
@Composable
private fun RecompensaPreview() = TiempoFueraTheme { RecompensaPaso(regresa = false) {} }

@Preview(heightDp = 860)
@Composable
private fun RecompensaRegresaPreview() = TiempoFueraTheme { RecompensaPaso(regresa = true) {} }
