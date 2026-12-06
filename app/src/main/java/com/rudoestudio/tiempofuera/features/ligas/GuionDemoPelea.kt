package com.rudoestudio.tiempofuera.features.ligas

import kotlin.math.max

/**
 * El guion del tutorial de la pelea (iOS 1.2): alinear con la palanca, pegar con la derecha y
 * esquivar su golpe, en un ciclo de 5 s. Es puro: [fotograma] dice cómo se ve todo en el segundo
 * `t`. En iOS: `DemoPelea` (DemoPeleaView.swift).
 */
object DemoPelea {
    enum class Mensaje { GOLPE, ESQUIVADO }

    enum class ObjetivoPuno { PALANCA, BOTON_DERECHO }

    data class Fotograma(
        /** Posición de tu luchador respecto al centro del ring, en puntos de la réplica. */
        val xJugador: Double = X_INICIAL,
        /** -1…1, como la palanca real. */
        val palanca: Double = 0.0,
        /** 0…1 del viaje de tu golpe derecho, `null` si no hay golpe. */
        val golpeJugador: Double? = null,
        /** 0…1 del viaje del golpe del rival, `null` si no hay golpe. */
        val golpeRival: Double? = null,
        val rivalGolpeado: Boolean = false,
        val vidaRival: Double = 1.0,
        val mensaje: Mensaje? = null,
        val objetivoPuno: ObjetivoPuno = ObjetivoPuno.PALANCA,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    )

    /** Separación de cada guante respecto al centro de su luchador. */
    const val HOMBRO = 22.0
    const val X_INICIAL = -70.0

    /** Tu guante derecho queda justo frente a la cabeza del rival (en x = 0). */
    const val X_ALINEADO = -HOMBRO
    const val X_ESQUIVA = -78.0
    const val DURACION_CICLO = 5.0
    const val INSTANTE_ESTATICO = 2.4

    // Primer arrastre: alinear.
    private const val LLEGADA_PALANCA = 0.3
    private const val FIN_ALINEAR = 1.1
    private const val SOLTAR_PALANCA = 1.4

    // Golpe.
    private const val TOQUE_DERECHO = 1.8
    private const val DURACION_TOQUE = 0.2
    private const val VIAJE_GOLPE = 0.3

    // Golpe del rival y esquiva.
    private const val SALIDA_RIVAL = 2.6
    private const val LLEGADA_RIVAL = 3.4
    private const val INICIO_ESQUIVA = 2.7
    private const val ARRASTRE_ESQUIVA = 3.0
    private const val FIN_ESQUIVA = 3.3
    private const val FIN_MENSAJE = 4.4

    fun fotograma(tiempo: Double): Fotograma {
        val t = tiempo % DURACION_CICLO
        var xJugador = X_INICIAL
        var palanca = 0.0
        var golpeJugador: Double? = null
        var golpeRival: Double? = null
        var rivalGolpeado = false
        var vidaRival = 1.0
        var mensaje: Mensaje? = null
        var objetivo = ObjetivoPuno.PALANCA
        var acercamiento = 0.0
        var presionando = false

        // Alinear: arrastra a la derecha hasta que tu derecha apunta al centro de su cabeza.
        when {
            t < LLEGADA_PALANCA -> acercamiento = t / LLEGADA_PALANCA
            t < FIN_ALINEAR -> {
                acercamiento = 1.0
                palanca = 1.0
                xJugador = interpolar(X_INICIAL, X_ALINEADO, (t - LLEGADA_PALANCA) / (FIN_ALINEAR - LLEGADA_PALANCA))
            }
            else -> xJugador = X_ALINEADO
        }
        if (t >= FIN_ALINEAR && t < SOLTAR_PALANCA) {
            acercamiento = 1 - (t - FIN_ALINEAR) / (SOLTAR_PALANCA - FIN_ALINEAR)
        }

        // Golpe derecho.
        if (t >= SOLTAR_PALANCA && t < SALIDA_RIVAL) {
            objetivo = ObjetivoPuno.BOTON_DERECHO
            acercamiento = acercamientoPuno(t - (TOQUE_DERECHO - 0.4), llegada = 0.4, duracion = DURACION_TOQUE)
            presionando = t >= TOQUE_DERECHO && t < TOQUE_DERECHO + DURACION_TOQUE
        }
        val llegadaGolpe = TOQUE_DERECHO + VIAJE_GOLPE
        if (t >= TOQUE_DERECHO && t < llegadaGolpe) golpeJugador = (t - TOQUE_DERECHO) / VIAJE_GOLPE
        if (t >= llegadaGolpe) {
            vidaRival = 0.5
            rivalGolpeado = t < llegadaGolpe + 0.6 // lo que dura herido en la pelea
            if (t < SALIDA_RIVAL + 0.4) mensaje = Mensaje.GOLPE
        }

        // El rival responde y te mueves a la izquierda antes de que llegue.
        if (t >= SALIDA_RIVAL && t < LLEGADA_RIVAL) golpeRival = (t - SALIDA_RIVAL) / (LLEGADA_RIVAL - SALIDA_RIVAL)
        if (t >= INICIO_ESQUIVA) {
            objetivo = ObjetivoPuno.PALANCA
            when {
                t < ARRASTRE_ESQUIVA -> acercamiento = (t - INICIO_ESQUIVA) / (ARRASTRE_ESQUIVA - INICIO_ESQUIVA)
                t < FIN_ESQUIVA -> {
                    acercamiento = 1.0
                    palanca = -1.0
                    xJugador = interpolar(X_ALINEADO, X_ESQUIVA, (t - ARRASTRE_ESQUIVA) / (FIN_ESQUIVA - ARRASTRE_ESQUIVA))
                }
                else -> {
                    acercamiento = max(1 - (t - FIN_ESQUIVA) / 0.3, 0.0)
                    xJugador = X_ESQUIVA
                }
            }
        }
        if (t >= LLEGADA_RIVAL && t < FIN_MENSAJE) mensaje = Mensaje.ESQUIVADO

        return Fotograma(xJugador, palanca, golpeJugador, golpeRival, rivalGolpeado, vidaRival, mensaje, objetivo, acercamiento, presionando)
    }

    /**
     * El puño que enseña qué tocar: llega en [llegada], se queda [duracion] y se va en 0.3 s.
     * En iOS: `PunoDemo.acercamiento(en:llegada:duracion:)`.
     */
    fun acercamientoPuno(t: Double, llegada: Double, duracion: Double): Double {
        val salida = llegada + duracion
        return when {
            t < llegada -> max(t / llegada, 0.0)
            t < salida -> 1.0
            else -> max(1 - (t - salida) / 0.3, 0.0)
        }
    }

    private fun interpolar(a: Double, b: Double, k: Double) = a + (b - a) * k.coerceIn(0.0, 1.0)
}
