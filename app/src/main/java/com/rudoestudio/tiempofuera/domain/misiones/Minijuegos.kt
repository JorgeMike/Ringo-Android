package com.rudoestudio.tiempofuera.domain.misiones

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Los minijuegos de Inicio: los dos de memoria de iOS (escena y secuencia) y, solo en Android, el
 * de operaciones. Son fijos: siempre los mismos, y la cartelera no los sortea para no repetirlos.
 * En iOS: `ObtenerMinijuegosUseCase` (M16.7).
 */
class ObtenerMinijuegosUseCase @Inject constructor(
    private val misiones: MisionRepository,
) {
    suspend operator fun invoke(): List<Mision> {
        val catalogo = misiones.obtenerMisionesDiarias()
        return TIPOS.mapNotNull { tipo -> catalogo.filter { it.tipoMision == tipo }.minByOrNull { it.id } }
    }

    companion object {
        /** Los de memoria, como en iOS: practicar uno evita que el otro baje de nivel. */
        val TIPOS_MEMORIA = listOf(TipoMision.ESCENA, TipoMision.SECUENCIA)

        /** Operaciones va al final y aparte: solo existe en Android (M6.13). */
        val TIPOS = TIPOS_MEMORIA + TipoMision.OPERACIONES

        /** Partidas por día de cada uno: practicar repartido rinde más que un maratón. */
        const val JUGADAS_POR_DIA = 3

        /** Los minijuegos de Inicio (no los de las ligas, que tienen su propia espera). */
        fun esMinijuego(mision: Mision): Boolean = mision.ligaId == null && mision.tipoMision in TIPOS
    }
}

/** Cuántas veces se jugó hoy cada minijuego. En iOS: `JugadasMinijuegoRepositoryProtocol`. */
interface JugadasMinijuegoRepository {
    suspend fun jugadas(misionId: Int, dia: LocalDate): Int

    suspend fun registrar(misionId: Int, dia: LocalDate)
}

/**
 * Dificultad adaptativa de los minijuegos de memoria. En iOS: `DificultadMinijuego`.
 *
 * - Sube la amplitud (cuántos pasos o figuras se retienen), sin tope y con la raíz del nivel:
 *   rápido al principio y cada vez más espaciado.
 * - El nivel es la práctica acumulada: +1 por cada día que se juega ese minijuego, no por partida.
 * - Con más de [DIAS_DE_GRACIA] días sin jugar ninguno, baja poco a poco.
 */
object DificultadMinijuego {
    /** Días sin jugar que no cuentan en contra (un fin de semana libre no castiga). */
    const val DIAS_DE_GRACIA = 2

    /** Nivel que se pierde por cada día sin jugar después de la gracia. */
    const val CAIDA_POR_DIA = 0.5

    /**
     * [diasDelJuego]: días en que se completó este minijuego. [diasDeMinijuegos]: días en que se
     * completó cualquiera (incluye los de este).
     */
    fun nivel(diasDelJuego: Collection<LocalDate>, diasDeMinijuegos: Collection<LocalDate>, hoy: LocalDate): Double {
        val propios = diasDelJuego.toSet()
        var nivel = 0.0
        var anterior: LocalDate? = null
        for (dia in (propios + diasDeMinijuegos).sorted()) {
            anterior?.let { nivel = max(0.0, nivel - caida(it, dia)) }
            if (dia in propios) nivel += 1
            anterior = dia
        }
        anterior?.let { nivel = max(0.0, nivel - caida(it, hoy)) }
        return nivel
    }

    /** Pasos o figuras extra sobre la base de la misión: 1 en el nivel 2, 2 en el 8, 3 en el 18, 4 en el 32… */
    fun amplitudExtra(nivel: Double): Int = sqrt(max(nivel, 0.0) / 2).toInt()

    /** Días en blanco entre una sesión y la otra, menos la gracia. */
    private fun caida(desde: LocalDate, hasta: LocalDate): Double =
        max(ChronoUnit.DAYS.between(desde, hasta) - 1 - DIAS_DE_GRACIA, 0) * CAIDA_POR_DIA

    /** Más pasos por ronda; con práctica, 6 tambores y una secuencia algo más rápida. */
    data class Secuencia(val longitudBase: Int, val numeroTambores: Int, val entrePasosMs: Long) {
        val encendidoMs: Long get() = entrePasosMs * 7 / 10

        companion object {
            private const val NIVEL_SEIS_TAMBORES = 12

            fun de(nivel: Double, mision: Mision): Secuencia {
                val tambores = (mision.configuracion.numTambores ?: 4).coerceAtLeast(1)
                return Secuencia(
                    longitudBase = JuegoSecuencia.LONGITUD_BASE + amplitudExtra(nivel),
                    // Más tambores llegan cuando la amplitud ya subió.
                    numeroTambores = if (nivel >= NIVEL_SEIS_TAMBORES) max(tambores, 6) else tambores,
                    // Más rápido también exige más; con piso para que se alcance a ver.
                    entrePasosMs = max(400L, Math.round(650 - 10 * nivel)),
                )
            }
        }
    }

    /** Figuras de la escena: las de la misión más las de la práctica. */
    fun figurasEscena(nivel: Double, figurasMision: Int): Int = max(figurasMision, 1) + amplitudExtra(nivel)

    /**
     * Operaciones (solo Android): con la práctica, las cuentas pasan a las del nivel siguiente.
     * Cada cuenta tiene su tiempo límite, más largo en los niveles con cuentas más pesadas.
     */
    data class Operaciones(val nivel: NivelOperaciones, val segundosPorCuenta: Int) {
        companion object {
            /** Nivel de práctica con el que se sube un escalón: a medio y luego a difícil. */
            val ESCALONES = listOf(3.0, 10.0)

            fun segundos(nivel: NivelOperaciones): Int = when (nivel) {
                NivelOperaciones.FACIL -> 15
                NivelOperaciones.MEDIO -> 25
                NivelOperaciones.DIFICIL -> 40
            }

            fun de(nivel: Double, mision: Mision): Operaciones {
                val base = JuegoOperaciones.nivel(mision)
                val escalones = ESCALONES.count { nivel >= it }
                val cuentas = NivelOperaciones.entries[minOf(base.ordinal + escalones, NivelOperaciones.entries.lastIndex)]
                return Operaciones(cuentas, segundos(cuentas))
            }
        }
    }
}

/**
 * El nivel de práctica de un minijuego, sacado del historial de misiones completadas por día.
 * En iOS: `AppContainer.nivelMinijuego`.
 */
class NivelMinijuegoUseCase @Inject constructor(
    private val misiones: MisionRepository,
    private val progresoDiario: ProgresoDiarioRepository,
    private val reloj: Clock,
) {
    suspend operator fun invoke(tipo: TipoMision): Double = try {
        val catalogo = misiones.obtenerMisiones()
        val historial = progresoDiario.obtenerHistorico()
        fun diasCon(tipos: List<TipoMision>): List<LocalDate> {
            val ids = catalogo.filter { it.tipoMision in tipos }.map { it.id }.toSet()
            return historial.filter { dia -> dia.misiones.any { it in ids } }.map { it.dia }
        }
        // Escena y secuencia se cuidan entre sí (como en iOS); operaciones solo cuenta lo suyo.
        val grupo = ObtenerMinijuegosUseCase.TIPOS_MEMORIA.takeIf { tipo in it } ?: listOf(tipo)
        DificultadMinijuego.nivel(diasCon(listOf(tipo)), diasCon(grupo), LocalDate.now(reloj))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Sin historial se juega con la dificultad base.
        AppLogger.error(e, "NivelMinijuegoUseCase")
        0.0
    }
}
