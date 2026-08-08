## Dev Agent Record — Dev-Rápido

**Historia:** US-013 (Slice A) — Reproducir desde la vista de Álbum y construir la cola
**Fecha:** 2026-08-07 | **Autor:** Esteban Colorado González (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Pivote de diseño | El plan preveía `AudioFocusManager` y `PlaybackNotificationManager` propios (T18/T19). | Se aprovecharon los built-ins de Media3: `ExoPlayer.setAudioAttributes(handleAudioFocus = true)` + `setHandleAudioBecomingNoisy(true)` ([RF-10]/[RF-11] baseline) y la notificación foreground automática de `MediaSessionService` ([RF-13]). Más idiomático y menos superficie. Ducking/lockscreen completos → US-014+. |
| 2 | Compilación (compile-safe) | Añadir `DomainError.EmptyPlayableQueue` rompió el `when` exhaustivo de `SourceFoldersViewModel` y `SettingsSourceFoldersViewModel`. | Rama defensiva añadida en ambos (mapeada a aviso genérico; no puede surgir de operaciones de carpetas). Es exactamente la ruptura que el `sealed` + `when` sin `else` busca. |
| 3 | Arquitectura (konsist) | `PlaybackControllerImpl` en `:service:playback` violó la regla "clases `*Impl` residen en `..core.data..`". | Renombrado a `ServicePlaybackController` (adaptador del host de servicio, no repositorio de datos; alineado con la convención de sufijos §2.3). |
| 4 | Estático (detekt `TooManyFunctions`) | `DatabaseModule` (13), `SonusDatabase` (12) y `RoomTypeConverters` (12) superaron el umbral de 11. | DAOs de sesión extraídos a `SessionDaoModule`; `@Suppress("TooManyFunctions")` puntual y justificado en la `@Database` (indivisible) y el conversor (misma convención que `CatalogBrowseDao` con `LongParameterList`). |
| 5 | Estático (detekt) | `LibraryViewModel` llegó a 11 funciones al añadir `playTrack`; `SonusNavHost` superó `LongMethod` (62>60). | `clearTextFilter` eliminado (redundante con `setTextFilter("")`); destinos de navegación extraídos a la extensión `NavGraphBuilder.sonusDestinations`. |
| 6 | Entorno | Gradle usaba `JAVA_HOME` a un JDK 1.7 obsoleto. | Fijado JDK 17 (`C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot`) solo para la sesión de shell. |

### Completion Notes

- ⚡ **Dev-Rápido (Slice A de US-013):** implementado el *bootstrap* del Motor de Reproducción de cero para reproducir tocando una pista en la **vista de Álbum**. Cubre los criterios de aceptación **1, 6, 7, 9 y 10**.
- **Dominio (`:core:domain`):** `PlaybackSource.Album`, `PlayerCommand.PlayContext`, enums runtime (`PlaybackStatus`/`RepeatMode`/`ResumeStatus`), `QueueEntry`/`ResolvedTrack`/`NowPlayingState`, puertos (`QueueSourceResolver`/`SessionRepository`/`PlaybackController`), `DomainError.EmptyPlayableQueue`, `PlayContextUseCase` (+ `ObserveNowPlayingUseCase`). 9 tests JVM.
- **Persistencia (`:core:data`, Room v3→v4):** entidades `QueueItem`/`PlaybackState`/`PlaybackProgress`, DAOs, `MIGRATION_3_4` + seed del singleton, converters, resolver de contexto de álbum, `SessionRepositoryImpl` (reemplazo de cola en una transacción, [F-2]/[F-8]) y `QueueSourceResolverImpl`. Schema `4.json` exportado.
- **Motor (`:service:playback`, Media3/ExoPlayer, ADR-002):** `PlaybackService` (Foreground `MediaSessionService`), `SonusPlayer` (con salto automático ante fallo de pista — [RF-09]), `NowPlayingBus`, `ServicePlaybackController`.
- **Presentación:** `:feature:player` (Full Player + `PlayerViewModel`), wiring de tap en la vista de álbum (`:feature:library`), navegación al player y aviso no bloqueante (Esc. 9).
- **Diferido a historias hermanas:** artista (Esc. 2 → US-013b), género (Esc. 3 → US-013c), playlist (Esc. 4 → depende de RF-05), shuffle/"Reproducir en aleatorio" (Esc. 5 → US-019), preservación de `PlaybackProgress` del podcast anterior al reemplazar cola (Esc. 8 → junto a US-024).
- **Verificación:** `ktlintCheck`, `detekt`, `konsist` (arquitectura), `verifyNoInternetPermission` y todos los tests unitarios JVM (dominio + ViewModels + datos) en **verde**. Tests instrumentados (DAOs + migración 3→4) escritos; se ejecutan en emulador/dispositivo. Reproducción real de audio (Media3/Foreground) y pantallas Compose: **validación manual en dispositivo pendiente** (no automatizable en este entorno).

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/.../model/{PlaybackStatus,RepeatMode,ResumeStatus,PlaybackSource,ResolvedTrack,QueueEntry,NowPlayingState}.kt` | Enums y modelos de reproducción |
| + | `core/domain/.../command/PlayerCommand.kt` | Comando `PlayContext` |
| + | `core/domain/.../port/{QueueSourceResolver,SessionRepository,PlaybackController}.kt` | Puertos del motor |
| + | `core/domain/.../usecase/{PlayContextUseCase,ObserveNowPlayingUseCase}.kt` | Casos de uso |
| ~ | `core/domain/.../error/DomainError.kt` | + `EmptyPlayableQueue` |
| + | `core/domain/src/test/.../{builder/ResolvedTrackBuilder,fake/FakeQueueSourceResolver,fake/FakeSessionRepository,fake/FakePlaybackController,usecase/PlayContextUseCaseTest}.kt` | Tests + fakes + builder |
| + | `core/data/.../entity/{QueueItem,PlaybackState,PlaybackProgress}.kt` | Entidades Room |
| + | `core/data/.../dao/{QueueDao,QueueSourceDao,PlaybackStateDao,PlaybackProgressDao,ActivePlaybackDao,ActivePlaybackItem}.kt` | DAOs + proyección |
| + | `core/data/.../repository/{SessionRepositoryImpl,QueueSourceResolverImpl}.kt` | Implementaciones |
| ~ | `core/data/.../SonusDatabase.kt` · `.../converter/RoomTypeConverters.kt` · `.../migration/Migrations.kt` | v4 + DAOs + converters + `MIGRATION_3_4` |
| + | `core/data/schemas/.../4.json` | Schema Room v4 (generado) |
| + | `core/data/src/androidTest/.../{QueueDaoTest,PlaybackStateDaoTest,PlaybackProgressDaoTest}.kt` · ~ `MigrationTest.kt` | Tests instrumentados |
| ~ | `gradle/libs.versions.toml` · `service/playback/build.gradle.kts` · `feature/player/build.gradle.kts` · `app/build.gradle.kts` | Media3 + deps de módulos |
| + | `service/playback/.../{PlaybackService,SonusPlayer,NowPlayingBus,ServicePlaybackController}.kt` · `AndroidManifest.xml` | Motor Media3 + servicio |
| + | `feature/player/.../presentation/{PlayerViewModel,FullPlayerScreen}.kt` · `res/values/strings.xml` · test `PlayerViewModelTest.kt` | Full Player |
| ~ | `feature/library/.../browse/{LibraryCommand,LibraryViewModel,LibraryRows,LibraryScreen}.kt` · + `LibraryUiEvent.kt` · ~ `strings.xml` · ~ `LibraryViewModelTest.kt` | Tap-to-play en álbum |
| ~ | `feature/settings/.../{SourceFoldersViewModel,SettingsSourceFoldersViewModel}.kt` | Rama `when` para `EmptyPlayableQueue` |
| + | `app/.../di/{PlaybackModule,SessionDaoModule}.kt` · ~ `DatabaseModule.kt` · ~ `navigation/SonusNavHost.kt` | DI + ruta PLAYER |

### Métricas Dev-Rápido

- Tiempo sesión IA: ~110 min (estimado; el reloj de sesión no se instrumentó con precisión)
- Tareas manuales DoD: 0 min
- Tiempo total: ~110 min
