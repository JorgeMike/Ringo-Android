package com.rudoestudio.tiempofuera.features.misiones

import com.rudoestudio.tiempofuera.domain.misiones.descripcionVisible
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.AnalizadorColor
import com.rudoestudio.tiempofuera.domain.misiones.ColorObjetivo
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Lo que se ve de la foto: la imagen y qué tanto tiene del color. */
private class FotoAnalizada(val imagen: ImageBitmap, val porcentaje: Double)

/**
 * Foto por color (M6.8): abre la cámara del teléfono, le tomas foto a algo del color que
 * pide la misión y se cuenta qué parte de la foto es de ese color (30 % la completa). En
 * iOS: `TomarFotoView` + `CamaraPicker` (`UIImagePickerController`). La foto se queda en el
 * caché de la app y se reescribe cada vez: no va a tu galería.
 */
@Composable
internal fun TomarFotoMision(mision: Mision, luchador: Int?, alReclamar: () -> Unit) {
    val contexto = LocalContext.current
    val haptics = LocalHaptics.current
    val alcance = rememberCoroutineScope()
    val color = remember(mision.id) { ColorObjetivo.desde(mision.configuracion.colorObjetivo) }
    var foto by remember { mutableStateOf<FotoAnalizada?>(null) }
    var analizando by remember { mutableStateOf(false) }
    var sinPermiso by remember { mutableStateOf(false) }
    val archivo = remember { File(contexto.cacheDir, "fotos").apply { mkdirs() }.resolve("mision.jpg") }
    val uri = remember { FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo) }
    val completado = (foto?.porcentaje ?: 0.0) >= AnalizadorColor.UMBRAL

    PublicarProgresoPelea(if (completado) 1f else 0f)

    val tomar = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (!ok) return@rememberLauncherForActivityResult
        analizando = true
        alcance.launch {
            foto = runCatching { withContext(Dispatchers.Default) { analizar(archivo, color) } }
                .onFailure { AppLogger.error(it, "TomarFotoMision") }
                .getOrNull()
            analizando = false
            if ((foto?.porcentaje ?: 0.0) >= AnalizadorColor.UMBRAL) haptics.notificacion(TipoNotificacion.EXITO)
            else haptics.notificacion(TipoNotificacion.ERROR)
        }
    }
    // La app pide la cámara para las lagartijas: con eso declarado, Android exige el permiso
    // también para abrir la cámara del sistema.
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        sinPermiso = !ok
        if (ok) tomar.launch(uri)
    }
    fun abrirCamara() {
        if (ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) tomar.launch(uri)
        else pedir.launch(Manifest.permission.CAMERA)
    }

    val borde by animateColorAsState(
        when {
            completado -> ColoresTF.Verde
            foto != null && !analizando -> ColoresTF.Rojo
            else -> ColoresTF.Blanco
        },
        label = "borde",
    )

    MisionLayout(espaciado = 20.dp, contenido = {
        if (LocalPelea.current == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TituloBuscaObjetos(Modifier.offset(x = 24.dp))
                ImagenPixel(luchador ?: R.drawable.ringo, 120.dp, Modifier.rotate(8f))
            }
            TextoConSombra(
                mision.descripcionVisible, arvo(18), colorSombra = ColoresTF.Azul,
                alineacion = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.padding(bottom = 28.dp)) {
            Box(Modifier.size(280.dp).offset(10.dp, 15.dp).rotate(-2f).background(Color.Black, DiagonalShape(18.dp)))
            Box(
                Modifier.size(280.dp).background(ColoresTF.Celeste).clipToBounds().border(if (completado) 5.dp else 3.dp, borde),
                contentAlignment = Alignment.Center,
            ) {
                val f = foto
                if (f != null) {
                    Image(f.imagen, "Tu foto", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text("📷", style = pirata(56), color = Color.White.copy(alpha = 0.6f))
                }
                if (analizando) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ColoresTF.Blanco)
                    }
                }
            }
            foto?.let { BadgePorcentaje(it.porcentaje, Modifier.align(Alignment.BottomEnd).offset(32.dp, 48.dp)) }
        }
        when {
            analizando -> Unit
            completado -> TextoContorno("¡Color encontrado!", arvo(18), ColoresTF.Verde, Color.Black, 2.dp)
            foto != null -> TextoContorno(
                "No se ve muy ${color.clave.lowercase()} eso... Intenta de más cerca, que llene la foto.",
                arvo(14), ColoresTF.Rojo, Color.Black, 2.dp,
                alineacion = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        if (sinPermiso) {
            TextoContorno(
                "Sin permiso de cámara no podemos ver tu foto. Actívalo en Ajustes → Apps → Tiempo Fuera.",
                arvo(14), ColoresTF.Rojo, Color.Black, 2.dp,
                alineacion = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        Spacer(Modifier.weight(1f))
    }, acciones = {
        if (completado) {
            BotonL(ColoresTF.Verde, "¡RECLAMAR RECOMPENSA!", alTocar = alReclamar)
        } else {
            BotonL(ColoresTF.Amarillo, if (foto == null) "¡TOMAR FOTO!" else "¡OTRA FOTO!", alTocar = ::abrirCamara, habilitado = !analizando)
        }
    })
}

/** "34%" sobre el badge, abajo a la derecha de la foto. */
@Composable
private fun BadgePorcentaje(porcentaje: Double, modifier: Modifier) {
    val texto = "${(porcentaje * 100).toInt()}%"
    Box(modifier.semantics { contentDescription = "La foto tiene $texto del color" }, contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.badge_indicador), null)
        TextoConSombra(texto, pirata(48), color = Color.Black, colorSombra = ColoresTF.Blanco, modifier = Modifier.rotate(8f).offset((-10).dp, (-6).dp))
    }
}

/** Lee la foto (ya derecha y reducida para pantalla) y cuenta el color en un mosaico de 80×80. */
private fun analizar(archivo: File, color: ColorObjetivo): FotoAnalizada {
    val imagen = leerDerecha(archivo, ladoMaximo = 1024)
    val lado = AnalizadorColor.TAMANO_MUESTREO
    val muestra = Bitmap.createScaledBitmap(imagen, lado, lado, true)
    val pixeles = IntArray(lado * lado).also { muestra.getPixels(it, 0, lado, 0, 0, lado, lado) }
    return FotoAnalizada(imagen.asImageBitmap(), AnalizadorColor.porcentaje(pixeles, color))
}

/** Decodifica sin cargar los ~12 MP enteros y la gira según cómo se tomó (EXIF). */
private fun leerDerecha(archivo: File, ladoMaximo: Int): Bitmap {
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(archivo.path, medidas)
    var muestreo = 1
    while (maxOf(medidas.outWidth, medidas.outHeight) / (muestreo * 2) >= ladoMaximo) muestreo *= 2
    val imagen = BitmapFactory.decodeFile(archivo.path, BitmapFactory.Options().apply { inSampleSize = muestreo })
        ?: error("No se pudo leer la foto")
    val grados = when (ExifInterface(archivo.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (grados == 0f) return imagen
    return Bitmap.createBitmap(imagen, 0, 0, imagen.width, imagen.height, Matrix().apply { postRotate(grados) }, true)
}
