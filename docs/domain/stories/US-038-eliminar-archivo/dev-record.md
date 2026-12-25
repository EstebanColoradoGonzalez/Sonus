# Dev Agent Record — Historia #038: Eliminar físicamente un archivo con confirmación explícita

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** cada pista de la biblioteca, también la "No reproducible", se puede eliminar del dispositivo desde su menú, tras un diálogo que dice qué archivo es y de cuántas playlists saldrá. Se borra el archivo, después sale de la biblioteca y al final de la cola, sin cambiar el estado de la sesión.
- **Cobertura de QA:** 21/22 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-20 | Media | Es de la lista en pantalla. Se recorrió completo en el emulador |

- **Cobertura parcial:** QA-02, la lectura en pantalla del diálogo, y QA-21, el giro, solo se comprobaron en el emulador. De QA-19 solo se automatizó el escaneo posterior.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1137 pruebas unitarias, 0 fallos.
- **Emulador (Android 15, MP3 reales por SAF):** recorridos QA-01 a QA-10, QA-13, QA-14, QA-16 y QA-19 a QA-22, y el caso a) de QA-11, sin cierres de Sonus en los casos. De QA-06 se probaron a) a d), con una llamada simulada; de QA-10, a) a c). El fallo de la biblioteca y el borrado lento se provocaron con disparadores en la base.
- **Pruebas instrumentadas de `:core:data`:** 144 ejecutadas, con las 8 nuevas en verde. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban antes. El APK de pruebas era anterior a los últimos ajustes: mover un objeto dentro de `TrackDeletionTest` y el tipo que devuelve `fileNameOf`, que esas pruebas no usan.
- **Sin ejecutar en la aplicación, solo con pruebas simuladas:** QA-11 b), c) y d) (escaneo o edición en curso, y almacenamiento que rechaza el borrado o no responde), QA-06 e), QA-10 d), QA-12, QA-15, QA-17 y QA-18. En QA-11 a) se vio el mensaje, pero no el reintento con el permiso devuelto. En QA-05 no se esperó al final de la pista ni se desactivó el aleatorio. No se midieron los 500 ms ni el segundo de RN-09, y la búsqueda de QA-02 con un nombre ilegible (G) se vio solo sin permiso.
- **Por probar en un dispositivo, en este orden:** 1) eliminar la pista que suena desde una tarjeta de memoria; 2) retirar la tarjeta y tratar de eliminar; 3) eliminar durante un escaneo largo.

## Cambios en comportamiento existente

- La pista "No reproducible" tiene menú en toda la biblioteca, no solo en las playlists.
- El candado de la cola vive ahora en `PlaybackTrackWithdrawal`, no en `PlaybackService`. Todo lo que cargue o cambie la cola debe usar ese.
- `DomainError` tiene dos valores nuevos, `ConfirmationRequired` y `CatalogNotUpdated`, que obligan a cada `when` que lo recorre.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `LibraryModule.kt` | Enlaza los dos puertos nuevos |
| + | `core/data (main)`: `FileSystemGatewayImpl.kt` | Eliminación completa, en el orden de RN-06 |
| ~ | `core/data (main)`: `CatalogSynchronizer.kt`, `PlaylistDao.kt`, `TrackDao.kt`, `AudioFileDataSource.kt`, `AudioFileDataSourceImpl.kt`, `PlaylistRepositoryImpl.kt` | Purga de una pista con sus huérfanos; número de playlists; borrado y nombre del archivo por SAF |
| + | `core/data (pruebas)`: `TrackDeletionTest.kt`, `FileSystemGatewayImplTest.kt` | Purga sobre Room, y orden y fallos de la eliminación |
| ~ | `core/data (pruebas)`: `TrackBuilder.kt`, `EditFakes.kt`, `PlaylistRepositoryImplTest.kt` | Dimensiones de la pista, fakes ampliados y conteo de playlists |
| + | `core/domain (main)`: `FileSystemGateway.kt`, `TrackWithdrawal.kt`, `CountPlaylistsWithTrackUseCase.kt`, `DeleteFileUseCase.kt`, `GetTrackFileNameUseCase.kt` | Puertos y casos de uso |
| ~ | `core/domain (main)`: `LibraryCommand.kt`, `DomainError.kt`, `PlaylistRepository.kt`, `TrackFileReservation.kt` | Orden, errores, conteo y reserva para eliminar |
| + | `core/domain (pruebas)`: `DeleteFileBuilder.kt`, `FakeFileSystemGateway.kt`, `DeleteFileUseCaseTest.kt` | Guardia de la confirmación |
| ~ | `core/domain (pruebas)`: `FakePlaylistRepository.kt` | Conteo de playlists de una pista |
| + | `feature/library (main)`: `DeleteFileCommand.kt`, `DeleteFileDialog.kt`, `DeleteFileUiState.kt`, `DeleteFileViewModel.kt` | Diálogo de confirmación y su estado |
| ~ | `feature/library (main)`: `LibraryEventsEffect.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `TrackActions.kt`, `TrackRow.kt`, `EditTrackFields.kt`, `strings.xml` | Opción del menú, avisos, textos y errores nuevos |
| + | `feature/library (pruebas)`: `TrackOptionsTest.kt`, `DeleteFileViewModelTest.kt` | Opciones por pista y lista, y estado del diálogo |
| ~ | `feature/settings (main)`: `SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Errores nuevos en sus `when` |
| + | `service/playback (main)`: `PlaybackTrackWithdrawal.kt` | Purga la biblioteca y el motor en un solo turno |
| ~ | `service/playback (main)`: `PlaybackFileReservation.kt`, `PlaybackService.kt`, `TrackRemovalCoordinator.kt` | Saca todas las copias; reserva el archivo; candado compartido |
| + | `service/playback (pruebas)`: `PlaybackTrackWithdrawalTest.kt` | La actual, otra pista, copias, bordes y restauración, sobre los coordinadores reales |
| ~ | `service/playback (pruebas)`: `FakeActivePlaybackDao.kt`, `PlaybackFileReservationTest.kt`, `PlayerUnderTest.kt` | Purga de una pista, reserva y candado inyectable |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Diferencias de `historia.md`, componentes nuevos y `ERR_CATALOG_NOT_UPDATED` |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| `fileNameOf` devolvía `null` en vez de un `OperationResult` al fallar | `FileSystemGateway.kt`, `FileSystemGatewayImpl.kt` | Corregido |
| Dos pruebas con dos comportamientos cada una | `PlaylistRepositoryImplTest.kt`, `PlaybackTrackWithdrawalTest.kt` | Separadas |
| Orden de los miembros de una clase | `EditFakes.kt`, `FakeActivePlaybackDao.kt`, `TrackDeletionTest.kt`, `PlaybackTrackWithdrawalTest.kt` | Corregido |
| `PlaybackTrackWithdrawal` sin sufijo `Impl`, fuera de `:core:data` y con estado mutable | `PlaybackTrackWithdrawal.kt` | Se conserva: sigue a `PlaybackFileReservation`, porque el motor vive en el servicio |
| `Command` en presentación, `uiState.value` sin Turbine, `if … else` de una línea, errores sin `ErrorMapper`, mocks de dos puertos y nombre de `TrackDeletionTest` | Varios | Se conservan: son patrones ya extendidos en el proyecto |

**Revisar primero:** `TrackRemovalCoordinator.removeCopies` y `FileSystemGatewayImpl.deleteReserved`, que deciden qué suena y en qué orden se borra.
