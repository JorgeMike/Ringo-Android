package com.rudoestudio.tiempofuera.core.notificaciones

import com.rudoestudio.tiempofuera.widget.PintorWidget
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import android.widget.RemoteViews
import android.view.View
import android.os.SystemClock
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.AvisoMision
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.RelojMision
import com.rudoestudio.tiempofuera.domain.misiones.SesionMisionRepository
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/**
 * La misión en curso fuera de la app (M13.1): una notificación fija con tu luchador en su
 * anillo, la etiqueta de estado y el reloj (estilo de M15.17), que se ve en la barra y en la
 * pantalla de bloqueo. Al tocarla regresa a la misión. En iOS:
 * `LiveActivityService` + `TiempoLiveActivity`.
 *
 * No la llama nadie: sigue a la sesión guardada, así que empezar, pausar, reanudar, rendirse
 * o terminar la actualizan solos, y al reabrir la app (o tras reiniciar el teléfono, cuando
 * WorkManager la despierta) regresa si la misión sigue corriendo.
 */
@Singleton
class NotificacionMisionEnCurso @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val sesiones: SesionMisionRepository,
    private val misiones: MisionRepository,
    private val perfiles: UserProfileRepository,
    private val reloj: Clock,
    @AlcanceApp private val alcance: CoroutineScope,
) {
    private var iniciada = false

    fun iniciar() {
        if (iniciada) return
        iniciada = true
        alcance.launch {
            sesiones.sesion.collectLatest { sesion ->
                val mision = sesion?.let { runCatching { misiones.obtenerPorId(it.misionId) }.getOrNull() }
                if (sesion == null || mision == null) {
                    quitar()
                    return@collectLatest
                }
                val luchador = runCatching { perfiles.obtenerPerfil().luchadorSeleccionado }.getOrNull()
                val sprite = luchador?.let { AssetsIos.imagen(it.imagen) ?: AssetsIos.imagen(it.nombre) } ?: R.drawable.ringo
                // Se vuelve a pintar cada rato para que el anillo avance (Android no lo anima solo,
                // como la Live Activity); el reloj sí lo cuenta Android.
                while (true) {
                    val aviso = RelojMision.aviso(mision, sesion, reloj.instant())
                    if (aviso == null) {
                        // Al acabarse el tiempo fijo se quita sola; avisa la de "¡Sesión completada!".
                        quitar()
                        return@collectLatest
                    }
                    mostrar(aviso, sprite, pausada = sesion.pausada, conPausa = mision.tipoMision in CON_PAUSA)
                    if (sesion.pausada) return@collectLatest
                    val hastaFin = aviso.cuentaRegresivaHasta?.let { Duration.between(reloj.instant(), it).toMillis().coerceAtLeast(0) }
                    delay(minOf(REPINTAR_MS, hastaFin ?: REPINTAR_MS))
                }
            }
        }
    }

    @SuppressLint("MissingPermission") // lo revisa puedePublicar
    private fun mostrar(aviso: AvisoMision, @DrawableRes sprite: Int, pausada: Boolean, conPausa: Boolean) {
        if (!NotificationServiceAndroid.puedePublicar(contexto)) return
        val vista = vista(aviso, sprite, R.layout.notificacion_mision_chica)
        val vistaGrande = vista(aviso, sprite, R.layout.notificacion_mision)
        val constructor = NotificationCompat.Builder(contexto, NotificationServiceAndroid.idCanal(CanalNotificacion.MISION))
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(ColoresTF.Amarillo.toArgb())
            .setContentTitle(aviso.titulo)
            .setContentText(aviso.texto)
            // La escena de la Live Activity (M15.17); título y texto quedan para TalkBack y relojes.
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(vista)
            .setCustomBigContentView(vistaGrande)
            .setContentIntent(NotificationServiceAndroid.alTocar(contexto, ID, "ringo://id-mision/${aviso.misionId}"))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        // Pausar o reanudar sin abrir la app (en iOS, desde la Live Activity).
        if (conPausa) {
            constructor.addAction(
                R.drawable.ic_notificacion,
                if (pausada) "Reanudar" else "Pausar",
                ReceptorAccionMision.intent(
                    contexto,
                    if (pausada) ReceptorAccionMision.ACCION_REANUDAR else ReceptorAccionMision.ACCION_PAUSAR,
                    aviso.misionId,
                ),
            )
        }
        when {
            aviso.cuentaRegresivaHasta != null -> constructor
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(aviso.cuentaRegresivaHasta.toEpochMilli())
                .setTimeoutAfter(Duration.between(reloj.instant(), aviso.cuentaRegresivaHasta).toMillis().coerceAtLeast(1))
            aviso.cuentaDesde != null -> constructor
                .setUsesChronometer(true)
                .setWhen(aviso.cuentaDesde.toEpochMilli())
            else -> constructor.setShowWhen(false)
        }
        try {
            NotificationManagerCompat.from(contexto).notify(ID, 0, constructor.build())
        } catch (e: SecurityException) {
            AppLogger.error(e, "NotificacionMisionEnCurso")
        }
    }

    /** El luchador en su anillo, la etiqueta de estado, el título y el reloj. En iOS: `PantallaBloqueo` de `TiempoLiveActivity`. */
    private fun vista(aviso: AvisoMision, @DrawableRes sprite: Int, @LayoutRes layout: Int): RemoteViews {
        val pintor = PintorWidget(contexto)
        val densidad = contexto.resources.displayMetrics.density
        val fondoEtiqueta = if (aviso.estado == AvisoMision.Estado.EN_PAUSA) PintorWidget.COLOR_BLANCO else PintorWidget.COLOR_AMARILLO
        return RemoteViews(contexto.packageName, layout).apply {
            setImageViewBitmap(R.id.anillo, pintor.anilloLuchador(sprite, aviso.progreso, 64f, densidad))
            setImageViewBitmap(R.id.etiqueta, pintor.etiqueta(aviso.estado.texto, fondoEtiqueta, densidad))
            setContentDescription(R.id.etiqueta, aviso.estado.texto)
            setTextViewText(R.id.titulo, aviso.titulo)
            val ahora = reloj.instant()
            when {
                aviso.cuentaRegresivaHasta != null -> {
                    val falta = Duration.between(ahora, aviso.cuentaRegresivaHasta).toMillis()
                    setChronometer(R.id.reloj, SystemClock.elapsedRealtime() + falta, null, true)
                    setChronometerCountDown(R.id.reloj, true)
                }
                aviso.cuentaDesde != null -> {
                    val lleva = Duration.between(aviso.cuentaDesde, ahora).toMillis()
                    setChronometer(R.id.reloj, SystemClock.elapsedRealtime() - lleva, null, true)
                }
                else -> {
                    setViewVisibility(R.id.reloj, View.GONE)
                    setViewVisibility(R.id.relojPausa, View.VISIBLE)
                    setTextViewText(R.id.relojPausa, aviso.relojEnPausa.orEmpty())
                }
            }
        }
    }

    private fun quitar() = NotificationManagerCompat.from(contexto).cancel(ID, 0)

    private companion object {
        const val ID = "mision.enCurso"

        /** Cada cuánto se vuelve a pintar el anillo. */
        const val REPINTAR_MS = 30_000L

        /** Las misiones con reloj que se pueden pausar. */
        val CON_PAUSA = setOf(TipoMision.TIEMPO, TipoMision.MEDITACION)
    }
}
