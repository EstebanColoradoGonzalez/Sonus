# Dev Agent Record — Historia #040: Mostrar la carátula de las pistas y los álbumes

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** las listas de álbumes y pistas, las playlists, "Cola", el mini-reproductor y la pantalla completa muestran la carátula que trae el archivo de audio. Sin ella, o si no se puede leer, muestran la inicial del título, o "♪" si no hay título. Un álbum usa la de su primera pista con carátula. Las imágenes se reducen al abrirlas y solo se guardan en memoria. Tras un escaneo, la pista actual se renueva sin cambiar su posición ni su estado.
- **Cobertura de QA:** 13/18 con pruebas o comprobaciones automatizadas de las reglas (QA-01 a QA-10, 13, 14 y 18). QA-11, 12, 15, 16 y 17 dependen de la pantalla o de Android y se recorrieron en el emulador. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-07: 5000 pistas, textos en menos de 500 ms y desplazamiento fluido | Alta | Exige un teléfono real. En el emulador se recorrió un álbum de 300 |
  | QA-16: voz de TalkBack | Media | Solo se comprobó que la pantalla no expone letras sueltas |

- **Cobertura parcial:**
  - QA-03: el arrastre se vio con una captura, no cuadro a cuadro.
  - QA-05: se grabaron "Siguiente", "Anterior", los toques rápidos, el final de una pista y las teclas multimedia. No se tocaron los botones de la notificación.
  - QA-07: con 300 pistas, los números coinciden con los títulos en las capturas, las filas visibles estaban completas en la primera captura tras parar (una cada 0,7 s) y la memoria se mantuvo entre 109 y 134 MB. El emulador, sin tarjeta gráfica, marcó un 25 % de fotogramas lentos: no sirve para juzgar la fluidez.
  - QA-10: las situaciones b) a e) se prueban en la base de datos, no en la pantalla.
  - QA-12: se compararon los archivos al principio y al final, no durante el recorrido.
  - QA-13: fueron 12 pistas FLAC en lugar de 20. Sonus llegó a 557 MB al reproducirlas, sin cerrarse ni registrar falta de memoria. No se probó en un teléfono con poca memoria.
  - QA-14: ver "Límites conocidos".
  - QA-17: ver "Límites conocidos".
- **Recorrido en el emulador (Android 15):** cada lugar con y sin carátula; imagen no cuadrada; búsqueda; mover y quitar en "Cola"; imagen dañada, archivo borrado y permiso retirado desde los ajustes de Android; carátulas cambiadas, quitadas y añadidas antes de escanear, con la pista sonando y en pausa; `cover.jpg` y `folder.jpg` ignorados; tema oscuro y giro. En ningún fotograma grabado aparece un título con la carátula de otra pista. Sin cierres inesperados.
- **Pruebas instrumentadas de `:core:data`:** 153 ejecutadas, con las 6 nuevas en verde. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban desde US-031.
- **Verificación:** `verificar.py completo` en verde sobre el código final, con 1183 pruebas unitarias y 0 fallos. El manifiesto final no pide `INTERNET`.
- **Alcance de cada recorrido:** la mayor parte se hizo antes del último cambio, que solo afecta a la carátula de la pantalla completa en `FullPlayerScreen.kt`. Con el código final se repitieron la pantalla completa en vertical y en horizontal, la búsqueda, los toques sobre la carátula, QA-06 a) y b), QA-11 y QA-14.
- **Sin ejecutar:** la prueba instrumentada `MiniPlayerScaffoldTest` de `:app`, que solo se compiló.
- **Por probar en un dispositivo, en este orden:** (1) abrir y recorrer rápido un álbum muy largo con música sonando; (2) reproducir pistas con carátulas muy grandes en un teléfono con poca memoria; (3) cambiar de pista desde la notificación; (4) TalkBack.

## Límites conocidos

- **En horizontal, la pantalla completa puede no mostrar la carátula.** Se dibuja con el alto que dejan los textos y los controles, y en el emulador no queda ninguno. QA-17 pide que siga visible, así que ese punto no se cumple. Tampoco cabe la fila de aleatorio, detener y repetición; la distribución de la pantalla no cambió en esta historia.
- **Pista actual eliminada mientras suena:** conserva título y carátula hasta que el motor publica otro estado, y entonces pasa a la vez a "Sin título" y "♪". Puede ocurrir sin tocar nada: se vio hacia el segundo 15, cuando el motor vuelve a cargar audio. Es la regla de US-023.
- **Carátulas muy grandes en MP3:** Android no leyó ninguna etiqueta de los MP3 con una imagen de 9 MB, ni siquiera el título. Con FLAC sí.
- **Dos versiones de un archivo con la misma fecha:** el escaneo no nota el cambio, porque compara fechas.

## Cambios en comportamiento existente

- Tras un escaneo, la pista actual renueva también su título, artista y álbum, también en la notificación. Antes esperaba al siguiente cambio de la reproducción.
- Un título en blanco muestra "♪".
- La compilación falla si el manifiesto final de cualquier variante pide `INTERNET`.
- Se descartó Coil: ADR-009 describe la carga propia.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `app (main)`: `ArtworkModule.kt` | Un solo cargador de carátulas para toda la aplicación |
| ~ | `app (main)`: `MainActivity.kt` | Pone el cargador al alcance de las pantallas |
| ~ | `app (pruebas)`: `build.gradle.kts`, `MiniPlayerScaffoldTest.kt` | Comprobación de `INTERNET` en el manifiesto final, y dato nuevo del mini-reproductor |
| + | `core/data (main)`: `ArtworkRepositoryImpl.kt` | Lectura de la imagen del archivo; si falla, no hay carátula |
| ~ | `core/data (main)`: `ActivePlaybackDao.kt`, `CatalogBrowseDao.kt` | Carátula de cada álbum, datos de "Cola" y observación de la pista actual |
| + | `core/data (pruebas)`: `ArtworkRepositoryImplTest.kt` | Archivo con imagen, sin ella, dañado y ausente |
| ~ | `core/data (pruebas)`: `QueueDaoTest.kt`, `CatalogBrowseDaoTest.kt`, `MetadataEditorImplTest.kt` | Primera pista con carátula, empates, "Sin álbum" y datos de "Cola" |
| + | `core/domain (main)`: `ArtworkSource.kt`, `ArtworkRepository.kt`, `LoadArtworkUseCase.kt` | De qué archivo sale cada carátula, puerto y caso de uso |
| ~ | `core/domain (main)`: `AlbumView.kt`, `QueueTrackView.kt`, `TrackView.kt` | Datos que identifican la carátula |
| + | `core/domain (pruebas)`: `FakeArtworkRepository.kt`, `AlbumViewBuilder.kt`, `ArtworkSourceTest.kt`, `QueueTrackViewBuilder.kt`, `TrackViewBuilder.kt`, `LoadArtworkUseCaseTest.kt` | Reglas anteriores, con *fake* y *builders* |
| ~ | `core/domain (pruebas)`: `BrowseCatalogUseCaseTest.kt`, `ListAlbumsUseCaseTest.kt`, `ObserveQueueUseCaseTest.kt` | Uso de los *builders* y campos nuevos |
| + | `core/ui (main)`: `ArtworkCache.kt`, `ArtworkDecoding.kt`, `ArtworkFrame.kt`, `ArtworkImage.kt`, `ArtworkInitial.kt`, `ArtworkKey.kt`, `ArtworkLoader.kt`, `ArtworkRequest.kt`, `ArtworkScale.kt`, `LocalArtworkLoader.kt` | Recuadro, inicial, carga, reducción y memoria |
| + | `core/ui (pruebas)`: `ArtworkCacheTest.kt`, `ArtworkInitialTest.kt`, `ArtworkLoaderTest.kt`, `ArtworkScaleTest.kt`, `FakeImageBitmap.kt` | Límite de memoria, tres lecturas a la vez, cancelación, reducción e inicial |
| ~ | `core/ui (pruebas)`: `build.gradle.kts` | Dependencia de pruebas de corrutinas |
| + | `feature/library (main)`: `ArtworkMappers.kt` | Conversión del dominio a la interfaz |
| ~ | `feature/library (main)`: `LibraryRows.kt`, `TrackRow.kt`, `strings.xml` | Carátula en álbumes, pistas y playlists; texto sin uso eliminado |
| ~ | `feature/library (pruebas)`: `LibraryViewModelTest.kt`, `TrackViewBuilder.kt` | Campos nuevos |
| + | `feature/player (main)`: `ArtworkMappers.kt` | Conversión del dominio a la interfaz |
| - | `feature/player (main)`: `TrackInitial.kt` | Reemplazado por `ArtworkInitial.kt` |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `MiniPlayerBar.kt`, `MiniPlayerUiState.kt`, `QueueScreen.kt` | Carátula en "Cola", mini-reproductor y pantalla completa |
| - | `feature/player (pruebas)`: `TrackInitialTest.kt` | Reemplazado por `ArtworkInitialTest.kt` |
| ~ | `feature/player (pruebas)`: `MiniPlayerUiStateTest.kt`, `PlayerViewModelTest.kt`, `QueueViewModelTest.kt`, `TrackViewBuilder.kt` | Carátula en el mini-reproductor y campos nuevos |
| ~ | `service/playback (main)`: `LoadedQueue.kt`, `NowPlayingBus.kt`, `NowPlayingPublisher.kt`, `SonusPlayer.kt` | Renovar la pista actual cuando cambia en la biblioteca |
| ~ | `service/playback (pruebas)`: `FakeActivePlaybackDao.kt`, `NowPlayingPublisherTest.kt` | Pista renovada sonando y en pausa, y conservada si se elimina |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/coding-standards.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | ADR-009 y ADR-010, contratos, estándares y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| En horizontal, la carátula ocupaba todo el ancho detrás de los textos | `FullPlayerScreen.kt` | Corregido: no se dibuja si no queda alto |
| Comentario en español, fases sin marcar, datos de prueba sin *builder* y propiedades después de funciones | `build.gradle.kts`, pruebas, `ArtworkCache.kt` | Corregido |
| Captura de `OutOfMemoryError` fuera de `:core:data` | `ArtworkDecoding.kt` | Se mantiene: la imagen se abre ahí y el plan lo prevé |
| `@Synchronized` en lugar de `Mutex` | `ArtworkCache.kt` | Se mantiene: se consulta al dibujar, sin poder suspender. Ya se usa en `QueueRequests` |
| El puerto devuelve `ByteArray?` y no `OperationResult` | `ArtworkRepository.kt` | Se mantiene: no tener carátula y no poder leerla se tratan igual |
| Captura de `RuntimeException` | `ArtworkRepositoryImpl.kt` | Se mantiene: es lo que lanza Android, como en `Id3DataSourceImpl` |
| `:core:ui` usa `android.graphics` y corrutinas | `core.ui.artwork` | Se mantiene: hace falta para abrir las imágenes |
| `LocalArtworkLoader` en PascalCase | `LocalArtworkLoader.kt` | Se mantiene: es la convención de Compose |
| Mensajes en español en la tarea de Gradle | `build.gradle.kts` | No se aplica: ya existían |
| Nombres sin acentos graves, `Flow` sin Turbine y una prueba con varios pasos | Pruebas instrumentadas y del motor | No se aplica: siguen el estilo de las pruebas vecinas |

**Revisar primero:** `NowPlayingPublisher.followCurrentTrack`, que renueva la pista actual sin tocar la reproducción, y las consultas de `CatalogBrowseDao` que eligen la carátula del álbum. Cambian tres contratos (`TrackView`, `QueueTrackView` y `AlbumView`) y ADR-009. No hay migraciones.
