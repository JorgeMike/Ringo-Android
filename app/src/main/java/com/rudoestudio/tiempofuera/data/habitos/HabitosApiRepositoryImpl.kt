package com.rudoestudio.tiempofuera.data.habitos

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.data.red.ApiTiempoFuera
import com.rudoestudio.tiempofuera.data.red.HabitoDiarioDto
import com.rudoestudio.tiempofuera.data.red.HabitosDto
import com.rudoestudio.tiempofuera.data.red.llamarApi
import com.rudoestudio.tiempofuera.domain.habitos.HabitosApiRepository
import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia
import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject

/** `PUT`/`GET /me/habitos` (M15.12). En iOS: `HabitosAPIRepositoryImpl` y `HabitosDTO.swift`. */
class HabitosApiRepositoryImpl @Inject constructor(
    private val api: ApiTiempoFuera,
    private val json: Json,
) : HabitosApiRepository {

    override suspend fun guardar(dias: List<ResumenDiarioHabitos>) {
        llamarApi(json, "HabitosApiRepository", "No se pudieron respaldar tus hábitos.") {
            api.guardarHabitos(HabitosDto(dias.map { it.aDto() }))
        }
    }

    override suspend fun obtener(): List<ResumenDiarioHabitos> =
        llamarApi(json, "HabitosApiRepository", "No se pudieron traer tus hábitos.") { api.obtenerHabitos() }
            .dias.mapNotNull { it.aDominio() }
}

private const val SEGUNDOS_DIA = 24L * 60 * 60

/** El API acepta conteos de 0 a 100,000 (`Conteo` en `src/routes/habitos.ts`). */
private fun Int.conteo() = coerceIn(0, 100_000)

/** Respeta las validaciones del API, que rechaza el lote entero si un día no las cumple. */
internal fun ResumenDiarioHabitos.aDto(): HabitoDiarioDto {
    val m = monitor ?: HabitosMonitorDia()
    val a = app ?: HabitosAppDia()
    return HabitoDiarioDto(
        // LocalDate.toString() ya es "yyyy-MM-dd": el día de calendario, nunca un instante.
        dia = fecha.toString(),
        segundosUso = m.segundosUso.coerceIn(0, SEGUNDOS_DIA),
        limiteAlcanzado = m.limiteAlcanzado,
        avisosPorHora = List(24) { m.avisosPorHora.getOrElse(it) { 0 }.conteo() },
        abrioApp = a.abrioApp,
        comprasTiempoExtra = a.comprasTiempoExtra.conteo(),
        // El API exige que no superen a las compras totales.
        comprasEnSueno = a.comprasEnSueno.conteo().coerceAtMost(a.comprasTiempoExtra.conteo()),
        misionesCompletadas = a.misionesCompletadas.mapValues { it.value.conteo() },
        misionesRendidas = a.misionesRendidas.mapValues { it.value.conteo() },
        resistencias = a.resistencias.conteo(),
    )
}

/** Un día con fecha ilegible se descarta (como el `compactMap` de iOS). */
internal fun HabitoDiarioDto.aDominio(): ResumenDiarioHabitos? {
    val fecha = try {
        LocalDate.parse(dia)
    } catch (e: DateTimeParseException) {
        AppLogger.warning("Día de hábitos ilegible: $dia")
        return null
    }
    return ResumenDiarioHabitos(
        fecha = fecha,
        monitor = HabitosMonitorDia(segundosUso, limiteAlcanzado, List(24) { avisosPorHora.getOrElse(it) { 0 } }),
        app = HabitosAppDia(abrioApp, comprasTiempoExtra, comprasEnSueno, misionesCompletadas, misionesRendidas, resistencias),
    )
}
