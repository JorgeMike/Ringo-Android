package com.rudoestudio.tiempofuera.domain.luchadores

// Lo que cada luchador necesita para la pelea de barrera (iOS 1.2): cómo pelea su tipo, el
// tono de sus puños y dónde van las X cuando lo golpean.

/** El tipo que queda en desventaja contra este; Versátil les gana a todos. En iOS: `TipoLuchador.leGanaA`. */
val TipoLuchador.leGanaA: TipoLuchador?
    get() = TipoLuchador.entries.firstOrNull { it != this && it.estaEnDesventaja(this) }

/** El tipo que lo deja en desventaja; Versátil no pierde contra nadie. En iOS: `TipoLuchador.pierdeContra`. */
val TipoLuchador.pierdeContra: TipoLuchador?
    get() = TipoLuchador.entries.firstOrNull { estaEnDesventaja(it) }

/** Cómo pelea en el minijuego. En iOS: `TipoLuchador.estilo`. */
val TipoLuchador.estilo: String
    get() = when (this) {
        TipoLuchador.PIEDRA -> "Pegas lento, pero atinas más fácil."
        TipoLuchador.PAPEL -> "Te mueves rapidísimo."
        TipoLuchador.TIJERA -> "Tu golpe llega rapidísimo."
        TipoLuchador.VERSATIL -> "Equilibrado en todo."
    }

/** Tono de piel de cada luchador, para pintar sus puños en la pelea. En iOS: `TonoPiel`. */
enum class TonoPiel {
    CLARO, OSCURO;

    companion object {
        /** Por nombre del luchador (con la skin por defecto, el sprite se llama igual). */
        fun para(nombre: String): TonoPiel = if (nombre in OSCUROS) OSCURO else CLARO

        val OSCUROS = setOf(
            "Ringo", "El Dummy", "La Calaverita", "Tonatiuh", "El Serenísimo", "Moaisés",
            "El Tallado", "Flay Fernández", "Chascarrín", "Doña Pelos", "La Viuda", "PikisFresa",
        )
    }
}

/**
 * Dónde van las X de herido en cada luchador: el centro de cada ojo, en pixeles de su sprite de
 * 32 × 32. En iOS: `OjosLuchador` (LuchadorHerido.swift).
 */
data class OjosLuchador(val ojos: List<Pair<Float, Float>>) {
    companion object {
        const val LADO_SPRITE = 32f

        /** Alto de cada X en pixeles del sprite: como un tercio de la cara. */
        const val ALTO_TACHE = 12f

        /** Para luchadores nuevos: dos ojos a media cara. */
        val POR_DEFECTO = OjosLuchador(listOf(11f to 15f, 21f to 15f))

        /** Las skins (`Nombre_skin`) usan los ojos del luchador base mientras no tengan los suyos. */
        fun de(imagen: String): OjosLuchador = TABLA[imagen] ?: TABLA[imagen.substringBefore('_')] ?: POR_DEFECTO

        val TABLA: Map<String, OjosLuchador> = mapOf(
            "Ringo" to ojos(10f, 16.5f, 22f, 16.5f),
            // La de la semana, ya golpeada; con el nombre que tiene en `AssetsIos`.
            "piñata" to ojos(11.5f, 16f, 22.5f, 16f),
            "El Dummy" to ojos(12f, 16f, 21f, 16f),
            "Fénix" to ojos(10f, 17.5f, 22.5f, 18.5f),
            // Tercer ojo en la frente.
            "Katita" to OjosLuchador(listOf(16f to 11f, 10f to 16.5f, 22f to 16.5f)),
            "La Calaverita" to ojos(9f, 12f, 18.5f, 14f),
            "EnchiLalo" to ojos(12.5f, 14.5f, 20.5f, 21.5f),
            "El Comandante" to ojos(9.5f, 16f, 18f, 17f),
            "TitoRito" to ojos(10f, 16f, 22f, 16f),
            "Tonatiuh" to ojos(10.5f, 17f, 21.5f, 17f),
            "El Serenísimo" to ojos(8f, 14f, 15.5f, 15f),
            "Moaisés" to ojos(11.5f, 11.5f, 20.5f, 11.5f),
            "El Tallado" to ojos(12f, 15.5f, 22f, 16f),
            "El Chamán" to ojos(11.5f, 13f, 20.5f, 13f),
            "Flay Fernández" to ojos(6.5f, 18f, 17f, 16f),
            "Gaspar" to ojos(9.5f, 16f, 18.5f, 16f),
            "Chascarrín" to ojos(11.5f, 15f, 21f, 15f),
            "ツΩ5キKžØ" to ojos(6f, 12f, 16f, 19f),
            "Doña Pelos" to ojos(12.5f, 15f, 23f, 17f),
            "La Viuda" to ojos(10f, 19.5f, 22f, 19.5f),
            "LuKatita" to ojos(12f, 14f, 21.5f, 16.5f),
            "MichelleHada" to ojos(11f, 15f, 21f, 14.5f),
            "PikisFresa" to ojos(11.5f, 16.5f, 22f, 17.5f),
        )

        private fun ojos(x1: Float, y1: Float, x2: Float, y2: Float) = OjosLuchador(listOf(x1 to y1, x2 to y2))
    }
}
