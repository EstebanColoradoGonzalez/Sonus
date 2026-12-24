# Dev Agent Record — Historia #030: Persistencia y restauración de sesión tras terminación forzada

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** al volver a Sonus sin sesión cargada, la última vuelve en pausa o detenida, con su pista, posición, cola, orden y modos, sin sonar ni avisar. Mientras suena cualquier pista, la sesión se guarda cada 10 segundos.
- **Cobertura de QA:** 16/22 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-08 | Alta | Necesita destruir solo el servicio. En el emulador no se consiguió: sigue vivo mientras Sonus está abierta |
  | QA-09 | Alta | Depende de Android. Recorrido en el emulador, correcto |
  | QA-10 | Media | Depende de Android. (a) y (c) correctos con el `Intent` de la notificación, porque Android 15 oculta el control de un proceso cerrado; (b) sin probar |
  | QA-17 | Media | Depende de Android. Recorrido en el emulador, correcto |
  | QA-20 | Alta | Exige un dispositivo físico |
  | QA-22 | Media | Sin prueba propia. No hay tablas ni columnas nuevas, y en el emulador hubo siempre una sola sesión |

- **Cobertura parcial:** QA-07 y QA-21 se prueban en los `ViewModel` y el repositorio, no en la pantalla. QA-13e no tiene prueba. De QA-15 solo está (e). QA-16 comprueba que no se pide el foco de audio ni se escribe, sin otra aplicación sonando.
- **Emulador (Android 15, versión de depuración):** correctos QA-01, QA-02, QA-04, QA-05, QA-07, QA-09 y QA-06 sin medir los 15 segundos; QA-03 sin mover ni encolar pistas; QA-10 a y c, QA-11d, QA-12c, QA-17, QA-18a, QA-19 a y b, y QA-16 sin otra aplicación sonando. Con el código final se repitieron QA-01, QA-10c, QA-16 y QA-17; los demás se recorrieron antes de las correcciones de la revisión.
- **Tiempo de restauración:** en el emulador, entre 8,8 y 11,9 segundos desde que se abre, de los que la primera pantalla ocupa entre 5,7 y 8. **No demuestra el límite de 2 segundos (RN-09).**
- **Verificación:** `verificar.py completo` en verde con el código final: 877 pruebas unitarias, lint, detekt, ktlint, arquitectura y APK.
- **Pruebas instrumentadas:** ejecutadas las 73 de `:core:data`; pasan 71, incluidas las de esta historia. Fallan 2 de `CatalogBrowseDaoTest`, las mismas que ya registró US-029 y ajenas a este cambio.
- **Por probar en un dispositivo, en este orden:** QA-20, QA-16 con otra aplicación de música, QA-10b, QA-13 y QA-08.

## Cambios en comportamiento existente

- La sesión queda guardada como en pausa desde que se pide que suene, y no solo al pausar.
- Un error de la base de datos al guardar ya no detiene la reproducción: se pierde ese guardado. La excepción es crear una cola nueva, que falla como antes.
- Purgar la pista actual deja la sesión en la siguiente, aunque esa pista siga sonando.
- Al volver a Sonus sin nada que restaurar, el reproductor y "Cola" llevan siempre a la biblioteca, también después de vaciar la cola.
- Detener a menos de 100 milisegundos del final cuenta como el final.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `MainActivity.kt`, `SonusAppViewModel.kt`, `SonusNavHost.kt` | Restaurar al hacerse visible y salir de las pantallas sin sesión |
| ~ | `app (pruebas)`: `SonusAppViewModelTest.kt` | Restauración, sesión perdida y espera |
| + | `core/data (main)`: `SessionPointerKeeper.kt` | Conserva el lugar de la pista purgada |
| ~ | `core/data (main)`: `CatalogSynchronizer.kt`, `ActivePlaybackDao.kt`, `PlaybackStateDao.kt`, `QueueDao.kt`, `SessionRepositoryImpl.kt`, `SourceFolderRepositoryImpl.kt` | Lectura de la sesión, estado en pausa, errores de guardado y las dos purgas |
| + | `core/data (pruebas)`: `SavedSessionTest.kt`, `SessionRepositoryImplTest.kt` | Lectura, purgas y errores de la base de datos |
| ~ | `core/data (pruebas)`: `CatalogSynchronizerTest.kt`, `SourceFolderRemovalDaoTest.kt` | Constructores con el nuevo colaborador |
| + | `core/domain (main)`: `SavedQueueTrack.kt`, `SavedSession.kt`, `SessionRestoration.kt`, `RestoreSessionUseCase.kt` | Sesión guardada, qué se restaura y su caso de uso |
| ~ | `core/domain (main)`: `NowPlayingState.kt`, `PlaybackController.kt`, `SessionRepository.kt` | `isRestoring` y operaciones nuevas de los puertos |
| + | `core/domain (pruebas)`: `SavedSessionBuilder.kt`, `SessionRestorationTest.kt`, `RestoreSessionUseCaseTest.kt` | Reglas de restauración |
| ~ | `core/domain (pruebas)`: `FakePlaybackController.kt`, `FakeSessionRepository.kt` | Operaciones nuevas |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `PlayerViewModel.kt`, `QueueViewModel.kt` | Sin datos mientras se restaura |
| ~ | `feature/player (pruebas)`: `PlayerViewModelTest.kt`, `QueueViewModelTest.kt` | Estado mientras se restaura |
| + | `service/playback (main)`: `SessionRestoreCoordinator.kt` | Carga la sesión sin que suene |
| ~ | `service/playback (main)`: `ClosedSessionPlayer.kt`, `ListeningPointCoordinator.kt`, `Media3SkipEngine.kt`, `NowPlayingBus.kt`, `NowPlayingPublisher.kt`, `PlaybackCoordinators.kt`, `PlaybackOrders.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `SessionPersistenceCoordinator.kt`, `SkipBurst.kt`, `SkipEngine.kt`, `SonusPlayer.kt`, `TrackEnqueueCoordinator.kt`, `TrackSeekCoordinator.kt`, `TrackSkipCoordinator.kt` | Guardado periódico, orden de restaurar y estado visible |
| + | `service/playback (pruebas)`: `SessionRestoreCoordinatorTest.kt` | Restauración en pausa y detenida, fallos y acciones simultáneas |
| ~ | `service/playback (pruebas)`: `FakeActivePlaybackDao.kt`, `FakeSessionRepository.kt`, `FakeSkipEngine.kt`, `ListeningPointCoordinatorTest.kt`, `NowPlayingPublisherTest.kt`, `PlayerUnderTest.kt`, `SessionPersistenceCoordinatorTest.kt` | Dobles ampliados, guardado periódico y publicación |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contratos, modelo y arquitectura; también RF-14, RNF-05 y el SDD §4.2 |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| La cancelación de una corrutina se habría tomado por "no hay sesión" | `ServicePlaybackController.kt` | Corregido: solo se protege la llamada al sistema |
| `try/catch` fuera de la capa de datos (§4.3) | `ServicePlaybackController.kt` | Se mantiene: Android puede negarse a iniciar el servicio mientras aparece la pantalla, y sin la captura Sonus se cerraría |
| Acción dentro de la verificación y orden de miembros (§5.1, §3.2) | `SonusAppViewModelTest.kt`, `QueueViewModel.kt`, `FakeSessionRepository.kt` | Corregido |
| Error de base de datos como `null`, sin `DomainError` (§4.3) | `SessionRepositoryImpl.kt` | Se mantiene, como en `TrackAvailabilityRepositoryImpl`: la RN-11 pide seguir sin mensaje |
| Si falla el guardado al encolar, la pista se añade a la cola que suena, pero no a la guardada | `SessionRepositoryImpl.kt` | Se mantiene por la RN-11 |
| Nombres de pruebas instrumentadas, sufijo `Keeper` y comandos sin *builder* (§5.2, §2.3, §5.3) | Varios | Se mantienen: siguen la convención del módulo o describen mejor la clase |

**Revisar primero:** el tiempo de restauración en un dispositivo físico (QA-20); la captura en `ServicePlaybackController.kt`; y los contratos `PlaybackController` y `SessionRepository`. No hay migración de datos.

`git status` muestra también cambios en `Sonus/core/domain/bin/`, que no son parte de la historia: es la copia antigua, que alguna herramienta actualiza sola.
