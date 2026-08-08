# Refinamiento Técnico (Developer)

**Autor**: Esteban Colorado González | **Fecha**: 2026-08-07

## Plan: US-013 (Slice A) — Reproducir desde la vista de Álbum y construir la cola

**Arquitectura**: Clean Architecture 3 capas (`Presentación → Dominio ← Datos`) + hosts de infraestructura (`:service:playback`), MVVM, Single-Activity, Hilt. Patrón vertical del proyecto: `UseCase` (dominio) → `Port` (dominio) → `Impl` (datos) → `Dao`/`@Entity` (Room) → `ViewModel`/`Screen` (feature) → wiring en `:app`. Errores como valor (`OperationResult`/`DomainError`), `when` exhaustivo sin `else`, `Dispatchers` inyectados, tests JVM (JUnit5 + MockK + Turbine + Truth) y DAO instrumentados en memoria.

### Decisión de Slicing (aprobada por el PO)

US-013 completa es el *bootstrap del EPIC-04* (Motor de Reproducción de cero). Se implementa un **slice vertical funcional** sobre la única vista con lista de pistas hoy (Álbum, nodo `LibraryNode.AlbumTracks` de US-010).

| Cubre en este slice | Difiere a historias hermanas |
|---|---|
| Esc. 1 (álbum → cola por `trackNumber`, arranca en la tocada, sub-segundo, navega a Full Player) | Esc. 2 (artista) → US-013b |
| Esc. 6 (pista inicial PODCAST con `PlaybackProgress` → reanuda) | Esc. 3 (género) → US-013c |
| Esc. 7 (nueva reproducción reemplaza la cola en una transacción) | Esc. 4 (playlist — la feature Playlist no existe aún) → depende de RF-05 |
| Esc. 9 (`ERR_EMPTY_PLAYABLE_QUEUE`, aviso no bloqueante, sin `PREPARING`) | Esc. 5 (shuffle / botón "Reproducir en aleatorio") → US-019 |
| Esc. 10 (salto automático de pistas no `AVAILABLE` — [RF-09]) | Esc. 8 (preservar `PlaybackProgress` del PODCAST anterior al reemplazar) → junto a US-024 |

**Convención del proyecto aplicada**: se declaran solo los subtipos necesarios ahora (`PlaybackSource.Album`, `PlayerCommand.PlayContext`), la jerarquía crece historia a historia (igual que `DomainError.kt`). Añadir subtipos después rompe los `when` en compilación — deseado.

### Feature análoga leída (base del patrón)

- **Slice vertical de consulta (US-010)**: `ListAlbumsUseCase` → `CatalogBrowseRepository` (puerto) → `CatalogBrowseRepositoryImpl` → `CatalogBrowseDao`; `LibraryViewModel`/`LibraryScreen`/`LibraryRows`; test `ListAlbumsUseCaseTest` + fake `FakeCatalogBrowseRepository`; DAO instrumentado `CatalogBrowseDaoTest`.
- **Persistencia y migraciones**: `SonusDatabase` (v3), `entity/Track.kt`, `converter/RoomTypeConverters.kt`, `migration/Migrations.kt`, `schemas/…/3.json`, `DatabaseModule` (seed Big Bang §6.1), `MigrationTest`.
- **Errores/contratos**: `OperationResult`, `DomainError` (crece por historia), `TrackView`/`ContentType`/`TrackAvailability`.
- **Navegación**: `SonusNavHost` (rutas Single-Activity), `di/*Module.kt`.

### Contratos de referencia
`interfaces_contract.md` §2.3 `TRG-PLAY-01` (`PlayContext`), §2.5 `NowPlayingState`/`TRG-OBS-01`, §3.2 `ERR_EMPTY_PLAYABLE_QUEUE`; `domain_and_state_model.md` §2 (`QueueItem`/`PlaybackState`/`PlaybackProgress`), §4 (`PlaybackStatus`/`RepeatMode`/`ResumeStatus`), §5.1 (máquina de estados), §6.1 (seed singleton).

---

## Tareas de Implementación

### Fase 1 — Persistencia (`:core:data`, Room v3 → v4)

- [ ] **T1: Entidades de sesión** — `core/data/.../local/room/entity/{QueueItem,PlaybackState,PlaybackProgress}.kt` (Base: `entity/Track.kt`, modelo §2). Índices únicos `originalPosition`/`playbackPosition`, FK `Track` `CASCADE`, singleton `PlaybackState id=1`.
- [ ] **T2: Converters de enums** — `core/data/.../local/room/converter/RoomTypeConverters.kt`: añadir `RepeatMode`/`ResumeStatus` por **nombre estable** (§1).
- [ ] **T3: DAOs** — `core/data/.../local/room/dao/{QueueDao,PlaybackStateDao,PlaybackProgressDao}.kt`. `QueueDao.replaceQueue(...)` con `@Transaction` (purga + inserta, [F-8]); lectura ordenada por `playbackPosition`. (Base: `TrackDao`, `SettingsDao`.)
- [ ] **T4: DB v4 + migración** — `SonusDatabase.kt` (registrar entidades/DAOs, `version = 4`) y `migration/Migrations.kt` `MIGRATION_3_4` (crear 3 tablas + índices + seed `PlaybackState id=1`). (Base: migraciones 1→2→3.)
- [ ] **T5: Seed en `onCreate`** — `app/.../di/DatabaseModule.kt`: sembrar singleton `PlaybackState` en instalación limpia (junto a `AppSettings`/dimensiones §6.1).
- [ ] **T6: Resolver de contexto (query)** — método en un `QueueSourceDao` (o extender `CatalogBrowseDao`): pistas del álbum ordenadas por `trackNumber` con `availability`/`contentType` (`TRG-PLAY-01`).

### Fase 2 — Dominio (`:core:domain`, Kotlin puro)

- [ ] **T7: Enums runtime** — `model/{PlaybackStatus,RepeatMode,ResumeStatus}.kt` (§4).
- [ ] **T8: Modelos** — `model/PlaybackSource.kt` (sealed, `Album` only), `model/QueueEntry.kt`, `model/ResolvedTrack.kt` (trackId + availability + contentType + orden), `model/NowPlayingState.kt` (§2.5).
- [ ] **T9: Comando** — `command/PlayerCommand.kt` (sealed, `PlayContext(source, startTrackId, startShuffled=false)`).
- [ ] **T10: Puertos** — `port/QueueSourceResolver.kt` (`suspend resolve(source): List<ResolvedTrack>`), `port/SessionRepository.kt` (`replaceActiveQueue(...)`, `resumePositionMsFor(trackId)`), `port/PlaybackController.kt` (`prepareAndPlay(...)`, `observeNowPlaying(): Flow<NowPlayingState>`).
- [ ] **T11: Error de dominio** — `error/DomainError.kt`: añadir `data object EmptyPlayableQueue` (`ERR_EMPTY_PLAYABLE_QUEUE`, `ERROR`, §3.2).
- [ ] **T12: Caso de uso** — `usecase/PlayContextUseCase.kt` (`TRG-PLAY-01`): resolver contexto → si no hay ninguna `AVAILABLE` ⇒ `Failure(EmptyPlayableQueue)` (sin `PREPARING`, Esc. 9); construir `QueueEntry` (original=playback=índice, secuencial); resolver puntero inicial (`startTrackId` o primera; si la inicial no es `AVAILABLE` avanzar a la siguiente `AVAILABLE`, Esc. 10); `positionMs` inicial desde `PlaybackProgress` si PODCAST (Esc. 6); persistir cola+estado en una transacción vía `SessionRepository` (Esc. 7); `PlaybackController.prepareAndPlay(...)`; `Success(Unit)`.

### Fase 3 — Implementaciones de datos (`:core:data`)

- [ ] **T13: `QueueSourceResolverImpl`** — `repository/QueueSourceResolverImpl.kt`: `when` exhaustivo sobre `PlaybackSource` (implementa `Album` vía T6). (Base: `CatalogBrowseRepositoryImpl`.)
- [ ] **T14: `SessionRepositoryImpl`** — `repository/SessionRepositoryImpl.kt`: `replaceActiveQueue` en `@Transaction`, actualiza `PlaybackState.currentQueueItemId` al `QueueItem.id` inicial ([F-2]); `resumePositionMsFor` lee `PlaybackProgress`. Mappers `Entity ↔ dominio`.
- [ ] **T15: DI datos** — módulo Hilt `PlaybackDataModule` (`@Binds` de `QueueSourceResolver`/`SessionRepository`; `@Provides` de los DAOs). (Base: `CatalogModule`/`DatabaseModule`.)

### Fase 4 — Motor de Reproducción (`:service:playback`, Media3/ExoPlayer — ADR-002)

- [ ] **T16: Dependencias Media3** — `gradle/libs.versions.toml` + `service/playback/build.gradle.kts`: `androidx.media3` (exoplayer + session). Verificar que **no** introduce `INTERNET` (ADR-010).
- [ ] **T17: `SonusPlayer`** — `service/playback/.../SonusPlayer.kt`: fachada sobre `ExoPlayer`; mapea `Player.Listener` (ended/error) a salto automático a la siguiente `AVAILABLE` ([RF-09]/Invariante 6, Esc. 10) y actualiza `Track.availability`; emite `Flow<NowPlayingState>`; `PREPARING→PLAYING` sub-segundo ([RNF-02]).
- [ ] **T18: `AudioFocusManager`** — `service/playback/.../AudioFocusManager.kt`: `AudioFocusRequest` al arrancar ([RF-10] base; ducking/pausa completos → US-014+).
- [ ] **T19: `PlaybackService` + notificación** — `service/playback/.../{PlaybackService,PlaybackNotificationManager}.kt`: `MediaSessionService` Foreground `mediaPlayback` + notificación persistente ([RNF-04]/[RF-13] base).
- [ ] **T20: `PlaybackControllerImpl`** — puente puerto de dominio → servicio (arranca la sesión desde la cola persistida y expone `observeNowPlaying`). DI en `:app`.

### Fase 5 — Presentación (`:feature:player` + `:feature:library` + `:app`)

- [ ] **T21: build player** — `feature/player/build.gradle.kts`: añadir Compose + Hilt + lifecycle + `:core:domain` (Base: `feature/library/build.gradle.kts`).
- [ ] **T22: Full Player** — `feature/player/.../presentation/{NowPlayingUiState,PlayerViewModel,FullPlayerScreen}.kt`: observa `NowPlayingState` (`TRG-OBS-01`); carátula/título/estado. (Base: `LibraryViewModel`/`LibraryScreen`.)
- [ ] **T23: Wiring biblioteca** — `feature/library/.../browse/LibraryCommand.kt` (+`PlayTrack(trackId, albumId)`), `LibraryViewModel` (invoca `PlayContextUseCase`; `Success`→evento navegar; `Failure(EmptyPlayableQueue)`→`UiEvent` efímero no bloqueante), `LibraryRows.kt`/`LibraryScreen.kt` (fila de pista en nodo `AlbumTracks` reproducible al tap). Requiere dependencia `:feature:library` → (caso de uso ya en `:core:domain`).
- [ ] **T24: Navegación + manifiesto + grafo** — `app/.../navigation/SonusNavHost.kt` (ruta `PLAYER` → `FullPlayerScreen`; `LibraryScreen` recibe `onNavigateToPlayer`); `app/build.gradle.kts` (+`:feature:player`, +`:service:playback`); `AndroidManifest.xml` (registrar `PlaybackService`, permisos `FOREGROUND_SERVICE`/`FOREGROUND_SERVICE_MEDIA_PLAYBACK`); DI `@Binds PlaybackController`.

### Fase 6 — Pruebas

- [ ] **T25: Tests de dominio (JVM, ejecutables)** — `PlayContextUseCaseTest` (Esc. 1/6/7/9/10) + fakes `FakeSessionRepository`/`FakeQueueSourceResolver`/`FakePlaybackController` + `ResolvedTrackBuilder`. (Base: `ListAlbumsUseCaseTest`, `fake/FakeCatalogBrowseRepository`.) Patrón 3A, nombres en inglés.
- [ ] **T26: Tests de DAO (instrumentados, en memoria)** — `QueueDaoTest` (replaceQueue/orden), `PlaybackStateDaoTest`, `PlaybackProgressDaoTest`; actualizar `MigrationTest` (3→4). (Base: `CatalogBrowseDaoTest`, `MigrationTest`.)
- [ ] **T27: Tests de ViewModel (JVM)** — `LibraryViewModelTest` (tap→invoca caso de uso, éxito navega, `EmptyPlayableQueue`→evento efímero), `PlayerViewModelTest` (proyección de `NowPlayingState`). (Base: `LibraryViewModelTest`.)

### Quality gate
`./gradlew :core:domain:test` (ejecutable aquí) · `ktlintCheck` · `detekt` · `konsistTest` · `check`. Motor Media3/Foreground y pantallas Compose: verificación de compilación + validación de reproducción **manual en dispositivo** (no automatizable en este entorno).

---

## Checklist

☑ Feature análoga leída completa (slice US-010: usecase→puerto→impl→dao→viewmodel→test) · ☑ TODOS los artefactos identificados (entidades, migración v4, schema json, converters, DAOs, DI, manifiesto, deps Media3, tests JVM + instrumentados) · ☑ Respeta arquitectura (regla de dependencias, sufijos por capa, errores como valor, `when` exhaustivo) · ☑ Slicing registrado y aprobado por el PO
