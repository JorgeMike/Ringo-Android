package com.rudoestudio.tiempofuera.domain.misiones

/** El catálogo de misiones (diarias y de liga). En iOS: `MisionRepositoryProtocol`. */
interface MisionRepository {
    suspend fun obtenerMisiones(): List<Mision>

    suspend fun obtenerPorId(id: Int): Mision?

    /** Las que no son de liga (ids ≥ 1000): de aquí salen los carteles y los minijuegos. */
    suspend fun obtenerMisionesDiarias(): List<Mision>

    /** Por personalidad, con la clave de `TipoPersonalidad` ("Analíticos"…). */
    suspend fun misionesPorPerfil(categoria: String): List<Mision>

    suspend fun obtenerMisionesPendientes(idsCompletados: Set<Int>): List<Mision>
}
