package com.rudoestudio.tiempofuera.data.sincronizacion

import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.sincronizacion.RegistroSubidas
import kotlinx.serialization.builtins.serializer
import javax.inject.Inject
import javax.inject.Singleton

/** La huella de la última subida confirmada, en el DataStore del juego (M16.13). */
@Singleton
class RegistroSubidasDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : RegistroSubidas {
    override suspend fun ultimaHuella(): String? = almacen.leer(CLAVE, String.serializer())

    override suspend fun recordar(huella: String) = almacen.escribir(CLAVE, String.serializer(), huella)

    private companion object {
        const val CLAVE = "sincronizacion.ultimaSubida"
    }
}
