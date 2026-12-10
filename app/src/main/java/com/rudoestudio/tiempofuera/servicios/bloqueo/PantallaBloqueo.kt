package com.rudoestudio.tiempofuera.servicios.bloqueo

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import androidx.compose.ui.text.font.FontWeight
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.domain.bloqueo.FraseBloqueo
import com.rudoestudio.tiempofuera.domain.bloqueo.TextosBloqueo
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.domain.bloqueo.MotivoBloqueo

/**
 * La pantalla que tapa una app bloqueada: el equivalente al shield de `ManagedSettings` en iOS. Es una ventana
 * `TYPE_ACCESSIBILITY_OVERLAY`, que no pide permiso extra, dibujada con Compose.
 */
class PantallaBloqueo(private val contexto: Context) {
    private val wm = contexto.getSystemService(WindowManager::class.java)
    private var vista: ComposeView? = null
    private var dueno: DuenoVentana? = null
    private var zonaActual: Zona? = null

    var flotante: Boolean = false
        private set

    /** `false` si Android no dejó dibujar la ventana. */
    fun mostrar(frase: FraseBloqueo, @DrawableRes luchador: Int?, zona: Zona, flotante: Boolean, alSalir: () -> Unit): Boolean {
        if (vista != null) return true
        val dueno = DuenoVentana().also { it.iniciar() }
        val composeView = ComposeView(contexto).apply {
            setViewTreeLifecycleOwner(dueno)
            setViewTreeSavedStateRegistryOwner(dueno)
            setContent { TiempoFueraTheme { ContenidoBloqueo(frase, luchador, flotante, alSalir) } }
        }
        this.flotante = flotante
        return runCatching { wm.addView(composeView, parametros(zona)) }
            .onSuccess {
                vista = composeView
                this.dueno = dueno
                zonaActual = zona
            }
            .onFailure { dueno.destruir() }
            .isSuccess
    }

    /** Reacomoda la pantalla si la ventana de la app se movió o cambió de tamaño. */
    fun mover(zona: Zona) {
        val v = vista ?: return
        if (zona == zonaActual) return
        runCatching { wm.updateViewLayout(v, parametros(zona)) }.onSuccess { zonaActual = zona }
    }

    fun ocultar() {
        vista?.let { runCatching { wm.removeView(it) } }
        dueno?.destruir()
        vista = null
        dueno = null
        zonaActual = null
    }

    private fun parametros(zona: Zona) = WindowManager.LayoutParams(
        zona.ancho,
        zona.alto,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = zona.izquierda
        y = zona.arriba
    }
}

/**
 * Con el estilo de Tiempo Fuera (M15.16): azul noche, tu luchador sobre la estrella irregular
 * amarilla y una frase según por qué está bloqueada. En iOS: `ShieldConfigurationExtension`
 * (allá el sistema solo deja cambiar colores, ícono y textos; aquí la pantalla es nuestra).
 */
@Composable
fun ContenidoBloqueo(frase: FraseBloqueo, @DrawableRes luchador: Int?, flotante: Boolean, alSalir: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ColoresTF.AzulNoche)
            .padding(if (flotante) 12.dp else 32.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LuchadorEnEstrella(luchador ?: R.drawable.ringo, if (flotante) 110.dp else 240.dp)
        Spacer(Modifier.height(if (flotante) 6.dp else 20.dp))
        TextoContorno(
            frase.titulo,
            TextStyle(fontFamily = PirataOne, fontSize = if (flotante) 30.sp else 52.sp),
            ColoresTF.Amarillo,
            Color.Black,
            3.dp,
            alineacion = TextAlign.Center,
        )
        Spacer(Modifier.height(if (flotante) 4.dp else 8.dp))
        Text(
            // Ir al inicio no cierra una ventana flotante: se cierra con su barra de arriba.
            if (flotante) "Ciérrala desde la barrita de arriba ☝️" else frase.cuerpo,
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = if (flotante) 14.sp else 18.sp),
            color = ColoresTF.Blanco.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        if (!flotante) {
            Spacer(Modifier.height(40.dp))
            BotonL(ColoresTF.Amarillo, frase.boton.uppercase(), alTocar = alSalir)
        }
    }
}

/** El sprite (sin suavizar) sobre la estrella amarilla con su sombra dura azul noche. En iOS: `iconoLuchador()`. */
@Composable
private fun LuchadorEnEstrella(@DrawableRes luchador: Int, lado: Dp) {
    Box(Modifier.size(lado), contentAlignment = Alignment.Center) {
        val estrella = painterResource(R.drawable.e_irregular)
        val sombra = lado * (10f / 240f)
        Image(
            estrella, null,
            colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxSize().padding(start = sombra, top = sombra * 1.4f),
        )
        Image(
            estrella, null,
            colorFilter = ColorFilter.tint(ColoresTF.Amarillo),
            modifier = Modifier.fillMaxSize().padding(end = sombra, bottom = sombra),
        )
        ImagenPixel(luchador, lado * 0.64f, Modifier.offset(x = -sombra / 2, y = -sombra / 2))
    }
}

/** Compose necesita un ciclo de vida; una ventana suelta de un servicio no lo tiene. */
private class DuenoVentana : LifecycleOwner, SavedStateRegistryOwner {
    private val registro = LifecycleRegistry(this)
    private val controlador = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registro
    override val savedStateRegistry: SavedStateRegistry get() = controlador.savedStateRegistry

    fun iniciar() {
        controlador.performRestore(null)
        registro.currentState = Lifecycle.State.RESUMED
    }

    fun destruir() {
        registro.currentState = Lifecycle.State.DESTROYED
    }
}

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun ContenidoBloqueoPreview() = TiempoFueraTheme {
    ContenidoBloqueo(TextosBloqueo.frases(MotivoBloqueo.LIMITE).first(), luchador = null, flotante = false) {}
}

@Preview(widthDp = 300, heightDp = 340)
@Composable
private fun ContenidoBloqueoFlotantePreview() = TiempoFueraTheme {
    ContenidoBloqueo(TextosBloqueo.frases(MotivoBloqueo.SUENO).first(), luchador = null, flotante = true) {}
}
