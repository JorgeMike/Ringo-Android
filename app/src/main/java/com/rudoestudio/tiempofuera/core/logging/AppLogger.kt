package com.rudoestudio.tiempofuera.core.logging

import android.util.Log
import com.rudoestudio.tiempofuera.BuildConfig

/**
 * Equivalente a `AppLogger.shared` de iOS. Sale en logcat con la etiqueta `TiempoFuera`
 * (`adb logcat -s TiempoFuera`). Cuando haya reporte de errores (Crashlytics u otro),
 * se conecta aquí y el resto de la app no cambia.
 */
object AppLogger {
    private const val ETIQUETA = "TiempoFuera"

    /** Solo en debug: en release y beta el detalle fino no se escribe en logcat. */
    fun debug(mensaje: String) {
        if (BuildConfig.DEBUG) Log.d(ETIQUETA, mensaje)
    }

    fun info(mensaje: String) {
        Log.i(ETIQUETA, mensaje)
    }

    fun warning(mensaje: String) {
        Log.w(ETIQUETA, mensaje)
    }

    fun error(error: Throwable, contexto: String) {
        Log.e(ETIQUETA, "[$contexto] ${error.message}", error)
    }
}
