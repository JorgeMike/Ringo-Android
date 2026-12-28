# Tiempo Fuera · Android

App Android de **Tiempo Fuera** (antes "Ringo"): bienestar digital con identidad de
lucha libre mexicana. Es la versión Android de la app iOS (`../TiempoFuera-iOS`, la
mantiene Jacobo). Este repo lo mantenemos nosotros.

- **Repo:** `JorgeMike/Ringo-Android`. El repo y algunos identificadores dicen "Ringo";
  hacia dentro (nombre de la app, textos, paquete) es **Tiempo Fuera**.
- **Plan:** el tablero de migración [`docs/ANDROID-TABLERO.md`](docs/ANDROID-TABLERO.md) desglosa
  la app iOS en módulos y tareas (M0…M14). Los comentarios del código citan esos IDs
  (p. ej. "M5.1") donde algo está pendiente.
- **Bloqueo de apps (M3):** lo que aprendimos y lo que **no** funciona está en
  [`../spike-bloqueo-android/README.md`](../spike-bloqueo-android/README.md) (carpeta
  local, no está en GitHub; lo esencial ya quedó resumido en el tablero) y en
  [`docs/M3.14-POLITICA-PLAY.md`](docs/M3.14-POLITICA-PLAY.md). Leerlos antes de tocar M3.

## Stack

Kotlin · Jetpack Compose (Material 3) · Hilt (KSP) · Navigation Compose con rutas
tipadas (kotlinx.serialization). Un solo módulo `:app`. Versiones en
`gradle/libs.versions.toml`.

- `applicationId` = `com.rudoestudio.tiempofuera`: es el ID permanente en Google Play,
  **no cambiarlo**.
- `minSdk 29` (Android 10), porque M3 necesita los eventos `ACTIVITY_RESUMED`/`PAUSED`
  de UsageStats. `compileSdk`/`targetSdk 36`
  (Android 16): lo que Play pide a apps nuevas desde el 31/08/2026. Las librerías nativas
  ya soportan páginas de 16 KB; revisarlo al agregar una nueva.

## Estructura (espejo de iOS)

```
app/src/main/java/com/rudoestudio/tiempofuera/
├── core/designsystem   Tema, colores (ColoresTF = colorsets *-RG de iOS), tipografía
│                       (Arvo + Pirata One)
│   └── componentes     Componentes de `Features/Commons/UIComponents` de iOS
│                       (BotonL, BotonS, Boton3D, TextoContorno, Titulo, barras…)
├── core/logging        AppLogger (= AppLogger.shared de iOS)
├── di                  Módulos de Hilt (= AppContainer de iOS)
├── domain/<área>       Entidades, protocolos (interfaces) y casos de uso. Kotlin puro
├── data/<área>         Implementaciones: API, Room, DataStore
├── navigation          RootScreen (onboarding vs tabs), MainScaffold (4 tabs), rutas
│                       y deep links
└── features/<área>     Pantallas (Composable) + ViewModels, una carpeta por feature
                        como `Features/` en iOS
```

## Convenciones

- **Nombres en español**, como en iOS: `EstadoOnboardingRepository`, `alTerminar`,
  `ColoresTF.Amarillo`. Términos técnicos (ViewModel, Repository, Screen) se quedan
  en inglés.
- **Al portar algo de iOS**, mencionar en el KDoc el nombre del archivo o tipo de iOS
  (p. ej. "en iOS: `MainTabView`"). Así es fácil comparar las dos versiones.
- **Catálogo del juego** (luchadores, misiones, ligas, carteleras): vive en código, en
  `data/catalogo`, y **no se edita a mano**. Se genera desde las `SeedData` de iOS con
  `python3 scripts/importar_semillas_ios.py ../TiempoFuera-iOS/Ringo-iOS/Data/SeedData`;
  `CatalogoTest` revisa que la conversión salió bien. La base (Room) solo guarda el
  progreso del usuario encima del catálogo. Las misiones que **solo existen en Android**
  (p. ej. Operaciones, M6.13) van a mano en `data/catalogo/CatalogoMisionesAndroid.kt`, con
  ids desde 9001 para no chocar con los de iOS; el script no toca ese archivo.
- **Room:** cada cambio de esquema sube `version` en `BaseDatosTiempoFuera` y lleva su
  migración; el esquema de cada versión se versiona en `app/schemas`. Lo que en iOS va en
  UserDefaults va en DataStore como JSON (`AlmacenJson`); los nombres de
  `data/local/Guardados.kt` y las claves no se cambian (romperían lo ya guardado).
- **Pantallas pendientes** usan `PantallaPendiente(titulo, tarea)` con el ID del tablero.
- **Componentes:** antes de crear uno nuevo, revisar `core/designsystem/componentes` y la
  **galería** (Inicio → "Galería de componentes", `features/galeria`). Un componente nuevo
  se agrega también a la galería. La galería es de desarrollo: su acceso en Inicio solo
  sale en debug (`BuildConfig.DEBUG`).
- **Formas de iOS** que vienen de SVG (`buildPath(points:)`) se portan con `FormaPoligono`
  y los mismos puntos y lienzo, para que sean idénticas.
- **Assets:** no se editan a mano. Vienen de iOS con
  `python3 scripts/importar_assets_ios.py` (requiere Inkscape), que regenera
  `res/drawable-nodpi` (PNG), `res/drawable-xxxhdpi` (SVG rasterizados a 4x) y `res/raw`
  (WAV). Para encontrar el equivalente de `Image("Nombre")` de iOS, ver
  [`docs/ASSETS.md`](docs/ASSETS.md). El script solo borra y reescribe lo que generó
  (`scripts/assets_importados.txt`); aun así, un asset que sea solo de Android va en
  `drawable/` para no mezclarlo ni chocar de nombre con los de iOS.
  Cuando el nombre de la imagen llega como dato (p. ej. `Luchador.imagen`), usar
  `AssetsIos.imagen(nombre)`, que el mismo script genera (`--solo-tablas` lo regenera sin
  Inkscape). Los sprites pixel art van con `ImagenPixel`.
- **Paleta:** siempre clara, como en iOS (no hay versión oscura de los colores de marca).
  Para colores de marca usar `ColoresTF`; `MaterialTheme.colorScheme` solo para lo que
  Material ya cubre.
- **Deep links:** mismo formato que iOS (`ringo://id-mision/<id>`) para que el API mande
  un solo enlace a ambas plataformas.
- **API (`../tiempo-fuera-api`):** el contrato está en su `openapi.json`. La URL va en
  `BuildConfig.API_URL`: debug usa **staging** y release usa **producción**. Las pruebas van
  siempre contra staging. El access token se renueva solo (`data/red/RenovacionSesion.kt`):
  ninguna pantalla ni repositorio maneja tokens. El logging HTTP es `BASIC` y solo en
  debug: nunca subirlo a `HEADERS`/`BODY` (escribiría tokens en logcat).
- **Sincronización:** `SincronizacionWorker` (WorkManager, `data/sincronizacion`) sube el
  progreso al mandar la app a segundo plano (`ProgramadorSincronizacion.subirAlSalir()`, desde
  `TiempoFueraApp`) y cada 12 h, solo si cambió desde la última subida confirmada (M16.13); el
  botón del perfil sube todo. Sobrescribe la nube con lo local: por eso solo corre con sesión
  y onboarding terminado. Los workers
  usan `@HiltWorker`; WorkManager se inicia en `TiempoFueraApp` (el manifest apaga su
  arranque automático).
- **Previews:** usar `core/preview/DatosPreview` (sale del catálogo real), no inventar
  luchadores o misiones a mano.
- **Errores del API:** cada repositorio traduce los códigos de *su* endpoint a errores del
  dominio (ver `AuthRepositoryImpl`); el mensaje del API (`{"error": …}`) se respeta.
- **Laboratorio de API** (Inicio → "Laboratorio de API", `features/laboratorio`):
  herramienta de desarrollo para probar contra staging (y "Repetir onboarding"). Su acceso
  solo sale en debug.
- **Tono de los textos:** el del estudio (directo, chilango, con humor; ver el
  `CLAUDE.md` de `rudo-studio/`).

## Comandos

Las herramientas están en el home, sin sudo: JDK 21 en `~/.local/jdk/`, SDK en
`~/Android/Sdk/` (`local.properties` apunta ahí y no se sube).

```bash
export JAVA_HOME=$(ls -d ~/.local/jdk/jdk-21*)
./gradlew assembleDebug           # compilar
./gradlew testDebugUnitTest       # tests de JVM
./gradlew installDebug            # instalar en el teléfono conectado
~/Android/Sdk/platform-tools/adb logcat -s TiempoFuera
./gradlew assembleBeta            # APK para testers: app/build/outputs/apk/beta/app-beta.apk
```

**Build "beta"** (APK para compartir con testers): igual que release —sin herramientas de
desarrollo y cobrando la protección apagada— pero contra **staging**, con paquete
`com.rudoestudio.tiempofuera.beta` y nombre "Tiempo Fuera Beta", así que convive con la de
Play y con debug. Se firma con una llave de pruebas que vive fuera del repo
(`~/.android/tiempo-fuera-beta.jks` y `.properties`); si no existe, el APK sale sin firmar.
**No es la llave de subida de Play.** Para un APK nuevo que se instale encima del anterior,
sube `versionCode`.

Teléfono de prueba: Samsung Galaxy S24+ (Android 17). En Samsung hay que apagar el
*Bloqueador automático* para que funcione la depuración USB.

## Git

- Identidad **local** de este repo: `Jorge <alvaradojr2001@gmail.com>`. Nunca configurar
  identidad global.
- Rama principal: `main`.
