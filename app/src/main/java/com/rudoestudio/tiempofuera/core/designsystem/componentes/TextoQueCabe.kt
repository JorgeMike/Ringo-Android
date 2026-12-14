package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/**
 * Texto que se encoge hasta [escalaMinima] antes de cortarse, en [maxLineas] renglones. En iOS:
 * `.lineLimit(…).minimumScaleFactor(…)`.
 */
@Composable
fun TextoQueCabe(
    texto: String,
    estilo: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLineas: Int = 1,
    escalaMinima: Float = 0.7f,
    alineacion: TextAlign? = null,
) {
    var escala by remember(texto, estilo, LocalDensity.current) { mutableFloatStateOf(1f) }
    Text(
        texto,
        style = estilo.copy(fontSize = estilo.fontSize * escala),
        color = color,
        maxLines = maxLineas,
        softWrap = maxLineas > 1,
        textAlign = alineacion,
        overflow = if (escala <= escalaMinima) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = { if (escala > escalaMinima && it.noCabe()) escala = maxOf(escalaMinima, escala - 0.05f) },
        modifier = modifier,
    )
}

private fun TextLayoutResult.noCabe(): Boolean {
    if (didOverflowWidth || didOverflowHeight) return true
    // Una palabra partida a la mitad tampoco cabe.
    val texto = layoutInput.text
    return (0 until lineCount - 1).any { renglon ->
        val fin = getLineEnd(renglon)
        fin in 1 until texto.length && texto[fin - 1].isLetterOrDigit() && texto[fin].isLetterOrDigit()
    }
}
