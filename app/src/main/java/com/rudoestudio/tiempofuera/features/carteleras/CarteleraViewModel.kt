package com.rudoestudio.tiempofuera.features.carteleras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDia
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEventos
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.servicios.HapticService
import com.rudoestudio.tiempofuera.features.recompensas.PresentadorRecompensas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoCarteleraInicio(
    val cartelera: CarteleraDelDia? = null,
    /** El luchador del usuario: su imagen y su tipo salen en los carteles. */
    val luchador: Luchador? = null,
    val error: String? = null,
    /** Misión con reloj en curso: los demás carteles se apagan. */
    val misionEnCurso: Int? = null,
)

/** La función del día en Inicio (M16.3). En iOS: `CarteleraViewModel`. */
@HiltViewModel
class CarteleraViewModel @Inject constructor(
    private val cartelera: CarteleraDelDiaUseCase,
    private val presentador: PresentadorRecompensas,
    perfiles: UserProfileRepository,
    eventos: MisionesEventos,
    sesiones: SesionesMision,
    haptics: HapticService,
) : ViewModel() {
    private val recargas = MutableStateFlow(0)

    // Cambiar de luchador cambia quién queda en desventaja, así que también recarga.
    private val datos = combine(
        perfiles.perfil.map { it.luchadorSeleccionado }.distinctUntilChanged(), cartelera.cambios, recargas,
    ) { luchador, _, _ ->
        try {
            EstadoCarteleraInicio(cartelera.obtener(), luchador)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.error(e, "CarteleraViewModel")
            EstadoCarteleraInicio(luchador = luchador, error = "No se pudo cargar la cartelera de hoy.")
        }
    }

    val estado: StateFlow<EstadoCarteleraInicio> = combine(datos, sesiones.sesion) { d, sesion -> d.copy(misionEnCurso = sesion?.misionId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoCarteleraInicio())

    init {
        viewModelScope.launch { eventos.completadas.collect { haptics.notificacion(HapticService.TipoNotificacion.EXITO) } }
    }

    /** Al volver a la app: al día siguiente sale la función nueva. */
    fun cargar() = recargas.update { it + 1 }

    /** La piñata de la semana en pantalla completa; si hay función ganada sin cobrar, ahí se le pega. */
    fun abrirPinata() = presentador.presentar(
        FlujoRecompensa.PinataSemanal,
        // Solo asomarse a verla no es una recompensa: sin "¡Listo por hoy!" al cerrar.
        salidaClara = estado.value.cartelera?.premioDisponible == true,
    )
}
