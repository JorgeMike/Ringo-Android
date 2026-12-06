package com.rudoestudio.tiempofuera.domain.ligas

import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Reglas del "duelo de carril" de la pelea de barrera (iOS 1.2), al estilo de los juguetes de
 * boxeadores con palancas. Es puro: el tiempo entra con [avanzar] (segundos desde que empezó) y
 * el azar como función, así cada regla se prueba sin esperas reales. En iOS: `CombateBarrera`.
 *
 * - Los dos luchadores se mueven de lado a lado (`x` entre -[LIMITE] y [LIMITE]).
 * - Cada guante sale recto desde su hombro y tarda en llegar: el otro puede esquivarlo.
 * - Al llegar solo cuenta el centro de la cabeza (acierto: se gana el round); el borde de la
 *   cabeza es un roce sin efecto, y lo demás no hace nada.
 * - Golpear gasta aguante: tocar sin parar te deja sin fuerza.
 *
 * Es mutable (en iOS es un `struct` que se copia): la pantalla guarda los contadores antes de
 * avanzar para saber qué pasó en cada cuadro.
 */
class CombateBarrera(val config: Configuracion, private val aleatorio: () -> Double = { Math.random() }) {

    enum class Lado(val signo: Double) { IZQUIERDO(-1.0), DERECHO(1.0) }

    enum class Fase { CUENTA_REGRESIVA, PELEA, ENTRE_ROUNDS, VICTORIA, DERROTA }

    enum class Impacto { ACIERTO, ROCE, FALLO }

    data class Golpe(
        val lado: Lado,
        /** Línea por la que viaja el guante. */
        val x: Double,
        val salida: Double,
        val llegada: Double,
    ) {
        fun progreso(t: Double): Double = ((t - salida) / max(llegada - salida, 0.001)).coerceIn(0.0, 1.0)
    }

    /** Cómo pelea tu luchador según su tipo. */
    data class Estilo(val viajeGolpe: Double, val velocidad: Double, val anchoZona: Double) {
        companion object {
            fun para(tipo: TipoLuchador): Estilo = when (tipo) {
                TipoLuchador.PIEDRA -> Estilo(viajeGolpe = 0.42, velocidad = 1.5, anchoZona = 1.4) // lento, pero atina más fácil
                TipoLuchador.PAPEL -> Estilo(viajeGolpe = 0.32, velocidad = 2.1, anchoZona = 1.0) // se mueve rápido: esquiva mejor
                TipoLuchador.TIJERA -> Estilo(viajeGolpe = 0.2, velocidad = 1.6, anchoZona = 1.0) // golpe rapidísimo
                TipoLuchador.VERSATIL -> Estilo(viajeGolpe = 0.3, velocidad = 1.8, anchoZona = 1.1)
            }
        }
    }

    data class Configuracion(
        val roundsParaGanar: Int,
        /** Distancia máxima al centro de la cabeza que cuenta como acierto. */
        val zonaCentro: Double,
        val viajeGolpeRival: Double,
        val velocidadRival: Double,
        val reaccionRival: Double,
        /** Cuánto falla el rival al alinearse contigo. */
        val errorRival: Double,
        val probabilidadEsquiva: Double,
        val pausaRival: Double,
        val estilo: Estilo,
        val cuentaRegresiva: Double = 2.4,
        val pausaEntreRounds: Double = 1.6,
    ) {
        companion object {
            /** Dificultad según el nivel de la barrera (1–100), el tipo del rival y el nivel de tu luchador. */
            fun para(nivel: NivelLiga, luchadorUsuario: Luchador, tipoRival: TipoLuchador): Configuracion {
                val dificultad = ((nivel.id - 1) / 99.0).coerceIn(0.0, 1.0)
                val enDesventaja = tipoRival == TipoLuchador.VERSATIL || luchadorUsuario.tipo.estaEnDesventaja(tipoRival)
                val experiencia = (luchadorUsuario.nivel - 1).coerceIn(0, 100) / 100.0
                return Configuracion(
                    roundsParaGanar = if (nivel.id >= 50) 3 else 2,
                    zonaCentro = (0.1 - 0.035 * dificultad) * (1 + 0.2 * experiencia),
                    viajeGolpeRival = 0.35 - 0.13 * dificultad,
                    velocidadRival = (0.9 + 0.8 * dificultad) * (if (enDesventaja) 1.15 else 1.0),
                    reaccionRival = 0.5 - 0.28 * dificultad,
                    errorRival = 0.18 - 0.14 * dificultad,
                    probabilidadEsquiva = 0.15 + 0.45 * dificultad,
                    pausaRival = (0.7 - 0.4 * dificultad) * (if (enDesventaja) 0.85 else 1.0),
                    estilo = Estilo.para(luchadorUsuario.tipo),
                )
            }
        }
    }

    var fase: Fase = Fase.CUENTA_REGRESIVA
        private set
    var t: Double = 0.0
        private set
    var ronda: Int = 1
        private set
    var rondasJugador: Int = 0
        private set
    var rondasRival: Int = 0
        private set
    var xJugador: Double = 0.0
        private set
    var xRival: Double = 0.0
        private set
    var aguante: Double = AGUANTE_MAXIMO
        private set
    var golpeJugador: Golpe? = null
        private set
    var golpeRival: Golpe? = null
        private set
    var ganoUltimoRound: Boolean? = null
        private set

    // Contadores para animaciones, sonidos y vibración: cambian con cada evento.
    var golpesLanzados: Int = 0
        private set
    var golpesSinAguante: Int = 0
        private set
    var impactosJugador: Int = 0
        private set
    var ultimoImpactoJugador: Impacto = Impacto.FALLO
        private set
    var impactosRival: Int = 0
        private set
    var ultimoImpactoRival: Impacto = Impacto.FALLO
        private set

    private var direccion = 0.0
    private var objetivoRival = 0.0
    private var siguienteDecision = Double.POSITIVE_INFINITY
    private var siguienteGolpeJugador = 0.0
    private var siguienteGolpeRival = 0.0
    private var finPausa = 0.0

    val terminado: Boolean get() = fase == Fase.VICTORIA || fase == Fase.DERROTA

    /** Dónde caería ahora un golpe con ese brazo, si el rival no se moviera. */
    fun impactoPrevisto(lado: Lado): Impacto = evaluar(xJugador + lado.signo * HOMBRO, xRival, zonaJugador)

    // region Controles

    /** -1 (izquierda) … 1 (derecha); 0 = quieto. */
    fun mover(direccion: Double) {
        this.direccion = direccion.coerceIn(-1.0, 1.0)
    }

    fun golpear(lado: Lado) {
        if (fase != Fase.PELEA || golpeJugador != null || t < siguienteGolpeJugador) return
        if (aguante < COSTO_GOLPE) {
            golpesSinAguante++
            return
        }
        aguante -= COSTO_GOLPE
        val golpe = Golpe(lado, xJugador + lado.signo * HOMBRO, salida = t, llegada = t + config.estilo.viajeGolpe)
        golpeJugador = golpe
        siguienteGolpeJugador = golpe.llegada + RECUPERACION_TRAS_GOLPE
        golpesLanzados++
    }

    // endregion

    fun avanzar(nuevoT: Double) {
        val delta = max(nuevoT - t, 0.0)
        t = nuevoT
        when (fase) {
            Fase.CUENTA_REGRESIVA -> if (t >= config.cuentaRegresiva) empezarRound()
            Fase.ENTRE_ROUNDS -> if (t >= finPausa) {
                ronda++
                empezarRound()
            }
            Fase.PELEA -> {
                aguante = min(aguante + RECUPERACION_POR_SEGUNDO * delta, AGUANTE_MAXIMO)
                xJugador = acotar(xJugador + direccion * config.estilo.velocidad * delta)
                val paso = config.velocidadRival * delta
                xRival += (objetivoRival - xRival).coerceIn(-paso, paso)
                resolverGolpes()
                if (fase == Fase.PELEA && t >= siguienteDecision) decidirRival()
            }
            Fase.VICTORIA, Fase.DERROTA -> Unit
        }
    }

    // region Privado

    private val zonaJugador: Double get() = config.zonaCentro * config.estilo.anchoZona

    private fun empezarRound() {
        fase = Fase.PELEA
        xJugador = 0.0
        xRival = 0.0
        objetivoRival = 0.0
        golpeJugador = null
        golpeRival = null
        aguante = AGUANTE_MAXIMO
        siguienteGolpeJugador = t
        siguienteGolpeRival = t + config.pausaRival
        siguienteDecision = t + config.reaccionRival
    }

    /** Resuelve los golpes que ya llegaron, en orden; si llegan juntos, el tuyo primero. */
    private fun resolverGolpes() {
        while (fase == Fase.PELEA) {
            val llegadaJugador = golpeJugador?.llegada ?: Double.POSITIVE_INFINITY
            val llegadaRival = golpeRival?.llegada ?: Double.POSITIVE_INFINITY
            if (min(llegadaJugador, llegadaRival) > t) return

            val propio = golpeJugador
            val ajeno = golpeRival
            if (llegadaJugador <= llegadaRival && propio != null) {
                golpeJugador = null
                impactosJugador++
                ultimoImpactoJugador = evaluar(propio.x, xRival, zonaJugador)
                if (ultimoImpactoJugador == Impacto.ACIERTO) terminarRound(ganoJugador = true)
            } else if (ajeno != null) {
                golpeRival = null
                impactosRival++
                siguienteGolpeRival = t + config.pausaRival
                ultimoImpactoRival = evaluar(ajeno.x, xJugador, config.zonaCentro)
                if (ultimoImpactoRival == Impacto.ACIERTO) terminarRound(ganoJugador = false)
            }
        }
    }

    private fun decidirRival() {
        siguienteDecision = t + config.reaccionRival

        // Si tu guante viene directo a su cabeza, a veces se quita.
        val propio = golpeJugador
        if (propio != null && abs(propio.x - xRival) <= RADIO_CABEZA && aleatorio() < config.probabilidadEsquiva) {
            val huida = if (propio.x <= xRival) 1.0 else -1.0
            val destino = xRival + huida * 0.45
            objetivoRival = acotar(if (abs(destino) > LIMITE) xRival - huida * 0.45 else destino)
            return
        }

        // Se alinea con el brazo que le queda más cerca, con algo de error.
        val lado = if (abs(xRival - HOMBRO - xJugador) <= abs(xRival + HOMBRO - xJugador)) Lado.IZQUIERDO else Lado.DERECHO
        objetivoRival = acotar(xJugador - lado.signo * HOMBRO + (aleatorio() * 2 - 1) * config.errorRival)

        val linea = xRival + lado.signo * HOMBRO
        if (golpeRival == null && t >= siguienteGolpeRival && abs(linea - xJugador) <= RADIO_CABEZA) {
            golpeRival = Golpe(lado, linea, salida = t, llegada = t + config.viajeGolpeRival)
        }
    }

    private fun terminarRound(ganoJugador: Boolean) {
        golpeJugador = null
        golpeRival = null
        ganoUltimoRound = ganoJugador
        if (ganoJugador) rondasJugador++ else rondasRival++
        fase = when {
            rondasJugador >= config.roundsParaGanar -> Fase.VICTORIA
            rondasRival >= config.roundsParaGanar -> Fase.DERROTA
            else -> {
                finPausa = t + config.pausaEntreRounds
                Fase.ENTRE_ROUNDS
            }
        }
    }

    // endregion

    companion object {
        const val LIMITE = 0.75
        const val HOMBRO = 0.16
        const val RADIO_CABEZA = 0.24
        const val AGUANTE_MAXIMO = 100.0
        const val COSTO_GOLPE = 25.0
        const val RECUPERACION_POR_SEGUNDO = 30.0
        const val RECUPERACION_TRAS_GOLPE = 0.12

        private fun evaluar(x: Double, cabeza: Double, zona: Double): Impacto {
            val distancia = abs(x - cabeza)
            return when {
                distancia <= zona -> Impacto.ACIERTO
                distancia <= RADIO_CABEZA -> Impacto.ROCE
                else -> Impacto.FALLO
            }
        }

        private fun acotar(x: Double) = x.coerceIn(-LIMITE, LIMITE)
    }
}
