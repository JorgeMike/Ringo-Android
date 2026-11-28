package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FormaPoligono
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.centrarEn
import com.rudoestudio.tiempofuera.core.designsystem.componentes.puntos

/**
 * "En busca de OBJETOS" como texto real, con el fondo del SVG original (sombra gris, franja
 * oscura y estrella). Mide 219×109, igual que el SVG. En iOS: `TituloBuscaObjetos`, que
 * reemplazó a la imagen `TituloTomaFotoM`.
 */
@Composable
fun TituloBuscaObjetos(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(ANCHO.dp, ALTO.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "En busca de objetos"
                heading()
            },
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFFD9D9D9), FormaSombra))
        Box(Modifier.fillMaxSize().background(ColoresTF.AzulNoche, FormaEstrella))
        Box(Modifier.fillMaxSize().background(ColoresTF.AzulNoche, FormaFranja))
        TextoContorno(
            "En busca de", arvo(32), ColoresTF.Blanco, ColoresTF.AzulNoche, 5.dp,
            Modifier.centrarEn(101.6.dp, 27.8.dp).rotate(-3.2f), maxLineas = 1,
        )
        TextoContorno(
            "OBJETOS", TextStyle(fontFamily = PirataOne, fontSize = 34.sp), ColoresTF.Blanco, Color(0xFF003E61), 2.5.dp,
            Modifier.centrarEn(138.dp, 57.dp).rotate(-3f), maxLineas = 1,
        )
    }
}

private const val ANCHO = 219f
private const val ALTO = 109f

// Puntos tomados del SVG original, en su lienzo de 219×109.
private val FormaSombra = FormaPoligono(ANCHO, ALTO, puntos(78.68f, 43.99f, 199.50f, 24.20f, 205.22f, 82.40f, 82.52f, 83.04f))
private val FormaEstrella = FormaPoligono(
    ANCHO, ALTO,
    puntos(
        103.61f, 34.38f, 103.18f, 24.04f, 92.55f, 34.87f, 82.74f, 22.61f,
        79.11f, 38.35f, 63.89f, 39.70f, 73.14f, 44.73f, 57.59f, 46.92f,
        70.73f, 61.55f, 60.99f, 80.42f, 72.67f, 77.65f, 69.32f, 84.40f,
        83.36f, 77.39f, 99.64f, 95.46f, 103.14f, 79.31f, 107.01f, 81.07f,
        106.64f, 65.99f, 126.38f, 58.11f, 117.62f, 51.09f, 122.87f, 46.88f,
        110.67f, 43.03f, 116.75f, 27.34f,
    ),
)
private val FormaFranja = FormaPoligono(ANCHO, ALTO, puntos(211.46f, 30.55f, 209.39f, 75.09f, 83.05f, 79.35f, 79.73f, 42.24f))
