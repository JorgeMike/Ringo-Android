package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.perfil.BorradorDatosLocales
import com.rudoestudio.tiempofuera.domain.perfil.BorrarCuentaUseCase
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientoSensiblesUseCase
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientosRepository
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** Borrar cuenta (M15.14) y consentimiento de datos sensibles (M15.13). En iOS: `ConsentimientoSensiblesUseCaseTests`. */
class PrivacidadTest {
    private val api = ApiFake()

    private class ConsentimientosFake : ConsentimientosRepository {
        val llaves = mutableSetOf<String>()
        override suspend fun autorizados() = llaves.toSet()
        override suspend fun guardar(llave: String) {
            llaves += llave
        }
    }

    private class BorradorFake : BorradorDatosLocales {
        var borrado = false
        override fun borrarTodo() {
            borrado = true
        }
    }

    @Test
    fun `solo queda autorizado si el servidor guardo la evidencia`() = runTest {
        val repo = ConsentimientosFake()
        val consentimientos = ConsentimientoSensiblesUseCase(api, repo)
        api.falla = IOException("sin red")
        try {
            consentimientos.autorizar(TratamientoSensible.LAGARTIJAS)
            fail()
        } catch (e: IOException) {
            // esperado
        }
        assertFalse(consentimientos.estaAutorizado(TratamientoSensible.LAGARTIJAS))

        api.falla = null
        consentimientos.autorizar(TratamientoSensible.LAGARTIJAS)
        assertTrue(consentimientos.estaAutorizado(TratamientoSensible.LAGARTIJAS))
        assertFalse(consentimientos.estaAutorizado(TratamientoSensible.SUENO))
        assertEquals(listOf("lagartijas" to TratamientoSensible.VERSION_AVISO), api.consentimientos)
    }

    @Test
    fun `un aviso nuevo deja sin autorizar lo anterior`() = runTest {
        val repo = ConsentimientosFake().apply { llaves += "sueno@aviso-viejo" }
        assertFalse(ConsentimientoSensiblesUseCase(api, repo).estaAutorizado(TratamientoSensible.SUENO))
    }

    @Test
    fun `que misiones piden consentimiento`() {
        assertEquals(TratamientoSensible.LAGARTIJAS, TratamientoSensible.de(TipoMision.LAGARTIJAS))
        assertEquals(TratamientoSensible.CARRERA, TratamientoSensible.de(TipoMision.CARRERA))
        assertNull(TratamientoSensible.de(TipoMision.TIEMPO))
        assertNull(TratamientoSensible.de(null))
    }

    @Test
    fun `borrar cuenta toca lo local solo si el servidor la borro`() = runTest {
        val borrador = BorradorFake()
        val borrar = BorrarCuentaUseCase(api, borrador)
        api.falla = IOException("sin red")
        try {
            borrar.borrarEnServidor()
            fail()
        } catch (e: IOException) {
            // esperado
        }
        assertFalse(api.cuentaBorrada)
        assertFalse(borrador.borrado)

        api.falla = null
        borrar.borrarEnServidor()
        assertTrue(api.cuentaBorrada)
        borrar.borrarDatosLocales()
        assertTrue(borrador.borrado)
    }
}
