package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.bloqueo.EstadoBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.MotivoBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.MotorBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.SeleccionAppsGrupo
import com.rudoestudio.tiempofuera.domain.bloqueo.VentanaSueno
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.perfil.UserProfile
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.CatalogoTienda
import com.rudoestudio.tiempofuera.domain.tienda.ComprarItemTiendaUseCase
import com.rudoestudio.tiempofuera.domain.tienda.ErrorTienda
import com.rudoestudio.tiempofuera.domain.tienda.PrecioTiempoExtra
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/** La tienda de iOS 1.2 (M15.15). Casos de `TiempoExtraYBloqueosTests` y `SobresPendientesTests`. */
class TiendaTest {
    private val hoy = LocalDate.of(2026, 11, 13)
    private val distraccion = "distraccion"

    private class ErrorAlGuardar : Exception()

    /** Delega en [real] pero falla al guardar el perfil. */
    private class PerfilQueFallaAlGuardar(private val real: PerfilesFake) : UserProfileRepository by real {
        override suspend fun guardarPerfil(perfil: UserProfile) = throw ErrorAlGuardar()
    }

    private fun tienda(
        perfiles: UserProfileRepository,
        extra: TiempoExtraFake = TiempoExtraFake(),
        engagement: EstadoEngagementFake = EstadoEngagementFake(),
        sueno: SuenoFake = SuenoFake(),
        historial: HistorialHabitosFake = HistorialHabitosFake(),
        reloj: Clock = reloj(hoy),
    ) = ComprarItemTiendaUseCase(perfiles, HistoricoFake(), extra, historial, engagement, sueno, reloj)

    private fun conMonedas(monedas: Int) = PerfilesFake(perfilBase().copy(monedas = monedas))

    // region Precio

    @Test
    fun `iOS - el precio sube con cada compra del dia y se duplica en horario de sueno`() {
        assertEquals(110, PrecioTiempoExtra.calcular(base = 110, comprasPreviasHoy = 0, enHorarioSueno = false))
        assertEquals(165, PrecioTiempoExtra.calcular(base = 110, comprasPreviasHoy = 1, enHorarioSueno = false))
        assertEquals(248, PrecioTiempoExtra.calcular(base = 110, comprasPreviasHoy = 2, enHorarioSueno = false))
        assertEquals(220, PrecioTiempoExtra.calcular(base = 110, comprasPreviasHoy = 0, enHorarioSueno = true))
        assertEquals(330, PrecioTiempoExtra.calcular(base = 110, comprasPreviasHoy = 1, enHorarioSueno = true))
    }

    @Test
    fun `iOS - los precios se reinician al terminar el horario de sueno`() {
        // Despierta 7:00 + 30 min de colchón: el bloqueo termina a las 7:30.
        val config = ConfiguracionHabitoSueno(horaInicioDia = 7 * 60, horaFinDia = 23 * 60, colchonUso = 30)
        fun fecha(dia: Int, hora: Int, minuto: Int) = LocalDateTime.of(2026, 10, dia, hora, minuto).toInstant(ZoneOffset.UTC)
        val finAyer = fecha(26, 7, 30)
        val finHoy = fecha(27, 7, 30)

        // A la 1 a. m. sigue contando la noche que empezó el día anterior.
        assertEquals(finAyer, VentanaSueno.inicioDiaPrecios(config, fecha(27, 1, 0), ZoneOffset.UTC))
        assertEquals(finHoy, VentanaSueno.inicioDiaPrecios(config, finHoy, ZoneOffset.UTC))
        assertEquals(finHoy, VentanaSueno.inicioDiaPrecios(config, fecha(27, 22, 0), ZoneOffset.UTC))
        assertEquals(22 * 60 + 30, VentanaSueno.inicio(config))
        // Sin horario de sueño, la medianoche.
        assertEquals(fecha(27, 0, 0), VentanaSueno.inicioDiaPrecios(null, fecha(27, 22, 0), ZoneOffset.UTC))
    }

    @Test
    fun `la segunda compra del dia cuesta mas y en horario de sueno el doble`() = runTest {
        val perfiles = conMonedas(1_000)
        val extra = TiempoExtraFake()
        val tienda = tienda(perfiles, extra)
        val quince = CatalogoTienda.tiemposExtra[0]

        assertEquals(60, tienda.precioTiempoExtra(quince))
        tienda.comprarTiempoExtra(quince)
        assertEquals(940, perfiles.actual.monedas)
        assertEquals(90, tienda.precioTiempoExtra(quince))

        extra.bloqueo = BloqueoTiempoExtra(distraccion, esHorarioSueno = true)
        assertEquals(180, tienda.precioTiempoExtra(quince))
    }

    // endregion

    // region Compra

    @Test
    fun `iOS - si falla el cobro se revierte el tiempo extra y no sube el precio`() = runTest {
        val extra = TiempoExtraFake()
        val tienda = tienda(PerfilQueFallaAlGuardar(conMonedas(1_000)), extra)
        try {
            tienda.comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
            fail()
        } catch (_: ErrorAlGuardar) {
            // esperado
        }
        assertEquals(listOf(distraccion), extra.revertidos)
        assertTrue(extra.compras.isEmpty())
        assertTrue(extra.otorgados.isEmpty())
    }

    @Test
    fun `sin bloqueo no se vende tiempo extra`() = runTest {
        try {
            tienda(conMonedas(1_000), TiempoExtraFake(bloqueo = null)).comprarTiempoExtra(CatalogoTienda.tiemposExtra[0])
            fail()
        } catch (_: ErrorTienda.SinBloqueoActivo) {
            // esperado
        }
    }

    @Test
    fun `en horario de sueno desbloquea el sueno y cobra el doble`() = runTest {
        val perfiles = conMonedas(1_000)
        val extra = TiempoExtraFake(bloqueo = BloqueoTiempoExtra(distraccion, esHorarioSueno = true))
        tienda(perfiles, extra).comprarTiempoExtra(CatalogoTienda.tiemposExtra[1])
        assertEquals(1_000 - 220, perfiles.actual.monedas)
        assertEquals(listOf(BloqueoTiempoExtra(distraccion, esHorarioSueno = true)), extra.desbloqueos)
    }

    // endregion

    // region Sobres pendientes

    @Test
    fun `iOS - un sobre pagado queda pendiente hasta que se recolecta`() = runTest {
        val perfiles = conMonedas(1_000)
        val tienda = tienda(perfiles)
        tienda.comprarSobre(Rareza.RARO, 700)
        assertEquals(listOf(Rareza.RARO), tienda.sobresPendientes())
        assertEquals(300, perfiles.actual.monedas)

        tienda.marcarSobreEntregado(Rareza.RARO)
        assertTrue(tienda.sobresPendientes().isEmpty())
    }

    @Test
    fun `iOS - la pinata deja pendientes sus cinco sobres y se tachan uno a uno`() = runTest {
        val tienda = tienda(conMonedas(20_000))
        val rarezas = tienda.comprarPinata(CatalogoTienda.pinata.precioEnergia)
        assertEquals(CatalogoTienda.NUMERO_SOBRES_PINATA, rarezas.size)
        assertEquals(rarezas, tienda.sobresPendientes())

        // Recolectar cuatro y "cerrar la app": solo debe quedar uno, no los cinco otra vez.
        rarezas.dropLast(1).forEach { tienda.marcarSobreEntregado(it) }
        assertEquals(1, tienda.sobresPendientes().size)
    }

    @Test
    fun `iOS - si no se guarda el cobro no queda sobre pendiente`() = runTest {
        val tienda = tienda(PerfilQueFallaAlGuardar(conMonedas(1_000)))
        try {
            tienda.comprarSobre(Rareza.EPICO, 700)
            fail()
        } catch (_: ErrorAlGuardar) {
            // esperado
        }
        assertTrue(tienda.sobresPendientes().isEmpty())
    }

    @Test
    fun `iOS - sin monedas no se anota nada`() = runTest {
        val tienda = tienda(conMonedas(10))
        try {
            tienda.comprarSobre(Rareza.COMUN, 150)
            fail()
        } catch (_: ErrorTienda.MonedasInsuficientes) {
            // esperado
        }
        assertTrue(tienda.sobresPendientes().isEmpty())
    }

    // region Protector de racha (M16.14), de `ComprarProtectorRachaTests`

    @Test
    fun `iOS - cobra y suma un protector hasta el maximo`() = runTest {
        val perfiles = PerfilesFake(perfilBase().copy(monedas = 1_000, protectoresRacha = UserProfile.MAX_PROTECTORES_RACHA - 1))
        val tienda = tienda(perfiles)

        tienda.comprarProtectorRacha(CatalogoTienda.protectorRacha.precioEnergia)
        assertEquals(600, perfiles.obtenerPerfil().monedas)
        assertEquals(UserProfile.MAX_PROTECTORES_RACHA, perfiles.obtenerPerfil().protectoresRacha)

        try {
            tienda.comprarProtectorRacha(400)
            fail()
        } catch (_: ErrorTienda.MaximoProtectores) {
            // esperado
        }
        assertEquals(600, perfiles.obtenerPerfil().monedas)
    }

    @Test
    fun `iOS - sin monedas suficientes no compra protector`() = runTest {
        val perfiles = PerfilesFake(perfilBase().copy(monedas = 100, protectoresRacha = 0))
        try {
            tienda(perfiles).comprarProtectorRacha(400)
            fail()
        } catch (_: ErrorTienda.MonedasInsuficientes) {
            // esperado
        }
        assertEquals(0, perfiles.obtenerPerfil().protectoresRacha)
        assertEquals(100, perfiles.obtenerPerfil().monedas)
    }

    // endregion

    @Test
    fun `tachar un sobre que no estaba pendiente no cambia nada`() = runTest {
        val engagement = EstadoEngagementFake()
        engagement.estado = engagement.estado.copy(sobresPendientes = listOf(Rareza.COMUN, Rareza.COMUN))
        val tienda = tienda(conMonedas(0), engagement = engagement)
        tienda.marcarSobreEntregado(Rareza.LEGENDARIO)
        assertEquals(listOf(Rareza.COMUN, Rareza.COMUN), tienda.sobresPendientes())
        tienda.marcarSobreEntregado(Rareza.COMUN)
        assertEquals(listOf(Rareza.COMUN), tienda.sobresPendientes())
    }

    // endregion

    // region Motor

    private val config = ConfiguracionHabitoSueno(horaInicioDia = 7 * 60, horaFinDia = 23 * 60, colchonUso = 30)
    private val noche = LocalDateTime.of(hoy, java.time.LocalTime.of(23, 30)).atZone(ZONA).toInstant()

    private fun estadoNoche(extraSueno: Boolean) = EstadoBloqueo(
        selecciones = mapOf(distraccion to SeleccionAppsGrupo(distraccion, setOf("com.instagram"))),
        tiemposExtra = mapOf(distraccion to noche.plusSeconds(900)),
        tiemposExtraSueno = if (extraSueno) setOf(distraccion) else emptySet(),
        sueno = config,
    )

    @Test
    fun `el tiempo extra comprado de noche levanta el bloqueo de sueno`() {
        assertNull(MotorBloqueo.gruposBloqueados(estadoNoche(extraSueno = true), noche, ZONA)[distraccion])
    }

    @Test
    fun `el tiempo extra comprado antes de dormir no levanta el sueno`() {
        assertEquals(MotivoBloqueo.SUENO, MotorBloqueo.gruposBloqueados(estadoNoche(extraSueno = false), noche, ZONA)[distraccion])
    }

    @Test
    fun `al vencer el tiempo extra de noche vuelve el sueno`() {
        val despues = noche.plusSeconds(901)
        assertEquals(MotivoBloqueo.SUENO, MotorBloqueo.gruposBloqueados(estadoNoche(extraSueno = true), despues, ZONA)[distraccion])
    }

    // endregion
}
