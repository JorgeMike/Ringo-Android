package com.rudoestudio.tiempofuera.servicios.bloqueo

import android.content.Context
import com.rudoestudio.tiempofuera.domain.bloqueo.InfoApp
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/**
 * Cuándo se instaló o actualizó la app (`lastUpdateTime`). Sirve para no gastar la
 * recuperación de la semana cuando una actualización apaga la protección (M3.12).
 */
class InfoAppAndroid @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : InfoApp {
    override fun ultimaActualizacion(): Instant? = runCatching {
        Instant.ofEpochMilli(contexto.packageManager.getPackageInfo(contexto.packageName, 0).lastUpdateTime)
    }.getOrNull()
}
