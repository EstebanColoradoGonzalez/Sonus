# Refinamiento Técnico (Developer)

**Autor**: Esteban Colorado González | **Fecha**: 2026-08-13

## Plan: US-014 (Slice A) — Alternar Play/Pausa con persistencia del corte

**Arquitectura**: Clean Architecture 3 capas (`Presentación → Dominio ← Datos`) + host de infraestructura (`:service:playback`), MVVM, Single-Activity, Hilt. Patrón vertical del proyecto (idéntico a US-013): `Command`/`UseCase`/`Port` (dominio) → `Impl`/`Dao` (datos, Room) → `SonusPlayer`/`ServicePlaybackController`/`PlaybackService` (motor Media3) → `ViewModel`/`Screen` (feature) → wiring en `:app`. `when` exhaustivo sin `else`, enums serializados por nombre estable, `Dispatchers`/scopes inyectados, tests JVM (JUnit5 + MockK + Truth) y DAO instrumentados en memoria.

### Decisión de Slicing (a aprobar por el PO)

US-014 es el **delta de transporte** sobre el Motor de Reproducción que US-013 dejó operativo (ExoPlayer + MediaSession + sesión persistida). El toggle se implementa como *slice vertical* sobre la única superficie de control C1 que existe hoy (**Full Player**, `FullPlayerScreen` de US-013) y sobre el motor, unificando la persistencia al pausar de modo que **cualquier superficie** (C1 y C3) la comparta.

| Cubre en este slice | Difiere a historias hermanas |
|---|---|
| Esc. 1 (toggle `PLAYING → PAUSED` desde Full Player C1, corte inmediato + persistencia) | Superficie **mini-reproductor** (aún no existe) → la construye **US-023** |
| Esc. 2 (toggle `PAUSED → PLAYING` desde C1, reanuda desde `positionMs`, sub-segundo [RNF-02]) | **Notificación persistente / Foreground** dedicada → **US-025** |
| Esc. 3 (toggle desde notificación/lockscreen C3 vía `MediaSession`, misma persistencia) | **Controles C3 enriquecidos** (layout de transporte propio) → **US-026** |
| Esc. 4 (no-op seguro en `IDLE`/`STOPPED`, sin error ni cambio de estado) | Auto-pausa por **pérdida de foco** (`TRG-ENV-01`) → **US-027** |
| Esc. 5 (pausa de PODCAST persiste/actualiza `PlaybackProgress`) | |
| Esc. 6 (**no** auto-reanudación: solo el Oyente reanuda con toggle explícito — garantizado por diseño, nunca hay autoplay) | |

**Convención del proyecto aplicada**: se añade solo el subtipo necesario ahora (`PlayerCommand.TogglePlayPause`); la jerarquía `sealed` crece historia a historia y romper los `when` sin `else` en compilación es el efecto deseado (igual que `PlayContext` en US-013).

**Cómo se cubre C3 (Esc. 3) sin construir aún la notificación de US-025**: la `MediaSession` de US-013 ya publica estado al SO y recibe media-buttons. Se envuelve `ExoPlayer` en un **`ForwardingPlayer`** (`PersistingPlayer`) cuyo `pause()` dispara la persistencia del corte. La `MediaSession` se construye sobre ese player, así **C3** (media-buttons → `MediaSession` → `PersistingPlayer.pause()`) y **C1** (Full Player → `TogglePlayPauseUseCase` → `SonusPlayer.togglePlayPause()` → `PersistingPlayer.pause()`) convergen en **un único punto de persistencia**. La notificación/Foreground dedicada y los controles enriquecidos siguen siendo US-025/US-026.

### Feature análoga leída (base del patrón)

- **Slice vertical de reproducción (US-013)**: `PlayerCommand.PlayContext` → `PlaybackController` (puerto) → `ServicePlaybackController` (adaptador servicio) → `PlaybackService`/`SonusPlayer` (Media3); `PlayContextUseCase`; `SessionRepository`/`SessionRepositoryImpl` (persistencia transaccional en `PlaybackState`/`PlaybackProgress`); `PlayerViewModel`/`FullPlayerScreen`; tests `PlayContextUseCaseTest` + fakes (`FakePlaybackController`/`FakeSessionRepository`), DAO instrumentados `PlaybackStateDaoTest`/`PlaybackProgressDaoTest`.
- **Persistencia de sesión**: `entity/PlaybackState.kt` (singleton `id=1`, `resumeStatus`), `entity/PlaybackProgress.kt` (PK `trackId`), `dao/PlaybackStateDao.kt` (`updatePointer`), `dao/PlaybackProgressDao.kt` (`positionMsFor`), `converter/RoomTypeConverters.kt` (`ResumeStatus` por nombre).
- **Motor**: `SonusPlayer` (fachada ExoPlayer + `EngineListener` → `NowPlayingBus`), `PlaybackService` (`MediaSessionService`, intent `ACTION_PLAY_CURRENT`), `NowPlayingBus`, `ActivePlaybackDao` (`trackViewById` → `contentType`).
- **Presentación**: `PlayerViewModel` (observa `NowPlayingState`), `FullPlayerScreen` (icono según `PlaybackStatus`), `PlayerViewModelTest`.

### Contratos de referencia

`interfaces_contract.md` §2.3 `TRG-PLAY-02` (`object TogglePlayPause`, sin parámetros; pausa persiste `resumeStatus=PAUSED`/`positionMs`/`PlaybackProgress`), §4.1 (coalescencia idempotente de ráfagas < ~300 ms, sin penalización), §5 (`MediaButtonCommand.PlayPause` C3 → `TRG-PLAY-02`); `domain_and_state_model.md` §4 (`PlaybackStatus`/`ResumeStatus`, transitorios nunca persistidos), §5.1 (transiciones `PLAYING⇄PAUSED`, persistencia y no-autoplay [RNF-05]).

### Checklist de diseño

☑ Feature análoga leída completa (slice US-013: command→usecase→puerto→motor→persistencia→viewmodel→test) · ☑ TODOS los artefactos identificados (comando, puerto, caso de uso, DAOs, repositorio, motor/ForwardingPlayer, DI, ViewModel/Screen, tests JVM + instrumentados) · ☑ Respeta arquitectura (regla de dependencias, sufijos por capa, `when` exhaustivo, transitorios no persistidos) · ☑ Slicing registrado

---

## Tareas de Implementación

### Fase 1 — Dominio (`:core:domain`, Kotlin puro)

- [ ] **T1: Comando** — `command/PlayerCommand.kt`: añadir `data object TogglePlayPause : PlayerCommand` (`TRG-PLAY-02`, sin parámetros). (Base: `PlayContext`.)
- [ ] **T2: Política de toggle (pura)** — `model/PlaybackToggle.kt`: `enum class ToggleAction { PLAY, PAUSE, NONE }` + `fun PlaybackStatus.toToggleAction()` (`PLAYING`/`PREPARING`→`PAUSE`, `PAUSED`→`PLAY`, `IDLE`/`STOPPED`/`ERROR`→`NONE`, Esc. 4). Unit-testeable en JVM.
- [ ] **T3: Puerto** — `port/PlaybackController.kt`: añadir `suspend fun togglePlayPause()` (no-op si no hay sesión; al pausar persiste el corte). (Base: `prepareAndPlay`.)
- [ ] **T4: Puerto persistencia** — `port/SessionRepository.kt`: añadir `suspend fun persistPause(positionMs: Long, podcastTrackId: TrackId?)` (persiste `resumeStatus=PAUSED`+`positionMs` y, si `podcastTrackId != null`, upsert `PlaybackProgress`, en una transacción).
- [ ] **T5: Caso de uso** — `usecase/TogglePlayPauseUseCase.kt` (`TRG-PLAY-02`): `suspend operator fun invoke() = playbackController.togglePlayPause()`. 1:1 con el trigger. (Base: `ObserveNowPlayingUseCase`/`PlayContextUseCase`.)

### Fase 2 — Persistencia (`:core:data`, Room)

- [ ] **T6: `PlaybackStateDao`** — añadir `@Query("UPDATE playback_state SET resumeStatus = :resumeStatus, positionMs = :positionMs WHERE id = 1") suspend fun markPaused(resumeStatus: ResumeStatus, positionMs: Long)` (converter serializa `PAUSED` por nombre; deja puntero/modo intactos).
- [ ] **T7: `PlaybackProgressDao`** — añadir `@Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(progress: PlaybackProgress)` (PK `trackId` ⇒ inserta o reemplaza el marcador, Esc. 5). Sin cambio de esquema (tablas ya existen en v4).
- [ ] **T8: `SessionRepositoryImpl`** — implementar `persistPause` en `database.withTransaction { playbackStateDao.markPaused(PAUSED, positionMs); podcastTrackId?.let { playbackProgressDao.upsert(PlaybackProgress(it, positionMs)) } }`.

### Fase 3 — Motor de Reproducción (`:service:playback`, Media3/ExoPlayer)

- [ ] **T9: `PersistingPlayer`** — `service/playback/.../PersistingPlayer.kt`: `ForwardingPlayer(delegate)` que en `pause()` captura `currentPosition`/`currentMediaItemIndex`, delega, y lanza en `scope` la persistencia del corte vía un colaborador `PauseStatePersister`; `play()` solo delega (transitorio, no se persiste — [RNF-05]).
- [ ] **T10: `PauseStatePersister`** — `service/playback/.../PauseStatePersister.kt`: `suspend fun persist(positionMs, currentIndex)`: resuelve la pista actual (`activePlaybackDao.activeQueue()[index]` → `trackViewById` → `contentType`) y llama `sessionRepository.persistPause(positionMs, podcastTrackId = trackId si PODCAST else null)`. Único lugar de persistencia al pausar (C1 y C3).
- [ ] **T11: `SonusPlayer.togglePlayPause()`** — opera sobre el `Player` (el `PersistingPlayer`): `currentStatus().toToggleAction()` → `NONE` retorna (Esc. 4); `PAUSE` → `player.pause()`; `PLAY` → `player.play()`. `SonusPlayer` pasa a recibir `player: Player` en vez de `ExoPlayer` para todo el transporte (hidratación incluida). (Coalescencia §4.1: idempotente sobre el estado vivo, sin encolar transiciones.)
- [ ] **T12: `ServicePlaybackController.togglePlayPause()`** — envía `Intent` con `action = ACTION_TOGGLE_PLAY_PAUSE` a `PlaybackService` (Base: `prepareAndPlay`/`ACTION_PLAY_CURRENT`).
- [ ] **T13: `PlaybackService`** — inyectar `SessionRepository`; en `onCreate` construir `PauseStatePersister` + `PersistingPlayer(exoPlayer, …)` y usarlo para `SonusPlayer` **y** `MediaSession.Builder(this, persistingPlayer)`; en `onStartCommand` manejar `ACTION_TOGGLE_PLAY_PAUSE` → `scope.launch { sonusPlayer?.togglePlayPause() }`; añadir constante de acción.

### Fase 4 — Presentación (`:feature:player`)

- [ ] **T14: `PlayerViewModel`** — inyectar `TogglePlayPauseUseCase`; añadir `fun onTogglePlayPause() { viewModelScope.launch { togglePlayPause() } }`. Sigue observando `NowPlayingState`.
- [ ] **T15: `FullPlayerScreen`** — botón play/pausa central y prominente; icono `▶` si `PAUSED`, `⏸` si `PLAYING`/`PREPARING`; deshabilitado/oculto en `IDLE`/`STOPPED`; `onClick → viewModel.onTogglePlayPause()`. Strings en `res/values/strings.xml`.

### Fase 5 — Pruebas

- [ ] **T16: Dominio (JVM, ejecutables)** — `model/PlaybackToggleTest` (mapeo `PlaybackStatus → ToggleAction`, incluye no-op de `IDLE`/`STOPPED`/`ERROR`); `usecase/TogglePlayPauseUseCaseTest` (delega al puerto) — extender `fake/FakePlaybackController` con `togglePlayPauseCallCount`. Patrón 3A, nombres en inglés.
- [ ] **T17: DAO (instrumentados, en memoria)** — extender `PlaybackStateDaoTest` (`markPaused` fija `PAUSED`+`positionMs` dejando puntero/modo intactos); extender `PlaybackProgressDaoTest` (`upsert` inserta y reemplaza el marcador). (Base: tests DAO existentes.)
- [ ] **T18: ViewModel (JVM)** — extender `PlayerViewModelTest` (`onTogglePlayPause` invoca el caso de uso una vez). (Base: `PlayerViewModelTest`.)

### Quality gate
`./gradlew :core:domain:test` (dominio/ViewModels/datos ejecutables aquí) · `ktlintCheck` · `detekt` · `konsist` (arquitectura) · `verifyNoInternetPermission` (ADR-010) · `check`. Motor Media3/`ForwardingPlayer`/`MediaSession` y pantalla Compose: verificación de **compilación** + validación de toggle y persistencia **manual en dispositivo** (C1 y C3 — no automatizable en este entorno, igual que US-013).

---

## Checklist

☑ Feature análoga leída completa · ☑ TODOS los artefactos identificados (comando, política pura, puertos, caso de uso, 2 DAOs, repositorio, ForwardingPlayer + persister, servicio/DI, ViewModel/Screen, tests JVM + instrumentados) · ☑ Respeta arquitectura (dependencias, sufijos, `when` exhaustivo, transitorios no persistidos [RNF-05]) · ☑ Slicing registrado · ☑ Sin cambio de esquema Room (tablas v4 reutilizadas)
