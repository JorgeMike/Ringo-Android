package com.rudoestudio.tiempofuera.features.ligas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.color
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.centrarEn
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Fase
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Impacto
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Lado
import com.rudoestudio.tiempofuera.domain.ligas.NivelLiga
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.luchadores.TonoPiel
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

/** Los sonidos de la pelea; los toca el `AudioService` del ViewModel. */
enum class SonidoPelea { CAMPANA, GOLPE, GOLPE_RECIBIDO, COMBO }

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)

private fun pirata(tamano: Int) = TextStyle(fontFamily = PirataOne, fontSize = tamano.sp)

/** Lo que pasó con un golpe: sale junto al rival (tu golpe) o de tu lado (el suyo). En iOS: `MensajeCombate`. */
private enum class MensajeCombate(val texto: String, val deTuGolpe: Boolean) {
    GOLPE("¡Golpe!", true),
    ROCE("¡Uy, casi!", true),
    FALLO("¡Fallaste!", true),
    TE_ROZO("¡Te rozó!", false),
    ESQUIVADO("¡Esquivado!", false),
    SIN_AGUANTE("¡Sin aguante!", false),
}

/**
 * Pelea de barrera, "duelo de carril" (M15.7, iOS 1.2): tu luchador abajo y el rival al fondo,
 * los dos de frente, como los juguetes de boxeadores con palancas. La palanca te mueve de lado
 * a lado y cada botón lanza un guante recto: solo cuenta el que llega al centro de la cabeza.
 * Las reglas son de [CombateBarrera]; aquí van el bucle, el dibujo y los efectos. En iOS:
 * `MinijuegoBarreraView` + `MinijuegoBarreraViewModel`.
 *
 * Reintentar lo decide quien la abre (gasta un intento): vuelve a crearla con otra `key`.
 */
@Composable
fun MinijuegoBarrera(
    nivel: NivelLiga,
    usuario: Luchador,
    rival: Luchador,
    tipoRival: TipoLuchador,
    /** Antes de la primera cuenta regresiva, hasta que pidan no volver a verlas. */
    mostrarInstrucciones: Boolean,
    puedeReintentar: Boolean,
    alSonar: (SonidoPelea) -> Unit,
    alNoVolverAMostrar: () -> Unit,
    alGanar: () -> Unit,
    alReintentar: () -> Unit,
    /** Perder no bloquea: la constancia ya abrió la barrera y se pasa con medio premio. */
    alPasarConConsuelo: () -> Unit,
    alSalir: () -> Unit,
) {
    val combate = remember { CombateBarrera(CombateBarrera.Configuracion.para(nivel, usuario, tipoRival)) }
    val desventaja = tipoRival == TipoLuchador.VERSATIL || usuario.tipo.estaEnDesventaja(tipoRival)
    // Cambia en cada cuadro. El combate no es estado de Compose: quien lo lea por [enCuadro] se
    // entera de cada cuadro. Leerlo suelto al componer rehace la pantalla hasta 120 veces por
    // segundo (así se trababa): lo que se mueve lo lee al dibujar (`graphicsLayer`, `Canvas`) y lo
    // que cambia de vez en cuando (fase, round…) va en un `derivedStateOf`.
    val cuadro = remember { mutableLongStateOf(0L) }
    val enCuadro: () -> CombateBarrera = remember { { cuadro.longValue; combate } }
    val fase by remember { derivedStateOf { enCuadro().fase } }
    val ronda by remember { derivedStateOf { enCuadro().ronda } }
    val rondasJugador by remember { derivedStateOf { enCuadro().rondasJugador } }
    val rondasRival by remember { derivedStateOf { enCuadro().rondasRival } }
    // De golpe en golpe: con el porcentaje exacto, la accesibilidad revisaría la pantalla en cada cuadro.
    val golpesConAguante by remember { derivedStateOf { (enCuadro().aguante / CombateBarrera.COSTO_GOLPE).toInt() } }
    var instrucciones by remember { mutableStateOf(mostrarInstrucciones) }
    var burla by remember { mutableStateOf(BurlasPelea.random()) }

    // Efectos de cada golpe.
    val haptics = LocalHaptics.current
    val alcance = rememberCoroutineScope()
    var rivalHerido by remember { mutableStateOf(false) }
    var jugadorHerido by remember { mutableStateOf(false) }
    var heridas by remember { mutableIntStateOf(0) }
    val rivalSacudida = remember { Animatable(0f) }
    val pantallaSacudida = remember { Animatable(0f) }
    var mensajeRival by remember { mutableStateOf<Pair<MensajeCombate, Int>?>(null) }
    var mensajeJugador by remember { mutableStateOf<Pair<MensajeCombate, Int>?>(null) }
    var mensajes by remember { mutableIntStateOf(0) }

    fun mostrar(tipo: MensajeCombate) {
        val nuevo = tipo to ++mensajes
        if (tipo.deTuGolpe) mensajeRival = nuevo else mensajeJugador = nuevo
        alcance.launch {
            delay(650)
            if (mensajeRival == nuevo) mensajeRival = null
            if (mensajeJugador == nuevo) mensajeJugador = null
        }
    }

    /** Un golpe nuevo reinicia los 0.6 s en lugar de cortarlos. */
    fun herir(rival: Boolean) {
        val esta = ++heridas
        if (rival) rivalHerido = true else jugadorHerido = true
        alcance.launch {
            delay(600)
            if (heridas != esta) return@launch
            rivalHerido = false
            jugadorHerido = false
        }
    }

    fun sacudir(animable: Animatable<Float, *>, pasos: List<Float>) = alcance.launch {
        pasos.forEach { animable.animateTo(it, tween(50, easing = LinearEasing)) }
    }

    LaunchedEffect(instrucciones) {
        if (instrucciones || combate.terminado) return@LaunchedEffect
        // El reloj arranca aquí y no al abrir: las instrucciones pueden retrasar el inicio.
        alSonar(SonidoPelea.CAMPANA)
        val inicio = withFrameNanos { it }
        while (!combate.terminado) {
            withFrameNanos { ahora ->
                val faseAntes = combate.fase
                val rondaAntes = combate.ronda
                val lanzados = combate.golpesLanzados
                val sinAguante = combate.golpesSinAguante
                val propios = combate.impactosJugador
                val ajenos = combate.impactosRival
                val ganados = combate.rondasJugador
                combate.avanzar((ahora - inicio) / 1e9)
                cuadro.longValue = ahora

                if (combate.golpesLanzados > lanzados) haptics.impacto(EstiloImpacto.LIGERO)
                if (combate.golpesSinAguante > sinAguante) mostrar(MensajeCombate.SIN_AGUANTE)
                if (combate.impactosJugador > propios) {
                    when (combate.ultimoImpactoJugador) {
                        Impacto.ACIERTO -> {
                            sacudir(rivalSacudida, listOf(8f, 0f, 8f, 0f))
                            herir(rival = true)
                            mostrar(MensajeCombate.GOLPE)
                        }
                        Impacto.ROCE -> {
                            sacudir(rivalSacudida, listOf(8f, 0f, 8f, 0f))
                            mostrar(MensajeCombate.ROCE)
                        }
                        Impacto.FALLO -> mostrar(MensajeCombate.FALLO)
                    }
                    if (combate.ultimoImpactoJugador != Impacto.FALLO && combate.fase != Fase.VICTORIA) alSonar(SonidoPelea.GOLPE)
                }
                if (combate.impactosRival > ajenos) {
                    haptics.impacto(EstiloImpacto.FUERTE)
                    when (combate.ultimoImpactoRival) {
                        Impacto.ACIERTO -> {
                            herir(rival = false)
                            sacudir(pantallaSacudida, listOf(-8f, 0f, -8f, 0f))
                        }
                        Impacto.ROCE -> mostrar(MensajeCombate.TE_ROZO)
                        Impacto.FALLO -> mostrar(MensajeCombate.ESQUIVADO)
                    }
                    if (combate.ultimoImpactoRival != Impacto.FALLO) alSonar(SonidoPelea.GOLPE_RECIBIDO)
                }
                if (combate.rondasJugador > ganados) haptics.notificacion(TipoNotificacion.EXITO)
                if (combate.fase == Fase.VICTORIA && faseAntes != Fase.VICTORIA) alSonar(SonidoPelea.COMBO) // ¡cabeza fuera!
                if (combate.ronda > rondaAntes) {
                    alSonar(SonidoPelea.CAMPANA)
                    burla = BurlasPelea.filter { it != burla }.random()
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            // Que los toques no pasen a la liga de abajo.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        FondoTienda()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 12.dp)
                .graphicsLayer { translationX = pantallaSacudida.value * density },
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                BotonRegresar(alSalir, Modifier.semantics { contentDescription = "Salir de la pelea" })
                Box(Modifier.weight(1f))
                MarcadorRound(ronda, combate.config.roundsParaGanar * 2 - 1)
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 44.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 340.dp).aspectRatio(PROPORCION_RING)) {
                    Arena(
                        enCuadro, fase, usuario, rival,
                        rivalHerido = rivalHerido, jugadorHerido = jugadorHerido, rivalSacudida = { rivalSacudida.value },
                        mensajeRival = mensajeRival, mensajeJugador = mensajeJugador,
                    )
                    // Las barras van montadas sobre el ring: la del rival en las cuerdas, la tuya sobre el borde de la lona.
                    BarraVidaLuchador(
                        rival, vida(rondasJugador, combate.config.roundsParaGanar), esRival = true,
                        Modifier.align(Alignment.TopEnd).offset(y = 6.dp).semantics(mergeDescendants = true) {
                            contentDescription = "${rival.nombre}: ganó $rondasRival de ${combate.config.roundsParaGanar} rounds"
                        },
                    )
                    Column(
                        Modifier.align(Alignment.BottomStart).offset(y = 44.dp).semantics(mergeDescendants = true) {
                            contentDescription = "Tú: ganaste $rondasJugador de ${combate.config.roundsParaGanar} rounds. " +
                                "Aguante para $golpesConAguante golpes"
                        },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        BarraVidaLuchador(usuario, vida(rondasRival, combate.config.roundsParaGanar), esRival = false)
                        // El aguante limita golpear sin parar: va fino, bajo tu vida.
                        BarraAguante(
                            { (enCuadro().aguante / CombateBarrera.AGUANTE_MAXIMO).toFloat() },
                            Modifier.padding(start = 66.dp).size(150.dp, 7.dp),
                        )
                    }
                }
            }
            Controles(usuario, habilitados = fase == Fase.PELEA, alMover = combate::mover, alGolpear = combate::golpear)
            Crossfade(burla, label = "burla") {
                Text(
                    it, style = ArvoBold.copy(fontSize = 15.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center, maxLines = 2,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "${rival.nombre} dice: $it" },
                )
            }
        }

        // Con las instrucciones abiertas la pelea aún no empieza: nada de cuenta detrás.
        if (fase == Fase.CUENTA_REGRESIVA && !instrucciones) {
            val cuenta by remember {
                derivedStateOf {
                    val restante = combate.config.cuentaRegresiva - enCuadro().t
                    if (restante > 0.4) ceil(restante - 0.4).toInt() else 0
                }
            }
            CuentaRegresiva(cuenta, combate.config.roundsParaGanar, desventaja)
        }
        AnimatedVisibility(
            fase == Fase.ENTRE_ROUNDS,
            Modifier.align(Alignment.Center),
            enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut(),
        ) {
            AnuncioRound(combate.ganoUltimoRound == true, ronda + 1)
        }
        when (fase) {
            Fase.VICTORIA -> Victoria(alGanar)
            Fase.DERROTA -> LuchaPerdida(
                usuario.imagen, burla, puedeReintentar,
                alPasar = alPasarConConsuelo, alReintentar = alReintentar, alSalir = alSalir,
                alSonarKo = { alSonar(SonidoPelea.GOLPE_RECIBIDO) },
            )
            else -> Unit
        }
        if (instrucciones) {
            Instrucciones(
                usuario, rival, combate.config.roundsParaGanar,
                alContinuar = { noVolver ->
                    if (noVolver) alNoVolverAMostrar()
                    instrucciones = false
                },
            )
        }
    }
}

/** Ancho entre alto del arte del ring (329 × 394). */
private const val PROPORCION_RING = 329f / 394f

/** Cada round que pierdes te quita un pedazo de vida; al perder los necesarios, llega a cero. */
private fun vida(roundsPerdidos: Int, roundsParaGanar: Int) = (1 - roundsPerdidos.toDouble() / roundsParaGanar).coerceAtLeast(0.0)

/** "ROUND 2" con los rounds posibles abajo. */
@Composable
private fun MarcadorRound(ronda: Int, roundsMaximos: Int) {
    Column(
        Modifier.rotate(-3f).semantics(mergeDescendants = true) { contentDescription = "Round $ronda" },
        horizontalAlignment = Alignment.End,
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextoConSombra("ROUND", pirata(34), colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 4.dp), grosor = 2.dp, modifier = Modifier.padding(bottom = 8.dp))
            TextoConSombra("$ronda", pirata(64), colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 4.dp), grosor = 2.5.dp)
        }
        Row(Modifier.offset(y = (-8).dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(roundsMaximos) { i ->
                Box(Modifier.size(24.dp, 9.dp).background(if (i < ronda) ColoresTF.AzulNoche else ColoresTF.Blanco.copy(alpha = 0.3f), ParalelogramoShape(5.dp)))
            }
        }
    }
}

/**
 * El ring con los dos luchadores de frente, sus guantes y por dónde pasaría cada guante tuyo
 * (amarilla la que va al centro de su cabeza).
 *
 * Todo lo que se mueve está siempre puesto y solo cambia su capa al dibujar: ni se recompone ni se
 * vuelve a medir en cada cuadro.
 */
@Composable
private fun Arena(
    enCuadro: () -> CombateBarrera,
    fase: Fase,
    usuario: Luchador,
    rival: Luchador,
    rivalHerido: Boolean,
    jugadorHerido: Boolean,
    rivalSacudida: () -> Float,
    mensajeRival: Pair<MensajeCombate, Int>?,
    mensajeJugador: Pair<MensajeCombate, Int>?,
) {
    val descripcion by remember { derivedStateOf { descripcionArena(enCuadro()) } }
    BoxWithConstraints(Modifier.fillMaxSize().semantics { contentDescription = descripcion }) {
        val w = maxWidth
        val h = maxHeight
        val tamanoRival = minOf(w * 0.34f, h * 0.32f) * 1.15f
        val tamanoJugador = tamanoRival * 1.15f
        // Escala mundo → pantalla: el radio de la cabeza en el mundo mide lo que mide en el sprite.
        val escala = tamanoRival * 0.35f / CombateBarrera.RADIO_CABEZA.toFloat()
        val yRival = h * 0.33f
        val yJugador = h * 0.79f
        // Tus golpes salen de tu barbilla.
        val yGuantesJugador = yJugador + tamanoJugador * 0.4f
        /** Cuánto se aleja del centro del ring. */
        fun alCentro(x: Double): Dp = escala * x.toFloat()
        val cabezaFuera = animateFloatAsState(if (fase == Fase.VICTORIA) 1f else 0f, tween(900), label = "cabezaFuera")
        val caida = animateFloatAsState(if (fase == Fase.DERROTA) 1f else 0f, tween(600), label = "caida")

        Image(painterResource(R.drawable.cuadrilatero), null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        Image(
            painterResource(R.drawable.logo_ring), null, contentScale = ContentScale.FillBounds,
            modifier = Modifier.size(w * 151f / 329f, h * 190f / 394f).centrarEn(w * 176.5f / 329f, h * 218f / 394f).alpha(0.1f),
        )

        // Guías: por dónde pasaría cada guante tuyo ahora mismo.
        if (fase == Fase.PELEA) {
            val densidad = LocalDensity.current
            val punteado = remember(densidad) { with(densidad) { PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 10.dp.toPx())) } }
            Canvas(Modifier.fillMaxSize()) {
                val combate = enCuadro()
                Lado.entries.forEach { lado ->
                    val x = center.x + alCentro(combate.xJugador + lado.signo * CombateBarrera.HOMBRO).toPx()
                    val color = when (combate.impactoPrevisto(lado)) {
                        Impacto.ACIERTO -> ColoresTF.Amarillo
                        Impacto.ROCE -> Color.White.copy(alpha = 0.55f)
                        Impacto.FALLO -> Color.White.copy(alpha = 0.18f)
                    }
                    drawLine(
                        color, Offset(x, yGuantesJugador.toPx()), Offset(x, yRival.toPx()),
                        strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round, pathEffect = punteado,
                    )
                }
            }
        }

        // Rival de frente.
        SpriteLuchador(
            rival.imagen, tamanoRival,
            Modifier
                .centrarEn(w / 2, yRival)
                .graphicsLayer {
                    translationX = alCentro(enCuadro().xRival).toPx() + rivalSacudida().dp.toPx()
                    translationY = -h.toPx() * cabezaFuera.value
                    rotationZ = 540f * cabezaFuera.value
                },
            herido = rivalHerido,
        )
        // Su guante viaja hacia ti y crece: esa es tu ventana para esquivar.
        GuanteEnVuelo(
            remember(rival.nombre) { TonoPiel.para(rival.nombre) }, tamanoRival,
            Modifier.centrarEn(w / 2, yRival + tamanoRival * 0.4f),
            golpe = { enCuadro().golpeRival.takeIf { cabezaFuera.value == 0f } },
            t = { enCuadro().t },
            // Te mira de frente: su puño derecho queda a tu izquierda.
            derecho = Lado.IZQUIERDO,
            x = ::alCentro,
            recorrido = h * 0.73f - (yRival + tamanoRival * 0.4f),
            escalaFinal = 1.6f, // ya sale del tamaño de su cara: crecer más taparía la pantalla
        )

        // Tu luchador, de cara a ti.
        SpriteLuchador(
            usuario.imagen, tamanoJugador,
            Modifier
                .centrarEn(w / 2, yJugador)
                .graphicsLayer {
                    translationX = alCentro(enCuadro().xJugador).toPx()
                    translationY = (h * 0.35f).toPx() * caida.value
                },
            herido = jugadorHerido,
        )
        GuanteEnVuelo(
            remember(usuario.nombre) { TonoPiel.para(usuario.nombre) }, tamanoJugador,
            Modifier.centrarEn(w / 2, yGuantesJugador),
            golpe = { enCuadro().golpeJugador },
            t = { enCuadro().t },
            // Lo ves de espaldas: su puño derecho queda a tu derecha.
            derecho = Lado.DERECHO,
            x = ::alCentro,
            recorrido = yRival - yGuantesJugador,
            escalaFinal = 0.45f, // se aleja hacia el rival
        )

        MensajeFlotante(mensajeRival, Modifier.centrarEn(w * 0.7f, h * 0.2f))
        MensajeFlotante(mensajeJugador, Modifier.centrarEn(w * 0.26f, h * 0.52f))
    }
}

/** Un guante que solo se ve mientras hay [golpe]. Sigue puesto sin golpe para no armarlo a medio round. */
@Composable
private fun GuanteEnVuelo(
    tono: TonoPiel,
    tamano: Dp,
    modifier: Modifier,
    golpe: () -> CombateBarrera.Golpe?,
    t: () -> Double,
    derecho: Lado,
    x: (Double) -> Dp,
    recorrido: Dp,
    escalaFinal: Float,
) {
    PunoLuchador(
        tono, esDerecho = false, tamano = tamano,
        modifier = modifier.graphicsLayer {
            val g = golpe()
            if (g == null) {
                alpha = 0f
                return@graphicsLayer
            }
            val p = g.progreso(t()).toFloat()
            val escala = 1 + (escalaFinal - 1) * p
            alpha = 1f
            translationX = x(g.x).toPx()
            translationY = recorrido.toPx() * p
            scaleX = if (g.lado == derecho) -escala else escala
            scaleY = escala
        },
    )
}

/** El aguante, dibujado de un jalón: cambia en cada cuadro y no necesita animación encima. */
@Composable
private fun BarraAguante(progreso: () -> Float, modifier: Modifier) {
    val forma = remember { ParalelogramoShape(10.dp) }
    Canvas(modifier.clip(forma).background(Color.Black.copy(alpha = 0.35f))) {
        drawRect(ColoresTF.Amarillo, size = Size(size.width * progreso().coerceIn(0f, 1f), size.height))
    }
}

private fun descripcionArena(combate: CombateBarrera): String = when {
    combate.golpeRival != null -> "¡El rival lanzó un golpe! Muévete para esquivarlo"
    combate.impactoPrevisto(Lado.IZQUIERDO) == Impacto.ACIERTO -> "Tu izquierda apunta al centro de su cabeza"
    combate.impactoPrevisto(Lado.DERECHO) == Impacto.ACIERTO -> "Tu derecha apunta al centro de su cabeza"
    combate.xRival < combate.xJugador -> "El rival está a tu izquierda"
    else -> "El rival está a tu derecha"
}

@Composable
private fun MensajeFlotante(mensaje: Pair<MensajeCombate, Int>?, modifier: Modifier) {
    val ultimo = remember { mutableStateOf(mensaje) }
    if (mensaje != null) ultimo.value = mensaje
    AnimatedVisibility(mensaje != null, modifier, enter = scaleIn(spring(0.55f), initialScale = 0.4f) + fadeIn(), exit = fadeOut(tween(200))) {
        val m = ultimo.value?.first ?: return@AnimatedVisibility
        TextoConSombra(
            m.texto, pirata(40), Modifier.rotate(if (m.deTuGolpe) -8f else -6f),
            colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 4.dp), grosor = 2.5.dp,
        )
    }
}

/**
 * Avatar, nombre con contorno del color de su rareza y la barra de vida, que se vacía desde la
 * punta lejana al avatar, como en los juegos de pelea. En iOS: `BarraVidaLuchador`.
 */
@Composable
private fun BarraVidaLuchador(luchador: Luchador, vida: Double, esRival: Boolean, modifier: Modifier = Modifier) {
    val relleno by animateFloatAsState(vida.toFloat(), spring(0.7f), label = "vida")
    val avatar = @Composable { ImagenPixel(spriteDe(luchador.imagen), 64.dp) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
        if (!esRival) avatar()
        Column(horizontalAlignment = if (esRival) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy((-4).dp)) {
            TextoContorno(
                luchador.nombre, ArvoBold.copy(fontSize = 16.sp), ColoresTF.Blanco, luchador.rareza.color, 2.dp,
                Modifier.padding(horizontal = 24.dp).rotate(-2f), maxLineas = 1,
            )
            val forma = ParalelogramoShape(12.dp)
            Box(Modifier.size(230.dp, 16.dp)) {
                Box(Modifier.matchParentSize().offset(4.dp, 4.dp).background(ColoresTF.AzulNoche, forma))
                Box(Modifier.matchParentSize().background(ColoresTF.Blanco, forma))
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = relleno
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (esRival) 1f else 0f, 0.5f)
                        }
                        .background(colorVida(vida), forma),
                )
            }
        }
        if (esRival) avatar()
    }
}

/** La palanca y los dos botones de golpe. */
@Composable
private fun Controles(usuario: Luchador, habilitados: Boolean, alMover: (Double) -> Unit, alGolpear: (Lado) -> Unit) {
    val tono = TonoPiel.para(usuario.nombre)
    Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PalancaHorizontal(habilitados, alMover, Modifier.weight(1f))
        BotonGolpe(Lado.IZQUIERDO, tono, habilitados, { alGolpear(Lado.IZQUIERDO) }, Modifier.width(84.dp))
        BotonGolpe(Lado.DERECHO, tono, habilitados, { alGolpear(Lado.DERECHO) }, Modifier.width(84.dp))
    }
}

/** Palanca de lado a lado: arrastra la perilla y tu luchador se mueve; al soltar vuelve al centro. En iOS: `PalancaHorizontal`. */
@Composable
private fun PalancaHorizontal(habilitada: Boolean, alMover: (Double) -> Unit, modifier: Modifier = Modifier) {
    val desplazamiento = remember { Animatable(0f) }
    val alcance = rememberCoroutineScope()
    val forma = DiagonalShape(12.dp)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .semantics {
                contentDescription = "Palanca para moverte"
                role = Role.Button
            }
            // Sigue viva entre rounds: si el dedo ya está puesto, el round nuevo la obedece sin soltar.
            // El combate ignora la dirección mientras no hay pelea.
            .pointerInput(Unit) {
                val recorrido = (size.width / 2f - 36.dp.toPx()).coerceAtLeast(1f)
                fun ir(x: Float) {
                    val d = (x - size.width / 2f).coerceIn(-recorrido, recorrido)
                    alcance.launch { desplazamiento.snapTo(d) }
                    alMover((d / recorrido).toDouble())
                }
                awaitEachGesture {
                    val dedo = awaitFirstDown()
                    try {
                        ir(dedo.position.x)
                        while (true) {
                            val evento = awaitPointerEvent()
                            val cambio = evento.changes.firstOrNull { it.id == dedo.id } ?: break
                            if (!cambio.pressed) break
                            ir(cambio.position.x)
                            cambio.consume()
                        }
                    } finally {
                        // También si cancelan el gesto: si no, tu luchador se sigue de lado solo.
                        alMover(0.0)
                        alcance.launch { desplazamiento.animateTo(0f, spring(0.6f)) }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().offset(4.dp, 6.dp).background(ColoresTF.AzulNoche, forma))
        Box(
            Modifier
                .matchParentSize()
                .background(if (habilitada) ColoresTF.AzulTienda else ColoresTF.GrisInactivo, forma)
                .border(3.dp, ColoresTF.AzulNoche, forma),
        )
        Box(Modifier.fillMaxWidth().padding(horizontal = 28.dp).height(10.dp).background(ColoresTF.AzulNoche.copy(alpha = 0.6f), RoundedCornerShape(5.dp)))
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = ColoresTF.Blanco.copy(alpha = 0.8f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = ColoresTF.Blanco.copy(alpha = 0.8f))
        }
        Image(
            painterResource(R.drawable.palanca), null,
            Modifier.size(58.dp).graphicsLayer { translationX = desplazamiento.value },
        )
    }
}

/** Botón de golpe: pega en cuanto lo tocas, sin esperar a soltar. En iOS: `BotonGolpe`. */
@Composable
private fun BotonGolpe(lado: Lado, tono: TonoPiel, habilitado: Boolean, accion: () -> Unit, modifier: Modifier = Modifier) {
    var presionado by remember { mutableStateOf(false) }
    val bajada by animateDpAsState(if (presionado) 5.dp else 0.dp, tween(60), label = "golpe")
    val forma = DiagonalShape(10.dp)
    val nombre = if (lado == Lado.IZQUIERDO) "Golpe izquierdo" else "Golpe derecho"
    Box(
        modifier
            .fillMaxSize()
            .semantics {
                contentDescription = nombre
                role = Role.Button
                onClick { accion(); true }
            }
            .pointerInput(habilitado) {
                if (!habilitado) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    presionado = true
                    accion()
                    waitForUpOrCancellation()
                    presionado = false
                }
            },
    ) {
        Box(Modifier.matchParentSize().offset(4.dp, 6.dp).background(ColoresTF.AzulNoche, forma))
        Column(
            Modifier
                .matchParentSize()
                .offset(y = bajada)
                .background(if (habilitado) ColoresTF.AzulTienda else ColoresTF.GrisInactivo, forma)
                .border(3.dp, ColoresTF.AzulNoche, forma),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // El dibujo deja margen transparente en su cuadro.
            PunoLuchador(tono, esDerecho = lado == Lado.DERECHO, tamano = 60.dp, modifier = Modifier.offset(y = 6.dp))
            TextoContorno(if (lado == Lado.IZQUIERDO) "IZQ." else "DER.", ArvoBold.copy(fontSize = 16.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 1.5.dp)
        }
    }
}

/** Fondo oscurecido y todo al centro: la ventaja o desventaja de tipo debe leerse antes de pelear. */
@Composable
private fun CuentaRegresiva(cuenta: Int, roundsParaGanar: Int, desventaja: Boolean) {
    Box(Modifier.fillMaxSize().background(ColoresTF.AzulNoche.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Crossfade(cuenta, label = "cuenta") { c ->
                TextoContorno(
                    if (c > 0) "$c" else "¡PELEA!", pirata(if (c > 0) 120 else 84),
                    ColoresTF.Amarillo, ColoresTF.AzulNoche, 3.5.dp,
                )
            }
            val forma = DiagonalShape(16.dp)
            Box(Modifier.padding(horizontal = 24.dp).rotate(-1f)) {
                Box(Modifier.matchParentSize().offset(0.dp, 8.dp).background(Color.Black, forma))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .offset(x = (-8).dp)
                        .background(ColoresTF.AzulTienda, forma)
                        .border(4.dp, Color.Black, forma)
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("¡¡Instrucciones!!", style = ArvoBold.copy(fontSize = 20.sp), color = ColoresTF.Blanco)
                    Text(
                        "Muévete con la palanca y pega al centro de la cabeza.",
                        style = TextStyle(fontFamily = Arvo, fontSize = 16.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
                    )
                    TextoContorno("Gana $roundsParaGanar rounds", pirata(36), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.5.dp, Modifier.padding(top = 4.dp))
                    if (desventaja) {
                        Text("¡Cuidado! Su tipo te gana: es más rápido.", style = ArvoBold.copy(fontSize = 14.sp), color = ColoresTF.Amarillo, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnuncioRound(ganado: Boolean, siguiente: Int) {
    Column(Modifier.rotate(-4f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextoContorno(if (ganado) "¡EN LA CABEZA!" else "¡TE DIERON!", pirata(56), if (ganado) ColoresTF.Amarillo else ColoresTF.Rojo, ColoresTF.AzulNoche, 3.dp)
        TextoContorno("ROUND $siguiente", pirata(40), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.5.dp)
    }
}

@Composable
private fun Victoria(alReclamar: () -> Unit) {
    Box(Modifier.fillMaxSize().background(ColoresTF.AzulNoche.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            TextoContorno("¡CABEZA FUERA!", pirata(56), ColoresTF.Amarillo, ColoresTF.AzulNoche, 3.dp, alineacion = TextAlign.Center)
            BotonL(ColoresTF.Amarillo, "¡RECLAMAR PREMIO!", alTocar = alReclamar)
        }
    }
}

/** Sale antes de la primera cuenta regresiva hasta que el usuario pida no volver a verlo. */
@Composable
private fun Instrucciones(usuario: Luchador, rival: Luchador, roundsParaGanar: Int, alContinuar: (noVolverAMostrar: Boolean) -> Unit) {
    var noVolver by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .background(ColoresTF.AzulNoche.copy(alpha = 0.7f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {}
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.padding(horizontal = 24.dp)) {
                PanelIrregular(Modifier.fillMaxWidth()) {
                    DemoPeleaVista(usuario.imagen, rival.imagen, Modifier.align(Alignment.Center).padding(top = 52.dp, bottom = 24.dp))
                }
                Titulo("¿CÓMO", "se pelea?", Modifier.align(Alignment.TopCenter).offset(y = (-40).dp).graphicsLayer { scaleX = 0.7f; scaleY = 0.7f })
            }
            Column(Modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TextoContorno(
                    "Muévete con la palanca, pega al centro de su cabeza y esquiva sus golpes.",
                    ArvoBold.copy(fontSize = 15.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 1.25.dp, alineacion = TextAlign.Center,
                )
                TextoContorno(
                    "¡Gana $roundsParaGanar de ${roundsParaGanar * 2 - 1} rounds!", pirata(32),
                    ColoresTF.Amarillo, ColoresTF.AzulNoche, 2.dp, Modifier.rotate(-3f),
                )
            }
            Row(
                Modifier
                    .clickable(role = Role.Checkbox) { noVolver = !noVolver }
                    .semantics(mergeDescendants = true) { selected = noVolver }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotonS(ColoresTF.Amarillo, if (noVolver) IconoBotonS.CHECK else IconoBotonS.VACIO, alTocar = { noVolver = !noVolver }, escala = 0.8f)
                TextoContorno("No volver a mostrar", ArvoBold.copy(fontSize = 16.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 1.25.dp)
            }
            BotonL(ColoresTF.Amarillo, "CONTINUAR", alTocar = { alContinuar(noVolver) })
        }
    }
}

/**
 * La pelea en chiquito y en bucle: alinear, pegar y esquivar, con una mano que enseña qué tocar.
 * Se dibuja a 300 × 400 y se encoge al 72 %. En iOS: `DemoPeleaView`.
 */
@Composable
internal fun DemoPeleaVista(usuario: String, rival: String, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val inicio = withFrameNanos { it }
        while (true) withFrameNanos { t = ((it - inicio) / 1e9).toFloat() }
    }
    val f = DemoPelea.fotograma(t.toDouble())
    val escala = 0.72f
    Box(modifier.size(300.dp * escala, 400.dp * escala).clearAndSetSemantics {}) {
        Box(
            Modifier
                // Se dibuja completa a 300 × 400 y luego se encoge: con `size` el padre la aplastaba.
                .requiredSize(300.dp, 400.dp)
                .graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
                },
        ) {
            DemoRing(f, usuario, rival, Modifier.align(Alignment.TopCenter))
            DemoControles(f, usuario, Modifier.align(Alignment.TopStart).offset(y = DEMO_RING_ALTO + 10.dp))
            // El puño va a la perilla (siguiéndola) o al botón DER.
            val yControles = DEMO_RING_ALTO + 10.dp + DEMO_ALTO_CONTROLES / 2
            val xPerilla = DEMO_ANCHO_PALANCA / 2 + DEMO_RECORRIDO * f.palanca.toFloat()
            val anchoBoton = (300.dp - DEMO_ANCHO_PALANCA - 20.dp) / 2
            val xDerecho = DEMO_ANCHO_PALANCA + 20.dp + anchoBoton * 1.5f
            PunoDemo(
                f.acercamientoPuno, f.presionando,
                Modifier.centrarEn((if (f.objetivoPuno == DemoPelea.ObjetivoPuno.PALANCA) xPerilla else xDerecho) + 18.dp, yControles - 2.dp),
            )
        }
    }
}

private val DEMO_RING_ANCHO = 250.dp
private val DEMO_RING_ALTO = 250.dp * 394f / 329f
private val DEMO_Y_RIVAL = 98.dp
private val DEMO_Y_JUGADOR = 238.dp
private val DEMO_TAMANO_LUCHADOR = 80.dp
private val DEMO_Y_GUANTES = DEMO_Y_JUGADOR + DEMO_TAMANO_LUCHADOR * 1.1f * 0.4f
private val DEMO_ALTO_CONTROLES = 70.dp
private val DEMO_ANCHO_PALANCA = 150.dp
private val DEMO_RECORRIDO = 46.dp

@Composable
private fun DemoRing(f: DemoPelea.Fotograma, usuario: String, rival: String, modifier: Modifier) {
    val centro = DEMO_RING_ANCHO / 2
    val xJugador = centro + f.xJugador.toFloat().dp
    Box(modifier.requiredSize(DEMO_RING_ANCHO, DEMO_RING_ALTO)) {
        Image(painterResource(R.drawable.cuadrilatero), null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        // Guías de tus dos guantes: amarilla la que va al centro de su cabeza.
        Canvas(Modifier.fillMaxSize()) {
            listOf(-1f, 1f).forEach { signo ->
                val x = xJugador + (signo * DemoPelea.HOMBRO).toFloat().dp
                val acierto = kotlin.math.abs((x - centro).value) < 6
                drawLine(
                    if (acierto) ColoresTF.Amarillo else Color.White.copy(alpha = 0.25f),
                    Offset(x.toPx(), DEMO_Y_GUANTES.toPx()), Offset(x.toPx(), DEMO_Y_RIVAL.toPx()),
                    strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 8.dp.toPx())),
                )
            }
        }
        SpriteLuchador(rival, DEMO_TAMANO_LUCHADOR, Modifier.centrarEn(centro + if (f.rivalGolpeado) 5.dp else 0.dp, DEMO_Y_RIVAL), herido = f.rivalGolpeado)
        // Su puño izquierdo (te mira de frente: a tu derecha); solo se ve mientras lo lanza.
        f.golpeRival?.let { p ->
            val salidaX = centro + (DemoPelea.HOMBRO * 0.7).toFloat().dp
            val salidaY = DEMO_Y_RIVAL + DEMO_TAMANO_LUCHADOR * 0.4f
            val destinoX = centro + DemoPelea.X_ALINEADO.toFloat().dp
            val k = p.toFloat()
            PunoLuchador(
                TonoPiel.para(rival), esDerecho = false, tamano = DEMO_TAMANO_LUCHADOR,
                modifier = Modifier
                    .centrarEn(salidaX + (destinoX - salidaX) * k, salidaY + (DEMO_Y_JUGADOR - salidaY) * k)
                    .graphicsLayer { scaleX = 1 + 0.6f * k; scaleY = 1 + 0.6f * k },
            )
        }
        ImagenPixel(spriteDe(usuario), DEMO_TAMANO_LUCHADOR * 1.1f, Modifier.centrarEn(xJugador, DEMO_Y_JUGADOR))
        f.golpeJugador?.let { p ->
            val k = p.toFloat()
            PunoLuchador(
                TonoPiel.para(usuario), esDerecho = true, tamano = DEMO_TAMANO_LUCHADOR * 1.1f,
                modifier = Modifier
                    .centrarEn(xJugador + DemoPelea.HOMBRO.toFloat().dp, DEMO_Y_GUANTES + (DEMO_Y_RIVAL - DEMO_Y_GUANTES) * k)
                    .graphicsLayer { scaleX = 1 - 0.5f * k; scaleY = 1 - 0.5f * k },
            )
        }
        f.mensaje?.let { m ->
            val golpe = m == DemoPelea.Mensaje.GOLPE
            TextoConSombra(
                if (golpe) "¡Golpe!" else "¡Esquivado!", pirata(34),
                Modifier.centrarEn(DEMO_RING_ANCHO * if (golpe) 0.7f else 0.3f, if (golpe) 70.dp else 180.dp).rotate(-8f),
                colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 3.dp), grosor = 2.dp,
            )
        }
        // La vida del rival, arriba a la derecha.
        val forma = ParalelogramoShape(8.dp)
        Box(Modifier.align(Alignment.TopEnd).offset(6.dp, 20.dp).size(150.dp, 12.dp)) {
            Box(Modifier.matchParentSize().offset(3.dp, 3.dp).background(ColoresTF.AzulNoche, forma))
            Box(Modifier.matchParentSize().background(ColoresTF.Blanco, forma))
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = f.vidaRival.toFloat()
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
                    }
                    .background(colorVida(f.vidaRival), forma),
            )
        }
    }
}

@Composable
private fun DemoControles(f: DemoPelea.Fotograma, usuario: String, modifier: Modifier) {
    val tono = TonoPiel.para(usuario)
    Row(modifier.requiredSize(300.dp, DEMO_ALTO_CONTROLES), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val forma = DiagonalShape(10.dp)
        Box(Modifier.size(DEMO_ANCHO_PALANCA, DEMO_ALTO_CONTROLES), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().offset(3.dp, 5.dp).background(ColoresTF.AzulNoche, forma))
            Box(Modifier.matchParentSize().background(ColoresTF.AzulTienda, forma).border(3.dp, ColoresTF.AzulNoche, forma))
            Box(Modifier.size(DEMO_ANCHO_PALANCA - 40.dp, 8.dp).background(ColoresTF.AzulNoche.copy(alpha = 0.6f), RoundedCornerShape(4.dp)))
            val perilla by animateDpAsState(DEMO_RECORRIDO * f.palanca.toFloat(), spring(0.6f), label = "perilla")
            Image(painterResource(R.drawable.palanca), null, Modifier.size(44.dp).offset(x = perilla))
        }
        listOf(false to "IZQ.", true to "DER.").forEach { (derecho, titulo) ->
            val hundido = derecho && f.presionando && f.objetivoPuno == DemoPelea.ObjetivoPuno.BOTON_DERECHO
            val botonForma = DiagonalShape(8.dp)
            Box(Modifier.weight(1f).height(DEMO_ALTO_CONTROLES)) {
                Box(Modifier.matchParentSize().offset(3.dp, 5.dp).background(ColoresTF.AzulNoche, botonForma))
                Column(
                    Modifier
                        .matchParentSize()
                        .offset(y = if (hundido) 4.dp else 0.dp)
                        .background(ColoresTF.AzulTienda, botonForma)
                        .border(3.dp, ColoresTF.AzulNoche, botonForma),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PunoLuchador(tono, esDerecho = derecho, tamano = 46.dp, modifier = Modifier.offset(y = 4.dp))
                    TextoContorno(titulo, ArvoBold.copy(fontSize = 13.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 1.dp)
                }
            }
        }
    }
}
