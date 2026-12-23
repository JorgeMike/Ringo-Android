package com.rudoestudio.tiempofuera.core.designsystem.componentes

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Polígono definido en un lienzo de referencia ([ancho] x [alto], el viewBox del SVG
 * original) y escalado al tamaño real. Así se portan 1:1 las formas de iOS que usan
 * `buildPath(points:rect:)` (BotonL, BotonS, barra de nivel…).
 */
class FormaPoligono(
    private val ancho: Float,
    private val alto: Float,
    private val puntos: List<Offset>,
    /**
     * Si es `true`, el ancho no estira la forma: escala parejo con el alto y los puntos de la
     * mitad derecha se recorren con el borde derecho, así las puntas conservan su forma y solo
     * crece el tramo recto. En iOS: `buildPath` de `BotonL` con `ancho` (iOS 1.2).
     */
    private val fijarPuntas: Boolean = false,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(trazo(size))

    fun trazo(size: Size): Path {
        val sy = size.height / alto
        val sx = if (fijarPuntas) sy else size.width / ancho
        val extra = if (fijarPuntas) size.width / sy - ancho else 0f
        return Path().apply {
            puntos.forEachIndexed { i, p ->
                val x = (p.x + if (p.x > ancho / 2) extra else 0f) * sx
                if (i == 0) moveTo(x, p.y * sy) else lineTo(x, p.y * sy)
            }
            close()
        }
    }
}

/**
 * Rectángulo con cada esquina recorrida unos dp. En iOS: `Cuadrilatero` (sus `Esquinas`
 * tl, tr, br, bl). Puede salirse de su área, igual que en iOS.
 */
class Cuadrilatero(
    private val arribaIzquierda: DpOffset = DpOffset.Zero,
    private val arribaDerecha: DpOffset = DpOffset.Zero,
    private val abajoDerecha: DpOffset = DpOffset.Zero,
    private val abajoIzquierda: DpOffset = DpOffset.Zero,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        with(density) {
            Outline.Generic(
                Path().apply {
                    moveTo(arribaIzquierda.x.toPx(), arribaIzquierda.y.toPx())
                    lineTo(size.width + arribaDerecha.x.toPx(), arribaDerecha.y.toPx())
                    lineTo(size.width + abajoDerecha.x.toPx(), size.height + abajoDerecha.y.toPx())
                    lineTo(abajoIzquierda.x.toPx(), size.height + abajoIzquierda.y.toPx())
                    close()
                },
            )
        }
}

/**
 * Cuadrilátero con sus esquinas en fracciones del área (0…1), así se estira con lo que
 * envuelve. En iOS: `CuadrilateroIrregular` (con `UnitPoint`).
 */
class CuadrilateroIrregular(
    private val arribaIzquierda: Offset,
    private val arribaDerecha: Offset,
    private val abajoDerecha: Offset,
    private val abajoIzquierda: Offset,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        fun Path.punto(p: Offset, primero: Boolean = false) =
            if (primero) moveTo(size.width * p.x, size.height * p.y) else lineTo(size.width * p.x, size.height * p.y)
        return Outline.Generic(
            Path().apply {
                punto(arribaIzquierda, primero = true)
                punto(arribaDerecha)
                punto(abajoDerecha)
                punto(abajoIzquierda)
                close()
            },
        )
    }

    companion object {
        /** Techo recto y piso que baja hacia la derecha, como "Resumen". */
        val Etiqueta = CuadrilateroIrregular(Offset(0.016f, 0f), Offset(0.978f, 0f), Offset(1f, 1f), Offset(0f, 0.83f))

        /** Franja con las puntas de abajo metidas, como las filas de récords. */
        val Franja = CuadrilateroIrregular(Offset(0f, 0f), Offset(1f, 0f), Offset(0.98f, 1f), Offset(0.015f, 1f))

        /** Panel grande ligeramente chueco, como el del calendario. */
        val Panel = CuadrilateroIrregular(Offset(0f, 0f), Offset(1f, 0.015f), Offset(0.985f, 0.94f), Offset(0.04f, 1f))
    }
}

/** `puntos(x1, y1, x2, y2, …)` → lista de [Offset]. */
fun puntos(vararg coordenadas: Float): List<Offset> =
    coordenadas.toList().chunked(2) { Offset(it[0], it[1]) }

/** En iOS: `ParalelogramoShape`. Arriba se recorre a la derecha, abajo a la izquierda. */
class ParalelogramoShape(private val inclinacion: Dp = 24.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val i = with(density) { inclinacion.toPx() }
        return Outline.Generic(
            Path().apply {
                moveTo(i, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width - i, size.height)
                lineTo(0f, size.height)
                close()
            },
        )
    }
}

/** Estallido de [puntas], cada una de [radioInterior] a 1. En iOS: `EstallidoShape`. */
class EstallidoShape(private val puntas: Int, private val radioInterior: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val total = puntas * 2
        return Outline.Generic(
            Path().apply {
                for (i in 0 until total) {
                    val angulo = i.toDouble() / total * 2 * PI - PI / 2
                    val factor = if (i % 2 == 0) 1f else radioInterior
                    val x = size.width / 2 + cos(angulo).toFloat() * size.width / 2 * factor
                    val y = size.height / 2 + sin(angulo).toFloat() * size.height / 2 * factor
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            },
        )
    }
}

/**
 * En iOS: `DiagonalShape`. El borde de arriba se desplaza [inclinacion] a la derecha
 * (negativo = a la izquierda) y puede salirse del área, igual que en iOS.
 */
class DiagonalShape(private val inclinacion: Dp = 18.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = with(density) { inclinacion.toPx() }
        return Outline.Generic(
            Path().apply {
                moveTo(s, 0f)
                lineTo(size.width + s, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            },
        )
    }
}

/**
 * Coloca el centro del elemento en ([x], [y]) del padre, como `.position(x:y:)` de
 * SwiftUI. El elemento debe estar alineado arriba a la izquierda dentro de un `Box`.
 */
fun Modifier.centrarEn(x: Dp, y: Dp): Modifier = layout { medible, restricciones ->
    val colocable = medible.measure(restricciones.copy(minWidth = 0, minHeight = 0))
    layout(colocable.width, colocable.height) {
        colocable.place(
            IntOffset(x.roundToPx() - colocable.width / 2, y.roundToPx() - colocable.height / 2),
        )
    }
}
