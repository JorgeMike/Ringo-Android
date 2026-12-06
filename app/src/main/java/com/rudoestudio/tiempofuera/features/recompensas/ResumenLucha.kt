package com.rudoestudio.tiempofuera.features.recompensas

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.features.ligas.SpriteLuchador

// Piezas de las pantallas de lucha ganada y perdida (iOS 1.2). En iOS: ResumenLucha.swift.

/** Título de lucha en Pirata One con sombra azul noche. En iOS: `TextoTituloLucha`. */
@Composable
internal fun TextoTituloLucha(texto: String, tamano: Int, modifier: Modifier = Modifier) {
    TextoConSombra(
        texto, TextStyle(fontFamily = PirataOne, fontSize = tamano.sp), modifier,
        colorSombra = ColoresTF.AzulNoche, desplazamientoSombra = DpOffset(5.dp, 5.dp), grosor = 1.dp,
    )
}

/**
 * Tu luchador, ladeado, con un puño que sale disparado al festejar (o al recibir el KO). En iOS:
 * `LuchadorConPuno`.
 */
@Composable
internal fun LuchadorConPuno(imagen: String, modifier: Modifier = Modifier, herido: Boolean = false, puno: Boolean = true) {
    // Su sprite ya trae una mano a la derecha: el puño va del otro lado, en espejo.
    val lado = if (imagen.substringBefore('_') == "El Serenísimo") -1f else 1f
    val salida by animateFloatAsState(if (puno) 1f else 0f, spring(0.45f, Spring.StiffnessMedium), label = "puno")
    Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        SpriteLuchador(
            imagen, 190.dp,
            Modifier.offset(x = (-28 * lado).dp).graphicsLayer { rotationZ = -10 * lado },
            herido = herido, caraRoja = false,
        )
        // Mismo marco que el luchador: los dos sprites son de 32 px.
        Image(
            ImageBitmap.imageResource(R.drawable.mano_a), null,
            contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
            modifier = Modifier
                .size(190.dp)
                .graphicsLayer {
                    val e = 0.2f + 0.8f * salida
                    scaleX = e * lado
                    scaleY = e
                    rotationZ = 8 * lado
                    translationX = (-10 + 82 * salida) * lado * density
                    translationY = 36 * density
                    alpha = salida.coerceIn(0f, 1f)
                },
        )
    }
}

/** La franja azul noche de atrás con los premios encima. En iOS: `FilaPremiosLucha`. */
@Composable
internal fun FilaPremiosLucha(modifier: Modifier = Modifier, premios: @Composable RowScope.() -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 0.dp).height(26.dp).background(ColoresTF.AzulNoche, DiagonalShape(12.dp)))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically, content = premios)
    }
}

/** Un premio: ícono grande y su cantidad en una placa blanca chueca. En iOS: `PremioLucha`. */
@Composable
internal fun PremioLucha(@DrawableRes icono: Int, cantidad: Int, descripcion: String, modifier: Modifier = Modifier) {
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = descripcion },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((-14).dp),
    ) {
        Image(painterResource(icono), null, Modifier.size(64.dp))
        Box(
            Modifier
                .defaultMinSize(minWidth = 80.dp, minHeight = 54.dp)
                .background(ColoresTF.Blanco, DiagonalShape(10.dp))
                .padding(start = 20.dp, end = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$cantidad", style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 28.sp),
                color = ColoresTF.AzulNoche, maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PremioPuntosPoder(cantidad: Int, modifier: Modifier = Modifier) =
    PremioLucha(R.drawable.puntos_poder_icon, cantidad, "$cantidad puntos de poder", modifier)

@Composable
internal fun PremioEnergia(cantidad: Int, modifier: Modifier = Modifier) =
    PremioLucha(R.drawable.moneda_icon, cantidad, "$cantidad puntos de energía", modifier)
