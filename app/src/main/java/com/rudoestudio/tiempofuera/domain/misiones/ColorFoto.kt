package com.rudoestudio.tiempofuera.domain.misiones

// M6.8: la misión de tomarle foto a algo de un color. Se cuenta qué parte de la foto (ya
// reducida a 80×80) es de ese color; con 30 % se completa. En iOS: `ColorObjetivo`,
// `AnalizadorColorService` y `TomarFotoViewModel`, con los mismos rangos.

/** Los colores que puede pedir una misión, con su rango en HSB (todo de 0 a 1). */
enum class ColorObjetivo(val clave: String) {
    NEGRO("Negro"),
    BLANCO("Blanco"),
    GRIS("Gris"),
    ROJO("Rojo"),
    NARANJA("Naranja"),
    AMARILLO("Amarillo"),
    VERDE("Verde"),
    AZUL("Azul"),
    MORADO("Morado"),
    ROSA("Rosa"),
    CAFE("Café"),
    ;

    /** Los rangos de iOS, ya ajustados allá al ruido y al balance de blancos de la cámara. */
    fun coincide(h: Float, s: Float, b: Float): Boolean = when (this) {
        NEGRO -> b < 0.35f && s < 0.40f
        BLANCO -> b >= 0.70f && s <= 0.28f
        GRIS -> s < 0.18f && b >= 0.25f && b <= 0.85f
        ROJO -> (h <= 0.04f || h >= 0.96f) && s > 0.35f && b > 0.2f
        NARANJA -> h > 0.04f && h <= 0.11f && s > 0.35f && b > 0.2f
        AMARILLO -> h > 0.11f && h <= 0.18f && s > 0.3f && b > 0.3f
        VERDE -> h > 0.18f && h <= 0.45f && s > 0.25f && b > 0.15f
        AZUL -> h > 0.45f && h <= 0.68f && s > 0.25f && b > 0.15f
        MORADO -> h > 0.68f && h <= 0.83f && s > 0.2f && b > 0.15f
        ROSA -> h > 0.83f && h < 0.96f && s > 0.15f && b > 0.4f
        CAFE -> h > 0.02f && h <= 0.11f && s > 0.25f && s < 0.75f && b > 0.15f && b < 0.6f
    }

    companion object {
        /** Sin color en la misión, iOS usa negro. */
        fun desde(clave: String?): ColorObjetivo = entries.firstOrNull { it.clave == clave } ?: NEGRO
    }
}

object AnalizadorColor {
    /** Lado del mosaico al que se reduce la foto antes de contar. */
    const val TAMANO_MUESTREO = 80

    /** Con esta parte de la foto del color, la misión se completa. */
    const val UMBRAL = 0.30

    /** Qué parte (0 a 1) de los [pixeles] (ARGB, como `Bitmap.getPixels`) es del [color]. */
    fun porcentaje(pixeles: IntArray, color: ColorObjetivo): Double {
        if (pixeles.isEmpty()) return 0.0
        val hsb = FloatArray(3)
        val coinciden = pixeles.count { p ->
            aHsb(p shr 16 and 0xFF, p shr 8 and 0xFF, p and 0xFF, hsb)
            color.coincide(hsb[0], hsb[1], hsb[2])
        }
        return coinciden.toDouble() / pixeles.size
    }

    /** RGB (0–255) a HSB (0–1), como `UIColor.getHue` de iOS. */
    fun aHsb(r: Int, g: Int, b: Int, salida: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val delta = max - min
        val h = when {
            delta == 0f -> 0f
            max == rf -> ((gf - bf) / delta).let { if (it < 0) it + 6 else it }
            max == gf -> (bf - rf) / delta + 2
            else -> (rf - gf) / delta + 4
        } / 6f
        salida[0] = h
        salida[1] = if (max == 0f) 0f else delta / max
        salida[2] = max
    }
}
