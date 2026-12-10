package com.rudoestudio.tiempofuera.domain.habitos

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

// Respaldo del historial de hábitos en la cuenta (M15.12, iOS 1.2): `PUT`/`GET /me/habitos`.

/** En iOS: `HabitosAPIRepositoryProtocol`. */
interface HabitosApiRepository {
    /** Guarda los días en la cuenta. Idempotente: reenviar un día lo reemplaza entero. */
    suspend fun guardar(dias: List<ResumenDiarioHabitos>)

    /** Los últimos 60 días guardados en la cuenta. */
    suspend fun obtener(): List<ResumenDiarioHabitos>
}

/**
 * Sube el historial de hábitos a la cuenta y lo trae de vuelta al reinstalar. En iOS:
 * `SincronizarHabitosUseCase`. Allá la subida corre al abrir la app; aquí la corre
 * `SincronizacionWorker` (con sesión, onboarding terminado e internet), que además se repite
 * cada 12 h aunque no se abra la app. Ninguna falla de red llega a la UI: se reintenta después.
 */
class SincronizarHabitosUseCase @Inject constructor(
    private val historial: HistorialHabitosRepository,
    private val api: HabitosApiRepository,
    private val estados: EstadoEngagementRepository,
    private val reloj: Clock,
) {
    /** "Respaldar mis hábitos en mi cuenta", del perfil. Prendido de entrada, como en iOS. */
    suspend fun activa(): Boolean = !estados.obtener().sincronizacionHabitosDesactivada

    suspend fun cambiarActiva(activa: Boolean) = estados.actualizar { it.copy(sincronizacionHabitosDesactivada = !activa) }

    /** Sube los días nuevos, como máximo una vez al día. Si falla, se reintenta en la próxima vuelta. */
    suspend fun subirSiCorresponde() {
        val hoy = LocalDate.now(reloj)
        val estado = estados.obtener()
        if (estado.sincronizacionHabitosDesactivada) return
        val ultima = estado.ultimaSincronizacionHabitos
        if (ultima == hoy) return

        // Desde el día anterior a la última subida: ese día pudo seguir sumando después de subirlo.
        val desde = ultima?.minusDays(1) ?: LocalDate.MIN
        val dias = historial.ultimosDias(HistorialHabitosRepository.DIAS_CONSERVADOS.toInt(), hoy)
            .filter { it.tieneDatos && it.fecha >= desde }
        try {
            if (dias.isNotEmpty()) api.guardar(dias)
            estados.actualizar { it.copy(ultimaSincronizacionHabitos = hoy) }
        } catch (e: Exception) {
            AppLogger.error(e, "SincronizarHabitosUseCase.subir")
        }
    }

    /** Trae el historial de la cuenta y llena los días que faltan en el teléfono (tras reinstalar). */
    suspend fun restaurar() {
        if (!activa()) return
        val hoy = LocalDate.now(reloj)
        try {
            val remotos = api.obtener()
            val locales = historial.ultimosDias(HistorialHabitosRepository.DIAS_CONSERVADOS.toInt(), hoy).associateBy { it.fecha }
            var restauroAlgo = false
            // Lo local gana: solo se llenan los días que el teléfono no tiene. Hoy lo escribe el propio día.
            for (remoto in remotos) {
                if (remoto.fecha >= hoy) continue
                val local = locales[remoto.fecha]
                val monitor = remoto.monitor
                if (local?.monitor == null && monitor != null) {
                    historial.actualizarMonitor(remoto.fecha) { monitor }
                    restauroAlgo = true
                }
                val app = remoto.app
                if (local?.app == null && app != null) {
                    historial.actualizarApp(remoto.fecha) { app }
                    restauroAlgo = true
                }
            }
            // El historial vuelve con la reinstalación pero el estado local no: sin esto, reinstalar
            // daría otra vez el sobre por bajar el límite (una granja de sobres).
            if (restauroAlgo) estados.actualizar { it.copy(ultimoSobrePorMeta = it.ultimoSobrePorMeta ?: hoy) }
        } catch (e: Exception) {
            AppLogger.error(e, "SincronizarHabitosUseCase.restaurar")
        }
    }
}
