package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.features.ligas.EstadoLiga
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.ligas.EvaluadorProgresoLiga
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class LigasCaminoTest {
    private val niveles = DatosPreview.ligas.first().niveles(Random(1))

    @Test
    fun `se ve hasta la siguiente barrera sin vencer y dos niveles mas`() {
        val inicio = ProgresoUsuarioLiga(1)
        assertEquals(12, EvaluadorProgresoLiga.nivelesVisibles(niveles, inicio).last().id)
        val vencida = inicio.copy(nivelesDesbloqueados = setOf(10))
        assertEquals(27, EvaluadorProgresoLiga.nivelesVisibles(niveles, vencida).last().id)
    }

    private fun estado(nivel: Int, desbloqueados: Set<Int> = emptySet(), subioHoy: Boolean = false) =
        EstadoLiga(liga = DatosPreview.ligas.first(), progreso = ProgresoUsuarioLiga(1, nivelActualId = nivel, nivelesDesbloqueados = desbloqueados), subioHoy = subioHoy)

    @Test
    fun `iOS - el encabezado dice cuanto falta para la proxima pelea`() {
        assertEquals(9, estado(1).nivelesParaPelea)
        assertEquals(0f, estado(1).progresoHaciaPelea, 0f)
        assertEquals(0, estado(10).nivelesParaPelea)
        assertEquals(1f, estado(10).progresoHaciaPelea, 0f)
        // Recién vencida la barrera ya cuenta para la siguiente.
        assertEquals(15, estado(10, setOf(10)).nivelesParaPelea)
        assertEquals(0f, estado(10, setOf(10)).progresoHaciaPelea, 0f)
    }

    @Test
    fun `iOS - el encabezado dice que hacer hoy para subir`() {
        val rival = DatosPreview.ligas.first().luchadorEstrella.nombre
        assertEquals("Gana una pelea de lectura para subir hoy", estado(3).textoAvanceDia)
        assertEquals("Hoy ya subiste · vuelve mañana", estado(3, subioHoy = true).textoAvanceDia)
        assertEquals("Vence a $rival para seguir subiendo", estado(10, subioHoy = true).textoAvanceDia)
        assertEquals("¡Liga completada!", estado(100, setOf(10, 25, 50, 75, 100)).textoAvanceDia)
    }

    @Test
    fun `iOS - al llegar de una mision se ve el nivel de antes y luego sube`() {
        val llegada = estado(5).prepararSubida()
        assertEquals(4, llegada.progreso?.nivelActualId)
        // Si se relee el progreso antes de tiempo, la subida sigue guardada.
        val releido = llegada.conProgreso(estado(5).progreso!!)
        assertEquals(4, releido.progreso?.nivelActualId)

        val revelada = releido.revelarSubida()
        assertEquals(5, revelada.progreso?.nivelActualId)
        assertEquals(5, revelada.nivelRecienSubido)
        assertEquals(null, revelada.subidaPorRevelar)
        assertEquals(revelada, revelada.revelarSubida())
    }

    @Test
    fun `en el nivel 1 no hay subida que ensenar`() {
        assertEquals(estado(1), estado(1).prepararSubida())
    }
}
