package com.rudoestudio.tiempofuera.core.designsystem

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DensidadDisenoTest {
    @Test
    fun `una pantalla de ancho normal no cambia`() {
        val base = Density(2.8125f, 1f)
        assertSame(base, densidadDeDiseno(base, 384))
    }

    @Test
    fun `en una pantalla angosta caben los 375 puntos del diseno`() {
        val base = Density(2f, 1f)
        val anchoPx = 320 * base.density
        assertEquals(375f, anchoPx / densidadDeDiseno(base, 320).density, 0.01f)
    }

    @Test
    fun `en pantalla dividida no se encoge mas que a 320`() {
        val base = Density(2f, 1f)
        assertEquals(densidadDeDiseno(base, 320).density, densidadDeDiseno(base, 200).density, 0f)
    }

    @Test
    fun `la letra del sistema se respeta hasta 1 punto 3`() {
        assertEquals(1.3f, densidadDeDiseno(Density(2f, 1.3f), 384).fontScale, 0f)
        assertEquals(1.3f, densidadDeDiseno(Density(2f, 2f), 384).fontScale, 0f)
    }
}
