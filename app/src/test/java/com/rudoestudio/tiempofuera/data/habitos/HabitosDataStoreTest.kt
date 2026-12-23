package com.rudoestudio.tiempofuera.data.habitos

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.data.misiones.JugadasMinijuegoDataStore
import com.rudoestudio.tiempofuera.domain.carteleras.EstadoCartelera
import com.rudoestudio.tiempofuera.domain.carteleras.PinataSemanal
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement
import com.rudoestudio.tiempofuera.domain.habitos.Sugerencia
import com.rudoestudio.tiempofuera.domain.habitos.TipoSugerencia
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

/** Los de `HistorialHabitosTests` de iOS, contra DataStore de verdad. */
class HabitosDataStoreTest {
    @get:Rule
    val carpeta = TemporaryFolder()

    private val alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val almacen by lazy { AlmacenJson(PreferenceDataStoreFactory.create(scope = alcance) { carpeta.newFile("habitos.preferences_pb") }) }
    private val hoy = LocalDate.of(2026, 10, 27)

    @After
    fun cerrar() = alcance.cancel()

    @Test
    fun `iOS - el monitor y la app escriben el mismo dia sin pisarse`() = runTest {
        val repo = HistorialHabitosDataStore(almacen)
        repo.actualizarMonitor(hoy) { it.copy(segundosUso = 1_800, avisosPorHora = it.avisosPorHora.toMutableList().also { a -> a[22] = 1 }) }
        repo.actualizarApp(hoy) { it.copy(comprasTiempoExtra = 1) }
        repo.actualizarMonitor(hoy) { it.copy(limiteAlcanzado = true) }

        val dia = repo.ultimosDias(1, hoy).single()
        assertEquals(1, dia.monitor?.avisosPorHora?.get(22))
        assertEquals(1_800L, dia.monitor?.segundosUso)
        assertEquals(true, dia.monitor?.limiteAlcanzado)
        assertEquals(1, dia.app?.comprasTiempoExtra)
    }

    @Test
    fun `iOS - los dias sin datos se distinguen de los dias sin uso`() = runTest {
        val repo = HistorialHabitosDataStore(almacen)
        repo.actualizarMonitor(hoy) { it.copy(segundosUso = 0) }
        val dias = repo.ultimosDias(3, hoy)
        assertEquals(listOf(false, false, true), dias.map { it.tieneDatos })
        assertEquals(hoy.minusDays(2), dias.first().fecha)
    }

    @Test
    fun `iOS - se borra el historial de mas de sesenta dias`() = runTest {
        val repo = HistorialHabitosDataStore(almacen)
        val viejo = LocalDate.of(2026, 10, 1)
        repo.actualizarApp(viejo) { it.copy(abrioApp = true) }
        val nuevo = viejo.plusDays(61)
        repo.actualizarApp(nuevo) { it.copy(abrioApp = true) }
        assertFalse(repo.ultimosDias(1, viejo).single().tieneDatos)
        assertTrue(repo.ultimosDias(1, nuevo).single().tieneDatos)
    }

    @Test
    fun `el estado de habitos se guarda y se lee igual`() = runTest {
        val repo = EstadoEngagementDataStore(almacen)
        val estado = EstadoEngagement(
            sugerenciaDelDia = EstadoEngagement.SugerenciaDelDia(hoy, Sugerencia(TipoSugerencia.BAJAR_LIMITE, 105, otorgaSobre = true)),
            enfriamientos = mapOf(TipoSugerencia.HORA_DIFICIL to hoy.minusDays(2)),
            limiteReferenciaMinutos = 120,
            limiteMinimoHistoricoMinutos = 105,
            ultimoSobrePorMeta = hoy,
            horaDificil = 22,
            bonoHoraDificil = EstadoEngagement.BonoHoraDificil(1001, hoy, usado = true),
            ultimaResistenciaPremiada = hoy,
            resistenciaPorMostrar = true,
            ultimoResumenSemanal = hoy.minusDays(2),
            cartelera = EstadoCartelera(hoy, listOf(listOf("cartel-1001"), listOf("cartel-1002")), listOf("cartel-1001"), anteriores = listOf("cartel-1003")),
            pinataSemanal = PinataSemanal(hoy.minusDays(2), golpes = 3),
        )
        repo.guardar(estado)
        assertEquals(estado, repo.obtener())
        repo.actualizar { it.copy(horaDificil = null) }
        assertEquals(estado.copy(horaDificil = null), repo.obtener())
    }

    @Test
    fun `iOS - las partidas de minijuego se cuentan por dia`() = runTest {
        val repo = JugadasMinijuegoDataStore(almacen)
        repeat(2) { repo.registrar(1036, hoy) }
        repo.registrar(1037, hoy)
        assertEquals(2, repo.jugadas(1036, hoy))
        assertEquals(1, repo.jugadas(1037, hoy))
        assertEquals(0, repo.jugadas(1036, hoy.plusDays(1)))
        repo.registrar(1036, hoy.plusDays(1))
        assertEquals(1, repo.jugadas(1036, hoy.plusDays(1)))
    }
}
