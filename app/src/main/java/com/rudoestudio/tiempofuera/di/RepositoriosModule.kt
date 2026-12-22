package com.rudoestudio.tiempofuera.di

import com.rudoestudio.tiempofuera.domain.sincronizacion.RegistroSubidas
import com.rudoestudio.tiempofuera.data.sincronizacion.RegistroSubidasDataStore
import com.rudoestudio.tiempofuera.data.catalogo.CartelesCatalogo
import com.rudoestudio.tiempofuera.data.misiones.JugadasMinijuegoDataStore
import com.rudoestudio.tiempofuera.domain.carteleras.CartelesRepository
import com.rudoestudio.tiempofuera.domain.misiones.JugadasMinijuegoRepository
import com.rudoestudio.tiempofuera.domain.perfil.EventoRachaRepository
import com.rudoestudio.tiempofuera.data.racha.EventoRachaDataStore
import com.rudoestudio.tiempofuera.domain.perfil.BorradorDatosLocales
import com.rudoestudio.tiempofuera.domain.privacidad.ConsentimientosRepository
import com.rudoestudio.tiempofuera.data.privacidad.BorradorDatosAndroid
import com.rudoestudio.tiempofuera.data.privacidad.ConsentimientosDataStore
import com.rudoestudio.tiempofuera.domain.ligas.ExpDiariaLigaRepository
import com.rudoestudio.tiempofuera.data.ligas.ExpDiariaLigaDataStore
import com.rudoestudio.tiempofuera.data.ligas.LigasDesbloqueadasDataStore
import com.rudoestudio.tiempofuera.data.ligas.IntentosBarreraDataStore
import com.rudoestudio.tiempofuera.data.ligas.PreferenciasPeleaDataStore
import com.rudoestudio.tiempofuera.domain.ligas.IntentosBarreraRepository
import com.rudoestudio.tiempofuera.domain.ligas.PreferenciasPeleaRepository
import com.rudoestudio.tiempofuera.domain.ligas.LigasDesbloqueadasRepository
import com.rudoestudio.tiempofuera.domain.misiones.EsperaMisionesRepository
import com.rudoestudio.tiempofuera.data.misiones.EsperaMisionesDataStore
import com.rudoestudio.tiempofuera.data.auth.AuthRepositoryImpl
import com.rudoestudio.tiempofuera.data.auth.SesionStoreCifrada
import com.rudoestudio.tiempofuera.data.bloqueo.AppBlockingDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.AppSelectionDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.AppsInstaladasAndroid
import com.rudoestudio.tiempofuera.data.bloqueo.HistorialUsoDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.ProgresoSeguimientoDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.ProteccionDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.TiempoBloqueadoDataStore
import com.rudoestudio.tiempofuera.data.bloqueo.UsoAppsUsageStats
import com.rudoestudio.tiempofuera.data.configuracion.ConfiguracionGrupoAppsDataStore
import com.rudoestudio.tiempofuera.data.configuracion.ConfiguracionHabitoSuenoDataStore
import com.rudoestudio.tiempofuera.data.ligas.LigaRepositoryCatalogo
import com.rudoestudio.tiempofuera.data.ligas.ProgresoLigaRepositoryRoom
import com.rudoestudio.tiempofuera.data.ligas.ProgresoMisionLigaDataStore
import com.rudoestudio.tiempofuera.data.luchadores.LuchadorRepositoryRoom
import com.rudoestudio.tiempofuera.data.misiones.MisionRepositoryCatalogo
import com.rudoestudio.tiempofuera.data.misiones.SesionMisionDataStore
import com.rudoestudio.tiempofuera.data.onboarding.EstadoOnboardingDataStore
import com.rudoestudio.tiempofuera.data.onboarding.PerfilLocalSeederRoom
import com.rudoestudio.tiempofuera.data.perfil.EstadisticasEjercicioDataStore
import com.rudoestudio.tiempofuera.data.perfil.HistoricoRachaRepositoryRoom
import com.rudoestudio.tiempofuera.data.perfil.ProgresoDiarioRepositoryRoom
import com.rudoestudio.tiempofuera.data.perfil.UserProfileRepositoryRoom
import com.rudoestudio.tiempofuera.data.usuario.UserApiRepositoryImpl
import com.rudoestudio.tiempofuera.domain.auth.AuthRepository
import com.rudoestudio.tiempofuera.domain.auth.SesionStore
import com.rudoestudio.tiempofuera.domain.bloqueo.AppBlockingRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.AppSelectionRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.AppsInstaladas
import com.rudoestudio.tiempofuera.domain.bloqueo.HistorialUsoRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.RevisorPermisos
import com.rudoestudio.tiempofuera.domain.bloqueo.ProgresoSeguimientoRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.InfoApp
import com.rudoestudio.tiempofuera.domain.bloqueo.ProteccionRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.TiempoBloqueadoRepository
import com.rudoestudio.tiempofuera.domain.bloqueo.TiempoExtraAppsImpl
import com.rudoestudio.tiempofuera.domain.bloqueo.UsoApps
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionGrupoAppsRepository
import com.rudoestudio.tiempofuera.domain.configuracion.ConfiguracionHabitoSuenoRepository
import com.rudoestudio.tiempofuera.domain.ligas.LigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoLigaRepository
import com.rudoestudio.tiempofuera.domain.ligas.ProgresoMisionLigaRepository
import com.rudoestudio.tiempofuera.domain.luchadores.LuchadorRepository
import com.rudoestudio.tiempofuera.domain.misiones.MisionRepository
import com.rudoestudio.tiempofuera.domain.misiones.SesionMisionRepository
import com.rudoestudio.tiempofuera.domain.onboarding.EstadoOnboardingRepository
import com.rudoestudio.tiempofuera.domain.onboarding.PerfilLocalSeeder
import com.rudoestudio.tiempofuera.domain.perfil.EstadisticasEjercicioRepository
import com.rudoestudio.tiempofuera.domain.perfil.HistoricoRachaRepository
import com.rudoestudio.tiempofuera.domain.perfil.ProgresoDiarioRepository
import com.rudoestudio.tiempofuera.domain.perfil.UserProfileRepository
import com.rudoestudio.tiempofuera.domain.sincronizacion.UserApiRepository
import com.rudoestudio.tiempofuera.domain.tienda.TiempoExtraApps
import com.rudoestudio.tiempofuera.servicios.bloqueo.InfoAppAndroid
import com.rudoestudio.tiempofuera.servicios.bloqueo.PermisosBloqueo
import dagger.Binds
import dagger.Module
import com.rudoestudio.tiempofuera.data.habitos.EstadoEngagementDataStore
import com.rudoestudio.tiempofuera.data.habitos.HistorialHabitosDataStore
import com.rudoestudio.tiempofuera.data.habitos.HabitosApiRepositoryImpl
import com.rudoestudio.tiempofuera.data.habitos.IntencionHabitoDataStore
import com.rudoestudio.tiempofuera.domain.habitos.EstadoEngagementRepository
import com.rudoestudio.tiempofuera.domain.habitos.HistorialHabitosRepository
import com.rudoestudio.tiempofuera.domain.habitos.HabitosApiRepository
import com.rudoestudio.tiempofuera.domain.habitos.IntencionHabitoRepository
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Qué implementación usa cada repositorio del dominio (en iOS: `AppContainer`). */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoriosModule {

    @Binds
    abstract fun estadoOnboarding(impl: EstadoOnboardingDataStore): EstadoOnboardingRepository

    @Binds
    abstract fun sesionStore(impl: SesionStoreCifrada): SesionStore

    @Binds
    abstract fun auth(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun luchadores(impl: LuchadorRepositoryRoom): LuchadorRepository

    @Binds
    abstract fun misiones(impl: MisionRepositoryCatalogo): MisionRepository

    @Binds
    abstract fun sesionMision(impl: SesionMisionDataStore): SesionMisionRepository

    @Binds
    abstract fun esperaMisiones(impl: EsperaMisionesDataStore): EsperaMisionesRepository

    @Binds
    abstract fun jugadasMinijuego(impl: JugadasMinijuegoDataStore): JugadasMinijuegoRepository

    @Binds
    abstract fun carteles(impl: CartelesCatalogo): CartelesRepository

    @Binds
    abstract fun ligas(impl: LigaRepositoryCatalogo): LigaRepository

    @Binds
    abstract fun progresoLiga(impl: ProgresoLigaRepositoryRoom): ProgresoLigaRepository

    @Binds
    abstract fun expDiariaLiga(impl: ExpDiariaLigaDataStore): ExpDiariaLigaRepository

    @Binds
    abstract fun ligasDesbloqueadas(impl: LigasDesbloqueadasDataStore): LigasDesbloqueadasRepository

    @Binds
    abstract fun intentosBarrera(impl: IntentosBarreraDataStore): IntentosBarreraRepository

    @Binds
    abstract fun preferenciasPelea(impl: PreferenciasPeleaDataStore): PreferenciasPeleaRepository

    @Binds
    abstract fun progresoMisionLiga(impl: ProgresoMisionLigaDataStore): ProgresoMisionLigaRepository

    @Binds
    abstract fun perfil(impl: UserProfileRepositoryRoom): UserProfileRepository

    @Binds
    abstract fun progresoDiario(impl: ProgresoDiarioRepositoryRoom): ProgresoDiarioRepository

    @Binds
    abstract fun historicoRacha(impl: HistoricoRachaRepositoryRoom): HistoricoRachaRepository

    @Binds
    abstract fun eventoRacha(impl: EventoRachaDataStore): EventoRachaRepository

    @Binds
    abstract fun estadisticasEjercicio(impl: EstadisticasEjercicioDataStore): EstadisticasEjercicioRepository

    @Binds
    abstract fun configuracionGrupoApps(impl: ConfiguracionGrupoAppsDataStore): ConfiguracionGrupoAppsRepository

    @Binds
    abstract fun configuracionHabitoSueno(impl: ConfiguracionHabitoSuenoDataStore): ConfiguracionHabitoSuenoRepository

    @Binds
    abstract fun userApi(impl: UserApiRepositoryImpl): UserApiRepository

    @Binds
    abstract fun consentimientos(impl: ConsentimientosDataStore): ConsentimientosRepository

    @Binds
    abstract fun borradorDatos(impl: BorradorDatosAndroid): BorradorDatosLocales

    @Binds
    abstract fun perfilLocalSeeder(impl: PerfilLocalSeederRoom): PerfilLocalSeeder

    @Binds
    abstract fun seleccionApps(impl: AppSelectionDataStore): AppSelectionRepository

    @Binds
    abstract fun bloqueos(impl: AppBlockingDataStore): AppBlockingRepository

    @Binds
    abstract fun progresoSeguimiento(impl: ProgresoSeguimientoDataStore): ProgresoSeguimientoRepository

    @Binds
    abstract fun tiempoBloqueado(impl: TiempoBloqueadoDataStore): TiempoBloqueadoRepository

    @Binds
    abstract fun usoApps(impl: UsoAppsUsageStats): UsoApps

    @Binds
    abstract fun tiempoExtra(impl: TiempoExtraAppsImpl): TiempoExtraApps

    @Binds
    abstract fun appsInstaladas(impl: AppsInstaladasAndroid): AppsInstaladas

    @Binds
    abstract fun revisorPermisos(impl: PermisosBloqueo): RevisorPermisos

    @Binds
    abstract fun proteccion(impl: ProteccionDataStore): ProteccionRepository

    @Binds
    abstract fun infoApp(impl: InfoAppAndroid): InfoApp

    @Binds
    abstract fun historialUso(impl: HistorialUsoDataStore): HistorialUsoRepository

    @Binds
    abstract fun historialHabitos(impl: HistorialHabitosDataStore): HistorialHabitosRepository

    @Binds
    abstract fun estadoEngagement(impl: EstadoEngagementDataStore): EstadoEngagementRepository

    @Binds
    abstract fun registroSubidas(impl: RegistroSubidasDataStore): RegistroSubidas

    @Binds
    abstract fun habitosApi(impl: HabitosApiRepositoryImpl): HabitosApiRepository

    @Binds
    abstract fun intencionHabito(impl: IntencionHabitoDataStore): IntencionHabitoRepository
}
