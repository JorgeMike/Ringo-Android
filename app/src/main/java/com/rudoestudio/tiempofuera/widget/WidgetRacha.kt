package com.rudoestudio.tiempofuera.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.rudoestudio.tiempofuera.MainActivity
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.perfil.EstadoWidgetRacha
import com.rudoestudio.tiempofuera.domain.perfil.ObtenerEstadoWidgetRachaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Los widgets de la pantalla de inicio (M13.2, con el estilo nuevo de M15.17). Al tocarlos
 * abren la app. Cada uno es una imagen que pinta [PintorWidget] al tamaño real del widget
 * (`SizeMode.Exact`): Glance no deja usar Pirata One ni Arvo. En iOS: `Ringo_Widget.swift`.
 */
abstract class WidgetTiempoFuera : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    /** Pinta el widget; `estado` es `null` sin perfil (onboarding sin terminar). */
    protected abstract fun pintar(pintor: PintorWidget, estado: EstadoWidgetRacha?, @DrawableRes sprite: Int, anchoPx: Int, altoPx: Int): Bitmap

    protected abstract fun descripcion(estado: EstadoWidgetRacha?): String

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entrada = EntryPointAccessors.fromApplication(context, PuntoEntradaWidget::class.java)
        val estado = runCatching { entrada.estadoRacha()() }.onFailure { AppLogger.error(it, "WidgetTiempoFuera") }.getOrNull()
        val sprite = estado?.let { AssetsIos.imagen(it.luchadorImagen) ?: AssetsIos.imagen(it.luchadorNombre) } ?: R.drawable.ringo
        val pintor = PintorWidget(context)
        val densidad = context.resources.displayMetrics.density
        provideContent {
            val tamano = LocalSize.current
            // Hasta ~1200 px por lado: RemoteViews tiene tope de memoria para las imágenes.
            val escala = minOf(densidad, 1200f / maxOf(tamano.width.value, tamano.height.value, 1f))
            val imagen = pintar(pintor, estado, sprite, (tamano.width.value * escala).toInt(), (tamano.height.value * escala).toInt())
            Image(
                ImageProvider(imagen),
                descripcion(estado),
                GlanceModifier.fillMaxSize().cornerRadius(20.dp).clickable(actionStartActivity<MainActivity>()),
                contentScale = ContentScale.FillBounds,
            )
        }
    }
}

/** "Tu luchador": tu luchador y los días de tu racha. En iOS: `Ringo_Widget`. */
class WidgetRacha : WidgetTiempoFuera() {
    override fun pintar(pintor: PintorWidget, estado: EstadoWidgetRacha?, sprite: Int, anchoPx: Int, altoPx: Int) =
        pintor.luchador(estado, sprite, anchoPx, altoPx)

    override fun descripcion(estado: EstadoWidgetRacha?) = estado?.descripcion ?: SIN_DATOS
}

/** "Tu semana": tu racha y los días que la activaste. En iOS: `SemanaRachaWidget`. */
class WidgetSemana : WidgetTiempoFuera() {
    override fun pintar(pintor: PintorWidget, estado: EstadoWidgetRacha?, sprite: Int, anchoPx: Int, altoPx: Int) =
        pintor.semana(estado, sprite, anchoPx, altoPx)

    override fun descripcion(estado: EstadoWidgetRacha?) = estado?.descripcionSemana ?: SIN_DATOS
}

private const val SIN_DATOS = "Abre Tiempo Fuera para empezar tu racha"

class ReceptorWidgetRacha : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetRacha()
}

class ReceptorWidgetSemana : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetSemana()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PuntoEntradaWidget {
    fun estadoRacha(): ObtenerEstadoWidgetRachaUseCase
}

/**
 * Vuelve a dibujar los widgets cuando cambia lo que muestran. Con la app abierta lo hace al
 * cambiar el perfil (racha, luchador); con la app cerrada, `FinDeDiaWorker`
 * cada hora (así cambia también al empezar un día nuevo).
 */
@Singleton
class ActualizadorWidgetRacha @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val perfiles: UserProfileRepository,
    @AlcanceApp private val alcance: CoroutineScope,
) {
    @OptIn(FlowPreview::class)
    fun iniciar() {
        alcance.launch {
            perfiles.perfil
                .map { listOf(it.diasRacha, it.lastActivityDate, it.luchadorSeleccionado.imagen) }
                .distinctUntilChanged()
                .debounce(1_000)
                .collect { actualizar() }
        }
    }

    suspend fun actualizar() {
        runCatching {
            WidgetRacha().updateAll(contexto)
            WidgetSemana().updateAll(contexto)
        }.onFailure { AppLogger.error(it, "ActualizadorWidgetRacha") }
    }
}
