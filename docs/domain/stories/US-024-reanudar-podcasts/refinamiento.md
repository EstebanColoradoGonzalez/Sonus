# Refinamiento Técnico — Historia #024: Reanudar podcasts desde su marcador de progreso

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-021, `service/playback/…/TrackRemovalCoordinator.kt`: su entrada en silencio de la pista que sigue es la que se reutiliza aquí. US-017 (`TrackStopCoordinator.kt`) para las reglas de cuándo se guarda el punto.

No cambia el esquema de Room, no hay pantallas nuevas ni se agregan dependencias.

## Decisiones de diseño

1. **Llegada automática sin oír el comienzo (Escenario 3, RN-12).** Media3 pasa solo a la pista siguiente y la empieza en 0:00. Cuando la que sigue es un podcast con punto, se le pide que se detenga al final de la actual (`endsWithCurrent`, ya usado en US-021). La siguiente se prepara en silencio y suena desde su punto. En los demás casos Media3 sigue avanzando solo, sin pausa.
2. **Qué pistas tienen punto se conoce de antemano.** `LoadedQueue` observa los puntos guardados, y con cada evento del motor o cambio de un punto se recalcula si debe detenerse. Esa copia en memoria solo decide el camino; la posición se lee siempre de la base de datos, después de los guardados pendientes.
3. **La entrada usa `SkipBurst` sin toques, como en US-021.** Comprueba en silencio, omite las dañadas y admite toques o cambios de la cola mientras tanto. El servicio sigue en primer plano, porque el motor no queda en pausa. Tras un fallo se conserva la lista de pistas que ya fallaron: sin ella, dos podcasts dañados con "Toda la cola" se alternarían sin fin (US-018 RN-05).
4. **Terminar borra el punto por la identidad de la pista,** no por su lugar en la cola. Pasa por el mismo turno de escritura que los guardados, así que uno pedido antes no puede reaparecer después (RN-07).
5. **Cambiar de cola guarda antes de leer (RN-04).** `PlayContextUseCase` comprueba primero que haya algo reproducible, pide al motor guardar el punto y espera, y solo entonces lee el punto inicial y reemplaza la cola. Si no hay sesión, no se arranca el servicio.
6. **`ListeningPointCoordinator` reúne lo nuevo:** guardado cada 10 s, ante interrupciones y a petición. El plazo se reinicia con cada reproducción (`playthroughId`) y cada vez que vuelve a sonar.
7. **Interrupciones:** pérdida definitiva del foco y auriculares (`onPlayWhenReadyChanged`), y pérdida transitoria, como una llamada (`onPlaybackSuppressionReasonChanged`). No quitan la protección del Escenario 9.
8. **La validez del punto se comprueba con el archivo ya preparado (RN-09, RN-13).** La duración del catálogo puede estar desactualizada. Hasta comprobarlo, el motor no puede pasar solo a la siguiente; si el punto no sirve, la pista empieza en 0:00.
9. **Guardar comprueba que la pista siga en la biblioteca dentro de la misma transacción (RN-10).** Con un guardado cada 10 s, un borrado simultáneo podría incumplir la clave foránea y cerrar la aplicación.

## Interpretaciones a confirmar

1. **Atenuar no es callar:** si una notificación solo baja el volumen, no se guarda en ese momento; sigue el guardado periódico.
2. **Punto fuera de rango:** el podcast empieza en 0:00, pero el punto antiguo no se borra; lo reemplaza el siguiente guardado. Mientras se prepara, la pantalla puede mostrar un instante la posición antigua.
3. **Detenido en el final exacto y "Reproducir":** el punto se borra al pulsar, aunque enseguida se detenga otra vez.
4. **"Anterior" mientras un podcast entra solo:** cuenta como si ya sonara en su punto, así que lo reinicia en 0:00 y protege el punto.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `SkipBurst`, `resolveEntry`, `endsWithCurrent` | Se reutilizan; `SkipBurst` se amplía con las pistas ya fallidas | Entrada en silencio |
| `ListeningPointProtection`, `currentCut` | Se reutilizan | Reglas de cuándo se guarda (RN-03, Escenario 9) |
| `SessionPersistenceCoordinator`, `LoadedQueue`, `QueueProgress`, `TrackSkipCoordinator`, `TrackStopCoordinator`, `TrackEnqueueCoordinator` | Se amplían | Borrado, puntos en memoria y llegada automática |
| `SkipEngine`, `Media3SkipEngine` | Se amplían con `play()` | Media3 queda en pausa al detenerse al final de una pista |
| `PositionTicker` | Se amplía con el intervalo | Sirve igual para los 10 s |
| `QueueRequests` | Se reutiliza | Esperar a que el motor guarde |
| `ResumeMarker` | Se reutiliza | Punto por pista, también como resultado de la consulta |
| `ListeningPointCoordinator` | Se crea | Dueño de los guardados nuevos |
| `isUsableStart` (`model/ListeningPoint.kt`) | Se crea | Política pura de RN-09 y RN-13 |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; nombres por rol; un tipo público por archivo | §2.1, §2.3, §2.4 | Todas |
| `:core:domain` sin Android; el motor escribe a través del puerto | §4.1 | T1 a T3 |
| Escrituras relacionadas en una transacción; `when` exhaustivo; sin datos de comportamiento | §4.2 | T2 a T5 |
| 3A, *fakes* sin reglas y tiempo virtual | §5 | T7 a T9 |

## Tareas

**Dominio y datos**

- [x] T1: validez del punto, y guardar antes de reemplazar la cola — `model/ListeningPoint.kt`, `model/SkipResolution.kt` (KDoc), `port/PlaybackController.kt`, `usecase/PlayContextUseCase.kt`
- [x] T2: guardar solo el punto y borrarlo — `port/SessionRepository.kt`, `SessionRepositoryImpl.kt`, `PlaybackProgressDao.kt`
- [x] T3: observar los puntos de los podcasts — `ActivePlaybackDao.kt`, `LoadedQueue.kt`, `LoadedEntry.kt`

**Motor (`:service:playback`)**

- [x] T4: llegada automática en el punto, borrado al terminar y comprobación del punto con el archivo — `TrackSkipCoordinator.kt`, `SkipBurst.kt`, `QueueProgress.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt`, `SessionPersistenceCoordinator.kt`, `TrackStopCoordinator.kt`, `TrackEnqueueCoordinator.kt`
- [x] T5: guardado periódico, ante interrupciones y a petición; archivos que no permiten saltar — `ListeningPointCoordinator.kt`, `PositionTicker.kt`, `PersistingPlayer.kt`
- [x] T6: conexión — `SonusPlayer.kt`, `PlaybackCoordinators.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`

**Pruebas**

- [x] T7: dominio — `ListeningPointTest`, `PlayContextUseCaseTest` y *fakes* (cubre: QA-01, QA-02, QA-12, QA-14, QA-18, QA-22)
- [x] T8: motor, con los coordinadores reales — `ListeningPointCoordinatorTest`, `TrackSkipCoordinatorPodcastTest`, `SessionPersistenceCoordinatorTest`, `PositionTickerTest` (cubre: QA-01 a QA-11, QA-13 a QA-19, QA-21, QA-22)
- [x] T9: corregir las pruebas de US-016 a US-021 que fijan lo que esta historia cambia: el podcast que entra solo empezaba en 0:00 y el que terminaba conservaba su punto — `TrackSeekCoordinatorTest`, `TrackStopCoordinatorTest`, `TrackRepeatCoordinatorTest`, `TrackShuffleCoordinatorTest`, `TrackEnqueueCoordinatorTest`, `TrackRemovalCoordinatorTest`
- [x] T10: Room, instrumentadas: se compilan, no se ejecutan sin dispositivo — `PlaybackProgressDaoTest` (cubre: QA-19, QA-20)

**Documentos**

- [x] T11: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-04, QA-21: que no se oiga el comienzo, música sin pausa y menos de 1 segundo | Alta | Requiere audio real. Se prueba cuándo se detiene el motor y desde qué posición suena |
| QA-09: cierre forzado | Alta | Se prueba el guardado cada 10 s, no el proceso |
| QA-10: llamada, otra aplicación y auriculares | Alta | Requiere un dispositivo. Se prueba qué se guarda al recibir el aviso, no que Media3 lo envíe |
| QA-20: sin datos de comportamiento | Media | Se cubre además por revisión: no hay columnas ni tablas nuevas |

La conexión con Media3 (`Media3SkipEngine`, `SonusPlayer`, `PlaybackService`) sigue sin pruebas automatizadas, como en US-021. Además, ninguna prueba manual es posible hasta US-031 sin preparar datos con el tipo podcast.
