package com.rudoestudio.tiempofuera.data.racha

import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.perfil.EventoRacha
import com.rudoestudio.tiempofuera.domain.perfil.EventoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.RachaReparable
import kotlinx.serialization.Serializable
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// Cómo se guardan en JSON. Cambiar un nombre aquí rompe lo que ya está guardado.

@Serializable
private data class EventoRachaGuardado(
    val perdida: Boolean,
    val dias: Int,
    val protectoresUsados: Int = 0,
    val protectoresRestantes: Int = 0,
) {
    fun aDominio(): EventoRacha =
        if (perdida) EventoRacha.Perdida(dias) else EventoRacha.Salvada(dias, protectoresUsados, protectoresRestantes)

    companion object {
        fun de(e: EventoRacha) = when (e) {
            is EventoRacha.Perdida -> EventoRachaGuardado(perdida = true, dias = e.dias)
            is EventoRacha.Salvada -> EventoRachaGuardado(false, e.dias, e.protectoresUsados, e.protectoresRestantes)
        }
    }
}

@Serializable
private data class RachaReparableGuardada(val dias: Int, val desde: String, val hasta: String, val dia: String) {
    fun aDominio() = RachaReparable(dias, LocalDate.parse(desde), LocalDate.parse(hasta), LocalDate.parse(dia))

    companion object {
        fun de(r: RachaReparable) = RachaReparableGuardada(r.dias, r.desde.toString(), r.hasta.toString(), r.dia.toString())
    }
}

/** El evento de racha que falta contar y la racha que se puede reparar hoy. En iOS: `EventoRachaRepository`. */
@Singleton
class EventoRachaDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : EventoRachaRepository {
    override suspend fun pendiente(): EventoRacha? = almacen.leer(CLAVE, EventoRachaGuardado.serializer())?.aDominio()

    override suspend fun guardar(evento: EventoRacha) = almacen.escribir(CLAVE, EventoRachaGuardado.serializer(), EventoRachaGuardado.de(evento))

    override suspend fun descartar() = almacen.borrar(CLAVE)

    override suspend fun reparable(): RachaReparable? = almacen.leer(CLAVE_REPARABLE, RachaReparableGuardada.serializer())?.aDominio()

    override suspend fun guardarReparable(reparable: RachaReparable) =
        almacen.escribir(CLAVE_REPARABLE, RachaReparableGuardada.serializer(), RachaReparableGuardada.de(reparable))

    override suspend fun descartarReparable() = almacen.borrar(CLAVE_REPARABLE)

    private companion object {
        const val CLAVE = "racha.eventoPendiente"
        const val CLAVE_REPARABLE = "racha.reparable"
    }
}
