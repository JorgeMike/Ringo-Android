package com.rudoestudio.tiempofuera.data.red

import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.domain.sincronizacion.ErrorApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/** El `{ "error": "…" }` que manda el API en las respuestas 4xx/5xx, si viene. */
fun HttpException.mensajeApi(json: Json): String? = runCatching {
    response()?.errorBody()?.string()?.let { json.decodeFromString(ErrorDto.serializer(), it).error }
}.getOrNull()

/**
 * Corre una llamada al API y traduce sus fallas a [ErrorApi]: 401 → [ErrorApi.NoAutenticado],
 * sin red → [ErrorApi.SinConexion], 400 → [al400] si se da, y lo demás → [ErrorApi.Desconocido]
 * con el mensaje del API o [mensajePorDefecto].
 */
internal suspend fun <T> llamarApi(
    json: Json,
    contexto: String,
    mensajePorDefecto: String,
    al400: ((String?) -> ErrorApi)? = null,
    bloque: suspend () -> T,
): T = try {
    bloque()
} catch (e: HttpException) {
    val mensaje = e.mensajeApi(json)
    AppLogger.warning("API ${e.code()}: ${mensaje ?: e.message()}")
    throw when {
        e.code() == 401 -> ErrorApi.NoAutenticado()
        e.code() == 400 && al400 != null -> al400(mensaje)
        else -> ErrorApi.Desconocido(mensaje ?: mensajePorDefecto)
    }
} catch (e: IOException) {
    AppLogger.warning("API sin conexión: ${e.message}")
    throw ErrorApi.SinConexion()
} catch (e: SerializationException) {
    AppLogger.error(e, contexto)
    throw ErrorApi.Desconocido("Error al procesar la respuesta del servidor.")
}
