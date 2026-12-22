package com.rudoestudio.tiempofuera.domain.carteleras

import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import java.math.BigDecimal
import java.time.LocalDate

// La cartelera del día (M16.2). En iOS: Domain/Entities/Carteleras.

/** Un cartel de lucha: una pelea con su título, su misión y su rival. En iOS: `CartelPelea`. */
data class CartelPelea(
    val rol: RolPelea,
    val misionId: Int,
    val rivalId: Int,
    val titulo: String,
    /** Frase de anunciador, como la de los carteles de la arena. */
    val lema: String,
) {
    val id: String get() = "cartel-$misionId"
}

/**
 * Nivel de la función: se pelea en orden y cada nivel ofrece sus propios carteles. [leyenda] es lo
 * que dice la banda del cartel. En iOS: `RolPelea`.
 */
enum class RolPelea(val titulo: String, val leyenda: String) {
    APERTURA("Apertura", "Lucha de apertura · A una caída"),
    SEMIFINAL("Semifinal", "Semifinal · A dos de tres caídas"),
    ESTELAR("Estelar", "Lucha estelar · Sin límite de tiempo"),
}

/** Lo que se guarda del día. En iOS: `EstadoCartelera`. */
data class EstadoCartelera(
    val fecha: LocalDate,
    /** Una lista por nivel desbloqueado, con los ids de sus carteles. */
    val opciones: List<List<String>>,
    /** Cartel ganado en cada nivel, en orden. */
    val ganadas: List<String> = emptyList(),
    val premioCobrado: Boolean = false,
    /** Carteles que se ofrecieron la vez anterior, para no repetirlos. */
    val anteriores: List<String> = emptyList(),
) {
    val ronda: Int get() = ganadas.size
}

/** Un cartel con su misión, su rival y su liga ya resueltos. En iOS: `PeleaResuelta`. */
data class PeleaResuelta(
    val cartel: CartelPelea,
    val mision: Mision,
    val rival: Luchador,
    /** Liga que sube de nivel al ganarla (1 por día); `null` si su actividad no tiene liga. */
    val ligaNombre: String?,
    /** El rival es de un tipo que le gana al luchador del usuario: no se puede pelear. */
    val enDesventaja: Boolean = false,
) {
    val id: String get() = cartel.id
    val minutos: Int get() = mision.minutosDeHabito
}

/** Los golpes de la semana a la piñata. [semana] es el día en que empezó. En iOS: `PinataSemanal`. */
data class PinataSemanal(val semana: LocalDate, val golpes: Int = 0, val rota: Boolean = false)

/** Lo que suelta el golpe a la piñata al cobrar una función completa. En iOS: `PremioFuncion`. */
data class PremioFuncion(
    val recompensa: RecompensaMision,
    val golpes: Int,
    /** Sobres que soltó la piñata si este golpe la rompió. */
    val sobresPinata: List<Rareza>?,
)

/** Lo que muestra Inicio. En iOS: `CarteleraDelDia`. */
data class CarteleraDelDia(
    /** Nivel que toca pelear; `null` cuando ya se ganó la estelar. */
    val ronda: RolPelea?,
    val opciones: List<PeleaResuelta>,
    val ganadas: List<PeleaResuelta>,
    val premioCobrado: Boolean,
    val golpesPinata: Int,
    val pinataRota: Boolean,
    /** La liga que subió de nivel al ganar el cartel; solo la trae `registrarMisionCompletada`. */
    val ligaSubida: Int? = null,
) {
    val completada: Boolean get() = ronda == null
    val premioDisponible: Boolean get() = completada && !premioCobrado

    /**
     * Contra quién se pelea esa misión hoy; `null` si no está en un cartel del nivel en juego o no se
     * puede pelear. Se saca de la cartelera y no de la navegación: así también sale al volver desde
     * el aviso de la sesión.
     */
    fun rivalDe(misionId: Int): Luchador? = opciones.firstOrNull { it.mision.id == misionId && !it.enDesventaja }?.rival
}

/** Reglas de la función y de la piñata de la semana. En iOS: constantes de `CatalogoCarteleras`. */
object ReglasCartelera {
    const val OPCIONES_POR_RONDA = 3

    /** Lo que suelta cada golpe a la piñata (uno por función ganada): lo de una misión más. */
    val RECOMPENSA_POR_GOLPE = RecompensaMision(puntosPoder = 20, monedas = 40)

    /** Pide constancia (5 de 7 días), no un día perfecto. */
    const val GOLPES_PINATA = 5
    val SOBRES_PINATA = listOf(Rareza.COMUN, Rareza.COMUN)
}

private val Mision.minutosConfigurados: Int?
    get() = configuracion.duracionSegundos?.let { ((it + 59) / 60).coerceAtLeast(1) }

/** Las misiones sin temporizador cuentan su tiempo típico. En iOS: `PeleaResuelta.minutos(de:)`. */
val Mision.minutosDeHabito: Int get() = minutosConfigurados ?: if (tipoMision == TipoMision.TOMAR_FOTO) 5 else 3

/** Qué hay que hacer para ganar, en pocas palabras. En iOS: `Mision.instruccionCorta`. */
val Mision.instruccionCorta: String
    get() {
        val c = configuracion
        val minutos = minutosConfigurados
        return when (tipoMision) {
            TipoMision.TIEMPO -> {
                val rato = minutos?.let { "$it min" } ?: "un rato"
                when (division) {
                    DivisionMision.LECTURA -> "Lee $rato"
                    DivisionMision.DEJAR_CELULAR -> "$rato sin celular"
                    DivisionMision.BIENESTAR_MENTAL -> "$rato de calma"
                    DivisionMision.CONECTAR -> "$rato con alguien"
                    DivisionMision.EJERCICIO -> "Muévete $rato"
                    DivisionMision.PROGRESO_PERSONAL -> "Practica $rato"
                    DivisionMision.JUEGOS_MENTALES, null -> "Aguanta $rato"
                }
            }
            TipoMision.MEDITACION -> minutos?.let { "Respira $it min" } ?: "Respira con calma"
            TipoMision.ACCIONES -> c.cantidadObjetivo?.let { if (it == 1) "Haz 1 repetición" else "Haz $it repeticiones" } ?: "Haz las repeticiones"
            TipoMision.LAGARTIJAS -> c.repeticionesObjetivo?.let { if (it == 1) "Haz 1 lagartija" else "Haz $it lagartijas" } ?: "Haz lagartijas"
            TipoMision.SECUENCIA -> "Memoriza la secuencia"
            TipoMision.ESCENA -> "Memoriza la escena"
            TipoMision.TOMAR_FOTO -> c.colorObjetivo?.let { "Fotografía algo ${it.lowercase()}" } ?: "Toma la foto"
            TipoMision.CARRERA -> c.distanciaObjetivoMetros?.let {
                "Corre ${BigDecimal.valueOf(it / 1000).stripTrailingZeros().toPlainString()} km"
            } ?: "Sal a correr"
            TipoMision.TRACKING -> "Se cuenta sola"
            TipoMision.OPERACIONES -> c.operacionesObjetivo?.let { "Resuelve $it cuentas" } ?: titulo
            TipoMision.LECTURAS, null -> titulo
        }
    }
