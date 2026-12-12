package com.rudoestudio.tiempofuera.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.domain.perfil.EstadoRacha
import com.rudoestudio.tiempofuera.domain.perfil.EstadoWidgetRacha
import java.time.DayOfWeek
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Dibuja los widgets (y las piezas de la misión en curso) con el estilo de iOS (M15.17). Glance no deja usar fuentes propias, así
 * que cada widget es una sola imagen pintada aquí con Pirata One y Arvo. Todo se mide en
 * puntos de iOS (un widget de iOS mide 170 pt de alto) y se escala al tamaño real.
 * En iOS: `Ringo_Widget.swift` y las piezas de `EstiloWidget.swift`.
 */
class PintorWidget(private val contexto: Context) {
    private val pirata: Typeface = ResourcesCompat.getFont(contexto, R.font.pirata_one_regular) ?: Typeface.DEFAULT_BOLD
    private val arvo: Typeface = ResourcesCompat.getFont(contexto, R.font.arvo_bold) ?: Typeface.DEFAULT_BOLD
    private val imagenes = HashMap<Int, Bitmap?>()

    /** "Tu luchador": cuadrado con la racha arriba y la cara del luchador asomando; ancho, el encabezado de la racha y el luchador completo. */
    fun luchador(estado: EstadoWidgetRacha?, @DrawableRes sprite: Int, anchoPx: Int, altoPx: Int): Bitmap {
        val ancho = anchoPx >= altoPx * 1.6f
        return lienzo(anchoPx, altoPx, if (ancho) MEDIANO else CHICO, cuadrado = !ancho) { w, h ->
            if (estado == null) return@lienzo sinDatos(w, h)
            if (ancho) {
                // "¡N días de racha!" a la izquierda y el luchador completo a la derecha.
                // 184 como iOS, pero sin encimarse con el luchador: en Samsung el 4 × 2 es más
                // angosto y "días" quedaba sobre el puño.
                val anchoEncabezado = min(184f, w - MARGEN * 2 - LADO_LUCHADOR_ANCHO - SEPARACION_LUCHADOR)
                val altoEncabezado = 130f * anchoEncabezado / 280f
                encabezadoRacha(estado.diasRacha, estado.estado, MARGEN, (h - altoEncabezado) / 2, anchoEncabezado)
                luchadorConSombra(sprite, RectF(w - MARGEN - LADO_LUCHADOR_ANCHO, (h - LADO_LUCHADOR_ANCHO) / 2, w - MARGEN, (h + LADO_LUCHADOR_ANCHO) / 2))
            } else {
                // La cara del luchador asomando desde la orilla de abajo, detrás de la racha.
                luchadorConSombra(sprite, RectF(w / 2 - 62f, h - MARGEN + 30f - 124f, w / 2 + 62f, h - MARGEN + 30f))
                val r = medirRachaCompacta(estado.diasRacha, 40f)
                rachaCompacta(estado.diasRacha, estado.estado, (w - r) / 2, MARGEN, 40f)
            }
        }
    }

    /** "Tu semana": la racha con una estrella por cada uno de los últimos 5 días. En iOS: `SemanaRachaView`. */
    fun semana(estado: EstadoWidgetRacha?, @DrawableRes sprite: Int, anchoPx: Int, altoPx: Int): Bitmap =
        lienzo(anchoPx, altoPx, SEMANA, cuadrado = false) { w, h ->
            if (estado == null) return@lienzo sinDatos(w, h)
            // Columna: racha (54) + 8 + letra y estrella (≈ 24 + 2 + 24).
            val altoColumna = 54f + 8f + 50f
            val arriba = (h - altoColumna) / 2
            rachaCompacta(estado.diasRacha, estado.estado, MARGEN, arriba, 54f)
            estado.semana.forEachIndexed { i, (dia, activado) ->
                val centro = MARGEN + 13f + i * (26f + 6f)
                tituloGrande(inicial(dia.dayOfWeek), 18f, arvo, centro, arriba + 54f + 8f + 12f)
                estrella(centro, arriba + 54f + 8f + 26f + 12f, 24f, activado)
            }
            // El luchador usa lo que sobre a la derecha de los días (en 3 columnas no caben 118).
            val finDias = MARGEN + 5 * 26f + 4 * 6f + 8f
            val lado = minOf(118f, w - MARGEN - finDias, h - 2 * MARGEN)
            if (lado >= 40f) luchadorConSombra(sprite, RectF(w - MARGEN - lado, (h - lado) / 2, w - MARGEN, (h + lado) / 2))
        }

    // region Misión en curso (la Live Activity de iOS, en la notificación)

    /**
     * El luchador dentro del círculo azul con el anillo blanco que se llena. En iOS:
     * `AnilloLuchador` de `TiempoLiveActivity`. [lado] en puntos y [densidad] en px por punto.
     */
    fun anilloLuchador(@DrawableRes sprite: Int, progreso: Float, lado: Float, densidad: Float): Bitmap {
        val px = (lado * densidad).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        c = Canvas(bitmap)
        c.scale(densidad, densidad)
        val grosor = lado * 0.07f
        val circulo = RectF(grosor / 2, grosor / 2, lado - grosor / 2, lado - grosor / 2)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawOval(circulo, pintura.apply { color = AZUL })
        pintura.style = Paint.Style.STROKE
        pintura.strokeWidth = grosor
        c.drawOval(circulo, pintura.apply { color = 0x59000000 })
        if (progreso > 0f) {
            pintura.strokeCap = Paint.Cap.ROUND
            c.drawArc(circulo, -90f, 360f * progreso.coerceAtMost(1f), false, pintura.apply { color = BLANCO })
        }
        val mapa = imagen(sprite) ?: imagen(R.drawable.ringo)
        if (mapa != null) {
            val lado2 = lado * 0.62f
            c.drawBitmap(mapa, null, ajustar(mapa, caja(lado / 2, lado / 2, lado2, lado2)), Paint().apply { isFilterBitmap = false })
        }
        return bitmap
    }

    /** Etiqueta chueca con su sombra azul noche. En iOS: `EtiquetaWidget` (Arvo 11). */
    fun etiqueta(texto: String, fondo: Int, densidad: Float): Bitmap {
        val letra = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = arvo; textSize = 11f; color = AZUL_NOCHE }
        val ancho = letra.measureText(texto) + 20f
        val alto = (letra.fontMetrics.descent - letra.fontMetrics.ascent) + 6f
        val bitmap = Bitmap.createBitmap(((ancho + 3f) * densidad).toInt(), ((alto + 4f) * densidad).toInt(), Bitmap.Config.ARGB_8888)
        c = Canvas(bitmap)
        c.scale(densidad, densidad)
        val r = RectF(0f, 0f, ancho, alto)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save()
        c.translate(3f, 4f)
        c.drawPath(formaEtiqueta(r), pintura.apply { color = AZUL_NOCHE })
        c.restore()
        c.drawPath(formaEtiqueta(r), pintura.apply { color = fondo })
        c.drawText(texto, 10f, 3f - letra.fontMetrics.ascent, letra)
        return bitmap
    }

    // endregion

    // region Lienzo y fondo

    /** El fondo de cada diseño: una estrella azul sobre otro azul (`FondoWidget` de iOS). */
    private class Fondo(val ancho: Float, val x: Float, val y: Float, val fondo: Int, val azul: Int)

    private lateinit var c: Canvas

    /**
     * Crea la imagen y escala el lienzo a puntos de iOS: 170 pt de alto (en el cuadrado, el
     * lado más corto). El bloque recibe el ancho y alto en puntos.
     */
    private fun lienzo(anchoPx: Int, altoPx: Int, fondo: Fondo, cuadrado: Boolean, dibujar: (Float, Float) -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(anchoPx.coerceAtLeast(1), altoPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        c = Canvas(bitmap)
        fondo(fondo, anchoPx.toFloat(), altoPx.toFloat())
        val escala = (if (cuadrado) min(anchoPx, altoPx) else altoPx) / ALTO_IOS
        c.save()
        c.scale(escala, escala)
        dibujar(anchoPx / escala, altoPx / escala)
        c.restore()
        return bitmap
    }

    private fun fondo(f: Fondo, w: Float, h: Float) {
        c.drawColor(f.fondo)
        val estrella = imagen(R.drawable.fondo_estrella_widget) ?: return
        val ancho = w * f.ancho
        val alto = ancho * 2052f / 2091f
        val destino = RectF(w * f.x - ancho / 2, h * f.y - alto / 2, w * f.x + ancho / 2, h * f.y + alto / 2)
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = PorterDuffColorFilter(f.azul, PorterDuff.Mode.SRC_IN) }
        c.drawBitmap(estrella, null, destino, pintura)
    }

    private fun sinDatos(w: Float, h: Float) {
        val pintura = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = arvo; textSize = 14f; color = BLANCO }
        val ancho = (w - MARGEN * 2).toInt()
        val texto = StaticLayout.Builder.obtain("Abre Tiempo Fuera para empezar tu racha", 0, 39, pintura, ancho)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        c.save()
        c.translate(MARGEN, (h - texto.height) / 2)
        texto.draw(c)
        c.restore()
    }

    // endregion

    // region Piezas (EstiloWidget de iOS)

    /** Pirata One (o Arvo) con contorno y sombra azul noche abajo a la derecha. En iOS: `TituloGrandeWidget`. */
    private fun tituloGrande(texto: String, tamano: Float, fuente: Typeface, cx: Float, cy: Float) {
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fuente
            textSize = tamano
            textAlign = Paint.Align.CENTER
            strokeJoin = Paint.Join.ROUND
        }
        val linea = pintura.fontMetrics
        val base = cy - (linea.ascent + linea.descent) / 2
        val grosor = max(tamano / 25f, 1f)
        pintura.style = Paint.Style.FILL_AND_STROKE
        pintura.strokeWidth = grosor * 2
        pintura.color = AZUL_NOCHE
        c.drawText(texto, cx + tamano / 25f, base + tamano / 18f, pintura)
        c.drawText(texto, cx, base, pintura)
        pintura.style = Paint.Style.FILL
        pintura.color = BLANCO
        c.drawText(texto, cx, base, pintura)
    }

    private fun anchoTexto(texto: String, tamano: Float, fuente: Typeface = pirata): Float =
        Paint().apply { typeface = fuente; textSize = tamano }.measureText(texto)

    private fun medirRachaCompacta(dias: Int, alto: Float): Float =
        alto * 84f / 115f + 2f + anchoTexto("$dias", tamanoNumero(dias, alto)) + 2f + anchoTexto(textoDias(dias), alto * 0.62f)

    /** El fuego seguido de "N días", en una línea y alineados abajo. En iOS: `RachaCompacta`. */
    private fun rachaCompacta(dias: Int, estado: EstadoRacha, x: Float, y: Float, alto: Float) {
        val anchoFuego = alto * 84f / 115f
        iconoRacha(estado, RectF(x, y, x + anchoFuego, y + alto))
        val numero = "$dias"
        val tamanoN = tamanoNumero(dias, alto)
        val anchoN = anchoTexto(numero, tamanoN)
        val xNumero = x + anchoFuego + 2f
        tituloEnBase(numero, tamanoN, xNumero + anchoN / 2, y + alto)
        val tamanoD = alto * 0.62f
        tituloEnBase(textoDias(dias), tamanoD, xNumero + anchoN + 2f + anchoTexto(textoDias(dias), tamanoD) / 2, y + alto - alto * 0.08f)
    }

    /** Un título cuyo renglón termina en [abajo], como en un `HStack(alignment: .bottom)`. */
    private fun tituloEnBase(texto: String, tamano: Float, cx: Float, abajo: Float) {
        val linea = Paint().apply { typeface = pirata; textSize = tamano }.fontMetrics
        tituloGrande(texto, tamano, pirata, cx, abajo - (linea.descent - linea.ascent) / 2)
    }

    /** Fuego a color si ya activaste hoy; gris si no, con "!" si se acaba el día. En iOS: `IconoRacha`. */
    private fun iconoRacha(estado: EstadoRacha, caja: RectF) {
        dibujarAjustada(if (estado == EstadoRacha.ACTIVA) R.drawable.racha_icon else R.drawable.racha_icon_gris, caja)
        if (estado == EstadoRacha.EN_PELIGRO) {
            val alto = caja.height() * 0.43f
            val signo = imagen(R.drawable.simbolo_exclamacion_amarillo) ?: return
            val ancho = alto * signo.width / signo.height
            val x = caja.left - caja.width() * 0.12f
            val y = caja.top - caja.height() * 0.05f
            c.save()
            c.rotate(-12f, x + ancho / 2, y + alto / 2)
            dibujarAjustada(R.drawable.simbolo_exclamacion_amarillo, RectF(x, y, x + ancho, y + alto))
            c.restore()
        }
    }

    /** El encabezado de la pantalla de Racha (lienzo de 280 × 130) a escala. En iOS: `RachaEncabezado`. */
    private fun encabezadoRacha(dias: Int, estado: EstadoRacha, x: Float, y: Float, ancho: Float) {
        c.save()
        c.translate(x, y)
        val e = ancho / 280f
        c.scale(e, e)
        iconoRacha(estado, caja(42f, 60f, 84f, 115f))
        etiquetaIrregular("de racha", caja(180f, 95f, 183f, 35f))
        c.save()
        c.rotate(180f, 103f, 54f)
        dibujarAjustada(R.drawable.simbolo_exclamacion_blanco, caja(103f, 54f, 37f, 64f))
        c.restore()
        tituloGrande("$dias", if (dias >= 100) 60f else 74f, pirata, 151f, 39f)
        tituloGrande(textoDias(dias), 47f, pirata, 234f, 48f)
        // Reflejado: el punto queda abajo a la izquierda, como en el diseño.
        c.save()
        c.scale(-1f, 1f, 238f, 101f)
        dibujarAjustada(R.drawable.simbolo_exclamacion_blanco, caja(238f, 101f, 32f, 56f))
        c.restore()
        c.restore()
    }

    /** Azul con borde blanco y la figura oscura asomando abajo a la derecha. En iOS: `EtiquetaIrregularWidget`. */
    private fun etiquetaIrregular(texto: String, r: RectF) {
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save()
        c.translate(4f, 10f)
        c.drawPath(formaEtiqueta(r), pintura.apply { color = AZUL_NOCHE })
        c.restore()
        c.drawPath(formaEtiqueta(r), pintura.apply { color = AZUL })
        c.drawPath(formaEtiqueta(r), pintura.apply { color = BLANCO; style = Paint.Style.STROKE; strokeWidth = 2f })
        val letra = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = arvo; textSize = 18f; color = BLANCO; textAlign = Paint.Align.CENTER }
        c.drawText(texto, r.centerX(), r.centerY() - (letra.fontMetrics.ascent + letra.fontMetrics.descent) / 2, letra)
    }

    /** Techo recto y piso que baja a la derecha. En iOS: `FormaEtiquetaWidget`. */
    private fun formaEtiqueta(r: RectF) = Path().apply {
        moveTo(r.left + r.width() * 0.016f, r.top)
        lineTo(r.left + r.width() * 0.978f, r.top)
        lineTo(r.right, r.bottom)
        lineTo(r.left, r.top + r.height() * 0.83f)
        close()
    }

    /** Estrella dorada si ese día activaste la racha, gris si no. En iOS: `EstrellaWidget`. */
    private fun estrella(cx: Float, cy: Float, lado: Float, activada: Boolean) {
        val radio = lado / 2
        val centroY = cy + lado * 0.04f
        val forma = Path()
        for (punta in 0 until 10) {
            val angulo = punta * PI / 5 - PI / 2
            val r = if (punta % 2 == 0) radio else radio * 0.45f
            val x = cx + (cos(angulo) * r).toFloat()
            val y = centroY + (sin(angulo) * r).toFloat()
            if (punta == 0) forma.moveTo(x, y) else forma.lineTo(x, y)
        }
        forma.close()
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (activada) AMARILLO else GRIS_ESTRELLA }
        c.drawPath(forma, pintura)
        c.drawPath(forma, pintura.apply { color = NEGRO; style = Paint.Style.STROKE; strokeWidth = 2f; strokeJoin = Paint.Join.ROUND })
    }

    /** El sprite sin suavizar con su sombra suave abajo. En iOS: `SpriteWidget` con `.shadow`. */
    private fun luchadorConSombra(@DrawableRes sprite: Int, caja: RectF) {
        val mapa = imagen(sprite) ?: imagen(R.drawable.ringo) ?: return
        val destino = ajustar(mapa, caja)
        val sombra = mapa.extractAlpha()
        val pinturaSombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x73000000
            maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
        }
        c.drawBitmap(sombra, null, RectF(destino).apply { offset(0f, 4f) }, pinturaSombra)
        c.drawBitmap(mapa, null, destino, Paint().apply { isFilterBitmap = false })
    }

    // endregion

    // region Utilidades

    private fun caja(cx: Float, cy: Float, w: Float, h: Float) = RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)

    /** Como `scaledToFit`: la imagen cabe completa en la caja, centrada. */
    private fun ajustar(mapa: Bitmap, caja: RectF): RectF {
        val e = min(caja.width() / mapa.width, caja.height() / mapa.height)
        val w = mapa.width * e
        val h = mapa.height * e
        return RectF(caja.centerX() - w / 2, caja.centerY() - h / 2, caja.centerX() + w / 2, caja.centerY() + h / 2)
    }

    private fun dibujarAjustada(@DrawableRes id: Int, caja: RectF) {
        val mapa = imagen(id) ?: return
        c.drawBitmap(mapa, null, ajustar(mapa, caja), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun imagen(@DrawableRes id: Int): Bitmap? = imagenes.getOrPut(id) {
        BitmapFactory.decodeResource(contexto.resources, id, BitmapFactory.Options().apply { inScaled = false })
    }

    private fun tamanoNumero(dias: Int, alto: Float) = alto * if (dias >= 100) 0.85f else 1.05f

    private fun textoDias(dias: Int) = if (dias == 1) "día" else "días"

    /** La inicial del día como en iOS ("D" el domingo). */
    private fun inicial(dia: DayOfWeek) = listOf("L", "M", "M", "J", "V", "S", "D")[dia.value - 1]

    // endregion

    companion object {
        const val COLOR_AMARILLO = 0xFFF5B611.toInt()
        const val COLOR_BLANCO = 0xFFFFFFFF.toInt()

        /** Alto de un widget de iOS, en puntos. */
        private const val ALTO_IOS = 170f

        /** Margen del contenido de un widget de iOS. */
        private const val MARGEN = 16f
        private const val LADO_LUCHADOR_ANCHO = 124f
        private const val SEPARACION_LUCHADOR = 20f

        private const val AZUL_NOCHE = 0xFF001A29.toInt()
        private const val AZUL = 0xFF002E49.toInt()
        private const val AMARILLO = 0xFFF5B611.toInt()
        private const val BLANCO = 0xFFFFFFFF.toInt()
        private const val NEGRO = 0xFF000000.toInt()
        private const val GRIS_ESTRELLA = 0xFFB5B8BD.toInt()

        // Medidas de la estrella del fondo en cada diseño de iOS.
        private val CHICO = Fondo(2.544f, 0.522f, 0.427f, 0xFF003D5B.toInt(), 0xFF004464.toInt())
        private val MEDIANO = Fondo(1.841f, 0.751f, 0.416f, 0xFF002236.toInt(), 0xFF00344E.toInt())
        private val SEMANA = Fondo(1.575f, 0.715f, 0.427f, 0xFF002236.toInt(), 0xFF00344E.toInt())
    }
}
