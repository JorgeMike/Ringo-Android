package com.rudoestudio.tiempofuera.features.ligas

import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.stateDescription
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.cargarOMigrar
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import java.time.LocalDate
import java.time.Clock
import com.rudoestudio.tiempofuera.domain.ligas.racha
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.ligas.Liga
import com.rudoestudio.tiempofuera.domain.ligas.ObtenerLigasUseCase
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import com.rudoestudio.tiempofuera.domain.habitos.PlanearHabitoUseCase
import kotlinx.coroutines.delay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Las ligas para Inicio (M9.1). En iOS: `LigasListViewModel`. */
@HiltViewModel
class LigasListaViewModel @Inject constructor(
    obtenerLigas: ObtenerLigasUseCase,
    private val expDiaria: ExpDiariaLigaRepository,
    private val desbloqueadasRepo: LigasDesbloqueadasRepository,
    private val progresos: ProgresoLigaRepository,
    private val planearHabito: PlanearHabitoUseCase,
    private val reloj: Clock,
) : ViewModel() {
    private val _ligas = MutableStateFlow<List<Liga>>(emptyList())
    val ligas: StateFlow<List<Liga>> = _ligas.asStateFlow()

    /** Las ligas que el usuario eligió formar; las demás se ven bloqueadas (iOS 1.2). */
    private val _desbloqueadas = MutableStateFlow<Set<Int>?>(null)
    val desbloqueadas: StateFlow<Set<Int>?> = _desbloqueadas.asStateFlow()

    /** Días seguidos cumpliendo cada liga (iOS 1.2). */
    private val _rachas = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val rachas: StateFlow<Map<Int, Int>> = _rachas.asStateFlow()

    init {
        viewModelScope.launch {
            _ligas.value = try {
                obtenerLigas()
            } catch (e: Exception) {
                AppLogger.error(e, "LigasListaViewModel")
                emptyList()
            }
            refrescar()
        }
    }

    /** Al volver a Inicio: la racha pudo cambiar y el onboarding o la otra pantalla pudo abrir ligas. */
    fun refrescar() {
        refrescarRachas()
        viewModelScope.launch {
            _desbloqueadas.value = try {
                desbloqueadasRepo.cargarOMigrar(_ligas.value, progresos)
            } catch (e: Exception) {
                AppLogger.error(e, "LigasListaViewModel")
                _ligas.value.map { it.id }.toSet() // si no se puede leer, mejor todo abierto que todo cerrado
            }
        }
    }

    /** Abrir una liga es gratis y no se puede deshacer. */
    fun desbloquear(liga: Liga) {
        val nuevas = _desbloqueadas.value.orEmpty() + liga.id
        _desbloqueadas.value = nuevas
        viewModelScope.launch {
            try {
                desbloqueadasRepo.guardar(nuevas)
            } catch (e: Exception) {
                AppLogger.error(e, "LigasListaViewModel")
            }
        }
    }

    /** El "¿cuándo y dónde?" de la liga recién abierta (M15.10). En iOS: `LigasListViewModel.guardarPlan`. */
    fun guardarPlan(intencion: IntencionHabito, liga: Liga) {
        viewModelScope.launch {
            try {
                planearHabito.guardar(intencion, liga.id)
            } catch (e: Exception) {
                AppLogger.error(e, "LigasListaViewModel")
            }
        }
    }

    fun refrescarRachas() {
        viewModelScope.launch {
            val hoy = LocalDate.now(reloj)
            _rachas.value = _ligas.value.associate { it.id to expDiaria.racha(it.id, hoy) }
        }
    }
}

/**
 * Las ligas: las que elegiste se abren; las demás se ven grises y con candado, y al tocarlas
 * pregunta si quieres empezar ese hábito. En iOS: `LigasListView`.
 */
@Composable
fun LigasLista(alAbrirLiga: (Liga) -> Unit, modifier: Modifier = Modifier, viewModel: LigasListaViewModel = hiltViewModel()) {
    val ligas by viewModel.ligas.collectAsStateWithLifecycle()
    val rachas by viewModel.rachas.collectAsStateWithLifecycle()
    val desbloqueadas by viewModel.desbloqueadas.collectAsStateWithLifecycle()
    var porDesbloquear by remember { mutableStateOf<Liga?>(null) }
    /** Liga recién abierta a la que se le pregunta "¿cuándo y dónde?" (M15.10). */
    var porPlanear by remember { mutableStateOf<Liga?>(null) }
    val alcance = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    // Al volver de una misión o de la liga, la racha puede haber cambiado.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refrescar() }
    // Hasta saber cuáles están abiertas no se pinta nada, para no enseñar candados de más.
    val abiertas = desbloqueadas ?: return
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-4).dp)) {
        ligas.forEach { liga ->
            if (liga.id in abiertas) {
                TarjetaLiga(liga, rachas[liga.id] ?: 0, bloqueada = false) { alAbrirLiga(liga) }
            } else {
                TarjetaLiga(liga, 0, bloqueada = true) { porDesbloquear = liga }
            }
        }
    }
    val liga = recordarUltimo(porDesbloquear)
    AlertaRingo(
        visible = porDesbloquear != null,
        titulo = "¿Empezar este hábito?",
        mensaje = liga?.let { "Se abrirá ${it.nombre} y podrás hacer sus misiones." }.orEmpty(),
        alCerrar = { porDesbloquear = null },
        acciones = listOf(
            AccionPopup("¡VAMOS!") {
                liga?.let(viewModel::desbloquear)
                haptics.notificacion(TipoNotificacion.EXITO)
                alcance.launch {
                    // Que el popup anterior termine de irse antes de presentar el siguiente.
                    delay(450)
                    porPlanear = liga
                }
            },
            AccionPopup("Ahora no", AccionPopup.Estilo.SECUNDARIO),
        ),
    )
    val ligaPorPlanear = recordarUltimo(porPlanear)
    IntencionHabitoPopup(
        visible = porPlanear != null,
        ligaId = ligaPorPlanear?.id ?: 1,
        inicial = null,
        alGuardar = { intencion ->
            ligaPorPlanear?.let { viewModel.guardarPlan(intencion, it) }
            porPlanear = null
        },
        alCancelar = { porPlanear = null },
    )
}

/** Lo que dice cada liga debajo del nombre. En iOS: `LigaCardView.descripcionLiga`. */
private fun descripcion(ligaId: Int) = when (ligaId) {
    1 -> "Fomenta tu lectura"
    2 -> "Deja el ceeel"
    3 -> "Limpia tu mente"
    4 -> "¡A entrenar!"
    else -> "Achis achis, ¿aquí qué?"
}

private fun fondo(ligaId: Int) = when (ligaId) {
    2 -> R.drawable.liga2_card
    3 -> R.drawable.liga3_card
    4 -> R.drawable.liga4_card
    else -> R.drawable.liga1_card
}

/**
 * Lo que mide la tarjeta tal como la diseñó iOS: el fondo (360 × 128 dp) crecido 1.2. En
 * pantallas más angostas se encoge todo parejo, dejando [MargenLateral] a cada lado.
 */
private val AnchoDiseno = 432.dp
private val AltoDiseno = 154.dp
private val MargenLateral = 16.dp

/**
 * En iOS: `LigaCardView`. [bloqueada]: un hábito que el usuario no ha elegido, gris y con
 * candado. La usa también el onboarding ("¿Qué hábitos quieres formar?").
 */
@Composable
internal fun TarjetaLiga(liga: Liga, rachaDias: Int, bloqueada: Boolean, modifier: Modifier = Modifier, alTocar: (() -> Unit)?) {
    val audio = LocalAudio.current
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val escala = ((maxWidth - MargenLateral * 2) / AnchoDiseno).coerceAtMost(1f)
        Box(
            Modifier
                .size(AnchoDiseno * escala, AltoDiseno * escala)
                .saturacion(if (bloqueada) 0f else 1f)
                .alpha(if (bloqueada) 0.8f else 1f)
                .then(
                    if (alTocar == null) Modifier
                    else Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = if (bloqueada) "Empezar este hábito" else "Abrir ${liga.nombre}",
                    ) {
                        // En iOS solo las bloqueadas son botón (con clic); las otras navegan.
                        if (bloqueada) audio.reproducir(Sonido.CLIC)
                        alTocar()
                    },
                )
                .semantics { if (bloqueada) stateDescription = "Bloqueada" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.requiredSize(AnchoDiseno, AltoDiseno).graphicsLayer { scaleX = escala; scaleY = escala },
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(fondo(liga.id)), null, Modifier.graphicsLayer { scaleX = 1.2f; scaleY = 1.2f })
                // iOS corre el fondo 14 dp a la izquierda; aquí se centra el fondo y se corre el
                // contenido a la derecha: se ve igual, pero la tarjeta queda centrada.
                Row(Modifier.offset(x = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.width(240.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextoConSombra(liga.nombre, TextStyle(fontFamily = PirataOne, fontSize = 30.sp), colorSombra = Color.Black)
                        TextoContorno(descripcion(liga.id), TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 18.sp), ColoresTF.Blanco, Color.Black, 2.dp)
                    }
                    val estrella = liga.luchadorEstrella
                    Box(contentAlignment = Alignment.Center) {
                        ImagenPixel(AssetsIos.imagen(estrella.imagen) ?: AssetsIos.imagen(estrella.nombre) ?: R.drawable.ringo, 100.dp, Modifier.rotate(4f))
                        if (bloqueada) {
                            Icon(
                                Icons.Filled.Lock, null, tint = ColoresTF.Blanco,
                                modifier = Modifier
                                    .offset(y = 10.dp)
                                    .background(ColoresTF.AzulNoche, CircleShape)
                                    .border(3.dp, ColoresTF.Blanco, CircleShape)
                                    .padding(10.dp)
                                    .size(24.dp),
                            )
                        }
                    }
                }
                // La racha de la liga, en una etiqueta arriba a la izquierda (iOS 1.2).
                if (rachaDias > 0) {
                    val dias = "$rachaDias ${if (rachaDias == 1) "día" else "días"}"
                    Row(
                        Modifier
                            .align(Alignment.TopStart)
                            .offset(44.dp, 6.dp)
                            .rotate(-4f)
                            .background(ColoresTF.AzulNoche, CuadrilateroIrregular.Etiqueta)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .semantics(mergeDescendants = true) { contentDescription = "Racha de $dias" },
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(painterResource(R.drawable.racha_icon), null, Modifier.size(14.dp, 19.dp))
                        Text(dias, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = ColoresTF.Blanco)
                    }
                }
            }
        }
    }
}
