package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CartelesCatalogo
import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.misiones.ImpactoPuno
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import com.rudoestudio.tiempofuera.domain.misiones.PeleaMision
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import com.rudoestudio.tiempofuera.features.misiones.porTramos
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** La misión como pelea (M16.4). */
class PeleaMisionTest {
    @Test
    fun `iOS - un golpe cada 5 por ciento de avance`() {
        assertEquals(0, PeleaMision.golpes(0f))
        assertEquals(0, PeleaMision.golpes(0.049f))
        assertEquals(20, PeleaMision.golpes(1f))
        // Con 20 repeticiones, cada una pega exactamente una vez, sin saltos por redondeo.
        (1..20).forEach { assertEquals(it, PeleaMision.golpes(it / 20f)) }
        (1..10).forEach { assertEquals(it * 2, PeleaMision.golpes(it / 10f)) }
    }

    @Test
    fun `iOS - la primera vuelta ya es K O aunque la siguiente empiece en cero`() {
        assertEquals(0.4f, PeleaMision.progresoConReloj(0.4f, terminada = false, vueltas = 0), 0f)
        assertEquals(1f, PeleaMision.progresoConReloj(0.1f, terminada = false, vueltas = 1), 0f)
        assertEquals(1f, PeleaMision.progresoConReloj(0f, terminada = true, vueltas = 0), 0f)
    }

    @Test
    fun `iOS - dos golpes seguidos nunca caen en el mismo lugar`() {
        val azar = Random(7)
        generateSequence(ImpactoPuno.siguiente(null, azar)) { ImpactoPuno.siguiente(it, azar) }.take(200).zipWithNext().forEach { (a, b) ->
            assertNotEquals(a.lugar, b.lugar)
        }
    }

    @Test
    fun `todas las misiones de los carteles que no son minijuego se pelean`() = runTest {
        val misiones = MisionRepositoryCatalogo()
        CartelesCatalogo().todos().mapNotNull { misiones.obtenerPorId(it.misionId) }
            .filter { it.tipoMision !in ObtenerMinijuegosUseCase.TIPOS }
            .forEach { assertTrue(it.titulo, it.tipoMision in PeleaMision.TIPOS) }
    }

    @Test
    fun `iOS - las lagartijas avanzan por repeticiones o por tiempo`() {
        val meta = SesionLagartijas(SesionLagartijas.Modo.Objetivo(4)).superficie(true).iniciar().repeticion()
        assertEquals(0.25f, meta.progreso, 0f)
        assertEquals(1f, meta.repeticion().repeticion().repeticion().progreso, 0f)
        val tiempo = SesionLagartijas(SesionLagartijas.Modo.Duracion(60)).superficie(true).iniciar()
        assertEquals(0f, tiempo.progreso, 0f)
        assertEquals(0.05f, tiempo.segundo().segundo().segundo().progreso, 0.0001f)
    }

    @Test
    fun `las animaciones por tramos respetan sus extremos`() {
        val tramos = arrayOf(100f to 0f, 200f to 10f, 300f to 4f)
        assertEquals(0f, porTramos(0f, *tramos), 0f)
        assertEquals(5f, porTramos(150f, *tramos), 0f)
        assertEquals(7f, porTramos(250f, *tramos), 0f)
        assertEquals(4f, porTramos(900f, *tramos), 0f)
    }
}
