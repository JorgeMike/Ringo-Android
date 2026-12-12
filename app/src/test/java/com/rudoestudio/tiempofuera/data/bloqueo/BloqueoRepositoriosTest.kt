package com.rudoestudio.tiempofuera.data.bloqueo

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.bloqueo.ErrorBloqueo
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.bloqueo.MotivoBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.SeleccionAppsGrupo
import com.rudoestudio.tiempofuera.domain.bloqueo.TiempoExtraAppsImpl
import com.rudoestudio.tiempofuera.domain.SuenoFake
import com.rudoestudio.tiempofuera.domain.reloj
import com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration
import java.time.LocalDate

class BloqueoRepositoriosTest {
    @get:Rule
    val carpeta = TemporaryFolder()

    private val alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val almacen by lazy { AlmacenJson(PreferenceDataStoreFactory.create(scope = alcance) { carpeta.newFile("juego.preferences_pb") }) }
    private val hoy = LocalDate.of(2026, 11, 13)
    private val mediodia = reloj(hoy, 12)

    @After
    fun cerrar() = alcance.cancel()

    @Test
    fun `bloquear sin apps o con duracion invalida falla`() = runTest {
        val selecciones = AppSelectionDataStore(almacen)
        val bloqueos = AppBlockingDataStore(almacen, selecciones, mediodia)
        try {
            bloqueos.iniciarBloqueo("distraccion", Duration.ofMinutes(10))
            fail()
        } catch (e: ErrorBloqueo.SinSeleccion) {
            // esperado
        }
        selecciones.guardarSeleccion(SeleccionAppsGrupo("distraccion", setOf("com.instagram")))
        try {
            bloqueos.iniciarBloqueo("distraccion", Duration.ofDays(1))
            fail()
        } catch (e: ErrorBloqueo.DuracionInvalida) {
            // esperado
        }
    }

    @Test
    fun `un bloqueo de mision vence solo y se limpia al revisarlo`() = runTest {
        val selecciones = AppSelectionDataStore(almacen)
        selecciones.guardarSeleccion(SeleccionAppsGrupo("distraccion", setOf("com.instagram")))
        AppBlockingDataStore(almacen, selecciones, mediodia).iniciarBloqueo("distraccion", Duration.ofMillis(1500))
        val fin = AppBlockingDataStore(almacen, selecciones, mediodia).misiones.first()["distraccion"]!!.fin
        assertEquals(mediodia.instant().plusSeconds(2), fin) // el fin se redondea hacia arriba

        assertTrue(AppBlockingDataStore(almacen, selecciones, mediodia).estaBloqueoRigidoActivo("distraccion"))
        val despues = AppBlockingDataStore(almacen, selecciones, reloj(hoy, 12, 1))
        assertFalse(despues.estaBloqueoRigidoActivo("distraccion"))
        assertTrue(despues.misiones.first().isEmpty())
    }

    @Test
    fun `usos detectados - uno por minuto como mucho y el ultimo siempre`() = runTest {
        val progreso = ProgresoSeguimientoDataStore(almacen, mediodia)
        val inicio = mediodia.instant()
        for (s in 0L..150L step 5) progreso.registrarUltimoUso("distraccion", inicio.plusSeconds(s))
        val p = progreso.obtener("distraccion")!!
        assertEquals(listOf(0L, 60L, 120L).map(inicio::plusSeconds), p.usosDetectados)
        assertEquals(inicio.plusSeconds(150), p.ultimoUsoEn)
    }

    @Test
    fun `tiempo extra activo hasta que vence`() = runTest {
        val selecciones = AppSelectionDataStore(almacen)
        val progreso = ProgresoSeguimientoDataStore(almacen, mediodia)
        val extra = TiempoExtraAppsImpl(AppBlockingDataStore(almacen, selecciones, mediodia), progreso, selecciones, SuenoFake(), mediodia)
        extra.otorgarTiempoExtra(BloqueoTiempoExtra("distraccion", esHorarioSueno = false), 900)
        extra.confirmarTiempoExtra("distraccion", 900, mediodia.instant())
        assertTrue(AppBlockingDataStore(almacen, selecciones, reloj(hoy, 12, 14)).tieneTiempoExtraActivo("distraccion"))
        assertFalse(AppBlockingDataStore(almacen, selecciones, reloj(hoy, 12, 15)).tieneTiempoExtraActivo("distraccion"))
        assertEquals(900L, progreso.obtener("distraccion")!!.segundosExtraOtorgados)
    }

    @Test
    fun `tiempo extra de noche - marca de sueno, reversion y compras del dia`() = runTest {
        val selecciones = AppSelectionDataStore(almacen)
        val repo = AppBlockingDataStore(almacen, selecciones, mediodia)
        repo.otorgarTiempoExtra("distraccion", 900, enHorarioSueno = true)
        assertEquals(setOf("distraccion"), repo.tiemposExtraSueno.first())
        // Uno nuevo por límite borra la marca: ese no levanta el sueño.
        repo.otorgarTiempoExtra("distraccion", 900, enHorarioSueno = false)
        assertTrue(repo.tiemposExtraSueno.first().isEmpty())

        repo.otorgarTiempoExtra("distraccion", 900, enHorarioSueno = true)
        repo.revertirTiempoExtra("distraccion")
        assertFalse(repo.tieneTiempoExtraActivo("distraccion"))
        assertTrue(repo.tiemposExtraSueno.first().isEmpty())

        repo.registrarCompraTiempoExtra(mediodia.instant().minus(Duration.ofDays(3))) // se olvida
        repo.registrarCompraTiempoExtra(mediodia.instant().minus(Duration.ofHours(13)))
        repo.registrarCompraTiempoExtra(mediodia.instant())
        assertEquals(1, repo.comprasTiempoExtra(mediodia.instant().minus(Duration.ofHours(1))))
        assertEquals(2, repo.comprasTiempoExtra(mediodia.instant().minus(Duration.ofDays(1))))
    }

    @Test
    fun `iOS - el horario de sueno le gana al limite para vender tiempo extra`() = runTest {
        val selecciones = AppSelectionDataStore(almacen)
        selecciones.guardarSeleccion(SeleccionAppsGrupo("distraccion", setOf("com.instagram")))
        val noche = reloj(hoy, 23, 30)
        val progreso = ProgresoSeguimientoDataStore(almacen, noche)
        progreso.marcarLimiteAlcanzado("educativas")
        val sueno = SuenoFake(ConfiguracionHabitoSueno(horaInicioDia = 7 * 60, horaFinDia = 23 * 60, colchonUso = 30))
        val extra = TiempoExtraAppsImpl(AppBlockingDataStore(almacen, selecciones, noche), progreso, selecciones, sueno, noche)
        assertEquals(BloqueoTiempoExtra("distraccion", esHorarioSueno = true), extra.bloqueoActual())

        val tarde = reloj(hoy, 18)
        val deDia = TiempoExtraAppsImpl(AppBlockingDataStore(almacen, selecciones, tarde), ProgresoSeguimientoDataStore(almacen, tarde), selecciones, sueno, tarde)
        assertEquals(BloqueoTiempoExtra("educativas", esHorarioSueno = false), deDia.bloqueoActual())
    }

    @Test
    fun `iOS - cobrar vueltas de tracking no consume el tiempo acumulado`() = runTest {
        val repo = ProgresoSeguimientoDataStore(almacen, mediodia)
        repo.registrarTiempoAcumulado("lectura", 900)
        repo.registrarUnidadesTrackingReclamadas("lectura", 102, 1)
        assertEquals(900L, repo.obtener("lectura")!!.segundosAcumulados)
        assertEquals(1, repo.unidadesTrackingReclamadas("lectura", 102))
        assertEquals(0, repo.unidadesTrackingReclamadas("lectura", 204))
    }

    @Test
    fun `el progreso de seguimiento es solo de hoy y el acumulado nunca baja`() = runTest {
        ProgresoSeguimientoDataStore(almacen, reloj(hoy.minusDays(1))).apply {
            registrarTiempoAcumulado("distraccion", 5000)
            marcarLimiteAlcanzado("distraccion")
        }
        val repo = ProgresoSeguimientoDataStore(almacen, mediodia)
        assertNull(repo.obtener("distraccion"))
        assertTrue(repo.gruposConLimiteAlcanzado().isEmpty())
        repo.registrarTiempoAcumulado("distraccion", 600)
        repo.registrarTiempoAcumulado("distraccion", 300)
        assertEquals(600L, repo.obtener("distraccion")!!.segundosAcumulados)
    }

    @Test
    fun `el tiempo bloqueado se guarda entre lecturas`() = runTest {
        TiempoBloqueadoDataStore(almacen, mediodia).iniciarBloqueo("distraccion", MotivoBloqueo.LIMITE, mediodia.instant())
        val repo = TiempoBloqueadoDataStore(almacen, mediodia)
        repo.finalizarBloqueo("distraccion", MotivoBloqueo.LIMITE, mediodia.instant().plusSeconds(600))
        assertEquals(600L, repo.tiempoBloqueadoHoy(mediodia.instant().plusSeconds(3600)))
    }

    @Test
    fun `el historial de uso nunca baja y guarda 30 dias`() = runTest {
        val repo = HistorialUsoDataStore(almacen)
        repo.registrar(hoy.minusDays(40), "distraccion", 999)
        repo.registrar(hoy.minusDays(1), "distraccion", 1800)
        repo.registrar(hoy, "distraccion", 600)
        repo.registrar(hoy, "distraccion", 300)
        repo.registrar(hoy, "lectura", 120)
        val semana = repo.ultimosDias(hoy, 7)
        assertEquals(mapOf("distraccion" to 600L, "lectura" to 120L), semana[hoy])
        assertEquals(1800L, semana[hoy.minusDays(1)]?.get("distraccion"))
        assertTrue(repo.ultimosDias(hoy, 60).keys.none { it == hoy.minusDays(40) })
    }
}
