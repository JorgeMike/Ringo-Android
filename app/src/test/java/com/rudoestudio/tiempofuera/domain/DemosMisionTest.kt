package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas.Estado
import com.rudoestudio.tiempofuera.features.misiones.AvisoMision
import com.rudoestudio.tiempofuera.features.misiones.DemoAcciones
import com.rudoestudio.tiempofuera.features.misiones.DemoEscena
import com.rudoestudio.tiempofuera.features.misiones.DemoLagartijas
import com.rudoestudio.tiempofuera.features.misiones.DemoMeditacion
import com.rudoestudio.tiempofuera.features.misiones.DemoSecuencia
import com.rudoestudio.tiempofuera.features.misiones.DemoTiempo
import com.rudoestudio.tiempofuera.features.misiones.DemoTomarFoto
import com.rudoestudio.tiempofuera.features.misiones.EstadoSecuencia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guiones de los tutoriales de misión (M15.4). Los casos salen de los `Demo*Tests` de iOS. */
class DemosMisionTest {

    // region Tiempo

    private fun tiempo(t: Double, abierto: Boolean = false) = DemoTiempo.fotograma(t, 1500, if (abierto) 300 else null)

    @Test
    fun `iOS - cuenta regresiva empieza con el puno presionando iniciar`() {
        assertEquals(DemoTiempo.Boton.INICIAR, tiempo(0.0).boton)
        assertEquals("25:00", tiempo(0.0).reloj)
        assertFalse(tiempo(0.0).corriendo)
        assertTrue(tiempo(0.6).presionando)
        assertEquals(1.0, tiempo(0.6).acercamientoPuno, 0.0)
    }

    @Test
    fun `iOS - cuenta regresiva baja el reloj y llena el anillo`() {
        val mitad = tiempo(2.1)
        assertTrue(mitad.corriendo)
        assertNull(mitad.boton)
        assertEquals(0.5, mitad.progreso, 0.01)
        assertEquals(750, mitad.segundosReloj)
    }

    @Test
    fun `iOS - cuenta regresiva termina reclamando antes de repetirse`() {
        val fin = tiempo(3.5)
        assertFalse(fin.corriendo)
        assertEquals(DemoTiempo.Boton.RECLAMAR, fin.boton)
        assertEquals("00:00", fin.reloj)
        assertFalse(fin.presionando)
        assertTrue(tiempo(4.0).presionando)
        assertEquals(DemoTiempo.Boton.INICIAR, tiempo(DemoTiempo.DURACION_CICLO).boton)
    }

    @Test
    fun `iOS - modo abierto acumula unidades hasta terminar`() {
        val antes = tiempo(1.0, abierto = true)
        assertEquals(DemoTiempo.Boton.TERMINAR, antes.boton)
        assertFalse(antes.botonActivo)
        assertEquals(0, antes.unidades)
        val medio = tiempo(2.5, abierto = true)
        assertTrue(medio.botonActivo)
        assertTrue(medio.unidades >= 1)
        assertTrue(medio.reloj > "00:00")
        val toque = tiempo(4.2, abierto = true)
        assertTrue(toque.presionando)
        assertEquals(DemoTiempo.UNIDADES_DEMO, toque.unidades)
    }

    // endregion

    @Test
    fun `iOS - inhala mientras crece y exhala mientras se encoge`() {
        val medio = DemoMeditacion.DURACION_MEDIO_CICLO
        assertEquals(0.0, DemoMeditacion.respiracion(0.0), 0.0)
        assertEquals(1.0, DemoMeditacion.respiracion(medio), 1e-9)
        assertTrue(DemoMeditacion.inhalando(medio / 2))
        assertTrue(DemoMeditacion.respiracion(medio / 2) < DemoMeditacion.respiracion(medio * 0.75))
        assertFalse(DemoMeditacion.inhalando(medio * 1.5))
        assertTrue(DemoMeditacion.respiracion(medio * 1.5) > DemoMeditacion.respiracion(medio * 1.75))
    }

    // region Acciones

    @Test
    fun `iOS - cada toque suma una repeticion hasta la meta`() {
        val toques = DemoAcciones.toques(5)
        assertEquals(5, toques.size)
        assertEquals(0, DemoAcciones.fotograma(0.0, 5).contador)
        val primero = DemoAcciones.fotograma(toques[0], 5)
        assertEquals(1, primero.contador)
        assertTrue(primero.presionando)
        assertEquals(1.0, primero.sentadilla, 0.0)
        assertTrue(DemoAcciones.fotograma(toques[4], 5).completado)
    }

    @Test
    fun `iOS - las metas grandes se aceleran sin alargar el bucle`() {
        val toques = DemoAcciones.toques(30)
        assertEquals(30, toques.size)
        assertTrue(toques.zipWithNext().all { (a, b) -> b > a })
        assertTrue(toques[1] - toques[0] > toques[29] - toques[28])
        assertTrue(DemoAcciones.duracionCiclo(30) < 6)
    }

    @Test
    fun `iOS - al completar el puno presiona reclamar y luego se repite`() {
        val ultimo = DemoAcciones.toques(5).last()
        val reclamo = DemoAcciones.fotograma(ultimo + 1.1, 5)
        assertEquals(DemoAcciones.Objetivo.RECLAMAR, reclamo.objetivoPuno)
        assertTrue(reclamo.presionando)
        assertTrue(reclamo.completado)
        assertEquals(0, DemoAcciones.fotograma(DemoAcciones.duracionCiclo(5), 5).contador)
    }

    @Test
    fun `iOS - una sola repeticion funciona`() {
        assertEquals(1, DemoAcciones.toques(1).size)
        assertTrue(DemoAcciones.fotograma(1.0, 1).completado)
        assertEquals(1, DemoAcciones.fotograma(0.0, 0).meta)
    }

    // endregion

    // region Secuencia

    @Test
    fun `iOS - primero se encienden los tambores en orden`() {
        assertEquals(listOf(0, 3, 1), DemoSecuencia.pasos(4))
        assertEquals(0, DemoSecuencia.fotograma(0.7, 4, 2).resaltado)
        assertEquals(3, DemoSecuencia.fotograma(1.35, 4, 2).resaltado)
        assertEquals(1, DemoSecuencia.fotograma(2.0, 4, 2).resaltado)
        assertEquals(EstadoSecuencia.MOSTRANDO, DemoSecuencia.fotograma(2.0, 4, 2).estado)
    }

    @Test
    fun `iOS - el puno toca los mismos tambores y gana`() {
        val tocados = generateSequence(2.0) { it + 0.01 }.takeWhile { it <= 5.0 }
            .map { DemoSecuencia.fotograma(it, 4, 2) }
            .filter { it.estado == EstadoSecuencia.TURNO && it.presionando }
            .mapNotNull { it.resaltado }
            .toList()
        val orden = tocados.filterIndexed { i, x -> i == 0 || tocados[i - 1] != x }
        assertEquals(listOf(0, 3, 1), orden)
        val gano = DemoSecuencia.fotograma(4.7, 4, 2)
        assertEquals(EstadoSecuencia.CORRECTO, gano.estado)
        assertEquals(1, gano.rondasCompletadas)
    }

    @Test
    fun `iOS - solo con una ronda termina en reclamar`() {
        assertEquals(EstadoSecuencia.CORRECTO, DemoSecuencia.fotograma(DemoSecuencia.duracionCiclo(2) - 0.01, 4, 2).estado)
        assertEquals(EstadoSecuencia.COMPLETADO, DemoSecuencia.fotograma(DemoSecuencia.duracionCiclo(1) - 0.01, 4, 1).estado)
    }

    @Test
    fun `iOS - funciona con pocos tambores`() {
        assertEquals(listOf(0, 1, 1), DemoSecuencia.pasos(2))
        assertEquals(listOf(0, 0, 0), DemoSecuencia.pasos(1))
    }

    // endregion

    // region Escena

    @Test
    fun `iOS - empieza memorizando con todo en su lugar`() {
        val f = DemoEscena.fotograma(0.0)
        assertEquals(DemoEscena.Fase.MEMORIZANDO, f.fase)
        assertEquals(DemoEscena.LUGARES, f.posiciones)
        assertEquals(DemoEscena.SEGUNDOS_MEMORIZAR, f.segundos)
        assertNull(f.boton)
    }

    @Test
    fun `iOS - los stickers saltan a la bandeja y el puno los regresa`() {
        val enBandeja = DemoEscena.fotograma(2.0)
        assertEquals(DemoEscena.Fase.COLOCANDO, enBandeja.fase)
        assertEquals(DemoEscena.BANDEJA, enBandeja.posiciones)
        val arrastrando = DemoEscena.fotograma(2.3)
        assertEquals(0, arrastrando.arrastrando)
        assertTrue(arrastrando.presionando)
        assertEquals(arrastrando.posiciones[0], arrastrando.punoEnEscena)
        val colocados = DemoEscena.fotograma(4.6)
        colocados.posiciones.zip(DemoEscena.LUGARES).forEach { (a, b) ->
            assertEquals(b.x, a.x, 1e-9)
            assertEquals(b.y, a.y, 1e-9)
        }
        assertEquals(DemoEscena.Boton.COMPROBAR, colocados.boton)
    }

    @Test
    fun `iOS - comprueba y reclama antes de repetirse`() {
        assertTrue(DemoEscena.fotograma(5.1).presionando)
        assertEquals(DemoEscena.Fase.VERIFICADO, DemoEscena.fotograma(5.5).fase)
        val reclamo = DemoEscena.fotograma(6.5)
        assertEquals(DemoEscena.Fase.COMPLETADO, reclamo.fase)
        assertEquals(DemoEscena.Boton.RECLAMAR, reclamo.boton)
        assertTrue(reclamo.presionando)
        assertEquals(DemoEscena.Fase.MEMORIZANDO, DemoEscena.fotograma(DemoEscena.DURACION_CICLO).fase)
    }

    // endregion

    // region Lagartijas

    @Test
    fun `iOS - primero acomoda el celular y luego comienza`() {
        assertEquals(Estado.VERIFICANDO_POSICION, DemoLagartijas.fotograma(0.0, 15, null).fase)
        val listo = DemoLagartijas.fotograma(1.3, 15, null)
        assertEquals(Estado.LISTO, listo.fase)
        assertTrue(listo.presionando)
    }

    @Test
    fun `iOS - cada repeticion baja los hombros y cuenta al subir`() {
        val instantes = DemoLagartijas.repeticiones(15)
        assertEquals(15, instantes.size)
        val primera = DemoLagartijas.fotograma(instantes[0], 15, null)
        assertEquals(Estado.EN_PROGRESO, primera.fase)
        assertEquals(1, primera.repeticiones)
        // Justo antes de contar, el esqueleto llega abajo.
        val previos = generateSequence(instantes[0] - 0.5) { it + 0.01 }.takeWhile { it < instantes[0] }
            .map { DemoLagartijas.fotograma(it, 15, null) }.toList()
        assertTrue(previos.any { it.abajo })
        assertTrue(previos.all { it.repeticiones == 0 })
        assertFalse(primera.abajo)
    }

    @Test
    fun `iOS - al llegar a la meta reclama y se repite`() {
        val ultima = DemoLagartijas.repeticiones(15).last()
        val fin = DemoLagartijas.fotograma(ultima + 1.25, 15, null)
        assertEquals(Estado.COMPLETADO, fin.fase)
        assertEquals(15, fin.repeticiones)
        assertTrue(fin.presionando)
        assertEquals(Estado.VERIFICANDO_POSICION, DemoLagartijas.fotograma(DemoLagartijas.duracionCiclo(15), 15, null).fase)
    }

    @Test
    fun `iOS - en modo tiempo el reloj baja hasta cero`() {
        val instantes = DemoLagartijas.repeticiones(null)
        assertEquals(DemoLagartijas.REPETICIONES_MODO_TIEMPO, instantes.size)
        assertEquals(60, DemoLagartijas.fotograma(1.0, null, 60).segundosRestantes)
        assertEquals(0, DemoLagartijas.fotograma(instantes.last() + 0.5, null, 60).segundosRestantes)
    }

    // endregion

    // region Foto

    @Test
    fun `iOS - presiona tomar foto y abre la camara`() {
        val toque = DemoTomarFoto.fotograma(0.6)
        assertEquals(DemoTomarFoto.Fase.SIN_FOTO, toque.fase)
        assertTrue(toque.presionando)
        assertEquals(DemoTomarFoto.Fase.CAMARA, DemoTomarFoto.fotograma(1.2).fase)
    }

    @Test
    fun `iOS - disparar en el visor da un destello y analiza`() {
        val disparo = DemoTomarFoto.fotograma(1.85)
        assertEquals(DemoTomarFoto.ObjetivoPuno.OBTURADOR, disparo.objetivoPuno)
        assertTrue(disparo.presionando)
        assertTrue(disparo.destello > 0.9)
        assertEquals(DemoTomarFoto.Fase.ANALIZANDO, DemoTomarFoto.fotograma(2.8).fase)
    }

    @Test
    fun `iOS - el porcentaje pasa el umbral y reclama`() {
        val resultado = DemoTomarFoto.fotograma(4.7)
        assertEquals(DemoTomarFoto.Fase.ENCONTRADO, resultado.fase)
        assertEquals(DemoTomarFoto.PORCENTAJE_DEMO, resultado.porcentaje, 1e-9)
        assertTrue(resultado.porcentaje >= 0.30)
        assertTrue(resultado.presionando)
        assertEquals(DemoTomarFoto.Fase.SIN_FOTO, DemoTomarFoto.fotograma(DemoTomarFoto.DURACION_CICLO).fase)
    }

    // endregion

    // region Avisos

    private fun sinEmojis(texto: String) = texto.codePoints().noneMatch { Character.getType(it) == Character.OTHER_SYMBOL.toInt() || it > 0x1F000 }

    @Test
    fun `iOS - los avisos no llevan emojis`() {
        EstadoSecuencia.entries.forEach { e ->
            val a = AvisoMision.secuencia(e)
            assertTrue(a.titulo, sinEmojis(a.titulo + a.detalle.orEmpty()))
        }
        Estado.entries.forEach { e ->
            listOf(false, true).forEach { porTiempo ->
                val a = AvisoMision.lagartijas(e, porTiempo, 2)
                assertTrue(a.titulo, sinEmojis(a.titulo + a.detalle.orEmpty()))
            }
        }
    }

    @Test
    fun `iOS - el aviso cuenta bien las repeticiones`() {
        assertEquals("Hiciste 1 repetición", AvisoMision.lagartijas(Estado.COMPLETADO, true, 1).detalle)
        assertEquals("Hiciste 8 repeticiones", AvisoMision.lagartijas(Estado.COMPLETADO, true, 8).detalle)
    }

    // endregion

}
