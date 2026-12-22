package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.features.pantallachica.PantallaChica
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** El easter egg de las pantallas traseras (22/12/2026). */
class PantallaChicaTest {
    @Test
    fun `los telefonos normales no son pantalla chica, ni en horizontal`() {
        assertFalse(PantallaChica.esChica(1080, 2340, 2.625f)) // S24+: 411 × 891 dp
        assertFalse(PantallaChica.esChica(2340, 1080, 2.625f))
        assertFalse(PantallaChica.esChica(720, 1280, 2f)) // de los más chicos: 360 × 640 dp
        assertFalse(PantallaChica.esChica(1080, 2340, 3.5f)) // con la pantalla ampliada: 309 × 669 dp
    }

    @Test
    fun `una pantalla trasera o exterior si es chica`() {
        assertTrue(PantallaChica.esChica(720, 748, 2f)) // 360 × 374 dp
        assertTrue(PantallaChica.esChica(260, 512, 1.5f)) // 173 × 341 dp
        assertFalse(PantallaChica.esChica(720, 748, 0f))
    }
}
