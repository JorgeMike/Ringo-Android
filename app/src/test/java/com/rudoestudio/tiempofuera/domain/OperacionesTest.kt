package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_ANDROID
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.data.catalogo.PRIMER_ID_ANDROID
import com.rudoestudio.tiempofuera.domain.misiones.DificultadMinijuego
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.JuegoOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.NivelOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.Operacion
import com.rudoestudio.tiempofuera.domain.misiones.Operador
import com.rudoestudio.tiempofuera.domain.misiones.PartidaOperaciones
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Misión de operaciones (solo Android, 18/12/2026). */
class OperacionesTest {
    private val azar = Random(7)

    @Test
    fun `nunca da resultados negativos ni operaciones fuera de su nivel`() {
        NivelOperaciones.entries.forEach { nivel ->
            val operaciones = List(2_000) { JuegoOperaciones.generar(nivel, azar) }
            assertEquals("salen los tres operadores en $nivel", Operador.entries.toSet(), operaciones.map { it.operador }.toSet())
            operaciones.forEach { op ->
                assertTrue("$op", op.resultado >= 1)
                assertTrue("$op", op.resultado.toString().length <= JuegoOperaciones.MAXIMO_DIGITOS)
                when (nivel) {
                    NivelOperaciones.FACIL -> {
                        assertTrue("$op", op.a <= 20 && op.b <= 20)
                        if (op.operador == Operador.MULTIPLICACION) assertTrue("$op", op.a in 2..5)
                    }
                    NivelOperaciones.MEDIO -> {
                        assertTrue("$op", op.a <= 99 && op.b <= 99)
                        if (op.operador == Operador.MULTIPLICACION) assertTrue("$op", op.a <= 9 && op.b <= 9)
                    }
                    NivelOperaciones.DIFICIL -> if (op.operador == Operador.MULTIPLICACION) {
                        assertTrue("$op", op.a in 12..99 && op.b in 3..9)
                    } else {
                        assertTrue("$op", op.a >= 100 && op.b >= 100)
                    }
                }
            }
        }
    }

    @Test
    fun `no repite la misma operacion seguida`() {
        var anterior = JuegoOperaciones.generar(NivelOperaciones.FACIL, azar)
        repeat(500) {
            val nueva = JuegoOperaciones.generar(NivelOperaciones.FACIL, azar, anterior)
            assertNotEquals(anterior, nueva)
            anterior = nueva
        }
    }

    @Test
    fun `resultado y texto`() {
        assertEquals(161, Operacion(23, 7, Operador.MULTIPLICACION).resultado)
        assertEquals(16, Operacion(23, 7, Operador.RESTA).resultado)
        assertEquals("23 × 7", Operacion(23, 7, Operador.MULTIPLICACION).texto)
        assertEquals("23 menos 7", Operacion(23, 7, Operador.RESTA).textoHablado)
    }

    @Test
    fun `hacen falta 3 buenas y los errores no cuentan`() {
        val mision = CATALOGO_MISIONES_ANDROID.first()
        var partida = PartidaOperaciones.nueva(mision, azar)
        assertEquals(3, partida.objetivo)

        val (bien, conError) = partida.responder(partida.actual.resultado + 1)
        assertFalse(bien)
        assertEquals(0, conError.aciertos)
        assertEquals(1, conError.fallos)
        partida = conError.siguiente(azar)

        repeat(3) {
            val (ok, nueva) = partida.responder(partida.actual.resultado)
            assertTrue(ok)
            partida = nueva.siguiente(azar)
        }
        assertTrue(partida.completada)
        assertEquals(3, partida.aciertos)
    }

    @Test
    fun `el catalogo de Android no choca con el de iOS`() {
        val ios = (CATALOGO_MISIONES_DIARIAS + CATALOGO_MISIONES_LIGA).map { it.id }.toSet()
        val android = CATALOGO_MISIONES_ANDROID.map { it.id }
        assertEquals(android.size, android.toSet().size)
        assertTrue(android.all { it >= PRIMER_ID_ANDROID && it !in ios })
        assertTrue(ios.all { it < PRIMER_ID_ANDROID })
        assertEquals(NivelOperaciones.entries.toSet(), CATALOGO_MISIONES_ANDROID.mapNotNull { it.configuracion.nivelOperaciones }.toSet())
        CATALOGO_MISIONES_ANDROID.forEach {
            assertEquals(TipoMision.OPERACIONES, it.tipoMision)
            assertEquals(DivisionMision.JUEGOS_MENTALES, it.division)
            assertTrue(it.tipoPersonalidad != null)
        }
    }

    @Test
    fun `si se acaba el tiempo cuenta como fallo y no como acierto`() {
        val partida = PartidaOperaciones(NivelOperaciones.FACIL, objetivo = 3, actual = Operacion(2, 3, Operador.SUMA))
        val agotada = partida.agotarTiempo()
        assertEquals(0, agotada.aciertos)
        assertEquals(1, agotada.fallos)
        assertFalse(agotada.completada)
        assertNotEquals(agotada.actual, agotada.siguiente(azar).actual)
    }

    @Test
    fun `con practica las cuentas suben de nivel y tienen mas tiempo`() {
        val facil = CATALOGO_MISIONES_ANDROID.first { it.id == 9001 }
        fun de(nivel: Double, mision: com.rudoestudio.tiempofuera.domain.misiones.Mision = facil) = DificultadMinijuego.Operaciones.de(nivel, mision)
        assertEquals(DificultadMinijuego.Operaciones(NivelOperaciones.FACIL, 15), de(0.0))
        assertEquals(DificultadMinijuego.Operaciones(NivelOperaciones.FACIL, 15), de(2.5))
        assertEquals(DificultadMinijuego.Operaciones(NivelOperaciones.MEDIO, 25), de(3.0))
        assertEquals(DificultadMinijuego.Operaciones(NivelOperaciones.DIFICIL, 40), de(10.0))
        assertEquals(NivelOperaciones.DIFICIL, de(500.0).nivel)
        // La misión de nivel medio (herramientas de prueba) arranca en medio.
        assertEquals(NivelOperaciones.DIFICIL, de(3.0, CATALOGO_MISIONES_ANDROID.first { it.id == 9002 }).nivel)
        assertEquals(NivelOperaciones.MEDIO, PartidaOperaciones.nueva(facil, azar, nivel = NivelOperaciones.MEDIO).nivel)
    }
}
