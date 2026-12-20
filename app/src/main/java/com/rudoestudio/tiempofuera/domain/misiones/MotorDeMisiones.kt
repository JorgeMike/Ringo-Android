package com.rudoestudio.tiempofuera.domain.misiones

import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import com.rudoestudio.tiempofuera.domain.perfil.PropositoUsuario
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.perfil.UserProfile

/**
 * Cuánto pesa cada actividad para el usuario según su propósito, personalidad y divisiones; con
 * eso se sortean los carteles del día. En iOS: `MotorDeMisiones` (Domain/Services), que conserva
 * además el sorteo de la lista diaria, que ya no se muestra (M16.3).
 */
object MotorDeMisiones {
    // Paso 1: peso base de cada división según el propósito.
    private val pesoBasePorProposito: Map<PropositoUsuario, Map<DivisionMision, Double>> = mapOf(
        PropositoUsuario.DEJAR_CELULAR to pesos(35, 15, 10, 15, 15, 5, 5),
        PropositoUsuario.MEJORAR_MENTAL to pesos(15, 40, 10, 10, 15, 5, 5),
        PropositoUsuario.CUIDAR_CUERPO to pesos(10, 10, 40, 10, 5, 5, 20),
        PropositoUsuario.RECONECTAR_GENTE to pesos(15, 10, 10, 45, 5, 5, 10),
    )

    // Paso 2: modificador por personalidad.
    private val modificadorPorPersonalidad: Map<TipoPersonalidad, Map<DivisionMision, Double>> = mapOf(
        TipoPersonalidad.ANALISTA to pesos(1.0, 0.7, 1.0, 0.6, 1.2, 1.5, 1.3),
        TipoPersonalidad.DIPLOMATICO to pesos(1.2, 1.5, 0.7, 1.2, 1.1, 0.7, 0.9),
        TipoPersonalidad.CENTINELA to pesos(1.2, 1.0, 1.2, 0.9, 1.0, 0.9, 1.4),
        TipoPersonalidad.EXPLORADOR to pesos(0.7, 0.6, 1.4, 1.3, 0.7, 1.1, 1.1),
    )

    /** Mismo orden que las tablas de iOS: dejarCelular, bienestar, ejercicio, conectar, lectura, juegos, progreso. */
    private fun pesos(vararg v: Number): Map<DivisionMision, Double> = listOf(
        DivisionMision.DEJAR_CELULAR, DivisionMision.BIENESTAR_MENTAL, DivisionMision.EJERCICIO, DivisionMision.CONECTAR,
        DivisionMision.LECTURA, DivisionMision.JUEGOS_MENTALES, DivisionMision.PROGRESO_PERSONAL,
    ).zip(v.map { it.toDouble() }).toMap()

    // Paso 3: elegir una división en el onboarding es la señal más fuerte que hay.
    private const val BOOST_DIVISION_SELECCIONADA = 2.0
    private const val PENALIZACION_DIVISION_NO_SELECCIONADA = 0.5

    /**
     * Peso final de cada división para el usuario, con decaimiento por lo que ya le tocó y lo que
     * aprende de sus abandonos en el [historial] de hábitos (iOS 1.2).
     */
    fun calcularPesos(
        perfil: UserProfile,
        frecuenciaPorDivision: Map<DivisionMision, Int> = emptyMap(),
        historial: List<ResumenDiarioHabitos> = emptyList(),
    ): Map<DivisionMision, Double> {
        val base = pesoBasePorProposito[perfil.proposito].orEmpty()
        val personalidad = modificadorPorPersonalidad[perfil.personalidadId].orEmpty()
        val pesos = DivisionMision.entries.associateWith { division ->
            val seleccion = if (division in perfil.divisionesSeleccionadas) BOOST_DIVISION_SELECCIONADA else PENALIZACION_DIVISION_NO_SELECCIONADA
            (base[division] ?: 1.0) * (personalidad[division] ?: 1.0) * seleccion
        }.toMutableMap()

        // Decaimiento suave: lo más frecuente baja hasta a la mitad (nunca de 0.3).
        val maxFrecuencia = frecuenciaPorDivision.values.maxOrNull() ?: 0
        if (maxFrecuencia > 0) {
            for ((division, frecuencia) in frecuenciaPorDivision) {
                val actual = pesos[division] ?: continue
                val factor = 1.0 - (frecuencia.toDouble() / maxFrecuencia) * 0.5
                pesos[division] = actual * maxOf(factor, 0.3)
            }
        }

        // Aprende de los abandonos: lo que siempre se abandona sale menos, lo que se completa, un poco más.
        for ((division, factor) in factorExitoPorDivision(historial)) {
            pesos[division] = (pesos[division] ?: 1.0) * factor
        }
        return pesos
    }

    const val INTENTOS_MINIMOS_PARA_APRENDER = 3

    /** Factor entre 0.5 (siempre se rinde) y 1.2 (siempre completa) por división, con 3 o más intentos. */
    fun factorExitoPorDivision(historial: List<ResumenDiarioHabitos>): Map<DivisionMision, Double> {
        val completadas = mutableMapOf<String, Int>()
        val rendidas = mutableMapOf<String, Int>()
        for (dia in historial.mapNotNull { it.app }) {
            dia.misionesCompletadas.forEach { (k, v) -> completadas.merge(k, v, Int::plus) }
            dia.misionesRendidas.forEach { (k, v) -> rendidas.merge(k, v, Int::plus) }
        }
        return DivisionMision.entries.mapNotNull { division ->
            val exitos = completadas[division.clave] ?: 0
            val intentos = exitos + (rendidas[division.clave] ?: 0)
            if (intentos < INTENTOS_MINIMOS_PARA_APRENDER) null else division to 0.5 + 0.7 * exitos / intentos
        }.toMap()
    }
}
