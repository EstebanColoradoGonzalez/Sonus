# Refinamiento Técnico — Historia #038: Eliminar físicamente un archivo con confirmación explícita

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Funciones análogas:** US-037 para el diálogo (`DeletePlaylistViewModel`, `DeletePlaylistDialog`). US-031 para el orden de las comprobaciones y el turno con el escaneo (`MetadataEditorImpl`). US-021 para sacar la pista del motor (`TrackRemovalCoordinator`).

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **`FileSystemGateway` dirige la eliminación, y `DeleteFileUseCase` solo exige la confirmación.** Son los nombres que ya fija la arquitectura. La implementación sigue el orden de RN-06 y, como al editar, termina aunque quien la pidió ya no exista.
2. **Orden: archivo, biblioteca, motor.** Si falla el archivo, nada cambia (RN-05). Si falla la biblioteca, la transacción se deshace y el motor no se ha tocado, así que la pista sigue sonando (Escenario 11).
3. **La cola se lee antes de purgar.** La cascada borra los lugares de la pista, y sin esa lectura no se sabría cuál la sigue. La siguiente se elige después de purgar, por si la reproducción avanzó mientras tanto, y sin contar las otras copias (RN-09).
4. **El candado de la cola pasa a vivir fuera del servicio.** Hoy lo crea `PlaybackService`. Si Sonus restaurara la sesión justo durante la purga, el motor podría cargar la pista ya eliminada. Con un candado que existe siempre, la restauración espera (RN-10).
5. **El archivo se reserva mientras se elimina, también si es el de la pista actual.** El motor no intenta abrirlo entre el borrado y la purga, y no aparece un aviso de pista omitida (RN-09). Lo que ya suena no se corta, porque su archivo sigue abierto.
6. **Sin sesión cargada, `SessionPointerKeeper` conserva el lugar.** Es lo que ya ocurre al escanear, y la restauración aplica US-030 (RN-06).
7. **Si el borrado falla, se comprueba otra vez si el archivo existe.** Si ya no está, se trata como ausente (Escenario 9) y no como un fallo.
8. **Dos errores nuevos:** `ConfirmationRequired`, ya previsto en el contrato, y `CatalogNotUpdated` (`ERR_CATALOG_NOT_UPDATED`), para el Escenario 11. Con `StorageIo` no se distinguiría de un archivo que no se pudo borrar. El archivo ausente devuelve `FileUnavailable` con la pista ya purgada, como dice `TRG-FILE-01`.
9. **Una edición interrumpida de la pista se recupera antes de borrar.** Si no se puede, sus copias se descartan una vez borrado el archivo.
10. **El diálogo no espera el nombre del archivo.** Se abre con el número de playlists, que sale de Room, y el nombre aparece al leerlo. Así un almacenamiento lento no retrasa la apertura (500 ms).

## Interpretaciones a confirmar

1. **Si no se puede leer en cuántas playlists está la pista,** el diálogo no se abre y aparece el aviso "No se pudo eliminar el archivo. Inténtalo de nuevo". La historia no prevé este fallo, y abrirlo mostraría un número falso.
2. **Si Android cierra Sonus en segundo plano con el diálogo abierto, no vuelve a aparecer,** como en US-037. No se elimina nada. Al girar la pantalla se conserva.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| Cascada de `Track`, `SessionPointerKeeper`, `LibraryWriteLock`, `SafDataSource.isMissing`, `SafPermissionGateway.hasWritePermission`, `MetadataEditor.recoverInterrupted` | Se reutilizan | Cubren la purga, el turno y las comprobaciones |
| `CatalogSynchronizer`, `TrackDao` | Se amplían | Purga de una sola pista, con sus huérfanos |
| `AudioFileDataSource` | Se amplía | Borrar un archivo y leer su nombre |
| `TagEditTransaction` | Se reutiliza | Descartar las copias pendientes |
| `TrackFileReservation`, `PlaybackFileReservation` | Se amplían | Reservar también el archivo de la pista actual |
| `TrackRemovalCoordinator`, `PlaybackService` | Se amplían | Sacar todas las copias, con las reglas de US-021 |
| `PlaylistRepository`, `PlaylistDao` | Se amplían | Número de playlists de una pista |
| `TrackRow`, `TrackActions`, `LibraryUiEvent`, `LibraryEventsEffect`, `LibraryScreen` | Se amplían | Opción, avisos y diálogo |
| `FileSystemGateway`, `FileSystemGatewayImpl`, `DeleteFileUseCase` | Se crean | `TRG-FILE-01` |
| `CountPlaylistsWithTrackUseCase`, `GetTrackFileNameUseCase` | Se crean | Datos del diálogo |
| `TrackWithdrawal` (puerto) y `PlaybackTrackWithdrawal` | Se crean | Purgar la biblioteca y el motor como un solo cambio, con el candado de la decisión 4 |
| `DeleteFileCommand`, `DeleteFileUiState`, `DeleteFileViewModel`, `DeleteFileDialog` | Se crean | Un estado por interacción |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Impl`, `Coordinator`, `ViewModel`, `UiState` | §2.3 | T1 a T7 |
| Puertos en el dominio; `:feature` no usa `:core:data` | §4.1 | T1 a T7 |
| Estado inmutable; avisos fuera del estado; `when` exhaustivo; una transacción; E/S en un *dispatcher* inyectado | §4.2 | T2 a T7 |
| Errores como valores, capturados solo en datos; `confirmed = true` obligatorio | §4.3 | T1, T3 |
| 3A, *builders*, *fakes*; Room en `androidTest` | §5 | T8 a T11 |

## Tareas

**Dominio y datos**

- [x] T1: orden, errores, puertos y casos de uso — `LibraryCommand.kt`, `DomainError.kt`, `FileSystemGateway.kt`, `TrackWithdrawal.kt`, `TrackFileReservation.kt`, `PlaylistRepository.kt`, `DeleteFileUseCase.kt`, `CountPlaylistsWithTrackUseCase.kt`, `GetTrackFileNameUseCase.kt`; y los `when` de `DomainError` en `EditTrackFields.kt`, `SourceFoldersViewModel.kt` y `SettingsSourceFoldersViewModel.kt`
- [x] T2: borrar el archivo y leer su nombre por SAF; purgar una pista; contar sus playlists — `AudioFileDataSource.kt`, `AudioFileDataSourceImpl.kt`, `TrackDao.kt`, `CatalogSynchronizer.kt`, `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`
- [x] T3: eliminación completa, en el orden de RN-06 — `FileSystemGatewayImpl.kt`, `LibraryModule.kt`

**Motor (`:service:playback`)**

- [x] T4: sacar todas las copias de una pista, conservando el estado de la sesión — `TrackRemovalCoordinator.kt`
- [x] T5: purga coordinada con el motor, candado compartido y reserva del archivo — `PlaybackTrackWithdrawal.kt`, `PlaybackFileReservation.kt`, `PlaybackService.kt`

**Pantalla (`:feature:library`)**

- [x] T6: diálogo de confirmación con su estado — `DeleteFileCommand.kt`, `DeleteFileUiState.kt`, `DeleteFileViewModel.kt`, `DeleteFileDialog.kt`, `strings.xml`
- [x] T7: opción del menú, también en las pistas "No reproducible", y avisos — `TrackRow.kt`, `TrackActions.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryEventsEffect.kt`

**Pruebas**

- [x] T8: dominio — rechazo sin confirmación, y fallo sin reintento — `DeleteFileUseCaseTest`, `DeleteFileBuilder`, `FakeFileSystemGateway`, `FakePlaylistRepository` (cubre: QA-01, QA-11, QA-15)
- [x] T9: datos, en la JVM — orden de los pasos, cada fallo, varios a la vez, archivo ausente, fallo de la biblioteca con reintento, pista fuera del catálogo y edición interrumpida — `FileSystemGatewayImplTest`, `PlaylistRepositoryImplTest` (cubre: QA-01, QA-10, QA-11, QA-12, QA-13, QA-17)
- [x] T10: datos, instrumentadas sobre Room — playlists, huérfanos, punto de escucha, cola y sesión guardadas, número de playlists, fallo real que no cambia nada, y escaneo posterior — `TrackDeletionTest` (cubre: QA-02, QA-04, QA-13, QA-14, QA-18, QA-19)
- [x] T11: motor — la actual en cada estado, con copias, repetición y aleatorio; otra pista; única de la cola; purga que falla; podcasts; toques pendientes; y restauración durante la purga — `TrackRemovalCoordinatorTest`, `PlaybackTrackWithdrawalTest`, `PlaybackFileReservationTest` (cubre: QA-05, QA-06, QA-07, QA-08, QA-10, QA-13, QA-18, QA-22)
- [x] T12: pantalla, en el `ViewModel` — abrir sin eliminar, nombre que tarda o no se lee, cancelar, éxito, cada mensaje, reintento, pulsaciones repetidas y un solo aviso; y las opciones del menú según la pista y la lista — `DeleteFileViewModelTest`, `TrackOptionsTest` (cubre: QA-01, QA-02, QA-03, QA-09, QA-10, QA-11, QA-13, QA-16, QA-17, QA-21)
- [x] T13: recorrido en el emulador, con archivos reales, más las pruebas instrumentadas de `:core:data` (cubre: QA-01 a QA-22, lo que se pueda provocar)

**Documentos**

- [x] T14: las diferencias que enumera `historia.md`, los componentes nuevos y `ERR_CATALOG_NOT_UPDATED` — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz en `:feature:library`, y las unitarias no usan SAF ni el motor real. Lo que sigue se intenta en el emulador (T13), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: archivo borrado de verdad, y los demás intactos | Alta | Exige un proveedor SAF real. Se prueba que se pide borrar solo ese archivo |
| QA-02: textos, 100 caracteres, horizontal y 500 ms | Alta | Es de pantalla. Se prueban los datos que recibe el diálogo |
| QA-03: volver atrás y tocar fuera | Alta | Es de pantalla. Las dos envían la misma orden que "Cancelar", que sí se prueba |
| QA-05, QA-06: que el sonido no se corte, y menos de 1 segundo | Alta | Exige el motor real y su archivo abierto. **Es el riesgo principal:** se comprueba primero en el emulador |
| QA-08: controles del sistema | Alta | Los retira Media3. Se prueba que la sesión se cierra |
| QA-09: posición de la opción en pantalla | Alta | Es de pantalla. Se prueba la lista de opciones |
| QA-14: cierre forzado | Alta | Las pruebas usan una base en memoria |
| QA-19: proceso terminado a mitad | Media | No se puede provocar en el momento exacto. Se prueba que el escaneo quita la pista |
| QA-20: vista vacía, desplazamiento y búsqueda | Media | Es de pantalla. No necesita cambios: las filas ya se identifican por `id` |
| QA-21: giro de la pantalla | Media | Es de pantalla. Se prueba que el estado vive en el `ViewModel` |
