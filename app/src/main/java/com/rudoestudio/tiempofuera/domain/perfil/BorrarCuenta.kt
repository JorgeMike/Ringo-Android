package com.rudoestudio.tiempofuera.domain.perfil

import com.rudoestudio.tiempofuera.domain.sincronizacion.UserApiRepository
import javax.inject.Inject

/** Borra todo lo de la app en este teléfono: sesión, base de datos, preferencias y tareas. */
interface BorradorDatosLocales {
    fun borrarTodo()
}

/**
 * Borra la cuenta en el servidor (`DELETE /me`, lo pide Google Play) y luego todo lo local. En
 * iOS: `BorrarCuentaUseCase`.
 */
class BorrarCuentaUseCase @Inject constructor(
    private val api: UserApiRepository,
    private val borrador: BorradorDatosLocales,
) {
    /** Primero el servidor: si falla, no se toca nada local y se puede reintentar. */
    suspend fun borrarEnServidor() = api.borrarCuenta()

    /** Lo local, después de [borrarEnServidor]. En Android cierra la app. */
    fun borrarDatosLocales() = borrador.borrarTodo()
}
