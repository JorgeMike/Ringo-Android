package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.domain.ligas.ConstanciaBarrera
import com.rudoestudio.tiempofuera.domain.ligas.NivelLigaFactory
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.ligas.RendimientoDiario
import com.rudoestudio.tiempofuera.domain.ligas.consuelo
import com.rudoestudio.tiempofuera.domain.ligas.diasCumplidos
import com.rudoestudio.tiempofuera.domain.ligas.racha
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** La economía de hábitos de iOS 1.2. En iOS: `EconomiaHabitoTests`. */
class EconomiaHabitoTest {

    private fun exp(id: Int): Int = CATALOGO_MISIONES_LIGA.first { it.id == id }.recompensa.exp ?: 0

    /** `LigaSeedData.exp(minutos:)` de iOS: 2 EXP por minuto × 1.5 (hábito activo). */
    private fun expDeMinutos(minutos: Double): Int = max((minutos * 2 * 1.5).roundToInt(), 1)

    // region T1 · Tabla de minutos de hábito (viene en el catálogo)

    @Test
    fun `los atajos ya no pagan mas que el habito`() {
        assertTrue(exp(103) < exp(101)) // medio minuto de secuencia contra 5 de lectura
        assertTrue(exp(403) > exp(402) * 3) // 45 min de entrenamiento contra 15 lagartijas
    }

    @Test
    fun `concentrarse vale lo mismo que moverse`() {
        fun porMinuto(id: Int, minutos: Double) = exp(id) / minutos
        assertEquals(porMinuto(403, 45.0), porMinuto(101, 5.0), 0.0)
        assertEquals(porMinuto(403, 45.0), porMinuto(301, 5.0), 0.0)
        assertEquals(porMinuto(403, 45.0), porMinuto(303, 5.0), 0.0)
        assertEquals(exp(101) * 2, exp(404)) // 1 km = 10 min de hábito
        assertTrue(porMinuto(204, 60.0) < porMinuto(101, 5.0)) // lo pasivo paga menos
    }

    // endregion

    // region T2 · Rendimiento decreciente del día

    @Test
    fun `los tramos del dia`() {
        assertEquals(45.0, RendimientoDiario.expOtorgada(45.0, 0.0), 0.0)
        assertEquals(15.0, RendimientoDiario.expOtorgada(30.0, 45.0), 0.0)
        assertEquals(1.0, RendimientoDiario.expOtorgada(10.0, 90.0), 1e-9)
        assertEquals(30.0, RendimientoDiario.expOtorgada(40.0, 25.0), 0.0) // cruza tramos: 20 + 10
    }

    @Test
    fun `tres horas en un dia valen menos que una hora tres dias`() {
        val unaHora = expDeMinutos(60.0).toDouble()
        val atracon = RendimientoDiario.expOtorgada(unaHora * 3, 0.0)
        val constancia = RendimientoDiario.expOtorgada(unaHora, 0.0) * 3
        assertTrue(atracon < constancia)
    }

    // endregion

    // region T4 · Progreso mínimo garantizado

    @Test
    fun `el primer habito del dia siempre da al menos el minimo`() {
        assertEquals(RendimientoDiario.MINIMO_PRIMER_HABITO, RendimientoDiario.expOtorgada(6.0, 0.0), 0.0)
        assertEquals(6.0, RendimientoDiario.expOtorgada(6.0, 6.0), 0.0)
        assertEquals(0.0, RendimientoDiario.expOtorgada(0.0, 0.0), 0.0)
    }

    // endregion

    // region T5 / T6 · Constancia y racha por liga

    private val hoy = LocalDate.of(2026, 11, 13)

    @Test
    fun `la racha de liga cuenta dias seguidos y sigue viva hasta que acabe el dia`() = runTest {
        val repo = ExpDiariaFake()
        // Cumplió hace 1, 2 y 4 días (falló hace 3); hoy todavía no.
        listOf(1L, 2L, 4L).forEach { repo.sumar(10.0, 1, hoy.minusDays(it)) }

        assertEquals(2, repo.racha(1, hoy))
        assertEquals(2, repo.diasCumplidos(1, ConstanciaBarrera.VENTANA, hoy))
        assertEquals(0, repo.racha(2, hoy))
        assertFalse(ConstanciaBarrera.puedePelear(2))
        assertEquals("Cumple tu hábito 3 de los últimos 4 días para pelear · llevas 2", ConstanciaBarrera.texto(2))

        repo.sumar(10.0, 1, hoy)
        assertEquals(3, repo.racha(1, hoy))
        val dias = repo.diasCumplidos(1, ConstanciaBarrera.VENTANA, hoy)
        assertEquals(ConstanciaBarrera.DIAS, dias) // 3 de los últimos 4: la barrera se abre
        assertTrue(ConstanciaBarrera.puedePelear(dias))
        assertNull(ConstanciaBarrera.texto(dias))
    }

    @Test
    fun `perder la pelea da la mitad sin sobres ni protector`() {
        val consuelo = RecompensaNivel(puntosPoder = 31, monedas = 50, sobres = listOf(Rareza.RARO), protectorRacha = true).consuelo
        assertEquals(15, consuelo.puntosPoder)
        assertEquals(25, consuelo.monedas)
        assertTrue(consuelo.sobres.isEmpty())
        assertFalse(consuelo.protectorRacha)
    }

    // endregion

    // region T3 · Una liga dura lo que tarda en formarse un hábito

    private fun diasHastaNivel100(minutosPorDia: Double): Int {
        val meta = NivelLigaFactory.expRequerida(NivelLigaFactory.TOTAL_NIVELES)
        val porDia = RendimientoDiario.expOtorgada(expDeMinutos(minutosPorDia).toDouble(), 0.0)
        return ceil(meta / porDia).toInt()
    }

    @Test
    fun `una practica diaria tipica termina la liga en tres o cuatro meses`() {
        assertEquals(5969.0, NivelLigaFactory.expRequerida(100), 0.0) // la cifra del plan de iOS
        val quince = diasHastaNivel100(15.0)
        val treinta = diasHastaNivel100(30.0)
        val sesenta = diasHastaNivel100(60.0)
        assertTrue("15 min/día: $quince días", quince in 85..140)
        assertTrue("30 min/día: $treinta días", treinta in 85..140)
        assertTrue("60 min/día: $sesenta días", sesenta >= 60)
    }

    @Test
    fun `los primeros niveles siguen saliendo rapido`() {
        val porDia = RendimientoDiario.expOtorgada(expDeMinutos(15.0).toDouble(), 0.0)
        assertTrue(NivelLigaFactory.expRequerida(10) / porDia <= 3)
    }

    // endregion
}
