package com.rudoestudio.tiempofuera.domain.servicios

/** Efectos de sonido. En iOS: `AudioServiceProtocol` (el catálogo completo de `Sonido` va con M15.15). */
interface AudioService {
    /** Al completar una misión. */
    fun reproducirCampanaRingo()

    /** "Ding-ding" corto del ring: al empezar cada round de la pelea. En iOS: `.campana`. */
    fun reproducirCampanaRound()

    /** Golpe que conectas en la pelea. En iOS: `.golpe`. */
    fun reproducirGolpe()

    /** Golpe que recibes en la pelea. En iOS: `.golpeRecibido`. */
    fun reproducirGolpeRecibido()

    /** Ráfaga de golpes: "¡cabeza fuera!" y el "VS" del cartel. En iOS: `.combo`. */
    fun reproducirCombo()

    /** Gong al subir de nivel; también cuando chocan las mitades del cartel "VS". En iOS: `.subidaNivel`. */
    fun reproducirSubidaNivel()

    /** Fanfarria de campeón al ganar una lucha. En iOS: `.luchaGanada`. */
    fun reproducirLuchaGanada()
}
