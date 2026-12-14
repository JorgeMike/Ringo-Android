package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import java.text.NumberFormat

private fun arvoBold(tamano: Int) = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = tamano.sp)

/** Pinta [forma] de [color] detrás del contenido, recorrida [desplazamiento] (sombras "duras" de iOS). */
internal fun Modifier.formaDetras(forma: Shape, color: Color, desplazamiento: DpOffset = DpOffset.Zero) = drawBehind {
    val outline = forma.createOutline(size, layoutDirection, this)
    val dx = desplazamiento.x.toPx()
    val dy = desplazamiento.y.toPx()
    drawContext.transform.translate(dx, dy)
    drawOutline(outline, color)
    drawContext.transform.translate(-dx, -dy)
}

/**
 * Título grande en Pirata One, blanco con contorno y sombra azul noche. En iOS: `TituloGrande`
 * (EstiloEstadisticas.swift).
 */
@Composable
fun TituloGrande(texto: String, tamano: Int, modifier: Modifier = Modifier, alineacion: TextAlign? = null) {
    TextoConSombra(
        texto, TextStyle(fontFamily = PirataOne, fontSize = tamano.sp),
        modifier.semantics { heading() },
        colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(3.dp, 4.dp), grosor = 3.dp,
        alineacion = alineacion,
    )
}

/**
 * [TituloGrande] en un solo renglón: si no cabe, se encoge hasta [escalaMinima] del tamaño. En
 * iOS: `.lineLimit(1).minimumScaleFactor(…)`.
 */
@Composable
fun TituloQueCabe(
    texto: String,
    tamano: Int,
    modifier: Modifier = Modifier,
    alineacion: Alignment = Alignment.Center,
    escalaMinima: Float = 0.5f,
) {
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = alineacion) {
        val ancho = with(densidad) { maxWidth.toPx() }
        val minimo = (tamano * escalaMinima).toInt()
        val cabe = remember(texto, tamano, ancho, minimo) {
            (tamano downTo minimo).firstOrNull { t ->
                // Lo que ocupa la sombra y el contorno también cuenta.
                medidor.measure(texto, TextStyle(fontFamily = PirataOne, fontSize = t.sp), maxLines = 1).size.width <= ancho - with(densidad) { 6.dp.toPx() }
            } ?: minimo
        }
        TituloGrande(texto, cabe)
    }
}

/**
 * Etiqueta azul chueca con sombra y borde blanco. En iOS: `EtiquetaIrregular`
 * (CuadrilateroIrregular.swift).
 */
@Composable
fun EtiquetaIrregular(texto: String, modifier: Modifier = Modifier, ancho: Dp = 185.dp, alto: Dp = 35.dp) {
    val forma = CuadrilateroIrregular.Etiqueta
    Box(
        modifier
            // Mínimos y no fijos: con la letra del sistema grande, la placa crece con el texto.
            .defaultMinSize(ancho, alto)
            .formaDetras(forma, ColoresTF.AzulNoche, DpOffset(4.dp, 10.dp))
            .background(ColoresTF.Azul, forma)
            .border(2.dp, ColoresTF.Blanco, forma)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        TextoQueCabe(texto, arvoBold(18), ColoresTF.Blanco)
    }
}

/** Encabezado de sección: [EtiquetaIrregular] a la izquierda. En iOS: `EtiquetaSeccion`. */
@Composable
fun EtiquetaSeccion(texto: String, modifier: Modifier = Modifier, ancho: Dp = 150.dp) {
    Box(modifier.fillMaxWidth().padding(bottom = 8.dp).semantics { heading() }) { // la sombra asoma abajo
        EtiquetaIrregular(texto, ancho = ancho, alto = 32.dp)
    }
}

/** Fondo de franja oscura translúcida. En iOS: `.fondoFranja()`. */
fun Modifier.fondoFranja(): Modifier = background(ColoresTF.Franja, CuadrilateroIrregular.Franja)

/** Panel chueco con sombra negra asomando abajo a la izquierda. En iOS: `.fondoPanel(_:)`. */
fun Modifier.fondoPanel(color: Color = ColoresTF.AzulNoche): Modifier =
    formaDetras(CuadrilateroIrregular.Panel, Color.Black, DpOffset((-6).dp, 7.dp))
        .background(color, CuadrilateroIrregular.Panel)

private val FormaPanelIrregular = Cuadrilatero(
    arribaDerecha = DpOffset(0.dp, 12.dp),
    abajoDerecha = DpOffset((-16).dp, (-12).dp),
    abajoIzquierda = DpOffset(14.dp, 0.dp),
)

/**
 * Panel chueco con sombra azul noche y la "E" decorativa asomando en la esquina de abajo a
 * la derecha. Es el fondo de los popups y de los paneles del onboarding. En iOS:
 * `PanelIrregular` (allá es solo el fondo; aquí envuelve al [contenido]).
 */
@Composable
fun PanelIrregular(
    modifier: Modifier = Modifier,
    relleno: Color = ColoresTF.AzulTienda,
    contenido: @Composable BoxScope.() -> Unit,
) {
    Box(modifier) {
        Image(
            painterResource(R.drawable.e_irregular), null,
            Modifier.align(Alignment.BottomEnd).offset(19.dp, 30.dp).size(66.dp, 80.dp), // centrada en la esquina
            contentScale = ContentScale.FillBounds,
        )
        Box(
            Modifier
                .matchParentSize()
                .formaDetras(FormaPanelIrregular, ColoresTF.AzulNoche, DpOffset(8.dp, 9.dp))
                .background(relleno, FormaPanelIrregular)
                .border(3.dp, ColoresTF.AzulNoche, FormaPanelIrregular),
        )
        contenido()
    }
}

/**
 * Panel del onboarding: ícono, título y, si hay [info], un botón que despliega por qué se pide
 * el dato. En iOS: `PanelOnboarding`.
 */
@Composable
fun PanelOnboarding(
    titulo: String,
    modifier: Modifier = Modifier,
    @DrawableRes icono: Int? = null,
    info: String? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    var mostrarInfo by rememberSaveable { mutableStateOf(false) }
    PanelIrregular(modifier.fillMaxWidth(), relleno = ColoresTF.PanelConfiguracion) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                icono?.let { Image(painterResource(it), null, Modifier.size(36.dp)) }
                TituloQueCabe(titulo, 26, Modifier.weight(1f), Alignment.CenterStart, escalaMinima = 0.7f)
                if (info != null) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clickable(role = Role.Button) { mostrarInfo = !mostrarInfo }
                            .semantics { contentDescription = if (mostrarInfo) "Ocultar explicación" else "¿Por qué lo pedimos?" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(painterResource(R.drawable.simbolo_info), null, Modifier.size(30.dp))
                    }
                }
            }
            AnimatedVisibility(
                mostrarInfo && info != null,
                enter = scaleIn(spring(0.75f, Spring.StiffnessMediumLow), 0.9f) + fadeIn(),
                exit = scaleOut(targetScale = 0.9f) + fadeOut(),
            ) {
                Text(
                    info.orEmpty(), style = arvoBold(13), color = ColoresTF.AzulNoche,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ColoresTF.Amarillo, CuadrilateroIrregular.Etiqueta)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
            contenido()
        }
    }
}

/**
 * Fondo de la tienda: el color base y tres capas de arte encima, que entran infladas según
 * [capasVisibles]. En iOS: `FondoTienda`.
 */
@Composable
fun FondoTienda(
    modifier: Modifier = Modifier,
    capasVisibles: Int = 3,
    base: Color = ColoresTF.FondoMisiones,
    opacidadArte: Float = 0.4f,
) {
    val capas = listOf(R.drawable.fondo_tienda_capa1, R.drawable.fondo_tienda_capa2, R.drawable.fondo_tienda_capa3)
    Box(modifier.fillMaxSize().background(base)) {
        // La opacidad va sobre las tres juntas, como el grupo del SVG: donde se enciman no se oscurece.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacidadArte; compositingStrategy = CompositingStrategy.Offscreen }) {
            capas.forEachIndexed { i, capa ->
                val visible = i + 1 <= capasVisibles
                val escala by animateFloatAsState(if (visible) 1f else 0.001f, spring(0.7f, Spring.StiffnessLow), label = "capa$i")
                val alfa by animateFloatAsState(if (visible) 1f else 0f, tween(250), label = "alfa$i")
                Image(
                    painterResource(capa), null,
                    Modifier.fillMaxSize().graphicsLayer { scaleX = escala; scaleY = escala; alpha = alfa },
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/**
 * Cantidad de un recurso (monedas, sobres…) en un paralelogramo blanco con su ícono asomando
 * a la izquierda. En iOS: `ContadorRecurso`.
 */
@Composable
fun ContadorRecurso(@DrawableRes icono: Int, valor: Int, etiquetaAccesibilidad: String, modifier: Modifier = Modifier) {
    val forma = remember { ParalelogramoShape(11.dp) }
    Box(
        modifier
            .padding(start = 22.dp)
            .semantics(mergeDescendants = true) { contentDescription = etiquetaAccesibilidad },
    ) {
        Box(
            Modifier
                .defaultMinSize(74.dp, 32.dp)
                .formaDetras(forma, Color.Black.copy(alpha = 0.3f), DpOffset(0.dp, 4.dp))
                .background(ColoresTF.Blanco, forma)
                .padding(start = 30.dp, end = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextoQueCabe(NumberFormat.getIntegerInstance().format(valor), arvoBold(24), ColoresTF.Negro, escalaMinima = 0.5f)
        }
        Box(Modifier.align(Alignment.CenterStart).offset(x = (-22).dp)) {
            Image(
                painterResource(icono), null, Modifier.size(34.dp).offset(y = 3.dp),
                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.3f)),
            )
            Image(painterResource(icono), null, Modifier.size(34.dp))
        }
    }
}
