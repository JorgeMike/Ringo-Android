package com.rudoestudio.tiempofuera.domain.misiones

import com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase
import com.rudoestudio.tiempofuera.domain.habitos.BonoHoraDificilUseCase
import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.perfil.ActivarRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.coroutines.cancellation.CancellationException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// Casos de uso de Domain/UseCases/Misiones de iOS y `CompletarMisionUseCase`.
// `CompletarMisionLigaUseCase` no se porta: en iOS nadie lo usa (las misiones de liga
// pasan por `CompletarMisionUseCase`).

/**
 * Avisa cuando se completa una misión, para que Inicio y Ligas se refresquen. En iOS:
 * `MisionesEventPublisher` (M1.9).
 */
@Singleton
class MisionesEventos @Inject constructor() {
    private val _completadas = MutableSharedFlow<ResultadoCompletarMision>(extraBufferCapacity = 8)
    val completadas: SharedFlow<ResultadoCompletarMision> = _completadas

    fun publicar(resultado: ResultadoCompletarMision) {
        _completadas.tryEmit(resultado)
    }
}

class ObtenerMisionPorIdUseCase @Inject constructor(
    private val repositorio: MisionRepository,
) {
    suspend operator fun invoke(id: Int): Mision? = repositorio.obtenerPorId(id)
}

/**
 * Registra la misión de hoy, activa la racha y paga. Las de liga (accesos rápidos) pagan energía
 * y poder y suben su liga, 1 nivel por día; las demás pagan su recompensa y, si son de un cartel
 * del nivel en juego, lo ganan (M16). En iOS: `CompletarMisionUseCase`; allá el cartel lo registra
 * `CarteleraViewModel` al recibir el evento, aquí no depende de que Inicio esté abierto.
 */
class CompletarMisionUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val progresoDiario: ProgresoDiarioRepository,
    private val progresoLigas: ProgresoLigaRepository,
    private val activarRacha: ActivarRachaUseCase,
    private val eventos: MisionesEventos,
    private val esperas: EsperaMisionesRepository,
    private val avanzarNivelLiga: AvanzarNivelLigaUseCase,
    private val cartelera: CarteleraDelDiaUseCase,
    private val jugadasMinijuego: JugadasMinijuegoRepository,
    private val historial: HistorialHabitosRepository,
    private val bonoHoraDificil: BonoHoraDificilUseCase,
    private val reloj: Clock,
) {
    /**
     * [unidades]: vueltas completadas en misiones que se repiten (1 en las de una sola vez).
     * @throws MisionEnEspera si es una misión rápida de liga que no ha cumplido su hora de espera.
     */
    suspend operator fun invoke(mision: Mision, unidades: Int): ResultadoCompletarMision {
        // Las misiones rápidas de liga no vuelven a pagar hasta que pasa su espera.
        val ahora = reloj.instant()
        mision.disponibleEn(esperas.ultimaVez(mision.id), ahora)?.let { throw MisionEnEspera(it, ahora) }

        val hoy = LocalDate.now(reloj)
        val progresoHoy = progresoDiario.obtenerProgreso(hoy) ?: ProgresoDiario(hoy, emptyList())
        if (mision.tipoMision != TipoMision.TRACKING && !progresoHoy.estaCompletada(mision.id)) {
            progresoDiario.guardarProgreso(progresoHoy.copy(misiones = progresoHoy.misiones + mision.id))
            val division = HabitosAppDia.clave(mision)
            historial.actualizarApp(hoy) { it.copy(misionesCompletadas = it.misionesCompletadas + (division to (it.misionesCompletadas[division] ?: 0) + 1)) }
        }

        val racha = activarRacha()

        mision.ligaId?.let { ligaId ->
            val recompensa = (MisionesEspeciales.recompensa(mision) ?: RecompensaMision()).multiplicada(unidades)
            perfiles.guardarPerfil(perfiles.obtenerPerfil().agregarRecompensa(recompensa, ahora))
            // La EXP de la misión ya no se paga: solo dice cuánto hábito fue, para el balance semanal.
            val expHabito = (mision.recompensa.exp ?: 0) * maxOf(unidades, 1).toDouble()
            val subida = avanzarNivelLiga(ligaId, expHabito)
            val progresoLiga = subida ?: progresoLigas.obtenerProgreso(ligaId)
            if (mision.esperaTrasCompletar != null) esperas.registrar(mision.id, ahora)
            return ResultadoCompletarMision(mision, racha, recompensa, progresoLiga, ligaSubida = ligaId.takeIf { subida != null })
                .also(eventos::publicar)
        }

        // +50 % de monedas si se abrió desde el aviso de la hora difícil (M15.11).
        val recompensa = bonoHoraDificil.aplicar(mision.recompensa.multiplicada(unidades), mision)
        perfiles.guardarPerfil(perfiles.obtenerPerfil().agregarRecompensa(recompensa, ahora))
        if (mision.tipoMision in ObtenerMinijuegosUseCase.TIPOS) jugadasMinijuego.registrar(mision.id, hoy)

        // Ya se pagó: si la cartelera falla no se puede pedir que reclame otra vez.
        val funcion = try {
            cartelera.registrarMisionCompletada(mision.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.error(e, "CompletarMisionUseCase")
            null
        }
        return ResultadoCompletarMision(mision, racha, recompensa, golpePinataDisponible = funcion?.premioDisponible == true, ligaSubida = funcion?.ligaSubida)
            .also(eventos::publicar)
    }
}
