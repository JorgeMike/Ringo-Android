package com.rudoestudio.tiempofuera.domain.habitos

import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoAppsRepository
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

// Casos de uso de `Domain/UseCases/Habitos` de iOS (M15.11) y los que escriben en el historial.

/**
 * La sugerencia del día y qué pasa al aceptarla o rechazarla. En iOS:
 * `GestionarSugerenciasUseCase`. Allá aceptar rearma los eventos de Screen Time; aquí el motor de
 * bloqueo lee el límite y el horario de sueño en cada vuelta, así que basta con guardarlos.
 */
class GestionarSugerenciasUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val estados: EstadoEngagementRepository,
    private val grupos: ConfiguracionGrupoAppsRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val avisos: ProgramarAvisosHabitosUseCase,
    private val reloj: Clock,
) {
    suspend fun horaDificilActiva(): Int? = estados.obtener().horaDificil

    suspend fun sugerenciaDeHoy(): Sugerencia? {
        val hoy = LocalDate.now(reloj)
        val estado = estados.obtener()
        val entrada = MotorSugerencias.Entrada(
            dias = historial.ultimosDias(14, hoy),
            hoy = hoy,
            limiteActualMinutos = limiteActualMinutos(),
            tieneHorarioSueno = sueno.obtenerConfiguracionHabitoSueno() != null,
            estado = estado,
        )
        val sugerencia = MotorSugerencias.sugerir(entrada) ?: return null
        if (estado.sugerenciaDelDia?.fecha != hoy) {
            estados.guardar(estado.copy(sugerenciaDelDia = EstadoEngagement.SugerenciaDelDia(hoy, sugerencia)))
        }
        return sugerencia
    }

    suspend fun aceptar(sugerencia: Sugerencia): ResultadoSugerencia {
        val hoy = LocalDate.now(reloj)
        var estado = estados.obtener()
        var resultado: ResultadoSugerencia = ResultadoSugerencia.Aplicada

        when (sugerencia.tipo) {
            TipoSugerencia.BAJAR_LIMITE, TipoSugerencia.SUBIR_LIMITE -> {
                val nuevo = sugerencia.nuevoLimiteMinutos
                val actual = limiteActualMinutos()
                if (nuevo != null && actual != null) {
                    // Se guarda antes de tocar el límite: si cambiarlo falla y se reintenta, `actual` ya sería el nuevo.
                    if (estado.limiteReferenciaMinutos == null) {
                        estado = estado.copy(limiteReferenciaMinutos = actual)
                        estados.guardar(estado)
                    }
                    cambiarLimite(nuevo)
                    if (sugerencia.tipo == TipoSugerencia.BAJAR_LIMITE) {
                        estado = estado.copy(limiteMinimoHistoricoMinutos = minOf(estado.limiteMinimoHistoricoMinutos ?: actual, nuevo))
                        if (sugerencia.otorgaSobre) {
                            estado = estado.copy(ultimoSobrePorMeta = hoy)
                            resultado = ResultadoSugerencia.Sobre(Rareza.RARO)
                        }
                    }
                }
            }
            TipoSugerencia.ADELANTAR_SUENO -> adelantarHorarioSueno(MINUTOS_ADELANTO_SUENO)
            TipoSugerencia.HORA_DIFICIL -> sugerencia.hora?.let { estado = estado.copy(horaDificil = it) }
        }

        estados.guardar(marcarRespondida(sugerencia, estado, hoy))
        if (sugerencia.tipo == TipoSugerencia.HORA_DIFICIL) avisos()
        return resultado
    }

    suspend fun rechazar(sugerencia: Sugerencia) {
        val hoy = LocalDate.now(reloj)
        estados.actualizar { marcarRespondida(sugerencia, it, hoy) }
    }

    suspend fun desactivarHoraDificil() {
        val hoy = LocalDate.now(reloj)
        // Sin enfriamiento la volvería a proponer mañana mismo.
        estados.actualizar { it.copy(horaDificil = null, enfriamientos = it.enfriamientos + (TipoSugerencia.HORA_DIFICIL to hoy)) }
        avisos()
    }

    private suspend fun limiteActualMinutos(): Int? =
        grupos.obtenerConfiguracion(GRUPO.clave)?.tiempoMaximoDiario?.let { (it / 60).toInt() }

    private suspend fun cambiarLimite(minutos: Int) {
        val config = grupos.obtenerConfiguracion(GRUPO.clave) ?: return
        grupos.guardar(config.copy(tiempoMaximoDiario = minutos * 60L), GRUPO.clave)
    }

    private suspend fun adelantarHorarioSueno(minutos: Int) {
        val actual = sueno.obtenerConfiguracionHabitoSueno() ?: return
        val minutosDia = 24 * 60
        sueno.guardarConfiguracionHabitoSueno(actual.copy(horaFinDia = ((actual.horaFinDia - minutos) % minutosDia + minutosDia) % minutosDia))
    }

    private fun marcarRespondida(sugerencia: Sugerencia, estado: EstadoEngagement, hoy: LocalDate) = estado.copy(
        enfriamientos = estado.enfriamientos + (sugerencia.tipo to hoy),
        sugerenciaDelDia = EstadoEngagement.SugerenciaDelDia(hoy, sugerencia, respondida = true),
    )

    companion object {
        val GRUPO = TipoGrupoApps.DISTRACCION
        const val MINUTOS_ADELANTO_SUENO = 30
    }
}

/**
 * Programa los avisos de hábitos de los próximos días: el de la hora difícil (10 min antes, con una
 * misión que paga +50 % de monedas) y el del resumen semanal (domingo a las 19:00). En iOS son
 * notificaciones que se repiten solas (`NotificacionesRecurrentesProtocol`); Android no tiene
 * eso, así que se programan los días que vienen y `FinDeDiaWorker` los renueva cada hora.
 */
class ProgramarAvisosHabitosUseCase @Inject constructor(
    private val estados: EstadoEngagementRepository,
    private val misiones: MisionRepository,
    private val notificaciones: NotificationService,
    private val reloj: Clock,
) {
    suspend operator fun invoke() {
        val ahora = reloj.instant()
        val hoy = LocalDate.now(reloj)
        val hora = estados.obtener().horaDificil
        val deepLink = if (hora != null) misionHoraDificil()?.let { "ringo://id-mision/${it.id}?$PARAMETRO_ORIGEN=$ORIGEN_HORA_DIFICIL" } else null

        for (desplazamiento in 0..DIAS_PROGRAMADOS) {
            val dia = hoy.plusDays(desplazamiento.toLong())
            val id = idHoraDificil(dia)
            notificaciones.cancelarNotificacion(id)
            if (hora == null) continue
            val fecha = dia.atTime(hora, 0).minusMinutes(MINUTOS_ANTES.toLong()).atZone(reloj.zone).toInstant()
            if (!fecha.isAfter(ahora)) continue
            notificaciones.programarNotificacion(
                id = id,
                titulo = "Se acerca tu hora difícil",
                cuerpo = "A las $hora:00 sueles usar más el celular. Empieza una misión ahora y gana +50 % de monedas.",
                fecha = fecha,
                canal = CanalNotificacion.HABITOS,
                deepLink = deepLink,
            )
        }

        // Los próximos dos domingos (si hoy es domingo y ya pasaron las 19:00, el de hoy no).
        val domingo = hoy.plusDays(((DayOfWeek.SUNDAY.value - hoy.dayOfWeek.value + 7) % 7).toLong())
        for (semana in 0L..1L) {
            val dia = domingo.plusWeeks(semana)
            val fecha = dia.atTime(HORA_RESUMEN).atZone(reloj.zone).toInstant()
            if (!fecha.isAfter(ahora)) continue
            notificaciones.programarNotificacion(
                id = idResumenSemanal(dia),
                titulo = "¿Cómo te fue esta semana?",
                cuerpo = "Entra a Tiempo Fuera y revisa tu progreso.",
                fecha = fecha,
                canal = CanalNotificacion.HABITOS,
            )
        }
    }

    /** La primera misión de temporizador del catálogo diario, como iOS. */
    private suspend fun misionHoraDificil(): Mision? =
        misiones.obtenerMisiones().filter { it.tipoMision == TipoMision.TIEMPO && it.id >= 1000 }.minByOrNull { it.id }

    companion object {
        const val PARAMETRO_ORIGEN = "origen"
        const val ORIGEN_HORA_DIFICIL = "horaDificil"
        const val MINUTOS_ANTES = 10
        const val DIAS_PROGRAMADOS = 7
        val HORA_RESUMEN: LocalTime = LocalTime.of(19, 0)

        fun idHoraDificil(dia: LocalDate) = "habitos.horaDificil.$dia"

        fun idResumenSemanal(dia: LocalDate) = "habitos.resumenSemanal.$dia"
    }
}

/** +50 % de monedas en la misión que se abre desde el aviso de la hora difícil. En iOS: `BonoHoraDificilUseCase`. */
class BonoHoraDificilUseCase @Inject constructor(
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    suspend fun activar(misionId: Int) {
        val hoy = LocalDate.now(reloj)
        estados.actualizar { estado ->
            when {
                // Sin aviso activo no hay bono: un enlace escrito a mano o un aviso ya desactivado no cuentan.
                estado.horaDificil == null -> estado
                // Un solo bono al día: abrir la notificación otra vez no lo reinicia.
                estado.bonoHoraDificil?.fecha == hoy -> estado
                else -> estado.copy(bonoHoraDificil = EstadoEngagement.BonoHoraDificil(misionId, hoy))
            }
        }
    }

    /** La recompensa con +50 % de monedas si la misión se abrió hoy desde el aviso. */
    suspend fun aplicar(recompensa: RecompensaMision, mision: Mision): RecompensaMision {
        val estado = estados.obtener()
        val bono = estado.bonoHoraDificil
        val monedas = recompensa.monedas ?: 0
        if (bono == null || bono.usado || bono.misionId != mision.id || bono.fecha != LocalDate.now(reloj) || monedas <= 0) return recompensa
        estados.guardar(estado.copy(bonoHoraDificil = bono.copy(usado = true)))
        return recompensa.copy(monedas = Math.round(monedas * MULTIPLICADOR).toInt())
    }

    companion object {
        const val MULTIPLICADOR = 1.5
    }
}

/**
 * La semana que acaba de cerrar, para mostrarla una vez a partir del domingo. En iOS:
 * `ResumenSemanalUseCase` (el aviso del domingo lo programa aquí [ProgramarAvisosHabitosUseCase]).
 */
class ResumenSemanalUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    /** El resumen de la última semana si todavía no se mostró y hay al menos 3 días con datos. */
    suspend fun resumenPendiente(diasRacha: Int): ResumenSemanal? {
        val hoy = LocalDate.now(reloj)
        val domingo = hoy.minusDays((hoy.dayOfWeek.value % 7).toLong())
        if (estados.obtener().ultimoResumenSemanal == domingo) return null

        // La semana cerrada termina el sábado: el domingo apenas empieza cuando se muestra.
        val catorce = historial.ultimosDias(14, domingo.minusDays(1))
        val semana = catorce.takeLast(7).filter { it.tieneDatos }
        val anterior = catorce.take(7).filter { it.tieneDatos }
        if (semana.size < DIAS_MINIMOS_CON_DATOS) return null

        fun minutos(dias: List<ResumenDiarioHabitos>) = (dias.sumOf { it.monitor?.segundosUso ?: 0 } / 60).toInt()
        return ResumenSemanal(
            domingo = domingo,
            minutosUso = minutos(semana),
            minutosUsoSemanaAnterior = if (anterior.size >= DIAS_MINIMOS_CON_DATOS) minutos(anterior) else null,
            diasSinLimite = semana.count { it.monitor?.limiteAlcanzado != true },
            diasConDatos = semana.size,
            mejorDia = semana.filter { it.monitor != null }.minByOrNull { it.monitor?.segundosUso ?: 0 }?.fecha,
            diasRacha = diasRacha,
        )
    }

    suspend fun marcarMostrado(resumen: ResumenSemanal) = estados.actualizar { it.copy(ultimoResumenSemanal = resumen.domingo) }

    companion object {
        const val DIAS_MINIMOS_CON_DATOS = 3
    }
}

/** Salir de una misión iniciada sin terminarla. En iOS: `RegistrarAbandonoMisionUseCase`. */
class RegistrarAbandonoMisionUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke(mision: Mision) {
        if (mision.tipoMision == TipoMision.TRACKING) return
        val division = HabitosAppDia.clave(mision)
        historial.actualizarApp(LocalDate.now(reloj)) {
            it.copy(misionesRendidas = it.misionesRendidas + (division to (it.misionesRendidas[division] ?: 0) + 1))
        }
    }
}

/**
 * Salir de la tienda bloqueado sin comprar tiempo extra paga 150 monedas, una vez al día. En iOS:
 * `RegistrarResistenciaUseCase`.
 */
class RegistrarResistenciaUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val historial: HistorialHabitosRepository,
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    /** Devuelve si se premió. */
    suspend fun premiar(): Boolean {
        val hoy = LocalDate.now(reloj)
        val estado = estados.obtener()
        // 1 vez al día: abrir y cerrar la tienda varias veces no es una granja de monedas.
        if (estado.ultimaResistenciaPremiada == hoy) return false
        perfiles.guardarPerfil(perfiles.obtenerPerfil().sumarMonedas(MONEDAS, reloj.instant()))
        estados.guardar(estado.copy(ultimaResistenciaPremiada = hoy, resistenciaPorMostrar = true))
        historial.actualizarApp(hoy) { it.copy(resistencias = it.resistencias + 1) }
        return true
    }

    /** `true` una sola vez después de un premio, para mostrar "¡Resististe!". */
    suspend fun tomarAvisoPendiente(): Boolean {
        if (!estados.obtener().resistenciaPorMostrar) return false
        estados.actualizar { it.copy(resistenciaPorMostrar = false) }
        return true
    }

    companion object {
        const val MONEDAS = 150

        /** Mínimo de tiempo en la tienda para que cuente como resistir. */
        const val SEGUNDOS_MINIMOS = 5L
    }
}

/** Señal de retención: el día en que se abrió la app. En iOS se marca al pasar a primer plano. */
class RegistrarAperturaAppUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke() = historial.actualizarApp(LocalDate.now(reloj)) { it.copy(abrioApp = true) }
}
