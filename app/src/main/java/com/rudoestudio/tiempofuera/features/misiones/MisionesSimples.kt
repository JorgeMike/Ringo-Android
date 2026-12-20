package com.rudoestudio.tiempofuera.features.misiones

import com.rudoestudio.tiempofuera.domain.misiones.PeleaMision
import com.rudoestudio.tiempofuera.domain.misiones.descripcionVisible
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import com.rudoestudio.tiempofuera.core.teclas.AlSubirVolumen
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ANCHO_BOTON_L
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.SeccionRecompensas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TemporizadorBadges
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RelojMision
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

// Las misiones que no usan sensores: temporizador (M6.2) y contador de acciones (M6.4).

/** Dos botones en fila caben en el ancho de uno. En iOS: `TiempoView.Layout.anchoBotonFila`. */
internal val ESPACIO_BOTONES_FILA = 12.dp
internal val ANCHO_BOTON_FILA = (ANCHO_BOTON_L - ESPACIO_BOTONES_FILA) / 2

/**
 * Temporizador (M6.2): "Al ring contra el reloj". Bloquea las apps de distracción mientras
 * corre. Si no hay apps elegidas, primero pide elegirlas. En iOS: `TiempoMisionFlowView` +
 * `TiempoView`.
 */
@Composable
internal fun TiempoMision(mision: Mision, estado: EstadoFlujo, viewModel: MisionFlujoViewModel, alElegirApps: (TipoGrupoApps) -> Unit) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.revisarApps() }
    val sesion = estado.sesion
    if (sesion == null && !estado.hayAppsDistraccion) {
        PedirApps { alElegirApps(TipoGrupoApps.DISTRACCION) }
        return
    }

    val ahora = rememberAhora(sesion, viewModel::revisarFin)
    val abierto = RelojMision.esModoAbierto(mision)
    val corriendo = RelojMision.corriendo(mision, sesion, ahora)
    val terminada = sesion != null && RelojMision.seAcabo(mision, sesion, ahora)
    val segundos = RelojMision.segundosEnPantalla(mision, sesion, ahora)
    val vueltas = if (abierto && sesion != null) RelojMision.vueltas(mision, RelojMision.transcurrido(sesion, ahora)) else 0
    val progreso by animateFloatAsState(RelojMision.progreso(mision, sesion, ahora), tween(1_000, easing = LinearEasing), label = "reloj")
    val enPelea = LocalPelea.current != null
    PublicarProgresoPelea(PeleaMision.progresoConReloj(RelojMision.progreso(mision, sesion, ahora), terminada, vueltas))

    MisionLayout(contenido = {
        // En pelea, el marcador de arriba ya dice contra quién y qué hacer.
        if (!enPelea) {
            Titulo("AL RING", "contra el reloj")
            TextoContorno(
                mision.descripcionVisible, arvo(18), ColoresTF.Blanco, ColoresTF.Negro, 2.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(ColoresTF.Azul)
                val grosor = 14.dp.toPx()
                drawArc(
                    ColoresTF.Celeste, -90f, 360f * progreso, useCenter = false,
                    topLeft = Offset(grosor / 2, grosor / 2),
                    size = Size(size.width - grosor, size.height - grosor),
                    style = Stroke(grosor, cap = StrokeCap.Round),
                )
            }
            LuchadorTrotando(estado.luchador ?: R.drawable.ringo, corriendo, altura = 180.dp)
            GotasDeSudor(corriendo)
            if (abierto) RecompensaVueltas(mision, vueltas, Modifier.align(Alignment.TopEnd))
        }
        RelojEnBadges(segundos, Modifier.offset(y = (-32).dp))
        Spacer(Modifier.weight(1f))
    }, acciones = {
        // iOS 1.2: ya empezada, PAUSAR/REANUDAR junto a un solo botón que es ME RINDO hasta
        // la primera vuelta y RECLAMAR después. ME RINDO sale de la misión.
        val iniciada = sesion != null && !terminada
        when {
            terminada -> BotonL(
                ColoresTF.Amarillo, "RECLAMAR RECOMPENSA",
                alTocar = { viewModel.reclamar(if (abierto) vueltas else 1) },
            )
            iniciada -> Row(horizontalArrangement = Arrangement.spacedBy(ESPACIO_BOTONES_FILA)) {
                BotonL(
                    if (corriendo) ColoresTF.Amarillo else ColoresTF.Verde, if (corriendo) "PAUSAR" else "REANUDAR",
                    alTocar = if (corriendo) viewModel::pausar else viewModel::reanudar,
                    ancho = ANCHO_BOTON_FILA,
                )
                if (abierto && vueltas > 0) {
                    BotonL(ColoresTF.Amarillo, "RECLAMAR", alTocar = viewModel::terminarTiempo, ancho = ANCHO_BOTON_FILA)
                } else {
                    BotonL(ColoresTF.Rojo, "ME RINDO", alTocar = viewModel::rendirseYSalir, ancho = ANCHO_BOTON_FILA)
                }
            }
            else -> BotonL(
                ColoresTF.Verde, "INICIAR",
                alTocar = viewModel::iniciarTiempo,
                habilitado = !estado.otraEnCurso,
            )
        }
        if (estado.otraEnCurso && sesion == null) {
            Text(
                "Ya tienes otra misión de tiempo corriendo. Termínala primero.",
                style = arvo(12), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 32.dp, end = 32.dp),
            )
        }
    })
}

/**
 * La columna de una pantalla de misión. Mide al menos lo que la pantalla, así los
 * `Spacer(weight)` reparten el espacio que sobra; si no cabe (pantallas bajas, muchos
 * botones), se desliza en vez de cortar los botones de abajo.
 */
@Composable
internal fun ColumnaMision(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).then(modifier),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = contenido,
        )
    }
}

/**
 * La hora de ahora, cada segundo, mientras la pantalla está abierta. El reloj de la misión
 * se recalcula de las fechas: si la app estuvo cerrada, ya cuadra. [alTick] revisa si se acabó.
 */
@Composable
internal fun rememberAhora(clave: Any?, alTick: (Instant) -> Unit = {}): Instant {
    var ahora by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(clave) {
        while (true) {
            ahora = Instant.now()
            alTick(ahora)
            delay(1_000)
        }
    }
    return ahora
}

/** "x3" y lo ganado en las vueltas del modo abierto, arriba a la derecha del reloj. */
@Composable
internal fun RecompensaVueltas(mision: Mision, vueltas: Int, modifier: Modifier) {
    Column(
        modifier.offset(32.dp, (-20).dp).graphicsLayer {
            scaleX = 0.75f; scaleY = 0.75f; transformOrigin = TransformOrigin(1f, 0f)
        },
        horizontalAlignment = Alignment.End,
    ) {
        val r = mision.recompensaVisible.multiplicada(vueltas)
        TextoContorno("x$vueltas", pirata(32), ColoresTF.Amarillo, ColoresTF.Negro, 2.dp, Modifier.rotate(-4f))
        SeccionRecompensas(r.puntosPoder, r.monedas, r.exp)
    }
}

/** "05:30" en badges entre dos líneas decorativas. */
@Composable
internal fun RelojEnBadges(segundos: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Tiempo: ${RelojMision.formato(segundos)}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LineaDecorativa(espejada = false)
        TemporizadorBadges(RelojMision.formato(segundos))
        LineaDecorativa(espejada = true)
    }
}

/** Antes de empezar hay que tener apps que bloquear. En iOS: `solicitudSeleccion`. */
@Composable
private fun PedirApps(alElegir: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text("✋", style = pirata(48))
        Text(
            "Antes de empezar, elige qué apps quieres bloquear durante esta misión",
            style = arvo(18), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
        )
        BotonL(ColoresTF.Morado, "SELECCIONAR APPS", alTocar = alElegir)
    }
}

/**
 * Gotas que salen de la cabeza mientras corre. En iOS: `GotasDeSudor`; allá son el
 * símbolo "drop.fill", aquí una gota dibujada (celeste con borde blanco).
 */
@Composable
internal fun GotasDeSudor(activo: Boolean) {
    if (!activo) return
    val tiempo = rememberInfiniteTransition(label = "gotas")
    val t by tiempo.animateFloat(0f, 1000f, infiniteRepeatable(tween(1_000_000, easing = LinearEasing)), label = "t")
    Canvas(Modifier.size(260.dp)) {
        val centro = Offset(size.width / 2, size.height / 2)
        repeat(CANTIDAD_GOTAS) { i ->
            val ciclo = t / DURACION_GOTA + i / CANTIDAD_GOTAS.toFloat()
            val progreso = ciclo - floor(ciclo)
            val variacion = pseudoAleatorio(i, floor(ciclo).toInt())
            val lado = if (i % 2 == 0) -1f else 1f
            val x = lado * 28f + lado * (30f + variacion * 30f) * progreso
            val y = -62f - 26f * progreso + 110f * progreso * progreso
            val opacidad = (progreso * 8).coerceAtMost(1f) * (1 - progreso * progreso)
            val tamano = (10f + variacion * 6f) * (0.6f + progreso * 0.4f)
            translate(centro.x + x.dp.toPx(), centro.y + y.dp.toPx()) {
                drawPath(gota((tamano + 5f).dp.toPx()), ColoresTF.Blanco, alpha = opacidad)
                drawPath(gota(tamano.dp.toPx()), ColoresTF.Celeste, alpha = opacidad)
            }
        }
    }
}

private const val CANTIDAD_GOTAS = 6
private const val DURACION_GOTA = 1.1f

/** Gota centrada en (0, 0): punta arriba, panza redonda abajo. */
private fun gota(alto: Float): Path = Path().apply {
    val r = alto * 0.36f
    moveTo(0f, -alto / 2)
    cubicTo(r * 0.6f, -alto * 0.15f, r, alto * 0.05f, r, alto * 0.14f)
    cubicTo(r, alto * 0.38f, -r, alto * 0.38f, -r, alto * 0.14f)
    cubicTo(-r, alto * 0.05f, -r * 0.6f, -alto * 0.15f, 0f, -alto / 2)
    close()
}

/** Número entre 0 y 1, estable para la misma gota y el mismo ciclo. */
private fun pseudoAleatorio(indice: Int, ciclo: Int): Float {
    val semilla = sin((indice * 127 + ciclo * 311).toDouble()) * 43758.5453
    return (semilla - floor(semilla)).toFloat()
}

/** Contador de acciones (M6.4): "Haz las repeticiones". En iOS: `AccionesView` + `AccionesViewModel`. */
@Composable
internal fun AccionesMision(mision: Mision, luchador: Int?, alReclamar: () -> Unit) {
    val haptics = LocalHaptics.current
    val objetivo = mision.configuracion.cantidadObjetivo ?: 5
    var cantidad by rememberSaveable { mutableIntStateOf(0) }
    val completado = cantidad >= objetivo
    val enPelea = LocalPelea.current != null
    PublicarProgresoPelea(cantidad / objetivo.coerceAtLeast(1).toFloat())
    // Solo Android: el botón de subir volumen también suma (sin ver la pantalla, p. ej. haciendo sentadillas).
    AlSubirVolumen(habilitado = !completado) {
        haptics.impacto(EstiloImpacto.LIGERO)
        cantidad = (cantidad + 1).coerceAtMost(objetivo)
    }

    ColumnaMision(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(28.dp)) {
        Spacer(Modifier.weight(1f))
        if (!enPelea) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImagenPixel(luchador ?: R.drawable.ringo, 120.dp, Modifier.rotate(-12f))
                Titulo("Haz las", "repeticiones", Modifier.offset(x = (-40).dp))
            }
            Spacer(Modifier.weight(1f))
            TextoConSombra(mision.titulo, pirata(38), colorSombra = ColoresTF.Celeste, alineacion = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
            Text(mision.descripcionVisible, style = arvo(20), color = ColoresTF.Blanco, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        }
        Row(
            Modifier
                .graphicsLayer { scaleX = 1.25f; scaleY = 1.25f }
                .semantics(mergeDescendants = true) { contentDescription = "Progreso de la misión: $cantidad de $objetivo" },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TemporizadorBadges("$cantidad")
            Text("/", style = pirata(40), color = ColoresTF.Blanco)
            TemporizadorBadges("$objetivo")
        }
        Spacer(Modifier.weight(1f))
        if (completado) {
            BotonL(ColoresTF.Amarillo, "RECLAMAR", alTocar = alReclamar)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                BotonS(
                    ColoresTF.Amarillo, IconoBotonS.ABAJO,
                    alTocar = { haptics.impacto(EstiloImpacto.LIGERO); cantidad = (cantidad - 1).coerceAtLeast(0) },
                    escala = 1.5f, habilitado = cantidad > 0,
                )
                BotonS(
                    ColoresTF.Verde, IconoBotonS.ARRIBA,
                    alTocar = { haptics.impacto(EstiloImpacto.LIGERO); cantidad = (cantidad + 1).coerceAtMost(objetivo) },
                    escala = 1.5f,
                )
            }
            Text(
                "También puedes sumar con el botón de subir volumen",
                style = arvo(14), color = ColoresTF.Blanco.copy(alpha = 0.8f), textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        Spacer(Modifier.weight(1f))
    }
}
