package com.rudoestudio.tiempofuera.features.ligas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.BuildConfig
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.animacionesReducidas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import com.rudoestudio.tiempofuera.domain.ligas.NivelLiga
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.ligas.TipoNivel
import com.rudoestudio.tiempofuera.domain.ligas.TramoLiga
import com.rudoestudio.tiempofuera.domain.luchadores.EstadoNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)

private fun imagenDe(luchador: Luchador?): Int =
    luchador?.let { AssetsIos.imagen(it.imagen) ?: AssetsIos.imagen(it.nombre) } ?: R.drawable.ringo

/**
 * El camino de niveles de una liga (M9.2): arriba, lo que falta para la próxima pelea; los
 * niveles de abajo hacia arriba sobre el camino, centrado en el nivel actual. Sube 1 nivel por día al
 * ganar una pelea de su actividad en la cartelera (M16.1), así que ya no tiene misiones propias. En iOS: `LigaNivelesView`.
 */
@Composable
fun LigaNivelesScreen(
    alVolver: () -> Unit,
    viewModel: LigaNivelesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refrescar() }

    Box(Modifier.fillMaxSize().background(estado.paleta.fondoOscuro)) {
        if (estado.cargando) {
            CircularProgressIndicator(color = ColoresTF.Blanco, modifier = Modifier.align(Alignment.Center))
        } else {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(Modifier.padding(start = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotonRegresar(alVolver)
                    TextoContorno(estado.liga?.nombre.orEmpty(), TextStyle(fontFamily = PirataOne, fontSize = 26.sp), ColoresTF.Blanco, Color.Black, 2.dp, Modifier.padding(start = 8.dp), maxLineas = 1)
                }
                if (BuildConfig.DEBUG) BarraPruebas(viewModel::subirNivelesDePrueba, viewModel::marcarConstanciaDePrueba, viewModel::reiniciarIntentosDePrueba)
                EncabezadoLiga(estado)
                PlanHabito(estado.intencion, estado.liga?.id ?: 1, alTocar = viewModel::editarIntencion)
                Camino(estado, Modifier.weight(1f), alCobrar = viewModel::cobrar, alPelear = viewModel::iniciarPelea)
            }
        }
    }

    // En iOS: el cartel `PresentacionPeleaView` y luego `.fullScreenCover(item: nivelBarreraActivo)` con `MinijuegoBarreraView`.
    // Encima de todo, barras del sistema y pestañas incluidas (en iOS, `fullScreenCover`).
    estado.pelea?.let { pelea ->
        DialogoPantallaCompleta(alAtras = viewModel::salirDePelea) {
        if (pelea.enCartel) {
            PresentacionPelea(pelea.luchador, pelea.rival, alSonar = viewModel::sonarCartel, alTerminar = viewModel::empezarMinijuego)
        } else {
            key(pelea.intento) {
                MinijuegoBarrera(
                    pelea.nivel, pelea.luchador, pelea.rival,
                    tipoRival = pelea.nivel.tipoLuchadorBarrera ?: pelea.rival.tipo,
                    mostrarInstrucciones = pelea.mostrarInstrucciones,
                    puedeReintentar = pelea.intentosRestantes > 0,
                    alSonar = viewModel::sonar,
                    alNoVolverAMostrar = viewModel::noVolverAMostrarInstrucciones,
                    alGanar = { viewModel.ganarBarrera(pelea.nivel) },
                    alReintentar = viewModel::reintentarPelea,
                    alPasarConConsuelo = { viewModel.pasarConConsuelo(pelea.nivel) },
                    alSalir = viewModel::salirDePelea,
                )
            }
        }
        }
    }

    IntencionHabitoPopup(
        visible = estado.editandoIntencion,
        ligaId = estado.liga?.id ?: 1,
        inicial = estado.intencion,
        alGuardar = viewModel::guardarIntencion,
        alCancelar = viewModel::cerrarIntencion,
    )
    AlertaRingo(
        visible = estado.mensajeSinIntentos != null,
        titulo = "Sin intentos por hoy",
        mensaje = recordarUltimo(estado.mensajeSinIntentos).orEmpty(),
        alCerrar = viewModel::cerrarSinIntentos,
        acciones = listOf(AccionPopup("ENTENDIDO")),
    )
    AlertaRingo(
        visible = estado.error != null,
        titulo = "Algo salió mal",
        mensaje = recordarUltimo(estado.error).orEmpty(),
        alCerrar = viewModel::limpiarError,
        acciones = listOf(AccionPopup("OK")),
    )
    AlertaRingo(
        visible = estado.avisoPase != null,
        titulo = "¡Pasaste!",
        mensaje = recordarUltimo(estado.avisoPase).orEmpty(),
        alCerrar = viewModel::cerrarAvisoPase,
        acciones = listOf(AccionPopup("¡VÁMONOS!")),
    )
}

/**
 * Tu frase ("Después de cenar, voy a leer 5 minutos.") o la invitación a elegirla; al tocarla se
 * cambia (M15.10). En iOS: la franja de `LigaNivelesView` sobre el camino.
 */
@Composable
private fun PlanHabito(intencion: IntencionHabito?, ligaId: Int, alTocar: () -> Unit) {
    val audio = LocalAudio.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
            .clickable(role = Role.Button, onClickLabel = "Cambiar cuándo y dónde haces este hábito") {
                audio.reproducir(Sonido.CLIC)
                alTocar()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (intencion != null) {
            // Igual que al elegirla en "¿Cuándo y dónde?": tu frase es lo que más destaca.
            TextoConSombra(
                "“${intencion.frase(ligaId)}”",
                TextStyle(fontFamily = PirataOne, fontSize = 22.sp),
                color = ColoresTF.Amarillo,
                colorSombra = Color.Black,
                desplazamientoSombra = DpOffset(2.dp, 3.dp),
                grosor = 2.dp,
                alineacion = TextAlign.Center,
            )
        } else {
            Text(
                "¿Cuándo y dónde lo harás? Toca para elegir",
                style = ArvoBold.copy(fontSize = 13.sp),
                color = ColoresTF.AzulNoche,
                textAlign = TextAlign.Center,
                modifier = Modifier.background(ColoresTF.Amarillo, CuadrilateroIrregular.Etiqueta).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * El nivel, la racha y la barra hacia la próxima pelea, con el rival que espera al final; abajo,
 * qué hacer hoy para subir. En iOS: `EncabezadoLiga`.
 */
@Composable
private fun EncabezadoLiga(estado: EstadoLiga) {
    val rival = estado.liga?.luchadorEstrella
    val nivel = "Nivel ${estado.progreso?.nivelActualId ?: 1}"
    val faltan = estado.nivelesParaPelea
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(84.dp).clearAndSetSemantics {
                contentDescription = "$nivel. " + when {
                    estado.completada -> "Liga completada"
                    faltan == 0 -> "Te toca pelear contra ${rival?.nombre}"
                    else -> "Faltan $faltan niveles para pelear contra ${rival?.nombre}"
                } + if (estado.rachaLiga > 0) ". Racha de la liga: ${estado.rachaLiga} ${if (estado.rachaLiga == 1) "día" else "días"}" else ""
            },
        ) {
            // La barra llega hasta medio rival: su estrella la tapa.
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth().padding(end = 64.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.padding(end = 34.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextoContorno(nivel, TextStyle(fontFamily = PirataOne, fontSize = 20.sp), ColoresTF.Blanco, Color.Black, 1.5.dp, maxLineas = 1)
                    if (estado.rachaLiga > 0) {
                        Image(painterResource(R.drawable.racha_icon), null, Modifier.size(13.dp, 18.dp))
                        Text("${estado.rachaLiga}", style = ArvoBold.copy(fontSize = 13.sp), color = ColoresTF.Blanco)
                    }
                    Spacer(Modifier.weight(1f))
                    if (!estado.completada) {
                        Text(
                            if (faltan == 0) "¡A pelear!" else "$faltan para la pelea",
                            style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.9f), maxLines = 1,
                        )
                    }
                }
                BarraPelea(estado.progresoHaciaPelea, estado.paleta.fondoScroll)
            }
            Box(Modifier.align(Alignment.CenterEnd).size(100.dp, 84.dp), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(R.drawable.estrella_rival_liga), null,
                    contentScale = ContentScale.FillBounds, colorFilter = ColorFilter.tint(estado.paleta.fondoScroll), modifier = Modifier.fillMaxSize(),
                )
                rival?.let { SpriteLuchador(it.imagen, 64.dp, Modifier.rotate(-12f)) }
            }
        }
        Text(
            estado.textoAvanceDia, style = ArvoBold.copy(fontSize = 14.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
            modifier = Modifier.background(Color.Black.copy(alpha = 0.25f), remember { ParalelogramoShape(10.dp) }).padding(horizontal = 22.dp, vertical = 6.dp),
        )
        // Si te toca barrera y aún no tienes la constancia, dice cuánto falta.
        val barreraPendiente = estado.visibles.any { estado.estado(it) == EstadoNivel.BARRERA_PENDIENTE }
        estado.textoConstancia?.takeIf { barreraPendiente }?.let {
            Text(it, style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center)
        }
    }
}

/** Lo avanzado del tramo en el color de la liga y lo que falta en gris. */
@Composable
private fun BarraPelea(progreso: Float, color: Color) {
    val avance by animateFloatAsState(progreso, spring(0.8f, 110f), label = "avance")
    Box(Modifier.fillMaxWidth().height(22.dp).clip(remember { ParalelogramoShape(12.dp) }).background(Color(0xFFD9D9D9))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(avance.coerceIn(0f, 1f)).background(color))
    }
}

/**
 * "+1", "+5" niveles, "3 días" de constancia e "Intentos" (los de hoy, de vuelta) para probar
 * (solo debug). En iOS: `TestingBarView` (sin lo de los intentos).
 */
@Composable
private fun BarraPruebas(alSubir: (Int) -> Unit, alConstancia: () -> Unit, alReiniciarIntentos: () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("🔨", style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.7f), modifier = Modifier.semantics { contentDescription = "Pruebas" })
        OutlinedButton(onClick = { alSubir(1) }) { Text("+1 nivel", color = ColoresTF.Blanco) }
        OutlinedButton(onClick = { alSubir(5) }) { Text("+5", color = ColoresTF.Blanco) }
        OutlinedButton(onClick = alConstancia) { Text("3 días", color = ColoresTF.Blanco) }
        OutlinedButton(onClick = alReiniciarIntentos) { Text("Intentos", color = ColoresTF.Blanco) }
    }
}

/**
 * Los niveles de abajo (1) hacia arriba sobre el camino. Al abrir y al avanzar se centra
 * en el nivel actual.
 */
@Composable
private fun Camino(estado: EstadoLiga, modifier: Modifier, alCobrar: (NivelLiga, Long) -> Unit, alPelear: (NivelLiga) -> Unit) {
    val desplazamiento = rememberScrollState()
    val posiciones = remember { mutableStateMapOf<Int, Pair<Float, Int>>() }
    val actual = estado.progreso?.nivelActualId
    var listo by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .background(estado.paleta.fondoScroll)
            .clipToBounds(),
    ) {
        val alto = constraints.maxHeight
        Image(painterResource(R.drawable.fondo_ligas), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().alpha(0.5f).align(Alignment.Center))
        LaunchedEffect(actual, estado.visibles.size, posiciones[actual]) {
            val (y, h) = posiciones[actual] ?: return@LaunchedEffect
            val destino = (y + h / 2f - alto / 2f).roundToInt().coerceAtLeast(0)
            if (listo) desplazamiento.animateScrollTo(destino) else desplazamiento.scrollTo(destino)
            listo = true
        }
        Column(
            Modifier
                .fillMaxWidth()
                .alpha(if (listo || posiciones.isEmpty()) 1f else 0f)
                .verticalScroll(desplazamiento)
                .heightIn(min = maxHeight)
                .padding(top = 44.dp, bottom = 16.dp)
                .drawCamino(estado.paleta.camino),
            // 28 dp entre niveles: con 12 se veían amontonados.
            verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.Bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            estado.visibles.reversed().forEach { nivel ->
                // Con llave: al avanzar cambian los niveles a la vista y la animación de cobro es de cada uno.
                key(nivel.id) { FilaNivel(
                    nivel, estado.estado(nivel), estado.luchador, estado.textoConstancia,
                    Modifier
                        .onGloballyPositioned { posiciones[nivel.id] = it.positionInParent().y to it.size.height }
                        // El adelanto del tramo siguiente se ve apagado (iOS 1.2).
                        .alpha(if (estado.enTramoCerrado(nivel)) 0.45f else 1f),
                    alCobrar = { espera -> alCobrar(nivel, espera) },
                    alPelear = { alPelear(nivel) },
                ) }
                // El cartel abre su tramo: va debajo de su primer nivel.
                estado.tramoQueAbre(nivel)?.let { tramo ->
                    CartelTramo(
                        tramo, rival = estado.liga?.luchadorEstrella?.nombre.orEmpty(), fondo = estado.paleta.fondoOscuro,
                        superado = estado.superado(tramo), cerrado = estado.cerrado(tramo),
                    )
                }
            }
        }
        // Bordes negros y la franja chueca de arriba, como en iOS.
        Box(Modifier.fillMaxHeight().width(5.dp).background(Color.Black).align(Alignment.CenterStart))
        Box(Modifier.fillMaxHeight().width(5.dp).background(Color.Black).align(Alignment.CenterEnd))
        Box(Modifier.fillMaxWidth().height(60.dp).offset(y = (-20).dp).rotate(-4f).graphicsLayer { scaleX = 1.2f }.background(Color.Black))
        Box(Modifier.fillMaxWidth().height(60.dp).offset(y = (-30).dp).rotate(-4f).graphicsLayer { scaleX = 1.2f }.background(estado.paleta.fondoOscuro))
    }
}

// El camino del SVG (lienzo 320x411.5), que se repite hacia abajo. En iOS: `CaminoShape`.
private const val CAMINO_ANCHO = 320f
private const val CAMINO_ALTO = 411.5f
private val PuntosCamino = listOf(
    183.5f to 0f, 87.5667f to 71.7401f, 245.789f to 121.151f, 246.077f to 121.241f, 319.16f to 146.258f,
    183.131f to 205.05f, 270.334f to 215.465f, 290.037f to 263.426f, 78.3688f to 291.672f, 55.1293f to 331.619f,
    270.334f to 331.619f, 183.5f to 411.5f, 134.158f to 411.5f, 200.111f to 358.148f, 0f to 358.148f,
    52.3454f to 268.172f, 243.353f to 242.681f, 241.818f to 238.945f, 78.4109f to 219.43f, 241.414f to 148.979f,
    231.052f to 145.431f, 23.6085f to 80.6501f, 134f to 0f,
)

private fun caminoPath(puntos: List<Pair<Float, Float>>, escala: Float, cerrar: Boolean) = Path().apply {
    puntos.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * escala, y * escala) else lineTo(x * escala, y * escala) }
    if (cerrar) close()
}

/** Dibuja el camino repetido detrás de los niveles. En iOS: `CaminoNivelesView`. */
private fun Modifier.drawCamino(color: Color): Modifier = drawBehind {
    val trazo = 4.dp.toPx()
    val escala = size.width / (CAMINO_ANCHO + 4)
    val altoTile = CAMINO_ALTO * escala
    val relleno = caminoPath(PuntosCamino, escala, cerrar = true)
    val derecho = caminoPath(PuntosCamino.subList(0, 12), escala, cerrar = false)
    val izquierdo = caminoPath(PuntosCamino.subList(12, PuntosCamino.size), escala, cerrar = false)
    val cantidad = ceil(size.height / altoTile).toInt() + 1
    val borde = Stroke(trazo * escala, join = StrokeJoin.Round)
    repeat(cantidad) { i -> translate(0f, i * altoTile) { drawPath(relleno, color) } }
    repeat(cantidad) { i ->
        translate(0f, i * altoTile) {
            drawPath(derecho, Color.White.copy(alpha = 0.6f), style = borde)
            drawPath(izquierdo, Color.White.copy(alpha = 0.6f), style = borde)
        }
    }
}

/** Un nivel: placa con número, experiencia y recompensa, o la pelea si es barrera. En iOS: `NivelRowView`. */
@Composable
private fun FilaNivel(
    nivel: NivelLiga,
    estado: EstadoNivel,
    luchador: Luchador?,
    /** Lo que falta de constancia para pelear; `null` si ya se puede. */
    textoConstancia: String?,
    modifier: Modifier,
    /** Recibe cuánto esperar antes del festejo, en ms. */
    alCobrar: (Long) -> Unit,
    alPelear: () -> Unit,
) {
    val cobro = remember { AnimacionCobro() }
    val alcance = rememberCoroutineScope()
    val sinAnimaciones = animacionesReducidas()
    val estadoActual by rememberUpdatedState(estado)
    val haptics = LocalHaptics.current
    val par = nivel.id % 2 == 0
    val barrera = nivel.tipo == TipoNivel.BARRERA
    val actual = estado == EstadoNivel.ACTUAL
    fun reclamar() {
        if (sinAnimaciones) {
            haptics.impacto(EstiloImpacto.MEDIO)
            alCobrar(0)
            return
        }
        alcance.launch {
            cobro.correr(
                cobrar = { alCobrar(AnimacionCobro.SACUDIDA_MS) },
                seCobro = { withTimeoutOrNull(1_000) { snapshotFlow { estadoActual }.first { it != EstadoNivel.RECOMPENSA_PENDIENTE } } != null },
                alRecibir = { haptics.impacto(EstiloImpacto.MEDIO) },
            )
        }
    }
    // El nivel actual lleva al luchador a un lado: se acerca al centro para que la placa no se salga.
    val corrimiento = when {
        barrera -> 0.dp
        par -> if (actual) (-20).dp else (-32).dp
        else -> if (actual) 20.dp else 32.dp
    }
    Box(modifier.offset(x = corrimiento)) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (!barrera) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!par && actual) ImagenPixel(imagenDe(luchador), 94.dp)
                PlacaNivel(nivel, estado, par)
                if (par && actual) ImagenPixel(imagenDe(luchador), 94.dp)
            }
        } else {
            PeleaBarrera(luchador, nivel, bloqueado = estado == EstadoNivel.BLOQUEADO, Modifier.padding(top = 4.dp))
            // Lo que da vencerla, a la vista (iOS 1.2).
            PremiosNivel(
                nivel.recompensa, recolectada = estado == EstadoNivel.RECOMPENSA_RECOLECTADA,
                Modifier.saturacion(if (estado == EstadoNivel.BLOQUEADO) 0.2f else 1f),
            )
        }
        Box(Modifier.offset(y = (-14).dp).rotate(if (par) 3f else -3f).graphicsLayer { scaleX = 0.6f; scaleY = 0.6f }) {
            when (estado) {
                EstadoNivel.BARRERA_PENDIENTE ->
                    if (textoConstancia == null) BotonL(ColoresTF.Rojo, "A PELEAR", alTocar = alPelear)
                    else BotonL(ColoresTF.Rojo, "A PELEAR", alTocar = {}, habilitado = false)
                EstadoNivel.RECOMPENSA_PENDIENTE -> BotonL(ColoresTF.Verde, "RECLAMAR", alTocar = ::reclamar, habilitado = !cobro.enCurso)
                else -> Unit
            }
        }
    }
    VueloDePremios(cobro, nivel.recompensa, imagenDe(luchador), par, Modifier.matchParentSize())
    }
}

@Composable
private fun PlacaNivel(nivel: NivelLiga, estado: EstadoNivel, par: Boolean) {
    val fondo = when {
        estado == EstadoNivel.ACTUAL && par -> R.drawable.nivel_badge_actual_par
        estado == EstadoNivel.ACTUAL -> R.drawable.nivel_badge_actual_impar
        par -> R.drawable.nivel_badge_par
        else -> R.drawable.nivel_badge_impar
    }
    val pirata = TextStyle(fontFamily = PirataOne)
    Box(Modifier.alpha(if (estado == EstadoNivel.BLOQUEADO) 0.55f else 1f), contentAlignment = Alignment.Center) {
        Image(painterResource(fondo), null)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.offset(x = if (par) (-28).dp else 28.dp, y = if (par) 6.dp else 1.dp).rotate(if (par) 6f else -6f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                TextoContorno("Nivel ${nivel.id}", pirata.copy(fontSize = if (par) 32.sp else 24.sp), ColoresTF.Blanco, Color.Black, 2.dp, maxLineas = 1)
                TextoContorno("${nivel.expRequerida.toInt()} exp", pirata.copy(fontSize = if (par) 24.sp else 32.sp), ColoresTF.Blanco, Color.Black, 2.dp, maxLineas = 1)
            }
            PremiosNivel(
                nivel.recompensa, recolectada = estado == EstadoNivel.RECOMPENSA_RECOLECTADA,
                Modifier.offset(x = if (par) 32.dp else (-46).dp, y = if (par) (-6).dp else 2.dp),
            )
        }
    }
}

/**
 * Lo que da un nivel: poder, monedas, sobres (cerrados hasta reclamarlos) y protector de racha.
 * En iOS: `PremiosNivelView` (iOS 1.2).
 */
@Composable
private fun PremiosNivel(recompensa: RecompensaNivel, recolectada: Boolean, modifier: Modifier = Modifier) {
    val partes = buildList {
        if (recompensa.puntosPoder > 0) add("${recompensa.puntosPoder} de poder")
        if (recompensa.monedas > 0) add("${recompensa.monedas} monedas")
        if (recompensa.sobres.isNotEmpty()) add(if (recompensa.sobres.size == 1) "1 sobre" else "${recompensa.sobres.size} sobres")
        if (recompensa.protectorRacha) add("protector de racha")
    }
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "Premio: " + partes.joinToString(", ") },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (recompensa.puntosPoder > 0) ValorPremio(R.drawable.puntos_poder_icon, "${recompensa.puntosPoder}")
        if (recompensa.monedas > 0) ValorPremio(R.drawable.moneda_icon, "${recompensa.monedas}")
        if (recompensa.sobres.isNotEmpty()) {
            ValorPremio(
                if (recolectada) R.drawable.sobre_abierto_icon else R.drawable.sobre_cerrado_icon,
                recompensa.sobres.size.takeIf { it > 1 }?.let { "x$it" },
            )
        }
        if (recompensa.protectorRacha) ValorPremio(R.drawable.protector_racha_icon, null)
    }
}

@Composable
private fun ValorPremio(icono: Int, texto: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icono), null, Modifier.size(28.dp))
        texto?.let { TextoContorno(it, TextStyle(fontFamily = PirataOne, fontSize = 22.sp), Color.Black, ColoresTF.Blanco, 3.dp) }
    }
}

/**
 * Abre cada tramo del camino: su nombre, sus niveles y a quién hay que vencer para pasarlo.
 * En iOS: `CartelTramoView` (iOS 1.2).
 */
@Composable
private fun CartelTramo(tramo: TramoLiga, rival: String, fondo: Color, superado: Boolean, cerrado: Boolean) {
    val forma = CuadrilateroIrregular.Franja
    val niveles = "${tramo.niveles.first}–${tramo.niveles.last}"
    Box(
        Modifier
            .padding(vertical = 8.dp)
            .rotate(-2f)
            .semantics(mergeDescendants = true) {
                heading()
                contentDescription = "${tramo.nombre}, niveles ${tramo.niveles.first} a ${tramo.niveles.last}. Vence a $rival" +
                    if (superado) ". Superado" else if (cerrado) ". Bloqueado" else ""
            },
    ) {
        Column(
            Modifier
                .widthIn(max = 320.dp)
                .saturacion(if (cerrado) 0.2f else 1f)
                .background(fondo, forma)
                .border(3.dp, Color.Black, forma)
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cerrado) Icon(Icons.Filled.Lock, null, tint = ColoresTF.Blanco, modifier = Modifier.size(18.dp))
                TextoContorno(tramo.nombre, TextStyle(fontFamily = PirataOne, fontSize = 28.sp), ColoresTF.Blanco, Color.Black, 2.dp, maxLineas = 1)
            }
            Text("Niveles $niveles · Vence a $rival", style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco, textAlign = TextAlign.Center)
        }
        if (superado) {
            Text(
                "SUPERADO",
                style = ArvoBold.copy(fontSize = 11.sp), color = ColoresTF.AzulNoche,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-10).dp)
                    .rotate(8f)
                    .background(ColoresTF.Amarillo, CuadrilateroIrregular.Etiqueta)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

/** Tu luchador contra el de la barrera, con el ícono de tipo de cada uno. En iOS: `PeleaBarreraView`. */
@Composable
private fun PeleaBarrera(luchador: Luchador?, nivel: NivelLiga, bloqueado: Boolean, modifier: Modifier) {
    val rival = nivel.luchadorBarrera
    Box(modifier.fillMaxWidth().aspectRatio(393f / 144f).saturacion(if (bloqueado) 0.1f else 1f), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.fondo_pelea), null, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxSize())
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Los íconos van hacia afuera, en espejo, lejos del "VS".
            Box(Modifier.offset(y = (-20).dp)) {
                ImagenPixel(imagenDe(luchador), 110.dp)
                luchador?.let { IconoTipo(it.tipo, Modifier.align(Alignment.BottomStart).offset((-14).dp, 6.dp)) }
            }
            TextoContorno("VS", TextStyle(fontFamily = PirataOne, fontSize = 64.sp), ColoresTF.Blanco, Color.Black, 4.dp, Modifier.rotate(8f))
            Box(Modifier.offset(y = 20.dp)) {
                ImagenPixel(imagenDe(rival), 110.dp)
                (nivel.tipoLuchadorBarrera ?: rival?.tipo)?.let { IconoTipo(it, Modifier.align(Alignment.TopEnd).offset(14.dp, (-6).dp)) }
            }
        }
    }
}

@Composable
private fun IconoTipo(tipo: TipoLuchador, modifier: Modifier) {
    Image(painterResource(tipo.icono), "Tipo ${tipo.clave}", modifier.size(46.dp))
}
