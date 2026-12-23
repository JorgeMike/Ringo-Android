package com.rudoestudio.tiempofuera.features.onboarding.pasos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BannerError
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelOnboarding
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.rememberGuion
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.onboarding.ReglasOnboarding
import com.rudoestudio.tiempofuera.domain.perfil.PropositoUsuario
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.perfil.ValidadorEdad
import com.rudoestudio.tiempofuera.features.onboarding.DatosCapturados
import com.rudoestudio.tiempofuera.features.onboarding.DatosViewModel
import com.rudoestudio.tiempofuera.features.onboarding.EstadoDatos
import com.rudoestudio.tiempofuera.features.onboarding.FaseDatos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay

// Pasos 4 a 7 del onboarding: quién eres y qué quieres.

private val formatoFecha = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))

/** Paso 4: fecha de nacimiento, correo y código. En iOS: `DatosView`. */
@Composable
fun DatosPaso(viewModel: DatosViewModel, alContinuar: (DatosCapturados) -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContenidoDatos(
        estado = estado,
        alCambiarFecha = viewModel::cambiarFecha,
        alCambiarEmail = viewModel::cambiarEmail,
        alCambiarCodigo = viewModel::cambiarCodigo,
        alCambiarCorreo = viewModel::cambiarCorreo,
        alReenviar = viewModel::reenviarCodigo,
        alContinuar = { viewModel.continuar(alContinuar) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContenidoDatos(
    estado: EstadoDatos,
    alCambiarFecha: (LocalDate) -> Unit,
    alCambiarEmail: (String) -> Unit,
    alCambiarCodigo: (String) -> Unit,
    alCambiarCorreo: () -> Unit,
    alReenviar: () -> Unit,
    alContinuar: () -> Unit,
) {
    var eligiendoFecha by remember { mutableStateOf(false) }
    val titulo = when (estado.fase) {
        FaseDatos.INGRESANDO_DATOS -> "ENVIAR CÓDIGO"
        FaseDatos.ENVIANDO_CODIGO -> "ENVIANDO..."
        FaseDatos.INGRESANDO_CODIGO -> "SÍ SOY, CONFIRMO"
        FaseDatos.VERIFICANDO -> "VERIFICANDO..."
        FaseDatos.SINCRONIZANDO -> "BAJANDO TUS DATOS..."
    }
    // Título, fecha, correo y botón entran uno tras otro (iOS 1.2).
    val visibles = rememberGuion(listOf(150L, 200L, 150L, 200L))
    val focoCodigo = remember { FocusRequester() }
    // Al llegar el código, el cursor salta a su campo (en iOS: `codigoEnFoco = true`).
    LaunchedEffect(estado.fase) {
        if (estado.fase == FaseDatos.INGRESANDO_CODIGO) runCatching { focoCodigo.requestFocus() }
    }
    FondoOnboarding {
        Column(Modifier.fillMaxSize().imePadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(
                Modifier.padding(top = 20.dp).entrada(EntradaLucha.SELLO, visibles >= 1),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PreguntaDecorada("Ficha de inscripción", Modifier.semantics { heading() })
                TextoPaso("Dos datos y estás dentro del ring.", tamano = 16)
            }
            val scroll = rememberScrollState()
            // Con el teclado arriba queda poco espacio: al pedir el código (y cada vez que sube el
            // teclado) se baja hasta el final para que el campo, el correo y sus enlaces se vean
            // completos y no bajo el desvanecido.
            val tecladoAbajo = WindowInsets.ime.getBottom(LocalDensity.current)
            LaunchedEffect(estado.pidiendoCodigo, tecladoAbajo) {
                if (!estado.pidiendoCodigo) return@LaunchedEffect
                delay(350) // lo que tarda en crecer el panel del código
                scroll.animateScrollTo(scroll.maxValue)
            }
            Column(
                Modifier
                    .weight(1f)
                    .desvanecidoInferior(scroll.canScrollForward)
                    .verticalScroll(scroll)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                CampoFormulario(
                    "Fecha de nacimiento",
                    "Tiempo Fuera es para mayores de ${ValidadorEdad.EDAD_MINIMA} años. Solo la usamos para confirmar tu edad.",
                    Modifier.entrada(EntradaLucha.POP, visibles >= 2),
                    alTocar = { eligiendoFecha = true }.takeIf { estado.fase == FaseDatos.INGRESANDO_DATOS },
                ) {
                    Text(estado.fechaNacimiento.format(formatoFecha), style = arvo(16), color = Color.Black)
                }
                CampoFormulario(
                    "Correo electrónico",
                    "Te mandamos un código para entrar, sin contraseñas. Con tu correo recuperas tu progreso si cambias de teléfono.",
                    Modifier.entrada(EntradaLucha.POP, visibles >= 3),
                ) {
                    CampoTexto(estado.email, alCambiarEmail, "tu@correo.com", KeyboardType.Email, habilitado = estado.fase == FaseDatos.INGRESANDO_DATOS)
                }
                AnimatedVisibility(
                    estado.pidiendoCodigo,
                    enter = scaleIn(spring(0.7f, Spring.StiffnessMediumLow), 0.8f) + fadeIn(),
                    exit = scaleOut(targetScale = 0.8f) + fadeOut(),
                ) {
                    PanelCodigo(estado, alCambiarCodigo, alCambiarCorreo, alReenviar, focoCodigo)
                }
            }
            BannerError(estado.error)
            BotonL(ColoresTF.Amarillo, titulo, alContinuar, Modifier.entrada(EntradaLucha.POP, visibles >= 4), habilitado = !estado.ocupado)
        }
    }

    if (eligiendoFecha) {
        val selector = rememberDatePickerState(
            initialSelectedDateMillis = estado.fechaNacimiento.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { eligiendoFecha = false },
            confirmButton = {
                TextButton(onClick = {
                    selector.selectedDateMillis?.let { alCambiarFecha(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    eligiendoFecha = false
                }) { Text("Listo") }
            },
        ) { DatePicker(selector, title = { Text("Fecha de nacimiento", Modifier.padding(16.dp)) }) }
    }
}

/** El código llega al correo: se dice a cuál, y se puede corregir o pedir otro. En iOS: `DatosView.panelCodigo`. */
@Composable
private fun PanelCodigo(
    estado: EstadoDatos,
    alCambiarCodigo: (String) -> Unit,
    alCambiarCorreo: () -> Unit,
    alReenviar: () -> Unit,
    foco: FocusRequester,
) {
    val habilitado = estado.fase == FaseDatos.INGRESANDO_CODIGO
    CampoFormulario(
        "Código de verificación",
        "Revisa tu bandeja de entrada y la de spam. El código llega en unos segundos.",
        pie = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Te lo enviamos a ${estado.email.trim()}", style = arvo(13), color = ColoresTF.Blanco, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    EnlaceDatos("Cambiar correo", habilitado, alCambiarCorreo)
                    EnlaceDatos("Reenviar código", habilitado, alReenviar)
                }
            }
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            val estilo = arvo(22).copy(color = Color.Black, textAlign = TextAlign.Center, letterSpacing = 6.sp)
            if (estado.codigo.isEmpty()) Text("······", style = estilo.copy(color = Color.Black.copy(alpha = 0.35f)))
            BasicTextField(
                estado.codigo,
                alCambiarCodigo,
                enabled = habilitado,
                singleLine = true,
                textStyle = estilo,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, autoCorrectEnabled = false),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(foco),
            )
        }
    }
}

@Composable
private fun EnlaceDatos(texto: String, habilitado: Boolean, alTocar: () -> Unit) {
    Text(
        texto,
        style = arvo(14).copy(textDecoration = TextDecoration.Underline),
        color = ColoresTF.Amarillo.copy(alpha = if (habilitado) 1f else 0.5f),
        modifier = Modifier.clickable(enabled = habilitado, role = Role.Button, onClick = alTocar).padding(vertical = 6.dp),
    )
}

/** El panel de configuración con el campo blanco chueco adentro. En iOS: `CampoFormulario` (1.2). */
@Composable
private fun CampoFormulario(
    titulo: String,
    info: String,
    modifier: Modifier = Modifier,
    alTocar: (() -> Unit)? = null,
    pie: @Composable () -> Unit = {},
    contenido: @Composable () -> Unit,
) {
    PanelOnboarding(titulo, modifier, info = info) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(ColoresTF.Blanco, ParalelogramoShape(10.dp))
                .let { if (alTocar != null) it.clickable(role = Role.Button, onClickLabel = "Abre el selector de fecha", onClick = alTocar) else it }
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) { contenido() }
        pie()
    }
}

@Composable
private fun CampoTexto(valor: String, alCambiar: (String) -> Unit, pista: String, teclado: KeyboardType, habilitado: Boolean) {
    Box(contentAlignment = Alignment.Center) {
        if (valor.isEmpty()) Text(pista, style = arvo(16), color = Color.Black.copy(alpha = 0.35f))
        BasicTextField(
            valor,
            alCambiar,
            enabled = habilitado,
            singleLine = true,
            textStyle = arvo(16).copy(color = Color.Black, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = teclado, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Paso 5: el propósito. En iOS: `MetaView`. */
@Composable
fun MetaPaso(inicial: PropositoUsuario, alContinuar: (PropositoUsuario) -> Unit) {
    var elegido by rememberSaveable { mutableStateOf(inicial) }
    // Luchador, pregunta, cada opción y el botón entran en orden (iOS 1.2).
    val opciones = PropositoUsuario.entries
    val visibles = rememberGuion(listOf(150L, 150L) + List(opciones.size) { 110L } + 150L)
    val flote = rememberInfiniteTransition(label = "meta")
    val y by flote.animateFloat(6f, -6f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "flote")
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ImagenPixel(R.drawable.el_serenisimo, 150.dp, Modifier.offset(y = y.dp).entrada(EntradaLucha.POP, visibles >= 1))
            PreguntaDecorada("¿Cuál es tu meta?", Modifier.entrada(EntradaLucha.SELLO, visibles >= 2).semantics { heading() })
            TextoPaso("Elige la que más te mueva.", Modifier.entrada(EntradaLucha.APARECE, visibles >= 2), tamano = 16)
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            opciones.forEachIndexed { i, proposito ->
                Row(Modifier.entrada(EntradaLucha.POP, visibles >= 3 + i), verticalAlignment = Alignment.CenterVertically) {
                    PlacaChueca(240.dp, 40.dp) {
                        TextoQueCabe(proposito.titulo, arvo(16), ColoresTF.Blanco, Modifier.align(Alignment.Center).padding(start = 18.dp, end = 30.dp))
                    }
                    BotonS(
                        ColoresTF.Amarillo,
                        if (elegido == proposito) IconoBotonS.CHECK else IconoBotonS.VACIO,
                        alTocar = { elegido = proposito },
                    )
                }
            }
            }
            Spacer(Modifier.weight(1f))
            BotonL(ColoresTF.Amarillo, "SÍ SE PUEDE", { alContinuar(elegido) }, Modifier.entrada(EntradaLucha.POP, visibles >= 3 + opciones.size))
        }
    }
}

/** Colores, fondo y luchadores de cada bando. En iOS: `OnboardingBand`, armado en `BandoView`. */
private data class Bando(val fondo: Int, val anchoFondo: Dp, val luchadores: List<Int>, val color: Color, val colorObscuro: Color)

private fun bando(tipo: TipoPersonalidad) = when (tipo) {
    TipoPersonalidad.DIPLOMATICO -> Bando(R.drawable.fondo_misticos, 285.dp, listOf(R.drawable.fenix, R.drawable.el_dummy, R.drawable.katita), ColoresTF.Verde, ColoresTF.VerdeObscuro)
    TipoPersonalidad.ANALISTA -> Bando(R.drawable.fondo_rudos, 285.dp, listOf(R.drawable.la_viuda, R.drawable.enchi_lalo, R.drawable.tito_rito), ColoresTF.Morado, ColoresTF.MoradoObscuro)
    TipoPersonalidad.CENTINELA -> Bando(R.drawable.fondo_tecnicos, 585.dp, listOf(R.drawable.el_tallado, R.drawable.el_serenisimo, R.drawable.el_chaman), AzulMedio, ColoresTF.Azul)
    TipoPersonalidad.EXPLORADOR -> Bando(R.drawable.fondo_rifados, 285.dp, listOf(R.drawable.lu_katita, R.drawable.gaspar, R.drawable.chascarrin), ColoresTF.Amarillo, ColoresTF.AmarilloObscuro)
}

private val ANCHO_TARJETA = 260.dp
private val ALTO_TARJETA = 420.dp
private val ALTO_TARJETA_MINIMO = 300.dp
private val SEPARACION_TARJETAS = 20.dp
private const val INCLINACION_MAXIMA = 12f

/** Paso 6: el bando (personalidad), en carrusel. En iOS: `BandoView` + `BandoCard`. */
@Composable
fun BandoPaso(inicial: TipoPersonalidad, alContinuar: (TipoPersonalidad) -> Unit) {
    val tipos = TipoPersonalidad.entries
    val pagina = rememberPagerState(initialPage = tipos.indexOf(inicial)) { tipos.size }
    // Encabezado, cartas e indicador, y botón (iOS 1.2).
    val visibles = rememberGuion(listOf(150L, 200L, 250L))
    FondoOnboarding(color = ColoresTF.Azul) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.entrada(EntradaLucha.SELLO, visibles >= 1), horizontalAlignment = Alignment.CenterHorizontally) {
                Titulo("Selecciona", "tu bando", Modifier.padding(top = 40.dp).semantics { heading() })
                TextoPaso(
                    "Esto es para armar tu cartelera del día a tu medida, acorde a tu tipo de perfil.",
                    Modifier.padding(top = 18.dp).padding(horizontal = 22.dp),
                    tamano = 14,
                    alpha = 0.8f,
                )
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).entrada(EntradaLucha.APARECE, visibles >= 2)) {
                val lado = ((maxWidth - ANCHO_TARJETA) / 2).coerceAtLeast(0.dp)
                // 20 dp de la sombra y 20 de aire: en pantallas bajas la carta se acorta.
                val alto = (maxHeight - 60.dp).coerceIn(ALTO_TARJETA_MINIMO, ALTO_TARJETA)
                HorizontalPager(
                    pagina,
                    pageSize = PageSize.Fixed(ANCHO_TARJETA),
                    pageSpacing = SEPARACION_TARJETAS,
                    contentPadding = PaddingValues(horizontal = lado, vertical = 20.dp),
                    modifier = Modifier.align(Alignment.Center),
                ) { i ->
                    val distancia = (pagina.currentPage - i) + pagina.currentPageOffsetFraction
                    TarjetaBando(
                        tipos[i],
                        alto,
                        Modifier.graphicsLayer {
                            val d = -distancia
                            rotationZ = d * INCLINACION_MAXIMA
                            val escala = 1f - d.absoluteValue * 0.05f
                            scaleX = escala
                            scaleY = escala
                            translationX = (10 * d).dp.toPx()
                            translationY = (d.absoluteValue * 30).dp.toPx()
                            alpha = if (d.absoluteValue < 0.5f) 1f else 0.7f
                        },
                    )
                }
            }
            IndicadorBandos(pagina.currentPage, tipos, Modifier.padding(top = 16.dp).entrada(EntradaLucha.APARECE, visibles >= 2))
            BotonL(
                ColoresTF.Amarillo, "TOTALMENTE YO",
                alTocar = { alContinuar(tipos[pagina.currentPage]) },
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp).entrada(EntradaLucha.POP, visibles >= 3),
            )
        }
    }
}

/** Una marca por bando; la del que está al centro se alarga con su color. En iOS: `BandoView.indicador`. */
@Composable
private fun IndicadorBandos(actual: Int, tipos: List<TipoPersonalidad>, modifier: Modifier = Modifier) {
    Row(
        modifier.clearAndSetSemantics { contentDescription = "Bando ${actual + 1} de ${tipos.size}" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tipos.forEachIndexed { i, tipo ->
            val ancho by animateDpAsState(if (i == actual) 28.dp else 12.dp, spring(0.7f, Spring.StiffnessMedium), label = "indicador")
            Box(
                Modifier
                    .size(ancho, 10.dp)
                    .background(if (i == actual) bando(tipo).color else ColoresTF.Blanco.copy(alpha = 0.4f), CuadrilateroIrregular.Etiqueta),
            )
        }
    }
}

@Composable
private fun TarjetaBando(tipo: TipoPersonalidad, alto: Dp, modifier: Modifier = Modifier) {
    val b = bando(tipo)
    val forma = DiagonalShape(10.dp)
    val flote = rememberInfiniteTransition(label = "bando")
    val y1 by flote.animateFloat(16f, 4f, infiniteRepeatable(tween(2500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "izq")
    val y2 by flote.animateFloat(18f, 6f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "der")
    val y3 by flote.animateFloat(8f, -8f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "centro")

    Box(modifier.size(ANCHO_TARJETA, alto)) {
        Box(Modifier.fillMaxSize().offset(20.dp, 20.dp).background(Color.Black, forma))
        Column(
            Modifier
                .fillMaxSize()
                .clip(forma)
                .background(b.color, forma)
                .border(BorderStroke(2.dp, Color.Black), forma),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(alto * 0.45f).padding(top = 15.dp), contentAlignment = Alignment.Center) {
                Image(painterResource(b.fondo), null, contentScale = ContentScale.Fit, modifier = Modifier.requiredSize(b.anchoFondo, 195.dp))
                ImagenPixel(b.luchadores[0], 125.dp, Modifier.offset(x = ANCHO_TARJETA * -0.28f, y = y1.dp).rotate(-15f))
                ImagenPixel(b.luchadores[1], 125.dp, Modifier.offset(x = ANCHO_TARJETA * 0.28f, y = y2.dp).rotate(15f).graphicsLayer { scaleX = -1f })
                ImagenPixel(b.luchadores[2], 145.dp, Modifier.offset(y = y3.dp))
            }
            TextoConSombra(tipo.nombreVisible, pirata(36), colorSombra = b.colorObscuro)
            TextoQueCabe(
                tipo.descripcion, arvo(16), ColoresTF.Blanco.copy(alpha = 0.9f),
                Modifier.padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 10.dp),
                maxLineas = Int.MAX_VALUE, alineacion = TextAlign.Center,
            )
        }
    }
}

/** Paso 7: tres divisiones de misiones. En iOS: `DivisionesView`. */
@Composable
fun DivisionesPaso(inicial: Set<DivisionMision>, alContinuar: (Set<DivisionMision>) -> Unit) {
    var seleccion by rememberSaveable { mutableStateOf(inicial.toList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val faltantes = (ReglasOnboarding.DIVISIONES_REQUERIDAS - seleccion.size).coerceAtLeast(0)
    // Pregunta, cada división y el botón entran en orden (iOS 1.2).
    val divisiones = DivisionMision.entries
    val visibles = rememberGuion(listOf(150L) + List(divisiones.size) { 80L } + 150L)
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp).padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PreguntaDecorada("¿Qué misiones prefieres?", Modifier.entrada(EntradaLucha.SELLO, visibles >= 1).semantics { heading() }, bajarLineas = 20.dp)
            ContadorDivisiones(faltantes, Modifier.entrada(EntradaLucha.APARECE, visibles >= 1))
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll).padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(30.dp),
            ) {
                divisiones.forEachIndexed { i, division ->
                    val elegida = division in seleccion
                    TarjetaDivision(division, elegida, habilitada = elegida || faltantes > 0, Modifier.entrada(EntradaLucha.POP, visibles >= 2 + i)) {
                        seleccion = ReglasOnboarding.alternarDivision(seleccion.toSet(), division).let { nueva ->
                            seleccion.filter { it in nueva } + nueva.filter { it !in seleccion }
                        }
                        error = null
                    }
                }
            }
            BannerError(error)
            BotonL(ColoresTF.Amarillo, "CONTINUAR", {
                if (seleccion.size == ReglasOnboarding.DIVISIONES_REQUERIDAS) alContinuar(seleccion.toSet())
                else error = "Elige exactamente ${ReglasOnboarding.DIVISIONES_REQUERIDAS} divisiones."
            }, Modifier.entrada(EntradaLucha.POP, visibles >= 2 + divisiones.size))
        }
    }
}

/** Una casilla por división a elegir: se van llenando al seleccionar. En iOS: `DivisionesView.contador`. */
@Composable
private fun ContadorDivisiones(faltantes: Int, modifier: Modifier = Modifier) {
    val total = ReglasOnboarding.DIVISIONES_REQUERIDAS
    Column(
        modifier.clearAndSetSemantics { contentDescription = "Elige $total divisiones, faltan $faltantes" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextoPaso(if (faltantes == 0) "¡Listo! Ya elegiste tus $total" else "Elige $total divisiones", tamano = 16)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(total) { i ->
                val color by animateColorAsState(
                    if (i < total - faltantes) ColoresTF.Amarillo else ColoresTF.Blanco.copy(alpha = 0.35f), label = "casilla",
                )
                Box(Modifier.size(40.dp, 12.dp).background(color, CuadrilateroIrregular.Etiqueta))
            }
        }
    }
}

private fun icono(division: DivisionMision) = when (division) {
    DivisionMision.CONECTAR -> R.drawable.conexion_icon
    DivisionMision.LECTURA -> R.drawable.lectura_icon
    DivisionMision.DEJAR_CELULAR -> R.drawable.dejar_cel_icon
    DivisionMision.JUEGOS_MENTALES -> R.drawable.retos_icon
    DivisionMision.PROGRESO_PERSONAL -> R.drawable.progreso_icon
    DivisionMision.BIENESTAR_MENTAL -> R.drawable.meditacion_icon
    DivisionMision.EJERCICIO -> R.drawable.ejercicio_icon
}

@Composable
private fun TarjetaDivision(division: DivisionMision, elegida: Boolean, habilitada: Boolean, modifier: Modifier = Modifier, alAlternar: () -> Unit) {
    Box(modifier.width(330.dp), contentAlignment = Alignment.Center) {
        PlacaChueca(260.dp, 84.dp) {
            Row(Modifier.fillMaxSize().padding(start = 16.dp, end = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(icono(division)), null, Modifier.size(56.dp))
                Column(Modifier.padding(start = 10.dp)) {
                    TextoQueCabe(division.titulo, pirata(22), ColoresTF.Blanco)
                    TextoQueCabe(division.descripcion, arvo(13), ColoresTF.Blanco, maxLineas = 2)
                }
            }
        }
        BotonS(
            ColoresTF.Amarillo,
            if (elegida) IconoBotonS.CHECK else IconoBotonS.VACIO,
            alTocar = alAlternar,
            habilitado = habilitada,
            modifier = Modifier.offset(x = 120.dp),
        )
    }
}

/** La ficha ya pidiendo el código, sin API: para la galería (debug). */
@Composable
internal fun FichaCodigoDemo() {
    var codigo by remember { mutableStateOf("") }
    ContenidoDatos(EstadoDatos(email = "luchador@rudo.mx", codigo = codigo, fase = FaseDatos.INGRESANDO_CODIGO), {}, {}, { codigo = it }, {}, {}, {})
}

@Preview(heightDp = 860)
@Composable
private fun DatosPreview() = TiempoFueraTheme {
    ContenidoDatos(EstadoDatos(email = "luchador@rudo.mx", fase = FaseDatos.INGRESANDO_CODIGO), {}, {}, {}, {}, {}, {})
}

@Preview(heightDp = 860)
@Composable
private fun BandoPreview() = TiempoFueraTheme { BandoPaso(TipoPersonalidad.DIPLOMATICO) {} }

@Preview(heightDp = 860)
@Composable
private fun DivisionesPreview() = TiempoFueraTheme { DivisionesPaso(setOf(DivisionMision.LECTURA)) {} }
