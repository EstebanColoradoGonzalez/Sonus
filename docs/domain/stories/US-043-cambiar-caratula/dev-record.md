# Dev Agent Record — Historia #043: Cambiar la carátula de una pista o de un álbum

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** "Editar información" muestra la carátula y permite cambiarla por una imagen del teléfono o quitarla. "Carátula del álbum" hace lo mismo en todas las pistas de un álbum, con confirmación, avance, "Detener" y la lista de las que no cambiaron. Donde no hay carátula se ve la imagen de Sonus en lugar de la inicial.
- **Cobertura de QA:** 23/26 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-13 | Alta | Es de aspecto. En el emulador se vio en claro en las listas; faltan oscuro, "Cola", pantalla completa, la imagen dañada y el lector de pantalla |
  | QA-14 | Alta | El manifiesto no pide permisos nuevos. El selector en Android 8 exige ese teléfono |
  | QA-25 | Media | Exige un teléfono con la pantalla apagada u otra aplicación delante |

- **Cobertura parcial:** se prueban las reglas, no la pantalla. De QA-02 y QA-08 faltan el giro, tocar fuera y volver atrás. De QA-12 se prueba un archivo dejado a medias, no un proceso terminado mientras escribe. De QA-06 no se escuchó que el sonido siga.
- **Emulador (Android 15, versión de depuración, sin audio), con MP3 reales:**
  - Cambiar la de una pista sin carátula: se ve antes de guardar, el archivo no cambia hasta "Guardar", queda con una sola imagen y no sobra ninguna copia (QA-01, solo MP3 y sin otra aplicación).
  - Cambiar la de un álbum de tres pistas, una de ellas de 150 MB (QA-04).
  - Pasar a la pista grande mientras se guarda: espera, suena y no se marca como no reproducible (QA-20).
  - Terminar el proceso con una imagen elegida: al volver siguen la imagen y el título escrito; al abrir de nuevo tras forzar el cierre no queda copia (QA-26).
  - **QA-08 no se pudo comprobar:** el guion dejó en el reproductor la pista grande, que por eso quedó fuera, y el cambio terminó antes de "Detener". Se agotó el tope de 10 minutos
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1287 pruebas unitarias, 0 fallos. Después del recorrido en el emulador cambiaron la lectura de imágenes en Android 8, desde dónde se abre la vista previa, `PreparedArtwork` y pruebas
- **Pruebas instrumentadas:** 185 ejecutadas con el código final, sin fallos nuevos. Fallan 2 que ya fallaban antes (`CatalogBrowseDaoTest`)
- **Por probar en un dispositivo, en este orden:** QA-08 con un álbum de archivos grandes, girando y volviendo atrás; QA-01 en M4A, FLAC y OGG, vistos en otra aplicación; QA-06 escuchando; QA-25 con la pantalla apagada; QA-13 en oscuro y con el lector; QA-14 en Android 8
- **Límites conocidos:**
  - Al quitar la carátula, un MP3, M4A o FLAC puede conservar su tamaño: el hueco queda en blanco y no contiene la imagen.
  - Con otra aplicación delante, Android puede pausar el cambio de un álbum pasados unos 10 minutos; sigue al volver (interpretación aprobada).
  - Si Android cierra Sonus mientras se elige la imagen de un álbum, hay que empezar de nuevo (interpretación aprobada)

## Cambios en comportamiento existente

- Sin carátula ya no se ve la inicial ni "♪" (US-040), sino la imagen de Sonus, en toda la aplicación.
- El formulario de una pista recupera lo escrito si Android cierra Sonus. Antes solo sobrevivía al giro.
- El cambio de un álbum ocupa el turno de los archivos hasta terminar: un escaneo espera, y guardar o eliminar se rechaza mientras tanto. US-044 debe contar con ello.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `MainActivity.kt`, `ArtworkModule.kt`, `SonusAppViewModel.kt` | Inyección y limpieza de la copia al abrir |
| ~ | `app (pruebas)`: `SonusAppViewModelTest.kt` | Limpieza al abrir |
| + | `core/data (main)`: `ArtworkEncoding.kt`, `ArtworkPreparerImpl.kt`, `ImageFileDecoding.kt`, `ArtworkDraftRepositoryImpl.kt` | Preparar la imagen y guardar la copia del formulario |
| ~ | `core/data (main)`: `TagEditJournal.kt`, `TagEditJournalImpl.kt`, `TagEditTransaction.kt`, `TagWriterDataSource.kt`, `TagWriterDataSourceImpl.kt`, `MetadataEditorImpl.kt` | Carátula dentro de la misma transacción que las etiquetas |
| + | `core/data (pruebas)`: `ArtworkPreparerImplTest.kt`, `TagWriterDataSourceImplArtworkTest.kt`, `ArtworkDraftRepositoryImplTest.kt`, `ArtworkEncodingTest.kt` | Límites de tamaño, orientación, datos de la foto, imagen dañada, cuatro formatos y copia |
| ~ | `core/data (pruebas)`: `TagEditJournalImplTest.kt`, `EditFakes.kt`, `MetadataEditorImplTest.kt` | Carátula en la transacción, en el doble y en la recuperación |
| + | `core/domain (main)`: `AlbumArtworkEntry.kt`, `AlbumArtworkPlan.kt`, `AlbumArtworkReport.kt`, `AlbumArtworkState.kt`, `ArtworkChange.kt`, `PreparedArtwork.kt`, `UnchangedReason.kt`, `UnchangedTrack.kt`, `AlbumArtworkKeeper.kt`, `ArtworkDraftRepository.kt`, `ArtworkPreparer.kt`, `AlbumArtworkCoordinator.kt`, `ChangeAlbumArtworkUseCase.kt`, `DiscardArtworkDraftUseCase.kt`, `DismissAlbumArtworkResultUseCase.kt`, `KeepArtworkDraftUseCase.kt`, `ObserveAlbumArtworkPlanUseCase.kt`, `ObserveAlbumArtworkStateUseCase.kt`, `PrepareArtworkUseCase.kt`, `RestoreArtworkDraftUseCase.kt`, `StopAlbumArtworkUseCase.kt` | Plan, bucle, avance y resultado del álbum, puertos y casos de uso |
| ~ | `core/domain (main)`: `MetadataCommand.kt`, `DomainError.kt`, `EditableTrack.kt`, `NowPlayingState.kt`, `MetadataEditor.kt` | Orden, error nuevo y pista en el reproductor |
| + | `core/domain (pruebas)`: `AlbumArtworkPlanBuilder.kt`, `TestDispatcherProvider.kt`, `AlbumArtworkPlanTest.kt`, `AlbumArtworkCoordinatorTest.kt`, `ChangeAlbumArtworkUseCaseTest.kt`, `ObserveAlbumArtworkPlanUseCaseTest.kt` | Plan, bucle, turno y casos de uso |
| ~ | `core/domain (pruebas)`: `FakeMetadataEditor.kt`, `FakePlaybackController.kt`, `TrackViewBuilder.kt` | Edición con el turno tomado, estado del motor y pistas configurables |
| + | `core/ui (main)`: `ic_artwork_default.xml` | Imagen de Sonus |
| - | `core/ui (main)`: `ArtworkInitial.kt` | La inicial ya no se usa |
| ~ | `core/ui (main)`: `ArtworkImage.kt`, `ArtworkLoader.kt`, `LocalArtworkLoader.kt` | Imagen de Sonus, y dibujar una imagen sin guardar |
| - | `core/ui (pruebas)`: `ArtworkInitialTest.kt` | La inicial ya no se usa |
| ~ | `core/ui (pruebas)`: `ArtworkLoaderTest.kt` | Imagen sin guardar |
| + | `feature/library (main)`: `AlbumArtworkButton.kt`, `AlbumArtworkCommand.kt`, `AlbumArtworkConfirmation.kt`, `AlbumArtworkDialogs.kt`, `AlbumArtworkUiState.kt`, `AlbumArtworkUseCases.kt`, `AlbumArtworkViewModel.kt`, `EditTrackArtwork.kt`, `EditTrackArtworkUseCases.kt`, `EditTrackDraft.kt` | Botón, menú y diálogos del álbum; carátula del formulario y su recuperación |
| ~ | `feature/library (main)`: `LibraryEventsEffect.kt`, `LibraryNode.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `TrackRow.kt`, `DeleteFileDialog.kt`, `EditTrackCommand.kt`, `EditTrackFields.kt`, `EditTrackScreen.kt`, `EditTrackUiEvent.kt`, `EditTrackUiState.kt`, `EditTrackViewModel.kt`, `strings.xml` | Formulario, avisos, menú del álbum y textos |
| + | `feature/library (pruebas)`: `AlbumArtworkDialogsTest.kt`, `AlbumArtworkViewModelTest.kt`, `LibraryNodeTest.kt`, `ArtworkUseCaseDoubles.kt`, `EditTrackViewModelArtworkTest.kt`, `EditableTrackBuilder.kt` | Formulario, álbum, textos del resultado y su *builder* |
| ~ | `feature/library (pruebas)`: `TrackViewBuilder.kt`, `EditTrackViewModelAlbumTest.kt`, `EditTrackViewModelTest.kt` | Dependencia nueva del formulario y carátula en el *builder* |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `MiniPlayerBar.kt`, `QueueScreen.kt` | Sin el nombre, que solo servía para la inicial |
| ~ | `feature/settings (main)`: `SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Error nuevo en su `when` |
| + | `service/indexer (main)`: `AlbumArtworkWorker.kt`, `WorkManagerAlbumArtworkKeeper.kt` | Trabajo que mantiene el proceso durante el cambio |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `requirements_specification.md`, `system_definition_document.md`, `README.md` y `emulador.py` | Contratos, modelo, ADR, requisitos y definición del sistema |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| En Android 8 ninguna imagen se podía abrir: medirla devuelve `null` y se tomaba por un fallo | `ImageFileDecoding.kt` | Corregido. Lo encontró la prueba instrumentada |
| La confirmación podía verse un instante con cero pistas | `AlbumArtworkViewModel.kt` | Corregido |
| Al cerrar el formulario, una copia a medio guardar podía quedar después de borrarla | `EditTrackViewModel.kt` | Corregido: espera a que termine |
| `Dispatchers` fijo en un composable (§5.1) y modelo que no era `data class` (§4.2) | `ArtworkImage.kt`, `PreparedArtwork.kt` | Corregidos |
| Fases, `runTest`, *builder*, dobles de casos de uso, nombres y lugar de las pruebas (§3.2, §5) | Pruebas nuevas | Corregidos |
| La copia del formulario no devuelve `OperationResult` (§4.3) | `ArtworkDraftRepository.kt` | Se mantiene: si falla, la imagen sigue en el formulario y no hay nada que decir. `ArtworkRepository` ya hace lo mismo |
| Puerto implementado fuera de `:core:data` y sin `Impl` (§2.3, §4.1) | `WorkManagerAlbumArtworkKeeper.kt` | Se mantiene: igual que `WorkManagerScanScheduler` |
| Objeto único con estado en el dominio (§4.2) | `AlbumArtworkCoordinator.kt` | Se mantiene: decisión 8 del plan aprobado |
| Error `WARNING` mostrado como aviso pasajero (§4.3) | `EditTrackScreen.kt` | Se mantiene: lo pide la historia |
| `Flow` del dominio probado sin Turbine (§5.1) | `ObserveAlbumArtworkPlanUseCaseTest.kt` | Se mantiene: el módulo no la usa |

**Revisar primero:** `AlbumArtworkCoordinator.kt` (el bucle y el turno), `TagWriterDataSourceImpl.kt` (qué imágenes se borran) y `EditTrackDraft.kt` (la recuperación).
