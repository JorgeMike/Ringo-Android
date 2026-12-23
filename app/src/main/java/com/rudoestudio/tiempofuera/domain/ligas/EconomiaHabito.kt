package com.rudoestudio.tiempofuera.domain.ligas

import java.time.LocalDate

// Economía de hábitos de iOS 1.2 (fases 1 y 2 de `docs/plan-accion-habitos.md` en el repo de
// iOS): la constancia vale más que un atracón y el progreso de una liga nunca se detiene.

/**
 * El EXP sin descuento que se ganó cada día en cada liga. De ahí salen si la
 * liga ya subió hoy, la racha por liga y la constancia de las barreras. En iOS: `ExpDiariaLigaRepositoryProtocol`.
 */
interface ExpDiariaLigaRepository {
    suspend fun ganado(ligaId: Int, dia: LocalDate): Double

    suspend fun sumar(exp: Double, ligaId: Int, dia: LocalDate)
}

/** Cualquier misión de la liga cuenta: sus versiones mínimas ya son de ~2 minutos (regla de los 2 minutos). */
suspend fun ExpDiariaLigaRepository.cumplio(ligaId: Int, dia: LocalDate): Boolean = ganado(ligaId, dia) > 0

/**
 * Días seguidos cumpliendo en la liga ("12 días leyendo"). Si hoy aún no cumples, cuenta hasta
 * ayer: la racha sigue viva hasta que acabe el día.
 */
suspend fun ExpDiariaLigaRepository.racha(ligaId: Int, hoy: LocalDate): Int {
    var dia = if (cumplio(ligaId, hoy)) hoy else hoy.minusDays(1)
    var dias = 0
    while (cumplio(ligaId, dia)) {
        dias++
        dia = dia.minusDays(1)
    }
    return dias
}

/** En cuántos de los últimos [dias] (contando hoy) cumpliste en la liga. */
suspend fun ExpDiariaLigaRepository.diasCumplidos(ligaId: Int, dias: Int, hoy: LocalDate): Int =
    (0 until dias).count { cumplio(ligaId, hoy.minusDays(it.toLong())) }

/** Las barreras se abren cumpliendo el hábito, no con reflejos. En iOS: `LigaNivelesViewModel`. */
object ConstanciaBarrera {
    /** Hay que cumplir [DIAS] de los últimos [VENTANA] días (contando hoy). */
    const val DIAS = 3
    const val VENTANA = 4

    fun puedePelear(diasCumplidos: Int): Boolean = diasCumplidos >= DIAS

    /** Lo que falta para abrir la barrera, o `null` si ya está abierta. */
    fun texto(diasCumplidos: Int): String? =
        if (puedePelear(diasCumplidos)) null
        else "Cumple tu hábito $DIAS de los últimos $VENTANA días para pelear · llevas $diasCumplidos"
}

/**
 * Lo que da una barrera si pierdes la pelea pero tu constancia te deja pasar: la mitad de poder
 * y monedas, sin sobres ni protector. En iOS: `RecompensaNivel.consuelo`.
 */
val RecompensaNivel.consuelo: RecompensaNivel
    get() = RecompensaNivel(puntosPoder = puntosPoder / 2, monedas = monedas / 2, sobres = emptyList())
