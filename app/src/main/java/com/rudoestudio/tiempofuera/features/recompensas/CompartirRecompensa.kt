package com.rudoestudio.tiempofuera.features.recompensas

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** `true` mientras se toma la imagen para compartir. En iOS: `\.preparandoImagenRecompensa`. */
val LocalPreparandoImagenRecompensa = compositionLocalOf { false }

/**
 * Los botones de una celebración no salen en la imagen que se comparte. Se vuelven
 * transparentes en vez de quitarse para que nada se mueva de lugar.
 */
internal fun Modifier.ocultoAlCompartir(): Modifier = composed {
    alpha(if (LocalPreparandoImagenRecompensa.current) 0f else 1f)
}

/**
 * Compartir una celebración (M7.8): el botón verde de arriba a la derecha toma la pantalla
 * sin sus botones y abre "Compartir" de Android. En iOS: `CompartirRecompensaModifier`.
 */
@Composable
internal fun CompartibleRecompensa(contenido: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    val capa = rememberGraphicsLayer()
    var preparando by remember { mutableStateOf(false) }
    var fallo by remember { mutableStateOf(false) }
    val densidad = LocalDensity.current
    val margenSuperior = WindowInsets.safeDrawing.getTop(densidad)

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    capa.record { this@drawWithContent.drawContent() }
                    drawLayer(capa)
                },
        ) {
            CompositionLocalProvider(LocalPreparandoImagenRecompensa provides preparando, content = contenido)
        }
        if (!preparando) {
            BotonS(
                ColoresTF.Verde, IconoBotonS.COMPARTIR, escala = 0.9f,
                alTocar = {
                    alcance.launch {
                        preparando = true
                        // Dos cuadros: uno para esconder los botones y otro ya dibujado sin ellos.
                        withFrameNanos { }
                        withFrameNanos { }
                        val imagen = runCatching {
                            capa.toImageBitmap().asAndroidBitmap().conMarca(contexto, margenSuperior, densidad.density)
                        }
                        preparando = false
                        imagen.mapCatching { compartir(contexto, it) }.onFailure {
                            AppLogger.error(it, "CompartibleRecompensa")
                            fallo = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp),
            )
        }
    }
    AlertaRingo(
        visible = fallo,
        titulo = "No se pudo compartir",
        mensaje = "No se pudo compartir la recompensa. Inténtalo de nuevo.",
        alCerrar = { fallo = false },
        acciones = listOf(AccionPopup("ACEPTAR")),
    )
}

/**
 * El logotipo que firma las recompensas compartidas, en la esquina del botón de compartir
 * (que en la captura queda libre). Solo va en la imagen: en pantalla nunca aparece.
 * En iOS: `MarcaCompartida`.
 */
private fun Bitmap.conMarca(contexto: Context, margenSuperior: Int, densidad: Float): Bitmap {
    val logo = ContextCompat.getDrawable(contexto, R.drawable.logotipo) ?: return this
    if (logo.intrinsicWidth <= 0) return this
    val firmada = copy(Bitmap.Config.ARGB_8888, true)
    val ancho = (130 * densidad).toInt()
    val alto = ancho * logo.intrinsicHeight / logo.intrinsicWidth
    val x = firmada.width - ancho - (12 * densidad).toInt()
    val y = margenSuperior + (8 * densidad).toInt()
    logo.setBounds(x, y, x + ancho, y + alto)
    logo.draw(android.graphics.Canvas(firmada))
    return firmada
}

/** Guarda la imagen en el caché (se reescribe cada vez) y abre el menú de compartir. */
private suspend fun compartir(contexto: Context, imagen: Bitmap) {
    val archivo = withContext(Dispatchers.IO) {
        File(contexto.cacheDir, "compartir").apply { mkdirs() }.resolve("recompensa.png").also { f ->
            f.outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo)
    val enviar = Intent(Intent.ACTION_SEND)
        .setType("image/png")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    contexto.startActivity(Intent.createChooser(enviar, "Compartir recompensa"))
}
