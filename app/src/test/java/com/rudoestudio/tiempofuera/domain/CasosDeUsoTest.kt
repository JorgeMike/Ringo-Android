package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.perfil.OfertaReparacionRacha
import com.rudoestudio.tiempofuera.domain.perfil.RepararRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.RachaReparable
import com.rudoestudio.tiempofuera.domain.perfil.EventoRacha
import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import com.rudoestudio.tiempofuera.domain.misiones.esperaTrasCompletar
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.misiones.MisionEnEspera
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LUCHADORES
import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.ligas.EvaluadorProgresoLiga
import com.rudoestudio.tiempofuera.domain.ligas.Liga
import com.rudoestudio.tiempofuera.domain.ligas.NivelLiga
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import com.rudoestudio.tiempofuera.domain.ligas.RecolectarRecompensaLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.ligas.TipoNivel
import com.rudoestudio.tiempofuera.domain.luchadores.ErrorSubidaNivel
import com.rudoestudio.tiempofuera.domain.luchadores.IncrementoNivelDuplicado
import com.rudoestudio.tiempofuera.domain.luchadores.NivelPoderCalculator
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.luchadores.RecolectarLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.SorteoLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.SubirDeNivelLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.misiones.CompletarMisionUseCase
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEventos
import com.rudoestudio.tiempofuera.domain.misiones.MotorDeMisiones
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMisionesUseCase
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilOnboardingExistente
import com.rudoestudio.tiempofuera.domain.perfil.ActivarRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRacha
import com.rudoestudio.tiempofuera.domain.perfil.ProcesarFinDeDiaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.ProgramarRecordatoriosRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import com.rudoestudio.tiempofuera.domain.perfil.PropositoUsuario
import com.rudoestudio.tiempofuera.domain.perfil.RecordatorioRacha
import com.rudoestudio.tiempofuera.domain.perfil.SembrarPerfilLocalUseCase
import com.rudoestudio.tiempofuera.domain.habitos.SincronizarHabitosUseCase
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.sincronizacion.ProgresoLocal
import com.rudoestudio.tiempofuera.domain.tienda.CatalogoTienda
import com.rudoestudio.tiempofuera.domain.tienda.ComprarItemTiendaUseCase
import com.rudoestudio.tiempofuera.domain.tienda.ErrorTienda
import com.rudoestudio.tiempofuera.domain.tienda.ResultadoCompraTiempoExtra
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import kotlin.random.Random

/**
 * Casos de uso de M2. Los que dicen "iOS:" son copia de un test de Ringo-iOSTests
 * (SistemaRachaUseCaseTests, ProcesarFinDeDiaUseCaseTests, RecompensasAcumuladasTests).
 */
class CasosDeUsoTest {
    private val hoy = LocalDate.of(2026, 11, 13)
    private val perfiles = PerfilesFake()
    private val historico = HistoricoFake()
    private val notificaciones = NotificacionesFake()
    private val api = ApiFake()
    private val luchadores = LuchadoresFake()
    private val progresoLigas = ProgresoLigasFake()
    private val progresoDiario = ProgresoDiarioFake()
    private val misionesDiarias = MisionesDiariasFake()
    private val esperas = EsperasFake()
    private val expDiaria = ExpDiariaFake()
    private val historialHabitos = HistorialHabitosFake()
    private val estadoEngagement = EstadoEngagementFake()
    private val calculador = NivelPoderCalculator()

    private fun activarRacha() = ActivarRachaUseCase(historico, perfiles, notificaciones, reloj(hoy))

    private val eventosRacha = EventosRachaFake()

    private fun finDeDia(sueno: SuenoFake = SuenoFake()) = ProcesarFinDeDiaUseCase(perfiles, historico, api, sueno, eventosRacha, reloj(hoy))

    private fun instante(hora: Int, minuto: Int = 0) = reloj(hoy, hora, minuto).instant()

    private fun recordatorios(hora: Int) = ProgramarRecordatoriosRachaUseCase(historico, notificaciones, perfiles, SuenoFake(), reloj(hoy, hora))

    @Test
    fun `iOS 1_2 - los avisos de racha cubren la semana a la hora de dormir`() = runTest {
        // Sin racha: "hoy arranca" (21:00, 2 h antes de las 23:00) y la última llamada (22:30); la mañana no aplica.
        recordatorios(hora = 15)()
        assertEquals(7 * 2, notificaciones.programadas.size)
        assertEquals(instante(21), notificaciones.programadas[RecordatorioRacha.identificador(hoy, RecordatorioRacha.Tipo.PELIGRO)])
        assertEquals(instante(22, 30), notificaciones.programadas[RecordatorioRacha.identificador(hoy, RecordatorioRacha.Tipo.ULTIMA_LLAMADA)])
        // Volver a programar no duplica.
        recordatorios(hora = 15)()
        assertEquals(14, notificaciones.programadas.size)

        // Con racha viva también avisa a la mañana siguiente (7:30, media hora después de despertar).
        perfiles.actual = perfiles.actual.copy(diasRacha = 5, lastActivityDate = instante(9).minusSeconds(86_400))
        recordatorios(hora = 15)()
        assertEquals(7 * 3, notificaciones.programadas.size)
        assertEquals(
            reloj(hoy.plusDays(1), 7, 30).instant(),
            notificaciones.programadas[RecordatorioRacha.identificador(hoy, RecordatorioRacha.Tipo.MANANA)],
        )
    }

    @Test
    fun `con la racha activada hoy no hay avisos hoy, pero un dia protegido si`() = runTest {
        val peligroHoy = RecordatorioRacha.identificador(hoy, RecordatorioRacha.Tipo.PELIGRO)
        historico.guardarRegistro(HistoricoRacha.protegido(hoy))
        recordatorios(hora = 8)()
        assertTrue(peligroHoy in notificaciones.programadas)

        historico.guardarRegistro(HistoricoRacha.completado(hoy))
        recordatorios(hora = 8)()
        assertTrue(RecordatorioRacha.identificadores(hoy).none { it in notificaciones.programadas })
        assertTrue(RecordatorioRacha.identificador(hoy.plusDays(1), RecordatorioRacha.Tipo.PELIGRO) in notificaciones.programadas)
    }

    @Test
    fun `iOS 1_2 - textos de los avisos con el numero real de dias`() {
        assertEquals("Tu racha de 12 días está contra las cuerdas 🥊", RecordatorioRacha.texto(RecordatorioRacha.Tipo.PELIGRO, 12, 0)!!.titulo)
        assertEquals("Hoy arranca tu racha 🔥", RecordatorioRacha.texto(RecordatorioRacha.Tipo.PELIGRO, 0, 0)!!.titulo)
        assertEquals("💔 Perdiste tu racha de 1 día", RecordatorioRacha.texto(RecordatorioRacha.Tipo.MANANA, 1, 0)!!.titulo)
        assertEquals(
            "Ayer no entrenaste, pero tu racha de 3 días sigue viva. Ya no te quedan protectores.",
            RecordatorioRacha.texto(RecordatorioRacha.Tipo.MANANA, 3, 1)!!.cuerpo,
        )
        assertNull(RecordatorioRacha.texto(RecordatorioRacha.Tipo.MANANA, 0, 2))
    }

    @Test
    fun `iOS 1_2 - estado de la racha y su peligro`() {
        assertEquals(21 * 60, EstadoRacha.inicioPeligro(23 * 60))
        assertEquals(22 * 60, EstadoRacha.inicioPeligro(1 * 60)) // duerme pasada la medianoche: a más tardar 22:00
        val peligro = EstadoRacha.inicioPeligro(23 * 60)
        assertEquals(EstadoRacha.ACTIVA, EstadoRacha.calcular(hoy, peligro, hoy.atTime(22, 0)))
        assertEquals(EstadoRacha.PENDIENTE, EstadoRacha.calcular(hoy.minusDays(1), peligro, hoy.atTime(20, 59)))
        assertEquals(EstadoRacha.EN_PELIGRO, EstadoRacha.calcular(null, peligro, hoy.atTime(21, 0)))
    }

    @Test
    fun `iOS 1_2 - perder la racha deja el evento y la oferta de reparacion`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 6, protectoresRacha = 0)
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(3)))
        finDeDia()(instante(9))
        assertEquals(EventoRacha.Perdida(6), eventosRacha.evento)
        assertEquals(RachaReparable(6, hoy.minusDays(2), hoy.minusDays(1), hoy), eventosRacha.reparable)
    }

    @Test
    fun `iOS 1_2 - un protector que salva la racha deja el evento salvada`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 6, protectoresRacha = 2)
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(2)))
        finDeDia()(instante(9))
        assertEquals(EventoRacha.Salvada(dias = 6, protectoresUsados = 1, protectoresRestantes = 1), eventosRacha.evento)
        assertNull(eventosRacha.reparable)
    }

    @Test
    fun `iOS 1_2 - reparar la racha cuesta 50 por dia y solo vale hoy`() = runTest {
        val reparar = RepararRachaUseCase(eventosRacha, historico, perfiles)
        assertEquals(200, RepararRachaUseCase.precio(2))
        assertEquals(1_500, RepararRachaUseCase.precio(90))
        perfiles.actual = perfiles.actual.copy(diasRacha = 0, monedas = 500)
        eventosRacha.reparable = RachaReparable(6, hoy.minusDays(2), hoy.minusDays(1), hoy)

        assertEquals(OfertaReparacionRacha(6, 300, 500), reparar.oferta(hoy))
        assertEquals(6, reparar.reparar(hoy.atTime(9, 0), ZONA))
        assertEquals(200, perfiles.actual.monedas)
        assertEquals(6, perfiles.actual.diasRacha)
        assertTrue(historico.obtenerRegistro(hoy.minusDays(2))!!.usoProtectorRacha)
        assertTrue(historico.obtenerRegistro(hoy.minusDays(1))!!.usoProtectorRacha)
        assertNull(reparar.oferta(hoy)) // ya se usó

        // Al día siguiente la oferta vence sola.
        eventosRacha.reparable = RachaReparable(4, hoy.minusDays(2), hoy.minusDays(1), hoy)
        assertNull(reparar.oferta(hoy.plusDays(1)))
        assertNull(eventosRacha.reparable)
    }

    // region Racha

    @Test
    fun `iOS - activar la racha cancela los recordatorios del dia`() = runTest {
        activarRacha()()
        assertEquals(RecordatorioRacha.identificadores(hoy).toSet(), notificaciones.canceladas.toSet())
    }

    @Test
    fun `iOS - una mision despues de perder la racha empieza en un dia`() = runTest {
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(1)))
        val resultado = activarRacha()()
        assertTrue(resultado.activada)
        assertEquals(1, resultado.diasDeRacha)
        assertEquals(1, perfiles.actual.diasRacha)
    }

    @Test
    fun `iOS - una mision despues de usar un protector activa la racha del dia`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 1)
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(1)))
        historico.guardarRegistro(HistoricoRacha.protegido(hoy))
        val resultado = activarRacha()()
        assertTrue(resultado.activada)
        assertEquals(2, resultado.diasDeRacha)
        assertEquals(false, historico.obtenerRegistro(hoy)?.usoProtectorRacha)
    }

    @Test
    fun `iOS - completar otra mision no restaura la racha perdida ese mismo dia`() = runTest {
        historico.guardarRegistro(HistoricoRacha.completado(hoy))
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(1)))
        val resultado = activarRacha()()
        assertFalse(resultado.activada)
        assertEquals(0, resultado.diasDeRacha)
    }

    @Test
    fun `iOS - al sembrar un perfil se descarta la racha remota vencida`() = runTest {
        api.perfilRemoto = PerfilOnboardingExistente(
            puntosPoder = 0, monedas = 0, diasRacha = 5, protectoresRacha = 1,
            lastActivityDate = reloj(hoy.minusDays(30)).instant(), luchadorEquipadoId = 0,
            proposito = PropositoUsuario.DEJAR_CELULAR, personalidadId = TipoPersonalidad.DIPLOMATICO,
            divisionesSeleccionadas = emptySet(), tiempoInicial = 0, horaInicioDia = 0, horaFinDia = 0, colchonUso = 0,
            luchadores = emptyList(), ligas = emptyList(),
        )
        val habitos = SincronizarHabitosUseCase(HistorialHabitosFake(), HabitosApiFake(), EstadoEngagementFake(), reloj(hoy))
        SembrarPerfilLocalUseCase(api, perfiles, luchadores, progresoLigas, habitos, reloj(hoy))("racha@example.com")
        assertEquals(0, perfiles.actual.diasRacha)
        assertEquals(1, perfiles.actual.protectoresRacha)
        assertEquals("racha@example.com", perfiles.actual.email)
    }

    // endregion

    // region Fin de día

    @Test
    fun `iOS - un fallo de red permite reintentar el guardado`() = runTest {
        api.falla = IOException("sin internet")
        try {
            finDeDia()(instante(23, 30))
            fail("El error de red debe salir para poder reintentar")
        } catch (e: IOException) {
            // esperado
        }
        api.falla = null
        finDeDia()(instante(23, 30))
        assertEquals(1, api.progresosGuardados.size)
    }

    @Test
    fun `iOS - abrir antes del cierre no impide guardar despues`() = runTest {
        finDeDia()(instante(10))
        assertTrue(api.progresosGuardados.isEmpty())
        finDeDia()(instante(23, 30))
        assertEquals(1, api.progresosGuardados.size)
    }

    @Test
    fun `iOS - la racha vuelve a cero si no se activo ayer y no hay protectores`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 5, protectoresRacha = 0, lastActivityDate = reloj(hoy.minusDays(2)).instant())
        assertEquals(0, finDeDia()(instante(12)).diasRacha)
    }

    @Test
    fun `iOS - se usa un protector si no se activo la racha ayer`() = runTest {
        val anteayer = hoy.minusDays(2)
        perfiles.actual = perfiles.actual.copy(diasRacha = 4, protectoresRacha = 1, lastActivityDate = reloj(anteayer).instant())
        historico.guardarRegistro(HistoricoRacha.completado(anteayer))
        val perfil = finDeDia()(instante(12))
        assertEquals(4, perfil.diasRacha)
        assertEquals(0, perfil.protectoresRacha)
    }

    @Test
    fun `iOS - dias perdidos en una ausencia larga agotan los protectores y rompen la racha`() = runTest {
        val ultimoDia = hoy.minusDays(5)
        perfiles.actual = perfiles.actual.copy(diasRacha = 5, protectoresRacha = 2, lastActivityDate = reloj(ultimoDia).instant())
        historico.guardarRegistro(HistoricoRacha.completado(ultimoDia))
        val perfil = finDeDia()(instante(12))
        assertEquals(0, perfil.diasRacha)
        assertEquals(0, perfil.protectoresRacha)
        assertEquals(true, historico.obtenerRegistro(hoy.minusDays(4))?.usoProtectorRacha)
        assertEquals(true, historico.obtenerRegistro(hoy.minusDays(3))?.usoProtectorRacha)
        assertNull(historico.obtenerRegistro(hoy.minusDays(2)))
    }

    @Test
    fun `iOS - guarda en el API solo despues de la hora de fin del dia`() = runTest {
        val sueno = SuenoFake(ConfiguracionHabitoSueno(horaInicioDia = 7 * 60, horaFinDia = 23 * 60, colchonUso = 30))
        finDeDia(sueno)(instante(14))
        assertTrue(api.progresosGuardados.isEmpty())
        finDeDia(sueno)(instante(23, 15))
        assertEquals(1, api.progresosGuardados.size)
    }

    // endregion

    // region Tienda

    @Test
    fun `iOS - comprar tiempo extra consume el protector y registra el dia como protegido`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 1, monedas = 100)
        val tiempoExtra = TiempoExtraFake()
        val resultado = ComprarItemTiendaUseCase(perfiles, historico, tiempoExtra, historialHabitos, EstadoEngagementFake(), SuenoFake(), reloj(hoy)).comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
        assertEquals(ResultadoCompraTiempoExtra.PROTECTOR_CONSUMIDO, resultado)
        assertEquals(0, perfiles.actual.protectoresRacha)
        assertEquals(7, perfiles.actual.diasRacha)
        assertEquals(40, perfiles.actual.monedas) // 15 min cuestan 60
        assertEquals(true, historico.obtenerRegistro(hoy)?.usoProtectorRacha)
        assertEquals(listOf("distraccion" to 900), tiempoExtra.otorgados)
    }

    @Test
    fun `iOS - comprar tiempo extra sin protector rompe la racha aunque no se haya activado hoy`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 0, monedas = 100)
        val resultado = ComprarItemTiendaUseCase(perfiles, historico, TiempoExtraFake(), historialHabitos, EstadoEngagementFake(), SuenoFake(), reloj(hoy)).comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
        assertEquals(ResultadoCompraTiempoExtra.RACHA_PERDIDA, resultado)
        assertEquals(0, perfiles.actual.diasRacha)
        assertNull(historico.obtenerRegistro(hoy))
    }

    @Test
    fun `sin monedas o con tiempo extra activo no se compra nada`() = runTest {
        perfiles.actual = perfiles.actual.copy(monedas = 10)
        val tienda = ComprarItemTiendaUseCase(perfiles, historico, TiempoExtraFake(activo = true), historialHabitos, EstadoEngagementFake(), SuenoFake(), reloj(hoy))
        try {
            tienda.comprarPinata(9955)
            fail()
        } catch (e: ErrorTienda.MonedasInsuficientes) {
            // esperado
        }
        try {
            tienda.comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
            fail()
        } catch (e: ErrorTienda.TiempoExtraYaActivo) {
            // esperado
        }
        assertEquals(10, perfiles.actual.monedas)
    }

    // endregion

    // region Misiones

    private fun obtenerMisiones() =
        ObtenerMisionesUseCase(MisionRepositoryCatalogo(), progresoDiario, misionesDiarias, perfiles, historialHabitos, reloj(hoy), Random(7))

    private fun completarMision(hora: Int = 12, minuto: Int = 0) = CompletarMisionUseCase(
        perfiles, progresoDiario, progresoLigas, MisionRepositoryCatalogo(), misionesDiarias, activarRacha(), MisionesEventos(), esperas, expDiaria,
        historialHabitos, com.rudoestudio.tiempofuera.domain.habitos.BonoHoraDificilUseCase(estadoEngagement, reloj(hoy, hora, minuto)),
        reloj(hoy, hora, minuto), Random(7),
    )

    @Test
    fun `iOS 1_2 - cada 7 dias de racha se gana un protector, con tope`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 6, protectoresRacha = 0, lastActivityDate = reloj(hoy.minusDays(1)).instant())
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(1)))
        val resultado = activarRacha()()
        assertEquals(7, resultado.diasDeRacha)
        assertTrue(resultado.protectorGanado)
        assertEquals(1, perfiles.actual.protectoresRacha)
    }

    @Test
    fun `iOS 1_2 - con el tope de protectores no se gana otro`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 13, protectoresRacha = 3, lastActivityDate = reloj(hoy.minusDays(1)).instant())
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(1)))
        val resultado = activarRacha()()
        assertEquals(14, resultado.diasDeRacha)
        assertFalse(resultado.protectorGanado)
        assertEquals(3, perfiles.actual.protectoresRacha)
    }

    @Test
    fun `iOS 1_2 - la experiencia de liga baja conforme se acumula en el dia`() = runTest {
        val entrenamiento = MisionRepositoryCatalogo().obtenerPorId(403)!! // liga 4, 135 EXP por 45 min
        val primera = completarMision(10, 0)(entrenamiento, unidades = 1)
        assertEquals(72, primera.recompensaOtorgada.exp) // 45 + 45·0.5 + 45·0.1
        assertEquals(72.0, progresoLigas.obtenerProgreso(4)!!.totalExp, 0.0)
        assertEquals(135.0, expDiaria.ganado(4, hoy), 0.0) // el día guarda lo bruto
        val segunda = completarMision(11, 0)(entrenamiento, unidades = 1)
        assertEquals(14, segunda.recompensaOtorgada.exp) // 135·0.1 = 13.5: todo en el tramo del 10 %
        assertEquals(85.5, progresoLigas.obtenerProgreso(4)!!.totalExp, 0.0)
    }

    @Test
    fun `iOS - las misiones rapidas de liga esperan una hora antes de volver a pagar`() = runTest {
        val foto = MisionRepositoryCatalogo().obtenerPorId(203)!! // liga 2, foto: espera de 1 h
        completarMision(12, 0)(foto, unidades = 1)
        try {
            completarMision(12, 40)(foto, unidades = 1)
            fail()
        } catch (e: MisionEnEspera) {
            assertEquals("Esta misión vuelve a estar disponible en 20 min.", e.message)
        }
        // La primera del día da el mínimo (15); la segunda no pagó.
        assertEquals(15.0, progresoLigas.obtenerProgreso(2)!!.totalExp, 0.0)
        completarMision(13, 0)(foto, unidades = 1)
        assertEquals(24.0, progresoLigas.obtenerProgreso(2)!!.totalExp, 0.0)
    }

    @Test
    fun `las misiones por tiempo y las diarias no tienen espera`() = runTest {
        val catalogo = MisionRepositoryCatalogo()
        val lectura = catalogo.obtenerPorId(101)!! // liga, temporizador
        assertNull(lectura.esperaTrasCompletar)
        assertNull(catalogo.obtenerMisionesDiarias().first { it.tipoMision == TipoMision.ACCIONES }.esperaTrasCompletar)
        completarMision(12, 0)(lectura, unidades = 1)
        completarMision(12, 1)(lectura, unidades = 1)
        assertEquals(30.0, progresoLigas.obtenerProgreso(1)!!.totalExp, 0.0)
        assertTrue(esperas.ultimas.isEmpty())
    }

    @Test
    fun `iOS - la experiencia acumulada se guarda en la liga`() = runTest {
        val lagartijas = MisionRepositoryCatalogo().obtenerPorId(402)!! // liga 4, 5 de exp por serie de 5 lagartijas
        val resultado = completarMision()(lagartijas, unidades = 7)
        assertEquals(35, resultado.recompensaOtorgada.exp)
        assertEquals(35.0, progresoLigas.obtenerProgreso(4)!!.totalExp, 0.0)
        assertNull(resultado.misionReemplazo)
    }

    @Test
    fun `las misiones del dia no cambian al volver a pedirlas`() = runTest {
        val primeras = obtenerMisiones()()
        assertEquals(ObtenerMisionesUseCase.CANTIDAD_MISIONES_VARIABLES, primeras.size)
        assertTrue(MotorDeMisiones.cumpleLimiteDeDivision(primeras))
        progresoDiario.guardarProgreso(ProgresoDiario(hoy, listOf(primeras[0].id)))
        val otraVez = obtenerMisiones()()
        assertEquals(primeras.map { it.id }.toSet(), otraVez.map { it.id }.toSet())
        assertTrue(otraVez.first { it.id == primeras[0].id }.completada)
    }

    @Test
    fun `completar una mision diaria paga, activa la racha y la sustituye en su lugar`() = runTest {
        val delDia = obtenerMisiones()()
        val elegida = delDia[2]
        val resultado = completarMision()(elegida, unidades = 1)

        assertTrue(resultado.racha.activada)
        assertEquals(elegida.recompensa.monedas ?: 0, perfiles.actual.monedas)
        val reemplazo = resultado.misionReemplazo!!
        assertTrue(reemplazo.id !in delDia.map { it.id })
        val asignadas = misionesDiarias.obtenerMisionesAsignadas(hoy)!!
        assertEquals(delDia.map { it.id }.indexOf(elegida.id), asignadas.indexOf(reemplazo.id))
        assertEquals(listOf(elegida.id), progresoDiario.obtenerProgreso(hoy)!!.misiones)
    }

    // endregion

    // region Luchadores

    @Test
    fun `recolectar por primera vez solo desbloquea, con los puntos de su nivel`() = runTest {
        val recolectar = RecolectarLuchadorUseCase(luchadores, api, calculador, backgroundScope)
        val resultado = recolectar(2) // Fénix, nivel 50
        assertFalse(resultado.esDuplicado)
        assertEquals(50, resultado.nivelNuevo)
        assertEquals(calculador.puntosRequeridos(50), luchadores.obtenerPorId(2)!!.puntosPoder)
        runCurrent() // el envío al API corre en el alcance de fondo
        assertEquals(listOf(2), api.luchadoresActualizados.map { it.id })
    }

    @Test
    fun `recolectar un repetido suma puntos y sube de nivel, aunque el API falle`() = runTest {
        api.falla = IOException("sin internet")
        val recolectar = RecolectarLuchadorUseCase(luchadores, api, calculador, backgroundScope)
        recolectar(1) // El Dummy, nivel 1
        val resultado = recolectar(1)
        assertTrue(resultado.esDuplicado)
        assertEquals(2, resultado.cantidadNueva)
        assertEquals(calculador.puntosRequeridos(IncrementoNivelDuplicado.incremento(Rareza.COMUN)), resultado.puntosPoderNuevo)
        assertEquals(2, resultado.nivelNuevo)
        assertEquals(2, luchadores.obtenerPorId(1)!!.nivel)
    }

    @Test
    fun `el primer sobre siempre trae a Ringo y los legendarios solo salen de sobres legendarios`() = runTest {
        val sorteo = SorteoLuchadorUseCase(luchadores, Random(3))
        assertEquals(0, sorteo(Rareza.EPICO).id)
        luchadores.recolectarLuchador(0, 1)
        repeat(20) { assertEquals(Rareza.COMUN, sorteo(Rareza.COMUN).rareza) }
        repeat(20) { assertEquals(Rareza.LEGENDARIO, sorteo(Rareza.LEGENDARIO).rareza) }
    }

    @Test
    fun `subir de nivel sin puntos suficientes no cambia nada`() = runTest {
        val dummy = luchadores.obtenerPorId(1)!!
        try {
            SubirDeNivelLuchadorUseCase(luchadores, calculador)(dummy, puntosPoderDisponibles = 1)
            fail()
        } catch (e: ErrorSubidaNivel.PuntosInsuficientes) {
            // esperado
        }
        assertEquals(dummy, luchadores.obtenerPorId(1))
        val resultado = SubirDeNivelLuchadorUseCase(luchadores, calculador)(dummy, puntosPoderDisponibles = 1000)
        assertEquals(2, resultado.nivelNuevo)
        assertEquals(calculador.costoParaSubirA(2), resultado.puntosGastados)
    }

    // endregion

    // region Ligas

    private val liga = Liga(1, "La llave del Saber", CATALOGO_LUCHADORES.first { it.id == 12 }, emptyList(), CATALOGO_LUCHADORES.take(3))

    @Test
    fun `una barrera sin vencer detiene el avance aunque sobre experiencia`() {
        val niveles = liga.niveles(Random(1))
        val progreso = ProgresoUsuarioLiga(1, totalExp = 1_000_000.0, nivelActualId = 1)
        val detenido = EvaluadorProgresoLiga.evaluarAvance(progreso, niveles)!!
        assertEquals(10, detenido.nivelActualId)
        assertNull(EvaluadorProgresoLiga.evaluarAvance(detenido, niveles))
        val vencida = EvaluadorProgresoLiga.evaluarAvance(detenido.copy(nivelesDesbloqueados = setOf(10)), niveles)!!
        assertEquals(25, vencida.nivelActualId)
    }

    @Test
    fun `cobrar un nivel da poder al luchador equipado, monedas y protector`() = runTest {
        luchadores.recolectarLuchador(1, 1)
        perfiles.actual = perfiles.actual.copy(luchadorSeleccionado = luchadores.obtenerPorId(1)!!)
        val nivel = NivelLiga(5, 0.0, TipoNivel.NORMAL, null, RecompensaNivel(puntosPoder = 100, monedas = 50, sobres = emptyList(), protectorRacha = true), false)

        val subida = RecolectarRecompensaLigaUseCase(perfiles, progresoLigas, luchadores, calculador, reloj(hoy))(1, nivel)!!

        assertEquals(calculador.nivelActual(100), subida.nivelNuevo)
        assertNotEquals(subida.nivelAnterior, subida.nivelNuevo)
        assertEquals(subida.nivelNuevo, luchadores.obtenerPorId(1)!!.nivel)
        assertEquals(50, perfiles.actual.monedas)
        assertEquals(1, perfiles.actual.protectoresRacha)
        assertTrue(5 in progresoLigas.obtenerProgreso(1)!!.nivelesDesbloqueados)
    }

    // endregion

    @Test
    fun `al sincronizar se manda la racha solo si sigue vigente`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 9, lastActivityDate = reloj(hoy.minusDays(3)).instant())
        assertEquals(0, ProgresoLocal(perfiles, luchadores, progresoLigas, reloj(hoy)).leer().progreso.diasRacha)
        perfiles.actual = perfiles.actual.copy(lastActivityDate = reloj(hoy.minusDays(1)).instant())
        assertEquals(9, ProgresoLocal(perfiles, luchadores, progresoLigas, reloj(hoy)).leer().progreso.diasRacha)
    }
}
