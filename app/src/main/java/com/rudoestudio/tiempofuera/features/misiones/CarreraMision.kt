package com.rudoestudio.tiempofuera.features.misiones

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja
import com.rudoestudio.tiempofuera.domain.misiones.CuentasCarrera
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.PuntoGps
import com.rudoestudio.tiempofuera.domain.misiones.RecorridoCarrera
import com.rudoestudio.tiempofuera.domain.perfil.RegistroCarrera
import com.rudoestudio.tiempofuera.features.misiones.EstadoCarrera.Fase
import androidx.compose.ui.text.TextStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max

/**
 * Carrera (M6.11): corre con el GPS hasta la distancia de la misión. El mapa es la ruta
 * dibujada, sin calles de fondo (no usa Google Maps ni OpenStreetMap). En iOS: `CarreraView`.
 */
@Composable
internal fun CarreraMision(
    mision: Mision,
    luchador: Int?,
    alReclamar: () -> Unit,
    viewModel: CarreraViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var sinPermiso by remember { mutableStateOf(false) }
    val pedirUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { respuesta ->
        // El GPS necesita la ubicación precisa: con la aproximada los puntos no pasan el filtro.
        sinPermiso = respuesta[Manifest.permission.ACCESS_FINE_LOCATION] != true
        if (!sinPermiso) viewModel.iniciar()
    }
    LaunchedEffect(mision.id) { viewModel.configurar(mision) }

    Carrera(
        estado, luchador ?: R.drawable.ringo, sinPermiso,
        alIniciar = {
            pedirUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        alFinalizar = viewModel::finalizar,
        alReiniciar = viewModel::reiniciar,
        alAbrirAjustes = {
            contexto.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        },
        alContinuar = alReclamar,
    )
}

@Composable
private fun Carrera(
    estado: EstadoCarrera,
    luchador: Int,
    sinPermiso: Boolean,
    alIniciar: () -> Unit,
    alFinalizar: () -> Unit,
    alReiniciar: () -> Unit,
    alAbrirAjustes: () -> Unit,
    alContinuar: () -> Unit,
) {
    MisionLayout(espaciado = 18.dp, contenido = {
        Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            ImagenPixel(luchador, 140.dp, Modifier.rotate(-12f))
            Titulo("¿Unas", "carreritas?", Modifier.offset(x = (-40).dp))
        }
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (estado.fase == Fase.RESULTADO) {
                Resumen(estado, luchador)
            } else {
                Medidores(estado)
                MapaRecorrido(estado.recorrido.ruta, luchador, 255.dp)
                if (estado.fase == Fase.CORRIENDO) BarraDistancia(estado)
                TextoEstado(estado, sinPermiso)
            }
            val error = estado.error ?: if (sinPermiso) "Dale permiso de ubicación precisa a Tiempo Fuera para medir tu carrera." else null
            error?.let {
                Text(
                    it, style = arvo(13), color = ColoresTF.Blanco, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().background(ColoresTF.Rojo.copy(alpha = 0.75f), RoundedCornerShape(12.dp)).padding(12.dp),
                )
            }
        }
    }, acciones = {
        Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (estado.fase) {
                Fase.LISTA -> {
                    if (sinPermiso) BotonL(ColoresTF.Amarillo, "ABRIR AJUSTES", alTocar = alAbrirAjustes)
                    BotonL(ColoresTF.Verde, "INICIAR CARRERA", alTocar = alIniciar)
                }
                // Antes de la meta terminar es rendirse; ya alcanzada, guarda la carrera.
                Fase.CORRIENDO -> BotonL(
                    if (estado.objetivoAlcanzado) ColoresTF.Verde else ColoresTF.Rojo,
                    if (estado.objetivoAlcanzado) "FINALIZAR" else "ME RINDO",
                    alTocar = alFinalizar,
                )
                Fase.DISTANCIA_INSUFICIENTE -> BotonL(ColoresTF.Amarillo, "DESCARTAR Y REINTENTAR", alTocar = alReiniciar)
                Fase.GUARDANDO -> CircularProgressIndicator(color = ColoresTF.Blanco, modifier = Modifier.padding(16.dp))
                Fase.RESULTADO -> BotonL(ColoresTF.Verde, "CONTINUAR", alTocar = alContinuar)
            }
        }
    })
}

private fun arvoNormal(tamano: Int) = TextStyle(fontFamily = Arvo, fontSize = tamano.sp)

@Composable
private fun Medidores(estado: EstadoCarrera) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Metrica("Distancia", "%.2f km".format(Locale.US, estado.distanciaMetros / 1_000), 42, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth()) {
            Metrica("Velocidad", "%.1f km/h".format(Locale.US, estado.velocidadKmh), 22, Modifier.weight(1f))
            Metrica("Calorías", "${estado.calorias.toInt()} kcal", 22, Modifier.weight(1f))
            Metrica("Tiempo", CuentasCarrera.formatoTiempo(estado.segundos), 22, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Metrica(titulo: String, valor: String, tamano: Int, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = arvoNormal(12), color = ColoresTF.Blanco)
        TextoConSombra(valor, pirata(tamano), colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 2.dp))
    }
}

/** Barra chueca con lo que llevas contra la meta. En iOS: `CarreraView.barraProgreso`. */
@Composable
private fun BarraDistancia(estado: EstadoCarrera) {
    val avance by animateFloatAsState(estado.progreso, label = "avance")
    val forma = remember { ParalelogramoShape(12.dp) }
    Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(18.dp).clip(forma).background(ColoresTF.GrisClaro)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(avance).background(ColoresTF.AzulTienda))
        }
        Text("%,d de %,d m.".format(estado.distanciaMetros.toInt(), estado.objetivoMetros.toInt()), style = arvoNormal(14), color = ColoresTF.Blanco)
    }
}

@Composable
private fun TextoEstado(estado: EstadoCarrera, sinPermiso: Boolean) {
    val texto = when (estado.fase) {
        Fase.LISTA -> if (sinPermiso) null else "Tu recorrido se registra aunque bloquees el teléfono."
        Fase.CORRIENDO -> "La carrera sigue registrándose aunque bloquees el teléfono."
        Fase.DISTANCIA_INSUFICIENTE ->
            "Necesitas al menos ${estado.objetivoMetros.toInt()} m para completar la misión. Puedes descartar y volver a intentarlo."
        Fase.GUARDANDO -> "Guardando tu carrera…"
        Fase.RESULTADO -> null
    } ?: return
    Text(texto, style = arvo(14), color = ColoresTF.Blanco, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp))
}

/**
 * La ruta dibujada sobre un panel claro con cuadrícula (sin calles): punto rojo donde empezaste
 * y tu luchador donde vas. Sombra dura y picos oscuros en dos esquinas, como el mapa de iOS
 * (`CarreraView.mapaRecorrido` + `RouteMapView`).
 */
@Composable
private fun MapaRecorrido(ruta: List<PuntoGps>, luchador: Int, alto: Dp) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(alto)) {
        Box(Modifier.matchParentSize().offset(8.dp, 10.dp).background(ColoresTF.AzulNoche))
        Image(painterResource(R.drawable.e_irregular), null, Modifier.size(50.dp, 60.dp).offset((-18).dp, (-20).dp).rotate(-20f))
        Image(painterResource(R.drawable.e_irregular), null, Modifier.align(Alignment.BottomEnd).size(50.dp, 60.dp).offset(22.dp, 26.dp))
        Box(
            Modifier.matchParentSize().clipToBounds().background(ColoresTF.CelesteClaro)
                .semantics { contentDescription = if (ruta.size > 1) "Mapa de tu recorrido" else "Mapa sin recorrido todavía" },
        ) {
            val proyeccion = remember(ruta) { ProyeccionRuta.de(ruta) }
            Canvas(Modifier.matchParentSize()) {
                // Cuadrícula tenue para que se sienta mapa.
                val paso = 28.dp.toPx()
                var x = 0f
                while (x < size.width) { drawLine(Color.White.copy(alpha = 0.45f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx()); x += paso }
                var y = 0f
                while (y < size.height) { drawLine(Color.White.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += paso }
                if (proyeccion == null) return@Canvas
                val margen = 36.dp.toPx()
                val puntos = ruta.map { proyeccion.enPantalla(it, size.width, size.height, margen) }
                if (puntos.size > 1) {
                    val camino = Path().apply {
                        moveTo(puntos.first().x, puntos.first().y)
                        puntos.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(camino, ColoresTF.AzulNoche.copy(alpha = 0.35f), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(camino, ColoresTF.Rojo, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                drawCircle(Color.White, 7.dp.toPx(), puntos.first())
                drawCircle(ColoresTF.Rojo, 5.dp.toPx(), puntos.first())
            }
            // El luchador en su círculo, sobre el último punto.
            if (proyeccion != null) {
                Layout(content = {
                    Box(
                        Modifier.size(48.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape).border(3.dp, Color.Red, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { ImagenPixel(luchador, 34.dp) }
                }, modifier = Modifier.matchParentSize()) { medibles, restricciones ->
                    val p = medibles.first().measure(restricciones.copy(minWidth = 0, minHeight = 0))
                    val donde = proyeccion.enPantalla(ruta.last(), restricciones.maxWidth.toFloat(), restricciones.maxHeight.toFloat(), 36.dp.toPx())
                    layout(restricciones.maxWidth, restricciones.maxHeight) {
                        // Anclado abajo, como la anotación de iOS.
                        p.place(IntOffset((donde.x - p.width / 2).toInt(), (donde.y - p.height).toInt()))
                    }
                }
            }
            if (ruta.isEmpty()) {
                Text(
                    "Esperando GPS preciso; busca un espacio abierto para mejorar la señal.",
                    style = arvo(12), color = ColoresTF.AzulNoche, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp, start = 32.dp, end = 32.dp)
                        .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * Pasa latitud y longitud a la pantalla: encuadra la ruta con aire (×1.7 y al menos ~200 m,
 * como iOS) y corrige la longitud por la latitud para que no salga estirada.
 */
private class ProyeccionRuta(private val centroLat: Double, private val centroLon: Double, private val spanY: Double, private val spanX: Double) {
    fun enPantalla(p: PuntoGps, ancho: Float, alto: Float, margen: Float): Offset {
        val escala = minOf((ancho - 2 * margen) / spanX, (alto - 2 * margen) / spanY)
        val x = ancho / 2 + (p.longitud - centroLon) * cos(Math.toRadians(centroLat)) * escala
        val y = alto / 2 - (p.latitud - centroLat) * escala
        return Offset(x.toFloat(), y.toFloat())
    }

    companion object {
        fun de(ruta: List<PuntoGps>): ProyeccionRuta? {
            if (ruta.isEmpty()) return null
            val minLat = ruta.minOf { it.latitud }
            val maxLat = ruta.maxOf { it.latitud }
            val minLon = ruta.minOf { it.longitud }
            val maxLon = ruta.maxOf { it.longitud }
            val centroLat = (minLat + maxLat) / 2
            val factor = cos(Math.toRadians(centroLat))
            return ProyeccionRuta(
                centroLat, (minLon + maxLon) / 2,
                spanY = max((maxLat - minLat) * 1.2, 0.002),
                spanX = max((maxLon - minLon) * factor * 1.2, 0.002),
            )
        }
    }
}

// MARK: - Resumen al terminar

@Composable
private fun Resumen(estado: EstadoCarrera, luchador: Int) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Resumen de actividad", style = arvo(16), color = ColoresTF.Blanco)
        Separador()
        MapaRecorrido(estado.recorrido.ruta, luchador, 205.dp)
        Spacer(Modifier.height(8.dp))
        val inicio = estado.inicio ?: Instant.now()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(CuentasCarrera.tituloActividad(inicio.atZone(ZoneId.systemDefault()).toLocalTime()), style = arvo(15), color = ColoresTF.Blanco)
            DatosActividad(inicio, estado.ubicacionInicio)
        }
        Separador()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MetricaResumen("Distancia", "%.2f km".format(Locale.US, estado.distanciaMetros / 1_000))
            MetricaResumen("Velocidad", "%.1f km/h".format(Locale.US, estado.velocidadPromedioKmh))
            MetricaResumen("Tiempo", CuentasCarrera.formatoTiempo(estado.segundos) + " hrs.")
        }
        Separador()
        if (estado.otrasCarreras.isNotEmpty()) {
            TituloGrande("Otras actividades", 40)
            estado.otrasCarreras.forEach { FilaOtraCarrera(it, luchador) }
        }
    }
}

@Composable
private fun Separador() = Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.15f)))

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))
private val FORMATO_HORA = DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("es-MX"))

/** "5 nov 2026  |  7:05 a.m.  |  Centro, Puebla". */
@Composable
private fun DatosActividad(fecha: Instant, ubicacion: String?) {
    val local = fecha.atZone(ZoneId.systemDefault())
    val partes = listOfNotNull(FORMATO_FECHA.format(local).replace(".", ""), FORMATO_HORA.format(local), ubicacion)
    Text(partes.joinToString("  |  "), style = arvoNormal(12), color = ColoresTF.Blanco, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun MetricaResumen(titulo: String, valor: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(titulo, style = arvoNormal(12), color = ColoresTF.Blanco)
        TextoConSombra(valor, pirata(26), colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 3.dp))
    }
}

@Composable
private fun FilaOtraCarrera(carrera: RegistroCarrera, luchador: Int) {
    Row(
        Modifier.fillMaxWidth().fondoFranja().padding(horizontal = 14.dp, vertical = 6.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ImagenPixel(carrera.luchadorImagen?.let { AssetsIos.imagen(it) } ?: luchador, 50.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(CuentasCarrera.tituloActividad(carrera.fecha.atZone(ZoneId.systemDefault()).toLocalTime()), style = arvo(15), color = ColoresTF.Blanco)
            DatosActividad(carrera.fecha, carrera.ubicacion)
        }
    }
}

// MARK: - Previews

/** Una vuelta en zigzag por el Centro de Puebla, como el resumen de prueba de iOS. */
private val rutaPrueba = List(12) { paso -> PuntoGps(19.0414 + paso * 0.0004, -98.2063 + (paso % 3) * 0.0003, 5.0, paso * 5_000L) }

@Preview(heightDp = 900)
@Composable
private fun CarreraCorriendoPreview() = TiempoFueraTheme {
    Box(Modifier.background(ColoresTF.FondoMisiones)) {
        Carrera(
            EstadoCarrera(fase = Fase.CORRIENDO, recorrido = RecorridoCarrera(distanciaMetros = 640.0, ruta = rutaPrueba), velocidadKmh = 9.4, segundos = 312),
            R.drawable.ringo, false, {}, {}, {}, {}, {},
        )
    }
}

@Preview(heightDp = 1200)
@Composable
private fun CarreraResumenPreview() = TiempoFueraTheme {
    val ahora = Instant.parse("2026-11-05T13:05:00Z")
    Box(Modifier.background(ColoresTF.FondoMisiones)) {
        Carrera(
            EstadoCarrera(
                fase = Fase.RESULTADO, recorrido = RecorridoCarrera(distanciaMetros = 1_230.0, ruta = rutaPrueba), segundos = 642, inicio = ahora,
                ubicacionInicio = "Centro, Puebla",
                otrasCarreras = listOf(
                    RegistroCarrera(fecha = ahora.minusSeconds(86_400), distanciaMetros = 2_000.0, velocidadPromedioKmh = 9.0, luchadorImagen = "Katita", ubicacion = "Cholula, Puebla"),
                    RegistroCarrera(fecha = ahora.minusSeconds(200_000), distanciaMetros = 1_500.0, velocidadPromedioKmh = 8.0),
                ),
            ),
            R.drawable.ringo, false, {}, {}, {}, {}, {},
        )
    }
}
