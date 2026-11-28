package com.rudoestudio.tiempofuera.domain.misiones

import java.time.Duration
import java.time.Instant

/**
 * Las misiones de liga que se terminan en un minuto esperan una hora antes de volver a pagar;
 * los temporizadores, el rastreo y el ejercicio pagan por tiempo o esfuerzo, sin espera.
 * En iOS: `Mision.esperaTrasCompletar` (Mision+Espera.swift).
 */
val Mision.esperaTrasCompletar: Duration?
    get() {
        if (ligaId == null) return null
        return when (tipoMision) {
            TipoMision.SECUENCIA, TipoMision.ESCENA, TipoMision.TOMAR_FOTO, TipoMision.ACCIONES -> Duration.ofHours(1)
            else -> null
        }
    }

/** Hasta cuándo sigue en espera; `null` si ya está disponible. En iOS: `Mision.disponibleEn(ultimaVez:ahora:)`. */
fun Mision.disponibleEn(ultimaVez: Instant?, ahora: Instant): Instant? {
    val espera = esperaTrasCompletar ?: return null
    val disponible = (ultimaVez ?: return null).plus(espera)
    return disponible.takeIf { it.isAfter(ahora) }
}

/** Minutos que faltan para [disponible], redondeados hacia abajo y al menos 1, como en iOS. */
fun minutosParaDisponible(disponible: Instant, ahora: Instant): Long =
    maxOf(1, Duration.between(ahora, disponible).toMinutes())

/** Se intentó cobrar una misión que sigue en espera. En iOS: `MisionEnEspera`. */
class MisionEnEspera(val disponible: Instant, ahora: Instant) :
    Exception("Esta misión vuelve a estar disponible en ${minutosParaDisponible(disponible, ahora)} min.")

/** Cuándo se completó por última vez cada misión con espera. En iOS: `EsperaMisionesRepositoryProtocol`. */
interface EsperaMisionesRepository {
    suspend fun ultimaVez(misionId: Int): Instant?

    suspend fun registrar(misionId: Int, fecha: Instant)
}
