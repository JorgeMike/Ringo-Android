package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository
import com.rudoestudio.tiempofuera.domain.ligas.estaDesbloqueada
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Corre el [MotorBloqueo] y lleva las cuentas: el tiempo bloqueado, el uso acumulado de
 * cada grupo, su último uso, los avisos de hitos y si ya se alcanzó el límite. Es lo que en iOS hace la extensión `monitor`
 * cuando el sistema le avisa de un evento. Lo llama el servicio de bloqueo cada pocos
 * segundos y cuando cambia un bloqueo.
 *
 * No guarda estado en memoria: el tiempo bloqueado se **sincroniza** con lo que está
 * bloqueado ahora, así que si el servicio muere y regresa, nada se queda "abierto".
 */
@Singleton
class MonitorBloqueo @Inject constructor(
    private val obtenerEstado: ObtenerEstadoBloqueoUseCase,
    private val tiempoBloqueado: TiempoBloqueadoRepository,
    private val progreso: ProgresoSeguimientoRepository,
    private val historial: HistorialUsoRepository,
    private val habitos: HistorialHabitosRepository,
    private val notificaciones: NotificationService,
    private val ligasDesbloqueadas: LigasDesbloqueadasRepository,
    private val reloj: Clock,
) {
    private val candado = Mutex()

    /** Lo último que se anotó en el historial de hábitos, para no reescribirlo cada 5 s. */
    private var diaHabitos: LocalDate? = null
    private var limiteHabitos = false

    /** Las apps bloqueadas ahora, por paquete. */
    suspend fun evaluar(): Map<String, GrupoBloqueado> = candado.withLock {
        val estado = obtenerEstado()
        val ahora = reloj.instant()
        val grupos = MotorBloqueo.gruposBloqueados(estado, ahora, reloj.zone)
        tiempoBloqueado.sincronizar(grupos, ahora)

        for (grupoId in estado.selecciones.keys) {
            val segundos = MotorBloqueo.usoDelGrupo(estado, grupoId).seconds
            val anterior = progreso.obtener(grupoId)
            val crecio = segundos > (anterior?.segundosAcumulados ?: 0)
            if (crecio) {
                progreso.registrarTiempoAcumulado(grupoId, segundos)
                historial.registrar(LocalDate.now(reloj), grupoId, segundos)
                // En iOS es el "heartbeat" (cada 15 min de uso); aquí se sabe en cada vuelta.
                progreso.registrarUltimoUso(grupoId, ahora)
            }
            val limite = MotorBloqueo.limiteAlcanzado(estado, grupoId)
            if (limite) {
                progreso.marcarLimiteAlcanzado(grupoId)
            } else if (anterior?.limiteMaximoAlcanzado == true) {
                // El uso no baja en el día: si ya no se cumple es que subieron o quitaron el límite.
                progreso.quitarLimiteAlcanzado(grupoId)
            }
            if (grupoId == GRUPO_HABITOS) anotarHabitos(segundos, crecio, limite)
            avisarHito(estado, grupoId, segundos, anterior?.segundosUltimoHito ?: 0)
        }
        MotorBloqueo.paquetesBloqueados(estado, ahora, reloj.zone)
    }

    /**
     * El uso de distracción del día en el historial de hábitos (M15.11). En iOS lo anota la extensión
     * `monitor` con cada aviso de umbral; aquí, cuando el uso crece, al llegar al límite y una vez al
     * día aunque no haya uso (así un día sin distracción cuenta como día medido, no como día sin datos).
     */
    private suspend fun anotarHabitos(segundos: Long, crecio: Boolean, limite: Boolean) {
        val hoy = LocalDate.now(reloj)
        if (!crecio && diaHabitos == hoy && limite == limiteHabitos) return
        val hora = LocalTime.now(reloj)
        habitos.actualizarMonitor(hoy) { dia ->
            dia.conUso(segundos, hora).let { if (limite) it.copy(limiteAlcanzado = true) else it }
        }
        diaHabitos = hoy
        limiteHabitos = limite
    }

    /** Un aviso por hito nuevo; si se juntaron varios (p. ej. tras reiniciar), solo el último. */
    private suspend fun avisarHito(estado: EstadoBloqueo, grupoId: String, segundos: Long, ultimoAvisado: Long) {
        val config = estado.configuraciones[grupoId] ?: return
        // Los avisos de apps educativas llevan a "Rastreo educativo" (La llave del Saber): sin esa
        // liga abierta no se mandan (iOS 1.2). Tampoco se marca el hito: al abrirla, avisa el siguiente.
        if (config.tipo == TipoGrupoApps.EDUCATIVAS && !ligasDesbloqueadas.estaDesbloqueada(LIGA_EDUCATIVAS)) return
        val intervalo = HitosUso.intervalo(config) ?: return
        val hitos = minOf(segundos / intervalo, HitosUso.tope(config.tipo))
        val segundosHito = hitos * intervalo
        if (hitos <= 0 || segundosHito <= ultimoAvisado) return
        // Los minutos reales: si se juntaron hitos (o se llegó al tope), "hitos × intervalo" se queda corto.
        val minutos = segundos / 60
        val (titulo, cuerpo) = HitosUso.contenido(config.tipo, minutos)
        notificaciones.mostrar(
            id = "tracking.$grupoId.notificacion.$hitos.${LocalDate.now(reloj)}",
            titulo = titulo,
            cuerpo = cuerpo,
            canal = CanalNotificacion.SEGUIMIENTO,
            deepLink = HitosUso.DEEP_LINK_EDUCATIVAS.takeIf { config.tipo == TipoGrupoApps.EDUCATIVAS },
        )
        progreso.registrarHitoAvisado(grupoId, segundosHito)
    }

    private companion object {
        /** La llave del Saber, donde vive "Rastreo educativo" (misión 102). */
        const val LIGA_EDUCATIVAS = 1

        /** Como en iOS, el historial de hábitos solo mide las apps de distracción. */
        val GRUPO_HABITOS = TipoGrupoApps.DISTRACCION.clave
    }
}
