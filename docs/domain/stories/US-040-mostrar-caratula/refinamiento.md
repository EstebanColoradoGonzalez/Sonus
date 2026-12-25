# Refinamiento Técnico — Historia #040: Mostrar la carátula de las pistas y los álbumes

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Funciones análogas:** US-003 para leer datos del archivo (`Id3DataSourceImpl`). US-036 para piezas compartidas en `:core:ui` (`ListDrag`, `DragHandle`). US-023 para la proyección de la pista actual (`MiniPlayerUiState`). US-029 para seguir los cambios de la biblioteca desde el motor (`LoadedQueue`).

No cambia el esquema de Room. No se agregan librerías al proyecto ni permisos.

## Decisiones de diseño

1. **Se descarta Coil (cambia ADR-009).** Coil no lee la carátula incluida en un archivo de audio: habría que escribir igualmente la lectura y la identificación de la imagen. Lo que aportaría, reducir y guardar en memoria, cabe en dos clases pequeñas. A cambio habría que auditar una librería más, y la serie 2 arrastra OkHttp, un cliente de red.
2. **La lectura cruza los módulos en tres pasos.** `:core:data` entrega los bytes de la imagen mediante un puerto de dominio, `:core:ui` los reduce, los guarda en memoria y los dibuja, y `:app` une los dos. Las pantallas reciben el cargador por `CompositionLocal`, así que ningún `:feature` usa `:core:data` y `:core:ui` no conoce el dominio.
3. **La imagen se identifica por la `uri` y la fecha de modificación del archivo** (`fileLastModifiedMs`). Cuando un escaneo o una edición detectan el cambio, la identidad cambia y la imagen se lee otra vez (Escenario 9).
4. **El estado de la imagen nace con su identidad.** Al cambiar la pista, el mismo fotograma que pinta el título nuevo descarta la imagen anterior: se ve la nueva si está en memoria, o el recuadro vacío (Escenarios 5 y 8).
5. **Leer no compite con la pantalla ni con el audio.** Hay un máximo de tres lecturas a la vez, fuera del hilo principal. La fila que sale de la pantalla cancela la suya si aún no había empezado.
6. **Las imágenes se reducen al decodificarlas,** nunca se abren a tamaño completo en memoria. Las de filas y mini-reproductor comparten tamaño, y así también la imagen guardada. La de la pantalla completa se mide por el lado menor de la pantalla, que no cambia al girar. Si falta memoria, se muestra la inicial (RN-08).
7. **La memoria tiene un límite** de un octavo de la que Android da a la aplicación. Se descarta primero lo que lleva más tiempo sin verse (RN-05).
8. **Un fallo de lectura no se recuerda.** Al volver a mostrar la fila se intenta otra vez, por ejemplo tras recuperar el permiso.
9. **La pista de la carátula del álbum la elige la consulta** (RN-02), con el mismo orden que la lista del álbum. El desempate es el `id`, que crece con el orden de llegada a la biblioteca y no cambia al volver a leer el archivo. Es el que ya usa la cola al reproducir un álbum.
10. **El motor observa en la biblioteca la pista que publica.** Si sus datos cambian, renueva solo la pista, sin tocar la posición ni el estado. Si se eliminó, no hace nada: sus datos se siguen viendo hasta el siguiente cambio de la reproducción (RN-09).
11. **La comprobación de red pasa a mirar el manifiesto final,** el que incluye lo que añaden las librerías. Hoy no pide `INTERNET`.

## Interpretaciones a confirmar

1. **Al renovar la pista actual tras un escaneo, también se actualizan su título, artista y álbum,** en las pantallas y en la notificación. Hoy esperan al siguiente cambio de la reproducción. Renovar solo la carátula dejaría datos de dos versiones del archivo.
2. **Un título en blanco cuenta como sin título** y muestra "♪" en todos los lugares. Hoy la pantalla completa muestra un recuadro vacío.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `Track.hasEmbeddedArtwork`, `Track.fileLastModifiedMs` | Se reutilizan | Ya están en la base |
| `TrackView`, `QueueTrackView`, `AlbumView`, `MiniPlayerUiState` | Se amplían | Dicen qué imagen corresponde |
| `CatalogBrowseDao`, `ActivePlaybackDao` | Se amplían | RN-02, RN-03, datos de "Cola" y pista observada |
| `NowPlayingPublisher`, `NowPlayingBus`, `LoadedQueue` | Se amplían | Renovar la pista actual |
| `DispatcherProvider` | Se reutiliza | Lectura fuera del hilo principal |
| `ArtworkSource` (dominio) | Se crea | Archivo y versión de una carátula. La usan pistas, álbumes y "Cola" |
| `ArtworkRepository`, `ArtworkRepositoryImpl`, `LoadArtworkUseCase` | Se crean | Leer los bytes de la imagen |
| `ArtworkImage`, `ArtworkLoader`, `ArtworkCache`, `ArtworkKey`, reducción e inicial (`:core:ui`) | Se crean | Un solo recuadro para los seis lugares. Sustituye a los dos `ArtworkPlaceholder` y a `TrackInitial` |
| `ArtworkModule` (`:app`) | Se crea | Un único cargador para toda la aplicación |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Repository`, `Impl`; `ArtworkImage` | §2.3 | T1, T2, T4 |
| `:core:ui` sin dominio ni datos; un `:feature` sin `:core:data` | §4.1 | T4 a T6 |
| Estado inmutable, sin estado global mutable, `when` exhaustivo | §4.2 | T3, T4 |
| Excepciones capturadas solo en datos y traducidas a un valor | §4.3 | T2, T4 |
| 3A, *builders* y *fakes*; Room en `androidTest` | §5 | T8 a T10 |

La falta de memoria al decodificar se captura en `:core:ui`, fuera del borde de datos de §4.3, porque es donde ocurre.

## Tareas

**Dominio y datos**

- [x] T1: identidad de la imagen, puerto y caso de uso — `ArtworkSource.kt`, `TrackView.kt`, `QueueTrackView.kt`, `AlbumView.kt`, `ArtworkRepository.kt`, `LoadArtworkUseCase.kt`
- [x] T2: leer la imagen del archivo; pista del álbum, orden sin empates y datos de "Cola" — `ArtworkRepositoryImpl.kt`, `CatalogBrowseDao.kt`, `ActivePlaybackDao.kt`

**Motor**

- [x] T3: renovar la pista actual cuando cambia en la biblioteca — `NowPlayingPublisher.kt`, `NowPlayingBus.kt`, `LoadedQueue.kt`, `PlaybackService.kt`

**Pantallas**

- [x] T4: recuadro, carga, reducción, memoria e inicial — paquete `core.ui.artwork`
- [x] T5: álbumes, pistas y playlists; quitar el texto sin uso — `LibraryRows.kt`, `TrackRow.kt`, `strings.xml` de `:feature:library`
- [x] T6: "Cola", mini-reproductor y pantalla completa — `QueueScreen.kt`, `MiniPlayerBar.kt`, `MiniPlayerUiState.kt`, `FullPlayerScreen.kt`

**Aplicación (`:app`)**

- [x] T7: cargador único y comprobación del manifiesto final — `ArtworkModule.kt`, `MainActivity.kt`, `build.gradle.kts` (cubre: QA-09)

**Pruebas**

- [x] T8: dominio y pantallas, en la JVM — qué imagen corresponde a cada pista, álbum y lugar de la cola; inicial; mini-reproductor — `ArtworkSourceTest`, `LoadArtworkUseCaseTest`, `ArtworkInitialTest`, `MiniPlayerUiStateTest` (cubre: QA-01, QA-02, QA-03, QA-04)
- [x] T9: carga, en la JVM — reducción, límite de memoria, fallo que no se recuerda, otra versión del archivo, tres lecturas a la vez y lectura cancelada — `ArtworkLoaderTest`, `ArtworkCacheTest`, `ArtworkScaleTest` (cubre: QA-06, QA-07, QA-08, QA-13)
- [x] T10: motor, en la JVM — pista actual renovada sonando y en pausa, sin cambiar posición ni estado, y conservada si se elimina — `NowPlayingPublisherTest` (cubre: QA-05, QA-14, QA-18)
- [x] T11: instrumentadas — carátula del álbum, "Sin álbum", empates, orden de la lista, datos de "Cola"; lectura de un MP3 con imagen, sin ella, dañado y ausente — `CatalogBrowseDaoTest`, `QueueDaoTest`, `ArtworkRepositoryImplTest` (cubre: QA-01, QA-03, QA-06, QA-10)
- [x] T12: recorrido en el emulador con archivos reales (cubre: QA-01 a QA-18, lo que se pueda provocar)

**Documentos**

- [x] T13: las diferencias que enumera `historia.md` — `domain_and_state_model.md`, `architecture_blueprint.md` (ADR-009 y ADR-010), `interfaces_contract.md`, `coding-standards.md`, `README.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz para estas pantallas. Lo que sigue se intenta en el emulador (T12), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01 a QA-04: lo que se ve en cada lugar | Alta | Es de aspecto. Se prueba qué imagen corresponde |
| QA-05: ningún fotograma con la carátula de otra pista | Alta | Exige grabar la pantalla |
| QA-06: permiso retirado y archivo borrado | Alta | Exige un permiso SAF real |
| QA-07: 500 ms, 1 segundo y desplazamiento | Alta | Se mide en un teléfono real. En el emulador solo se comprueba que las imágenes coinciden y que la memoria se estabiliza |
| QA-08, QA-18: cambio desde otra aplicación | Alta | Exige un escaneo real |
| QA-11: varias imágenes | Baja | La elige Android |
| QA-12: nada en el almacenamiento | Alta | Exige comparar los archivos del dispositivo |
| QA-13: imágenes de 6000 x 6000 | Alta | Exige la memoria real de un dispositivo |
| QA-15: tocar la carátula | Media | Es de pantalla |
| QA-16: TalkBack | Media | Se revisa lo que la pantalla expone a accesibilidad, no la voz |
| QA-17: tema, giro y poco alto | Media | Es de aspecto |
