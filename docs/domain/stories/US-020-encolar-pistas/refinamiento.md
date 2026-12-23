# Refinamiento Técnico — Historia #020: Encolar pistas

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-019, `service/playback/…/TrackShuffleCoordinator.kt` y todo su recorrido (dominio, Room, motor, pantalla y pruebas).

No cambia el esquema de Room ni se agregan dependencias.

## Decisiones de diseño

1. **Se conserva la decisión de US-019: el motor tiene la cola en su orden original.** Insertar desplaza las posiciones siguientes, así que cada componente que guarda una posición la corrige en el mismo paso: última pista que sonó, fallos y ráfaga en curso. Al implementar se vio que las demás (sesión detenida, protección del punto de escucha y búsqueda de posición) no hay que tocarlas: señalan la pista actual, y siempre se inserta después de ella. Se descartó añadir siempre al final del motor y simular el orden con el aleatorio de Media3: los controles del sistema verían un aleatorio que no está activo.
2. **El lugar en los dos órdenes es una regla pura del dominio** (`QueueOrder.inserting`). Recibe el orden vigente, la pista actual y la opción.
3. **Primero el motor, después el guardado.** La inserción en el motor ocurre en un solo paso, sin esperas, y así la pista actual es la que se ve al elegir. El guardado sigue en la fila de escrituras que ya existe.
4. **Las escrituras pendientes identifican la pista antes de esperar su turno.** Hoy la buscan por posición al llegarles el turno; con inserciones de por medio, guardarían otra pista.
5. **La orden devuelve un resultado.** Hoy las órdenes viajan al servicio sin respuesta. Encolar usa el mismo camino, para respetar el orden de llegada, y el servicio responde por un registro en memoria (`EnqueueRequests`). Sin sesión, el servicio arranca, responde y se cierra.
6. **Encolar justo después de reproducir otro contenido (RN-09)** espera en dos puntos: en `LibraryViewModel`, a que se guarde la cola nueva; en el servicio, a que se cargue en el motor.
7. **Cola terminada (RN-06):** `SessionClosure` recuerda que se encoló algo hasta que vuelva a sonar una pista. `NowPlayingState` publica si hay algo que continuar, y la pantalla habilita "Siguiente". Para deshabilitarlo si la pista se elimina de la biblioteca (`QA-08`), el servicio observa la cola guardada.
8. **El guardado reescribe los dos órdenes sin huecos** en una transacción, aunque antes se hayan eliminado pistas de la biblioteca. Si la cola guardada ya es otra, no escribe.

## Interpretaciones a confirmar

1. **Una pista por orden.** El contrato admite una lista (`trackIds`); la historia solo encola de a una. Se implementa `trackId` y se ajusta el contrato.
2. **Error nuevo `ERR_NO_ACTIVE_SESSION`** para el aviso "Reproduce algo primero…". El contrato no tiene uno equivalente. Para la pista que ya no existe se usa `ERR_ENTITY_NOT_FOUND`.
3. **Pista dañada con la cola terminada:** si "Siguiente" no encuentra nada que suene, el botón vuelve a quedar deshabilitado, salvo con "Toda la cola". Se podrá usar otra vez al encolar otra pista.
4. **La pista se elimina en los milisegundos entre comprobarla y guardarla:** aparece el aviso de añadida y la pista se omite al llegar a ella, como si se hubiera eliminado después de encolarla.
5. **Encolar en los últimos segundos de una pista** puede causar un microcorte, igual que en US-018 y US-019: Media3 ya tiene cargado lo que sigue y debe descartarlo. Hay que escucharlo en un dispositivo.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `QueueOrder`, `resolveSkips` | Se reutilizan y amplían | Inserción y RN-06 |
| `TrackSkipCoordinator`, `SkipBurst`, `QueueProgress`, `SessionClosure` | Se reutilizan y amplían | Corregir posiciones al insertar |
| `SkipEngine`, `Media3SkipEngine`, `LoadedQueue`, `SessionPersistenceCoordinator`, `SessionRepository`, `QueueDao` | Se reutilizan y amplían | Insertar y guardar |
| `OperationResult`, `DomainError.EntityNotFound` | Se reutilizan | Resultado de la orden |
| `DropdownMenu`, como en `SortSelector` | Se reutiliza | Menú de la pista |
| Avisos de `LibraryScreen` | Se reutilizan | Solo cambia que el último reemplaza al anterior |
| `PlayerCommand.Enqueue`, `EnqueueMode`, `EnqueueUseCase` | Se crean | Orden nueva, con los nombres del contrato |
| `TrackEnqueueCoordinator` | Se crea | Dueño de la orden, como los demás coordinadores |
| `EnqueueRequests` | Se crea | Respuesta del servicio; no hay equivalente |
| `QueueUseCases` (`:feature:library`) | Se crea | Agrupa casos de uso: el `ViewModel` llegaría al límite de parámetros de detekt. Mismo patrón que `TransportUseCases` |
| `TrackOptionsMenu.kt`, `ic_more_vert.xml` | Se crean | Botón "⋮" y su menú |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml` | §2.1 | Todas |
| Sufijos por rol; un tipo público por archivo | §2.3, §2.4 | T1 a T8 |
| `:core:domain` sin Android; `:feature` solo usa casos de uso | §4.1 | T1, T2, T8 |
| Eventos fuera del `UiState`; `when` exhaustivo; posiciones en una única transacción | §4.2 | T3, T8 |
| Errores como valores | §4.3 | T2, T6 |
| 3A, *builders* y *fakes*, sin Media3 en pruebas unitarias | §5 | T9 a T12 |

## Tareas

**Dominio**

- [x] T1: inserción en el orden y continuación de la cola terminada — `model/QueueOrder.kt`, `QueueInsertion.kt`, `EnqueueMode.kt`, `SkipOrigin.kt`, `SkipResolution.kt`, `NowPlayingState.kt`
- [x] T2: orden y resultado — `command/PlayerCommand.kt`, `error/DomainError.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt`, `usecase/EnqueueUseCase.kt`

**Datos**

- [x] T3: insertar y reescribir los dos órdenes en una transacción; observar la cola — `QueueDao.kt`, `ActivePlaybackDao.kt`, `SessionRepositoryImpl.kt`

**Motor (`:service:playback`)**

- [x] T4: insertar sin mover la reproducción — `SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `SessionPersistenceCoordinator.kt`, `TrackEnqueueCoordinator.kt`
- [x] T5: corregir posiciones y RN-06 — `QueueProgress.kt`, `SessionClosure.kt`, `SkipBurst.kt`, `TrackSkipCoordinator.kt`
- [x] T6: conexión y respuesta — `EnqueueRequests.kt`, `ServicePlaybackController.kt`, `PlaybackService.kt`, `SonusPlayer.kt`, `PlaybackCoordinators.kt`, `NowPlayingPublisher.kt`

**Pantallas**

- [x] T7: "Siguiente" con la cola terminada — `:feature:player`, `SkipControls.kt`, `FullPlayerScreen.kt`
- [x] T8: menú "⋮" y avisos — `:feature:library`, `TrackOptionsMenu.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryViewModel.kt`, `LibraryCommand.kt`, `LibraryUiEvent.kt`, `QueueUseCases.kt`, `strings.xml`, `ic_more_vert.xml`

**Pruebas**

- [x] T9: dominio — `QueueOrderTest`, `SkipResolutionEnqueueTest`, `EnqueueUseCaseTest` (cubre: QA-01, QA-02, QA-04, QA-07, QA-08)
- [x] T10: motor — `TrackEnqueueCoordinatorTest`, `EnqueueRequestsTest`, con los coordinadores reales (cubre: QA-01, QA-02, QA-04 a QA-09, QA-11 a QA-19)
- [x] T11: pantallas — `LibraryViewModelTest`, `SkipControlsTest` (cubre: QA-03, QA-07, QA-09, QA-11)
- [x] T12: Room, instrumentadas: se compilan, no se ejecutan sin dispositivo — `QueueDaoTest` (cubre: QA-11, QA-14, QA-17)

**Documentos**

- [x] T13: las cinco diferencias que enumera `historia.md`, el error nuevo y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: continuidad del audio y aviso en menos de 500 ms | Alta | Requiere audio y pantalla reales. Se prueba que el motor no se mueve |
| QA-03, QA-10, QA-21 y QA-22: menú, filas y lector de pantalla | Alta (QA-22, Media) | El proyecto no tiene pruebas de interfaz. Se prueban las órdenes y los avisos del `ViewModel` |
| QA-06 y QA-23: auriculares, notificación y pantalla de bloqueo | Alta | Requieren un dispositivo. Se prueba el punto común al que llegan |
| QA-09: cierre forzado y aplicación quitada de recientes | Alta | Se prueba la respuesta sin cola cargada y con ella, no el proceso |
| QA-14: cierre forzado | Alta | Se prueba el guardado inmediato |
| QA-20: sin datos de comportamiento | Media | Se cubre por revisión: no hay columnas ni tablas nuevas |

La conexión con Media3 (`Media3SkipEngine`, `SonusPlayer`, `PlaybackService`) tampoco tiene pruebas automatizadas, igual que en US-019. Es lo primero que conviene probar en un dispositivo.
