package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto

/** Una pestaña de [BarraNavegacionRingo]. En iOS: `PestanaRingo`. */
data class PestanaBarra(val titulo: String, @DrawableRes val icono: Int)

/** Lo que ocupa la barra encima de la zona segura de abajo. En iOS: `BarraNavegacionRingo.alto`. */
val ALTO_BARRA_NAVEGACION = 78.dp

private val SinColor = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * Barra de pestañas de abajo: azul noche con el techo chueco y borde blanco; la pestaña activa
 * crece, se inclina y lleva su nombre en una etiqueta amarilla. Su fondo llega hasta la orilla
 * de la pantalla (debajo de la barra de gestos). En iOS: `BarraNavegacionRingo`.
 *
 * @param fundida sin borde ni sombra arriba: se funde con lo que tenga encima (la mesa del vendedor).
 */
@Composable
fun BarraNavegacionRingo(
    pestanas: List<PestanaBarra>,
    seleccionada: Int,
    alElegir: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fundida: Boolean = false,
) {
    val forma = Cuadrilatero(arribaIzquierda = DpOffset(0.dp, if (fundida) 0.dp else 8.dp))
    val haptics = LocalHaptics.current
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                // Los bordes de los lados y de abajo quedan fuera de la pantalla: solo se ve el techo chueco.
                .layout { medible, restricciones ->
                    val lado = 4.dp.roundToPx()
                    val abajo = 6.dp.roundToPx()
                    val p = medible.measure(Constraints.fixed(restricciones.maxWidth + lado * 2, restricciones.maxHeight + abajo))
                    layout(restricciones.maxWidth, restricciones.maxHeight) { p.place(-lado, 0) }
                }
                .formaDetras(forma, Color.Black.copy(alpha = if (fundida) 0f else 0.3f), DpOffset(0.dp, (-3).dp))
                .background(ColoresTF.AzulNoche, forma)
                .then(if (fundida) Modifier else Modifier.border(3.dp, ColoresTF.Blanco, forma)),
        )
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(ALTO_BARRA_NAVEGACION)
                .padding(start = 8.dp, end = 8.dp, top = 18.dp), // aire para el ícono activo, que crece
            verticalAlignment = Alignment.Top,
        ) {
            pestanas.forEachIndexed { i, pestana ->
                BotonPestana(pestana, activa = i == seleccionada, Modifier.weight(1f)) {
                    if (i != seleccionada) {
                        haptics.impacto(EstiloImpacto.LIGERO)
                        alElegir(i)
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonPestana(pestana: PestanaBarra, activa: Boolean, modifier: Modifier, alTocar: () -> Unit) {
    val resorte = spring<Float>(dampingRatio = 0.6f, stiffness = 439f) // response 0.3 s
    val escala by animateFloatAsState(if (activa) 1.15f else 1f, resorte, label = "escala")
    val giro by animateFloatAsState(if (activa) -6f else 0f, resorte, label = "giro")
    Column(
        modifier
            .clickable(role = Role.Button, onClick = alTocar)
            .semantics(mergeDescendants = true) {
                contentDescription = pestana.titulo
                selected = activa
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Image(
            painterResource(pestana.icono), null,
            Modifier
                .size(40.dp, 36.dp)
                .graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                    rotationZ = giro
                    alpha = if (activa) 1f else 0.6f
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
            colorFilter = if (activa) null else SinColor,
        )
        Text(
            pestana.titulo,
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 11.sp),
            color = if (activa) ColoresTF.AzulNoche else ColoresTF.Blanco.copy(alpha = 0.6f),
            maxLines = 1,
            modifier = Modifier
                .then(if (activa) Modifier.background(ColoresTF.Amarillo, CuadrilateroIrregular.Etiqueta) else Modifier)
                .padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}
