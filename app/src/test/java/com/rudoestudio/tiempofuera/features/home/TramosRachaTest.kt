package com.rudoestudio.tiempofuera.features.home

import org.junit.Assert.assertEquals
import org.junit.Test

/** Las franjas del calendario de racha (iOS 1.2: `RachaStatsView.tramos`). */
class TramosRachaTest {
    @Test
    fun `una semana sin dias invicto no lleva franjas`() {
        assertEquals(emptyList<IntRange>(), tramos(List(7) { false }))
    }

    @Test
    fun `los dias seguidos van en una sola franja`() {
        val activos = listOf(false, true, true, true, false, true, false)
        assertEquals(listOf(1..3, 5..5), tramos(activos))
    }

    @Test
    fun `una franja puede llegar hasta el ultimo dia`() {
        val activos = listOf(true, false, false, false, true, true, true)
        assertEquals(listOf(0..0, 4..6), tramos(activos))
    }
}
