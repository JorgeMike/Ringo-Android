package com.rudoestudio.tiempofuera.domain.ligas

import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Intentos usados por barrera y día. En iOS: `IntentosBarreraRepositoryProtocol`. */
interface IntentosBarreraRepository {
    suspend fun intentosUsados(ligaId: Int, nivelId: Int, dia: LocalDate): Int

    suspend fun registrarIntento(ligaId: Int, nivelId: Int, dia: LocalDate)

    /** Herramienta de prueba (solo debug): devuelve los intentos de hoy en esa barrera. */
    suspend fun reiniciar(ligaId: Int, nivelId: Int, dia: LocalDate)
}

/**
 * Entrar a pelear una barrera gasta un intento: 3 al día por barrera, +1 si hoy completaste una
 * misión (iOS 1.2). Salir a medias no lo devuelve. En iOS: `IntentosBarreraUseCase`, que sabe de
 * la misión del día por el historial de hábitos (M15.11); aquí, por el progreso diario.
 */
class IntentosBarreraUseCase @Inject constructor(
    private val repositorio: IntentosBarreraRepository,
    private val progresoDiario: ProgresoDiarioRepository,
    private val reloj: Clock,
) {
    suspend fun restantes(ligaId: Int, nivelId: Int): Int {
        val hoy = LocalDate.now(reloj)
        val completoMisionHoy = progresoDiario.obtenerProgreso(hoy)?.misiones.orEmpty().isNotEmpty()
        val maximo = INTENTOS_POR_DIA + if (completoMisionHoy) 1 else 0
        return (maximo - repositorio.intentosUsados(ligaId, nivelId, hoy)).coerceAtLeast(0)
    }

    /** Herramienta de prueba (solo debug): devuelve los intentos de hoy. */
    suspend fun reiniciarDeHoy(ligaId: Int, nivelId: Int) = repositorio.reiniciar(ligaId, nivelId, LocalDate.now(reloj))

    /** Gasta un intento si queda alguno. Devuelve si se pudo. */
    suspend fun consumir(ligaId: Int, nivelId: Int): Boolean {
        if (restantes(ligaId, nivelId) <= 0) return false
        repositorio.registrarIntento(ligaId, nivelId, LocalDate.now(reloj))
        return true
    }

    companion object {
        const val INTENTOS_POR_DIA = 3

        val MENSAJE_SIN_INTENTOS = "Ya usaste tus $INTENTOS_POR_DIA intentos de hoy en esta barrera. " +
            "Vuelve mañana o completa una misión para ganar un intento extra."
    }
}

/** Si ya se pidió no volver a ver las instrucciones de la pelea. En iOS: `@AppStorage("minijuegoBarrera.ocultarInstrucciones")`. */
interface PreferenciasPeleaRepository {
    suspend fun ocultarInstrucciones(): Boolean

    suspend fun guardarOcultarInstrucciones(ocultar: Boolean)
}
