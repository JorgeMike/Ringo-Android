package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRacha
import com.rudoestudio.tiempofuera.domain.perfil.ObtenerEstadoWidgetRachaUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WidgetRachaTest {
    private val hoy = LocalDate.of(2026, 11, 13)
    private val historico = HistoricoFake()

    private fun perfiles(dias: Int, ultimaActividad: LocalDate?) = PerfilesFake(
        perfilBase().copy(diasRacha = dias, lastActivityDate = ultimaActividad?.let { reloj(it).instant() }, protectoresRacha = 2),
    )

    private fun caso(dias: Int, ultimaActividad: LocalDate?, hora: Int = 12) =
        ObtenerEstadoWidgetRachaUseCase(perfiles(dias, ultimaActividad), historico, SuenoFake(), reloj(hoy, hora = hora))

    @Test
    fun `con la mision de hoy la racha esta activa`() = runTest {
        historico.guardarRegistro(HistoricoRacha.completado(hoy))
        val estado = caso(5, hoy)()
        assertEquals(5, estado.diasRacha)
        assertEquals(EstadoRacha.ACTIVA, estado.estado)
        assertTrue(estado.activadaHoy)
    }

    @Test
    fun `sin mision hoy esta pendiente y un dia protegido no cuenta`() = runTest {
        historico.guardarRegistro(HistoricoRacha.protegido(hoy))
        val estado = caso(5, hoy.minusDays(1))()
        assertFalse(estado.activadaHoy)
        assertEquals(EstadoRacha.PENDIENTE, estado.estado)
        assertFalse(estado.semana.last().second)
    }

    @Test
    fun `de noche sin mision la racha esta en peligro`() = runTest {
        assertEquals(EstadoRacha.EN_PELIGRO, caso(5, hoy.minusDays(1), hora = 23)().estado)
    }

    @Test
    fun `una racha vieja ya no cuenta`() = runTest {
        assertEquals(0, caso(9, hoy.minusDays(3))().diasRacha)
    }

    @Test
    fun `iOS - la semana son los ultimos cinco dias y marca los activados`() = runTest {
        historico.guardarRegistro(HistoricoRacha.completado(hoy))
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(2)))
        historico.guardarRegistro(HistoricoRacha.completado(hoy.minusDays(7)))
        val estado = caso(1, hoy)()
        assertEquals((4 downTo 0).map { hoy.minusDays(it.toLong()) }, estado.semana.map { it.first })
        assertEquals(listOf(false, false, true, false, true), estado.semana.map { it.second })
        assertEquals("Racha de 1 día, racha activada hoy. Activada 2 de los últimos 5 días.", estado.descripcionSemana)
    }
}
