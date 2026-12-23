package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadas
import com.rudoestudio.tiempofuera.domain.ligas.NivelLigaFactory
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import com.rudoestudio.tiempofuera.domain.ligas.cumplio
import com.rudoestudio.tiempofuera.domain.ligas.expDeHabito
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.MisionesEspeciales
import com.rudoestudio.tiempofuera.domain.misiones.actividad
import com.rudoestudio.tiempofuera.domain.misiones.recompensaVisible
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Los de `AvanzarNivelLigaTests` de iOS. */
class AvanzarNivelLigaTest {
    private val hoy = LocalDate.of(2026, 12, 19)
    private val progresos = ProgresoLigasFake()
    private val dias = ExpDiariaFake()

    private fun avanzar(dia: LocalDate = hoy) = AvanzarNivelLigaUseCase(progresos, dias, reloj(dia))

    @Test
    fun `iOS - sube un nivel por dia sin importar cuanto se haga`() = runTest {
        assertEquals(2, avanzar()(1, 30.0)?.nivelActualId)
        assertNull(avanzar()(1, 30.0))
        assertTrue(avanzar().yaSubioHoy(1))
        assertEquals(60.0, dias.ganado(1, hoy), 0.0) // el balance semanal cuenta todo

        val manana = avanzar(hoy.plusDays(1))
        assertFalse(manana.yaSubioHoy(1))
        assertEquals(3, manana(1, 30.0)?.nivelActualId)
        assertEquals(3, progresos.obtenerProgreso(1)?.nivelActualId)
    }

    @Test
    fun `iOS - una barrera sin vencer detiene el avance pero cuenta el dia`() = runTest {
        progresos.guardarProgreso(ProgresoUsuarioLiga(2, nivelActualId = 10))
        assertNull(avanzar()(2, 30.0))
        assertEquals(10, progresos.obtenerProgreso(2)?.nivelActualId)
        assertTrue(dias.cumplio(2, hoy)) // suma para la constancia que abre la barrera

        progresos.guardarProgreso(ProgresoUsuarioLiga(2, nivelActualId = 10, nivelesDesbloqueados = setOf(10)))
        assertEquals(11, avanzar(hoy.plusDays(1))(2, 30.0)?.nivelActualId)
    }

    @Test
    fun `en el ultimo nivel ya no sube`() = runTest {
        val ultimo = NivelLigaFactory.TOTAL_NIVELES
        progresos.guardarProgreso(ProgresoUsuarioLiga(1, nivelActualId = ultimo, nivelesDesbloqueados = setOf(ultimo)))
        assertNull(avanzar()(1, 30.0))
    }

    @Test
    fun `un habito sin experiencia tambien marca el dia`() = runTest {
        avanzar()(3, 0.0)
        assertTrue(dias.cumplio(3, hoy))
        assertEquals(15, expDeHabito(5.0))
        assertEquals(1, expDeHabito(0.0))
    }

    @Test
    fun `iOS - las especiales pagan energia y no experiencia`() = runTest {
        val misiones = MisionRepositoryCatalogo()
        MisionesEspeciales.ids.forEach { id ->
            val mision = misiones.obtenerPorId(id)!!
            assertTrue("$id", mision.ligaId != null)
            assertNull("$id", mision.recompensaVisible.exp)
            assertTrue("$id", mision.recompensaVisible.tieneMonedas)
        }
        assertEquals(DivisionMision.EJERCICIO, misiones.obtenerPorId(MisionesEspeciales.TROTE)!!.actividad)
    }

    @Test
    fun `una liga con nivel pero sin experiencia cuenta como avanzada`() {
        assertEquals(setOf(2), LigasDesbloqueadas.conAvance(listOf(ProgresoUsuarioLiga(1), ProgresoUsuarioLiga(2, nivelActualId = 3))))
    }
}
