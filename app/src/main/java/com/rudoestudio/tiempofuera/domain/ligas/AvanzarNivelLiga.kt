package com.rudoestudio.tiempofuera.domain.ligas

import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Las ligas suben 1 nivel por día de hábito, no por EXP: la constancia vale más que un atracón,
 * y nadie puede cobrar 5 niveles de recompensas en una tarde. En iOS: `AvanzarNivelLigaUseCase`
 * (M16.1).
 */
class AvanzarNivelLigaUseCase @Inject constructor(
    private val progresoLigas: ProgresoLigaRepository,
    /** Los días cumplidos por liga: también abren las barreras (3 de 4 días) y llevan la racha de la liga. */
    private val diasCumplidos: ExpDiariaLigaRepository,
    private val reloj: Clock,
) {
    suspend fun yaSubioHoy(ligaId: Int): Boolean = diasCumplidos.cumplio(ligaId, LocalDate.now(reloj))

    /**
     * Marca el día como cumplido en la liga y, si es el primero de hoy, la sube un nivel.
     * [expHabito] son los minutos de hábito en EXP ([expDeHabito]), para el balance semanal.
     * Regresa el progreso si subió; `null` si ya había subido hoy, está frente a una barrera sin
     * vencer o ya terminó la liga.
     */
    suspend operator fun invoke(ligaId: Int, expHabito: Double): ProgresoUsuarioLiga? {
        val hoy = LocalDate.now(reloj)
        val yaCumplio = diasCumplidos.cumplio(ligaId, hoy)
        // Se marca aunque no suba (p. ej. frente a una barrera): cuenta para la constancia que la abre.
        diasCumplidos.sumar(max(expHabito, 1.0), ligaId, hoy)
        if (yaCumplio) return null

        val progreso = progresoLigas.obtenerProgreso(ligaId) ?: ProgresoUsuarioLiga(ligaId)
        val actual = progreso.nivelActualId
        val barreraSinVencer = NivelLigaFactory.esNivelBarrera(actual) && actual !in progreso.nivelesDesbloqueados
        if (actual >= NivelLigaFactory.TOTAL_NIVELES || barreraSinVencer) return null

        return progreso.copy(nivelActualId = actual + 1).also { progresoLigas.guardarProgreso(it) }
    }
}

/** Minutos de hábito activo en EXP: 2 por minuto × 1.5. En iOS: `LigaSeedData.exp(minutos:)`. */
fun expDeHabito(minutos: Double): Int = max((minutos * 2 * 1.5).roundToInt(), 1)
