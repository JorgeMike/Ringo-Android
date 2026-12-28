package com.rudoestudio.tiempofuera.features.bloqueo

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme

/**
 * El aviso destacado que Google Play exige antes de mandar al usuario a activar la
 * accesibilidad (ver `docs/M3.14-POLITICA-PLAY.md`): pantalla propia, separada de otros avisos,
 * que dice **qué datos** se leen y **para qué**, con un "acepto" explícito. Si no acepta,
 * regresa a los permisos y puede volver a abrir este aviso cuando quiera.
 *
 * No existe en iOS: allá el permiso de Screen Time lo explica el sistema. Cualquier cambio
 * en este texto o en lo que hace el servicio pide volver a declararlo en Play Console.
 */
@Composable
fun AvisoAccesibilidadScreen(alVolver: () -> Unit, viewModel: PermisosBloqueoViewModel = hiltViewModel()) {
    ContenidoAvisoAccesibilidad(
        alAceptar = {
            viewModel.abrirAccesibilidad()
            alVolver()
        },
        alRechazar = alVolver,
    )
}

@Composable
private fun ContenidoAvisoAccesibilidad(alAceptar: () -> Unit, alRechazar: () -> Unit) = AvisoPermiso(
    titulo = "Antes de activar el bloqueo",
    introduccion = "Tiempo Fuera usa el permiso de accesibilidad de Android. Te contamos derecho qué hace con él.",
    secciones = listOf(
        "Qué vemos" to "Qué apps tienes abiertas en pantalla y en qué parte de la pantalla están. Nada más.",
        "Para qué" to "Para tapar con la pantalla de \"¡Tiempo fuera!\" las apps que tú elegiste, cuando estás en una misión, " +
            "a la hora de dormir o cuando se acaba tu tiempo del día.",
        "Qué NO hacemos" to "No leemos lo que escribes, tus mensajes ni lo que ves dentro de las apps. Lo único que hacemos por ti " +
            "es llevarte a Inicio cuando tocas salir de la pantalla de bloqueo. Esta información no sale de tu teléfono y no se " +
            "la mandamos a nadie: ni a nosotros, ni a tus papás, ni a otras empresas.",
        "Tú mandas" to "Puedes apagarlo cuando quieras en Ajustes → Accesibilidad. Sin este permiso, Tiempo Fuera no puede " +
            "bloquear tus apps. Ojo: si tienes racha y lo apagas, tienes 3 horas para volver a prenderlo (una vez por " +
            "semana); si no, gastas un protector y, sin protector, la pierdes.",
    ),
    alAceptar = alAceptar,
    alRechazar = alRechazar,
)

@Preview(heightDp = 900)
@Composable
private fun AvisoPreview() = TiempoFueraTheme { ContenidoAvisoAccesibilidad({}, {}) }
