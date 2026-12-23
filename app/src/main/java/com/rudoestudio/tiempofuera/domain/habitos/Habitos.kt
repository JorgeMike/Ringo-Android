package com.rudoestudio.tiempofuera.domain.habitos

import com.rudoestudio.tiempofuera.domain.carteleras.EstadoCartelera
import com.rudoestudio.tiempofuera.domain.carteleras.PinataSemanal
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import java.time.LocalDate
import java.time.LocalTime

// Historial de hábitos y sugerencias (M15.11, iOS 1.2): `Domain/Entities/Habitos` de iOS.
// Solo agregados (minutos, conteos, horas), nunca qué apps.

/**
 * Lo que mide el monitor de bloqueo en un día. En iOS: `HabitosMonitorDia`, que escribe la
 * extensión `monitor`.
 */
data class HabitosMonitorDia(
    val segundosUso: Long = 0,
    val limiteAlcanzado: Boolean = false,
    /**
     * Señales de uso en cada hora del día (índice 0…23): con ellas se aprende la "hora difícil".
     * En iOS son los avisos de umbral de Screen Time; aquí, los cuartos de hora con uso de apps
     * de distracción (como el "heartbeat" de iOS, que se rearma cada 15 min de uso): máximo 4 por hora.
     */
    val avisosPorHora: List<Int> = List(24) { 0 },
    /** Solo Android: el último cuarto de hora del día (0…95) que ya se contó en [avisosPorHora]. */
    val ultimoCuartoConUso: Int? = null,
) {
    /** Registra el uso acumulado del día; si creció, cuenta la hora (una vez por cuarto de hora). */
    fun conUso(segundos: Long, hora: LocalTime): HabitosMonitorDia {
        if (segundos <= segundosUso) return this
        val cuarto = hora.hour * 4 + hora.minute / 15
        if (cuarto == ultimoCuartoConUso) return copy(segundosUso = segundos)
        val avisos = avisosPorHora.toMutableList().also { it[hora.hour] += 1 }
        return copy(segundosUso = segundos, avisosPorHora = avisos, ultimoCuartoConUso = cuarto)
    }
}

/** Lo que registra la app en un día. En iOS: `HabitosAppDia`. */
data class HabitosAppDia(
    val abrioApp: Boolean = false,
    val comprasTiempoExtra: Int = 0,
    val comprasEnSueno: Int = 0,
    /** Conteos por `DivisionMision.clave`; las misiones sin división usan [SIN_DIVISION]. */
    val misionesCompletadas: Map<String, Int> = emptyMap(),
    val misionesRendidas: Map<String, Int> = emptyMap(),
    val resistencias: Int = 0,
) {
    companion object {
        const val SIN_DIVISION = "sinDivision"

        fun clave(mision: Mision): String = mision.division?.clave ?: SIN_DIVISION
    }
}

/** Un día del historial. En iOS: `ResumenDiarioHabitos`. */
data class ResumenDiarioHabitos(
    val fecha: LocalDate,
    val monitor: HabitosMonitorDia? = null,
    val app: HabitosAppDia? = null,
) {
    /** Un día sin datos no es lo mismo que un día con 0 minutos de uso. */
    val tieneDatos: Boolean get() = monitor != null || app != null
}

/**
 * El historial de los últimos 60 días. En iOS: `HistorialHabitosRepositoryProtocol`, con una llave
 * por proceso para que la app y la extensión no se pisen; en Android todo corre en la app, así que
 * basta con escribir en una sola edición.
 */
interface HistorialHabitosRepository {
    suspend fun actualizarMonitor(fecha: LocalDate, cambio: (HabitosMonitorDia) -> HabitosMonitorDia)

    suspend fun actualizarApp(fecha: LocalDate, cambio: (HabitosAppDia) -> HabitosAppDia)

    /** Los últimos [dias] días terminando en [hasta], del más antiguo al más reciente. */
    suspend fun ultimosDias(dias: Int, hasta: LocalDate): List<ResumenDiarioHabitos>

    companion object {
        const val DIAS_CONSERVADOS = 60L
    }
}

/** En iOS: `TipoSugerencia`. La [clave] es la de iOS (se guarda en disco). */
enum class TipoSugerencia(val clave: String) {
    BAJAR_LIMITE("bajarLimite"),
    SUBIR_LIMITE("subirLimite"),
    ADELANTAR_SUENO("adelantarSueno"),
    HORA_DIFICIL("horaDificil"),
    ;

    companion object {
        fun desdeClave(clave: String): TipoSugerencia? = entries.firstOrNull { it.clave == clave }
    }
}

/** Propuesta proactiva de Tiempo Fuera: como máximo una al día. En iOS: `Sugerencia`. */
data class Sugerencia(
    val tipo: TipoSugerencia,
    /** Límite diario de distracción que quedaría al aceptar (bajar o subir el límite). */
    val nuevoLimiteMinutos: Int? = null,
    /** Hora del día con más uso (hora difícil). */
    val hora: Int? = null,
    /** Si aceptar entrega un sobre raro (solo al bajar el límite, con candado anti-abuso). */
    val otorgaSobre: Boolean = false,
)

sealed interface ResultadoSugerencia {
    data object Aplicada : ResultadoSugerencia

    data class Sobre(val rareza: Rareza) : ResultadoSugerencia
}

/** Estado local de las funciones de hábitos. En iOS: `EstadoEngagement`. */
data class EstadoEngagement(
    val sugerenciaDelDia: SugerenciaDelDia? = null,
    /** Último día en que se respondió cada tipo: no se repite en 7 días. */
    val enfriamientos: Map<TipoSugerencia, LocalDate> = emptyMap(),
    /** Límite elegido antes de la primera sugerencia: la versión compasiva no sube más de 30 min sobre él. */
    val limiteReferenciaMinutos: Int? = null,
    /** Límite más bajo alcanzado: el sobre solo se da al superar este récord (evita subir y bajar para cobrar). */
    val limiteMinimoHistoricoMinutos: Int? = null,
    val ultimoSobrePorMeta: LocalDate? = null,
    val horaDificil: Int? = null,
    val bonoHoraDificil: BonoHoraDificil? = null,
    val ultimaResistenciaPremiada: LocalDate? = null,
    val resistenciaPorMostrar: Boolean = false,
    /** Domingo del último resumen semanal mostrado. */
    val ultimoResumenSemanal: LocalDate? = null,
    /** "Respaldar mis hábitos en mi cuenta" apagado en el perfil (M15.12). */
    val sincronizacionHabitosDesactivada: Boolean = false,
    /** Día de la última subida del historial que salió bien. */
    val ultimaSincronizacionHabitos: LocalDate? = null,
    /** Último día cuyo bono de reemplazo ya se cobró (M15.10). */
    val ultimoReemplazoCobrado: LocalDate? = null,
    /** Último día en que salió "¡Listo por hoy!" (M15.10). */
    val ultimaSalidaClara: LocalDate? = null,
    /**
     * Sobres de la tienda ya pagados que no se alcanzaron a abrir (la app se cerró a medio
     * flujo): la tienda los vuelve a ofrecer (M15.15).
     */
    val sobresPendientes: List<Rareza> = emptyList(),
    /** La función del día: qué se ofreció y qué se ganó (M16.2). */
    val cartelera: EstadoCartelera? = null,
    val pinataSemanal: PinataSemanal? = null,
) {
    data class SugerenciaDelDia(val fecha: LocalDate, val sugerencia: Sugerencia, val respondida: Boolean = false)

    data class BonoHoraDificil(val misionId: Int, val fecha: LocalDate, val usado: Boolean = false)
}

/** En iOS: `EstadoEngagementRepositoryProtocol`. */
interface EstadoEngagementRepository {
    suspend fun obtener(): EstadoEngagement

    suspend fun guardar(estado: EstadoEngagement)

    /** Lee, cambia y guarda en una sola edición. */
    suspend fun actualizar(cambio: (EstadoEngagement) -> EstadoEngagement)
}

/** La semana que cerró el sábado. En iOS: `ResumenSemanal`. */
data class ResumenSemanal(
    /** Domingo con el que cierra la semana (se muestra a partir de ese día). */
    val domingo: LocalDate,
    val minutosUso: Int,
    /** `null` si la semana anterior no tiene datos para comparar. */
    val minutosUsoSemanaAnterior: Int?,
    val diasSinLimite: Int,
    val diasConDatos: Int,
    val mejorDia: LocalDate?,
    val diasRacha: Int,
) {
    val minutosRecuperados: Int? get() = minutosUsoSemanaAnterior?.let { it - minutosUso }
}
