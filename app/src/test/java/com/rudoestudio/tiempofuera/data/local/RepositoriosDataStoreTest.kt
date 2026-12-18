package com.rudoestudio.tiempofuera.data.local

import com.rudoestudio.tiempofuera.data.privacidad.ConsentimientosDataStore
import com.rudoestudio.tiempofuera.data.ligas.ExpDiariaLigaDataStore
import com.rudoestudio.tiempofuera.data.misiones.EsperaMisionesDataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rudoestudio.tiempofuera.data.configuracion.ConfiguracionGrupoAppsDataStore
import com.rudoestudio.tiempofuera.data.configuracion.ConfiguracionHabitoSuenoDataStore
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import com.rudoestudio.tiempofuera.data.ligas.ProgresoMisionLigaDataStore
import com.rudoestudio.tiempofuera.data.misiones.MisionesDiariasDataStore
import com.rudoestudio.tiempofuera.data.perfil.EstadisticasEjercicioDataStore
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoMisionDiaria
import com.rudoestudio.tiempofuera.domain.perfil.RegistroCarrera
import com.rudoestudio.tiempofuera.domain.perfil.RegistroLagartijas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.LocalDate

class RepositoriosDataStoreTest {
    @get:Rule
    val carpeta = TemporaryFolder()

    private val alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val datos by lazy { PreferenceDataStoreFactory.create(scope = alcance) { carpeta.newFile("juego.preferences_pb") } }
    private val almacen by lazy { AlmacenJson(datos) }

    private val hoy = LocalDate.of(2026, 11, 13)

    @After
    fun cerrar() = alcance.cancel()

    @Test
    fun `misiones diarias solo valen el dia en que se asignaron`() = runTest {
        val repo = MisionesDiariasDataStore(almacen)
        repo.guardarMisionesAsignadas(listOf(1001, 1002, 1003), hoy)
        assertEquals(listOf(1001, 1002, 1003), repo.obtenerMisionesAsignadas(hoy))
        assertNull(repo.obtenerMisionesAsignadas(hoy.plusDays(1)))
    }

    @Test
    fun `sustituir mision la deja en el mismo lugar`() = runTest {
        val repo = MisionesDiariasDataStore(almacen)
        repo.guardarMisionesAsignadas(listOf(1001, 1002, 1003), hoy)
        assertEquals(listOf(1001, 1040, 1003), repo.sustituirMision(1002, 1040, hoy))
        assertEquals(listOf(1001, 1040, 1003), repo.obtenerMisionesAsignadas(hoy))
        assertNull(repo.sustituirMision(9999, 1041, hoy))
        assertNull(repo.sustituirMision(1001, 1041, hoy.plusDays(1)))
    }

    @Test
    fun `progreso de misiones de liga se guarda, borra y limpia`() = runTest {
        val repo = ProgresoMisionLigaDataStore(almacen)
        val fecha = Instant.parse("2026-11-13T18:00:00Z")
        repo.guardarProgresoMision(ProgresoMisionDiaria(101, fecha, 0.5, 20.0))
        repo.guardarProgresoMision(ProgresoMisionDiaria(301, fecha, 1.0, 15.0))
        assertEquals(ProgresoMisionDiaria(101, fecha, 0.5, 20.0), repo.obtenerProgresoMision(101))
        repo.eliminarProgresoMision(101)
        assertEquals(listOf(301), repo.obtenerTodosLosProgresos().map { it.misionId })
        repo.eliminarTodoElProgreso()
        assertEquals(emptyList<ProgresoMisionDiaria>(), repo.obtenerTodosLosProgresos())
    }

    @Test
    fun `solo se guardan las 3 mejores carreras y lagartijas`() = runTest {
        val repo = EstadisticasEjercicioDataStore(almacen)
        val t = Instant.parse("2026-11-13T10:00:00Z")
        repo.registrarCarrera(RegistroCarrera(fecha = t, distanciaMetros = 1000.0, velocidadPromedioKmh = 8.0))
        repo.registrarCarrera(RegistroCarrera(fecha = t, distanciaMetros = 3000.0, velocidadPromedioKmh = 9.0))
        repo.registrarCarrera(RegistroCarrera(fecha = t, distanciaMetros = 1000.0, velocidadPromedioKmh = 10.0))
        repo.registrarCarrera(RegistroCarrera(fecha = t, distanciaMetros = 500.0, velocidadPromedioKmh = 12.0))
        assertEquals(listOf(3000.0 to 9.0, 1000.0 to 10.0, 1000.0 to 8.0), repo.obtenerTopCarreras().map { it.distanciaMetros to it.velocidadPromedioKmh })
        // Las recientes guardan todas (hasta 10), de la más nueva a la más vieja, con su ubicación.
        repo.registrarCarrera(RegistroCarrera(fecha = t, distanciaMetros = 200.0, velocidadPromedioKmh = 6.0, ubicacion = "Centro, Puebla"))
        val recientes = repo.obtenerCarrerasRecientes()
        assertEquals(listOf(200.0, 500.0, 1000.0, 3000.0, 1000.0), recientes.map { it.distanciaMetros })
        assertEquals("Centro, Puebla", recientes.first().ubicacion)

        repo.registrarLagartijas(RegistroLagartijas(fecha = t, cantidad = 10))
        repo.registrarLagartijas(RegistroLagartijas(fecha = t.plusSeconds(60), cantidad = 10))
        repo.registrarLagartijas(RegistroLagartijas(fecha = t, cantidad = 25))
        repo.registrarLagartijas(RegistroLagartijas(fecha = t, cantidad = 5))
        val top = repo.obtenerTopLagartijas()
        assertEquals(listOf(25, 10, 10), top.map { it.cantidad })
        assertEquals(t.plusSeconds(60), top[1].fecha) // empate: la más reciente primero
    }

    @Test
    fun `configuracion de grupos y de sueño`() = runTest {
        val grupos = ConfiguracionGrupoAppsDataStore(almacen)
        val distraccion = ConfiguracionGrupoApps(TipoGrupoApps.DISTRACCION, tiempoMaximoDiario = 3600, intervaloHito = 900)
        grupos.guardar(distraccion, "distraccion")
        grupos.guardar(ConfiguracionGrupoApps(TipoGrupoApps.EDUCATIVAS, intervaloHito = 300), "lectura")
        assertEquals(distraccion, grupos.obtenerConfiguracion("distraccion"))
        grupos.eliminar("lectura")
        assertEquals(setOf("distraccion"), grupos.obtenerTodas().keys)

        val consentimientos = ConsentimientosDataStore(almacen)
        consentimientos.guardar(TratamientoSensible.SUENO.llave)
        val sueno = ConfiguracionHabitoSuenoDataStore(almacen, consentimientos)
        assertNull(sueno.obtenerConfiguracionHabitoSueno())
        sueno.guardarConfiguracionHabitoSueno(ConfiguracionHabitoSueno(7, 23, 30))
        assertEquals(ConfiguracionHabitoSueno(7, 23, 30), sueno.obtenerConfiguracionHabitoSueno())
        sueno.eliminarConfiguracionHabitoSueno()
        assertNull(sueno.obtenerConfiguracionHabitoSueno())
    }

    @Test
    fun `sin consentimiento nadie ve el horario de sueño, y al autorizar vuelve`() = runTest {
        val consentimientos = ConsentimientosDataStore(almacen)
        val sueno = ConfiguracionHabitoSuenoDataStore(almacen, consentimientos)
        val horario = ConfiguracionHabitoSueno(480, 0, 30)
        sueno.guardarConfiguracionHabitoSueno(horario)
        assertNull(sueno.obtenerConfiguracionHabitoSueno())
        consentimientos.guardar("sueno@aviso-viejo")
        assertNull(sueno.obtenerConfiguracionHabitoSueno())
        consentimientos.guardar(TratamientoSensible.SUENO.llave)
        assertEquals(horario, sueno.obtenerConfiguracionHabitoSueno())
    }

    @Test
    fun `un valor corrupto se trata como vacio, sin tronar`() = runTest {
        datos.edit { it[stringPreferencesKey("misionesDiarias.seed")] = "{esto no es json" }
        assertNull(MisionesDiariasDataStore(almacen).obtenerMisionesAsignadas(hoy))
    }

    @Test
    fun `la espera de las misiones se guarda por id y sobrevive al reabrir`() = runTest {
        val antes = Instant.ofEpochMilli(1_700_000_000_000)
        EsperaMisionesDataStore(almacen).registrar(203, antes)
        EsperaMisionesDataStore(almacen).registrar(302, antes.plusSeconds(60))
        val repo = EsperaMisionesDataStore(almacen)
        assertEquals(antes, repo.ultimaVez(203))
        assertEquals(antes.plusSeconds(60), repo.ultimaVez(302))
        assertNull(repo.ultimaVez(103))
    }

    @Test
    fun `el exp diario de liga separa ligas y dias`() = runTest {
        val hoy = LocalDate.of(2026, 11, 13)
        ExpDiariaLigaDataStore(almacen).sumar(20.0, 1, hoy)
        ExpDiariaLigaDataStore(almacen).sumar(15.0, 1, hoy)
        val repo = ExpDiariaLigaDataStore(almacen)
        assertEquals(35.0, repo.ganado(1, hoy), 0.0)
        assertEquals(0.0, repo.ganado(2, hoy), 0.0)
        assertEquals(0.0, repo.ganado(1, hoy.plusDays(1)), 0.0)
    }

    @Test
    fun `los consentimientos se guardan y sobreviven al reabrir`() = runTest {
        ConsentimientosDataStore(almacen).guardar("sueno@v1")
        ConsentimientosDataStore(almacen).guardar("lagartijas@v1")
        assertEquals(setOf("sueno@v1", "lagartijas@v1"), ConsentimientosDataStore(almacen).autorizados())
    }
}
