package com.rudoestudio.tiempofuera.features.perfil

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.rudoestudio.tiempofuera.core.designsystem.PirataOne
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DiagonalShape
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaSeccion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja

import com.rudoestudio.tiempofuera.core.designsystem.Arvo
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudoestudio.tiempofuera.BuildConfig
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.AssetsIos
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.TiempoFueraTheme
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.domain.configuracion.EdicionGrupoApps
import com.rudoestudio.tiempofuera.domain.configuracion.TipoGrupoApps
import com.rudoestudio.tiempofuera.domain.perfil.RachaVigencia
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.perfil.UserProfile
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tab Perfil (M11.1–M11.3, rediseño de iOS 1.2 en M15.15): un resumen arriba, la
 * configuración del tiempo en pantalla ([ConfiguracionSeccion]) y, en paneles del mismo
 * estilo, lo que solo tiene Android (personalidad, permisos, seguimiento, hora difícil, nube).
 * En iOS: `UserProfileEditView`. Los números y la sesión solo se editan/ven en debug.
 */
@Composable
fun PerfilScreen(
    alElegirApps: (TipoGrupoApps) -> Unit,
    alEditarGrupo: (TipoGrupoApps) -> Unit,
    alAbrirPermisos: () -> Unit,
    viewModel: PerfilViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refrescar() }
    ContenidoPerfil(
        estado,
        alCambiarPersonalidad = viewModel::cambiarPersonalidad,
        alElegirApps = alElegirApps,
        alEditarGrupo = alEditarGrupo,
        alAbrirPermisos = alAbrirPermisos,
        alSincronizar = viewModel::sincronizar,
        alGuardarEstadisticas = viewModel::guardarEstadisticas,
        alEliminarCuenta = viewModel::eliminarCuenta,
        alApagarHoraDificil = viewModel::desactivarHoraDificil,
        alCambiarRespaldoHabitos = viewModel::cambiarRespaldoHabitos,
    )
    // Al borrar la cuenta, se avisa unos segundos y se borra todo lo local (la app se cierra).
    if (estado.cuentaBorrada) LaunchedEffect(Unit) {
        delay(4_000)
        viewModel.terminarBorrado()
    }
    AlertaRingo(
        visible = estado.cuentaBorrada,
        titulo = "Cuenta eliminada",
        mensaje = "Borramos tu cuenta y todo tu progreso. La app se va a cerrar; si vuelves, empiezas desde cero.",
        alCerrar = viewModel::terminarBorrado,
        acciones = listOf(AccionPopup("CERRAR")),
    )
}

@Composable
private fun ContenidoPerfil(
    estado: EstadoPerfil,
    alCambiarPersonalidad: (TipoPersonalidad) -> Unit,
    alElegirApps: (TipoGrupoApps) -> Unit,
    alEditarGrupo: (TipoGrupoApps) -> Unit,
    alAbrirPermisos: () -> Unit,
    alSincronizar: () -> Unit,
    alGuardarEstadisticas: (EstadisticasEditables) -> Unit,
    alEliminarCuenta: () -> Unit,
    alApagarHoraDificil: () -> Unit = {},
    alCambiarRespaldoHabitos: (Boolean) -> Unit = {},
    configuracion: @Composable () -> Unit = { ConfiguracionSeccion(alElegirApps) },
) {
    var confirmandoBorrado by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        FondoTienda(base = ColoresTF.AzulTienda, opacidadArte = 0.2f)
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .desvanecidoInferior(scroll.canScrollForward)
                .verticalScroll(scroll)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            val perfil = estado.perfil
            if (perfil != null) ResumenPerfil(perfil, estado.sesion?.email?.takeIf { it.isNotBlank() } ?: perfil.email)
            estado.error?.let { BannerErrorPerfil(it) }

            configuracion()

            // Lo que en iOS 1.2 ya no está en el perfil pero en Android no tiene otro lugar.
            if (perfil != null) Seccion("Tu personalidad") { SelectorPersonalidad(perfil.personalidadId, alCambiarPersonalidad) }

            Seccion("Más ajustes", ancho = 180.dp) {
                val n = estado.appsElegidas[TipoGrupoApps.PRODUCTIVIDAD] ?: 0
                FilaNavegable("Apps de productividad", if (n == 0) "Ninguna elegida" else "$n ${if (n == 1) "app" else "apps"}") {
                    alElegirApps(TipoGrupoApps.PRODUCTIVIDAD)
                }
                estado.gruposConfigurables.forEach { g ->
                    FilaNavegable("Seguimiento: ${g.nombreVisible.lowercase()}", EdicionGrupoApps.resumen(g, estado.configuraciones[g])) { alEditarGrupo(g) }
                }
                FilaNavegable("Permisos del bloqueo", "Revisa que todo esté prendido", alAbrirPermisos)
            }

            estado.horaDificil?.let { hora ->
                Seccion("Tu hora difícil", ancho = 180.dp) {
                    Nota("Te avisamos todos los días a las ${(hora + 23) % 24}:50, antes de las $hora:00, con una misión que da +50 % de monedas.")
                    BotonLCompacto(ColoresTF.Rojo, "APAGAR AVISO", escala = 0.6f, alTocar = alApagarHoraDificil, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }

            Seccion("En la nube") {
                Nota("Sube a la nube el progreso de tus ligas, tus luchadores y tus estadísticas. También se hace solo cada 12 horas.")
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (estado.sincronizando) {
                        CircularProgressIndicator(color = ColoresTF.Blanco)
                    } else {
                        BotonLCompacto(ColoresTF.Celeste, "SINCRONIZAR", escala = 0.6f, alTocar = alSincronizar)
                    }
                }
                estado.mensajeSincronizacion?.let { Nota(it) }
                // M15.12. En iOS el interruptor solo está en `UserProfileViewModel`; ninguna vista lo enseña.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Respaldar mis hábitos en mi cuenta", style = arvoBold(14), color = ColoresTF.Blanco)
                        Nota("Solo minutos y conteos, nunca qué apps. Así, si reinstalas, Tiempo Fuera no te olvida.")
                    }
                    Switch(
                        checked = estado.respaldarHabitos,
                        onCheckedChange = alCambiarRespaldoHabitos,
                        colors = SwitchDefaults.colors(checkedTrackColor = ColoresTF.Verde, checkedThumbColor = ColoresTF.Blanco),
                    )
                }
            }

            // Herramientas de desarrollo: en release nadie puede regalarse monedas.
            if (BuildConfig.DEBUG && perfil != null) {
                Seccion("Desarrollo", ancho = 170.dp) {
                    EditorEstadisticas(perfil, alGuardarEstadisticas)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(ColoresTF.Blanco.copy(alpha = 0.4f)))
                    InfoSesion(estado)
                }
            }

            // Google Play pide poder borrar la cuenta desde la app. En iOS: el "Eliminar cuenta" del perfil.
            Text(
                if (estado.borrandoCuenta) "Borrando tu cuenta…" else "Eliminar cuenta",
                style = arvoBold(14).copy(textDecoration = TextDecoration.Underline),
                color = ColoresTF.Blanco,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .defaultMinSize(minHeight = 44.dp)
                    .clickable(enabled = !estado.borrandoCuenta && perfil != null, role = Role.Button) { confirmandoBorrado = true }
                    .wrapContentHeight(),
            )
        }
    }
    AlertaRingo(
        visible = confirmandoBorrado,
        titulo = "¿Eliminar tu cuenta?",
        mensaje = "Se borrarán tu cuenta, tus luchadores, tu racha y todo tu progreso, aquí y en nuestros servidores. No se puede deshacer.",
        alCerrar = { confirmandoBorrado = false },
        acciones = listOf(
            AccionPopup("ELIMINAR", AccionPopup.Estilo.PELIGRO, alEliminarCuenta),
            AccionPopup("Cancelar", AccionPopup.Estilo.SECUNDARIO),
        ),
    )
}

/**
 * Tu luchador flotando, tu correo y tus cuatro números sobre una franja. En iOS:
 * `UserProfileEditView.resumenPerfil`.
 */
@Composable
private fun ResumenPerfil(perfil: UserProfile, email: String) {
    val l = perfil.luchadorSeleccionado
    val flotando = if (animacionesReducidas()) 0f else {
        val t = rememberInfiniteTransition(label = "flotar")
        val y by t.animateFloat(3f, -3f, infiniteRepeatable(tween(1_600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
        y
    }
    Row(
        Modifier.fillMaxWidth().fondoFranja().padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ImagenPixel(
            AssetsIos.imagen(l.imagen) ?: AssetsIos.imagen(l.nombre) ?: R.drawable.ringo, 76.dp,
            modifier = Modifier.graphicsLayer { translationY = flotando * density },
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TituloGrande(email.ifBlank { l.nombre }, if (email.length > 18) 20 else 26)
            val racha = RachaVigencia.diasVigentes(perfil.diasRacha, perfil.lastActivityDate)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Dato(R.drawable.moneda_icon, perfil.monedas, "monedas")
                Dato(R.drawable.protector_racha_icon, perfil.protectoresRacha, "protectores de racha")
                Dato(R.drawable.puntos_poder_icon, perfil.puntosPoder, "puntos de poder")
                Dato(R.drawable.racha_icon, racha, "días de racha")
            }
        }
    }
}

@Composable
private fun Dato(@DrawableRes icono: Int, valor: Int, etiqueta: String) {
    Row(
        Modifier.clearAndSetSemantics { contentDescription = "$valor $etiqueta" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(icono), null, Modifier.size(20.dp))
        Text("$valor", style = arvoBold(14), color = ColoresTF.Blanco, maxLines = 1)
    }
}

/** En iOS: `bannerError` del perfil (diagonal roja con borde negro). */
@Composable
private fun BannerErrorPerfil(mensaje: String) {
    val forma = remember { DiagonalShape(12.dp) }
    Text(
        mensaje,
        style = arvoBold(13),
        color = ColoresTF.Blanco,
        modifier = Modifier.fillMaxWidth().background(ColoresTF.Rojo, forma).border(2.dp, Color.Black, forma).padding(12.dp),
    )
}

/** Etiqueta chueca y panel de configuración debajo. En iOS: `UserProfileEditView.seccion`. */
@Composable
private fun Seccion(titulo: String, ancho: Dp = 170.dp, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EtiquetaSeccion(titulo, ancho = ancho)
        PanelIrregular(Modifier.fillMaxWidth(), relleno = ColoresTF.PanelConfiguracion) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorPersonalidad(actual: TipoPersonalidad, alElegir: (TipoPersonalidad) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoPersonalidad.entries.forEach { t ->
            val elegida = t == actual
            Text(
                t.clave,
                style = arvoBold(13),
                color = if (elegida) ColoresTF.AzulNoche else ColoresTF.Blanco,
                modifier = Modifier
                    .background(if (elegida) ColoresTF.Amarillo else Color.Transparent, CircleShape)
                    .border(1.5.dp, if (elegida) ColoresTF.Amarillo else ColoresTF.Blanco.copy(alpha = 0.5f), CircleShape)
                    .clickable(role = Role.RadioButton, onClickLabel = "Elegir ${t.clave}") { alElegir(t) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
    Nota(actual.descripcion)
}

@Composable
private fun FilaNavegable(titulo: String, detalle: String, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = arvoBold(14), color = ColoresTF.Blanco)
            Text(detalle, style = TextStyle(fontFamily = Arvo, fontSize = 12.sp), color = ColoresTF.Blanco.copy(alpha = 0.8f))
        }
        Text("›", fontFamily = PirataOne, fontSize = 32.sp, color = ColoresTF.Amarillo)
    }
}

/** Debug: cambiar los números a mano para probar. En iOS: `seccionDesarrollo`. */
@Composable
private fun ColumnScope.EditorEstadisticas(perfil: UserProfile, alGuardar: (EstadisticasEditables) -> Unit) {
    var poder by rememberSaveable(perfil.puntosPoder) { mutableStateOf("${perfil.puntosPoder}") }
    var racha by rememberSaveable(perfil.diasRacha) { mutableStateOf("${perfil.diasRacha}") }
    var monedas by rememberSaveable(perfil.monedas) { mutableStateOf("${perfil.monedas}") }
    var protectores by rememberSaveable(perfil.protectoresRacha) { mutableStateOf("${perfil.protectoresRacha}") }
    CampoNumero("Puntos de poder", poder) { poder = it }
    CampoNumero("Días invicto", racha) { racha = it }
    CampoNumero("Monedas", monedas) { monedas = it }
    CampoNumero("Protectores de racha (máx. ${UserProfile.MAX_PROTECTORES_RACHA})", protectores) { protectores = it }
    BotonLCompacto(
        ColoresTF.Amarillo, "GUARDAR", escala = 0.6f,
        alTocar = {
            alGuardar(EstadisticasEditables(poder.toIntOrNull() ?: 0, racha.toIntOrNull() ?: 0, monedas.toIntOrNull() ?: 0, protectores.toIntOrNull() ?: 0))
        },
        modifier = Modifier.align(Alignment.CenterHorizontally),
    )
}

@Composable
private fun CampoNumero(etiqueta: String, valor: String, alCambiar: (String) -> Unit) {
    val forma = remember { DiagonalShape(6.dp) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, style = arvoBold(13), color = ColoresTF.Blanco, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            valor,
            onValueChange = { nuevo -> alCambiar(nuevo.filter(Char::isDigit).take(7)) },
            singleLine = true,
            textStyle = arvoBold(15).copy(color = ColoresTF.Azul, textAlign = TextAlign.End),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(ColoresTF.Azul),
            modifier = Modifier
                .width(110.dp)
                .background(ColoresTF.Blanco, forma)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .semantics { contentDescription = etiqueta },
        )
    }
}

/** Debug: la sesión guardada y cuánto le queda al token. En iOS: la parte de sesión de `seccionDesarrollo`. */
@Composable
private fun InfoSesion(estado: EstadoPerfil) {
    val s = estado.sesion
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).background(if (s != null) Color(0xFF34C759) else Color(0xFFFF3B30), CircleShape))
        Text(if (s != null) "Sesión activa" else "Sin sesión", style = arvoBold(13), color = ColoresTF.Blanco)
    }
    if (s == null) return
    val restanteMin = (s.expiraEnMs - System.currentTimeMillis()) / 60_000
    val formato = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss", Locale("es", "MX"))
    FilaInfo("Email", s.email)
    FilaInfo("Token restante", if (restanteMin > 0) "$restanteMin min" else "Expirado (se renueva solo)")
    FilaInfo("Expira", Instant.ofEpochMilli(s.expiraEnMs).atZone(ZoneId.systemDefault()).format(formato))
}

@Composable
private fun FilaInfo(titulo: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, style = arvoBold(12), color = ColoresTF.Blanco.copy(alpha = 0.8f))
        Spacer(Modifier.width(8.dp).weight(1f))
        Text(valor, style = arvoBold(12), color = ColoresTF.Blanco, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Nota(texto: String) = Text(texto, style = TextStyle(fontFamily = Arvo, fontSize = 12.sp), color = ColoresTF.Blanco)

private fun arvoBold(tamano: Int) = TextStyle(fontFamily = Arvo, fontWeight = FontWeight.Bold, fontSize = tamano.sp)

/** "Quitar animaciones" del sistema: el luchador deja de flotar (el `accessibilityReduceMotion` de iOS). */
@Composable
private fun animacionesReducidas(): Boolean {
    val contexto = LocalContext.current
    return remember { Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

@Preview(heightDp = 1800)
@Composable
private fun PerfilPreview() = TiempoFueraTheme {
    ContenidoPerfil(
        EstadoPerfil(perfil = DatosPreview.perfil, appsElegidas = mapOf(TipoGrupoApps.DISTRACCION to 4), horaDificil = 21),
        {}, {}, {}, {}, {}, {}, {},
        configuracion = {},
    )
}
