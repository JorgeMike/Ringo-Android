package com.rudoestudio.tiempofuera.domain.misiones

import com.rudoestudio.tiempofuera.domain.ligas.deLiga

/**
 * Misiones de liga con mecánica única (GPS y seguimiento automático): van como acceso rápido en
 * Inicio, pagan energía y poder, y cuentan como día cumplido de su liga. En iOS:
 * `MisionesEspeciales` (M16.6).
 */
object MisionesEspeciales {
    const val TROTE = 404
    const val DOMINIO_DE_PANTALLA = 204
    const val RASTREO_EDUCATIVO = 102

    val ids = listOf(TROTE, DOMINIO_DE_PANTALLA, RASTREO_EDUCATIVO)

    /**
     * Por unidad: el trote paga una vez; el seguimiento, por cada hora o cada 5 min que se cuentan
     * solos, y paga poco porque se acumula a lo largo del día.
     */
    fun recompensa(mision: Mision): RecompensaMision? = when (mision.id) {
        TROTE -> RecompensaMision(puntosPoder = 25, monedas = 35)
        DOMINIO_DE_PANTALLA -> RecompensaMision(puntosPoder = 3, monedas = 5)
        RASTREO_EDUCATIVO -> RecompensaMision(puntosPoder = 1, monedas = 2)
        else -> null
    }
}

/** Su actividad; las de liga no la traen en la semilla, así que se toma la de su liga. */
val Mision.actividad: DivisionMision? get() = division ?: ligaId?.let(DivisionMision::deLiga)

/** Lo que de verdad paga: las especiales ya no dan EXP sino energía y poder. */
val Mision.recompensaVisible: RecompensaMision get() = MisionesEspeciales.recompensa(this) ?: recompensa

/**
 * La descripción del catálogo de iOS todavía promete EXP en las que se cuentan solas; aquí dice lo
 * que pagan de verdad.
 */
val Mision.descripcionVisible: String
    get() = when (id) {
        MisionesEspeciales.DOMINIO_DE_PANTALLA -> "Gana poder y energía por cada hora continua sin abrir tus aplicaciones de distracción."
        MisionesEspeciales.RASTREO_EDUCATIVO -> "Gana poder y energía por cada 5 minutos aprendiendo en tus apps educativas."
        else -> descripcion
    }
