package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.DificultadMinijuego
import com.rudoestudio.tiempofuera.domain.misiones.NivelMinijuegoUseCase
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Los de `DificultadMinijuegoTests` de iOS. */
class MinijuegosTest {
    private val hoy = LocalDate.of(2026, 12, 11)

    private fun hace(dias: IntRange) = dias.map { hoy.minusDays(it.toLong()) }

    private fun nivel(propios: List<LocalDate>, otros: List<LocalDate> = emptyList()) =
        DificultadMinijuego.nivel(propios, propios + otros, hoy)

    @Test
    fun `iOS - sube uno por dia jugado, no por partida`() {
        assertEquals(0.0, nivel(emptyList()), 0.0)
        assertEquals(5.0, nivel(hace(0..4)), 0.0)
        assertEquals(1.0, nivel(listOf(hoy, hoy)), 0.0)
    }

    @Test
    fun `iOS - unos dias libres no bajan el nivel y despues baja poco a poco`() {
        assertEquals(5.0, nivel(hace(3..7)), 0.0) // 2 días en blanco: dentro de la gracia
        assertEquals(3.5, nivel(hace(6..10)), 0.0) // 5 en blanco, 3 fuera de la gracia
        assertEquals(0.0, nivel(hace(60..60)), 0.0)
        assertEquals(5.0, nivel(hace(6..10), otros = hace(1..1) + hace(3..3)), 0.0) // jugar el otro evita que baje
    }

    @Test
    fun `iOS - la amplitud crece sin tope pero cada vez mas espaciada`() {
        val saltos = (0..200).map { DificultadMinijuego.amplitudExtra(it.toDouble()) }
        assertEquals(saltos.sorted(), saltos)
        assertEquals(listOf(1, 2, 3, 70), listOf(2, 8, 18, 10_000).map { DificultadMinijuego.amplitudExtra(it.toDouble()) })
    }

    @Test
    fun `iOS - con practica la secuencia tiene mas tambores y va mas rapido`() = runTest {
        val base = ObtenerMinijuegosUseCase(MisionRepositoryCatalogo())().first { it.tipoMision == TipoMision.SECUENCIA }
        val mision = base.copy(configuracion = ConfiguracionMision(numTambores = 4))
        val inicio = DificultadMinijuego.Secuencia.de(0.0, mision)
        val avanzada = DificultadMinijuego.Secuencia.de(20.0, mision)
        assertEquals(DificultadMinijuego.Secuencia(longitudBase = 3, numeroTambores = 4, entrePasosMs = 650), inicio)
        assertEquals(455L, inicio.encendidoMs)
        assertEquals(6, avanzada.numeroTambores)
        assertEquals(6, avanzada.longitudBase)
        assertTrue(avanzada.entrePasosMs < inicio.entrePasosMs)
        assertEquals(400L, DificultadMinijuego.Secuencia.de(500.0, mision).entrePasosMs)
    }

    @Test
    fun `iOS - la escena suma figuras a las de la mision`() {
        assertEquals(3, DificultadMinijuego.figurasEscena(0.0, 3))
        assertEquals(5, DificultadMinijuego.figurasEscena(8.0, 3))
    }

    @Test
    fun `el nivel sale del historial de misiones completadas`() = runTest {
        val (escena, secuencia) = ObtenerMinijuegosUseCase(MisionRepositoryCatalogo())()
        val progreso = ProgresoDiarioFake()
        hace(0..2).forEach { progreso.guardarProgreso(ProgresoDiario(it, listOf(1001, secuencia.id))) }
        progreso.guardarProgreso(ProgresoDiario(hoy.minusDays(3), listOf(escena.id)))
        val nivel = NivelMinijuegoUseCase(MisionRepositoryCatalogo(), progreso, reloj(hoy))
        assertEquals(3.0, nivel(TipoMision.SECUENCIA), 0.0)
        assertEquals(1.0, nivel(TipoMision.ESCENA), 0.0)
    }

    @Test
    fun `operaciones es el tercer minijuego y su practica no cuida a los de memoria`() = runTest {
        val minijuegos = ObtenerMinijuegosUseCase(MisionRepositoryCatalogo())()
        assertEquals(listOf(TipoMision.ESCENA, TipoMision.SECUENCIA, TipoMision.OPERACIONES), minijuegos.map { it.tipoMision })
        val (escena, _, operaciones) = minijuegos
        assertEquals(9001, operaciones.id)
        val progreso = ProgresoDiarioFake()
        progreso.guardarProgreso(ProgresoDiario(hoy.minusDays(10), listOf(escena.id)))
        hace(0..2).forEach { progreso.guardarProgreso(ProgresoDiario(it, listOf(operaciones.id))) }
        val nivel = NivelMinijuegoUseCase(MisionRepositoryCatalogo(), progreso, reloj(hoy))
        assertEquals(3.0, nivel(TipoMision.OPERACIONES), 0.0)
        // 9 días en blanco para la escena: 7 fuera de la gracia la dejan en 0, aunque se jugó operaciones.
        assertEquals(0.0, nivel(TipoMision.ESCENA), 0.0)
    }
}
