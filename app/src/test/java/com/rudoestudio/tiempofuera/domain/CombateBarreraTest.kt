package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LUCHADORES
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Fase
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Impacto
import com.rudoestudio.tiempofuera.domain.ligas.CombateBarrera.Lado
import com.rudoestudio.tiempofuera.domain.ligas.IntentosBarreraRepository
import com.rudoestudio.tiempofuera.domain.ligas.IntentosBarreraUseCase
import com.rudoestudio.tiempofuera.domain.ligas.NivelLiga
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.ligas.TipoNivel
import com.rudoestudio.tiempofuera.domain.luchadores.OjosLuchador
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.luchadores.TonoPiel
import com.rudoestudio.tiempofuera.domain.luchadores.leGanaA
import com.rudoestudio.tiempofuera.domain.luchadores.pierdeContra
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import com.rudoestudio.tiempofuera.features.ligas.DemoPelea
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.abs

/** Reglas del duelo de carril, con reloj y azar controlados. En iOS: `CombateBarreraTests`. */
class CombateBarreraTest {
    /** Rival quieto y pasivo salvo que el test diga otra cosa. Estilo versátil: velocidad 1.8, golpe 0.3 s, zona 0.11. */
    private fun config(
        velocidadRival: Double = 0.0,
        reaccionRival: Double = 0.5,
        probabilidadEsquiva: Double = 0.0,
        pausaRival: Double = 100.0,
    ) = CombateBarrera.Configuracion(
        roundsParaGanar = 2, zonaCentro = 0.1, viajeGolpeRival = 0.3, velocidadRival = velocidadRival,
        reaccionRival = reaccionRival, errorRival = 0.0, probabilidadEsquiva = probabilidadEsquiva,
        pausaRival = pausaRival, estilo = CombateBarrera.Estilo.para(TipoLuchador.VERSATIL), cuentaRegresiva = 1.0, pausaEntreRounds = 1.0,
    )

    private fun enPelea(config: CombateBarrera.Configuracion = config()) =
        CombateBarrera(config, aleatorio = { 0.0 }).apply { avanzar(1.0) }

    /** Avanza en pasos de 1/60 s, como el bucle del juego. */
    private fun CombateBarrera.avanzarHasta(fin: Double) {
        while (t < fin) avanzar(minOf(t + 1.0 / 60, fin))
    }

    /** Mueve al jugador hasta `x` (desde donde esté) a velocidad máxima. */
    private fun CombateBarrera.colocar(x: Double) {
        val distancia = x - xJugador
        mover(if (distancia < 0) -1.0 else 1.0)
        avanzarHasta(t + abs(distancia) / config.estilo.velocidad)
        mover(0.0)
    }

    private fun CombateBarrera.pegar(lado: Lado) {
        golpear(lado)
        avanzarHasta(t + config.estilo.viajeGolpe)
    }

    @Test
    fun `iOS - no se puede golpear durante la cuenta regresiva`() {
        val combate = CombateBarrera(config(), aleatorio = { 0.0 })
        combate.avanzar(0.5)
        combate.golpear(Lado.IZQUIERDO)
        assertEquals(0, combate.golpesLanzados)
    }

    /** La palanca sigue viva entre rounds: con el dedo puesto, el round nuevo la obedece sin soltar. */
    @Test
    fun `la palanca sostenida en la pausa mueve al empezar el round`() {
        val combate = enPelea()
        combate.colocar(Lado.IZQUIERDO.signo * CombateBarrera.HOMBRO)
        combate.pegar(Lado.DERECHO)
        assertEquals(Fase.ENTRE_ROUNDS, combate.fase)
        val x = combate.xJugador
        combate.mover(-1.0)
        combate.avanzarHasta(combate.t + 0.5)
        assertEquals("en la pausa no se mueve", x, combate.xJugador, 1e-9)
        combate.avanzarHasta(combate.t + 0.8)
        assertEquals(2, combate.ronda)
        assertTrue("el round nuevo obedece la palanca", combate.xJugador < -0.3)
    }

    @Test
    fun `iOS - al centro de la cabeza gana el round`() {
        val combate = enPelea()
        combate.colocar(CombateBarrera.HOMBRO) // tu izquierda queda frente a su cabeza
        assertEquals(Impacto.ACIERTO, combate.impactoPrevisto(Lado.IZQUIERDO))
        combate.pegar(Lado.IZQUIERDO)
        assertEquals(Impacto.ACIERTO, combate.ultimoImpactoJugador)
        assertEquals(1, combate.rondasJugador)
        assertEquals(Fase.ENTRE_ROUNDS, combate.fase)
    }

    @Test
    fun `iOS - el borde de la cabeza solo roza`() {
        val combate = enPelea()
        combate.pegar(Lado.IZQUIERDO) // desde el centro, el guante pasa a 0.16 de su cabeza
        assertEquals(Impacto.ROCE, combate.ultimoImpactoJugador)
        assertEquals(0, combate.rondasJugador)
        assertEquals(Fase.PELEA, combate.fase)
    }

    @Test
    fun `iOS - pegar lejos de la cabeza no hace nada`() {
        val combate = enPelea()
        combate.colocar(0.5)
        combate.pegar(Lado.DERECHO)
        assertEquals(Impacto.FALLO, combate.ultimoImpactoJugador)
        assertEquals(0, combate.rondasJugador)
    }

    @Test
    fun `iOS - el rival puede esquivar tu golpe`() {
        for ((esquiva, esperado) in listOf(0.0 to Impacto.ACIERTO, 1.0 to Impacto.FALLO)) {
            val combate = enPelea(config(velocidadRival = 3.0, reaccionRival = 0.1, probabilidadEsquiva = esquiva))
            combate.colocar(CombateBarrera.HOMBRO)
            combate.pegar(Lado.IZQUIERDO)
            assertEquals(esperado, combate.ultimoImpactoJugador)
        }
    }

    @Test
    fun `iOS - si no te mueves el rival te da`() {
        val combate = enPelea(config(pausaRival = 0.0))
        combate.colocar(-CombateBarrera.HOMBRO) // justo frente a su guante izquierdo
        combate.avanzarHasta(1.5) // decide y lanza
        assertNotNull(combate.golpeRival)
        combate.avanzarHasta(1.85)
        assertEquals(Impacto.ACIERTO, combate.ultimoImpactoRival)
        assertEquals(1, combate.rondasRival)
    }

    @Test
    fun `iOS - moverte durante el viaje esquiva el golpe`() {
        val combate = enPelea(config(pausaRival = 0.0))
        combate.colocar(-CombateBarrera.HOMBRO)
        combate.avanzarHasta(1.5)
        combate.mover(1.0)
        combate.avanzarHasta(1.85)
        assertEquals(1, combate.impactosRival)
        assertEquals(Impacto.FALLO, combate.ultimoImpactoRival)
        assertEquals(0, combate.rondasRival)
    }

    @Test
    fun `iOS - golpear sin parar agota el aguante`() {
        val combate = enPelea()
        combate.colocar(0.6) // lejos: los golpes fallan y el round sigue
        var t = combate.t
        while (t < 6) {
            t += 0.01
            combate.avanzar(t)
            combate.golpear(Lado.DERECHO)
        }
        assertTrue(combate.golpesSinAguante > 0)
        assertEquals(Fase.PELEA, combate.fase)
    }

    @Test
    fun `iOS - ganar los rounds necesarios es victoria`() {
        val combate = enPelea()
        repeat(2) {
            combate.colocar(CombateBarrera.HOMBRO)
            combate.pegar(Lado.IZQUIERDO)
            combate.avanzarHasta(combate.t + combate.config.pausaEntreRounds)
        }
        assertEquals(Fase.VICTORIA, combate.fase)
        assertEquals(2, combate.rondasJugador)
        assertNull(combate.golpeRival)
    }

    @Test
    fun `iOS - perder los rounds necesarios es derrota`() {
        val combate = enPelea(config(velocidadRival = 1.0, pausaRival = 0.0))
        combate.avanzarHasta(30.0)
        assertEquals(Fase.DERROTA, combate.fase)
        assertEquals(2, combate.rondasRival)
    }

    private fun barrera(id: Int) = NivelLiga(id, 0.0, TipoNivel.BARRERA, null, RecompensaNivel(sobres = emptyList()), false)

    private fun usuario(tipo: TipoLuchador) = CATALOGO_LUCHADORES.first { it.nombre == "Ringo" }.copy(nivel = 1, tipoBase = tipo)

    @Test
    fun `iOS - las barreras altas son mas exigentes`() {
        val ringo = usuario(TipoLuchador.PIEDRA)
        val facil = CombateBarrera.Configuracion.para(barrera(1), ringo, TipoLuchador.PIEDRA)
        val dificil = CombateBarrera.Configuracion.para(barrera(100), ringo, TipoLuchador.PIEDRA)
        assertTrue(dificil.zonaCentro < facil.zonaCentro)
        assertTrue(dificil.viajeGolpeRival < facil.viajeGolpeRival)
        assertTrue(dificil.viajeGolpeRival >= 0.219)
        assertEquals(3, dificil.roundsParaGanar)
        assertEquals(2, facil.roundsParaGanar)

        val desventaja = CombateBarrera.Configuracion.para(barrera(1), ringo, TipoLuchador.PAPEL)
        assertTrue(desventaja.velocidadRival > facil.velocidadRival)
    }

    /**
     * Un jugador sencillo (reacciona cada 0.25 s: esquiva si viene un golpe, si no se alinea y
     * pega) gana casi siempre la barrera 1 y pierde más seguido la 100.
     */
    @Test
    fun `iOS - la dificultad se nota en partidas simuladas`() {
        val ringo = usuario(TipoLuchador.VERSATIL)
        fun victorias(nivel: Int): Int {
            val config = CombateBarrera.Configuracion.para(barrera(nivel), ringo, TipoLuchador.PIEDRA)
            var ganadas = 0
            for (semilla in 1..40) {
                var estado = semilla.toULong()
                val azar = {
                    estado = estado * 6364136223846793005uL + 1442695040888963407uL
                    (estado shr 11).toDouble() / (1uL shl 53).toDouble()
                }
                val combate = CombateBarrera(config, azar)
                var t = 0.0
                var siguienteDecision = 0.0
                while (!combate.terminado && t < 120) {
                    t += 1.0 / 60
                    combate.avanzar(t)
                    if (combate.fase != Fase.PELEA || t < siguienteDecision) continue
                    siguienteDecision = t + 0.25
                    val golpe = combate.golpeRival
                    val lado = Lado.entries.firstOrNull { combate.impactoPrevisto(it) == Impacto.ACIERTO }
                    when {
                        golpe != null && abs(golpe.x - combate.xJugador) <= CombateBarrera.RADIO_CABEZA ->
                            combate.mover(if (golpe.x <= combate.xJugador) 1.0 else -1.0)
                        lado != null -> {
                            combate.mover(0.0)
                            combate.golpear(lado)
                        }
                        else -> {
                            val objetivo = listOf(combate.xRival + CombateBarrera.HOMBRO, combate.xRival - CombateBarrera.HOMBRO)
                                .minBy { abs(it - combate.xJugador) }
                            // Frena al acercarse para no pasarse de largo.
                            combate.mover((objetivo - combate.xJugador) / (combate.config.estilo.velocidad * 0.25))
                        }
                    }
                }
                if (combate.fase == Fase.VICTORIA) ganadas++
            }
            return ganadas
        }
        val facil = victorias(1)
        val dificil = victorias(100)
        assertTrue("fácil $facil, difícil $dificil", facil > dificil)
        assertTrue("fácil $facil", facil >= 24)
    }
}

/** 3 intentos al día por barrera, +1 si completaste una misión. En iOS: `IntentosBarreraTests`. */
class IntentosBarreraTest {
    private class RepoMemoria : IntentosBarreraRepository {
        val usados = mutableMapOf<String, Int>()
        override suspend fun intentosUsados(ligaId: Int, nivelId: Int, dia: LocalDate) = usados["$ligaId-$nivelId-$dia"] ?: 0
        override suspend fun registrarIntento(ligaId: Int, nivelId: Int, dia: LocalDate) {
            usados["$ligaId-$nivelId-$dia"] = intentosUsados(ligaId, nivelId, dia) + 1
        }
        override suspend fun reiniciar(ligaId: Int, nivelId: Int, dia: LocalDate) {
            usados.remove("$ligaId-$nivelId-$dia")
        }
    }

    @Test
    fun `iOS - tres intentos por barrera y luego ninguno`() = runTest {
        val uc = IntentosBarreraUseCase(RepoMemoria(), HistorialHabitosFake(), reloj())
        assertEquals(3, uc.restantes(1, 10))
        assertTrue(uc.consumir(1, 10))
        assertTrue(uc.consumir(1, 10))
        assertTrue(uc.consumir(1, 10))
        assertFalse(uc.consumir(1, 10))
        assertEquals(3, uc.restantes(1, 25)) // cada barrera cuenta aparte
    }

    @Test
    fun `iOS - completar una mision da un intento extra`() = runTest {
        val historial = HistorialHabitosFake()
        val uc = IntentosBarreraUseCase(RepoMemoria(), historial, reloj())
        historial.actualizarApp(LocalDate.of(2026, 11, 13)) { it.copy(misionesCompletadas = mapOf("ejercicio" to 1)) }
        assertEquals(4, uc.restantes(1, 10))
    }

    @Test
    fun `iOS - el contador se reinicia al dia siguiente`() = runTest {
        val repo = RepoMemoria()
        val hoy = LocalDate.of(2026, 11, 13)
        repo.registrarIntento(1, 10, hoy)
        assertEquals(1, repo.intentosUsados(1, 10, hoy))
        assertEquals(0, repo.intentosUsados(1, 10, hoy.plusDays(1)))
    }
}

/** En iOS: `TonoPielTests`, `TipoLuchadorTests` y `LuchadorHeridoTests`. */
class PeleaLuchadorTest {
    private val nombres = CATALOGO_LUCHADORES.map { it.nombre }.toSet()

    @Test
    fun `iOS - cada luchador oscuro existe y los demas son claros`() {
        // Un nombre mal escrito dejaría a ese luchador con el puño claro sin avisar.
        assertTrue("No existen: ${TonoPiel.OSCUROS - nombres}", nombres.containsAll(TonoPiel.OSCUROS))
        assertEquals(TonoPiel.OSCURO, TonoPiel.para("Ringo"))
        assertEquals(TonoPiel.CLARO, TonoPiel.para("Katita"))
    }

    @Test
    fun `iOS - cada tipo le gana al que sigue y versatil no pierde`() {
        assertEquals(TipoLuchador.TIJERA, TipoLuchador.PIEDRA.leGanaA)
        assertEquals(TipoLuchador.PAPEL, TipoLuchador.TIJERA.leGanaA)
        assertEquals(TipoLuchador.PIEDRA, TipoLuchador.PAPEL.leGanaA)
        assertEquals(TipoLuchador.PAPEL, TipoLuchador.PIEDRA.pierdeContra)
        assertNull(TipoLuchador.VERSATIL.pierdeContra)
    }

    @Test
    fun `iOS - cada luchador tiene sus ojos anotados`() {
        // Un luchador nuevo sin ojos anotados caería en la posición por defecto sin que nadie lo note.
        assertEquals(emptyList<String>(), nombres.filter { it !in OjosLuchador.TABLA })
    }

    @Test
    fun `iOS - una skin usa los ojos de su luchador`() {
        assertEquals(OjosLuchador.TABLA["Ringo"], OjosLuchador.de("Ringo_dorado"))
        assertEquals(OjosLuchador.POR_DEFECTO, OjosLuchador.de("Desconocido"))
    }
}

/** El guion del tutorial de la pelea: alinear, pegar, esquivar. En iOS: `DemoPeleaTests`. */
class DemoPeleaTest {
    @Test
    fun `iOS - arrastra la palanca hasta que tu derecha apunta al centro`() {
        val alineando = DemoPelea.fotograma(0.7)
        assertEquals(1.0, alineando.palanca, 0.0)
        assertTrue(alineando.xJugador > DemoPelea.X_INICIAL && alineando.xJugador < DemoPelea.X_ALINEADO)
        assertEquals(DemoPelea.X_ALINEADO, DemoPelea.fotograma(1.5).xJugador, 0.0)
    }

    @Test
    fun `iOS - presiona derecha y el golpe baja la vida del rival`() {
        val toque = DemoPelea.fotograma(1.85)
        assertEquals(DemoPelea.ObjetivoPuno.BOTON_DERECHO, toque.objetivoPuno)
        assertTrue(toque.presionando)
        assertEquals(DemoPelea.Mensaje.GOLPE, DemoPelea.fotograma(2.4).mensaje)
        assertEquals(0.5, DemoPelea.fotograma(2.4).vidaRival, 0.0)
    }

    @Test
    fun `iOS - esquiva antes de que llegue su guante`() {
        val llegada = DemoPelea.fotograma(3.5)
        assertEquals(DemoPelea.X_ESQUIVA, llegada.xJugador, 0.0)
        assertEquals(DemoPelea.Mensaje.ESQUIVADO, llegada.mensaje)
        assertEquals(1.0, DemoPelea.fotograma(0.0).vidaRival, 0.0) // el bucle vuelve a empezar
    }
}
