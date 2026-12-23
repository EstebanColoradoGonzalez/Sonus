# Refinamiento Técnico — Historia #022: Reordenar la cola activa

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-021, `service/playback/…/TrackRemovalCoordinator.kt` y todo su recorrido (dominio, Room, motor, pantalla y pruebas).

No cambia el esquema de Room ni se agregan dependencias. El arrastre se construye con Compose.

## Decisiones de diseño

1. **La orden lleva la lista completa y la pista movida:** `ReorderQueue(orderedQueueItemIds, movedQueueItemId)`. Si se quita la movida de la lista pedida y de la vigente, las dos deben coincidir; si no, la cola cambió y se responde `ReorderMismatch` sin tocar nada (QA-24). La lista sola no basta: al intercambiar dos vecinas no se sabe cuál se movió, y con la pista actual oculta entre ellas el resultado es distinto (RN-11).
2. **La pista se coloca justo antes de la que queda debajo en la lista, o al final de la cola.** Así queda siempre después de una pista oculta en ese lugar (RN-11).
3. **Un solo modelo para los dos casos, `QueueMove`.** Con el aleatorio desactivado, el motor mueve la pista y las posiciones se corrigen con `relocate`. Con el aleatorio activo, solo cambia el orden de reproducción y `relocate` no cambia nada.
4. **Cada componente que guarda una posición la corrige**, como en US-021, incluida la de la pista actual: progreso, pistas que fallaron, protección del punto de escucha, sesión detenida, ráfaga en curso y búsqueda de posición.
5. **La ráfaga necesita saber que hubo un movimiento.** Hoy detecta los cambios comparando el orden, pero con el aleatorio desactivado ese orden es 0, 1, 2… antes y después de mover. Se añade un contador de cambios.
6. **Primero se consulta lo guardado y después se cambia todo sin esperas**, con el mismo `Mutex` que encolar y quitar.
7. **Los dos órdenes se guardan siempre juntos**, en una transacción y sin huecos. No se reutiliza `reorderPlayback`: deja huecos si una pista salió de la biblioteca y solo cubre un orden.
8. **Cola terminada (RN-06):** `SessionClosure` recuerda que se movió una pista después del final. Se olvida cuando suena una pista, se detiene la sesión o la cola termina otra vez.
9. **El arrastre vive en `QueueViewModel`:** qué pista, desde qué lista y en qué lugar va. Así se prueban sin pantalla la cancelación, un arrastre a la vez y soltar en el mismo lugar. La pantalla solo guarda los píxeles y traduce el dedo a un lugar con una función pura.
10. **Al soltar, la lista conserva el orden nuevo hasta que llega el guardado**, para que la pista no salte a su lugar anterior por un instante. Si se rechaza, vuelve la cola vigente.
11. **La lista pasa a tener claves por fila.** Hacen falta para que la fila arrastrada conserve el gesto y para que el lector de pantalla siga a la pista movida. Para que la lista no se desplace sola (US-021, Escenario 2), se fija su posición con `requestScrollToItem` en cada cambio de orden.

## Interpretaciones a confirmar

1. **Contrato:** `ReorderQueue` lleva un dato más que en `TRG-QUEUE-03`, `movedQueueItemId` (decisión 1).
2. **Error transitorio (QA-01, QA-02):** el motor pasa a la pista siguiente en cuanto recibe el fallo. "Se omite y suena P5" se cumple si se mueve antes de ese instante. Después, la actual ya es la que se está preparando, y mover no la cambia.
3. **Otras pistas eliminadas de la biblioteca**, no solo la actual, también conservan su lugar en el motor (RN-11). No se nota, porque se omiten.
4. **Si el aleatorio cambia entre soltar y aplicar,** el movimiento también se descarta sin aviso, como en QA-24.
5. **Desplazamiento en el borde:** más rápido cuanto más se acerca el dedo, hasta unos 1500 dp por segundo. Recorrer 500 pistas toma unos 25 segundos. Hay que ajustarlo en un dispositivo.
6. **Mover la pista que sigue en los últimos segundos de la actual** puede causar un microcorte, como al encolar y quitar. Hay que escucharlo en un dispositivo.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `QueueOrder`, `SkipEngine`, `Media3SkipEngine`, `LoadedQueue`, `SessionPersistenceCoordinator`, `SessionRepository`, `QueueDao` | Se reutilizan y amplían | Mover y guardar |
| `SkipBurst`, `TrackSkipCoordinator`, `QueueProgress`, `Playthrough`, `SessionClosure`, `ListeningPointProtection`, `TrackSeekCoordinator` | Se reutilizan y amplían | Posiciones y cola terminada |
| `resolveSkips`, `resolveResume`, `nextIndexAfterEnd`, `nextIndexAfterFailure` | Se reutilizan sin cambios | Ya siguen el orden que reciben |
| `QueueRequests`, `NowPlayingState.canContinueQueue` | Se reutilizan sin cambios | Respuesta a la orden y disponibilidad de "Siguiente" |
| `QueueScreen`, `QueueViewModel`, `QueueUiState`, `QueueUiEvent` | Se reutilizan y amplían | "≡", arrastre y acciones |
| `PlayerCommand.ReorderQueue`, `ReorderQueueUseCase`, `DomainError.ReorderMismatch` | Se crean | Nombres del contrato y del blueprint |
| `QueueMove` | Se crea | Equivalente a `QueueInsertion` y `QueueRemoval` |
| `TrackReorderCoordinator` | Se crea | Dueño de la orden, como los demás coordinadores |
| `QueueDrag`, `QueueDragState`, `QueueDragGeometry.kt`, `RowBounds`, `QueueListDrag.kt` | Se crean | Arrastre en curso, píxeles y cálculo del lugar. US-036 está en otro módulo y no podrá usarlos directamente |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos y símbolos en `strings.xml` | §2.1 | Todas |
| Sufijos por rol; un tipo público por archivo | §2.3, §2.4 | T1 a T7 |
| `:core:domain` sin Android; `:feature` solo usa casos de uso | §4.1 | T1, T2, T6 |
| Estado inmutable; eventos fuera del `UiState`; `when` exhaustivo; posiciones en una única transacción | §4.2 | T3, T6 |
| Errores como valores | §4.3 | T2, T4 |
| 3A, *builders* y *fakes*, sin Media3 en pruebas unitarias | §5 | T8 a T11 |

## Tareas

**Dominio**

- [x] T1: mover en el orden vigente o en los dos — `model/QueueMove.kt`, `model/QueueOrder.kt`
- [x] T2: orden, error, puertos y caso de uso — `command/PlayerCommand.kt`, `error/DomainError.kt`, `port/PlaybackController.kt`, `port/SessionRepository.kt`, `usecase/ReorderQueueUseCase.kt`

**Datos**

- [x] T3: guardar los dos órdenes en una transacción — `QueueDao.kt`, `SessionRepositoryImpl.kt`

**Motor (`:service:playback`)**

- [x] T4: mover en el motor, corregir posiciones y continuar una cola terminada — `SkipEngine.kt`, `Media3SkipEngine.kt`, `LoadedQueue.kt`, `QueueProgress.kt`, `Playthrough.kt`, `ListeningPointProtection.kt`, `SessionClosure.kt`, `SkipBurst.kt`, `TrackSkipCoordinator.kt`, `TrackSeekCoordinator.kt`
- [x] T5: dueño de la orden, guardado y conexión — `TrackReorderCoordinator.kt`, `SessionPersistenceCoordinator.kt`, `PlaybackCoordinators.kt`, `SonusPlayer.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`

**Pantalla (`:feature:player`)**

- [x] T6: arrastre, movimiento por acciones y aviso al lector de pantalla — `QueueDrag.kt`, `QueueViewModel.kt`, `QueueUiState.kt`, `QueueUiEvent.kt`
- [x] T7: "≡", fila elevada, desplazamiento en los bordes, claves por fila, "Subir" y "Bajar" — `QueueScreen.kt`, `QueueListDrag.kt`, `QueueDragState.kt`, `QueueDragGeometry.kt`, `RowBounds.kt`, `strings.xml`

**Pruebas**

- [x] T8: dominio — `QueueOrderTest`, `ReorderQueueUseCaseTest` (cubre: QA-01, QA-02, QA-05, QA-07, QA-21)
- [x] T9: motor, con los coordinadores reales — `TrackReorderCoordinatorTest` (cubre: QA-01 a QA-08, QA-14 a QA-19, QA-21, QA-24, QA-25)
- [x] T10: pantalla — `QueueViewModelTest`, `QueueDragGeometryTest` (cubre: QA-09 a QA-13, QA-19, QA-20, QA-23, QA-24)
- [x] T11: Room, instrumentadas: se compilan, no se ejecutan sin dispositivo — `QueueDaoTest` (cubre: QA-14)

**Documentos**

- [x] T12: las diez diferencias que enumera `historia.md`, `movedQueueItemId` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02: continuidad del audio y 500 ms | Alta | Requiere audio y pantalla reales. Se prueba que el motor no se mueve, no se pausa y sigue el orden nuevo |
| QA-09: desplazamiento en los bordes y fluidez con 500 pistas | Alta | El proyecto no tiene pruebas de interfaz. Se prueba el cálculo del lugar y de la velocidad |
| QA-11: levantar el dedo tras cancelar | Alta | Se prueba en el `ViewModel`, no con el gesto real |
| QA-14: cierre forzado | Alta | Se prueba el guardado inmediato, no el proceso |
| QA-12: salir, girar y segundo plano | Media | Requiere un dispositivo. Se prueba que cancelar no cambia la cola |
| QA-13: lector de pantalla | Media | Requiere un dispositivo. Se prueban el movimiento y los datos del anuncio |
| QA-22: sin datos de comportamiento | Media | Se cubre por revisión: no hay columnas ni tablas nuevas |
| QA-23: gesto, elevación y ausencia de "≡" | Media | Requiere pantalla. Se prueban los datos que recibe |

La conexión con Media3 (`Media3SkipEngine`, `SonusPlayer`, `PlaybackService`) tampoco tiene pruebas automatizadas, igual que en US-021.
