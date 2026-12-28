# Refinamiento Técnico — Historia #041: Reproducir desde las listas de la biblioteca, con las pestañas "Todo" y "Sin definir"

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Funciones análogas:** US-034 para añadir un origen de la cola y reproducir desde una lista (`PlaybackSource.PlaylistRef`, `LibraryContent.PlaylistTracks`). US-012 para el orden. US-018 para la repetición.

No cambia el esquema de Room. No se agregan librerías ni permisos.

## Decisiones de diseño

1. **Un solo origen para las cuatro pestañas:** `PlaybackSource.Library(contentType, sort)`. Sin tipo es "Todo". No lleva el texto buscado: la cola tiene toda la pestaña (Escenario 7).
2. **La lista y la cola comparten el mismo `ORDER BY`,** escrito una vez como constante y usado por las dos consultas. Así coinciden también en los empates y en las pistas sin datos (QA-07).
3. **La lista dice qué se reproduce al tocarla.** `LibraryContent.Tracks` lleva su `source`, y la fila usa ese, no el del nivel actual. Mientras carga otra pestaña u otro orden, tocar una fila que aún se ve reproduce la lista a la que pertenece.
4. **El botón "Reproducir en aleatorio" sigue dependiendo del nivel** (`LibraryNode.playbackSource`), que no cambia para las pestañas. Por eso no aparece en ellas.
5. **Excluir lo no definido:** `genres`, `artists`, `albums` (con su carátula), las pistas de un álbum y su cola lo excluyen siempre. En las listas generales lo pide `BrowseQuery.isDefinedOnly`, porque "Todo" y "Playlists" usan la misma consulta y sí lo incluyen.
6. **La repetición se desactiva en la misma transacción que guarda la cola** (`replaceActiveQueue`), así que un cierre inmediato no recupera el modo anterior (RN-10). El motor toma siempre el modo guardado al cargar una cola; hoy solo lo hace con la primera. `PlayContextUseCase` ya espera a las escrituras pendientes del motor antes de guardar, de modo que un cambio de modo anterior no puede llegar después.
7. **El mensaje de lista vacía se decide en una función sin Compose,** a partir del contenido, para probarla en la JVM.

## Interpretaciones a confirmar

1. **Al cambiar de pestaña o de nivel, la lista empieza arriba.** Hoy "Música" y "Podcasts" comparten el desplazamiento: al pasar de "Todo", desplazada hasta la pista 3000, a otra pestaña, se vería a media lista o al final. Al volver de otra pantalla se conserva el desplazamiento.
2. **Tiempos con 5000 pistas (RN-12):** se miden en el emulador y, si alguno se supera, se optimiza dentro de esta historia. La medida en un teléfono real queda como pendiente de validar.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `PlayContextUseCase`, `PlayerCommand.PlayContext` | Se reutilizan | Resuelven inicio, omisión, podcast, aleatorio y contexto sin pistas reproducibles |
| `LibraryCommand.PlayTrack`, `TrackRow` | Se reutilizan; la fila recibe el origen | Ya reproducen y anuncian la fila como pulsable |
| `BrowseQuery`, `CatalogBrowseDao` | Se amplían | Excluir lo no definido |
| `PlaybackSource`, `QueueSourceDao`, `QueueSourceResolverImpl` | Se amplían | Origen de las pestañas |
| `SessionRepositoryImpl.replaceActiveQueue`, `PlaybackStateDao.updateRepeatMode`, `TrackSkipCoordinator.onSessionLoaded` | Se ajustan | RN-09, RN-10 |
| `TrackOrder.kt` (`:core:data`), `TrackContent.kt` (`:feature:library`) | Se crea | `ORDER BY` compartido por la lista y la cola; lista de pistas con su origen |
| `EmptyMessage.kt` (`:feature:library`) | Se crea | Mensaje de cada lista vacía |
| `QueueBulkWrites.kt` (`:core:data`) | Se crea al medir T9 | Guardar la cola y su orden aleatorio con muchas filas por sentencia (RN-12) |
| `RoomTypeConverters`, `ExoPlayerCreation` | Se ajustan al medir T9 | Lectura y carga de colas largas (RN-12) |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Un `:feature` sin `:core:data` | §4.1 | T3, T4 |
| Estado inmutable, `when` exhaustivo, escrituras en una transacción | §4.2 | T1 a T4 |
| 3A, *builders* y *fakes*; Room en `androidTest` | §5 | T5 a T8 |

## Tareas

**Dominio y datos**

- [x] T1: origen de las pestañas y exclusión de lo no definido — `PlaybackSource.kt`, `BrowseQuery.kt`, `CatalogBrowseRepository.kt`, `TrackOrder.kt`, `CatalogBrowseDao.kt`, `CatalogBrowseRepositoryImpl.kt`, `QueueSourceDao.kt`, `QueueSourceResolverImpl.kt`
- [x] T2: repetición desactivada con contenido nuevo, guardada y en el motor — `SessionRepository.kt`, `SessionRepositoryImpl.kt`, `PlaybackStateDao.kt`, `TrackSkipCoordinator.kt`, `TrackRepeatCoordinator.kt`

**Pantalla**

- [x] T3: pestañas "Todo" y "Sin definir", pestaña inicial, consultas y origen de cada lista — `BrowseDimension.kt`, `LibraryNode.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`
- [x] T4: filas que responden, mensajes vacíos, desplazamiento y textos — `TrackRow.kt`, `LibraryRows.kt`, `PlaylistTrackList.kt`, `EmptyMessage.kt`, `LibraryScreen.kt`, `strings.xml`

**Pruebas**

- [x] T5: dominio, en la JVM — cola de una pestaña con la pista tocada, pistas no reproducibles, podcast en su punto, sin definir desde el inicio, contexto sin pistas reproducibles — `PlayContextUseCaseTest` (cubre: QA-06, QA-09, QA-14, QA-22)
- [x] T6: motor, en la JVM — cargar otra cola toma el modo guardado; el aleatorio no cambia; pausar, detener, saltar y modificar la cola conservan la repetición; fin de la cola con y sin repetición — `TrackRepeatCoordinatorTest`, `TrackShuffleCoordinatorTest`, `TrackSkipCoordinatorTest`, `SessionRestoreCoordinatorTest` (cubre: QA-08, QA-10, QA-11, QA-12, QA-13)
- [x] T7: pantalla, en la JVM — pestaña inicial y orden de las pestañas, consulta y origen de cada una, búsqueda, mensajes vacíos, sin botón de aleatorio, pista no reproducible — `LibraryViewModelTest`, `LibraryViewModelTabsTest`, `LibraryUiStateTest`, `EmptyMessageTest` (cubre: QA-01, QA-02, QA-04, QA-06, QA-09, QA-15, QA-21, QA-25)
- [x] T8: instrumentadas — dimensiones, conteos, carátula y búsqueda sin lo no definido; cambio de tipo; pista nueva; la cola coincide con la lista en los seis órdenes; cola del álbum y de la playlist; cola fija; repetición guardada — `CatalogBrowseDaoTest`, `UndefinedTracksTest`, `SavedSessionTest` (cubre: QA-02, QA-03, QA-04, QA-05, QA-07, QA-17, QA-18, QA-19, QA-20, QA-23)
- [x] T9: recorrido en el emulador, con una biblioteca pequeña y otra de 5000 pistas (cubre: QA-01 a QA-25, lo que se pueda provocar)

**Documentos**

- [x] T10: las diferencias que enumera `historia.md` — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `requirements_specification.md`, `system_definition_document.md`, `README.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz para estas pantallas. Lo que sigue se intenta en el emulador (T9), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: cerrar y abrir Sonus, y terminar la primera configuración | Alta | Exige el ciclo de vida real. Se prueba la pestaña inicial |
| QA-05: volver a "Sin definir" tras guardar | Alta | Es de navegación. Se prueban las consultas |
| QA-06: sonar en menos de 1 segundo y abrir la pantalla completa | Alta | Exige el motor real. Se prueban la orden y la cola |
| QA-11: botón de la notificación | Alta | La dibuja Android |
| QA-16: volver, girar y cambiar de aplicación | Media | Exige el ciclo de vida real |
| QA-21: lector de pantalla | Media | Se revisa lo que la pantalla expone a accesibilidad, no la voz |
| QA-24: tiempos con 5000 pistas | Alta | Se miden en un teléfono real. En el emulador solo son una referencia |
