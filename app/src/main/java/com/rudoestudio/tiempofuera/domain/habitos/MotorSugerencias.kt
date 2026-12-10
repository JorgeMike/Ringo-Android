package com.rudoestudio.tiempofuera.domain.habitos

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Decide la (única) sugerencia del día a partir del historial de hábitos. Es puro: no lee
 * repositorios, así cada regla se prueba con historiales de ejemplo. En iOS: `MotorSugerencias`.
 */
object MotorSugerencias {
    const val PASO_LIMITE_MINUTOS = 15
    const val PISO_LIMITE_MINUTOS = 30
    const val SUBIDA_MAXIMA_MINUTOS = 30
    const val DIAS_ENFRIAMIENTO = 7
    const val DIAS_ENTRE_SOBRES = 30
    const val DIAS_MINIMOS_HORA_DIFICIL = 4
    const val NOCHES_DIFICILES_MINIMAS = 2

    data class Entrada(
        /** Historial terminando hoy, del más antiguo al más reciente (se usan hasta 14 días). */
        val dias: List<ResumenDiarioHabitos>,
        val hoy: LocalDate,
        val limiteActualMinutos: Int?,
        val tieneHorarioSueno: Boolean,
        val estado: EstadoEngagement,
    )

    fun sugerir(entrada: Entrada): Sugerencia? {
        entrada.estado.sugerenciaDelDia?.takeIf { it.fecha == entrada.hoy }?.let { delDia ->
            // Una sola al día: la misma sigue visible hasta que se responde.
            return if (delDia.respondida) null else delDia.sugerencia
        }
        // Prioridad: primero lo compasivo (evita frustración), luego el reto, luego lo preventivo.
        return listOfNotNull(subirLimite(entrada), bajarLimite(entrada), adelantarSueno(entrada), horaDificil(entrada))
            .firstOrNull { !enEnfriamiento(it.tipo, entrada) }
    }

    /** Hora con más señales de uso en los últimos 14 días que se repite al menos 4 días. */
    fun horaPico(dias: List<ResumenDiarioHabitos>): Int? {
        val monitor = dias.takeLast(14).mapNotNull { it.monitor }
        // En empate gana la hora más temprana (maxBy se queda con la primera).
        return (0 until 24)
            .filter { hora -> monitor.count { it.avisosPorHora[hora] > 0 } >= DIAS_MINIMOS_HORA_DIFICIL }
            .maxByOrNull { hora -> monitor.sumOf { it.avisosPorHora[hora] } }
    }

    fun diasEntre(desde: LocalDate, hasta: LocalDate): Long = ChronoUnit.DAYS.between(desde, hasta)

    // Reglas

    /** Los 7 días completos anteriores a hoy (hoy todavía no termina). */
    private fun semanaCompleta(entrada: Entrada) = entrada.dias.filter { it.fecha != entrada.hoy }.takeLast(7)

    private fun bajarLimite(entrada: Entrada): Sugerencia? {
        val semana = semanaCompleta(entrada)
        val limite = entrada.limiteActualMinutos ?: return null
        if (semana.size != 7 || !semana.all { it.tieneDatos } || semana.any { it.monitor?.limiteAlcanzado == true }) return null

        val nuevo = limite - PASO_LIMITE_MINUTOS
        if (nuevo < PISO_LIMITE_MINUTOS) return null
        val estado = entrada.estado
        val superaRecord = estado.limiteMinimoHistoricoMinutos?.let { nuevo < it } ?: true
        val sobreDisponible = estado.ultimoSobrePorMeta?.let { diasEntre(it, entrada.hoy) >= DIAS_ENTRE_SOBRES } ?: true
        return Sugerencia(TipoSugerencia.BAJAR_LIMITE, nuevoLimiteMinutos = nuevo, otorgaSobre = superaRecord && sobreDisponible)
    }

    private fun subirLimite(entrada: Entrada): Sugerencia? {
        val limite = entrada.limiteActualMinutos ?: return null
        if (semanaCompleta(entrada).count { it.monitor?.limiteAlcanzado == true } < 4) return null
        val referencia = entrada.estado.limiteReferenciaMinutos ?: limite
        val nuevo = limite + PASO_LIMITE_MINUTOS
        if (nuevo > referencia + SUBIDA_MAXIMA_MINUTOS) return null
        return Sugerencia(TipoSugerencia.SUBIR_LIMITE, nuevoLimiteMinutos = nuevo)
    }

    private fun adelantarSueno(entrada: Entrada): Sugerencia? {
        if (!entrada.tieneHorarioSueno) return null
        val noches = entrada.dias.takeLast(7).count { (it.app?.comprasEnSueno ?: 0) > 0 }
        return if (noches >= NOCHES_DIFICILES_MINIMAS) Sugerencia(TipoSugerencia.ADELANTAR_SUENO) else null
    }

    private fun horaDificil(entrada: Entrada): Sugerencia? {
        if (entrada.estado.horaDificil != null) return null
        val hora = horaPico(entrada.dias) ?: return null
        return Sugerencia(TipoSugerencia.HORA_DIFICIL, hora = hora)
    }

    private fun enEnfriamiento(tipo: TipoSugerencia, entrada: Entrada): Boolean {
        val ultima = entrada.estado.enfriamientos[tipo] ?: return false
        return diasEntre(ultima, entrada.hoy) < DIAS_ENFRIAMIENTO
    }
}
