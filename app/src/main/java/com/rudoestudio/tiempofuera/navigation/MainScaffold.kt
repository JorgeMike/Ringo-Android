package com.rudoestudio.tiempofuera.navigation

import androidx.navigation.toRoute
import com.rudoestudio.tiempofuera.domain.luchadores.TipoLuchador
import com.rudoestudio.tiempofuera.features.luchadores.TiposLuchadorScreen
import androidx.annotation.DrawableRes
import com.rudoestudio.tiempofuera.R
import com.rudoestudio.tiempofuera.core.designsystem.componentes.BarraNavegacionRingo
import com.rudoestudio.tiempofuera.core.designsystem.componentes.PestanaBarra
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.rudoestudio.tiempofuera.core.designsystem.ColoresTF
import com.rudoestudio.tiempofuera.core.logging.AppLogger
import com.rudoestudio.tiempofuera.features.bloqueo.AvisoAccesibilidadScreen
import com.rudoestudio.tiempofuera.features.bloqueo.AvisoAccesoAlUsoScreen
import com.rudoestudio.tiempofuera.features.bloqueo.PermisosBloqueoScreen
import com.rudoestudio.tiempofuera.features.bloqueo.SelectorAppsScreen
import com.rudoestudio.tiempofuera.features.estadisticas.EstadisticasUsoScreen
import com.rudoestudio.tiempofuera.features.galeria.GaleriaScreen
import com.rudoestudio.tiempofuera.features.home.HomeScreen
import com.rudoestudio.tiempofuera.features.recompensas.RecompensasEncima
import com.rudoestudio.tiempofuera.features.misiones.BannerSesionMision
import com.rudoestudio.tiempofuera.features.misiones.MisionFlujoScreen
import com.rudoestudio.tiempofuera.features.home.RachaStatsScreen
import com.rudoestudio.tiempofuera.features.laboratorio.LaboratorioApiScreen
import com.rudoestudio.tiempofuera.features.ligas.LigaNivelesScreen
import com.rudoestudio.tiempofuera.features.luchadores.LuchadoresScreen
import com.rudoestudio.tiempofuera.features.perfil.EditarGrupoAppsScreen
import com.rudoestudio.tiempofuera.features.perfil.PerfilScreen
import com.rudoestudio.tiempofuera.features.tienda.TiendaScreen
import com.rudoestudio.tiempofuera.features.tiendamonedas.TiendaMonedasScreen
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

private enum class TabPrincipal(
    val ruta: Any,
    val claseRuta: KClass<*>,
    val etiqueta: String,
    @DrawableRes val icono: Int,
) {
    INICIO(GrafoInicio, GrafoInicio::class, "Inicio", R.drawable.home_icon),
    LUCHADORES(Luchadores, Luchadores::class, "Luchadores", R.drawable.luchadores_icon),
    TIENDA(Tienda, Tienda::class, "Tienda", R.drawable.tienda_icon),
    PERFIL(Perfil, Perfil::class, "Perfil", R.drawable.config_icon),
}

/** Las 4 tabs y todo lo que se abre desde ellas (en iOS: `MainTabView`). */
@Composable
fun MainScaffold(
    deepLinkPendiente: DeepLink?,
    alAtenderDeepLink: () -> Unit,
) {
    val navController = rememberNavController()
    val entrada by navController.currentBackStackEntryAsState()
    val destino = entrada?.destination
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(deepLinkPendiente) {
        val link = deepLinkPendiente ?: return@LaunchedEffect
        when (link) {
            is DeepLink.IdMision -> {
                AppLogger.info("Deep link: misión ${link.id}")
                // Desde la notificación de la misión en curso: si ya estás en ella, no se apila otra.
                navController.navigate(MisionFlujo(link.id)) { launchSingleTop = true }
            }
        }
        alAtenderDeepLink()
    }

    val enTab = TabPrincipal.entries.any { tab -> destino?.hierarchy?.any { it.hasRoute(tab.claseRuta) } == true }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        // Sin márgenes del sistema: cada pantalla pinta su fondo detrás de la barra de
        // estado y se aparta sola (PantallaPendiente usa safeDrawingPadding).
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = ColoresTF.Azul,
        snackbarHost = { SnackbarHost(snackbar) },
        // En iOS `SesionMisionBannerView` va arriba del `TabView`.
        topBar = {
            BannerSesionMision(alAbrir = { navController.navigate(MisionFlujo(it.id)) }, visible = enTab)
        },
        bottomBar = {
            // Dentro de una liga no se ve: la pantalla es suya (como en iOS).
            if (enTab && destino?.hasRoute(LigaNiveles::class) != true) {
                val seleccionada = TabPrincipal.entries.indexOfFirst { tab -> destino?.hierarchy?.any { it.hasRoute(tab.claseRuta) } == true }
                BarraNavegacionRingo(
                    pestanas = TabPrincipal.entries.map { PestanaBarra(it.etiqueta, it.icono) },
                    seleccionada = seleccionada,
                    alElegir = { i ->
                        navController.navigate(TabPrincipal.entries[i].ruta) {
                            // Cada tab conserva su pila al cambiar de tab y volver.
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { relleno ->
        NavHost(
            navController = navController,
            startDestination = GrafoInicio,
            modifier = Modifier.padding(relleno).consumeWindowInsets(relleno),
        ) {
            navigation<GrafoInicio>(startDestination = Inicio) {
                composable<Inicio> {
                    HomeScreen(
                        alAbrirLiga = { ligaId -> navController.navigate(LigaNiveles(ligaId)) },
                        alAbrirGaleria = { navController.navigate(Galeria) },
                        alAbrirLaboratorio = { navController.navigate(LaboratorioApi) },
                        alAbrirEstadisticas = { navController.navigate(EstadisticasUso) },
                        alAbrirRacha = { navController.navigate(RachaStats) },
                        alAbrirTipos = { navController.navigate(TiposLuchador(it.clave)) },
                        alAbrirMision = { navController.navigate(MisionFlujo(it.id)) },
                    )
                }
                composable<LigaNiveles> {
                    LigaNivelesScreen(alVolver = { navController.popBackStack() })
                }
            }
            composable<Luchadores> { LuchadoresScreen() }
            composable<Tienda> { TiendaScreen() }
            composable<Perfil> {
                PerfilScreen(
                    alElegirApps = { grupo -> navController.navigate(SelectorApps(grupo.clave)) },
                    alEditarGrupo = { grupo -> navController.navigate(EditarGrupoApps(grupo.clave)) },
                    alAbrirPermisos = { navController.navigate(PermisosBloqueo) },
                )
            }
            composable<EditarGrupoApps> {
                EditarGrupoAppsScreen(alVolver = { navController.popBackStack() })
            }
            composable<TiendaMonedas> {
                TiendaMonedasScreen(alCerrar = { navController.popBackStack() })
            }
            composable<Galeria> {
                GaleriaScreen(alVolver = { navController.popBackStack() })
            }
            composable<LaboratorioApi> {
                LaboratorioApiScreen(
                    alVolver = { navController.popBackStack() },
                    alAbrirPermisos = { navController.navigate(PermisosBloqueo) },
                    alElegirApps = { grupo -> navController.navigate(SelectorApps(grupo.clave)) },
                )
            }
            composable<PermisosBloqueo> {
                PermisosBloqueoScreen(
                    alAbrirAvisoAccesibilidad = { navController.navigate(AvisoAccesibilidad) },
                    alAbrirAvisoAccesoAlUso = { navController.navigate(AvisoAccesoAlUso) },
                    alTerminar = { navController.popBackStack() },
                    alVolver = { navController.popBackStack() },
                )
            }
            composable<AvisoAccesibilidad> {
                AvisoAccesibilidadScreen(alVolver = { navController.popBackStack() })
            }
            composable<AvisoAccesoAlUso> {
                AvisoAccesoAlUsoScreen(alVolver = { navController.popBackStack() })
            }
            composable<MisionFlujo> {
                MisionFlujoScreen(
                    alCerrar = { navController.popBackStack() },
                    alElegirApps = { grupo -> navController.navigate(SelectorApps(grupo.clave)) },
                )
            }
            composable<TiposLuchador> { entrada ->
                val tipo = TipoLuchador.desdeClave(entrada.toRoute<TiposLuchador>().tipo) ?: TipoLuchador.PIEDRA
                TiposLuchadorScreen(tipo, alVolver = { navController.popBackStack() })
            }
            composable<RachaStats> {
                RachaStatsScreen(alVolver = { navController.popBackStack() })
            }
            composable<EstadisticasUso> {
                EstadisticasUsoScreen(alVolver = { navController.popBackStack() })
            }
            composable<SelectorApps> {
                SelectorAppsScreen(alTerminar = { navController.popBackStack() })
            }
        }
    }
        // Celebraciones (racha, misión completada, sobres) encima de todo. En iOS: `.recompensaFlow`.
        RecompensasEncima(
            alAbrirLiga = { ligaId ->
                navController.popBackStack<Inicio>(inclusive = false)
                navController.navigate(LigaNiveles(ligaId, animarSubida = true)) { launchSingleTop = true }
            },
        )
    }
}
