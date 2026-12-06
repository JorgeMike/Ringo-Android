package com.rudoestudio.tiempofuera.domain.ligas

import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision

// Ligas rediseñadas (M15.6, iOS 1.2): el camino partido en tramos con nombre, las misiones de
// liga como botones que dicen qué hacer y las ligas que el usuario elige formar.

/**
 * Parte del camino de una liga: va del nivel siguiente a una barrera hasta la próxima barrera.
 * En iOS: `TramoLiga`.
 */
data class TramoLiga(val nombre: String, val niveles: IntRange) {
    /** La barrera que cierra el tramo. */
    val barreraId: Int get() = niveles.last

    companion object {
        /** Los 5 tramos de la liga, en orden; cada uno cierra en una barrera (10, 25, 50, 75 y 100). */
        fun tramos(ligaId: Int): List<TramoLiga> {
            val barreras = (1..NivelLigaFactory.TOTAL_NIVELES).filter(NivelLigaFactory::esNivelBarrera)
            val nombres = NOMBRES[ligaId] ?: NOMBRES.getValue(4)
            return barreras.mapIndexed { i, barrera ->
                val inicio = if (i == 0) 1 else barreras[i - 1] + 1
                TramoLiga(nombres[i], inicio..barrera)
            }
        }

        fun de(nivel: Int, ligaId: Int): TramoLiga? = tramos(ligaId).firstOrNull { nivel in it.niveles }

        /** Un tramo ya se pasó cuando su barrera quedó desbloqueada. */
        fun superado(tramo: TramoLiga, progreso: ProgresoUsuarioLiga): Boolean = tramo.barreraId in progreso.nivelesDesbloqueados

        /** Cerrado mientras no se venza la barrera del tramo anterior. */
        fun cerrado(tramo: TramoLiga, progreso: ProgresoUsuarioLiga): Boolean =
            tramo.niveles.first > 1 && (tramo.niveles.first - 1) !in progreso.nivelesDesbloqueados

        private val NOMBRES = mapOf(
            1 to listOf(
                "La Biblioteca del Barrio", "El Gimnasio de las Letras", "La Arena del Códice",
                "La Torre de los Sabios", "El Templo del Saber",
            ),
            2 to listOf(
                "Sin Señal en el Barrio", "El Callejón Desconectado", "La Arena sin Pantallas",
                "La Montaña del Silencio", "Más Allá de las Cuerdas",
            ),
            3 to listOf(
                "El Rincón de la Calma", "El Jardín del Respiro", "La Arena Serena",
                "El Santuario Interior", "La Cumbre de la Paz",
            ),
            4 to listOf(
                "El Gimnasio del Barrio", "Entrenamiento al Alba", "La Arena del Mediodía",
                "La Pirámide del Sol", "El Trono del Quinto Sol",
            ),
        )
    }
}

/** Reglas para decidir qué ligas abre el usuario. En iOS: `LigasDesbloqueadas`. */
object LigasDesbloqueadas {
    /** Para quien ya tenía avance (terminó el onboarding antes de poder elegir, o regresa con su cuenta). */
    fun conAvance(progresos: List<ProgresoUsuarioLiga>): Set<Int> =
        progresos.filter { it.totalExp > 0 }.map { it.ligaId }.toSet()

    /** Lo que sale marcado al elegir hábitos: las ligas de sus divisiones más las que ya tienen avance. */
    fun preseleccion(divisiones: Set<DivisionMision>, progresos: List<ProgresoUsuarioLiga>): Set<Int> =
        divisiones.mapNotNull { it.ligaId }.toSet() + conAvance(progresos)
}

/** La liga que forma el hábito de esta división, si la hay. En iOS: `DivisionMision.ligaId`. */
val DivisionMision.ligaId: Int?
    get() = when (this) {
        DivisionMision.LECTURA -> 1
        DivisionMision.DEJAR_CELULAR -> 2
        DivisionMision.BIENESTAR_MENTAL -> 3
        DivisionMision.EJERCICIO -> 4
        DivisionMision.CONECTAR, DivisionMision.JUEGOS_MENTALES, DivisionMision.PROGRESO_PERSONAL -> null
    }

/** Las ligas (hábitos) que el usuario eligió formar. En iOS: `LigasDesbloqueadasRepositoryProtocol`. */
interface LigasDesbloqueadasRepository {
    /** `null` si nunca se eligieron: usuarios que terminaron el onboarding antes de poder elegir. */
    suspend fun obtener(): Set<Int>?

    suspend fun guardar(ids: Set<Int>)
}

/** Sin elección guardada, todo cuenta como abierto (así se comportaba antes). */
suspend fun LigasDesbloqueadasRepository.estaDesbloqueada(ligaId: Int): Boolean = obtener()?.contains(ligaId) ?: true

/**
 * Las ligas abiertas para la lista. Sin elección guardada (terminó el onboarding antes de poder
 * elegir) se abren las que tienen avance y eso se guarda. En iOS: `LigasListViewModel.cargarDesbloqueadas`.
 */
suspend fun LigasDesbloqueadasRepository.cargarOMigrar(ligas: List<Liga>, progresos: ProgresoLigaRepository): Set<Int> {
    obtener()?.let { return it }
    val desbloqueadas = LigasDesbloqueadas.conAvance(ligas.mapNotNull { progresos.obtenerProgreso(it.id) })
    guardar(desbloqueadas)
    return desbloqueadas
}

/**
 * Cómo se presenta cada misión fija de liga en su botón: qué hacer ("LEE 5 MIN") y cuánta EXP
 * paga. Las misiones de liga nunca cambian, así que el texto corto se escribe a mano. En iOS:
 * `PresentacionMisionLiga` (BotonMisionLiga.swift).
 */
data class PresentacionMisionLiga(
    val accion: String,
    val division: DivisionMision,
    /** Cada cuánto paga, si paga por repetición ("por cada 5 min"); `null` si paga una vez. */
    val unidad: String?,
) {
    fun pago(exp: Int, seCuentaSola: Boolean): String {
        val base = listOfNotNull("+$exp EXP", unidad).joinToString(" ")
        return if (seCuentaSola) "Se cuenta sola · $base" else base
    }

    companion object {
        fun para(mision: Mision): PresentacionMisionLiga =
            CATALOGO[mision.id] ?: PresentacionMisionLiga(mision.titulo.uppercase(), mision.division ?: DivisionMision.EJERCICIO, null)

        private val CATALOGO = mapOf(
            // La llave del Saber
            101 to PresentacionMisionLiga("LEE 5 MIN", DivisionMision.LECTURA, "por cada 5 min"),
            103 to PresentacionMisionLiga("MEMORIZA LA SECUENCIA", DivisionMision.LECTURA, null),
            102 to PresentacionMisionLiga("USA APPS EDUCATIVAS", DivisionMision.LECTURA, "cada 5 min"),
            // Fuera de las cuerdas
            201 to PresentacionMisionLiga("ENTRENA 15 MIN", DivisionMision.DEJAR_CELULAR, "por cada 15 min"),
            203 to PresentacionMisionLiga("BUSCA ALGO VERDE", DivisionMision.DEJAR_CELULAR, null),
            204 to PresentacionMisionLiga("1 H SIN DISTRACCIONES", DivisionMision.DEJAR_CELULAR, "por hora"),
            // Alianza del Ring
            301 to PresentacionMisionLiga("MEDITA 5 MIN", DivisionMision.BIENESTAR_MENTAL, "por cada 5 min"),
            302 to PresentacionMisionLiga("MEMORIZA LA ESCENA", DivisionMision.BIENESTAR_MENTAL, null),
            303 to PresentacionMisionLiga("ESCRIBE 5 MIN", DivisionMision.BIENESTAR_MENTAL, null),
            // Guerreros del Sol
            404 to PresentacionMisionLiga("CORRE 1 KM", DivisionMision.EJERCICIO, null),
            402 to PresentacionMisionLiga("HAZ LAGARTIJAS", DivisionMision.EJERCICIO, "por lagartija"),
            403 to PresentacionMisionLiga("ENTRENA 45 MIN", DivisionMision.EJERCICIO, null),
        )
    }
}
