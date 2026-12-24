# Refinamiento Técnico — Historia #036: Reordenar las pistas de una playlist

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Funciones análogas:** US-022 para el arrastre (`feature/player/…/QueueViewModel.kt`, `QueueListDrag.kt`), y US-035 para el recorrido de la orden (`PlaylistCommand.RemoveTrack` → `RemoveTrackFromPlaylistUseCase` → `PlaylistRepositoryImpl` → `PlaylistDao`).

No cambia el esquema de la base. No se agregan dependencias externas ni permisos. Se crea un módulo Gradle, `:core:ui`.

## Decisiones de diseño

1. **El arrastre pasa a un módulo común, `:core:ui`,** que usan `:feature:player` y `:feature:library`. Duplicarlo dejaría dos copias de unas 250 líneas de gestos y píxeles, que habría que corregir a la vez. La cola conserva su comportamiento: solo cambian los nombres y el lugar de las clases. `:core:ui` solo depende de Compose.
2. **La orden lleva la lista que se ve y la pista movida:** `PlaylistCommand.Reorder(playlistId, orderedTrackIds, movedTrackId)`. Si se quita la movida de la lista pedida y de la vigente, las dos deben coincidir; si no, `ReorderMismatch` y no se escribe nada (Escenario 8).
3. **La pista se coloca justo antes de la que queda debajo en la lista, o al final de la playlist.** Así queda después de las no encontradas que haya en ese lugar (RN-07). Es la regla de la cola, y vive en el dominio (`PlaylistOrder`), donde se prueba sin base de datos.
4. **Leer el orden, comprobarlo, escribir las posiciones y cambiar la fecha van en una transacción.** Todas las posiciones pasan primero a negativas, como en `QueueDao`, porque son únicas. Quedan desde 0 y sin huecos. Si el orden no cambia, no se escribe nada.
5. **`ReorderPlaylistViewModel` propio,** como añadir y quitar: `LibraryViewModel` está en el límite de detekt. Guarda el movimiento en curso, y la pantalla le comunica la lista reordenable que se ve, o que no hay ninguna. Con eso cancela el arrastre si cambian las pistas, se busca o se sale de la playlist. Un movimiento ya soltado sigue guardándose.
6. **La lista muestra el orden nuevo desde que se suelta hasta que llega el guardado,** con un límite de 500 ms, como en la cola. Si falla, vuelve al anterior. Las filas se toman siempre de la lista vigente, así que muestran los datos nuevos (QA-09).
7. **`LibraryContent.PlaylistTracks` indica si es el resultado de una búsqueda.** Al borrar el texto, "≡" espera a que llegue la lista completa (RN-06).
8. **Mientras se arrastra o se guarda, los demás controles de las filas ignoran los toques sin cambiar de aspecto** (RN-05). Deshabilitarlos los haría parpadear en cada movimiento.
9. **La posición de la lista solo se fija cuando cambia el orden, no cuando entran o salen pistas.** Quitar una pista sigue como en US-035. En la cola se fija en los dos casos, como hoy.
10. **El anuncio del lector de pantalla es un evento propio** que no pasa por el aviso ni abre el reproductor.

## Interpretaciones a confirmar

1. **Módulo nuevo `:core:ui`.** `coding-standards.md` §4.1 tiene una lista cerrada de dependencias, y hoy un `:feature` solo puede usar `:core:domain`. Hay que añadir `:core:ui` a esa sección, al blueprint, a `README.md` y a `CLAUDE.md`. La alternativa es duplicar el arrastre en `:feature:library`, sin tocar la cola ni los estándares.
2. **El código de la cola (US-022) cambia de lugar.** Lo cubren sus pruebas, y se vuelve a recorrer en el emulador.
3. **RN-05 se aplica a las filas de la playlist.** Mientras se guarda, "Volver", las pestañas, el buscador y "Reproducir en aleatorio" siguen activos.
4. **Si el anuncio "Movida al lugar N de M" llega cuando el Oyente ya salió de la biblioteca,** se dice al volver, como los demás avisos.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `inTransaction`, `PlaylistDao.updateDate`, `PlaylistTrackCrossRef` | Se reutilizan | Misma transacción y mismo fallo tipado que al quitar |
| `DomainError.ReorderMismatch` | Se reutiliza | Creado en US-022 |
| `QueueDrag`, `QueueDragState`, `QueueDragGeometry.kt`, `RowBounds`, `QueueListDrag.kt`, `DragHandle` y `moveActions` | Se mueven a `:core:ui`, sin mencionar la cola | Los usan dos `:feature` |
| `PlaylistCommand`, `PlaylistRepository`, `PlaylistDao`, `PlaylistRepositoryImpl` | Se amplían | Orden de reordenar |
| `LibraryUiState`, `LibraryContent.PlaylistTracks`, `LibraryUiEvent`, `LibraryEventsEffect`, `TrackRow`, `TrackOptionsMenu` | Se amplían | "≡", bloqueo de la fila, aviso y anuncio |
| `PlaylistOrder`, `ReorderPlaylistUseCase`, `ReorderPlaylistViewModel`, `PlaylistDragState`, `PlaylistTrackList` | Se crean | Regla, orden, movimiento en curso y lista de la playlist |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos y símbolos en `strings.xml` | §2.1 | T1 a T6 |
| Sufijos por rol; un tipo público por archivo; módulos con prefijo | §2.3, §2.4 | T1 a T6 |
| Dependencias entre módulos; el `ViewModel` solo usa casos de uso | §4.1 | T1, T5 |
| Estado inmutable; eventos por `Channel`; `when` exhaustivo; posiciones en una única transacción | §4.2 | T4, T5, T6 |
| Errores como valores, capturados solo en datos | §4.3 | T3, T4 |
| 3A, *builders*, *fakes*; Room en `androidTest` | §5 | T7 a T10 |

## Tareas

**Código**

- [x] T1: módulo con el arrastre, el control "≡", las acciones "Subir" y "Bajar" y sus textos — `settings.gradle.kts`, `core/ui/build.gradle.kts`, `core/ui/…`
- [x] T2: la cola usa el módulo, sin cambiar lo que hace — `QueueScreen.kt`, `QueueViewModel.kt`, `strings.xml` y `build.gradle.kts` de `:feature:player`; se borran las clases movidas
- [x] T3: regla del orden, orden, puerto y caso de uso — `PlaylistOrder.kt`, `PlaylistCommand.kt`, `PlaylistRepository.kt`, `ReorderPlaylistUseCase.kt`
- [x] T4: reordenar en una transacción — `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`
- [x] T5: movimiento en curso, cancelación, aviso y anuncio — `PlaylistDragState.kt`, `ReorderPlaylistViewModel.kt`, `LibraryUiEvent.kt`, `LibraryEventsEffect.kt`, `LibraryUiState.kt`, `PlaylistContent.kt`, `strings.xml`
- [x] T6: lista de la playlist y fila — `PlaylistTrackList.kt`, `TrackRow.kt`, `TrackOptionsMenu.kt`, `LibraryRows.kt`, `LibraryScreen.kt`

**Pruebas**

- [x] T7: `:core:ui` — cálculo del lugar y de la velocidad, que pasa desde `:feature:player`, y el movimiento — `DragGeometryTest`, `ListDragTest` (cubre: QA-01, QA-03, QA-17)
- [x] T8: dominio — cada movimiento, con y sin pistas no encontradas, lista que no corresponde, y fallo sin reintento — `PlaylistOrderTest`, `ReorderPlaylistUseCaseTest`, `ReorderPlaylistBuilder`, `FakePlaylistRepository` (cubre: QA-01, QA-07, QA-08, QA-15)
- [x] T9: datos — en la JVM, sin cambios, lista que no corresponde y fallo; instrumentadas sobre Room, mover, "No reproducible", playlist con huecos, no encontradas que vuelven, fallo real, escanear, renombrar, añadir y quitar después, las demás playlists, la fecha y la cola al volver a reproducir — `PlaylistRepositoryImplTest`, `PlaylistTracksTest` (cubre: QA-01, QA-02, QA-04, QA-06, QA-07, QA-08, QA-12, QA-13, QA-14, QA-15)
- [x] T10: pantalla, sin interfaz — soltar en otro lugar y en el mismo, cancelar por cada cambio, seguir con los que no cancelan, un movimiento a la vez, fallo, anuncio, y salir durante el guardado; en `LibraryViewModel`, cuándo se puede reordenar — `ReorderPlaylistViewModelTest`, `LibraryViewModelTest`; `QueueViewModelTest` sigue en verde (cubre: QA-01, QA-04, QA-05, QA-07, QA-08, QA-09, QA-10, QA-11, QA-16, QA-18)
- [x] T11: recorrido en el emulador, QA-01 a QA-18, más las pruebas instrumentadas de `:core:data` y el arrastre de la pantalla "Cola"

**Documentos**

- [x] T12: las diferencias que enumera `historia.md`, el módulo y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `coding-standards.md` §1, §2.4 y §4.1, `README.md`, `CLAUDE.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz. Lo que sigue se intenta en el emulador (T11), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02: gesto, etiqueta en la fila y 500 ms | Alta | Se prueban la regla, los datos y el estado, no la pantalla |
| QA-05: dónde aparece "≡" | Alta | Se prueba cuándo se puede reordenar, no la fila |
| QA-06: que B siga sonando y la cola no cambie | Alta | Exige una sesión real. Reordenar no usa el motor ni la cola |
| QA-08: levantar el dedo tras cancelar | Alta | Se prueba en el `ViewModel`, no con el gesto real |
| QA-12: proceso terminado y escaneo desde la aplicación | Alta | Las pruebas usan una base en memoria |
| QA-03, QA-17: desplazamiento en los bordes y resto de la fila | Media | Son de pantalla; se prueba el cálculo |
| QA-10: girar y segundo plano | Media | Se prueba que cancelar no cambia nada |
| QA-11: lector de pantalla | Media | Se prueban el movimiento y los datos del anuncio |
| QA-16, QA-18: guardado lento | Media | No se puede provocar en la aplicación instalada: se simula en el `ViewModel` |
