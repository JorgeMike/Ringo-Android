package com.rudoestudio.tiempofuera.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoPanel

/** La protección se apagó y todavía está a tiempo de recuperarla (M3.12). Solo Android. */
data class AvisoProteccion(val hasta: String, val porActualizacion: Boolean)

/** Arriba de Inicio mientras corre el plazo para volver a prender la protección. */
@Composable
fun AvisoProteccionInicio(aviso: AvisoProteccion, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .fondoPanel(ColoresTF.Rojo)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            if (aviso.porActualizacion) "Se actualizó la app y se apagó tu protección" else "Se apagó tu protección",
            style = TextStyle(fontFamily = PirataOne, fontSize = 22.sp),
            color = ColoresTF.Blanco,
        )
        Text(
            if (aviso.porActualizacion) {
                "Tienes hasta ${aviso.hasta} para prenderla y no pierdes nada."
            } else {
                "Tienes hasta ${aviso.hasta} para prenderla y tu racha sigue viva. Es tu rescate de la semana."
            },
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = ColoresTF.Blanco,
        )
        // Sin botón: cada marca esconde el permiso en otro lado de Ajustes (18/12).
        Text(
            "Ve a Ajustes → Accesibilidad y prende \"Bloqueo de Tiempo Fuera\".",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = ColoresTF.Amarillo,
        )
    }
}

@Preview
@Composable
private fun AvisoProteccionPreview() = TiempoFueraTheme {
    AvisoProteccionInicio(AvisoProteccion("las 20:35", porActualizacion = false))
}
