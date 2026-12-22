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

    // Cartelera: apertura → semifinal → estelar → golpe a la piñata (M16.12).

    data class Cartelera(
        /** Pelea en juego (0 apertura, 1 semifinal, 2 estelar); 3 = función completa. */
        val ronda: Int = 0,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
        /** 0 = el rival sigue en pie, 1 = ya salió volando. */
        val golpe: Double = 0.0,
        /** 0 = la piñata quieta, 1 = ya recibió el golpe. */
        val pinata: Double = 0.0,
    )

    const val CICLO_CARTELERA = 6.0
    const val INSTANTE_CARTELERA = 5.0
    val rivalesCartelera = listOf("El Dummy", "Katita", "TitoRito")
    val pasosCartelera = listOf("APERTURA", "SEMIFINAL", "ESTELAR")
    private const val POR_PELEA = 1.4

    fun cartelera(tiempo: Double): Cartelera {
        val t = tiempo % CICLO_CARTELERA
        val ronda = minOf((t / POR_PELEA).toInt(), pasosCartelera.size)
        if (ronda < pasosCartelera.size) {
            val local = t - ronda * POR_PELEA
            return Cartelera(
                ronda = ronda,
                acercamientoPuno = RitmoDemo.acercamiento(local, 0.4, 0.3),
                presionando = local >= 0.4 && local < 0.7,
                golpe = avance(local, 0.7, 1.1),
            )
        }
        val fin = pasosCartelera.size * POR_PELEA
        return Cartelera(ronda = ronda, pinata = avance(t, fin + 0.2, fin + 0.7))
    }

    // Liga: pelea del día → +1 nivel → piñata.

    data class Liga(
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
        val nivelFlotando: Double? = null,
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
            nivelFlotando = if (t >= 0.8 && t < 1.8) avance(t, 0.8, 1.8) else null,
            progreso = if (subio) 0.0 else avance(t, 1.0, 2.0),
            nivel = if (subio) 10 else 9,
            pinataVisible = t >= 2.6,
            golpes = listOf(3.4, 3.8, 4.2).count { t >= it },
            estallido = avance(t, 4.4, 4.9),
        )
    }
}
