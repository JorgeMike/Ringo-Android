package com.rudoestudio.tiempofuera.domain.bloqueo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextosBloqueoTest {
    @Test
    fun `cada motivo tiene sus frases cortas y completas`() {
        MotivoBloqueo.entries.forEach { motivo ->
            val frases = TextosBloqueo.frases(motivo)
            assertTrue(frases.size >= 3)
            frases.forEach {
                assertTrue(it.titulo.isNotBlank() && it.cuerpo.isNotBlank() && it.boton.isNotBlank())
                // Una idea por pantalla: el título cabe en un renglón grande.
                assertTrue(it.titulo, it.titulo.length <= 20)
            }
        }
    }

    @Test
    fun `los motivos no comparten frases`() {
        val titulos = MotivoBloqueo.entries.flatMap { m -> TextosBloqueo.frases(m).map { it.titulo } }
        assertEquals(titulos.size, titulos.toSet().size)
    }

    @Test
    fun `elegir usa la lista del motivo`() {
        assertEquals("Hora de dormir", TextosBloqueo.elegir(MotivoBloqueo.SUENO) { it.first() }.titulo)
        assertEquals("Suéltalo un rato", TextosBloqueo.elegir(MotivoBloqueo.LIMITE) { it.last() }.titulo)
    }
}
