package com.rudoestudio.tiempofuera.domain.privacidad

import com.rudoestudio.tiempofuera.domain.misiones.TipoMision
import com.rudoestudio.tiempofuera.domain.sincronizacion.UserApiRepository
import javax.inject.Inject

/**
 * Los datos sensibles que la app trata y que necesitan consentimiento expreso. La [clave] es la
 * que espera el API (`POST /me/consentimientos`). En iOS: `TratamientoSensible`.
 */
enum class TratamientoSensible(val clave: String, val solicitud: String) {
    // En iOS además lee pasos y datos de Salud (HealthKit); en Android la carrera solo usa el GPS.
    CARRERA("carrera", "Para registrar tu carrera usaremos tu recorrido, ubicación y velocidad."),
    LAGARTIJAS(
        "lagartijas",
        "Para contar tus lagartijas, la cámara analizará tus movimientos dentro de tu teléfono. Las imágenes no se guardan ni se envían.",
    ),
    SUENO("sueno", "Para bloquear tus apps mientras descansas usaremos tus horarios de sueño."),
    ;

    /** Con la versión en la llave, un aviso nuevo deja sin autorizar lo anterior. */
    val llave: String get() = "$clave@$VERSION_AVISO"

    companion object {
        /** Cambiarla cuando cambie el texto del aviso: vuelve a pedir el consentimiento. Igual que iOS. */
        const val VERSION_AVISO = "simplificado-datos-sensibles-v1"

        /** El tratamiento que necesita una misión, o `null` si no usa datos sensibles. */
        fun de(tipoMision: TipoMision?): TratamientoSensible? = when (tipoMision) {
            TipoMision.CARRERA -> CARRERA
            TipoMision.LAGARTIJAS -> LAGARTIJAS
            else -> null
        }
    }
}

/** Qué tratamientos ya se autorizaron en este teléfono, con la versión del aviso que se aceptó. */
interface ConsentimientosRepository {
    suspend fun autorizados(): Set<String>

    suspend fun guardar(llave: String)
}

/**
 * Consentimiento expreso para tratar datos sensibles. Solo queda autorizado en el teléfono si el
 * servidor guardó la evidencia. En iOS: `ConsentimientoSensiblesUseCase`.
 */
class ConsentimientoSensiblesUseCase @Inject constructor(
    private val api: UserApiRepository,
    private val repositorio: ConsentimientosRepository,
) {
    suspend fun estaAutorizado(tratamiento: TratamientoSensible): Boolean = tratamiento.llave in repositorio.autorizados()

    /** Registra la evidencia en el servidor; solo si eso funciona queda autorizado aquí. */
    suspend fun autorizar(tratamiento: TratamientoSensible) {
        api.registrarConsentimiento(tratamiento.clave, TratamientoSensible.VERSION_AVISO)
        repositorio.guardar(tratamiento.llave)
    }
}
