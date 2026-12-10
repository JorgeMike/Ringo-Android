package com.rudoestudio.tiempofuera.features.home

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
            ResumenSemanalPantalla(resumen, estado.luchador, estado.nombreLuchador, alCerrar = viewModel::cerrarResumen)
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

/**
 * Cómo te fue la semana, con la voz de tu luchador. Compasivo: una semana peor resalta lo bueno, no
 * regaña. En iOS: `ResumenSemanalView`.
 */
@Composable
fun ResumenSemanalPantalla(resumen: ResumenSemanal, luchador: Int?, nombreLuchador: String, alCerrar: () -> Unit) {
    Box(Modifier.fillMaxSize().background(ColoresTF.Celeste)) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TextoConSombra(
                "Tu semana", TextStyle(fontFamily = PirataOne, fontSize = 34.sp),
                colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 3.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ImagenPixel(luchador ?: R.drawable.ringo, 96.dp)
                Text(
                    "${nombreLuchador.ifEmpty { "Ringo" }}: ${mensajeResumen(resumen)}",
                    style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = ColoresTF.Blanco,
                )
            }
            FilaResumen(
                R.drawable.tiempo_icon, "Tiempo en distracción", formatoMinutos(resumen.minutosUso),
                resumen.minutosUsoSemanaAnterior?.let { "Semana pasada: ${formatoMinutos(it)}" } ?: "Sin semana anterior para comparar",
            )
            FilaResumen(
                R.drawable.racha_icon, "Días sin llegar al límite", "${resumen.diasSinLimite} de ${resumen.diasConDatos}",
                "Días invicto: ${resumen.diasRacha}",
            )
            resumen.mejorDia?.let { dia ->
                FilaResumen(R.drawable.invicto_icon, "Tu mejor día", nombreDia(dia), "El día que menos usaste el celular")
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                BotonL(ColoresTF.Amarillo, "¡A POR OTRA SEMANA!", alTocar = alCerrar)
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

private fun mensajeResumen(resumen: ResumenSemanal): String {
    val recuperados = resumen.minutosRecuperados
        ?: return "¡Primera semana registrada! Ya sé cómo usas el celular; la próxima te cuento cuánto mejoraste."
    return if (recuperados > 0) {
        "¡Le ganaste ${formatoMinutos(recuperados)} al celular frente a la semana pasada!"
    } else {
        "Esta semana costó un poco más, pero tuviste ${resumen.diasSinLimite} días sin llegar al límite. Vamos por más."
    }
}

private fun nombreDia(dia: LocalDate): String =
    dia.dayOfWeek.getDisplayName(EstiloFecha.FULL, Locale.forLanguageTag("es")).replaceFirstChar { it.titlecase(Locale.forLanguageTag("es")) }

@Composable
private fun FilaResumen(icono: Int, titulo: String, valor: String, detalle: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(ColoresTF.Azul.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .clearAndSetSemantics { contentDescription = "$titulo: $valor. $detalle" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(painterResource(icono), null, Modifier.size(42.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp), color = ColoresTF.Blanco)
            TextoConSombra(valor, TextStyle(fontFamily = PirataOne, fontSize = 26.sp), colorSombra = Color.Black, desplazamientoSombra = DpOffset(2.dp, 2.dp))
            Text(detalle, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.9f))
        }
    }
}
