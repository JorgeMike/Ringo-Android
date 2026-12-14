package com.rudoestudio.tiempofuera.features.luchadores

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ConBotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaSeccion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoPanel
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.luchadores.estilo
import com.rudoestudio.tiempofuera.domain.luchadores.leGanaA
import com.rudoestudio.tiempofuera.domain.luchadores.pierdeContra
import com.rudoestudio.tiempofuera.features.ligas.icono

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)

/**
 * Tipos de luchador (iOS 1.2): el ciclo piedra → tijera → papel, qué hace cada tipo en la pelea,
 * a quién le gana y con quién pierde, y qué es pelear en desventaja. Se abre desde el ícono de
 * tipo en Inicio. En iOS: `TiposLuchadorView`.
 */
@Composable
fun TiposLuchadorScreen(tipoActual: TipoLuchador, alVolver: () -> Unit) {
    val desplazamiento = rememberScrollState()
    ConBotonRegresar(alVolver, Modifier.fillMaxSize()) {
        FondoTienda(base = ColoresTF.AzulTienda, opacidadArte = 0.2f)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .desvanecidoInferior(desplazamiento.canScrollForward)
                .verticalScroll(desplazamiento)
                .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icono(tipoActual, 96.dp)
                TituloGrande("Tipos de luchador", 40)
                Text("Tu luchador es de tipo ${tipoActual.clave}.", style = ArvoBold.copy(fontSize = 15.sp), color = ColoresTF.Blanco)
            }
            Ciclo()
            EtiquetaSeccion("Cada tipo")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TipoLuchador.entries.forEach { Fila(it, esTuyo = it == tipoActual) }
            }
            EtiquetaSeccion("Desventaja", ancho = 170.dp)
            Text(
                "Si el tipo de tu rival le gana al tuyo, o si es Versátil, se mueve más rápido y descansa menos entre golpes. Antes de pelear te avisamos.",
                style = ArvoBold.copy(fontSize = 14.sp), color = ColoresTF.Blanco,
                modifier = Modifier.fillMaxWidth().fondoPanel(ColoresTF.Celeste).padding(18.dp),
            )
        }
    }
}

/** Piedra → Tijera → Papel → Piedra: cada uno le gana al siguiente. */
@Composable
private fun Ciclo() {
    Column(
        Modifier
            .fillMaxWidth()
            .fondoPanel()
            .padding(vertical = 16.dp)
            .clearAndSetSemantics { contentDescription = "Piedra le gana a Tijera, Tijera le gana a Papel y Papel le gana a Piedra." },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(TipoLuchador.PIEDRA, TipoLuchador.TIJERA, TipoLuchador.PAPEL, TipoLuchador.PIEDRA).forEachIndexed { i, tipo ->
                if (i > 0) Image(painterResource(R.drawable.derecha), null, Modifier.size(18.dp))
                Icono(tipo, 50.dp)
            }
        }
        Text("Cada uno le gana al que sigue.", style = ArvoBold.copy(fontSize = 13.sp), color = ColoresTF.Blanco)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Fila(tipo: TipoLuchador, esTuyo: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .fondoFranja()
            .then(if (esTuyo) Modifier.border(3.dp, ColoresTF.Amarillo, CuadrilateroIrregular.Franja) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icono(tipo, 52.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TituloGrande(tipo.clave, 24)
                if (esTuyo) {
                    Text(
                        "TU TIPO", style = ArvoBold.copy(fontSize = 10.sp), color = ColoresTF.AzulNoche,
                        modifier = Modifier.background(ColoresTF.Amarillo, CuadrilateroIrregular.Etiqueta).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(tipo.estilo, style = TextStyle(fontFamily = Arvo, fontSize = 13.sp), color = ColoresTF.Blanco)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Enfrentamiento("Le gana a", tipo.leGanaA, siNadie = "Todos")
                Enfrentamiento("Pierde con", tipo.pierdeContra, siNadie = "Nadie")
            }
        }
    }
}

@Composable
private fun Enfrentamiento(titulo: String, tipo: TipoLuchador?, siNadie: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.85f))
        if (tipo != null) {
            Image(painterResource(tipo.icono), tipo.clave, Modifier.size(24.dp))
        } else {
            Text(siNadie, style = ArvoBold.copy(fontSize = 12.sp), color = ColoresTF.Amarillo, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun Icono(tipo: TipoLuchador, tamano: Dp) {
    Box(Modifier.size(tamano)) { Image(painterResource(tipo.icono), null, Modifier.size(tamano)) }
}

@Preview(heightDp = 1100)
@Composable
private fun TiposLuchadorPreview() = TiempoFueraTheme { TiposLuchadorScreen(TipoLuchador.PAPEL) {} }
