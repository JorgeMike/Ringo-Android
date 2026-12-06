package com.rudoestudio.tiempofuera.core.notificaciones

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.SesionesMision
import com.rudoestudio.tiempofuera.domain.servicios.AlcanceApp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Pausar o reanudar la misión con reloj desde su notificación fija, sin abrir la app. En iOS: los
 * botones de la Live Activity (iOS 1.2). La notificación se actualiza sola al cambiar la sesión.
 */
@AndroidEntryPoint
class ReceptorAccionMision : BroadcastReceiver() {
    @Inject lateinit var sesiones: SesionesMision

    @Inject lateinit var misiones: MisionRepository

    @Inject @AlcanceApp lateinit var alcance: CoroutineScope

    override fun onReceive(contexto: Context, intent: Intent) {
        val misionId = intent.getIntExtra(EXTRA_MISION, -1).takeIf { it >= 0 } ?: return
        val accion = intent.action ?: return
        val pendiente = goAsync()
        alcance.launch {
            try {
                val mision = misiones.obtenerPorId(misionId) ?: return@launch
                when (accion) {
                    ACCION_PAUSAR -> sesiones.pausar(mision)
                    ACCION_REANUDAR -> sesiones.reanudar(mision)
                }
            } catch (e: Exception) {
                AppLogger.error(e, "ReceptorAccionMision")
            } finally {
                pendiente.finish()
            }
        }
    }

    companion object {
        const val ACCION_PAUSAR = "com.rudoestudio.tiempofuera.mision.PAUSAR"
        const val ACCION_REANUDAR = "com.rudoestudio.tiempofuera.mision.REANUDAR"
        private const val EXTRA_MISION = "misionId"

        fun intent(contexto: Context, accion: String, misionId: Int): PendingIntent = PendingIntent.getBroadcast(
            contexto,
            accion.hashCode(),
            Intent(contexto, ReceptorAccionMision::class.java).setAction(accion).putExtra(EXTRA_MISION, misionId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
