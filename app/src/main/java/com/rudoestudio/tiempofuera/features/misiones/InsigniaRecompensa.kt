package com.rudoestudio.tiempofuera.features.misiones

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
/** Escala de grises para las tarjetas completadas o bloqueadas (en iOS: `.saturation(0)`). */
private val SinColor = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** El ícono de cada división. */
fun iconoDivision(division: DivisionMision?): Int = when (division) {
    DivisionMision.CONECTAR -> R.drawable.conexion_icon
    DivisionMision.LECTURA -> R.drawable.lectura_icon
    DivisionMision.DEJAR_CELULAR -> R.drawable.dejar_cel_icon
    DivisionMision.JUEGOS_MENTALES -> R.drawable.retos_icon
    DivisionMision.PROGRESO_PERSONAL -> R.drawable.progreso_icon
    DivisionMision.BIENESTAR_MENTAL -> R.drawable.meditacion_icon
    DivisionMision.EJERCICIO, null -> R.drawable.ejercicio_icon
}

/** En iOS: `MisionCardView.RecompensaBadge`. Con experiencia (misión de liga) solo muestra la EXP. */
@Composable
internal fun InsigniaRecompensa(recompensa: RecompensaMision, atenuada: Boolean, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Image(
            painterResource(R.drawable.badge_mision_r), null,
            colorFilter = if (atenuada) SinColor else null,
            // A su tamaño (138×57), centrada detrás, como el `.background` de iOS: estirada al
            // tamaño de los números quedaba corta y el último dígito se salía.
            modifier = Modifier.matchParentSize().wrapContentSize(unbounded = true).offset((-10).dp, 2.dp),
        )
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp).offset(x = (-8).dp).rotate(4f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (recompensa.tieneExp) {
                TextoContorno("${recompensa.exp} EXP", TextStyle(fontFamily = PirataOne, fontSize = 24.sp), Color.Black, ColoresTF.Blanco, 4.dp)
            } else {
                ValorRecompensa(R.drawable.puntos_poder_icon, recompensa.puntosPoder ?: 0, 22, 21)
                ValorRecompensa(R.drawable.moneda_icon, recompensa.monedas ?: 0, 20, 19)
            }
        }
    }
}

@Composable
private fun ValorRecompensa(icono: Int, valor: Int, tamano: Int, fuente: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(icono), null, Modifier.size(tamano.dp))
        Text("$valor", fontFamily = PirataOne, fontSize = fuente.sp, color = Color.Black)
    }
}
