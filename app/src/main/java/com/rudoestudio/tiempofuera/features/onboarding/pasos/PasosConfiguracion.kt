package com.rudoestudio.tiempofuera.features.onboarding.pasos

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EntradaLucha
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelOnboarding
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.entrada
import com.rudoestudio.tiempofuera.core.designsystem.componentes.rememberGuion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.features.privacidad.AvisoPrivacidadSensibles
import androidx.hilt.navigation.compose.hiltViewModel
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import com.rudoestudio.tiempofuera.features.privacidad.AvisoConsentimiento
import com.rudoestudio.tiempofuera.features.privacidad.ConsentimientoViewModel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BannerError
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaHora
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.domain.bloqueo.EstadoPermisos
import com.rudoestudio.tiempofuera.domain.configuracion.CampoConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSueno
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.onboarding.ReglasOnboarding
import com.rudoestudio.tiempofuera.features.onboarding.ConfHabitoViewModel
import com.rudoestudio.tiempofuera.features.onboarding.ConfPermisosViewModel
import com.rudoestudio.tiempofuera.features.onboarding.ConfUsoMaxViewModel
import com.rudoestudio.tiempofuera.features.onboarding.EstadoConfPermisos
import com.rudoestudio.tiempofuera.features.onboarding.EstadoConfUsoMax
import java.time.LocalTime

// Pasos 9 a 12 del onboarding: cuánto usas el cel, permisos y apps, límites y sueño.

/** Paso 9: horas de uso al día. En iOS: `ConfUsoInicialView`. */
@Composable
fun ConfUsoInicialPaso(tiempoInicialMinutos: Int, alContinuar: (Int) -> Unit) {
    val rango = ReglasOnboarding.RANGO_HORAS_USO
    var horas by rememberSaveable {
        mutableIntStateOf((tiempoInicialMinutos / 60).takeIf { it in rango } ?: ReglasOnboarding.HORAS_USO_INICIAL)
    }
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            PreguntaDecorada("¿Cuánto tiempo usas el cel al día?", bajarLineas = 26.dp)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                TextoConSombra("$horas", pirata(94), colorSombra = ColoresTF.Azul)
                TextoConSombra("horas", pirata(34), colorSombra = ColoresTF.Azul, modifier = Modifier.padding(start = 8.dp, bottom = 18.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonS(ColoresTF.Verde, IconoBotonS.ARRIBA, alTocar = { horas = (horas + 1).coerceAtMost(rango.last) }, escala = 1.5f)
                BotonS(ColoresTF.Amarillo, IconoBotonS.ABAJO, alTocar = { horas = (horas - 1).coerceAtLeast(rango.first) }, escala = 1.5f)
            }
            Spacer(Modifier.weight(1f))
            BotonL(ColoresTF.Amarillo, "AHÍ MERO", alTocar = { alContinuar(horas * 60) })
        }
    }
}

/**
 * Paso 10 (M4.11): permisos del bloqueo y apps de cada grupo. En iOS: `ConfPermisosView`
 * (un switch de notificaciones y dos `SelectorAppsButton`). En Android los permisos son
 * varios y se dan en Ajustes: los lleva `PermisosBloqueoScreen` (con el aviso de
 * accesibilidad de Play), y las apps `SelectorAppsScreen`; aquí se ve cómo van.
 */
@Composable
fun ConfPermisosPaso(
    viewModel: ConfPermisosViewModel,
    alAbrirPermisos: () -> Unit,
    alElegirApps: (TipoGrupoApps) -> Unit,
    alContinuar: () -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refrescar() }
    ContenidoConfPermisos(
        estado = estado,
        alAbrirPermisos = alAbrirPermisos,
        alElegirApps = alElegirApps,
        alContinuar = { if (viewModel.puedeContinuar()) alContinuar() },
    )
}

@Composable
private fun ContenidoConfPermisos(
    estado: EstadoConfPermisos,
    alAbrirPermisos: () -> Unit,
    alElegirApps: (TipoGrupoApps) -> Unit,
    alContinuar: () -> Unit,
) {
    var mostrandoAviso by remember { mutableStateOf(false) }
    // Encabezado, permisos, cada grupo de apps y el pie entran en orden (iOS 1.2).
    val visibles = rememberGuion(listOf(150L, 200L, 150L, 150L, 200L))
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(
                Modifier.padding(top = 20.dp).entrada(EntradaLucha.SELLO, visibles >= 1),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PreguntaDecorada("Ya meritooo", Modifier.semantics { heading() })
                TextoPaso("Necesitamos algunos permisos para poder ayudarte.", tamano = 16)
            }
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll).padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // En iOS aquí va el switch de notificaciones; en Android los permisos son varios y
                // se dan en Ajustes, desde PermisosBloqueoScreen.
                PanelOnboarding(
                    "Permisos",
                    Modifier.entrada(EntradaLucha.POP, visibles >= 2),
                    icono = R.drawable.simbolo_exclamacion_amarillo,
                    info = "Con ellos bloqueamos tus apps de distracción, medimos tu tiempo de uso y te avisamos de tus misiones y premios. Se dan en Ajustes y te llevamos de la mano.",
                ) {
                    ListaPermisos(estado.permisos)
                    BotonPanel(
                        if (estado.permisos.completos) "¡LISTOS!" else "DAR PERMISOS",
                        if (estado.permisos.completos) ColoresTF.Verde else ColoresTF.Morado,
                        alAbrirPermisos,
                    )
                }
                SeccionApps(
                    R.drawable.ejercicio_icon, "Apps de distracción", "Las que te quitan más tiempo.",
                    "Se bloquean durante las misiones con temporizador y cuando llegas a tu límite diario. Cada hora sin abrirlas te da energía y sube la liga Fuera de las cuerdas.",
                    estado.appsDistraccion, Modifier.entrada(EntradaLucha.POP, visibles >= 3),
                ) { alElegirApps(TipoGrupoApps.DISTRACCION) }
                SeccionApps(
                    R.drawable.lectura_icon, "Apps educativas", "Las que usas para aprender.",
                    "Nunca se bloquean: al contrario, cada 5 minutos de uso te dan energía y suben la liga La llave del Saber.",
                    estado.appsEducativas, Modifier.entrada(EntradaLucha.POP, visibles >= 4),
                ) { alElegirApps(TipoGrupoApps.EDUCATIVAS) }
            }
            BannerError(estado.error)
            Column(
                Modifier.entrada(EntradaLucha.POP, visibles >= 5),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Aviso de Privacidad",
                    style = arvo(14).copy(textDecoration = TextDecoration.Underline),
                    color = ColoresTF.Blanco,
                    modifier = Modifier.clickable(role = Role.Button) { mostrandoAviso = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
                BotonL(ColoresTF.Amarillo, "ESTOY DE ACUERDO", alTocar = alContinuar)
                TextoPaso("Antes de usar tus datos sensibles te pediremos tu autorización.", Modifier.padding(horizontal = 12.dp), tamano = 14)
            }
        }
    }
    if (mostrandoAviso) {
        DialogoPantallaCompleta(alAtras = { mostrandoAviso = false }) {
            AvisoPrivacidadSensibles(null, autorizando = false, alAutorizar = {}, alCerrar = { mostrandoAviso = false })
        }
    }
}

/** Cómo va cada permiso de Android, uno por renglón. */
@Composable
private fun ListaPermisos(p: EstadoPermisos) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            p.accesibilidad to "Bloqueo de apps",
            p.accesoAlUso to "Tiempo de uso",
            p.notificaciones to "Notificaciones",
        ).forEach { (listo, nombre) ->
            Text(
                (if (listo) "✓  " else "✗  ") + nombre,
                style = arvo(14),
                color = if (listo) ColoresTF.Blanco else ColoresTF.Blanco.copy(alpha = 0.7f),
            )
        }
    }
}

private fun textoApps(cantidad: Int) = when (cantidad) {
    0 -> "SELECCIONAR APPS"
    1 -> "1 APP ELEGIDA"
    else -> "$cantidad APPS ELEGIDAS"
}

/** Un grupo de apps: para qué sirve y el botón para elegirlas. En iOS: `ConfPermisosView.seccionApps`. */
@Composable
private fun SeccionApps(
    @DrawableRes icono: Int,
    titulo: String,
    descripcion: String,
    info: String,
    cantidad: Int,
    modifier: Modifier = Modifier,
    alElegir: () -> Unit,
) {
    PanelOnboarding(titulo, modifier, icono = icono, info = info) {
        Text(descripcion, style = arvo(14), color = ColoresTF.Blanco)
        BotonPanel(textoApps(cantidad), if (cantidad > 0) ColoresTF.Verde else ColoresTF.Morado, alElegir)
    }
}

/** El botón grande dentro de un panel, centrado y un poco más chico para que quepa. */
@Composable
private fun BotonPanel(texto: String, color: Color, alTocar: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BotonL(color, texto, alTocar, ancho = 280.dp)
    }
}

/** Paso 11: límite diario y avisos de cada grupo. En iOS: `ConfUsoMaxView`. */
@Composable
fun ConfUsoMaxPaso(viewModel: ConfUsoMaxViewModel, tiempoInicialMinutos: Int, alContinuar: (ConfiguracionGrupoApps) -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(tiempoInicialMinutos) { viewModel.aplicarSugerencia(tiempoInicialMinutos) }
    ContenidoConfUsoMax(
        estado = estado,
        alCambiar = viewModel::cambiar,
        alContinuar = { viewModel.guardar(alContinuar) },
    )
    AlertaRingo(
        visible = estado.error != null,
        titulo = "No se pudo guardar",
        mensaje = recordarUltimo(estado.error).orEmpty(),
        alCerrar = viewModel::limpiarError,
    )
}

@Composable
private fun ContenidoConfUsoMax(
    estado: EstadoConfUsoMax,
    alCambiar: (TipoGrupoApps, CampoConfiguracionGrupoApps, Int) -> Unit,
    alContinuar: () -> Unit,
) {
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            PreguntaDecorada("Configuración Inicial", Modifier.padding(top = 20.dp).semantics { heading() })
            TextoPaso("Define cuánto tiempo puedes usar cada grupo de apps al día.", tamano = 16)
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll).padding(horizontal = 4.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                val distraccion = TipoGrupoApps.DISTRACCION
                PanelOnboarding(distraccion.nombreVisible, icono = R.drawable.ejercicio_icon) {
                    val sugerencia = estado.limiteSugeridoMinutos
                    val usoInicial = estado.tiempoInicialMinutos
                    if (sugerencia != null && usoInicial != null) {
                        Text(
                            "Te sugerimos ${duracionOnboarding(sugerencia)} al día: 30 min menos que tus ${duracionOnboarding(usoInicial)} actuales.",
                            style = arvo(13), color = ColoresTF.Blanco,
                        )
                    }
                    distraccion.camposConfigurables.forEachIndexed { i, campo ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(ColoresTF.Blanco.copy(alpha = 0.2f)))
                        val minutos = ((estado.de(distraccion).valor(campo) ?: 0L) / 60).toInt()
                        val maximo = if (campo == CampoConfiguracionGrupoApps.TIEMPO_MAXIMO_DIARIO) ConfiguracionGrupoApps.MINUTOS_MAXIMOS_DIARIOS else 600
                        FilaCampo(campo, minutos, maximo) { alCambiar(distraccion, campo, it) }
                    }
                }
                // Con apps educativas los avisos van cada 5 min fijos: son las vueltas que paga "Rastreo educativo".
                PanelOnboarding(TipoGrupoApps.EDUCATIVAS.nombreVisible, icono = R.drawable.lectura_icon) {
                    Text(
                        "Te avisamos cada 5 min de uso, y cada vuelta te da energía y sube la liga La llave del Saber.",
                        style = arvo(13), color = ColoresTF.Blanco,
                    )
                }
            }
            BotonL(ColoresTF.Amarillo, "CONTINUAR", alTocar = alContinuar)
        }
    }
}

/** "45 min", "2 h", "1 h 30 min". En iOS: `ConfUsoMaxView.duracion(minutos:)`. */
internal fun duracionOnboarding(minutos: Int): String = when {
    minutos < 60 -> "$minutos min"
    minutos % 60 == 0 -> "${minutos / 60} h"
    else -> "${minutos / 60} h ${minutos % 60} min"
}

/** Un campo del grupo: amarillo baja, verde sube; en 0 queda apagado. En iOS: `CampoConfiguracionRow`. */
@Composable
private fun FilaCampo(campo: CampoConfiguracionGrupoApps, minutos: Int, maximo: Int, alCambiar: (Int) -> Unit) {
    val valor = when {
        minutos > 0 -> duracionOnboarding(minutos)
        campo == CampoConfiguracionGrupoApps.TIEMPO_MAXIMO_DIARIO -> "Sin límite"
        else -> "Sin avisos"
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(campo.titulo, style = arvo(16), color = ColoresTF.Blanco)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val puedeBajar = minutos > 0
            val puedeSubir = minutos < maximo
            BotonS(
                ColoresTF.Amarillo, IconoBotonS.ABAJO,
                { alCambiar((minutos - ReglasOnboarding.PASO_MINUTOS).coerceAtLeast(0)) },
                Modifier.saturacion(if (puedeBajar) 1f else 0.3f).semantics { contentDescription = "Bajar ${campo.titulo.lowercase()}: $valor" },
                habilitado = puedeBajar,
            )
            TituloQueCabe(valor, 36, Modifier.weight(1f), escalaMinima = 0.6f)
            BotonS(
                ColoresTF.Verde, IconoBotonS.ARRIBA,
                { alCambiar((minutos + ReglasOnboarding.PASO_MINUTOS).coerceAtMost(maximo)) },
                Modifier.saturacion(if (puedeSubir) 1f else 0.3f).semantics { contentDescription = "Subir ${campo.titulo.lowercase()}: $valor" },
                habilitado = puedeSubir,
            )
        }
        Text(campo.descripcion, style = TextStyle(fontFamily = Arvo, fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.9f), textAlign = TextAlign.Center)
    }
}

/** Paso 12: horario de sueño y colchón. En iOS: `ConfHabitoView`. */
@Composable
fun ConfHabitoPaso(
    viewModel: ConfHabitoViewModel,
    consentimiento: ConsentimientoViewModel = hiltViewModel(),
    alContinuar: (ConfiguracionHabitoSueno) -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Encabezado, horario, colchón y botón entran en orden (iOS 1.2).
    val visibles = rememberGuion(listOf(150L, 200L, 150L, 200L))
    FondoOnboarding {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(
                Modifier.padding(top = 20.dp).entrada(EntradaLucha.SELLO, visibles >= 1),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PreguntaDecorada("Hábitos de sueño", Modifier.semantics { heading() }, tamano = 32.sp)
                TextoPaso("Cuéntanos tus horarios para cuidar tu descanso.", tamano = 16)
            }
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).desvanecidoInferior(scroll.canScrollForward).verticalScroll(scroll).padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                PanelOnboarding(
                    "Horario de sueño",
                    Modifier.entrada(EntradaLucha.POP, visibles >= 2),
                    info = "Entre la hora en que te duermes y la hora en que despiertas, tus apps de distracción se bloquean para que descanses.",
                ) {
                    FilaHora(R.drawable.sol_icon, "Despiertas a las", hora(estado.horaInicioDia)) { viewModel.cambiarInicio(it.hour * 60 + it.minute) }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(ColoresTF.Blanco.copy(alpha = 0.2f)))
                    FilaHora(R.drawable.luna_icon, "Te duermes a las", hora(estado.horaFinDia)) { viewModel.cambiarFin(it.hour * 60 + it.minute) }
                }
                PanelOnboarding(
                    "Colchón de uso",
                    Modifier.entrada(EntradaLucha.POP, visibles >= 3),
                    info = "Es el tiempo antes de dormir y después de despertar en el que no podrás usar el celular. Mínimo 20 min, máximo 2 horas.",
                ) {
                    Text("Sin celular justo antes de dormir y al despertar.", style = arvo(13), color = ColoresTF.Blanco)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                        BotonS(
                            ColoresTF.Amarillo, IconoBotonS.ABAJO, { viewModel.cambiarColchon(-ReglasOnboarding.PASO_MINUTOS) },
                            Modifier.semantics { contentDescription = "Menos 5 minutos" }, escala = 0.9f,
                        )
                        Box(Modifier.widthIn(min = 96.dp), contentAlignment = Alignment.Center) {
                            TextoConSombra(duracionOnboarding(estado.colchonUso), pirata(30), colorSombra = ColoresTF.Azul)
                        }
                        BotonS(
                            ColoresTF.Verde, IconoBotonS.ARRIBA, { viewModel.cambiarColchon(ReglasOnboarding.PASO_MINUTOS) },
                            Modifier.semantics { contentDescription = "Más 5 minutos" }, escala = 0.9f,
                        )
                    }
                }
            }
            // El horario de sueño es un dato sensible: se guarda solo con consentimiento.
            BotonL(ColoresTF.Amarillo, "CONTINUAR", {
                consentimiento.pedir(TratamientoSensible.SUENO, alRechazar = { viewModel.omitir(alContinuar) }) { viewModel.guardar(alContinuar) }
            }, Modifier.entrada(EntradaLucha.POP, visibles >= 4))
        }
    }
    AvisoConsentimiento(consentimiento)
    AlertaRingo(
        visible = estado.error != null,
        titulo = "No se pudo guardar",
        mensaje = recordarUltimo(estado.error).orEmpty(),
        alCerrar = viewModel::limpiarError,
    )
}

/** Ícono y [EtiquetaHora], que ya pinta el título a la izquierda y la hora a la derecha. En iOS: `ConfHabitoView.horaRow`. */
@Composable
private fun FilaHora(@DrawableRes icono: Int, titulo: String, valor: LocalTime, alCambiar: (LocalTime) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(icono), null, Modifier.size(30.dp))
        EtiquetaHora(titulo, valor, alCambiar, Modifier.weight(1f))
    }
}

private fun hora(minutos: Int): LocalTime = LocalTime.of(minutos / 60 % 24, minutos % 60)

@Preview(heightDp = 860)
@Composable
private fun ConfPermisosPreview() = TiempoFueraTheme {
    ContenidoConfPermisos(EstadoConfPermisos(EstadoPermisos(true, false, true, false), appsDistraccion = 3), {}, {}, {})
}

@Preview(heightDp = 860)
@Composable
private fun ConfUsoMaxPreview() = TiempoFueraTheme {
    ContenidoConfUsoMax(EstadoConfUsoMax(tiempoInicialMinutos = 300), { _, _, _ -> }, {})
}
