package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.ligas.LigaRepositoryCatalogo
import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.bloqueo.HitosUso
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.habitos.BalanceHabitosUseCase
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabitoRepository
import com.rudoestudio.tiempofuera.domain.habitos.PlanearHabitoUseCase
import com.rudoestudio.tiempofuera.domain.habitos.SalidaClaraUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.perfil.ActivarRachaUseCase
import com.rudoestudio.tiempofuera.domain.recompensas.EstadoRecompensas
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.recompensas.PantallaRecompensa
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt

// Señales de provecho (M15.10). Los casos son los de `SenalesProvechoTests` y
// `NotificacionSeguimientoTextoTests` de iOS.
class SenalesProvechoTest {
    private val hoy = LocalDate.of(2026, 11, 13)
    private val historial = HistorialHabitosFake()
    private val exp = ExpDiariaFake()
    private val estados = EstadoEngagementFake()
    private val ligas = LigaRepositoryCatalogo(LuchadoresFake(), MisionRepositoryCatalogo())

    /** `LigaSeedData.exp(minutos:)` de iOS: 2 EXP por minuto × esfuerzo activo (1.5). */
    private fun expDeMinutos(minutos: Int): Double = max((minutos * 2 * 1.5).roundToInt(), 1).toDouble()

    private fun dia(atras: Int, desde: LocalDate = hoy) = desde.minusDays(atras.toLong())

    // region T8 · Cuándo y dónde

    private class IntencionesEnMemoria : IntencionHabitoRepository {
        val planes = mutableMapOf<Int, IntencionHabito>()
        override suspend fun obtener(ligaId: Int) = planes[ligaId]
        override suspend fun todas() = planes.toMap()
        override suspend fun guardar(intencion: IntencionHabito, ligaId: Int) { planes[ligaId] = intencion }
    }

    @Test
    fun `iOS - el plan se guarda y avisa a la hora con su frase`() = runTest {
        val notificaciones = NotificacionesFake()
        val caso = PlanearHabitoUseCase(IntencionesEnMemoria(), ligas, notificaciones, reloj(hoy, hora = 12))
        val plan = IntencionHabito(IntencionHabito.Ancla.CENAR, 20 * 60 + 30)

        caso.guardar(plan, ligaId = 1)

        assertEquals(plan, caso.obtener(1))
        assertNull(caso.obtener(2))
        val id = PlanearHabitoUseCase.idAviso(1, hoy)
        val (titulo, cuerpo) = notificaciones.textos.getValue(id)
        assertEquals("Después de cenar, voy a leer 5 minutos.", cuerpo)
        assertEquals(ligas.obtenerLigas().first { it.id == 1 }.nombre, titulo)
        val hora = LocalDateTime.ofInstant(notificaciones.programadas.getValue(id), ZoneId.of("America/Mexico_City"))
        assertEquals(20, hora.hour)
        assertEquals(30, hora.minute)
        // Una semana por delante, que FinDeDiaWorker va renovando.
        assertTrue(PlanearHabitoUseCase.idAviso(1, hoy.plusDays(7)) in notificaciones.programadas)
    }

    @Test
    fun `cambiar la hora no deja el aviso viejo de hoy y lo que ya pasó no se programa`() = runTest {
        val notificaciones = NotificacionesFake()
        val repo = IntencionesEnMemoria()
        PlanearHabitoUseCase(repo, ligas, notificaciones, reloj(hoy, hora = 12)).guardar(IntencionHabito(IntencionHabito.Ancla.CENAR, 20 * 60), 3)
        PlanearHabitoUseCase(repo, ligas, notificaciones, reloj(hoy, hora = 12)).guardar(IntencionHabito(IntencionHabito.Ancla.DESPERTAR, 8 * 60), 3)

        assertFalse(PlanearHabitoUseCase.idAviso(3, hoy) in notificaciones.programadas)
        assertTrue(PlanearHabitoUseCase.idAviso(3, hoy.plusDays(1)) in notificaciones.programadas)
        assertEquals("Después de despertar, voy a meditar 5 minutos.", notificaciones.textos.getValue(PlanearHabitoUseCase.idAviso(3, hoy.plusDays(1))).second)
    }

    @Test
    fun `reprogramar renueva los avisos de todas las ligas con plan`() = runTest {
        val repo = IntencionesEnMemoria().apply {
            planes[1] = IntencionHabito(IntencionHabito.Ancla.DORMIR, 22 * 60)
            planes[4] = IntencionHabito(IntencionHabito.Ancla.LLEGAR_CASA, 17 * 60)
        }
        val notificaciones = NotificacionesFake()
        PlanearHabitoUseCase(repo, ligas, notificaciones, reloj(hoy)).reprogramar()

        assertEquals("Antes de dormir, voy a leer 5 minutos.", notificaciones.textos.getValue(PlanearHabitoUseCase.idAviso(1, hoy)).second)
        assertEquals("Al llegar a casa, voy a entrenar 10 minutos.", notificaciones.textos.getValue(PlanearHabitoUseCase.idAviso(4, hoy)).second)
    }

    // endregion

    // region T9 / T10 · Balance y reemplazo

    private fun balance(dia: LocalDate = hoy) = BalanceHabitosUseCase(historial, exp, ligas, estados, reloj(dia))

    @Test
    fun `iOS - la semana compara distracción y suma provecho`() = runTest {
        // Semana pasada: 2 h diarias de distracción; esta semana: 1 h y 30 min de lectura al día.
        for (atras in 7 until 14) historial.actualizarMonitor(dia(atras)) { it.copy(segundosUso = 7_200) }
        for (atras in 0 until 7) {
            historial.actualizarMonitor(dia(atras)) { it.copy(segundosUso = 3_600) }
            exp.sumar(expDeMinutos(30), 1, dia(atras))
        }

        val semana = balance().semana()

        assertEquals(7 * 60.0, semana.distraccionMinutos, 0.001)
        assertEquals(7 * 120.0, semana.distraccionAnteriorMinutos!!, 0.001)
        assertEquals(7 * 30.0, semana.provechoMinutos, 0.001)
        assertEquals(-7 * 60.0, semana.cambioDistraccion!!, 0.001)
    }

    @Test
    fun `iOS - sin semana anterior no hay con qué comparar`() = runTest {
        historial.actualizarMonitor(hoy) { it.copy(segundosUso = 600) }
        assertNull(balance().semana().distraccionAnteriorMinutos)
    }

    @Test
    fun `iOS - el reemplazo se paga una sola vez`() = runTest {
        val ayer = dia(1)
        // Promedio previo: 2 h de distracción y 5 min de hábito.
        for (atras in 2 until 9) {
            historial.actualizarMonitor(dia(atras)) { it.copy(segundosUso = 7_200) }
            exp.sumar(expDeMinutos(5), 1, dia(atras))
        }
        // Ayer: menos distracción y más hábito.
        historial.actualizarMonitor(ayer) { it.copy(segundosUso = 3_600) }
        exp.sumar(expDeMinutos(20), 2, ayer)

        assertTrue(balance().huboReemplazo(ayer))
        assertTrue(balance().reclamarReemplazo())
        assertFalse(balance().reclamarReemplazo())
    }

    @Test
    fun `iOS - más distracción que el promedio no es reemplazo`() = runTest {
        val ayer = dia(1)
        for (atras in 2 until 9) historial.actualizarMonitor(dia(atras)) { it.copy(segundosUso = 3_600) }
        historial.actualizarMonitor(ayer) { it.copy(segundosUso = 7_200) }
        exp.sumar(expDeMinutos(30), 1, ayer)
        assertFalse(balance().huboReemplazo(ayer))
    }

    @Test
    fun `con menos de 3 días de referencia no hay reemplazo`() = runTest {
        val ayer = dia(1)
        for (atras in 2 until 4) historial.actualizarMonitor(dia(atras)) { it.copy(segundosUso = 7_200) }
        historial.actualizarMonitor(ayer) { it.copy(segundosUso = 60) }
        exp.sumar(expDeMinutos(30), 1, ayer)
        assertFalse(balance().huboReemplazo(ayer))
    }

    // endregion

    // region T11 · Sobres por constancia

    @Test
    fun `iOS - la racha da sobre cada siete días y raro cada veintiocho`() {
        assertNull(ActivarRachaUseCase.sobreDeRacha(6))
        assertEquals(Rareza.COMUN, ActivarRachaUseCase.sobreDeRacha(7))
        assertEquals(Rareza.COMUN, ActivarRachaUseCase.sobreDeRacha(14))
        assertEquals(Rareza.RARO, ActivarRachaUseCase.sobreDeRacha(28))
        assertNull(ActivarRachaUseCase.sobreDeRacha(0))
    }

    @Test
    fun `el sobre de la racha sale después de la misión completada`() {
        val recompensa = RecompensaMision(monedas = 5)
        var estado = EstadoRecompensas.iniciar(FlujoRecompensa.RachaActivada(7, recompensa))
        estado = estado.continuar()
        assertEquals(PantallaRecompensa.MisionCompletada(recompensa), estado.pantalla)
        estado = estado.continuar()
        assertEquals(PantallaRecompensa.Sobre(Rareza.COMUN), estado.pantalla)

        // Sin sobre de racha, la misión completada cierra el flujo como antes.
        val sinSobre = EstadoRecompensas.iniciar(FlujoRecompensa.RachaActivada(3, recompensa)).continuar().continuar()
        assertTrue(sinSobre.terminado)
    }

    // endregion

    // region T12 · Salida clara

    @Test
    fun `iOS - la salida clara sale una vez al día`() = runTest {
        assertTrue(SalidaClaraUseCase(estados, reloj(hoy)).tocaHoy())
        assertFalse(SalidaClaraUseCase(estados, reloj(hoy, hora = 20)).tocaHoy())
        assertTrue(SalidaClaraUseCase(estados, reloj(hoy.plusDays(1))).tocaHoy())
    }

    // endregion

    // region Frases de distracción por tramo

    @Test
    fun `iOS - todas las frases de distracción dicen cuánto llevas`() {
        for (minutos in listOf(15L, 59L, 60L, 95L, 120L, 300L)) {
            val tiempo = HitosUso.duracion(minutos)
            val frases = HitosUso.frasesDistraccion(minutos)
            assertTrue(frases.size >= 8)
            frases.indices.forEach { i ->
                val (_, cuerpo) = HitosUso.contenido(TipoGrupoApps.DISTRACCION, minutos) { it[i] }
                assertTrue(cuerpo, cuerpo.contains(tiempo))
                assertFalse(cuerpo.contains("{t}"))
            }
        }
    }

    @Test
    fun `iOS - mientras más tiempo llevas cambian las frases`() {
        val poco = HitosUso.frasesDistraccion(30).map { it.first }.toSet()
        val mucho = HitosUso.frasesDistraccion(150).map { it.first }.toSet()
        assertTrue(poco.intersect(mucho).isEmpty())
    }

    @Test
    fun `iOS - la duración se lee como horas y minutos`() {
        assertEquals("45 min", HitosUso.duracion(45))
        assertEquals("1 h", HitosUso.duracion(60))
        assertEquals("1 h 20 min", HitosUso.duracion(80))
    }

    // endregion
}
