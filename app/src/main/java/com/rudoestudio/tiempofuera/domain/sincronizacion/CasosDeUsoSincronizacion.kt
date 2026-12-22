package com.rudoestudio.tiempofuera.domain.sincronizacion

import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.luchadores.LuchadorRepository
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilLocalSeeder
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilOnboardingExistente
import com.rudoestudio.tiempofuera.domain.perfil.RachaVigencia
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import java.time.Clock
import javax.inject.Inject

// Casos de uso de Domain/UseCases/API de iOS que tocan datos locales. Los que solo
// pasan la llamada al API (`ActualizarPerfilUsuario`, `GuardarProgresoUsuario`…) no se
// portan: se llama directo a `UserApiRepository`.

/**
 * Junta y aplica el progreso local que se sincroniza con la nube. En iOS:
 * `ProgresoLocalProvider` (Data/Repositories/API).
 */
class ProgresoLocal @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val luchadores: LuchadorRepository,
    private val progresoLigas: ProgresoLigaRepository,
    private val reloj: Clock,
) {
    suspend fun leer(): SincronizacionProgreso {
        val perfil = perfiles.obtenerPerfil()
        return SincronizacionProgreso(
            ligas = progresoLigas.obtenerParaSincronizar(),
            luchadores = luchadores.obtenerParaSincronizar().filter { it.cantidad > 0 },
            progreso = ProgresoUsuarioRemoto(
                luchadorId = perfil.luchadorSeleccionado.id,
                puntosPoder = perfil.puntosPoder,
                monedas = perfil.monedas,
                diasRacha = RachaVigencia.diasVigentes(perfil.diasRacha, perfil.lastActivityDate, reloj.instant(), reloj.zone),
                protectoresRacha = perfil.protectoresRacha,
                lastActivityDate = perfil.lastActivityDate,
            ),
        )
    }

    suspend fun aplicar(sincronizacion: SincronizacionProgreso) {
        // Primero luchadores y ligas, para leer al luchador equipado ya actualizado.
        luchadores.sembrar(sincronizacion.luchadores)
        progresoLigas.sembrar(sincronizacion.ligas)

        val remoto = sincronizacion.progreso
        val perfil = perfiles.obtenerPerfil()
        val ultimaActividad = remoto.lastActivityDate ?: perfil.lastActivityDate
        perfiles.guardarPerfil(
            perfil.copy(
                puntosPoder = remoto.puntosPoder,
                monedas = remoto.monedas,
                diasRacha = RachaVigencia.diasVigentes(remoto.diasRacha, ultimaActividad, reloj.instant(), reloj.zone),
                protectoresRacha = remoto.protectoresRacha,
                lastActivityDate = ultimaActividad,
                luchadorSeleccionado = luchadores.obtenerPorId(remoto.luchadorId) ?: perfil.luchadorSeleccionado,
            ),
        )
    }
}

/** Sube el progreso local a la nube (M1.5, M16.13). En iOS: `SincronizarProgresoUseCase`. */
class SincronizarProgresoUseCase @Inject constructor(
    private val local: ProgresoLocal,
    private val api: UserApiRepository,
    private val registro: RegistroSubidas,
) {
    /** Sube todo y aplica la respuesta del servidor (botón del perfil). */
    suspend operator fun invoke(): SincronizacionProgreso {
        val actual = local.leer()
        val respuesta = api.sincronizar(actual)
        registro.recordar(actual.huella())
        local.aplicar(respuesta)
        return respuesta
    }

    /**
     * Sube solo si algo cambió desde la última subida confirmada (al salir de la app). No se
     * aplica la respuesta: el servidor devuelve lo mismo que se mandó, y aplicarla pisaría lo
     * que se haya ganado mientras la petición iba en camino. Devuelve si subió.
     */
    suspend fun subirSiHayCambios(): Boolean {
        val actual = local.leer()
        val huella = actual.huella()
        if (registro.ultimaHuella() == huella) return false
        api.sincronizar(actual)
        // Solo tras la confirmación: si falla o la app muere antes, la próxima vez se vuelve a subir.
        registro.recordar(huella)
        return true
    }
}

/** Baja el perfil de la nube y siembra luchadores y ligas. En iOS: `ObtenerPerfilUsuarioUseCase`. */
class ObtenerPerfilUsuarioUseCase @Inject constructor(
    private val api: UserApiRepository,
    private val seeder: PerfilLocalSeeder,
) {
    suspend operator fun invoke(): PerfilOnboardingExistente =
        api.obtenerPerfil().also { seeder.sincronizar(it.luchadores, it.ligas) }
}
