# Refinamiento Técnico — Historia #045: Escuchar seguido todo un género o un artista

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Función análoga:** US-041, para la lista de pistas con su origen de cola (`PlaybackSource.Library`, `trackContent`, `TRACK_ORDER`).

No cambia el esquema de Room. No se agregan librerías, permisos ni textos.

## Decisiones de diseño

1. **Dos orígenes nuevos:** `PlaybackSource.Genre(genreId, sort)` y `PlaybackSource.Artist(artistId, sort)`. Son los nombres del contrato, con el orden añadido, como `Library`.
2. **La lista y la cola comparten `TRACK_ORDER`,** así que coinciden también en los empates y en las pistas sin datos. Las dos dejan fuera las pistas sin definir.
3. **Los niveles pasan a llamarse `GenreTracks` y `ArtistTracks`,** porque ya no llevan a artistas ni a álbumes.
4. **Una sola función dice qué se reproduce en cada nivel:** `trackSource(sort)`. Sustituye también a `playbackSource`, que no conocía el orden. El botón "Reproducir en aleatorio" la usa en todos los niveles menos en las pestañas.
5. **Abrir un género, artista, álbum o playlist reemplaza el nivel abierto, no se apila.** Ya solo hay un nivel bajo cada pestaña. Así, dos toques rápidos en una fila no obligan a pulsar "Volver" dos veces (Escenario 3).
6. **Se retira lo que queda sin uso:** el filtro por género de `ListArtistsUseCase`, el filtro por artista de `ListAlbumsUseCase`, sus parámetros en el puerto y en el DAO, y los textos `library_empty_artists` y `library_empty_albums`.

## Interpretaciones a confirmar

1. **Limpieza de los filtros sin uso (decisión 6):** la historia avisa de que quedan sin uso, pero no pide quitarlos. Se propone quitarlos.
2. **Tiempos con 5000 pistas (RN-09):** se miden en el emulador como referencia y, si se superan por algo de esta historia, se optimizan. La medida en un teléfono real queda pendiente para el usuario.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `BrowseCatalogUseCase`, `BrowseQuery`, `trackContent` | Se reutilizan | Ya listan las pistas de un género o de un artista, con su orden y sin las no definidas |
| `PlayContextUseCase`, `TrackRow`, `ContentList`, `ShuffleButton` | Se reutilizan | Resuelven inicio, omisión, podcast, aleatorio, repetición y filas pulsables |
| `TRACK_ORDER` | Se reutiliza | Mismo orden en la lista y en la cola |
| `PlaybackSource`, `QueueSourceDao`, `QueueSourceResolverImpl` | Se amplían | Orígenes de género y de artista |
| `LibraryNode`, `LibraryUiState`, `LibraryViewModel`, `EmptyMessage` | Se ajustan | Niveles, origen y mensajes |
| `QueueSourceResolverImplTest` | Se crea | La cola de un género y de un artista, comparada con su lista |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; jerarquía `sealed` en un archivo | §2.1, §2.4 | T1 a T3 |
| Un `:feature` sin `:core:data` | §4.1 | T2 |
| Estado inmutable y `when` exhaustivo, sin `else` | §4.2 | T1, T2 |
| 3A, *builders* y *fakes*; Room en `androidTest` | §5 | T4 a T6 |

## Tareas

**Dominio y datos**

- [x] T1: orígenes de género y de artista — `PlaybackSource.kt`, `QueueSourceDao.kt`, `QueueSourceResolverImpl.kt`

**Pantalla**

- [x] T2: niveles que llevan a las pistas, su origen, el aleatorio y la apertura sin apilar — `LibraryNode.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `LibraryScreen.kt`, `LibraryRows.kt` y `BrowseDimension.kt` (KDoc)

**Limpieza**

- [x] T3: filtros y textos sin uso — `ListArtistsUseCase.kt`, `ListAlbumsUseCase.kt`, `CatalogBrowseRepository.kt`, `CatalogBrowseRepositoryImpl.kt`, `CatalogBrowseDao.kt`, `EmptyMessage.kt`, `strings.xml`, y sus pruebas

**Pruebas**

- [x] T4: dominio, en la JVM — desde un género y un artista: pista tocada, pista no reproducible, aleatorio sin pista inicial, podcast en su punto y contexto sin pistas reproducibles — `PlayContextUseCaseTest` (cubre: QA-04, QA-06, QA-07, QA-10, QA-17)
- [x] T5: pantalla, en la JVM — `LibraryViewModelTest`, `LibraryViewModelTabsTest`, `LibraryUiStateTest`, `EmptyMessageTest`, `LibraryNodeTest` (cubre: QA-01, QA-02, QA-03, QA-08, QA-09, QA-11, QA-18, QA-20)
  - pistas y origen al abrir, con el orden elegido y con una búsqueda
  - volver en un paso, también tras dos toques, y volver con una búsqueda escrita
  - botón de aleatorio, también sin resultados
  - lista que se queda sin pistas
- [x] T6: datos, instrumentadas — lista y cola de un género y de un artista, en los seis órdenes, con empates y pistas sin datos; conteos; "Sin género" y "Sin artista"; cambio de género y de artista; cola guardada que no cambia — `QueueSourceResolverImplTest`, `SavedSessionTest` (cubre: QA-01, QA-02, QA-04, QA-08, QA-11, QA-12, QA-13, QA-14)
- [x] T7: recorrido en el emulador, con un tope de 10 minutos, en este orden (cubre: QA-04, QA-05, QA-06, QA-03, QA-15, QA-16, QA-19)

**Documentos**

- [x] T8: las diferencias que enumera `historia.md` — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `requirements_specification.md`, `README.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz para estas pantallas. Lo que sigue se intenta en el emulador (T7), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-04 y QA-06: sonar en menos de 1 segundo y abrir la pantalla completa | Alta | Exige el motor real. Se prueban la orden y la cola |
| QA-05: continuar hasta el final | Alta | Exige el motor real. Omitir una pista y terminar la cola ya tienen pruebas de US-013 y US-041, iguales para cualquier origen |
| QA-19: tiempos con 5000 pistas | Alta | Se miden en un teléfono real. El emulador solo da una referencia |
| QA-15: lector de pantalla | Media | Se revisa lo que la fila expone a accesibilidad, no la voz |
| QA-16: la repetición se desactiva | Media | Ya tiene pruebas de US-041, iguales para cualquier origen. Se recorre en el emulador |
