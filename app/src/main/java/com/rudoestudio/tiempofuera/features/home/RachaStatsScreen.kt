package com.rudoestudio.tiempofuera.features.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.ConLetraFija
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BannerError
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ConBotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaSeccion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoRacha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoPanel
import com.rudoestudio.tiempofuera.domain.perfil.EstadisticasRacha
import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha
import com.rudoestudio.tiempofuera.domain.perfil.OfertaReparacionRacha
import com.rudoestudio.tiempofuera.domain.perfil.RegistroLagartijas
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as EstiloTexto
import java.time.temporal.WeekFields
import java.util.Locale

private val ES_MX: Locale = Locale.forLanguageTag("es-MX")
private val formatoFecha: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(ES_MX)

private fun arvo(tamano: Int, negrita: Boolean = true) =
    TextStyle(fontFamily = Arvo, fontWeight = if (negrita) FontWeight.Bold else FontWeight.Normal, fontSize = tamano.sp)

/**
 * "Días invicto" (M5.2, rediseño de iOS 1.2 en M15.15): encabezado grande con los días de
 * racha, la oferta de reparación, el calendario del mes con franjas en los días invicto y los
 * récords de entrenamiento con el luchador que los hizo. En iOS: `RachaStatsView`.
 */
@Composable
fun RachaStatsScreen(alVolver: () -> Unit, viewModel: RachaStatsViewModel = hiltViewModel(), racha: RachaViewModel = hiltViewModel()) {
    val estadisticas by viewModel.estadisticas.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val rachaUi by racha.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { racha.refrescar() }
    // Tras reparar, los días invicto cambian.
    LaunchedEffect(rachaUi.reparando) { if (!rachaUi.reparando) viewModel.cargar() }
    ContenidoRacha(
        estadisticas, error, alVolver,
        estadoRacha = rachaUi.estado,
        reparacion = {
            // La racha perdida hoy todavía se puede reparar (iOS 1.2).
            rachaUi.oferta?.let { OfertaReparacion(it, rachaUi.reparando, racha::repararRacha) }
        },
    )
}

@Composable
private fun ContenidoRacha(
    estadisticas: EstadisticasRacha?,
    error: String?,
    alVolver: () -> Unit,
    hoy: LocalDate = LocalDate.now(),
    estadoRacha: EstadoRacha = EstadoRacha.ACTIVA,
    reparacion: @Composable () -> Unit = {},
) {
    val scroll = rememberScrollState()
    ConBotonRegresar(alVolver, Modifier.fillMaxSize()) {
        FondoTienda(base = ColoresTF.AzulTienda, opacidadArte = 0.2f)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .desvanecidoInferior(scroll.canScrollForward)
                .verticalScroll(scroll)
                .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (estadisticas != null) Encabezado(estadisticas.diasInvicto, estadisticas.mayorRacha, estadoRacha)
            reparacion()
            if (estadisticas != null) {
                Calendario(estadisticas.diasActivados, hoy)
                Records(estadisticas)
            }
            BannerError(error)
        }
    }
}

// MARK: Encabezado

/**
 * Acomodo medido del diseño: cada pieza centrada en su punto de un lienzo de 280 × 130
 * (los `.position(x:y:)` de iOS).
 */
@Composable
private fun Encabezado(dias: Int, record: Int, estado: EstadoRacha) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Lienzo(
            ancho = 280.dp, alto = 130.dp,
            puntos = listOf(DpOffset(42.dp, 60.dp), DpOffset(180.dp, 95.dp), DpOffset(103.dp, 54.dp), DpOffset(151.dp, 39.dp), DpOffset(234.dp, 48.dp), DpOffset(238.dp, 101.dp)),
            modifier = Modifier
                .offset(x = (-7).dp) // en el diseño el bloque no va centrado del todo
                .clearAndSetSemantics { contentDescription = "$dias días de racha, ${estado.textoAccesible}" },
        ) {
            IconoRacha(estado, imagenModifier = Modifier.size(84.dp, 115.dp), altoAviso = 44.dp)
            EtiquetaIrregular("de racha", ancho = 183.dp, alto = 35.dp)
            Image(painterResource(R.drawable.simbolo_exclamacion_blanco), null, Modifier.size(37.dp, 64.dp).rotate(180f))
            TituloGrande("$dias", 74)
            TituloGrande(if (dias == 1) "día" else "días", 47)
            // Reflejado: el punto queda abajo a la izquierda, como en el diseño.
            Image(painterResource(R.drawable.simbolo_exclamacion_blanco), null, Modifier.size(32.dp, 56.dp).graphicsLayer { scaleX = -1f })
        }
        Text("Tu récord: $record ${if (record == 1) "día" else "días"}", style = arvo(16), color = ColoresTF.Blanco)
    }
}

/** Pone cada hijo centrado en su punto de [puntos], sin recortarlo, en un lienzo fijo. */
@Composable
private fun Lienzo(ancho: Dp, alto: Dp, puntos: List<DpOffset>, modifier: Modifier = Modifier, contenido: @Composable () -> Unit) = ConLetraFija {
    Layout(contenido, modifier.size(ancho, alto)) { medibles, restricciones ->
        val colocables = medibles.map { it.measure(Constraints()) }
        layout(restricciones.maxWidth, restricciones.maxHeight) {
            colocables.forEachIndexed { i, c ->
                val p = puntos[i]
                c.place(p.x.roundToPx() - c.width / 2, p.y.roundToPx() - c.height / 2)
            }
        }
    }
}

// MARK: Reparar racha

@Composable
private fun OfertaReparacion(oferta: OfertaReparacionRacha, reparando: Boolean, alReparar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().fondoPanel().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Perdiste tu racha de ${oferta.dias} ${if (oferta.dias == 1) "día" else "días"}. Solo hoy puedes repararla.",
            style = arvo(15), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
        )
        BotonLCompacto(
            ColoresTF.Amarillo, if (reparando) "REPARANDO…" else "REPARAR POR ${oferta.precio}", escala = 0.8f,
            alTocar = alReparar, habilitado = oferta.alcanza && !reparando,
            modifier = Modifier.semantics { contentDescription = "Reparar racha por ${oferta.precio} monedas" },
        )
        if (!oferta.alcanza) {
            Text("Te faltan ${oferta.precio - oferta.monedas} monedas", style = arvo(13), color = ColoresTF.Amarillo)
        }
    }
}

// MARK: Calendario

private val FormaFranjaMes = CuadrilateroIrregular(Offset(0f, 0f), Offset(1f, 0.1f), Offset(1f, 1f), Offset(0f, 0.92f))

/** El mes con los días invicto marcados con franjas; no se avanza más allá del mes actual. */
@Composable
private fun Calendario(diasActivados: Set<LocalDate>, hoy: LocalDate) {
    val mesActual = YearMonth.from(hoy)
    var mes by rememberSaveable { mutableStateOf(mesActual) }
    val esMesActual = mes == mesActual
    // La semana empieza donde dice la región del teléfono, como el `Calendar.current` de iOS.
    val primerDia = remember { WeekFields.of(Locale.getDefault()).firstDayOfWeek }
    val diasSemana = remember(primerDia) { (0L until 7L).map { primerDia.plus(it) } }
    val hueco = (mes.atDay(1).dayOfWeek.value - primerDia.value + 7) % 7
    val celdas: List<Int?> = (List(hueco) { null } + (1..mes.lengthOfMonth()).toList()).let { it + List((7 - it.size % 7) % 7) { null } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Encabezado del mes sobre una franja.
        Row(
            Modifier
                .padding(horizontal = 22.dp)
                .fillMaxWidth()
                .height(32.dp)
                .background(ColoresTF.Franja, FormaFranjaMes)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlechaMes(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mes anterior", habilitada = true) { mes = mes.minusMonths(1) }
            Spacer(Modifier.weight(1f))
            val nombre = mes.month.getDisplayName(EstiloTexto.FULL_STANDALONE, ES_MX).replaceFirstChar { it.uppercase() }
            TextoContorno("$nombre ${mes.year}", arvo(15, negrita = false), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp)
            Spacer(Modifier.weight(1f))
            FlechaMes(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mes siguiente", habilitada = !esMesActual) { mes = mes.plusMonths(1) }
        }
        Row(Modifier.padding(horizontal = 8.dp)) {
            diasSemana.forEach { d ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TextoContorno(d.getDisplayName(EstiloTexto.NARROW_STANDALONE, ES_MX).uppercase(), arvo(15), ColoresTF.Blanco, ColoresTF.AzulNoche, 2.dp)
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().fondoPanel().padding(horizontal = 8.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            celdas.chunked(7).forEach { semana ->
                FilaSemana(semana.map { dia -> dia?.let { mes.atDay(it) } }, diasActivados, hoy)
            }
        }
    }
}

/** Las columnas de días invicto seguidos en la semana: cada tramo lleva una sola franja. En iOS: `RachaStatsView.tramos`. */
internal fun tramos(activos: List<Boolean>): List<IntRange> {
    val tramos = mutableListOf<IntRange>()
    var inicio: Int? = null
    (activos + false).forEachIndexed { columna, activo ->
        if (activo && inicio == null) inicio = columna
        val desde = inicio
        if (!activo && desde != null) {
            tramos += desde until columna
            inicio = null
        }
    }
    return tramos
}

@Composable
private fun FilaSemana(semana: List<LocalDate?>, diasActivados: Set<LocalDate>, hoy: LocalDate) {
    val activos = semana.map { it != null && it in diasActivados }
    val forma = remember { DiagonalShape(10.dp) }
    Box(
        Modifier.fillMaxWidth().height(26.dp).drawBehind {
            val ancho = size.width / 7
            val alto = 24.dp.toPx()
            tramos(activos).forEach { tramo ->
                val tam = Size(tramo.count() * ancho, alto)
                translate(left = tramo.first * ancho - 6.dp.toPx(), top = (size.height - alto) / 2) {
                    drawOutline(forma.createOutline(tam, layoutDirection, this), ColoresTF.AzulTienda)
                }
            }
        },
    ) {
        Row(Modifier.fillMaxSize()) {
            semana.forEachIndexed { i, fecha ->
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (fecha != null) CeldaDia(fecha, activos[i], hoy)
                }
            }
        }
    }
}

@Composable
private fun CeldaDia(fecha: LocalDate, activado: Boolean, hoy: LocalDate) {
    val dia = fecha.dayOfMonth
    if (activado) {
        TextoContorno("$dia", arvo(17), ColoresTF.Blanco, ColoresTF.AzulNoche, 3.dp, Modifier.semantics { contentDescription = "$dia, día invicto" })
    } else {
        Text("$dia", style = arvo(17, negrita = false), color = ColoresTF.Blanco.copy(alpha = if (fecha.isAfter(hoy)) 0.35f else 1f))
    }
}

@Composable
private fun FlechaMes(icono: ImageVector, descripcion: String, habilitada: Boolean, alTocar: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .alpha(if (habilitada) 1f else 0.4f)
            .clickable(enabled = habilitada, role = Role.Button, onClick = alTocar),
        contentAlignment = Alignment.Center,
    ) { Icon(icono, descripcion, tint = ColoresTF.Blanco, modifier = Modifier.size(30.dp)) }
}

// MARK: Récords

private fun fecha(instante: Instant) = instante.atZone(ZoneId.systemDefault()).toLocalDate().format(formatoFecha)

@Composable
private fun Records(e: EstadisticasRacha) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TituloGrande("Récords de entrenamiento", 30)
        EtiquetaSeccion("Carreras")
        (0 until 3).forEach { lugar ->
            val c = e.topCarreras.getOrNull(lugar)
            if (c != null) {
                FilaRecord(
                    c.luchadorImagen ?: e.luchadorActualImagen,
                    titulo = "#%d · %.2f km".format(ES_MX, lugar + 1, c.distanciaMetros / 1_000),
                    detalle = "%.1f km/h promedio · ".format(ES_MX, c.velocidadPromedioKmh) + fecha(c.fecha),
                )
            } else {
                FilaRecord(e.luchadorActualImagen, "Top 3 carreras", "Completa una carrera para registrar resultado.", silueta = true)
            }
        }
        EtiquetaSeccion("Lagartijas", Modifier.padding(top = 8.dp))
        (0 until 3).forEach { lugar ->
            val r = e.topLagartijas.getOrNull(lugar)
            if (r != null) {
                FilaRecord(r.luchadorImagen ?: e.luchadorActualImagen, "#${lugar + 1} · ${r.cantidad} lagartijas", fecha(r.fecha))
            } else {
                FilaRecord(e.luchadorActualImagen, "Top 3 lagartijas", "Haz lagartijas para registrar resultado.", silueta = true)
            }
        }
    }
}

/** El luchador asoma por arriba y abajo de la franja; sin récord, va en silueta. */
@Composable
private fun FilaRecord(imagen: String, titulo: String, detalle: String, silueta: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .fondoFranja()
            .padding(start = 12.dp, end = 16.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(58.dp, 46.dp), contentAlignment = Alignment.Center) {
            Image(
                ImageBitmap.imageResource(AssetsIos.imagen(imagen) ?: R.drawable.ringo), null,
                Modifier.requiredSize(58.dp).offset(y = 4.dp),
                filterQuality = FilterQuality.None,
                colorFilter = if (silueta) ColorFilter.tint(ColoresTF.AzulNoche) else null,
            )
        }
        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = arvo(15), color = ColoresTF.Blanco, maxLines = 1)
            Text(detalle, style = arvo(11, negrita = false), color = ColoresTF.Blanco, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Preview(heightDp = 1300)
@Composable
private fun RachaPreview() = TiempoFueraTheme {
    val hoy = LocalDate.of(2026, 11, 13)
    ContenidoRacha(
        EstadisticasRacha(
            diasInvicto = 4,
            mayorRacha = 9,
            diasActivados = (0L..3L).map { hoy.minusDays(it) }.toSet() + hoy.minusDays(8),
            topCarreras = emptyList(),
            topLagartijas = listOf(RegistroLagartijas(fecha = Instant.parse("2026-11-10T18:00:00Z"), cantidad = 22, luchadorImagen = "Katita")),
        ),
        error = null,
        alVolver = {},
        hoy = hoy,
        estadoRacha = EstadoRacha.EN_PELIGRO,
    )
}
