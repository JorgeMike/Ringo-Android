package com.rudoestudio.tiempofuera.data.misiones

import com.rudoestudio.tiempofuera.domain.misiones.JugadasMinijuegoRepository
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import java.time.Instant
import com.rudoestudio.tiempofuera.domain.misiones.EsperaMisionesRepository
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_ANDROID
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.misiones.Mision
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** El catálogo vive en código. En iOS: `InMemoryMisionRepository` (SwiftData). */
@Singleton
class MisionRepositoryCatalogo @Inject constructor() : MisionRepository {
    private val todas = (CATALOGO_MISIONES_LIGA + CATALOGO_MISIONES_DIARIAS + CATALOGO_MISIONES_ANDROID).sortedBy { it.id }
    private val porId = todas.associateBy { it.id }

    override suspend fun obtenerMisiones(): List<Mision> = todas

    override suspend fun obtenerPorId(id: Int): Mision? = porId[id]

    override suspend fun obtenerMisionesDiarias(): List<Mision> = todas.filter { it.id >= PRIMER_ID_DIARIA }

    override suspend fun misionesPorPerfil(categoria: String): List<Mision> = todas.filter { it.categoria == categoria }

    override suspend fun obtenerMisionesPendientes(idsCompletados: Set<Int>): List<Mision> = todas.filter { it.id !in idsCompletados }

    companion object {
        const val PRIMER_ID_DIARIA = 1000
    }
}

/**
 * Cuándo se completó por última vez cada misión con espera, en milisegundos por id. Misma
 * llave que iOS. En iOS: `EsperaMisionesRepository` (UserDefaults).
 */
@Singleton
class EsperaMisionesDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : EsperaMisionesRepository {

    override suspend fun ultimaVez(misionId: Int): Instant? =
        leer()[misionId.toString()]?.let(Instant::ofEpochMilli)

    override suspend fun registrar(misionId: Int, fecha: Instant) {
        almacen.escribir(CLAVE, SERIALIZADOR, leer() + (misionId.toString() to fecha.toEpochMilli()))
    }

    private suspend fun leer(): Map<String, Long> = almacen.leer(CLAVE, SERIALIZADOR).orEmpty()

    private companion object {
        const val CLAVE = "misiones.ultimaVezCompletada"
        val SERIALIZADOR = MapSerializer(String.serializer(), Long.serializer())
    }
}

@Serializable
data class JugadasMinijuegoGuardadas(val dia: String, val conteo: Map<String, Int> = emptyMap())

/** Solo guarda el conteo del día en curso. En iOS: `JugadasMinijuegoRepository`. */
@Singleton
class JugadasMinijuegoDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : JugadasMinijuegoRepository {

    override suspend fun jugadas(misionId: Int, dia: LocalDate): Int =
        almacen.leer(CLAVE, JugadasMinijuegoGuardadas.serializer()).delDia(dia)[misionId.toString()] ?: 0

    override suspend fun registrar(misionId: Int, dia: LocalDate) =
        almacen.actualizar(CLAVE, JugadasMinijuegoGuardadas.serializer()) { guardadas ->
            val conteo = guardadas.delDia(dia)
            val id = misionId.toString()
            JugadasMinijuegoGuardadas(dia.toString(), conteo + (id to (conteo[id] ?: 0) + 1))
        }

    private fun JugadasMinijuegoGuardadas?.delDia(dia: LocalDate) = this?.takeIf { it.dia == dia.toString() }?.conteo.orEmpty()

    private companion object {
        const val CLAVE = "minijuegos.jugadas"
    }
}
