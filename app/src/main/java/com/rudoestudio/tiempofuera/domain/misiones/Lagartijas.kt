package com.rudoestudio.tiempofuera.domain.misiones

import kotlin.math.max

// M6.9, rehecha en M16.9: la misión de lagartijas. El celular va de pie en el piso, recargado
// en la pared, y la cámara de enfrente te ve hacer las lagartijas de frente: cuenta por la altura
// de los hombros sobre las manos. En iOS: `LagartijasViewModel` + `SensorLagartijasCuerpoService`
// + `PoseCuerpo`, con las mismas cifras.

/** Que el celular esté de pie, recargado en la pared. En iOS: `iniciarDeteccionPosicion`. */
object PosicionLagartijas {
    /** De pie y recargado: la gravedad cae casi toda sobre el eje largo (hasta ~35° de inclinación). */
    const val GRAVEDAD_MINIMA_DE_PIE = 0.8f

    /**
     * [gravedadY] en m/s² del sensor de gravedad de Android: +9.8 con el celular derecho (en
     * iOS el signo es al revés). De cabeza no sirve: la cámara queda abajo.
     */
    fun dePie(gravedadY: Float): Boolean = gravedadY / 9.81f >= GRAVEDAD_MINIMA_DE_PIE
}

/** Un punto normalizado (0…1) de la imagen, con el origen arriba a la izquierda. */
data class PuntoPose(val x: Float, val y: Float)

/**
 * Esqueleto sencillo del usuario en un cuadro de la cámara. Los puntos van normalizados (0…1)
 * con el origen arriba a la izquierda, ya en espejo como se ve la cámara frontal. En iOS:
 * `PoseCuerpo`.
 */
data class PoseCuerpo(val puntos: Map<Articulacion, PuntoPose>) {
    enum class Articulacion {
        CABEZA, CUELLO,
        HOMBRO_IZQ, CODO_IZQ, MUNECA_IZQ, CADERA_IZQ, RODILLA_IZQ, TOBILLO_IZQ,
        HOMBRO_DER, CODO_DER, MUNECA_DER, CADERA_DER, RODILLA_DER, TOBILLO_DER,
    }

    /**
     * Altura de los hombros sobre las manos (fracción del alto de la imagen), promediando los
     * lados que tengan hombro y mano. Basta un brazo: la cabeza y las piernas no hacen falta
     * (al agachar la cabeza o con el celular en la pared casi nunca se ven). Si la mano no se
     * ve pero el codo sí, el codo va a media altura del brazo: se toma el doble.
     */
    val alturaHombrosSobreManos: Float?
        get() {
            val alturas = BRAZOS.mapNotNull { (hombro, codo, mano) ->
                val h = puntos[hombro] ?: return@mapNotNull null
                puntos[mano]?.let { return@mapNotNull it.y - h.y }
                puntos[codo]?.let { (it.y - h.y) * 2 }
            }
            return if (alturas.isEmpty()) null else alturas.average().toFloat()
        }

    /** Se ve al menos un brazo completo (hombro y mano, o hombro y codo): con eso se cuenta. */
    val cuerpoVisible: Boolean get() = alturaHombrosSobreManos != null

    companion object {
        private val BRAZOS = listOf(
            Triple(Articulacion.HOMBRO_IZQ, Articulacion.CODO_IZQ, Articulacion.MUNECA_IZQ),
            Triple(Articulacion.HOMBRO_DER, Articulacion.CODO_DER, Articulacion.MUNECA_DER),
        )

        /** Las líneas del esqueleto que se dibujan. */
        val HUESOS: List<Pair<Articulacion, Articulacion>> = listOf(
            Articulacion.CABEZA to Articulacion.CUELLO,
            Articulacion.CUELLO to Articulacion.HOMBRO_IZQ, Articulacion.HOMBRO_IZQ to Articulacion.CODO_IZQ,
            Articulacion.CODO_IZQ to Articulacion.MUNECA_IZQ,
            Articulacion.CUELLO to Articulacion.HOMBRO_DER, Articulacion.HOMBRO_DER to Articulacion.CODO_DER,
            Articulacion.CODO_DER to Articulacion.MUNECA_DER,
            Articulacion.HOMBRO_IZQ to Articulacion.CADERA_IZQ, Articulacion.CADERA_IZQ to Articulacion.RODILLA_IZQ,
            Articulacion.RODILLA_IZQ to Articulacion.TOBILLO_IZQ,
            Articulacion.HOMBRO_DER to Articulacion.CADERA_DER, Articulacion.CADERA_DER to Articulacion.RODILLA_DER,
            Articulacion.RODILLA_DER to Articulacion.TOBILLO_DER,
            Articulacion.CADERA_IZQ to Articulacion.CADERA_DER,
        )
    }
}

/**
 * Cuenta lagartijas por la altura de los hombros, como las apps de ejercicio: con el celular
 * recargado en la pared frente a ti, los hombros bajan hacia las manos (que están en el piso) y
 * vuelven a subir. Todo es relativo a la altura de arriba (brazos estirados), que se va
 * reajustando sola por si te acercas o te alejas del celular. En iOS: `ContadorLagartijas`
 * (aquí con otro nombre para no chocar con la vista del contador).
 */
class ContadorLagartijasCuerpo {
    var alturaArriba = 0f
        private set
    var suavizada: Float? = null
        private set
    var abajo = false
        private set
    private var ultimaRepeticion = Double.NEGATIVE_INFINITY
    private var ultimoCuadro: Double? = null

    /** Procesa un cuadro; regresa `true` cuando se completa una repetición (bajar y volver a subir). */
    fun registrar(pose: PoseCuerpo?, tiempo: Double): Boolean {
        val medida = pose?.alturaHombrosSobreManos
        if (medida == null) {
            // Al bajar, el detector suele perder hombros o manos justo en lo más bajo: si ya venía
            // bajando, eso es haber llegado abajo (al subir y volverse a ver, cuenta).
            val s = suavizada
            if (s != null && alturaArriba >= ALTURA_MINIMA_ARRIBA && s <= alturaArriba * UMBRAL_BAJANDO) abajo = true
            return false
        }
        val altura = suavizada?.let { it * 0.5f + medida * 0.5f } ?: medida
        suavizada = altura
        ultimoCuadro?.let { alturaArriba *= max(1 - OLVIDO_POR_SEGUNDO * (tiempo - it).toFloat(), 0f) }
        ultimoCuadro = tiempo
        alturaArriba = max(alturaArriba, altura)
        if (alturaArriba < ALTURA_MINIMA_ARRIBA) return false

        if (!abajo && altura <= alturaArriba * UMBRAL_ABAJO) {
            abajo = true
        } else if (abajo && altura >= alturaArriba * UMBRAL_ARRIBA && tiempo - ultimaRepeticion >= TIEMPO_ANTIRREBOTE) {
            abajo = false
            ultimaRepeticion = tiempo
            return true
        }
        return false
    }

    companion object {
        /** Por debajo de esta fracción de la altura de arriba, ya bajó lo suficiente. */
        const val UMBRAL_ABAJO = 0.55f
        /** Por encima de esta fracción, ya volvió a subir: cuenta la repetición. */
        const val UMBRAL_ARRIBA = 0.85f
        /** Altura mínima de arriba (fracción del alto de la imagen) para fiarse de la medida. */
        const val ALTURA_MINIMA_ARRIBA = 0.06f
        /** Ya va bajando: si en este punto se pierde la detección (la cara pegada al piso), cuenta como abajo. */
        const val UMBRAL_BAJANDO = 0.75f
        /** Lo que se olvida por segundo de la altura de arriba (para reajustarse si cambias de distancia). */
        const val OLVIDO_POR_SEGUNDO = 0.15f
        const val TIEMPO_ANTIRREBOTE = 0.4
    }
}

/**
 * La sesión de lagartijas: con meta de repeticiones (sin tiempo) o con tiempo fijo (las que
 * salgan). Inmutable: cada evento regresa la sesión nueva. En iOS: el estado de
 * `LagartijasViewModel`.
 */
data class SesionLagartijas(
    val modo: Modo,
    val estado: Estado = Estado.VERIFICANDO_POSICION,
    val repeticiones: Int = 0,
    /** Solo con tiempo: lo que falta, en segundos. */
    val restante: Int? = (modo as? Modo.Duracion)?.segundos,
    /** Con tiempo, cuántas lagartijas hacen una unidad de pago. */
    val repeticionesPorUnidad: Int = 1,
) {
    sealed interface Modo {
        data class Objetivo(val repeticiones: Int) : Modo

        data class Duracion(val segundos: Int) : Modo
    }

    enum class Estado { VERIFICANDO_POSICION, POSICION_INVALIDA, LISTO, EN_PROGRESO, COMPLETADO }

    val enCurso: Boolean get() = estado == Estado.EN_PROGRESO
    val completado: Boolean get() = estado == Estado.COMPLETADO
    val objetivo: Int? get() = (modo as? Modo.Objetivo)?.repeticiones
    val conTiempo: Boolean get() = modo is Modo.Duracion

    /** De 0 a 1: lagartijas hechas de la meta o tiempo corrido. */
    val progreso: Float
        get() = when {
            completado -> 1f
            modo is Modo.Objetivo -> repeticiones / modo.repeticiones.coerceAtLeast(1).toFloat()
            modo is Modo.Duracion -> 1f - (restante ?: modo.segundos) / modo.segundos.coerceAtLeast(1).toFloat()
            else -> 0f
        }.coerceIn(0f, 1f)

    /**
     * Con tiempo, paga cada serie completa de `repeticionesPorUnidad` (como las vueltas); con
     * meta, se paga una vez. En iOS: `unidadesParaRecompensa`.
     */
    val unidadesRecompensa: Int get() = if (conTiempo) repeticiones / repeticionesPorUnidad.coerceAtLeast(1) else 1

    /** Antes de empezar, si el celular está de pie. Ya empezada, no importa. */
    fun posicion(dePie: Boolean): SesionLagartijas =
        if (enCurso || completado) this else copy(estado = if (dePie) Estado.LISTO else Estado.POSICION_INVALIDA)

    fun iniciar(): SesionLagartijas =
        if (estado != Estado.LISTO) this
        else copy(estado = Estado.EN_PROGRESO, repeticiones = 0, restante = (modo as? Modo.Duracion)?.segundos)

    fun repeticion(): SesionLagartijas {
        if (!enCurso) return this
        val nuevas = repeticiones + 1
        val meta = objetivo
        return copy(repeticiones = nuevas, estado = if (meta != null && nuevas >= meta) Estado.COMPLETADO else estado)
    }

    /** Un segundo menos (solo con tiempo); en cero se completa. */
    fun segundo(): SesionLagartijas {
        val falta = restante ?: return this
        if (!enCurso) return this
        val nuevo = (falta - 1).coerceAtLeast(0)
        return copy(restante = nuevo, estado = if (nuevo == 0) Estado.COMPLETADO else estado)
    }

    val mensaje: String?
        get() = when (estado) {
            Estado.VERIFICANDO_POSICION -> "Deja tu celular de pie en el piso, recargado en una pared"
            Estado.POSICION_INVALIDA -> "Recárgalo en la pared para que quede derecho"
            Estado.LISTO -> "Todo listo, ¡dale cuando quieras!"
            Estado.EN_PROGRESO -> if (conTiempo) "¡Haz todas las que puedas antes de que se acabe el tiempo!" else "¡Vamos, tú puedes!"
            Estado.COMPLETADO -> null
        }

    val mensajeCompletado: String
        get() = if (conTiempo) "¡Tiempo! Hiciste $repeticiones repeticiones 💪" else "¡Meta alcanzada! 💪"

    companion object {
        /** Meta de repeticiones si la trae; si no, tiempo fijo. En iOS: el `init` del ViewModel. */
        fun para(mision: Mision): SesionLagartijas {
            val c = mision.configuracion
            val modo = when {
                (c.repeticionesObjetivo ?: 0) > 0 -> Modo.Objetivo(c.repeticionesObjetivo!!)
                (c.duracionSegundos ?: 0) > 0 -> Modo.Duracion(c.duracionSegundos!!)
                else -> Modo.Objetivo(0)
            }
            return SesionLagartijas(modo, repeticionesPorUnidad = c.repeticionesPorUnidad ?: 1)
        }
    }
}
