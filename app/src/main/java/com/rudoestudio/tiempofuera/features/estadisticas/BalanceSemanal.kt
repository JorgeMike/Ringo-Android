package com.rudoestudio.tiempofuera.features.estadisticas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.formaDetras
import com.rudoestudio.tiempofuera.domain.habitos.BalanceSemanal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * El número que importa: cuánta distracción dejaste y cuánto tiempo usaste con provecho esta
 * semana (M15.10). En iOS: `BalanceSemanalView`.
 */
@Composable
fun BalanceSemanalTarjeta(balance: BalanceSemanal, modifier: Modifier = Modifier) {
    val cambio = balance.cambioDistraccion
    val distraccion = cambio?.let { (if (it <= 0) "−" else "+") + duracionBalance(abs(it)) } ?: duracionBalance(balance.distraccionMinutos)
    val provecho = "+" + duracionBalance(balance.provechoMinutos)
    val forma = DiagonalShape(12.dp)
    Column(
        modifier
            .fillMaxWidth()
            .formaDetras(forma, Color.Black.copy(alpha = 0.3f), androidx.compose.ui.unit.DpOffset(4.dp, 4.dp))
            .background(ColoresTF.AzulNoche, forma)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clearAndSetSemantics {
                contentDescription = "Esta semana: $distraccion de distracción, $provecho con provecho"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EtiquetaIrregular("Esta semana")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cifra(distraccion, "de distracción", if ((cambio ?: 0.0) <= 0) ColoresTF.Verde else ColoresTF.Amarillo, Modifier.weight(1f))
            Cifra(provecho, "con provecho", ColoresTF.Amarillo, Modifier.weight(1f))
        }
        if (cambio == null) {
            Text(
                "La próxima semana verás cuánto cambiaste.",
                style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = ColoresTF.Blanco.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Cifra(valor: String, detalle: String, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TextoContorno(valor, TextStyle(fontFamily = PirataOne, fontSize = 34.sp), color, Color.Black, 3.dp)
        Text(detalle, style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = ColoresTF.Blanco)
    }
}

/** "45 min" o "1.5 h". En iOS: `BalanceSemanalView.duracion`. */
internal fun duracionBalance(minutos: Double): String =
    if (minutos < 60) "${minutos.roundToInt()} min" else String.format(Locale.US, "%.1f h", minutos / 60)
