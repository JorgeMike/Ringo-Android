package com.rudoestudio.tiempofuera.data.bloqueo

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.bloqueo.EstadoProteccion
import com.rudoestudio.tiempofuera.domain.bloqueo.RecuperacionProteccion
import com.rudoestudio.tiempofuera.domain.bloqueo.ProteccionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class EstadoProteccionGuardado(
    val conectadaDesdeMs: Long? = null,
    val ultimoLatidoMs: Long? = null,
    val apagadaDesdeMs: Long? = null,
    val consecuenciaAplicada: Boolean = false,
    val vistaPrendidaMs: Long? = null,
    val plazoHastaMs: Long? = null,
    val porActualizacion: Boolean = false,
    val recordatorioMostrado: Boolean = false,
    val recuperacionesMs: List<Long> = emptyList(),
) {
    fun aDominio() = EstadoProteccion(
        conectadaDesde = conectadaDesdeMs?.let(Instant::ofEpochMilli),
        ultimoLatido = ultimoLatidoMs?.let(Instant::ofEpochMilli),
        apagadaDesde = apagadaDesdeMs?.let(Instant::ofEpochMilli),
        consecuenciaAplicada = consecuenciaAplicada,
        vistaPrendida = vistaPrendidaMs?.let(Instant::ofEpochMilli),
        plazoHasta = plazoHastaMs?.let(Instant::ofEpochMilli),
        porActualizacion = porActualizacion,
        recordatorioMostrado = recordatorioMostrado,
        recuperaciones = recuperacionesMs.map(Instant::ofEpochMilli),
    )
}

/** Archivo propio: el latido se escribe seguido y no debe reescribir el del juego. */
@Singleton
class ProteccionDataStore internal constructor(private val almacen: AlmacenJson) : ProteccionRepository {
    @Inject
    constructor(@ApplicationContext contexto: Context) :
        this(AlmacenJson(PreferenceDataStoreFactory.create { contexto.preferencesDataStoreFile("proteccion") }))

    override suspend fun estado(): EstadoProteccion = (almacen.leer(CLAVE, EstadoProteccionGuardado.serializer()) ?: EstadoProteccionGuardado()).aDominio()

    override suspend fun registrarConexion(fecha: Instant, recuperacion: Boolean) = cambiar { antes ->
        val ms = fecha.toEpochMilli()
        // Solo importan las de la última semana.
        val desde = fecha.minus(RecuperacionProteccion.VENTANA_RECUPERACIONES).toEpochMilli()
        val recuperaciones = antes.recuperacionesMs.filter { it > desde } + listOfNotNull(ms.takeIf { recuperacion })
        EstadoProteccionGuardado(conectadaDesdeMs = ms, ultimoLatidoMs = ms, recuperacionesMs = recuperaciones)
    }

    override suspend fun registrarLatido(fecha: Instant) = cambiar { it.copy(ultimoLatidoMs = fecha.toEpochMilli()) }

    override suspend fun registrarVistaPrendida(fecha: Instant) = cambiar { it.copy(vistaPrendidaMs = fecha.toEpochMilli()) }

    override suspend fun registrarApagado(desde: Instant, plazoHasta: Instant?, porActualizacion: Boolean) = cambiar {
        if (it.apagadaDesdeMs != null) {
            it
        } else {
            it.copy(apagadaDesdeMs = desde.toEpochMilli(), plazoHastaMs = plazoHasta?.toEpochMilli(), porActualizacion = porActualizacion)
        }
    }

    override suspend fun marcarConsecuenciaAplicada() = cambiar { it.copy(consecuenciaAplicada = true) }

    override suspend fun marcarRecordatorioMostrado() = cambiar { it.copy(recordatorioMostrado = true) }

    private suspend fun cambiar(cambio: (EstadoProteccionGuardado) -> EstadoProteccionGuardado) =
        almacen.actualizar(CLAVE, EstadoProteccionGuardado.serializer()) { cambio(it ?: EstadoProteccionGuardado()) }

    private companion object {
        const val CLAVE = "estado"
    }
}
