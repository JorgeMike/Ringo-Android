package com.rudoestudio.tiempofuera.features.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.bloqueo.CalculoEstadisticas
import com.rudoestudio.tiempofuera.domain.bloqueo.ObtenerSeleccionAppsUseCase
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoAppsRepository
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientoSensiblesUseCase
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class EstadoConfiguracion(
    /** Límite diario de las apps de distracción, en segundos; `null` = sin límite. */
    val limiteDiarioSegundos: Long? = null,
    val sueno: ConfiguracionHabitoSueno = CalculoEstadisticas.SUENO_POR_DEFECTO,
    /** Sin el consentimiento del horario de sueño, el panel no se edita (iOS 1.2). */
    val suenoAutorizado: Boolean = true,
    /** Cuántas apps tiene elegidas cada grupo. */
    val appsElegidas: Map<TipoGrupoApps, Int> = emptyMap(),
    val error: String? = null,
) {
    val puedeBajarLimite: Boolean get() = (limiteDiarioSegundos ?: 0) > 0
    val puedeSubirLimite: Boolean get() = (limiteDiarioSegundos ?: 0) < ConfiguracionGrupoApps.MINUTOS_MAXIMOS_DIARIOS * 60L
}

/**
 * Configuración del tiempo en pantalla dentro del perfil: límite diario, horario de sueño y
 * grupos de apps. En iOS 1.2 es la parte de `ScreenTimeStatsViewModel` que usa
 * `ConfiguracionView`; antes vivía en Tiempo en pantalla. El motor de bloqueo lee los cambios
 * solo: no hay nada que reprogramar.
 */
@HiltViewModel
class ConfiguracionViewModel @Inject constructor(
    private val configuraciones: ConfiguracionGrupoAppsRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val seleccion: ObtenerSeleccionAppsUseCase,
    private val consentimientos: ConsentimientoSensiblesUseCase,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoConfiguracion())
    val estado: StateFlow<EstadoConfiguracion> = _estado.asStateFlow()

    fun cargar() = ejecutar("No se pudo leer tu configuración. Intenta de nuevo.") {}

    /** De 5 en 5 minutos, entre "sin límite" y 24 h. */
    fun ajustarLimite(minutos: Int) = ejecutar("No se pudo guardar el límite diario.") {
        val clave = TipoGrupoApps.DISTRACCION.clave
        val previo = configuraciones.obtenerConfiguracion(clave) ?: ConfiguracionGrupoApps(TipoGrupoApps.DISTRACCION)
        val ajustado = ((previo.tiempoMaximoDiario ?: 0) + minutos * 60L)
            .coerceIn(0, ConfiguracionGrupoApps.MINUTOS_MAXIMOS_DIARIOS * 60L)
        configuraciones.guardar(previo.copy(tiempoMaximoDiario = ajustado.takeIf { it > 0 }), clave)
    }

    fun cambiarHoraDespertar(hora: LocalTime) = guardarSueno { it.copy(horaInicioDia = hora.hour * 60 + hora.minute) }

    fun cambiarHoraDormir(hora: LocalTime) = guardarSueno { it.copy(horaFinDia = hora.hour * 60 + hora.minute) }

    /** Entre 20 min y 2 h, como iOS. */
    fun cambiarColchon(minutos: Int) = guardarSueno { it.copy(colchonUso = minutos.coerceIn(COLCHON_MINIMO, COLCHON_MAXIMO)) }

    /**
     * Ya se dio el consentimiento del horario de sueño: el panel se puede editar. Se vuelve a leer
     * todo porque, sin él, el repositorio no entregaba el horario guardado.
     */
    fun suenoAutorizado() = cargar()

    private fun guardarSueno(cambio: (ConfiguracionHabitoSueno) -> ConfiguracionHabitoSueno) =
        ejecutar("No se pudo guardar el horario de sueño.") {
            sueno.guardarConfiguracionHabitoSueno(cambio(_estado.value.sueno))
        }

    /** Hace el cambio y vuelve a leer todo. */
    private fun ejecutar(mensajeError: String, cambio: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                cambio()
                val limite = configuraciones.obtenerConfiguracion(TipoGrupoApps.DISTRACCION.clave)?.tiempoMaximoDiario
                val horario = sueno.obtenerConfiguracionHabitoSueno() ?: CalculoEstadisticas.SUENO_POR_DEFECTO
                val autorizado = runCatching { consentimientos.estaAutorizado(TratamientoSensible.SUENO) }
                    .onFailure { AppLogger.error(it, "ConfiguracionViewModel") }
                    .getOrDefault(false)
                val apps = GRUPOS.associateWith { seleccion(it)?.paquetes?.size ?: 0 }
                _estado.update {
                    it.copy(limiteDiarioSegundos = limite, sueno = horario, suenoAutorizado = autorizado, appsElegidas = apps, error = null)
                }
            } catch (e: Exception) {
                AppLogger.error(e, "ConfiguracionViewModel")
                _estado.update { it.copy(error = mensajeError) }
            }
        }
    }

    companion object {
        const val COLCHON_MINIMO = 20
        const val COLCHON_MAXIMO = 120
        val GRUPOS = listOf(TipoGrupoApps.DISTRACCION, TipoGrupoApps.EDUCATIVAS)
    }
}
