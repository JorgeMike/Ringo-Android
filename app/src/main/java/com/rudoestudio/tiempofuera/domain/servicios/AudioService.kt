package com.rudoestudio.tiempofuera.domain.servicios

import com.rudoestudio.tiempofuera.domain.luchadores.Rareza

/**
 * Efectos de sonido de la app. Los sintetizados salen de `tools/sonidos/generar_sonidos.py`
 * de iOS y llegan a `res/raw` con `importar_assets_ios.py`. En iOS: `Sonido`
 * (AudioServiceProtocol.swift).
 */
enum class Sonido(
    /** Versiones del mismo sonido: el nombre del dataset de iOS en snake_case (`res/raw`). */
    val recursos: List<String>,
    /** Los que suenan muy seguido cambian un poco de volumen cada vez para no cansar. */
    val variaVolumen: Boolean = false,
) {
    /** "Ding-ding" corto del ring: solo al empezar cada round de la pelea. */
    CAMPANA(listOf("campana_corta")),

    /** Tres campanadas largas: el K.O. de la misión. */
    CAMPANA_KO(listOf("campana_ringo")),

    /** Golpe que conectas en la pelea. */
    GOLPE(listOf("foley_combat_stylized_fist_punch_03"), variaVolumen = true),

    /** Golpe que recibes en la pelea. */
    GOLPE_RECIBIDO(listOf("foley_combat_stylized_fist_punch_08"), variaVolumen = true),

    /** Ráfaga de golpes: "¡cabeza fuera!" y racha activada. */
    COMBO(listOf("foley_combat_kung_fu_sequence_hits_01")),

    /** Clic de los botones. */
    CLIC(listOf("user_interface_cartoon_plop_bubble_pop_click_01"), variaVolumen = true),

    /** Plástico que cruje con cada toque al sobre. */
    SOBRE_CRUJIDO(listOf("sobre_crujido_1", "sobre_crujido_2", "sobre_crujido_3"), variaVolumen = true),

    /** El sobre se rasga y se abre. */
    SOBRE_RASGADO(listOf("sobre_rasgado")),
    REVELACION_COMUN(listOf("revelacion_comun")),
    REVELACION_RARA(listOf("revelacion_rara")),
    REVELACION_LEGENDARIA(listOf("revelacion_legendaria")),

    /** Golpe de caricatura a la piñata; la versión sube de tono con cada golpe. */
    PINATA_GOLPE(listOf("pinata_golpe_1", "pinata_golpe_2", "pinata_golpe_3", "pinata_golpe_4"), variaVolumen = true),
    PINATA_ESTALLIDO(listOf("pinata_estallido")),

    /** "¡Ta-da!" corto al terminar una misión. */
    MISION_COMPLETADA(listOf("mision_completada")),

    /** Gong de dojo al subir de nivel. */
    SUBIDA_NIVEL(listOf("subida_nivel")),

    /** Fanfarria de campeón al ganar una lucha. */
    LUCHA_GANADA(listOf("lucha_ganada")),
    ;

    companion object {
        /** Común: destello corto. Raro y épico: arpegio brillante. Legendario: fanfarria. */
        fun revelacion(rareza: Rareza): Sonido = when (rareza) {
            Rareza.COMUN -> REVELACION_COMUN
            Rareza.RARO, Rareza.EPICO -> REVELACION_RARA
            Rareza.LEGENDARIO -> REVELACION_LEGENDARIA
        }

        /**
         * Qué versión toca: [variante] si se pide una (acotada a las que hay); si no, una al
         * azar que nunca repite la anterior. En iOS: `AudioService.reproducir(_:variante:)`.
         */
        fun elegirVersion(cuantas: Int, variante: Int?, anterior: Int?, azar: (Int) -> Int): Int = when {
            variante != null -> variante.coerceIn(0, cuantas - 1)
            cuantas == 1 -> 0
            else -> (0 until cuantas).filter { it != anterior }.let { it[azar(it.size)] }
        }
    }
}

/** En iOS: `AudioServiceProtocol`. */
interface AudioService {
    /** [variante] elige una versión concreta (p. ej. el golpe n de la piñata); `null` alterna al azar. */
    fun reproducir(sonido: Sonido, variante: Int? = null)
}
