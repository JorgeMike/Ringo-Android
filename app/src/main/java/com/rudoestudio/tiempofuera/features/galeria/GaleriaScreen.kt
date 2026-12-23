package com.rudoestudio.tiempofuera.features.galeria

import com.rudoestudio.tiempofuera.features.misiones.DemoLagartijas
import com.rudoestudio.tiempofuera.features.misiones.Esqueleto
import com.rudoestudio.tiempofuera.features.home.EventoRachaPantalla
import com.rudoestudio.tiempofuera.domain.perfil.OfertaReparacionRacha
import com.rudoestudio.tiempofuera.domain.perfil.EventoRacha
import com.rudoestudio.tiempofuera.features.privacidad.PeticionConsentimiento
import com.rudoestudio.tiempofuera.domain.privacidad.TratamientoSensible
import com.rudoestudio.tiempofuera.domain.ligas.RecompensaNivel
import com.rudoestudio.tiempofuera.features.ligas.VueloDePremios
import com.rudoestudio.tiempofuera.features.ligas.AnimacionCobro
import com.rudoestudio.tiempofuera.features.recompensas.PinataPantalla
import com.rudoestudio.tiempofuera.features.onboarding.pasos.FichaCodigoDemo
import com.rudoestudio.tiempofuera.features.recompensas.RachaActivadaPantalla
import com.rudoestudio.tiempofuera.features.recompensas.CompartibleRecompensa
import com.rudoestudio.tiempofuera.domain.misiones.DivisionMision
import com.rudoestudio.tiempofuera.features.onboarding.HabitoInicialViewModel
import com.rudoestudio.tiempofuera.features.onboarding.pasos.FirmaPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.RecompensaPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.HabitoInicialPaso
import com.rudoestudio.tiempofuera.features.onboarding.ConfPermisosViewModel
import com.rudoestudio.tiempofuera.features.onboarding.ConfUsoMaxViewModel
import com.rudoestudio.tiempofuera.features.onboarding.ConfHabitoViewModel
import com.rudoestudio.tiempofuera.features.onboarding.pasos.ConfPermisosPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.ConfUsoMaxPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.ConfHabitoPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.MetaPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.BandoPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.DivisionesPaso
import com.rudoestudio.tiempofuera.domain.perfil.PropositoUsuario
import androidx.hilt.navigation.compose.hiltViewModel
import com.rudoestudio.tiempofuera.features.onboarding.DatosViewModel
import com.rudoestudio.tiempofuera.features.onboarding.pasos.BienvenidaPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.DatosPaso
import com.rudoestudio.tiempofuera.features.onboarding.pasos.GuiaLuchadoresPaso
import java.time.LocalDate
import com.rudoestudio.tiempofuera.core.designsystem.componentes.recordarUltimo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.DialogoPantallaCompleta
import com.rudoestudio.tiempofuera.features.home.titulo
import com.rudoestudio.tiempofuera.features.home.ResumenSemanalPantalla
import com.rudoestudio.tiempofuera.features.home.SugerenciaTarjeta
import com.rudoestudio.tiempofuera.domain.perfil.TipoPersonalidad
import com.rudoestudio.tiempofuera.domain.habitos.ResumenSemanal
import com.rudoestudio.tiempofuera.domain.habitos.TipoSugerencia
import com.rudoestudio.tiempofuera.domain.habitos.Sugerencia
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_LIGA
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_ANDROID
import com.rudoestudio.tiempofuera.data.catalogo.CATALOGO_MISIONES_DIARIAS
import com.rudoestudio.tiempofuera.features.misiones.tieneDemo
import com.rudoestudio.tiempofuera.features.misiones.DemoMision
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.mutableIntStateOf
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoPanel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.fondoFranja
import com.rudoestudio.tiempofuera.core.designsystem.componentes.desvanecidoInferior
import com.rudoestudio.tiempofuera.core.designsystem.componentes.saturacion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TituloGrande
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PopupRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PestanaBarra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelOnboarding
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PanelIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoTienda
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaSeccion
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaIrregular
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ContadorRecurso
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonLCompacto
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BarraNavegacionRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AlertaRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.AccionPopup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.designsystem.color
import com.rudoestudio.tiempofuera.core.designsystem.colorObscuro
import com.rudoestudio.tiempofuera.domain.luchadores.Rareza
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BadgeTemporizador
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BannerError
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BarraProgresoParalelogramo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Boton3D
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonL
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonRegresar
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.EtiquetaHora
import com.rudoestudio.tiempofuera.core.designsystem.componentes.FondoLuchador
import com.rudoestudio.tiempofuera.core.designsystem.componentes.HeaderPuntos
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoBotonS
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenIos1x
import com.rudoestudio.tiempofuera.core.designsystem.componentes.ImagenPixel
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TarjetaLuchador
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IndicadorNivelLuchador
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IconoApp
import com.rudoestudio.tiempofuera.core.designsystem.componentes.IndicadorTiempo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.SeccionRecompensas
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TemporizadorBadges
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoConSombra
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoContorno
import com.rudoestudio.tiempofuera.core.designsystem.componentes.TextoEnParalelogramo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.Titulo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.espiral
import com.rudoestudio.tiempofuera.core.hapticos.LocalHaptics
import com.rudoestudio.tiempofuera.core.preview.DatosPreview
import com.rudoestudio.tiempofuera.core.hapticos.hapticAlTocar
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.EstiloImpacto
import com.rudoestudio.tiempofuera.domain.servicios.HapticService.TipoNotificacion
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.random.Random

/**
 * Herramienta de desarrollo: muestra los componentes de M0.6 para compararlos con iOS en
 * el teléfono. No es una pantalla de la app; quitar el acceso antes de publicar.
 */
@Composable
fun GaleriaScreen(alVolver: () -> Unit) {
    var progreso by remember { mutableFloatStateOf(0.4f) }
    var error by remember { mutableStateOf<String?>(null) }
    var hora by remember { mutableStateOf(LocalTime.of(22, 30)) }
    val espiral = remember { Animatable(1f) }
    val alcance = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(ColoresTF.Celeste)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BotonRegresar(alVolver)
            Spacer(Modifier.width(12.dp))
            Text("Galería · M0", style = MaterialTheme.typography.headlineMedium, color = ColoresTF.Blanco)
        }

        Seccion("Botones") {
            BotonL(ColoresTF.Amarillo, "Continuar", alTocar = {})
            BotonL(ColoresTF.Verde, "Aceptar", alTocar = {})
            BotonL(ColoresTF.Verde, "No disponible", alTocar = {}, habilitado = false)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconoBotonS.entries.filter { it != IconoBotonS.VACIO }.forEach { BotonS(ColoresTF.Celeste, it, alTocar = {}) }
                BotonS(ColoresTF.Verde, IconoBotonS.CHECK, alTocar = {}, habilitado = false)
            }
            Boton3D(alTocar = {}) {
                Text("Botón 3D", style = MaterialTheme.typography.titleLarge, color = ColoresTF.Blanco,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 14.dp))
            }
        }

        Seccion("Textos") {
            Titulo("Ligas", "del barrio", Modifier.padding(top = 24.dp, bottom = 40.dp))
            TextoContorno("Contorno", MaterialTheme.typography.displayMedium, ColoresTF.Blanco, ColoresTF.AzulNoche, 3.dp)
            TextoConSombra("Con sombra", MaterialTheme.typography.displayMedium)
            Column(verticalArrangement = Arrangement.spacedBy((-6).dp)) {
                TextoEnParalelogramo("5 horas")
                TextoEnParalelogramo("al día", Modifier.padding(start = 40.dp))
            }
        }

        Seccion("Indicadores") {
            BarraProgresoParalelogramo(progreso, ColoresTF.Amarillo, Modifier.fillMaxWidth().height(18.dp))
            IndicadorTiempo(progreso, (progreso * 60).toInt(), ColoresTF.Verde, Modifier.fillMaxWidth())
            BotonL(ColoresTF.Naranja, "Cambiar progreso", alTocar = { progreso = Random.nextFloat() })
            TemporizadorBadges("12:34")
            BadgeTemporizador('7')
            BannerError(error, Modifier.fillMaxWidth())
            BotonL(ColoresTF.Rojo, if (error == null) "Mostrar error" else "Ocultar error", alTocar = {
                error = if (error == null) "No se pudo guardar tu progreso. Intenta otra vez." else null
            })
        }

        Seccion("Encabezados") {
            HeaderPuntos(puntosPoder = 1250, monedas = 340, alTocarPerfil = {}, alTocarTienda = {})
            SeccionRecompensas(puntosPoder = 50, monedas = 20, exp = 100, modifier = Modifier.padding(vertical = 16.dp))
            EtiquetaHora("Hora de dormir", hora, alCambiar = { hora = it })
            EtiquetaHora("Hora de dormir", hora, alCambiar = { hora = it }, compacta = true)
        }

        Seccion("Luchador") {
            Rareza.entries.forEachIndexed { i, rareza ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(90.dp), contentAlignment = Alignment.Center) {
                        FondoLuchador(rareza.color, rareza.colorObscuro, Modifier.size(90.dp))
                        Image(painterResource(R.drawable.ringo), contentDescription = null, modifier = Modifier.size(70.dp))
                    }
                    IndicadorNivelLuchador(
                        nivel = 10 + i * 25, progreso = progreso, nombre = rareza.nombreVisible,
                        colorRareza = rareza.color, colorRarezaObscuro = rareza.colorObscuro,
                        muestraIndicadorSubirNivel = i == 3,
                    )
                }
            }
        }

        Seccion("Tarjeta de luchador · M7.7") {
            TarjetaLuchador(DatosPreview.luchadorSeleccionado)
        }

        Seccion("Imagen de iOS a 1x") {
            // PNG de `drawable-nodpi`: cada pixel es un dp, como un punto en iOS.
            ImagenIos1x(R.drawable.racha_badge)
        }

        Seccion("Imagen pixel") {
            // Sprites de 32 px escalados sin suavizar, con su proporción.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                ImagenPixel(R.drawable.ringo, 60.dp)
                ImagenPixel(R.drawable.el_serenisimo, 100.dp)
                ImagenPixel(R.drawable.i_5_kz, 140.dp)
            }
        }

        Seccion("Íconos de apps · M3.2") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Ajustes y la propia app existen en cualquier teléfono; el último no existe (cuadro gris).
                IconoApp("com.android.settings")
                IconoApp(LocalContext.current.packageName)
                IconoApp("app.que.no.existe")
            }
        }

        Seccion("Hápticos · M0.8") {
            val h = LocalHaptics.current
            val pruebas = listOf<Pair<String, () -> Unit>>(
                "Ligero" to { h.impacto(EstiloImpacto.LIGERO) },
                "Medio" to { h.impacto(EstiloImpacto.MEDIO) },
                "Fuerte" to { h.impacto(EstiloImpacto.FUERTE) },
                "Suave" to { h.impacto(EstiloImpacto.SUAVE) },
                "Rígido" to { h.impacto(EstiloImpacto.RIGIDO) },
                "Selección" to { h.seleccion() },
                "Éxito" to { h.notificacion(TipoNotificacion.EXITO) },
                "Advertencia" to { h.notificacion(TipoNotificacion.ADVERTENCIA) },
                "Error" to { h.notificacion(TipoNotificacion.ERROR) },
                "Sacudida 1 s" to { h.sacudidaFuerte(1.0) },
                "Vidrio roto" to { h.vibrarRompimientoDeVidrio() },
                "Respiración" to { h.vibrarRespiracion(0.5f) },
            )
            pruebas.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    fila.forEach { (nombre, accion) ->
                        Boton3D(alTocar = accion, modifier = Modifier.width(150.dp)) {
                            Text(nombre, style = MaterialTheme.typography.titleSmall, color = ColoresTF.Blanco,
                                modifier = Modifier.padding(vertical = 10.dp))
                        }
                    }
                }
            }
            Text("Ticks (contador, de suave a fuerte):", style = MaterialTheme.typography.bodyMedium, color = ColoresTF.Blanco)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.2f, 0.4f, 0.6f, 0.8f, 1f).forEach { i ->
                    Boton3D(alTocar = { h.vibrarTick(i) }, color = ColoresTF.Morado, colorSombra = ColoresTF.MoradoObscuro) {
                        Text("${(i * 100).toInt()}", style = MaterialTheme.typography.titleSmall, color = ColoresTF.Blanco,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                }
            }
            BotonL(ColoresTF.Celeste, "Botón con hapticAlTocar", alTocar = {}, modifier = Modifier.hapticAlTocar())
        }

        Seccion("Efecto espiral") {
            Image(
                painterResource(R.drawable.sticker_3), contentDescription = null,
                modifier = Modifier.size(120.dp).espiral(espiral.value),
            )
            BotonL(ColoresTF.Morado, "Repetir espiral", alTocar = {
                alcance.launch {
                    espiral.snapTo(0f)
                    espiral.animateTo(1f, tween(1200))
                }
            })
        }
        Seccion("Botones · iOS 1.2") {
            BotonL(ColoresTF.Amarillo, "Ancho libre: 200", alTocar = {}, ancho = 200.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BotonL(ColoresTF.Amarillo, "PAUSAR", alTocar = {}, ancho = 150.dp)
                BotonL(ColoresTF.Rojo, "ME RINDO", alTocar = {}, ancho = 150.dp)
            }
            BotonL(ColoresTF.Verde, "Hundido (demo)", alTocar = {}, hundido = true)
            BotonLCompacto(ColoresTF.Amarillo, "COMPACTO 0.8", escala = 0.8f, alTocar = {})
            BotonLCompacto(ColoresTF.Rojo, "DESHABILITADO", escala = 0.6f, alTocar = {}, habilitado = false)
        }

        Seccion("Popups · M15.2") {
            var popup by remember { mutableStateOf(false) }
            var alerta by remember { mutableStateOf(false) }
            BotonL(ColoresTF.Amarillo, "PopupRingo", alTocar = { popup = true })
            BotonL(ColoresTF.Rojo, "AlertaRingo", alTocar = { alerta = true })
            PopupRingo(popup, "¡Resististe!", alCerrar = { popup = false }) {
                Text("Saliste sin comprar tiempo extra.", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco)
                BotonL(ColoresTF.Amarillo, "¡GENIAL!", alTocar = { popup = false }, ancho = 220.dp)
            }
            AlertaRingo(
                alerta, "¿Te rindes?", "Si sales ahora, no te llevas nada de esta misión.", alCerrar = { alerta = false },
                acciones = listOf(
                    AccionPopup("ME RINDO", AccionPopup.Estilo.PELIGRO),
                    AccionPopup("Seguir peleando", AccionPopup.Estilo.SECUNDARIO),
                ),
            )
        }

        Seccion("Consentimiento · M16.16") {
            // Solo para ver: no guarda la autorización.
            var tratamiento by remember { mutableStateOf<TratamientoSensible?>(null) }
            var visto by remember { mutableStateOf(TratamientoSensible.LAGARTIJAS) }
            TratamientoSensible.entries.forEach { t ->
                BotonLCompacto(ColoresTF.Celeste, t.name, escala = 0.8f, alTocar = { visto = t; tratamiento = t })
            }
            PopupRingo(tratamiento != null, "Tu privacidad", alCerrar = { tratamiento = null }) {
                PeticionConsentimiento(visto, autorizando = false, fallo = false, alAutorizar = { tratamiento = null }, alRechazar = { tratamiento = null })
            }
        }

        Seccion("Paneles · M15.2") {
            TituloGrande("Título grande", 36)
            EtiquetaIrregular("Resumen")
            EtiquetaSeccion("Récords")
            Text(
                "Franja", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco,
                modifier = Modifier.fillMaxWidth().fondoFranja().padding(12.dp),
            )
            Text(
                "Panel", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco,
                modifier = Modifier.fillMaxWidth().padding(8.dp).fondoPanel().padding(24.dp),
            )
            PanelIrregular(Modifier.fillMaxWidth().padding(end = 16.dp, bottom = 24.dp)) {
                Text("PanelIrregular", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco, modifier = Modifier.padding(32.dp))
            }
            PanelOnboarding("Tu edad", icono = R.drawable.luna_icon, info = "La pedimos para cuidar que la app sea para tu edad. No se la damos a nadie.") {
                Text("Contenido del panel", style = MaterialTheme.typography.bodyLarge, color = ColoresTF.Blanco)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ContadorRecurso(R.drawable.moneda_icon, 12500, "12,500 monedas")
                ContadorRecurso(R.drawable.sobre_cerrado_icon, 3, "3 sobres")
            }
        }

        Seccion("Fondo de la tienda · M15.2") {
            var capas by remember { mutableIntStateOf(3) }
            Box(Modifier.fillMaxWidth().height(220.dp).clipToBounds()) {
                FondoTienda(capasVisibles = capas)
            }
            BotonL(ColoresTF.Celeste, "Capas: $capas", alTocar = { capas = (capas + 1) % 4 })
        }

        Seccion("Desvanecido inferior · M15.2") {
            val scroll = rememberScrollState()
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .desvanecidoInferior(scroll.canScrollForward)
                    .verticalScroll(scroll),
            ) {
                repeat(12) { Text("Renglón ${it + 1}", style = MaterialTheme.typography.titleMedium, color = ColoresTF.Blanco) }
            }
        }

        Seccion("Demos de misión · M15.4") {
            // Una misión del catálogo de cada tipo que tiene demo.
            val ejemplos = remember {
                (CATALOGO_MISIONES_DIARIAS + CATALOGO_MISIONES_LIGA + CATALOGO_MISIONES_ANDROID)
                    .filter { tieneDemo(it.tipoMision) }
                    .distinctBy { it.tipoMision }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ejemplos.forEach { m ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(m.tipoMision?.name.orEmpty(), color = ColoresTF.Blanco)
                        DemoMision(m, R.drawable.ringo)
                    }
                }
            }
        }

        Seccion("Saturación · M15.6") {
            var saturacion by remember { mutableIntStateOf(0) }
            val valores = listOf(1f, 0.2f, 0f)
            BotonL(
                ColoresTF.Verde, "Saturación: ${valores[saturacion]}",
                alTocar = { saturacion = (saturacion + 1) % valores.size },
                modifier = Modifier.saturacion(valores[saturacion]),
            )
        }

        Seccion("Barra de navegación · M15.2") {
            var pestana by remember { mutableIntStateOf(0) }
            val pestanas = listOf(
                PestanaBarra("Inicio", R.drawable.home_icon),
                PestanaBarra("Luchadores", R.drawable.luchadores_icon),
                PestanaBarra("Tienda", R.drawable.tienda_icon),
                PestanaBarra("Perfil", R.drawable.config_icon),
            )
            Box(Modifier.fillMaxWidth().background(ColoresTF.AzulTienda).padding(top = 24.dp)) {
                BarraNavegacionRingo(pestanas, pestana, { pestana = it })
            }
            Box(Modifier.fillMaxWidth().background(ColoresTF.AzulNoche).padding(top = 24.dp)) {
                BarraNavegacionRingo(pestanas, pestana, { pestana = it }, fundida = true)
            }
        }
        Seccion("Hábitos · M15.11") {
            var sugerencia by remember { mutableStateOf<Sugerencia?>(null) }
            var resumen by remember { mutableStateOf<ResumenSemanal?>(null) }
            listOf(
                Sugerencia(TipoSugerencia.BAJAR_LIMITE, nuevoLimiteMinutos = 105, otorgaSobre = true),
                Sugerencia(TipoSugerencia.SUBIR_LIMITE, nuevoLimiteMinutos = 135),
                Sugerencia(TipoSugerencia.ADELANTAR_SUENO),
                Sugerencia(TipoSugerencia.HORA_DIFICIL, hora = 22),
            ).forEach { s -> BotonLCompacto(ColoresTF.Celeste, s.titulo.uppercase(), escala = 0.8f, alTocar = { sugerencia = s }) }
            // Los cuatro carteles del resumen (M16.11): ganaste, revancha, empate y primera semana.
            listOf(
                "RESUMEN · GANASTE" to 790, "RESUMEN · REVANCHA" to 500, "RESUMEN · EMPATE" to 640, "RESUMEN · PRIMERA" to null,
            ).forEach { (nombre, anterior) ->
                BotonLCompacto(ColoresTF.Amarillo, nombre, escala = 0.8f, alTocar = {
                    resumen = ResumenSemanal(LocalDate.now(), 640, anterior, diasSinLimite = 5, diasConDatos = 7, mejorDia = LocalDate.now().minusDays(3), diasRacha = 6)
                })
            }
            val actual = recordarUltimo(sugerencia)
            PopupRingo(sugerencia != null, actual?.titulo.orEmpty(), alCerrar = { sugerencia = null }) {
                actual?.let {
                    SugerenciaTarjeta(it, TipoPersonalidad.EXPLORADOR, null, null, false, alAceptar = { sugerencia = null }, alRechazar = { sugerencia = null })
                }
            }
            resumen?.let { r ->
                DialogoPantallaCompleta(alAtras = { resumen = null }) {
                    ResumenSemanalPantalla(r, imagenLuchador = "Ringo", nombreLuchador = "Ringo", alCerrar = { resumen = null })
                }
            }
        }
        Seccion("Esqueleto de lagartijas · M16.9") {
            // Arriba (brazos estirados) y abajo (hombros a la altura de las manos), como lo dibuja la misión.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(0.0 to ColoresTF.Verde, 1.0 to ColoresTF.Amarillo).forEach { (bajada, color) ->
                    Box(Modifier.size(120.dp, 160.dp).background(Color(0xFF2E2E2E))) {
                        Esqueleto(DemoLagartijas.pose(bajada), Modifier.fillMaxSize(), color)
                    }
                }
            }
        }
        Seccion("Evento de racha · M16.11") {
            // Solo para ver: reparar no cobra nada.
            var evento by remember { mutableStateOf<Pair<EventoRacha, OfertaReparacionRacha?>?>(null) }
            listOf(
                "PERDIDA" to (EventoRacha.Perdida(12) to null),
                "PERDIDA · NO ALCANZA" to (EventoRacha.Perdida(12) to OfertaReparacionRacha(12, 600, 450)),
                "PERDIDA · ALCANZA" to (EventoRacha.Perdida(12) to OfertaReparacionRacha(12, 600, 900)),
                "SALVADA · SIN PROTECTORES" to (EventoRacha.Salvada(12, 1, 0) to null),
                "SALVADA · QUEDAN 2" to (EventoRacha.Salvada(12, 1, 2) to null),
            ).forEach { (nombre, e) -> BotonLCompacto(ColoresTF.Celeste, nombre, escala = 0.8f, alTocar = { evento = e }) }
            evento?.let { (e, oferta) ->
                DialogoPantallaCompleta(alAtras = { evento = null }) {
                    EventoRachaPantalla(e, oferta, reparando = false, alReparar = { evento = null }, alCerrar = { evento = null })
                }
            }
        }
        Seccion("Onboarding · M15.3") {
            // Para ver los pasos rediseñados sin repetir el onboarding (que vuelve a mandar el perfil).
            var paso by remember { mutableStateOf<String?>(null) }
            listOf("BIENVENIDA", "FICHA DE INSCRIPCIÓN", "FICHA · CÓDIGO", "META", "BANDO", "DIVISIONES", "PERMISOS", "USO MÁXIMO", "HÁBITO", "GUÍA DE LUCHADORES", "FIRMA", "SOBRE", "SOBRE POR REGRESAR", "HÁBITO INICIAL", "COMPARTIR RACHA").forEach { nombre ->
                BotonLCompacto(ColoresTF.Celeste, nombre, escala = 0.8f, alTocar = { paso = nombre })
            }
            paso?.let { nombre ->
                DialogoPantallaCompleta(alAtras = { paso = null }) {
                    when (nombre) {
                        "BIENVENIDA" -> BienvenidaPaso({ paso = null }, { paso = null })
                        "FICHA DE INSCRIPCIÓN" -> DatosPaso(hiltViewModel<DatosViewModel>()) { paso = null }
                        "FICHA · CÓDIGO" -> FichaCodigoDemo()
                        "META" -> MetaPaso(PropositoUsuario.DEJAR_CELULAR) { paso = null }
                        "BANDO" -> BandoPaso(TipoPersonalidad.DIPLOMATICO) { paso = null }
                        "DIVISIONES" -> DivisionesPaso(emptySet()) { paso = null }
                        // Solo para ver: sus botones de continuar guardan la configuración de verdad.
                        "PERMISOS" -> ConfPermisosPaso(hiltViewModel<ConfPermisosViewModel>(), {}, {}) { paso = null }
                        "USO MÁXIMO" -> ConfUsoMaxPaso(hiltViewModel<ConfUsoMaxViewModel>(), 300) { paso = null }
                        "HÁBITO" -> ConfHabitoPaso(hiltViewModel<ConfHabitoViewModel>()) { paso = null }
                        "FIRMA" -> FirmaPaso { paso = null }
                        // Solo para ver: abrir el sobre o "¡A ENTRENAR!" guardan de verdad.
                        "SOBRE" -> RecompensaPaso(regresa = false) { paso = null }
                        "SOBRE POR REGRESAR" -> RecompensaPaso(regresa = true) { paso = null }
                        "HÁBITO INICIAL" -> HabitoInicialPaso(hiltViewModel<HabitoInicialViewModel>(), setOf(DivisionMision.LECTURA, DivisionMision.EJERCICIO)) { paso = null }
                        // La imagen que se comparte lleva el logotipo (M15.1); no guarda nada.
                        "COMPARTIR RACHA" -> CompartibleRecompensa { RachaActivadaPantalla(7, R.drawable.ringo) { paso = null } }
                        else -> GuiaLuchadoresPaso({ paso = null })
                    }
                }
            }
        }
        Seccion("Recompensas · M7") {
            // Solo la pantalla: no abre los sobres ni da nada.
            var pinata by remember { mutableStateOf(false) }
            BotonLCompacto(ColoresTF.Celeste, "PIÑATA", escala = 0.8f, alTocar = { pinata = true })
            if (pinata) {
                DialogoPantallaCompleta(alAtras = { pinata = false }) {
                    CompartibleRecompensa { PinataPantalla(listOf(Rareza.COMUN, Rareza.RARO, Rareza.EPICO)) { pinata = false } }
                }
            }
        }
        Seccion("Cobrar nivel · M9.2") {
            // Solo la animación: no cobra nada.
            val alcance = rememberCoroutineScope()
            listOf(false, true).forEach { par ->
                val cobro = remember { AnimacionCobro() }
                Box(Modifier.size(260.dp, 110.dp).background(ColoresTF.AzulNoche)) {
                    VueloDePremios(cobro, RecompensaNivel(10, 20, emptyList()), R.drawable.ringo, par, Modifier.matchParentSize())
                }
                BotonLCompacto(
                    ColoresTF.Verde, if (par) "RECLAMAR (PAR)" else "RECLAMAR (IMPAR)", escala = 0.8f,
                    alTocar = { alcance.launch { cobro.correr(cobrar = {}, seCobro = { true }, alRecibir = {}) } },
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(ColoresTF.Azul.copy(alpha = 0.35f)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titulo, style = MaterialTheme.typography.displaySmall, color = ColoresTF.Amarillo)
        HorizontalDivider(color = Color.White.copy(alpha = 0.3f))
        contenido()
    }
}
