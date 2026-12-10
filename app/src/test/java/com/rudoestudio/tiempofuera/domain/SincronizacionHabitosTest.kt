package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia
import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import com.rudoestudio.tiempofuera.domain.habitos.SincronizarHabitosUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// Respaldo del historial de hábitos (M15.12). Los casos son los de `SincronizacionHabitosTests` de iOS.
class SincronizacionHabitosTest {
    private val hoy = LocalDate.of(2026, 10, 27)
    private val historial = HistorialHabitosFake()
    private val api = HabitosApiFake()
    private val estados = EstadoEngagementFake()

    private fun caso(dia: LocalDate = hoy) = SincronizarHabitosUseCase(historial, api, estados, reloj(dia))

    private fun haceDias(n: Long) = hoy.minusDays(n)

    @Test
    fun `iOS - sube solo los días con datos y una vez al día`() = runTest {
        historial.actualizarApp(haceDias(2)) { it.copy(abrioApp = true) }
        historial.actualizarMonitor(hoy) { it.copy(segundosUso = 600) }

        caso().subirSiCorresponde()
        caso().subirSiCorresponde()

        assertEquals(1, api.envios.size)
        assertEquals(listOf(haceDias(2), hoy), api.envios.first().map { it.fecha })
    }

    @Test
    fun `al día siguiente reenvía desde el día anterior a la última subida`() = runTest {
        historial.actualizarApp(haceDias(5)) { it.copy(abrioApp = true) }
        historial.actualizarApp(hoy) { it.copy(abrioApp = true) }
        caso().subirSiCorresponde()

        val manana = hoy.plusDays(1)
        historial.actualizarApp(manana) { it.copy(abrioApp = true) }
        caso(manana).subirSiCorresponde()

        // Hoy pudo seguir sumando después de subirlo; hace 5 días ya no se reenvía.
        assertEquals(listOf(hoy, manana), api.envios.last().map { it.fecha })
        assertEquals(manana, estados.estado.ultimaSincronizacionHabitos)
    }

    @Test
    fun `iOS - si no hay red se reintenta en la siguiente apertura`() = runTest {
        historial.actualizarApp(hoy) { it.copy(abrioApp = true) }
        api.falla = true

        caso().subirSiCorresponde()
        assertNull(estados.estado.ultimaSincronizacionHabitos)

        api.falla = false
        caso().subirSiCorresponde()
        assertEquals(1, api.envios.size)
    }

    @Test
    fun `sin días con datos no llama al API pero cuenta como subido`() = runTest {
        caso().subirSiCorresponde()
        assertTrue(api.envios.isEmpty())
        assertEquals(hoy, estados.estado.ultimaSincronizacionHabitos)
    }

    @Test
    fun `iOS - con el respaldo apagado no se envía ni se restaura nada`() = runTest {
        historial.actualizarApp(hoy) { it.copy(abrioApp = true) }
        api.remotos = listOf(ResumenDiarioHabitos(haceDias(3), HabitosMonitorDia(segundosUso = 60), null))
        caso().cambiarActiva(false)

        caso().subirSiCorresponde()
        caso().restaurar()

        assertFalse(caso().activa())
        assertTrue(api.envios.isEmpty())
        assertEquals(1, historial.ultimosDias(5, hoy).count { it.tieneDatos })
    }

    @Test
    fun `iOS - restaurar llena los días que faltan sin pisar los locales`() = runTest {
        historial.actualizarMonitor(haceDias(1)) { it.copy(segundosUso = 111) }
        api.remotos = listOf(
            ResumenDiarioHabitos(haceDias(1), HabitosMonitorDia(segundosUso = 999), null),
            ResumenDiarioHabitos(haceDias(4), HabitosMonitorDia(segundosUso = 444), HabitosAppDia(resistencias = 1)),
            ResumenDiarioHabitos(hoy, HabitosMonitorDia(segundosUso = 777), null),
        )

        caso().restaurar()

        val dias = historial.ultimosDias(5, hoy)
        assertEquals(111L, dias[3].monitor?.segundosUso) // lo local gana
        assertEquals(444L, dias[0].monitor?.segundosUso)
        assertEquals(1, dias[0].app?.resistencias)
        assertNull(dias[4].monitor) // hoy no se restaura: lo escribe el propio día
        // Reinstalar no debe reabrir el sobre por bajar el límite.
        assertNotNull(estados.estado.ultimoSobrePorMeta)
    }

    @Test
    fun `restaurar sin red no truena ni toca nada`() = runTest {
        api.falla = true
        caso().restaurar()
        assertTrue(historial.ultimosDias(5, hoy).none { it.tieneDatos })
        assertNull(estados.estado.ultimoSobrePorMeta)
    }
}
