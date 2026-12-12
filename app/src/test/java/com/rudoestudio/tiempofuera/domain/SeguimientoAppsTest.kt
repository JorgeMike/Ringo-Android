package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.domain.bloqueo.PeriodoUso
import com.rudoestudio.tiempofuera.domain.bloqueo.ProgresoSeguimientoGrupo
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.misiones.ConfiguracionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.misiones.SeguimientoApps
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.features.misiones.AvisoMision
import com.rudoestudio.tiempofuera.features.misiones.DemoTracking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Misión de seguimiento de apps (M6.10). Los casos salen de `TrackingSinUsoTests`, `AvisoTrackingTests` y `RecompensasAcumuladasTests` de iOS. */
class SeguimientoAppsTest {
    private val zona = ZoneId.of("America/Mexico_City")
    private val hoy = LocalDate.of(2026, 12, 11)
    private fun hora(h: Double): Instant = hoy.atStartOfDay(zona).toInstant().plusSeconds((h * 3600).toLong())

    private fun mision(grupo: TipoGrupoApps, ciclo: Int = 3600) = Mision(
        id = if (grupo == TipoGrupoApps.DISTRACCION) 204 else 102, titulo = "", descripcion = "",
        recompensa = RecompensaMision(exp = 50), categoria = "Centinelas",
        configuracion = ConfiguracionMision(segundosParaRecompensa = ciclo),
        tipoMision = TipoMision.TRACKING, ligaId = 2, identificadorGrupoApps = grupo,
    )

    @Test
    fun `iOS - cada uso corta la racha y solo cuentan las horas completas`() {
        // 7:00–8:30 sin usar (1 h), uso, 8:30–10:45 sin usar (2 h) y la racha actual sigue.
        val racha = SeguimientoApps.rachaSinUso(listOf(hora(8.5)), hora(10.75), hora(7.0), hora(23.0), 3600)
        assertEquals(3, racha.ciclos)
        assertEquals((2.25 * 3600).toInt(), racha.segundosRachaActual)
    }

    @Test
    fun `iOS - no cuenta lo dormido ni los usos fuera del horario`() {
        assertEquals(0, SeguimientoApps.rachaSinUso(emptyList<Instant>(), hora(6.0), hora(7.0), hora(23.0), 3600).ciclos)
        // Un uso a las 6:00 no corta nada; después de dormir ya no se suma.
        assertEquals(16, SeguimientoApps.rachaSinUso(listOf(hora(6.0)), hora(23.9), hora(7.0), hora(23.0), 3600).ciclos)
    }

    @Test
    fun `iOS - dominio de pantalla paga por no usar y la lectura por usar`() {
        // Mucho uso de distracción: antes esto pagaba 2 horas.
        val distraccion = ProgresoSeguimientoGrupo(hoy, segundosAcumulados = 7200, ultimoUsoEn = hora(9.5), usosDetectados = listOf(hora(9.5)))
        // 7:00–9:30 → 2 h sin usar; 9:30–11:00 → 1 h.
        assertEquals(3, SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), distraccion, hora(11.0), zona, null).vecesCompletado)
        val lectura = ProgresoSeguimientoGrupo(hoy, segundosAcumulados = 7200)
        assertEquals(2, SeguimientoApps.calcular(mision(TipoGrupoApps.EDUCATIVAS), lectura, hora(11.0), zona, null).vecesCompletado)
    }

    @Test
    fun `el ultimo uso cierra la racha aunque no este en la lista`() {
        // Usó de 9:00 a 9:40 seguido: la lista solo guarda el inicio, `ultimoUsoEn` el final.
        val p = ProgresoSeguimientoGrupo(hoy, ultimoUsoEn = hora(9.0 + 40.0 / 60), usosDetectados = listOf(hora(9.0)))
        val e = SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), p, hora(10.0), zona, null)
        assertEquals(2, e.vecesCompletado)
        assertEquals(20 * 60, e.segundosAcumulados)
        assertTrue(e.pagaPorNoUsar)
        // Sin uso, la racha corre sola desde que despiertas: el tutorial sigue haciendo falta.
        assertFalse(SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), null, hora(7.5), zona, null).tieneProgresoHoy)
    }

    @Test
    fun `con la proteccion apagada lo que dice Android corta la racha`() {
        // El monitor no anotó nada, pero Android vio Facebook de 9:00 a 9:40.
        val sesiones = listOf(PeriodoUso(hora(9.0), hora(9.0 + 40.0 / 60)))
        val e = SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), null, hora(10.0), zona, null, sesiones)
        assertEquals(2, e.vecesCompletado)
        assertEquals(20 * 60, e.segundosAcumulados)
        // Usándolas ahora mismo: la racha está en 0.
        val enUso = listOf(PeriodoUso(hora(9.5), hora(10.0)))
        assertEquals(0, SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), null, hora(10.0), zona, null, enUso).segundosAcumulados)
    }

    @Test
    fun `sin acceso al uso no paga por no usar y las educativas toman lo medido`() {
        val e = SeguimientoApps.calcular(mision(TipoGrupoApps.DISTRACCION), null, hora(20.0), zona, null, accesoAlUso = false)
        assertEquals(0, e.vecesCompletado)
        assertTrue(e.sinAccesoAlUso)
        val lectura = ProgresoSeguimientoGrupo(hoy, segundosAcumulados = 600)
        assertEquals(3, SeguimientoApps.calcular(mision(TipoGrupoApps.EDUCATIVAS, ciclo = 300), lectura, hora(11.0), zona, null, usoMedido = 900).vecesCompletado)
    }

    @Test
    fun `iOS - tracking reclama solo las vueltas nuevas`() {
        val m = mision(TipoGrupoApps.EDUCATIVAS, ciclo = 60)
        val antes = SeguimientoApps.calcular(m, ProgresoSeguimientoGrupo(hoy, segundosAcumulados = 180), hora(11.0), zona, null)
        assertEquals(3, antes.recompensasPendientes)
        assertTrue(antes.tieneProgresoHoy)
        val despues = ProgresoSeguimientoGrupo(hoy, segundosAcumulados = 300, unidadesTrackingReclamadas = mapOf(102 to 3))
        assertEquals(2, SeguimientoApps.calcular(m, despues, hora(11.0), zona, null).recompensasPendientes)
    }

    @Test
    fun `iOS - el aviso cambia cuando hay recompensas y cuenta bien`() {
        assertEquals("¡SIGUE SUMANDO!", AvisoMision.tracking(0).titulo)
        assertEquals("Tienes 1 recompensa para recoger", AvisoMision.tracking(1).detalle)
        assertEquals("Tienes 3 recompensas para recoger", AvisoMision.tracking(3).detalle)
        assertEquals(ColoresTF.Verde, AvisoMision.tracking(3).color)
    }

    @Test
    fun `iOS - la demo suma minutos y vueltas y luego reclama`() {
        val inicio = DemoTracking.fotograma(0.0, 300)
        assertEquals(0, inicio.segundos)
        assertEquals(0, inicio.recompensasPendientes)
        val mitad = DemoTracking.fotograma(1.9, 300)
        assertEquals(300, mitad.segundos)
        assertEquals(1, mitad.recompensasPendientes)
        assertEquals(0.0, mitad.progreso, 0.0)
        val reclamo = DemoTracking.fotograma(4.0, 300)
        assertEquals(DemoTracking.VUELTAS_DEMO, reclamo.recompensasPendientes)
        assertTrue(reclamo.presionando)
        assertEquals(0, DemoTracking.fotograma(DemoTracking.DURACION_CICLO, 300).segundos)
    }
}
