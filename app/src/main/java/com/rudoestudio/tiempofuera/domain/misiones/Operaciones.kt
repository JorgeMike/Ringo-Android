package com.rudoestudio.tiempofuera.domain.misiones

import kotlin.random.Random

// Misión de operaciones (solo Android, 18/12/2026): sacar N operaciones bien. Solo suma,
// resta y multiplicación, nunca con resultado negativo. Si fallas una o se te acaba su
// tiempo (22/12), se te enseña la respuesta, sale otra y no cuenta: nunca te quedas atorado.

/** Qué tan pesadas son las cuentas. */
enum class NivelOperaciones {
    /** Sumas y restas de una o dos cifras (hasta 20) y tablas del 2 al 5. */
    FACIL,

    /** Sumas y restas de dos cifras y tablas del 2 al 9. */
    MEDIO,

    /** Sumas y restas de tres cifras y multiplicaciones de dos cifras por una. */
    DIFICIL,
}

enum class Operador(val simbolo: String) {
    SUMA("+"),
    RESTA("−"),
    MULTIPLICACION("×"),
}

data class Operacion(val a: Int, val b: Int, val operador: Operador) {
    val resultado: Int
        get() = when (operador) {
            Operador.SUMA -> a + b
            Operador.RESTA -> a - b
            Operador.MULTIPLICACION -> a * b
        }

    val texto: String get() = "$a ${operador.simbolo} $b"

    /** Para lectores de pantalla. */
    val textoHablado: String
        get() = "$a " + when (operador) {
            Operador.SUMA -> "más"
            Operador.RESTA -> "menos"
            Operador.MULTIPLICACION -> "por"
        } + " $b"
}

object JuegoOperaciones {
    /** Si la misión no dice cuántas, son 3. */
    const val OBJETIVO_POR_DEFECTO = 3

    /** Cifras que se pueden escribir: el resultado más grande (999 + 999) tiene 4. */
    const val MAXIMO_DIGITOS = 4

    fun objetivo(mision: Mision): Int = mision.configuracion.operacionesObjetivo?.takeIf { it > 0 } ?: OBJETIVO_POR_DEFECTO

    fun nivel(mision: Mision): NivelOperaciones = mision.configuracion.nivelOperaciones ?: NivelOperaciones.FACIL

    /** Una operación al azar del [nivel], distinta de [anterior] para que no se repita seguida. */
    fun generar(nivel: NivelOperaciones, azar: Random = Random.Default, anterior: Operacion? = null): Operacion {
        while (true) {
            val operador = Operador.entries.random(azar)
            val operacion = when (nivel) {
                NivelOperaciones.FACIL -> when (operador) {
                    Operador.SUMA -> Operacion(azar.entre(2, 20), azar.entre(2, 20), operador)
                    Operador.RESTA -> azar.entre(6, 20).let { a -> Operacion(a, azar.entre(1, a - 1), operador) }
                    Operador.MULTIPLICACION -> Operacion(azar.entre(2, 5), azar.entre(2, 10), operador)
                }
                NivelOperaciones.MEDIO -> when (operador) {
                    Operador.SUMA -> Operacion(azar.entre(12, 99), azar.entre(12, 99), operador)
                    Operador.RESTA -> azar.entre(30, 99).let { a -> Operacion(a, azar.entre(11, a - 1), operador) }
                    Operador.MULTIPLICACION -> Operacion(azar.entre(3, 9), azar.entre(3, 9), operador)
                }
                NivelOperaciones.DIFICIL -> when (operador) {
                    Operador.SUMA -> Operacion(azar.entre(100, 999), azar.entre(100, 999), operador)
                    Operador.RESTA -> azar.entre(250, 999).let { a -> Operacion(a, azar.entre(101, a - 1), operador) }
                    Operador.MULTIPLICACION -> Operacion(azar.entre(12, 99), azar.entre(3, 9), operador)
                }
            }
            if (operacion != anterior) return operacion
        }
    }

    private fun Random.entre(desde: Int, hasta: Int) = nextInt(desde, hasta + 1)
}

/**
 * El avance de una partida: cuántas lleva bien y qué operación toca. Inmutable; la
 * pantalla guarda la actual.
 */
data class PartidaOperaciones(
    val nivel: NivelOperaciones,
    val objetivo: Int,
    val actual: Operacion,
    val aciertos: Int = 0,
    val fallos: Int = 0,
) {
    val completada: Boolean get() = aciertos >= objetivo

    /** Califica [respuesta]; no cambia de operación (la pantalla deja ver el resultado antes). */
    fun responder(respuesta: Int): Pair<Boolean, PartidaOperaciones> {
        val bien = respuesta == actual.resultado
        return bien to if (bien) copy(aciertos = aciertos + 1) else copy(fallos = fallos + 1)
    }

    /** Se acabó el tiempo de la cuenta: cuenta como fallo. */
    fun agotarTiempo(): PartidaOperaciones = copy(fallos = fallos + 1)

    /** La siguiente operación (si no se completó). */
    fun siguiente(azar: Random = Random.Default): PartidaOperaciones =
        if (completada) this else copy(actual = JuegoOperaciones.generar(nivel, azar, anterior = actual))

    companion object {
        /** Con [nivel] (el de la práctica) en vez del de la misión, si se da. */
        fun nueva(mision: Mision, azar: Random = Random.Default, nivel: NivelOperaciones = JuegoOperaciones.nivel(mision)): PartidaOperaciones =
            PartidaOperaciones(nivel, JuegoOperaciones.objetivo(mision), JuegoOperaciones.generar(nivel, azar))
    }
}
