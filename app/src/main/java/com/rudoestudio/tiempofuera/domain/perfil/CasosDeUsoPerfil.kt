package com.rudoestudio.tiempofuera.domain.perfil

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.habitos.SincronizarHabitosUseCase
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.luchadores.LuchadorRepository
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilOnboardingExistente
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import com.rudoestudio.tiempofuera.domain.sincronizacion.ProgresoUsuarioRemoto
import com.rudoestudio.tiempofuera.domain.sincronizacion.UserApiRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

// Casos de uso de Domain/UseCases/UserProfile de iOS.

/** En iOS: `ManejoMonedasUseCase`. */
class ManejoMonedasUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val reloj: Clock,
) {
    suspend fun sumar(monedas: Int): UserProfile = actualizar { it.sumarMonedas(monedas, reloj.instant()) }

    suspend fun restar(monedas: Int): UserProfile = actualizar { it.gastarMonedas(monedas, reloj.instant()) }

    private suspend fun actualizar(cambio: (UserProfile) -> UserProfile): UserProfile =
        cambio(perfiles.obtenerPerfil()).also { perfiles.guardarPerfil(it) }
}

/** En iOS: `ManejoPuntosNivelUseCase`. */
class ManejoPuntosNivelUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val reloj: Clock,
) {
    suspend fun sumar(puntos: Int): UserProfile = actualizar { it.sumarPuntosPoder(puntos, reloj.instant()) }

    suspend fun restar(puntos: Int): UserProfile = actualizar { it.gastarPuntosPoder(puntos, reloj.instant()) }

    private suspend fun actualizar(cambio: (UserProfile) -> UserProfile): UserProfile =
        cambio(perfiles.obtenerPerfil()).also { perfiles.guardarPerfil(it) }
}

/**
 * Activa la racha de hoy con la primera misión. Un día protegido todavía se puede
 * activar; uno ya completado no cambia nada. En iOS: `ActivarRachaUseCase`.
 */
class ActivarRachaUseCase @Inject constructor(
    private val historico: HistoricoRachaRepository,
    private val perfiles: UserProfileRepository,
    private val notificaciones: NotificationService,
    private val reloj: Clock,
) {
    suspend operator fun invoke(): ResultadoActivarRacha {
        val hoy = LocalDate.now(reloj)
        val registroHoy = historico.obtenerRegistro(hoy)
        if (registroHoy != null && !registroHoy.usoProtectorRacha) {
            cancelarRecordatorios(hoy)
            return ResultadoActivarRacha(activada = false, diasDeRacha = perfiles.obtenerPerfil().diasRacha)
        }

        historico.guardarRegistro(HistoricoRacha.completado(hoy))
        val perfil = perfiles.obtenerPerfil()
        val diasHistoricos = contarDiasConsecutivos(hasta = hoy.minusDays(1))
        val diasRemotos = RachaVigencia.diasVigentes(
            perfil.diasRacha,
            perfil.lastActivityDate,
            ahora = hoy.atStartOfDay(reloj.zone).toInstant(),
            zona = reloj.zone,
        )
        // El historial solo dice si la racha sigue viva (ayer activado o protegido); cuántos días lleva
        // lo dice el perfil. Contarlos del historial revivía los días de antes de perderla, que no dejan
        // hueco (p. ej. tiempo extra sin protector). Igual que iOS 1.2.
        val sigueViva = diasHistoricos > 0 || diasRemotos > 0
        val diasPrevios = if (sigueViva) perfil.diasRacha else 0
        var actualizado = perfil.copy(diasRacha = if (diasPrevios > 0) diasPrevios + 1 else 1, lastActivityDate = reloj.instant())
        // La constancia se premia con la red para el día que falles: un protector cada 7 días.
        val protectorGanado = actualizado.diasRacha % DIAS_POR_PROTECTOR == 0 && actualizado.puedeAgregarProtector
        if (protectorGanado) actualizado = actualizado.sumarProtectorRacha(ahora = reloj.instant())
        perfiles.guardarPerfil(actualizado)
        cancelarRecordatorios(hoy)
        return ResultadoActivarRacha(activada = true, diasDeRacha = actualizado.diasRacha, protectorGanado = protectorGanado)
    }

    companion object {
        /** Cada cuántos días de racha se gana un protector. En iOS: `ActivarRachaUseCase.diasPorProtector`. */
        const val DIAS_POR_PROTECTOR = 7

        /**
         * El sobre que da la racha al llegar a estos días: común cada 7, raro cada 28 (M15.10). Se
         * suma a los sobres de los niveles. En iOS: `ActivarRachaUseCase.sobreDeRacha`.
         */
        fun sobreDeRacha(dias: Int): Rareza? {
            if (dias <= 0 || dias % DIAS_POR_PROTECTOR != 0) return null
            return if (dias % (DIAS_POR_PROTECTOR * 4) == 0) Rareza.RARO else Rareza.COMUN
        }
    }

    private suspend fun contarDiasConsecutivos(hasta: LocalDate): Int {
        var dias = 0
        var fecha = hasta
        while (historico.obtenerRegistro(fecha) != null) {
            dias++
            fecha = fecha.minusDays(1)
        }
        return dias
    }

    private fun cancelarRecordatorios(fecha: LocalDate) {
        RecordatorioRacha.identificadores(fecha).forEach(notificaciones::cancelarNotificacion)
    }
}

/**
 * Avisos de la racha (M12.2, iOS 1.2): 2 h y 30 min antes de dormir y a la mañana siguiente,
 * con el número real de días, una semana adelante. Hoy no hay si la racha ya se activó (un día
 * protegido no cuenta). Se vuelve a programar todo cada vez, así que llamarlo seguido no
 * duplica nada. En iOS: `ProgramarRecordatoriosRachaUseCase`.
 */
class ProgramarRecordatoriosRachaUseCase @Inject constructor(
    private val historico: HistoricoRachaRepository,
    private val notificaciones: NotificationService,
    private val perfiles: UserProfileRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke() {
        val ahora = reloj.instant()
        val hoy = LocalDate.now(reloj)
        val activadaHoy = historico.obtenerRegistro(hoy)?.let { !it.usoProtectorRacha } ?: false
        val perfil = runCatching { perfiles.obtenerPerfil() }.getOrNull()
        val horario = HorarioDia.de(perfil, runCatching { sueno.obtenerConfiguracionHabitoSueno() }.getOrNull())
        val diasHoy = perfil?.let { RachaVigencia.diasVigentes(it.diasRacha, it.lastActivityDate, ahora, reloj.zone) } ?: 0
        val protectores = perfil?.protectoresRacha ?: 0
        for (desplazamiento in 0 until RecordatorioRacha.DIAS_PROGRAMADOS) {
            val dia = hoy.plusDays(desplazamiento.toLong())
            RecordatorioRacha.identificadores(dia).forEach(notificaciones::cancelarNotificacion)
            if (desplazamiento == 0 && activadaHoy) continue
            // Los días que vienen suponen que mantienes la racha hasta entonces: al abrir la app se recalcula.
            val dias = if (diasHoy > 0) diasHoy + desplazamiento else 0
            for (tipo in RecordatorioRacha.Tipo.entries) {
                val texto = RecordatorioRacha.texto(tipo, dias, protectores) ?: continue
                val fecha = RecordatorioRacha.fecha(tipo, dia, horario).atZone(reloj.zone).toInstant()
                if (!fecha.isAfter(ahora)) continue
                notificaciones.programarNotificacion(
                    id = RecordatorioRacha.identificador(dia, tipo),
                    titulo = texto.titulo,
                    cuerpo = texto.cuerpo,
                    fecha = fecha,
                )
            }
        }
    }
}

/**
 * Cierra los días que pasaron sin racha: cada día perdido gasta un protector (y queda como
 * protegido) o, sin protectores, la racha vuelve a 0. Pasada la hora de fin del día, sube
 * el progreso al API; si falla, el error sale para reintentar. En iOS:
 * `ProcesarFinDeDiaUseCase` (en Android corre en WorkManager, M12.4).
 */
class ProcesarFinDeDiaUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val historico: HistoricoRachaRepository,
    private val api: UserApiRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val eventos: EventoRachaRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke(fechaActual: Instant = reloj.instant()): UserProfile {
        val zona = reloj.zone
        val hoy = fechaActual.atZone(zona).toLocalDate()
        val ayer = hoy.minusDays(1)
        var perfil = perfiles.obtenerPerfil()

        if (perfil.diasRacha > 0) {
            val ultimaFechaConocida = historico.obtenerTodosLosRegistros().maxOfOrNull { it.fecha }
                ?: perfil.lastActivityDate?.atZone(zona)?.toLocalDate()
            if (ultimaFechaConocida == null) {
                eventos.guardar(EventoRacha.Perdida(perfil.diasRacha))
                perfil = perfil.copy(diasRacha = 0)
                perfiles.guardarPerfil(perfil)
            } else {
                var fechaPerdida = ultimaFechaConocida.plusDays(1)
                val primerDiaPerdido = fechaPerdida
                val diasAntes = perfil.diasRacha
                var protectoresUsados = 0
                var cambio = false
                while (!fechaPerdida.isAfter(ayer) && perfil.diasRacha > 0) {
                    val protegido = perfil.usarProtectorRacha(fechaActual)
                    if (protegido != null) {
                        perfil = protegido
                        historico.guardarRegistro(HistoricoRacha.protegido(fechaPerdida))
                        protectoresUsados++
                    } else {
                        perfil = perfil.copy(diasRacha = 0)
                    }
                    cambio = true
                    fechaPerdida = fechaPerdida.plusDays(1)
                }
                if (cambio) {
                    perfiles.guardarPerfil(perfil)
                    // Un solo evento con el resultado final, aunque se hayan cruzado varios días (iOS 1.2).
                    eventos.guardar(
                        if (perfil.diasRacha == 0) EventoRacha.Perdida(diasAntes)
                        else EventoRacha.Salvada(perfil.diasRacha, protectoresUsados, perfil.protectoresRacha),
                    )
                    // Los protectores ya gastados no se devuelven: la reparación cubre todos los días sin activar.
                    if (perfil.diasRacha == 0) eventos.guardarReparable(RachaReparable(diasAntes, primerDiaPerdido, ayer, hoy))
                }
            }
        }

        guardarProgresoSiCorresponde(perfil, fechaActual, hoy)
        return perfil
    }

    private suspend fun guardarProgresoSiCorresponde(perfil: UserProfile, fechaActual: Instant, hoy: LocalDate) {
        val minutosFinDia = sueno.obtenerConfiguracionHabitoSueno()?.horaFinDia
            ?: perfil.horaFinDia.takeIf { it > 0 }
            ?: (23 * 60)
        val finDelDia = hoy.atStartOfDay(reloj.zone).plusMinutes(minutosFinDia.toLong()).toInstant()
        if (fechaActual < finDelDia) return
        api.guardarProgresoUsuario(
            ProgresoUsuarioRemoto(
                luchadorId = perfil.luchadorSeleccionado.id,
                puntosPoder = perfil.puntosPoder,
                monedas = perfil.monedas,
                diasRacha = perfil.diasRacha,
                protectoresRacha = perfil.protectoresRacha,
                lastActivityDate = perfil.lastActivityDate ?: reloj.instant(),
            ),
        )
    }
}

/**
 * Al iniciar sesión con una cuenta que ya existía: baja el perfil, los luchadores y las
 * ligas de la nube al teléfono, y el historial de hábitos (M15.12). Una racha cuya última
 * actividad fue antes de ayer llega en 0. En iOS: `SembrarPerfilLocalUseCase`.
 */
class SembrarPerfilLocalUseCase @Inject constructor(
    private val api: UserApiRepository,
    private val perfiles: UserProfileRepository,
    private val luchadores: LuchadorRepository,
    private val progresoLigas: ProgresoLigaRepository,
    private val sincronizarHabitos: SincronizarHabitosUseCase,
    private val reloj: Clock,
) {
    suspend operator fun invoke(email: String): PerfilOnboardingExistente {
        val remoto = api.obtenerPerfil()
        val luchador = luchadores.obtenerPorId(remoto.luchadorEquipadoId) ?: luchadores.obtenerPorId(ID_RINGO)
        val perfil = perfiles.obtenerPerfil().let {
            it.copy(
                email = email,
                proposito = remoto.proposito,
                personalidadId = remoto.personalidadId,
                divisionesSeleccionadas = remoto.divisionesSeleccionadas,
                tiempoInicial = remoto.tiempoInicial,
                horaInicioDia = remoto.horaInicioDia,
                horaFinDia = remoto.horaFinDia,
                colchonInicioFin = remoto.colchonUso,
                puntosPoder = remoto.puntosPoder,
                monedas = remoto.monedas,
                diasRacha = RachaVigencia.diasVigentes(remoto.diasRacha, remoto.lastActivityDate, reloj.instant(), reloj.zone),
                protectoresRacha = remoto.protectoresRacha,
                lastActivityDate = remoto.lastActivityDate,
                luchadorSeleccionado = luchador ?: it.luchadorSeleccionado,
            )
        }
        perfiles.guardarPerfil(perfil)
        luchadores.sembrar(remoto.luchadores)
        progresoLigas.sembrar(remoto.ligas)
        // No lanza: sin hábitos restaurados la app sigue funcionando, solo aprende desde cero.
        sincronizarHabitos.restaurar()
        return remoto
    }

    private companion object {
        const val ID_RINGO = 0
    }
}
