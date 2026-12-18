package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRacha
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.HorarioDia
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Qualifier

// M3.12 y M3.13. En iOS el bloqueo lo aplica el sistema y no se puede apagar sin quitar
// Screen Time; en Android basta con apagar la accesibilidad (21 s en el spike) o tocar
// "Forzar detención", que además borra el permiso. No se puede impedir, pero sí detectar.

/** Lo que se sabe del servicio de bloqueo. */
data class EstadoProteccion(
    /** Última vez que el servicio se conectó. `null`: nunca ha protegido. */
    val conectadaDesde: Instant? = null,
    /** El servicio escribe un latido mientras corre. */
    val ultimoLatido: Instant? = null,
    /** Desde cuándo está apagada; `null` si no se ha detectado apagada. */
    val apagadaDesde: Instant? = null,
    /** Si ya se cobró la consecuencia de este apagado (solo una vez por apagado). */
    val consecuenciaAplicada: Boolean = false,
    /** Última vez que una revisión la vio prendida en Ajustes (aunque estuviera atorada). */
    val vistaPrendida: Instant? = null,
    /** Hasta cuándo puede volver a prenderla sin perder nada; `null`: no hay plazo (se cobra ya). */
    val plazoHasta: Instant? = null,
    /** El vigilante ya mostró el "te queda poco" (la alarma puede llegar tarde). */
    val recordatorioMostrado: Boolean = false,
    /** El apagado coincidió con una actualización de la app: no gasta la recuperación de la semana. */
    val porActualizacion: Boolean = false,
    /** Cuándo la recuperó a tiempo (las de los últimos 7 días; ver [RecuperacionProteccion]). */
    val recuperaciones: List<Instant> = emptyList(),
) {
    /** Apagada y todavía a tiempo de recuperarla. */
    fun enPlazo(ahora: Instant) = apagadaDesde != null && !consecuenciaAplicada && plazoHasta != null && ahora < plazoHasta
}

enum class DiagnosticoProteccion {
    /** Todavía no hay apps elegidas o nunca se prendió: no hay nada que proteger. */
    SIN_CONFIGURAR,
    ACTIVA,

    /** La apagaron: accesibilidad apagada o "Forzar detención". */
    APAGADA,

    /**
     * Prendida en Ajustes pero sin latido: Android la dejó atorada (le pasó al spike tras
     * reinstalar). No es culpa del usuario: solo se le avisa.
     */
    ATORADA,
}

interface ProteccionRepository {
    suspend fun estado(): EstadoProteccion

    /**
     * Se conectó el servicio: empieza una protección nueva. Conserva las recuperaciones
     * recientes y, si [recuperacion], agrega esta.
     */
    suspend fun registrarConexion(fecha: Instant, recuperacion: Boolean = false)

    suspend fun registrarLatido(fecha: Instant)

    /** Una revisión la vio prendida en Ajustes. */
    suspend fun registrarVistaPrendida(fecha: Instant)

    /** Solo la primera vez de cada apagado: si ya estaba apagada no cambia nada. */
    suspend fun registrarApagado(desde: Instant, plazoHasta: Instant?, porActualizacion: Boolean)

    suspend fun marcarConsecuenciaAplicada()

    suspend fun marcarRecordatorioMostrado()
}

object VigilanteProteccion {
    /** Sin latido por más de esto con la accesibilidad prendida, se considera atorada. */
    val SIN_LATIDO_MAXIMO: Duration = Duration.ofMinutes(15)

    fun diagnosticar(estado: EstadoProteccion, accesibilidadActiva: Boolean, hayAppsElegidas: Boolean, ahora: Instant): DiagnosticoProteccion {
        if (!hayAppsElegidas) return DiagnosticoProteccion.SIN_CONFIGURAR
        val algunaVezProtegio = estado.conectadaDesde != null || estado.apagadaDesde != null
        if (!accesibilidadActiva) return if (algunaVezProtegio) DiagnosticoProteccion.APAGADA else DiagnosticoProteccion.SIN_CONFIGURAR
        val latido = estado.ultimoLatido ?: return DiagnosticoProteccion.ATORADA
        return if (Duration.between(latido, ahora) > SIN_LATIDO_MAXIMO) DiagnosticoProteccion.ATORADA else DiagnosticoProteccion.ACTIVA
    }
}

enum class ResultadoPenalizacion { PROTECTOR_GASTADO, RACHA_PERDIDA, NADA_QUE_PERDER }

/**
 * La consecuencia de apagar la protección (M3.13, decidido 13/11/2026): igual que
 * comprar tiempo extra, un protector salva la racha (y el día queda protegido); sin
 * protector, la racha vuelve a 0. Sin racha no se gasta nada.
 */
class PenalizarProteccionApagadaUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val historico: HistoricoRachaRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke(): ResultadoPenalizacion {
        val perfil = perfiles.obtenerPerfil()
        if (perfil.diasRacha <= 0) return ResultadoPenalizacion.NADA_QUE_PERDER
        val protegido = perfil.usarProtectorRacha(reloj.instant())
        if (protegido != null) {
            perfiles.guardarPerfil(protegido)
            val hoy = LocalDate.now(reloj)
            if (historico.obtenerRegistro(hoy) == null) historico.guardarRegistro(HistoricoRacha.protegido(hoy))
            return ResultadoPenalizacion.PROTECTOR_GASTADO
        }
        perfiles.guardarPerfil(perfil.copy(diasRacha = 0))
        return ResultadoPenalizacion.RACHA_PERDIDA
    }
}

/**
 * Si apagar la protección cuesta la racha. En desarrollo no: reinstalar con `installDebug`
 * puede apagar la accesibilidad sin que nadie la toque (así se perdió una racha real).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CobraProteccionApagada

/**
 * Revisa la protección y actúa. Si la apagaron, da un plazo para volver a prenderla
 * ([RecuperacionProteccion]) y, si vence, cobra la consecuencia (una vez); si está atorada,
 * avisa. Lo llaman el servicio al conectarse y desconectarse, el vigilante cada 15 min, la
 * app al abrirse (después de "Forzar cierre" no corre nada hasta entonces) e Inicio.
 */
class AtenderProteccionUseCase @Inject constructor(
    private val permisos: RevisorPermisos,
    private val proteccion: ProteccionRepository,
    private val selecciones: AppSelectionRepository,
    private val penalizar: PenalizarProteccionApagadaUseCase,
    private val notificaciones: NotificationService,
    private val perfiles: UserProfileRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val infoApp: InfoApp,
    private val reloj: Clock,
    @param:CobraProteccionApagada private val cobrar: Boolean,
) {
    /**
     * @param avisarAtorada `false` al abrir la app: justo después de prender el teléfono el
     *   servicio tarda unos segundos en conectarse y no se debe avisar de más.
     */
    suspend operator fun invoke(avisarAtorada: Boolean = true): DiagnosticoProteccion = candado.withLock {
        val ahora = reloj.instant()
        val hayApps = selecciones.selecciones.first().values.any { !it.estaVacia }
        val accesibilidad = permisos.estado().accesibilidad
        val diagnostico = VigilanteProteccion.diagnosticar(proteccion.estado(), accesibilidad, hayApps, ahora)
        if (accesibilidad) proteccion.registrarVistaPrendida(ahora)
        when (diagnostico) {
            DiagnosticoProteccion.APAGADA -> alApagarse(ahora)
            DiagnosticoProteccion.ATORADA -> if (avisarAtorada) notificaciones.mostrar(
                ID_NOTIFICACION,
                "Tu protección se trabó 🤔",
                "Android dice que está prendida pero no responde. Apágala y vuélvela a prender en Ajustes → Accesibilidad.",
                CanalNotificacion.PROTECCION,
            )
            else -> Unit
        }
        diagnostico
    }

    /** El servicio se conectó: si venía de un apagado en plazo, cuenta como recuperación. */
    suspend fun alConectarse() = candado.withLock {
        val ahora = reloj.instant()
        val estado = proteccion.estado()
        val aTiempo = estado.enPlazo(ahora)
        proteccion.registrarConexion(ahora, recuperacion = aTiempo && !estado.porActualizacion)
        notificaciones.cancelarNotificacion(ID_RECORDATORIO)
        if (aTiempo) {
            notificaciones.mostrar(
                ID_NOTIFICACION,
                "¡De vuelta en la esquina! 🛡️",
                if (estado.porActualizacion) "Tu racha sigue viva." else "Tu racha sigue viva. Ya usaste tu rescate de esta semana.",
                CanalNotificacion.PROTECCION,
            )
        }
    }

    private suspend fun alApagarse(ahora: Instant) {
        val antes = proteccion.estado()
        if (antes.consecuenciaAplicada) return
        val estado = if (antes.apagadaDesde == null) registrarApagado(antes, ahora) else antes
        if (estado.enPlazo(ahora)) {
            recordarSiFaltaPoco(estado, ahora)
            return
        }
        cobrarConsecuencia(ahora, sinRescate = estado.plazoHasta == null)
    }

    /** Primera vez que se ve este apagado: calcula el plazo y avisa. */
    private suspend fun registrarApagado(antes: EstadoProteccion, ahora: Instant): EstadoProteccion {
        val inicio = RecuperacionProteccion.inicioApagado(antes, ahora)
        val porActualizacion = RecuperacionProteccion.porActualizacion(runCatching { infoApp.ultimaActualizacion() }.getOrNull(), antes, inicio, ahora)
        val sinRescate = !porActualizacion && RecuperacionProteccion.recuperacionUsada(antes.recuperaciones, ahora)
        val plazo = if (sinRescate) null else RecuperacionProteccion.vence(inicio, horario(), reloj.zone)
        proteccion.registrarApagado(inicio, plazo, porActualizacion)
        if (plazo != null && ahora < plazo) {
            val hora = horaLegible(plazo, ahora)
            notificaciones.mostrar(
                ID_NOTIFICACION,
                if (porActualizacion) "Se actualizó Tiempo Fuera ⏳" else "Se apagó tu protección ⏳",
                if (porActualizacion) {
                    "Android apagó tu protección al actualizar. Tienes hasta $hora para prenderla y no pierdes nada."
                } else {
                    "Tienes hasta $hora para prenderla y tu racha sigue viva. Después te cuesta un protector o la racha."
                },
                CanalNotificacion.PROTECCION,
            )
            val recordatorio = plazo.minus(RecuperacionProteccion.ANTES_DE_VENCER)
            if (recordatorio > ahora) {
                notificaciones.programarNotificacion(
                    ID_RECORDATORIO,
                    "¡Quedan 30 minutos! 🔔",
                    "Prende tu protección en Ajustes → Accesibilidad o tu racha se va a la lona.",
                    recordatorio,
                    CanalNotificacion.PROTECCION,
                )
            }
        }
        return proteccion.estado()
    }

    /**
     * La alarma del recordatorio no es exacta (Android la puede retrasar hasta una hora): si
     * el vigilante ve que falta media hora o menos, lo muestra él, una sola vez.
     */
    private suspend fun recordarSiFaltaPoco(estado: EstadoProteccion, ahora: Instant) {
        val plazo = estado.plazoHasta ?: return
        if (estado.recordatorioMostrado || ahora < plazo.minus(RecuperacionProteccion.ANTES_DE_VENCER)) return
        notificaciones.cancelarNotificacion(ID_RECORDATORIO)
        notificaciones.mostrar(
            ID_RECORDATORIO,
            "¡Te queda poco! 🔔",
            "Tienes hasta ${horaLegible(plazo, ahora)} para prender tu protección o tu racha se va a la lona.",
            CanalNotificacion.PROTECCION,
        )
        proteccion.marcarRecordatorioMostrado()
    }

    private suspend fun cobrarConsecuencia(ahora: Instant, sinRescate: Boolean) {
        notificaciones.cancelarNotificacion(ID_RECORDATORIO)
        val motivo = if (sinRescate) "Ya usaste tu rescate de esta semana." else "Se acabó el tiempo para prenderla."
        if (!cobrar) {
            // También se marca: así avisa una sola vez por apagado.
            proteccion.marcarConsecuenciaAplicada()
            AppLogger.warning("Protección apagada: en desarrollo no se cobra")
            notificaciones.mostrar(
                ID_NOTIFICACION,
                "Se apagó tu protección",
                "$motivo Versión de desarrollo: tu racha sigue intacta.",
                CanalNotificacion.PROTECCION,
            )
            return
        }
        val resultado = penalizar()
        proteccion.marcarConsecuenciaAplicada()
        AppLogger.warning("Protección apagada: $resultado")
        val (titulo, cuerpo) = when (resultado) {
            ResultadoPenalizacion.PROTECTOR_GASTADO ->
                "Se apagó tu protección 🛡️" to "$motivo Gastaste un protector para salvar tu racha. Vuelve a prenderla en Ajustes → Accesibilidad."
            ResultadoPenalizacion.RACHA_PERDIDA ->
                "¡Te quedaste sin esquina! 💥" to "$motivo Tu racha se fue a la lona. Vuelve a prenderla en Ajustes → Accesibilidad."
            ResultadoPenalizacion.NADA_QUE_PERDER ->
                "Se apagó tu protección" to "Tus apps ya no se bloquean. Vuelve a prenderla en Ajustes → Accesibilidad."
        }
        notificaciones.mostrar(ID_NOTIFICACION, titulo, cuerpo, CanalNotificacion.PROTECCION)
    }

    private suspend fun horario() = HorarioDia.de(
        runCatching { perfiles.obtenerPerfil() }.getOrNull(),
        runCatching { sueno.obtenerConfiguracionHabitoSueno() }.getOrNull(),
    )

    /** "las 20:35", o "mañana a las 8:10" si cae otro día (va después de "hasta"). */
    private fun horaLegible(fecha: Instant, ahora: Instant): String = horaLegible(fecha, ahora, reloj.zone)

    companion object {
        const val ID_NOTIFICACION = "proteccion"
        const val ID_RECORDATORIO = "proteccion.recordatorio"

        /** Lo llaman a la vez el servicio, el vigilante y la app: que no cobren dos veces. */
        private val candado = Mutex()

        fun horaLegible(fecha: Instant, ahora: Instant, zona: ZoneId): String {
            val f = fecha.atZone(zona)
            val hora = "%d:%02d".format(f.hour, f.minute)
            return when (f.toLocalDate()) {
                ahora.atZone(zona).toLocalDate() -> "las $hora"
                ahora.atZone(zona).toLocalDate().plusDays(1) -> "mañana a las $hora"
                else -> "el ${f.dayOfMonth}/${f.monthValue} a las $hora"
            }
        }
    }
}
