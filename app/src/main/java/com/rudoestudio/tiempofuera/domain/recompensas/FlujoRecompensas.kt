package com.rudoestudio.tiempofuera.domain.recompensas

import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.luchadores.ResultadoRecoleccion
import com.rudoestudio.tiempofuera.domain.luchadores.ResultadoSubidaNivel
import com.rudoestudio.tiempofuera.domain.misiones.RecompensaMision
import com.rudoestudio.tiempofuera.domain.perfil.ActivarRachaUseCase

/**
 * Lo que dispara una celebración. En iOS: `RecompensaFlowType`. La lucha ganada no se pide
 * sola: sale dentro de [NivelLiga].
 */
sealed interface FlujoRecompensa {
    /** Abrir un sobre (tienda, onboarding). */
    data class SobrePersonaje(val rareza: Rareza) : FlujoRecompensa

    /** La piñata de la tienda: se rompe y luego se abren sus sobres, de menor a mayor rareza. */
    data class Pinata(val rarezas: List<Rareza>) : FlujoRecompensa

    /** Primera misión del día: racha y luego la misión completada. */
    data class RachaActivada(
        val diasDeRacha: Int,
        val recompensaMision: RecompensaMision,
        val protectorGanado: Boolean = false,
        /** Al final sigue la piñata de la semana: con esta misión se ganó la función del día. */
        val golpePinata: Boolean = false,
    ) : FlujoRecompensa

    data class MisionCompletada(val recompensaMision: RecompensaMision, val golpePinata: Boolean = false) : FlujoRecompensa

    /** La piñata de la semana de la cartelera: un golpe por función ganada (M16.5). */
    data object PinataSemanal : FlujoRecompensa

    /** Subida de nivel comprada con puntos de poder (colección de luchadores). */
    data class SubidaNivel(val resultado: ResultadoSubidaNivel, val luchador: Luchador) : FlujoRecompensa

    /**
     * Se cobró un nivel de liga: si fue una barrera, primero "¡Lucha ganada!" ([lucha]);
     * luego la subida del luchador (si subió con el poder del nivel) y al final sus sobres,
     * con piñata si son varios. En iOS: `.luchaGanada`, `.subidaNivel(..., recompensaPendiente:)`
     * y `RecompensaFlowType.paraRecompensa`.
     */
    data class NivelLiga(
        val sobres: List<Rareza>,
        val subida: ResultadoSubidaNivel?,
        val luchador: Luchador,
        val lucha: PantallaRecompensa.LuchaGanada? = null,
    ) : FlujoRecompensa

    companion object {
        /** Al reclamar una misión. En iOS: `MainTabView.onChange(of: misionActiva)`. */
        fun alCompletarMision(rachaActivada: Boolean, diasDeRacha: Int, recompensa: RecompensaMision, protectorGanado: Boolean = false, golpePinata: Boolean = false): FlujoRecompensa =
            if (rachaActivada) RachaActivada(diasDeRacha, recompensa, protectorGanado, golpePinata) else MisionCompletada(recompensa, golpePinata)

        /**
         * Al cobrar un nivel; `null` si no hay nada que festejar. Con un solo sobre su rareza
         * se sortea por nivel, como iOS (`Rareza.calcularRareza(paraNivel:)`).
         */
        fun alCobrarNivel(
            sobres: List<Rareza>,
            nivelId: Int,
            subida: ResultadoSubidaNivel?,
            luchador: Luchador,
            lucha: PantallaRecompensa.LuchaGanada? = null,
        ): FlujoRecompensa? {
            val rarezas = if (sobres.size == 1) listOf(Rareza.calcularRareza(nivelId)) else sobres.sorted()
            val subio = subida?.takeIf { it.subioDeNivel }
            return if (lucha == null && subio == null && rarezas.isEmpty()) null else NivelLiga(rarezas, subio, luchador, lucha)
        }
    }
}

/** Cada pantalla del flujo. En iOS: las rutas de `RecompensaFlowCoordinator`. */
sealed interface PantallaRecompensa {
    data class Sobre(val rareza: Rareza) : PantallaRecompensa

    data class RachaActivada(val diasDeRacha: Int, val recompensaMision: RecompensaMision, val protectorGanado: Boolean = false) : PantallaRecompensa

    data class MisionCompletada(val recompensaMision: RecompensaMision) : PantallaRecompensa

    /** Un sobre trajo un luchador repetido y subió de nivel (o de rareza). */
    data class SubidaNivel(val resultado: ResultadoSubidaNivel, val luchador: Luchador?) : PantallaRecompensa

    /** Varios sobres: se rompe la piñata y luego se abren uno por uno. En iOS: `PinataView` (M7.3). */
    data class Pinata(val rarezas: List<Rareza>) : PantallaRecompensa

    /** La de la semana: se le pega si hay función ganada; si se rompe, siguen sus sobres. */
    data object PinataSemanal : PantallaRecompensa

    /** Se ganó la pelea de una barrera. En iOS: `LuchaGanadaView` (M7.6). */
    data class LuchaGanada(val recompensa: RecompensaNivel, val luchador: Luchador, val rival: Luchador?) : PantallaRecompensa
}

/**
 * En qué pantalla va la celebración y qué sigue. Inmutable: cada evento regresa el estado
 * nuevo, y [pantalla] `null` es que ya terminó. [paso] cambia en cada pantalla (aunque se
 * repita el tipo, p. ej. dos sobres seguidos) para reiniciar sus animaciones. En iOS:
 * `RecompensaFlowCoordinator`.
 */
data class EstadoRecompensas(
    val pantalla: PantallaRecompensa?,
    val sobresPendientes: List<Rareza> = emptyList(),
    /** Lo que va antes de abrir los sobres (subida de nivel, piñata). */
    val antesDeSobres: List<PantallaRecompensa> = emptyList(),
    /** Después de todo lo demás, el golpe a la piñata de la semana. En iOS: `revisarPinataAlTerminar`. */
    val golpePinataAlFinal: Boolean = false,
    val paso: Int = 0,
) {
    val terminado: Boolean get() = pantalla == null

    /** El sobre no se pudo abrir: se sigue como si no hubiera sido repetido. */
    fun sobreConError(): EstadoRecompensas = siguienteSobre()

    /** Se recolectó el luchador; si era repetido, primero se festeja la subida de nivel. */
    fun sobreRecolectado(luchador: Luchador, resultado: ResultadoRecoleccion): EstadoRecompensas =
        if (!resultado.esDuplicado) siguienteSobre() else ir(PantallaRecompensa.SubidaNivel(resultado.comoSubidaNivel(), luchador))

    /** "Continuar" en racha, misión completada, subida de nivel o lucha ganada; o la piñata ya rota. */
    fun continuar(): EstadoRecompensas = when (val p = pantalla) {
        is PantallaRecompensa.RachaActivada -> ir(PantallaRecompensa.MisionCompletada(p.recompensaMision))
        // Después de la misión sigue el sobre por constancia, si la racha lo ganó (M15.10).
        is PantallaRecompensa.SubidaNivel, is PantallaRecompensa.LuchaGanada, is PantallaRecompensa.Pinata, is PantallaRecompensa.MisionCompletada -> siguienteSobre()
        is PantallaRecompensa.Sobre, is PantallaRecompensa.PinataSemanal, null -> ir(null)
    }

    /** Se cerró la piñata de la semana; [sobres] son los que soltó si se rompió. */
    fun pinataSemanalTerminada(sobres: List<Rareza>): EstadoRecompensas = copy(sobresPendientes = sobres.sorted()).siguienteSobre()

    private fun siguienteSobre(): EstadoRecompensas = when {
        antesDeSobres.isNotEmpty() -> copy(antesDeSobres = antesDeSobres.drop(1)).ir(antesDeSobres.first())
        sobresPendientes.isNotEmpty() -> copy(sobresPendientes = sobresPendientes.drop(1)).ir(PantallaRecompensa.Sobre(sobresPendientes.first()))
        golpePinataAlFinal -> copy(golpePinataAlFinal = false).ir(PantallaRecompensa.PinataSemanal)
        else -> ir(null)
    }

    private fun ir(siguiente: PantallaRecompensa?) = copy(pantalla = siguiente, paso = paso + 1)

    companion object {
        fun iniciar(flujo: FlujoRecompensa): EstadoRecompensas = when (flujo) {
            is FlujoRecompensa.SobrePersonaje -> EstadoRecompensas(PantallaRecompensa.Sobre(flujo.rareza))
            is FlujoRecompensa.Pinata -> flujo.rarezas.sorted().let { EstadoRecompensas(PantallaRecompensa.Pinata(it), sobresPendientes = it) }
            is FlujoRecompensa.RachaActivada -> EstadoRecompensas(
                PantallaRecompensa.RachaActivada(flujo.diasDeRacha, flujo.recompensaMision, flujo.protectorGanado),
                sobresPendientes = listOfNotNull(ActivarRachaUseCase.sobreDeRacha(flujo.diasDeRacha)),
                golpePinataAlFinal = flujo.golpePinata,
            )
            is FlujoRecompensa.MisionCompletada -> EstadoRecompensas(PantallaRecompensa.MisionCompletada(flujo.recompensaMision), golpePinataAlFinal = flujo.golpePinata)
            is FlujoRecompensa.PinataSemanal -> EstadoRecompensas(PantallaRecompensa.PinataSemanal)
            is FlujoRecompensa.SubidaNivel -> EstadoRecompensas(PantallaRecompensa.SubidaNivel(flujo.resultado, flujo.luchador))
            // Todo lo del nivel va en fila: lucha, subida, piñata y los sobres.
            is FlujoRecompensa.NivelLiga -> EstadoRecompensas(
                pantalla = null,
                sobresPendientes = flujo.sobres,
                antesDeSobres = listOfNotNull(
                    flujo.lucha,
                    flujo.subida?.let { PantallaRecompensa.SubidaNivel(it, flujo.luchador) },
                    PantallaRecompensa.Pinata(flujo.sobres).takeIf { flujo.sobres.size > 1 },
                ),
            ).siguienteSobre().copy(paso = 0)
        }
    }
}

/** Un sobre no gasta puntos: se reporta 0. En iOS: `ResultadoRecoleccion.comoResultadoSubidaNivel()`. */
fun ResultadoRecoleccion.comoSubidaNivel() = ResultadoSubidaNivel(
    luchadorId = luchadorId,
    puntosPoderAnterior = puntosPoderAnterior,
    puntosPoderNuevo = puntosPoderNuevo,
    nivelAnterior = nivelAnterior,
    nivelNuevo = nivelNuevo,
    rarezaAnterior = rarezaAnterior,
    rarezaNueva = rarezaNueva,
    puntosGastados = 0,
)
