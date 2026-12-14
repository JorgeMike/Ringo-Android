package com.rudoestudio.tiempofuera.features.bloqueo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** M12.1: cuándo mandar a Ajustes porque Android ya no muestra el diálogo. */
class PedirNotificacionesTest {
    @Test
    fun `solo va a Ajustes si Android ya no muestra el dialogo`() {
        assertFalse(dialogoBloqueado(concedido = true, explicarAntes = false, explicarDespues = false))
        assertFalse(dialogoBloqueado(concedido = false, explicarAntes = false, explicarDespues = true)) // primer "no"
        assertFalse(dialogoBloqueado(concedido = false, explicarAntes = true, explicarDespues = false)) // segundo "no"
        assertTrue(dialogoBloqueado(concedido = false, explicarAntes = false, explicarDespues = false))
    }
}
