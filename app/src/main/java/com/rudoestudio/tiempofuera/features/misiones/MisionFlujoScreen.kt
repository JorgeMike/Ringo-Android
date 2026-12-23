package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.CompositionLocalProvider
import com.rudoestudio.tiempofuera.domain.carteleras.instruccionCorta
import com.rudoestudio.tiempofuera.domain.luchadores.TonoPiel
import com.rudoestudio.tiempofuera.domain.misiones.descripcionVisible
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.ColumnScope
import com.rudoestudio.tiempofuera.features.privacidad.AvisoConsentimiento
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import com.rudoestudio.tiempofuera.features.privacidad.ConsentimientoViewModel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.SeccionRecompensas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision

internal fun arvo(tamano: Int) = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = tamano.sp)

internal fun pirata(tamano: Int) = TextStyle(fontFamily = PirataOne, fontSize = tamano.sp)

/**
 * Una misión a pantalla completa (M6.0): tutorial y luego la misión de su tipo. Regresar
 * no detiene un temporizador: se puede volver desde el aviso de arriba (M5.4). En iOS:
 * `MisionFlowContainerView` + `MisionView`.
 */
@Composable
fun MisionFlujoScreen(
    alCerrar: () -> Unit,
    alElegirApps: (TipoGrupoApps) -> Unit,
    viewModel: MisionFlujoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val consentimiento: ConsentimientoViewModel = hiltViewModel()
    val pelea = remember { EstadoPelea() }
    // En pelea, rendirse no cierra de golpe: primero noquean a tu luchador.
    val rendido = estado.abandonada && estado.rival != null
    LaunchedEffect(estado.reclamada, estado.abandonada) { if (estado.reclamada || (estado.abandonada && !rendido)) alCerrar() }
    BackHandler(onBack = alCerrar)

    FondoMision {
        val mision = estado.mision
        when {
            estado.cargando -> CircularProgressIndicator(color = ColoresTF.Blanco, modifier = Modifier.align(Alignment.Center))
            mision == null -> MensajeMision("Esta misión ya no existe.", "Regresa a Inicio y elige otra.")
            else -> AnimatedContent(estado.tutorialVisto, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tutorial") { visto ->
                if (!visto) {
                    // Lagartijas y carrera usan datos sensibles: antes de empezar se pide el
                    // consentimiento. Con "Ahora no" se queda en la previa (como iOS).
                    MisionPrevia(mision, estado.luchador) {
                        val tratamiento = TratamientoSensible.de(mision.tipoMision)
                        if (tratamiento == null) viewModel.comenzar() else consentimiento.pedir(tratamiento) { viewModel.comenzar() }
                    }
                } else {
                    val rival = estado.rival
                    if (rival == null) {
                        ContenidoMision(mision, estado, viewModel, alElegirApps)
                    } else {
                        CompositionLocalProvider(LocalPelea provides pelea) {
                            ContenidoMision(mision, estado, viewModel, alElegirApps) {
                                MarcadorPelea(
                                    rival, mision.instruccionCorta, TonoPiel.para(estado.usuario?.nombre.orEmpty()), pelea,
                                    Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        BotonRegresar(alCerrar, Modifier.safeDrawingPadding().padding(start = 6.dp, top = 6.dp))
        // La previa ya muestra el título en grande; dentro de la misión basta con recordarlo aquí (M16.10).
        if (estado.tutorialVisto) estado.mision?.let { TituloMisionBarra(it.titulo, Modifier.align(Alignment.TopEnd)) }
        estado.rival?.let { EscenasPelea(pelea, it, estado.usuario?.imagen ?: "Ringo", rendido, viewModel::sonarCampana, alCerrar) }

        if (estado.guardando) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
                    .clickable(remember { MutableInteractionSource() }, indication = null) {},
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = ColoresTF.Amarillo) }
        }
    }

    AvisoConsentimiento(consentimiento)
    AlertaRingo(
        visible = estado.error != null,
        titulo = "Algo salió mal",
        mensaje = recordarUltimo(estado.error).orEmpty(),
        alCerrar = viewModel::limpiarError,
    )
}

/** Título de la misión a la altura del botón de atrás. En iOS: `TituloMisionBarra`. */
@Composable
private fun TituloMisionBarra(titulo: String, modifier: Modifier = Modifier) {
    TextoConSombra(
        titulo, pirata(if (titulo.length > 44) 21 else 26), colorSombra = ColoresTF.Azul, alineacion = TextAlign.End,
        modifier = modifier
            .safeDrawingPadding()
            .padding(start = 80.dp, end = 16.dp, top = 6.dp) // libra el botón de atrás
            .heightIn(min = 52.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .semantics { heading() },
    )
}

@Composable
private fun ContenidoMision(
    mision: Mision,
    estado: EstadoFlujo,
    viewModel: MisionFlujoViewModel,
    alElegirApps: (TipoGrupoApps) -> Unit,
    marcador: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(top = BAJO_REGRESAR)) {
        marcador()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (mision.tipoMision) {
                TipoMision.TIEMPO -> TiempoMision(mision, estado, viewModel, alElegirApps)
                TipoMision.ACCIONES -> AccionesMision(mision, estado.luchador, alReclamar = { viewModel.reclamar() })
                TipoMision.MEDITACION -> MeditacionMision(mision, estado, viewModel)
                TipoMision.SECUENCIA -> SecuenciaMision(mision, estado.nivelMinijuego, estado.luchador, alReclamar = { viewModel.reclamar() })
                TipoMision.ESCENA -> EscenaMision(mision, estado.nivelMinijuego, alReclamar = { viewModel.reclamar() })
                TipoMision.TOMAR_FOTO -> TomarFotoMision(mision, estado.luchador, alReclamar = { viewModel.reclamar() })
                TipoMision.TRACKING -> SeguimientoMision(mision, estado, viewModel)
                TipoMision.LAGARTIJAS -> LagartijasMision(
                    mision, estado.luchador,
                    alGuardarMarca = viewModel::registrarLagartijas,
                    alReclamar = { viewModel.reclamar(it) },
                )
                TipoMision.CARRERA -> CarreraMision(mision, estado.luchador, alReclamar = { viewModel.reclamar() })
                TipoMision.OPERACIONES -> OperacionesMision(mision, estado.nivelMinijuego, estado.luchador, alReclamar = { viewModel.reclamar() })
                else -> MensajeMision(
                    "Esta misión llega muy pronto",
                    "Todavía la estamos armando para Android (${tareaPendiente(mision.tipoMision)}). Mientras, échale ganas a las demás.",
                )
            }
        }
    }
}

/** La tarea del tablero de cada tipo que aún no existe en Android. */
private fun tareaPendiente(tipo: TipoMision?) = when (tipo) {
    TipoMision.LECTURAS -> "M6.5"
    TipoMision.TOMAR_FOTO -> "M6.8"
    TipoMision.LAGARTIJAS -> "M6.9"
    else -> "M6"
}

/** Fondo azul de misión con rayos celestes tenues. En iOS: el fondo de `MisionFlowContainerView`. */
@Composable
private fun FondoMision(contenido: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(ColoresTF.FondoMisiones).clipToBounds()) {
        Image(
            painterResource(R.drawable.rayos), null,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(ColoresTF.Celeste),
            modifier = Modifier.align(Alignment.Center).requiredSize(2200.dp).alpha(0.24f),
        )
        Box(Modifier.fillMaxSize().background(ColoresTF.FondoMisiones.copy(alpha = 0.5f)))
        contenido()
    }
}

@Composable
private fun MensajeMision(titulo: String, texto: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        TextoConSombra(titulo, pirata(32), colorSombra = ColoresTF.Celeste, alineacion = TextAlign.Center)
        Text(texto, style = arvo(16), color = ColoresTF.Blanco, textAlign = TextAlign.Center)
    }
}

/** Instrucciones de cada tipo. En iOS: `MisionPreviaView.instrucciones`. */
private fun instrucciones(tipo: TipoMision?) = when (tipo) {
    TipoMision.LAGARTIJAS -> "Pon tu celular en una superficie plana y haz tus repeticiones frente a la cámara frontal."
    TipoMision.ESCENA -> "Memoriza dónde está cada objeto de la escena y luego regrésalos a su lugar."
    TipoMision.SECUENCIA -> "Fíjate en la secuencia de colores de los tambores y repítela sin equivocarte."
    TipoMision.MEDITACION -> "Inhala y exhala al ritmo de la pantalla. Junta vueltas completas y termina cuando quieras para reclamar."
    TipoMision.TOMAR_FOTO -> "Busca a tu alrededor algo del color que te pedimos y tómale foto."
    TipoMision.TIEMPO -> "Aguanta concentrado el tiempo de la misión. Puedes moverte por Tiempo Fuera y regresar sin detener el reloj."
    TipoMision.ACCIONES -> "Haz todas las repeticiones que pide la misión para cumplir tu objetivo del día."
    TipoMision.TRACKING -> "Usa tus apps dentro del tiempo permitido para juntar recompensas."
    TipoMision.CARRERA -> "Registra tu carrera con GPS. Corre al menos 1 km para reclamar tu recompensa."
    TipoMision.LECTURAS -> "Lee con calma y contesta las preguntas."
    TipoMision.OPERACIONES -> "Resuelve las operaciones sin calculadora antes de que se acabe el reloj de cada una. Si fallas o se te va el tiempo, te damos otra y no cuenta."
    null -> "Sigue las instrucciones en pantalla para completar tu misión y reclamar tus recompensas."
}

/**
 * "Tutorial de misión". Con demo (iOS 1.2): de qué trata la misión arriba y abajo la misión en
 * pequeño jugándose sola, en un panel con el título montado en su borde. Sin demo, las
 * instrucciones en una tarjeta. "VAMOS" va fijo abajo. En iOS: `MisionPreviaView`.
 */
@Composable
private fun MisionPrevia(mision: Mision, luchador: Int?, alComenzar: () -> Unit) {
    MisionLayout(
        Modifier.safeDrawingPadding().padding(top = BAJO_REGRESAR),
        espaciado = 16.dp,
        contenido = {
            if (tieneDemo(mision.tipoMision)) ConDemo(mision, luchador ?: R.drawable.ringo) else ConInstrucciones(mision, luchador)
        },
        acciones = { BotonL(ColoresTF.Amarillo, "VAMOS", alTocar = alComenzar) },
    )
}

@Composable
private fun ColumnScope.ConDemo(mision: Mision, luchador: Int) {
    Column(
        Modifier.padding(horizontal = 32.dp).padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextoConSombra(mision.titulo, pirata(40), colorSombra = ColoresTF.Azul, alineacion = TextAlign.Center)
        Text(mision.descripcionVisible, style = arvo(16), color = ColoresTF.Blanco.copy(alpha = 0.95f), textAlign = TextAlign.Center)
        SeccionRecompensas(mision.recompensaVisible.puntosPoder, mision.recompensaVisible.monedas, mision.recompensaVisible.exp, Modifier.padding(top = 8.dp))
    }
    Spacer(Modifier.weight(1f))
    // El panel con la demo; "TUTORIAL de misión" va montado a la mitad sobre su borde de arriba.
    Box(Modifier.padding(horizontal = 24.dp).padding(top = MITAD_TITULO_TUTORIAL)) {
        PanelIrregular(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(top = MITAD_TITULO_TUTORIAL + 12.dp, bottom = 36.dp), contentAlignment = Alignment.Center) {
                DemoMision(mision, luchador)
            }
        }
        Titulo(
            "TUTORIAL", "de misión",
            Modifier
                .align(Alignment.TopCenter)
                .layout { medible, restricciones ->
                    val p = medible.measure(restricciones)
                    layout(p.width, p.height) { p.place(0, -p.height / 2) }
                }
                .graphicsLayer { scaleX = 0.75f; scaleY = 0.75f },
        )
    }
    Spacer(Modifier.weight(1f))
}

/** Lo que ocupa el botón de regresar: con menos, un título ancho se le encima. */
private val BAJO_REGRESAR = 54.dp

/** Media altura visible del título "TUTORIAL" al 75 %. */
private val MITAD_TITULO_TUTORIAL = 44.dp

@Composable
private fun ColumnScope.ConInstrucciones(mision: Mision, luchador: Int?) {
    val forma = remember { DiagonalShape(12.dp) }
    Titulo("TUTORIAL", "de misión", Modifier.padding(top = 24.dp))
    Spacer(Modifier.weight(1f))
    Box(Modifier.padding(top = 24.dp), contentAlignment = Alignment.Center) {
        ImagenPixel(luchador ?: R.drawable.ringo, 140.dp, Modifier.offset(x = (-8).dp).rotate(-6f))
        ImagenPixel(R.drawable.i_5_kz_hover, 240.dp, Modifier.offset(8.dp, 10.dp).rotate(4f))
    }
    Box(Modifier.offset(y = (-68).dp).padding(horizontal = 24.dp)) {
        Box(Modifier.matchParentSize().offset(12.dp, 12.dp).background(Color.Black, forma))
        Box(Modifier.matchParentSize().background(ColoresTF.Celeste, forma))
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 16.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextoConSombra("¿Cómo jugar?", pirata(36), colorSombra = ColoresTF.Azul)
            Text(instrucciones(mision.tipoMision), style = arvo(15), color = ColoresTF.Blanco.copy(alpha = 0.95f), textAlign = TextAlign.Center)
        }
        SeccionRecompensas(
            mision.recompensaVisible.puntosPoder, mision.recompensaVisible.monedas, mision.recompensaVisible.exp,
            Modifier.align(Alignment.BottomEnd).offset(32.dp, 40.dp).graphicsLayer { scaleX = 0.75f; scaleY = 0.75f },
        )
    }
    Spacer(Modifier.weight(1f))
}

@Preview(heightDp = 860)
@Composable
private fun PreviaPreview() = TiempoFueraTheme {
    FondoMision { MisionPrevia(DatosPreview.misionesDiarias.first(), null) {} }
}
