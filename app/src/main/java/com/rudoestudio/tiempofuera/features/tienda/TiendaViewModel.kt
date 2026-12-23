package com.rudoestudio.tiempofuera.features.tienda

import com.rudoestudio.tiempofuera.domain.perfil.UserProfile
import com.rudoestudio.tiempofuera.domain.tienda.ProtectorRachaTienda
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.habitos.RegistrarResistenciaUseCase
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.recompensas.FlujoRecompensa
import com.rudoestudio.tiempofuera.domain.tienda.BloqueoTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.CatalogoTienda
import com.rudoestudio.tiempofuera.domain.tienda.ComprarItemTiendaUseCase
import com.rudoestudio.tiempofuera.domain.tienda.ErrorTienda
import com.rudoestudio.tiempofuera.domain.tienda.PinataTienda
import com.rudoestudio.tiempofuera.domain.tienda.ResultadoCompraTiempoExtra
import com.rudoestudio.tiempofuera.domain.tienda.SobreTienda
import com.rudoestudio.tiempofuera.domain.tienda.TiempoExtra
import com.rudoestudio.tiempofuera.features.recompensas.PresentadorRecompensas
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/** Antes de comprar tiempo extra se avisa qué le pasa a la racha. */
data class ConfirmacionTiempoExtra(val opcion: TiempoExtra, val gastaProtector: Boolean) {
    val titulo: String get() = if (gastaProtector) "Comprar y gastar protector" else "Comprar y perder racha"

    val advertencia: String
        get() = if (gastaProtector) {
            "Se va 1 protector de racha en esta compra. Si traes racha, queda protegida."
        } else {
            "Ojo: comprar tiempo extra te tumba la racha, aunque ya hayas hecho misión hoy."
        }
}

data class EstadoTienda(
    val monedas: Int = 0,
    val puntosPoder: Int = 0,
    val protectoresRacha: Int = 0,
    /** "¡Racha protegida!" tras comprar un protector. */
    val protectorComprado: Boolean = false,
    /** Lo que el tiempo extra puede levantar ahora (sueño o límite): solo entonces se vende. */
    val bloqueo: BloqueoTiempoExtra? = null,
    val tiempoExtraActivo: Boolean = false,
    /** Precio real de cada opción, por segundos: sube con cada compra del día y se duplica de noche. */
    val precios: Map<Int, Int> = emptyMap(),
    val comprando: Boolean = false,
    val error: String? = null,
    val confirmacion: ConfirmacionTiempoExtra? = null,
    val resultadoTiempoExtra: ResultadoCompraTiempoExtra? = null,
    /** "¡Resististe!": la visita anterior saliste bloqueado sin comprar tiempo extra (M15.11). */
    val avisoResistencia: Boolean = false,
) {
    val sobres: List<SobreTienda> get() = CatalogoTienda.sobres
    val pinata: PinataTienda get() = CatalogoTienda.pinata
    val protectorRacha: ProtectorRachaTienda get() = CatalogoTienda.protectorRacha
    val maximoProtectores: Int get() = UserProfile.MAX_PROTECTORES_RACHA
    val tieneMaximoProtectores: Boolean get() = protectoresRacha >= maximoProtectores
    val puedeComprarProtector: Boolean get() = !tieneMaximoProtectores && puedeComprar(protectorRacha.precioEnergia)
    val tiemposExtra: List<TiempoExtra> get() = CatalogoTienda.tiemposExtra
    val muestraTiempoExtra: Boolean get() = bloqueo != null

    val avisoBloqueo: String
        get() = if (bloqueo?.esHorarioSueno == true) {
            "Es tu horario de sueño. El tiempo extra cuesta el doble y sube con cada compra de hoy."
        } else {
            "Llegaste a tu límite de hoy. Cada compra de tiempo extra sube el precio hasta mañana."
        }

    fun precio(opcion: TiempoExtra): Int = precios[opcion.segundos] ?: opcion.precioEnergia

    fun puedeComprar(precio: Int): Boolean = !comprando && monedas >= precio
    fun puedeComprar(opcion: TiempoExtra): Boolean = !tiempoExtraActivo && puedeComprar(precio(opcion))

    /** Bloqueado de verdad: con tiempo extra corriendo las apps están libres (para el premio por resistir). */
    val estaBloqueado: Boolean get() = bloqueo != null && !tiempoExtraActivo
}

/**
 * La tiendita (M10.1, rediseñada en M15.15): sobres por rareza, la piñata de 5 sobres y,
 * si estás bloqueado por tu límite o por el horario de sueño, tiempo extra (que cuesta un
 * protector o la racha, y sube de precio). Lo comprado se abre con [PresentadorRecompensas];
 * los sobres que se pagaron y no se abrieron se vuelven a ofrecer al entrar. En iOS:
 * `TiendaViewModel`.
 */
@HiltViewModel
class TiendaViewModel @Inject constructor(
    private val perfiles: UserProfileRepository,
    private val comprar: ComprarItemTiendaUseCase,
    private val presentador: PresentadorRecompensas,
    private val resistencia: RegistrarResistenciaUseCase,
    private val reloj: Clock,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoTienda())
    val estado: StateFlow<EstadoTienda> = _estado.asStateFlow()

    /** Cuándo se entró a la tienda bloqueado, para el premio por resistir. */
    private var entradaConBloqueo: Instant? = null
    private var comproTiempoExtraEnVisita = false

    init {
        viewModelScope.launch {
            perfiles.perfil
                .catch { e ->
                    AppLogger.error(e, "TiendaViewModel")
                    _estado.update { it.copy(error = "No se pudieron cargar tus monedas. Intenta de nuevo.") }
                }
                .collect { p -> _estado.update { it.copy(monedas = p.monedas, puntosPoder = p.puntosPoder, protectoresRacha = p.protectoresRacha) } }
        }
        actualizarGrupoBloqueado()
    }

    /** Al volver a la app: pudo llegar al límite, empezar el sueño o acabarse el tiempo extra. */
    fun actualizarGrupoBloqueado() {
        viewModelScope.launch { leerBloqueo() }
    }

    private suspend fun leerBloqueo() {
        try {
            val bloqueo = comprar.bloqueoParaTiempoExtra()
            val activo = bloqueo != null && comprar.hayTiempoExtraActivo(bloqueo.grupoId)
            val precios = CatalogoTienda.tiemposExtra.associate { it.segundos to comprar.precioTiempoExtra(it, bloqueo) }
            _estado.update { it.copy(bloqueo = bloqueo, tiempoExtraActivo = activo, precios = precios) }
        } catch (e: Exception) {
            AppLogger.error(e, "TiendaViewModel")
        }
    }

    /** Al entrar a la tienda. En iOS: `TiendaViewModel.alAparecer`. */
    fun alAparecer() {
        comproTiempoExtraEnVisita = false
        entradaConBloqueo = null
        viewModelScope.launch {
            leerBloqueo()
            ofrecerSobresPendientes()
            if (_estado.value.estaBloqueado) entradaConBloqueo = reloj.instant()
            val aviso = runCatching { resistencia.tomarAvisoPendiente() }.onFailure { AppLogger.error(it, "TiendaViewModel") }.getOrDefault(false)
            if (aviso) _estado.update { it.copy(avisoResistencia = true) }
        }
    }

    /** Sobres que se pagaron pero no se abrieron (la app se cerró a mitad del flujo). */
    private suspend fun ofrecerSobresPendientes() {
        if (presentador.flujo.value != null) return
        val pendientes = runCatching { comprar.sobresPendientes() }.onFailure { AppLogger.error(it, "TiendaViewModel") }.getOrDefault(emptyList())
        when {
            pendientes.size == 1 -> presentador.presentar(FlujoRecompensa.SobrePersonaje(pendientes.first()))
            pendientes.size > 1 -> presentador.presentar(FlujoRecompensa.Pinata(pendientes))
        }
    }

    /** Salir bloqueado sin comprar tiempo extra es resistir la tentación: 150 monedas, una vez al día. */
    fun alDesaparecer() {
        val entrada = entradaConBloqueo ?: return
        entradaConBloqueo = null
        if (comproTiempoExtraEnVisita) return
        if (Duration.between(entrada, reloj.instant()).seconds < RegistrarResistenciaUseCase.SEGUNDOS_MINIMOS) return
        viewModelScope.launch {
            leerBloqueo()
            if (!_estado.value.estaBloqueado) return@launch
            runCatching { resistencia.premiar() }.onFailure { AppLogger.error(it, "TiendaViewModel") }
        }
    }

    fun cerrarAvisoResistencia() = _estado.update { it.copy(avisoResistencia = false) }

    fun comprarSobre(sobre: SobreTienda) = compra(sobre.precioEnergia) {
        comprar.comprarSobre(sobre.rareza, sobre.precioEnergia)
        presentador.presentar(FlujoRecompensa.SobrePersonaje(sobre.rareza))
    }

    fun comprarPinata() {
        val pinata = CatalogoTienda.pinata
        compra(pinata.precioEnergia) {
            val rarezas = comprar.comprarPinata(pinata.precioEnergia)
            presentador.presentar(FlujoRecompensa.Pinata(rarezas))
        }
    }

    fun comprarProtectorRacha() {
        if (!_estado.value.puedeComprarProtector) return
        compra(CatalogoTienda.protectorRacha.precioEnergia) {
            comprar.comprarProtectorRacha(CatalogoTienda.protectorRacha.precioEnergia)
            _estado.update { it.copy(protectorComprado = true) }
        }
    }

    fun cerrarAvisoProtector() = _estado.update { it.copy(protectorComprado = false) }

    /** Primero se pregunta: la compra le pega a la racha. */
    fun pedirTiempoExtra(opcion: TiempoExtra) {
        viewModelScope.launch {
            try {
                val gasta = perfiles.obtenerPerfil().protectoresRacha > 0
                _estado.update { it.copy(confirmacion = ConfirmacionTiempoExtra(opcion, gasta), error = null) }
            } catch (e: Exception) {
                AppLogger.error(e, "TiendaViewModel")
                _estado.update { it.copy(error = "No se pudo revisar tu racha. Intenta de nuevo.") }
            }
        }
    }

    fun cancelarTiempoExtra() = _estado.update { it.copy(confirmacion = null) }

    fun confirmarTiempoExtra() {
        val e = _estado.value
        val opcion = e.confirmacion?.opcion ?: return
        _estado.update { it.copy(confirmacion = null) }
        if (e.bloqueo == null || !e.puedeComprar(opcion)) return
        compra(e.precio(opcion)) {
            val resultado = comprar.comprarTiempoExtra(opcion)
            comproTiempoExtraEnVisita = true
            _estado.update { it.copy(resultadoTiempoExtra = resultado) }
            leerBloqueo()
        }
    }

    fun cerrarResultado() = _estado.update { it.copy(resultadoTiempoExtra = null) }

    private fun compra(precio: Int, accion: suspend () -> Unit) {
        if (!_estado.value.puedeComprar(precio)) return
        _estado.update { it.copy(comprando = true, error = null) }
        viewModelScope.launch {
            val error = try {
                accion()
                null
            } catch (_: ErrorTienda.MonedasInsuficientes) {
                "No te alcanzan las monedas."
            } catch (_: ErrorTienda.TiempoExtraYaActivo) {
                leerBloqueo()
                "Ya tienes tiempo extra activo."
            } catch (_: ErrorTienda.MaximoProtectores) {
                "Ya tienes el máximo de ${UserProfile.MAX_PROTECTORES_RACHA} protectores."
            } catch (_: ErrorTienda.SinBloqueoActivo) {
                leerBloqueo()
                "Tus apps ya no están bloqueadas."
            } catch (ex: Exception) {
                AppLogger.error(ex, "TiendaViewModel")
                "No se pudo completar la compra. Intenta de nuevo."
            }
            _estado.update { it.copy(comprando = false, error = error) }
        }
    }
}
