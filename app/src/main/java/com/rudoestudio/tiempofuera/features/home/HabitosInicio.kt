package com.rudoestudio.tiempofuera.features.home

import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import com.rudoestudio.tiempofuera.features.recompensas.EstrellaDecorativa
import com.rudoestudio.tiempofuera.features.misiones.MisionLayout
import com.rudoestudio.tiempofuera.features.ligas.SpriteLuchador
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.animacionesReducidas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.domain.perfil.ManejoMonedasUseCase
import com.rudoestudio.tiempofuera.domain.habitos.BalanceHabitosUseCase
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PopupRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.habitos.GestionarSugerenciasUseCase
import com.rudoestudio.tiempofuera.domain.habitos.ResultadoSugerencia
import com.rudoestudio.tiempofuera.domain.habitos.ResumenSemanal
import com.rudoestudio.tiempofuera.domain.habitos.ResumenSemanalUseCase
import com.rudoestudio.tiempofuera.domain.habitos.Sugerencia
import com.rudoestudio.tiempofuera.domain.habitos.TipoSugerencia
import com.rudoestudio.tiempofuera.domain.perfil.RachaVigencia
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.features.recompensas.PresentadorRecompensas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import java.time.format.TextStyle as EstiloFecha

// Lo de hábitos que sale en Inicio (M15.11): la sugerencia del día y el resumen del domingo.
// En iOS: `SugerenciaCardView`, `ResumenSemanalView` y la parte de `HomeViewModel` que los pide.

val Sugerencia.titulo: String
    get() = when (tipo) {
        TipoSugerencia.BAJAR_LIMITE -> "¡Semana invicta!"
        TipoSugerencia.SUBIR_LIMITE -> "Vamos paso a paso"
        TipoSugerencia.ADELANTAR_SUENO -> "Noches difíciles"
        TipoSugerencia.HORA_DIFICIL -> "Tu hora difícil"
    }

val Sugerencia.textoAceptar: String
    get() = when (tipo) {
        TipoSugerencia.BAJAR_LIMITE -> "BAJAR A ${nuevoLimiteMinutos ?: 0} MIN"
        TipoSugerencia.SUBIR_LIMITE -> "SUBIR A ${nuevoLimiteMinutos ?: 0} MIN"
        TipoSugerencia.ADELANTAR_SUENO -> "ADELANTAR 30 MIN"
        TipoSugerencia.HORA_DIFICIL -> "AVÍSAME"
    }

/** Con la voz de la personalidad: compasiva al subir el límite o adelantar el sueño. */
fun Sugerencia.mensaje(personalidad: TipoPersonalidad?): String {
    val minutos = nuevoLimiteMinutos ?: 0
    val cuerpo = when (tipo) {
        TipoSugerencia.BAJAR_LIMITE ->
            "Llevas 7 días sin llegar a tu límite. ¿Lo bajamos a $minutos min?" + if (otorgaSobre) " Si aceptas, te regalo un sobre raro." else ""
        TipoSugerencia.SUBIR_LIMITE ->
            "Esta semana tu límite fue muy difícil. ¿Lo subimos a $minutos min mientras te acostumbras? Sin castigo."
        TipoSugerencia.ADELANTAR_SUENO ->
            "Compraste tiempo extra de noche varias veces. ¿Adelantamos 30 min tu hora de dormir?"
        TipoSugerencia.HORA_DIFICIL ->
            "Sueles usar más el celular a las ${hora ?: 0}:00. ¿Te aviso 10 min antes con una misión que da +50 % de monedas?"
    }
    personalidad ?: return cuerpo
    val compasivo = tipo == TipoSugerencia.SUBIR_LIMITE || tipo == TipoSugerencia.ADELANTAR_SUENO
    val intro = when (personalidad) {
        TipoPersonalidad.ANALISTA -> if (compasivo) "Ajustemos la estrategia." else "Los números no mienten."
        TipoPersonalidad.DIPLOMATICO -> if (compasivo) "Está bien ir más despacio." else "¡Qué orgullo!"
        TipoPersonalidad.CENTINELA -> if (compasivo) "Un buen plan se ajusta." else "La constancia se nota."
        TipoPersonalidad.EXPLORADOR -> if (compasivo) "Cambiemos de ruta." else "¡Nuevo reto desbloqueado!"
    }
    return "$intro $cuerpo"
}

/** "2 h 5 min" o "45 min". */
fun formatoMinutos(minutos: Int): String {
    val horas = minutos / 60
    return if (horas > 0) "$horas h ${minutos % 60} min" else "${minutos % 60} min"
}

data class EstadoHabitosInicio(
    val sugerencia: Sugerencia? = null,
    val resumen: ResumenSemanal? = null,
    val error: String? = null,
    val aplicando: Boolean = false,
    val personalidad: TipoPersonalidad? = null,
    val luchador: Int? = null,
    val nombreLuchador: String = "",
    /** Nombre de la imagen de iOS del luchador, para su sprite en el cartel del resumen. */
    val imagenLuchador: String = "Ringo",
    /** "¡Cambiaste el chip!": ayer hubo menos distracción y más provecho que tu promedio (M15.10). */
    val bonoReemplazo: Boolean = false,
)

/** La sugerencia del día y el resumen semanal, uno a la vez. En iOS: parte de `HomeViewModel`. */
@HiltViewModel
class HabitosInicioViewModel @Inject constructor(
    private val sugerencias: GestionarSugerenciasUseCase,
    private val resumenes: ResumenSemanalUseCase,
    private val perfiles: UserProfileRepository,
    private val presentador: PresentadorRecompensas,
    private val balance: BalanceHabitosUseCase,
    private val monedas: ManejoMonedasUseCase,
    private val reloj: Clock,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoHabitosInicio())
    val estado: StateFlow<EstadoHabitosInicio> = _estado.asStateFlow()

    /** Al volver a Inicio: el día pudo cambiar. */
    fun refrescar() {
        viewModelScope.launch {
            try {
                val perfil = perfiles.obtenerPerfil()
                val luchador = perfil.luchadorSeleccionado
                val dias = RachaVigencia.diasVigentes(perfil.diasRacha, perfil.lastActivityDate, reloj.instant(), reloj.zone)
                val resumen = _estado.value.resumen ?: resumenes.resumenPendiente(dias)
                val sugerencia = sugerencias.sugerenciaDeHoy()
                // Un popup a la vez: si hoy toca sugerencia, el bono espera a la próxima vez (como iOS).
                val bono = _estado.value.bonoReemplazo || (sugerencia == null && reclamarReemplazo())
                _estado.update {
                    it.copy(
                        sugerencia = sugerencia,
                        bonoReemplazo = bono,
                        resumen = resumen,
                        personalidad = perfil.personalidadId,
                        luchador = AssetsIos.imagen(luchador.imagen) ?: AssetsIos.imagen(luchador.nombre),
                        nombreLuchador = luchador.nombre,
                        imagenLuchador = luchador.imagen,
                    )
                }
            } catch (e: Exception) {
                AppLogger.error(e, "HabitosInicioViewModel")
            }
        }
    }

    /** Cobra el bono de reemplazo de ayer, si lo hubo. En iOS: `HomeViewModel.cargarBalance`. */
    private suspend fun reclamarReemplazo(): Boolean = try {
        balance.reclamarReemplazo().also { if (it) monedas.sumar(BalanceHabitosUseCase.MONEDAS_REEMPLAZO) }
    } catch (e: Exception) {
        AppLogger.error(e, "HabitosInicioViewModel")
        false
    }

    fun cerrarBonoReemplazo() = _estado.update { it.copy(bonoReemplazo = false) }

    fun aceptar() {
        val sugerencia = _estado.value.sugerencia ?: return
        if (_estado.value.aplicando) return
        _estado.update { it.copy(aplicando = true, error = null) }
        viewModelScope.launch {
            try {
                val resultado = sugerencias.aceptar(sugerencia)
                _estado.update { it.copy(sugerencia = null, aplicando = false) }
                if (resultado is ResultadoSugerencia.Sobre) presentador.presentar(FlujoRecompensa.SobrePersonaje(resultado.rareza))
            } catch (e: Exception) {
                AppLogger.error(e, "HabitosInicioViewModel")
                _estado.update { it.copy(aplicando = false, error = "No se pudo aplicar el cambio. Intenta de nuevo.") }
            }
        }
    }

    fun rechazar() {
        val sugerencia = _estado.value.sugerencia ?: return
        _estado.update { it.copy(sugerencia = null, error = null) }
        viewModelScope.launch {
            runCatching { sugerencias.rechazar(sugerencia) }.onFailure { AppLogger.error(it, "HabitosInicioViewModel") }
        }
    }

    fun cerrarResumen() {
        val resumen = _estado.value.resumen ?: return
        _estado.update { it.copy(resumen = null) }
        viewModelScope.launch {
            runCatching { resumenes.marcarMostrado(resumen) }.onFailure { AppLogger.error(it, "HabitosInicioViewModel") }
        }
    }
}

/**
 * Primero el resumen de la semana (pantalla completa) y, al cerrarlo, la sugerencia del día (popup).
 * [hayOtroAviso]: el evento de racha va antes que todo.
 */
@Composable
fun AvisosHabitosInicio(estado: EstadoHabitosInicio, hayOtroAviso: Boolean, viewModel: HabitosInicioViewModel) {
    if (hayOtroAviso) return
    val resumen = estado.resumen
    if (resumen != null) {
        DialogoPantallaCompleta(alAtras = viewModel::cerrarResumen) {
            ResumenSemanalPantalla(resumen, estado.imagenLuchador, estado.nombreLuchador, alCerrar = viewModel::cerrarResumen)
        }
        return
    }
    val sugerencia = estado.sugerencia
    AlertaRingo(
        visible = estado.bonoReemplazo && sugerencia == null,
        titulo = "¡Cambiaste el chip!",
        mensaje = "Ayer usaste menos apps de distracción y más tiempo con provecho que tu promedio. Ganaste ${BalanceHabitosUseCase.MONEDAS_REEMPLAZO} monedas.",
        alCerrar = viewModel::cerrarBonoReemplazo,
        acciones = listOf(AccionPopup("¡VAMOS!")),
    )
    PopupRingo(visible = sugerencia != null, titulo = sugerencia?.titulo.orEmpty()) {
        if (sugerencia != null) {
            SugerenciaTarjeta(
                sugerencia, estado.personalidad, estado.luchador, estado.error, estado.aplicando,
                alAceptar = viewModel::aceptar, alRechazar = viewModel::rechazar,
            )
        }
    }
}

/** El contenido del popup de la sugerencia. En iOS: `SugerenciaCardView`. */
@Composable
fun SugerenciaTarjeta(
    sugerencia: Sugerencia,
    personalidad: TipoPersonalidad?,
    luchador: Int?,
    error: String?,
    aplicando: Boolean,
    alAceptar: () -> Unit,
    alRechazar: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            ImagenPixel(luchador ?: R.drawable.ringo, 96.dp)
            if (sugerencia.otorgaSobre) {
                Image(
                    painterResource(R.drawable.sobre_cerrado_icon), "Premio: un sobre raro",
                    Modifier.width(44.dp).offset(x = (-8).dp).rotate(8f),
                )
            }
        }
        Text(
            sugerencia.mensaje(personalidad),
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 16.sp),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        error?.let {
            Text(it, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 13.sp), color = ColoresTF.Amarillo, textAlign = TextAlign.Center)
        }
        BotonLCompacto(ColoresTF.Amarillo, sugerencia.textoAceptar, escala = 0.8f, alTocar = alAceptar, habilitado = !aplicando)
        Text(
            "Ahora no",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp, textDecoration = TextDecoration.Underline),
            color = ColoresTF.Blanco,
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .clickable(enabled = !aplicando, role = Role.Button, onClick = alRechazar)
                .padding(8.dp),
        )
    }
}

/** Quién ganó la semana: decide el título, los colores del cartel y quién queda noqueado. */
internal enum class ResultadoSemana(val titulo: String, val claro: Color, val oscuro: Color) {
    GANASTE("¡GANASTE LA SEMANA!", Color(0xFF1D4B73), Color(0xFF102C4A)),
    EMPATE("¡EMPATE!", Color(0xFFB0246F), Color(0xFF7E1650)),
    REVANCHA("¡HABRÁ REVANCHA!", ColoresTF.Naranja, ColoresTF.NaranjaObscuro),
    PRIMERA("¡SUENA LA CAMPANA!", Color(0xFFB0246F), Color(0xFF7E1650)),
    ;

    /** Amarillo para lo bueno o neutro; rojo para la revancha (el blanco pasa AA sobre él). */
    val acento: Color get() = if (this == REVANCHA) Color(0xFFC62828) else ColoresTF.Amarillo
    val textoAcento: Color get() = if (this == REVANCHA) Color.White else ColoresTF.AzulNoche

    companion object {
        fun de(resumen: ResumenSemanal): ResultadoSemana {
            val r = resumen.minutosRecuperados ?: return PRIMERA
            return when {
                r > 0 -> GANASTE
                r < 0 -> REVANCHA
                else -> EMPATE
            }
        }
    }
}

/**
 * Hoja del domingo (M16.11): la semana contada como un cartel de lucha libre, tu luchador contra
 * "El Celular". El título dice quién ganó, el perdedor queda noqueado y la banda dice por cuánto.
 * Compasivo: una semana peor resalta lo bueno, no regaña. En iOS: `ResumenSemanalView`.
 */
@Composable
fun ResumenSemanalPantalla(resumen: ResumenSemanal, imagenLuchador: String, nombreLuchador: String, alCerrar: () -> Unit) {
    val resultado = ResultadoSemana.de(resumen)
    val nombre = nombreLuchador.ifEmpty { "Ringo" }
    val reducidas = animacionesReducidas()
    // 1 banda, 2 título, 3 peleadores, 4 VS, 5 resultado, 6 datos, 7 botón.
    var visibles by remember { mutableIntStateOf(if (reducidas) 7 else 0) }
    LaunchedEffect(Unit) {
        if (reducidas) return@LaunchedEffect
        for (retardo in listOf(80L, 150L, 220L, 200L, 260L, 160L, 160L)) {
            delay(retardo)
            visibles++
        }
    }
    val entradaPeleadores by animateFloatAsState(if (visibles >= 3) 0f else 1f, spring(0.6f, Spring.StiffnessMediumLow), label = "peleadores")

    Box(Modifier.fillMaxSize().background(resultado.claro).clipToBounds()) {
        EstrellaDecorativa(R.drawable.estrella_ifondo, 300.dp, resultado.oscuro, yFactor = 0.42f)
        EstrellaDecorativa(R.drawable.estrella_i2_fondo, 780.dp, resultado.oscuro, yFactor = 0.36f)
        Column(Modifier.fillMaxSize()) {
            Text(
                "★ ARENA RINGO · ${rangoSemana(resumen.domingo).uppercase(ES)} ★",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp),
                color = resultado.textoAcento,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(resultado.acento)
                    .statusBarsPadding()
                    .padding(vertical = 10.dp)
                    .entrada(EntradaLucha.APARECE, visibles >= 1),
            )
            // Si cabe, el cartel se reparte en todo el alto; si no, se desplaza y el botón queda fijo.
            MisionLayout(
                Modifier.navigationBarsPadding(),
                espaciado = 18.dp,
                contenido = {
                    Spacer(Modifier.weight(1f).padding(top = 16.dp))
                    TituloSemana(resultado, Modifier.entrada(EntradaLucha.SELLO, visibles >= 2))
                    Spacer(Modifier.weight(1f))
                    CaraACara(resumen, resultado, imagenLuchador, nombre, entradaPeleadores, visibles >= 4)
                    Spacer(Modifier.weight(1f))
                    BandaResultado(resumen, resultado, Modifier.entrada(EntradaLucha.POP, visibles >= 5))
                    DatosSemana(resumen, Modifier.entrada(EntradaLucha.APARECE, visibles >= 6))
                    Spacer(Modifier.weight(1f).padding(bottom = 16.dp))
                },
                acciones = {
                    Box(Modifier.entrada(EntradaLucha.POP, visibles >= 7)) {
                        BotonL(ColoresTF.Amarillo, "¡A POR OTRA SEMANA!", alTocar = alCerrar)
                    }
                },
            )
        }
    }
}

@Composable
private fun TituloSemana(resultado: ResultadoSemana, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            "LA PELEA DE LA SEMANA",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 13.sp),
            color = Color.White.copy(alpha = 0.85f),
        )
        TextoContorno(
            resultado.titulo, TextStyle(fontFamily = PirataOne, fontSize = 46.sp, lineHeight = 46.sp), Color.White, ColoresTF.AzulNoche, 3.5.dp,
            Modifier.padding(horizontal = 20.dp).rotate(-3f).semantics { heading() },
            alineacion = TextAlign.Center, maxLineas = 2,
        )
    }
}

/** Tu luchador contra El Celular. El que perdió la semana queda noqueado. */
@Composable
private fun CaraACara(resumen: ResumenSemanal, resultado: ResultadoSemana, imagenLuchador: String, nombre: String, entrada: Float, vsVisible: Boolean) {
    val ganaste = resultado == ResultadoSemana.GANASTE
    val revancha = resultado == ResultadoSemana.REVANCHA
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$nombre contra El Celular. ${resultado.titulo}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Peleador(nombre, "Invicto ${resumen.diasRacha} ${if (resumen.diasRacha == 1) "día" else "días"}", Modifier.weight(1f).graphicsLayer { translationX = -260 * density * entrada }) {
            SpriteLuchador(imagenLuchador, 130.dp, Modifier.rotate(if (revancha) -24f else -4f), herido = revancha, caraRoja = false)
        }
        Image(
            painterResource(R.drawable.vscartel), null,
            Modifier.padding(bottom = 30.dp).size(56.dp, 64.dp).zIndex(1f).entrada(EntradaLucha.SELLO, vsVisible),
        )
        Peleador("El Celular", "Tu rival", Modifier.weight(1f).graphicsLayer { translationX = 260 * density * entrada }) {
            Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(R.drawable.dejar_cel_icon), null,
                    Modifier.size(96.dp, 110.dp).offset(y = if (ganaste) 18.dp else 0.dp).rotate(if (ganaste) 70f else 6f),
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(if (ganaste) 0.3f else 1f) }),
                )
            }
        }
    }
}

@Composable
private fun Peleador(nombre: String, detalle: String, modifier: Modifier, imagen: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        imagen()
        Text(
            nombre, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 20.sp),
            color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(detalle, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = Color.White.copy(alpha = 0.85f))
    }
}

/** El marcador de la semana en una frase, sobre la banda inclinada del cartel. */
@Composable
private fun BandaResultado(resumen: ResumenSemanal, resultado: ResultadoSemana, modifier: Modifier = Modifier) {
    val forma = remember { ParalelogramoShape(12.dp) }
    Column(modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextoContorno(
            if (resultado == ResultadoSemana.PRIMERA) "PRIMER ROUND:" else "RESULTADO:",
            TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = 14.sp),
            Color.White, ColoresTF.AzulNoche, 2.dp,
        )
        val marcador = marcadorSemana(resumen)
        Text(
            marcador,
            // Como el `minimumScaleFactor` de iOS: la frase larga (primera semana) baja de tamaño.
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = if (marcador.length > 56) 14.sp else 17.sp),
            color = resultado.textoAcento,
            textAlign = TextAlign.Center,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val contorno = forma.createOutline(size, layoutDirection, this)
                    translate((-5).dp.toPx(), 5.dp.toPx()) { drawOutline(contorno, Color.Black) }
                    drawOutline(contorno, resultado.acento)
                }
                .padding(horizontal = 26.dp, vertical = 8.dp),
        )
    }
}

/** Tres datos y nada más: sin tarjetas, separados por líneas. */
@Composable
private fun DatosSemana(resumen: ResumenSemanal, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
        DatoSemana(formatoMinutos(resumen.minutosUso), "en distracciones")
        SeparadorDato()
        DatoSemana("${resumen.diasSinLimite} de ${resumen.diasConDatos}", "días sin llegar\nal límite")
        SeparadorDato()
        DatoSemana(resumen.mejorDia?.let(::nombreDia) ?: "—", "tu mejor día")
    }
}

@Composable
private fun RowScope.DatoSemana(valor: String, titulo: String) {
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        TextoContorno(valor, TextStyle(fontFamily = PirataOne, fontSize = 26.sp), Color.White, ColoresTF.AzulNoche, 2.dp, maxLineas = 1)
        Text(
            titulo, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SeparadorDato() {
    Box(Modifier.padding(top = 4.dp).size(2.dp, 44.dp).rotate(12f).background(Color.White.copy(alpha = 0.35f)))
}

/** Tono compasivo: una semana peor resalta lo bueno, no regaña. */
internal fun marcadorSemana(resumen: ResumenSemanal): String {
    val recuperados = resumen.minutosRecuperados
        ?: return "Ya sé cómo usas el celular: la próxima semana te digo cuánto le ganaste."
    return when {
        recuperados > 0 -> "Le ganaste ${formatoMinutos(recuperados)} al celular"
        recuperados < 0 -> "Se te fueron ${formatoMinutos(-recuperados)} de más, pero aguantaste ${resumen.diasSinLimite} días"
        else -> "Mismo tiempo que la semana pasada"
    }
}

private val ES: Locale = Locale.forLanguageTag("es")

private fun nombreDia(dia: LocalDate): String =
    dia.dayOfWeek.getDisplayName(EstiloFecha.FULL, ES).replaceFirstChar { it.titlecase(ES) }

/** "7 – 13 dic": del lunes al domingo con el que cierra la semana. */
internal fun rangoSemana(domingo: LocalDate): String {
    val lunes = domingo.minusDays(6)
    val fin = DateTimeFormatter.ofPattern("d MMM", ES).format(domingo)
    return "${lunes.dayOfMonth} – $fin".replace(".", "")
}
