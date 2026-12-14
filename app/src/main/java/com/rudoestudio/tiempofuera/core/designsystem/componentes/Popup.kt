package com.rudoestudio.tiempofuera.core.designsystem.componentes

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.ConDensidadDeDiseno
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto

/** Un botón de [AlertaRingo]. En iOS: `AccionPopup`. */
data class AccionPopup(
    val texto: String,
    val estilo: Estilo = Estilo.PRINCIPAL,
    val accion: () -> Unit = {},
) {
    enum class Estilo { PRINCIPAL, PELIGRO, SECUNDARIO }

    companion object {
        val Cerrar = AccionPopup("CERRAR")
    }
}

/**
 * Aviso que salta encima de todo: fondo oscurecido y el [PanelIrregular] al centro, con el
 * título montado sobre su borde. Se cierra con los botones del [contenido]; con "atrás" solo
 * si hay [alCerrar]. Reemplaza a los `AlertDialog` de Material. En iOS: `.popupRingo(…)`.
 */
@Composable
fun PopupRingo(
    visible: Boolean,
    titulo: String,
    alCerrar: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val estado = remember { MutableTransitionState(false) }
    estado.targetState = visible
    if (!estado.currentState && !estado.targetState) return

    DialogoPantallaCompleta(alAtras = alCerrar) {
        AnimatedVisibility(estado, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            val haptics = LocalHaptics.current
            LaunchedEffect(Unit) { haptics.impacto(EstiloImpacto.MEDIO) }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(ColoresTF.AzulNoche.copy(alpha = 0.75f))
                    .safeDrawingPadding()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.animateEnterExit(
                        // Resorte de iOS: response 0.4 s, damping 0.6. Rigidez = (2π / 0.4)² ≈ 247.
                        enter = scaleIn(spring(dampingRatio = 0.6f, stiffness = 247f), initialScale = 0.001f),
                    ),
                ) {
                    PanelIrregular(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = contenido,
                        )
                    }
                    // El centro del título va sobre el borde de arriba del panel.
                    TituloPopup(
                        titulo,
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp)
                            .layout { medible, restricciones ->
                                val p = medible.measure(restricciones)
                                layout(p.width, p.height) { p.place(0, -p.height / 2) }
                            },
                    )
                }
            }
        }
    }
}

/**
 * El título del popup en un solo renglón: si no cabe, la letra se encoge hasta el 60 % (en iOS:
 * `.lineLimit(1).minimumScaleFactor(0.6)`). Sin esto, un título largo baja a dos renglones y se
 * encima con el mensaje.
 */
@Composable
private fun TituloPopup(titulo: String, modifier: Modifier) {
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val ancho = remember(titulo) {
            medidor.measure(titulo, TextStyle(fontFamily = PirataOne, fontSize = TAMANO_TITULO.sp), softWrap = false, maxLines = 1).size.width
        } + with(densidad) { 10.dp.roundToPx() } // contorno y sombra
        val escala = (constraints.maxWidth.toFloat() / ancho).coerceIn(0.6f, 1f)
        TituloGrande(titulo, (TAMANO_TITULO * escala).toInt(), alineacion = TextAlign.Center)
    }
}

private const val TAMANO_TITULO = 40

/**
 * Una ventana encima de todo que ocupa la pantalla entera, barras del sistema y franja de la
 * cámara incluidas. Es la base de [PopupRingo] y de las pantallas que en iOS se presentan con
 * `.fullScreenCover`. "Atrás" llama a [alAtras]; sin él, no hace nada.
 */
@Composable
fun DialogoPantallaCompleta(alAtras: (() -> Unit)?, contenido: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = { alAtras?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = alAtras != null,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Sin el gris de la ventana del diálogo, y sobre la barra de estado y la de gestos
        // (sin NO_LIMITS la ventana se queda debajo).
        val ventana = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            ventana?.setDimAmount(0f)
            ventana?.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
            // También junto a la cámara: si no, queda una tira sin cubrir arriba.
            ventana?.attributes = ventana?.attributes?.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                // Sin esto el sistema la centra en el área sin barras y queda 27 px más abajo.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) fitInsetsTypes = 0
            }
        }
        ConDensidadDeDiseno(contenido)
    }
}

/**
 * El reemplazo de `AlertDialog` con el estilo de la app: título, mensaje y botones. Cada botón
 * corre su acción y luego [alCerrar]; "atrás" solo [alCerrar]. En iOS: `.alertaRingo(…)`.
 */
@Composable
fun AlertaRingo(
    visible: Boolean,
    titulo: String,
    mensaje: String,
    alCerrar: () -> Unit,
    acciones: List<AccionPopup> = listOf(AccionPopup.Cerrar),
) {
    PopupRingo(visible, titulo, alCerrar) {
        Text(
            mensaje,
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 16.sp),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        acciones.forEach { accion ->
            val tocar = {
                // Primero la acción: así confirmar lee el estado antes de que alCerrar lo limpie.
                accion.accion()
                alCerrar()
            }
            when (accion.estilo) {
                AccionPopup.Estilo.PRINCIPAL, AccionPopup.Estilo.PELIGRO -> BotonLCompacto(
                    if (accion.estilo == AccionPopup.Estilo.PELIGRO) ColoresTF.Rojo else ColoresTF.Amarillo,
                    accion.texto, escala = 0.8f, alTocar = tocar,
                )
                AccionPopup.Estilo.SECUNDARIO -> Box(
                    Modifier.defaultMinSize(minHeight = 44.dp).clickable(role = Role.Button, onClick = tocar),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        accion.texto,
                        style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp, textDecoration = TextDecoration.Underline),
                        color = ColoresTF.Blanco,
                    )
                }
            }
        }
    }
}

/**
 * El último [valor] que no fue `null`. Sirve para mostrar un popup a partir de un estado que
 * se vuelve `null` al cerrarlo: así el texto no se borra mientras el popup se desvanece.
 */
@Composable
fun <T : Any> recordarUltimo(valor: T?): T? {
    val ultimo = remember { mutableStateOf(valor) }
    if (valor != null) ultimo.value = valor
    return ultimo.value
}

/**
 * Desvanece el borde de abajo de un contenedor con scroll mientras quede contenido por ver; al
 * llegar al final se quita, para que lo último se lea completo. Va **antes** del scroll en la
 * cadena, para que se aplique a la ventana y no al contenido:
 * `Modifier.desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll)`.
 * En iOS: `.desvanecidoInferior(alto:)`.
 */
fun Modifier.desvanecidoInferior(hayMasAbajo: Boolean, alto: Dp = 24.dp): Modifier = composed {
    val altoActual by animateDpAsState(if (hayMasAbajo) alto else 0.dp, tween(200), label = "desvanecido")
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val h = altoActual.toPx()
            if (h > 0f) {
                val arriba = size.height - h
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = arriba, endY = size.height),
                    topLeft = Offset(0f, arriba),
                    size = Size(size.width, h),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
}
