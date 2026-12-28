package com.rudoestudio.tiempofuera.features.bloqueo

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme

/**
 * El aviso antes del permiso de "Acceso al uso" (M14.2). Google Play pide avisar y obtener un
 * "acepto" cuando se juntan datos que el usuario no se espera: aquí se mide en segundo plano y
 * los totales del día se respaldan en la cuenta, prendido de entrada (M15.12).
 *
 * No existe en iOS. Si cambia qué sube `HabitoDiarioDto`, este texto y la declaración de
 * Data Safety cambian también (ver `docs/M14.2-PAPELES-PLAY.md`).
 */
@Composable
fun AvisoAccesoAlUsoScreen(alVolver: () -> Unit, viewModel: PermisosBloqueoViewModel = hiltViewModel()) {
    ContenidoAvisoAccesoAlUso(
        alAceptar = {
            viewModel.abrirAccesoAlUso()
            alVolver()
        },
        alRechazar = alVolver,
    )
}

@Composable
private fun ContenidoAvisoAccesoAlUso(alAceptar: () -> Unit, alRechazar: () -> Unit) = AvisoPermiso(
    titulo = "Antes de contar tu tiempo",
    introduccion = "Tiempo Fuera usa el permiso de acceso al uso de Android. Te contamos derecho qué hace con él.",
    secciones = listOf(
        "Qué vemos" to "Qué apps usas y cuánto tiempo, también cuando no tienes abierta Tiempo Fuera.",
        "Para qué" to "Para avisarte cuánto llevas, saber cuándo llegas a tu límite y enseñarte tus estadísticas.",
        "Qué guardamos en tu cuenta" to "Los totales de cada día: cuánto usaste tus apps de distracción, a qué horas y si llegaste " +
            "a tu límite. Así no pierdes tu historial si reinstalas. Qué apps usas se queda en tu teléfono.",
        "Tú mandas" to "Puedes apagar el respaldo en tu Perfil, en \"Respaldar mis hábitos en mi cuenta\", y quitar el permiso en " +
            "Ajustes cuando quieras. Sin él no podemos medir tu tiempo.",
    ),
    alAceptar = alAceptar,
    alRechazar = alRechazar,
)

@Preview(heightDp = 900)
@Composable
private fun AvisoAccesoAlUsoPreview() = TiempoFueraTheme { ContenidoAvisoAccesoAlUso({}, {}) }
