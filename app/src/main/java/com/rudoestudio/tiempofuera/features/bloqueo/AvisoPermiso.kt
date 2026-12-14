package com.rudoestudio.tiempofuera.features.bloqueo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno

/** La pantalla de los avisos destacados que pide Google Play: un permiso por aviso, con "acepto" explícito. */
@Composable
internal fun AvisoPermiso(
    titulo: String,
    introduccion: String,
    secciones: List<Pair<String, String>>,
    alAceptar: () -> Unit,
    alRechazar: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(ColoresTF.Azul)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextoContorno(titulo, MaterialTheme.typography.displayMedium, ColoresTF.Amarillo, ColoresTF.AzulNoche, 3.dp)
        Text(
            introduccion,
            style = MaterialTheme.typography.titleMedium,
            color = ColoresTF.Blanco,
            textAlign = TextAlign.Center,
        )
        secciones.forEach { (encabezado, texto) -> Seccion(encabezado, texto) }
        BotonL(ColoresTF.Amarillo, "ACEPTO, ACTIVAR", alTocar = alAceptar, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = alRechazar) {
            Text("Ahora no", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco)
        }
    }
}

@Composable
private fun Seccion(titulo: String, texto: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleLarge, color = ColoresTF.Amarillo)
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = ColoresTF.Blanco)
    }
}
