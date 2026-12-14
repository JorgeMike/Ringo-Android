package com.rudoestudio.tiempofuera.features.perfil

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.audio.LocalAudio
import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BannerError
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.CuadrilateroIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaHora
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloQueCabe
import com.rudoestudio.tiempofuera.core.designsystem.componentes.formaDetras
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import com.rudoestudio.tiempofuera.domain.servicios.Sonido
import com.rudoestudio.tiempofuera.features.bloqueo.PermisosBloqueoViewModel
import com.rudoestudio.tiempofuera.features.bloqueo.recordarPedirNotificaciones
import com.rudoestudio.tiempofuera.features.privacidad.AvisoConsentimiento
import com.rudoestudio.tiempofuera.features.privacidad.ConsentimientoViewModel
import java.time.LocalTime

private val ArvoBold = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold)
private val ArvoNormal = TextStyle(fontFamily = Arvo)

/**
 * Configuración del tiempo en pantalla: límite diario, horario de sueño y grupos de apps. Va
 * dentro del perfil (antes vivía en Tiempo en pantalla). En iOS: `ConfiguracionView` (1.2).
 */
@Composable
fun ConfiguracionSeccion(
    alElegirApps: (TipoGrupoApps) -> Unit,
    viewModel: ConfiguracionViewModel = hiltViewModel(),
    consentimiento: ConsentimientoViewModel = hiltViewModel(),
    permisos: PermisosBloqueoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val estadoPermisos by permisos.estado.collectAsStateWithLifecycle()
    val pedirNotificaciones = recordarPedirNotificaciones(permisos::abrirNotificaciones, permisos::refrescar)
    // Al volver del selector de apps, las cuentas ya cambiaron.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.cargar()
        permisos.refrescar()
    }
    ContenidoConfiguracion(
        estado,
        faltanNotificaciones = !estadoPermisos.notificaciones,
        alPedirNotificaciones = pedirNotificaciones,
        alAjustarLimite = viewModel::ajustarLimite,
        alCambiarDespertar = viewModel::cambiarHoraDespertar,
        alCambiarDormir = viewModel::cambiarHoraDormir,
        alCambiarColchon = viewModel::cambiarColchon,
        // Sin consentimiento el horario no se edita: tocar el panel pide la autorización.
        alPedirConsentimiento = { consentimiento.pedir(TratamientoSensible.SUENO) { viewModel.suenoAutorizado() } },
        alElegirApps = alElegirApps,
    )
    AvisoConsentimiento(consentimiento)
}

@Composable
private fun ContenidoConfiguracion(
    estado: EstadoConfiguracion,
    faltanNotificaciones: Boolean,
    alPedirNotificaciones: () -> Unit,
    alAjustarLimite: (Int) -> Unit,
    alCambiarDespertar: (LocalTime) -> Unit,
    alCambiarDormir: (LocalTime) -> Unit,
    alCambiarColchon: (Int) -> Unit,
    alPedirConsentimiento: () -> Unit,
    alElegirApps: (TipoGrupoApps) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Encabezado()
        if (faltanNotificaciones) NotificacionesApagadas(alPedirNotificaciones)
        LimiteDiario(estado, alAjustarLimite)
        HorarioSueno(estado, alCambiarDespertar, alCambiarDormir, alCambiarColchon, alPedirConsentimiento)
        GruposDeAplicaciones(estado.appsElegidas, alElegirApps)
        BannerError(estado.error)
    }
}

/** El ícono de engrane con el título encimado 22 dp, como el `VStack(spacing: -22)` de iOS. */
@Composable
private fun Encabezado() {
    Box(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Configuración"; heading() },
        contentAlignment = Alignment.TopCenter,
    ) {
        Image(painterResource(R.drawable.config_icon), null, Modifier.size(72.dp))
        TituloGrande("Configuración", 40, Modifier.padding(top = 50.dp))
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    PanelIrregular(modifier.fillMaxWidth(), relleno = ColoresTF.PanelConfiguracion) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 20.dp), content = contenido)
    }
}

// MARK: Notificaciones

/** Solo sale si falta el permiso (M12.1). No existe en iOS: allá solo se pide en el onboarding. */
@Composable
private fun NotificacionesApagadas(alActivar: () -> Unit) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TituloQueCabe("Tu esquina está muda", 24, Modifier.fillMaxWidth())
            Text(
                "Sin notificaciones no podemos gritarte que tu racha está contra las cuerdas ni que se apagó tu protección.",
                style = ArvoNormal.copy(fontSize = 12.sp),
                color = ColoresTF.Blanco,
            )
            BotonL(ColoresTF.Amarillo, "ACTIVAR", alTocar = alActivar)
        }
    }
}

// MARK: Límite diario

@Composable
private fun LimiteDiario(estado: EstadoConfiguracion, alAjustar: (Int) -> Unit) {
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonAjuste(subir = false, habilitado = estado.puedeBajarLimite) { alAjustar(-5) }
            TituloQueCabe(estado.limiteDiarioSegundos?.let(::duracionConfiguracion) ?: "Sin límite", 56, Modifier.weight(1f))
            BotonAjuste(subir = true, habilitado = estado.puedeSubirLimite) { alAjustar(5) }
        }
        Spacer(Modifier.size(2.dp))
        Text("Límite diario", style = ArvoBold.copy(fontSize = 16.sp), color = ColoresTF.Blanco, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Ajusta en incrementos de 5 min.", style = ArvoNormal.copy(fontSize = 12.sp), color = ColoresTF.Blanco, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

/** Mismos botones que la misión de repeticiones: amarillo baja, verde sube. */
@Composable
private fun BotonAjuste(subir: Boolean, habilitado: Boolean, alTocar: () -> Unit) {
    val hapticos = LocalHapticFeedback.current
    BotonS(
        if (subir) ColoresTF.Verde else ColoresTF.Amarillo,
        if (subir) IconoBotonS.ARRIBA else IconoBotonS.ABAJO,
        alTocar = {
            hapticos.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            alTocar()
        },
        modifier = Modifier
            .saturacion(if (habilitado) 1f else 0.3f)
            .semantics { contentDescription = if (subir) "Aumentar límite diario" else "Disminuir límite diario" },
        escala = 0.8f,
        habilitado = habilitado,
    )
}

// MARK: Horario de sueño

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HorarioSueno(
    estado: EstadoConfiguracion,
    alCambiarDespertar: (LocalTime) -> Unit,
    alCambiarDormir: (LocalTime) -> Unit,
    alCambiarColchon: (Int) -> Unit,
    alPedirConsentimiento: () -> Unit,
) {
    val autorizado = estado.suenoAutorizado
    var editandoColchon by remember { mutableStateOf(false) }
    Box {
        Panel {
            Column(Modifier.alpha(if (autorizado) 1f else 0.5f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TituloQueCabe("Z z z...  Horario de sueño", 24, Modifier.fillMaxWidth(), Alignment.CenterStart)
                // Si no caben las dos horas, la de dormir baja de renglón.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(painterResource(R.drawable.sol_icon), null, Modifier.size(28.dp))
                    EtiquetaHora("Despiertas a las", hora(estado.sueno.horaInicioDia), alCambiarDespertar, compacta = true, habilitada = autorizado)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(painterResource(R.drawable.luna_icon), null, Modifier.size(18.dp, 28.dp))
                    EtiquetaHora("Te duermes a las", hora(estado.sueno.horaFinDia), alCambiarDormir, compacta = true, habilitada = autorizado)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextoQueCabe("Tiempo de colchón", ArvoBold.copy(fontSize = 15.sp), ColoresTF.Blanco, Modifier.weight(1f, fill = false))
                    Text(
                        "${estado.sueno.colchonUso} min",
                        style = ArvoBold.copy(fontSize = 15.sp),
                        color = ColoresTF.Blanco,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .background(ColoresTF.CajaValor)
                            .clickable(enabled = autorizado, role = Role.Button) { editandoColchon = true }
                            .semantics { contentDescription = "Tiempo de colchón, ${estado.sueno.colchonUso} minutos" }
                            .padding(horizontal = 22.dp, vertical = 3.dp),
                    )
                }
                Text(
                    "Es el tiempo antes de dormir y después de despertar durante el que se bloquean las apps configuradas. Puedes ajustarlo entre 20 min y 2 horas.",
                    style = ArvoNormal.copy(fontSize = 11.sp),
                    color = ColoresTF.Blanco,
                )
            }
        }
        if (!autorizado) {
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(role = Role.Button, onClickLabel = "Autorizar el uso de tu horario de sueño", onClick = alPedirConsentimiento),
            )
        }
    }
    if (editandoColchon) {
        SelectorColchon(
            actual = estado.sueno.colchonUso,
            alElegir = { alCambiarColchon(it); editandoColchon = false },
            alCerrar = { editandoColchon = false },
        )
    }
}

/** En iOS es una rueda; aquí, las opciones de 5 en 5 a la vista. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SelectorColchon(actual: Int, alElegir: (Int) -> Unit, alCerrar: () -> Unit) {
    var borrador by remember { mutableIntStateOf(actual) }
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Tiempo de colchón", fontFamily = PirataOne, fontSize = 24.sp, color = ColoresTF.Azul)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (ConfiguracionViewModel.COLCHON_MINIMO..ConfiguracionViewModel.COLCHON_MAXIMO step 5).forEach { minutos ->
                    val elegido = minutos == borrador
                    Text(
                        "$minutos min",
                        style = ArvoBold.copy(fontSize = 16.sp),
                        color = if (elegido) ColoresTF.Blanco else ColoresTF.Azul,
                        modifier = Modifier
                            .background(if (elegido) ColoresTF.Azul else ColoresTF.GrisClaro)
                            .clickable(role = Role.RadioButton) { borrador = minutos }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            BotonL(ColoresTF.Verde, "LISTO", alTocar = { alElegir(borrador) })
        }
    }
}

// MARK: Grupos de aplicaciones

@Composable
private fun GruposDeAplicaciones(appsElegidas: Map<TipoGrupoApps, Int>, alElegirApps: (TipoGrupoApps) -> Unit) {
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.moneda_icon), null, Modifier.size(30.dp, 34.dp))
                TituloQueCabe("Grupos de aplicaciones", 24, Modifier.weight(1f), Alignment.CenterStart)
            }
            Text(
                "Elige las apps y categorías que quieres incluir en cada grupo.",
                style = ArvoNormal.copy(fontSize = 12.sp),
                color = ColoresTF.Blanco,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Grupo(R.drawable.ejercicio_icon, "Distracción", appsElegidas[TipoGrupoApps.DISTRACCION] ?: 0, Modifier.weight(1f)) {
                    alElegirApps(TipoGrupoApps.DISTRACCION)
                }
                Grupo(R.drawable.lectura_icon, "Educativas", appsElegidas[TipoGrupoApps.EDUCATIVAS] ?: 0, Modifier.weight(1f)) {
                    alElegirApps(TipoGrupoApps.EDUCATIVAS)
                }
            }
        }
    }
}

@Composable
private fun Grupo(@DrawableRes icono: Int, nombre: String, cantidad: Int, modifier: Modifier, alTocar: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(painterResource(icono), null, Modifier.size(34.dp))
            TextoQueCabe(nombre, ArvoBold.copy(fontSize = 16.sp), ColoresTF.Blanco)
        }
        BotonEtiquetaApps(if (cantidad > 0) "$cantidad ${if (cantidad == 1) "app seleccionada" else "apps seleccionadas"}" else "Elegir apps", nombre, alTocar)
    }
}

/**
 * Etiqueta amarilla chica para abrir el selector de apps. En iOS: el `SelectorAppsButton`
 * con `compacto: true`.
 */
@Composable
private fun BotonEtiquetaApps(texto: String, grupo: String, alTocar: () -> Unit) {
    val audio = LocalAudio.current
    val forma = CuadrilateroIrregular.Etiqueta
    val medidor = rememberTextMeasurer()
    val densidad = LocalDensity.current
    BoxWithConstraints {
    // Se achica hasta 0.8 antes de cortarse, como el `minimumScaleFactor(0.8)` de iOS.
    val disponible = with(densidad) { (maxWidth - 32.dp).toPx() }
    val tamano = remember(texto, disponible) {
        listOf(12f, 11.5f, 11f, 10.5f, 10f, 9.6f).firstOrNull { t ->
            medidor.measure(texto, ArvoBold.copy(fontSize = t.sp), maxLines = 1).size.width <= disponible
        } ?: 9.6f
    }
    Text(
        texto,
        style = ArvoBold.copy(fontSize = tamano.sp),
        color = ColoresTF.AzulNoche,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(top = 2.dp, end = 4.dp, bottom = 5.dp) // la sombra asoma abajo a la derecha
            .formaDetras(forma, ColoresTF.AzulNoche, DpOffset(4.dp, 5.dp))
            .background(ColoresTF.Amarillo, forma)
            .border(1.5.dp, ColoresTF.Blanco, forma)
            .clickable(role = Role.Button, onClickLabel = "Elegir apps de $grupo") {
                audio.reproducir(Sonido.CLIC)
                alTocar()
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
    }
}

private fun hora(minutos: Int): LocalTime = LocalTime.of(minutos / 60 % 24, minutos % 60)

/** "1 h 25 min", "1 h 0 min", "40 min", como `ConfiguracionView.duracion` de iOS. */
internal fun duracionConfiguracion(segundos: Long): String {
    val minutos = maxOf(0L, segundos / 60)
    return if (minutos >= 60) "${minutos / 60} h ${minutos % 60} min" else "$minutos min"
}

@Preview(heightDp = 1100)
@Composable
private fun ConfiguracionPreview() = TiempoFueraTheme {
    Column(Modifier.background(ColoresTF.AzulTienda).padding(20.dp)) {
        ContenidoConfiguracion(
            EstadoConfiguracion(limiteDiarioSegundos = 75 * 60, appsElegidas = mapOf(TipoGrupoApps.DISTRACCION to 4)),
            faltanNotificaciones = true,
            {}, {}, {}, {}, {}, {}, {},
        )
    }
}
