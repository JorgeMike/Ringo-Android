package com.rudoestudio.tiempofuera.domain.carteleras

import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagementRepository
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.domain.ligas.AvanzarNivelLigaUseCase
import com.rudoestudio.tiempofuera.domain.ligas.LigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.expDeHabito
import com.rudoestudio.tiempofuera.domain.ligas.ligaId
import com.rudoestudio.tiempofuera.domain.luchadores.Luchador
import com.rudoestudio.tiempofuera.domain.luchadores.LuchadorRepository
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.MotorDeMisiones
import com.rudoestudio.tiempofuera.domain.misiones.ObtenerMinijuegosUseCase
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** Los carteles escritos a mano en iOS; los da `data/catalogo`. */
interface CartelesRepository {
    fun todos(): List<CartelPelea>
}

/**
 * La función del día: Apertura → Semifinal → Estelar, con 3 carteles por nivel; ganar cualquiera
 * desbloquea los del siguiente. En iOS: `CarteleraDelDiaUseCase` (M16.2).
 *
 * Es `@Singleton` con candado porque la leen Inicio y las recompensas: dos lecturas a la vez el
 * primer momento del día sortearían carteles distintos.
 */
@Singleton
class CarteleraDelDiaUseCase @Inject constructor(
    private val carteles: CartelesRepository,
    private val engagement: EstadoEngagementRepository,
    private val misiones: MisionRepository,
    private val luchadores: LuchadorRepository,
    private val perfiles: UserProfileRepository,
    private val ligas: LigaRepository,
    private val avanzarNivelLiga: AvanzarNivelLigaUseCase,
    private val historial: HistorialHabitosRepository,
    private val reloj: Clock,
    private val azar: Random,
) {
    private val candado = Mutex()

    private val _cambios = MutableStateFlow(0)

    /** Cambia al ganar un cartel o pegarle a la piñata: Inicio sigue abierto debajo de la celebración. */
    val cambios: StateFlow<Int> = _cambios.asStateFlow()

    /** El nivel en juego con sus 3 carteles (se sortean una vez por nivel y día), lo ganado y el premio. */
    suspend fun obtener(): CarteleraDelDia = candado.withLock { resolver(estadoDeHoy()) }

    /**
     * Si la misión es de uno de los carteles del nivel en juego, lo gana, cuenta como el día
     * cumplido de su liga y desbloquea los carteles del siguiente nivel.
     */
    suspend fun registrarMisionCompletada(misionId: Int): CarteleraDelDia = candado.withLock {
        val estado = estadoDeHoy()
        val ganado = estado.opciones.getOrNull(estado.ronda)?.mapNotNull(::cartel)?.firstOrNull { it.misionId == misionId }
        val mision = misiones.obtenerPorId(misionId)
        if (ganado == null || mision == null || enDesventaja(ganado, tipoUsuario())) return@withLock resolver(estado)

        var nuevo = estado.copy(ganadas = estado.ganadas + ganado.id)
        RolPelea.entries.getOrNull(nuevo.ronda)?.let { siguiente ->
            val evitar = (nuevo.anteriores + nuevo.opciones.flatten()).toSet()
            nuevo = nuevo.copy(opciones = nuevo.opciones + listOf(sortear(siguiente, evitar)))
        }
        guardar(nuevo)

        val ligaSubida = mision.division?.ligaId?.takeIf { avanzarNivelLiga(it, expDeHabito(mision.minutosDeHabito.toDouble()).toDouble()) != null }
        _cambios.update { it + 1 }
        resolver(nuevo).copy(ligaSubida = ligaSubida)
    }

    /**
     * Cobra la función completa: un golpe a la piñata de la semana, que suelta energía y poder (y
     * sus sobres, si con ese golpe se rompe). `null` si no hay función completa sin cobrar.
     */
    suspend fun cobrarPremio(): PremioFuncion? = candado.withLock {
        val guardado = engagement.obtener()
        val estado = guardado.cartelera?.takeIf { it.fecha == hoy() && it.ronda >= RolPelea.entries.size && !it.premioCobrado }
            ?: return@withLock null

        val recompensa = ReglasCartelera.RECOMPENSA_POR_GOLPE
        perfiles.guardarPerfil(perfiles.obtenerPerfil().agregarRecompensa(recompensa, reloj.instant()))

        val antes = pinataDeEstaSemana(guardado.pinataSemanal)
        val golpes = antes.golpes + 1
        val laRompe = !antes.rota && golpes >= ReglasCartelera.GOLPES_PINATA
        val sobres = if (laRompe) ReglasCartelera.SOBRES_PINATA else null
        engagement.actualizar {
            it.copy(
                cartelera = estado.copy(premioCobrado = true),
                pinataSemanal = antes.copy(golpes = golpes, rota = antes.rota || laRompe),
                // Quedan pendientes: si la app se cierra antes de abrirlos, la tienda los vuelve a ofrecer.
                sobresPendientes = it.sobresPendientes + sobres.orEmpty(),
            )
        }
        _cambios.update { it + 1 }
        PremioFuncion(recompensa, golpes, sobres)
    }

    // region Estado del día

    private fun hoy(): LocalDate = LocalDate.now(reloj)

    /** La piñata guardada si es de esta semana; si no, una nueva sin golpes. */
    private fun pinataDeEstaSemana(guardada: PinataSemanal?): PinataSemanal {
        val semana = inicioDeSemana(hoy())
        return guardada?.takeIf { it.semana == semana } ?: PinataSemanal(semana)
    }

    private suspend fun estadoDeHoy(): EstadoCartelera {
        val guardado = engagement.obtener().cartelera
        // Si un cartel ya no existe (cambió el catálogo), la función se vuelve a armar.
        if (guardado != null && guardado.fecha == hoy() && guardado.opciones.isNotEmpty() &&
            guardado.opciones.flatten().all { cartel(it) != null }
        ) {
            return guardado
        }
        val anteriores = guardado?.opciones.orEmpty().flatten()
        val nuevo = EstadoCartelera(hoy(), listOf(sortear(RolPelea.APERTURA, anteriores.toSet())), anteriores = anteriores)
        guardar(nuevo)
        return nuevo
    }

    private suspend fun guardar(estado: EstadoCartelera) = engagement.actualizar { it.copy(cartelera = estado) }

    /**
     * 3 carteles del nivel, ponderados por los intereses del onboarding (y lo que se completa o
     * abandona), de actividades distintas y sin repetir lo que ya se ofreció.
     */
    private suspend fun sortear(rol: RolPelea, evitar: Set<String>): List<String> {
        val perfil = perfiles.obtenerPerfil()
        val pesos = MotorDeMisiones.calcularPesos(
            perfil, historial = historial.ultimosDias(DIAS_APRENDIZAJE, hoy()),
        )
        val porId = misiones.obtenerMisiones().associateBy { it.id }
        fun division(cartel: CartelPelea): DivisionMision? = porId[cartel.misionId]?.division

        // Los minijuegos de memoria ya están fijos en Inicio: no se sortean.
        val delNivel = carteles.todos().filter { cartel ->
            val mision = porId[cartel.misionId]
            cartel.rol == rol && mision != null && mision.tipoMision !in ObtenerMinijuegosUseCase.TIPOS
        }
        val frescos = delNivel.filter { it.id !in evitar }
        val candidatos = (if (frescos.size >= ReglasCartelera.OPCIONES_POR_RONDA) frescos else delNivel).toMutableList()

        val elegidos = mutableListOf<CartelPelea>()
        val usadas = mutableSetOf<DivisionMision>()
        while (elegidos.size < ReglasCartelera.OPCIONES_POR_RONDA && candidatos.isNotEmpty()) {
            // Primero actividades distintas; si ya no quedan, se permite repetir.
            val variados = candidatos.filter { division(it) !in usadas }
            val elegido = alAzar(variados.ifEmpty { candidatos }) { maxOf(division(it)?.let(pesos::get) ?: 1.0, PESO_MINIMO) }
            elegidos += elegido
            candidatos -= elegido
            division(elegido)?.let { usadas += it }
        }
        // Siempre queda al menos un cartel que el luchador del usuario puede pelear.
        val tipo = perfil.luchadorSeleccionado.tipo
        if (elegidos.isNotEmpty() && elegidos.all { enDesventaja(it, tipo) }) {
            delNivel.filter { it !in elegidos && !enDesventaja(it, tipo) }.randomOrNull(azar)?.let { elegidos[elegidos.lastIndex] = it }
        }
        return elegidos.map { it.id }
    }

    private fun alAzar(opciones: List<CartelPelea>, peso: (CartelPelea) -> Double): CartelPelea {
        var tiro = azar.nextDouble(opciones.sumOf(peso))
        return opciones.firstOrNull { tiro -= peso(it); tiro < 0 } ?: opciones.last()
    }

    // endregion

    // region Resolución

    private fun cartel(id: String): CartelPelea? = carteles.todos().firstOrNull { it.id == id }

    private suspend fun tipoUsuario(): TipoLuchador = perfiles.obtenerPerfil().luchadorSeleccionado.tipo

    private suspend fun enDesventaja(cartel: CartelPelea, tipo: TipoLuchador): Boolean =
        rival(cartel)?.let { tipo.estaEnDesventaja(contra = it.tipo) } ?: false

    /**
     * El rival del cartel. Los legendarios solo aparecen en las ligas: si el del catálogo lo es (o
     * lo volvió su nivel), pelea uno que no lo sea, siempre el mismo para ese cartel.
     */
    private suspend fun rival(cartel: CartelPelea): Luchador? {
        luchadores.obtenerPorId(cartel.rivalId)?.takeIf { it.rareza != Rareza.LEGENDARIO }?.let { return it }
        val suplentes = luchadores.obtenerTodos().filter { it.rareza != Rareza.LEGENDARIO }.sortedBy { it.id }
        return if (suplentes.isEmpty()) null else suplentes[cartel.misionId % suplentes.size]
    }

    private suspend fun resolver(estado: EstadoCartelera): CarteleraDelDia {
        val tipo = tipoUsuario()
        val nombresLiga = ligas.obtenerLigas().associate { it.id to it.nombre }
        val pinata = pinataDeEstaSemana(engagement.obtener().pinataSemanal)
        return CarteleraDelDia(
            ronda = RolPelea.entries.getOrNull(estado.ronda),
            opciones = estado.opciones.getOrNull(estado.ronda).orEmpty().mapNotNull { resolver(it, nombresLiga, tipo) },
            ganadas = estado.ganadas.mapNotNull { resolver(it, nombresLiga, tipo) },
            premioCobrado = estado.premioCobrado,
            golpesPinata = pinata.golpes,
            pinataRota = pinata.rota,
        )
    }

    private suspend fun resolver(id: String, nombresLiga: Map<Int, String>, tipo: TipoLuchador): PeleaResuelta? {
        val cartel = cartel(id) ?: return null
        val mision = misiones.obtenerPorId(cartel.misionId) ?: return null
        val rival = rival(cartel) ?: return null
        return PeleaResuelta(
            cartel, mision, rival,
            ligaNombre = mision.division?.ligaId?.let(nombresLiga::get),
            enDesventaja = tipo.estaEnDesventaja(contra = rival.tipo),
        )
    }

    // endregion

    companion object {
        private const val PESO_MINIMO = 0.01

        /** Días del historial de hábitos con los que aprende de los abandonos. */
        private const val DIAS_APRENDIZAJE = 14

        /** El primer día de la semana de [dia], según la región del teléfono (en México, domingo), como iOS. */
        fun inicioDeSemana(dia: LocalDate, primerDia: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek): LocalDate =
            dia.with(TemporalAdjusters.previousOrSame(primerDia))
    }
}
