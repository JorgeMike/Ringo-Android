package com.rudoestudio.tiempofuera.domain.bloqueo

import com.rudoestudio.tiempofuera.domain.HistoricoFake
import com.rudoestudio.tiempofuera.domain.NotificacionesFake
import com.rudoestudio.tiempofuera.domain.PerfilesFake
import com.rudoestudio.tiempofuera.domain.SuenoFake
import com.rudoestudio.tiempofuera.domain.perfil.HorarioDia
import com.rudoestudio.tiempofuera.domain.reloj
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** M3.12 (detectar y el plazo para recuperarla, 18/12/2026) y M3.13 (consecuencia, 13/11/2026). */
class ProteccionTest {
    private val hoy = LocalDate.of(2026, 11, 13)
    private val ahora = reloj(hoy, 12).instant()
    private val conectada = EstadoProteccion(conectadaDesde = ahora.minusSeconds(3600), ultimoLatido = ahora.minusSeconds(60))

    @Test
    fun `diagnostico de la proteccion`() {
        val d = VigilanteProteccion::diagnosticar
        assertEquals(DiagnosticoProteccion.SIN_CONFIGURAR, d(conectada, false, false, ahora))
        assertEquals(DiagnosticoProteccion.SIN_CONFIGURAR, d(EstadoProteccion(), false, true, ahora)) // nunca la prendió
        assertEquals(DiagnosticoProteccion.ACTIVA, d(conectada, true, true, ahora))
        assertEquals(DiagnosticoProteccion.APAGADA, d(conectada, false, true, ahora))
        assertEquals(DiagnosticoProteccion.ATORADA, d(conectada, true, true, ahora.plusSeconds(20 * 60)))
        assertEquals(DiagnosticoProteccion.ATORADA, d(EstadoProteccion(), true, true, ahora)) // prendida pero nunca conectó
    }

    private val perfiles = PerfilesFake()
    private val historico = HistoricoFake()
    private val notificaciones = NotificacionesFake()
    private fun penalizar() = PenalizarProteccionApagadaUseCase(perfiles, historico, reloj(hoy, 12))

    @Test
    fun `apagarla gasta un protector y deja el dia protegido`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        assertEquals(ResultadoPenalizacion.PROTECTOR_GASTADO, penalizar()())
        assertEquals(7, perfiles.actual.diasRacha)
        assertEquals(1, perfiles.actual.protectoresRacha)
        assertEquals(true, historico.obtenerRegistro(hoy)?.usoProtectorRacha)
    }

    @Test
    fun `sin protector la racha se va a cero, y sin racha no se pierde nada`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 0)
        assertEquals(ResultadoPenalizacion.RACHA_PERDIDA, penalizar()())
        assertEquals(0, perfiles.actual.diasRacha)
        perfiles.actual = perfiles.actual.copy(protectoresRacha = 1)
        assertEquals(ResultadoPenalizacion.NADA_QUE_PERDER, penalizar()())
        assertEquals(1, perfiles.actual.protectoresRacha)
    }

    private class ProteccionFake(var estado: EstadoProteccion) : ProteccionRepository {
        override suspend fun estado() = estado
        override suspend fun registrarConexion(fecha: Instant, recuperacion: Boolean) {
            val recientes = estado.recuperaciones.filter { it > fecha.minus(RecuperacionProteccion.VENTANA_RECUPERACIONES) }
            estado = EstadoProteccion(fecha, fecha, recuperaciones = recientes + listOfNotNull(fecha.takeIf { recuperacion }))
        }
        override suspend fun registrarLatido(fecha: Instant) { estado = estado.copy(ultimoLatido = fecha) }
        override suspend fun registrarVistaPrendida(fecha: Instant) { estado = estado.copy(vistaPrendida = fecha) }
        override suspend fun registrarApagado(desde: Instant, plazoHasta: Instant?, porActualizacion: Boolean) {
            if (estado.apagadaDesde == null) estado = estado.copy(apagadaDesde = desde, plazoHasta = plazoHasta, porActualizacion = porActualizacion)
        }
        override suspend fun marcarConsecuenciaAplicada() { estado = estado.copy(consecuenciaAplicada = true) }
        override suspend fun marcarRecordatorioMostrado() { estado = estado.copy(recordatorioMostrado = true) }
    }

    /** Cuándo se actualizó la app por última vez (para los tests de actualización). */
    private var actualizada: Instant? = null

    private fun atender(
        proteccion: ProteccionRepository,
        accesibilidad: Boolean,
        hora: Int = 12,
        minuto: Int = 0,
        cobrar: Boolean = true,
        dia: LocalDate = hoy,
    ) = AtenderProteccionUseCase(
        permisos = object : RevisorPermisos {
            override fun estado() = EstadoPermisos(accesibilidad, accesoAlUso = true, notificaciones = true, sinAhorroBateria = true)
        },
        proteccion = proteccion,
        selecciones = object : AppSelectionRepository {
            override val selecciones: Flow<Map<String, SeleccionAppsGrupo>> =
                MutableStateFlow(mapOf("distraccion" to SeleccionAppsGrupo("distraccion", setOf("com.instagram"))))
            override suspend fun obtenerSeleccion(grupoId: String) = null
            override suspend fun guardarSeleccion(seleccion: SeleccionAppsGrupo) = Unit
        },
        penalizar = penalizar(),
        notificaciones = notificaciones,
        perfiles = perfiles,
        sueno = SuenoFake(),
        infoApp = object : InfoApp {
            override fun ultimaActualizacion() = actualizada
        },
        reloj = reloj(dia, hora, minuto),
        cobrar = cobrar,
    )

    private fun a(hora: Int, minuto: Int = 0, dia: LocalDate = hoy) = reloj(dia, hora, minuto).instant()

    // region Plazo (sin perfil ni sueño: despierta a las 7:00 y duerme a las 23:00)

    private val horario = HorarioDia(despertar = 7 * 60, dormir = 23 * 60)

    @Test
    fun `el plazo son 3 horas despierto`() {
        val zona = reloj().zone
        assertEquals(a(15), RecuperacionProteccion.vence(a(12), horario, zona))
        // 21:30: hora y media antes de dormir y la otra hora y media al despertar.
        assertEquals(a(8, 30, hoy.plusDays(1)), RecuperacionProteccion.vence(a(21, 30), horario, zona))
        // Dormido (2:00): empieza a contar a las 7:00.
        assertEquals(a(10), RecuperacionProteccion.vence(a(2), horario, zona))
        // Duerme después de medianoche (1:00 a 9:00).
        val desvelado = HorarioDia(despertar = 9 * 60, dormir = 60)
        assertEquals(a(10, 0, hoy.plusDays(1)), RecuperacionProteccion.vence(a(23), desvelado, zona))
    }

    @Test
    fun `el reloj corre desde la ultima senal de vida`() {
        val estado = conectada.copy(conectadaDesde = a(8), ultimoLatido = a(9), vistaPrendida = a(10))
        assertEquals(a(10), RecuperacionProteccion.inicioApagado(estado, a(12)))
        assertEquals(a(12), RecuperacionProteccion.inicioApagado(EstadoProteccion(), a(12)))
    }

    // endregion

    @Test
    fun `al apagarla da 3 horas, avisa y recuerda media hora antes`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        val proteccion = ProteccionFake(conectada.copy(ultimoLatido = ahora))
        assertEquals(DiagnosticoProteccion.APAGADA, atender(proteccion, accesibilidad = false)())
        assertEquals(a(15), proteccion.estado.plazoHasta)
        assertEquals(2, perfiles.actual.protectoresRacha)
        assertTrue(notificaciones.mostradas.single().second.contains("hasta las 15:00"))
        assertEquals(a(14, 30), notificaciones.programadas[AtenderProteccionUseCase.ID_RECORDATORIO])

        atender(proteccion, accesibilidad = false, hora = 14)() // el vigilante: todavía hay tiempo
        assertEquals(1, notificaciones.mostradas.size)
        // La alarma puede llegar tarde: a media hora el vigilante recuerda, una sola vez.
        atender(proteccion, accesibilidad = false, hora = 14, minuto = 35)()
        atender(proteccion, accesibilidad = false, hora = 14, minuto = 50)()
        assertEquals(2, notificaciones.mostradas.size)
        assertEquals(AtenderProteccionUseCase.ID_RECORDATORIO, notificaciones.mostradas.last().first)
        assertEquals(2, perfiles.actual.protectoresRacha)
    }

    @Test
    fun `apagarla a mano despues de una actualizacion que no la apago no cuenta como actualizacion`() = runTest {
        // Se actualizó a las 11:50, el servicio se reconectó a las 11:51 y la apagó a las 12:00.
        actualizada = a(11, 50)
        val proteccion = ProteccionFake(EstadoProteccion(conectadaDesde = a(11, 51), ultimoLatido = a(12), recuperaciones = listOf(a(9))))
        atender(proteccion, accesibilidad = false)()
        assertEquals(false, proteccion.estado.porActualizacion)
        assertEquals(null, proteccion.estado.plazoHasta) // ya había usado su rescate
    }

    @Test
    fun `si vence el plazo se cobra una sola vez`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        val proteccion = ProteccionFake(conectada.copy(ultimoLatido = ahora))
        atender(proteccion, accesibilidad = false)()
        atender(proteccion, accesibilidad = false, hora = 15, minuto = 5)()
        atender(proteccion, accesibilidad = false, hora = 15, minuto = 20)()
        assertEquals(1, perfiles.actual.protectoresRacha)
        assertTrue(notificaciones.mostradas.last().second.startsWith("Se acabó el tiempo"))
        assertTrue(AtenderProteccionUseCase.ID_RECORDATORIO !in notificaciones.programadas)
    }

    @Test
    fun `si la app se entera tarde y ya vencio, se cobra de una vez`() = runTest {
        // "Forzar cierre" a las 8:00; la app se abre a las 12:00.
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 0)
        val proteccion = ProteccionFake(conectada.copy(conectadaDesde = a(7), ultimoLatido = a(8)))
        atender(proteccion, accesibilidad = false)()
        assertEquals(0, perfiles.actual.diasRacha)
        assertEquals(1, notificaciones.mostradas.size)
    }

    @Test
    fun `prenderla a tiempo salva la racha y gasta el rescate de la semana`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        val proteccion = ProteccionFake(conectada.copy(ultimoLatido = ahora))
        atender(proteccion, accesibilidad = false)()
        atender(proteccion, accesibilidad = true, hora = 13).alConectarse()
        assertEquals(listOf(a(13)), proteccion.estado.recuperaciones)
        assertTrue(notificaciones.mostradas.last().second.contains("rescate de esta semana"))
        assertTrue(AtenderProteccionUseCase.ID_RECORDATORIO !in notificaciones.programadas)
        assertEquals(2, perfiles.actual.protectoresRacha)

        // Otro apagado a los 3 días: ya no hay plazo.
        val otroDia = hoy.plusDays(3)
        proteccion.registrarLatido(a(12, 0, otroDia))
        atender(proteccion, accesibilidad = false, dia = otroDia)()
        assertEquals(null, proteccion.estado.plazoHasta)
        assertEquals(1, perfiles.actual.protectoresRacha)
        assertTrue(notificaciones.mostradas.last().second.startsWith("Ya usaste tu rescate"))
    }

    @Test
    fun `a la semana vuelve a haber rescate`() = runTest {
        val proteccion = ProteccionFake(conectada.copy(ultimoLatido = ahora, recuperaciones = listOf(a(12).minus(java.time.Duration.ofDays(8)))))
        atender(proteccion, accesibilidad = false)()
        assertEquals(a(15), proteccion.estado.plazoHasta)
    }

    @Test
    fun `si la apago una actualizacion hay plazo aunque ya haya usado el rescate, y no lo gasta`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        val proteccion = ProteccionFake(conectada.copy(conectadaDesde = a(8), ultimoLatido = a(11, 58), recuperaciones = listOf(a(9))))
        actualizada = a(11, 59)
        atender(proteccion, accesibilidad = false)()
        assertEquals(true, proteccion.estado.porActualizacion)
        assertEquals(a(14, 58), proteccion.estado.plazoHasta)
        assertTrue(notificaciones.mostradas.single().second.contains("al actualizar"))

        atender(proteccion, accesibilidad = true, hora = 12, minuto = 10).alConectarse()
        assertEquals(listOf(a(9)), proteccion.estado.recuperaciones)
        assertEquals(2, perfiles.actual.protectoresRacha)
    }

    @Test
    fun `en desarrollo da el plazo pero al vencer no cobra`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7, protectoresRacha = 2)
        val proteccion = ProteccionFake(conectada.copy(ultimoLatido = ahora))
        assertEquals(DiagnosticoProteccion.APAGADA, atender(proteccion, accesibilidad = false, cobrar = false)())
        atender(proteccion, accesibilidad = false, hora = 16, cobrar = false)()
        atender(proteccion, accesibilidad = false, hora = 17, cobrar = false)()
        assertEquals(7, perfiles.actual.diasRacha)
        assertEquals(2, perfiles.actual.protectoresRacha)
        assertEquals(null, historico.obtenerRegistro(hoy))
        assertEquals(2, notificaciones.mostradas.size)
        assertTrue(notificaciones.mostradas.last().second.contains("Versión de desarrollo"))
    }

    @Test
    fun `atorada solo avisa, y al abrir la app no avisa`() = runTest {
        perfiles.actual = perfiles.actual.copy(diasRacha = 7)
        val vieja = ProteccionFake(conectada.copy(ultimoLatido = ahora.minusSeconds(3600)))
        assertEquals(DiagnosticoProteccion.ATORADA, atender(vieja, accesibilidad = true)(avisarAtorada = false))
        assertTrue(notificaciones.mostradas.isEmpty())
        atender(vieja, accesibilidad = true)()
        assertTrue(notificaciones.mostradas.single().second.contains("Apágala y vuélvela a prender"))
        assertEquals(7, perfiles.actual.diasRacha)
        assertEquals(ahora, vieja.estado.vistaPrendida)
    }

    @Test
    fun `hora legible del plazo`() {
        val zona = reloj().zone
        assertEquals("las 15:00", AtenderProteccionUseCase.horaLegible(a(15), a(12), zona))
        assertEquals("mañana a las 8:30", AtenderProteccionUseCase.horaLegible(a(8, 30, hoy.plusDays(1)), a(21), zona))
    }
}
