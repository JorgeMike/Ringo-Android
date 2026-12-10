package com.rudoestudio.tiempofuera.domain.habitos

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.LigaRepository
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

// Señales de provecho (M15.10, fase 3 de `docs/plan-accion-habitos.md` de iOS): cuándo y dónde,
// balance semanal, bono de reemplazo y salida clara. Los sobres por constancia están en
// `ActivarRachaUseCase.sobreDeRacha`.

/**
 * "Después de cenar, voy a leer 5 minutos": cuándo y dónde se hace el hábito de una liga.
 * Decirlo así es lo que más ayuda a cumplirlo (intenciones de implementación). En iOS:
 * `IntencionHabito`.
 */
data class IntencionHabito(val ancla: Ancla, val minutoDelDia: Int) {
    /** La [clave] es la de iOS (se guarda en disco). */
    enum class Ancla(val clave: String, val texto: String, val horaSugerida: Int) {
        DESPERTAR("despertar", "Después de despertar", 8 * 60),
        COMER("comer", "Después de comer", 15 * 60),
        LLEGAR_CASA("llegarCasa", "Al llegar a casa", 17 * 60),
        CENAR("cenar", "Después de cenar", 20 * 60 + 30),
        DORMIR("dormir", "Antes de dormir", 22 * 60),
        ;

        companion object {
            fun desdeClave(clave: String): Ancla? = entries.firstOrNull { it.clave == clave }
        }
    }

    fun frase(ligaId: Int): String = "${ancla.texto}, ${accion(ligaId)}."

    companion object {
        /** Lo mínimo de cada hábito (regla de los 2 minutos), dicho como acción. */
        fun accion(ligaId: Int): String = when (ligaId) {
            1 -> "voy a leer 5 minutos"
            2 -> "voy a dejar el cel 10 minutos"
            3 -> "voy a meditar 5 minutos"
            else -> "voy a entrenar 10 minutos"
        }
    }
}

/** El "¿cuándo y dónde?" de cada liga. En iOS: `IntencionHabitoRepositoryProtocol`. */
interface IntencionHabitoRepository {
    suspend fun obtener(ligaId: Int): IntencionHabito?

    suspend fun todas(): Map<Int, IntencionHabito>

    suspend fun guardar(intencion: IntencionHabito, ligaId: Int)
}

/**
 * Guarda el plan de una liga y programa su aviso diario con la misma frase. En iOS:
 * `PlanearHabitoUseCase`, con una notificación que se repite sola; Android no tiene esa, así que
 * se programan los próximos [DIAS_PROGRAMADOS] días y `FinDeDiaWorker` los renueva cada hora,
 * como la hora difícil (M15.11).
 */
class PlanearHabitoUseCase @Inject constructor(
    private val repositorio: IntencionHabitoRepository,
    private val ligas: LigaRepository,
    private val notificaciones: NotificationService,
    private val reloj: Clock,
) {
    suspend fun obtener(ligaId: Int): IntencionHabito? = repositorio.obtener(ligaId)

    suspend fun guardar(intencion: IntencionHabito, ligaId: Int) {
        repositorio.guardar(intencion, ligaId)
        programar(ligaId, intencion, nombreLiga(ligaId))
    }

    /** Vuelve a programar los avisos de todas las ligas con plan. */
    suspend fun reprogramar() {
        val planes = repositorio.todas()
        if (planes.isEmpty()) return
        val nombres = try {
            ligas.obtenerLigas().associate { it.id to it.nombre }
        } catch (e: Exception) {
            AppLogger.error(e, "PlanearHabitoUseCase")
            emptyMap()
        }
        planes.forEach { (ligaId, intencion) -> programar(ligaId, intencion, nombres[ligaId] ?: TITULO_GENERICO) }
    }

    private suspend fun nombreLiga(ligaId: Int): String =
        runCatching { ligas.obtenerLigas().firstOrNull { it.id == ligaId }?.nombre }.getOrNull() ?: TITULO_GENERICO

    private fun programar(ligaId: Int, intencion: IntencionHabito, nombreLiga: String) {
        val ahora = reloj.instant()
        val hoy = LocalDate.now(reloj)
        for (desplazamiento in 0..DIAS_PROGRAMADOS) {
            val dia = hoy.plusDays(desplazamiento.toLong())
            val id = idAviso(ligaId, dia)
            // Al cambiar la hora, el aviso de hoy con la hora vieja no debe quedarse.
            notificaciones.cancelarNotificacion(id)
            val fecha = dia.atStartOfDay(reloj.zone).plusMinutes(intencion.minutoDelDia.toLong()).toInstant()
            if (!fecha.isAfter(ahora)) continue
            notificaciones.programarNotificacion(
                id = id,
                titulo = nombreLiga,
                cuerpo = intencion.frase(ligaId),
                fecha = fecha,
                canal = CanalNotificacion.HABITOS,
            )
        }
    }

    companion object {
        const val DIAS_PROGRAMADOS = 7
        private const val TITULO_GENERICO = "Tu hábito"

        fun idAviso(ligaId: Int, dia: LocalDate) = "liga.intencion.$ligaId.$dia"
    }
}

/** Tiempo con provecho (hábitos de liga) contra tiempo de distracción. En iOS: `BalanceSemanal`. */
data class BalanceSemanal(
    val distraccionMinutos: Double,
    val provechoMinutos: Double,
    /** Distracción de la semana anterior, si hay datos de ella. */
    val distraccionAnteriorMinutos: Double?,
) {
    /** Cambio de distracción contra la semana pasada (negativo es bueno), si hay con qué comparar. */
    val cambioDistraccion: Double? get() = distraccionAnteriorMinutos?.let { distraccionMinutos - it }
}

/**
 * "−X h de distracción · +Y h con provecho" y el bono por cambiar una cosa por la otra. En iOS:
 * `BalanceHabitosUseCase`.
 */
class BalanceHabitosUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val expDiaria: ExpDiariaLigaRepository,
    private val ligas: LigaRepository,
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    /** Los últimos 7 días (con hoy) y, si hay datos, los 7 anteriores. */
    suspend fun semana(hasta: LocalDate = LocalDate.now(reloj)): BalanceSemanal {
        val catorce = historial.ultimosDias(14, hasta)
        val actual = catorce.takeLast(7)
        val anterior = catorce.dropLast(7)
        val ids = ligaIds()
        return BalanceSemanal(
            distraccionMinutos = actual.sumOf { distraccion(it) },
            provechoMinutos = actual.sumOf { provecho(it.fecha, ids) },
            distraccionAnteriorMinutos = if (anterior.any { it.monitor != null }) anterior.sumOf { distraccion(it) } else null,
        )
    }

    /** Si ese día hubo más provecho y menos distracción que el promedio de los 7 días previos. */
    suspend fun huboReemplazo(dia: LocalDate): Boolean {
        val delDia = historial.ultimosDias(1, dia).firstOrNull()?.takeIf { it.monitor != null } ?: return false
        val previos = historial.ultimosDias(7, dia.minusDays(1)).filter { it.monitor != null }
        // Con menos de 3 días de referencia el promedio no dice nada.
        if (previos.size < 3) return false
        val ids = ligaIds()
        val promedioDistraccion = previos.sumOf { distraccion(it) } / previos.size
        val promedioProvecho = previos.sumOf { provecho(it.fecha, ids) } / previos.size
        return provecho(dia, ids) > promedioProvecho && distraccion(delDia) < promedioDistraccion
    }

    /** `true` una sola vez si ayer hubo reemplazo; marca ayer como cobrado. */
    suspend fun reclamarReemplazo(): Boolean {
        val ayer = LocalDate.now(reloj).minusDays(1)
        if (estados.obtener().ultimoReemplazoCobrado == ayer) return false
        if (!huboReemplazo(ayer)) return false
        estados.actualizar { it.copy(ultimoReemplazoCobrado = ayer) }
        return true
    }

    private suspend fun ligaIds(): List<Int> = try {
        ligas.obtenerLigas().map { it.id }
    } catch (e: Exception) {
        AppLogger.error(e, "BalanceHabitosUseCase")
        emptyList()
    }

    private fun distraccion(dia: ResumenDiarioHabitos): Double = (dia.monitor?.segundosUso ?: 0L) / 60.0

    /** Minutos de hábito del día, a partir del EXP sin descuento de cada liga. */
    private suspend fun provecho(dia: LocalDate, ligas: List<Int>): Double =
        ligas.sumOf { expDiaria.ganado(it, dia) } / EXP_POR_MINUTO_ACTIVO

    companion object {
        const val MONEDAS_REEMPLAZO = 20

        /**
         * EXP que paga un minuto de hábito activo: `LigaSeedData.expPorMinuto` (2) ×
         * `Esfuerzo.activo` (1.5) de iOS. El catálogo de Android ya trae el EXP calculado, así que
         * la tasa vive aquí.
         */
        const val EXP_POR_MINUTO_ACTIVO = 3.0
    }
}

/**
 * "¡Listo por hoy!" al terminar una celebración: la recompensa es corta por diseño, y al acabar,
 * de vuelta a tu día. Una vez al día. En iOS: `SalidaClara` (en `View+RecompensaView`).
 */
class SalidaClaraUseCase @Inject constructor(
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    /** `true` la primera vez del día; a partir de ahí, `false` hasta mañana. */
    suspend fun tocaHoy(): Boolean {
        val hoy = LocalDate.now(reloj)
        if (estados.obtener().ultimaSalidaClara == hoy) return false
        estados.actualizar { it.copy(ultimaSalidaClara = hoy) }
        return true
    }
}
