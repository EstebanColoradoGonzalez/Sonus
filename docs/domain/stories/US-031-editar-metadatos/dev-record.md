# Dev Agent Record — Historia #031: Editar los metadatos ID3 de una pista

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** "Editar información", en el menú "⋮" de cada pista, abre un formulario con título, artista, álbum, género, número, año y tipo. Al guardar se escribe el archivo (MP3, M4A, FLAC y Ogg Vorbis) y la biblioteca se actualiza. En otros formatos solo se cambia el tipo.
- **Cobertura de QA:** 23/25 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-16 | Media | Es de pantalla. En el emulador, la opción es la última en un álbum y aparece en una búsqueda; faltan "Podcasts", "Música" y la pista no reproducible |
  | QA-23 | Media | Es de pantalla y motor. En el emulador, marcar como "Podcast" la pista que suena no la corta; falta volver a "Música" |

- **Cobertura parcial:** los fallos de QA-11, el escaneo de QA-13 y la carpeta que no responde de QA-12c se simulan. QA-14 se prueba con un archivo dejado a medias, no con un proceso terminado. De QA-20 se prueban la espera y la reserva, no el sonido. QA-08 y QA-21 se prueban en el `ViewModel`, no en la pantalla. No se midieron los 500 ms de QA-01.
- **Emulador (Android 15, versión de depuración, sin audio):**
  - Guardar en MP3 y en un FLAC con extensión .mp3, con el audio, la carátula, el artista del álbum y "5/12" intactos (QA-01, parte de QA-02 y QA-24).
  - Número fuera de rango, giro y "Seguir editando" (parte de QA-07 y QA-08; "Descartar" no se pulsó).
  - Pista actual sonando y después de detener (QA-09, sin pausa ni cola terminada), Opus (QA-10) y archivo borrado (QA-12a).
  - Proceso terminado antes de escribir, con la edición recién registrada y después de escribir, con un FLAC de 129 MB: al abrir, archivo y biblioteca coinciden y no quedan copias (QA-14). Un corte en plena escritura no se pudo distinguir: el archivo ya tenía los datos nuevos.
  - Editar la pista siguiente mientras suena otra, y saltar a ella mientras se guarda: espera, suena y no se omite (QA-20).
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 943 pruebas unitarias, 0 fallos. Después del recorrido en el emulador solo se reordenó `readId3Texts`, sin cambiar lo que hace, y cambiaron pruebas.
- **Pruebas instrumentadas:** ejecutadas las 87 de `:core:data`; pasan 85, incluidas todas las de esta historia. Fallan 2 de `CatalogBrowseDaoTest`, las mismas que registraron US-029 y US-030.
- **Por probar en un dispositivo, en este orden:** QA-20 y QA-02 escuchando, QA-11 a y b, QA-23, QA-06, QA-16 y una carpeta en tarjeta de memoria (QA-12c).
- **Antes de publicar la aplicación:** JAudioTagger es LGPL y exige incluir el aviso de su licencia. Sonus aún no tiene dónde mostrarlo.

## Cambios en comportamiento existente

- Un escaneo ya no cambia el tipo ni la fecha de alta de las pistas registradas.
- El año se lee ahora también en FLAC, Ogg y MP3 con ID3v2.4, y los textos con tildes de los MP3 ya no dependen de lo que adivine Android. Las pistas ya escaneadas lo toman cuando su archivo cambie o se vuelvan a agregar.
- El motor no abre ningún archivo hasta comprobar, al abrir la app, si quedó alguna edición a medias.
- Guardar necesita espacio libre para dos copias del archivo.
- El SDD §1 (organización por metadatos) todavía nombra el tipo de contenido entre las etiquetas del archivo; la historia no lo incluía entre los cambios.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `app (main)`: `MetadataModule.kt` | Inyección de la edición |
| ~ | `app (main)`: `SonusApplication.kt`, `PlayerRequestOutcome.kt`, `SonusNavHost.kt`, `SonusRoute.kt` | Destino del formulario, avisos y recuperación al abrir |
| ~ | `app (pruebas)`: `PlayerRequestOutcomeTest.kt` | La notificación no cierra el formulario |
| + | `core/data (main)`: `EditErrorMapper.kt`, `PendingTagEdit.kt`, `StorageFullException.kt`, `TagEditJournal.kt`, `TagEditJournalImpl.kt`, `TagEditTransaction.kt`, `AudioFormat.kt`, `AudioFormatDetector.kt`, `Id3Texts.kt`, `Mp3Frame.kt`, `TagStreams.kt`, `TagWriterDataSource.kt`, `TagWriterDataSourceImpl.kt`, `TagYear.kt`, `AudioFileDataSource.kt`, `AudioFileDataSourceImpl.kt`, `MetadataEditorImpl.kt` | Orquestación, registro de recuperación, escritura de etiquetas, formato por contenido y lectura propia de ID3 |
| ~ | `core/data (main)`: `Id3DataSource.kt`, `Id3DataSourceImpl.kt`, `CatalogSynchronizer.kt`, `TrackDao.kt`, `SafPermissionGatewayImpl.kt`, `DefaultDispatcherProvider.kt` | Año y textos correctos, aplicar una edición y permiso de escritura |
| + | `core/data (pruebas)`: `tone.flac`, `tone.m4a`, `tone.mp3`, `tone.ogg`, `tone_opus.ogg`, `TagEditJournalImplTest.kt`, `TagWriterDataSourceImplTest.kt`, `EditErrorMapperTest.kt`, `EditFakes.kt`, `AudioFormatDetectorTest.kt`, `Id3TextsTest.kt`, `TagYearTest.kt`, `MetadataEditorImplTest.kt` | Tonos generados para las pruebas; cada formato, recuperación, orden de comprobaciones y fallos |
| ~ | `core/data (pruebas)`: `build.gradle.kts`, `CatalogSynchronizerTest.kt`, `ScanFakes.kt` | Dependencia, edición en la biblioteca y dobles |
| + | `core/domain (main)`: `MetadataCommand.kt`, `EditableTrack.kt`, `TagField.kt`, `TagRules.kt`, `LibraryWriteLock.kt`, `MetadataEditor.kt`, `TrackFileReservation.kt`, `EditTrackTagsUseCase.kt`, `LoadEditableTrackUseCase.kt`, `RecoverInterruptedEditsUseCase.kt` | Reglas de los campos, puertos, turno de escritura y casos de uso |
| ~ | `core/domain (main)`: `DomainError.kt`, `ContentType.kt`, `DispatcherProvider.kt`, `SafPermissionGateway.kt`, `ScanLibraryUseCase.kt` | Errores nuevos y espera del escaneo |
| + | `core/domain (pruebas)`: `TagRulesTest.kt`, `LibraryWriteLockTest.kt`, `FakeMetadataEditor.kt` | Reglas de los campos, turno y doble del editor |
| ~ | `core/domain (pruebas)`: `FakeSafPermissionGateway.kt`, `ScanLibraryUseCaseTest.kt` | Permiso de escritura y espera |
| + | `feature/library (main)`: `EditTrackCommand.kt`, `EditTrackFields.kt`, `EditTrackScreen.kt`, `EditTrackUiEvent.kt`, `EditTrackUiState.kt`, `EditTrackViewModel.kt` | Formulario |
| ~ | `feature/library (main)`: `LibraryRows.kt`, `LibraryScreen.kt`, `TrackOptionsMenu.kt`, `strings.xml` | Opción del menú y textos |
| + | `feature/library (pruebas)`: `EditTrackViewModelTest.kt` | Estados del formulario |
| ~ | `feature/settings (main)`: `SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Errores nuevos en sus `when` |
| + | `service/playback (main)`: `PlaybackFileReservation.kt`, `QueueFileCoordinator.kt` | Reserva de archivos y pista en uso |
| ~ | `service/playback (main)`: `ExoPlayerCreation.kt`, `Media3SkipEngine.kt`, `NowPlayingPublisher.kt`, `PlaybackService.kt`, `SkipEngine.kt` | Esperar el archivo, olvidar lo leído y publicar los datos nuevos |
| + | `service/playback (pruebas)`: `PlaybackFileReservationTest.kt`, `QueueFileCoordinatorTest.kt` | Espera, reserva y pista en uso |
| ~ | `service/playback (pruebas)`: `FakeSkipEngine.kt` | Operación nueva |
| ~ | Documentos y configuración: `README.md`, `Sonus/gradle/libs.versions.toml`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Librería, contratos, modelo y arquitectura; también RF-02, RF-04, glosario y SDD §2.2, §3 y §4.1 |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Android leía "Álbum" como "羖bum" en un MP3, aunque la etiqueta declarara su alfabeto. La prueba de concepto no lo detectó | `Id3DataSourceImpl.kt`, `Id3Texts.kt` | Corregido: Sonus lee esos textos por sí mismo |
| Un error de la base de datos podía salir del editor como excepción y cerrar la app (§4.3) | `MetadataEditorImpl.kt` | Corregido |
| Sin espacio, no poder registrar la vuelta atrás impedía reponer el original | `TagEditJournalImpl.kt` | Corregido: el original se repone igual |
| Pruebas con hilos y reloj reales, *mock* de un valor, varios comportamientos por prueba y nombres (§5) | Varias pruebas | Corregido |
| `singletons` con estado mutable (§4.2) | `PlaybackFileReservation.kt`, `MetadataEditorImpl.kt` | Se mantiene: la reserva debe existir antes que el servicio de reproducción y sobrevivirle |
| Captura fuera de la capa de datos (§4.3) | `PlaybackFileReservation.kt` | Se mantiene: traduce la interrupción a lo que Media3 espera |
| Error dentro del `UiState` (§4.2) | `EditTrackUiState.kt` | Se mantiene: la historia pide un mensaje fijo hasta cambiar un campo, no un aviso de una vez |
| Sin *builders* de prueba (§5.3), puerto fuera de `:core:data` y otros usos con precedente en el proyecto | Varios | Se mantienen, como en las historias anteriores |

**Revisar primero:** `TagEditTransaction.kt` y `TagEditJournalImpl.kt`, que protegen los archivos del Oyente; después `PlaybackFileReservation.kt`. No hay migración de datos.

`git status` muestra también cambios en `Sonus/core/domain/bin/`, que no son parte de la historia: es la copia antigua, que alguna herramienta actualiza sola.
