package com.rudoestudio.tiempofuera.domain.perfil

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

// "La racha se siente" (iOS 1.2): el fuego cambia según el día, al abrir la app se cuenta qué
// le pasó a la racha y los avisos llegan antes de dormir, con el número real de días.

/** Cómo va la racha hoy. En iOS: `EstadoRacha`. */
enum class EstadoRacha(val textoAccesible: String) {
    /** Ya hiciste una misión hoy: el fuego a color. */
    ACTIVA("racha activada hoy"),

    /** Aún no: el fuego en gris. */
    PENDIENTE("aún no activas tu racha hoy"),

    /** Aún no y se acaba el día: gris con "!". */
    EN_PELIGRO("tu racha está en peligro, actívala antes de que acabe el día"),
    ;

    companion object {
        const val MINUTOS_DE_PELIGRO = 120

        /**
         * Minuto del día desde el que una racha pendiente está en peligro: 2 h antes de dormir,
         * a más tardar a las 22:00 (el día de la racha acaba a medianoche aunque te duermas después).
         */
        fun inicioPeligro(horaFinDiaMinutos: Int): Int {
            val fin = if (horaFinDiaMinutos < 12 * 60) 24 * 60 else horaFinDiaMinutos
            return min(fin - MINUTOS_DE_PELIGRO, 22 * 60)
        }

        /** @param diaActivado el último día en que se activó la racha con una misión. */
        fun calcular(diaActivado: LocalDate?, inicioPeligroMinutos: Int, ahora: LocalDateTime): EstadoRacha = when {
            diaActivado == ahora.toLocalDate() -> ACTIVA
            ahora.hour * 60 + ahora.minute >= inicioPeligroMinutos -> EN_PELIGRO
            else -> PENDIENTE
        }
    }
}

/** A qué horas despiertas y duermes, en minutos desde medianoche. En iOS: `HorarioDia`. */
data class HorarioDia(val despertar: Int, val dormir: Int) {
    companion object {
        fun de(perfil: UserProfile?, configuracion: ConfiguracionHabitoSueno?) = HorarioDia(
            despertar = configuracion?.horaInicioDia ?: perfil?.horaInicioDia?.takeIf { it > 0 } ?: (7 * 60),
            dormir = configuracion?.horaFinDia ?: perfil?.horaFinDia?.takeIf { it > 0 } ?: (23 * 60),
        )
    }
}

/** Lo que le pasó a la racha al cerrar el día, para contarlo al abrir la app. En iOS: `EventoRacha`. */
sealed interface EventoRacha {
    /** Se rompió: tenía [dias] días. */
    data class Perdida(val dias: Int) : EventoRacha

    /** Un protector la salvó y sigue con [dias] días. */
    data class Salvada(val dias: Int, val protectoresUsados: Int, val protectoresRestantes: Int) : EventoRacha
}

/** Una racha perdida que todavía se puede reparar con monedas. En iOS: `RachaReparable`. */
data class RachaReparable(
    /** Días que tenía la racha. */
    val dias: Int,
    /** Días sin activar que la reparación cubre. */
    val desde: LocalDate,
    val hasta: LocalDate,
    /** La oferta vence al terminar este día. */
    val dia: LocalDate,
)

/** En iOS: `EventoRachaRepositoryProtocol`. */
interface EventoRachaRepository {
    suspend fun pendiente(): EventoRacha?

    suspend fun guardar(evento: EventoRacha)

    suspend fun descartar()

    suspend fun reparable(): RachaReparable?

    suspend fun guardarReparable(reparable: RachaReparable)

    suspend fun descartarReparable()
}

/** En iOS: `OfertaReparacionRacha`. */
data class OfertaReparacionRacha(val dias: Int, val precio: Int, val monedas: Int) {
    val alcanza: Boolean get() = monedas >= precio
}

/**
 * Reparar la racha con monedas, solo el día en que se detecta la pérdida: 50 por día de racha
 * (mínimo 200, máximo 1,500). Los días sin activar quedan como protegidos, así que activar
 * después sigue sumando. En iOS: `RepararRachaUseCase`.
 */
class RepararRachaUseCase @Inject constructor(
    private val eventos: EventoRachaRepository,
    private val historico: HistoricoRachaRepository,
    private val perfiles: UserProfileRepository,
) {
    /** La racha perdida que todavía se puede reparar [hoy], con su precio. */
    suspend fun oferta(hoy: LocalDate): OfertaReparacionRacha? {
        val reparable = vigente(hoy) ?: return null
        return OfertaReparacionRacha(reparable.dias, precio(reparable.dias), perfiles.obtenerPerfil().monedas)
    }

    /** Cobra y devuelve la racha; regresa los días con que quedó. `null` si ya no hay oferta o no alcanza. */
    suspend fun reparar(ahora: LocalDateTime, zona: java.time.ZoneId): Int? {
        val hoy = ahora.toLocalDate()
        val reparable = vigente(hoy) ?: return null
        var perfil = perfiles.obtenerPerfil()
        val precio = precio(reparable.dias)
        if (!perfil.tieneMonedasSuficientes(precio)) return null

        // Los días sin activar quedan como protegidos: mañana no se vuelve a romper.
        var dia = reparable.desde
        while (!dia.isAfter(reparable.hasta)) {
            historico.guardarRegistro(HistoricoRacha.protegido(dia))
            dia = dia.plusDays(1)
        }

        val instante = ahora.atZone(zona).toInstant()
        perfil = perfil.gastarMonedas(precio, instante)
        // Si ya activó hoy (racha en 1), se suma a lo recuperado.
        val activoHoy = perfil.lastActivityDate?.atZone(zona)?.toLocalDate() == hoy
        perfil = perfil.copy(
            diasRacha = perfil.diasRacha + reparable.dias,
            // Sin esto la racha se ve vencida hasta activar hoy.
            lastActivityDate = if (activoHoy) perfil.lastActivityDate else reparable.hasta.atStartOfDay(zona).toInstant(),
        )
        perfiles.guardarPerfil(perfil)
        eventos.descartarReparable()
        return perfil.diasRacha
    }

    private suspend fun vigente(hoy: LocalDate): RachaReparable? {
        val reparable = eventos.reparable() ?: return null
        if (reparable.dia != hoy) {
            eventos.descartarReparable()
            return null
        }
        return reparable
    }

    companion object {
        fun precio(dias: Int): Int = min(1_500, max(200, dias * 50))
    }
}

/**
 * Los avisos de la racha: 2 h antes de dormir ("contra las cuerdas"), media hora antes (última
 * llamada) y a la mañana siguiente (la perdiste o tu protector te salvó), una semana adelante.
 * En iOS: `RecordatorioRacha` (iOS 1.2).
 */
object RecordatorioRacha {
    enum class Tipo(val clave: String) { PELIGRO("peligro"), ULTIMA_LLAMADA("ultimaLlamada"), MANANA("manana") }

    const val DIAS_PROGRAMADOS = 7

    /** Las horas fijas de la versión anterior: solo se cancelan. */
    private val horasAnteriores = listOf(10, 14, 18)

    fun identificador(fecha: LocalDate, tipo: Tipo): String = "racha.recordatorio.${dia(fecha)}.${tipo.clave}"

    /** Todos los avisos de ese día, también los de la versión anterior, para cancelarlos. */
    fun identificadores(fecha: LocalDate): List<String> =
        Tipo.entries.map { identificador(fecha, it) } + horasAnteriores.map { "racha.recordatorio.${dia(fecha)}.%02d".format(it) }

    /** Cuándo suena el aviso del día [dia]. */
    fun fecha(tipo: Tipo, dia: LocalDate, horario: HorarioDia): LocalDateTime {
        val peligro = EstadoRacha.inicioPeligro(horario.dormir)
        val minutos = when (tipo) {
            Tipo.PELIGRO -> peligro
            Tipo.ULTIMA_LLAMADA -> min(peligro + 90, 23 * 60 + 30)
            // Media hora después de despertar del día siguiente.
            Tipo.MANANA -> 24 * 60 + horario.despertar + 30
        }
        return dia.atStartOfDay().plus(minutos.toLong(), ChronoUnit.MINUTES)
    }

    data class Texto(val titulo: String, val cuerpo: String)

    /** `null` si ese aviso no aplica (sin racha no hay nada que perder a la mañana siguiente). */
    fun texto(tipo: Tipo, dias: Int, protectores: Int): Texto? {
        val d = if (dias == 1) "1 día" else "$dias días"
        val conRacha = dias > 0
        return when (tipo) {
            Tipo.PELIGRO ->
                if (conRacha) Texto("Tu racha de $d está contra las cuerdas 🥊", "Completa una misión antes de dormir para mantenerla viva.")
                else Texto("Hoy arranca tu racha 🔥", "Completa una misión antes de dormir y enciende el fuego.")
            Tipo.ULTIMA_LLAMADA ->
                if (conRacha) Texto("🔔 Última llamada", "Haz una misión ya o tu racha de $d se apaga esta noche.")
                else Texto("🔔 Última llamada", "Una misión antes de dormir y tu racha arranca hoy.")
            Tipo.MANANA -> when {
                !conRacha -> null
                protectores > 0 -> {
                    val quedan = protectores - 1
                    Texto(
                        "🛡️ ¡Tu protector te salvó!",
                        "Ayer no entrenaste, pero tu racha de $d sigue viva. " +
                            if (quedan == 0) "Ya no te quedan protectores." else "Te ${if (quedan == 1) "queda 1" else "quedan $quedan"}.",
                    )
                }
                else -> Texto("💔 Perdiste tu racha de $d", "Te tumbaron, pero hoy puedes levantarte: completa una misión y arma una nueva.")
            }
        }
    }

    private fun dia(fecha: LocalDate) = "%04d%02d%02d".format(fecha.year, fecha.monthValue, fecha.dayOfMonth)
}

/** El estado de la racha en este momento. En iOS: lo calcula `HomeViewModel.estadoRacha`. */
class ObtenerEstadoRachaUseCase @Inject constructor(
    private val historico: HistoricoRachaRepository,
    private val perfiles: UserProfileRepository,
    private val sueno: com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository,
    private val reloj: java.time.Clock,
) {
    suspend operator fun invoke(): EstadoRacha {
        val ahora = LocalDateTime.now(reloj)
        val hoy = ahora.toLocalDate()
        val activadaHoy = historico.obtenerRegistro(hoy)?.let { !it.usoProtectorRacha } ?: false
        val horario = HorarioDia.de(runCatching { perfiles.obtenerPerfil() }.getOrNull(), runCatching { sueno.obtenerConfiguracionHabitoSueno() }.getOrNull())
        return EstadoRacha.calcular(if (activadaHoy) hoy else null, EstadoRacha.inicioPeligro(horario.dormir), ahora)
    }
}
