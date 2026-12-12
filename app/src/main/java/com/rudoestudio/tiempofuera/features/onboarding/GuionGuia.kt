package com.rudoestudio.tiempofuera.features.onboarding

import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.features.misiones.RitmoDemo

/**
 * El guion de las demos de la guía de luchadores: dado un instante dicen qué se ve, como las
 * demos de misión. En iOS: `DemoGuia` (GuiaLuchadoresView.swift).
 */
internal object DemoGuia {
    /** 0 al inicio del tramo, 1 al final; fuera de él se queda en sus extremos. */
    fun avance(t: Double, desde: Double, hasta: Double): Double = ((t - desde) / (hasta - desde)).coerceIn(0.0, 1.0)

    // Luchador: sale del sobre y sube de nivel con puntos de poder.

    data class Luchador(
        val sobreVisible: Boolean = true,
        val luchadorEscala: Double = 0.0,
        /** Avance del punto de poder que va volando a la barra (null si no hay ninguno). */
        val vuelo: Double? = null,
        val progreso: Double = 0.0,
        val nivel: Int = 1,
        val sello: Boolean = false,
    )

    const val CICLO_LUCHADOR = 4.6
    const val INSTANTE_LUCHADOR = 3.0

    fun luchador(tiempo: Double): Luchador {
        val t = tiempo % CICLO_LUCHADOR
        // Tres puntos de poder, uno tras otro, llenan la barra.
        val llegadas = listOf(1.2, 1.7, 2.2)
        val vuelo = llegadas.firstOrNull { t >= it && t < it + 0.45 }?.let { avance(t, it, it + 0.45) }
        val subio = t >= 2.9
        return Luchador(
            sobreVisible = t < 0.7,
            luchadorEscala = avance(t, 0.6, 0.9),
            vuelo = vuelo,
            progreso = if (subio) 0.1 else llegadas.count { t >= it + 0.45 }.toDouble() / llegadas.size,
            nivel = if (subio) 2 else 1,
            sello = subio,
        )
    }

    // Tipos: cada uno le gana al que sigue.

    const val CICLO_TIPOS = 4.5
    const val INSTANTE_TIPOS = 0.9
    val enfrentamientos: List<Pair<TipoLuchador, TipoLuchador>> = listOf(
        TipoLuchador.PIEDRA to TipoLuchador.TIJERA,
        TipoLuchador.TIJERA to TipoLuchador.PAPEL,
        TipoLuchador.PAPEL to TipoLuchador.PIEDRA,
    )

    /** [golpe]: 0 = aún no pega, 1 = el perdedor ya salió volando. */
    data class Tipos(val indice: Int = 0, val golpe: Double = 0.0)

    fun tipos(tiempo: Double): Tipos {
        val t = tiempo % CICLO_TIPOS
        val duracion = CICLO_TIPOS / enfrentamientos.size
        val local = t % duracion
        return Tipos((t / duracion).toInt() % enfrentamientos.size, avance(local, 0.6, 0.9))
    }

    // Misiones: la diaria llena tu bolsa, la de liga sube a tu luchador.

    data class Misiones(
        /** Qué fila presiona el puño (0 = diaria, 1 = liga). */
        val fila: Int = 0,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
        /** Avance de los premios de la diaria volando a tu bolsa. */
        val vueloBolsa: Double? = null,
        val puntos: Int = 120,
        val energia: Int = 300,
        val expFlotando: Double? = null,
        val progreso: Double = 0.2,
    )

    const val CICLO_MISIONES = 5.0
    const val INSTANTE_MISIONES = 3.4

    fun misiones(tiempo: Double): Misiones {
        val t = tiempo % CICLO_MISIONES
        // Primer toque: la diaria. Segundo: la de liga.
        val inicioLiga = 2.2
        val local = if (t < inicioLiga) t else t - inicioLiga
        val premiada = t >= 1.6
        return Misiones(
            fila = if (t < inicioLiga) 0 else 1,
            acercamientoPuno = RitmoDemo.acercamiento(local, 0.5, 0.3),
            presionando = local >= 0.5 && local < 0.8,
            vueloBolsa = if (t >= 0.8 && t < 1.6) avance(t, 0.8, 1.6) else null,
            puntos = if (premiada) 135 else 120,
            energia = if (premiada) 325 else 300,
            expFlotando = if (t >= inicioLiga + 0.8 && t < inicioLiga + 1.8) avance(t, inicioLiga + 0.8, inicioLiga + 1.8) else null,
            progreso = 0.2 + 0.6 * avance(t, inicioLiga + 1.0, inicioLiga + 2.0),
        )
    }

    // Liga: misión → EXP → nivel → piñata.

    data class Liga(
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
        val expFlotando: Double? = null,
        val progreso: Double = 0.0,
        val nivel: Int = 9,
        val pinataVisible: Boolean = false,
        val golpes: Int = 0,
        val estallido: Double = 0.0,
    )

    const val CICLO_LIGA = 6.4
    const val INSTANTE_LIGA = 3.6

    fun liga(tiempo: Double): Liga {
        val t = tiempo % CICLO_LIGA
        val subio = t >= 2.1
        return Liga(
            acercamientoPuno = RitmoDemo.acercamiento(t, 0.5, 0.3),
            presionando = t >= 0.5 && t < 0.8,
            expFlotando = if (t >= 0.8 && t < 1.8) avance(t, 0.8, 1.8) else null,
            progreso = if (subio) 0.0 else avance(t, 1.0, 2.0),
            nivel = if (subio) 10 else 9,
            pinataVisible = t >= 2.6,
            golpes = listOf(3.4, 3.8, 4.2).count { t >= it },
            estallido = avance(t, 4.4, 4.9),
        )
    }
}
