package com.rudoestudio.tiempofuera.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** El ancho más angosto para el que está pensado el diseño: el del iPhone SE. */
private const val ANCHO_DISENO = 375

/** Más angosto que esto (pantalla dividida) ya no se encoge: quedaría ilegible. */
private const val ANCHO_MINIMO = 320

/** Hasta aquí crece la letra del sistema: más grande, los textos se salen de sus placas. */
private const val LETRA_MAXIMA = 1.3f

/**
 * Los tamaños de la app vienen de iOS, donde ninguna pantalla mide menos de 375 puntos de ancho.
 * En Android sí las hay (360 dp, o 320 con la pantalla ampliada): ahí todo se encoge parejo para
 * que quepa lo mismo, en vez de que se corten textos y botones.
 */
internal fun densidadDeDiseno(base: Density, anchoDp: Int): Density {
    val escala = (anchoDp.coerceAtLeast(ANCHO_MINIMO) / ANCHO_DISENO.toFloat()).coerceAtMost(1f)
    if (escala == 1f && base.fontScale <= LETRA_MAXIMA) return base
    return Density(base.density * escala, base.fontScale.coerceAtMost(LETRA_MAXIMA))
}

/** Va en la raíz de cada ventana: los diálogos empiezan con la densidad del teléfono. */
@Composable
fun ConDensidadDeDiseno(contenido: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val configuracion = LocalConfiguration.current
    val densidad = remember(contexto, configuracion) { densidadDeDiseno(Density(contexto), configuracion.screenWidthDp) }
    CompositionLocalProvider(LocalDensity provides densidad, content = contenido)
}

/** Para dibujos con texto adentro (demos, lienzos fijos): la letra no crece con la del sistema. */
@Composable
fun ConLetraFija(contenido: @Composable () -> Unit) {
    val densidad = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidad.density, 1f), content = contenido)
}
