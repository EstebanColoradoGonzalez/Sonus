# Sonus

> Reproductor de audio **100 % local, soberano y sin red** (*air-gapped*) para Android. Sonus gobierna la relación entre una persona y su colección de audio almacenada en el dispositivo, manteniéndola en orden, con reproducción continua y bajo control absoluto del usuario.

> **Estado:** en desarrollo. Hay 46 de 46 historias implementadas (US-001 a US-046), todas en `Lista para Revisión`: primera ejecución, gestión y escaneo de Carpetas Fuente, exploración del catálogo, con las pistas sin definir aparte, y reproducción desde las listas de pistas, los géneros, los artistas, los álbumes y las playlists, con cola, notificación en segundo plano y controles desde ella, la pantalla de bloqueo y los auriculares. Sonus baja el volumen o calla cuando otra aplicación necesita el audio, por ejemplo en una llamada, y se pausa al desconectar los auriculares, algo que aún no se ha probado con una desconexión real. Si una pista no se puede reproducir, pasa a la siguiente y avisa. Al volver a abrirla, recupera en pausa la última sesión, con su cola y su posición. También permite corregir las etiquetas y el tipo de cada pista, que se conserva en su archivo al reinstalar Sonus o cambiar de teléfono, con ayuda para elegir su número en el álbum, cambiar o quitar la carátula de una pista o de un álbum entero, y crear, renombrar, llenar, reordenar, reproducir y eliminar playlists, quitar pistas de ellas, y eliminar del dispositivo el archivo de una pista, con confirmación. El tema se puede fijar en claro u oscuro, o dejar que siga al teléfono. La reproducción en segundo plano, la notificación, sus controles, esas interrupciones, los fallos de pista, la recuperación de la sesión, la edición y la eliminación de archivos se han probado en un emulador con Android 15; una prueba piloto en un Xiaomi 14T Pro dio lugar a las historias US-041 a US-044, y **en ese teléfono aún falta comprobar** el ahorro de batería de MIUI/HyperOS, la actualización automática de la biblioteca, que el tipo se guarde en los archivos y se recupere al reinstalar, y que la sesión se recupere en menos de 2 segundos.

## Qué hace

Sonus resuelve el desorden del audio local (metadatos incompletos, dependencia de plataformas de streaming, cortes de reproducción en segundo plano, interfaces anticuadas) ofreciendo una experiencia de calidad sin ceder soberanía ni privacidad. Se sostiene sobre tres equilibrios: **Organización**, **Continuidad** y **Soberanía**.

Capacidades previstas (ver `docs/domain/definition/requirements_specification.md`):

- **Biblioteca:** selección de Carpetas Fuente, escaneo e indexación de etiquetas ID3 sin inventar datos, y sincronización determinista del catálogo (altas, ausencias y purga). Se pone al día sola al abrir Sonus y mientras está en uso, y conserva las pistas de una carpeta que no responde.
- **Exploración:** navegación taxonómica (género, artista, álbum, tipo de contenido) y agrupaciones personalizadas, con filtro textual y ordenamiento.
- **Reproducción:** reproducción por contexto, cola multimodal (secuencial, aleatorio reversible, repetición), controles de transporte y mutación de la cola en tiempo real.
- **Resiliencia:** supervivencia en segundo plano (Foreground Service + notificación persistente), gestión del foco de audio, corte de seguridad ante desconexión de la salida y restauración de sesión tras una terminación forzada del sistema.
- **Curación:** edición de metadatos ID3, gestión de playlists y eliminación física de archivos con confirmación explícita.

Principios inquebrantables: **sin conexión a red ni telemetría**, **sin datos de comportamiento del usuario**, **sin publicidad ni monetización**, y **nunca se inventan metadatos**.

### Avance por épica

| Épica | Implementadas | Pendientes |
|---|---|---|
| EPIC-01 Primera ejecución | US-001 a US-004 | — |
| EPIC-02 Indexación y catálogo | US-005 a US-009 | — |
| EPIC-03 Exploración | US-010 a US-012 | — |
| EPIC-04 Reproducción | US-013 a US-024 | — |
| EPIC-05 Segundo plano y resiliencia | US-025 a US-030 | — |
| EPIC-06 Curación de la biblioteca | US-031 a US-038 | — |
| EPIC-07 Preferencias | US-039 | — |
| EPIC-08 Estabilización | US-040 a US-046 | — |

Algunas historias implementadas dejaron parte de su alcance para después. Por ejemplo, los resultados de buscar en la lista de "Géneros", "Artistas", "Álbumes" o "Playlists", sin abrir ninguno, no se reproducen al tocarlos. El detalle está en el `dev-record.md` de cada historia.

## Stack tecnológico

Stack objetivo definido en los ADR de `docs/architecture/architecture_blueprint.md`:

- **Lenguaje / plataforma:** Kotlin sobre Android nativo (`minSdk 26`, `targetSdk`/`compileSdk 35`).
- **Arquitectura:** Arquitectura Limpia en 3 capas (presentación → dominio ← datos), patrón **MVVM** y enfoque **Single-Activity**.
- **UI:** Jetpack Compose + Material 3 + Navigation Compose; asincronía con Coroutines y `Flow`/`StateFlow`.
- **Persistencia:** Room sobre SQLite (ADR-001).
- **Reproducción:** AndroidX Media3 — ExoPlayer + MediaSession (ADR-002), como Foreground Service `mediaPlayback` (ADR-007).
- **Acceso a archivos:** Storage Access Framework (SAF) en lugar de MediaStore (ADR-003) + librería local de metadatos ID3 (ADR-004).
- **Otros:** WorkManager para el escaneo en segundo plano (ADR-006), Hilt para inyección de dependencias (ADR-008), carátulas leídas del propio archivo y guardadas solo en memoria (ADR-009).
- **Autarquía verificable:** sin `android.permission.INTERNET` ni SDKs de red/analítica (ADR-010).

> Ya están en uso Compose, Navigation, Room, Media3, WorkManager, Hilt y JAudioTagger, que escribe las etiquetas; se leen con `MediaMetadataRetriever`, de Android. Con él se leen también las carátulas. El tipo de cada pista (música o podcast) se guarda en Sonus y en una etiqueta propia del archivo, `SONUS_TYPE`, que Sonus lee por sí mismo.

Build: Gradle con Kotlin DSL y catálogo de versiones (`gradle/libs.versions.toml`).

## Requisitos previos

- **JDK 17** o superior para ejecutar Gradle (lo exige Android Gradle Plugin 8.9); el código se compila para Java 11.
- **Android Studio** (versión reciente) con el **Android SDK API 35**.
- Un **dispositivo o emulador con Android 8.0 (API 26) o superior**.
- **Git** para el control de versiones.

## Compilar y ejecutar

El proyecto Android vive en el subdirectorio `Sonus/`. Los comandos usan el Gradle Wrapper incluido (en Windows, reemplaza `./gradlew` por `gradlew.bat`).

```bash
# 1. Clonar el repositorio
git clone <url-del-repositorio>
cd Sonus/Sonus

# 2. Configurar el SDK (si no lo genera Android Studio)
#    Crear/ajustar local.properties con: sdk.dir=<ruta-al-Android-SDK>

# 3. Compilar el APK de depuración
./gradlew :app:assembleDebug

# 4. Instalar en un dispositivo/emulador conectado
./gradlew :app:installDebug

# 5. Ejecutar pruebas
./gradlew test                    # pruebas unitarias (JVM)
./gradlew check                   # pruebas unitarias, lint, detekt, ktlint y arquitectura
./gradlew connectedAndroidTest    # pruebas instrumentadas (requiere dispositivo)
```

También puedes abrir la carpeta `Sonus/` directamente en Android Studio y usar el botón **Run**.

## Estructura del proyecto

```
Sonus/
├── docs/                         # Documentación del producto (fuente de verdad)
│   ├── domain/
│   │   ├── definition/           # Definición del sistema (SDD) y requerimientos (RF/RNF)
│   │   └── stories/              # Mapa de historias + historias de usuario
│   └── architecture/             # Blueprint, modelo de dominio/estado, contrato de interfaces, estándares
├── Sonus/                        # Proyecto Android (Gradle)
│   ├── app/                      # Módulo de aplicación (:app)
│   ├── core/                     # :core:domain (reglas y puertos), :core:data (Room, SAF, metadatos) y :core:ui (Compose compartido)
│   ├── feature/                  # :feature:library, :player, :settings y :playlists (aún sin código)
│   ├── service/                  # :service:playback (Media3) y :service:indexer (escaneo)
│   ├── gradle/                   # Wrapper y catálogo de versiones (libs.versions.toml)
│   └── settings.gradle.kts
├── .ceiba-metodo/                # Activos del Método Ceiba (agentes y flujos de trabajo)
├── .github/ · .vscode/           # Configuración de CI/editor
└── README.md
```

## Documentación

- **Definición del Sistema (SDD)** — `docs/domain/definition/system_definition_document.md` · fuente de verdad del negocio.
- **Requerimientos (RF/RNF)** — `docs/domain/definition/requirements_specification.md`.
- **Blueprint de Arquitectura** — `docs/architecture/architecture_blueprint.md` · contexto, contenedores, componentes y ADR.
- **Modelo de Dominio y Estado** — `docs/architecture/domain_and_state_model.md`.
- **Contrato de Interfaces** — `docs/architecture/interfaces_contract.md`.
- **Estándares de Código** — `docs/architecture/coding-standards.md`.
- **Mapa de Historias** — `docs/domain/stories/story_mapping_index.md` · épicas, historias y plan de releases.

## Licencia

Proyecto personal. Todos los derechos reservados.
