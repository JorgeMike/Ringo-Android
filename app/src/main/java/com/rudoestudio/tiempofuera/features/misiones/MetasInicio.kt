package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.wrapContentWidth
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_ANDROID
import androidx.compose.foundation.shape.RoundedCornerShape
import com.rudoestudio.tiempofuera.domain.misiones.descripcionVisible
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.centrarEn
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.domain.carteleras.instruccionCorta
import com.rudoestudio.tiempofuera.domain.misiones.JugadasMinijuegoRepository
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEspeciales
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEventos
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.misiones.actividad
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.features.carteleras.CarteleraDelDiaVista
import com.rudoestudio.tiempofuera.features.carteleras.botonQueSeEncoge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)

data class EstadoMetas(
    /** Las de GPS y seguimiento automático (M16.6). */
    val accesos: List<Mision> = emptyList(),
    val minijuegos: List<Mision> = emptyList(),
    /** Partidas de hoy por minijuego; con [ObtenerMinijuegosUseCase.JUGADAS_POR_DIA] se cierra hasta mañana. */
    val jugadas: Map<Int, Int> = emptyMap(),
    /** Misión con reloj en curso: las demás quedan bloqueadas. */
    val misionEnCurso: Int? = null,
) {
    fun jugadasDe(mision: Mision): Int = jugadas[mision.id] ?: 0

    fun cerrado(mision: Mision): Boolean = jugadasDe(mision) >= ObtenerMinijuegosUseCase.JUGADAS_POR_DIA

    fun bloqueada(mision: Mision): Boolean = misionEnCurso != null && misionEnCurso != mision.id
}

/**
 * Lo fijo de Metas, alrededor de la cartelera: accesos rápidos y minijuegos. En iOS:
 * `MisionesListViewModel` y las `misionesEspeciales` de `HomeView`.
 */
@HiltViewModel
class MetasViewModel @Inject constructor(
    private val misiones: MisionRepository,
    private val obtenerMinijuegos: ObtenerMinijuegosUseCase,
    private val jugadas: JugadasMinijuegoRepository,
    private val reloj: Clock,
    eventos: MisionesEventos,
    sesiones: SesionesMision,
) : ViewModel() {
    private val datos = MutableStateFlow(EstadoMetas())

    val estado: StateFlow<EstadoMetas> = combine(datos, sesiones.sesion) { d, sesion -> d.copy(misionEnCurso = sesion?.misionId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoMetas())

    init {
        viewModelScope.launch { eventos.completadas.collect { cargar() } }
    }

    fun cargar() {
        viewModelScope.launch {
            try {
                val hoy = LocalDate.now(reloj)
                val minijuegos = obtenerMinijuegos()
                val accesos = MisionesEspeciales.ids.mapNotNull { misiones.obtenerPorId(it) }
                val partidas = minijuegos.associate { it.id to jugadas.jugadas(it.id, hoy) }
                datos.update { it.copy(accesos = accesos, minijuegos = minijuegos, jugadas = partidas) }
            } catch (e: Exception) {
                AppLogger.error(e, "MetasViewModel")
            }
        }
    }
}

/**
 * La sección Metas de Inicio (M16.3): accesos rápidos, la cartelera del día y los minijuegos. En
 * iOS: el caso `.metas` de `HomeView`.
 */
@Composable
fun MetasInicio(alAbrirMision: (Mision) -> Unit, modifier: Modifier = Modifier, viewModel: MetasViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        AccesosRapidos(estado, alAbrirMision)
        CarteleraDelDiaVista(alPelear = alAbrirMision)
        Minijuegos(estado, alAbrirMision)
    }
}

// region Accesos rápidos

/** Una fila de mosaicos celestes con el ícono de la liga que sube. En iOS: `AccesosRapidosView`. */
@Composable
private fun AccesosRapidos(estado: EstadoMetas, alAbrirMision: (Mision) -> Unit) {
    if (estado.accesos.isEmpty()) return
    Row(
        // 14 dp arriba: ahí sobresale "SE CUENTA SOLA". Todos con el alto del más alto.
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        estado.accesos.forEach { m ->
            MosaicoMisionFija(m, estado.bloqueada(m), { alAbrirMision(m) }, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/**
 * Mosaico chueco con borde azul noche y base que asoma abajo; se hunde al tocarlo. En iOS:
 * `MosaicoMisionFija` + `MosaicoMisionStyle`.
 */
@Composable
private fun MosaicoMisionFija(mision: Mision, bloqueada: Boolean, alTocar: () -> Unit, modifier: Modifier) {
    val accion = when (mision.id) {
        MisionesEspeciales.TROTE -> "CORRE 1 KM"
        MisionesEspeciales.DOMINIO_DE_PANTALLA -> "1 H SIN DISTRACCIONES"
        MisionesEspeciales.RASTREO_EDUCATIVO -> "USA APPS EDUCATIVAS"
        else -> mision.instruccionCorta.uppercase()
    }
    // Cada cuánto paga el seguimiento; el trote paga una vez.
    val unidad = when (mision.id) {
        MisionesEspeciales.DOMINIO_DE_PANTALLA -> "por hora"
        MisionesEspeciales.RASTREO_EDUCATIVO -> "c/5 min"
        else -> null
    }
    val seCuentaSola = mision.tipoMision == TipoMision.TRACKING
    val recompensa = mision.recompensaVisible
    val audio = LocalAudio.current
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val bajada by animateDpAsState(if (presionado) 4.dp else 0.dp, tween(80), label = "hundir")
    val forma = CuadrilateroIrregular.Panel
    Box(
        modifier
            .saturacion(if (bloqueada) 0f else 1f)
            .clearAndSetSemantics {
                contentDescription = "$accion. +${recompensa.puntosPoder ?: 0} de poder y +${recompensa.monedas ?: 0} de energía" +
                    unidad?.let { " $it" }.orEmpty() + if (seCuentaSola) ". Se cuenta sola" else ""
                role = Role.Button
                if (bloqueada) {
                    stateDescription = "Termina la misión en curso primero"
                    disabled()
                } else {
                    onClick(mision.descripcionVisible) { alTocar(); true }
                }
            }
            .clickable(interaccion, indication = null, enabled = !bloqueada) {
                audio.reproducir(Sonido.CLIC)
                alTocar()
            },
    ) {
        Box(Modifier.matchParentSize().offset(y = 4.dp).background(ColoresTF.AzulNoche, forma))
        Column(
            Modifier
                .fillMaxSize()
                .offset(y = bajada)
                .background(ColoresTF.Celeste, forma)
                .border(3.dp, ColoresTF.AzulNoche, forma)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Image(painterResource(iconoDivision(mision.actividad)), null, Modifier.size(32.dp))
            TextoMosaico(accion, 13, 1.5.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PagoMosaico(R.drawable.puntos_poder_icon, recompensa.puntosPoder ?: 0)
                PagoMosaico(R.drawable.moneda_icon, recompensa.monedas ?: 0)
            }
            // Con contorno: en blanco liso no se lee sobre el celeste.
            unidad?.let { TextoMosaico(it, 10, 1.dp) }
        }
        if (seCuentaSola) {
            Text(
                "SE CUENTA SOLA", style = ArvoBold.copy(fontSize = 9.sp), color = Color.Black, maxLines = 1, softWrap = false,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-10).dp)
                    .background(ColoresTF.Amarillo, remember { ParalelogramoShape(4.dp) })
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun PagoMosaico(icono: Int, valor: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icono), null, Modifier.size(16.dp))
        TextoContorno("+$valor", TextStyle(fontFamily = PirataOne, fontSize = 18.sp), ColoresTF.Blanco, Color.Black, 1.5.dp, maxLineas = 1)
    }
}

/**
 * Texto de un mosaico en dos renglones como máximo: si no cabe, la letra se encoge hasta el 65 %
 * antes de cortarse (en iOS: `.lineLimit(2).minimumScaleFactor(0.8)`). El ancho se lee en el
 * layout y no con `BoxWithConstraints`: la fila de mosaicos usa `IntrinsicSize.Min`, que no
 * admite subcomposición.
 */
@Composable
private fun TextoMosaico(texto: String, tamano: Int, grosor: Dp) {
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    var anchoDisponible by remember { mutableIntStateOf(0) }
    val escala = remember(texto, anchoDisponible) {
        val ancho = anchoDisponible - with(densidad) { (grosor * 2).roundToPx() }
        if (ancho <= 0) return@remember 1f
        listOf(1f, 0.95f, 0.9f, 0.85f, 0.8f, 0.75f, 0.7f, 0.65f).firstOrNull { e ->
            // Una palabra que no cabe se parte y suma renglones: así también se detecta.
            medidor.measure(texto, ArvoBold.copy(fontSize = (tamano * e).sp), constraints = Constraints(maxWidth = ancho)).lineCount <= 2
        } ?: 0.65f
    }
    TextoContorno(
        texto, ArvoBold.copy(fontSize = (tamano * escala).sp), ColoresTF.Blanco, Color.Black, grosor,
        Modifier
            .fillMaxWidth()
            .layout { medible, restricciones ->
                if (restricciones.hasBoundedWidth) anchoDisponible = restricciones.maxWidth
                val p = medible.measure(restricciones)
                layout(p.width, p.height) { p.place(0, 0) }
            },
        alineacion = TextAlign.Center, maxLineas = 2,
    )
}

// endregion

// region Minijuegos

/** Las fichas lado a lado, con su encabezado (en Android son tres: suma operaciones). En iOS: `MisionesListView`. */
@Composable
private fun Minijuegos(estado: EstadoMetas, alAbrirMision: (Mision) -> Unit) {
    if (estado.minijuegos.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        TextoConSombra(
            "Minijuegos", TextStyle(fontFamily = PirataOne, fontSize = 28.sp), colorSombra = Color.Black,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Text(
            "Entrena el coco en un par de minutos.", style = ArvoBold.copy(fontSize = 13.sp), color = ColoresTF.Blanco,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Row(
            // Arriba sobresale la recompensa; abajo, la sombra de las fichas.
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            estado.minijuegos.forEach { m ->
                FichaMinijuego(m, estado.jugadasDe(m), estado.cerrado(m), estado.bloqueada(m), { alAbrirMision(m) }, Modifier.weight(1f))
            }
        }
    }
}

private val ALTO_DIBUJO = 130.dp
private val ALTO_BANDA = 42.dp

/**
 * Ficha de minijuego, como un cartucho: el juego dibujado en grande con sus piezas reales y su
 * nombre en la banda amarilla. En iOS: `FichaMinijuegoView`.
 */
@Composable
private fun FichaMinijuego(mision: Mision, jugadas: Int, cerrado: Boolean, bloqueada: Boolean, alTocar: () -> Unit, modifier: Modifier) {
    val limite = ObtenerMinijuegosUseCase.JUGADAS_POR_DIA
    val atenuada = cerrado || bloqueada
    val forma = remember { ParalelogramoShape(10.dp) }
    val nombre = when (mision.tipoMision) {
        TipoMision.SECUENCIA -> "SECUENCIA"
        TipoMision.ESCENA -> "ESCENA"
        TipoMision.OPERACIONES -> "CUENTAS"
        else -> mision.titulo.uppercase()
    }
    Box(
        modifier
            .saturacion(if (atenuada) 0f else 1f)
            .clearAndSetSemantics {
                contentDescription = "${mision.titulo}. ${mision.descripcionVisible}"
                stateDescription = "$jugadas de $limite partidas hoy. Recompensa: ${mision.recompensa.puntosPoder ?: 0} puntos de poder y " +
                    "${mision.recompensa.monedas ?: 0} monedas"
                role = Role.Button
                if (atenuada) disabled() else onClick("Jugar") { alTocar(); true }
            },
    ) {
        Box(Modifier.botonQueSeEncoge(0.96f, !atenuada, alTocar).fillMaxWidth().height(ALTO_DIBUJO + ALTO_BANDA)) {
            Box(Modifier.matchParentSize().offset((-5).dp, 5.dp).background(Color.Black, forma))
            Box(Modifier.matchParentSize().clip(forma).background(ColoresTF.AzulMision)) {
                // Lo que sobra del dibujo se recorta o queda bajo la banda.
                Box(Modifier.matchParentSize().wrapContentHeight(Alignment.Top, unbounded = true), contentAlignment = Alignment.TopCenter) {
                    when (mision.tipoMision) {
                        TipoMision.SECUENCIA -> DibujoTambores()
                        TipoMision.ESCENA -> DibujoCasillero()
                        TipoMision.OPERACIONES -> DibujoCuenta()
                        else -> Image(painterResource(iconoDivision(mision.actividad)), null, Modifier.padding(top = 30.dp).size(64.dp))
                    }
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(ALTO_BANDA).background(ColoresTF.Amarillo).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    TextoQueCabe(nombre, TextStyle(fontFamily = PirataOne, fontSize = 22.sp), ColoresTF.AzulNoche, alineacion = TextAlign.Center)
                }
            }
        }
        Text(
            if (cerrado) "¡MAÑANA MÁS!" else "HOY $jugadas/$limite",
            style = ArvoBold.copy(fontSize = 10.sp), color = ColoresTF.Blanco, maxLines = 1,
            modifier = Modifier
                .offset(2.dp, 8.dp)
                .background(ColoresTF.AzulNoche, remember { ParalelogramoShape(4.dp) })
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        InsigniaRecompensa(
            mision.recompensa, atenuada,
            // Con tres fichas no cabe a lo ancho: se mide a su tamaño y se achica un poco más.
            Modifier.align(Alignment.TopEnd).wrapContentWidth(Alignment.End, unbounded = true).offset(10.dp, (-20).dp)
                .graphicsLayer { scaleX = 0.72f; scaleY = 0.72f; transformOrigin = TransformOrigin(1f, 0.5f) },
        )
    }
}

/** Los 4 tambores de la misión con el orden de una secuencia; el segundo, encendido. */
@Composable
private fun DibujoTambores() {
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TamborFicha(ColoresTF.Celeste, "1", espejado = false)
            TamborFicha(ColoresTF.Verde, "3", espejado = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TamborFicha(ColoresTF.Rojo, null, espejado = false)
            TamborFicha(ColoresTF.Amarillo, "2", espejado = true, encendido = true)
        }
    }
}

@Composable
private fun TamborFicha(color: Color, numero: String?, espejado: Boolean, encendido: Boolean = false) {
    Box(contentAlignment = Alignment.Center) {
        TamborVista(color, encendido, espejado, Modifier.width(52.dp))
        numero?.let {
            TextoContorno(it, TextStyle(fontFamily = PirataOne, fontSize = 28.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp, Modifier.offset(y = (-2).dp))
        }
    }
}

/** Una cuenta de la misión de operaciones con su placa de respuesta, como en la pantalla. */
@Composable
private fun DibujoCuenta() {
    Column(Modifier.padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextoContorno("7 × 8", TextStyle(fontFamily = PirataOne, fontSize = 30.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp)
        val forma = RoundedCornerShape(8.dp)
        Box(
            Modifier.size(64.dp, 38.dp).background(ColoresTF.AzulNoche, forma).border(2.dp, ColoresTF.Blanco, forma),
            contentAlignment = Alignment.Center,
        ) {
            Text("?", style = TextStyle(fontFamily = PirataOne, fontSize = 28.sp), color = ColoresTF.Blanco.copy(alpha = 0.5f))
        }
    }
}

/** El casillero de la misión, más alto que su espacio: la banda tapa su parte de abajo. */
@Composable
private fun DibujoCasillero() {
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().requiredHeight(176.dp)) {
        MarcoEscena(Modifier) { ancho, alto ->
            Box(Modifier.size(ancho, alto)) {
                DemoEscena.STICKERS.forEachIndexed { i, nombre ->
                    val lugar = DemoEscena.LUGARES[i]
                    // Un poco más arriba que en la misión: la banda tapa el pie del casillero.
                    Box(Modifier.centrarEn(ancho * lugar.x.toFloat(), alto * (lugar.y * 0.8).toFloat())) {
                        Sticker(AssetsIos.imagen(nombre) ?: R.drawable.sticker_1, escala = 0.22f)
                    }
                }
            }
        }
    }
}

// endregion

@Preview(widthDp = 393)
@Composable
private fun MetasPreview() = TiempoFueraTheme {
    val estado = EstadoMetas(
        accesos = MisionesEspeciales.ids.map { id -> CATALOGO_MISIONES_LIGA.first { it.id == id } },
        minijuegos = ObtenerMinijuegosUseCase.TIPOS.map { tipo -> (CATALOGO_MISIONES_DIARIAS + CATALOGO_MISIONES_ANDROID).first { it.tipoMision == tipo } },
    )
    Column(Modifier.background(ColoresTF.Celeste)) {
        AccesosRapidos(estado) {}
        Minijuegos(estado) {}
        Minijuegos(estado.copy(jugadas = estado.minijuegos.associate { it.id to 3 })) {}
    }
}
