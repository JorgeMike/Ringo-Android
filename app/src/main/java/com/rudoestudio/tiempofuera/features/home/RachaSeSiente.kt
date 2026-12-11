package com.rudoestudio.tiempofuera.features.home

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
        EventoRachaPantalla(evento, ui.luchador, ui.oferta?.takeIf { evento is EventoRacha.Perdida }, ui.reparando, alReparar, alCerrar)
    }
}

/**
 * Qué le pasó a la racha: el fuego se apaga y el número cae a 0 ("¡Te tumbaron!") o un protector
 * la salva ("¡Bloqueado!"). Si se perdió y hoy se puede reparar, ofrece hacerlo con monedas. En
 * iOS: `EventoRachaView`.
 */
@Composable
fun EventoRachaPantalla(
    evento: EventoRacha,
    luchador: Int?,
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
    var dias by remember { mutableIntStateOf(diasIniciales) }
    var apagado by remember { mutableStateOf(false) }
    var listo by remember { mutableStateOf(false) }
    val sacudida = remember { Animatable(0f) }
    val color by animateFloatAsState(if (apagado) 0f else 1f, tween(900), label = "fuego")
    val aparicion by animateFloatAsState(if (listo) 1f else 0f, spring(0.6f, Spring.StiffnessLow), label = "aparicion")

    LaunchedEffect(evento) {
        delay(500)
        // Perdida: el golpe te tumba el fuego. Salvada: el protector detiene el puño.
        audio.reproducir(if (perdida) Sonido.GOLPE_RECIBIDO else Sonido.GOLPE)
        haptics.impacto(EstiloImpacto.FUERTE)
        if (perdida) {
            apagado = true
            // El número cae hasta 0, más rápido al final.
            val pasos = minOf(diasIniciales, 20).coerceAtLeast(1)
            for (paso in 1..pasos) {
                delay(60)
                dias = (diasIniciales * (1 - paso.toDouble() / pasos)).toInt()
            }
        }
        for (x in listOf(12f, -10f, 7f, -4f, 0f)) sacudida.animateTo(x, tween(50))
        listo = true
    }

    Box(Modifier.fillMaxSize()) {
        FondoTienda(base = if (perdida) ColoresTF.AzulNoche else ColoresTF.AzulTienda, opacidadArte = if (perdida) 0.12f else 0.25f)
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.graphicsLayer { scaleX = 0.4f + 0.6f * aparicion; scaleY = 0.4f + 0.6f * aparicion; alpha = aparicion.coerceIn(0f, 1f) }) {
                if (perdida) Titulo("¡Te tumbaron!", "perdiste tu racha") else Titulo("¡Bloqueado!", "tu protector te salvó")
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.height(270.dp).graphicsLayer { translationX = sacudida.value * density }, contentAlignment = Alignment.Center) {
                // El fuego con su número.
                Box(contentAlignment = Alignment.Center, modifier = Modifier.rotate(if (perdida) 18f * (1 - color) else -8f)) {
                    Image(
                        painterResource(R.drawable.racha_icon), null, Modifier.size(150.dp),
                        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(color) }),
                    )
                    TextoContorno("$dias", TextStyle(fontFamily = PirataOne, fontSize = 64.sp), ColoresTF.Blanco, Color.Black, 5.dp, Modifier.offset(y = 30.dp))
                }
                if (!perdida) {
                    Image(painterResource(R.drawable.protector_racha_icon), null, Modifier.size(90.dp).offset(110.dp, 40.dp))
                }
                // Tirado junto al fuego si perdiste; en guardia a un lado si te salvaste.
                ImagenPixel(
                    luchador ?: R.drawable.ringo, 120.dp,
                    Modifier
                        .offset(if (perdida) (-112).dp else (-130).dp, if (perdida) 92.dp else 40.dp)
                        .rotate(if (perdida) -90f else 0f),
                )
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.alpha(aparicion.coerceIn(0f, 1f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (evento) {
                    is EventoRacha.Perdida -> {
                        Linea("Llegaste a ${evento.dias} ${if (evento.dias == 1) "día" else "días"}. Hasta los campeones caen a la lona: levántate y arma una nueva.")
                        oferta?.let { Linea("Solo hoy puedes repararla por ${it.precio} monedas.", ColoresTF.Amarillo) }
                    }
                    is EventoRacha.Salvada -> {
                        val usados = if (evento.protectoresUsados == 1) "Usaste 1 protector" else "Usaste ${evento.protectoresUsados} protectores"
                        Linea("Tu racha de ${evento.dias} ${if (evento.dias == 1) "día" else "días"} sigue viva. $usados.")
                        val restantes = evento.protectoresRestantes
                        Linea(
                            when (restantes) {
                                0 -> "Ya no te quedan protectores: ¡no faltes mañana!"
                                1 -> "Te queda 1 protector."
                                else -> "Te quedan $restantes protectores."
                            },
                            if (restantes == 0) ColoresTF.Amarillo else ColoresTF.Blanco,
                        )
                    }
                }
                if (perdida && oferta != null) {
                    BotonL(
                        ColoresTF.Amarillo, if (reparando) "REPARANDO…" else "REPARAR POR ${oferta.precio}",
                        alTocar = alReparar, habilitado = listo && oferta.alcanza && !reparando,
                    )
                    if (!oferta.alcanza) {
                        Text(
                            "Tienes ${oferta.monedas} monedas: te faltan ${oferta.precio - oferta.monedas}",
                            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 13.sp), color = ColoresTF.Amarillo,
                        )
                    }
                    Text(
                        "Empezar de nuevo",
                        style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp, textDecoration = TextDecoration.Underline),
                        color = ColoresTF.Blanco,
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(enabled = listo && !reparando, role = Role.Button, onClick = alCerrar).padding(8.dp),
                    )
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

@Composable
private fun Linea(texto: String, color: Color = ColoresTF.Blanco) {
    TextoConSombra(
        texto, TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 0.8.sp),
        color = color, colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 3.dp), grosor = 2.dp,
        alineacion = TextAlign.Center,
    )
}
