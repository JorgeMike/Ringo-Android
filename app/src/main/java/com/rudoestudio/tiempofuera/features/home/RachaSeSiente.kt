package com.rudoestudio.tiempofuera.features.home

import androidx.compose.ui.draw.drawBehind
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.animacionesReducidas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.AnimationSpec
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha
import com.rudoestudio.tiempofuera.domain.perfil.EventoRacha
import com.rudoestudio.tiempofuera.domain.perfil.EventoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.ObtenerEstadoRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.OfertaReparacionRacha
import com.rudoestudio.tiempofuera.domain.perfil.ProgramarRecordatoriosRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.RepararRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class EstadoRachaUi(
    val estado: EstadoRacha = EstadoRacha.PENDIENTE,
    /** Lo que le pasó a la racha al cerrar el día, si falta contarlo. */
    val evento: EventoRacha? = null,
    /** La racha perdida que hoy todavía se puede reparar. */
    val oferta: OfertaReparacionRacha? = null,
    val luchador: Int? = null,
    val reparando: Boolean = false,
)

/**
 * La racha que "se siente" (iOS 1.2): el estado del fuego (se recalcula cada minuto, así entra
 * solo el peligro de la noche), el evento por contar al abrir la app y la reparación con monedas.
 * Lo usan Inicio y "Días invicto".
 */
@HiltViewModel
class RachaViewModel @Inject constructor(
    private val obtenerEstado: ObtenerEstadoRachaUseCase,
    private val eventos: EventoRachaRepository,
    private val reparar: RepararRachaUseCase,
    private val programarRecordatorios: ProgramarRecordatoriosRachaUseCase,
    perfiles: UserProfileRepository,
    private val reloj: Clock,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoRachaUi())
    val estado: StateFlow<EstadoRachaUi> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                calcularEstado()
                delay(60_000)
            }
        }
        viewModelScope.launch {
            perfiles.perfil.collect { p ->
                val l = p.luchadorSeleccionado
                _estado.update { it.copy(luchador = AssetsIos.imagen(l.imagen) ?: AssetsIos.imagen(l.nombre)) }
                calcularEstado()
            }
        }
    }

    /** Al volver a la pantalla: puede haber un evento nuevo (el fin de día corre al abrir la app). */
    fun refrescar() {
        viewModelScope.launch {
            calcularEstado()
            try {
                _estado.update { it.copy(evento = eventos.pendiente(), oferta = reparar.oferta(LocalDate.now(reloj))) }
            } catch (e: Exception) {
                AppLogger.error(e, "RachaViewModel")
            }
        }
    }

    /** Ya se contó el evento: no vuelve a salir. */
    fun cerrarEvento() {
        _estado.update { it.copy(evento = null) }
        viewModelScope.launch { runCatching { eventos.descartar() } }
    }

    fun repararRacha() {
        if (_estado.value.reparando) return
        _estado.update { it.copy(reparando = true) }
        viewModelScope.launch {
            try {
                reparar.reparar(LocalDateTime.now(reloj), reloj.zone)
                eventos.descartar()
                runCatching { programarRecordatorios() }
            } catch (e: Exception) {
                AppLogger.error(e, "RachaViewModel")
            }
            _estado.update { it.copy(reparando = false, evento = null, oferta = runCatching { reparar.oferta(LocalDate.now(reloj)) }.getOrNull()) }
            calcularEstado()
        }
    }

    private suspend fun calcularEstado() {
        val estado = runCatching { obtenerEstado() }.getOrElse { EstadoRacha.PENDIENTE }
        _estado.update { it.copy(estado = estado) }
    }
}

/** "¡Te tumbaron!" o "¡Bloqueado!" al abrir la app, si falta contarlo. */
@Composable
fun AvisoEventoRacha(ui: EstadoRachaUi, alReparar: () -> Unit, alCerrar: () -> Unit) {
    val evento = ui.evento ?: return
    DialogoPantallaCompleta(alAtras = alCerrar) {
        EventoRachaPantalla(evento, ui.oferta?.takeIf { evento is EventoRacha.Perdida }, ui.reparando, alReparar, alCerrar)
    }
}

private enum class EstadoEscudo { FUERA, AL_FRENTE, ROTO }

private enum class EstadoPuno { FUERA, GOLPE, REBOTE }

/**
 * Qué le pasó a la racha, una sola vez al abrir la app (M16.11): se perdió (el fuego se apaga y
 * el número cae a 0) o un protector la salvó (el escudo cae frente al fuego, aguanta el golpe y
 * se rompe; el fuego se aviva y el protector usado se tacha en la fila). Si se perdió y hoy se
 * puede reparar, ofrece hacerlo con monedas, con el sello "SOLO HOY". En iOS: `EventoRachaView`.
 */
@Composable
fun EventoRachaPantalla(
    evento: EventoRacha,
    oferta: OfertaReparacionRacha?,
    reparando: Boolean,
    alReparar: () -> Unit,
    alCerrar: () -> Unit,
) {
    val perdida = evento is EventoRacha.Perdida
    val diasIniciales = when (evento) {
        is EventoRacha.Perdida -> evento.dias
        is EventoRacha.Salvada -> evento.dias
    }
    val haptics = LocalHaptics.current
    val audio = LocalAudio.current
    val reducidas = animacionesReducidas()

    var dias by remember { mutableIntStateOf(diasIniciales) }
    var visibles by remember { mutableIntStateOf(0) } // 1 fuego, 2 título, 3 texto, 4 botón
    var apagado by remember { mutableStateOf(false) }
    var avivado by remember { mutableStateOf(false) }
    var escudo by remember { mutableStateOf(EstadoEscudo.FUERA) }
    var puno by remember { mutableStateOf(EstadoPuno.FUERA) }
    var gastado by remember { mutableStateOf(false) }
    val sacudida = remember { Animatable(0f) }
    val destello = remember { Animatable(0f) }
    val onda = remember { Animatable(0f) }

    LaunchedEffect(evento) {
        dias = diasIniciales
        if (reducidas) {
            visibles = 4
            if (perdida) { apagado = true; dias = 0 } else { escudo = EstadoEscudo.ROTO; avivado = true; gastado = true }
            return@LaunchedEffect
        }
        delay(250)
        visibles = 1
        delay(350)
        if (perdida) {
            // El fuego se apaga y el número cae hasta 0, más rápido al final.
            audio.reproducir(Sonido.GOLPE_RECIBIDO)
            haptics.impacto(EstiloImpacto.FUERTE)
            apagado = true
            val pasos = minOf(diasIniciales, 20).coerceAtLeast(1)
            for (paso in 1..pasos) {
                delay(60)
                dias = (diasIniciales * (1 - paso.toDouble() / pasos)).toInt()
            }
            for (x in listOf(12f, -10f, 7f, -4f, 0f)) sacudida.animateTo(x, tween(50))
        } else {
            // El escudo cae, el puño choca (onda y destello), rebota y sale volando; el escudo se rompe.
            escudo = EstadoEscudo.AL_FRENTE
            haptics.impacto(EstiloImpacto.MEDIO)
            delay(500)
            puno = EstadoPuno.GOLPE
            delay(160)
            audio.reproducir(Sonido.GOLPE)
            haptics.impacto(EstiloImpacto.FUERTE)
            launch { onda.snapTo(0.01f); onda.animateTo(1f, tween(500, easing = FastOutSlowInEasing)); onda.snapTo(0f) }
            launch { destello.animateTo(1f, tween(50)); destello.animateTo(0f, spring(0.7f, Spring.StiffnessMediumLow)) }
            puno = EstadoPuno.REBOTE
            for (x in listOf(12f, -10f, 7f, -4f, 0f)) sacudida.animateTo(x, tween(50))
            delay(350)
            escudo = EstadoEscudo.ROTO
            avivado = true
            haptics.impacto(EstiloImpacto.MEDIO)
            delay(250)
        }
        delay(150)
        visibles = 2
        haptics.impacto(EstiloImpacto.FUERTE)
        delay(300)
        visibles = 3
        delay(300)
        visibles = 4
        if (!perdida) {
            // Ya con la fila a la vista, el protector usado se apaga.
            delay(250)
            gastado = true
            haptics.impacto(EstiloImpacto.LIGERO)
        }
    }

    Box(Modifier.fillMaxSize()) {
        FondoTienda(base = if (perdida) ColoresTF.AzulNoche else ColoresTF.AzulTienda, opacidadArte = if (perdida) 0.12f else 0.25f)
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.entrada(EntradaLucha.SELLO, visibles >= 2)) {
                if (perdida) Titulo("¡Te tumbaron!", "perdiste tu racha") else Titulo("¡Bloqueado!", "tu protector te salvó")
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.fillMaxWidth().height(300.dp).graphicsLayer { translationX = sacudida.value * density },
                contentAlignment = Alignment.Center,
            ) {
                if (!perdida) OndaExpansiva(onda.value)
                FuegoRacha(dias, perdida, apagado, avivado, Modifier.entrada(EntradaLucha.POP, visibles >= 1))
                if (!perdida) {
                    EscudoProtector(escudo, destello.value)
                    PunoGolpe(puno)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.entrada(EntradaLucha.APARECE, visibles >= 3)) { TextoEvento(evento, oferta, gastado) }
            Box(Modifier.entrada(EntradaLucha.POP, visibles >= 4)) {
                val listo = visibles >= 4
                if (perdida && oferta != null) {
                    BotonesReparacion(oferta, reparando, listo, alReparar, alCerrar)
                } else {
                    BotonL(
                        if (perdida) ColoresTF.Amarillo else ColoresTF.Verde, if (perdida) "EMPIEZA DE NUEVO" else "¡A SEGUIR!",
                        alTocar = alCerrar, habilitado = listo,
                    )
                }
            }
        }
    }
}

/** El fuego con el número de días; se apaga si se perdió y se aviva (con halo) si se salvó. */
@Composable
private fun FuegoRacha(dias: Int, perdida: Boolean, apagado: Boolean, avivado: Boolean, modifier: Modifier = Modifier) {
    val color by animateFloatAsState(if (apagado) 0f else 1f, tween(900, easing = LinearOutSlowInEasing), label = "color")
    val escala by animateFloatAsState(
        when { apagado -> 0.82f; avivado -> 1.12f; else -> 1f },
        if (avivado) spring(0.45f, Spring.StiffnessMediumLow) else tween(900),
        label = "escala",
    )
    val halo by animateFloatAsState(if (avivado) 0.55f else 0f, tween(350), label = "halo")
    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = if (perdida) "Tu racha quedó en 0 días" else "Tu racha sigue en $dias días"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painterResource(R.drawable.racha_icon), null,
                Modifier
                    .size(116.dp, 158.dp)
                    // El fuego salvado brilla: un degradado redondo, dibujado por detrás para que no
                    // mueva el acomodo (un blur en Compose deja orillas cuadradas).
                    .drawBehind {
                        if (halo > 0f) {
                            val radio = 130.dp.toPx()
                            drawCircle(
                                Brush.radialGradient(
                                    0f to ColoresTF.Amarillo, 0.45f to ColoresTF.Amarillo.copy(alpha = 0.6f), 1f to Color.Transparent,
                                    center = center, radius = radio,
                                ),
                                radius = radio, alpha = halo,
                            )
                        }
                    }
                    .graphicsLayer {
                        scaleX = escala; scaleY = escala
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        alpha = if (apagado) 0.75f + 0.25f * color else 1f
                    },
                colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(color) }),
            )
        }
        TituloGrande("$dias", 80, Modifier.offset(y = (-10).dp))
    }
}

/** El escudo cae frente al fuego, aguanta el golpe (destello) y se rompe: se gastó un protector. */
@Composable
private fun EscudoProtector(estado: EstadoEscudo, destello: Float) {
    val escala by animateFloatAsState(
        when (estado) { EstadoEscudo.FUERA -> 2.4f; EstadoEscudo.AL_FRENTE -> 1f; EstadoEscudo.ROTO -> 1.5f },
        if (estado == EstadoEscudo.ROTO) tween(350, easing = LinearOutSlowInEasing) else spring(0.6f, Spring.StiffnessMediumLow),
        label = "escudo",
    )
    val alfa by animateFloatAsState(if (estado == EstadoEscudo.AL_FRENTE) 1f else 0f, tween(if (estado == EstadoEscudo.ROTO) 350 else 250), label = "alfaEscudo")
    val y by animateDpAsState(if (estado == EstadoEscudo.FUERA) (-220).dp else (-30).dp, spring(0.6f, Spring.StiffnessMediumLow), label = "yEscudo")
    Box(
        Modifier
            .offset(y = y)
            .graphicsLayer { val e = escala * (1 + destello * 0.12f); scaleX = e; scaleY = e; alpha = alfa }
            .semantics { invisibleToUser() },
    ) {
        Image(painterResource(R.drawable.protector_racha_icon), null, Modifier.size(150.dp, 178.dp))
        // El destello del golpe: la misma silueta en blanco encima.
        Image(
            painterResource(R.drawable.protector_racha_icon), null,
            Modifier.size(150.dp, 178.dp).alpha(destello * 0.6f),
            colorFilter = ColorFilter.tint(Color.White),
        )
    }
}

/** El golpe del día que faltaste: llega por la derecha, choca con el escudo y sale despedido. */
@Composable
private fun PunoGolpe(estado: EstadoPuno) {
    val golpe = estado == EstadoPuno.GOLPE
    val especificacion: AnimationSpec<Dp> = if (golpe) tween(160, easing = FastOutLinearInEasing) else tween(550, easing = LinearOutSlowInEasing)
    val x by animateDpAsState(when (estado) { EstadoPuno.FUERA -> 360.dp; EstadoPuno.GOLPE -> 96.dp; EstadoPuno.REBOTE -> 300.dp }, especificacion, label = "xPuno")
    val y by animateDpAsState(if (estado == EstadoPuno.REBOTE) (-320).dp else (-24).dp, especificacion, label = "yPuno")
    val giro by animateFloatAsState(
        when (estado) { EstadoPuno.REBOTE -> 260f; EstadoPuno.GOLPE -> 0f; EstadoPuno.FUERA -> -15f },
        if (golpe) tween(160) else tween(550), label = "giroPuno",
    )
    val alfa by animateFloatAsState(if (golpe) 1f else 0f, if (golpe) tween(160) else tween(550), label = "alfaPuno")
    ImagenPixel(
        R.drawable.punio_a, 120.dp,
        Modifier
            .offset(x, y)
            .graphicsLayer { rotationZ = giro; scaleX = -1f; alpha = alfa }
            .semantics { invisibleToUser() },
    )
}

/** Anillo blanco que se abre desde el escudo al recibir el golpe ([t] de 0 a 1). */
@Composable
private fun OndaExpansiva(t: Float) {
    if (t <= 0f) return
    Canvas(Modifier.size(120.dp).offset(y = (-30).dp).graphicsLayer { val e = 0.6f + t * 2; scaleX = e; scaleY = e; alpha = 1 - t }) {
        val ancho = (10 * (1 - t) + 1).dp.toPx()
        drawCircle(Color.White, radius = size.minDimension / 2 - ancho / 2, style = Stroke(ancho))
    }
}

/** Corto: el número y el botón ya cuentan la historia. */
@Composable
private fun TextoEvento(evento: EventoRacha, oferta: OfertaReparacionRacha?, gastado: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (evento) {
            is EventoRacha.Perdida -> {
                Text(
                    "Llegaste a ${evento.dias} ${if (evento.dias == 1) "día" else "días"}",
                    style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = ColoresTF.AzulNoche,
                    modifier = Modifier.background(Color.White, ParalelogramoShape(8.dp)).padding(horizontal = 16.dp, vertical = 5.dp),
                )
                if (oferta == null) Linea("¡Levántate y arma otra!")
            }
            is EventoRacha.Salvada -> {
                Linea("¡Tu racha sigue viva!")
                FilaProtectores(evento.protectoresUsados, evento.protectoresRestantes, gastado)
                val restantes = evento.protectoresRestantes
                if (restantes == 0) Linea("Sin protectores: ¡no faltes mañana!", ColoresTF.Amarillo, 15)
                else Linea(if (restantes == 1) "Te queda 1" else "Te quedan $restantes", tamano = 15)
            }
        }
    }
}

/** Los protectores en fila: los que se usaron, apagados y tachados; los que quedan, a color. */
@Composable
private fun FilaProtectores(usados: Int, restantes: Int, gastados: Boolean) {
    val total = minOf(usados + restantes, 6)
    Row(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Usaste $usados ${if (usados == 1) "protector" else "protectores"}. " +
                if (restantes == 1) "Te queda 1" else "Te quedan $restantes"
        },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(total) { i ->
            val usado = i < usados && gastados
            val v by animateFloatAsState(if (usado) 1f else 0f, tween(400), label = "protector$i")
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painterResource(R.drawable.protector_racha_icon), null,
                    Modifier.size(36.dp, 42.dp).graphicsLayer { val e = 1 - 0.15f * v; scaleX = e; scaleY = e; alpha = 1 - 0.65f * v },
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1 - v) }),
                )
                if (v > 0f) {
                    Icon(
                        Icons.Filled.Close, null, tint = Color.White,
                        modifier = Modifier.size(22.dp).graphicsLayer { val e = 2 - v; scaleX = e; scaleY = e; alpha = v },
                    )
                }
            }
        }
    }
}

/** Reparar va primero y con el precio a la vista; "solo hoy" es un sello, no una frase más. */
@Composable
private fun BotonesReparacion(oferta: OfertaReparacionRacha, reparando: Boolean, listo: Boolean, alReparar: () -> Unit, alCerrar: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            BotonL(
                ColoresTF.Amarillo, if (reparando) "REPARANDO…" else "REPARAR · ${oferta.precio}",
                alTocar = alReparar, habilitado = listo && oferta.alcanza && !reparando,
                modifier = Modifier.semantics { stateDescription = "Solo hoy. Cuesta ${oferta.precio} monedas" },
            )
            Text(
                "SOLO HOY",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = (-12).dp)
                    .rotate(8f)
                    .background(ColoresTF.Rojo, ParalelogramoShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .semantics { invisibleToUser() },
            )
        }
        if (!oferta.alcanza) {
            Text(
                "Te faltan ${oferta.precio - oferta.monedas} monedas",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 13.sp), color = ColoresTF.Amarillo,
            )
        }
        Text(
            "Empezar de nuevo",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp, textDecoration = TextDecoration.Underline),
            color = ColoresTF.Blanco,
            modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(enabled = listo && !reparando, role = Role.Button, onClick = alCerrar).padding(8.dp),
        )
    }
}

@Composable
private fun Linea(texto: String, color: Color = ColoresTF.Blanco, tamano: Int = 20) {
    TextoConSombra(
        texto, TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = tamano.sp, letterSpacing = 0.8.sp),
        color = color, colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 3.dp), grosor = 2.dp,
        alineacion = TextAlign.Center,
    )
}
