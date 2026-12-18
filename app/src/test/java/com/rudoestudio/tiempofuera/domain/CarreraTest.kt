package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.domain.misiones.CuentasCarrera
import com.rudoestudio.tiempofuera.domain.misiones.PuntoGps
import com.rudoestudio.tiempofuera.domain.misiones.RecorridoCarrera
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class CarreraTest {
    /** ~1.11 m por cada 0.00001° de latitud. */
    private val metroEnGrados = 1 / 111_195.0

    /** Un punto [metros] al norte del origen, a los [segundos]. */
    private fun p(metros: Double, segundos: Double, precision: Double = 5.0) =
        PuntoGps(19.4326 + metros * metroEnGrados, -99.1332, precision, (segundos * 1000).toLong())

    /** Va metiendo los puntos uno por uno, cada uno recién llegado. */
    private fun correr(vararg puntos: PuntoGps) =
        puntos.fold(RecorridoCarrera()) { r, punto -> r.incorporar(listOf(punto), punto.tiempoMs) }

    @Test
    fun `trotar suma la distancia y la velocidad es la mediana`() {
        // 3 m/s (10.8 km/h), un punto cada 5 s.
        val r = correr(*Array(11) { p(it * 15.0, it * 5.0) })
        assertEquals(150.0, r.distanciaMetros, 0.5)
        assertEquals(10.8, r.velocidadMedidaKmh, 0.1)
        assertEquals(11, r.ruta.size)
    }

    @Test
    fun `lecturas imprecisas o viejas no cuentan`() {
        val r = RecorridoCarrera()
            .incorporar(listOf(p(0.0, 0.0)), 0)
            .incorporar(listOf(p(15.0, 5.0, precision = 30.0)), 5_000) // mucho error
            .incorporar(listOf(p(15.0, 5.0)), 20_000) // llegó hace 15 s
            .incorporar(listOf(p(-5.0, 5.0, precision = -1.0)), 5_000) // sin precisión
        assertEquals(0.0, r.distanciaMetros, 0.0)
        assertEquals(1, r.ruta.size)
    }

    @Test
    fun `ir en coche no cuenta`() {
        // 20 m/s ≈ 72 km/h.
        val r = correr(p(0.0, 0.0), p(100.0, 5.0), p(200.0, 10.0))
        assertEquals(0.0, r.distanciaMetros, 0.0)
    }

    @Test
    fun `un salto del GPS se ignora y la carrera sigue`() {
        val r = correr(p(0.0, 0.0), p(15.0, 5.0), p(500.0, 6.0), p(30.0, 10.0))
        assertEquals(30.0, r.distanciaMetros, 0.5)
    }

    @Test
    fun `quedarse quieto no suma aunque el GPS baile`() {
        // Se mueve de un lado a otro menos que el error del GPS.
        val r = correr(p(0.0, 0.0), p(4.0, 2.0), p(-3.0, 4.0), p(5.0, 6.0), p(1.0, 8.0))
        assertEquals(0.0, r.distanciaMetros, 0.0)
    }

    @Test
    fun `la velocidad baja a cero tras 5 s sin moverse`() {
        val r = correr(p(0.0, 0.0), p(15.0, 5.0))
        assertTrue(r.velocidadKmh(9_000) > 0)
        assertEquals(0.0, r.velocidadKmh(10_001), 0.0)
    }

    @Test
    fun `puntos que llegan juntos se ordenan por hora`() {
        val r = RecorridoCarrera().incorporar(listOf(p(30.0, 10.0), p(0.0, 0.0), p(15.0, 5.0)), 10_000)
        assertEquals(30.0, r.distanciaMetros, 0.5)
    }

    @Test
    fun `cuentas como iOS`() {
        val mision = CATALOGO_MISIONES_LIGA.first { it.tipoMision == TipoMision.CARRERA }
        assertEquals(1_000.0, CuentasCarrera.distanciaObjetivo(mision), 0.0)
        assertEquals(72.52, CuentasCarrera.calorias(1_000.0), 0.01)
        assertEquals(6.0, CuentasCarrera.velocidadPromedioKmh(1_000.0, 600), 0.001)
        assertEquals(0.0, CuentasCarrera.velocidadPromedioKmh(1_000.0, 0), 0.0)
        assertEquals("Carrera matutina", CuentasCarrera.tituloActividad(LocalTime.of(5, 0)))
        assertEquals("Carrera vespertina", CuentasCarrera.tituloActividad(LocalTime.of(18, 59)))
        assertEquals("Carrera nocturna", CuentasCarrera.tituloActividad(LocalTime.of(4, 59)))
        assertEquals("01:02:03", CuentasCarrera.formatoTiempo(3_723))
    }
}
