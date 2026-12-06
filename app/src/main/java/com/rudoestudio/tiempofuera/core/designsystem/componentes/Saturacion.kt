package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas

/**
 * Quita color a todo lo que dibuja el elemento: 1 deja el color, 0 lo deja en grises. En iOS:
 * `.saturation(_:)`. La capa cubre también lo que se sale de los bordes (sombras, imágenes
 * crecidas), para que no quede nada a color.
 */
fun Modifier.saturacion(valor: Float): Modifier = if (valor >= 1f) this else drawWithContent {
    val pintura = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(valor) }) }
    drawIntoCanvas { lienzo ->
        lienzo.saveLayer(Rect(-size.width, -size.height, size.width * 2, size.height * 2), pintura)
        drawContent()
        lienzo.restore()
    }
}
