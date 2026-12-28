# Refinamiento Técnico — Historia #043: Cambiar la carátula de una pista o de un álbum

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Funciones análogas:** US-031 para guardar en el archivo (`MetadataEditorImpl`, `TagEditTransaction`, `EditTrackViewModel`). US-040 para mostrar la carátula (`ArtworkImage`). US-038 para un diálogo de la biblioteca con su propio `ViewModel` (`DeleteFileDialog`). US-003 para un trabajo largo con avance (`ScanStateEmitter`, `LibraryScanWorker`).

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Prueba de concepto (ADR-004)

Hecha el 2026-12-28 fuera del repositorio, en la JVM, con JAudioTagger 3.0.1 en modo Android y los tonos de las pruebas. Se releyó con la misma librería; **falta comprobar que Android lee la imagen**, que es la tarea T1.

| Resultado | Consecuencia |
|---|---|
| MP3, M4A, FLAC y OGG: de dos imágenes a una nueva de 514 KB, idéntica byte a byte, y después a ninguna. El título y la duración no cambian | JAudioTagger sirve |
| En modo Android, crear la imagen en FLAC y OGG falla con `UnsupportedOperationException`: la librería intenta medirla | Darle una imagen que ya trae sus medidas. Con eso funciona |
| ID3v1 no admite imágenes y lanza una excepción | Tocar solo ID3v2 |
| Al quitar la imagen, los MP3, M4A y FLAC conservan su tamaño: el hueco queda en blanco, sin restos de la imagen | Se acepta. Otra carátula aprovecha el hueco |

## Decisiones de diseño

1. **La imagen se prepara al elegirla, no al guardar:** se abre, se endereza, se pone sobre blanco y se comprime (RN-03, RN-04). Así la vista previa es lo que se guardará, el fallo sale en el momento (Escenario 9) y no se depende del permiso temporal del selector.
2. **La orientación la resuelve `ImageDecoder` desde Android 9,** que también abre HEIC. En Android 8 y 8.1 no existe: se usa `BitmapFactory` con `ExifInterface`, los dos de la plataforma.
3. **La imagen elegida vive en memoria** (1 MB como máximo). Solo el formulario guarda además una copia en el almacenamiento privado, para recuperarla si Android cierra Sonus. Se borra al guardar o descartar, y al abrir Sonus sin nada que recuperar (RN-14).
4. **El formulario pasa a recordar lo escrito tras un cierre del proceso** (`SavedStateHandle`). Hoy solo sobrevive al giro.
5. **La carátula entra en la misma transacción que las etiquetas** (RN-07): `EditTags` lleva también el cambio de carátula. La copia editada se rechaza si Android no lee en ella la imagen nueva, o si aún lee alguna al quitarla.
6. **El álbum es un bucle en el dominio sobre la edición de una pista,** con el turno de `LibraryWriteLock` tomado de principio a fin, como hace `ScanLibraryUseCase`. El editor ofrece una edición "con el turno ya tomado". "Detener" se mira entre archivos.
7. **Qué se cambia lo decide un plan calculado en el dominio:** pistas que entran y excluidas con su motivo. Mientras el diálogo está abierto sigue a la biblioteca y al reproductor; al confirmar se congela (RN-11). Al guardar cada archivo, la última palabra la tiene la reserva del motor, así que una pista que pasa a ser la actual tampoco se cambia.
8. **El estado del cambio de un álbum no vive en la pantalla,** sino en un objeto único, como el del escaneo. Así el avance y el resultado se ven al volver, aunque Android haya destruido la pantalla (RN-16).
9. **Un trabajo de WorkManager acompaña al cambio, sin hacerlo:** solo espera a que termine. Evita que Android congele Sonus o duerma el procesador en segundo plano. Si el proceso muere, al relanzarse no encuentra nada en curso y termina, así que los archivos que faltaban no se cambian solos (Escenario 11).
10. **La imagen de Sonus es un dibujo vectorial en `:core:ui`,** redibujado a partir de `logo.png`. `ArtworkImage` deja de recibir el nombre, que solo servía para la inicial.

## Interpretaciones a confirmar

1. **Imagen de Sonus:** el logotipo (la nota blanca en su círculo rojo) centrado sobre el recuadro gris actual, igual en claro y en oscuro. La "S" del boceto se toma como esquemática.
2. **Si Android cierra Sonus mientras se elige la imagen de un álbum, hay que empezar de nuevo.** La historia solo pide recuperar el formulario, y la biblioteca vuelve hoy a su inicio en ese caso.
3. **Si la pista actual cambia con la confirmación abierta, el número y el aviso se actualizan.** Si ya no queda ninguna que cambiar, el diálogo se cierra con "Ninguna pista de este álbum se puede cambiar ahora".
4. **Una pista con varios motivos muestra uno,** en este orden: reproductor, no reproducible, formato.
5. **Al quitar la carátula, la pista actual sin carátula no se menciona,** ni en la confirmación ni en el resultado: no habría cambiado.
6. **WorkManager limita cada trabajo a unos 10 minutos.** Pasado ese tiempo con otra aplicación delante, Android puede pausar el cambio, que sigue al volver a Sonus. Ningún archivo queda a medias.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `TagEditTransaction`, `TagEditJournal`, `EditErrorMapper` | Se reutilizan; `prepare` recibe también la carátula | Copia, vuelta atrás y recuperación (RN-07, RN-09) |
| `MetadataEditor`, `MetadataEditorImpl`, `MetadataCommand.EditTags`, `EditableTrack` | Se amplían | Comprobaciones, reserva y formulario |
| `TagWriterDataSource` | Se amplía | Escribir y quitar la imagen |
| `LibraryWriteLock`, `TrackFileReservation` | Se reutilizan | RN-11 a RN-13 |
| `BrowseCatalogUseCase`, `ObserveNowPlayingUseCase` | Se reutilizan | Pistas del álbum sin la búsqueda (RN-08) y pista actual |
| `ArtworkImage`, `ArtworkLoader`, `decodeArtwork` | Se reutilizan; se añade dibujar una imagen aún sin guardar | Vista previa en el formulario y en la confirmación |
| `ArtworkInitial` y su prueba | Se eliminan | Los sustituye la imagen de Sonus |
| `ArtworkChange`, `PreparedArtwork` (dominio) | Se crean | Poner o quitar. Los usan la pista y el álbum |
| `ArtworkPreparer` (puerto), `ArtworkPreparerImpl`, `PrepareArtworkUseCase` | Se crean | RN-02 a RN-04. Los usan la pista y el álbum |
| `ArtworkDraftRepository` y su `Impl` | Se crean | Copia recuperable del formulario (RN-14) |
| `AlbumArtworkPlan`, `AlbumArtworkReport`, `AlbumArtworkState`, `AlbumArtworkCoordinator` y casos de uso | Se crean | Plan, bucle, avance y resultado del álbum |
| `AlbumArtworkWorker` | Se crea en `:service:indexer` | Decisión 9 |
| `DomainError.ImageUnreadable` (`ERR_IMAGE_UNREADABLE`) | Se crea | Escenario 9 |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Impl`, `Worker`, `Coordinator`, `ViewModel` | §2.3 | T2 a T10 |
| Puertos en el dominio; `:feature` no usa `:core:data`; `:core:ui` no conoce el dominio | §4.1 | T2 a T10 |
| Estado inmutable; avisos fuera del estado; `when` exhaustivo | §4.2 | T5, T8 a T10 |
| Errores como valores, capturados solo en datos | §4.3 | T3, T4 |
| 3A, *builders*, *fakes*; la JVM no toca archivos reales | §5 | T1, T11 a T14 |

El objeto único de la decisión 8 tiene estado, como `ScanStateEmitter`: es su único dueño y solo expone un `StateFlow`.

## Tareas

**Comprobación previa**

- [x] T1: escribir, sustituir y quitar la imagen en los cuatro formatos, y leerla con Android en el emulador, con 1 MB y con varias imágenes. **Si un formato falla, se detiene y se consulta al PO** — `TagWriterDataSource.kt`, `TagWriterDataSourceImpl.kt`, `TagWriterDataSourceImplArtworkTest` (cubre: QA-01, QA-03, QA-16)

**Dominio**

- [x] T2: cambio de carátula, imagen preparada, puertos, error nuevo y sus textos en los `when` existentes — `ArtworkChange.kt`, `PreparedArtwork.kt`, `ArtworkPreparer.kt`, `ArtworkDraftRepository.kt`, `MetadataCommand.kt`, `EditableTrack.kt`, `MetadataEditor.kt`, `DomainError.kt`, casos de uso
- [x] T5: plan, bucle con avance y "Detener", y resultado de un álbum — `AlbumArtworkPlan.kt`, `AlbumArtworkReport.kt`, `AlbumArtworkState.kt`, `AlbumArtworkCoordinator.kt`, casos de uso

**Datos**

- [x] T3: abrir, enderezar, reducir y comprimir la imagen; copia recuperable y su limpieza — `ArtworkPreparerImpl.kt`, `ArtworkEncoding.kt`, `ArtworkDraftRepositoryImpl.kt`
- [x] T4: carátula dentro de la transacción, comprobación de la copia y edición con el turno tomado — `TagEditJournalImpl.kt`, `TagEditTransaction.kt`, `MetadataEditorImpl.kt`

**Segundo plano y aplicación**

- [x] T6: trabajo que acompaña al cambio, inyección y limpieza al abrir — `AlbumArtworkWorker.kt`, módulos de `:app`, `MainActivity.kt`

**Pantallas**

- [x] T7: imagen de Sonus en lugar de la inicial, y dibujar una imagen sin guardar — `ic_artwork_default.xml`, `ArtworkImage.kt`, `LibraryRows.kt`, `QueueScreen.kt`, `MiniPlayerBar.kt`, `FullPlayerScreen.kt`; se elimina `ArtworkInitial.kt`
- [x] T8: carátula en el formulario, selector, y recuperación de lo escrito — `EditTrackArtwork.kt`, `EditTrackFields.kt`, `EditTrackViewModel.kt`, `EditTrackUiState.kt`, `EditTrackCommand.kt`, `EditTrackUiEvent.kt`, `EditTrackScreen.kt`
- [x] T9: botón y menú del álbum, sin "Sin álbum" — `AlbumArtworkButton.kt`, `LibraryScreen.kt`
- [x] T10: confirmación, avance, resultado y avisos del álbum — paquete `presentation.artwork`, `LibraryEventsEffect.kt`, `LibraryUiEvent.kt`, `strings.xml`

**Pruebas**

- [x] T11: dominio, en la JVM (cubre: QA-04 a QA-08, QA-12, QA-17, QA-18, QA-21, QA-23, QA-24)
  - Plan: actual, no reproducible, formato, sin carátula al quitar, búsqueda y sin definir.
  - Bucle: avance, fallos por pista, detener a mitad y en la última, actual que cambia, turno ocupado y escaneo que espera.
- [x] T12: datos, en la JVM — carátula con etiquetas y tipo, todo o nada con cada fallo, pista actual, edición con el turno tomado, y tamaño y calidad (cubre: QA-09, QA-11, QA-15)
- [x] T13: pantallas, en la JVM — formulario: elegir, quitar, descartar, fallo que conserva la imagen, imagen que no sirve y recuperación; álbum: menú, "Sin álbum", confirmación, singular, avance, resultado y avisos (cubre: QA-02, QA-04 a QA-10, QA-17, QA-19, QA-24, QA-26)
- [x] T14: instrumentadas — imagen real con orientación, lugar, transparencia, mucho detalle y dañada, también por la vía de Android 8; registro con carátula, recuperación y sin restos (cubre: QA-10, QA-12, QA-15, QA-16, QA-22)
- [x] T15: recorrido en el emulador, con el tope de 10 minutos, en este orden: QA-01, QA-04, QA-13, QA-20, QA-08, QA-26. QA-08 quedó sin comprobar: ver `dev-record.md`

**Documentos**

- [x] T16: las diferencias que enumera `historia.md` — SDD, `requirements_specification.md`, `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

Se prueban las reglas de cada caso. Lo que sigue depende de la pantalla, del motor real o de un teléfono; lo que no quepa en T15 queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: verla en otra aplicación y en los cinco lugares | Alta | Es de pantalla y exige otra aplicación |
| QA-02, QA-08: giro, tocar fuera y volver atrás | Alta | El proyecto no tiene pruebas de interfaz de estas pantallas |
| QA-06: que el sonido no se corte | Alta | Exige el motor real |
| QA-12: cierre a la fuerza durante la escritura | Alta | Exige terminar el proceso. Se prueba con un archivo dejado a medias |
| QA-13: aspecto en claro y oscuro, y lector de pantalla | Alta | Es de aspecto |
| QA-14: selector en Android 8 y permisos | Alta | El emulador es Android 15. El manifiesto sí se comprueba al compilar |
| QA-20: la cola llega a la pista que se guarda | Alta | Exige el motor real. La espera ya tiene pruebas en `PlaybackFileReservationTest` |
| QA-25: pantalla apagada u otra aplicación un minuto | Media | Depende de cómo cada teléfono limita el segundo plano |
