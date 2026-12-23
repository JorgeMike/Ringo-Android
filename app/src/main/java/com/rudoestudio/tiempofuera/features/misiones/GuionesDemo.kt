package com.rudoestudio.tiempofuera.features.misiones

import com.rudoestudio.tiempofuera.domain.misiones.PuntoEscena
import com.rudoestudio.tiempofuera.domain.misiones.PoseCuerpo
import com.rudoestudio.tiempofuera.domain.misiones.PuntoPose
import com.rudoestudio.tiempofuera.domain.misiones.SesionLagartijas
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Los guiones de los tutoriales de misión (M15.4, iOS 1.2): cada demo es la misión en pequeño
// jugándose sola, en bucle. Aquí está solo el guion (puro): qué se ve en el segundo `t`. Las
// réplicas están en DemosMision.kt. En iOS: el `enum Demo*` de cada `Demo*View`.

private fun Double.cicloDe(duracion: Double) = this % duracion

/** El ritmo de las repeticiones: las 3 primeras lentas y las demás aceleradas, para que las metas grandes no alarguen el bucle. En iOS: `RitmoDemo`. */
object RitmoDemo {
    const val REPETICIONES_LENTAS = 3
    const val INTERVALO_LENTO = 0.55

    /** Lo que duran juntas las repeticiones aceleradas. */
    const val TRAMO_RAPIDO = 1.2

    /** Instante de cada repetición, empezando en [inicio]. */
    fun instantes(cantidad: Int, inicio: Double): List<Double> {
        val lentas = cantidad.coerceIn(0, REPETICIONES_LENTAS)
        val rapidas = (cantidad - lentas).coerceAtLeast(0)
        val intervaloRapido = if (rapidas > 0) min(INTERVALO_LENTO, TRAMO_RAPIDO / rapidas) else 0.0
        val inicioRapido = inicio + lentas * INTERVALO_LENTO
        return List(lentas) { inicio + it * INTERVALO_LENTO } + List(rapidas) { inicioRapido + it * intervaloRapido }
    }

    /**
     * La mano que enseña qué tocar: llega en [llegada], se queda [duracion] y se va en 0.3 s.
     * En iOS: `PunoDemo.acercamiento(en:llegada:duracion:)`.
     */
    fun acercamiento(t: Double, llegada: Double, duracion: Double): Double {
        val salida = llegada + duracion
        return when {
            t < llegada -> max(t / llegada, 0.0)
            t < salida -> 1.0
            else -> max(1 - (t - salida) / 0.3, 0.0)
        }
    }

    /** Acercamiento para tocar algo en [instante] (llega 0.4 s antes). */
    internal fun toque(t: Double, instante: Double, llegada: Double = 0.4, duracion: Double = 0.3): Double =
        if (t < instante - llegada) 0.0 else acercamiento(t - (instante - llegada), llegada, duracion)
}

/** Temporizador (y meditación, que usa el mismo reloj). En iOS: `DemoTiempo`. */
object DemoTiempo {
    enum class Boton { INICIAR, RECLAMAR, TERMINAR }

    data class Fotograma(
        val boton: Boton? = null,
        val botonActivo: Boolean = true,
        val corriendo: Boolean = false,
        val progreso: Double = 0.0,
        val segundosReloj: Int = 0,
        val unidades: Int = 0,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    ) {
        val reloj: String get() = "%02d:%02d".format(segundosReloj / 60, segundosReloj % 60)
    }

    const val DURACION_CICLO = 5.2
    const val INSTANTE_ESTATICO = 2.2
    const val UNIDADES_DEMO = 3
    private const val INICIO_CARRERA = 0.8
    private const val LLEGADA_PUNO = 0.5
    private const val DURACION_TOQUE = 0.3

    fun fotograma(tiempo: Double, duracion: Int, segundosParaRecompensa: Int?): Fotograma {
        val t = tiempo.cicloDe(DURACION_CICLO)
        val abierto = segundosParaRecompensa != null
        val finCarrera = if (abierto) 4.1 else 3.4
        val llegadaFinal = if (abierto) 4.1 else 3.9
        var boton: Boton? = null
        var botonActivo = true
        var acercamiento = 0.0
        var presionando = false
        if (t < INICIO_CARRERA + DURACION_TOQUE) {
            boton = Boton.INICIAR
            acercamiento = RitmoDemo.acercamiento(t, LLEGADA_PUNO, DURACION_TOQUE)
            presionando = t >= LLEGADA_PUNO && t < LLEGADA_PUNO + DURACION_TOQUE
        }
        val avance = ((t - INICIO_CARRERA) / (finCarrera - INICIO_CARRERA)).coerceIn(0.0, 1.0)
        val corriendo = t >= INICIO_CARRERA && t < finCarrera
        val segundos: Int
        val unidades: Int
        val progreso: Double
        if (segundosParaRecompensa != null) {
            val unidad = max(segundosParaRecompensa, 1)
            val transcurrido = floor(avance * unidad * UNIDADES_DEMO).toInt()
            segundos = transcurrido
            unidades = transcurrido / unidad
            progreso = (transcurrido % unidad).toDouble() / unidad
            if (t >= INICIO_CARRERA) {
                boton = Boton.TERMINAR
                botonActivo = unidades > 0
            }
        } else {
            val total = max(duracion, 1)
            segundos = ceil(total * (1 - avance)).toInt()
            unidades = 0
            progreso = avance
            if (t >= finCarrera) boton = Boton.RECLAMAR
        }
        if (t >= llegadaFinal - LLEGADA_PUNO) {
            acercamiento = RitmoDemo.acercamiento(t - (llegadaFinal - LLEGADA_PUNO), LLEGADA_PUNO, DURACION_TOQUE)
            presionando = t >= llegadaFinal && t < llegadaFinal + DURACION_TOQUE
        }
        return Fotograma(boton, botonActivo, corriendo, progreso, segundos, unidades, acercamiento, presionando)
    }
}

/** La respiración de la demo de meditación, más rápida que la real. En iOS: `DemoMeditacion`. */
object DemoMeditacion {
    const val DURACION_MEDIO_CICLO = 0.8

    fun respiracion(t: Double): Double = (1 - cos(t / DURACION_MEDIO_CICLO * Math.PI)) / 2

    fun inhalando(t: Double): Boolean = sin(t / DURACION_MEDIO_CICLO * Math.PI) >= 0
}

/** Contador de acciones. En iOS: `DemoAcciones`. */
object DemoAcciones {
    enum class Objetivo { SUBIR, RECLAMAR }

    data class Fotograma(
        val contador: Int = 0,
        val meta: Int = 1,
        val objetivoPuno: Objetivo = Objetivo.SUBIR,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
        /** 1 al bajar en cada repetición; vuelve a 0. */
        val sentadilla: Double = 0.0,
    ) {
        val completado: Boolean get() = contador >= meta
    }

    private const val LLEGADA_PUNO = 0.6
    private const val DURACION_TOQUE = 0.3
    private const val DURACION_SENTADILLA = 0.25

    fun toques(meta: Int): List<Double> = RitmoDemo.instantes(meta, LLEGADA_PUNO)

    fun duracionCiclo(meta: Int): Double = (toques(max(meta, 1)).lastOrNull() ?: 0.0) + 2.0

    fun fotograma(tiempo: Double, meta: Int): Fotograma {
        val m = max(meta, 1)
        val toques = toques(m)
        val t = tiempo.cicloDe(duracionCiclo(m))
        val ultimo = toques.last()
        val intervaloMinimo = toques.zipWithNext { a, b -> b - a }.minOrNull() ?: RitmoDemo.INTERVALO_LENTO
        val duracionPresion = min(0.15, intervaloMinimo * 0.5)
        val contador = toques.count { it <= t }
        val sentadilla = toques.lastOrNull { it <= t }?.let { max(1 - (t - it) / DURACION_SENTADILLA, 0.0) } ?: 0.0
        return if (t < ultimo + 0.6) {
            Fotograma(
                contador, m, Objetivo.SUBIR,
                RitmoDemo.acercamiento(t, LLEGADA_PUNO, ultimo + 0.15 - LLEGADA_PUNO),
                toques.any { t >= it && t < it + duracionPresion },
                sentadilla,
            )
        } else {
            val llegada = ultimo + 1.0
            Fotograma(
                contador, m, Objetivo.RECLAMAR,
                RitmoDemo.acercamiento(t - (llegada - 0.4), 0.4, DURACION_TOQUE),
                t >= llegada && t < llegada + DURACION_TOQUE,
                sentadilla,
            )
        }
    }
}

/** Cómo va la secuencia (en iOS: `SecuenciaViewModel.Estado`). */
enum class EstadoSecuencia { MOSTRANDO, TURNO, CORRECTO, INCORRECTO, TIEMPO_AGOTADO, COMPLETADO }

/** Memorizar secuencia. En iOS: `DemoSecuencia`. */
object DemoSecuencia {
    /** El puño entre dos tambores ([k] de 0 a 1). */
    data class PosicionPuno(val desde: Int, val hasta: Int, val k: Double = 0.0)

    data class Fotograma(
        val estado: EstadoSecuencia = EstadoSecuencia.MOSTRANDO,
        val resaltado: Int? = null,
        val rondasCompletadas: Int = 0,
        val fraccionTiempo: Double = 1.0,
        val segundosRestantes: Int = 0,
        val punoEntre: PosicionPuno? = null,
        val punoEnReclamar: Boolean = false,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    )

    private const val INICIO_SECUENCIA = 0.6
    private const val TIEMPO_ENTRE_PASOS = 0.65
    private const val TIEMPO_ENCENDIDO = 0.45
    const val SEGUNDOS_PARA_REPETIR = 8.0
    private const val LLEGADA_PUNO = 0.4
    private const val ENTRE_TOQUES = 0.55
    private const val DURACION_TOQUE = 0.2
    private const val DURACION_CAMPEON = 1.0
    private const val INICIO_TURNO = INICIO_SECUENCIA + 3 * TIEMPO_ENTRE_PASOS
    private const val INICIO_TOQUES = INICIO_TURNO + LLEGADA_PUNO + 0.05

    fun pasos(tambores: Int): List<Int> {
        val n = max(tambores, 1)
        return listOf(0, n - 1, 1 % n)
    }

    fun duracionCiclo(rondas: Int): Double {
        val finCampeon = INICIO_TOQUES + 2 * ENTRE_TOQUES + DURACION_TOQUE + DURACION_CAMPEON
        return if (rondas == 1) finCampeon + 1.4 else finCampeon + 0.3
    }

    fun fotograma(tiempo: Double, tambores: Int, rondas: Int): Fotograma {
        val pasos = pasos(tambores)
        val t = tiempo.cicloDe(duracionCiclo(rondas))
        val toques = pasos.indices.map { INICIO_TOQUES + it * ENTRE_TOQUES }
        val finToques = toques.last() + DURACION_TOQUE
        val finCampeon = finToques + DURACION_CAMPEON

        if (t < INICIO_TURNO) {
            val resaltado = pasos.indices.lastOrNull { i ->
                val encendido = INICIO_SECUENCIA + i * TIEMPO_ENTRE_PASOS
                t >= encendido && t < encendido + TIEMPO_ENCENDIDO
            }?.let { pasos[it] }
            return Fotograma(EstadoSecuencia.MOSTRANDO, resaltado)
        }
        if (t < finToques) {
            val transcurrido = t - INICIO_TURNO
            val i = toques.indexOfLast { it <= t }
            var resaltado: Int? = null
            var presionando = false
            val puno = when {
                i < 0 -> PosicionPuno(pasos[0], pasos[0])
                t < toques[i] + DURACION_TOQUE -> {
                    presionando = true
                    resaltado = pasos[i]
                    PosicionPuno(pasos[i], pasos[i])
                }
                i + 1 < pasos.size -> PosicionPuno(
                    pasos[i], pasos[i + 1],
                    min((t - toques[i] - DURACION_TOQUE) / (ENTRE_TOQUES - DURACION_TOQUE), 1.0),
                )
                else -> PosicionPuno(pasos[i], pasos[i])
            }
            return Fotograma(
                EstadoSecuencia.TURNO, resaltado,
                fraccionTiempo = max(1 - transcurrido / SEGUNDOS_PARA_REPETIR, 0.0),
                segundosRestantes = ceil(SEGUNDOS_PARA_REPETIR - transcurrido).toInt(),
                punoEntre = puno,
                acercamientoPuno = min(transcurrido / LLEGADA_PUNO, 1.0),
                presionando = presionando,
            )
        }
        if (t < finCampeon || rondas != 1) return Fotograma(EstadoSecuencia.CORRECTO, rondasCompletadas = 1)
        val toqueReclamar = finCampeon + 0.6
        return Fotograma(
            EstadoSecuencia.COMPLETADO, rondasCompletadas = 1, punoEnReclamar = true,
            acercamientoPuno = RitmoDemo.toque(t, toqueReclamar),
            presionando = t >= toqueReclamar && t < toqueReclamar + 0.3,
        )
    }
}

/** El punto a [k] (0…1) del camino hacia [otro]. */
internal fun PuntoEscena.hacia(otro: PuntoEscena, k: Double) = PuntoEscena(x + (otro.x - x) * k, y + (otro.y - y) * k)

/** Memorizar escena. En iOS: `DemoEscena`. */
object DemoEscena {
    enum class Fase { MEMORIZANDO, COLOCANDO, VERIFICADO, COMPLETADO }

    enum class Boton { COMPROBAR, RECLAMAR }

    data class Fotograma(
        val fase: Fase = Fase.MEMORIZANDO,
        val posiciones: List<PuntoEscena> = LUGARES,
        val arrastrando: Int? = null,
        val progresoTiempo: Double = 1.0,
        val segundos: Int = 0,
        val boton: Boton? = null,
        /** Dónde está la mano: en la escena, o en el botón si es `null`. */
        val punoEnEscena: PuntoEscena? = null,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    )

    val STICKERS = listOf("sticker-1", "sticker-2", "sticker-3")
    val LUGARES = listOf(PuntoEscena(0.32, 0.24), PuntoEscena(0.66, 0.42), PuntoEscena(0.38, 0.62))
    val BANDEJA = listOf(PuntoEscena(0.25, 0.9), PuntoEscena(0.5, 0.9), PuntoEscena(0.75, 0.9))
    const val SEGUNDOS_MEMORIZAR = 4
    const val SEGUNDOS_COLOCAR = 10
    const val DURACION_CICLO = 7.2
    const val INSTANTE_ESTATICO = 3.2
    private const val FIN_MEMORIZAR = 1.6
    private const val FIN_SALTO = 1.9
    private const val INICIO_ARRASTRES = 2.1
    private const val DURACION_ARRASTRE = 0.8
    private const val TRAMO_MOVIMIENTO = 0.6
    private const val TOQUE_COMPROBAR = 5.0
    private const val INICIO_COMPLETADO = 5.7
    private const val TOQUE_RECLAMAR = 6.4
    private const val DURACION_TOQUE = 0.3

    fun fotograma(tiempo: Double): Fotograma {
        val t = tiempo.cicloDe(DURACION_CICLO)
        if (t < FIN_MEMORIZAR) {
            val progreso = 1 - t / FIN_MEMORIZAR
            return Fotograma(progresoTiempo = progreso, segundos = ceil(SEGUNDOS_MEMORIZAR * progreso).toInt())
        }
        val finArrastres = INICIO_ARRASTRES + STICKERS.size * DURACION_ARRASTRE
        val fase = when {
            t < TOQUE_COMPROBAR + DURACION_TOQUE -> Fase.COLOCANDO
            t < INICIO_COMPLETADO -> Fase.VERIFICADO
            else -> Fase.COMPLETADO
        }
        var progreso = 1.0
        var segundos = 0
        if (fase == Fase.COLOCANDO) {
            progreso = max(1 - (t - FIN_MEMORIZAR) / 6, 0.0)
            segundos = ceil(SEGUNDOS_COLOCAR * progreso).toInt()
        }
        val salto = ((t - FIN_MEMORIZAR) / (FIN_SALTO - FIN_MEMORIZAR)).coerceIn(0.0, 1.0)
        val posiciones = STICKERS.indices.map { i ->
            val inicio = INICIO_ARRASTRES + i * DURACION_ARRASTRE
            val movimiento = ((t - inicio) / (DURACION_ARRASTRE * TRAMO_MOVIMIENTO)).coerceIn(0.0, 1.0)
            if (movimiento > 0) BANDEJA[i].hacia(LUGARES[i], movimiento) else LUGARES[i].hacia(BANDEJA[i], salto)
        }
        var arrastrando: Int? = null
        var boton: Boton? = null
        var puno: PuntoEscena? = null
        var acercamiento = 0.0
        var presionando = false
        if (t >= INICIO_ARRASTRES - 0.3 && t < finArrastres) {
            acercamiento = 1.0
            if (t < INICIO_ARRASTRES) {
                acercamiento = (t - (INICIO_ARRASTRES - 0.3)) / 0.3
                puno = BANDEJA[0]
            } else {
                val i = min(((t - INICIO_ARRASTRES) / DURACION_ARRASTRE).toInt(), STICKERS.size - 1)
                val local = (t - INICIO_ARRASTRES) / DURACION_ARRASTRE - i
                if (local < TRAMO_MOVIMIENTO) {
                    arrastrando = i
                    presionando = true
                    puno = posiciones[i]
                } else {
                    val k = (local - TRAMO_MOVIMIENTO) / (1 - TRAMO_MOVIMIENTO)
                    if (i + 1 < STICKERS.size) {
                        puno = LUGARES[i].hacia(BANDEJA[i + 1], k)
                    } else {
                        puno = LUGARES[i]
                        acercamiento = 1 - k
                    }
                }
            }
        } else if (t >= finArrastres) {
            boton = if (fase == Fase.COMPLETADO) Boton.RECLAMAR else Boton.COMPROBAR
            val instante = if (fase == Fase.COMPLETADO) TOQUE_RECLAMAR else TOQUE_COMPROBAR
            acercamiento = RitmoDemo.toque(t, instante, duracion = DURACION_TOQUE)
            presionando = t >= instante && t < instante + DURACION_TOQUE
            if (fase == Fase.VERIFICADO) boton = null
        }
        return Fotograma(fase, posiciones, arrastrando, progreso, segundos, boton, puno, acercamiento, presionando)
    }
}

/** Lagartijas. En iOS: `DemoLagartijas`. */
object DemoLagartijas {
    data class Fotograma(
        /** Mismos estados que la misión (la demo no pasa por `POSICION_INVALIDA`). */
        val fase: SesionLagartijas.Estado = SesionLagartijas.Estado.VERIFICANDO_POSICION,
        val repeticiones: Int = 0,
        /** 0 = brazos estirados, 1 = hombros a la altura de las manos. */
        val bajada: Double = 0.0,
        val segundosRestantes: Int? = null,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    ) {
        val abajo: Boolean get() = bajada > 0.7
    }

    const val REPETICIONES_MODO_TIEMPO = 8
    const val INSTANTE_ESTATICO = 2.6
    private const val FIN_VERIFICANDO = 0.8
    private const val TOQUE_COMENZAR = 1.2
    private const val INICIO_REPETICIONES = 2.0
    private const val DURACION_TOQUE = 0.3

    fun repeticiones(objetivo: Int?): List<Double> = RitmoDemo.instantes(objetivo ?: REPETICIONES_MODO_TIEMPO, INICIO_REPETICIONES)

    fun duracionCiclo(objetivo: Int?): Double = (repeticiones(objetivo).lastOrNull() ?: INICIO_REPETICIONES) + 2.2

    fun fotograma(tiempo: Double, objetivo: Int?, duracion: Int?): Fotograma {
        val instantes = repeticiones(objetivo)
        val t = tiempo.cicloDe(duracionCiclo(objetivo))
        val ultima = instantes.lastOrNull() ?: INICIO_REPETICIONES
        val finRepeticiones = ultima + 0.3
        val toqueReclamar = finRepeticiones + 0.9
        val ancho = min(0.25, (instantes.zipWithNext { a, b -> b - a }.minOrNull() ?: 0.5) / 2)
        // Como en la misión, cuenta al volver a subir: lo más bajo llega un poco antes de cada repetición.
        val bajada = instantes.minByOrNull { abs(it - ancho - t) }?.let { max(1 - abs(t - (it - ancho)) / ancho, 0.0) } ?: 0.0
        val restantes = duracion?.let {
            val avance = ((t - INICIO_REPETICIONES) / (finRepeticiones - INICIO_REPETICIONES)).coerceIn(0.0, 1.0)
            ceil(it * (1 - avance)).toInt()
        }
        val base = Fotograma(repeticiones = instantes.count { it <= t }, bajada = bajada, segundosRestantes = restantes)
        return when {
            t < FIN_VERIFICANDO -> base
            t < INICIO_REPETICIONES -> base.copy(
                fase = SesionLagartijas.Estado.LISTO,
                acercamientoPuno = RitmoDemo.toque(t, TOQUE_COMENZAR, duracion = DURACION_TOQUE),
                presionando = t >= TOQUE_COMENZAR && t < TOQUE_COMENZAR + DURACION_TOQUE,
            )
            t < finRepeticiones -> base.copy(fase = SesionLagartijas.Estado.EN_PROGRESO)
            else -> base.copy(
                fase = SesionLagartijas.Estado.COMPLETADO,
                acercamientoPuno = RitmoDemo.toque(t, toqueReclamar, duracion = DURACION_TOQUE),
                presionando = t >= toqueReclamar && t < toqueReclamar + DURACION_TOQUE,
            )
        }
    }

    /**
     * Esqueleto de frente haciendo la lagartija (el celular en la pared, frente a él), en el
     * encuadre 3:4 de la cámara. Las piernas no se ven: quedan detrás del torso.
     */
    fun pose(bajada: Double): PoseCuerpo {
        val b = bajada.coerceIn(0.0, 1.0).toFloat()
        fun p(x0: Float, y0: Float, x1: Float, y1: Float) = PuntoPose(x0 + (x1 - x0) * b, y0 + (y1 - y0) * b)
        return PoseCuerpo(
            mapOf(
                PoseCuerpo.Articulacion.CABEZA to p(0.50f, 0.30f, 0.50f, 0.58f),
                PoseCuerpo.Articulacion.CUELLO to p(0.50f, 0.38f, 0.50f, 0.63f),
                PoseCuerpo.Articulacion.HOMBRO_IZQ to p(0.36f, 0.42f, 0.35f, 0.66f),
                PoseCuerpo.Articulacion.HOMBRO_DER to p(0.64f, 0.42f, 0.65f, 0.66f),
                // Al bajar, los codos se abren hacia los lados.
                PoseCuerpo.Articulacion.CODO_IZQ to p(0.33f, 0.57f, 0.21f, 0.66f),
                PoseCuerpo.Articulacion.CODO_DER to p(0.67f, 0.57f, 0.79f, 0.66f),
                PoseCuerpo.Articulacion.MUNECA_IZQ to p(0.31f, 0.74f, 0.31f, 0.74f),
                PoseCuerpo.Articulacion.MUNECA_DER to p(0.69f, 0.74f, 0.69f, 0.74f),
            ),
        )
    }
}

/** Foto por color. En iOS: `DemoTomarFoto`. */
object DemoTomarFoto {
    enum class Fase { SIN_FOTO, CAMARA, ANALIZANDO, ENCONTRADO }

    enum class ObjetivoPuno { BOTON, OBTURADOR }

    data class Fotograma(
        val fase: Fase = Fase.SIN_FOTO,
        val porcentaje: Double = 0.0,
        /** 1 al disparar; se apaga hasta 0. */
        val destello: Double = 0.0,
        val objetivoPuno: ObjetivoPuno = ObjetivoPuno.BOTON,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    )

    const val PORCENTAJE_DEMO = 0.42
    const val DURACION_CICLO = 5.8
    const val INSTANTE_ESTATICO = 4.0
    private const val TOQUE_TOMAR_FOTO = 0.5
    private const val APERTURA_CAMARA = 0.9
    private const val DISPARO = 1.8
    private const val CIERRE_CAMARA = 2.4
    private const val FIN_ANALISIS = 3.4
    private const val SUBIDA_PORCENTAJE = 0.5
    private const val TOQUE_RECLAMAR = 4.6
    private const val DURACION_TOQUE = 0.3

    fun fotograma(tiempo: Double): Fotograma {
        val t = tiempo.cicloDe(DURACION_CICLO)
        fun toque(instante: Double) = RitmoDemo.toque(t, instante, duracion = DURACION_TOQUE)
        fun presiona(instante: Double) = t >= instante && t < instante + DURACION_TOQUE
        return when {
            t < APERTURA_CAMARA -> Fotograma(Fase.SIN_FOTO, acercamientoPuno = toque(TOQUE_TOMAR_FOTO), presionando = presiona(TOQUE_TOMAR_FOTO))
            t < CIERRE_CAMARA -> Fotograma(
                Fase.CAMARA,
                destello = if (t >= DISPARO) max(1 - (t - DISPARO) / (CIERRE_CAMARA - DISPARO), 0.0) else 0.0,
                objetivoPuno = ObjetivoPuno.OBTURADOR,
                acercamientoPuno = toque(DISPARO),
                presionando = presiona(DISPARO),
            )
            t < FIN_ANALISIS -> Fotograma(Fase.ANALIZANDO)
            else -> Fotograma(
                Fase.ENCONTRADO,
                porcentaje = PORCENTAJE_DEMO * min((t - FIN_ANALISIS) / SUBIDA_PORCENTAJE, 1.0),
                acercamientoPuno = toque(TOQUE_RECLAMAR),
                presionando = presiona(TOQUE_RECLAMAR),
            )
        }
    }
}

/** Seguimiento de apps: los minutos suben, se juntan dos vueltas y se reclaman. En iOS: `DemoTracking`. */
object DemoTracking {
    data class Fotograma(
        val segundos: Int = 0,
        val progreso: Double = 0.0,
        val recompensasPendientes: Int = 0,
        val acercamientoPuno: Double = 0.0,
        val presionando: Boolean = false,
    )

    /** Vueltas que se completan en la demo. */
    const val VUELTAS_DEMO = 2
    const val DURACION_CICLO = 5.0
    const val INSTANTE_ESTATICO = 2.4
    private const val INICIO_CONTEO = 0.4
    private const val FIN_CONTEO = 3.4
    private const val TOQUE_RECLAMAR = 3.9
    private const val LLEGADA_PUNO = 0.4
    private const val DURACION_TOQUE = 0.3

    /** [segundosPorRecompensa]: lo que dura cada vuelta en la misión. */
    fun fotograma(tiempo: Double, segundosPorRecompensa: Int): Fotograma {
        val t = tiempo.cicloDe(DURACION_CICLO)
        val vuelta = max(segundosPorRecompensa, 1)
        val avance = ((t - INICIO_CONTEO) / (FIN_CONTEO - INICIO_CONTEO)).coerceIn(0.0, 1.0)
        val segundos = (avance * vuelta * VUELTAS_DEMO).toInt()
        var acercamiento = 0.0
        var presionando = false
        if (t >= TOQUE_RECLAMAR - LLEGADA_PUNO) {
            acercamiento = RitmoDemo.acercamiento(t - (TOQUE_RECLAMAR - LLEGADA_PUNO), LLEGADA_PUNO, DURACION_TOQUE)
            presionando = t >= TOQUE_RECLAMAR && t < TOQUE_RECLAMAR + DURACION_TOQUE
        }
        return Fotograma(
            segundos = segundos,
            progreso = (segundos % vuelta).toDouble() / vuelta,
            recompensasPendientes = segundos / vuelta,
            acercamientoPuno = acercamiento,
            presionando = presionando,
        )
    }
}
