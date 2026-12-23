# Dev Agent Record — Historia #022: Reordenar la cola activa

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** un "≡" en cada fila de la pantalla "Cola" para arrastrarla a otro lugar, y las acciones "Subir" y "Bajar" para el lector de pantalla. Mover no interrumpe lo que suena, aunque sea la pista actual. Con el aleatorio desactivado cambian los dos órdenes; con él activo, solo el de reproducción. Con la cola terminada, "Siguiente" continúa por lo que quede después de la actual.
- **Cobertura de QA:** 23/25 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-22 | Media | Cubierto por revisión: no hay tablas ni columnas nuevas |
  | QA-23 | Media | Requiere pantalla. Solo se prueba que soltar más allá de la lista deja la pista en el extremo |

- **Cobertura parcial:**
  - QA-01 y QA-02: no se miden los 500 ms ni la continuidad del audio. En error transitorio se prueba mover antes de que el motor reciba el fallo.
  - QA-09: se prueban el cálculo del lugar y la velocidad, no el desplazamiento ni la fluidez con 500 pistas.
  - QA-11, QA-12 y QA-20: se prueban en el `ViewModel`, no con el gesto real, el giro ni el segundo plano.
  - QA-13: se prueban el movimiento y los datos del anuncio, no el lector de pantalla.
  - QA-14: no se prueba el cierre forzado.
- **Verificación:** `check` (pruebas, ktlint, detekt, lint y arquitectura) y `:app:assembleDebug` en verde; 611 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las pruebas instrumentadas de `QueueDaoTest`, tres de ellas nuevas. Solo se compilaron, porque necesitan un dispositivo.
- **Por probar en un dispositivo, en este orden:** arrastrar una fila y ver que sigue al dedo sin saltos, también al soltarla; mover la pista que suena y escuchar que no hay corte; llevar una pista de un extremo a otro de una cola larga; comprobar que la lista no se desplaza sola al cambiar el aleatorio o quitar una pista; girar y pasar a segundo plano durante el arrastre; "Subir" y "Bajar" con TalkBack; y mover la que sigue en los últimos segundos, por si hay un microcorte.

## Cambios en comportamiento existente

- Las filas de la pantalla "Cola" tienen claves. La posición de la lista se fija en cada cambio de orden para que siga sin desplazarse sola (US-021, Escenario 2). Si el Oyente estaba deslizando la lista en ese instante, el deslizamiento se detiene.
- "Siguiente" con la cola terminada también continúa después de mover una pista, no solo después de encolar.
- `DomainError` tiene un caso nuevo, `ReorderMismatch`. Los dos `ViewModel` de Carpetas Fuente lo tratan como a los demás errores que no les corresponden.

**Para US-030 (restaurar la sesión):** `originalPosition` ya no es siempre el orden del álbum: puede ser el que hizo el Oyente.

**Para US-036 (reordenar playlists):** el gesto está en `:feature:player`, y otro `:feature` no puede usarlo. Habrá que duplicarlo o moverlo a un módulo común.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`, y `TRG-QUEUE-03` añade `movedQueueItemId`. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|---|---|---|
| + | `core/domain/…/model/QueueMove.kt`, `usecase/ReorderQueueUseCase.kt` | Movimiento y caso de uso |
| ~ | `core/domain/…/model/QueueOrder.kt`, `command/PlayerCommand.kt`, `error/DomainError.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt` | Regla, orden, error y puertos |
| ~ | `core/data/…/QueueDao.kt`, `SessionRepositoryImpl.kt` | Guardar los dos órdenes en una transacción |
| + | `service/playback/…/TrackReorderCoordinator.kt` | Dueño de la orden |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `SessionPersistenceCoordinator.kt` | Mover y guardar |
| ~ | `service/playback/…/QueueProgress.kt`, `Playthrough.kt`, `ListeningPointProtection.kt`, `SessionClosure.kt`, `SkipBurst.kt`, `TrackSkipCoordinator.kt`, `TrackSeekCoordinator.kt` | Posiciones desplazadas y cola terminada |
| ~ | `service/playback/…/SonusPlayer.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `PlaybackCoordinators.kt` | Conexión |
| ~ | `service/playback/…/QueueRequests.kt`, `TrackEnqueueCoordinator.kt`, `TrackRemovalCoordinator.kt` | Solo KDoc |
| + | `feature/player/…/QueueDrag.kt`, `QueueDragState.kt`, `QueueDragGeometry.kt`, `RowBounds.kt`, `QueueListDrag.kt` | Arrastre |
| ~ | `feature/player/…/QueueScreen.kt`, `QueueViewModel.kt`, `QueueUiState.kt`, `QueueUiEvent.kt`, `res/values/strings.xml` | "≡", acciones y textos |
| ~ | `feature/settings/…/SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Caso nuevo en un `when` exhaustivo |
| + | `TrackReorderCoordinatorTest`, `QueueDragGeometryTest`, `ReorderQueueUseCaseTest`, `ReorderQueueBuilder` | Pruebas nuevas y auxiliar |
| ~ | `QueueOrderTest`, `QueueViewModelTest`, `QueueDaoTest` (instrumentada), `PlayerUnderTest` y *fakes* | Ampliados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Acciones dentro de la verificación (§5.1) | `TrackReorderCoordinatorTest.kt` | Aplicado |
| `OperationResult` sin `when` exhaustivo (§4.3) | `SonusPlayer.kt` | Aplicado en `reorderQueue`. Encolar y quitar ya lo hacían así y no se tocaron |
| Líneas de más de 120 caracteres (§3.1) | Nueve archivos | Aplicado |
| Nombre de prueba sin escenario (§5.2) | `QueueDaoTest.kt` | Aplicado. Sin espacios, porque `minSdk 26` no los admite en pruebas instrumentadas |
| Órdenes construidas sin *builder* (§5.3) | `TrackReorderCoordinatorTest.kt`, `QueueViewModelTest.kt` | No aplicado: los *builders* de `:core:domain` no se ven desde otros módulos |
| Sin `onCommand` (§3.2) | `QueueViewModel.kt` | No aplicado: sigue el diseño de US-021 |

Se añadió `@Suppress("TooManyFunctions")`, con su motivo, en `SessionRepository` y `SkipEngine`.

**Revisar primero:** el cambio de contrato de `TRG-QUEUE-03`; `QueueDao.reorder`, sin pruebas ejecutadas; y `Media3SkipEngine.move`, `QueueListDrag.kt` y `QueueDragState.kt`, sin prueba automatizada.
