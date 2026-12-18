package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.domain.perfil.HorarioDia
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Recuperación de la protección (M3.12, decidido el 18/12/2026; solo Android, en iOS no se
// puede apagar). Si la protección se apaga, hay 3 horas despierto para volver a prenderla
// sin perder nada. Pasado el plazo se cobra como antes (M3.13). Tres candados:
// - Una recuperación por semana, para que no sean 3 horas libres de bloqueo cada día. Si el
//   apagado coincide con una actualización de la app no cuenta: es culpa de Android.
// - El plazo corre desde la última señal de vida del servicio, no desde que la app se entera
//   (tras "Forzar cierre" no corre nada nuestro hasta que se abre la app).
// - Las horas de sueño no cuentan: si se apaga de noche, el plazo empieza al despertar.

object RecuperacionProteccion {
    val PLAZO: Duration = Duration.ofHours(3)

    /** Una recuperación por semana (las de actualización no cuentan). */
    val VENTANA_RECUPERACIONES: Duration = Duration.ofDays(7)

    /** Si la app se actualizó hasta 10 min antes de apagarse, el apagado fue por la actualización. */
    val MARGEN_ACTUALIZACION: Duration = Duration.ofMinutes(10)

    /** El aviso de "te queda poco". */
    val ANTES_DE_VENCER: Duration = Duration.ofMinutes(30)

    /** Si ya usó la recuperación de esta semana. */
    fun recuperacionUsada(recuperaciones: List<Instant>, ahora: Instant) =
        recuperaciones.any { it > ahora.minus(VENTANA_RECUPERACIONES) }

    /** Desde cuándo se cuenta el apagado: la última vez que se supo que estaba prendida. */
    fun inicioApagado(estado: EstadoProteccion, ahora: Instant): Instant =
        listOfNotNull(estado.conectadaDesde, estado.ultimoLatido, estado.vistaPrendida)
            .maxOrNull()
            ?.coerceAtMost(ahora)
            ?: ahora

    /**
     * Si el apagado vino de una actualización: la app se actualizó poco antes de la última señal
     * de vida y el servicio no se volvió a conectar después. Si se reconectó, la actualización
     * no la apagó (lo normal en el S24+, 18/12) y lo que vino después fue cosa del usuario.
     */
    fun porActualizacion(ultimaActualizacion: Instant?, estado: EstadoProteccion, inicio: Instant, ahora: Instant) =
        ultimaActualizacion != null &&
            ultimaActualizacion >= inicio.minus(MARGEN_ACTUALIZACION) &&
            ultimaActualizacion <= ahora &&
            (estado.conectadaDesde == null || ultimaActualizacion > estado.conectadaDesde)

    /**
     * Cuándo vence el plazo: [plazo] de horas despierto a partir de [inicio]. Las horas entre
     * [HorarioDia.dormir] y [HorarioDia.despertar] se brincan.
     */
    fun vence(inicio: Instant, horario: HorarioDia, zona: ZoneId, plazo: Duration = PLAZO): Instant {
        if (horario.dormir == horario.despertar) return inicio.plus(plazo)
        var t = inicio
        var restante = plazo
        // Cada vuelta cruza una noche; con 3 h y cualquier horario real bastan dos o tres.
        repeat(MAX_NOCHES) {
            if (dormido(t, horario, zona)) t = siguiente(t, horario.despertar, zona)
            val aDormir = siguiente(t, horario.dormir, zona)
            val despierto = Duration.between(t, aDormir)
            if (restante <= despierto) return t.plus(restante)
            restante = restante.minus(despierto)
            t = aDormir
        }
        return t.plus(restante)
    }

    private fun dormido(t: Instant, horario: HorarioDia, zona: ZoneId): Boolean {
        val m = t.atZone(zona).toLocalTime().let { it.hour * 60 + it.minute }
        return if (horario.dormir > horario.despertar) {
            m >= horario.dormir || m < horario.despertar
        } else {
            m >= horario.dormir && m < horario.despertar
        }
    }

    /** La siguiente vez (después de [t]) que el reloj marca [minutoDelDia]. */
    private fun siguiente(t: Instant, minutoDelDia: Int, zona: ZoneId): Instant {
        val hora = LocalTime.of(minutoDelDia / 60 % 24, minutoDelDia % 60)
        val hoy = ZonedDateTime.of(t.atZone(zona).toLocalDate(), hora, zona).toInstant()
        return if (hoy > t) hoy else ZonedDateTime.of(t.atZone(zona).toLocalDate().plusDays(1), hora, zona).toInstant()
    }

    private const val MAX_NOCHES = 10
}

/** Cuándo se instaló o actualizó la app por última vez. */
interface InfoApp {
    fun ultimaActualizacion(): Instant?
}
