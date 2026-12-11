package com.rudoestudio.tiempofuera.features.estadisticas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.habitos.BalanceHabitosUseCase
import com.rudoestudio.tiempofuera.domain.habitos.BalanceSemanal
import com.rudoestudio.tiempofuera.domain.bloqueo.EstadisticasUso
import com.rudoestudio.tiempofuera.domain.bloqueo.ObtenerEstadisticasUsoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tiempo en pantalla (M3.10). En iOS: `ScreenTimeStatsViewModel`. Su configuración (límite y
 * sueño) pasó al perfil en iOS 1.2: `ConfiguracionViewModel`.
 */
@HiltViewModel
class EstadisticasUsoViewModel @Inject constructor(
    private val obtener: ObtenerEstadisticasUsoUseCase,
    private val balanceHabitos: BalanceHabitosUseCase,
) : ViewModel() {
    /** "Esta semana": distracción contra la semana pasada y minutos con provecho (M15.10). */
    private val _balance = MutableStateFlow<BalanceSemanal?>(null)
    val balance: StateFlow<BalanceSemanal?> = _balance.asStateFlow()

    private val _estadisticas = MutableStateFlow<EstadisticasUso?>(null)
    val estadisticas: StateFlow<EstadisticasUso?> = _estadisticas.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun cargar() = ejecutar("No se pudieron leer tus estadísticas. Intenta de nuevo.") {}

    /** Hace el cambio y vuelve a leer todo. */
    private fun ejecutar(mensajeError: String, cambio: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                cambio()
                _estadisticas.value = obtener()
                _balance.value = runCatching { balanceHabitos.semana() }.onFailure { AppLogger.error(it, "EstadisticasUsoViewModel") }.getOrNull()
                _error.value = null
            } catch (e: Exception) {
                AppLogger.error(e, "EstadisticasUsoViewModel")
                _error.value = mensajeError
            }
        }
    }
}
