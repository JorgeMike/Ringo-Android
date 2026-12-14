package com.rudoestudio.tiempofuera.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.DataInputStream
import java.io.File

/**
 * Android cierra la app al dibujar un bitmap de más de 100 MB (`RecordingCanvas`). `rayos` medía
 * 7660 px: en un teléfono de 480 dpi ocupaba 132 MB y tronaba en Inicio.
 */
class ImagenesCabenTest {
    @Test
    fun `ninguna imagen rebasa lo que Android deja dibujar, ni en la pantalla mas densa`() {
        val imagenes = File("src/main/res").walk().filter { it.parentFile.name.startsWith("drawable") && it.extension == "png" }.toList()
        assertTrue(imagenes.size > 100)
        // xxxhdpi es la densidad más alta: ahí esas imágenes no se reducen.
        val gigantes = imagenes.filter { f ->
            val (ancho, alto) = DataInputStream(f.inputStream()).use { it.skipBytes(16); it.readInt().toLong() to it.readInt().toLong() }
            ancho * alto * 4 > 100L * 1024 * 1024
        }.map { it.name }
        assertEquals(emptyList<String>(), gigantes)
    }
}
