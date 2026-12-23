package com.rudoestudio.tiempofuera.domain.misiones

import kotlin.random.Random

/**
 * La misión de un cartel se pelea contra su rival: cada avance le baja la vida y al terminarla
 * queda noqueado. Aquí van las reglas; el dibujo está en `MarcadorPelea`. En iOS:
 * `MarcadorPeleaView` + `PeleaMisionView` (M16.4).
 */
object PeleaMision {
    /** Las que publican su avance. Los minijuegos tienen su propia pantalla completa: no se pelean. */
    val TIPOS = setOf(TipoMision.TIEMPO, TipoMision.MEDITACION, TipoMision.ACCIONES, TipoMision.LAGARTIJAS, TipoMision.TOMAR_FOTO)

    /** Con esta vida o menos, el nombre y la barra del rival se ponen rojos. */
    const val VIDA_BAJA = 0.25f

    private const val GOLPES_TOTALES = 20

    /** Un golpe cada 5 % de avance: en las de repeticiones, casi cada una; en las de tiempo, espaciados. */
    fun golpes(progreso: Float): Int = (progreso.coerceIn(0f, 1f) * GOLPES_TOTALES + 0.001f).toInt()

    /** Con reloj: una vuelta ya ganada (o terminar) es K.O., aunque la vuelta siguiente empiece en cero. */
    fun progresoConReloj(progreso: Float, terminada: Boolean, vueltas: Int): Float = if (terminada || vueltas > 0) 1f else progreso
}

/**
 * Cada puñetazo cae en otra parte de la cara, con otra inclinación y desde otro ángulo. Los puntos
 * van en dp desde el centro del sprite de 96. En iOS: `ImpactoPuno`.
 */
data class ImpactoPuno(
    val lugar: Int,
    val x: Float,
    val y: Float,
    /** Dirección desde la que llega, en radianes: 0 = desde la derecha, negativo = desde arriba. */
    val anguloEntrada: Float,
    val giroPuno: Float,
    val giroEstallido: Float,
) {
    companion object {
        /** Frente, ojos, mejillas, nariz y mandíbula. */
        val LUGARES = listOf(-2f to -26f, -16f to -12f, 14f to -14f, -20f to 4f, 18f to 2f, 0f to 0f, 4f to 22f)

        /** Uno al azar, sin repetir el lugar del anterior. */
        fun siguiente(anterior: ImpactoPuno?, azar: Random = Random): ImpactoPuno {
            val lugar = LUGARES.indices.filter { it != anterior?.lugar }.random(azar)
            val (x, y) = LUGARES[lugar]
            fun entre(a: Double, b: Double) = azar.nextDouble(a, b).toFloat()
            return ImpactoPuno(
                lugar, x + entre(-4.0, 4.0), y + entre(-4.0, 4.0),
                anguloEntrada = entre(-0.7, 0.6), giroPuno = entre(-25.0, 45.0), giroEstallido = entre(0.0, 40.0),
            )
        }
    }
}
