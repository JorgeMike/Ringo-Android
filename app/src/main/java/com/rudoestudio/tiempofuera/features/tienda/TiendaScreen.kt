package com.rudoestudio.tiempofuera.features.tienda

import com.rudoestudio.tiempofuera.domain.tienda.ProtectorRachaTienda
import androidx.compose.ui.draw.alpha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EstallidoShape
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.ConLetraFija
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ContadorRecurso
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Cuadrilatero
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PopupRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarResistenciaUseCase
import com.rudoestudio.tiempofuera.domain.tienda.PinataTienda
import com.rudoestudio.tiempofuera.domain.tienda.ResultadoCompraTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.SobreTienda
import com.rudoestudio.tiempofuera.domain.tienda.TiempoExtra
import kotlinx.coroutines.delay
import java.text.NumberFormat
import kotlin.math.sin

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)

/** #0070B0: banda detrás de los sobres (en iOS va escrito en `TiendaView`). */
private val AzulBandaSobres = Color(0xFF0070B0)

/**
 * Tab Tienda (M10.1, rediseñada en M15.15): tus puntos de poder y monedas arriba; un panel
 * azul con los sobres en un exhibidor, el tiempo extra (si estás bloqueado por tu límite o
 * por el horario de sueño) y la piñata; y el vendedor fijo abajo, que te echa una frase al
 * entrar. En iOS: `TiendaView`.
 */
@Composable
fun TiendaScreen(viewModel: TiendaViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.actualizarGrupoBloqueado() }
    // Entrar y salir de la tienda (cambiar de tab o salir de la app): premio por resistir (M15.11).
    LifecycleStartEffect(Unit) {
        viewModel.alAparecer()
        onStopOrDispose { viewModel.alDesaparecer() }
    }
    ContenidoTienda(
        estado,
        alComprarSobre = viewModel::comprarSobre,
        alComprarPinata = viewModel::comprarPinata,
        alPedirTiempoExtra = viewModel::pedirTiempoExtra,
        alComprarProtector = viewModel::comprarProtectorRacha,
    )

    val confirmacion = recordarUltimo(estado.confirmacion)
    AlertaRingo(
        visible = estado.confirmacion != null,
        titulo = "¿Comprar tiempo extra?",
        mensaje = confirmacion?.advertencia.orEmpty(),
        alCerrar = viewModel::cancelarTiempoExtra,
        acciones = listOf(
            AccionPopup(confirmacion?.titulo.orEmpty().uppercase(), AccionPopup.Estilo.PELIGRO, viewModel::confirmarTiempoExtra),
            AccionPopup("Cancelar", AccionPopup.Estilo.SECUNDARIO, viewModel::cancelarTiempoExtra),
        ),
    )
    val resultado = recordarUltimo(estado.resultadoTiempoExtra)
    AlertaRingo(
        visible = estado.resultadoTiempoExtra != null,
        titulo = "Tiempo extra",
        mensaje = when (resultado) {
            ResultadoCompraTiempoExtra.PROTECTOR_CONSUMIDO -> "Se fue 1 protector de racha, pero tu racha sigue viva."
            ResultadoCompraTiempoExtra.RACHA_PERDIDA -> "Ya tienes tu tiempo extra. Tu racha se reinició."
            null -> ""
        },
        alCerrar = viewModel::cerrarResultado,
        acciones = listOf(AccionPopup("CONTINUAR")),
    )
    PopupRingo(visible = estado.protectorComprado, titulo = "¡Racha protegida!", alCerrar = viewModel::cerrarAvisoProtector) {
        Image(painterResource(R.drawable.protector_racha_icon), null, Modifier.size(72.dp))
        Text(
            "Tienes ${estado.protectoresRacha} de ${estado.maximoProtectores} protectores. Si un día no haces misión, uno salvará tu racha.",
            style = ArvoBold.copy(fontSize = 16.sp),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        BotonLCompacto(ColoresTF.Amarillo, "¡GENIAL!", escala = 0.8f, alTocar = viewModel::cerrarAvisoProtector)
    }
    PopupRingo(visible = estado.avisoResistencia, titulo = "¡Resististe!", alCerrar = viewModel::cerrarAvisoResistencia) {
        Image(painterResource(R.drawable.moneda_icon), null, Modifier.size(72.dp))
        Text(
            "Saliste sin comprar tiempo extra. Ganaste ${RegistrarResistenciaUseCase.MONEDAS} monedas.",
            style = ArvoBold.copy(fontSize = 16.sp),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        BotonLCompacto(ColoresTF.Amarillo, "¡GENIAL!", escala = 0.8f, alTocar = viewModel::cerrarAvisoResistencia)
    }
}

@Composable
private fun ContenidoTienda(
    estado: EstadoTienda,
    alComprarSobre: (SobreTienda) -> Unit,
    alComprarPinata: () -> Unit,
    alPedirTiempoExtra: (TiempoExtra) -> Unit,
    alComprarProtector: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize().clipToBounds()) {
        FondoTienda()
        // La tienda se desliza por detrás del vendedor, sin quedar tapada al final.
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 24.dp + MedidasVendedor.ALTO_AREA),
        ) {
            Encabezado(estado, Modifier.padding(horizontal = 20.dp).padding(top = 8.dp))
            // Espacio para el título "TIENDA", que sobresale del panel.
            PanelTienda(estado, alComprarSobre, alComprarPinata, alPedirTiempoExtra, alComprarProtector, Modifier.padding(top = 100.dp, start = 16.dp, end = 28.dp))
            estado.error?.let { BannerErrorTienda(it, Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) }
        }
        VendedorTienda(Modifier.align(Alignment.BottomCenter))
    }
}

// region Encabezado y panel

@Composable
private fun Encabezado(estado: EstadoTienda, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContadorRecurso(R.drawable.puntos_poder_icon, estado.puntosPoder, "${estado.puntosPoder} puntos de poder")
        ContadorRecurso(R.drawable.moneda_icon, estado.monedas, "${estado.monedas} monedas")
    }
}

/** Panel azul con la base inclinada, sombra dura desplazada y el título "TIENDA" encima. En iOS: `FondoPanelTienda`. */
@Composable
private fun PanelTienda(
    estado: EstadoTienda,
    alComprarSobre: (SobreTienda) -> Unit,
    alComprarPinata: () -> Unit,
    alPedirTiempoExtra: (TiempoExtra) -> Unit,
    alComprarProtector: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val forma = remember { Cuadrilatero(arribaIzquierda = DpOffset(16.dp, 0.dp), abajoIzquierda = DpOffset(0.dp, (-40).dp)) }
    Box(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate(14.dp.toPx(), 21.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulNoche) }
                    drawOutline(contorno, ColoresTF.AzulTienda)
                    drawOutline(contorno, ColoresTF.AzulNoche, style = Stroke(3.dp.toPx()))
                }
                .padding(top = 58.dp, bottom = 56.dp),
        ) {
            SeccionSobres(estado, alComprarSobre)
            if (estado.muestraTiempoExtra) SeccionTiempoExtra(estado, alPedirTiempoExtra, Modifier.padding(top = 14.dp))
            SeccionRacha(estado, alComprarProtector, Modifier.padding(top = 14.dp))
            SeccionEspecial(estado, alComprarPinata, Modifier.padding(top = 14.dp))
        }
        Image(
            painterResource(R.drawable.titulo_tienda), "Tienda",
            Modifier
                .align(Alignment.TopCenter)
                .offset(x = 8.dp, y = (-112).dp)
                .width(275.dp)
                .semantics { heading() },
            contentScale = ContentScale.FillWidth,
        )
    }
}

/**
 * Pinta [forma] detrás, en un área que se sale [arriba], [izquierda], [derecha] y [abajo]
 * (negativo = se mete) de la del contenido, como el `padding` negativo de iOS en `BandaSeccion`.
 */
private fun Modifier.banda(color: Color, forma: Shape, arriba: Dp = 0.dp, izquierda: Dp = 0.dp, derecha: Dp = 0.dp, abajo: Dp = 0.dp) = drawBehind {
    val area = Size(size.width + (izquierda + derecha).toPx(), size.height + (arriba + abajo).toPx())
    translate(-izquierda.toPx(), -arriba.toPx()) { drawOutline(forma.createOutline(area, layoutDirection, this), color) }
}

/** Título de sección: cinta con la punta de abajo recortada, sombra dura y un ícono asomando. En iOS: `BannerSeccionTienda`. */
@Composable
private fun BannerSeccionTienda(titulo: String, colorFondo: Color, modifier: Modifier = Modifier, @DrawableRes icono: Int = R.drawable.rayo_precio) {
    val forma = remember { Cuadrilatero(abajoDerecha = DpOffset((-22).dp, 0.dp)) }
    Box(modifier.semantics(mergeDescendants = true) { heading() }) {
        TextoContorno(
            titulo, ArvoBold.copy(fontSize = 22.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.5.dp,
            maxLineas = 1,
            modifier = Modifier
                .drawBehind {
                    val rect = Outline.Rectangle(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
                    translate(-4.dp.toPx(), 9.dp.toPx()) { drawOutline(rect, Color.Black.copy(alpha = 0.25f)) }
                    translate(-4.dp.toPx(), 5.dp.toPx()) { drawOutline(rect, ColoresTF.AzulNoche) }
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    drawOutline(contorno, colorFondo)
                    drawOutline(contorno, ColoresTF.AzulNoche, style = Stroke(2.dp.toPx()))
                }
                .padding(start = 48.dp, end = 36.dp, top = 5.dp, bottom = 5.dp),
        )
        Image(
            painterResource(icono), null,
            Modifier.align(Alignment.CenterStart).offset(x = 4.dp, y = (-2).dp).size(37.dp, 48.dp),
        )
    }
}

/** Etiqueta naranja inclinada con el rayo y el precio. En iOS: `EtiquetaPrecioTienda`. */
@Composable
private fun EtiquetaPrecioTienda(precio: Int, modifier: Modifier = Modifier, tamanoFuente: Int = 13) {
    val forma = remember { ParalelogramoShape(9.dp) }
    Box(modifier.semantics { invisibleToUser() }) {
        Box(
            Modifier
                .defaultMinSize(minHeight = (tamanoFuente + 10).dp)
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate(0f, 3.dp.toPx()) { drawOutline(contorno, Color.Black.copy(alpha = 0.35f)) }
                    drawOutline(contorno, ColoresTF.Naranja)
                }
                .padding(start = 24.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            TextoContorno(NumberFormat.getIntegerInstance().format(precio), ArvoBold.copy(fontSize = tamanoFuente.sp), ColoresTF.Blanco, Color.Black, 1.2.dp, maxLineas = 1)
        }
        Image(
            painterResource(R.drawable.rayo_precio), null,
            Modifier.align(Alignment.CenterStart).offset(y = (-1).dp).size((tamanoFuente * 1.5f).dp, (tamanoFuente * 2).dp),
        )
    }
}

/**
 * Producto de la tienda: se hunde un poco al presionarlo y, si todavía no se puede comprar,
 * sale casi en gris. En iOS: `TarjetaTiendaButtonStyle` y `estiloDisponibilidad`.
 */
@Composable
private fun ProductoTienda(habilitado: Boolean, descripcion: String, alTocar: () -> Unit, modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (presionado) 0.94f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "producto")
    Box(
        modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .saturacion(if (habilitado) 1f else 0.10f)
            .clickable(interaccion, indication = null, enabled = habilitado, role = Role.Button, onClick = alTocar)
            .semantics(mergeDescendants = true) { contentDescription = descripcion },
        content = contenido,
    )
}

/** Coloca [contenido] en [x], [y] con tamaño [ancho] × [alto], como el `ubicar` de iOS. */
@Composable
private fun BoxScope.Ubicar(x: Float, y: Float, ancho: Float, alto: Float, contenido: @Composable BoxScope.() -> Unit) {
    Box(Modifier.offset(x.dp, y.dp).size(ancho.dp, alto.dp), content = contenido)
}

/** Imagen con su sombra dura (una copia oscura desplazada [dy] hacia abajo), como `.shadow(radius: 0)` de iOS. */
@Composable
private fun ImagenConSombra(@DrawableRes imagen: Int, modifier: Modifier, opacidadSombra: Float, dy: Dp, pixel: Boolean = false) {
    Box(modifier) {
        val calidad = if (pixel) FilterQuality.None else FilterQuality.Low
        val mapa = androidx.compose.ui.graphics.ImageBitmap.imageResource(imagen)
        Image(mapa, null, Modifier.fillMaxSize().offset(y = dy), contentScale = ContentScale.Fit, filterQuality = calidad, colorFilter = ColorFilter.tint(Color.Black.copy(alpha = opacidadSombra)))
        Image(mapa, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, filterQuality = calidad)
    }
}

/** Trazo de [ancho] recortado por la forma: por dentro solo se ve la mitad, como el `mask` del SVG. */
private fun DrawScope.bordeInterior(contorno: Outline, color: Color, ancho: Dp) {
    val camino = Path().apply {
        when (contorno) {
            is Outline.Generic -> addPath(contorno.path)
            is Outline.Rectangle -> addRect(contorno.rect)
            is Outline.Rounded -> addRoundRect(contorno.roundRect)
        }
    }
    clipPath(camino) { drawOutline(contorno, color, style = Stroke(ancho.toPx())) }
}

// endregion

// region Sobres

@Composable
private fun SeccionSobres(estado: EstadoTienda, alComprar: (SobreTienda) -> Unit) {
    val banda = remember {
        Cuadrilatero(DpOffset(9.dp, 0.dp), DpOffset(0.dp, 14.dp), DpOffset((-5).dp, 0.dp), DpOffset(0.dp, (-7).dp))
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BannerSeccionTienda("Sobres", ColoresTF.CelesteClaro, Modifier.padding(start = 16.dp).zIndex(2f), icono = R.drawable.sobre_cerrado_icon)
        Row(
            Modifier
                .fillMaxWidth()
                .banda(AzulBandaSobres, banda, arriba = 30.dp, izquierda = 4.dp, derecha = 4.dp)
                .horizontalScroll(rememberScrollState())
                .padding(start = 30.dp, end = 30.dp, top = 4.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(24.84.dp), // separación entre tarjetas en el SVG
        ) {
            estado.sobres.forEach { sobre ->
                SobreTiendaTarjeta(sobre, estado.monedas, estado.puedeComprar(sobre.precioEnergia)) { alComprar(sobre) }
            }
        }
    }
}

/**
 * Sobre colgado en el exhibidor. Medidas del SVG "Tienda View": tarjeta de 84.16 × 125.27,
 * con el lado derecho que se abre hacia afuera al bajar y la base que sube de izquierda a
 * derecha. En iOS: `SobreTiendaTarjeta`.
 */
@Composable
private fun SobreTiendaTarjeta(sobre: SobreTienda, monedas: Int, habilitado: Boolean, alComprar: () -> Unit) {
    val forma = remember { Cuadrilatero(arribaDerecha = DpOffset((-3.36).dp, 0.dp), abajoDerecha = DpOffset(0.dp, (-10.7).dp)) }
    val precio = sobre.precioEnergia
    val etiquetaPrecio = if (monedas < precio) "Cuesta $precio monedas. Te faltan ${precio - monedas}" else "Cuesta $precio monedas"
    ProductoTienda(habilitado, "${sobre.nombre}. ${sobre.descripcion} $etiquetaPrecio", alComprar) {
        Box(
            Modifier
                .size(84.16.dp, 125.27.dp)
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate((-6.64).dp.toPx(), 6.34.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulMarino) }
                    drawOutline(contorno, ColoresTF.CelesteClaro)
                    bordeInterior(contorno, ColoresTF.AzulPista, 6.dp)
                },
        ) {
            // Gancho del exhibidor.
            Ubicar(22.52f, 9.71f, 36.57f, 9.51f) { Box(Modifier.fillMaxSize().background(ColoresTF.AzulMarino, androidx.compose.foundation.shape.CircleShape)) }
            Ubicar(37.15f, 14.1f, 6.58f, 23.4f) { Box(Modifier.fillMaxSize().background(ColoresTF.AzulMarino, androidx.compose.foundation.shape.CircleShape)) }
            Ubicar(-6.64f, 18.59f, 95f, 95f) {
                ImagenConSombra(AssetsIos.imagen(sobre.rareza.imagenSobre) ?: R.drawable.pack_comun, Modifier.fillMaxSize(), 0.35f, 4.dp, pixel = true)
            }
            EtiquetaPrecioTienda(precio, Modifier.align(Alignment.BottomCenter).offset(x = 2.dp, y = 2.dp))
        }
    }
}

// endregion

// region Tiempo en pantalla

/** Un rectángulo en coordenadas de la tarjeta de tiempo extra (las del SVG). */
private data class Marco(val x: Float, val y: Float, val ancho: Float, val alto: Float)

/**
 * Medidas del SVG "Tienda View" (tarjeta de 83.73 × 98.74). Cada color encuadra su fondo
 * distinto: la imagen conserva su proporción y se recorta a una ventana arriba. En iOS:
 * `EstiloTiempoExtra`.
 */
private data class EstiloTiempoExtra(
    val color: Color,
    @DrawableRes val fondo: Int,
    val ventanaFondo: Marco,
    val imagenFondo: Marco,
    @DrawableRes val cara: Int,
    val marcoCara: Marco,
) {
    companion object {
        private val estilos = listOf(
            EstiloTiempoExtra(
                Color(0xFF2595D4), R.drawable.tiempo_fondo_azul,
                Marco(2.45f, 9.50f, 75.69f, 59.60f), Marco(2.45f, 9.50f, 75.69f, 103.66f),
                R.drawable.cara_tiempo, Marco(18.22f, 22.02f, 46.55f, 46.55f),
            ),
            EstiloTiempoExtra(
                Color(0xFFB61819), R.drawable.tiempo_fondo_rojo,
                Marco(6.80f, 9.49f, 71.73f, 64.85f), Marco(-2.72f, 2.60f, 91.20f, 124.76f),
                R.drawable.cara_tiempo, Marco(18.22f, 22.02f, 46.55f, 46.55f),
            ),
            EstiloTiempoExtra(
                Color(0xFF66AE42), R.drawable.tiempo_fondo_verde,
                Marco(11.99f, 15.59f, 64.15f, 53.77f), Marco(6.22f, 8.04f, 74.67f, 102.47f),
                R.drawable.cara_tiempo_loca, Marco(18.18f, 20.98f, 48.62f, 48.62f),
            ),
        )

        fun para(indice: Int): EstiloTiempoExtra = estilos[indice % estilos.size]
    }
}

@Composable
private fun SeccionTiempoExtra(estado: EstadoTienda, alPedir: (TiempoExtra) -> Unit, modifier: Modifier = Modifier) {
    val banda = remember {
        Cuadrilatero(DpOffset(9.dp, 0.dp), DpOffset(0.dp, 13.dp), DpOffset((-5).dp, 0.dp), DpOffset(0.dp, (-5).dp))
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BannerSeccionTienda("Tiempo en pantalla", ColoresTF.AzulTienda, Modifier.padding(start = 16.dp).zIndex(2f))
        Column(
            Modifier
                .fillMaxWidth()
                .banda(ColoresTF.AzulMarino, banda, arriba = 30.dp, izquierda = 8.dp, derecha = 8.dp)
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (estado.tiempoExtraActivo) {
                AvisoTiempoExtra("Ya tienes tiempo extra activo. Espera a que se acabe para comprar más.")
            } else {
                AvisoTiempoExtra(estado.avisoBloqueo)
                Row(horizontalArrangement = Arrangement.spacedBy(18.27.dp), verticalAlignment = Alignment.Top) { // separación del SVG
                    estado.tiemposExtra.forEachIndexed { i, opcion ->
                        TiempoExtraTarjeta(opcion, EstiloTiempoExtra.para(i), estado.precio(opcion), estado.puedeComprar(opcion)) { alPedir(opcion) }
                    }
                }
            }
        }
    }
}

/** En iOS: `TiempoExtraTarjeta`. */
@Composable
private fun TiempoExtraTarjeta(opcion: TiempoExtra, estilo: EstiloTiempoExtra, precio: Int, habilitado: Boolean, alComprar: () -> Unit) {
    val forma = remember { Cuadrilatero(arribaDerecha = DpOffset((-6.44).dp, 9.43.dp), abajoIzquierda = DpOffset(7.16.dp, (-7.63).dp)) }
    ProductoTienda(habilitado, "${opcion.nombre}. ${opcion.descripcion} Cuesta $precio monedas", alComprar) {
        Box(
            Modifier
                .size(83.73.dp, 98.74.dp)
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate((-5.01).dp.toPx(), 8.08.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulNoche) }
                    drawOutline(contorno, estilo.color)
                },
        ) {
            FondoTiempoExtra(estilo)
            with(estilo.marcoCara) {
                Ubicar(x, y, ancho, alto) { ImagenConSombra(estilo.cara, Modifier.fillMaxSize(), 0.3f, 3.dp) }
            }
            Ubicar(4.99f, 70.44f, 79f, 33.17f) { EtiquetaMinutos(opcion) }
            // En el SVG la etiqueta sobresale 6.4 a la derecha y 3.4 arriba de la tarjeta.
            EtiquetaPrecioTienda(precio, Modifier.align(Alignment.TopEnd).offset(x = 6.39.dp, y = (-3.39).dp))
        }
    }
}

/** El fondo conserva su proporción y solo se ve la ventana de arriba (como el `pattern` del SVG). */
@Composable
private fun BoxScope.FondoTiempoExtra(estilo: EstiloTiempoExtra) {
    val ventana = estilo.ventanaFondo
    val imagen = estilo.imagenFondo
    Box(Modifier.offset(ventana.x.dp, ventana.y.dp).size(ventana.ancho.dp, ventana.alto.dp).clipToBounds()) {
        Image(
            painterResource(estilo.fondo), null,
            Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset((imagen.x - ventana.x).dp, (imagen.y - ventana.y).dp)
                .size(imagen.ancho.dp, imagen.alto.dp),
            contentScale = ContentScale.FillBounds,
        )
    }
}

/** Badge gris con la duración: se sale un poco por abajo y a la derecha, con el texto inclinado. */
@Composable
private fun EtiquetaMinutos(opcion: TiempoExtra) {
    val forma = remember { Cuadrilatero(arribaDerecha = DpOffset((-1.42).dp, 5.93.dp), abajoIzquierda = DpOffset(1.28.dp, (-10.68).dp)) }
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val contorno = forma.createOutline(size, layoutDirection, this)
                drawOutline(contorno, ColoresTF.GrisClaro)
                bordeInterior(contorno, ColoresTF.AzulNoche, 4.dp)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            etiquetaDuracion(opcion.segundos), style = ArvoBold.copy(fontSize = 15.sp), color = ColoresTF.AzulNoche, maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp).offset(y = (-1).dp).rotate(4.4f),
        )
    }
}

/** "15 min", "30 min", "1 hora"… */
internal fun etiquetaDuracion(segundos: Int): String {
    val minutos = segundos / 60
    if (minutos < 60) return "$minutos min"
    val horas = minutos / 60
    return if (horas == 1) "1 hora" else "$horas horas"
}

@Composable
private fun AvisoTiempoExtra(mensaje: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Info, null, tint = ColoresTF.Amarillo, modifier = Modifier.size(18.dp))
        Text(mensaje, style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco)
    }
}

// endregion

// region Racha

@Composable
private fun SeccionRacha(estado: EstadoTienda, alComprar: () -> Unit, modifier: Modifier = Modifier) {
    val banda = remember {
        Cuadrilatero(DpOffset(9.dp, 0.dp), DpOffset(0.dp, 14.dp), DpOffset((-5).dp, 0.dp), DpOffset(0.dp, (-7).dp))
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BannerSeccionTienda("Racha", ColoresTF.CelesteClaro, Modifier.padding(start = 16.dp).zIndex(2f), icono = R.drawable.protector_racha_icon)
        Box(
            Modifier
                .fillMaxWidth()
                .banda(AzulBandaSobres, banda, arriba = 30.dp, izquierda = 4.dp, derecha = 4.dp)
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 26.dp),
        ) {
            ProtectorRachaTarjeta(estado.protectorRacha, estado.protectoresRacha, estado.maximoProtectores, estado.puedeComprarProtector, alComprar)
        }
    }
}

/**
 * Fila con el escudo, cuántos tienes y el precio; al llegar al máximo dice "MÁXIMO" en lugar
 * del precio (M16.14). En iOS: `ProtectorRachaTarjeta`.
 */
@Composable
private fun ProtectorRachaTarjeta(protector: ProtectorRachaTienda, cantidad: Int, maximo: Int, habilitado: Boolean, alComprar: () -> Unit) {
    val forma = remember { Cuadrilatero(arribaIzquierda = DpOffset(6.dp, 0.dp), abajoDerecha = DpOffset((-6).dp, 0.dp)) }
    val lleno = cantidad >= maximo
    ProductoTienda(
        habilitado || lleno,
        "Protector de racha. Tienes $cantidad de $maximo. " + if (lleno) "Ya tienes el máximo" else "Cuesta ${protector.precioEnergia} monedas",
        alComprar,
        Modifier.fillMaxWidth().padding(bottom = 12.dp), // la etiqueta cuelga por abajo
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate((-8).dp.toPx(), 8.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulNoche) }
                    drawOutline(contorno, ColoresTF.Amarillo)
                }
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.protector_racha_icon), null, Modifier.size(58.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextoContorno("Protector de racha", ArvoBold.copy(fontSize = 17.sp), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp, maxLineas = 1)
                Text("Salva tu racha un día sin misión", style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.AzulNoche, maxLines = 2)
                // Un escudo por lugar: lleno si ya lo tienes.
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(maximo) { i ->
                        Image(
                            painterResource(R.drawable.protector_racha_icon), null,
                            Modifier.size(18.dp).saturacion(if (i < cantidad) 1f else 0f).alpha(if (i < cantidad) 1f else 0.4f),
                        )
                    }
                }
            }
        }
        val etiqueta = Modifier.align(Alignment.BottomEnd).offset(x = (-12).dp, y = 12.dp)
        if (lleno) EtiquetaTextoTienda("MÁXIMO", etiqueta) else EtiquetaPrecioTienda(protector.precioEnergia, etiqueta, tamanoFuente = 16)
    }
}

/** Etiqueta sin precio, para estados como "MÁXIMO". En iOS: `EtiquetaTextoTienda`. */
@Composable
private fun EtiquetaTextoTienda(texto: String, modifier: Modifier = Modifier) {
    val forma = remember { ParalelogramoShape(9.dp) }
    Box(
        modifier
            .semantics { invisibleToUser() }
            .drawBehind {
                val contorno = forma.createOutline(size, layoutDirection, this)
                translate(0f, 3.dp.toPx()) { drawOutline(contorno, Color.Black.copy(alpha = 0.35f)) }
                drawOutline(contorno, ColoresTF.AzulNoche)
            }
            .padding(horizontal = 14.dp, vertical = 3.dp),
    ) {
        TextoContorno(texto, ArvoBold.copy(fontSize = 15.sp), ColoresTF.Blanco, Color.Black, 1.2.dp, maxLineas = 1)
    }
}

// endregion

// region Especial

@Composable
private fun SeccionEspecial(estado: EstadoTienda, alComprar: () -> Unit, modifier: Modifier = Modifier) {
    val banda = remember { Cuadrilatero(arribaDerecha = DpOffset((-18).dp, 7.dp), abajoIzquierda = DpOffset(0.dp, (-52).dp)) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BannerSeccionTienda("Especial", ColoresTF.CelesteClaro, Modifier.padding(start = 16.dp).zIndex(2f))
        Box(
            Modifier
                .fillMaxWidth()
                .banda(Color.Black.copy(alpha = 0.12f), banda, arriba = 16.dp, izquierda = (-40).dp, derecha = (-20).dp, abajo = 40.dp)
                .padding(top = 10.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            PinataTiendaTarjeta(estado.pinata, estado.puedeComprar(estado.pinata.precioEnergia), alComprar)
        }
    }
}

/** En iOS: `PinataTiendaTarjeta`. */
@Composable
private fun PinataTiendaTarjeta(pinata: PinataTienda, habilitado: Boolean, alComprar: () -> Unit) {
    val forma = remember { Cuadrilatero(abajoDerecha = DpOffset(6.dp, 0.dp), abajoIzquierda = DpOffset((-2).dp, 0.dp)) }
    val estallido = remember { EstallidoShape(puntas = 9, radioInterior = 0.55f) }
    ProductoTienda(
        habilitado,
        "${pinata.nombre}. ${pinata.numeroSobres} sobres de rarezas al azar. Cuesta ${pinata.precioEnergia} monedas",
        alComprar,
        Modifier.padding(bottom = 8.dp), // la etiqueta del precio cuelga por abajo
    ) {
        Box(
            Modifier
                .size(146.dp, 115.dp)
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate((-8).dp.toPx(), 8.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulMarino) }
                    drawOutline(contorno, ColoresTF.CelesteClaro)
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.wrapContentSize(unbounded = true).size(170.dp, 150.dp).background(ColoresTF.Celeste.copy(alpha = 0.85f), estallido))
            Image(
                androidx.compose.ui.graphics.ImageBitmap.imageResource(R.drawable.pinata), null,
                Modifier.offset(y = (-14).dp).size(108.dp),
                contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
            )
            EtiquetaPrecioTienda(pinata.precioEnergia, Modifier.align(Alignment.BottomCenter).offset(y = 8.dp), tamanoFuente = 16)
        }
    }
}

// endregion

// region Vendedor

/**
 * El vendedor detrás de su mostrador, pegado abajo a la derecha. Cada vez que se abre la
 * tienda echa una frase corta un momento. En iOS: `VendedorTienda`.
 */
@Composable
private fun VendedorTienda(modifier: Modifier = Modifier) {
    var frase by rememberSaveable { mutableStateOf(FRASES_VENDEDOR.first()) }
    var hablando by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        frase = FRASES_VENDEDOR.random()
        hablando = true
        delay(DURACION_DIALOGO_MS)
        hablando = false
    }
    val escala by animateFloatAsState(if (hablando) 1f else 0.4f, if (hablando) spring(0.6f, Spring.StiffnessMediumLow) else tween(250), label = "burbuja")
    val alfa by animateFloatAsState(if (hablando) 1f else 0f, tween(if (hablando) 200 else 250), label = "burbujaAlfa")

    Box(modifier.fillMaxWidth().height(MedidasVendedor.ALTO_AREA), contentAlignment = Alignment.BottomEnd) {
        // El cuerpo queda detrás del mostrador; la cabeza y el brazo, delante.
        PersonajeVendedor(R.drawable.vendedor_back)
        Box(Modifier.fillMaxWidth().height(MedidasVendedor.ALTO_MESA).background(ColoresTF.AzulNoche))
        Row(verticalAlignment = Alignment.Bottom) {
            // La burbuja siempre ocupa su lugar (solo se oculta) para que el vendedor no se mueva.
            BurbujaDialogo(
                frase,
                Modifier
                    .padding(bottom = MedidasVendedor.ALTURA_BOCA - 46.dp)
                    .graphicsLayer {
                        scaleX = escala; scaleY = escala; alpha = alfa
                        transformOrigin = TransformOrigin(1f, 1f)
                    }
                    .then(if (hablando) Modifier else Modifier.semantics { invisibleToUser() }),
            )
            PersonajeVendedor(R.drawable.vendedor)
        }
    }
}

private val FRASES_VENDEDOR = listOf(
    "Llévele, llévele.\nTodo bonito,\ntodo barato.",
    "¡Pásele, pásele!\nAquí hay de todo.",
    "¿Qué va a llevar,\nmi campeón?",
    "Sobres recién\nllegaditos.",
)
private const val DURACION_DIALOGO_MS = 3_000L

/**
 * Una capa del vendedor. El cuerpo (`vendedor-back`) y la cabeza con el brazo (`Vendedor`)
 * son del mismo lienzo de 32 × 64 px: con el mismo marco siempre coinciden aunque el
 * mostrador vaya entre las dos. En iOS: `PersonajeVendedor`.
 */
@Composable
private fun PersonajeVendedor(@DrawableRes imagen: Int) {
    Box(Modifier.size(32.dp * ESCALA_VENDEDOR, MedidasVendedor.ALTO_AREA).clipToBounds()) {
        Image(
            androidx.compose.ui.graphics.ImageBitmap.imageResource(imagen), null,
            Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(y = -(FILAS_VACIAS_ARRIBA * ESCALA_VENDEDOR).dp)
                .size(32.dp * ESCALA_VENDEDOR, 64.dp * ESCALA_VENDEDOR),
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
        )
    }
}

/** Escala entera: cada píxel del arte mide lo mismo. */
private const val ESCALA_VENDEDOR = 4
/** Filas vacías del lienzo arriba de la cabeza: no se reserva espacio para ellas. */
private const val FILAS_VACIAS_ARRIBA = 10

private object MedidasVendedor {
    /** Alto del mostrador; se funde con la barra de pestañas. */
    val ALTO_MESA = 40.dp

    /** Cuánto baja el vendedor: parte del cuerpo queda escondida tras el mostrador. */
    private val DESPLAZAMIENTO = 28.dp + (77.dp - ALTO_MESA)

    /** Alto del área del vendedor (del lienzo sin las filas vacías de arriba ni lo escondido abajo). */
    val ALTO_AREA = ((64 - FILAS_VACIAS_ARRIBA) * ESCALA_VENDEDOR).dp - DESPLAZAMIENTO

    /** Altura de la boca desde la base del área, para alinear la cola de la burbuja. */
    val ALTURA_BOCA = ((64 - 22) * ESCALA_VENDEDOR).dp - DESPLAZAMIENTO
}

@Composable
private fun BurbujaDialogo(texto: String, modifier: Modifier = Modifier) = ConLetraFija { // su alto es fijo
    val forma = remember { BurbujaShape() }
    Text(
        texto,
        style = TextStyle(fontFamily = Arvo, fontSize = 15.sp, lineHeight = 20.sp),
        color = ColoresTF.AzulNoche,
        modifier = modifier
            .drawBehind {
                val contorno = forma.createOutline(size, layoutDirection, this)
                translate((-4).dp.toPx(), 4.dp.toPx()) { drawOutline(contorno, ColoresTF.AzulNoche) }
                drawOutline(contorno, ColoresTF.Blanco)
                drawOutline(contorno, ColoresTF.AzulNoche, style = Stroke(2.dp.toPx()))
            }
            .padding(start = 16.dp, end = 30.dp, top = 18.dp, bottom = 18.dp),
    )
}

/** Globo de diálogo con la cola apuntando al vendedor. En iOS: `BurbujaShape`. */
private class BurbujaShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val cola = with(density) { 18.dp.toPx() }
        val d = with(density) { 1.dp.toPx() }
        val derecha = size.width - cola
        val h = size.height
        return Outline.Generic(
            Path().apply {
                moveTo(4 * d, 0f)
                lineTo(derecha - 5 * d, 0f)
                lineTo(derecha, h * 0.5f)
                lineTo(size.width, h * 0.64f)
                lineTo(derecha + 2 * d, h * 0.74f)
                lineTo(derecha + 3 * d, h)
                lineTo(0f, h - 8 * d)
                close()
            },
        )
    }
}

// endregion

@Composable
private fun BannerErrorTienda(mensaje: String, modifier: Modifier = Modifier) {
    val forma = remember { DiagonalShape(12.dp) }
    Text(
        mensaje,
        style = ArvoBold.copy(fontSize = 13.sp),
        color = ColoresTF.Blanco,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val contorno = forma.createOutline(size, layoutDirection, this)
                drawOutline(contorno, ColoresTF.Rojo)
                drawOutline(contorno, Color.Black, style = Stroke(2.dp.toPx()))
            }
            .padding(12.dp),
    )
}

@Preview(heightDp = 1200)
@Composable
private fun TiendaPreview() = TiempoFueraTheme {
    ContenidoTienda(
        EstadoTienda(monedas = 950, puntosPoder = 420, bloqueo = com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra("distraccion", false)),
        {}, {}, {},
    )
}
