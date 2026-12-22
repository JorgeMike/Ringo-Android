package com.rudoestudio.tiempofuera.features.home

import com.rudoestudio.tiempofuera.domain.habitos.ResumenSemanal
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** El cartel del resumen semanal (M16.11): quién ganó y cómo se cuenta. En iOS: `ResumenSemanalView`. */
class ResumenSemanalCartelTest {
    private val domingo = LocalDate.of(2026, 12, 13)

    private fun resumen(uso: Int, anterior: Int?) =
        ResumenSemanal(domingo, uso, anterior, diasSinLimite = 4, diasConDatos = 7, mejorDia = null, diasRacha = 3)

    @Test
    fun elResultadoSaleDeLosMinutosRecuperados() {
        assertEquals(ResultadoSemana.GANASTE, ResultadoSemana.de(resumen(640, 790)))
        assertEquals(ResultadoSemana.REVANCHA, ResultadoSemana.de(resumen(910, 700)))
        assertEquals(ResultadoSemana.EMPATE, ResultadoSemana.de(resumen(700, 700)))
        assertEquals(ResultadoSemana.PRIMERA, ResultadoSemana.de(resumen(520, null)))
    }

    @Test
    fun elMarcadorNoRegaña() {
        assertEquals("Le ganaste 2 h 30 min al celular", marcadorSemana(resumen(640, 790)))
        assertEquals("Se te fueron 3 h 30 min de más, pero aguantaste 4 días", marcadorSemana(resumen(910, 700)))
        assertEquals("Mismo tiempo que la semana pasada", marcadorSemana(resumen(700, 700)))
    }

    @Test
    fun laBandaVaDelLunesAlDomingo() {
        assertEquals("7 – 13 dic", rangoSemana(domingo))
        assertEquals("28 – 3 ene", rangoSemana(LocalDate.of(2027, 1, 3)))
    }
}
