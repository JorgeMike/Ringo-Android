package com.rudoestudio.tiempofuera.features.misiones

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.CuentasCarrera
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RastreadorCarrera
import com.rudoestudio.tiempofuera.domain.misiones.RecorridoCarrera
import com.rudoestudio.tiempofuera.domain.perfil.EstadisticasEjercicioRepository
import com.rudoestudio.tiempofuera.domain.perfil.RegistroCarrera
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

data class EstadoCarrera(
    val fase: Fase = Fase.LISTA,
    val objetivoMetros: Double = 1_000.0,
    val recorrido: RecorridoCarrera = RecorridoCarrera(),
    val velocidadKmh: Double = 0.0,
    val segundos: Long = 0,
    val inicio: Instant? = null,
    /** Colonia y ciudad del punto de inicio, para el resumen. */
    val ubicacionInicio: String? = null,
    /** Carreras anteriores a esta, de la más nueva a la más vieja. */
    val otrasCarreras: List<RegistroCarrera> = emptyList(),
    val error: String? = null,
) {
    enum class Fase { LISTA, CORRIENDO, DISTANCIA_INSUFICIENTE, GUARDANDO, RESULTADO }

    val distanciaMetros get() = recorrido.distanciaMetros
    val progreso get() = (distanciaMetros / objetivoMetros).coerceIn(0.0, 1.0).toFloat()
    val objetivoAlcanzado get() = distanciaMetros >= objetivoMetros
    val calorias get() = CuentasCarrera.calorias(distanciaMetros)
    val velocidadPromedioKmh get() = CuentasCarrera.velocidadPromedioKmh(distanciaMetros, segundos)
}

/**
 * La carrera (M6.11): mide con el GPS, cuenta el tiempo y, al llegar a la distancia, la guarda
 * para el top y el resumen. Salir de la pantalla la termina (como iOS). A diferencia de iOS no
 * se guarda en una app de salud y las calorías van con 70 kg. En iOS: `CarreraViewModel`.
 */
@HiltViewModel
class CarreraViewModel @Inject constructor(
    private val rastreador: RastreadorCarrera,
    private val ejercicio: EstadisticasEjercicioRepository,
    private val perfiles: UserProfileRepository,
    private val reloj: Clock,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoCarrera())
    val estado: StateFlow<EstadoCarrera> = _estado.asStateFlow()

    private var medicion: Job? = null
    private var inicioMs = 0L
    private var registrada = false

    fun configurar(mision: Mision) = _estado.update { it.copy(objetivoMetros = CuentasCarrera.distanciaObjetivo(mision)) }

    /** La pantalla lo llama ya con el permiso de ubicación. */
    fun iniciar() {
        val fase = _estado.value.fase
        if (fase != EstadoCarrera.Fase.LISTA && fase != EstadoCarrera.Fase.DISTANCIA_INSUFICIENTE) return
        if (!rastreador.tieneGps()) {
            _estado.update { it.copy(error = "Este teléfono no tiene GPS, así que no podemos medir tu carrera. Échale ganas a otra misión.") }
            return
        }
        if (!rastreador.ubicacionActivada()) {
            _estado.update { it.copy(error = "Prende la ubicación del teléfono para registrar tu carrera.") }
            return
        }
        reiniciar()
        inicioMs = rastreador.ahoraMs()
        _estado.update { it.copy(fase = EstadoCarrera.Fase.CORRIENDO, inicio = reloj.instant()) }
        medicion = viewModelScope.launch {
            launch {
                try {
                    rastreador.puntos().collect { puntos ->
                        _estado.update { e ->
                            val recorrido = e.recorrido.incorporar(puntos, rastreador.ahoraMs())
                            e.copy(recorrido = recorrido, velocidadKmh = recorrido.velocidadKmh(rastreador.ahoraMs()))
                        }
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    AppLogger.error(e, "CarreraViewModel")
                    // Sin GPS no hay carrera: se para el reloj y se puede volver a empezar.
                    medicion?.cancel()
                    medicion = null
                    _estado.update {
                        it.copy(
                            fase = EstadoCarrera.Fase.LISTA, velocidadKmh = 0.0,
                            error = "Se nos cayó el GPS. Revisa que la ubicación esté prendida y arráncale otra vez.",
                        )
                    }
                }
            }
            // El reloj y la velocidad (que baja a 0 si te detienes).
            while (isActive) {
                delay(1_000)
                actualizarReloj()
            }
        }
    }

    /** Antes de la meta es rendirse; ya alcanzada, guarda la carrera. */
    fun finalizar() {
        if (_estado.value.fase != EstadoCarrera.Fase.CORRIENDO) return
        detener()
        if (!_estado.value.objetivoAlcanzado) {
            _estado.update { it.copy(fase = EstadoCarrera.Fase.DISTANCIA_INSUFICIENTE) }
            return
        }
        _estado.update { it.copy(fase = EstadoCarrera.Fase.GUARDANDO) }
        viewModelScope.launch {
            val e = _estado.value
            // Sin buena señal el Geocoder puede tardar mucho: si no contesta a tiempo, se guarda sin colonia.
            val ubicacion = e.recorrido.ruta.firstOrNull()?.let { punto ->
                withTimeoutOrNull(LIMITE_LUGAR_MS) { runCatching { rastreador.lugar(punto) }.getOrNull() }
            }
            _estado.update { it.copy(ubicacionInicio = ubicacion) }
            registrar()
            _estado.update { it.copy(fase = EstadoCarrera.Fase.RESULTADO) }
        }
    }

    /** "DESCARTAR Y REINTENTAR". */
    fun reiniciar() {
        detener()
        registrada = false
        _estado.update { EstadoCarrera(objetivoMetros = it.objetivoMetros) }
    }

    fun limpiarError() = _estado.update { it.copy(error = null) }

    /** Lee las anteriores antes de guardar esta, para que no salga entre las "otras". */
    private suspend fun registrar() {
        if (registrada) return
        val e = _estado.value
        val inicio = e.inicio ?: return
        try {
            val otras = ejercicio.obtenerCarrerasRecientes()
            val luchador = runCatching { perfiles.obtenerPerfil().luchadorSeleccionado.imagen }.getOrNull()
            ejercicio.registrarCarrera(
                RegistroCarrera(
                    fecha = inicio,
                    distanciaMetros = e.distanciaMetros,
                    velocidadPromedioKmh = e.velocidadPromedioKmh,
                    luchadorImagen = luchador,
                    ubicacion = e.ubicacionInicio,
                ),
            )
            registrada = true
            _estado.update { it.copy(otrasCarreras = otras) }
        } catch (ex: Exception) {
            AppLogger.error(ex, "CarreraViewModel")
            _estado.update { it.copy(error = "No se pudo agregar esta carrera a tu top. Tu recompensa sí te toca.") }
        }
    }

    private fun actualizarReloj() {
        val ahora = rastreador.ahoraMs()
        _estado.update {
            it.copy(segundos = (ahora - inicioMs) / 1_000, velocidadKmh = it.recorrido.velocidadKmh(ahora))
        }
    }

    private fun detener() {
        if (medicion == null) return
        medicion?.cancel()
        medicion = null
        actualizarReloj()
        _estado.update { it.copy(velocidadKmh = 0.0) }
    }

    private companion object {
        /** Cuánto se espera la colonia y ciudad del inicio antes de guardar sin ellas. */
        const val LIMITE_LUGAR_MS = 5_000L
    }
}
