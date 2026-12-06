package com.rudoestudio.tiempofuera.features.misiones

import androidx.annotation.DrawableRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ParalelogramoShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import kotlinx.coroutines.flow.combine
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMisionPorIdUseCase
import com.rudoestudio.tiempofuera.domain.misiones.RelojMision
import com.rudoestudio.tiempofuera.domain.misiones.SesionTiempo
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import javax.inject.Inject

/** La misión en curso con su sesión, para el aviso de arriba. */
data class MisionEnCurso(val mision: Mision, val sesion: SesionTiempo, @DrawableRes val luchador: Int)

@HiltViewModel
class BannerSesionViewModel @Inject constructor(
    sesiones: SesionesMision,
    perfiles: UserProfileRepository,
    private val obtenerMision: ObtenerMisionPorIdUseCase,
) : ViewModel() {
    val enCurso: StateFlow<MisionEnCurso?> = combine(sesiones.sesion, perfiles.perfil) { s, perfil ->
        s?.let {
            obtenerMision(it.misionId)?.let { m ->
                val l = perfil.luchadorSeleccionado
                MisionEnCurso(m, it, AssetsIos.imagen(l.imagen) ?: AssetsIos.imagen(l.nombre) ?: R.drawable.ringo)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/**
 * Franja arriba de las tabs mientras corre una misión de tiempo o meditación (M5.4, iOS 1.2):
 * el luchador trotando, el estado en una etiqueta inclinada, el reloj en badges como en la
 * misión y un toque para volver. En iOS: `SesionMisionBannerView`.
 */
@Composable
fun BannerSesionMision(alAbrir: (Mision) -> Unit, visible: Boolean, viewModel: BannerSesionViewModel = hiltViewModel()) {
    val enCurso by viewModel.enCurso.collectAsStateWithLifecycle()
    val ultimo = recordarUltimo(enCurso)
    AnimatedVisibility(
        visible && enCurso != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
    ) {
        ultimo?.let { BannerContenido(it, alAbrir) }
    }
}

private enum class FaseBanner(val texto: String, val color: Color) {
    CORRIENDO("EN CURSO", ColoresTF.Verde),
    EN_PAUSA("EN PAUSA", ColoresTF.Amarillo),
    COMPLETADA("¡RECLAMA TU PREMIO!", ColoresTF.Amarillo),
}

@Composable
private fun BannerContenido(enCurso: MisionEnCurso, alAbrir: (Mision) -> Unit) {
    var ahora by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(enCurso.sesion) {
        while (true) {
            ahora = Instant.now()
            delay(1_000)
        }
    }
    val (mision, sesion) = enCurso
    val fase = when {
        RelojMision.seAcabo(mision, sesion, ahora) -> FaseBanner.COMPLETADA
        RelojMision.corriendo(mision, sesion, ahora) -> FaseBanner.CORRIENDO
        else -> FaseBanner.EN_PAUSA
    }
    val reloj = RelojMision.formato(RelojMision.segundosEnPantalla(mision, sesion, ahora))
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()

    Row(
        Modifier
            .fillMaxWidth()
            .background(ColoresTF.AzulTienda)
            .drawBehind { drawRect(ColoresTF.AzulNoche, Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx())) }
            .clickable(interaccion, indication = null) { alAbrir(mision) }
            .graphicsLayer { alpha = if (presionado) 0.85f else 1f }
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Volver a ${mision.titulo}, ${RelojMision.textoEstado(mision, sesion, ahora)}"
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Más alto que la franja: asoma por arriba sin agrandar el banner.
        Box(Modifier.size(52.dp, 40.dp), contentAlignment = Alignment.BottomCenter) {
            LuchadorTrotando(enCurso.luchador, fase == FaseBanner.CORRIENDO, altura = 56.dp, modifier = Modifier.wrapContentSize(unbounded = true))
        }
        EtiquetaFase(fase)
        Box(Modifier.weight(1f))
        // Al terminar, la etiqueta ya pide reclamar: el reloj sobra.
        if (fase != FaseBanner.COMPLETADA) RelojMini(reloj, Modifier.alpha(if (fase == FaseBanner.EN_PAUSA) 0.6f else 1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = ColoresTF.Blanco)
    }
}

@Composable
private fun EtiquetaFase(fase: FaseBanner) {
    Box(Modifier.rotate(-3f)) {
        Box(Modifier.matchParentSize().offset(3.dp, 3.dp).background(Color.Black, ParalelogramoShape(8.dp)))
        Box(Modifier.matchParentSize().background(fase.color, ParalelogramoShape(8.dp)))
        TextoContorno(fase.texto, pirata(20), ColoresTF.Blanco, Color.Black, 1.dp, Modifier.padding(horizontal = 14.dp), maxLineas = 1)
    }
}

/** `TemporizadorBadges` a la medida del banner. En iOS: `RelojMini`. */
@Composable
private fun RelojMini(texto: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-2).dp), verticalAlignment = Alignment.CenterVertically) {
        texto.forEach { c ->
            Box(
                Modifier
                    .size(if (c.isDigit()) 22.dp else 8.dp, 34.dp)
                    .then(if (c.isDigit()) Modifier.background(Color.Black, ParalelogramoShape(4.dp)) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(c.toString(), style = pirata(22), color = ColoresTF.Blanco)
            }
        }
    }
}
