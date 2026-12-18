package com.rudoestudio.tiempofuera.servicios.carrera

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.core.notificaciones.NotificationServiceAndroid
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion

/**
 * Mantiene el GPS midiendo la carrera (M6.11) con la pantalla bloqueada o en otra app: un
 * servicio en primer plano de tipo ubicación, con su notificación fija. Basta el permiso
 * "mientras se usa la app" porque arranca con la app abierta; no pide ubicación en segundo
 * plano. Lo prende y apaga `RastreadorCarreraAndroid`. En iOS: el modo de fondo `location`.
 */
class ServicioCarrera : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationServiceAndroid.crearCanales(this)
        val notificacion = NotificationCompat.Builder(this, NotificationServiceAndroid.idCanal(CanalNotificacion.MISION))
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(ColoresTF.Rojo.toArgb())
            .setContentTitle("¡A correr!")
            .setContentText("Tu carrera se sigue midiendo aunque bloquees el teléfono.")
            .setContentIntent(NotificationServiceAndroid.alTocar(this, ID_TOQUE, null))
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .build()
        try {
            ServiceCompat.startForeground(this, ID_NOTIFICACION, notificacion, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } catch (e: Exception) {
            // No debería pasar: `RastreadorCarreraAndroid` solo lo arranca con GPS y permiso preciso.
            // Si aun así Android no lo deja, la carrera sigue con la app abierta.
            AppLogger.error(e, "ServicioCarrera")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private companion object {
        const val ID_NOTIFICACION = 6_11
        const val ID_TOQUE = "carrera"
    }
}
