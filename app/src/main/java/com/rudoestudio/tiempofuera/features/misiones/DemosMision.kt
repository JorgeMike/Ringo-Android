package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.ConLetraFija
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IndicadorTiempo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TemporizadorBadges
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.centrarEn
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.SeguimientoApps
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.features.ligas.PunoDemo

// Las réplicas de los tutoriales de misión (M15.4, iOS 1.2): la misión en pequeño, jugándose
// sola en bucle según su guion (GuionesDemo.kt). Cada una se dibuja a 300 × 400 y se encoge
// al 55 %. En iOS: los `Demo*View`.

private const val ESCALA_DEMO = 0.55f
private val ANCHO_REAL = 300.dp
private val ALTO_REAL = 400.dp

/** Los tipos que ya tienen demo; los demás siguen con el texto de instrucciones. */
internal fun tieneDemo(tipo: TipoMision?): Boolean = tipo in setOf(
    TipoMision.TIEMPO, TipoMision.ACCIONES, TipoMision.ESCENA, TipoMision.LAGARTIJAS,
    TipoMision.TOMAR_FOTO, TipoMision.MEDITACION, TipoMision.SECUENCIA, TipoMision.TRACKING,
)

/** La demo de cada tipo de misión. En iOS: `MisionPreviaView.demo`. */
@Composable
internal fun DemoMision(mision: Mision, luchador: Int) = ConLetraFija {
    val c = mision.configuracion
    when (mision.tipoMision) {
        TipoMision.TIEMPO -> DemoTiempoVista(c, luchador)
        TipoMision.MEDITACION -> DemoMeditacionVista(c, luchador)
        TipoMision.ACCIONES -> DemoAccionesVista(c, luchador)
        TipoMision.SECUENCIA -> DemoSecuenciaVista(c)
        TipoMision.ESCENA -> DemoEscenaVista()
        TipoMision.LAGARTIJAS -> DemoLagartijasVista(c)
        TipoMision.TOMAR_FOTO -> DemoTomarFotoVista(c)
        TipoMision.TRACKING -> DemoSeguimientoVista(mision, luchador)
        else -> Unit
    }
}

/**
 * El marco de cada réplica: corre el reloj (segundos desde que apareció), dibuja a 300 × 400 y
 * lo encoge al 55 %. Es solo de vista: no recibe toques ni se lee en voz alta.
 */
@Composable
private fun ReplicaDemo(contenido: @Composable BoxScope.(t: Double) -> Unit) {
    var t by remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(Unit) {
        val inicio = withFrameNanos { it }
        while (true) withFrameNanos { t = (it - inicio) / 1e9 }
    }
    Box(Modifier.size(ANCHO_REAL * ESCALA_DEMO, ALTO_REAL * ESCALA_DEMO).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                // Se dibuja completa y luego se encoge: con `size` el padre la aplastaría.
                .requiredSize(ANCHO_REAL, ALTO_REAL)
                .graphicsLayer {
                    scaleX = ESCALA_DEMO
                    scaleY = ESCALA_DEMO
                    transformOrigin = TransformOrigin.Center
                },
        ) { contenido(t) }
    }
}

/** El botón grande de la réplica, con la mano encima cuando le toca. */
@Composable
private fun BotonDemo(color: Color, texto: String, hundido: Boolean, puno: Pair<Double, Boolean>?, habilitado: Boolean = true) {
    Box(Modifier.fillMaxWidth().height(66.dp), contentAlignment = Alignment.Center) {
        BotonL(color, texto, alTocar = {}, habilitado = true, hundido = hundido, modifier = Modifier.saturacion(if (habilitado) 1f else 0.3f))
        puno?.let { (acercamiento, presionando) ->
            PunoDemo(acercamiento, presionando, Modifier.align(Alignment.CenterEnd).offset(10.dp, 24.dp))
        }
    }
}

/** El reloj entre líneas decorativas, como en la misión. */
@Composable
private fun RelojDemo(texto: String) {
    Row(Modifier.offset(y = (-32).dp), verticalAlignment = Alignment.CenterVertically) {
        LineaDecorativa(espejada = false)
        TemporizadorBadges(texto)
        LineaDecorativa(espejada = true)
    }
}

/** "x3" que salta al sumar una vuelta. */
@Composable
private fun UnidadesDemo(unidades: Int, modifier: Modifier) {
    Crossfade(unidades, modifier, label = "unidades") { u ->
        if (u > 0) TextoContorno("x$u", pirata(44), ColoresTF.Amarillo, Color.Black, 1.5.dp, Modifier.rotate(-4f))
    }
}

// region Tiempo y meditación

/** El botón del reloj (iniciar, reclamar o terminar y reclamar). [enCurso]: lo que va mientras corre. */
@Composable
private fun BotonReloj(f: DemoTiempo.Fotograma, enCurso: String?) {
    val puno = f.acercamientoPuno to f.presionando
    when (f.boton) {
        DemoTiempo.Boton.INICIAR -> BotonDemo(ColoresTF.Verde, "INICIAR", f.presionando, puno)
        DemoTiempo.Boton.RECLAMAR -> BotonDemo(ColoresTF.Amarillo, "RECLAMAR RECOMPENSA", f.presionando, puno)
        DemoTiempo.Boton.TERMINAR -> BotonDemo(ColoresTF.Amarillo, "TERMINAR Y RECLAMAR", f.presionando, puno, habilitado = f.botonActivo)
        null -> if (enCurso != null) BotonDemo(ColoresTF.Amarillo, enCurso, false, puno) else Box(Modifier.height(66.dp))
    }
}

/** En iOS: `DemoTiempoView`. */
@Composable
private fun DemoTiempoVista(c: ConfiguracionMision, luchador: Int) = ReplicaDemo { t ->
    val f = DemoTiempo.fotograma(t, c.duracionSegundos ?: 30, c.segundosParaRecompensa)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(ColoresTF.Azul)
                val grosor = 14.dp.toPx()
                drawArc(
                    Color.White, -90f, 360f * f.progreso.toFloat(), useCenter = false,
                    topLeft = Offset(grosor / 2, grosor / 2), size = Size(size.width - grosor, size.height - grosor),
                    style = Stroke(grosor, cap = StrokeCap.Round),
                )
            }
            LuchadorTrotando(luchador, f.corriendo, altura = 180.dp)
            GotasDeSudor(f.corriendo)
            UnidadesDemo(f.unidades, Modifier.align(Alignment.TopEnd))
        }
        RelojDemo(f.reloj)
        Spacer(Modifier.weight(1f))
        BotonReloj(f, enCurso = null)
    }
}

/** En iOS: `DemoMeditacionView`. */
@Composable
private fun DemoMeditacionVista(c: ConfiguracionMision, luchador: Int) = ReplicaDemo { t ->
    val f = DemoTiempo.fotograma(t, c.duracionSegundos ?: 30, c.segundosParaRecompensa)
    val r = if (f.corriendo) DemoMeditacion.respiracion(t).toFloat() else 0f
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(230.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha = 0.3f), style = Stroke(3.dp.toPx()))
                drawCircle(ColoresTF.Celeste.copy(alpha = 0.25f + 0.6f * r), radius = size.minDimension / 2 * (0.65f + 0.35f * r))
            }
            ImagenPixel(luchador, 150.dp, Modifier.graphicsLayer { val e = 0.95f + 0.13f * r; scaleX = e; scaleY = e })
            if (c.segundosParaRecompensa != null) UnidadesDemo(f.unidades, Modifier.align(Alignment.TopEnd))
        }
        RelojDemo(f.reloj)
        Text(
            if (f.corriendo) (if (DemoMeditacion.inhalando(t)) "Inhala" else "Exhala") else "Listo",
            style = arvo(20), color = ColoresTF.Blanco, modifier = Modifier.offset(y = (-22).dp),
        )
        Spacer(Modifier.weight(1f))
        BotonReloj(f, enCurso = "PAUSAR")
    }
}

// endregion

/** En iOS: `DemoAccionesView`. */
@Composable
private fun DemoAccionesVista(c: ConfiguracionMision, luchador: Int) = ReplicaDemo { t ->
    val f = DemoAcciones.fotograma(t, c.cantidadObjetivo ?: 5)
    Column(Modifier.fillMaxSize().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        val s = f.sentadilla.toFloat()
        ImagenPixel(
            luchador, 150.dp,
            Modifier.graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = 1 + s * 0.08f
                scaleY = 1 - s * 0.18f
            },
        )
        Row(Modifier.graphicsLayer { scaleX = 1.25f; scaleY = 1.25f }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TemporizadorBadges("${f.contador}")
            Text("/", style = pirata(40), color = ColoresTF.Blanco)
            TemporizadorBadges("${f.meta}")
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
            if (f.completado) {
                BotonDemo(
                    ColoresTF.Amarillo, "RECLAMAR", f.objetivoPuno == DemoAcciones.Objetivo.RECLAMAR && f.presionando,
                    (f.acercamientoPuno to f.presionando).takeIf { f.objetivoPuno == DemoAcciones.Objetivo.RECLAMAR },
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    BotonS(ColoresTF.Amarillo, IconoBotonS.ABAJO, alTocar = {}, escala = 1.5f, habilitado = f.contador > 0)
                    Box {
                        BotonS(ColoresTF.Verde, IconoBotonS.ARRIBA, alTocar = {}, escala = 1.5f, hundido = f.presionando)
                        if (f.objetivoPuno == DemoAcciones.Objetivo.SUBIR) {
                            PunoDemo(f.acercamientoPuno, f.presionando, Modifier.align(Alignment.Center).offset(22.dp, 20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** En iOS: `DemoSecuenciaView`. */
@Composable
private fun DemoSecuenciaVista(c: ConfiguracionMision) = ReplicaDemo { t ->
    val tambores = (c.numTambores ?: 4).coerceAtLeast(1)
    val rondas = (c.numSecuencias ?: 2).coerceAtLeast(1)
    val f = DemoSecuencia.fotograma(t, tambores, rondas)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().height(80.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) { AvisoMisionVista(AvisoMision.secuencia(f.estado)) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BadgeIndicador("${f.rondasCompletadas} / $rondas", modifier = Modifier.graphicsLayer { scaleX = 0.7f; scaleY = 0.7f })
            }
        }
        TamboresDemo(f, tambores)
        IndicadorTiempo(
            f.fraccionTiempo.toFloat(), f.segundosRestantes,
            color = when {
                f.fraccionTiempo < 0.25 -> Color.Red
                f.fraccionTiempo < 0.5 -> ColoresTF.Amarillo
                else -> ColoresTF.Verde
            },
            modifier = Modifier.alpha(if (f.estado == EstadoSecuencia.TURNO) 1f else 0f),
        )
        Spacer(Modifier.weight(1f))
        if (f.estado == EstadoSecuencia.COMPLETADO) {
            BotonDemo(ColoresTF.Amarillo, "RECLAMAR", f.presionando, f.acercamientoPuno to f.presionando)
        }
    }
}

private val ALTO_TAMBORES = 200.dp
private val ESPACIO_TAMBORES = 16.dp

@Composable
private fun TamboresDemo(f: DemoSecuencia.Fotograma, tambores: Int) {
    val filas = (tambores + 1) / 2
    val alto = (ALTO_TAMBORES - ESPACIO_TAMBORES * (filas - 1)) / filas
    val ancho = minOf(alto * 144f / 120f, 110.dp)
    fun centro(i: Int) = Pair((ancho + ESPACIO_TAMBORES) * (i % 2) + ancho / 2, (alto + ESPACIO_TAMBORES) * (i / 2) + alto / 2)
    Box(Modifier.size(ancho * 2 + ESPACIO_TAMBORES, ALTO_TAMBORES)) {
        repeat(tambores) { i ->
            val (x, y) = centro(i)
            TamborVista(
                ColoresTambor[i % ColoresTambor.size], encendido = f.resaltado == i, espejado = i % 2 == 1,
                modifier = Modifier.size(ancho, alto).centrarEn(x, y),
            )
        }
        f.punoEntre?.let { p ->
            val (ax, ay) = centro(p.desde)
            val (bx, by) = centro(p.hasta)
            val k = p.k.toFloat()
            // Los nudillos sobre el tambor, no sobre el vecino.
            PunoDemo(f.acercamientoPuno, f.presionando, Modifier.centrarEn(ax + (bx - ax) * k + 12.dp, ay + (by - ay) * k + 14.dp))
        }
    }
}

/** En iOS: `DemoEscenaView`. */
@Composable
private fun DemoEscenaVista() = ReplicaDemo { t ->
    val f = DemoEscena.fotograma(t)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth().height(270.dp)) {
            MarcoEscena(Modifier) { ancho, alto ->
                StickersDemo(f, ancho, alto)
            }
        }
        IndicadorTiempo(
            f.progresoTiempo.toFloat(), f.segundos, ColoresTF.Verde,
            Modifier.alpha(if (f.fase == DemoEscena.Fase.MEMORIZANDO || f.fase == DemoEscena.Fase.COLOCANDO) 1f else 0f),
        )
        Spacer(Modifier.weight(1f))
        val puno = (f.acercamientoPuno to f.presionando).takeIf { f.punoEnEscena == null }
        when (f.boton) {
            DemoEscena.Boton.COMPROBAR -> BotonDemo(ColoresTF.Amarillo, "COMPROBAR", f.presionando, puno)
            DemoEscena.Boton.RECLAMAR -> BotonDemo(ColoresTF.Amarillo, "RECLAMAR", f.presionando, puno)
            null -> Box(Modifier.height(66.dp))
        }
    }
}

@Composable
private fun StickersDemo(f: DemoEscena.Fotograma, ancho: Dp, alto: Dp) {
    Box(Modifier.size(ancho, alto)) {
        // Los huecos de la bandeja, mientras el sticker no se ha movido de ahí.
        DemoEscena.BANDEJA.forEachIndexed { i, lugar ->
            if (f.fase == DemoEscena.Fase.COLOCANDO && f.posiciones[i] == lugar) {
                Box(Modifier.size(44.dp).centrarEn(ancho * lugar.x.toFloat(), alto * lugar.y.toFloat())) {
                    Box(Modifier.matchParentSize().offset(3.dp, 3.dp).background(Color.Black, DiagonalShape(18.dp)))
                    Box(Modifier.matchParentSize().background(Color.White, DiagonalShape(18.dp)))
                }
            }
        }
        DemoEscena.STICKERS.forEachIndexed { i, nombre ->
            val p = f.posiciones[i]
            Box(Modifier.centrarEn(ancho * p.x.toFloat(), alto * p.y.toFloat())) {
                Sticker(
                    AssetsIos.imagen(nombre) ?: R.drawable.sticker_1, escala = 0.3f,
                    modifier = Modifier.graphicsLayer { val e = if (f.arrastrando == i) 1.15f else 1f; scaleX = e; scaleY = e },
                )
                AnimatedVisibility(
                    f.fase == DemoEscena.Fase.VERIFICADO || f.fase == DemoEscena.Fase.COMPLETADO,
                    Modifier.align(Alignment.TopEnd).offset(10.dp, (-10).dp),
                    enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut(),
                ) {
                    Image(painterResource(R.drawable.check_mark), null, Modifier.size(24.dp))
                }
            }
        }
        f.punoEnEscena?.let { p ->
            // Agarra el sticker por la esquina, sin taparlo.
            PunoDemo(f.acercamientoPuno, f.presionando, Modifier.centrarEn(ancho * p.x.toFloat() + 26.dp, alto * p.y.toFloat() + 32.dp))
        }
    }
}

/** En iOS: `DemoLagartijasView`. */
@Composable
private fun DemoLagartijasVista(c: ConfiguracionMision) = ReplicaDemo { t ->
    val objetivo = c.repeticionesObjetivo?.takeIf { it > 0 } ?: if ((c.duracionSegundos ?: 0) > 0) null else 5
    val duracion = if (objetivo == null) c.duracionSegundos else null
    val f = DemoLagartijas.fotograma(t, objetivo, duracion)
    val borde = when (f.fase) {
        SesionLagartijas.Estado.VERIFICANDO_POSICION -> Color.White
        SesionLagartijas.Estado.POSICION_INVALIDA -> ColoresTF.Rojo
        SesionLagartijas.Estado.LISTO, SesionLagartijas.Estado.COMPLETADO, SesionLagartijas.Estado.EN_PROGRESO -> ColoresTF.Verde
    }
    val enCurso = f.fase == SesionLagartijas.Estado.EN_PROGRESO
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.padding(top = 8.dp, bottom = 30.dp)) {
            Box(Modifier.size(132.dp, 176.dp).offset(10.dp, 15.dp).rotate(-2f).background(Color.Black, DiagonalShape(18.dp)))
            // La cámara de pie (3:4): el piso abajo y, ya acomodado, el esqueleto haciendo lagartijas.
            Box(Modifier.size(132.dp, 176.dp).background(Color(0xFF2E2E2E)).clipToBounds().border(if (enCurso) 5.dp else 3.dp, borde)) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(0.2f).align(Alignment.BottomCenter).background(Color(0xFF474747)))
                if (f.fase != SesionLagartijas.Estado.VERIFICANDO_POSICION) {
                    Esqueleto(DemoLagartijas.pose(f.bajada), Modifier.fillMaxSize())
                }
            }
            ContadorLagartijas(
                f.repeticiones, objetivo,
                Modifier.align(Alignment.BottomEnd).offset(30.dp, 36.dp).graphicsLayer {
                    scaleX = 0.75f; scaleY = 0.75f; transformOrigin = TransformOrigin(1f, 1f)
                },
            )
        }
        f.segundosRestantes?.let { TextoConSombra("%02d:%02d".format(it / 60, it % 60), arvo(24), colorSombra = ColoresTF.Amarillo) }
        AvisoMisionVista(AvisoMision.lagartijas(f.fase, objetivo == null, f.repeticiones), Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.weight(1f))
        val puno = f.acercamientoPuno to f.presionando
        when (f.fase) {
            SesionLagartijas.Estado.LISTO -> BotonDemo(ColoresTF.Verde, "COMENZAR", f.presionando, puno)
            SesionLagartijas.Estado.COMPLETADO -> BotonDemo(ColoresTF.Amarillo, "RECLAMAR RECOMPENSA", f.presionando, puno)
            else -> Box(Modifier.height(66.dp))
        }
    }
}

/** En iOS: `DemoTomarFotoView`. */
@Composable
private fun DemoTomarFotoVista(c: ConfiguracionMision) = ReplicaDemo { t ->
    val f = DemoTomarFoto.fotograma(t)
    val encontrado = f.fase == DemoTomarFoto.Fase.ENCONTRADO
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.padding(top = 8.dp, bottom = 26.dp)) {
            val borde = if (encontrado) ColoresTF.Verde else Color.White
            Box(Modifier.size(210.dp).offset(10.dp, 15.dp).rotate(-2f).background(Color.Black, DiagonalShape(18.dp)))
            Box(
                Modifier.size(210.dp).background(ColoresTF.Celeste).clipToBounds().border(if (encontrado) 5.dp else 3.dp, borde),
                contentAlignment = Alignment.Center,
            ) {
                if (f.fase == DemoTomarFoto.Fase.SIN_FOTO || f.fase == DemoTomarFoto.Fase.CAMARA) {
                    Text("📷", style = pirata(56), color = Color.White.copy(alpha = 0.5f))
                } else {
                    Image(painterResource(R.drawable.imagen_ejemplo), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                if (f.fase == DemoTomarFoto.Fase.ANALIZANDO) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
            if (encontrado) {
                BadgeIndicador(
                    "${(f.porcentaje * 100).toInt()}%", 48,
                    Modifier.align(Alignment.BottomEnd).offset(30.dp, 36.dp).graphicsLayer {
                        scaleX = 0.75f; scaleY = 0.75f; transformOrigin = TransformOrigin(1f, 1f)
                    },
                )
            }
        }
        if (encontrado) Text("¡Color encontrado!", style = arvo(18), color = ColoresTF.Verde)
        Spacer(Modifier.weight(1f))
        val puno = (f.acercamientoPuno to f.presionando).takeIf { f.objetivoPuno == DemoTomarFoto.ObjetivoPuno.BOTON }
        when (f.fase) {
            DemoTomarFoto.Fase.SIN_FOTO, DemoTomarFoto.Fase.CAMARA -> BotonDemo(ColoresTF.Amarillo, "¡TOMAR FOTO!", f.presionando && puno != null, puno)
            DemoTomarFoto.Fase.ANALIZANDO -> BotonDemo(ColoresTF.Amarillo, "¡OTRA FOTO!", false, null, habilitado = false)
            DemoTomarFoto.Fase.ENCONTRADO -> BotonDemo(ColoresTF.Verde, "¡RECLAMAR RECOMPENSA!", f.presionando, puno)
        }
    }
    // La cámara entra encima y el disparo da un destello blanco.
    AnimatedVisibility(f.fase == DemoTomarFoto.Fase.CAMARA, enter = fadeIn(), exit = fadeOut()) {
        CamaraDemo(f, c.colorObjetivo ?: "Negro")
    }
    if (f.destello > 0) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = f.destello.toFloat())))
}

@Composable
private fun CamaraDemo(f: DemoTomarFoto.Fotograma, color: String) {
    Column(Modifier.fillMaxSize().background(Color.Black), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
            Text("BUSCA ALGO ${color.uppercase()}", style = arvo(16), color = ColoresTF.Amarillo)
        }
        Image(painterResource(R.drawable.imagen_ejemplo), null, contentScale = ContentScale.Crop, modifier = Modifier.width(ANCHO_REAL).height(270.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(64.dp).border(4.dp, Color.White, androidx.compose.foundation.shape.CircleShape))
                val e = if (f.presionando) 0.85f else 1f
                Box(Modifier.size(52.dp).graphicsLayer { scaleX = e; scaleY = e }.background(Color.White, androidx.compose.foundation.shape.CircleShape))
                if (f.objetivoPuno == DemoTomarFoto.ObjetivoPuno.OBTURADOR) {
                    PunoDemo(f.acercamientoPuno, f.presionando, Modifier.offset(26.dp, 26.dp))
                }
            }
        }
    }
}

/** En iOS: `DemoTrackingView`. */
@Composable
private fun DemoSeguimientoVista(mision: Mision, luchador: Int) = ReplicaDemo { t ->
    // Mismo valor por defecto que la misión.
    val f = DemoTracking.fotograma(t, SeguimientoApps.duracionCiclo(mision))
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val grosor = 14.dp.toPx()
                val origen = Offset(grosor / 2, grosor / 2)
                val lado = Size(size.width - grosor, size.height - grosor)
                drawArc(Color.White.copy(alpha = 0.2f), 0f, 360f, false, origen, lado, style = Stroke(grosor))
                // Blanco y no celeste como en la misión: el panel del tutorial es azul.
                if (f.progreso > 0) drawArc(Color.White, -90f, 360f * f.progreso.toFloat(), false, origen, lado, style = Stroke(grosor, cap = StrokeCap.Round))
            }
            ImagenPixel(luchador, 140.dp)
            UnidadesDemo(f.recompensasPendientes, Modifier.align(Alignment.TopEnd).offset(24.dp, (-10).dp))
        }
        Row(Modifier.offset(y = (-28).dp), verticalAlignment = Alignment.CenterVertically) {
            LineaDecorativa(espejada = false)
            TemporizadorBadges("%02d".format(f.segundos / 60))
            LineaDecorativa(espejada = true)
        }
        AvisoMisionVista(AvisoMision.tracking(f.recompensasPendientes))
        Spacer(Modifier.weight(1f))
        if (f.recompensasPendientes > 0) {
            BotonDemo(
                ColoresTF.Amarillo, "¡RECLAMAR!",
                f.presionando, f.acercamientoPuno to f.presionando,
            )
        } else {
            Box(Modifier.height(66.dp))
        }
    }
}
