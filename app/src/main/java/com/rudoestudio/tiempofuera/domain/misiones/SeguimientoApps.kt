package com.rudoestudio.tiempofuera.domain.misiones

import com.rudoestudio.tiempofuera.domain.bloqueo.PeriodoUso
import com.rudoestudio.tiempofuera.domain.bloqueo.ProgresoSeguimientoGrupo
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Cómo va hoy una misión de seguimiento de apps (M6.10). Con apps educativas paga por
 * usarlas; con las de distracción, por cada vuelta seguida sin abrirlas. En iOS: la parte de
 * cálculo de `TrackingViewModel`.
 */
data class EstadoSeguimiento(
    /** Con apps de uso: segundos usados hoy. Con distracción: segundos de la racha sin uso en curso. */
    val segundosAcumulados: Int = 0,
    /** Vueltas completas detectadas hoy. */
    val vecesCompletado: Int = 0,
    val unidadesReclamadas: Int = 0,
    val duracionCiclo: Int = SeguimientoApps.CICLO_PREDETERMINADO,
    val pagaPorNoUsar: Boolean = false,
    /** Sin "acceso al uso" no se puede medir nada (solo Android). */
    val sinAccesoAlUso: Boolean = false,
) {
    val recompensasPendientes: Int get() = maxOf(vecesCompletado - unidadesReclamadas, 0)

    /** Avance hacia la próxima vuelta, de 0 a 1. */
    val progreso: Float get() = minOf((segundosAcumulados % duracionCiclo).toFloat() / duracionCiclo, 1f)

    val completado: Boolean get() = recompensasPendientes > 0

    /** Hoy ya se detectó uso o se reclamó algo: el tutorial ya no hace falta. */
    val tieneProgresoHoy: Boolean
        // Sin uso, la racha corre sola desde que despiertas: eso no cuenta como haber empezado.
        get() = vecesCompletado > 0 || unidadesReclamadas > 0 || (!pagaPorNoUsar && segundosAcumulados > 0)
}

object SeguimientoApps {
    /** Si la misión no dice cada cuánto paga: 5 min, como iOS. */
    const val CICLO_PREDETERMINADO = 300

    private const val DESPERTAR_PREDETERMINADO = 7 * 60
    private const val DORMIR_PREDETERMINADO = 23 * 60

    fun duracionCiclo(mision: Mision): Int = maxOf(mision.configuracion.segundosParaRecompensa ?: CICLO_PREDETERMINADO, 1)

    /** Las apps de distracción pagan por NO usarlas; las demás (educativas), por usarlas. */
    fun pagaPorNoUsar(mision: Mision): Boolean = mision.identificadorGrupoApps == TipoGrupoApps.DISTRACCION

    /**
     * En iOS: `TrackingViewModel.cargarProgreso()`. Allá el sistema mide el uso por su cuenta;
     * aquí el monitor solo lo anota con la protección prendida, así que además se leen de
     * Android las [sesiones] de hoy y el [usoMedido] (segundos). Sin [accesoAlUso] no hay
     * cómo saber si abriste tus apps: "sin distracciones" no paga.
     */
    fun calcular(
        mision: Mision,
        progreso: ProgresoSeguimientoGrupo?,
        ahora: Instant,
        zona: ZoneId,
        sueno: ConfiguracionHabitoSueno?,
        sesiones: List<PeriodoUso> = emptyList(),
        usoMedido: Long = 0,
        accesoAlUso: Boolean = true,
    ): EstadoSeguimiento {
        val ciclo = duracionCiclo(mision)
        val sinUso = pagaPorNoUsar(mision)
        val base = EstadoSeguimiento(duracionCiclo = ciclo, pagaPorNoUsar = sinUso, sinAccesoAlUso = !accesoAlUso)
        if (mision.identificadorGrupoApps == null) return base
        val (segundos, veces) = if (sinUso) {
            if (!accesoAlUso) {
                0 to 0
            } else {
                val (despertar, dormir) = horarioDespierto(LocalDate.ofInstant(ahora, zona), zona, sueno)
                // Lo que anotó el monitor (el último uso cierra la racha más reciente) más lo que dice Android.
                val usos = (progreso?.usosDetectados.orEmpty() + listOfNotNull(progreso?.ultimoUsoEn)).map { PeriodoUso(it, it) } + sesiones
                val racha = rachaSinUso(usos, ahora, despertar, dormir, ciclo)
                racha.segundosRachaActual to racha.ciclos
            }
        } else {
            val s = maxOf(progreso?.segundosAcumulados ?: 0, usoMedido).toInt()
            s to s / ciclo
        }
        return base.copy(
            segundosAcumulados = segundos,
            vecesCompletado = veces,
            unidadesReclamadas = progreso?.unidadesTrackingReclamadas?.get(mision.id) ?: 0,
        )
    }

    data class RachaSinUso(val ciclos: Int, val segundosRachaActual: Int)

    /** Con usos sueltos, como iOS. */
    fun rachaSinUso(usos: List<Instant>, ahora: Instant, despertar: Instant, dormir: Instant, ciclo: Int): RachaSinUso =
        rachaSinUso(usos.map { PeriodoUso(it, it) }, ahora, despertar, dormir, ciclo)

    /**
     * Vueltas completas sin usar las apps entre que despiertas y te duermes, y los segundos de
     * la racha en curso. Cada rato de uso corta la racha; la siguiente empieza cuando termina.
     * En iOS: `TrackingViewModel.rachaSinUso` (allá los usos son instantes).
     */
    @JvmName("rachaSinUsoPorPeriodos")
    fun rachaSinUso(usos: List<PeriodoUso>, ahora: Instant, despertar: Instant, dormir: Instant, ciclo: Int): RachaSinUso {
        val fin = minOf(ahora, dormir)
        if (fin <= despertar) return RachaSinUso(0, 0)
        var inicio = despertar
        var ciclos = 0
        for (uso in usos.sortedBy { it.inicio }) {
            if (uso.fin <= inicio || uso.inicio >= fin) continue
            if (uso.inicio > inicio) ciclos += (Duration.between(inicio, uso.inicio).seconds / ciclo).toInt()
            inicio = minOf(maxOf(inicio, uso.fin), fin)
        }
        val actual = Duration.between(inicio, fin).seconds.toInt()
        return RachaSinUso(ciclos + actual / ciclo, actual)
    }

    /** Hoy, de la hora de despertar a la de dormir del horario de sueño (7:00 a 23:00 si no hay). */
    fun horarioDespierto(hoy: LocalDate, zona: ZoneId, sueno: ConfiguracionHabitoSueno?): Pair<Instant, Instant> {
        val minutosDespertar = sueno?.horaInicioDia ?: DESPERTAR_PREDETERMINADO
        val minutosDormir = sueno?.horaFinDia ?: DORMIR_PREDETERMINADO
        val inicioDelDia = hoy.atStartOfDay(zona).toInstant()
        val despertar = inicioDelDia.plusSeconds(minutosDespertar * 60L)
        // Si se duerme pasada la medianoche, hoy cuenta hasta el fin del día.
        val dormir = if (minutosDormir > minutosDespertar) inicioDelDia.plusSeconds(minutosDormir * 60L) else inicioDelDia.plusSeconds(24 * 3600L)
        return despertar to dormir
    }
}
