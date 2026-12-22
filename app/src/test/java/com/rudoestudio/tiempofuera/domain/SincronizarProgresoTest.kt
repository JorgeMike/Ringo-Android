package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.onboarding.ProgresoLigaRemoto
import com.rudoestudio.tiempofuera.domain.sincronizacion.ProgresoLocal
import com.rudoestudio.tiempofuera.domain.sincronizacion.ProgresoUsuarioRemoto
import com.rudoestudio.tiempofuera.domain.sincronizacion.SincronizacionProgreso
import com.rudoestudio.tiempofuera.domain.sincronizacion.SincronizarProgresoUseCase
import com.rudoestudio.tiempofuera.domain.sincronizacion.huella
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/** Subir al salir (M16.13). Casos de `SincronizarProgresoUseCaseTests` de iOS. */
class SincronizarProgresoTest {
    private val perfiles = PerfilesFake()
    private val api = ApiFake()
    private val registro = RegistroSubidasFake()
    private val sincronizar = SincronizarProgresoUseCase(ProgresoLocal(perfiles, LuchadoresFake(), ProgresoLigasFake(), reloj()), api, registro)

    @Test
    fun `iOS - sin cambios no vuelve a subir`() = runTest {
        assertTrue(sincronizar.subirSiHayCambios())
        assertFalse(sincronizar.subirSiHayCambios())
        assertEquals(1, api.sincronizaciones)

        perfiles.actual = perfiles.actual.copy(puntosPoder = perfiles.actual.puntosPoder + 1)
        assertTrue(sincronizar.subirSiHayCambios())
        assertEquals(2, api.sincronizaciones)
    }

    @Test
    fun `iOS - si falla la subida se reintenta la siguiente vez`() = runTest {
        api.falla = IOException("sin internet")
        try {
            sincronizar.subirSiHayCambios()
            fail()
        } catch (_: IOException) {
            // esperado
        }
        api.falla = null
        assertTrue(sincronizar.subirSiHayCambios())
        assertEquals(2, api.sincronizaciones)
    }

    @Test
    fun `el boton del perfil tambien cuenta como subida`() = runTest {
        sincronizar()
        assertFalse(sincronizar.subirSiHayCambios())
        assertEquals(1, api.sincronizaciones)
    }

    @Test
    fun `la huella no depende del orden`() {
        val progreso = ProgresoUsuarioRemoto(1, 2, 3, 4, 0, null)
        val a = SincronizacionProgreso(listOf(ProgresoLigaRemoto(1, 1.0, 2, setOf(0, 1)), ProgresoLigaRemoto(2, 0.0, 0, emptySet())), emptyList(), progreso)
        val b = SincronizacionProgreso(listOf(ProgresoLigaRemoto(2, 0.0, 0, emptySet()), ProgresoLigaRemoto(1, 1.0, 2, setOf(1, 0))), emptyList(), progreso)
        assertEquals(a.huella(), b.huella())
        assertNotEquals(a.huella(), a.copy(progreso = progreso.copy(monedas = 4)).huella())
    }
}
