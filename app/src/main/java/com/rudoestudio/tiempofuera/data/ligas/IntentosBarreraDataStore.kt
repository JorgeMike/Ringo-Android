package com.rudoestudio.tiempofuera.data.ligas

import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.ligas.IntentosBarreraRepository
import com.rudoestudio.tiempofuera.domain.ligas.PreferenciasPeleaRepository
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Intentos por barrera y día en una sola llave de DataStore (`"<liga>.<nivel>.<yyyy-MM-dd>"` →
 * intentos). Solo se guardan los de hoy: al registrar se tiran los de días anteriores. En iOS:
 * `IntentosBarreraRepository` (una llave de UserDefaults por barrera y día, que se deja de leer).
 */
@Singleton
class IntentosBarreraDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : IntentosBarreraRepository {

    override suspend fun intentosUsados(ligaId: Int, nivelId: Int, dia: LocalDate): Int = leer()[llave(ligaId, nivelId, dia)] ?: 0

    override suspend fun registrarIntento(ligaId: Int, nivelId: Int, dia: LocalDate) {
        val llave = llave(ligaId, nivelId, dia)
        val deHoy = leer().filterKeys { it.endsWith(".$dia") }
        almacen.escribir(CLAVE, SERIALIZADOR, deHoy + (llave to (deHoy[llave] ?: 0) + 1))
    }

    override suspend fun reiniciar(ligaId: Int, nivelId: Int, dia: LocalDate) {
        almacen.escribir(CLAVE, SERIALIZADOR, leer() - llave(ligaId, nivelId, dia))
    }

    private suspend fun leer(): Map<String, Int> = almacen.leer(CLAVE, SERIALIZADOR).orEmpty()

    private fun llave(ligaId: Int, nivelId: Int, dia: LocalDate) = "$ligaId.$nivelId.$dia"

    private companion object {
        const val CLAVE = "barrera.intentos"
        val SERIALIZADOR = MapSerializer(String.serializer(), Int.serializer())
    }
}

/** En iOS: `@AppStorage("minijuegoBarrera.ocultarInstrucciones")`. */
@Singleton
class PreferenciasPeleaDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : PreferenciasPeleaRepository {

    override suspend fun ocultarInstrucciones(): Boolean = almacen.leer(CLAVE, Boolean.serializer()) ?: false

    override suspend fun guardarOcultarInstrucciones(ocultar: Boolean) = almacen.escribir(CLAVE, Boolean.serializer(), ocultar)

    private companion object {
        const val CLAVE = "minijuegoBarrera.ocultarInstrucciones"
    }
}
