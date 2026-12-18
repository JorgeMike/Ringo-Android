package com.rudoestudio.tiempofuera.data.carrera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.misiones.PuntoGps
import com.rudoestudio.tiempofuera.domain.misiones.RastreadorCarrera
import com.rudoestudio.tiempofuera.servicios.carrera.ServicioCarrera
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.asExecutor
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * El GPS del sistema (`LocationManager`, sin Google Play Services) y el `Geocoder` que trae
 * Android. Mientras se escucha corre [ServicioCarrera], que mantiene la medición con la
 * pantalla bloqueada. Quien llame a [puntos] ya pidió el permiso de ubicación.
 */
@Singleton
class RastreadorCarreraAndroid @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : RastreadorCarrera {
    private val gestor = contexto.getSystemService(LocationManager::class.java)

    override fun tieneGps() = LocationManagerCompat.hasProvider(gestor, LocationManager.GPS_PROVIDER)

    override fun ubicacionActivada() = LocationManagerCompat.isLocationEnabled(gestor)

    private fun tienePermisoPreciso() =
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun ahoraMs() = SystemClock.elapsedRealtime()

    @SuppressLint("MissingPermission")
    override fun puntos(): Flow<List<PuntoGps>> = callbackFlow {
        val oyente = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(listOf(location.aPunto()))
            }

            override fun onLocationChanged(locations: MutableList<Location>) {
                trySend(locations.map { it.aPunto() })
            }

            // Sin estos, Android 10 truena al apagar o prender el GPS a media carrera.
            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit

            @Deprecated("Solo para Android 10")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
        }
        // Si arrancara el servicio y lo detuviera antes de que muestre su notificación, Android
        // tumbaría la app. Por eso: primero se revisa el GPS y el permiso, luego se registra el
        // GPS y solo al final se arranca el servicio.
        if (!tieneGps() || !tienePermisoPreciso()) {
            close(IllegalStateException("Sin GPS o sin permiso de ubicación precisa"))
            return@callbackFlow
        }
        try {
            // Cada segundo y sin distancia mínima, como iOS (`kCLDistanceFilterNone`).
            gestor.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, oyente, Looper.getMainLooper())
        } catch (e: Exception) {
            AppLogger.error(e, "RastreadorCarrera")
            close(e)
            return@callbackFlow
        }
        val servicio = Intent(contexto, ServicioCarrera::class.java)
        val conServicio = try {
            ContextCompat.startForegroundService(contexto, servicio)
            true
        } catch (e: Exception) {
            // Android no lo dejó arrancar (p. ej. la app ya no está al frente): mide con la app abierta.
            AppLogger.error(e, "RastreadorCarrera")
            false
        }
        awaitClose {
            gestor.removeUpdates(oyente)
            if (conServicio) contexto.stopService(servicio)
        }
    }

    override suspend fun lugar(punto: PuntoGps): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(contexto, Locale.forLanguageTag("es-MX"))
        val direccion = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<Address?> { cont ->
                    geocoder.getFromLocation(punto.latitud, punto.longitud, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(direcciones: MutableList<Address>) = cont.resume(direcciones.firstOrNull())
                        override fun onError(mensaje: String?) = cont.resume(null)
                    })
                }
            } else {
                // La llamada vieja bloquea y no se puede interrumpir: corre aparte para que quien
                // espera (con su límite de tiempo) se pueda ir sin esperar a que termine.
                suspendCancellableCoroutine<Address?> { cont ->
                    Dispatchers.IO.asExecutor().execute {
                        val primera = runCatching {
                            @Suppress("DEPRECATION")
                            geocoder.getFromLocation(punto.latitud, punto.longitud, 1)?.firstOrNull()
                        }.onFailure { AppLogger.error(it, "RastreadorCarrera") }.getOrNull()
                        cont.resume(primera)
                    }
                }
            }
        } catch (e: Exception) {
            AppLogger.error(e, "RastreadorCarrera")
            null
        }
        // Como iOS: colonia (`subLocality`) y ciudad (`locality`).
        return listOfNotNull(direccion?.subLocality, direccion?.locality ?: direccion?.subAdminArea)
            .distinct().joinToString(", ").ifEmpty { null }
    }

    private fun Location.aPunto() = PuntoGps(
        latitud = latitude,
        longitud = longitude,
        precisionMetros = if (hasAccuracy()) accuracy.toDouble() else -1.0,
        tiempoMs = elapsedRealtimeNanos / 1_000_000,
    )
}
