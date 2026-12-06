package com.rudoestudio.tiempofuera.data.ligas

import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Las ligas que el usuario eligió formar, como lista ordenada de ids (la misma llave de iOS).
 * En iOS: `LigasDesbloqueadasRepository` (UserDefaults del app group, porque allá también lo
 * lee el monitor; aquí el monitor vive en la app).
 */
@Singleton
class LigasDesbloqueadasDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : LigasDesbloqueadasRepository {

    override suspend fun obtener(): Set<Int>? = almacen.leer(CLAVE, SERIALIZADOR)?.toSet()

    override suspend fun guardar(ids: Set<Int>) = almacen.escribir(CLAVE, SERIALIZADOR, ids.sorted())

    private companion object {
        const val CLAVE = "ligasDesbloqueadas"
        val SERIALIZADOR = ListSerializer(Int.serializer())
    }
}
