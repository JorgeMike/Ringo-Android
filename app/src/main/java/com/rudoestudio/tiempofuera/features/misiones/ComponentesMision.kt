package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.ui.layout.layout
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// Piezas comunes de las pantallas de misión (M15.4, iOS 1.2).

/**
 * El acomodo de cada misión: el contenido se desliza (con desvanecido abajo si hay más) y
 * las acciones van fijas abajo, siempre a la vista. En iOS: `MisionLayout`.
 */
@Composable
internal fun MisionLayout(
    modifier: Modifier = Modifier,
    espaciado: Dp = 0.dp,
    contenido: @Composable ColumnScope.() -> Unit,
    acciones: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val desplazamiento = rememberScrollState()
            Column(
                Modifier
                    .fillMaxSize()
                    .desvanecidoInferior(desplazamiento.canScrollForward)
                    .verticalScroll(desplazamiento)
                    .heightIn(min = maxHeight),
                verticalArrangement = Arrangement.spacedBy(espaciado),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = contenido,
            )
        }
        Column(Modifier.padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, content = acciones)
    }
}

/** Un aviso de estado: título en una placa chueca de color y, abajo, el detalle. En iOS: `AvisoMision`. */
data class AvisoMision(val titulo: String, val detalle: String? = null, val color: Color) {
    companion object {
        /** En iOS: `AvisoMision.tracking(recompensasPendientes:sinUso:)`. */
        fun tracking(recompensasPendientes: Int, sinUso: Boolean = false) = when (recompensasPendientes) {
            0 -> AvisoMision(
                "¡SIGUE SUMANDO!",
                if (sinUso) "No abras tus apps de distracción para acumular tiempo" else "Continúa usando tus apps para acumular tiempo",
                ColoresTF.Amarillo,
            )
            1 -> AvisoMision("¡RECOMPENSA LISTA!", "Tienes 1 recompensa para recoger", ColoresTF.Verde)
            else -> AvisoMision("¡RECOMPENSAS LISTAS!", "Tienes $recompensasPendientes recompensas para recoger", ColoresTF.Verde)
        }

        /** Sin "acceso al uso" no se ve si abriste tus apps (solo Android). */
        val sinAccesoAlUso = AvisoMision("¡NO TE VEO!", "Dale a Tiempo Fuera el acceso al uso para contar tu tiempo", ColoresTF.Rojo)

        /** En iOS: `AvisoMision.secuencia(estado:)`. */
        fun secuencia(estado: EstadoSecuencia) = when (estado) {
            EstadoSecuencia.MOSTRANDO -> AvisoMision("¡MEMORIZA!", "Fíjate en el orden", ColoresTF.AzulNoche)
            EstadoSecuencia.TURNO -> AvisoMision("¡TU TURNO!", "Repite la secuencia", ColoresTF.Amarillo)
            EstadoSecuencia.CORRECTO -> AvisoMision("¡CAMPEÓN!", color = ColoresTF.Verde)
            EstadoSecuencia.INCORRECTO -> AvisoMision("¡UPS!", "Intenta de nuevo", ColoresTF.Rojo)
            EstadoSecuencia.TIEMPO_AGOTADO -> AvisoMision("¡TIEMPO!", "Se acabó, intenta de nuevo", ColoresTF.Rojo)
            EstadoSecuencia.COMPLETADO -> AvisoMision("¡LO LOGRASTE!", color = ColoresTF.Verde)
        }

        /** En iOS: `AvisoMision.lagartijas(estado:porTiempo:repeticiones:cuerpoVisible:)`. */
        fun lagartijas(estado: SesionLagartijas.Estado, porTiempo: Boolean, repeticiones: Int, cuerpoVisible: Boolean = true) = when (estado) {
            SesionLagartijas.Estado.VERIFICANDO_POSICION -> AvisoMision("PARA TU CELULAR", "Déjalo de pie en el piso, recargado en una pared", ColoresTF.AzulNoche)
            SesionLagartijas.Estado.POSICION_INVALIDA -> AvisoMision("¡PONLO DE PIE!", "Recárgalo en la pared para que quede derecho", ColoresTF.Rojo)
            SesionLagartijas.Estado.LISTO -> AvisoMision("¡TODO LISTO!", "Presiona comenzar y ponte frente a él, a un metro", ColoresTF.Verde)
            SesionLagartijas.Estado.EN_PROGRESO -> when {
                !cuerpoVisible -> AvisoMision("NO TE VEO", "Que se vean tus hombros y tus manos", ColoresTF.Rojo)
                porTiempo -> AvisoMision("¡TODAS LAS QUE PUEDAS!", "Baja los hombros hasta tus manos", ColoresTF.Amarillo)
                else -> AvisoMision("¡VAMOS, TÚ PUEDES!", "Baja los hombros hasta tus manos", ColoresTF.Amarillo)
            }
            SesionLagartijas.Estado.COMPLETADO ->
                if (porTiempo) AvisoMision("¡SE ACABÓ EL TIEMPO!", "Hiciste $repeticiones ${if (repeticiones == 1) "repetición" else "repeticiones"}", ColoresTF.Verde)
                else AvisoMision("¡META ALCANZADA!", color = ColoresTF.Verde)
        }
    }
}

/** Cada estado nuevo entra con un rebote. En iOS: `AvisoMisionView`. */
@Composable
internal fun AvisoMisionVista(aviso: AvisoMision, modifier: Modifier = Modifier) {
    AnimatedContent(
        aviso, modifier,
        transitionSpec = { (scaleIn(spring(0.55f), initialScale = 0.6f) + fadeIn()) togetherWith fadeOut(tween(120)) },
        contentKey = { it.titulo },
        label = "aviso",
    ) { a ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.rotate(-3f)) {
                Box(Modifier.matchParentSize().offset(5.dp, 5.dp).background(Color.Black, ParalelogramoShape(14.dp)))
                Box(Modifier.matchParentSize().background(a.color, ParalelogramoShape(14.dp)))
                TituloAviso(a.titulo, Modifier.padding(horizontal = 26.dp, vertical = 2.dp))
            }
            a.detalle?.let {
                TextoContorno(it, arvo(15), ColoresTF.Blanco, Color.Black, 1.dp, Modifier.padding(top = 8.dp), alineacion = TextAlign.Center)
            }
        }
    }
}

/**
 * El título del aviso en un renglón: si no cabe, la letra se encoge hasta el 70 % (en iOS:
 * `.lineLimit(1).minimumScaleFactor(0.7)`). El ancho se lee en el layout para no depender de
 * `BoxWithConstraints`.
 */
@Composable
private fun TituloAviso(texto: String, modifier: Modifier) {
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    var disponible by remember { mutableIntStateOf(0) }
    val natural = remember(texto) { medidor.measure(texto, pirata(30), softWrap = false, maxLines = 1).size.width }
    val margen = with(densidad) { 3.dp.roundToPx() } // contorno
    val escala = if (disponible <= 0) 1f else ((disponible - margen).toFloat() / natural).coerceIn(0.7f, 1f)
    TextoContorno(
        texto, pirata((30 * escala).toInt()), ColoresTF.Blanco, Color.Black, 1.5.dp,
        modifier.layout { medible, restricciones ->
            if (restricciones.hasBoundedWidth) disponible = restricciones.maxWidth
            val p = medible.measure(restricciones)
            layout(p.width, p.height) { p.place(0, 0) }
        },
        maxLineas = 1,
    )
}

/**
 * Salta y se balancea mientras corre el reloj; quieto si no. A 180 dp salta 14 dp, y en el
 * banner de la sesión lo justo. En iOS: `LuchadorTrotando`.
 */
@Composable
internal fun LuchadorTrotando(imagen: Int, corriendo: Boolean, altura: Dp = 150.dp, modifier: Modifier = Modifier) {
    val pasos = rememberInfiniteTransition(label = "trote")
    // Un ciclo de seno son dos pasos: 2.8 pasos por segundo, como iOS.
    val fase by pasos.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(DURACION_PASO_DOBLE_MS, easing = LinearEasing)), label = "fase")
    val salto = if (corriendo) abs(sin(fase)) else 0f
    val balanceo = if (corriendo) sin(fase) else 0f
    ImagenPixel(
        imagen, altura,
        modifier.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleY = 1f - (1f - salto) * 0.06f + salto * 0.03f
            rotationZ = (if (corriendo) 5f else 0f) + balanceo * 6f
            translationX = (balanceo * altura.value / 60).dp.toPx()
            translationY = (-salto * altura.value * 0.078f).dp.toPx()
        },
    )
}

private const val DURACION_PASO_DOBLE_MS = 714

/** La línea negra que acompaña al reloj de las misiones. En iOS: `LineaDecorativa`. */
@Composable
internal fun LineaDecorativa(espejada: Boolean) {
    Image(
        painterResource(R.drawable.linea_decor), null,
        colorFilter = ColorFilter.tint(ColoresTF.Negro),
        modifier = Modifier.graphicsLayer { scaleX = if (espejada) -1f else 1f },
    )
}

/** "7 / 15" (o solo "7" con tiempo) sobre el badge. En iOS: `ContadorLagartijasView`. */
@Composable
internal fun ContadorLagartijas(repeticiones: Int, objetivo: Int?, modifier: Modifier = Modifier) {
    val texto = objetivo?.let { "$repeticiones / $it" } ?: "$repeticiones"
    Box(
        modifier
            .defaultMinSize(192.dp, 99.dp)
            .semantics { contentDescription = "Repeticiones: $texto" },
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.badge_indicador), null, contentScale = ContentScale.FillBounds, modifier = Modifier.matchParentSize())
        TextoConSombra(
            texto, pirata(56), color = Color.Black, colorSombra = ColoresTF.Blanco,
            modifier = Modifier.padding(start = 18.dp, end = 72.dp, bottom = 12.dp).rotate(8f),
        )
    }
}

/** El badge chueco con un número grande ("1 / 3", "42%"). En iOS: `Image("BadgeIndicador")` + `ShadowedText`. */
@Composable
internal fun BadgeIndicador(texto: String, tamanoLetra: Int = 56, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.badge_indicador), null)
        TextoConSombra(texto, pirata(tamanoLetra), color = Color.Black, colorSombra = ColoresTF.Blanco, modifier = Modifier.rotate(8f).offset((-10).dp, (-10).dp))
    }
}
