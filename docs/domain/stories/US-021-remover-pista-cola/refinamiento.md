# Refinamiento Técnico — Historia #021: Remover una pista de la cola activa

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-020, `service/playback/…/TrackEnqueueCoordinator.kt` y todo su recorrido (dominio, Room, motor, pantalla y pruebas).

No cambia el esquema de Room ni se agregan dependencias.

## Decisiones de diseño

1. **Se quita por la identidad del lugar (`queueItemId`), no por su posición.** Una orden repetida o sobre un lugar que ya salió no encuentra nada y no tiene efecto (RN-02, RN-10). Lo mismo si la cola guardada ya es otra y la del motor aún no se ha cargado.
2. **Primero se consulta lo guardado y después se cambia todo en un solo paso, sin esperas.** Así, la pista actual y el estado son los del momento en que se quita. Las órdenes de encolar, quitar y cargar una cola comparten un turno: el `Mutex` de `TrackEnqueueCoordinator` pasa a recibirse por constructor.
3. **Cada componente que guarda una posición la corrige** con `QueueRemoval.relocate`, que devuelve `null` si era la quitada: progreso, protección del punto de escucha, sesión detenida, ráfaga en curso y búsqueda de posición. A diferencia de encolar, aquí también cambian las que señalan la pista actual.
4. **El destino lo decide el dominio** (`resolveSuccessor`): la siguiente que la biblioteca da por reproducible, la primera de la cola con "Toda la cola", o cola terminada en la más cercana hacia atrás (RN-05, RN-07).
5. **Con la sesión abierta, la pista que sigue entra como una ráfaga sin toques.** Se reutiliza `SkipBurst`: comprueba en silencio, omite las dañadas y al final suena o queda en pausa. Los toques que lleguen mientras tanto se cuentan desde esa pista. Con la sesión detenida o terminada no se comprueba nada; lo hace "Reproducir", como en US-017.
6. **El punto de escucha y el puntero se guardan en la misma transacción que la baja.** El orden de los dos órdenes se recompacta a partir de lo guardado.
7. **"Siguiente" con la cola terminada:** `SessionClosure` recuerda qué lugares se encolaron después del final, no solo que hubo alguno. Al quitarlos todos, el botón vuelve a depender del modo de repetición (Escenario 9).
8. **Cerrar la sesión** es nuevo: se vacía el motor y se publica `IDLE`. Con la pista actual eliminada de la biblioteca (RN-11), el cierre se aplaza hasta que termine o se salga de ella. Para que no se repita ni un instante con "Una pista" o "Toda la cola", se usa `pauseAtEndOfMediaItems` de Media3.
9. **La pista destacada sale del estado en vivo** (`NowPlayingState.currentQueueItemId`), no del puntero guardado: es la misma que muestra la reproducción completa, también durante una ráfaga.
10. **La lista no usa claves por fila.** Con ellas, Compose sigue a la primera fila visible cuando cambia el orden, y la lista se desplazaría sola (Escenario 2).
11. **Los 300 ms de la RN-10 se cuentan desde el toque**, en el `ViewModel`. Si la baja tardara más, un segundo toque sobre la misma fila tampoco tendría efecto, por la decisión 1.

## Interpretaciones a confirmar

1. **Pausar durante una ráfaga y quitar la actual:** la nueva queda en pausa. La RN-09 dice "como si sonara", pero esa pausa es posterior a los toques y es lo último que pidió el Oyente.
2. **Pantalla "Cola" sin sesión** (Android cerró el proceso y la restauró): muestra "La cola está vacía", aunque quede una cola guardada, en línea con el Escenario 12.
3. **La biblioteca elimina todas las pistas de la cola con un escaneo, sin que el Oyente quite ninguna:** se mantiene el comportamiento actual. La RN-11 solo habla de quitarlas.
4. **Cola terminada al quitar la última (RN-07):** la pista señalada es la más cercana que la biblioteca da por reproducible. No se comprueba el archivo; si está dañado, "Anterior" busca otra, como hoy (US-019).
5. **Quitar la pista que sigue en los últimos segundos de la actual** puede causar un microcorte, igual que al encolar. Hay que escucharlo en un dispositivo.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `QueueOrder`, `SkipResolution.kt`, `SkipOrigin` | Se reutilizan y amplían | Baja en el orden y destino |
| `SkipBurst`, `TrackSkipCoordinator`, `QueueProgress`, `SessionClosure`, `ListeningPointProtection`, `TrackSeekCoordinator`, `TrackStopCoordinator`, `TrackEnqueueCoordinator` | Se reutilizan y amplían | Posiciones, entrada de la siguiente y cierre |
| `SkipEngine`, `Media3SkipEngine`, `LoadedQueue`, `SessionPersistenceCoordinator`, `SessionRepository`, `QueueDao`, `ActivePlaybackDao` | Se reutilizan y amplían | Quitar, vaciar, guardar y observar |
| `EnqueueRequests` | Se renombra a `QueueRequests` | Sirve igual para responder a "quitar" |
| `hasSession()` (`:feature:player`) | Se reutiliza | Cuándo aparece el botón "Cola" |
| `QueueRemoval`, `QueueTrackView` | Se crean | Baja en los dos órdenes; fila de la cola |
| `PlayerCommand.RemoveFromQueue`, `RemoveFromQueueUseCase`, `ObserveQueueUseCase` | Se crean | Nombres del contrato (`TRG-QUEUE-02`); consulta nueva |
| `TrackRemovalCoordinator` | Se crea | Dueño de la orden, como los demás coordinadores |
| `QueueScreen`, `QueueViewModel`, `QueueUiState`, `QueueUiEvent` (`:feature:player`) | Se crean | Pantalla nueva |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml` | §2.1 | Todas |
| Sufijos por rol; un tipo público por archivo | §2.3, §2.4 | T1 a T8 |
| `:core:domain` sin Android; `:feature` solo usa casos de uso | §4.1 | T1, T2, T7 |
| Eventos fuera del `UiState`; `when` exhaustivo; posiciones en una única transacción | §4.2 | T3, T7 |
| Errores como valores | §4.3 | T2, T5 |
| 3A, *builders* y *fakes*, sin Media3 en pruebas unitarias | §5 | T9 a T12 |

## Tareas

**Dominio**

- [x] T1: baja en los dos órdenes, destino al quitar la actual y entrada de la siguiente — `model/QueueRemoval.kt`, `QueueOrder.kt`, `SkipOrigin.kt`, `SkipResolution.kt`
- [x] T2: orden, consulta y estado — `command/PlayerCommand.kt`, `model/QueueTrackView.kt`, `NowPlayingState.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt`, `usecase/RemoveFromQueueUseCase.kt`, `usecase/ObserveQueueUseCase.kt`

**Datos**

- [x] T3: baja con recompactación, puntero y punto de escucha en una transacción; cola en orden de reproducción con título y artista — `QueueDao.kt`, `ActivePlaybackDao.kt`, `SessionRepositoryImpl.kt`

**Motor (`:service:playback`)**

- [x] T4: quitar y vaciar en el motor; corregir posiciones — `SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `QueueProgress.kt`, `ListeningPointProtection.kt`, `SessionClosure.kt`, `TrackSeekCoordinator.kt`, `SkipBurst.kt`
- [x] T5: dueño de la orden, entrada de la siguiente y cierre de la sesión — `TrackRemovalCoordinator.kt`, `TrackSkipCoordinator.kt`, `TrackStopCoordinator.kt`, `TrackEnqueueCoordinator.kt`, `SessionPersistenceCoordinator.kt`
- [x] T6: conexión y respuesta — `QueueRequests.kt`, `ServicePlaybackController.kt`, `PlaybackService.kt`, `SonusPlayer.kt`, `PlaybackCoordinators.kt`, `NowPlayingPublisher.kt`

**Pantallas**

- [x] T7: pantalla "Cola" — `:feature:player`, `QueueScreen.kt`, `QueueViewModel.kt`, `QueueUiState.kt`, `QueueUiEvent.kt`, `strings.xml`
- [x] T8: botón "Cola" y navegación — `FullPlayerScreen.kt`, `:app` `SonusNavHost.kt`

**Pruebas**

- [x] T9: dominio — `QueueOrderTest`, `SkipResolutionRemovalTest`, casos de uso (cubre: QA-03 a QA-06, QA-08, QA-09, QA-11, QA-15)
- [x] T10: motor — `TrackRemovalCoordinatorTest`, `QueueRequestsTest`, con los coordinadores reales (cubre: QA-03 a QA-11, QA-13 a QA-18)
- [x] T11: pantallas — `QueueViewModelTest`, `SessionAvailabilityTest` (cubre: QA-01, QA-02, QA-10, QA-12, QA-17, QA-20)
- [x] T12: Room, instrumentadas: se compilan, no se ejecutan sin dispositivo — `QueueDaoTest` (cubre: QA-02, QA-13)

**Documentos**

- [x] T13: las cinco diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02: tiempos, desplazamiento y pista actual visible al abrir | Alta | El proyecto no tiene pruebas de interfaz. Se prueban los datos que recibe la pantalla |
| QA-03, QA-05: continuidad del audio, 500 ms y 1 segundo | Alta | Requiere audio y pantalla reales. Se prueba que el motor no se mueve o a qué pista pasa |
| QA-10: retirada de los controles del sistema | Alta | Requiere un dispositivo. Se prueba que el motor queda vacío y la sesión, cerrada |
| QA-13: cierre forzado | Alta | Se prueba el guardado inmediato, no el proceso |
| QA-19: sin datos de comportamiento | Media | Se cubre por revisión: no hay columnas ni tablas nuevas |
| QA-20: lector de pantalla | Media | Requiere un dispositivo |

La conexión con Media3 (`Media3SkipEngine`, `SonusPlayer`, `PlaybackService`) tampoco tiene pruebas automatizadas, igual que en US-020.
