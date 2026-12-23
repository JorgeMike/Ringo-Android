package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoAppsRepository
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.habitos.BonoHoraDificilUseCase
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement
import com.rudoestudio.tiempofuera.domain.habitos.GestionarSugerenciasUseCase
import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia
import com.rudoestudio.tiempofuera.domain.habitos.MotorSugerencias
import com.rudoestudio.tiempofuera.domain.habitos.ProgramarAvisosHabitosUseCase
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarAbandonoMisionUseCase
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarResistenciaUseCase
import com.rudoestudio.tiempofuera.domain.habitos.ResultadoSugerencia
import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import com.rudoestudio.tiempofuera.domain.habitos.ResumenSemanalUseCase
import com.rudoestudio.tiempofuera.domain.habitos.Sugerencia
import com.rudoestudio.tiempofuera.domain.habitos.TipoSugerencia
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.MotorDeMisiones
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.CatalogoTienda
import com.rudoestudio.tiempofuera.domain.tienda.ComprarItemTiendaUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Historial de hábitos y sugerencias (M15.11). Los casos son los de `EngagementTests` y
// `HistorialHabitosTests` de iOS; al final, lo que solo tiene Android.

/** Martes 27/10/2026, como los tests de iOS. */
private val HOY: LocalDate = LocalDate.of(2026, 10, 27)

/** 14 días terminando hoy; [dia] decide qué tiene cada uno según cuántos días atrás está (`null` = sin datos). */
private fun dias(dia: (atras: Int) -> Pair<HabitosMonitorDia?, HabitosAppDia?>?): List<ResumenDiarioHabitos> =
    (13 downTo 0).map { atras ->
        val datos = dia(atras)
        ResumenDiarioHabitos(HOY.minusDays(atras.toLong()), datos?.first, datos?.second)
    }

private fun uso(limite: Boolean = false, horas: List<Int> = emptyList()): Pair<HabitosMonitorDia?, HabitosAppDia?> {
    val avisos = MutableList(24) { 0 }
    horas.forEach { avisos[it] += 1 }
    return HabitosMonitorDia(segundosUso = 3_600, limiteAlcanzado = limite, avisosPorHora = avisos) to null
}

private fun entrada(
    dias: List<ResumenDiarioHabitos>,
    limite: Int? = 120,
    sueno: Boolean = true,
    estado: EstadoEngagement = EstadoEngagement(),
) = MotorSugerencias.Entrada(dias, HOY, limite, sueno, estado)

class MotorSugerenciasTest {
    @Test
    fun `iOS - una semana sin llegar al limite pide bajar 15 min con sobre`() {
        assertEquals(
            Sugerencia(TipoSugerencia.BAJAR_LIMITE, nuevoLimiteMinutos = 105, otorgaSobre = true),
            MotorSugerencias.sugerir(entrada(dias { uso() })),
        )
    }

    @Test
    fun `iOS - un dia sin datos no cuenta como dia limpio`() {
        assertNull(MotorSugerencias.sugerir(entrada(dias { if (it == 3) null else uso() })))
    }

    @Test
    fun `iOS - nunca baja del piso de 30 minutos`() {
        assertNull(MotorSugerencias.sugerir(entrada(dias { uso() }, limite = 40)))
        assertEquals(30, MotorSugerencias.sugerir(entrada(dias { uso() }, limite = 45))?.nuevoLimiteMinutos)
    }

    @Test
    fun `iOS - subir y bajar otra vez no vuelve a pagar sobre`() {
        // Ya llegó a 90 y luego subió a 120.
        val sugerencia = MotorSugerencias.sugerir(entrada(dias { uso() }, estado = EstadoEngagement(limiteMinimoHistoricoMinutos = 90)))
        assertEquals(TipoSugerencia.BAJAR_LIMITE, sugerencia?.tipo)
        assertFalse(sugerencia!!.otorgaSobre)
    }

    @Test
    fun `iOS - solo un sobre por meta cada 30 dias`() {
        val hace10 = EstadoEngagement(ultimoSobrePorMeta = HOY.minusDays(10))
        assertEquals(false, MotorSugerencias.sugerir(entrada(dias { uso() }, estado = hace10))?.otorgaSobre)
        val hace30 = EstadoEngagement(ultimoSobrePorMeta = HOY.minusDays(30))
        assertEquals(true, MotorSugerencias.sugerir(entrada(dias { uso() }, estado = hace30))?.otorgaSobre)
    }

    @Test
    fun `iOS - cuatro dias en el limite propone subir sin pasarse del tope`() {
        val semana = dias { if (it in 1..4) uso(limite = true) else uso() }
        assertEquals(Sugerencia(TipoSugerencia.SUBIR_LIMITE, nuevoLimiteMinutos = 135), MotorSugerencias.sugerir(entrada(semana)))
        // Ya subió a 150: +15 superaría el tope de +30.
        val tope = MotorSugerencias.sugerir(entrada(semana, limite = 150, estado = EstadoEngagement(limiteReferenciaMinutos = 120)))
        assertNotEquals(TipoSugerencia.SUBIR_LIMITE, tope?.tipo)
    }

    @Test
    fun `iOS - dos noches comprando tiempo extra propone adelantar el sueno`() {
        val semana = dias { atras ->
            val app = HabitosAppDia(comprasEnSueno = if (atras == 1 || atras == 4) 1 else 0)
            (if (atras == 0) null else HabitosMonitorDia(limiteAlcanzado = atras == 2)) to app
        }
        assertEquals(TipoSugerencia.ADELANTAR_SUENO, MotorSugerencias.sugerir(entrada(semana))?.tipo)
        assertNotEquals(TipoSugerencia.ADELANTAR_SUENO, MotorSugerencias.sugerir(entrada(semana, sueno = false))?.tipo)
    }

    @Test
    fun `iOS - la hora pico necesita repetirse cuatro dias`() {
        assertEquals(22, MotorSugerencias.horaPico(dias { if (it < 4) uso(horas = listOf(22, 22)) else null }))
        assertNull(MotorSugerencias.horaPico(dias { if (it < 3) uso(horas = listOf(22)) else null }))
        // En empate gana la más temprana.
        assertEquals(21, MotorSugerencias.horaPico(dias { if (it < 4) uso(horas = listOf(21, 22)) else null }))
    }

    @Test
    fun `iOS - solo una sugerencia al dia`() {
        val pendiente = Sugerencia(TipoSugerencia.HORA_DIFICIL, hora = 20)
        val estado = EstadoEngagement(sugerenciaDelDia = EstadoEngagement.SugerenciaDelDia(HOY, pendiente))
        assertEquals(pendiente, MotorSugerencias.sugerir(entrada(dias { uso() }, estado = estado)))
        val respondida = estado.copy(sugerenciaDelDia = estado.sugerenciaDelDia!!.copy(respondida = true))
        assertNull(MotorSugerencias.sugerir(entrada(dias { uso() }, estado = respondida)))
    }

    @Test
    fun `iOS - rechazar un tipo lo salta siete dias`() {
        val semana = dias { uso(horas = listOf(22)) }
        val hace3 = EstadoEngagement(enfriamientos = mapOf(TipoSugerencia.BAJAR_LIMITE to HOY.minusDays(3)))
        assertEquals(Sugerencia(TipoSugerencia.HORA_DIFICIL, hora = 22), MotorSugerencias.sugerir(entrada(semana, estado = hace3)))
        val hace7 = EstadoEngagement(enfriamientos = mapOf(TipoSugerencia.BAJAR_LIMITE to HOY.minusDays(7)))
        assertEquals(TipoSugerencia.BAJAR_LIMITE, MotorSugerencias.sugerir(entrada(semana, estado = hace7))?.tipo)
    }
}

private class GruposFake : ConfiguracionGrupoAppsRepository {
    val configuraciones = mutableMapOf<String, ConfiguracionGrupoApps>()
    override suspend fun obtenerConfiguracion(grupoId: String) = configuraciones[grupoId]
    override suspend fun obtenerTodas() = configuraciones.toMap()
    override suspend fun guardar(configuracion: ConfiguracionGrupoApps, grupoId: String) { configuraciones[grupoId] = configuracion }
    override suspend fun eliminar(grupoId: String) { configuraciones.remove(grupoId) }
}

class GestionarSugerenciasTest {
    private val distraccion = TipoGrupoApps.DISTRACCION.clave
    private val reloj = reloj(HOY, 12)
    private val estado = EstadoEngagementFake()
    private val grupos = GruposFake().apply {
        configuraciones[distraccion] = ConfiguracionGrupoApps(TipoGrupoApps.DISTRACCION, tiempoMaximoDiario = 120 * 60L)
    }
    private val sueno = SuenoFake(ConfiguracionHabitoSueno(horaInicioDia = 7 * 60, horaFinDia = 23 * 60, colchonUso = 30))
    private val notificaciones = NotificacionesFake()
    private val avisos = ProgramarAvisosHabitosUseCase(estado, MisionRepositoryCatalogo(), notificaciones, reloj)
    private val useCase = GestionarSugerenciasUseCase(HistorialHabitosFake(), estado, grupos, sueno, avisos, reloj)

    private val limite get() = grupos.configuraciones[distraccion]?.tiempoMaximoDiario

    @Test
    fun `iOS - aceptar bajar cambia el limite y entrega el sobre`() = runTest {
        val resultado = useCase.aceptar(Sugerencia(TipoSugerencia.BAJAR_LIMITE, nuevoLimiteMinutos = 105, otorgaSobre = true))
        assertEquals(ResultadoSugerencia.Sobre(Rareza.RARO), resultado)
        assertEquals(105 * 60L, limite)
        assertEquals(105, estado.estado.limiteMinimoHistoricoMinutos)
        assertEquals(120, estado.estado.limiteReferenciaMinutos)
        assertNull(useCase.sugerenciaDeHoy()) // ya respondió hoy
    }

    @Test
    fun `iOS - rechazar no cambia nada y no reaparece hoy`() = runTest {
        useCase.rechazar(Sugerencia(TipoSugerencia.SUBIR_LIMITE, nuevoLimiteMinutos = 135))
        assertEquals(120 * 60L, limite)
        assertNotNull(estado.estado.enfriamientos[TipoSugerencia.SUBIR_LIMITE])
        assertNull(useCase.sugerenciaDeHoy())
    }

    @Test
    fun `iOS - adelantar el sueno mueve 30 min la hora de dormir`() = runTest {
        useCase.aceptar(Sugerencia(TipoSugerencia.ADELANTAR_SUENO))
        assertEquals(22 * 60 + 30, sueno.configuracion?.horaFinDia)
    }

    @Test
    fun `iOS - la hora dificil avisa diez minutos antes con enlace de bono`() = runTest {
        useCase.aceptar(Sugerencia(TipoSugerencia.HORA_DIFICIL, hora = 22))

        val id = ProgramarAvisosHabitosUseCase.idHoraDificil(HOY)
        val aviso = notificaciones.programadas[id]!!
        assertEquals(LocalDateTime.of(HOY, LocalTime.of(21, 50)), LocalDateTime.ofInstant(aviso, reloj.zone))
        assertTrue(notificaciones.enlaces[id]!!.endsWith("?origen=horaDificil"))
        assertEquals(22, useCase.horaDificilActiva())
        // Android programa los días que vienen (FinDeDiaWorker los renueva).
        assertNotNull(notificaciones.programadas[ProgramarAvisosHabitosUseCase.idHoraDificil(HOY.plusDays(6))])

        useCase.desactivarHoraDificil()
        assertTrue(notificaciones.programadas.keys.none { it.startsWith("habitos.horaDificil") })
        assertNull(useCase.horaDificilActiva())
    }
}

class RecompensasHabitosTest {
    private val reloj = reloj(HOY, 12)

    @Test
    fun `iOS - el bono de hora dificil da 50 por ciento una vez y solo en esa mision`() = runTest {
        val estado = EstadoEngagementFake()
        val bono = BonoHoraDificilUseCase(estado, reloj)
        val catalogo = MisionRepositoryCatalogo().obtenerMisiones()
        val mision = catalogo.first { it.tipoMision == TipoMision.TIEMPO }
        val otra = catalogo.first { it.tipoMision == TipoMision.ACCIONES }
        val recompensa = RecompensaMision(puntosPoder = 10, monedas = 30)

        bono.activar(mision.id)
        assertNull(estado.estado.bonoHoraDificil) // sin aviso de hora difícil activo no hay bono
        estado.estado = estado.estado.copy(horaDificil = 22)
        bono.activar(mision.id)
        assertEquals(30, bono.aplicar(recompensa, otra).monedas)
        assertEquals(45, bono.aplicar(recompensa, mision).monedas)
        assertEquals(30, bono.aplicar(recompensa, mision).monedas)
    }

    @Test
    fun `iOS - resistir paga 150 monedas una vez al dia y avisa una vez`() = runTest {
        val perfiles = PerfilesFake()
        val historial = HistorialHabitosFake()
        val useCase = RegistrarResistenciaUseCase(perfiles, historial, EstadoEngagementFake(), reloj)

        assertTrue(useCase.premiar())
        assertFalse(useCase.premiar())
        assertEquals(150, perfiles.actual.monedas)
        assertEquals(1, historial.app[HOY]?.resistencias)
        assertTrue(useCase.tomarAvisoPendiente())
        assertFalse(useCase.tomarAvisoPendiente())
    }

    @Test
    fun `iOS - las misiones que siempre se abandonan salen menos`() {
        val app = HabitosAppDia(
            misionesRendidas = mapOf(DivisionMision.EJERCICIO.clave to 3, DivisionMision.PROGRESO_PERSONAL.clave to 1), // < 3 intentos: no aprende
            misionesCompletadas = mapOf(DivisionMision.BIENESTAR_MENTAL.clave to 3),
        )
        val factores = MotorDeMisiones.factorExitoPorDivision(listOf(ResumenDiarioHabitos(HOY, app = app)))

        assertEquals(0.5, factores[DivisionMision.EJERCICIO]!!, 1e-9)
        assertEquals(1.2, factores[DivisionMision.BIENESTAR_MENTAL]!!, 1e-9)
        assertNull(factores[DivisionMision.PROGRESO_PERSONAL])
        assertTrue(MotorDeMisiones.factorExitoPorDivision(emptyList()).isEmpty())
    }

    @Test
    fun `sin historial los pesos quedan como antes`() {
        val perfil = perfilBase()
        assertEquals(MotorDeMisiones.calcularPesos(perfil), MotorDeMisiones.calcularPesos(perfil, historial = emptyList()))
    }

    @Test
    fun `iOS - el resumen compara con la semana anterior y se muestra una vez`() = runTest {
        // Martes 27/10/2026: el último domingo es el 25.
        val domingo = LocalDate.of(2026, 10, 25)
        val sabado = domingo.minusDays(1)
        val historial = HistorialHabitosFake()
        // El domingo trae uso altísimo: no cuenta, porque cuando se muestra el resumen aún no termina.
        historial.monitor[domingo] = HabitosMonitorDia(segundosUso = 600 * 60L)
        for (atras in 0L until 14L) {
            // Semana actual: 60 min/día, 1 día en el límite. Semana anterior: 90 min/día.
            historial.monitor[sabado.minusDays(atras)] = HabitosMonitorDia(segundosUso = (if (atras < 7) 60 else 90) * 60L, limiteAlcanzado = atras == 2L)
        }
        val useCase = ResumenSemanalUseCase(historial, EstadoEngagementFake(), reloj(HOY, 9))

        val resumen = useCase.resumenPendiente(diasRacha = 4)!!
        assertEquals(domingo, resumen.domingo)
        assertEquals(420, resumen.minutosUso)
        assertEquals(210, resumen.minutosRecuperados)
        assertEquals(6, resumen.diasSinLimite)

        useCase.marcarMostrado(resumen)
        assertNull(useCase.resumenPendiente(diasRacha = 4))
    }

    @Test
    fun `el resumen el mismo domingo ya sale y con menos de 3 dias no`() = runTest {
        val domingo = LocalDate.of(2026, 10, 25)
        val historial = HistorialHabitosFake()
        historial.monitor[domingo.minusDays(1)] = HabitosMonitorDia(segundosUso = 60)
        historial.monitor[domingo.minusDays(2)] = HabitosMonitorDia(segundosUso = 60)
        val useCase = ResumenSemanalUseCase(historial, EstadoEngagementFake(), reloj(domingo, 8))
        assertNull(useCase.resumenPendiente(0))
        historial.app[domingo.minusDays(3)] = HabitosAppDia(abrioApp = true)
        assertEquals(domingo, useCase.resumenPendiente(0)?.domingo)
    }
}

class HistorialHabitosTest {
    @Test
    fun `iOS - rendirse registra el abandono por division y tracking no cuenta`() = runTest {
        val historial = HistorialHabitosFake()
        val useCase = RegistrarAbandonoMisionUseCase(historial, reloj(HOY))
        val catalogo = MisionRepositoryCatalogo().obtenerMisiones()
        val acciones = catalogo.first { it.tipoMision == TipoMision.ACCIONES }

        useCase(acciones)
        useCase(acciones)
        useCase(catalogo.first { it.tipoMision == TipoMision.TRACKING })

        assertEquals(2, historial.app[HOY]?.misionesRendidas?.get(HabitosAppDia.clave(acciones)))
        assertEquals(2, historial.app[HOY]?.misionesRendidas?.values?.sum())
    }

    @Test
    fun `iOS - comprar tiempo extra queda en el historial y de madrugada cuenta en la noche anterior`() = runTest {
        val perfiles = PerfilesFake(perfilBase().copy(monedas = 1_000))
        val historial = HistorialHabitosFake()
        ComprarItemTiendaUseCase(perfiles, HistoricoFake(), TiempoExtraFake(), historial, EstadoEngagementFake(), SuenoFake(), reloj(HOY, 23)).comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
        ComprarItemTiendaUseCase(perfiles, HistoricoFake(), TiempoExtraFake(bloqueo = BloqueoTiempoExtra("distraccion", esHorarioSueno = true)), historial, EstadoEngagementFake(), SuenoFake(), reloj(HOY.plusDays(1), 1))
            .comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])

        assertEquals(2, historial.app[HOY]?.comprasTiempoExtra)
        assertEquals(1, historial.app[HOY]?.comprasEnSueno)
        assertNull(historial.app[HOY.plusDays(1)])
    }

    @Test
    fun `una compra fallida no queda en el historial`() = runTest {
        val historial = HistorialHabitosFake()
        runCatching {
            ComprarItemTiendaUseCase(PerfilesFake(), HistoricoFake(), TiempoExtraFake(), historial, EstadoEngagementFake(), SuenoFake(), reloj(HOY)).comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
        }
        assertTrue(historial.app.isEmpty())
    }

    @Test
    fun `Android - el uso cuenta la hora una vez por cuarto de hora`() {
        var dia = HabitosMonitorDia()
        dia = dia.conUso(60, LocalTime.of(22, 1))
        dia = dia.conUso(120, LocalTime.of(22, 10)) // mismo cuarto
        dia = dia.conUso(180, LocalTime.of(22, 16))
        dia = dia.conUso(180, LocalTime.of(22, 50)) // no creció: no cuenta
        dia = dia.conUso(240, LocalTime.of(23, 0))
        assertEquals(240L, dia.segundosUso)
        assertEquals(2, dia.avisosPorHora[22])
        assertEquals(1, dia.avisosPorHora[23])
    }

    @Test
    fun `Android - el aviso del resumen semanal sale el domingo a las 19`() = runTest {
        val notificaciones = NotificacionesFake()
        // Martes: el próximo domingo es el 1/11.
        ProgramarAvisosHabitosUseCase(EstadoEngagementFake(), MisionRepositoryCatalogo(), notificaciones, reloj(HOY))()
        val domingo = LocalDate.of(2026, 11, 1)
        val aviso = notificaciones.programadas[ProgramarAvisosHabitosUseCase.idResumenSemanal(domingo)]!!
        assertEquals(LocalDateTime.of(domingo, LocalTime.of(19, 0)), LocalDateTime.ofInstant(aviso, ZONA))
        assertTrue(notificaciones.programadas.keys.none { it.startsWith("habitos.horaDificil") })
    }

    @Test
    fun `iOS - completar registra la mision del dia y la de la hora dificil paga el bono`() = runTest {
        val historial = HistorialHabitosFake()
        val estado = EstadoEngagementFake().apply { estado = EstadoEngagement(horaDificil = 22) }
        val reloj = reloj(HOY, 21, 55)
        val perfiles = PerfilesFake()
        val misiones = MisionRepositoryCatalogo()
        val mision = misiones.obtenerMisionesDiarias().first { it.tipoMision == TipoMision.TIEMPO && (it.recompensa.monedas ?: 0) > 0 }
        BonoHoraDificilUseCase(estado, reloj).activar(mision.id)
        val completar = com.rudoestudio.tiempofuera.domain.misiones.CompletarMisionUseCase(
            perfiles, ProgresoDiarioFake(), ProgresoLigasFake(),
            com.rudoestudio.tiempofuera.domain.perfil.ActivarRachaUseCase(HistoricoFake(), perfiles, NotificacionesFake(), reloj),
            com.rudoestudio.tiempofuera.domain.misiones.MisionesEventos(), EsperasFake(),
            com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase(ProgresoLigasFake(), ExpDiariaFake(), reloj),
            carteleraDePrueba(perfiles, reloj), JugadasFake(),
            historial, BonoHoraDificilUseCase(estado, reloj), reloj,
        )

        val resultado = completar(mision, 1)

        assertEquals(Math.round(mision.recompensa.monedas!! * 1.5).toInt(), resultado.recompensaOtorgada.monedas)
        assertEquals(1, historial.app[HOY]?.misionesCompletadas?.get(HabitosAppDia.clave(mision)))
    }
}
