package com.rudoestudio.tiempofuera.features.recompensas

import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** M9.2: el festejo espera a la animación de cobro. */
@OptIn(ExperimentalCoroutinesApi::class)
class PresentadorRecompensasTest {
    private val presentador = PresentadorRecompensas()
    private val flujo = FlujoRecompensa.SobrePersonaje(Rareza.RARO)

    @Test
    fun `espera la animacion antes de festejar`() = runTest {
        launch { presentador.presentarTras(430, flujo) }
        advanceTimeBy(400)
        assertNull(presentador.flujo.value)
        advanceUntilIdle()
        assertEquals(flujo, presentador.flujo.value)
    }

    @Test
    fun `salir de la pantalla a media animacion no pierde los sobres`() = runTest {
        val pantalla = launch { presentador.presentarTras(430, flujo) }
        runCurrent()
        pantalla.cancel()
        advanceUntilIdle()
        assertEquals(flujo, presentador.flujo.value)
    }

    @Test
    fun `la liga por abrir es solo de la mision que se festeja`() {
        presentador.presentar(flujo, ligaSubida = 2)
        assertEquals(2, presentador.ligaSubida)
        presentador.presentar(flujo)
        assertNull(presentador.ligaSubida)
    }
}
