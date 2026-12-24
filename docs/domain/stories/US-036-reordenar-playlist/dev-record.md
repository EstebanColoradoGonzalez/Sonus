# Dev Agent Record — Historia #036: Reordenar las pistas de una playlist

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** cada pista de una playlist tiene un "≡" para arrastrarla a otro lugar, y las acciones "Subir" y "Bajar" para el lector de pantalla. Al soltarla, el orden se guarda. No cambian la cola, lo que suena ni las demás playlists.
- **Módulo nuevo, `:core:ui`:** contiene el arrastre que estaba en la pantalla "Cola" (US-022). Ahora lo usan la cola y las playlists.
- **Cobertura de QA:** 18/18 con pruebas automatizadas de las reglas, sin pendientes. Varias cubren solo una parte:
- **Cobertura parcial:**
  - QA-03 y QA-17: el cálculo del lugar y de la velocidad, no la pantalla.
  - QA-05: cuándo se puede reordenar, no la fila.
  - QA-06: la cola al volver a reproducir, no lo que suena.
  - QA-08, QA-09, QA-10, QA-16 y QA-18: el `ViewModel` y los datos, no el gesto real.
  - QA-11: el movimiento y los datos del anuncio, no el lector de pantalla.
  - QA-12: todo menos terminar el proceso y escanear desde la aplicación.
- **Emulador (Android 15, versión de depuración, sin audio):** 57 comprobaciones, sin fallos. La biblioteca se escribió directamente en la base, con audios en silencio.
  - Mover al principio, al final y al centro, soltar en el mismo lugar y más allá de los extremos (QA-01, QA-04, QA-17). Mover una "No reproducible" (QA-02).
  - Playlist de 100: de un extremo al otro con desplazamiento en el borde, y sin saltos al soltar (QA-03).
  - "≡" en la playlist, al buscar, al limpiar, con una sola pista, y en "Música", "Podcasts" y un álbum (QA-05).
  - Mover B mientras suena, sin y con aleatorio: sigue sonando, y no cambian la cola, la pista actual ni los modos (QA-06).
  - Fallo real al guardar, provocado con un *trigger* en la base (QA-07).
  - Salir, girar y pasar a segundo plano sin soltar (QA-10); salir y girar justo después de soltar (QA-18).
  - Proceso terminado y cambio de "Ordenar" (QA-12). Quitar, volver a añadir y mover (QA-13). Los tres arrastres de QA-15.
  - Arrastrar y quitar en la pantalla "Cola", porque su código cambió de lugar.
  - Después de estos recorridos solo cambió el nombre de una clase interna, `PlaylistDragState`, además de pruebas. No se repitieron.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1071 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 128 de `:core:data`; pasan 126, incluidas las 10 nuevas. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban en US-031 a US-035.
- **Sin probar:**
  - El lector de pantalla: que ofrezca "Subir" y "Bajar", que anuncie el lugar y que no anuncie "≡" (QA-11, y los dos últimos movimientos de QA-15 en pantalla).
  - En pantalla, que la playlist cambie durante el arrastre (QA-08, QA-09) y el uso de dos dedos o un guardado lento (QA-16, QA-18). Se simulan en el `ViewModel`.
  - Escanear desde la aplicación después de mover, y renombrar desde ella (QA-12): se prueban en datos.
  - Los 500 ms y la fluidez, sin medir. La continuidad del sonido, sin escuchar.
- **Por probar en un dispositivo, en este orden:** QA-11 con TalkBack; arrastrar y ver que la fila sigue al dedo sin saltos; QA-16 con dos dedos; QA-06 escuchando; QA-08 y QA-12 con un escaneo.

## Cambios en comportamiento existente

- Un toque en "≡", sin deslizar, cuenta como un toque en la fila y reproduce la pista. La historia no lo define.
- Dentro de una playlist, mientras se arrastra o se guarda, tocar una fila o su "⋮" no hace nada.
- La pantalla "Cola" conserva su comportamiento.
- **Para las historias con listas que se reordenen:** el arrastre está en `:core:ui`, y el `ViewModel` implementa `DragActions`.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt` | Leer el orden, y escribir posiciones y fecha en una transacción |
| ~ | `core/data (pruebas)`: `PlaylistTracksTest.kt`, `PlaylistRepositoryImplTest.kt` | Mover sobre una base real, sin cambios, con otra playlist y con fallos |
| + | `core/domain (main)`: `PlaylistOrder.kt`, `ReorderPlaylistUseCase.kt` | Regla del orden, con las pistas no encontradas, y caso de uso |
| ~ | `core/domain (main)`: `PlaylistCommand.kt`, `PlaylistRepository.kt` | Orden de reordenar y puerto |
| + | `core/domain (pruebas)`: `ReorderPlaylistBuilder.kt`, `PlaylistOrderTest.kt`, `ReorderPlaylistUseCaseTest.kt` | *Builder* de la orden, y pruebas de la regla y del caso de uso |
| ~ | `core/domain (pruebas)`: `FakePlaylistRepository.kt` | Reordenar en el repositorio falso |
| + | `core/ui (main)`: `DragActions.kt`, `DragGeometry.kt`, `DragHandle.kt`, `ListDrag.kt`, `ListDragEffects.kt`, `ListDragState.kt`, `MoveActions.kt`, `RowBounds.kt`, `strings.xml` | Arrastre compartido, "≡", "Subir" y "Bajar", y sus textos |
| + | `core/ui (pruebas)`: `build.gradle.kts`, `DragGeometryTest.kt`, `ListDragTest.kt` | Módulo, y pruebas del cálculo y del movimiento |
| + | `feature/library (main)`: `PlaylistReorder.kt`, `PlaylistTrackList.kt`, `PlaylistDragState.kt`, `ReorderPlaylistViewModel.kt` | Movimiento en curso, aviso y lista de la playlist |
| ~ | `feature/library (main)`: `LibraryEventsEffect.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryUiState.kt`, `PlaylistContent.kt`, `TrackOptionsMenu.kt`, `TrackRow.kt`, `strings.xml` | Eventos, cuándo se puede reordenar, bloqueo de la fila y textos |
| + | `feature/library (pruebas)`: `TrackViewBuilder.kt`, `ReorderPlaylistViewModelTest.kt` | *Builder* de `TrackView`, y pruebas del movimiento, la cancelación, el fallo y el guardado lento |
| ~ | `feature/library (pruebas)`: `build.gradle.kts`, `LibraryViewModelTest.kt` | Dependencia de `:core:ui`, y cuándo se puede reordenar |
| - | `feature/player (main)`: `QueueDrag.kt`, `QueueDragGeometry.kt`, `QueueDragState.kt`, `QueueListDrag.kt`, `RowBounds.kt` | Pasan a `:core:ui` |
| ~ | `feature/player (main)`: `QueueScreen.kt`, `QueueViewModel.kt`, `strings.xml` | Usan el arrastre de `:core:ui` |
| - | `feature/player (pruebas)`: `QueueDragGeometryTest.kt` | Pasa a `:core:ui` |
| ~ | `feature/player (pruebas)`: `build.gradle.kts` | Dependencia de `:core:ui` |
| ~ | Documentos y configuración: `CLAUDE.md`, `README.md`, `Sonus/settings.gradle.kts`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/coding-standards.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contrato, modelo, estándares, módulos y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| `TrackView` construido a mano (§5.3) | `ReorderPlaylistViewModelTest.kt` | Corregido con `TrackViewBuilder` |
| Órdenes `Reorder` construidas a mano (§5.3) | `ReorderPlaylistViewModelTest.kt` | Se mantiene: son valores esperados, y el *builder* de `:core:domain` no es visible desde este módulo |
| Estado observable sin sufijo `State` (§2.3) | `PlaylistDrag.kt` | Corregido: `PlaylistDragState` |
| `onDrop` lee y asigna el estado sin `update` (§4.2) | `ReorderPlaylistViewModel.kt` | Se mantiene: se llama solo desde el hilo principal, y `QueueViewModel` hace lo mismo |
| `when` con `else` que depende de un evento `sealed` (§4.2, dudoso) | `LibraryEventsEffect.kt` | Se mantiene: `message()` es exhaustivo, así que un evento nuevo no compila sin tratarlo |
| Una prueba cubría dos escenarios (§5.1, dudoso) | `PlaylistRepositoryImplTest.kt` | Corregido: son dos pruebas |

**Revisar primero:** `coding-standards.md` §4.1, que ahora admite `:core:ui`, y `TRG-PLST-05` en `interfaces_contract.md`, que añade `movedTrackId`; después `PlaylistOrder.kt` y `reorder` en `PlaylistRepositoryImpl.kt`. No hay migración de datos.
