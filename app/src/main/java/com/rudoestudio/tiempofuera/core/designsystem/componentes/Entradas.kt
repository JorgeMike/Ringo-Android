package com.rudoestudio.tiempofuera.core.designsystem.componentes

import androidx.compose.ui.platform.LocalContext
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

/**
 * Cómo entra cada pieza de una pantalla animada (luchas, recompensas, onboarding). En iOS:
 * `EntradaLucha` (ResumenLucha.swift).
 */
enum class EntradaLucha {
    /** Se infla desde el centro, con rebote. */
    POP,

    /** Fade con una leve subida, para textos. */
    APARECE,

    /** Cae desde grande, como sello: para los títulos. */
    SELLO,
}

/** En iOS: `.entrada(_:visible:)` (ResumenLucha.swift). */
fun Modifier.entrada(estilo: EntradaLucha, visible: Boolean): Modifier = composed {
    val v by animateFloatAsState(
        if (visible) 1f else 0f,
        if (estilo == EntradaLucha.APARECE) tween(450, easing = FastOutSlowInEasing) else spring(0.55f, Spring.StiffnessMediumLow),
        label = "entrada",
    )
    graphicsLayer {
        val inicial = when (estilo) {
            EntradaLucha.POP -> 0.001f
            EntradaLucha.APARECE -> 0.92f
            EntradaLucha.SELLO -> 2.6f
        }
        val escala = inicial + (1 - inicial) * v
        scaleX = escala
        scaleY = escala
        alpha = v.coerceIn(0f, 1f)
        if (estilo == EntradaLucha.APARECE) translationY = (1 - v) * 18 * density
    }
}

/**
 * Aparecen los elementos uno tras otro: cada uno espera su retardo después del anterior.
 * Regresa cuántos van. En iOS: `reproducirGuion` (ResumenLucha.swift).
 */
@Composable
fun rememberGuion(retardosMs: List<Long>): Int {
    var visibles by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        retardosMs.forEach {
            delay(it)
            visibles++
        }
    }
    return visibles
}

/**
 * "Quitar animaciones" del sistema (el `accessibilityReduceMotion` de iOS). Las animaciones
 * que se repiten solas se apagan con esto.
 */
@Composable
fun animacionesReducidas(): Boolean {
    val contexto = LocalContext.current
    return remember { Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}
