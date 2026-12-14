package com.rudoestudio.tiempofuera.features.ligas

import com.rudoestudio.tiempofuera.domain.ligas.racha
import com.rudoestudio.tiempofuera.domain.ligas.TramoLiga
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import com.rudoestudio.tiempofuera.domain.ligas.diasCumplidos
import com.rudoestudio.tiempofuera.domain.ligas.consuelo
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.ConstanciaBarrera
import java.time.Instant
import com.rudoestudio.tiempofuera.domain.misiones.disponibleEn
import com.rudoestudio.tiempofuera.domain.misiones.EsperaMisionesRepository
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import com.rudoestudio.tiempofuera.domain.habitos.PlanearHabitoUseCase
import com.rudoestudio.tiempofuera.domain.ligas.EvaluadorProgresoLiga
import com.rudoestudio.tiempofuera.domain.ligas.GuardarProgresoLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.IntentosBarreraUseCase
import com.rudoestudio.tiempofuera.domain.ligas.PreferenciasPeleaRepository
import com.rudoestudio.tiempofuera.domain.ligas.Liga
import com.rudoestudio.tiempofuera.domain.ligas.NivelLiga
import com.rudoestudio.tiempofuera.domain.ligas.ObtenerLigasUseCase
import com.rudoestudio.tiempofuera.domain.ligas.ObtenerProgresoLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import com.rudoestudio.tiempofuera.domain.ligas.RecolectarRecompensaLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.TipoNivel
import com.rudoestudio.tiempofuera.domain.luchadores.EstadoNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEventos
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.recompensas.PantallaRecompensa
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.features.recompensas.PresentadorRecompensas
import com.rudoestudio.tiempofuera.navigation.LigaNiveles
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Una pelea de barrera abierta. En iOS: `nivelPresentacionPelea` + `nivelBarreraActivo`. */
data class PeleaEnCurso(
    val nivel: NivelLiga,
    /** Tu luchador al entrar: si cambia a medio camino, la pelea sigue con el mismo. */
    val luchador: Luchador,
    val rival: Luchador,
    /** Primero el cartel "VS"; al terminar, el minijuego. */
    val enCartel: Boolean = true,
    /** Cada reintento vuelve a crear el minijuego desde cero. */
    val intento: Int = 0,
    val intentosRestantes: Int,
    val mostrarInstrucciones: Boolean,
)

data class EstadoLiga(
    val cargando: Boolean = true,
    val liga: Liga? = null,
    val progreso: ProgresoUsuarioLiga? = null,
    /** Los 100 niveles (los sobres al azar se sortean una vez al abrir). */
    val niveles: List<NivelLiga> = emptyList(),
    val luchador: Luchador? = null,
    /** Ids de las misiones de la liga que ya se hicieron hoy. */
    val misionesHechasHoy: Set<Int> = emptySet(),
    /** Hasta cuándo sigue en espera cada misión rápida (solo las que lo están). */
    val disponibleEn: Map<Int, Instant> = emptyMap(),
    /** Días de los últimos 4 (contando hoy) en que cumpliste esta liga: abren las barreras. */
    val diasConstancia: Int = 0,
    /** Días seguidos cumpliendo esta liga. */
    val rachaLiga: Int = 0,
    /** "Tu constancia te abrió el paso…" tras perder una pelea y pasar con medio premio. */
    val avisoPase: String? = null,
    val error: String? = null,
    /** Misión con reloj en curso: las demás de la bandeja se apagan. */
    val misionEnCurso: Int? = null,
    /** La pelea de barrera abierta: primero el cartel "VS" y luego el minijuego (M15.7). */
    val pelea: PeleaEnCurso? = null,
    /** "Ya usaste tus 3 intentos de hoy en esta barrera…" */
    val mensajeSinIntentos: String? = null,
    /** El "¿cuándo y dónde?" de esta liga (M15.10). */
    val intencion: IntencionHabito? = null,
    val editandoIntencion: Boolean = false,
) {
    val paleta: PaletaLiga get() = PaletaLiga.para(liga?.id ?: 1)

    /** Los 5 tramos del camino (iOS 1.2). */
    val tramos: List<TramoLiga> get() = TramoLiga.tramos(liga?.id ?: 1)

    fun tramoQueAbre(nivel: NivelLiga): TramoLiga? = tramos.firstOrNull { it.niveles.first == nivel.id }

    fun superado(tramo: TramoLiga): Boolean = progreso?.let { TramoLiga.superado(tramo, it) } ?: false

    fun cerrado(tramo: TramoLiga): Boolean = progreso?.let { TramoLiga.cerrado(tramo, it) } ?: true

    /** Los niveles de un tramo que no se ha abierto se ven apagados. */
    fun enTramoCerrado(nivel: NivelLiga): Boolean = tramos.firstOrNull { nivel.id in it.niveles }?.let(::cerrado) ?: false

    val visibles: List<NivelLiga>
        get() = progreso?.let { EvaluadorProgresoLiga.nivelesVisibles(niveles, it) }.orEmpty()

    fun estado(nivel: NivelLiga): EstadoNivel =
        progreso?.let { EvaluadorProgresoLiga.calcularEstado(nivel, it) } ?: EstadoNivel.BLOQUEADO

    val expTotal: Int get() = progreso?.totalExp?.toInt() ?: 0

    /** `null`: ya no hay más niveles. */
    val expSiguiente: Double? get() = progreso?.let { EvaluadorProgresoLiga.expSiguienteNivel(niveles, it) }

    val avance: Float
        get() {
            val siguiente = expSiguiente ?: return 1f
            if (siguiente <= 0) return 1f
            return ((progreso?.totalExp ?: 0.0) / siguiente).toFloat().coerceIn(0f, 1f)
        }

    /** Las barreras se pelean solo con constancia (3 de los últimos 4 días). */
    val puedePelear: Boolean get() = ConstanciaBarrera.puedePelear(diasConstancia)

    /** Lo que falta para abrir las barreras, o `null` si ya están abiertas. */
    val textoConstancia: String? get() = ConstanciaBarrera.texto(diasConstancia)

    val misiones: List<Mision> get() = liga?.misiones.orEmpty().map { it.copy(completada = it.id in misionesHechasHoy) }
}

/**
 * El camino de una liga (M9.2): avanza con la experiencia de sus misiones, se cobran los
 * niveles y las barreras se pelean. En iOS: `LigaNivelesViewModel`.
 */
@HiltViewModel
class LigaNivelesViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val obtenerLigas: ObtenerLigasUseCase,
    private val obtenerProgreso: ObtenerProgresoLigaUseCase,
    private val guardarProgreso: GuardarProgresoLigaUseCase,
    private val recolectarRecompensa: RecolectarRecompensaLigaUseCase,
    private val perfiles: UserProfileRepository,
    private val progresoDiario: ProgresoDiarioRepository,
    private val presentador: PresentadorRecompensas,
    private val audio: AudioService,
    eventos: MisionesEventos,
    private val esperas: EsperaMisionesRepository,
    private val expDiaria: ExpDiariaLigaRepository,
    sesiones: SesionesMision,
    private val intentos: IntentosBarreraUseCase,
    private val preferenciasPelea: PreferenciasPeleaRepository,
    private val planearHabito: PlanearHabitoUseCase,
    private val reloj: Clock,
) : ViewModel() {
    /** El festejo de cobrar la barrera con consuelo espera a que se cierre el aviso del pase. */
    private var flujoPendiente: FlujoRecompensa? = null

    private val ligaId = estadoGuardado.toRoute<LigaNiveles>().ligaId

    private val _estado = MutableStateFlow(EstadoLiga())
    val estado: StateFlow<EstadoLiga> = _estado.asStateFlow()

    // region Cuándo y dónde (M15.10). En iOS: `LigaNivelesViewModel.guardarIntencion`.

    fun editarIntencion() = _estado.update { it.copy(editandoIntencion = true) }

    fun cerrarIntencion() = _estado.update { it.copy(editandoIntencion = false) }

    fun guardarIntencion(nueva: IntencionHabito) {
        _estado.update { it.copy(intencion = nueva, editandoIntencion = false) }
        viewModelScope.launch {
            try {
                planearHabito.guardar(nueva, ligaId)
            } catch (e: Exception) {
                AppLogger.error(e, "LigaNivelesViewModel")
            }
        }
    }

    // endregion

    init {
        viewModelScope.launch {
            try {
                val liga = obtenerLigas().first { it.id == ligaId }
                _estado.update {
                    it.copy(cargando = false, liga = liga, niveles = liga.niveles().sortedBy { n -> n.id }, progreso = obtenerProgreso(ligaId))
                }
                evaluarYGuardar()
                refrescarMisiones()
                val intencion = planearHabito.obtener(ligaId)
                _estado.update { it.copy(intencion = intencion) }
            } catch (e: Exception) {
                AppLogger.error(e, "LigaNivelesViewModel")
                _estado.update { it.copy(cargando = false, error = "No se pudo abrir la liga. Intenta de nuevo.") }
            }
        }
        viewModelScope.launch {
            perfiles.perfil.collect { p -> _estado.update { it.copy(luchador = p.luchadorSeleccionado) } }
        }
        viewModelScope.launch {
            sesiones.sesion.collect { s -> _estado.update { it.copy(misionEnCurso = s?.misionId) } }
        }
        // Una misión de esta liga da experiencia: el camino avanza sin recargar.
        viewModelScope.launch {
            eventos.completadas.collect { resultado ->
                val nuevo = resultado.progresoLigaActualizado?.takeIf { it.ligaId == ligaId } ?: return@collect
                _estado.update { it.copy(progreso = nuevo.copy(nivelesDesbloqueados = nuevo.nivelesDesbloqueados + it.progreso?.nivelesDesbloqueados.orEmpty())) }
                evaluarYGuardar()
                refrescarMisiones()
            }
        }
    }

    fun refrescarMisiones() {
        viewModelScope.launch {
            val hechas = progresoDiario.obtenerProgreso(LocalDate.now(reloj))?.misiones.orEmpty().toSet()
            val ahora = reloj.instant()
            val disponibleEn = _estado.value.liga?.misiones.orEmpty()
                .mapNotNull { m -> m.disponibleEn(esperas.ultimaVez(m.id), ahora)?.let { m.id to it } }
                .toMap()
            val hoy = LocalDate.now(reloj)
            val constancia = expDiaria.diasCumplidos(ligaId, ConstanciaBarrera.VENTANA, hoy)
            val rachaLiga = expDiaria.racha(ligaId, hoy)
            _estado.update {
                it.copy(misionesHechasHoy = hechas, disponibleEn = disponibleEn, diasConstancia = constancia, rachaLiga = rachaLiga)
            }
        }
    }

    /**
     * Cobra un nivel y festeja: subida del luchador y sobres. En iOS: `recolectarRecompensa` +
     * `mostrarRecompensaPendiente`.
     * @param esperaMs lo que falta de la animación de cobro ([AnimacionCobro]) antes del festejo.
     */
    fun cobrar(nivel: NivelLiga, esperaMs: Long) =
        cobrar(nivel, ganoLucha = false) { it?.let { flujo -> presentador.presentarTras(esperaMs, flujo) } }

    /** El rival de una barrera; si no trae, el luchador estrella de la liga (como iOS). */
    fun rival(nivel: NivelLiga): Luchador? = nivel.luchadorBarrera ?: _estado.value.liga?.luchadorEstrella

    private fun cobrar(nivel: NivelLiga, ganoLucha: Boolean, alCobrar: suspend (FlujoRecompensa?) -> Unit = { it?.let(presentador::presentar) }) {
        viewModelScope.launch {
            try {
                val antes = _estado.value.luchador
                val subida = recolectarRecompensa(ligaId, nivel)
                desbloquear(nivel)
                alCobrar(
                    antes?.let {
                        val lucha = if (ganoLucha) PantallaRecompensa.LuchaGanada(nivel.recompensa, it, rival(nivel)) else null
                        FlujoRecompensa.alCobrarNivel(nivel.recompensa.sobres, nivel.id, subida, it, lucha)
                    },
                )
            } catch (e: Exception) {
                AppLogger.error(e, "LigaNivelesViewModel")
                _estado.update { it.copy(error = "No se pudo cobrar el nivel. Intenta de nuevo.") }
            }
        }
    }

    /**
     * "A PELEAR": entrar gasta un intento (salir a medias no lo devuelve) y abre el cartel "VS".
     * En iOS: `iniciarMinijuego(para:)`.
     */
    fun iniciarPelea(nivel: NivelLiga) {
        val e = _estado.value
        if (nivel.tipo != TipoNivel.BARRERA || !e.puedePelear || e.pelea != null) return
        val luchador = e.luchador ?: return
        val rival = rival(nivel) ?: return
        viewModelScope.launch {
            try {
                if (!intentos.consumir(ligaId, nivel.id)) {
                    _estado.update { it.copy(mensajeSinIntentos = IntentosBarreraUseCase.MENSAJE_SIN_INTENTOS) }
                    return@launch
                }
                val pelea = PeleaEnCurso(
                    nivel, luchador, rival,
                    intentosRestantes = intentos.restantes(ligaId, nivel.id),
                    mostrarInstrucciones = !preferenciasPelea.ocultarInstrucciones(),
                )
                _estado.update { it.copy(pelea = pelea) }
            } catch (ex: Exception) {
                AppLogger.error(ex, "LigaNivelesViewModel")
                _estado.update { it.copy(error = "No se pudo empezar la pelea. Intenta de nuevo.") }
            }
        }
    }

    /** Termina el cartel "VS" y abre el minijuego. En iOS: `empezarPelea`. */
    fun empezarMinijuego() = _estado.update { it.copy(pelea = it.pelea?.copy(enCartel = false)) }

    /** "Volver a intentar" tras perder: gasta otro intento. En iOS: `MinijuegoBarreraViewModel.reiniciar`. */
    fun reintentarPelea() {
        val pelea = _estado.value.pelea ?: return
        viewModelScope.launch {
            try {
                val pudo = intentos.consumir(ligaId, pelea.nivel.id)
                val restantes = intentos.restantes(ligaId, pelea.nivel.id)
                _estado.update {
                    it.copy(
                        pelea = it.pelea?.let { p ->
                            if (pudo) p.copy(intento = p.intento + 1, intentosRestantes = restantes, mostrarInstrucciones = false)
                            else p.copy(intentosRestantes = restantes)
                        },
                    )
                }
            } catch (ex: Exception) {
                AppLogger.error(ex, "LigaNivelesViewModel")
            }
        }
    }

    fun salirDePelea() = _estado.update { it.copy(pelea = null) }

    fun noVolverAMostrarInstrucciones() {
        viewModelScope.launch { runCatching { preferenciasPelea.guardarOcultarInstrucciones(true) } }
    }

    fun cerrarSinIntentos() = _estado.update { it.copy(mensajeSinIntentos = null) }

    /** Ganó la pelea de la barrera: se cobra y festeja con "¡Lucha ganada!". En iOS: `completarBarrera`. */
    fun ganarBarrera(nivel: NivelLiga) {
        _estado.update { it.copy(pelea = null) }
        if (nivel.tipo != TipoNivel.BARRERA || !_estado.value.puedePelear) return
        cobrar(nivel, ganoLucha = true)
    }

    /**
     * Perdiste la pelea, pero cumpliste tu hábito: pasas con medio premio (mitad de poder y
     * monedas, sin sobres ni protector). En iOS: `pasarBarreraConConsuelo`.
     */
    fun pasarConConsuelo(nivel: NivelLiga) {
        _estado.update { it.copy(pelea = null) }
        if (nivel.tipo != TipoNivel.BARRERA || !_estado.value.puedePelear) return
        val consuelo = nivel.recompensa.consuelo
        cobrar(nivel.copy(recompensa = consuelo), ganoLucha = false) { flujo ->
            flujoPendiente = flujo
            val premios = listOfNotNull(
                consuelo.puntosPoder.takeIf { it > 0 }?.let { "$it de poder" },
                consuelo.monedas.takeIf { it > 0 }?.let { "$it monedas" },
            )
            val nombre = rival(nivel)?.nombre ?: "tu rival"
            val aviso = "Tu constancia te abrió el paso" +
                (if (premios.isEmpty()) "." else ": ganaste ${premios.joinToString(" y ")}.") +
                " Ganarle a $nombre daba el premio completo."
            _estado.update { it.copy(avisoPase = aviso) }
        }
    }

    /** Cierra el aviso del pase y sigue con el festejo, si lo hay. En iOS: `cerrarAvisoPaseBarrera`. */
    fun cerrarAvisoPase() {
        _estado.update { it.copy(avisoPase = null) }
        flujoPendiente?.let(presentador::presentar)
        flujoPendiente = null
    }

    fun sonar(sonido: SonidoPelea) = audio.reproducir(
        when (sonido) {
            SonidoPelea.CAMPANA -> Sonido.CAMPANA
            SonidoPelea.GOLPE -> Sonido.GOLPE
            SonidoPelea.GOLPE_RECIBIDO -> Sonido.GOLPE_RECIBIDO
            SonidoPelea.COMBO -> Sonido.COMBO
        },
    )

    fun sonarCartel(sonido: SonidoCartel) = audio.reproducir(
        when (sonido) {
            SonidoCartel.CHOQUE -> Sonido.SUBIDA_NIVEL
            SonidoCartel.LUCHADOR -> Sonido.GOLPE
            SonidoCartel.VS -> Sonido.COMBO
        },
    )

    /** Herramienta de prueba (solo debug): devuelve los intentos de hoy en las barreras de esta liga. */
    fun reiniciarIntentosDePrueba() {
        viewModelScope.launch {
            _estado.value.niveles.filter { it.tipo == TipoNivel.BARRERA }.forEach { intentos.reiniciarDeHoy(ligaId, it.id) }
        }
    }

    /** Herramienta de prueba (solo debug): marca los últimos 3 días como cumplidos para poder pelear. En iOS: `marcarConstanciaDePrueba`. */
    fun marcarConstanciaDePrueba() {
        viewModelScope.launch {
            val hoy = LocalDate.now(reloj)
            repeat(ConstanciaBarrera.DIAS) { atras -> expDiaria.sumar(1.0, ligaId, hoy.minusDays(atras.toLong())) }
            refrescarMisiones()
        }
    }

    /** Herramienta de prueba (solo debug), como la `TestingBarView` de iOS. */
    fun sumarExpDePrueba(exp: Double) {
        _estado.update { it.copy(progreso = it.progreso?.copy(totalExp = it.progreso.totalExp + exp)) }
        viewModelScope.launch {
            _estado.value.progreso?.let { guardarProgreso(it) }
            evaluarYGuardar()
        }
    }

    fun limpiarError() = _estado.update { it.copy(error = null) }

    private suspend fun desbloquear(nivel: NivelLiga) {
        _estado.update { it.copy(progreso = it.progreso?.let { p -> p.copy(nivelesDesbloqueados = p.nivelesDesbloqueados + nivel.id) }) }
        evaluarYGuardar()
    }

    private suspend fun evaluarYGuardar() {
        val e = _estado.value
        val progreso = e.progreso ?: return
        val avanzado = EvaluadorProgresoLiga.evaluarAvance(progreso, e.niveles) ?: return
        _estado.update { it.copy(progreso = avanzado) }
        try {
            guardarProgreso(avanzado)
        } catch (ex: Exception) {
            AppLogger.error(ex, "LigaNivelesViewModel")
            _estado.update { it.copy(error = "No se pudo guardar tu avance. Intenta de nuevo.") }
        }
    }
}
