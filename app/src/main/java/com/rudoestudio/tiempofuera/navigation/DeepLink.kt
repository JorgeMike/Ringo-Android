package com.rudoestudio.tiempofuera.navigation

import java.net.URI

/**
 * Enlaces que abren la app. Mismo formato que iOS para que el API y las notificaciones
 * manden un solo enlace a ambas plataformas: `ringo://id-mision/<id>`.
 */
sealed interface DeepLink {
    /** [origen]: de dónde viene (`?origen=horaDificil` es el aviso de la hora difícil, que da bono). */
    data class IdMision(val id: Int, val origen: String? = null) : DeepLink

    companion object {
        private const val PARAMETRO_ORIGEN = "origen"

        /** `null` si [url] no es un enlace de la app o viene mal formado. */
        fun desde(url: String?): DeepLink? {
            val uri = url?.let { runCatching { URI(it) }.getOrNull() } ?: return null
            if (uri.scheme != "ringo" || uri.host != "id-mision") return null
            val id = uri.path.orEmpty().split('/').firstOrNull { it.isNotEmpty() }?.toIntOrNull()
                ?: return null
            val origen = uri.query.orEmpty().split('&')
                .map { it.split('=', limit = 2) }
                .firstOrNull { it.size == 2 && it[0] == PARAMETRO_ORIGEN }?.get(1)
            return IdMision(id, origen)
        }
    }
}
