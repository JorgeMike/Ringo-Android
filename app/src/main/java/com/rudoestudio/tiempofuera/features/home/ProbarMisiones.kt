package com.rudoestudio.tiempofuera.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_ANDROID
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision

/**
 * Herramienta de desarrollo: todas las misiones del catálogo (iOS + solo Android), agrupadas
 * por tipo, para abrir cualquiera sin esperar a que salga en el sorteo del día. Solo en debug.
 */
@Composable
internal fun ProbarMisiones(alAbrirMision: (Mision) -> Unit) {
    val porTipo = remember {
        (CATALOGO_MISIONES_DIARIAS + CATALOGO_MISIONES_LIGA + CATALOGO_MISIONES_ANDROID)
            .groupBy { it.tipoMision }
            .toSortedMap(compareBy { it?.ordinal ?: Int.MAX_VALUE })
    }
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Probar misiones (${porTipo.values.sumOf { it.size }})",
            fontFamily = Arvo, fontSize = 12.sp, color = ColoresTF.Blanco.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        porTipo.forEach { (tipo, misiones) ->
            val clave = tipo?.clave ?: "sin-tipo"
            val expandido = abierto == clave
            Fila(
                texto = "${if (expandido) "▾" else "▸"} ${nombre(tipo)} (${misiones.size})",
                negritas = true,
                fondo = ColoresTF.AzulNoche.copy(alpha = 0.6f),
                alTocar = { abierto = if (expandido) null else clave },
            )
            if (expandido) {
                misiones.sortedBy { it.id }.forEach { m ->
                    val liga = m.ligaId?.let { " · liga $it" }.orEmpty()
                    Fila(
                        texto = "${m.id}$liga · ${m.titulo}",
                        negritas = false,
                        fondo = ColoresTF.Blanco.copy(alpha = 0.12f),
                        alTocar = { alAbrirMision(m) },
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
        }
    }
}

private fun nombre(tipo: TipoMision?) = when (tipo) {
    null -> "Sin tipo"
    TipoMision.OPERACIONES -> "${tipo.titulo} (solo Android)"
    TipoMision.LECTURAS -> "${tipo.titulo} (deprecada en iOS)"
    else -> tipo.titulo
}

@Composable
private fun Fila(texto: String, negritas: Boolean, fondo: androidx.compose.ui.graphics.Color, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(fondo, RoundedCornerShape(8.dp))
            .clickable(onClick = alTocar)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(texto, fontFamily = Arvo, fontSize = 13.sp, fontWeight = if (negritas) FontWeight.Bold else FontWeight.Normal, color = ColoresTF.Blanco)
    }
}
