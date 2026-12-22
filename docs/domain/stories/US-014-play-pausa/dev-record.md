## Dev Agent Record — Dev-Rápido

**Historia:** US-014 (Slice A) — Alternar Play/Pausa con persistencia del corte
**Fecha:** 2026-08-13 | **Autor:** Esteban Colorado González (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Estático (detekt `MatchingDeclarationName`) | `model/PlaybackToggle.kt` contenía la declaración top-level `ToggleAction` (enum) + la extensión `toToggleAction`; detekt exige que el nombre de archivo coincida con la declaración top-level. | Renombrado el archivo a `model/ToggleAction.kt` (misma convención que el resto de `model/*.kt`). Sin cambios de API. |

### Completion Notes

- ⚡ **Dev-Rápido (Slice A de US-014):** implementado el comando `TogglePlayPause` sobre el Motor de Reproducción de US-013 — conmutador puro `PLAYING ⇄ PAUSED` con persistencia del corte y no-op seguro. Cubre los criterios **1, 2, 3, 4, 5 y 6**.
- **Dominio (`:core:domain`):** `PlayerCommand.TogglePlayPause` (nuevo subtipo `sealed`), política pura `PlaybackStatus.toToggleAction()` (`ToggleAction` PLAY/PAUSE/NONE, incluye el no-op de `IDLE`/`STOPPED`/`ERROR`, Esc. 4), puerto `PlaybackController.togglePlayPause()`, puerto `SessionRepository.persistPause(...)`, caso de uso `TogglePlayPauseUseCase`. 8 tests JVM nuevos.
- **Persistencia (`:core:data`, Room, sin cambio de esquema):** `PlaybackStateDao.markPaused(resumeStatus, positionMs)` (fija `PAUSED`+corte dejando puntero/modo intactos — [RNF-05]), `PlaybackProgressDao.upsert(...)` (marcador de PODCAST, Esc. 5), `SessionRepositoryImpl.persistPause` transaccional (`withTransaction`).
- **Motor (`:service:playback`, Media3):** `PersistingPlayer` (`ForwardingPlayer` cuyo `pause()` persiste el corte una sola vez) + `PauseStatePersister` (resuelve PODCAST vía `ActivePlaybackDao` y delega en `SessionRepository`) — **único punto de persistencia** compartido por C1 y C3. `SonusPlayer` refactorizado para operar sobre el `Player` envuelto y añadir `togglePlayPause()` (aplica la política pura). `ServicePlaybackController.togglePlayPause()` + `PlaybackService` (intent `ACTION_TOGGLE_PLAY_PAUSE`, inyección de `SessionRepository`, `MediaSession` construida sobre el `PersistingPlayer` → C3).
- **Presentación (`:feature:player`):** `PlayerViewModel.onTogglePlayPause()` (vía `TogglePlayPauseUseCase`) y botón central play/pausa en `FullPlayerScreen` (glifo `▶`/`⏸` según `PlaybackStatus`, oculto en `IDLE`/`STOPPED`, `contentDescription` accesible).
- **Cobertura C3 sin construir la notificación de US-025:** la `MediaSession` de US-013 se re-cablea sobre el `PersistingPlayer`, de modo que los media-buttons de notificación/lockscreen ejecutan el mismo toggle y persistencia (Esc. 3). No se añadió notificación/Foreground dedicada.
- **Diferido a historias hermanas:** superficie **mini-reproductor** → US-023; **notificación persistente / Foreground** dedicada → US-025; **controles C3 enriquecidos** → US-026; **auto-pausa por pérdida de foco** (`TRG-ENV-01`) → US-027. La no-autoreanudación del Esc. 6 queda garantizada por diseño (nunca hay autoplay: reanudar exige toggle explícito).
- **Verificación:** compilación de **todos** los módulos, `ktlintCheck`, `detekt`, tests de arquitectura `konsist` (`:app`), `verifyNoInternetPermission` (ADR-010) y todos los tests unitarios JVM (dominio + ViewModel del player) en **verde**. Tests instrumentados de DAO (`markPaused`, `upsert`) escritos y **compilados**; se ejecutan en emulador/dispositivo. Motor Media3/`ForwardingPlayer`/`MediaSession` y pantalla Compose: **validación manual en dispositivo pendiente** del toggle y la persistencia por C1 y C3 (no automatizable en este entorno, igual que US-013).

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/.../model/ToggleAction.kt` | `enum ToggleAction` + política pura `PlaybackStatus.toToggleAction()` |
| ~ | `core/domain/.../command/PlayerCommand.kt` | + `data object TogglePlayPause` |
| ~ | `core/domain/.../port/PlaybackController.kt` | + `suspend fun togglePlayPause()` |
| ~ | `core/domain/.../port/SessionRepository.kt` | + `suspend fun persistPause(positionMs, podcastTrackId)` |
| + | `core/domain/.../usecase/TogglePlayPauseUseCase.kt` | Caso de uso `TRG-PLAY-02` |
| + | `core/domain/src/test/.../model/PlaybackToggleTest.kt` | Tests de la política (6 casos, incl. no-op) |
| + | `core/domain/src/test/.../usecase/TogglePlayPauseUseCaseTest.kt` | Tests del caso de uso |
| ~ | `core/domain/src/test/.../fake/FakePlaybackController.kt` | + contador `togglePlayPauseCallCount` |
| ~ | `core/domain/src/test/.../fake/FakeSessionRepository.kt` | + `persistPause` inspeccionable |
| ~ | `core/data/.../dao/PlaybackStateDao.kt` | + `markPaused(resumeStatus, positionMs)` |
| ~ | `core/data/.../dao/PlaybackProgressDao.kt` | + `upsert(progress)` (REPLACE) |
| ~ | `core/data/.../repository/SessionRepositoryImpl.kt` | + `persistPause` transaccional |
| ~ | `core/data/src/androidTest/.../PlaybackStateDaoTest.kt` | + test `markPaused` |
| ~ | `core/data/src/androidTest/.../PlaybackProgressDaoTest.kt` | + tests `upsert` (insert/replace) |
| + | `service/playback/.../PersistingPlayer.kt` | `ForwardingPlayer` que persiste al pausar (C1+C3) |
| + | `service/playback/.../PauseStatePersister.kt` | Resuelve PODCAST y delega en `SessionRepository` |
| ~ | `service/playback/.../SonusPlayer.kt` | Opera sobre `Player` + `togglePlayPause()` |
| ~ | `service/playback/.../ServicePlaybackController.kt` | + `togglePlayPause()` (intent) |
| ~ | `service/playback/.../PlaybackService.kt` | Inyecta `SessionRepository`, arma `PersistingPlayer`, maneja `ACTION_TOGGLE_PLAY_PAUSE` |
| ~ | `feature/player/.../presentation/PlayerViewModel.kt` | + `onTogglePlayPause()` |
| ~ | `feature/player/.../presentation/FullPlayerScreen.kt` | + botón central play/pausa |
| ~ | `feature/player/.../res/values/strings.xml` | + `player_action_play` / `player_action_pause` |
| ~ | `feature/player/src/test/.../PlayerViewModelTest.kt` | + test del relay del toggle |

### Métricas Dev-Rápido

- Tiempo sesión IA: ~55 min
- Tareas manuales DoD: 0 min
- Tiempo total: ~55 min
