package com.rudoestudio.tiempofuera.domain.bloqueo

/** Lo que dice la pantalla de bloqueo: título, una línea y el botón para salir. */
data class FraseBloqueo(val titulo: String, val cuerpo: String, val boton: String)

/**
 * Por qué está bloqueada la app y qué decirle al usuario (M15.16). En iOS: `TextosBloqueo`, en
 * `ShieldConfigurationExtension.swift`. Allá el motivo se lee del App Group; aquí ya lo trae
 * [GrupoBloqueado].
 */
object TextosBloqueo {
    /** Cortas a propósito: una idea por pantalla. */
    fun frases(motivo: MotivoBloqueo): List<FraseBloqueo> = when (motivo) {
        MotivoBloqueo.SUENO -> listOf(
            FraseBloqueo("Hora de dormir", "El ring cerró por hoy.", "Buenas noches"),
            FraseBloqueo("Modo almohada", "Tu luchador ya está dormido.", "Ya me duermo"),
            FraseBloqueo("Fuera de horario", "Mañana te lo agradeces.", "Va"),
        )
        MotivoBloqueo.MISION -> listOf(
            FraseBloqueo("Estás en misión", "Termina y luego vuelves.", "Le sigo"),
            FraseBloqueo("Enfócate", "Ya casi la terminas.", "Va"),
            FraseBloqueo("Primero el hábito", "Esta app te espera.", "Regreso"),
        )
        MotivoBloqueo.LIMITE -> listOf(
            FraseBloqueo("Tiempo fuera", "Ya usaste tu tiempo de hoy.", "Entendido"),
            FraseBloqueo("Se acabó el round", "Tu luchador te espera.", "Va"),
            FraseBloqueo("Ganaste esta pelea", "Llegaste a tu límite de hoy.", "Ganamos"),
            FraseBloqueo("Suéltalo un rato", "Mañana se reinicia tu tiempo.", "Ok"),
        )
    }

    /** Una al azar para cada vez que se tapa la app. */
    fun elegir(motivo: MotivoBloqueo, elegir: (List<FraseBloqueo>) -> FraseBloqueo = { it.random() }): FraseBloqueo =
        elegir(frases(motivo))
}
