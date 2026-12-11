package com.rudoestudio.tiempofuera.core.audio

import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** El catálogo de sonidos de iOS 1.2 (`Sonido` y `AudioService.reproducir(_:variante:)`). */
class SonidoTest {
    @Test
    fun `cada version de cada sonido tiene su WAV en res-raw`() {
        Sonido.entries.flatMap { it.recursos }.forEach { nombre ->
            AudioServiceAndroid.recursoRaw(nombre) // truena si no existe R.raw.<nombre>
        }
    }

    @Test
    fun `la variante pedida se respeta y se acota a las que hay`() {
        assertEquals(2, Sonido.elegirVersion(4, variante = 2, anterior = null) { 0 })
        assertEquals(3, Sonido.elegirVersion(4, variante = 9, anterior = null) { 0 })
        assertEquals(0, Sonido.elegirVersion(4, variante = -1, anterior = null) { 0 })
    }

    @Test
    fun `al azar nunca repite la version anterior`() {
        repeat(3) { azar ->
            assertNotEquals(1, Sonido.elegirVersion(3, variante = null, anterior = 1) { azar % it })
        }
    }

    @Test
    fun `con una sola version siempre toca esa`() {
        assertEquals(0, Sonido.elegirVersion(1, variante = null, anterior = 0) { 0 })
    }

    @Test
    fun `la revelacion depende de la rareza del sobre`() {
        assertEquals(Sonido.REVELACION_COMUN, Sonido.revelacion(Rareza.COMUN))
        assertEquals(Sonido.REVELACION_RARA, Sonido.revelacion(Rareza.RARO))
        assertEquals(Sonido.REVELACION_RARA, Sonido.revelacion(Rareza.EPICO))
        assertEquals(Sonido.REVELACION_LEGENDARIA, Sonido.revelacion(Rareza.LEGENDARIO))
    }
}
