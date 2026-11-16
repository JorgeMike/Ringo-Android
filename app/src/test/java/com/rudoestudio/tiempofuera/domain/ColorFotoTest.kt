package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.misiones.AnalizadorColor
import com.rudoestudio.tiempofuera.domain.misiones.ColorObjetivo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorFotoTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    private fun es(color: ColorObjetivo, r: Int, g: Int, b: Int) = AnalizadorColor.porcentaje(intArrayOf(rgb(r, g, b)), color) == 1.0

    @Test
    fun `hsb como iOS`() {
        val hsb = FloatArray(3)
        AnalizadorColor.aHsb(0, 255, 0, hsb)
        assertEquals(1 / 3f, hsb[0], 0.001f)
        assertEquals(1f, hsb[1], 0.001f)
        assertEquals(1f, hsb[2], 0.001f)
        AnalizadorColor.aHsb(255, 0, 128, hsb) // rosa mexicano: casi al final del círculo
        assertEquals(0.916f, hsb[0], 0.001f)
    }

    @Test
    fun `cada color reconoce su tono y no otros`() {
        assertTrue(es(ColorObjetivo.VERDE, 60, 160, 50)) // planta
        assertTrue(es(ColorObjetivo.ROJO, 200, 20, 20))
        assertTrue(es(ColorObjetivo.AZUL, 30, 80, 200))
        assertTrue(es(ColorObjetivo.ROSA, 240, 100, 180))
        assertTrue(es(ColorObjetivo.NEGRO, 20, 20, 25))
        assertTrue(es(ColorObjetivo.CAFE, 120, 75, 40)) // madera
        assertFalse(es(ColorObjetivo.VERDE, 200, 20, 20))
        assertFalse(es(ColorObjetivo.NEGRO, 240, 240, 240))
    }

    @Test
    fun `cuenta la parte de la foto que es del color`() {
        val verde = rgb(60, 160, 50)
        val blanco = rgb(250, 250, 250)
        val foto = IntArray(10) { if (it < 3) verde else blanco }
        assertEquals(0.3, AnalizadorColor.porcentaje(foto, ColorObjetivo.VERDE), 0.0001)
        assertTrue(AnalizadorColor.porcentaje(foto, ColorObjetivo.VERDE) >= AnalizadorColor.UMBRAL)
        assertEquals(0.0, AnalizadorColor.porcentaje(IntArray(0), ColorObjetivo.VERDE), 0.0)
    }

    @Test
    fun `sin color en la mision es negro, como iOS`() {
        assertEquals(ColorObjetivo.NEGRO, ColorObjetivo.desde(null))
        assertEquals(ColorObjetivo.CAFE, ColorObjetivo.desde("Café"))
    }
}
