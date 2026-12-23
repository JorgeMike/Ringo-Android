package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.ContadorLagartijasCuerpo
import com.rudoestudio.tiempofuera.domain.misiones.PoseCuerpo
import com.rudoestudio.tiempofuera.domain.misiones.PosicionLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.PuntoPose
import com.rudoestudio.tiempofuera.features.misiones.DemoLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas.Estado
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

private typealias A = PoseCuerpo.Articulacion

class LagartijasTest {
    private val base = CATALOGO_MISIONES_DIARIAS.first { it.tipoMision == TipoMision.LAGARTIJAS }

    @Test
    fun `de pie es derecho y recargado, no acostado ni de cabeza`() {
        assertTrue(PosicionLagartijas.dePie(9.81f))
        assertTrue(PosicionLagartijas.dePie(8.0f)) // ~35° de inclinación
        assertFalse(PosicionLagartijas.dePie(6.0f)) // muy acostado
        assertFalse(PosicionLagartijas.dePie(0f)) // en el piso
        assertFalse(PosicionLagartijas.dePie(-9.81f)) // de cabeza
    }

    // region Cuerpo (iOS: `DemoLagartijasTests`)

    /** La demo pasa por el contador real: cada bajada y subida del esqueleto es una lagartija. */
    @Test
    fun `iOS - el esqueleto de la demo cuenta con el contador real`() {
        val contador = ContadorLagartijasCuerpo()
        var reps = 0
        var t = 0.0
        repeat(3) {
            for (bajada in listOf(0.0, 0.5, 1.0, 1.0, 0.5, 0.0, 0.0)) {
                if (contador.registrar(DemoLagartijas.pose(bajada), t)) reps++
                t += 0.2
            }
        }
        assertEquals(3, reps)
    }

    @Test
    fun `iOS - basta un brazo sin cabeza ni piernas`() {
        val puntos = DemoLagartijas.pose(0.0).puntos.toMutableMap()
        assertTrue(puntos[A.TOBILLO_IZQ] == null && puntos[A.RODILLA_IZQ] == null)
        // Agachar la cabeza: sin cabeza ni cuello sigue contando.
        puntos.remove(A.CABEZA)
        puntos.remove(A.CUELLO)
        assertTrue(PoseCuerpo(puntos).cuerpoVisible)
        // Con un solo brazo (hombro y mano del mismo lado) también.
        puntos.remove(A.HOMBRO_IZQ)
        puntos.remove(A.MUNECA_IZQ)
        assertTrue(PoseCuerpo(puntos).cuerpoVisible)
        assertNotNull(PoseCuerpo(puntos).alturaHombrosSobreManos)
        // Hombro de un lado y mano del otro no forman un brazo.
        puntos.remove(A.MUNECA_DER)
        puntos.remove(A.CODO_DER)
        puntos[A.MUNECA_IZQ] = PuntoPose(0.3f, 0.74f)
        assertFalse(PoseCuerpo(puntos).cuerpoVisible)
    }

    @Test
    fun `iOS - si se pierde la deteccion abajo igual cuenta`() {
        val contador = ContadorLagartijasCuerpo()
        var reps = 0
        var t = 0.0
        repeat(3) {
            // Baja, se pierde en lo más bajo (la cara pegada al piso) y vuelve a verse al subir.
            val cuadros: List<PoseCuerpo?> = listOf(0.0, 0.4, 0.8).map { DemoLagartijas.pose(it) } + listOf(null, null, null) +
                listOf(0.5, 0.0, 0.0).map { DemoLagartijas.pose(it) }
            for (cuadro in cuadros) {
                if (contador.registrar(cuadro, t)) reps++
                t += 0.2
            }
        }
        assertEquals(3, reps)
    }

    @Test
    fun `iOS - sin manos usa los codos`() {
        val conManos = DemoLagartijas.pose(0.0).alturaHombrosSobreManos!!
        val sinManos = PoseCuerpo(DemoLagartijas.pose(0.0).puntos - A.MUNECA_IZQ - A.MUNECA_DER)
        // El codo va a media altura del brazo: la medida se parece a la de las manos.
        assertTrue(abs(sinManos.alturaHombrosSobreManos!! - conManos) < 0.08f)
    }

    @Test
    fun `iOS - si te alejas a media serie sigue contando`() {
        val contador = ContadorLagartijasCuerpo()
        var reps = 0
        var t = 0.0
        // A media serie te alejas: todo se ve más chico. A lo más se pierde la primera de lejos.
        for (escala in listOf(1.0f, 1.0f, 0.6f, 0.6f, 0.6f)) {
            for (bajada in listOf(0.0, 0.5, 1.0, 1.0, 0.5, 0.0, 0.0)) {
                val pose = PoseCuerpo(DemoLagartijas.pose(bajada).puntos.mapValues { (_, p) -> PuntoPose(p.x, 0.5f + (p.y - 0.5f) * escala) })
                if (contador.registrar(pose, t)) reps++
                t += 0.25
            }
        }
        assertTrue(reps >= 4)
    }

    @Test
    fun `iOS - perder la pose un momento no cuenta ni reinicia`() {
        val contador = ContadorLagartijasCuerpo()
        var reps = 0
        var t = 0.0
        for (bajada in listOf(0.0, 0.5, 1.0, 1.0)) {
            if (contador.registrar(DemoLagartijas.pose(bajada), t)) reps++
            t += 0.2
        }
        assertFalse(contador.registrar(null, t))
        for (bajada in listOf(0.5, 0.0, 0.0)) {
            t += 0.2
            if (contador.registrar(DemoLagartijas.pose(bajada), t)) reps++
        }
        assertEquals(1, reps)
    }

    // endregion

    @Test
    fun `con meta se completa al llegar y paga una vez`() {
        var s = SesionLagartijas.para(base.copy(configuracion = ConfiguracionMision(repeticionesObjetivo = 2)))
        assertEquals(Estado.VERIFICANDO_POSICION, s.estado)
        assertEquals(s, s.iniciar()) // sin el celular de pie no empieza
        s = s.posicion(false)
        assertEquals(Estado.POSICION_INVALIDA, s.estado)
        s = s.posicion(true).iniciar()
        assertTrue(s.enCurso)
        s = s.posicion(false).repeticion() // ya empezada, levantarlo no la detiene
        assertTrue(s.enCurso)
        s = s.repeticion()
        assertTrue(s.completado)
        assertEquals(1, s.unidadesRecompensa)
        assertEquals(s, s.repeticion())
    }

    @Test
    fun `con tiempo cuenta las que salgan y paga cada una`() {
        var s = SesionLagartijas.para(base.copy(configuracion = ConfiguracionMision(duracionSegundos = 3)))
        s = s.posicion(true).iniciar().repeticion().segundo().repeticion().segundo()
        assertEquals(1, s.restante)
        assertTrue(s.enCurso)
        s = s.segundo()
        assertTrue(s.completado)
        assertEquals(2, s.unidadesRecompensa)
        assertEquals("¡Tiempo! Hiciste 2 repeticiones 💪", s.mensajeCompletado)
    }

    @Test
    fun `con tiempo y series de 5 paga solo las series completas`() {
        var s = SesionLagartijas.para(base.copy(configuracion = ConfiguracionMision(duracionSegundos = 60, repeticionesPorUnidad = 5)))
        s = s.posicion(true).iniciar()
        repeat(4) { s = s.repeticion() }
        assertEquals(0, s.unidadesRecompensa)
        repeat(8) { s = s.repeticion() }
        assertEquals(2, s.unidadesRecompensa) // 12 lagartijas = 2 series
    }

    @Test
    fun `la mision de TitoRito paga 1 de exp por lagartija en series de 5`() {
        val tito = CATALOGO_MISIONES_LIGA.first { it.id == 402 }
        assertEquals(5, tito.configuracion.repeticionesPorUnidad)
        assertEquals(5, tito.recompensa.exp)
    }
}
