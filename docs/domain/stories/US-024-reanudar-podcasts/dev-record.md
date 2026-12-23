# Dev Agent Record — Historia #024: Reanudar podcasts desde su marcador de progreso

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** cada podcast continúa donde se dejó, también cuando la cola llega a él sola. El punto se guarda al cambiar de cola, cada 10 s mientras suena y cuando el sistema calla el audio; al terminar el podcast, se borra. No hay cambios en las pantallas ni en el esquema de la base de datos.
- **Cobertura de QA:** 21/22 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-20 | Media | Cubierto por revisión: no hay tablas ni columnas nuevas, y cada podcast tiene una sola fila |

- **Cobertura parcial:**
  - QA-04 y QA-21: se prueba cuándo se detiene el motor, que prepara en silencio y desde qué posición suena, con un motor simulado. No se prueba lo que se oye ni la continuidad real.
  - QA-09: se prueba el guardado cada 10 s, no el cierre forzado.
  - QA-10: se prueba qué se guarda al recibir el aviso, no que Media3 lo envíe en una llamada o al desconectar los auriculares.
  - QA-01, QA-02 y QA-12: el caso de uso y el motor se prueban por separado, no la orden que viaja entre ambos.
  - QA-19: se prueba que no se vuelve a guardar; el borrado en cascada solo tiene una prueba instrumentada, sin ejecutar.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 676 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las pruebas instrumentadas de `PlaybackProgressDaoTest`, tres de ellas nuevas: solo se compilaron. `SessionRepositoryImpl`, `Media3SkipEngine`, `SonusPlayer` y `PlaybackService` no tienen pruebas propias. Nada se probó en un dispositivo.
- **Por probar en un dispositivo, en este orden:** preparar primero una base de datos con pistas de tipo `PODCAST`, porque la aplicación aún no permite marcarlas (US-031). Después:
  1. Dejar que una canción termine y siga un podcast con punto: no debe oírse su comienzo, también con la pantalla apagada y la aplicación en segundo plano, donde la notificación debe seguir visible.
  2. Dejar que una canción termine y siga otra: sin pausa, como antes.
  3. Recibir una llamada y desconectar los auriculares con un podcast sonando.
  4. Tocar otro álbum, y también el mismo podcast, mientras suena.
  5. Forzar el cierre tras más de 10 s y volver a tocar el podcast.

## Cambios en comportamiento existente

- Un podcast que entra solo empieza en su punto y no en 0:00, y al terminar pierde el punto. Se corrigieron ocho pruebas de US-016 a US-021 que fijaban lo contrario.
- Reproducir un álbum pide antes al motor que guarde el punto y espera su respuesta. Sin sesión, no se pide nada.
- Al pasar de una pista a un podcast con punto, Media3 ya no avanza solo: hay una pausa breve mientras se prepara. Entre las demás pistas no cambia.
- Una sesión detenida cuya posición quedó fuera del archivo, porque este cambió, se retoma desde 0:00, sea o no un podcast.

**Para US-027 y US-028 (interrupciones):** el punto ya se guarda en `ListeningPointCoordinator.onInterrupted`; la sesión completa, no.

**Para US-030 (restaurar la sesión):** el guardado periódico solo escribe el punto. La posición de la sesión puede ser más antigua.

**Para US-031 (tipo de contenido):** los puntos en memoria se actualizan solos cuando cambia el tipo de una pista. Si deja de ser podcast, su fila guardada queda sin usarse y habría que borrarla.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `ActivePlaybackDao.kt`, `PlaybackProgressDao.kt`, `SessionRepositoryImpl.kt` | Consulta de los puntos, borrado, y guardado que comprueba que la pista siga en la biblioteca |
| ~ | `core/data (pruebas)`: `PlaybackProgressDaoTest.kt` | Tres pruebas instrumentadas |
| + | `core/domain (main)`: `ListeningPoint.kt` | Validez del punto frente al archivo (RN-09, RN-13) |
| ~ | `core/domain (main)`: `SkipResolution.kt`, `PlaybackController.kt`, `SessionRepository.kt`, `PlayContextUseCase.kt` | Operaciones nuevas de los puertos y guardar antes de reemplazar la cola |
| + | `core/domain (pruebas)`: `ListeningPointTest.kt` | Pruebas de la política |
| ~ | `core/domain (pruebas)`: `FakePlaybackController.kt`, `FakeSessionRepository.kt`, `PlayContextUseCaseTest.kt` | Orden entre guardar y leer; *fakes* |
| + | `service/playback (main)`: `ListeningPointCoordinator.kt` | Guardado periódico, ante interrupciones y a petición |
| ~ | `service/playback (main)`: `LoadedEntry.kt`, `LoadedQueue.kt`, `Media3SkipEngine.kt`, `NowPlayingPublisher.kt`, `PersistingPlayer.kt`, `PlaybackCoordinators.kt`, `PlaybackService.kt`, `PositionTicker.kt`, `QueueProgress.kt`, `ServicePlaybackController.kt`, `SessionPersistenceCoordinator.kt`, `SkipBurst.kt`, `SkipEngine.kt`, `SonusPlayer.kt`, `TrackEnqueueCoordinator.kt`, `TrackSkipCoordinator.kt`, `TrackStopCoordinator.kt` | Llegada en el punto, borrado al terminar, comprobación del punto y conexión |
| + | `service/playback (pruebas)`: `ListeningPointCoordinatorTest.kt`, `TrackSkipCoordinatorPodcastTest.kt` | Pruebas nuevas |
| ~ | `service/playback (pruebas)`: `FakeActivePlaybackDao.kt`, `FakeSessionRepository.kt`, `FakeSkipEngine.kt`, `PlayerUnderTest.kt`, `PositionTickerTest.kt`, `SessionPersistenceCoordinatorTest.kt`, `TrackEnqueueCoordinatorTest.kt`, `TrackRemovalCoordinatorTest.kt`, `TrackRepeatCoordinatorTest.kt`, `TrackSeekCoordinatorTest.kt`, `TrackShuffleCoordinatorTest.kt`, `TrackStopCoordinatorTest.kt` | Reglas que cambian y *fakes* |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Decisiones de la historia |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Al retomar una sesión detenida, no se comprobaba que la posición cupiera en el archivo | `TrackSkipCoordinator.kt` | Aplicado, con prueba |
| `if` con `else` sin llaves (§3.1) | `TrackSkipCoordinator.kt` | Aplicado |
| Sin fases Arrange, Act y Assert (§5.1), y nombres sin "when" (§5.2) | `PlaybackProgressDaoTest.kt` | Aplicado. No se usan acentos graves: `minSdk 26` no admite espacios en los nombres |
| Un `Flow` verificado sin Turbine (§5.1) | `PlaybackProgressDaoTest.kt` | No aplicado: el proyecto no tiene esa dependencia |
| El nombre de la clase añade "Podcast" (§5.2) | `TrackSkipCoordinatorPodcastTest.kt` | No aplicado: separa los escenarios de una clase de pruebas que ya es larga, como `SkipResolutionRemovalTest` |
| Se descarta el resultado de guardar (§4.3) | `ServicePlaybackController.kt` | No aplicado: el único fallo posible es que no haya sesión, y entonces no hay nada que guardar |
| "Escenario" en un KDoc en inglés (§2.1) | `PlayContextUseCase.kt` | No aplicado: ya estaba |

**Revisar primero:** `TrackSkipCoordinator.updateEnd` y `goOnAt`, que deciden cuándo Media3 no avanza solo, y su conexión en `SonusPlayer`, sin pruebas automatizadas; `SessionRepositoryImpl.saveMarker`, por donde pasan ahora todos los guardados del punto; y los contratos modificados `TRG-PLAY-01` y `TRG-ENV-04`.
