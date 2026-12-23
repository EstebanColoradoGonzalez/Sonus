# Refinamiento Técnico (Developer)

**Autor**: esteban.colorado | **Fecha**: 2026-12-22

## Plan: US-019 — Alternar el modo aleatorio reversible

**Arquitectura**: Clean Architecture en tres capas (`Presentación → Dominio ← Datos`) más el host `:service:playback` (Media3 1.4.1), MVVM, Hilt. Sin cambio de esquema Room ni dependencias nuevas.

**Feature análoga**: US-018, `service/playback/.../TrackRepeatCoordinator.kt` y su slice vertical (agregada 2026-12-22, commit `567ed65`). Candidatas descartadas por más antiguas: US-017, `TrackStopCoordinator.kt` (`4aff5b2`), y US-016, `TrackSeekCoordinator.kt` (`5a823cc`).

### Decisiones de diseño

1. **El motor carga la cola en su orden original y la recorre en el orden vigente.** Hoy la carga en el orden de reproducción. Con el cambio, cada pista conserva su lugar en el motor aunque el orden cambie. Así siguen siendo válidos, sin traducirlos, la pista actual, la última que sonó, las que fallaron, la sesión detenida y la protección del punto de escucha.
2. **El orden al azar lo genera la aplicación, no Media3.** Se le entrega con `setShuffleOrder`, que no toca la pista que suena (comprobado en el bytecode de la librería, no en ejecución). Media3 lo recorre sin pausa entre pistas, también al repetir toda la cola. Lo guardado es ese mismo orden.
3. **Las reglas siguen en el dominio.** `resolveSkips`, `resolveResume`, `nextIndexAfterEnd` y `nextIndexAfterFailure` reciben el orden (`QueueOrder`) en lugar de suponer que es 0, 1, 2…
4. **Un único dueño del modo**, `TrackShuffleCoordinator`. La pantalla pide alternar y el motor lo resuelve sobre el modo vigente (RN-13). El sistema fija un valor concreto. Las dos órdenes pasan por el mismo punto, que ignora la orden sin sesión o con el modo ya activo, y guarda modo y orden en una transacción.
5. **El contenido nuevo se baraja al cargarlo en el motor**, no al construir la cola, porque el motor tiene el modo más reciente. El caso de uso solo elige la primera pista y avisa si se pidió aleatorio. El modo guardado se usa solo en la primera carga, como en US-018.
6. **Ráfagas (RN-09):** si el orden cambia antes de que la ráfaga termine, el destino se vuelve a calcular.
7. **El azar se inyecta** (`kotlin.random.Random`), para fijarlo en las pruebas.

### Interpretaciones a confirmar

- **"Anterior" con la cola terminada vuelve a abrir el archivo.** Hoy se da por buena la última pista porque el motor ya la tenía cargada. `QA-11` exige detectar que se borró, así que se descarga y se comprueba de nuevo. La notificación puede parpadear en ese momento. Aplica también con el aleatorio desactivado.
- **Racha de fallos (RN-08):** no reintentar una pista que ya falló se aplica con cualquier modo de repetición, no solo con "Toda la cola".
- **Cierre forzado justo al iniciar un contenido:** la cola nueva se guarda primero en su orden original y, milisegundos después, con el orden al azar. Un cierre entre ambos dejaría el modo activo con el orden original. El Escenario 11 solo exige conservar lo elegido hace 1 segundo o más.
- **Cambiar el modo en los últimos segundos de una pista** puede causar un microcorte, igual que en US-018: Media3 ya tiene cargado lo que sigue y debe descartarlo. Hay que escucharlo en dispositivo.

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `NowPlayingState.shuffleEnabled`, columna `playback_state.shuffleEnabled`, `queue_item.originalPosition`/`playbackPosition` | Se reutilizan | Ya existen (US-013) |
| `SkipResolution.kt`, `QueueAdvance.kt` | Se reutilizan | Reciben el orden (T2) |
| `TrackSkipCoordinator.kt`, `SkipBurst.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt` | Se reutilizan | Se agrega el orden (T6, T7) |
| `SessionPersistenceCoordinator.kt`, `SessionRepository`, `LoadedQueue.kt` | Se reutilizan | Se agrega guardar modo y orden (T4, T6) |
| `PlayContextUseCase.kt`, `PlayerCommand.PlayContext.startShuffled` | Se reutilizan | Hoy el parámetro se ignora (T3) |
| `SessionAvailability.kt` (`hasSession()`), aviso `player_empty_playable_queue` | Se reutilizan | Disponibilidad del botón y Escenario 5 |
| `QueueOrder` | Se crea una vez | Recorrido y azar; lo usan las reglas, el motor y el guardado. No hay equivalente |
| `ToggleShuffleUseCase`, `TrackShuffleCoordinator` | Se crean | Una orden y un dueño nuevos, como en US-018 |
| `PlaybackCoordinators` | Se crea | Agrupa los coordinadores: `SonusPlayer` y `PersistingPlayer` superarían el límite de parámetros de detekt |
| `ModeButton.kt` | Se extrae de `RepeatButton.kt` | Resaltado, punto y estado anunciado; lo usan "Repetición" y "Aleatorio" |
| `ShuffleButton.kt`, `ShuffleAlbumButton.kt` | Se crean | Los dos botones de la historia |
| `ic_shuffle.xml` | Se crea en `:feature:player` y en `:feature:library` | Un símbolo de texto podría faltar en la fuente o salir como emoji sin color. Se duplica porque un `:feature` no puede usar otro y no hay módulo de interfaz común |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código y KDoc en inglés; textos y símbolos fuera del código | §2.1 | Todas; T9, T10 |
| Sufijos por rol; un tipo público por archivo; recursos en `snake_case` | §2.3, §2.4 | T1–T10 |
| Líneas de 120, *trailing commas*, imports ordenados sin comodines | §3 | Todas |
| `:core:domain` sin Android; `:feature:*` sin `:core:data`, Media3 ni otro `:feature`; el `ViewModel` solo usa casos de uso | §4.1 | T1–T3, T9, T10 |
| `when` exhaustivo sin `else`; estado inmutable; un solo dueño del estado; eventos fuera del `UiState` | §4.2 | T2, T6, T10 |
| Posiciones de la cola en una única transacción; sin datos de comportamiento | §4.2 | T4; RN-12 |
| Un fallo de pista salta sin detener la sesión | §4.3 | T7 |
| Aleatoriedad inyectada; 3A con `// Arrange`, `// Act`, `// Assert` siempre visibles; nombres `` `… when …` `` | §5.1, §5.2 | T3, T6, T11–T15 |
| *Builders* y *fakes* para puertos, MockK para interacciones, sin Media3 en pruebas unitarias | §5.3 | T11–T15 |
| `ktlintCheck`, `detekt`, Konsist y sin permiso `INTERNET` | §6 | Cierre |

**Choques con la feature análoga:**

- `PlayerViewModel` expone un método por acción y el estándar (§3.2) pide un único `onCommand(...)`. Se mantiene lo aprobado en US-016 a US-018 y se agrega `onToggleShuffle`. `LibraryViewModel` sí usa `onCommand(...)` y allí se sigue.

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [x] **T1: Orden de la cola** — `model/QueueOrder.kt` (nuevo)
- [x] **T2: Reglas según el orden** — `model/SkipResolution.kt` (con "Anterior" del Escenario 9), `model/QueueAdvance.kt`, comentarios de `SkipOrigin.kt` y `QueueEntry.kt`
- [x] **T3: Órdenes** — `usecase/PlayContextUseCase.kt` (primera pista al azar entre las disponibles), `port/PlaybackController.kt` (`toggleShuffle`, `prepareAndPlay(startShuffled)`), `command/PlayerCommand.kt`, `usecase/ToggleShuffleUseCase.kt` (nuevo) (Base: `CycleRepeatModeUseCase.kt`)

#### Fase 2 — Datos (`:core:data`)

- [x] **T4: Guardado** — `port/SessionRepository.kt` (`persistShuffle`), `SessionRepositoryImpl.kt`, `PlaybackStateDao.kt`, `QueueDao.kt` (reordenar sin violar la unicidad)
- [x] **T5: Lectura** — `ActivePlaybackDao.kt`: cola en orden original

#### Fase 3 — Motor (`:service:playback`)

- [x] **T6: Modo y orden** — `SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `SessionPersistenceCoordinator.kt`, `TrackShuffleCoordinator.kt` (nuevo) (Base: `TrackRepeatCoordinator.kt`)
- [x] **T7: Recorrido** — `TrackSkipCoordinator.kt`, `SkipBurst.kt`: orden vigente, ráfagas y comprobación con la cola terminada
- [x] **T8: Cableado** — `PlaybackCoordinators.kt` (nuevo), `PersistingPlayer.kt` (punto común), `SonusPlayer.kt`, `NowPlayingPublisher.kt` (modo real), `PlaybackService.kt`, `ServicePlaybackController.kt`, `app/.../di/PlaybackModule.kt` (azar)

#### Fase 4 — Presentación

- [x] **T9: Reproducción completa** (`:feature:player`) — `ModeButton.kt` (nuevo), `RepeatButton.kt`, `ShuffleButton.kt` (nuevo), `FullPlayerScreen.kt`, `PlayerViewModel.kt`, `TransportUseCases.kt`, `strings.xml`, `ic_shuffle.xml`
- [x] **T10: Vista de álbum** (`:feature:library`) — `LibraryCommand.kt`, `LibraryViewModel.kt`, `LibraryUiState.kt` (cuándo se muestra), `ShuffleAlbumButton.kt` (nuevo), `LibraryScreen.kt`, `strings.xml`, `ic_shuffle.xml`

#### Fase 5 — Pruebas

- [x] **T11: Dominio** — `QueueOrderTest.kt`, `SkipResolutionShuffleTest.kt`, `QueueAdvanceTest.kt`, `PlayContextUseCaseTest.kt`, `ToggleShuffleUseCaseTest.kt`, *fakes* (cubre: `QA-02`, `QA-04` a `QA-08`, `QA-10` a `QA-12`)
- [x] **T12: Aleatorio en el motor** — `TrackShuffleCoordinatorTest.kt`, con la persistencia real sobre *fakes* (cubre: `QA-01` a `QA-04`, `QA-06`, `QA-08` a `QA-19`, `QA-21`) (Base: `TrackRepeatCoordinatorTest.kt`)
- [x] **T13: Reproducción completa** — `PlayerViewModelTest.kt`; la disponibilidad ya la cubre `SessionAvailabilityTest.kt` (cubre: `QA-01`, `QA-15`)
- [x] **T14: Vista de álbum** — `LibraryViewModelTest.kt`, `LibraryUiStateTest.kt` (nuevo) (cubre: `QA-05`, `QA-07`)
- [x] **T15: DAO** — `QueueDaoTest.kt`, `PlaybackStateDaoTest.kt` (instrumentadas: se compilan, no se ejecutan sin dispositivo) (cubre: `QA-03`, `QA-13`)

#### Fase 6 — Documentación

- [x] **T16: Arquitectura** — las diferencias que enumera `historia.md` y la decisión 1, en `interfaces_contract.md` y `domain_and_state_model.md`; componentes nuevos en `architecture_blueprint.md`. Queda pendiente de validación del Arquitecto
- [x] **T17: README** — avance por épica (US-019)

### Lo que no se puede automatizar aquí

| Caso | Motivo |
|------|--------|
| `QA-01`, `QA-03`, `QA-05` (Alta): tiempos y continuidad del audio | Requieren audio real. Se prueban las reglas y que el motor no se mueva |
| `QA-13` (Alta): cierre forzado | Se prueba que modo y orden se guardan de inmediato y se aplican al cargar, no el cierre del proceso |
| `QA-14`: control externo | Se prueba el coordinador al que llega la orden, no el recorrido desde el sistema |
| `QA-05`, `QA-15` (Alta) y `QA-22`: pantallas y lector de pantalla | El proyecto no tiene pruebas de interfaz. Se prueba cuándo aparece cada botón |
| `QA-11`, `QA-16`: archivos borrados | Se simula la pista que falla o sale de la biblioteca, no el borrado real |
| `QA-20` | Se cubre por revisión: no se agregan columnas ni tablas |

El enlace con Media3 (`SonusPlayer`, `PersistingPlayer`, `Media3SkipEngine`) tampoco tiene pruebas automatizadas, igual que en US-018. Esta vez incluye entregar el orden al motor, así que es lo primero que conviene probar en dispositivo.

### Medición

El proyecto no tiene Measurement Strategy aprobada (`docs/cosmic/measurement-strategy.json`), así que la medición COSMIC/PNF quedará pendiente. No bloquea el desarrollo; la genera el Arquitecto con `ceiba-generar-strategy`.

### Checklist

☑ Feature análoga (la más reciente) leída completa | ☑ Todos los artefactos identificados | ☑ Respeta la arquitectura | ☑ Inventario de reutilización hecho | ☑ Estándares leídos y aplicables extraídos
