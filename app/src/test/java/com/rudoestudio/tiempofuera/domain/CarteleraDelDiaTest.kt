package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_CARTELERAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LIGAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LUCHADORES
import com.rudoestudio.tiempofuera.data.catalogo.CartelesCatalogo
import com.rudoestudio.tiempofuera.data.ligas.LigaRepositoryCatalogo
import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDia
import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase
import com.rudoestudio.tiempofuera.domain.carteleras.PremioFuncion
import com.rudoestudio.tiempofuera.domain.carteleras.ReglasCartelera
import com.rudoestudio.tiempofuera.domain.carteleras.RolPelea
import com.rudoestudio.tiempofuera.domain.carteleras.instruccionCorta
import com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.ligaId
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

/** Los de `CarteleraDelDiaTests` de iOS. */
class CarteleraDelDiaTest {
    private val hoy = LocalDate.of(2026, 12, 19)
    private val estado = EstadoEngagementFake()
    private val perfiles = PerfilesFake()
    private val luchadores = LuchadoresFake()
    private val misiones = MisionRepositoryCatalogo()
    private val ligas = LigaRepositoryCatalogo(luchadores, misiones)
    private val progresoLigas = ProgresoLigasFake()
    private val expDiaria = ExpDiariaFake()
    private val azar = Random(7)

    private fun cartelera(dia: LocalDate = hoy) = CarteleraDelDiaUseCase(
        CartelesCatalogo(), estado, misiones, luchadores, perfiles, ligas,
        AvanzarNivelLigaUseCase(progresoLigas, expDiaria, reloj(dia)), HistorialHabitosFake(), reloj(dia), azar,
    )

    /** Gana la función completa, siempre con el primer cartel jugable. */
    private suspend fun ganarFuncion(cartelera: CarteleraDelDiaUseCase): CarteleraDelDia {
        var dia = cartelera.obtener()
        while (true) {
            val pelea = dia.opciones.firstOrNull { !it.enDesventaja } ?: return dia
            dia = cartelera.registrarMisionCompletada(pelea.mision.id)
        }
    }

    @Test
    fun `iOS - el catalogo solo usa misiones, rivales y ligas que existen`() = runTest {
        CATALOGO_CARTELERAS.forEach {
            assertNotNull(it.id, misiones.obtenerPorId(it.misionId))
            assertNotNull("${it.id}: rival ${it.rivalId}", luchadores.obtenerPorId(it.rivalId))
        }
        assertEquals(49, CATALOGO_CARTELERAS.size)
        assertEquals(49, CATALOGO_CARTELERAS.map { it.id }.toSet().size)
        assertEquals(49, CATALOGO_CARTELERAS.map { it.titulo }.toSet().size)
        RolPelea.entries.forEach { rol ->
            assertTrue("$rol", CATALOGO_CARTELERAS.count { it.rol == rol } >= ReglasCartelera.OPCIONES_POR_RONDA * 2)
        }
        assertTrue(CATALOGO_LIGAS.map { it.id }.containsAll(DivisionMision.entries.mapNotNull { it.ligaId }))
    }

    @Test
    fun `iOS - ofrece tres aperturas de actividades distintas, estables en el dia`() = runTest {
        val dia = cartelera().obtener()
        assertEquals(RolPelea.APERTURA, dia.ronda)
        assertEquals(3, dia.opciones.size)
        assertTrue(dia.opciones.all { it.cartel.rol == RolPelea.APERTURA })
        assertEquals(3, dia.opciones.mapNotNull { it.mision.division }.toSet().size)
        assertEquals(dia.opciones.map { it.id }, cartelera().obtener().opciones.map { it.id })
    }

    @Test
    fun `dos lecturas a la vez no sortean carteles distintos`() = runTest {
        val cartelera = cartelera()
        val lecturas = List(5) { async { cartelera.obtener().opciones.map { it.id } } }.awaitAll()
        assertEquals(1, lecturas.toSet().size)
    }

    @Test
    fun `iOS - ganar un nivel desbloquea el siguiente, sube la liga y se cobra una vez`() = runTest {
        val cartelera = cartelera()
        // Una misión que no está en el nivel en juego no cuenta.
        val estelar = CATALOGO_CARTELERAS.first { it.rol == RolPelea.ESTELAR }
        var dia = cartelera.registrarMisionCompletada(estelar.misionId)
        assertEquals(RolPelea.APERTURA, dia.ronda)

        var subidas = 0
        for (rol in RolPelea.entries) {
            assertEquals(rol, dia.ronda)
            val jugables = dia.opciones.filter { !it.enDesventaja }
            val elegida = jugables.firstOrNull { it.ligaNombre != null } ?: jugables.first()
            val ligaId = elegida.mision.division?.ligaId
            val antes = ligaId?.let { progresoLigas.obtenerProgreso(it)?.nivelActualId } ?: 1
            dia = cartelera.registrarMisionCompletada(elegida.mision.id)
            assertEquals(elegida.id, dia.ganadas.last().id)
            if (ligaId != null) {
                val despues = progresoLigas.obtenerProgreso(ligaId)?.nivelActualId ?: 1
                assertTrue("máximo 1 nivel por liga al día", despues <= antes + 1)
                if (despues == antes + 1) subidas++
                assertEquals(ligaId.takeIf { despues > antes }, dia.ligaSubida)
            }
        }
        assertTrue(subidas > 0)
        assertTrue(dia.completada && dia.premioDisponible)

        val monedas = perfiles.actual.monedas
        val premio = cartelera.cobrarPremio()!!
        assertEquals(ReglasCartelera.RECOMPENSA_POR_GOLPE, premio.recompensa)
        assertEquals(1, premio.golpes)
        assertNull(premio.sobresPinata)
        assertNull(cartelera.cobrarPremio())
        assertEquals(monedas + 40, perfiles.actual.monedas)
        assertTrue(estado.estado.sobresPendientes.isEmpty())
        assertFalse(cartelera.obtener().premioDisponible)
    }

    @Test
    fun `iOS - al dia siguiente no repite las aperturas de ayer`() = runTest {
        val ayer = cartelera().obtener().opciones.map { it.id }.toSet()
        val manana = cartelera(hoy.plusDays(1)).obtener()
        assertTrue(manana.ganadas.isEmpty())
        assertTrue(manana.opciones.none { it.id in ayer })
    }

    @Test
    fun `sin terminar la funcion no hay premio, y la de ayer ya no se cobra`() = runTest {
        assertNull(cartelera().cobrarPremio())
        ganarFuncion(cartelera())
        assertNull(cartelera(hoy.plusDays(1)).cobrarPremio())
    }

    @Test
    fun `iOS - los minijuegos son fijos y la cartelera no los repite`() = runTest {
        val minijuegos = ObtenerMinijuegosUseCase(misiones)
        assertEquals(listOf(TipoMision.ESCENA, TipoMision.SECUENCIA, TipoMision.OPERACIONES), minijuegos().map { it.tipoMision })
        repeat(10) { n ->
            val dia = ganarFuncion(cartelera(hoy.plusDays(n.toLong())))
            assertTrue(dia.ganadas.none { it.mision.tipoMision in ObtenerMinijuegosUseCase.TIPOS })
        }
    }

    @Test
    fun `iOS - siempre hay un cartel jugable y el de desventaja no se gana`() = runTest {
        for (tipo in TipoLuchador.entries) {
            val luchador = CATALOGO_LUCHADORES.first { it.tipo == tipo }
            perfiles.actual = perfilBase(luchador)
            estado.estado = com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement()
            repeat(15) { n ->
                val cartelera = cartelera(hoy.plusDays(n.toLong()))
                var dia = cartelera.obtener()
                while (dia.opciones.isNotEmpty()) {
                    // Contra quién se pelea: solo si el cartel se puede pelear y es del nivel en juego.
                    dia.opciones.forEach { assertEquals(it.rival.takeIf { _ -> !it.enDesventaja }, dia.rivalDe(it.mision.id)) }
                    dia.ganadas.forEach { assertEquals(null, dia.rivalDe(it.mision.id)) }
                    dia.opciones.firstOrNull { it.enDesventaja }?.let { bloqueada ->
                        val ganadas = dia.ganadas.size
                        dia = cartelera.registrarMisionCompletada(bloqueada.mision.id)
                        assertEquals(ganadas, dia.ganadas.size)
                    }
                    dia = cartelera.registrarMisionCompletada(dia.opciones.first { !it.enDesventaja }.mision.id)
                }
                assertTrue(dia.completada)
            }
        }
    }

    @Test
    fun `iOS - un rival que se volvio legendario cede su lugar, siempre al mismo`() = runTest {
        val original = cartelera().obtener().opciones.first().rival
        luchadores.subirNivel(original.id, 300)
        val suplente = cartelera().obtener().opciones.first().rival
        assertTrue(suplente.rareza != Rareza.LEGENDARIO)
        assertEquals(suplente, cartelera().obtener().opciones.first().rival)
    }

    @Test
    fun `iOS - la pinata de la semana se rompe al quinto golpe y suelta sobres`() = runTest {
        val inicio = CarteleraDelDiaUseCase.inicioDeSemana(hoy)
        var ultimo: PremioFuncion? = null
        repeat(ReglasCartelera.GOLPES_PINATA) { n ->
            val cartelera = cartelera(inicio.plusDays(n.toLong()))
            ganarFuncion(cartelera)
            ultimo = cartelera.cobrarPremio()
        }
        assertEquals(ReglasCartelera.GOLPES_PINATA, ultimo?.golpes)
        assertEquals(ReglasCartelera.SOBRES_PINATA, ultimo?.sobresPinata)
        assertEquals(ReglasCartelera.SOBRES_PINATA, estado.estado.sobresPendientes)
        assertTrue(cartelera(inicio.plusDays(4)).obtener().pinataRota)

        // El sexto golpe da energía, pero no vuelve a soltar sobres.
        val sexto = cartelera(inicio.plusDays(5))
        ganarFuncion(sexto)
        assertNull(sexto.cobrarPremio()!!.sobresPinata)
        assertEquals(2, estado.estado.sobresPendientes.size)

        val nueva = cartelera(inicio.plusDays(7)).obtener()
        assertEquals(0, nueva.golpesPinata)
        assertFalse(nueva.pinataRota)
    }

    @Test
    fun `la instruccion corta dice que hay que hacer`() = runTest {
        CATALOGO_CARTELERAS.forEach { cartel ->
            val instruccion = misiones.obtenerPorId(cartel.misionId)!!.instruccionCorta
            assertTrue("${cartel.id}: $instruccion", instruccion.isNotBlank() && instruccion.length <= 40)
        }
        assertEquals("Corre 1 km", misiones.obtenerPorId(404)!!.instruccionCorta)
        val lectura = misiones.obtenerPorId(101)!!.copy(tipoMision = TipoMision.TIEMPO, division = DivisionMision.LECTURA)
        assertEquals("Lee 5 min", lectura.copy(configuracion = ConfiguracionMision(duracionSegundos = 300)).instruccionCorta)
        assertEquals("Lee un rato", lectura.copy(configuracion = ConfiguracionMision()).instruccionCorta)
    }
}
