package com.rudoestudio.tiempofuera.data.privacidad

import android.app.ActivityManager
import android.content.Context
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.data.local.AlmacenJson
import com.rudoestudio.tiempofuera.domain.perfil.BorradorDatosLocales
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientosRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import javax.inject.Inject
import javax.inject.Singleton

/** Los tratamientos autorizados (`"carrera@<versión>"`…), con la llave de iOS. */
@Singleton
class ConsentimientosDataStore @Inject constructor(
    private val almacen: AlmacenJson,
) : ConsentimientosRepository {

    override suspend fun autorizados(): Set<String> = almacen.leer(CLAVE, SERIALIZADOR).orEmpty()

    override suspend fun guardar(llave: String) {
        almacen.escribir(CLAVE, SERIALIZADOR, autorizados() + llave)
    }

    private companion object {
        const val CLAVE = "consentimientos.sensibles"
        val SERIALIZADOR = SetSerializer(String.serializer())
    }
}

/**
 * Borra todos los datos de la app como "Borrar almacenamiento" de Ajustes: base de datos,
 * DataStore, sesión cifrada, tareas de WorkManager y alarmas. El sistema cierra la app; al
 * abrirla de nuevo arranca desde el onboarding. En iOS: `AppContainer.borrarDatosLocales()`, que
 * los borra uno por uno y reinicia el contenedor.
 */
@Singleton
class BorradorDatosAndroid @Inject constructor(
    @ApplicationContext private val contexto: Context,
) : BorradorDatosLocales {
    override fun borrarTodo() {
        val gestor = contexto.getSystemService(ActivityManager::class.java)
        if (gestor?.clearApplicationUserData() != true) AppLogger.warning("No se pudieron borrar los datos locales")
    }
}
