package com.rudoestudio.tiempofuera.domain

import com.rudoestudio.tiempofuera.domain.sincronizacion.RegistroSubidas
import com.rudoestudio.tiempofuera.domain.perfil.RachaReparable
import com.rudoestudio.tiempofuera.domain.perfil.EventoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.EventoRacha
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import com.rudoestudio.tiempofuera.domain.misiones.EsperaMisionesRepository
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_LUCHADORES
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoUsuarioLiga
import com.rudoestudio.tiempofuera.domain.luchadores.ErrorSubidaNivel
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.LuchadorRepository
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.onboarding.LuchadorProgresoRemoto
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilOnboardingExistente
import com.rudoestudio.tiempofuera.domain.onboarding.ProgresoLigaRemoto
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRacha
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.PerfilActualizado
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiario
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import com.rudoestudio.tiempofuera.domain.perfil.PropositoUsuario
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.perfil.UserProfile
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.servicios.CanalNotificacion
import com.rudoestudio.tiempofuera.domain.servicios.NotificationService
import com.rudoestudio.tiempofuera.domain.sincronizacion.ActualizacionPerfil
import com.rudoestudio.tiempofuera.domain.sincronizacion.ProgresoUsuarioRemoto
import com.rudoestudio.tiempofuera.domain.sincronizacion.SincronizacionProgreso
import com.rudoestudio.tiempofuera.domain.sincronizacion.UserApiRepository
import com.rudoestudio.tiempofuera.domain.tienda.TiempoExtraApps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

// Repositorios en memoria para probar los casos de uso sin Room ni red. Equivalen al
// `AppContainer.createPreviewContainer()` y a los mocks de Ringo-iOSTests.

val ZONA: ZoneId = ZoneId.of("America/Mexico_City")

/** Un reloj parado en [fecha] a la [hora] local. */
fun reloj(fecha: LocalDate = LocalDate.of(2026, 11, 13), hora: Int = 12, minuto: Int = 0): Clock =
    Clock.fixed(LocalDateTime.of(fecha, LocalTime.of(hora, minuto)).atZone(ZONA).toInstant(), ZONA)

fun perfilBase(luchador: Luchador = CATALOGO_LUCHADORES.first { it.id == 0 }) = UserProfile(
    email = "", personalidadId = TipoPersonalidad.DIPLOMATICO, puntosPoder = 0, monedas = 0, diasRacha = 0,
    luchadorSeleccionado = luchador, progresoLigas = emptyList(), proposito = PropositoUsuario.DEJAR_CELULAR,
    divisionesSeleccionadas = emptySet(), tiempoInicial = 0, tiempoMaxUso = 0, horaInicioDia = 0, horaFinDia = 0, colchonInicioFin = 0,
)

class PerfilesFake(inicial: UserProfile = perfilBase()) : UserProfileRepository {
    private val estado = MutableStateFlow(inicial)
    var actual: UserProfile
        get() = estado.value
        set(valor) { estado.value = valor }

    override val perfil: Flow<UserProfile> = estado

    override suspend fun obtenerPerfil(): UserProfile = estado.value

    override suspend fun guardarPerfil(perfil: UserProfile) {
        estado.value = perfil
    }
}

class HistoricoFake : HistoricoRachaRepository {
    val registros = mutableMapOf<LocalDate, HistoricoRacha>()

    override suspend fun obtenerRegistro(fecha: LocalDate) = registros[fecha]

    override suspend fun guardarRegistro(registro: HistoricoRacha) {
        registros[registro.fecha] = registro
    }

    override suspend fun obtenerTodosLosRegistros() = registros.values.sortedBy { it.fecha }
}

class NotificacionesFake : NotificationService {
    val canceladas = mutableListOf<String>()
    val mostradas = mutableListOf<Pair<String, String>>() // id, cuerpo

    override fun mostrar(id: String, titulo: String, cuerpo: String, canal: CanalNotificacion, deepLink: String?) {
        mostradas += id to cuerpo
    }

    /** Las que siguen programadas: cancelar las quita. */
    val programadas = linkedMapOf<String, Instant>()

    /** El enlace de cada programada que lo trae. */
    val enlaces = mutableMapOf<String, String>()

    /** Título y cuerpo de cada programada. */
    val textos = mutableMapOf<String, Pair<String, String>>()

    override fun programarNotificacion(
        id: String,
        titulo: String,
        cuerpo: String,
        fecha: Instant,
        canal: CanalNotificacion,
        deepLink: String?,
    ) {
        programadas[id] = fecha
        textos[id] = titulo to cuerpo
        deepLink?.let { enlaces[id] = it }
    }

    override fun cancelarNotificacion(id: String) {
        canceladas += id
        programadas.remove(id)
    }
}

class SuenoFake(var configuracion: ConfiguracionHabitoSueno? = null) : ConfiguracionHabitoSuenoRepository {
    override suspend fun obtenerConfiguracionHabitoSueno() = configuracion

    override suspend fun guardarConfiguracionHabitoSueno(configuracion: ConfiguracionHabitoSueno) {
        this.configuracion = configuracion
    }

    override suspend fun eliminarConfiguracionHabitoSueno() {
        configuracion = null
    }
}

class ApiFake(var perfilRemoto: PerfilOnboardingExistente? = null) : UserApiRepository {
    var falla: Exception? = null
    val luchadoresActualizados = mutableListOf<Luchador>()

    private fun revisar() = falla?.let { throw it }

    override suspend fun obtenerPerfil(): PerfilOnboardingExistente {
        revisar()
        return perfilRemoto ?: throw IOException("sin perfil")
    }

    override suspend fun actualizarPerfil(cambios: ActualizacionPerfil): PerfilActualizado {
        revisar()
        return PerfilActualizado(
            cambios.proposito, cambios.personalidad, cambios.divisionesSeleccionadas, cambios.tiempoInicial,
            cambios.horaInicioDia, cambios.horaFinDia, cambios.colchonUso, cambios.onboardingCompletado,
        )
    }

    override suspend fun actualizarLuchador(luchador: Luchador) {
        revisar()
        luchadoresActualizados += luchador
    }

    var sincronizaciones = 0

    override suspend fun sincronizar(sincronizacion: SincronizacionProgreso): SincronizacionProgreso {
        sincronizaciones++
        revisar()
        return sincronizacion
    }

    var cuentaBorrada = false
    val consentimientos = mutableListOf<Pair<String, String>>()

    override suspend fun borrarCuenta() {
        revisar()
        cuentaBorrada = true
    }

    override suspend fun registrarConsentimiento(tratamiento: String, versionAviso: String) {
        revisar()
        consentimientos += tratamiento to versionAviso
    }
}

/** Mismas reglas que `LuchadorRepositoryRoom`, sobre un mapa. */
class LuchadoresFake : LuchadorRepository {
    val luchadores = CATALOGO_LUCHADORES.associateBy { it.id }.toMutableMap()

    override suspend fun obtenerTodos() = luchadores.values.sortedBy { it.id }

    override suspend fun obtenerPorId(id: Int) = luchadores[id]

    override suspend fun rarezaDeOrigen(id: Int) = CATALOGO_LUCHADORES.firstOrNull { it.id == id }?.rareza

    override suspend fun obtenerInventario() = obtenerTodos().filter { it.cantidad > 0 }

    override suspend fun recolectarLuchador(luchadorId: Int, nuevoNivel: Int) {
        val l = luchadores[luchadorId] ?: return
        luchadores[luchadorId] = l.copy(cantidad = l.cantidad + 1, nivel = nuevoNivel, rareza = Rareza.paraNivel(nuevoNivel))
    }

    override suspend fun subirNivel(luchadorId: Int, nuevoNivel: Int) {
        val l = luchadores[luchadorId] ?: throw ErrorSubidaNivel.LuchadorNoEncontrado
        luchadores[luchadorId] = l.copy(nivel = nuevoNivel, rareza = Rareza.paraNivel(nuevoNivel))
    }

    override suspend fun sumarPuntosPoder(luchadorId: Int, puntos: Int) {
        if (puntos <= 0) return
        val l = luchadores[luchadorId] ?: throw ErrorSubidaNivel.LuchadorNoEncontrado
        luchadores[luchadorId] = l.sumarPuntosPoder(puntos)
    }

    override suspend fun sembrar(desde: List<LuchadorProgresoRemoto>) {
        desde.forEach { r ->
            val l = luchadores[r.luchadorId] ?: return@forEach
            luchadores[r.luchadorId] = l.copy(
                cantidad = r.cantidad, nivel = r.nivel, puntosPoder = r.puntosPoder,
                rareza = Rareza.desdeClave(r.rareza) ?: Rareza.paraNivel(r.nivel), skinEquipada = r.skinEquipada,
            )
        }
    }

    override suspend fun obtenerParaSincronizar() = obtenerInventario().map {
        LuchadorProgresoRemoto(it.id, it.cantidad, it.nivel, it.puntosPoder, it.rareza.clave, it.skinEquipada, null)
    }
}

class ProgresoLigasFake : ProgresoLigaRepository {
    val progresos = mutableMapOf<Int, ProgresoUsuarioLiga>()

    override suspend fun obtenerProgreso(ligaId: Int) = progresos[ligaId]

    override suspend fun guardarProgreso(progreso: ProgresoUsuarioLiga) {
        progresos[progreso.ligaId] = progreso.copy(progresoMisionesDiarias = emptyList())
    }

    override suspend fun sembrar(desde: List<ProgresoLigaRemoto>) {
        progresos.clear()
        desde.forEach { progresos[it.ligaId] = ProgresoUsuarioLiga(it.ligaId, it.totalExp, it.nivelActualId, it.nivelesDesbloqueados) }
    }

    override suspend fun obtenerParaSincronizar() =
        progresos.values.map { ProgresoLigaRemoto(it.ligaId, it.totalExp, it.nivelActualId, it.nivelesDesbloqueados) }
}

class ProgresoDiarioFake : ProgresoDiarioRepository {
    val dias = mutableMapOf<LocalDate, ProgresoDiario>()

    override suspend fun obtenerProgreso(fecha: LocalDate) = dias[fecha]

    override suspend fun obtenerHistorico() = dias.values.sortedBy { it.dia }

    override suspend fun guardarProgreso(progreso: ProgresoDiario) {
        dias[progreso.dia] = progreso
    }
}

class JugadasFake : com.rudoestudio.tiempofuera.domain.misiones.JugadasMinijuegoRepository {
    private val partidas = mutableMapOf<Pair<Int, LocalDate>, Int>()

    override suspend fun jugadas(misionId: Int, dia: LocalDate) = partidas[misionId to dia] ?: 0

    override suspend fun registrar(misionId: Int, dia: LocalDate) {
        partidas.merge(misionId to dia, 1, Int::plus)
    }
}

/** La cartelera con el catálogo real y lo demás de mentiras. */
fun carteleraDePrueba(
    perfiles: PerfilesFake,
    reloj: Clock,
    estado: EstadoEngagementFake = EstadoEngagementFake(),
    progresoLigas: ProgresoLigasFake = ProgresoLigasFake(),
    expDiaria: ExpDiariaFake = ExpDiariaFake(),
    luchadores: LuchadoresFake = LuchadoresFake(),
): com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase {
    val misiones = com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo()
    return com.rudoestudio.tiempofuera.domain.carteleras.CarteleraDelDiaUseCase(
        com.rudoestudio.tiempofuera.data.catalogo.CartelesCatalogo(), estado, misiones, luchadores, perfiles,
        com.rudoestudio.tiempofuera.data.ligas.LigaRepositoryCatalogo(luchadores, misiones),
        com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase(progresoLigas, expDiaria, reloj),
        HistorialHabitosFake(), reloj, kotlin.random.Random(7),
    )
}

/**
 * Tiempo extra en memoria. [bloqueo] es lo que se puede levantar (por defecto, el límite de
 * distracción); [otorgados] solo junta los confirmados (ya cobrados).
 */
class TiempoExtraFake(
    var activo: Boolean = false,
    var bloqueo: com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra? =
        com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra("distraccion", esHorarioSueno = false),
) : TiempoExtraApps {
    val otorgados = mutableListOf<Pair<String, Int>>()
    val desbloqueos = mutableListOf<com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra>()
    val revertidos = mutableListOf<String>()
    val compras = mutableListOf<Instant>()

    override suspend fun bloqueoActual() = bloqueo

    override suspend fun tieneTiempoExtraActivo(grupoId: String) = activo

    override suspend fun otorgarTiempoExtra(bloqueo: com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra, segundos: Int) {
        desbloqueos += bloqueo
    }

    override suspend fun revertirTiempoExtra(grupoId: String) {
        revertidos += grupoId
    }

    override suspend fun confirmarTiempoExtra(grupoId: String, segundos: Int, fecha: Instant) {
        otorgados += grupoId to segundos
        compras += fecha
    }

    override suspend fun comprasTiempoExtra(desde: Instant) = compras.count { !it.isBefore(desde) }
}

class EsperasFake : EsperaMisionesRepository {
    val ultimas = mutableMapOf<Int, Instant>()

    override suspend fun ultimaVez(misionId: Int) = ultimas[misionId]

    override suspend fun registrar(misionId: Int, fecha: Instant) {
        ultimas[misionId] = fecha
    }
}

class ExpDiariaFake : ExpDiariaLigaRepository {
    val dias = mutableMapOf<Pair<Int, LocalDate>, Double>()

    override suspend fun ganado(ligaId: Int, dia: LocalDate) = dias[ligaId to dia] ?: 0.0

    override suspend fun sumar(exp: Double, ligaId: Int, dia: LocalDate) {
        dias[ligaId to dia] = ganado(ligaId, dia) + exp
    }
}

class EventosRachaFake : EventoRachaRepository {
    var evento: EventoRacha? = null
    var reparable: RachaReparable? = null

    override suspend fun pendiente() = evento

    override suspend fun guardar(evento: EventoRacha) {
        this.evento = evento
    }

    override suspend fun descartar() {
        evento = null
    }

    override suspend fun reparable() = reparable

    override suspend fun guardarReparable(reparable: RachaReparable) {
        this.reparable = reparable
    }

    override suspend fun descartarReparable() {
        reparable = null
    }
}

class LigasDesbloqueadasFake(var ids: Set<Int>? = null) : com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository {
    override suspend fun obtener() = ids

    override suspend fun guardar(ids: Set<Int>) {
        this.ids = ids
    }
}

/** Historial de hábitos en memoria. En iOS: `HistorialHabitosFake`. */
class HistorialHabitosFake : com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository {
    val monitor = mutableMapOf<LocalDate, com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia>()
    val app = mutableMapOf<LocalDate, com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia>()

    override suspend fun actualizarMonitor(
        fecha: LocalDate,
        cambio: (com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia) -> com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia,
    ) {
        monitor[fecha] = cambio(monitor[fecha] ?: com.rudoestudio.tiempofuera.domain.habitos.HabitosMonitorDia())
    }

    override suspend fun actualizarApp(
        fecha: LocalDate,
        cambio: (com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia) -> com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia,
    ) {
        app[fecha] = cambio(app[fecha] ?: com.rudoestudio.tiempofuera.domain.habitos.HabitosAppDia())
    }

    override suspend fun ultimosDias(dias: Int, hasta: LocalDate) = (dias - 1 downTo 0).map { atras ->
        val fecha = hasta.minusDays(atras.toLong())
        com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos(fecha, monitor[fecha], app[fecha])
    }
}

/** Estado de hábitos en memoria. En iOS: `EstadoEngagementEnMemoria`. */
class EstadoEngagementFake : com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagementRepository {
    var estado = com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement()
    override suspend fun obtener() = estado
    override suspend fun guardar(estado: com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement) { this.estado = estado }
    override suspend fun actualizar(
        cambio: (com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement) -> com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagement,
    ) { estado = cambio(estado) }
}

/** API de hábitos en memoria. En iOS: `HabitosAPIFake` (de `SincronizacionHabitosTests`). */
class HabitosApiFake : com.rudoestudio.tiempofuera.domain.habitos.HabitosApiRepository {
    var falla = false
    var remotos: List<com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos> = emptyList()
    val envios = mutableListOf<List<com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos>>()

    override suspend fun guardar(dias: List<com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos>) {
        if (falla) throw com.rudoestudio.tiempofuera.domain.sincronizacion.ErrorApi.SinConexion()
        envios += dias
    }

    override suspend fun obtener(): List<com.rudoestudio.tiempofuera.domain.habitos.ResumenDiarioHabitos> {
        if (falla) throw com.rudoestudio.tiempofuera.domain.sincronizacion.ErrorApi.SinConexion()
        return remotos
    }
}

class RegistroSubidasFake : RegistroSubidas {
    var huella: String? = null
    override suspend fun ultimaHuella() = huella
    override suspend fun recordar(huella: String) { this.huella = huella }
}
