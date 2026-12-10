package com.rudoestudio.tiempofuera.data.habitos

import com.rudoestudio.tiempofuera.data.red.HabitosDto
import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia
import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** El DTO de `/me/habitos` (M15.12): los de `SincronizacionHabitosTests` de iOS y las validaciones del API. */
class HabitosDtoTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun `iOS - el DTO manda el día como texto y respeta las reglas del backend`() {
        val app = HabitosAppDia(comprasTiempoExtra = 1, comprasEnSueno = 3) // inconsistente: el API lo rechazaría
        val dto = ResumenDiarioHabitos(LocalDate.of(2026, 10, 27), null, app).aDto()
        val texto = json.encodeToString(HabitosDto.serializer(), HabitosDto(listOf(dto)))

        assertEquals(1, dto.comprasEnSueno)
        assertEquals(24, dto.avisosPorHora.size)
        assertTrue(texto.contains("\"dia\":\"2026-10-27\""))
    }

    @Test
    fun `acota los valores a lo que acepta el API`() {
        val monitor = HabitosMonitorDia(segundosUso = 200_000, avisosPorHora = List(30) { 200_000 })
        val dto = ResumenDiarioHabitos(LocalDate.of(2026, 10, 27), monitor, HabitosAppDia(resistencias = -2)).aDto()

        assertEquals(86_400L, dto.segundosUso)
        assertEquals(24, dto.avisosPorHora.size)
        assertEquals(100_000, dto.avisosPorHora.max())
        assertEquals(0, dto.resistencias)
    }

    @Test
    fun `lo que regresa el API vuelve al dominio y un día ilegible se descarta`() {
        val respuesta = """
            {"dias":[
              {"dia":"2026-10-26","segundosUso":5400,"limiteAlcanzado":true,"avisosPorHora":[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,3,0],
               "abrioApp":true,"comprasTiempoExtra":1,"comprasEnSueno":1,"misionesCompletadas":{"ejercicio":2},"misionesRendidas":{},"resistencias":0},
              {"dia":"26/10/2026","segundosUso":1,"limiteAlcanzado":false,"avisosPorHora":[],
               "abrioApp":false,"comprasTiempoExtra":0,"comprasEnSueno":0,"misionesCompletadas":{},"misionesRendidas":{},"resistencias":0}
            ]}
        """.trimIndent()

        val dias = json.decodeFromString(HabitosDto.serializer(), respuesta).dias.mapNotNull { it.aDominio() }

        assertEquals(1, dias.size)
        assertEquals(LocalDate.of(2026, 10, 26), dias[0].fecha)
        assertEquals(5400L, dias[0].monitor?.segundosUso)
        assertEquals(3, dias[0].monitor?.avisosPorHora?.get(22))
        assertEquals(2, dias[0].app?.misionesCompletadas?.get("ejercicio"))
    }

    @Test
    fun `iOS - agregar campos al estado no borra lo guardado`() {
        // Un estado guardado por una versión sin los campos de sincronización.
        val viejo = """{"ultimoSobrePorMeta":"2026-10-01","enfriamientos":{}}"""
        val estado = json.decodeFromString(EstadoEngagementGuardado.serializer(), viejo).aDominio()

        assertNotNull(estado.ultimoSobrePorMeta)
        assertFalse(estado.sincronizacionHabitosDesactivada)
        assertNull(estado.ultimaSincronizacionHabitos)
    }
}
