# Dev Agent Record — Historia #041: Reproducir desde las listas de la biblioteca, con las pestañas Todo y Sin definir

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** la biblioteca se abre en "Todo", con todas las pistas, y tiene la pestaña "Sin definir". Tocar una pista en "Todo", "Música", "Podcasts" o "Sin definir" la reproduce y sigue con el resto de la lista, en el orden elegido. "Géneros", "Artistas" y "Álbumes" dejan fuera lo que está sin definir, también en los conteos y al buscar. Reproducir otro contenido desactiva la repetición; el aleatorio no cambia. Cada lista vacía dice qué hacer, y al cambiar de pestaña la lista empieza arriba.
- **Cobertura de QA:** 23/25 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-24: tiempos con 5000 pistas | Alta | Exige un teléfono real. Ver "Tiempos con 5000 pistas" |
  | QA-16: volver a la biblioteca | Media | Exige el ciclo de vida real. En el emulador se recorrieron b), c) y d) |

- **Cobertura parcial:** en la pantalla no se recorrió lo siguiente, aunque sus reglas tienen pruebas:
  - QA-01 b): terminar la primera configuración.
  - QA-04: buscar dentro de Rock, de Los Andes y de "Camino".
  - QA-05: devolver la pista a "Sin definir" y cambiar P2 a "Podcast".
  - QA-07 y QA-20: los seis órdenes, y los cambios con la cola ya sonando.
  - QA-11 b), c) y d), y el botón de repetición de la notificación.
  - QA-13 a) a d), QA-22 b) y c), y QA-25 b).
  - QA-18: el escaneo de un archivo nuevo.
  - QA-21: la voz de TalkBack. Se comprobó que la fila reproducible se anuncia como pulsable y la otra no.
- **Recorrido en el emulador (Android 15):** el resto de los casos, con la biblioteca de `qa.md`, más una pista dañada, que se omite. Todo coincidió con lo esperado.
- **Pruebas instrumentadas de `:core:data`:** 161 ejecutadas, con las nuevas en verde. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban desde US-031.
- **Verificación:** `verificar.py completo` en verde sobre el código final, con 1196 pruebas unitarias y 0 fallos.
- **Sin ejecutar:** la prueba instrumentada `MiniPlayerScaffoldTest` de `:app`, que solo se compiló.
- **Por probar en un dispositivo, en este orden:** (1) con una biblioteca grande, tocar una pista del final, abrir "Cola", cerrar Sonus a la fuerza y volver a abrirlo; (2) el botón de repetición de la notificación al cambiar de contenido; (3) escanear un archivo nuevo sin género y verlo en "Sin definir"; (4) TalkBack.

## Tiempos con 5000 pistas

Medidos en el emulador con el APK de depuración, que es bastante más lento que una aplicación instalada: sirven para comparar, no para dar RN-12 por cumplida.

| Medida | Límite | Antes de optimizar | Ahora | Con 6 pistas |
|---|---|---|---|---|
| La pista tocada suena | 1 s | 1,8 a 2,5 s | 0,5 s (0,4 a 0,6 s) | 0,1 a 0,5 s |
| La primera pista tocada tras abrir Sonus | 1 s | 2,2 a 2,5 s | **1,6 a 1,9 s** | 0,9 a 1,0 s |
| La pista tocada suena, con el aleatorio activo | 1 s | Sin medir | **0,5 a 1,3 s** | Sin medir |
| "Cola" se muestra | 500 ms | Sin medir | 0,3 a 0,6 s | 0,3 a 0,5 s |
| "Todo" se muestra | 500 ms | Sin medir | Igual que con 6 pistas | Sin una cifra fiable: la animación de las pestañas la tapa |
| Se recupera la sesión, contando el arranque | 2 s | Sin medir | **3,8 a 5,6 s** | 1,6 a 2,6 s |

- **Superan el límite en el emulador:** la primera pista tras abrir Sonus, la recuperación de la sesión y, en parte de las medidas, la pista tocada con el aleatorio activo y "Cola". Hay que comprobarlas en un teléfono antes de dar QA-24 por bueno.
- **Qué se optimizó:** la cola y su orden aleatorio se guardan con muchas filas por sentencia, el motor ya no deduce el formato de cada archivo por su dirección, y los tipos de cada pista se leen sin `valueOf`.
- **Qué queda:** al recuperar la sesión, Media3 prepara la cola completa y la entrega al sistema en el hilo principal. Reducirlo exige cargar la cola por partes, un cambio de diseño del motor.

## Límites conocidos

- Añadir, mover o quitar una pista de "Cola" todavía reescribe la cola fila a fila. No se midió con 5000 pistas.
- Si se cambia la repetición en los milisegundos entre guardar y cargar una cola nueva, el cambio se pierde.

## Cambios en comportamiento existente

- La biblioteca se abre en "Todo"; antes, en "Géneros".
- Las pistas sin definir desaparecen de géneros, artistas y álbumes, y de la cola de un álbum. Siguen en las playlists.
- La repetición ya no pasa de un contenido a otro, tampoco entre álbumes y playlists (antes, US-018 RN-10).
- El motor usa `ProgressiveMediaSource` en lugar de `DefaultMediaSourceFactory`: solo abre archivos de audio, no transmisiones.
- `QueueDao.reorderPlayback` pasa a `QueueBulkWrites.kt`.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `core/data (main)`: `QueueBulkWrites.kt`, `TrackOrder.kt` | Guardado de la cola completa por bloques y `ORDER BY` compartido por la lista y la cola |
| ~ | `core/data (main)`: `RoomTypeConverters.kt`, `CatalogBrowseDao.kt`, `QueueDao.kt`, `QueueSourceDao.kt`, `CatalogBrowseRepositoryImpl.kt`, `QueueSourceResolverImpl.kt`, `SessionRepositoryImpl.kt` | Exclusión de lo no definido, cola de las pestañas, repetición desactivada con una cola nueva y lectura más rápida |
| + | `core/data (pruebas)`: `UndefinedTracksTest.kt` | Listas, conteos, carátulas y búsqueda sin lo no definido; la cola coincide con la lista en los seis órdenes |
| ~ | `core/data (pruebas)`: `QueueDaoTest.kt`, `TrackBuilder.kt`, `CatalogBrowseDaoTest.kt`, `SavedSessionTest.kt` | Cola de más de una sentencia, repetición guardada y *builder* ampliado |
| ~ | `core/domain (main)`: `BrowseQuery.kt`, `ContentType.kt`, `PlaybackSource.kt`, `CatalogBrowseRepository.kt`, `SessionRepository.kt`, `PlayContextUseCase.kt` | Origen `Library` y filtro `isDefinedOnly`; el resto, KDoc |
| ~ | `core/domain (pruebas)`: `PlayContextUseCaseTest.kt` | Reproducir desde una pestaña |
| + | `feature/library (main)`: `EmptyMessage.kt`, `TrackContent.kt` | Mensaje de cada lista vacía y pistas con su origen |
| ~ | `feature/library (main)`: `BrowseDimension.kt`, `LibraryCommand.kt`, `LibraryNode.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `PlaylistTrackList.kt`, `TrackRow.kt`, `strings.xml` | Pestañas nuevas, filas que responden, mensajes y desplazamiento |
| + | `feature/library (pruebas)`: `EmptyMessageTest.kt`, `LibraryViewModelTabsTest.kt` | Mensajes y consulta de cada pestaña |
| ~ | `feature/library (pruebas)`: `LibraryUiStateTest.kt`, `LibraryViewModelTest.kt` | Orden de las pestañas, y pestaña inicial en las pruebas existentes |
| ~ | `service/playback (main)`: `ExoPlayerCreation.kt`, `SonusPlayer.kt`, `TrackRepeatCoordinator.kt`, `TrackSkipCoordinator.kt` | La cola nueva trae su modo de repetición, y carga más rápida; el resto, KDoc |
| ~ | `service/playback (pruebas)`: `TrackRepeatCoordinatorTest.kt` | El modo guardado reemplaza al del motor |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contratos, reglas, requisitos y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Las pistas de `UndefinedTracksTest` no usaban el *builder* | `TrackBuilder.kt`, `UndefinedTracksTest.kt` | Corregido |
| Palabras en español en comentarios nuevos o reescritos | `EmptyMessageTest.kt`, `BrowseDimension.kt`, `LibraryScreen.kt`, `PlaybackSource.kt`, `PlayContextUseCase.kt` | Corregido |
| Una prueba comprobaba dos comportamientos | `LibraryUiStateTest.kt` | Corregido: solo el orden de las pestañas |
| Nombres en español de los datos de `qa.md` | `UndefinedTracksTest.kt` | Se mantiene: son nombres propios |
| Clases de prueba sin el nombre exacto de su unidad | `UndefinedTracksTest.kt`, `LibraryViewModelTabsTest.kt` | Se mantiene: la primera prueba varias, y la segunda evita una clase demasiado grande |
| Estado leído sin Turbine | `LibraryViewModelTabsTest.kt` | Se mantiene: es el patrón de `LibraryViewModelTest` |

La revisión independiente es anterior a la optimización (`QueueBulkWrites.kt`, `QueueDao.kt`, `RoomTypeConverters.kt` y `ExoPlayerCreation.kt`), que solo tiene revisión propia.

**Revisar primero:** `QueueBulkWrites.kt`, que escribe la cola con SQL propio en lugar de Room; el cambio de fábrica en `ExoPlayerCreation.kt`; y `TrackSkipCoordinator.onSessionLoaded`, que ahora toma siempre el modo guardado. Cambia el contrato `PlaybackSource`. No hay migraciones.
