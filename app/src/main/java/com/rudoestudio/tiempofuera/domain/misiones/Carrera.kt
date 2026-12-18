package com.rudoestudio.tiempofuera.domain.misiones

import kotlinx.coroutines.flow.Flow
import java.time.LocalTime
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Una lectura del GPS. [tiempoMs] va en el reloj monótono del teléfono (en Android,
 * `elapsedRealtime`), no en la hora del día: así no lo mueve un cambio de hora.
 */
data class PuntoGps(
    val latitud: Double,
    val longitud: Double,
    /** Radio de error en metros; negativo si el GPS no lo sabe. */
    val precisionMetros: Double,
    val tiempoMs: Long,
)

/**
 * Lo que lleva medido una carrera: distancia, velocidad y los puntos de la ruta. Inmutable:
 * [incorporar] regresa uno nuevo. Filtra lecturas imprecisas, viejas o imposibles (más de
 * 8 m/s: ir en coche no cuenta) y solo suma cuando te moviste más que el error del GPS.
 * En iOS: `CarreraViewModel.incorporar(ubicaciones:)`.
 */
data class RecorridoCarrera(
    val distanciaMetros: Double = 0.0,
    /** Mediana de las últimas 5 velocidades, en km/h. Para mostrar usa [velocidadKmh]. */
    val velocidadMedidaKmh: Double = 0.0,
    /** Los puntos que cuentan, para dibujar la ruta. */
    val ruta: List<PuntoGps> = emptyList(),
    private val ultimaRecibida: PuntoGps? = null,
    private val ultimoMovimientoMs: Long? = null,
    private val velocidadesRecientes: List<Double> = emptyList(),
) {
    /** La velocidad de ahora: 0 si llevas más de 5 s sin moverte. */
    fun velocidadKmh(ahoraMs: Long): Double {
        val ultimo = ultimoMovimientoMs ?: return velocidadMedidaKmh
        return if (ahoraMs - ultimo > SIN_MOVIMIENTO_MS) 0.0 else velocidadMedidaKmh
    }

    fun incorporar(nuevos: List<PuntoGps>, ahoraMs: Long): RecorridoCarrera {
        var r = this
        for (punto in nuevos.sortedBy { it.tiempoMs }) r = r.incorporar(punto, ahoraMs)
        return r
    }

    private fun incorporar(punto: PuntoGps, ahoraMs: Long): RecorridoCarrera {
        val edadMs = ahoraMs - punto.tiempoMs
        if (punto.precisionMetros < 0 || punto.precisionMetros > PRECISION_MAXIMA) return this
        if (edadMs < -2_000 || edadMs > 10_000) return this

        // Un salto imposible desde la última lectura buena se ignora (y no la reemplaza).
        if (ultimaRecibida != null) {
            val intervalo = (punto.tiempoMs - ultimaRecibida.tiempoMs) / 1000.0
            if (intervalo <= 0) return this
            val desplazamiento = distanciaEntre(ultimaRecibida, punto)
            val margen = maxOf(5.0, ultimaRecibida.precisionMetros + punto.precisionMetros)
            if (desplazamiento > VELOCIDAD_MAXIMA * intervalo + margen) return this
        }

        val ancla = ruta.lastOrNull() ?: return copy(ultimaRecibida = punto, ruta = listOf(punto))
        val conRecibida = copy(ultimaRecibida = punto)

        val desdeAncla = distanciaEntre(ancla, punto)
        val umbral = (ancla.precisionMetros + punto.precisionMetros).coerceIn(3.0, 15.0)
        if (desdeAncla < umbral) return conRecibida
        val intervalo = (punto.tiempoMs - ancla.tiempoMs) / 1000.0
        if (intervalo <= 0) return conRecibida
        val velocidad = desdeAncla / intervalo
        if (velocidad > VELOCIDAD_MAXIMA) return conRecibida

        val recientes = (velocidadesRecientes + velocidad).takeLast(5)
        return conRecibida.copy(
            distanciaMetros = distanciaMetros + desdeAncla,
            ruta = ruta + punto,
            ultimoMovimientoMs = punto.tiempoMs,
            velocidadesRecientes = recientes,
            velocidadMedidaKmh = recientes.sorted()[recientes.size / 2] * 3.6,
        )
    }

    companion object {
        /** Lecturas con más error que esto (en metros) no se usan. */
        const val PRECISION_MAXIMA = 15.0

        /** 8 m/s ≈ 29 km/h: más rápido ya no es correr. */
        const val VELOCIDAD_MAXIMA = 8.0

        private const val SIN_MOVIMIENTO_MS = 5_000L

        /** Distancia sobre la Tierra (haversine), en metros. */
        fun distanciaEntre(a: PuntoGps, b: PuntoGps): Double {
            val lat1 = Math.toRadians(a.latitud)
            val lat2 = Math.toRadians(b.latitud)
            val dLat = lat2 - lat1
            val dLon = Math.toRadians(b.longitud - a.longitud)
            val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
            return 2 * RADIO_TIERRA * asin(sqrt(h.coerceAtMost(1.0)))
        }

        private const val RADIO_TIERRA = 6_371_008.8
    }
}

/** Cuentas de la carrera que no dependen del GPS. En iOS: partes de `CarreraViewModel`. */
object CuentasCarrera {
    /** Sin dato de peso (Android no lee Salud), como iOS cuando HealthKit no lo tiene. */
    const val PESO_KG = 70.0

    fun distanciaObjetivo(mision: Mision) = maxOf(mision.configuracion.distanciaObjetivoMetros ?: 1_000.0, 1.0)

    fun calorias(distanciaMetros: Double, pesoKg: Double = PESO_KG) = distanciaMetros / 1_000 * pesoKg * 1.036

    fun velocidadPromedioKmh(distanciaMetros: Double, segundos: Long) =
        if (segundos <= 0) 0.0 else distanciaMetros / segundos * 3.6

    /** "Carrera matutina", "vespertina" o "nocturna" según la hora de inicio. */
    fun tituloActividad(hora: LocalTime) = when (hora.hour) {
        in 5..11 -> "Carrera matutina"
        in 12..18 -> "Carrera vespertina"
        else -> "Carrera nocturna"
    }

    /** "00:10:42". */
    fun formatoTiempo(segundos: Long): String {
        val s = segundos.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3_600, (s / 60) % 60, s % 60)
    }
}

/**
 * El GPS del teléfono para la carrera. En iOS: `CLLocationManager` + `CLGeocoder` dentro de
 * `CarreraViewModel`. La implementación de Android mantiene viva la medición con la pantalla
 * bloqueada mientras alguien escucha [puntos].
 */
interface RastreadorCarrera {
    /** ¿El teléfono tiene GPS? Algunas tablets no, y sin él no se puede medir la carrera. */
    fun tieneGps(): Boolean

    /** ¿El teléfono tiene la ubicación prendida? */
    fun ubicacionActivada(): Boolean

    /** Las lecturas del GPS mientras se escuche; al dejar de escuchar se apaga. */
    fun puntos(): Flow<List<PuntoGps>>

    /** El reloj de [PuntoGps.tiempoMs]. */
    fun ahoraMs(): Long

    /** "Colonia, Ciudad" del punto; `null` sin internet o si el teléfono no sabe. */
    suspend fun lugar(punto: PuntoGps): String?
}
