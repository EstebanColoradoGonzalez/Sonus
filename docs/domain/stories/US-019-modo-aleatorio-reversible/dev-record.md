## Dev Agent Record — Dev-Rápido

**Historia:** US-019 — Alternar el modo aleatorio reversible
**Fecha:** 2026-12-22 | **Autor:** esteban.colorado (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` no sirve para Gradle | Se usó el JDK 17 instalado, solo en las corridas |
| 2 | Estático (ktlint/detekt) | Líneas de más de 120 caracteres, una función con demasiados parámetros y un archivo cuyo nombre no coincidía con su declaración | Corregidos, sin cambiar la configuración. De ahí sale `ModeState.kt`, que no estaba en el plan |

### Completion Notes

- ⚡ Dev-Rápido: botón "Aleatorio" en la pantalla de reproducción completa y botón "Reproducir en aleatorio" en la vista de álbum. Al activar, la pista actual queda primera y las demás después, al azar; al desactivar vuelve el orden original. El modo se guarda junto con el orden y se conserva entre contenidos.
- 🧪 Cobertura QA: 19/22; pendientes: QA-14 (Media): recorrido desde un control externo, requiere dispositivo · QA-20 (Media): cubierto por revisión, no se agregaron tablas ni columnas · QA-22 (Media): requiere pantalla y lector de pantalla.
- **Cobertura parcial:** QA-01, QA-03 y QA-05 prueban las reglas, no los tiempos ni la continuidad del audio. QA-13 prueba el guardado inmediato y qué modo se aplica al cargar, no el cierre forzado. QA-15 prueba cuándo aparece el botón, no la pantalla. QA-11 y QA-16 simulan la pista perdida, no el borrado real. En QA-14 solo se prueba el coordinador que recibe la orden.
- **Verificación:** `check` (pruebas, ktlint, detekt, Konsist y lint), `assembleDebug` y compilación de las pruebas instrumentadas de `:core:data` en verde; 462 pruebas unitarias, 0 fallos.
- **Sin probar:** nada se ha ejecutado en un dispositivo, tampoco las pruebas instrumentadas, que incluyen el reordenamiento de la cola en Room. `SonusPlayer`, `PersistingPlayer` y `Media3SkipEngine` no tienen pruebas automatizadas. Que Media3 acepta un orden nuevo sin tocar la pista que suena se comprobó en el bytecode de la versión 1.4.1, no en ejecución.
- **Por escuchar en dispositivo:** que Media3 siga el orden de la aplicación, y si cambiar el modo en los últimos segundos de una pista causa un microcorte.

**Cambios en comportamiento existente:**

- El motor carga la cola en su orden original y la recorre en el orden vigente. Antes la cargaba en el orden de reproducción.
- "Anterior" con la cola terminada vuelve a abrir el archivo antes de sonar, también con el aleatorio desactivado. Si la pista ya no se puede reproducir y no hay ninguna antes, continúa por el final de la cola.
- Una pista que falló no se reintenta durante la misma racha con ningún modo de repetición.

**Decisiones aprobadas con el plan:** las cuatro interpretaciones de `refinamiento.md`. La historia sugería mantener la carga actual de la cola; se cambió para no tener que traducir posiciones al cambiar el orden.

**Para US-030 (restaurar la sesión):** hoy el motor baraja cada vez que carga una cola con el aleatorio activo. Para restaurar habrá que cargar el orden guardado en `playbackPosition` en lugar de generar uno nuevo.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`, la carga en orden original y los componentes nuevos. Pendiente de validación del Arquitecto.

**Medición:** COSMIC/PNF sin intentar, porque el proyecto no tiene Measurement Strategy aprobada.

### File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/…/model/QueueOrder.kt` | Orden de la cola y barajado |
| ~ | `core/domain/…/model/SkipResolution.kt`, `QueueAdvance.kt` | Reglas según el orden; "Anterior" con la cola terminada |
| ~ | `core/domain/…/model/SkipOrigin.kt`, `QueueEntry.kt`, `command/PlayerCommand.kt` | Solo comentarios |
| ~ | `core/domain/…/port/PlaybackController.kt`, `SessionRepository.kt` | + `toggleShuffle`, `persistShuffle`; `prepareAndPlay(startShuffled)` |
| ~ | `core/domain/…/usecase/PlayContextUseCase.kt` | Primera pista al azar |
| + | `core/domain/…/usecase/ToggleShuffleUseCase.kt` | Caso de uso |
| ~ | `core/data/…/SessionRepositoryImpl.kt`, `QueueDao.kt`, `PlaybackStateDao.kt` | Guardar modo y orden en una transacción |
| ~ | `core/data/…/ActivePlaybackDao.kt`, `ActivePlaybackItem.kt` | Cola en orden original |
| + | `service/playback/…/TrackShuffleCoordinator.kt` | Dueño del aleatorio |
| + | `service/playback/…/PlaybackCoordinators.kt` | Agrupa los coordinadores |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt` | Orden en el motor |
| ~ | `service/playback/…/TrackSkipCoordinator.kt`, `SkipBurst.kt` | Recorrido y ráfagas según el orden |
| ~ | `service/playback/…/LoadedQueue.kt`, `SessionPersistenceCoordinator.kt` | Identificadores en orden y guardado |
| ~ | `service/playback/…/SonusPlayer.kt`, `PersistingPlayer.kt`, `NowPlayingPublisher.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt` | Cableado y modo publicado |
| ~ | `app/…/di/PlaybackModule.kt` | Azar inyectado |
| + | `feature/player/…/ModeButton.kt`, `ModeState.kt`, `ShuffleButton.kt`, `res/drawable/ic_shuffle.xml` | Botón "Aleatorio" y aspecto común |
| ~ | `feature/player/…/RepeatButton.kt`, `FullPlayerScreen.kt`, `PlayerViewModel.kt`, `TransportUseCases.kt`, `SessionAvailability.kt`, `res/values/strings.xml` | Fila de controles y orden |
| + | `feature/library/…/ShuffleAlbumButton.kt`, `res/drawable/ic_shuffle.xml` | Botón "Reproducir en aleatorio" |
| ~ | `feature/library/…/LibraryCommand.kt`, `LibraryViewModel.kt`, `LibraryUiState.kt`, `LibraryScreen.kt`, `res/values/strings.xml` | Orden y cuándo se muestra |
| + | `QueueOrderTest`, `SkipResolutionShuffleTest`, `ToggleShuffleUseCaseTest`, `TrackShuffleCoordinatorTest`, `LibraryUiStateTest`, `PlayContextBuilder`, `QueueItemBuilder`, `FakeRandom` | Pruebas nuevas y auxiliares |
| ~ | `QueueAdvanceTest`, `PlayContextUseCaseTest`, `PlayerViewModelTest`, `LibraryViewModelTest`, `QueueDaoTest` y `PlaybackStateDaoTest` (instrumentadas), `PlayerUnderTest` y *fakes* | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente. La revisión propia no encontró errores.

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | "Escenario" en un comentario en inglés (§2.1) | `PlaybackController.kt` | ✅ Aplicado |
| 2 | estandares | "Escenario" en un comentario en inglés (§2.1) | `LibraryScreen.kt` | ✅ Aplicado |
| 3 | estandares | Las pruebas nuevas construyen el comando a mano, sin *builder* (§5.3) | `PlayContextUseCaseTest.kt` | ✅ Aplicado |
| 4 | estandares | Las pruebas nuevas construyen `QueueItem` a mano, sin *builder* (§5.3) | `QueueDaoTest.kt` | ✅ Aplicado |
| 5 | estandares | `onToggleShuffle()` es una función pública más, en lugar de un comando por `onCommand(...)` (§3.2) | `PlayerViewModel.kt` | — No aplicado: sigue el patrón de US-016 a US-018, aprobado con el plan |
| 6 | duplicacion | El mismo símbolo está en dos módulos | `ic_shuffle.xml` | — No aplicado: un `:feature` no puede usar otro y no hay módulo de interfaz común; aprobado con el plan |

Revisar primero: `PlayerViewModel.kt` (hallazgo #5 sin aplicar) · `ic_shuffle.xml` (hallazgo #6 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 21 min (de 19:25 a 21:06, sin contar unos 80 min de espera por una respuesta)
- Tareas manuales DoD: 0 min
- Tiempo total: 21 min
