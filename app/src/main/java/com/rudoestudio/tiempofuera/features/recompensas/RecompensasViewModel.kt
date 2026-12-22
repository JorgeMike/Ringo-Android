package com.rudoestudio.tiempofuera.features.recompensas

import kotlin.coroutines.cancellation.CancellationException
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDia
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase
import com.rudoestudio.tiempofuera.domain.carteleras.PremioFuncion
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.rudoestudio.tiempofuera.domain.habitos.SalidaClaraUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.luchadores.CalculadorDeNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.luchadores.RecolectarLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.tienda.ComprarItemTiendaUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.ResultadoRecoleccion
import com.rudoestudio.tiempofuera.domain.luchadores.SorteoLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.servicios.AudioService
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * La celebración que hay que mostrar encima de todo, de cualquier pantalla (p. ej. al
 * reclamar una misión). `MainScaffold` la dibuja mientras no sea `null`. En iOS: el
 * `recompensaFlowActivo` de `MainTabView` con `.recompensaFlow`.
 */
@Singleton
class PresentadorRecompensas @Inject constructor() {
    private val _flujo = MutableStateFlow<FlujoRecompensa?>(null)
    val flujo: StateFlow<FlujoRecompensa?> = _flujo.asStateFlow()

    /** Si al terminar toca "¡Listo por hoy!". En iOS: `recompensaFlow(salidaClara:)`. */
    var conSalidaClara: Boolean = true
        private set

    /** La liga que subió con la misión que se festeja: al cerrar se va a ver la subida (M16.8). */
    var ligaSubida: Int? = null
        private set

    /** @param salidaClara `false` para lo que no es una recompensa de verdad (el laboratorio). */
    fun presentar(flujo: FlujoRecompensa, salidaClara: Boolean = true, ligaSubida: Int? = null) {
        conSalidaClara = salidaClara
        this.ligaSubida = ligaSubida
        _flujo.value = flujo
    }

    /**
     * Deja terminar una animación antes del festejo. No se cancela si se cierra la pantalla: el
     * festejo trae los sobres y sin él se perderían.
     */
    suspend fun presentarTras(esperaMs: Long, flujo: FlujoRecompensa) = withContext(NonCancellable) {
        delay(esperaMs)
        presentar(flujo)
    }

    fun cerrar() {
        _flujo.value = null
    }
}

/**
 * Lo que necesitan las pantallas de recompensa: sortear y recolectar el luchador del sobre,
 * la curva de nivel y la campana. En iOS: `SobrePersonajeViewModel` más las fábricas de
 * `RecompensaFlowCoordinatorFactory+Environment`.
 */
@HiltViewModel
class RecompensasViewModel @Inject constructor(
    private val presentador: PresentadorRecompensas,
    private val sorteo: SorteoLuchadorUseCase,
    private val recolectarLuchador: RecolectarLuchadorUseCase,
    private val calculador: CalculadorDeNivel,
    private val audio: AudioService,
    private val salidaClaraHoy: SalidaClaraUseCase,
    private val tienda: ComprarItemTiendaUseCase,
    private val cartelera: CarteleraDelDiaUseCase,
    perfiles: UserProfileRepository,
) : ViewModel() {
    private val _salidaClara = MutableStateFlow(false)

    /** "¡Listo por hoy!" al terminar una celebración, una vez al día (M15.10). */
    val salidaClara: StateFlow<Boolean> = _salidaClara.asStateFlow()

    /** Liga que hay que abrir para ver su subida. En iOS: `MainTabView.irTrasRecompensaDeMision`. */
    private val _ligaPorAbrir = MutableStateFlow<Int?>(null)
    val ligaPorAbrir: StateFlow<Int?> = _ligaPorAbrir.asStateFlow()

    /** La que espera a que se cierre "¡Listo por hoy!"; en iOS la animación corre tapada por ese aviso. */
    private var ligaEnEspera: Int? = null

    fun ligaAbierta() {
        _ligaPorAbrir.value = null
    }

    fun cerrarSalidaClara() {
        _salidaClara.value = false
        _ligaPorAbrir.value = ligaEnEspera
        ligaEnEspera = null
    }

    val presentado: StateFlow<FlujoRecompensa?> = presentador.flujo

    /** Imagen del luchador equipado, para racha y misión completada. */
    val luchadorEquipado: StateFlow<Int?> = perfiles.perfil
        .map { p -> p.luchadorSeleccionado.let { AssetsIos.imagen(it.imagen) ?: AssetsIos.imagen(it.nombre) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** `null` si no hay luchadores que sortear (en iOS: "No se pudo abrir el sobre"). */
    suspend fun sortear(rareza: Rareza): Luchador? = try {
        sorteo(rareza)
    } catch (e: Exception) {
        AppLogger.error(e, "RecompensasViewModel")
        null
    }

    /**
     * Al recolectar se tacha el sobre pendiente de la tienda, si lo había (en iOS: `alEntregar`
     * de `SobrePersonajeViewModel`). El luchador sale de un sobre de su misma rareza.
     */
    suspend fun recolectar(luchador: Luchador): Result<ResultadoRecoleccion> =
        runCatching { recolectarLuchador(luchador.id) }
            .onSuccess { runCatching { tienda.marcarSobreEntregado(luchador.rareza) }.onFailure { AppLogger.error(it, "RecompensasViewModel") } }
            .onFailure { AppLogger.error(it, "RecompensasViewModel") }

    /** Cómo está la piñata de la semana; `null` si no se pudo leer. */
    suspend fun carteleraDeHoy(): CarteleraDelDia? = try {
        cartelera.obtener()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLogger.error(e, "RecompensasViewModel")
        null
    }

    /**
     * Cobra el golpe a la piñata de la semana; `null` si no se pudo. No se cancela al cerrar la
     * pantalla: dejaría el premio a medias.
     */
    suspend fun golpearPinataSemanal(): PremioFuncion? = try {
        withContext(NonCancellable) { cartelera.cobrarPremio() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLogger.error(e, "RecompensasViewModel")
        null
    }

    fun nivel(puntos: Int): Int = calculador.nivelActual(puntos)

    fun progreso(puntos: Int): Float = calculador.progreso(puntos).toFloat()

    /** El "¡ta-da!" de misión completada (iOS 1.2; antes era la campana del ring). */
    fun sonarMisionCompletada() = audio.reproducir(Sonido.MISION_COMPLETADA)

    fun fanfarriaLuchaGanada() = audio.reproducir(Sonido.LUCHA_GANADA)

    fun golpe() = audio.reproducir(Sonido.GOLPE)

    fun cerrar() {
        val salidaClara = presentador.conSalidaClara
        val liga = presentador.ligaSubida
        presentador.cerrar()
        if (!salidaClara) return
        viewModelScope.launch {
            if (runCatching { salidaClaraHoy.tocaHoy() }.onFailure { AppLogger.error(it, "RecompensasViewModel") }.getOrDefault(false)) {
                ligaEnEspera = liga
                _salidaClara.value = true
            } else {
                _ligaPorAbrir.value = liga
            }
        }
    }
}
