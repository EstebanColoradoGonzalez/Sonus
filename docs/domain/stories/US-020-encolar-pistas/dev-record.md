# Dev Agent Record — Historia #020: Encolar pistas

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** botón "⋮" en cada pista reproducible de la biblioteca, con "Reproducir a continuación" y "Añadir al final de la cola". La pista entra en los dos órdenes de la cola sin tocar lo que suena, se guarda de inmediato y un aviso cuenta el resultado. Con la cola terminada, "Siguiente" continúa con lo encolado.
- **Cobertura de QA:** 18/23 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-10, QA-21 | Alta | Requieren pantalla: el proyecto no tiene pruebas de interfaz |
  | QA-22 | Media | Requiere pantalla y lector de pantalla |
  | QA-23 | Alta | Requiere un dispositivo |
  | QA-20 | Media | Cubierto por revisión: no hay tablas ni columnas nuevas |

- **Cobertura parcial:**
  - QA-01: no se miden la continuidad del audio ni los 500 ms del aviso.
  - QA-03: se prueban la orden y que la lista no cambia, no el menú en pantalla.
  - QA-06: no se prueba con auriculares.
  - QA-07 y QA-08: se prueba qué suena y la regla del botón. No se prueba el tramo que publica el estado, así que falta comprobar que "Siguiente" se deshabilita al eliminar de la biblioteca la pista encolada.
  - QA-09 y QA-14: no se prueba el cierre forzado ni quitar la aplicación de recientes.
  - QA-11, QA-12 y QA-17: se simula la pista perdida o dañada, no el borrado real.
- **Verificación:** `check` (pruebas, ktlint, detekt, lint y arquitectura) y `:app:assembleDebug` en verde; 505 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las pruebas instrumentadas de `QueueDaoTest`, tres de ellas nuevas. Solo se compilaron, porque necesitan un dispositivo. Son las que comprueban la transacción que reescribe los dos órdenes.
- **Por probar en un dispositivo, en este orden:** encolar con y sin aleatorio mientras suena una pista; encolar en sus últimos segundos, por si hay un microcorte; encolar sin sesión, donde el servicio arranca, responde y se cierra; y "Siguiente" desde la notificación.

## Cambios en comportamiento existente

- Las escrituras de la sesión identifican la pista al pedirse, no al llegarles el turno. Sin encolar, el resultado es el mismo.
- Una ráfaga de saltos vuelve a consultar qué pistas siguen en la biblioteca cada vez que recalcula su destino. Antes lo hacía una vez.
- En la biblioteca, el aviso más reciente reemplaza al anterior, también el de "No hay pistas reproducibles".

**Para US-021 y US-022 (quitar y reordenar):** `TrackEnqueueCoordinator` atiende los cambios de la cola de uno en uno, y `QueueInsertion.relocate` corrige las posiciones guardadas. Quitar una pista puede afectar también a la actual, algo que aquí no ocurre.

**Para US-030 (restaurar la sesión):** encolar sin una cola cargada en el motor sigue respondiendo que no hay sesión.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|---|---|---|
| + | `core/domain/…/model/EnqueueMode.kt`, `QueueInsertion.kt` | Opción elegida y lugar en los dos órdenes |
| + | `core/domain/…/usecase/EnqueueUseCase.kt` | Caso de uso |
| ~ | `core/domain/…/model/QueueOrder.kt` | Inserción |
| ~ | `core/domain/…/model/SkipOrigin.kt`, `SkipResolution.kt`, `NowPlayingState.kt` | Continuar una cola terminada |
| ~ | `core/domain/…/command/PlayerCommand.kt`, `error/DomainError.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt` | Orden, error y puertos |
| ~ | `core/data/…/QueueDao.kt`, `ActivePlaybackDao.kt`, `SessionRepositoryImpl.kt` | Guardado de los dos órdenes y observación de la cola |
| + | `service/playback/…/TrackEnqueueCoordinator.kt`, `EnqueueRequests.kt`, `LoadedEntry.kt` | Dueño de la orden, su respuesta e identidad de cada posición |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `SessionPersistenceCoordinator.kt` | Inserción en el motor y guardado |
| ~ | `service/playback/…/QueueProgress.kt`, `SessionClosure.kt`, `SkipBurst.kt`, `TrackSkipCoordinator.kt` | Posiciones desplazadas y cola terminada |
| ~ | `service/playback/…/SonusPlayer.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `PlaybackCoordinators.kt`, `NowPlayingPublisher.kt` | Conexión y estado publicado |
| + | `feature/library/…/TrackOptionsMenu.kt`, `QueueUseCases.kt`, `res/drawable/ic_more_vert.xml` | Menú "⋮" y casos de uso agrupados |
| ~ | `feature/library/…/LibraryRows.kt`, `LibraryScreen.kt`, `LibraryViewModel.kt`, `LibraryCommand.kt`, `LibraryUiEvent.kt`, `res/values/strings.xml` | Orden y avisos |
| ~ | `feature/player/…/SkipControls.kt`, `FullPlayerScreen.kt` | "Siguiente" con la cola terminada |
| ~ | `feature/settings/…/SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Rama para el error nuevo; sin efecto |
| + | `TrackEnqueueCoordinatorTest`, `EnqueueRequestsTest`, `SkipResolutionEnqueueTest`, `EnqueueUseCaseTest`, `EnqueueBuilder` | Pruebas nuevas y auxiliar |
| ~ | `QueueOrderTest`, `LibraryViewModelTest`, `SkipControlsTest`, `QueueDaoTest` (instrumentada), `PlayerUnderTest` y *fakes* | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente. La revisión propia no encontró errores.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Línea de más de 120 caracteres (§3.1) | `LibraryScreen.kt` | Aplicado |
| Acciones y verificaciones mezcladas (§5.1) | `LibraryViewModelTest.kt`, `TrackEnqueueCoordinatorTest.kt` | Aplicado |
| Falta `// Arrange` en dos pruebas (§5.1) | `SkipResolutionEnqueueTest.kt` | Aplicado |
| Nombres sin *backticks* (§5.2) | `QueueDaoTest.kt` | No aplicado: con `minSdk 26` no se admiten espacios en pruebas instrumentadas |
| El nombre de la clase añade "Enqueue" (§5.2) | `SkipResolutionEnqueueTest.kt` | No aplicado: sigue a `SkipResolutionRepeatTest` y `SkipResolutionShuffleTest` |
| Órdenes construidas sin *builder* (§5.3) | `TrackEnqueueCoordinatorTest.kt`, `LibraryViewModelTest.kt` | No aplicado: los *builders* de `:core:domain` no se ven desde otros módulos |
| Orden de los imports `java.*` (§3.3) | `EnqueueRequests.kt` | No aplicado: es el orden que impone ktlint |
| Estado del menú en el composable (§4.2) | `TrackOptionsMenu.kt` | No aplicado: igual que `SortSelector`; no es estado que deba conservarse |

**Revisar primero:** `QueueDao.enqueue`, que reescribe los dos órdenes y cuyas pruebas no se han ejecutado; el cambio de contrato de `TRG-QUEUE-01`; y `Media3SkipEngine.insert`, sin prueba automatizada.
