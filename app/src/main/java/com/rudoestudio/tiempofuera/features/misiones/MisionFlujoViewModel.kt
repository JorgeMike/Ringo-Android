package com.rudoestudio.tiempofuera.features.misiones

import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.misiones.PeleaMision
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.domain.misiones.NivelMinijuegoUseCase
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.bloqueo.ErrorBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.ObtenerSeleccionAppsUseCase
import com.rudoestudio.tiempofuera.domain.bloqueo.ProgresoSeguimientoRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.RevisorPermisos
import com.rudoestudio.tiempofuera.domain.bloqueo.UsoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarAbandonoMisionUseCase
import com.rudoestudio.tiempofuera.domain.misiones.CompletarMisionUseCase
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMisionPorIdUseCase
import com.rudoestudio.tiempofuera.domain.misiones.EstadoSeguimiento
import com.rudoestudio.tiempofuera.domain.misiones.RelojMision
import com.rudoestudio.tiempofuera.domain.misiones.SeguimientoApps
import com.rudoestudio.tiempofuera.domain.misiones.SesionTiempo
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.perfil.EstadisticasEjercicioRepository
import com.rudoestudio.tiempofuera.domain.perfil.RegistroLagartijas
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import com.rudoestudio.tiempofuera.features.recompensas.PresentadorRecompensas
import com.rudoestudio.tiempofuera.navigation.MisionFlujo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

data class EstadoFlujo(
    val cargando: Boolean = true,
    val mision: Mision? = null,
    /** Imagen del luchador equipado (para el tutorial y las misiones). */
    val luchador: Int? = null,
    /** Contra quién se pelea, si la misión es de un cartel de hoy (M16.4), y quién pelea. */
    val rival: Luchador? = null,
    val usuario: Luchador? = null,
    val tutorialVisto: Boolean = false,
    /** La sesión de temporizador o meditación, si es de esta misión. */
    val sesion: SesionTiempo? = null,
    /** Otra misión con reloj está en curso: esta no se puede empezar. */
    val otraEnCurso: Boolean = false,
    val hayAppsDistraccion: Boolean = true,
    /** Cómo va hoy, si es de seguimiento de apps (M6.10). */
    val seguimiento: EstadoSeguimiento? = null,
    /** Práctica acumulada, si es secuencia o escena: sube su dificultad (M16.7). */
    val nivelMinijuego: Double = 0.0,
    val guardando: Boolean = false,
    val error: String? = null,
    /** Ya se reclamó: la pantalla se cierra. */
    val reclamada: Boolean = false,
    /** Se rindió en el temporizador: sale de la misión (iOS 1.2). */
    val abandonada: Boolean = false,
)

/**
 * Una misión de principio a fin: tutorial, la misión y reclamar la recompensa. En iOS:
 * `MisionFlowContainerView` + `MisionPresenter` + `GestorCompletarMision`, y la parte de
 * `TiempoViewModel` que no es pantalla.
 */
@HiltViewModel
class MisionFlujoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val obtenerMision: ObtenerMisionPorIdUseCase,
    private val nivelMinijuego: NivelMinijuegoUseCase,
    private val perfiles: UserProfileRepository,
    private val sesiones: SesionesMision,
    private val completarMision: CompletarMisionUseCase,
    private val obtenerSeleccion: ObtenerSeleccionAppsUseCase,
    private val cartelera: CarteleraDelDiaUseCase,
    private val audio: AudioService,
    private val presentador: PresentadorRecompensas,
    private val ejercicio: EstadisticasEjercicioRepository,
    private val registrarAbandono: RegistrarAbandonoMisionUseCase,
    private val progresoSeguimiento: ProgresoSeguimientoRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val reloj: Clock,
    private val uso: UsoApps,
    private val permisos: RevisorPermisos,
    @AlcanceApp private val alcance: CoroutineScope,
) : ViewModel() {
    private val misionId = estadoGuardado.toRoute<MisionFlujo>().misionId

    private val _estado = MutableStateFlow(EstadoFlujo())
    val estado: StateFlow<EstadoFlujo> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val mision = obtenerMision(misionId)
            val luchador = runCatching { perfiles.obtenerPerfil().luchadorSeleccionado }.getOrNull()
            val sesion = sesiones.actual()
            val seguimiento = mision?.takeIf { it.tipoMision == TipoMision.TRACKING }?.let { calcularSeguimiento(it) }
            val nivel = mision?.tipoMision?.takeIf { it in ObtenerMinijuegosUseCase.TIPOS }?.let { nivelMinijuego(it) } ?: 0.0
            // Sin cartelera la misión se hace igual, solo que sin pelea.
            val rival = mision?.takeIf { it.tipoMision in PeleaMision.TIPOS }?.let {
                runCatching { cartelera.obtener().rivalDe(it.id) }.onFailure { e -> AppLogger.error(e, "MisionFlujoViewModel") }.getOrNull()
            }
            _estado.update {
                it.copy(
                    cargando = false,
                    rival = rival,
                    usuario = luchador,
                    nivelMinijuego = nivel,
                    mision = mision,
                    luchador = luchador?.let { l -> AssetsIos.imagen(l.imagen) ?: AssetsIos.imagen(l.nombre) },
                    // Si ya está corriendo, se salta el tutorial (como iOS con la Live Activity).
                    // Y el seguimiento con avance de hoy (iOS: `trackingConProgresoHoy`).
                    tutorialVisto = sesion?.misionId == misionId || seguimiento?.tieneProgresoHoy == true,
                    seguimiento = seguimiento,
                )
            }
            sesiones.sesion.collect { s ->
                _estado.update { it.copy(sesion = s?.takeIf { s.misionId == misionId }, otraEnCurso = s != null && s.misionId != misionId) }
            }
        }
    }

    fun comenzar() = _estado.update { it.copy(tutorialVisto = true) }

    /** Al volver del selector de apps. */
    fun revisarApps() {
        viewModelScope.launch {
            val paquetes = obtenerSeleccion(SesionesMision.GRUPO)?.paquetes.orEmpty()
            _estado.update { it.copy(hayAppsDistraccion = paquetes.isNotEmpty()) }
        }
    }

    fun iniciarTiempo() = conMision { mision ->
        try {
            sesiones.iniciar(mision)
        } catch (e: ErrorBloqueo) {
            _estado.update { it.copy(error = "No se pudieron bloquear tus apps: ${e.message}") }
        }
    }

    fun rendirse() = conMision { rendirseDe(it) }

    /** Temporizador: "ME RINDO" suelta las apps y sale de la misión. En iOS: `TiempoView.botonRendirse`. */
    fun rendirseYSalir() = conMision {
        rendirseDe(it)
        _estado.update { e -> e.copy(abandonada = true) }
    }

    /** Rendirse en una misión con reloj que ya empezó es un abandono (M15.11). */
    private suspend fun rendirseDe(mision: Mision) {
        val iniciada = _estado.value.sesion != null
        sesiones.rendirse(mision)
        if (iniciada) registrarAbandono(mision)
    }

    /** Temporizador y meditación: pausar suelta las apps; reanudar las vuelve a bloquear. */
    fun pausar() = conMision { sesiones.pausar(it) }

    fun reanudar() = conMision { mision ->
        try {
            sesiones.reanudar(mision)
        } catch (e: ErrorBloqueo) {
            _estado.update { it.copy(error = "No se pudieron bloquear tus apps: ${e.message}") }
        }
    }

    /** Modo abierto: "terminar y reclamar". El tiempo fijo se termina solo con [revisarFin]. */
    fun terminarTiempo() = conMision { sesiones.terminar(it) }

    /** La pantalla lo llama cada segundo: si se acabó el tiempo fijo, se marca terminada. */
    fun revisarFin(ahora: Instant) {
        val e = _estado.value
        val mision = e.mision ?: return
        val sesion = e.sesion ?: return
        if (!sesion.terminada && RelojMision.seAcabo(mision, sesion, ahora)) {
            conMision { sesiones.terminar(it) }
        }
    }

    /** Relee el uso de hoy; la pantalla lo pide cada 15 s, como iOS. */
    fun actualizarSeguimiento() = conMision { mision ->
        val seguimiento = calcularSeguimiento(mision)
        _estado.update { it.copy(seguimiento = seguimiento) }
    }

    /** Cobra solo las vueltas nuevas y las anota para no volver a pagarlas. En iOS: `TrackingViewModel.completarMision()`. */
    fun reclamarSeguimiento() = conMision { mision ->
        val grupo = mision.identificadorGrupoApps ?: return@conMision
        val unidades = calcularSeguimiento(mision).recompensasPendientes
        if (unidades <= 0) return@conMision
        reclamarDe(mision, unidades) { progresoSeguimiento.registrarUnidadesTrackingReclamadas(grupo.clave, mision.id, unidades) }
    }

    private suspend fun calcularSeguimiento(mision: Mision): EstadoSeguimiento {
        val grupo = mision.identificadorGrupoApps
        val progreso = grupo?.let { runCatching { progresoSeguimiento.obtener(it.clave) }.onFailure { e -> AppLogger.error(e, "MisionFlujoViewModel") }.getOrNull() }
        val configuracion = runCatching { sueno.obtenerConfiguracionHabitoSueno() }.onFailure { AppLogger.error(it, "MisionFlujoViewModel") }.getOrNull()
        // Lo que dice Android, aunque la protección esté apagada.
        val paquetes = grupo?.let { runCatching { obtenerSeleccion(it)?.paquetes }.getOrNull() }.orEmpty()
        val acceso = runCatching { permisos.estado().accesoAlUso }.getOrDefault(false)
        val sesiones = if (acceso) runCatching { uso.sesionesDeHoy(paquetes) }.onFailure { AppLogger.error(it, "MisionFlujoViewModel") }.getOrDefault(emptyList()) else emptyList()
        val medido = if (acceso && paquetes.isNotEmpty()) {
            runCatching { uso.usoDeHoy() }.getOrDefault(emptyMap()).filterKeys { it in paquetes }.values.sumOf { it.seconds }
        } else {
            0L
        }
        return SeguimientoApps.calcular(mision, progreso, reloj.instant(), reloj.zone, configuracion, sesiones, medido, acceso)
    }

    /** [unidades]: vueltas en modo abierto, 1 en lo demás. */
    fun reclamar(unidades: Int = 1) = conMision { reclamarDe(it, unidades) }

    private suspend fun reclamarDe(mision: Mision, unidades: Int, alGuardar: suspend () -> Unit = {}) {
        if (_estado.value.guardando) return
        _estado.update { it.copy(guardando = true, error = null) }
        try {
            val resultado = completarMision(mision, unidades)
            alGuardar()
            presentador.presentar(
                FlujoRecompensa.alCompletarMision(resultado.racha.activada, resultado.racha.diasDeRacha, resultado.recompensaOtorgada, resultado.racha.protectorGanado, resultado.golpePinataDisponible),
                ligaSubida = resultado.ligaSubida,
            )
            if (_estado.value.sesion != null) sesiones.cerrar()
            _estado.update { it.copy(guardando = false, reclamada = true) }
        } catch (e: Exception) {
            AppLogger.error(e, "MisionFlujoViewModel")
            _estado.update { it.copy(guardando = false, error = "No se pudo guardar la misión. Intenta reclamar la recompensa de nuevo.") }
        }
    }

    /** Guarda la marca para el top de lagartijas (M6.9). En iOS: `registrarResultadoSiEsNecesario`. */
    fun registrarLagartijas(inicio: Instant, cantidad: Int) {
        viewModelScope.launch {
            try {
                val luchador = runCatching { perfiles.obtenerPerfil().luchadorSeleccionado.imagen }.getOrNull()
                ejercicio.registrarLagartijas(RegistroLagartijas(fecha = inicio, cantidad = cantidad, luchadorImagen = luchador))
            } catch (e: Exception) {
                AppLogger.error(e, "MisionFlujoViewModel")
                _estado.update { it.copy(error = "No se pudo guardar este resultado para tu top de lagartijas.") }
            }
        }
    }

    /** Las tres campanadas del K.O. */
    fun sonarCampana() = audio.reproducir(Sonido.CAMPANA_KO)

    fun limpiarError() = _estado.update { it.copy(error = null) }

    /**
     * Salir después del tutorial sin reclamar cuenta como abandono (M15.11). Temporizador y
     * meditación siguen corriendo al salir: su abandono es "ME RINDO". En iOS:
     * `MisionFlowContainerView.registrarAbandonoSiAplica`.
     */
    override fun onCleared() {
        val e = _estado.value
        val mision = e.mision ?: return
        if (e.tutorialVisto && !e.reclamada && mision.tipoMision in ABANDONO_AL_SALIR) {
            // viewModelScope ya se canceló: se registra en el alcance de la app.
            alcance.launch { runCatching { registrarAbandono(mision) }.onFailure { AppLogger.error(it, "MisionFlujoViewModel") } }
        }
    }

    private fun conMision(bloque: suspend (Mision) -> Unit) {
        val mision = _estado.value.mision ?: return
        viewModelScope.launch { bloque(mision) }
    }

    private companion object {
        /** Los tipos que ya tienen pantalla y no siguen corriendo al salir (el seguimiento sigue midiendo; lecturas aún no existe). Salir de la carrera la termina. */
        val ABANDONO_AL_SALIR = setOf(TipoMision.ACCIONES, TipoMision.SECUENCIA, TipoMision.ESCENA, TipoMision.TOMAR_FOTO, TipoMision.LAGARTIJAS, TipoMision.CARRERA, TipoMision.OPERACIONES)
    }
}
