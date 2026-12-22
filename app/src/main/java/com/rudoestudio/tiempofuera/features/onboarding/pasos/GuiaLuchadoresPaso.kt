package com.rudoestudio.tiempofuera.features.onboarding.pasos

import androidx.compose.foundation.layout.wrapContentSize
import com.rudoestudio.tiempofuera.core.designsystem.componentes.formaDetras
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Cuadrilatero
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.ConLetraFija
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BarraProgresoParalelogramo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.rememberGuion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.features.ligas.PunoDemo
import com.rudoestudio.tiempofuera.features.ligas.icono
import com.rudoestudio.tiempofuera.features.onboarding.DemoGuia
import kotlin.math.PI
import kotlin.math.sin

private data class PaginaGuia(val primario: String, val secundario: String, val texto: String)

private val PaginasGuia = listOf(
    PaginaGuia(
        "Tus", "luchadores",
        "Salen de los sobres. Usa puntos de poder para subirlos de nivel; si te sale uno repetido, también se hace más fuerte.",
    ),
    PaginaGuia(
        "Los tipos", "de luchador",
        "Piedra le gana a Tijera, Tijera a Papel y Papel a Piedra. Si tu rival te gana en tipo, pelea más rápido. Versátil no pierde contra nadie.",
    ),
    PaginaGuia(
        "La cartelera", "del día",
        "Cada día escoges tus peleas: apertura, semifinal y estelar. Cada una es una misión que te da poder y energía. Gana las tres y golpea la piñata de la semana: cada golpe suelta energía y poder, y al quinto se rompe con sobres.",
    ),
    PaginaGuia(
        "Las ligas", "de pelea",
        "Cada liga es un hábito. Gana una pelea con su ícono y sube un nivel por día. Vence a su campeón y llévate los premios; algunos traen una piñata llena de sobres.",
    ),
)

/**
 * Paso 15 (solo cuentas nuevas, iOS 1.2): qué son los luchadores, sus tipos, la cartelera y las
 * ligas, en páginas cortas con una demo animada cada una. En iOS: `GuiaLuchadoresView`.
 */
@Composable
fun GuiaLuchadoresPaso(alContinuar: () -> Unit, @DrawableRes luchador: Int = R.drawable.ringo) {
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    val esUltima = pagina == PaginasGuia.lastIndex
    BoxWithConstraints(Modifier.fillMaxSize().background(ColoresTF.Celeste).clipToBounds()) {
        Image(
            painterResource(R.drawable.fondo_estrella), null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(maxWidth).height(maxHeight * 1.4f).offset(y = (-220).dp),
        )
        // En pantallas bajas se aprieta el aire y luego la demo, para que el botón siempre quepa.
        val extraLetra = 130.dp * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
        val baja = maxHeight - extraLetra < 800.dp
        val escalaDemo = ((maxHeight - extraLetra - 750.dp + ALTO_DEMO) / ALTO_DEMO).coerceIn(0.6f, 1f)
        // Cada página repite su entrada: título, demo, texto y botón.
        key(pagina) {
            val p = PaginasGuia[pagina]
            val visibles = rememberGuion(listOf(150L, 200L, 250L, 350L))
            Column(
                Modifier.fillMaxSize().padding(top = if (baja) 32.dp else 64.dp, bottom = if (baja) 20.dp else 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (baja) 12.dp else 20.dp),
            ) {
                Titulo(
                    p.primario, p.secundario,
                    Modifier
                        .entrada(EntradaLucha.SELLO, visibles >= 1)
                        .clearAndSetSemantics { contentDescription = "${p.primario} ${p.secundario}"; heading() },
                )
                Spacer(Modifier.weight(1f))
                PanelIrregular(
                    Modifier
                        .padding(horizontal = 24.dp)
                        .fillMaxWidth()
                        .entrada(EntradaLucha.POP, visibles >= 2),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(ALTO_DEMO * escalaDemo)
                            .wrapContentHeight(unbounded = true)
                            .height(ALTO_DEMO)
                            .graphicsLayer { scaleX = escalaDemo; scaleY = escalaDemo }
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ConLetraFija {
                        when (pagina) {
                            0 -> DemoLuchador(luchador)
                            1 -> DemoTipos()
                            2 -> DemoCartelera(luchador)
                            else -> DemoLiga()
                        }
                        }
                    }
                }
                TextoPaso(
                    p.texto, Modifier.padding(horizontal = 28.dp).entrada(EntradaLucha.APARECE, visibles >= 3), tamano = 17,
                )
                Spacer(Modifier.weight(1f))
                IndicadorPaginas(pagina, PaginasGuia.size)
                BotonL(
                    ColoresTF.Amarillo, if (esUltima) "¡A ELEGIR LIGA!" else "SIGUIENTE",
                    { if (esUltima) alContinuar() else pagina++ },
                    Modifier.entrada(EntradaLucha.POP, visibles >= 4),
                    habilitado = visibles >= 4,
                )
            }
        }
    }
}

private val ALTO_DEMO = 290.dp

@Composable
private fun IndicadorPaginas(pagina: Int, total: Int) {
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "Página ${pagina + 1} de $total" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(total) { i ->
            val ancho by animateDpAsState(if (i == pagina) 28.dp else 14.dp, spring(0.7f, Spring.StiffnessMedium), label = "indicador")
            Box(
                Modifier
                    .size(ancho, 10.dp)
                    .background(if (i == pagina) ColoresTF.Amarillo else ColoresTF.Blanco.copy(alpha = 0.5f), CuadrilateroIrregular.Etiqueta),
            )
        }
    }
}

// Demos: solo de vista, no reciben toques ni se leen en voz alta. Con las animaciones del
// sistema apagadas se quedan quietas en su instante más claro (en iOS: `reducirMovimiento`).

/** Segundos desde que apareció la demo, o [instanteFijo] si las animaciones están apagadas. */
@Composable
private fun rememberRelojDemo(instanteFijo: Double): Double {
    val contexto = LocalContext.current
    val quieta = remember { Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    var t by remember { mutableDoubleStateOf(instanteFijo) }
    if (!quieta) {
        LaunchedEffect(Unit) {
            val inicio = withFrameNanos { it }
            while (true) withFrameNanos { t = (it - inicio) / 1e9 }
        }
    }
    return t
}

@Composable
private fun TextoPirata(texto: String, tamano: Int, relleno: androidx.compose.ui.graphics.Color = ColoresTF.Blanco, grosor: Int = 2, modifier: Modifier = Modifier) {
    TextoContorno(texto, pirata(tamano), relleno, androidx.compose.ui.graphics.Color.Black, grosor.dp, modifier)
}

@Composable
private fun Icono(@DrawableRes imagen: Int, tamano: Int, modifier: Modifier = Modifier) {
    Image(painterResource(imagen), null, modifier.size(tamano.dp))
}

/** Sale del sobre y sube de nivel con puntos de poder. En iOS: `DemoLuchadorView`. */
@Composable
private fun DemoLuchador(@DrawableRes luchador: Int) {
    val t = rememberRelojDemo(DemoGuia.INSTANTE_LUCHADOR)
    val f = DemoGuia.luchador(t)
    Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.height(140.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                painterResource(R.drawable.sobre_cerrado_icon), null,
                Modifier
                    .height(120.dp)
                    .rotate((sin(t * 30) * 5).toFloat())
                    .graphicsLayer { alpha = if (f.sobreVisible) 1f else 0f },
            )
            ImagenPixel(luchador, 130.dp, Modifier.graphicsLayer { scaleX = f.luchadorEscala.toFloat(); scaleY = f.luchadorEscala.toFloat() })
            androidx.compose.animation.AnimatedVisibility(
                f.sello,
                Modifier.offset(70.dp, (-50).dp).rotate(-8f),
                enter = scaleIn(spring(0.5f, Spring.StiffnessMedium), 2.4f) + fadeIn(),
                exit = fadeOut(),
            ) { TextoPirata("¡NIVEL ${f.nivel}!", 40, ColoresTF.Amarillo, 3) }
        }
        Box(contentAlignment = Alignment.CenterEnd) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextoPirata("Nv. ${f.nivel}", 26)
                BarraProgresoParalelogramo(f.progreso.toFloat(), ColoresTF.Amarillo, Modifier.size(150.dp, 18.dp))
                Icono(R.drawable.puntos_poder_icon, 30)
            }
            // El punto de poder sale del ícono y viaja hacia la barra.
            f.vuelo?.let { vuelo ->
                Icono(
                    R.drawable.puntos_poder_icon, 30,
                    Modifier
                        .offset((-110 * vuelo).dp, (-40 * sin(vuelo * PI)).dp)
                        .graphicsLayer { scaleX = (1 - 0.4 * vuelo).toFloat(); scaleY = scaleX },
                )
            }
        }
    }
}

/** Cada tipo le gana al que sigue. En iOS: `DemoTiposView`. */
@Composable
private fun DemoTipos() {
    val t = rememberRelojDemo(DemoGuia.INSTANTE_TIPOS)
    val f = DemoGuia.tipos(t)
    Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        AnimatedContent(
            f.indice,
            Modifier.height(120.dp),
            transitionSpec = { (scaleIn(spring(0.7f, Spring.StiffnessMediumLow), 0.6f) + fadeIn()) togetherWith fadeOut() },
            label = "enfrentamiento",
        ) { indice ->
            val (gana, pierde) = DemoGuia.enfrentamientos[indice]
            // El golpe es del enfrentamiento en pantalla; el que sale ya no se mueve.
            val golpe = if (indice == f.indice) f.golpe else 1.0
            val arco = sin(golpe * PI)
            Row(Modifier.height(120.dp), horizontalArrangement = Arrangement.spacedBy(34.dp), verticalAlignment = Alignment.CenterVertically) {
                Icono(
                    gana.icono, 96,
                    Modifier.graphicsLayer {
                        translationX = (20 * arco).toFloat() * density
                        scaleX = (1 + 0.15 * arco).toFloat(); scaleY = scaleX
                    },
                )
                Icono(
                    pierde.icono, 96,
                    Modifier
                        .saturacion((1 - golpe).toFloat())
                        .graphicsLayer {
                            rotationZ = (35 * golpe).toFloat()
                            translationX = (30 * golpe).toFloat() * density
                            translationY = (20 * golpe).toFloat() * density
                            alpha = (1 - 0.5 * golpe).toFloat()
                        },
                )
            }
        }
        // El ciclo completo, con el enfrentamiento actual resaltado.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(TipoLuchador.PIEDRA, TipoLuchador.TIJERA, TipoLuchador.PAPEL, TipoLuchador.PIEDRA).forEachIndexed { i, tipo ->
                if (i > 0) Icono(R.drawable.derecha, 16, Modifier.graphicsLayer { alpha = if (i - 1 == f.indice) 1f else 0.4f })
                Icono(tipo.icono, 40, Modifier.graphicsLayer { alpha = if (i == f.indice || i == f.indice + 1) 1f else 0.4f })
            }
        }
    }
}

/** Apertura → semifinal → estelar → golpe a la piñata (M16.12). En iOS: `DemoCarteleraView`. */
@Composable
private fun DemoCartelera(@DrawableRes luchador: Int) {
    val t = rememberRelojDemo(DemoGuia.INSTANTE_CARTELERA)
    val f = DemoGuia.cartelera(t)
    val completa = f.ronda == DemoGuia.pasosCartelera.size
    Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DemoGuia.pasosCartelera.forEachIndexed { indice, paso ->
                val color = when {
                    indice < f.ronda -> ColoresTF.Verde
                    indice == f.ronda -> ColoresTF.Naranja
                    else -> ColoresTF.AzulNoche.copy(alpha = 0.6f)
                }
                Box(
                    Modifier.weight(1f).heightIn(min = 22.dp).background(color, remember { ParalelogramoShape(5.dp) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(paso, style = arvo(10), color = ColoresTF.Blanco, maxLines = 1, softWrap = false)
                }
            }
            Image(
                painterResource(R.drawable.sobre_cerrado_icon), null,
                Modifier.size(22.dp, 30.dp).saturacion(if (completa) 1f else 0f),
            )
        }
        AnimatedContent(
            f.ronda,
            Modifier.height(150.dp).fillMaxWidth(),
            contentAlignment = Alignment.Center,
            transitionSpec = { (scaleIn(spring(0.6f, Spring.StiffnessMediumLow), 0.8f) + fadeIn()) togetherWith fadeOut() },
            label = "cartelera",
        ) { ronda ->
            // El golpe es de la pelea en pantalla; la que sale ya no se mueve.
            val actual = if (ronda == f.ronda) f else DemoGuia.Cartelera(ronda = ronda, golpe = 1.0, pinata = 1.0)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (ronda < DemoGuia.pasosCartelera.size) CartelDemo(luchador, actual) else GolpePinataDemo(actual)
            }
        }
    }
}

private val FormaCartelDemo = Cuadrilatero(arribaIzquierda = DpOffset(6.dp, 0.dp), abajoDerecha = DpOffset((-6).dp, 0.dp))

/** Una pelea de la cartelera: tu luchador contra el rival de esa ronda. */
@Composable
private fun CartelDemo(@DrawableRes luchador: Int, f: DemoGuia.Cartelera) {
    Box(Modifier.wrapContentSize()) {
        Row(
            Modifier
                .formaDetras(FormaCartelDemo, ColoresTF.AzulNoche, DpOffset((-6).dp, 6.dp))
                .background(ColoresTF.AzulMision, FormaCartelDemo)
                .border(3.dp, Color.Black, FormaCartelDemo)
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ImagenPixel(luchador, 70.dp)
            TextoContorno("VS", pirata(28), ColoresTF.Amarillo, Color.Black, 4.dp)
            ImagenPixel(
                AssetsIos.imagen(DemoGuia.rivalesCartelera[f.ronda]) ?: R.drawable.el_dummy, 70.dp,
                Modifier
                    .saturacion((1 - f.golpe).toFloat())
                    .graphicsLayer {
                        scaleX = -1f
                        rotationZ = (-35 * f.golpe).toFloat()
                        translationX = (30 * f.golpe).toFloat() * density
                        translationY = (16 * f.golpe).toFloat() * density
                        alpha = (1 - 0.5 * f.golpe).toFloat()
                    },
            )
        }
        PunoDemo(
            f.acercamientoPuno, f.presionando,
            Modifier.align(Alignment.BottomEnd).offset(18.dp, 26.dp).graphicsLayer { scaleX = 0.6f; scaleY = 0.6f },
        )
    }
}

@Composable
private fun GolpePinataDemo(f: DemoGuia.Cartelera) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ImagenPixel(
            R.drawable.pinata, 100.dp,
            Modifier.graphicsLayer {
                val arco = sin(f.pinata * PI).toFloat()
                rotationZ = -14f * arco
                scaleX = 1 + 0.12f * arco; scaleY = scaleX
            },
        )
        TextoPirata("+1 GOLPE", 30, ColoresTF.Amarillo, modifier = Modifier.graphicsLayer { alpha = f.pinata.toFloat() })
    }
}

/** Pelea del día → +1 nivel → piñata. En iOS: `DemoLigaView`. */
@Composable
private fun DemoLiga() {
    val t = rememberRelojDemo(DemoGuia.INSTANTE_LIGA)
    val f = DemoGuia.liga(t)
    Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimatedContent(
                f.nivel,
                transitionSpec = { (scaleIn(spring(0.5f, Spring.StiffnessMedium), 1.8f) + fadeIn()) togetherWith fadeOut() },
                label = "nivel",
            ) { TextoPirata("Nivel $it", 26) }
            BarraProgresoParalelogramo(f.progreso.toFloat(), ColoresTF.Verde, Modifier.size(150.dp, 18.dp))
        }
        AnimatedContent(
            f.pinataVisible,
            Modifier.height(170.dp).fillMaxWidth(),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                if (targetState) (slideInVertically { -it } + fadeIn()) togetherWith fadeOut()
                else (scaleIn() + fadeIn()) togetherWith fadeOut()
            },
            label = "pinata",
        ) { pinata -> if (pinata) PinataDemo(f) else MisionLiga(f) }
    }
}

@Composable
private fun MisionLiga(f: DemoGuia.Liga) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(contentAlignment = Alignment.Center) {
            BotonL(ColoresTF.Verde, "PELEA DEL DÍA", {}, Modifier.graphicsLayer { scaleX = 0.7f; scaleY = 0.7f }, hundido = f.presionando)
            // El ícono de la liga: la pelea que lo lleva es la que la sube.
            Icono(R.drawable.lectura_icon, 44, Modifier.align(Alignment.TopStart).offset(28.dp, (-24).dp).rotate(-8f))
            f.nivelFlotando?.let { flotando ->
                TextoPirata(
                    "+1 NIVEL", 30, ColoresTF.Amarillo,
                    modifier = Modifier.align(Alignment.TopCenter).graphicsLayer {
                        translationY = (-20 - 50 * flotando).toFloat() * density
                        alpha = (1 - flotando).toFloat()
                    },
                )
            }
            PunoDemo(
                f.acercamientoPuno, f.presionando,
                Modifier.align(Alignment.CenterEnd).offset((-10).dp, 20.dp).graphicsLayer { scaleX = 0.7f; scaleY = 0.7f },
            )
        }
    }
}

@Composable
private fun PinataDemo(f: DemoGuia.Liga) {
    val rebote by androidx.compose.animation.core.animateFloatAsState(
        (1 + 0.07 * f.golpes).toFloat(), spring(0.4f, Spring.StiffnessMediumLow), label = "golpes",
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ImagenPixel(
            R.drawable.pinata, 150.dp,
            Modifier.graphicsLayer {
                rotationZ = if (f.golpes % 2 == 0) -8f else 8f
                val escala = rebote * (1 + 0.25 * f.estallido).toFloat()
                scaleX = escala; scaleY = escala
                alpha = (1 - f.estallido).toFloat()
            },
        )
        // Al romperse suelta varios sobres.
        repeat(3) { i ->
            Image(
                painterResource(R.drawable.sobre_cerrado_icon), null,
                Modifier
                    .height(70.dp)
                    .graphicsLayer {
                        rotationZ = (i - 1) * 15f
                        translationX = ((i - 1) * 80 * f.estallido).toFloat() * density
                        translationY = (-10 * f.estallido).toFloat() * density
                        scaleX = f.estallido.toFloat(); scaleY = scaleX
                        alpha = f.estallido.toFloat()
                    },
            )
        }
    }
}

@Preview(heightDp = 860)
@Composable
private fun GuiaLuchadoresPreview() = TiempoFueraTheme { GuiaLuchadoresPaso({}) }
