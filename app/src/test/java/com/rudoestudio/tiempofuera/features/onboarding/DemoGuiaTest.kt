package com.rudoestudio.tiempofuera.features.onboarding

import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoGuiaTest {
    @Test
    fun `el luchador sale del sobre y sube de nivel con tres puntos de poder`() {
        val inicio = DemoGuia.luchador(0.0)
        assertTrue(inicio.sobreVisible)
        assertEquals(0.0, inicio.luchadorEscala, 1e-9)
        assertNotNull(DemoGuia.luchador(1.3).vuelo)
        assertEquals(2.0 / 3, DemoGuia.luchador(2.4).progreso, 1e-9)
        val subio = DemoGuia.luchador(DemoGuia.INSTANTE_LUCHADOR)
        assertEquals(2, subio.nivel)
        assertTrue(subio.sello)
        assertFalse(subio.sobreVisible)
        // Es un ciclo: vuelve a empezar.
        assertEquals(inicio, DemoGuia.luchador(DemoGuia.CICLO_LUCHADOR))
    }

    @Test
    fun `los tipos van piedra tijera papel en orden`() {
        assertEquals(0, DemoGuia.tipos(0.2).indice)
        assertEquals(1, DemoGuia.tipos(1.6).indice)
        assertEquals(2, DemoGuia.tipos(3.1).indice)
        assertEquals(1.0, DemoGuia.tipos(1.4).golpe, 1e-9)
        DemoGuia.enfrentamientos.forEach { (gana, pierde) -> assertTrue(pierde.estaEnDesventaja(gana)) }
    }

    @Test
    fun `iOS - la cartelera va de apertura a estelar y golpea la pinata`() {
        val apertura = DemoGuia.cartelera(0.5)
        assertEquals(0, apertura.ronda)
        assertTrue(apertura.presionando)
        assertEquals(1, DemoGuia.cartelera(1.5).ronda)
        assertEquals(2, DemoGuia.cartelera(3.0).ronda)
        val final = DemoGuia.cartelera(DemoGuia.INSTANTE_CARTELERA)
        assertEquals(DemoGuia.pasosCartelera.size, final.ronda)
        assertEquals(1.0, final.pinata, 1e-9)
        assertEquals(DemoGuia.pasosCartelera.size, DemoGuia.rivalesCartelera.size)
        // Es un ciclo: vuelve a empezar.
        assertEquals(DemoGuia.cartelera(0.0), DemoGuia.cartelera(DemoGuia.CICLO_CARTELERA))
    }

    @Test
    fun `iOS - la pelea del dia sube un nivel y la pinata suelta sobres`() {
        assertEquals(9, DemoGuia.liga(1.0).nivel)
        assertNull(DemoGuia.liga(2.0).nivelFlotando)
        assertNotNull(DemoGuia.liga(1.0).nivelFlotando)
        val pinata = DemoGuia.liga(DemoGuia.INSTANTE_LIGA)
        assertEquals(10, pinata.nivel)
        assertTrue(pinata.pinataVisible)
        assertEquals(1, pinata.golpes)
        assertEquals(1.0, DemoGuia.liga(5.0).estallido, 1e-9)
    }
}
