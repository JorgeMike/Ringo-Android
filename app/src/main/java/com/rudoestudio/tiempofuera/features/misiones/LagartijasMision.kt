package com.rudoestudio.tiempofuera.features.misiones

import kotlin.math.max
import com.rudoestudio.tiempofuera.domain.misiones.PuntoPose
import com.rudoestudio.tiempofuera.domain.misiones.PosicionLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.PoseCuerpo
import com.rudoestudio.tiempofuera.domain.misiones.ContadorLagartijasCuerpo
import com.rudoestudio.tiempofuera.BuildConfig
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.PoseDetection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.tween
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.SeccionRecompensas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RelojMision
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas.Estado
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import kotlinx.coroutines.delay
import java.time.Instant
import java.util.concurrent.Executors

/**
 * Lagartijas (M6.9, rehecha en M16.9): el celular de pie en el piso, recargado en la pared; la
 * cámara de enfrente ve tu cuerpo, dibuja el esqueleto y cuenta cada vez que tus hombros bajan
 * hasta tus manos y vuelven a subir. Con meta (15 lagartijas) o con tiempo (las que salgan en
 * un minuto, cada una paga). En iOS: `LagartijasView` + `CamaraPreviewManager`.
 */
@Composable
internal fun LagartijasMision(mision: Mision, luchador: Int?, alGuardarMarca: (Instant, Int) -> Unit, alReclamar: (Int) -> Unit) {
    val contexto = LocalContext.current
    var permiso by remember { mutableStateOf(tienePermisoCamara(contexto)) }
    var negado by remember { mutableStateOf(false) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        permiso = ok
        negado = !ok
    }
    LaunchedEffect(Unit) { if (!permiso) pedir.launch(Manifest.permission.CAMERA) }

    if (!permiso) {
        SinCamara(negado, alPedir = { pedir.launch(Manifest.permission.CAMERA) })
        return
    }
    Lagartijas(mision, luchador, alGuardarMarca, alReclamar)
}

@Composable
private fun Lagartijas(mision: Mision, luchador: Int?, alGuardarMarca: (Instant, Int) -> Unit, alReclamar: (Int) -> Unit) {
    val haptics = LocalHaptics.current
    val contexto = LocalContext.current
    val camara = remember { CamaraLagartijas(contexto) }
    var sesion by remember { mutableStateOf(SesionLagartijas.para(mision)) }
    var contador by remember { mutableStateOf(ContadorLagartijasCuerpo()) }
    // Lo que se dibuja: con una gracia de un segundo para que "NO TE VEO" no parpadee.
    var pose by remember { mutableStateOf<PoseCuerpo?>(null) }
    var ultimaVisible by remember { mutableStateOf<Pair<PoseCuerpo, Double>?>(null) }
    var diagnostico by remember { mutableStateOf("") }
    var inicio by remember { mutableStateOf<Instant?>(null) }
    val enCurso by rememberUpdatedState(sesion.enCurso)
    val cuerpoVisible = pose?.cuerpoVisible == true

    PublicarProgresoPelea(if (sesion.completado) 1f else sesion.progreso)

    SensorPosicion { dePie -> sesion = sesion.posicion(dePie) }
    // El esqueleto se calcula siempre (ayuda a acomodarse antes de comenzar); solo cuenta ya empezada.
    DetectorPose(camara) { detectada ->
        val tiempo = SystemClock.elapsedRealtime() / 1000.0
        val ultima = ultimaVisible
        pose = when {
            detectada?.cuerpoVisible == true -> detectada.also { ultimaVisible = it to tiempo }
            ultima != null && tiempo - ultima.second < GRACIA_VISIBILIDAD_SEG -> ultima.first
            else -> detectada
        }
        // El conteo usa solo lo que se ve de verdad en este cuadro (uno sin brazos no cuenta ni reinicia).
        if (enCurso) {
            val cuenta = contador.registrar(detectada, tiempo)
            if (BuildConfig.DEBUG) {
                diagnostico = "altura %.2f · arriba %.2f · %s · %s".format(
                    contador.suavizada ?: -1f, contador.alturaArriba, if (contador.abajo) "ABAJO" else "arriba",
                    if (detectada?.cuerpoVisible == true) "brazo visto" else "sin brazo",
                )
            }
            if (cuenta) {
                haptics.impacto(EstiloImpacto.MEDIO)
                sesion = sesion.repeticion()
            }
        }
    }

    LaunchedEffect(sesion.enCurso) {
        if (!sesion.enCurso) return@LaunchedEffect
        while (sesion.enCurso && sesion.conTiempo) {
            delay(1_000)
            sesion = sesion.segundo()
        }
    }
    LaunchedEffect(sesion.completado) {
        if (!sesion.completado) return@LaunchedEffect
        haptics.impacto(EstiloImpacto.FUERTE)
        inicio?.let { alGuardarMarca(it, sesion.repeticiones) }
    }

    val borde by animateColorAsState(
        when (sesion.estado) {
            Estado.EN_PROGRESO -> if (cuerpoVisible) ColoresTF.Verde else ColoresTF.Amarillo
            Estado.POSICION_INVALIDA -> ColoresTF.Rojo
            Estado.LISTO, Estado.COMPLETADO -> ColoresTF.Verde
            Estado.VERIFICANDO_POSICION -> ColoresTF.Blanco
        },
        tween(150),
        label = "borde",
    )

    Column(Modifier.fillMaxSize().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (LocalPelea.current == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImagenPixel(luchador ?: R.drawable.ringo, 120.dp, Modifier.rotate(-12f))
                Titulo("Ejercita", "ese cuerpo", Modifier.offset(x = (-40).dp))
            }
        }
        // La cámara ocupa todo lo que queda: el aviso va dentro y el contador cuelga abajo.
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .heightIn(min = 320.dp)
                .padding(start = 28.dp, end = 28.dp, top = 8.dp, bottom = 34.dp),
        ) {
            // La sombra negra chueca detrás de la cámara, como en iOS.
            Box(Modifier.matchParentSize().offset(10.dp, 15.dp).rotate(-2f).background(Color.Black, DiagonalShape(18.dp)))
            Box(
                Modifier
                    .matchParentSize()
                    .shadow(if (cuerpoVisible) 12.dp else 0.dp, ambientColor = borde, spotColor = borde)
                    .clipToBounds()
                    .border(if (cuerpoVisible) 5.dp else 3.dp, borde),
            ) {
                VistaCamara(camara, Modifier.fillMaxSize())
                pose?.let { Esqueleto(it, Modifier.fillMaxSize(), if (it.cuerpoVisible) ColoresTF.Verde else ColoresTF.Amarillo) }
                if (diagnostico.isNotEmpty()) {
                    // Solo en debug: los números del conteo, para calibrar en el teléfono.
                    Text(
                        diagnostico,
                        style = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).padding(end = 90.dp).background(Color.Black.copy(alpha = 0.6f)).padding(6.dp),
                    )
                }
                // Va sobre el video: el aviso y el reloj, un poco más chicos.
                Column(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .graphicsLayer { scaleX = 0.85f; scaleY = 0.85f; transformOrigin = TransformOrigin(0.5f, 0f) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AvisoMisionVista(
                        AvisoMision.lagartijas(sesion.estado, sesion.conTiempo, sesion.repeticiones, cuerpoVisible),
                        Modifier.padding(horizontal = 12.dp),
                    )
                    sesion.restante?.let { TextoConSombra(RelojMision.formato(it), arvo(24), colorSombra = ColoresTF.Amarillo) }
                }
            }
            ContadorLagartijas(
                sesion.repeticiones, sesion.objetivo,
                Modifier.align(Alignment.BottomEnd).offset(14.dp, 34.dp).graphicsLayer {
                    scaleX = 0.8f; scaleY = 0.8f; transformOrigin = TransformOrigin(1f, 1f)
                },
            )
        }
        if (sesion.conTiempo) {
            val r = mision.recompensaVisible.multiplicada(sesion.unidadesRecompensa)
            SeccionRecompensas(r.puntosPoder, r.monedas, r.exp)
        }
        // Reserva el lugar del botón aunque no haya: la cámara no brinca ni queda baja.
        Box(Modifier.height(66.dp).padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
            when (sesion.estado) {
                Estado.LISTO -> BotonL(ColoresTF.Verde, "COMENZAR", alTocar = {
                    contador = ContadorLagartijasCuerpo()
                    inicio = Instant.now()
                    sesion = sesion.iniciar()
                })
                Estado.COMPLETADO -> BotonL(ColoresTF.Amarillo, "RECLAMAR RECOMPENSA", alTocar = { alReclamar(sesion.unidadesRecompensa) })
                else -> Unit
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Si se pierden los brazos menos que esto, se queda el último esqueleto. En iOS: `graciaVisibilidad`. */
private const val GRACIA_VISIBILIDAD_SEG = 1.0

/** Avisa si el celular está de pie, con el sensor de gravedad. En iOS: `iniciarDeteccionPosicion`. */
@Composable
private fun SensorPosicion(alCambiar: (Boolean) -> Unit) {
    val contexto = LocalContext.current
    val alCambiarActual by rememberUpdatedState(alCambiar)
    DisposableEffect(Unit) {
        val gestor = contexto.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = gestor.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: gestor.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var ultima: Boolean? = null
        val oyente = object : SensorEventListener {
            override fun onSensorChanged(evento: SensorEvent) {
                val dePie = PosicionLagartijas.dePie(evento.values[1])
                if (dePie != ultima) {
                    ultima = dePie
                    alCambiarActual(dePie)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, precision: Int) = Unit
        }
        if (sensor == null) alCambiarActual(true) else gestor.registerListener(oyente, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { gestor.unregisterListener(oyente) }
    }
}

/** La cámara frontal: el controlador (análisis de cuadros) y su vista previa (en espejo, 4:3). */
private class CamaraLagartijas(contexto: Context) {
    val controlador = LifecycleCameraController(contexto).apply {
        cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
        setEnabledUseCases(LifecycleCameraController.IMAGE_ANALYSIS)
    }
    val vista = PreviewView(contexto).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
}

/** La vista previa de la cámara frontal. */
@Composable
private fun VistaCamara(camara: CamaraLagartijas, modifier: Modifier) {
    AndroidView(factory = { camara.vista.apply { controller = camara.controlador } }, modifier = modifier)
}

/**
 * Prende la cámara frontal y, en cada cuadro, manda el esqueleto que ve (o `null`). ML Kit Pose
 * en modo de video; si sigue con el cuadro anterior, este se tira (llegan ~30 por segundo).
 * En iOS: `SensorLagartijasCuerpoService.procesarFrame`.
 */
@Composable
private fun DetectorPose(camara: CamaraLagartijas, alDetectar: (PoseCuerpo?) -> Unit) {
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    val alDetectarActual by rememberUpdatedState(alDetectar)
    DisposableEffect(ciclo) {
        val detector = PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
        val hilo = Executors.newSingleThreadExecutor()
        val principal = ContextCompat.getMainExecutor(contexto)
        camara.controlador.imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
        camara.controlador.setImageAnalysisAnalyzer(hilo) { imagen -> analizar(imagen, detector) { pose -> principal.execute { alDetectarActual(pose) } } }
        camara.controlador.bindToLifecycle(ciclo)
        onDispose {
            camara.controlador.clearImageAnalysisAnalyzer()
            camara.controlador.unbind()
            detector.close()
            hilo.shutdown()
        }
    }
}

/** De los puntos de ML Kit a las articulaciones del esqueleto (el cuello sale entre los hombros). */
private val ARTICULACIONES_MLKIT = mapOf(
    PoseLandmark.NOSE to PoseCuerpo.Articulacion.CABEZA,
    PoseLandmark.LEFT_SHOULDER to PoseCuerpo.Articulacion.HOMBRO_IZQ,
    PoseLandmark.LEFT_ELBOW to PoseCuerpo.Articulacion.CODO_IZQ,
    PoseLandmark.LEFT_WRIST to PoseCuerpo.Articulacion.MUNECA_IZQ,
    PoseLandmark.LEFT_HIP to PoseCuerpo.Articulacion.CADERA_IZQ,
    PoseLandmark.LEFT_KNEE to PoseCuerpo.Articulacion.RODILLA_IZQ,
    PoseLandmark.LEFT_ANKLE to PoseCuerpo.Articulacion.TOBILLO_IZQ,
    PoseLandmark.RIGHT_SHOULDER to PoseCuerpo.Articulacion.HOMBRO_DER,
    PoseLandmark.RIGHT_ELBOW to PoseCuerpo.Articulacion.CODO_DER,
    PoseLandmark.RIGHT_WRIST to PoseCuerpo.Articulacion.MUNECA_DER,
    PoseLandmark.RIGHT_HIP to PoseCuerpo.Articulacion.CADERA_DER,
    PoseLandmark.RIGHT_KNEE to PoseCuerpo.Articulacion.RODILLA_DER,
    PoseLandmark.RIGHT_ANKLE to PoseCuerpo.Articulacion.TOBILLO_DER,
)

/**
 * Probabilidad mínima de que el punto esté en la imagen para usarlo. ML Kit siempre da los 33
 * puntos (inventa los que no ve): por eso es más alta que la confianza de Vision en iOS (0.15).
 * Se calibra en el teléfono con el diagnóstico de debug.
 */
private const val PROBABILIDAD_MINIMA = 0.3f

@OptIn(ExperimentalGetImage::class)
private fun analizar(imagen: ImageProxy, detector: PoseDetector, alDetectar: (PoseCuerpo?) -> Unit) {
    val media = imagen.image ?: run { imagen.close(); return }
    val rotacion = imagen.imageInfo.rotationDegrees
    // La imagen "derecha": rotada 90° o 270°, ancho y alto se cambian.
    val ancho = (if (rotacion % 180 == 0) imagen.width else imagen.height).toFloat()
    val alto = (if (rotacion % 180 == 0) imagen.height else imagen.width).toFloat()
    detector.process(InputImage.fromMediaImage(media, rotacion))
        .addOnSuccessListener { pose ->
            val puntos = mutableMapOf<PoseCuerpo.Articulacion, PuntoPose>()
            for ((marca, articulacion) in ARTICULACIONES_MLKIT) {
                val punto = pose.getPoseLandmark(marca) ?: continue
                if (punto.inFrameLikelihood < PROBABILIDAD_MINIMA) continue
                val x = punto.position.x / ancho
                val y = punto.position.y / alto
                if (x !in 0f..1f || y !in 0f..1f) continue
                // En espejo, como la vista previa de la cámara frontal: el esqueleto cae encima del cuerpo.
                puntos[articulacion] = PuntoPose(1 - x, y)
            }
            val izq = puntos[PoseCuerpo.Articulacion.HOMBRO_IZQ]
            val der = puntos[PoseCuerpo.Articulacion.HOMBRO_DER]
            if (izq != null && der != null) puntos[PoseCuerpo.Articulacion.CUELLO] = PuntoPose((izq.x + der.x) / 2, (izq.y + der.y) / 2)
            alDetectar(if (puntos.isEmpty()) null else PoseCuerpo(puntos))
        }
        .addOnFailureListener { AppLogger.error(it, "LagartijasMision") }
        .addOnCompleteListener { imagen.close() }
}

/**
 * El esqueleto sencillo encima de la cámara: huesos y articulaciones. Los hombros van
 * resaltados porque son los que cuentan la lagartija. El video es 3:4 y la vista previa lo
 * llena recortando las orillas: los puntos se acomodan igual para caer sobre el cuerpo. En
 * iOS: `EsqueletoView`.
 */
@Composable
internal fun Esqueleto(pose: PoseCuerpo, modifier: Modifier = Modifier, color: Color = ColoresTF.Verde) {
    Canvas(modifier.semantics { invisibleToUser() }) {
        val escala = max(size.width / 3f, size.height / 4f)
        val video = Size(3f * escala, 4f * escala)
        val origen = Offset((size.width - video.width) / 2, (size.height - video.height) / 2)
        fun punto(a: PoseCuerpo.Articulacion) = pose.puntos[a]?.let { Offset(origen.x + it.x * video.width, origen.y + it.y * video.height) }
        val huesos = PoseCuerpo.HUESOS.mapNotNull { (a, b) -> punto(a)?.let { pa -> punto(b)?.let { pb -> pa to pb } } }
        for ((pa, pb) in huesos) drawLine(Color.Black.copy(alpha = 0.5f), pa, pb, 7.dp.toPx(), StrokeCap.Round)
        for ((pa, pb) in huesos) drawLine(color, pa, pb, 4.dp.toPx(), StrokeCap.Round)
        for (articulacion in PoseCuerpo.Articulacion.entries) {
            val p = punto(articulacion) ?: continue
            val hombro = articulacion == PoseCuerpo.Articulacion.HOMBRO_IZQ || articulacion == PoseCuerpo.Articulacion.HOMBRO_DER
            val radio = (if (hombro) 8 else 4.5f).let { it.toFloat().dp.toPx() }
            drawCircle(if (hombro) ColoresTF.Amarillo else Color.White, radio, p)
            drawCircle(Color.Black, radio, p, style = Stroke(1.5.dp.toPx()))
        }
    }
}

private fun tienePermisoCamara(contexto: Context) =
    ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** Sin cámara no se puede contar: se explica y se vuelve a pedir (o se manda a Ajustes). */
@Composable
private fun SinCamara(negado: Boolean, alPedir: () -> Unit) {
    val contexto = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text("📷", style = pirata(56))
        TextoContorno(
            "Para contar tus lagartijas necesitamos ver tus hombros y tus manos con la cámara de enfrente. Nada se graba ni se guarda.",
            arvo(18), ColoresTF.Blanco, Color.Black, 2.dp, alineacion = TextAlign.Center,
        )
        if (negado) {
            BotonL(ColoresTF.Amarillo, "ABRIR AJUSTES", alTocar = {
                contexto.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", contexto.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            })
        }
        BotonL(ColoresTF.Verde, "DAR PERMISO", alTocar = alPedir)
    }
}
