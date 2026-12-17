# VORA Coach

App Android (Kotlin + Jetpack Compose) de coaching de entrenamiento y nutrición, construida a partir del diseño de Figma para el parcial domiciliario de **Taller de Programación 3 / Desarrollo de Aplicaciones Móviles** (ORT Argentina, Prof. Martín Rivas, curso BE-TP3A y B).

## Integrantes

| Integrante | Área principal |
|---|---|
| María Fernanda Caballero | Navegación, inventario, README e integración |
| Alén Carbajal | Tema y componentes reutilizables |
| Joaquín Liendro | Entrenamiento (Retrofit + Room) |
| Enrique Wainstein | Nutrición (Room) |
| Lisandro Dinamarca | Asistente VORA, Progreso, Perfil y verificación visual |

## Enlaces

- **Figma:** https://www.figma.com/design/1nvbbfYNYmKAevuaG28J85/Parcial-Domiciliario-7-Oct-26
- **Servidor de la API:** https://tp3.martinrivas.ar/ (también se puede usar el servidor local del profe, ver [Probar con el servidor local](#probar-con-el-servidor-local))
- **Repositorio:** https://github.com/AlenCarbajal/tp3-parcial-grupo-5
- **Video de demostración:** [PENDIENTE]
- **Entrega final:** rama `final`, tag `entrega-final`. Los cambios y cómo reproducir cada escenario están en [Entrega final](#entrega-final-errores-y-caché-de-workout).

## Estado del proyecto

Última actualización: 17/12/2026. Estados: ✅ hecho y probado · 🔶 en curso · ⬜ pendiente.

| Requisito | Estado | Detalle |
| --- | --- | --- |
| Proyecto compila, Hilt configurado | ✅ | `@HiltAndroidApp`, `@AndroidEntryPoint` |
| Navegación entre áreas (NAV02–NAV04) | ✅ | Todas las pantallas del inventario están conectadas; ya no quedan pantallas temporales |
| Tema y componentes (UI01/UI02) | ✅ | Tema en `ui/theme` y componentes en `ui/components`; 5 comparaciones con Figma más abajo |
| Retrofit: `GET /v1/workouts` y `/v1/workouts/{id}` (RF01) | ✅ | `ApiService` + `WorkoutRepository`; cada tarjeta abre su propio detalle |
| Room: caché de entrenamientos (RF02) | ✅ | Tablas `workouts` y `exercises`. Un detalle ya visto se ve con el servidor apagado, con el aviso "Mostrando datos guardados". Ni un error ni una lista vacía borran la caché. Detalle nunca descargado: "No disponible sin conexión: este entrenamiento todavía no se descargó en este dispositivo." |
| Room: comidas con validación, listado por fecha, borrado con confirmación, total diario (RF03/RF04) | ✅ | Registro manual validado, lista por día, detalle, borrado con confirmación y total diario. En el flujo demo, "Add to Lunch" también guarda en Room |
| Estados de carga / vacío / error con reintento (RF05) | ✅ | Mensajes distintos para conexión, servidor, respuesta inválida y 404, con **Reintentar** donde tiene sentido. Probados con los escenarios del mock (ver [Entrega final](#entrega-final-errores-y-caché-de-workout)) |
| Separación DTO / Model / Entity + Repository (RF06) | ✅ | `data/remote/dto`, `domain/model`, `data/local/entity` con mappers; la UI solo ve `Model` |
| ViewModel con StateFlow y corrutinas (RF07) | ✅ | `WorkoutViewModel` y `NutritionViewModel`; la rotación conserva el estado y lo escrito en el formulario |
| Hilt para repositorios y ViewModels (RF08) | ✅ | `@HiltViewModel`, repositorios por constructor, `NetworkModule` y `DatabaseModule` |
| Tests unitarios | ✅ | 34 tests en `app/src/test` (validación de comidas, total diario, fechas, tipos, y errores y caché de `WorkoutRepository`) |
| Video, tag de entrega, declaración de IA | ⬜ | Ver los apartados correspondientes más abajo |

## Inventario de pantallas

37 pantallas en 7 flujos, más una pantalla adicional de registro manual de comidas que no está en Figma pero es necesaria para RF03. El detalle completo (nombre en Figma, ruta, destinos y estado funcional o demo) está en [`specs/02-screens.md`](specs/02-screens.md).

| Flujo | Pantallas |
|---|---|
| Acceso | 2 |
| Inicio | 2 |
| Asistente VORA | 6 |
| Entrenamiento | 7 |
| Nutrición | 8 (+1 adicional) |
| Progreso | 6 |
| Perfil | 6 |

Pantallas **funcionales** (datos reales): lista y detalle de entrenamientos (Retrofit + Room) y comidas de Nutrición (Room). El resto son pantallas de **demostración** con datos de ejemplo, como indica la consigna.

Del flujo de Nutrición, Add Food, Voice Logging, Analyzing, Analyse Meal y Review Meal son demo (sin micrófono, cámara ni IA reales). "Search Database" muestra el aviso de modo demostración porque no tiene pantalla en Figma.

## Arquitectura

```
UI (Compose) → ViewModel (StateFlow + corrutinas) → Repository → Retrofit (DTO)
                                                              → Room (Entity)
DTO → Model ← Entity   (mappers; la UI solo usa Model)
```

- La UI no accede a Retrofit ni a los DAO: solo a través del ViewModel y el Repository.
- Hilt provee Retrofit, la base de datos Room, los DAO, los repositorios y los ViewModels.
- Estados de pantalla: carga, contenido, vacío y error (con reintento). Ni un error ni una lista vacía borran la caché.

## Librerías utilizadas

Las versiones están centralizadas en [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

| Librería | Versión | Para qué se usa |
|---|---|---|
| Kotlin | 2.2.10 | Lenguaje de la app |
| Android Gradle Plugin | 9.3.3 | Compilación (Gradle 9.5.0 con el wrapper del repo) |
| Jetpack Compose (BOM) | 2026.02.01 | UI declarativa: `ui`, `ui-graphics`, `ui-tooling-preview` y Material 3 |
| Activity Compose | 1.13.0 | `MainActivity` con contenido Compose |
| Lifecycle (runtime, ViewModel y runtime-compose) | 2.11.0 | ViewModels y `collectAsStateWithLifecycle` para leer los `StateFlow` |
| Navigation Compose | 2.9.0 | Navegación entre las 38 pantallas y barra inferior |
| Hilt (Dagger) | 2.60.1 | Inyección de dependencias de repositorios, DAO, Retrofit y ViewModels |
| Hilt Navigation Compose | 1.3.0 | `hiltViewModel()` dentro de cada destino de navegación |
| KSP | 2.3.12 | Procesador de anotaciones para Hilt y Room |
| Room (runtime, ktx y compiler) | 2.8.5 | Base local `vora_coach_database`: caché de entrenamientos y registro de comidas |
| Retrofit + Gson converter | 3.0.0 | Consumo de la API de entrenamientos (`GET /v1/workouts` y `/v1/workouts/{id}`) |
| AndroidX Core KTX | 1.19.0 | Extensiones de Kotlin para Android |
| JUnit | 4.13.2 | Tests unitarios (`app/src/test`) |
| AndroidX Test, Espresso y Compose UI Test | 1.3.0 / 3.7.0 / BOM | Dependencias de tests instrumentados (plantilla del proyecto) |

La tipografía Manrope está embebida en `res/font` (SIL Open Font License 1.1); no se descarga en tiempo de ejecución.

## Cómo ejecutar

### Requisitos

- Android Studio 2026.2 o posterior, con el JDK que trae incluido. Desde la terminal, el wrapper (Gradle 9.5.0) corre el daemon con Java 25 (`gradle/gradle-daemon-jvm.properties`): si no está instalado, lo descarga solo la primera vez.
- Android SDK Platform 37 (`compileSdk` y `targetSdk` 37). La app corre desde Android 7.0 (`minSdk` 24).
- Un emulador o un teléfono con conexión a internet. Se probó con el dispositivo "Medium Phone" del emulador, API 37.

### Desde Android Studio

1. Clonar el repositorio y abrirlo en Android Studio.
2. Esperar la sincronización de Gradle.
3. Ejecutar la configuración `app` en un emulador o dispositivo.
4. En Sign In tocar **Sign In**: el acceso es de demostración y no pide credenciales.

### Desde la terminal

```bash
./gradlew installDebug        # compila e instala en el emulador o dispositivo conectado
./gradlew testDebugUnitTest   # corre los tests unitarios
./gradlew lintDebug           # análisis estático (reporte en app/build/reports)
```

Si `./gradlew` da "permission denied", ejecutar `chmod +x gradlew` o usar `sh gradlew`.

La app usa por defecto `https://tp3.martinrivas.ar/`. Al 17/12/2026 esa dirección ya no sirve la API de entrenamientos (publica otra API), así que Workout muestra un error de servidor (404) o los datos guardados. Para ver Workout con datos hay que usar el servidor local, ver la sección siguiente.

## Probar con el servidor local

El servidor del profe (`mock/server.py`, solo biblioteca estándar de Python; viene en el material de la cátedra y no está en este repositorio) permite probar la app sin depender del servidor publicado.

1. Levantarlo: `python server.py --host 0.0.0.0` (desde la carpeta `mock`).
2. Con el emulador abierto: `adb reverse tcp:8000 tcp:8000`.
3. En `ApiConfig.kt` poner `USE_LOCAL_SERVER = true` (no commitear; para entregar tiene que quedar en `false`). El HTTP sin cifrar solo está permitido en el build de debug (`app/src/debug/AndroidManifest.xml`).
4. Instalar: `./gradlew installDebug`.

El servidor publicado devolvió error 522 (Cloudflare) el 01/11/2026; la caché de Room permite seguir viendo los entrenamientos ya abiertos.

## Entrega final: errores y caché de Workout

Rama `final`, tag `entrega-final`. El cambio está acotado al flujo de entrenamientos (lista y detalle).

### Qué cambió

- **`empty` ya no borra la caché.** Antes, una lista vacía hacía que el DAO eliminara todos los entrenamientos guardados y, en cascada, sus ejercicios. Ahora el Repository no escribe cuando la lista llega vacía: la pantalla muestra el estado vacío y Room conserva la última copia válida.
- **Errores diferenciados.** El Repository clasifica cada fallo en conexión, servidor (con su código), respuesta inválida, entrenamiento inexistente o inesperado, y la pantalla muestra un mensaje distinto para cada uno, con **Reintentar**.
- **404 de un detalle.** Muestra "Este entrenamiento ya no existe.", sin **Reintentar** (reintentar daría lo mismo) y sin usar ni borrar la copia guardada.
- **Aviso de datos guardados.** Si el pedido falla y hay copia en Room, la lista o el detalle se muestran igual, con una tarjeta "Mostrando datos guardados", el motivo del fallo y **Reintentar**.
- **Detalle nunca descargado, sin conexión.** Mensaje propio: "No disponible sin conexión: este entrenamiento todavía no se descargó en este dispositivo.", con **Reintentar**.

| Archivo | Cambio |
| --- | --- |
| `domain/model/DataError.kt` (nuevo) | Los cinco tipos de error que conoce la app |
| `data/repository/WorkoutRepository.kt` | Atrapa las excepciones, las clasifica y devuelve un resultado (`RefreshResult`, `DetailResult`) en vez de lanzarlas. Decide cuándo se escribe en Room |
| `ui/workout/WorkoutUiState.kt` y `WorkoutViewModel.kt` | El estado guarda el error como `DataError` y si el servidor respondió vacío. El ViewModel ya no conoce Retrofit ni Gson |
| `ui/workout/WorkoutErrorViews.kt` (nuevo) | Traduce cada error a su texto, y contiene el aviso de datos guardados y la pantalla de detalle no disponible |
| `WorkoutCatalogScreen.kt`, `WorkoutDetailScreen.kt`, `VoraNavHost.kt` | Muestran el aviso o el error según el estado |
| `values/strings.xml` y `values-es/strings.xml` | Textos nuevos, en inglés y en español |
| `app/src/test/.../WorkoutRepositoryTest.kt` (nuevo) | 10 tests: normal, vacío, 503, JSON inválido, 404, sin conexión con y sin copia, y reintento |

### Dónde se manejan los errores

En un solo lugar: `WorkoutRepository`. Las dos funciones que hablan con el servidor (`refreshWorkouts` y `getWorkoutDetail`) envuelven el pedido en un `try/catch`, y `toDataError()` convierte la excepción en un `DataError`:

| Qué pasó | Excepción | `DataError` |
| --- | --- | --- |
| No hay red o el servidor está apagado | `IOException` | `Connection` |
| El servidor respondió con un código de error (503, 500…) | `HttpException` | `Server(código)` |
| El JSON está roto o le faltan campos | `JsonParseException`, `MalformedJsonException`, `EOFException`, `NullPointerException` | `InvalidResponse` |
| 404 al pedir un detalle | `HttpException` con código 404 | `NotFound` |
| Cualquier otra cosa | | `Unexpected` |

El ViewModel recibe el resultado ya clasificado y lo copia al estado. La pantalla solo elige el texto (`DataError.toUiText()`). Nada más arriba del Repository atrapa excepciones.

Un 404 con el código genérico `NOT_FOUND` (la ruta no existe, que es lo que hoy responde el servidor publicado) se trata como error de servidor y no como entrenamiento inexistente.

### Cómo se actualiza el estado de la pantalla

`WorkoutViewModel` expone un único `StateFlow<WorkoutUiState>` y la pantalla lo lee con `collectAsStateWithLifecycle`. Al estado le llegan datos por dos caminos:

- **La lista llega desde Room.** El ViewModel observa la tabla `workouts` con un `Flow`. La red nunca le entrega la lista a la pantalla: la escribe en Room, y Room avisa del cambio.
- **El resultado del pedido llega desde el Repository.** Al terminar `refreshWorkouts` o `getWorkoutDetail`, el ViewModel guarda si hubo error (`error`, `detailError`), si el servidor respondió vacío (`serverEmpty`) y apaga el indicador de carga.

La pantalla combina las dos cosas: datos sin error es el caso normal; datos con error es "Mostrando datos guardados"; error sin datos es la pantalla de error con **Reintentar**.

### Cuándo se escribe en la base

Solo cuando el servidor respondió bien y con datos.

| Situación | Escritura en Room |
| --- | --- |
| Lista con entrenamientos | Sí: inserta los nuevos, actualiza el resumen de los existentes y borra los que el servidor ya no tiene |
| Lista vacía (`empty`) | No |
| Detalle correcto | Sí: guarda el entrenamiento completo y reemplaza sus ejercicios |
| Sin conexión, 503, JSON inválido o 404 | No |

Las dos escrituras corren dentro de una transacción de Room (`WorkoutDao.syncWorkoutSummaries` y `saveWorkoutDetail`).

### Cómo reproducir cada escenario

Preparación: seguir los cuatro pasos de [Probar con el servidor local](#probar-con-el-servidor-local).

- **Cambiar de escenario:** editar `MockConfig.scenario` en `data/remote/MockHeadersInterceptor.kt` y volver a correr `./gradlew installDebug`. Reinstalar así conserva los datos de Room. `MockConfig` agrega los headers `X-Mock-Scenario` y `X-Mock-Delay-Ms`; con `"normal"` y `0` no agrega ninguno.
- **Dejar la app sin conexión:** detener el servidor con Ctrl+C. Para recuperarla, levantarlo de nuevo.
- **Empezar sin caché:** `adb shell pm clear ar.edu.ort.vora`.

Los textos se citan en inglés, que es como se ven con el sistema en inglés; con el sistema en español aparece la traducción.

| Escenario | Pasos | Resultado esperado |
| --- | --- | --- |
| Normal | `scenario = "normal"`. Abrir la app, **Sign In**, pestaña **Workout**. Tocar **View Workout** en una tarjeta | Lista de entrenamientos y detalle con sus ejercicios. Los dos quedan guardados en Room |
| Vacío | Después del caso normal, `scenario = "empty"` y reinstalar. Abrir **Workout** | "No workouts available yet." |
| Vacío no borra la caché | Después del caso anterior, detener el servidor y tocar **Refresh** | Vuelve la lista guardada, con el aviso "Showing saved data." |
| HTTP 503, con caché | `scenario = "error"` y reinstalar. Abrir **Workout** y un detalle ya visto | Lista y detalle guardados, con "Showing saved data. The server returned an error (503). Please try again later." y **Retry** |
| HTTP 503, sin caché | Borrar los datos de la app, `scenario = "error"`. Abrir **Workout** | Solo el mensaje de error del servidor (503) y **Retry** |
| JSON inválido | `scenario = "malformed"` y reinstalar. Abrir **Workout** y un detalle | "The server sent data the app couldn't read.", con **Retry**. Con caché, sobre los datos guardados; sin caché, solo el mensaje. La app no se cierra |
| HTTP 404 | Con `scenario = "normal"`, cambiar temporalmente `"w01"` por `"no-existe"` en la línea `onStartWorkout` de `navigation/VoraNavHost.kt` y reinstalar. En Home tocar **Start workout** | "This workout no longer exists.", con **Back** y sin **Retry** |
| Sin conexión, detalle descargado | Abrir un detalle, volver, detener el servidor y abrir el mismo detalle | El detalle completo desde Room, con "Showing saved data. Couldn't connect to the server…" y **Retry** |
| Sin conexión, detalle nunca descargado | Con el servidor detenido, abrir un detalle que no se abrió antes | "Not available offline: this workout hasn't been downloaded on this device yet.", con **Retry** |
| Reintento | En cualquiera de los dos casos anteriores, levantar el servidor y tocar **Retry** | Carga el detalle del servidor y el aviso desaparece |
| Demora | Borrar los datos de la app, `MockConfig.delayMs = 3000` y reinstalar. Abrir **Workout** | Indicador de carga durante tres segundos y después la lista |

Antes de commitear hay que dejar `USE_LOCAL_SERVER = false`, `MockConfig` en sus valores por defecto y el `"w01"` original.

### Guion de la demostración

1. Con el servidor local levantado y `scenario = "normal"`, abrir **Workout** y tocar **View Workout** en una tarjeta. Se descarga el detalle y se guarda en Room.
2. Volver al catálogo y detener el servidor (Ctrl+C).
3. Abrir el mismo detalle: se ve completo, con el aviso "Showing saved data." Sale de Room.
4. Volver y abrir un detalle que nunca se abrió: "Not available offline…", con **Retry**.
5. Levantar el servidor de nuevo y tocar **Retry**: el detalle carga.
6. Volver al detalle del paso 3: ya no muestra el aviso.

### Verificación

- `./gradlew testDebugUnitTest`: 34 tests, sin fallos. Los 10 de `WorkoutRepositoryTest` cubren cada escenario sin emulador.
- Recorrido en el emulador (Medium Phone, API 37) contra un servidor local que responde según [`specs/03-api-contract.md`](specs/03-api-contract.md): todos los escenarios de la tabla y el guion de la demostración, sin cierres ni pérdida de datos.

## Consideraciones

- **Pantallas funcionales y de demostración.** Solo Workouts, Workout Overview y las pantallas de comidas de Nutrition (dashboard, Today's Meals, detalle, registro manual y Review Meal) usan datos reales. El resto muestra los datos de ejemplo de Figma, como pide la consigna.
- **Acceso de demostración.** Sign In y Sign Up no validan credenciales ni crean cuentas; Log out (en Settings) vuelve a Sign In.
- **Funciones simuladas.** No se usan el micrófono, la cámara ni un modelo de IA reales. Las acciones sin pantalla en Figma (por ejemplo "Search Database" o el selector de idioma del login) muestran un aviso de modo demostración. El único permiso que pide la app es `INTERNET`.
- **Dependencia del servidor.** Los entrenamientos vienen de la API. Si el servidor no responde, la lista y los detalles ya abiertos se ven desde la caché con el aviso "Mostrando datos guardados" y **Reintentar**; un detalle nunca abierto avisa que no está disponible sin conexión.
- **Datos locales.** Las comidas se guardan solo en el dispositivo, en Room. Desinstalar la app o borrar sus datos las elimina, y no se sincronizan entre dispositivos.
- **Idioma.** Los textos están en inglés, como en Figma (`values/strings.xml`), con traducción al español (`values-es/strings.xml`). La app toma el idioma del sistema.
- **Tema.** Figma define solo tema claro, así que la app no tiene modo oscuro.
- **Tamaño de los controles.** Los botones y chips miden lo que indica Figma: se desactivó el área táctil mínima de 48 dp de Material para no agregar espacio que no está en el diseño (ver `specs/06-design-tokens.md`).
- **Emulador.** Si muestra la pantalla negra al abrir el teclado o un diálogo, cambiar el gráfico del dispositivo a **Software** (Device Manager → Edit → Additional settings → Emulated Performance → Graphics).

## Metodología y organización

- **Spec-Driven Development:** la carpeta [`specs/`](specs/) contiene requisitos, inventario de pantallas, contrato de API, arquitectura, tokens de diseño y la lista de tareas (T01…T62).
- **Flujo Git:** `main` (estable, entregas) ← `develop` (integración) ← ramas `feature/<área>-<tarea>`. Todo cambio entra por Pull Request a `develop`. Los mensajes de commit incluyen el identificador de tarea.

## Comparaciones visuales con Figma

Cada imagen muestra el frame de Figma a la izquierda y la app a la derecha, capturada en el emulador con 390 dp de ancho y el mismo alto que el frame. Las comidas de Nutrition son datos de ejemplo guardados en la base local (Room) para reproducir los de Figma.

### Sign In
![Sign In: Figma vs app](docs/comparaciones/comparacion-signin.png)

### Home
![Home: Figma vs app](docs/comparaciones/comparacion-home.png)

### VORA Coach
![VORA Coach: Figma vs app](docs/comparaciones/comparacion-coach.png)

### Nutrition
![Nutrition: Figma vs app](docs/comparaciones/comparacion-nutrition.png)

### Your progress
![Your progress: Figma vs app](docs/comparaciones/comparacion-progress.png)

Diferencias que quedan a propósito: la foto de perfil de Home es un avatar con iniciales, los datos de Nutrition son los del día en que se tomó la captura, y en Sign In el candado y el ícono de Face ID siguen el sistema de íconos de la app. El verde de los paneles se ve más claro en Figma por la exportación a JPG: botones y paneles salen con el mismo color, distinto del token `#123D35`.

## Uso de tokens (IA)

Registro del consumo de tokens del asistente de IA, actualizado por el grupo. Las cifras aproximadas provienen del contador de cada sesión; el dato exacto se verifica en el panel de uso de la cuenta (Settings → Usage).

| Fecha | Tarea | Tokens aprox. | Fuente |
|---|---|---|---|
| 17/10/2026 | Lectura de la consigna y armado de `specs/` | ~143.000 | Contador de la sesión |
| 18/10/2026 | Configuración (Hilt, Room, Retrofit), NavHost, inventario de pantallas, README | [completar con Settings → Usage] | Panel de uso de la cuenta |

Estrategia para ahorrar tokens: un chat por tarea, contexto breve a partir de `specs/`, pegar solo el error o el archivo puntual, y pedir cambios acotados en lugar de reescribir archivos.

## Declaración de uso de IA

[PENDIENTE: completar con el grupo antes de la entrega]

Borrador: el grupo utilizó Claude (Anthropic) como asistente docente para planificar la arquitectura, generar las especificaciones de la carpeta `specs/`, explicar conceptos y revisar errores de configuración. El código fue escrito, probado y comprendido por los integrantes, y cada uno puede explicar sus commits.