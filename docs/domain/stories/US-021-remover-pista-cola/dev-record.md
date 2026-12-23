# Dev Agent Record — Historia #021: Remover una pista de la cola activa

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** botón "Cola" en la reproducción completa y una pantalla con la cola en el orden en que suena, la pista actual destacada y un "✕" por fila. Quitar una pista la saca de los dos órdenes y la guarda de inmediato. Si es la actual, sigue la próxima reproducible con el mismo estado. Sin pistas, la sesión se cierra.
- **Cobertura de QA:** 18/20 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-19 | Media | Cubierto por revisión: no hay tablas ni columnas nuevas |
  | QA-20 | Media | Requiere pantalla y lector de pantalla |

- **Cobertura parcial:**
  - QA-01 y QA-02: se prueban los datos que recibe la pantalla, no los 500 ms, el desplazamiento ni que la actual se vea al abrir.
  - QA-03 y QA-05: no se mide la continuidad del audio. El segundo de QA-05 se prueba con un motor simulado.
  - QA-10: no se prueba la retirada de los controles del sistema.
  - QA-12: se prueba en qué estados hay sesión, no el botón en pantalla.
  - QA-13: no se prueba el cierre forzado.
- **Verificación:** `check` (pruebas, ktlint, detekt, lint y arquitectura) y `:app:assembleDebug` en verde; 559 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las pruebas instrumentadas de `QueueDaoTest`, tres de ellas nuevas. Solo se compilaron, porque necesitan un dispositivo. La transacción completa de `SessionRepositoryImpl.removeFromQueue` (puntero y punto de escucha) no tiene prueba propia.
- **Por probar en un dispositivo, en este orden:** quitar la pista que suena, también si es la última; quitar la única pista y comprobar que la notificación desaparece; después, pulsar "Reproducir" en los auriculares, que no debe hacer nada; quitar la que sigue en los últimos segundos, por si hay un microcorte; y eliminar de la biblioteca la que suena, quitar las demás y dejar que termine.

## Cambios en comportamiento existente

- "Siguiente" con la cola terminada depende de las pistas encoladas que sigan en la cola, no de que se haya encolado alguna.
- Con el motor vacío, "Reproducir" desde los controles del sistema no hace nada (`ClosedSessionPlayer`). Antes no se podía llegar a ese estado.
- `EnqueueRequests` se llama ahora `QueueRequests`.

**Para US-022 (reordenar):** `TrackEnqueueCoordinator` y `TrackRemovalCoordinator` comparten un `Mutex`; reordenar debe usar el mismo. La lista de `QueueScreen` no tiene claves por fila a propósito, y arrastrar filas probablemente las necesite.

**Para US-023 (mini-reproductor):** la sesión puede cerrarse sola y volver a `IDLE` con la aplicación abierta.

**Para US-030 (restaurar la sesión):** la cola guardada puede estar vacía y con el puntero en `NULL`.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`, y la consulta nueva se llama `TRG-OBS-02`. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|---|---|---|
| + | `core/domain/…/model/QueueRemoval.kt`, `QueueTrackView.kt` | Baja en los dos órdenes y fila de la cola |
| + | `core/domain/…/usecase/RemoveFromQueueUseCase.kt`, `ObserveQueueUseCase.kt` | Casos de uso |
| ~ | `core/domain/…/model/QueueOrder.kt`, `SkipOrigin.kt`, `SkipResolution.kt`, `NowPlayingState.kt` | Destino al quitar la actual y lugar de la pista actual |
| ~ | `core/domain/…/command/PlayerCommand.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt` | Orden y puertos |
| ~ | `core/data/…/QueueDao.kt`, `ActivePlaybackDao.kt`, `SessionRepositoryImpl.kt` | Baja en una transacción y consulta de la cola |
| + | `service/playback/…/TrackRemovalCoordinator.kt` | Dueño de la orden |
| R | `service/playback/…/QueueRequests.kt` | Antes `EnqueueRequests.kt` |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `SessionPersistenceCoordinator.kt` | Quitar, vaciar y guardar |
| ~ | `service/playback/…/QueueProgress.kt`, `Playthrough.kt`, `ListeningPointProtection.kt`, `SessionClosure.kt`, `SkipBurst.kt` | Posiciones desplazadas |
| ~ | `service/playback/…/TrackSkipCoordinator.kt`, `TrackStopCoordinator.kt`, `TrackSeekCoordinator.kt`, `TrackEnqueueCoordinator.kt`, `ClosedSessionPlayer.kt` | Entrada de la siguiente y cierre de la sesión |
| ~ | `service/playback/…/SonusPlayer.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `PlaybackCoordinators.kt`, `NowPlayingPublisher.kt` | Conexión y estado publicado |
| + | `feature/player/…/QueueScreen.kt`, `QueueViewModel.kt`, `QueueUiState.kt`, `QueueUiEvent.kt` | Pantalla "Cola" |
| ~ | `feature/player/…/FullPlayerScreen.kt`, `SessionAvailability.kt`, `res/values/strings.xml` | Botón "Cola" y textos |
| ~ | `app/…/navigation/SonusNavHost.kt` | Destino nuevo |
| + | `TrackRemovalCoordinatorTest`, `SkipResolutionRemovalTest`, `QueueViewModelTest`, `RemoveFromQueueUseCaseTest`, `ObserveQueueUseCaseTest`, `RemoveFromQueueBuilder` | Pruebas nuevas y auxiliar |
| ~ | `QueueOrderTest`, `QueueRequestsTest`, `QueueDaoTest` (instrumentada), `PlayerUnderTest` y *fakes* | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Con la sesión cerrada, "Reproducir" en los auriculares podía activar un motor vacío y cerrar la aplicación con "Toda la cola" | `ClosedSessionPlayer.kt` | Aplicado; sin prueba automatizada |
| Al quitar la pista que una ráfaga estaba comprobando, el motor elegía otra por su cuenta | `TrackRemovalCoordinator.kt` | Aplicado, con prueba |
| Acción dentro de la verificación (§5.1) y propiedades después de funciones (§3.2) | `TrackRemovalCoordinatorTest.kt` | Aplicado |
| Nombres sin "when" (§5.2) | Tres pruebas nuevas | Aplicado |
| Símbolos como literales (§2.1) | `QueueScreen.kt` | Aplicado. El de `FullPlayerScreen.kt` ya existía |
| Órdenes construidas sin *builder* (§5.3) | `TrackRemovalCoordinatorTest.kt`, `QueueViewModelTest.kt` | No aplicado: los *builders* de `:core:domain` no se ven desde otros módulos |
| Sin `onCommand` (§3.2) | `QueueViewModel.kt` | No aplicado: igual que `PlayerViewModel`, y hay una sola orden |
| El nombre de la clase añade "Removal" (§5.2) | `SkipResolutionRemovalTest.kt` | No aplicado: sigue a `SkipResolutionEnqueueTest` |
| El *fake* decide a qué pista apunta la sesión (§5.3) | `FakeSessionRepository.kt` | No aplicado: es lo que promete el contrato del puerto |

Se añadió `@Suppress("TooManyFunctions")`, con su motivo, en ocho tipos que llegaron al límite de detekt. `TrackSkipCoordinator` es el que más conviene dividir más adelante.

**Revisar primero:** `SessionRepositoryImpl.removeFromQueue` y `QueueDao.remove`, sin pruebas ejecutadas; `Media3SkipEngine.remove` y `clear`, sin prueba automatizada; y el cambio de contrato de `TRG-QUEUE-02`.
