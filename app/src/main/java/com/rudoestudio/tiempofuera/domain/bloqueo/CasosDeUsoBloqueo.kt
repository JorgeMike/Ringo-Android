package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoAppsRepository
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.TiempoExtraApps
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

// Casos de uso de Domain/UseCases/Configuracion de iOS.

/** En iOS: `IniciarBloqueoAppsUseCase`. Lo usan las misiones de tiempo y meditación. */
class IniciarBloqueoAppsUseCase @Inject constructor(
    private val bloqueos: AppBlockingRepository,
) {
    suspend operator fun invoke(grupo: TipoGrupoApps, duracion: Duration? = null) = bloqueos.iniciarBloqueo(grupo.clave, duracion)
}

/** En iOS: `DetenerBloqueoAppsUseCase`. */
class DetenerBloqueoAppsUseCase @Inject constructor(
    private val bloqueos: AppBlockingRepository,
) {
    suspend operator fun invoke(grupo: TipoGrupoApps) = bloqueos.detenerBloqueo(grupo.clave)
}

/** En iOS: `GuardarSeleccionAppsUseCase`. */
class GuardarSeleccionAppsUseCase @Inject constructor(
    private val selecciones: AppSelectionRepository,
) {
    suspend operator fun invoke(grupo: TipoGrupoApps, paquetes: Set<String>) =
        selecciones.guardarSeleccion(SeleccionAppsGrupo(grupo.clave, paquetes))
}

/** En iOS: `ObtenerSeleccionAppsUseCase`. */
class ObtenerSeleccionAppsUseCase @Inject constructor(
    private val selecciones: AppSelectionRepository,
) {
    suspend operator fun invoke(grupo: TipoGrupoApps): SeleccionAppsGrupo? = selecciones.obtenerSeleccion(grupo.clave)
}

/**
 * Junta todo lo que el [MotorBloqueo] necesita. Lo lee el servicio de bloqueo (M3.5) en
 * cada evaluación.
 */
class ObtenerEstadoBloqueoUseCase @Inject constructor(
    private val selecciones: AppSelectionRepository,
    private val configuraciones: ConfiguracionGrupoAppsRepository,
    private val bloqueos: AppBlockingRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val uso: UsoApps,
) {
    suspend operator fun invoke(): EstadoBloqueo = EstadoBloqueo(
        selecciones = selecciones.selecciones.first(),
        configuraciones = configuraciones.obtenerTodas(),
        misiones = bloqueos.misiones.first(),
        tiemposExtra = bloqueos.tiemposExtra.first(),
        tiemposExtraSueno = bloqueos.tiemposExtraSueno.first(),
        sueno = sueno.obtenerConfiguracionHabitoSueno(),
        usoHoy = uso.usoDeHoy(),
    )
}

/**
 * El tiempo extra de la tienda: quita el bloqueo por límite o por sueño del grupo unos
 * minutos. En iOS lo hacen `AppBlockingRepository` (`otorgarTiempoExtra`,
 * `estaBloqueoSuenoActivo`…) y `ProgresoSeguimientoRepository.otorgarTiempoExtra`.
 */
class TiempoExtraAppsImpl @Inject constructor(
    private val bloqueos: AppBlockingRepository,
    private val progreso: ProgresoSeguimientoRepository,
    private val selecciones: AppSelectionRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val reloj: Clock,
) : TiempoExtraApps {
    /** El horario de sueño le gana a cualquier otro bloqueo, así que se revisa primero (como iOS). */
    override suspend fun bloqueoActual(): BloqueoTiempoExtra? {
        val grupoSueno = MotorBloqueo.GRUPO_SUENO
        val config = sueno.obtenerConfiguracionHabitoSueno()
        val hora = reloj.instant().atZone(reloj.zone).toLocalTime()
        if (config != null && VentanaSueno.contiene(config, hora) && selecciones.obtenerSeleccion(grupoSueno)?.estaVacia == false) {
            return BloqueoTiempoExtra(grupoSueno, esHorarioSueno = true)
        }
        return progreso.gruposConLimiteAlcanzado().firstOrNull()?.let { BloqueoTiempoExtra(it, esHorarioSueno = false) }
    }

    override suspend fun tieneTiempoExtraActivo(grupoId: String): Boolean = bloqueos.tieneTiempoExtraActivo(grupoId)

    override suspend fun otorgarTiempoExtra(bloqueo: BloqueoTiempoExtra, segundos: Int) =
        bloqueos.otorgarTiempoExtra(bloqueo.grupoId, segundos, bloqueo.esHorarioSueno)

    override suspend fun revertirTiempoExtra(grupoId: String) = bloqueos.revertirTiempoExtra(grupoId)

    override suspend fun confirmarTiempoExtra(grupoId: String, segundos: Int, fecha: Instant) {
        bloqueos.registrarCompraTiempoExtra(fecha)
        progreso.otorgarTiempoExtra(grupoId, segundos)
    }

    override suspend fun comprasTiempoExtra(desde: Instant): Int = bloqueos.comprasTiempoExtra(desde)
}
