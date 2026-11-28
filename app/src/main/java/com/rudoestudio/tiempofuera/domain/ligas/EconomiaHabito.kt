package com.rudoestudio.tiempofuera.domain.ligas

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

// Economía de hábitos de iOS 1.2 (fases 1 y 2 de `docs/plan-accion-habitos.md` en el repo de
// iOS): la constancia vale más que un atracón y el progreso de una liga nunca se detiene.

/**
 * Cuánto vale el EXP de una liga según lo que ya ganaste ese día. En iOS: `RendimientoDiario`.
 */
object RendimientoDiario {
    /**
     * Tramos del día en EXP sin descuento: los primeros 45 valen 100 %, los siguientes 45 valen
     * 50 % y de ahí en adelante 10 %. 45 EXP ≈ 15 min de hábito activo.
     */
    val tramos: List<Pair<Double, Double>> = listOf(45.0 to 1.0, 90.0 to 0.5, Double.POSITIVE_INFINITY to 0.1)

    /** Lo mínimo que da el primer hábito del día en una liga (≈ 5 min): el día que cumples siempre avanzas. */
    const val MINIMO_PRIMER_HABITO = 15.0

    /**
     * EXP que de verdad se suma a la liga.
     * @param bruta lo que paga la misión.
     * @param yaGanadoHoy EXP sin descuento que ya se ganó hoy en esa liga.
     */
    fun expOtorgada(bruta: Double, yaGanadoHoy: Double): Double {
        var desde = max(yaGanadoHoy, 0.0)
        var restante = max(bruta, 0.0)
        var total = 0.0
        for ((hasta, factor) in tramos) {
            if (restante <= 0 || desde >= hasta) continue
            val cabe = min(restante, hasta - desde)
            total += cabe * factor
            desde += cabe
            restante -= cabe
        }
        val esPrimeroDelDia = yaGanadoHoy <= 0 && bruta > 0
        return if (esPrimeroDelDia) max(total, MINIMO_PRIMER_HABITO) else total
    }
}

/**
 * El EXP sin descuento que se ganó cada día en cada liga. De ahí salen el rendimiento del día,
 * la racha por liga y la constancia de las barreras. En iOS: `ExpDiariaLigaRepositoryProtocol`.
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
