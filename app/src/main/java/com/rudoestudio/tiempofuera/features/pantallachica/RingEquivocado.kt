package com.rudoestudio.tiempofuera.features.pantallachica

import android.app.Activity
import android.os.Build
import android.util.DisplayMetrics
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.RayosDesvanecidos
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import kotlin.math.max

/**
 * Pantallas chiquitas: la de atrás de algunos Samsung o la de afuera de los plegables. La app
 * no está hecha para ahí, así que en vez de verse rota sale un easter egg (22/12/2026).
 *
 * Se mide la **pantalla**, no la ventana: con la pantalla dividida la ventana también queda
 * chica y ahí la app sí se debe poder usar.
 */
object PantallaChica {
    /** Los teléfonos más chicos miden ~640 dp por el lado largo; las pantallas traseras, 300–400. */
    const val LADO_MAYOR_MINIMO_DP = 560

    fun esChica(anchoPx: Int, altoPx: Int, densidad: Float): Boolean =
        densidad > 0 && max(anchoPx, altoPx) / densidad < LADO_MAYOR_MINIMO_DP

    /** La pantalla en la que está [actividad], completa (sin importar la ventana). */
    fun deLaActividad(actividad: Activity): Boolean {
        val densidad = actividad.resources.displayMetrics.density
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val limites = actividad.windowManager.maximumWindowMetrics.bounds
            esChica(limites.width(), limites.height(), densidad)
        } else {
            val medidas = DisplayMetrics()
            @Suppress("DEPRECATION")
            actividad.windowManager.defaultDisplay.getRealMetrics(medidas)
            esChica(medidas.widthPixels, medidas.heightPixels, densidad)
        }
    }
}

/**
 * Tapa la app en una pantalla chiquita. Se queda con los toques y con "atrás" (que manda la
 * app al fondo): la app sigue viva debajo y al abrir el teléfono aparece donde iba.
 */
@Composable
fun RingEquivocado(modifier: Modifier = Modifier) {
    val actividad = LocalContext.current as? Activity
    BackHandler { actividad?.moveTaskToBack(true) }
    Box(
        modifier
            .fillMaxSize()
            .background(ColoresTF.Morado)
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        RayosDesvanecidos(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            ImagenPixel(R.drawable.ringo, 84.dp, Modifier.rotate(-10f))
            TextoContorno(
                "¡Ring equivocado!",
                TextStyle(fontFamily = PirataOne, fontSize = 34.sp),
                relleno = ColoresTF.Amarillo,
                contorno = ColoresTF.Negro,
                grosor = 3.dp,
                alineacion = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "En esta pantallita no cabe ni una Mini Estrella. Abre tu cel y nos vemos en la arena grande.",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp),
                color = ColoresTF.Blanco,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "¿Y tú no venías a usar menos el celular? ¡Tiempo\u00A0fuera!",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp),
                color = ColoresTF.Amarillo,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(widthDp = 340, heightDp = 360)
@Composable
private fun RingEquivocadoPreview() = TiempoFueraTheme { RingEquivocado() }
