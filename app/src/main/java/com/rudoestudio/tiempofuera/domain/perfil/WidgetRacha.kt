package com.rudoestudio.tiempofuera.domain.perfil

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Lo que muestran los widgets de la pantalla de inicio (M13.2, rediseñados en M15.17): tu
 * luchador, los días de tu racha, cómo va hoy (fuego a color, gris o en peligro) y los últimos
 * días con la racha activada. En iOS: `ResumenWidget` (allá la app lo deja en el App Group;
 * aquí el widget lo pide directo).
 */
data class EstadoWidgetRacha(
    val diasRacha: Int,
    val estado: EstadoRacha,
    /** Los últimos [DIAS_SEMANA] días, el último es hoy, y si ese día se activó la racha. */
    val semana: List<Pair<LocalDate, Boolean>>,
    /** Nombre del asset de iOS de la imagen (ver `AssetsIos`). */
    val luchadorImagen: String,
    val luchadorNombre: String,
) {
    val activadaHoy: Boolean get() = estado == EstadoRacha.ACTIVA

    /** Lo que lee TalkBack. En iOS: `accessibilityLabel` de `ResumenWidgetView`. */
    val descripcion: String
        get() = "$luchadorNombre. Racha de $diasRacha ${if (diasRacha == 1) "día" else "días"}, ${estado.textoAccesible}."

    /** En iOS: `accessibilityLabel` de `SemanaRachaView`. */
    val descripcionSemana: String
        get() = "Racha de $diasRacha ${if (diasRacha == 1) "día" else "días"}, ${estado.textoAccesible}. " +
            "Activada ${semana.count { it.second }} de los últimos ${semana.size} días."

    companion object {
        const val DIAS_SEMANA = 5
    }
}

class ObtenerEstadoWidgetRachaUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val historico: HistoricoRachaRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke(): EstadoWidgetRacha {
        val perfil = perfiles.obtenerPerfil()
        val ahora = LocalDateTime.now(reloj)
        val hoy = ahora.toLocalDate()
        // Un día protegido no cuenta como activado: todavía hay que hacer la misión.
        val semana = (EstadoWidgetRacha.DIAS_SEMANA - 1 downTo 0).map { atras ->
            val dia = hoy.minusDays(atras.toLong())
            dia to (historico.obtenerRegistro(dia)?.let { !it.usoProtectorRacha } ?: false)
        }
        val horario = HorarioDia.de(perfil, runCatching { sueno.obtenerConfiguracionHabitoSueno() }.getOrNull())
        return EstadoWidgetRacha(
            diasRacha = RachaVigencia.diasVigentes(perfil.diasRacha, perfil.lastActivityDate, reloj.instant(), reloj.zone),
            estado = EstadoRacha.calcular(if (semana.last().second) hoy else null, EstadoRacha.inicioPeligro(horario.dormir), ahora),
            semana = semana,
            luchadorImagen = perfil.luchadorSeleccionado.imagen,
            luchadorNombre = perfil.luchadorSeleccionado.nombre,
        )
    }
}
