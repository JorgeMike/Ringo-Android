package com.rudoestudio.tiempofuera.features.bloqueo

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat

/**
 * Pide el permiso de notificaciones (M12.1) con el diálogo del sistema; si Android ya no lo
 * muestra, abre Ajustes. En iOS: `NotificationService.solicitarAutorizacion`.
 *
 * @param alAbrirAjustes los ajustes de notificaciones de la app.
 * @param alResponder se contestó el diálogo: hay que volver a revisar el permiso.
 */
@Composable
fun recordarPedirNotificaciones(alAbrirAjustes: () -> Unit, alResponder: () -> Unit): () -> Unit {
    val contexto = LocalContext.current
    var explicarAntes by rememberSaveable { mutableStateOf(false) }
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (dialogoBloqueado(concedido, explicarAntes, contexto.convieneExplicar())) alAbrirAjustes()
        alResponder()
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            explicarAntes = contexto.convieneExplicar()
            lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            alAbrirAjustes()
        }
    }
}

/**
 * Android no avisa que ya no muestra el diálogo: contesta "no" al instante. Se nota en que no
 * pide explicar el permiso ni antes (no venía de una primera negativa) ni después (esta no lo
 * fue). Cerrar el primer diálogo sin contestar se ve igual: también lleva a Ajustes.
 */
internal fun dialogoBloqueado(concedido: Boolean, explicarAntes: Boolean, explicarDespues: Boolean): Boolean =
    !concedido && !explicarAntes && !explicarDespues

private fun Context.convieneExplicar(): Boolean =
    actividad()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.POST_NOTIFICATIONS) } ?: false

private tailrec fun Context.actividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.actividad()
    else -> null
}
