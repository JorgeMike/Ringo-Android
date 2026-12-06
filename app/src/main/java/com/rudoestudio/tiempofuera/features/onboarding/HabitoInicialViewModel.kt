package com.rudoestudio.tiempofuera.features.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.ligas.Liga
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadas
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository
import com.rudoestudio.tiempofuera.domain.ligas.ObtenerLigasUseCase
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoHabitoInicial(
    val ligas: List<Liga> = emptyList(),
    val seleccion: Set<Int> = emptySet(),
    val guardando: Boolean = false,
    val error: String? = null,
) {
    /** Al menos un hábito para continuar. */
    val puedeContinuar: Boolean get() = seleccion.isNotEmpty() && !guardando
}

/**
 * Último paso del onboarding: el usuario elige qué hábitos (ligas) quiere formar; las demás
 * quedan bloqueadas y puede abrirlas cuando quiera (M15.6). En iOS: `HabitoInicialViewModel`.
 */
@HiltViewModel
class HabitoInicialViewModel @Inject constructor(
    private val obtenerLigas: ObtenerLigasUseCase,
    private val progresos: ProgresoLigaRepository,
    private val desbloqueadas: LigasDesbloqueadasRepository,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoHabitoInicial())
    val estado: StateFlow<EstadoHabitoInicial> = _estado.asStateFlow()

    private var cargado = false

    /** Preselecciona las ligas de sus divisiones y las que ya tienen avance (si regresa con su cuenta). */
    fun cargar(divisiones: Set<DivisionMision>) {
        if (cargado) return
        cargado = true
        viewModelScope.launch {
            try {
                val ligas = obtenerLigas()
                val avance = ligas.mapNotNull { progresos.obtenerProgreso(it.id) }
                val seleccion = LigasDesbloqueadas.preseleccion(divisiones, avance).intersect(ligas.map { it.id }.toSet())
                _estado.update { it.copy(ligas = ligas, seleccion = seleccion) }
            } catch (e: Exception) {
                AppLogger.error(e, "HabitoInicialViewModel")
                cargado = false
                _estado.update { it.copy(error = "No se pudieron cargar las ligas. Intenta de nuevo.") }
            }
        }
    }

    fun alternar(liga: Liga) = _estado.update {
        it.copy(seleccion = if (liga.id in it.seleccion) it.seleccion - liga.id else it.seleccion + liga.id)
    }

    fun guardar(alTerminar: () -> Unit) {
        val actual = _estado.value
        if (!actual.puedeContinuar) return
        _estado.update { it.copy(guardando = true) }
        viewModelScope.launch {
            try {
                desbloqueadas.guardar(actual.seleccion)
                _estado.update { it.copy(guardando = false) }
                alTerminar()
            } catch (e: Exception) {
                AppLogger.error(e, "HabitoInicialViewModel")
                _estado.update { it.copy(guardando = false, error = "No se pudo guardar tu elección. Intenta de nuevo.") }
            }
        }
    }

    fun limpiarError() = _estado.update { it.copy(error = null) }
}
