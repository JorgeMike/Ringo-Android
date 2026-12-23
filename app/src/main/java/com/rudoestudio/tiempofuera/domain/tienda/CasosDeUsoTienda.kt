package com.rudoestudio.tiempofuera.domain.tienda

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.bloqueo.VentanaSueno
import com.rudoestudio.tiempofuera.domain.luchadores.RecolectarLuchadorUseCase
import com.rudoestudio.tiempofuera.domain.luchadores.ResultadoRecoleccion
import kotlinx.coroutines.CancellationException
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagementRepository
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRacha
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

sealed class ErrorTienda(mensaje: String) : Exception(mensaje) {
    class MonedasInsuficientes : ErrorTienda("No tienes suficientes monedas para esta compra.")

    class TiempoExtraYaActivo : ErrorTienda("Ya tienes tiempo extra activo. Espera a que termine.")

    class SinBloqueoActivo : ErrorTienda("No tienes apps bloqueadas en este momento.")

    class MaximoProtectores : ErrorTienda("Ya tienes el máximo de protectores de racha.")
}

/**
 * Darle a un grupo de apps minutos sin bloqueo. Lo implementa el bloqueo de apps (M3);
 * en iOS son dos repos: `AppBlockingRepository` y `ProgresoSeguimientoRepository`.
 */
interface TiempoExtraApps {
    /** Lo que el tiempo extra puede levantar ahora: el sueño o, si no, el primer grupo que llegó a su límite. */
    suspend fun bloqueoActual(): BloqueoTiempoExtra?

    suspend fun tieneTiempoExtraActivo(grupoId: String): Boolean

    /** Quita el bloqueo. Si luego falla el cobro, [revertirTiempoExtra]. */
    suspend fun otorgarTiempoExtra(bloqueo: BloqueoTiempoExtra, segundos: Int)

    suspend fun revertirTiempoExtra(grupoId: String)

    /** Ya cobrado: anota la compra (encarece la siguiente) y el tiempo regalado al grupo. */
    suspend fun confirmarTiempoExtra(grupoId: String, segundos: Int, fecha: Instant)

    suspend fun comprasTiempoExtra(desde: Instant): Int
}

/**
 * Compras de la tienda. El tiempo extra tiene castigo: gasta un protector de racha (y el
 * día queda protegido) o, sin protectores, rompe la racha; además sube de precio con cada
 * compra del día y cuesta el doble en horario de sueño. Los sobres se anotan como
 * pendientes antes de cobrar, para no perderlos si la app se cierra a medio flujo. En
 * iOS: `ComprarItemTiendaUseCase`.
 */
class ComprarItemTiendaUseCase @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val historico: HistoricoRachaRepository,
    private val tiempoExtra: TiempoExtraApps,
    private val historial: HistorialHabitosRepository,
    private val engagement: EstadoEngagementRepository,
    private val sueno: ConfiguracionHabitoSuenoRepository,
    private val reloj: Clock,
) {
    /** El luchador del sobre lo sortea `SorteoLuchadorUseCase` al abrirlo, como en iOS. */
    suspend fun comprarSobre(rareza: Rareza, precio: Int) = cobrarSobres(listOf(rareza), precio)

    /** Un protector de racha más, hasta el máximo (M16.14). En iOS: `comprarProtectorRacha(precio:)`. */
    suspend fun comprarProtectorRacha(precio: Int) {
        val perfil = perfiles.obtenerPerfil()
        if (!perfil.puedeAgregarProtector) throw ErrorTienda.MaximoProtectores()
        if (!perfil.tieneMonedasSuficientes(precio)) throw ErrorTienda.MonedasInsuficientes()
        val ahora = reloj.instant()
        perfiles.guardarPerfil(perfil.gastarMonedas(precio, ahora).sumarProtectorRacha(ahora = ahora))
    }

    /** Devuelve las rarezas de los sobres de la piñata, de menor a mayor. */
    suspend fun comprarPinata(precio: Int, azar: Random = Random.Default): List<Rareza> {
        val rarezas = CatalogoTienda.generarRarezasPinata(azar = azar)
        cobrarSobres(rarezas, precio)
        return rarezas
    }

    /** Sobres pagados que no se alcanzaron a abrir. */
    suspend fun sobresPendientes(): List<Rareza> = engagement.obtener().sobresPendientes

    /** Tacha un sobre pendiente de esa rareza (uno solo: la piñata trae varios iguales). */
    suspend fun marcarSobreEntregado(rareza: Rareza) = engagement.actualizar { e ->
        val i = e.sobresPendientes.indexOf(rareza)
        if (i < 0) e else e.copy(sobresPendientes = e.sobresPendientes.toMutableList().apply { removeAt(i) })
    }

    suspend fun bloqueoParaTiempoExtra(): BloqueoTiempoExtra? = tiempoExtra.bloqueoActual()

    suspend fun hayTiempoExtraActivo(grupoId: String): Boolean = tiempoExtra.tieneTiempoExtraActivo(grupoId)

    /** Precio real de la opción ahora mismo (sube con cada compra del día y en horario de sueño). */
    suspend fun precioTiempoExtra(opcion: TiempoExtra): Int = precioTiempoExtra(opcion, bloqueoParaTiempoExtra())

    /** Igual, con el [bloqueo] ya leído (la tienda calcula las tres opciones de una vez). */
    suspend fun precioTiempoExtra(opcion: TiempoExtra, bloqueo: BloqueoTiempoExtra?): Int {
        val ahora = reloj.instant()
        val inicioDia = VentanaSueno.inicioDiaPrecios(sueno.obtenerConfiguracionHabitoSueno(), ahora, reloj.zone)
        return PrecioTiempoExtra.calcular(
            base = opcion.precioEnergia,
            comprasPreviasHoy = tiempoExtra.comprasTiempoExtra(inicioDia),
            enHorarioSueno = bloqueo?.esHorarioSueno == true,
        )
    }

    suspend fun comprarTiempoExtra(opcion: TiempoExtra): ResultadoCompraTiempoExtra {
        val bloqueo = bloqueoParaTiempoExtra() ?: throw ErrorTienda.SinBloqueoActivo()
        if (tiempoExtra.tieneTiempoExtraActivo(bloqueo.grupoId)) throw ErrorTienda.TiempoExtraYaActivo()
        val ahora = reloj.instant()
        val precio = precioTiempoExtra(opcion, bloqueo)
        if (perfiles.obtenerPerfil().monedas < precio) throw ErrorTienda.MonedasInsuficientes()

        // Primero se desbloquea; si el cobro falla, vuelve el bloqueo y no sube el precio.
        tiempoExtra.otorgarTiempoExtra(bloqueo, opcion.segundos)
        val resultado = try {
            cobrarTiempoExtra(precio, ahora)
        } catch (e: Exception) {
            tiempoExtra.revertirTiempoExtra(bloqueo.grupoId)
            throw e
        }
        tiempoExtra.confirmarTiempoExtra(bloqueo.grupoId, opcion.segundos, ahora)

        // De madrugada sigue siendo la noche de ayer: una sola noche no debe contar como dos.
        val ahoraLocal = ahora.atZone(reloj.zone)
        val dia = ahoraLocal.toLocalDate().let { if (bloqueo.esHorarioSueno && ahoraLocal.hour < 12) it.minusDays(1) else it }
        historial.actualizarApp(dia) {
            it.copy(comprasTiempoExtra = it.comprasTiempoExtra + 1, comprasEnSueno = it.comprasEnSueno + if (bloqueo.esHorarioSueno) 1 else 0)
        }
        return resultado
    }

    /** Cobra y gasta el protector, o rompe la racha si no hay. */
    private suspend fun cobrarTiempoExtra(precio: Int, ahora: Instant): ResultadoCompraTiempoExtra {
        var perfil = perfiles.obtenerPerfil().gastarMonedas(precio, ahora)
        val protegido = perfil.usarProtectorRacha(ahora)
        val resultado = if (protegido != null) {
            perfil = protegido
            val hoy = LocalDate.now(reloj)
            if (historico.obtenerRegistro(hoy) == null) historico.guardarRegistro(HistoricoRacha.protegido(hoy))
            ResultadoCompraTiempoExtra.PROTECTOR_CONSUMIDO
        } else {
            perfil = perfil.copy(diasRacha = 0)
            ResultadoCompraTiempoExtra.RACHA_PERDIDA
        }
        perfiles.guardarPerfil(perfil)
        return resultado
    }

    /**
     * Anota los sobres como pendientes *antes* de cobrar: si la app se cierra después del
     * cobro, el recibo existe y la tienda los vuelve a ofrecer. Si el cobro falla, se borran.
     */
    private suspend fun cobrarSobres(rarezas: List<Rareza>, precio: Int) {
        val perfil = perfiles.obtenerPerfil()
        if (!perfil.tieneMonedasSuficientes(precio)) throw ErrorTienda.MonedasInsuficientes()
        val anteriores = engagement.obtener().sobresPendientes
        engagement.actualizar { it.copy(sobresPendientes = anteriores + rarezas) }
        try {
            perfiles.guardarPerfil(perfil.gastarMonedas(precio, reloj.instant()))
        } catch (e: Exception) {
            engagement.actualizar { it.copy(sobresPendientes = anteriores) }
            throw e
        }
    }
}

/**
 * Entrega el luchador que salió de un sobre: lo guarda y tacha el sobre pendiente (bug B1,
 * "El sobre eterno", 22/12/2026). La pantalla lo llama en cuanto sortea, no al tocar
 * "RECOLECTAR": si la app se cierra con el luchador en pantalla, ya es tuyo y el sobre no se
 * vuelve a ofrecer. Antes se podía cerrar la app y volver a sortear hasta que saliera el que
 * querías (en iOS pasa igual: `SobrePersonajeViewModel` guarda hasta `recolectar()`).
 *
 * Se tacha la rareza **del sobre**, no la del luchador: desde M16.15 el sorteo usa la rareza de
 * origen y la guardada puede ser otra, y entonces el sobre se quedaba pendiente para siempre.
 */
class EntregarSobreUseCase @Inject constructor(
    private val recolectar: RecolectarLuchadorUseCase,
    private val tienda: ComprarItemTiendaUseCase,
) {
    suspend operator fun invoke(luchadorId: Int, rarezaSobre: Rareza): ResultadoRecoleccion {
        val resultado = recolectar(luchadorId)
        try {
            tienda.marcarSobreEntregado(rarezaSobre)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // El luchador ya quedó guardado; a lo más el sobre se vuelve a ofrecer.
            AppLogger.error(e, "EntregarSobreUseCase")
        }
        return resultado
    }
}
