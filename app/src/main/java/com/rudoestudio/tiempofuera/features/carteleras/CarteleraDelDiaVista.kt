package com.rudoestudio.tiempofuera.features.carteleras

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.animacionesReducidas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.carteleras.CartelPelea
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDia
import com.rudoestudio.tiempofuera.domain.carteleras.PeleaResuelta
import com.rudoestudio.tiempofuera.domain.carteleras.ReglasCartelera
import com.rudoestudio.tiempofuera.domain.carteleras.RolPelea
import com.rudoestudio.tiempofuera.domain.carteleras.instruccionCorta
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.features.ligas.SpriteLuchador
import com.rudoestudio.tiempofuera.features.misiones.iconoDivision
import com.rudoestudio.tiempofuera.features.recompensas.EstrellaDecorativa
import java.time.format.TextStyle as EstiloFecha
import java.time.temporal.WeekFields
import java.util.Locale

private val Tinta = ColoresTF.AzulNoche

/** Oscuro a propósito: el blanco encima pasa AA. */
private val RojoEstelar = Color(0xFFC62828)

/** La piñata en `AssetsIos`; con sus ojos en `OjosLuchador`. */
internal const val IMAGEN_PINATA = "piñata"

/** Cuándo cuelga una piñata nueva: "domingo" en México, "lunes" en otras regiones (iOS siempre dice "el lunes"). */
internal fun diaDePinataNueva(): String =
    WeekFields.of(Locale.getDefault()).firstDayOfWeek.getDisplayName(EstiloFecha.FULL, Locale.forLanguageTag("es-MX"))

private fun arvo(tamano: Int, cursiva: Boolean = false) = TextStyle(
    fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = tamano.sp, fontStyle = if (cursiva) FontStyle.Italic else FontStyle.Normal,
)

private fun pirata(tamano: Int) = TextStyle(fontFamily = PirataOne, fontSize = tamano.sp)

// Colores de cada nivel, compartidos entre el cartel y su tramo en el camino.
private val RolPelea.colorClaro: Color
    get() = when (this) {
        RolPelea.APERTURA -> Color(0xFF1D4B73)
        RolPelea.SEMIFINAL -> Color(0xFFB0246F)
        RolPelea.ESTELAR -> ColoresTF.Naranja
    }

private val RolPelea.colorOscuro: Color
    get() = when (this) {
        RolPelea.APERTURA -> Color(0xFF102C4A)
        RolPelea.SEMIFINAL -> Color(0xFF7E1650)
        RolPelea.ESTELAR -> ColoresTF.NaranjaObscuro
    }

/** Se hunde un poco al presionarlo, como las tarjetas de la tienda. En iOS: `CartelButtonStyle`. */
internal fun Modifier.botonQueSeEncoge(escala: Float, habilitado: Boolean = true, alTocar: () -> Unit): Modifier = composed {
    val audio = LocalAudio.current
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val actual by animateFloatAsState(if (presionado) escala else 1f, spring(0.6f, 600f), label = "encoger")
    graphicsLayer {
        scaleX = actual
        scaleY = actual
    }.clickable(interaccion, indication = null, enabled = habilitado, role = Role.Button) {
        audio.reproducir(Sonido.CLIC)
        alTocar()
    }
}

/**
 * Arriba de Metas: la función del día se pelea por niveles. Cada nivel ofrece 3 carteles; ganar
 * cualquiera desbloquea los del siguiente, y ganar la estelar da un golpe a la piñata de la
 * semana (M16.3). En iOS: `CarteleraDelDiaView`.
 */
@Composable
fun CarteleraDelDiaVista(alPelear: (Mision) -> Unit, modifier: Modifier = Modifier, viewModel: CarteleraViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }
    Box(modifier.fillMaxWidth()) {
        val cartelera = estado.cartelera
        val error = estado.error
        if (cartelera != null) {
            ContenidoCartelera(cartelera, estado.luchador, estado.misionEnCurso, viewModel::abrirPinata) { alPelear(it.mision) }
        } else if (error != null) {
            Text(error, style = arvo(14), color = ColoresTF.Blanco, modifier = Modifier.padding(horizontal = 24.dp))
        }
    }
}

/**
 * El aviso de la piñata siempre arriba, el camino de la función y, mientras no se gane la estelar,
 * los carteles del nivel en juego.
 */
@Composable
private fun ContenidoCartelera(
    estado: CarteleraDelDia,
    luchador: Luchador?,
    misionEnCurso: Int?,
    alAbrirPinata: () -> Unit,
    alPelear: (PeleaResuelta) -> Unit,
) {
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 8 dp arriba: la cuerda de la piñata sube por encima de la banda.
        TarjetaPremioFuncion(estado, alAbrirPinata, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
        CaminoFuncion(estado, Modifier.padding(horizontal = 24.dp))
        if (!estado.completada) {
            // Al pasar de nivel la fila vuelve al primer cartel.
            key(estado.ronda) {
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        // Abajo sobresalen la división y la recompensa.
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    estado.opciones.forEach { pelea ->
                        key(pelea.id) {
                            CartelEnfrentamiento(
                                pelea, luchador,
                                otraEnCurso = misionEnCurso != null && misionEnCurso != pelea.mision.id,
                                alPelear = { alPelear(pelea) },
                            )
                        }
                    }
                }
            }
        }
    }
}

// region Cartel

private val ANCHO_CARTEL = 236.dp
private val ALTO_CARTEL = 340.dp

/**
 * Cartel de función de lucha libre: banda con el nivel, título, cara a cara, la regla de la lucha,
 * la división que sube (abajo a la izquierda) y la recompensa (abajo a la derecha). Si el rival es
 * de un tipo que le gana al luchador del usuario, queda bloqueado. En iOS: `CartelEnfrentamiento`.
 */
@Composable
private fun CartelEnfrentamiento(pelea: PeleaResuelta, luchador: Luchador?, otraEnCurso: Boolean, alPelear: () -> Unit) {
    val rol = pelea.cartel.rol
    val recompensa = pelea.mision.recompensaVisible
    val acento = if (rol == RolPelea.ESTELAR) RojoEstelar else ColoresTF.Amarillo
    val textoAcento = if (rol == RolPelea.ESTELAR) Color.White else Tinta
    val habilitado = !pelea.enDesventaja && !otraEnCurso
    // El cartel es de tamaño fijo, como un impreso: su letra no crece con la del sistema.
    val densidad = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidad.density, densidad.fontScale.coerceAtMost(1f))) {
        Box(
            Modifier
                .saturacion(if (otraEnCurso) 0f else 1f)
                .clearAndSetSemantics {
                    contentDescription = "${rol.titulo}: ${pelea.cartel.titulo}. ${luchador?.nombre ?: "Tu luchador"} contra ${pelea.rival.nombre}. " +
                        "${pelea.mision.instruccionCorta}. Recompensa: ${recompensa.puntosPoder ?: 0} de poder y ${recompensa.monedas ?: 0} de energía" +
                        pelea.ligaNombre?.let { ". Sube $it" }.orEmpty()
                    role = Role.Button
                    if (pelea.enDesventaja) stateDescription = "En desventaja de tipo: cambia de luchador para pelearla"
                    if (habilitado) onClick("Pelear") { alPelear(); true } else disabled()
                },
        ) {
            Column(
                Modifier
                    .botonQueSeEncoge(0.95f, habilitado, alPelear)
                    .size(ANCHO_CARTEL, ALTO_CARTEL)
                    // Sombra sólida, desplazada abajo a la izquierda.
                    .drawBehind { drawRect(Color.Black, Offset(-9.dp.toPx(), 9.dp.toPx())) }
                    .clipToBounds(),
            ) {
                Box(Modifier.fillMaxSize()) {
                    FondoCartel(rol)
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "★ LUCHA ${if (rol == RolPelea.APERTURA) "DE APERTURA" else rol.titulo.uppercase()} ★",
                            style = arvo(13, cursiva = true), color = textoAcento, maxLines = 1, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().background(acento).padding(vertical = 8.dp),
                        )
                        TextoContornoQueCabe(
                            pelea.cartel.titulo.uppercase(), pirata(34), ColoresTF.Blanco, Tinta, 3.dp,
                            Modifier.padding(top = 10.dp).fillMaxWidth().padding(horizontal = 14.dp).height(96.dp),
                        )
                        Box(contentAlignment = Alignment.Center) {
                            CaraACara(luchador?.imagen ?: "Ringo", pelea.rival.imagen)
                            if (pelea.enDesventaja) SelloDesventaja()
                        }
                        Spacer(Modifier.weight(1f))
                        Regla(pelea.mision.instruccionCorta, acento, textoAcento)
                    }
                }
            }
            // El ícono de la división que sube al ganar, igual al de su tarjeta en Ligas.
            if (pelea.mision.division != null && pelea.ligaNombre != null) {
                Image(
                    painterResource(iconoDivision(pelea.mision.division)), null,
                    Modifier.align(Alignment.BottomStart).offset(2.dp, 30.dp).size(60.dp),
                )
            }
            Row(
                Modifier.align(Alignment.BottomEnd).offset((-2).dp, 48.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom,
            ) {
                RecompensaCartel(R.drawable.puntos_poder_icon, recompensa.puntosPoder ?: 0, -6f)
                RecompensaCartel(R.drawable.moneda_icon, recompensa.monedas ?: 0, 6f)
            }
        }
    }
}

/** Como el fondo de los sobres: la estrella contorno y el marco con hueco de estrella, en el tono oscuro. */
@Composable
private fun FondoCartel(rol: RolPelea) {
    if (rol == RolPelea.ESTELAR) {
        Image(painterResource(R.drawable.cartel_estelar_fondo), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    } else {
        Box(Modifier.fillMaxSize().background(rol.colorClaro)) {
            EstrellaDecorativa(R.drawable.estrella_ifondo, 300.dp, rol.colorOscuro, yFactor = 0.46f)
            EstrellaDecorativa(R.drawable.estrella_i2_fondo, 780.dp, rol.colorOscuro, yFactor = 0.38f)
        }
    }
}

@Composable
private fun CaraACara(izquierda: String, derecha: String) {
    Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy((-10).dp), verticalAlignment = Alignment.CenterVertically) {
        Peleador(izquierda)
        Image(painterResource(R.drawable.vscartel), null, Modifier.zIndex(1f).padding(top = 30.dp).size(48.dp, 54.dp))
        Peleador(derecha)
    }
}

/** Con una sombra suave a los pies para que no se pierda con el fondo del cartel. */
@Composable
private fun Peleador(imagen: String) {
    Box(
        Modifier.drawBehind {
            val centro = Offset(size.width / 2, size.height / 2 + 6.dp.toPx())
            drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), centro, size.width / 2), size.width / 2, centro)
        },
    ) { SpriteLuchador(imagen, 104.dp) }
}

@Composable
private fun RecompensaCartel(icono: Int, valor: Int, giro: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-12).dp)) {
        Image(painterResource(icono), null, Modifier.size(40.dp).rotate(giro))
        TextoContorno("$valor", arvo(28), ColoresTF.Blanco, Tinta, 2.dp)
    }
}

/** Sello cruzado sobre el cara a cara: su tipo le gana al tuyo. */
@Composable
private fun SelloDesventaja() {
    val forma = remember { ParalelogramoShape(8.dp) }
    Column(
        Modifier.rotate(-10f).background(ColoresTF.Rojo, forma).border(2.5.dp, Color.Black, forma).padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("¡EN DESVENTAJA!", style = arvo(14), color = ColoresTF.Blanco)
        Text("Cambia de luchador", style = arvo(10), color = ColoresTF.Blanco)
    }
}

/** La regla de la lucha, como el "A 2 de 3 caídas" de los carteles: aquí, lo que hay que hacer. */
@Composable
private fun Regla(instruccion: String, acento: Color, textoAcento: Color) {
    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TextoContorno("A UNA CAÍDA:", arvo(13, cursiva = true), ColoresTF.Blanco, Tinta, 2.dp)
        // Texto liso sobre la banda: el contorno sobre amarillo bajaba la legibilidad.
        Box(
            Modifier.fillMaxWidth().height(32.dp).background(acento, remember { ParalelogramoShape(10.dp) }).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextoQueCabe(
                instruccion.uppercase(), arvo(16, cursiva = true), textoAcento, Modifier.fillMaxWidth(),
                escalaMinima = 0.55f, alineacion = TextAlign.Center,
            )
        }
    }
}

/** Texto con contorno en dos renglones como máximo: si no cabe, la letra se encoge hasta el 60 %. */
@Composable
private fun TextoContornoQueCabe(texto: String, estilo: TextStyle, relleno: Color, contorno: Color, grosor: Dp, modifier: Modifier) {
    val medidor = rememberTextMeasurer()
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val borde = with(LocalDensity.current) { (grosor * 2).roundToPx() }
        val ancho = (constraints.maxWidth - borde).coerceAtLeast(1)
        val alto = constraints.maxHeight
        val ajustado = remember(texto, estilo, ancho, alto) {
            listOf(1f, 0.9f, 0.8f, 0.7f, 0.6f).map { estilo.copy(fontSize = estilo.fontSize * it) }.let { estilos ->
                estilos.firstOrNull { e ->
                    val medida = medidor.measure(texto, e, constraints = Constraints(maxWidth = ancho))
                    medida.lineCount <= 2 && medida.size.height <= alto && texto.split(' ').all { medidor.measure(it, e).size.width <= ancho }
                } ?: estilos.last()
            }
        }
        TextoContorno(texto, ajustado, relleno, contorno, grosor, alineacion = TextAlign.Center, maxLineas = 2)
    }
}

// endregion

// region Camino de la función

/**
 * Apertura → Semifinal → Estelar → piñata, como una barra en tramos: cada uno con el color de su
 * cartel y encima el rival noqueado; el nivel en juego va en amarillo con el VS. En iOS: `CaminoFuncion`.
 */
@Composable
private fun CaminoFuncion(estado: CarteleraDelDia, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        RolPelea.entries.forEach { rol ->
            val ganada = estado.ganadas.getOrNull(rol.ordinal)
            val actual = estado.ronda == rol
            Tramo(
                etiqueta = rol.titulo.uppercase(),
                colorEtiqueta = if (actual) ColoresTF.Amarillo else ColoresTF.Blanco.copy(alpha = if (ganada != null) 1f else 0.55f),
                relleno = when {
                    ganada != null -> rol.colorClaro
                    actual -> rol.colorClaro.copy(alpha = 0.45f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                borde = if (actual) ColoresTF.Amarillo else Tinta,
                grosor = if (actual) 3.dp else 2.dp,
                descripcion = "${rol.titulo}: " + when {
                    ganada != null -> "ganada contra ${ganada.rival.nombre}"
                    actual -> "en juego"
                    else -> "bloqueada"
                },
                modifier = Modifier.weight(1f),
            ) {
                when {
                    ganada != null -> SpriteLuchador(ganada.rival.imagen, 44.dp, herido = true)
                    actual -> Image(painterResource(R.drawable.vscartel), null, Modifier.size(26.dp, 30.dp))
                    else -> TextoContorno("?", pirata(30), ColoresTF.Blanco.copy(alpha = 0.45f), Tinta, 1.dp)
                }
            }
        }
        val completada = estado.completada
        Tramo(
            etiqueta = "GOLPE",
            colorEtiqueta = ColoresTF.Blanco.copy(alpha = if (completada) 1f else 0.55f),
            relleno = if (completada) ColoresTF.Amarillo else Color.White.copy(alpha = 0.12f),
            borde = Tinta, grosor = 2.dp,
            descripcion = if (completada) "Golpe a la piñata ganado" else "Golpe a la piñata al ganar la estelar",
            modifier = Modifier.width(60.dp),
        ) {
            // Ya golpeada hoy: con taches, como los rivales vencidos, pero sin teñirla.
            SpriteLuchador(
                IMAGEN_PINATA, 46.dp, herido = estado.premioCobrado, caraRoja = false,
                modifier = Modifier.alpha(if (completada) 1f else 0.7f).saturacion(if (completada) 1f else 0.15f),
            )
        }
    }
}

@Composable
private fun Tramo(
    etiqueta: String,
    colorEtiqueta: Color,
    relleno: Color,
    borde: Color,
    grosor: Dp,
    descripcion: String,
    modifier: Modifier,
    figura: @Composable () -> Unit,
) {
    val forma = remember { ParalelogramoShape(8.dp) }
    Column(modifier.clearAndSetSemantics { contentDescription = descripcion }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(46.dp).zIndex(1f), contentAlignment = Alignment.Center) { figura() }
        Box(Modifier.offset(y = (-8).dp).fillMaxWidth().height(14.dp).background(relleno, forma).border(grosor, borde, forma))
        TextoQueCabe(etiqueta, arvo(10), colorEtiqueta, Modifier.offset(y = (-2).dp).fillMaxWidth(), alineacion = TextAlign.Center)
    }
}

// endregion

// region Premio de la función

/**
 * Aviso fijo arriba de la cartelera: banda amarilla con estrellas y la piñata colgando. Dice qué
 * falta para el golpe de hoy, si ya se ganó, si ya se dio o si la piñata ya se rompió (entonces
 * solo queda su cuerda). En iOS: `TarjetaPremioFuncion`.
 */
@Composable
private fun TarjetaPremioFuncion(estado: CarteleraDelDia, alAbrir: () -> Unit, modifier: Modifier) {
    val disponible = estado.premioDisponible
    val rota = estado.pinataRota && !disponible
    val titulo = when {
        disponible -> "¡GANASTE LA FUNCIÓN!"
        rota -> "¡PIÑATA ROTA!"
        estado.premioCobrado -> "¡YA LE PEGASTE HOY!"
        else -> "PIÑATA DE LA SEMANA"
    }
    val detalle = when {
        disponible -> "Ve a darle tu golpe y llévate el botín."
        rota -> "Ya soltó sus sobres. El ${diaDePinataNueva()} cuelga otra."
        estado.premioCobrado -> "Vuelve mañana: gana la función y dale otro golpe."
        estado.ronda == RolPelea.SEMIFINAL -> "Ganaste la apertura. Te faltan 2 luchas para darle un golpe."
        estado.ronda == RolPelea.ESTELAR -> "¡Solo falta la estelar para darle un golpe!"
        else -> "Gana las 3 luchas de hoy para darle un golpe."
    }
    val forma = remember { ParalelogramoShape(12.dp) }
    Box(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = titulo
            stateDescription = "$detalle ${estado.golpesPinata} de ${ReglasCartelera.GOLPES_PINATA} golpes"
            role = Role.Button
            onClick("Abrir la piñata de la semana") { alAbrir(); true }
        },
    ) {
        Box(Modifier.botonQueSeEncoge(0.95f, alTocar = alAbrir)) {
            Box(Modifier.matchParentSize().offset((-6).dp, 6.dp).background(Color.Black, forma))
            Box(Modifier.matchParentSize().clip(forma).background(ColoresTF.Amarillo)) {
                Box(Modifier.matchParentSize().offset(x = 90.dp)) {
                    val naranja = ColoresTF.Naranja.copy(alpha = 0.45f)
                    EstrellaDecorativa(R.drawable.estrella_ifondo, 200.dp, naranja, yFactor = 0.5f)
                    EstrellaDecorativa(R.drawable.estrella_i2_fondo, 560.dp, naranja, yFactor = 0.45f)
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 96.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextoQueCabe(titulo, pirata(26), Tinta, Modifier.fillMaxWidth())
                // Con golpe disponible no hace falta explicar: el botón lo dice.
                if (!disponible) Text(detalle, style = arvo(12), color = Tinta)
                GolpesPinata(estado.golpesPinata, 24.dp, 9.dp, Tinta, Tinta.copy(alpha = 0.2f), Modifier.padding(top = 2.dp))
                if (disponible) {
                    BotonLCompacto(Tinta, "GOLPEAR PIÑATA", escala = 0.5f, alTocar = alAbrir, modifier = Modifier.padding(top = 6.dp))
                }
            }
            PinataColgada(rota, golpeada = estado.premioCobrado, Modifier.align(Alignment.TopStart).offset(6.dp, (-5).dp))
        }
    }
}

/** La piñata se sale por la izquierda de la banda, colgando y meciéndose; rota, solo la cuerda. */
@Composable
private fun PinataColgada(rota: Boolean, golpeada: Boolean, modifier: Modifier) {
    val giro = if (animacionesReducidas()) {
        0f
    } else {
        rememberInfiniteTransition(label = "pinata")
            .animateFloat(-8f, 8f, infiniteRepeatable(tween(1400, easing = EaseInOut), RepeatMode.Reverse), label = "vaiven").value
    }
    Column(
        modifier.width(90.dp).graphicsLayer {
            rotationZ = giro
            transformOrigin = TransformOrigin(0.5f, 0f)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(2.dp, if (rota) 70.dp else 14.dp).background(Tinta))
        if (!rota) SpriteLuchador(IMAGEN_PINATA, 86.dp, Modifier.offset(y = (-3).dp), herido = golpeada, caraRoja = false)
    }
}

/** Un cuadrito por golpe: los que ya le diste, llenos. En iOS: `GolpesPinata`. */
@Composable
internal fun GolpesPinata(golpes: Int, ancho: Dp, alto: Dp, lleno: Color, vacio: Color, modifier: Modifier = Modifier) {
    val forma = remember { ParalelogramoShape(4.dp) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(ReglasCartelera.GOLPES_PINATA) { i -> Box(Modifier.size(ancho, alto).background(if (i < golpes) lleno else vacio, forma)) }
    }
}

// endregion

// region Previews

private fun carteleraPreview(ganadas: Int, golpes: Int, cobrado: Boolean = false, rota: Boolean = false): CarteleraDelDia {
    val misiones = DatosPreview.misionesDiarias
    val titulos = listOf("De dos a tres trompadas", "El Azote de la Pantalla", "Máscara contra Cabellera")
    fun pelea(rol: RolPelea, i: Int) = PeleaResuelta(
        CartelPelea(rol, misiones[i].id, i, titulos[i], ""), misiones[i], DatosPreview.luchadorSeleccionado,
        ligaNombre = "La llave del Saber", enDesventaja = i == 1,
    )
    val ronda = RolPelea.entries.getOrNull(ganadas)
    return CarteleraDelDia(
        ronda, ronda?.let { r -> List(3) { pelea(r, it) } }.orEmpty(), RolPelea.entries.take(ganadas).map { pelea(it, 0) }, cobrado, golpes, rota,
    )
}

@Composable
private fun SeccionPreview(estado: CarteleraDelDia) = TiempoFueraTheme {
    Box(Modifier.background(ColoresTF.Celeste).padding(top = 24.dp)) { ContenidoCartelera(estado, DatosPreview.luchadorSeleccionado, null, {}, {}) }
}

@Preview(widthDp = 800)
@Composable
private fun AperturaPreview() = SeccionPreview(carteleraPreview(0, 1))

@Preview(widthDp = 800)
@Composable
private fun SemifinalPreview() = SeccionPreview(carteleraPreview(1, 1))

@Preview(widthDp = 800)
@Composable
private fun EstelarPreview() = SeccionPreview(carteleraPreview(2, 1))

@Preview(widthDp = 393)
@Composable
private fun GolpeDisponiblePreview() = SeccionPreview(carteleraPreview(3, 2))

@Preview(widthDp = 393)
@Composable
private fun PinataRotaPreview() = SeccionPreview(carteleraPreview(3, 5, cobrado = true, rota = true))

// endregion
