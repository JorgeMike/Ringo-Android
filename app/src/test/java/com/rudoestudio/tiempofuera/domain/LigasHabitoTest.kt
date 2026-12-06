package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LIGAS
import com.rudoestudio.tiempofuera.domain.ligas.EvaluadorProgresoLiga
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadas
import com.rudoestudio.tiempofuera.domain.ligas.NivelLigaFactory
import com.rudoestudio.tiempofuera.domain.ligas.PresentacionMisionLiga
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import com.rudoestudio.tiempofuera.domain.ligas.TramoLiga
import com.rudoestudio.tiempofuera.domain.ligas.cargarOMigrar
import com.rudoestudio.tiempofuera.domain.ligas.estaDesbloqueada
import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ligas de iOS 1.2 (M15.6). Los casos salen de `TramoLigaTests`, `LigasDesbloqueadasTests` y `BotonMisionLigaTests`. */
class LigasHabitoTest {

    // region Tramos

    @Test
    fun `iOS - cinco tramos que cierran en cada barrera sin huecos`() {
        val tramos = TramoLiga.tramos(1)
        assertEquals(listOf(1..10, 11..25, 26..50, 51..75, 76..100), tramos.map { it.niveles })
        assertTrue(tramos.all { NivelLigaFactory.esNivelBarrera(it.barreraId) })
    }

    @Test
    fun `iOS - cada liga tiene sus propios nombres`() {
        assertEquals("La Arena del Códice", TramoLiga.de(30, 1)?.nombre)
        assertEquals("Entrenamiento al Alba", TramoLiga.de(11, 4)?.nombre)
        assertEquals("El Gimnasio del Barrio", TramoLiga.de(10, 4)?.nombre)
        assertEquals(4, (1..4).map { TramoLiga.tramos(it)[0].nombre }.toSet().size)
    }

    @Test
    fun `un tramo se supera con su barrera y se abre con la anterior`() {
        val (primero, segundo) = TramoLiga.tramos(2)
        val inicio = ProgresoUsuarioLiga(2)
        assertFalse(TramoLiga.cerrado(primero, inicio))
        assertTrue(TramoLiga.cerrado(segundo, inicio))
        val vencida = inicio.copy(nivelesDesbloqueados = setOf(10))
        assertTrue(TramoLiga.superado(primero, vencida))
        assertFalse(TramoLiga.cerrado(segundo, vencida))
    }

    @Test
    fun `iOS 1_2 - el camino deja ver dos niveles del tramo siguiente`() {
        val niveles = DatosPreview.ligas.first().niveles(kotlin.random.Random(1))
        assertEquals(12, EvaluadorProgresoLiga.nivelesVisibles(niveles, ProgresoUsuarioLiga(1)).last().id)
        assertEquals(100, EvaluadorProgresoLiga.nivelesVisibles(niveles, ProgresoUsuarioLiga(1, nivelesDesbloqueados = setOf(10, 25, 50, 75))).last().id)
    }

    // endregion

    // region Ligas desbloqueadas

    private fun progreso(liga: Int, exp: Double) = ProgresoUsuarioLiga(liga, totalExp = exp)

    @Test
    fun `iOS - preselecciona sus divisiones y las ligas con avance`() {
        val seleccion = LigasDesbloqueadas.preseleccion(
            divisiones = setOf(DivisionMision.LECTURA, DivisionMision.CONECTAR),
            progresos = listOf(progreso(4, 30.0), progreso(3, 0.0)),
        )
        assertEquals(setOf(1, 4), seleccion)
    }

    @Test
    fun `iOS - quien termino antes conserva solo las ligas con avance`() = runTest {
        val progresos = ProgresoLigasFake().apply { guardarProgreso(progreso(2, 50.0)) }
        val repo = LigasDesbloqueadasFake()
        assertTrue(repo.estaDesbloqueada(3)) // sin elección guardada, todo abierto (como antes)

        assertEquals(setOf(2), repo.cargarOMigrar(DatosPreview.ligas, progresos))
        assertEquals(setOf(2), repo.ids)
        assertFalse(repo.estaDesbloqueada(3))

        // Ya guardada, no se vuelve a calcular.
        progresos.guardarProgreso(progreso(3, 10.0))
        assertEquals(setOf(2), repo.cargarOMigrar(DatosPreview.ligas, progresos))
    }

    // endregion

    // region Botón de misión de liga

    @Test
    fun `iOS - cada mision de liga tiene su accion escrita`() {
        for (id in CATALOGO_LIGAS.flatMap { it.misionIds }) {
            val mision = Mision(id, "Sin acción", "", RecompensaMision(exp = 10), "", ConfiguracionMision())
            assertNotEquals("Falta la acción de la misión $id", "SIN ACCIÓN", PresentacionMisionLiga.para(mision).accion)
        }
    }

    @Test
    fun `iOS - el pago dice cada cuanto y si se cuenta sola`() {
        val lectura = PresentacionMisionLiga("LEE 5 MIN", DivisionMision.LECTURA, "por cada 5 min")
        assertEquals("+10 EXP por cada 5 min", lectura.pago(10, seCuentaSola = false))
        assertEquals("Se cuenta sola · +10 EXP por cada 5 min", lectura.pago(10, seCuentaSola = true))
        assertEquals("+35 EXP", PresentacionMisionLiga("CORRE 1 KM", DivisionMision.EJERCICIO, null).pago(35, seCuentaSola = false))
        assertNull(PresentacionMisionLiga("X", DivisionMision.EJERCICIO, null).unidad)
    }

    // endregion
}
