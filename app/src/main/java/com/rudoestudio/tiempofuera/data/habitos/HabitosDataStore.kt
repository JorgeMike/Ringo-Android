package com.rudoestudio.tiempofuera.data.habitos

import com.rudoestudio.tiempofuera.domain.carteleras.EstadoCartelera
import com.rudoestudio.tiempofuera.domain.carteleras.PinataSemanal
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagementRepository
import com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia
import com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabito
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabitoRepository
import com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos
import com.rudoestudio.tiempofuera.domain.habitos.Sugerencia
import com.rudoestudio.tiempofuera.domain.habitos.TipoSugerencia
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// Cómo se guardan en JSON el historial y el estado de hábitos (M15.11). Cambiar un nombre aquí
// rompe lo que ya está guardado en los teléfonos. Las fechas van en "yyyy-MM-dd".

@Serializable
data class HabitosMonitorGuardado(
    val segundosUso: Long = 0,
    val limiteAlcanzado: Boolean = false,
    val avisosPorHora: List<Int> = List(24) { 0 },
    val ultimoCuartoConUso: Int? = null,
) {
    // Un arreglo de otro tamaño (corrupto) no debe tronar las reglas que leen las 24 horas.
    fun aDominio() = HabitosMonitorDia(segundosUso, limiteAlcanzado, List(24) { avisosPorHora.getOrElse(it) { 0 } }, ultimoCuartoConUso)

    companion object {
        fun de(m: HabitosMonitorDia) = HabitosMonitorGuardado(m.segundosUso, m.limiteAlcanzado, m.avisosPorHora, m.ultimoCuartoConUso)
    }
}

@Serializable
data class HabitosAppGuardado(
    val abrioApp: Boolean = false,
    val comprasTiempoExtra: Int = 0,
    val comprasEnSueno: Int = 0,
    val misionesCompletadas: Map<String, Int> = emptyMap(),
    val misionesRendidas: Map<String, Int> = emptyMap(),
    val resistencias: Int = 0,
) {
    fun aDominio() = HabitosAppDia(abrioApp, comprasTiempoExtra, comprasEnSueno, misionesCompletadas, misionesRendidas, resistencias)

    companion object {
        fun de(a: HabitosAppDia) =
            HabitosAppGuardado(a.abrioApp, a.comprasTiempoExtra, a.comprasEnSueno, a.misionesCompletadas, a.misionesRendidas, a.resistencias)
    }
}

@Serializable
data class DiaHabitosGuardado(val monitor: HabitosMonitorGuardado? = null, val app: HabitosAppGuardado? = null)

/**
 * El historial de hábitos en una sola llave de DataStore (fecha → día), 60 días. En iOS:
 * `HistorialHabitosRepository` (una llave de UserDefaults por proceso y día en el App Group).
 */
@Singleton
class HistorialHabitosDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : HistorialHabitosRepository {
    private val serializador = MapSerializer(String.serializer(), DiaHabitosGuardado.serializer())

    override suspend fun actualizarMonitor(fecha: LocalDate, cambio: (HabitosMonitorDia) -> HabitosMonitorDia) =
        actualizar(fecha) { dia ->
            val anterior = dia.monitor?.aDominio()
            val nuevo = cambio(anterior ?: HabitosMonitorDia())
            if (nuevo == anterior) dia else dia.copy(monitor = HabitosMonitorGuardado.de(nuevo))
        }

    override suspend fun actualizarApp(fecha: LocalDate, cambio: (HabitosAppDia) -> HabitosAppDia) =
        actualizar(fecha) { dia ->
            val anterior = dia.app?.aDominio()
            val nuevo = cambio(anterior ?: HabitosAppDia())
            if (nuevo == anterior) dia else dia.copy(app = HabitosAppGuardado.de(nuevo))
        }

    override suspend fun ultimosDias(dias: Int, hasta: LocalDate): List<ResumenDiarioHabitos> {
        val guardado = almacen.leer(CLAVE, serializador).orEmpty()
        return (dias - 1 downTo 0).map { atras ->
            val fecha = hasta.minusDays(atras.toLong())
            val dia = guardado[fecha.toString()]
            ResumenDiarioHabitos(fecha, dia?.monitor?.aDominio(), dia?.app?.aDominio())
        }
    }

    private suspend fun actualizar(fecha: LocalDate, cambio: (DiaHabitosGuardado) -> DiaHabitosGuardado) {
        val clave = fecha.toString()
        val desde = fecha.minusDays(HistorialHabitosRepository.DIAS_CONSERVADOS).toString()
        almacen.actualizar(CLAVE, serializador) { guardado ->
            val actual = guardado.orEmpty()
            val anterior = actual[clave]
            val nuevo = cambio(anterior ?: DiaHabitosGuardado())
            // Sin cambios no se reescribe (el monitor llama cada pocos segundos).
            if (nuevo == anterior) {
                actual
            } else {
                // Las claves "yyyy-MM-dd" se ordenan igual que las fechas.
                actual.filterKeys { it >= desde } + (clave to nuevo)
            }
        }
    }

    private companion object {
        const val CLAVE = "habitos.historial"
    }
}

@Serializable
data class SugerenciaGuardada(val tipo: String, val nuevoLimiteMinutos: Int? = null, val hora: Int? = null, val otorgaSobre: Boolean = false) {
    fun aDominio(): Sugerencia? = TipoSugerencia.desdeClave(tipo)?.let { Sugerencia(it, nuevoLimiteMinutos, hora, otorgaSobre) }

    companion object {
        fun de(s: Sugerencia) = SugerenciaGuardada(s.tipo.clave, s.nuevoLimiteMinutos, s.hora, s.otorgaSobre)
    }
}

@Serializable
data class SugerenciaDelDiaGuardada(val fecha: String, val sugerencia: SugerenciaGuardada, val respondida: Boolean = false)

@Serializable
data class BonoHoraDificilGuardado(val misionId: Int, val fecha: String, val usado: Boolean = false)

@Serializable
data class EstadoCarteleraGuardado(
    val fecha: String,
    val opciones: List<List<String>>,
    val ganadas: List<String> = emptyList(),
    val premioCobrado: Boolean = false,
    val anteriores: List<String> = emptyList(),
) {
    fun aDominio() = EstadoCartelera(LocalDate.parse(fecha), opciones, ganadas, premioCobrado, anteriores)

    companion object {
        fun de(e: EstadoCartelera) = EstadoCarteleraGuardado(e.fecha.toString(), e.opciones, e.ganadas, e.premioCobrado, e.anteriores)
    }
}

@Serializable
data class PinataSemanalGuardada(val semana: String, val golpes: Int = 0, val rota: Boolean = false) {
    fun aDominio() = PinataSemanal(LocalDate.parse(semana), golpes, rota)

    companion object {
        fun de(p: PinataSemanal) = PinataSemanalGuardada(p.semana.toString(), p.golpes, p.rota)
    }
}

/** Todos opcionales: agregar un campo nuevo no debe reiniciar el estado (perder `ultimoSobrePorMeta` dejaría cobrar otra vez). */
@Serializable
data class EstadoEngagementGuardado(
    val sugerenciaDelDia: SugerenciaDelDiaGuardada? = null,
    val enfriamientos: Map<String, String> = emptyMap(),
    val limiteReferenciaMinutos: Int? = null,
    val limiteMinimoHistoricoMinutos: Int? = null,
    val ultimoSobrePorMeta: String? = null,
    val horaDificil: Int? = null,
    val bonoHoraDificil: BonoHoraDificilGuardado? = null,
    val ultimaResistenciaPremiada: String? = null,
    val resistenciaPorMostrar: Boolean = false,
    val ultimoResumenSemanal: String? = null,
    val sincronizacionHabitosDesactivada: Boolean = false,
    val ultimaSincronizacionHabitos: String? = null,
    val ultimoReemplazoCobrado: String? = null,
    val ultimaSalidaClara: String? = null,
    /** Claves de [Rareza] ("comun", "raro"…), como el rawValue de iOS. */
    val sobresPendientes: List<String> = emptyList(),
    val cartelera: EstadoCarteleraGuardado? = null,
    val pinataSemanal: PinataSemanalGuardada? = null,
) {
    fun aDominio() = EstadoEngagement(
        sugerenciaDelDia = sugerenciaDelDia?.let { s ->
            s.sugerencia.aDominio()?.let { EstadoEngagement.SugerenciaDelDia(LocalDate.parse(s.fecha), it, s.respondida) }
        },
        enfriamientos = enfriamientos.mapNotNull { (tipo, fecha) -> TipoSugerencia.desdeClave(tipo)?.let { it to LocalDate.parse(fecha) } }.toMap(),
        limiteReferenciaMinutos = limiteReferenciaMinutos,
        limiteMinimoHistoricoMinutos = limiteMinimoHistoricoMinutos,
        ultimoSobrePorMeta = ultimoSobrePorMeta?.let(LocalDate::parse),
        horaDificil = horaDificil,
        bonoHoraDificil = bonoHoraDificil?.let { EstadoEngagement.BonoHoraDificil(it.misionId, LocalDate.parse(it.fecha), it.usado) },
        ultimaResistenciaPremiada = ultimaResistenciaPremiada?.let(LocalDate::parse),
        resistenciaPorMostrar = resistenciaPorMostrar,
        ultimoResumenSemanal = ultimoResumenSemanal?.let(LocalDate::parse),
        sincronizacionHabitosDesactivada = sincronizacionHabitosDesactivada,
        ultimaSincronizacionHabitos = ultimaSincronizacionHabitos?.let(LocalDate::parse),
        ultimoReemplazoCobrado = ultimoReemplazoCobrado?.let(LocalDate::parse),
        ultimaSalidaClara = ultimaSalidaClara?.let(LocalDate::parse),
        sobresPendientes = sobresPendientes.mapNotNull(Rareza::desdeClave),
        cartelera = cartelera?.aDominio(),
        pinataSemanal = pinataSemanal?.aDominio(),
    )

    companion object {
        fun de(e: EstadoEngagement) = EstadoEngagementGuardado(
            sugerenciaDelDia = e.sugerenciaDelDia?.let { SugerenciaDelDiaGuardada(it.fecha.toString(), SugerenciaGuardada.de(it.sugerencia), it.respondida) },
            enfriamientos = e.enfriamientos.entries.associate { (tipo, fecha) -> tipo.clave to fecha.toString() },
            limiteReferenciaMinutos = e.limiteReferenciaMinutos,
            limiteMinimoHistoricoMinutos = e.limiteMinimoHistoricoMinutos,
            ultimoSobrePorMeta = e.ultimoSobrePorMeta?.toString(),
            horaDificil = e.horaDificil,
            bonoHoraDificil = e.bonoHoraDificil?.let { BonoHoraDificilGuardado(it.misionId, it.fecha.toString(), it.usado) },
            ultimaResistenciaPremiada = e.ultimaResistenciaPremiada?.toString(),
            resistenciaPorMostrar = e.resistenciaPorMostrar,
            ultimoResumenSemanal = e.ultimoResumenSemanal?.toString(),
            sincronizacionHabitosDesactivada = e.sincronizacionHabitosDesactivada,
            ultimaSincronizacionHabitos = e.ultimaSincronizacionHabitos?.toString(),
            ultimoReemplazoCobrado = e.ultimoReemplazoCobrado?.toString(),
            ultimaSalidaClara = e.ultimaSalidaClara?.toString(),
            sobresPendientes = e.sobresPendientes.map { it.clave },
            cartelera = e.cartelera?.let(EstadoCarteleraGuardado::de),
            pinataSemanal = e.pinataSemanal?.let(PinataSemanalGuardada::de),
        )
    }
}

/** En iOS: `EstadoEngagementRepository` (`UserDefaults`, solo lo usa la app). */
@Singleton
class EstadoEngagementDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : EstadoEngagementRepository {
    override suspend fun obtener(): EstadoEngagement = almacen.leer(CLAVE, EstadoEngagementGuardado.serializer())?.aDominio() ?: EstadoEngagement()

    override suspend fun guardar(estado: EstadoEngagement) =
        almacen.escribir(CLAVE, EstadoEngagementGuardado.serializer(), EstadoEngagementGuardado.de(estado))

    override suspend fun actualizar(cambio: (EstadoEngagement) -> EstadoEngagement) =
        almacen.actualizar(CLAVE, EstadoEngagementGuardado.serializer()) { guardado ->
            EstadoEngagementGuardado.de(cambio(guardado?.aDominio() ?: EstadoEngagement()))
        }

    private companion object {
        const val CLAVE = "habitos.estado"
    }
}

@Serializable
data class IntencionHabitoGuardada(val ancla: String, val minutoDelDia: Int)

/** El "¿cuándo y dónde?" de cada liga (M15.10), ligaId → plan. En iOS: `IntencionHabitoRepository` (una llave por liga). */
@Singleton
class IntencionHabitoDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : IntencionHabitoRepository {
    private val serializador = MapSerializer(String.serializer(), IntencionHabitoGuardada.serializer())

    override suspend fun obtener(ligaId: Int): IntencionHabito? = todas()[ligaId]

    override suspend fun todas(): Map<Int, IntencionHabito> =
        almacen.leer(CLAVE, serializador).orEmpty().mapNotNull { (id, g) ->
            val ligaId = id.toIntOrNull() ?: return@mapNotNull null
            IntencionHabito.Ancla.desdeClave(g.ancla)?.let { ligaId to IntencionHabito(it, g.minutoDelDia) }
        }.toMap()

    override suspend fun guardar(intencion: IntencionHabito, ligaId: Int) =
        almacen.actualizar(CLAVE, serializador) { (it ?: emptyMap()) + (ligaId.toString() to IntencionHabitoGuardada(intencion.ancla.clave, intencion.minutoDelDia)) }

    private companion object {
        const val CLAVE = "ligas.intencion"
    }
}
