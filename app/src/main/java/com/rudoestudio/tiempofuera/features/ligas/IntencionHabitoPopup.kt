package com.rudoestudio.tiempofuera.features.ligas

import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaHora
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PopupRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import java.time.LocalTime

/**
 * El popup "¿Cuándo y dónde?" (M15.10): eliges un momento de tu día y la hora del aviso. Sale al
 * abrir una liga y desde el encabezado de la liga. En iOS: `IntencionHabitoView` dentro de
 * `popupRingo`.
 */
@Composable
fun IntencionHabitoPopup(
    visible: Boolean,
    ligaId: Int,
    inicial: IntencionHabito?,
    alGuardar: (IntencionHabito) -> Unit,
    alCancelar: () -> Unit,
) {
    val audio = LocalAudio.current
    PopupRingo(visible = visible, titulo = "¿Cuándo y dónde?", alCerrar = alCancelar) {
        // Cada vez que se abre arranca de lo guardado (o de "después de cenar").
        var ancla by remember(visible, inicial) { mutableStateOf(inicial?.ancla ?: IntencionHabito.Ancla.CENAR) }
        var minuto by remember(visible, inicial) { mutableStateOf(inicial?.minutoDelDia ?: ancla.horaSugerida) }
        val intencion = IntencionHabito(ancla, minuto)

        Text(
            "Decir cuándo lo harás es lo que más ayuda a cumplirlo.",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IntencionHabito.Ancla.entries.forEach { opcion ->
                val elegida = opcion == ancla
                Text(
                    opcion.texto,
                    style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 15.sp),
                    color = if (elegida) ColoresTF.AzulNoche else ColoresTF.Blanco,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 40.dp)
                        .background(if (elegida) ColoresTF.Amarillo else ColoresTF.AzulNoche, CuadrilateroIrregular.Etiqueta)
                        .clickable(role = Role.Button) {
                            audio.reproducir(Sonido.CLIC)
                            ancla = opcion
                            minuto = opcion.horaSugerida
                        }
                        .semantics { selected = elegida }
                        .wrapContentHeight(),
                )
            }
        }
        EtiquetaHora(
            titulo = "Aviso a las",
            hora = LocalTime.of(minuto / 60, minuto % 60),
            alCambiar = { minuto = it.hour * 60 + it.minute },
        )
        TextoConSombra(
            "“${intencion.frase(ligaId)}”",
            TextStyle(fontFamily = PirataOne, fontSize = 26.sp),
            color = ColoresTF.Amarillo,
            colorSombra = ColoresTF.AzulNoche,
            desplazamientoSombra = DpOffset(2.dp, 3.dp),
            grosor = 2.dp,
            alineacion = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BotonLCompacto(ColoresTF.Amarillo, "¡ESE ES MI PLAN!", escala = 0.8f, alTocar = { alGuardar(intencion) })
        }
        Text(
            "Ahora no",
            style = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = 14.sp, textDecoration = TextDecoration.Underline),
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .clickable(role = Role.Button, onClick = alCancelar)
                .wrapContentHeight(),
        )
    }
}

@Preview(heightDp = 900)
@Composable
private fun IntencionHabitoPopupPreview() = TiempoFueraTheme {
    Box(Modifier.background(Color(0xFF1E88E5))) {
        IntencionHabitoPopup(visible = true, ligaId = 1, inicial = null, alGuardar = {}, alCancelar = {})
    }
}
