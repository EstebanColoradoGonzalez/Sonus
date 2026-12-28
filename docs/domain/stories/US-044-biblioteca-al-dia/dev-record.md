# Dev Agent Record — Historia #044: Mantener la biblioteca al día sin escanear a mano

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** Sonus mantiene la biblioteca al día sin que el Oyente lo pida: al abrirlo, al agregar una carpeta y cuando algo cambia con Sonus en pantalla o sonando. No quita pistas de una carpeta que no se pudo leer entera, no lee archivos a medio copiar y cede el turno a cualquier orden del Oyente.
- **Cobertura de QA:** 20/22 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-13 | Alta | Solo se prueba que `MediaStore` no se lee y que no hay permisos de audio. Falta copiar un audio fuera de las carpetas fuente |
  | QA-20 | Media | Exige el motor real |

- **Cobertura parcial:** QA-01, QA-02 y QA-03, los tiempos en un Xiaomi, por USB y con la pantalla apagada. QA-04, la búsqueda escrita. QA-05, la biblioteca vacía y la primera configuración. QA-06, QA-07 y QA-21, simulados con el reloj de las pruebas. QA-08 y QA-09, con respuestas simuladas del sistema. QA-11, solo se midió quitar una carpeta.
- **Verificación:** `verificar.py completo` en verde el 2026-12-28 sobre el código entregado: pruebas, lint, detekt, ktlint, arquitectura y APK.
- **Instrumentadas:** en el emulador (Android 15), 193 ejecutadas, sin fallos nuevos y con 2 ya conocidos.
- **Recorrido en el emulador (6,3 de 10 minutos):** pasan los seis casos previstos.

  | Caso | Resultado |
  |---|---|
  | QA-01 | Una canción entra en 3,8 s |
  | QA-02 | Copiada con Sonus cerrado, entra 3,3 s después de abrirlo |
  | QA-03 | El título nuevo aparece en 3,0 s y conserva identidad y fecha de alta. La borrada sale en 1,4 s |
  | QA-04 | Con 5000 pistas y música sonando, llegan 150 en 12,5 s y salen en 1,0 s. La fila de arriba no se mueve y el sonido sigue |
  | QA-05 | Agregar una carpeta con 300 pistas: "Actualizando tu biblioteca…" y todas dentro en 14 s |
  | QA-11 | Quitar una carpeta durante una actualización: 0,4 s. Sus pistas no vuelven y la actualización termina |

  El recorrido se hizo antes de añadir `SafDataSourceImplTest`; el código de la aplicación no cambió después.
- **Por probar en un dispositivo, en este orden:** QA-08 (retirar la tarjeta), QA-09 a) (quitar el permiso), QA-01 por USB y con la pantalla apagada en HyperOS, QA-07 (200 MB), QA-06 (500 canciones), QA-11 (guardar, eliminar y carátula), QA-05 (biblioteca vacía y primera configuración), QA-13, QA-20 y QA-21.
- **Límite aceptado por el usuario:** si otra aplicación reescribe un archivo por su ruta sin decírselo a Android, no hay aviso. El cambio se recoge al volver a abrir Sonus (RN-15).

## Cambios en comportamiento existente

- **Escaneo manual:** una carpeta que no se lee ya no lo interrumpe: conserva sus pistas y el resumen la nombra. Tampoco lee archivos a medio copiar. El aviso aparece en cuanto se pulsa.
- **Guardar, eliminar y cambiar carátulas:** solo se rechazan por un escaneo manual u otro guardado, no por la actualización automática.
- **Quitar una carpeta:** espera a que termine un guardado o un escaneo manual.
- **"Carpetas Fuente":** desaparece "Hay contenido nuevo pendiente de escanear".
- **Lista en su primera fila:** lo que entra antes de ella queda encima, sin desplazar la lista. Es lo que pide el Escenario 4, pero una canción nueva puede no verse hasta subir.
- **Prueba de arquitectura `NoMediaStoreTest`:** prohibía nombrar `MediaStore` en todo el proyecto. Ahora lo permite solo en `MediaStoreChangeSource`, y comprueba que esa clase no lee nada de ahí.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `MainActivity.kt`, `CatalogModule.kt`, `SonusAppViewModel.kt` | Avisa de que Sonus se ve o se oculta, e inyección |
| ~ | `app (pruebas)`: `NoMediaStoreTest.kt`, `SonusAppViewModelTest.kt` | Excepción única para el aviso de `MediaStore`, y visibilidad |
| + | `core/data (main)`: `FolderContent.kt`, `TrackLocation.kt`, `FileStamp.kt`, `FolderListing.kt`, `MediaStoreChangeSource.kt`, `FileSettling.kt` | Carpeta leída entera o no, archivo completo y aviso de cambios |
| ~ | `core/data (main)`: `CatalogSynchronizer.kt`, `TrackDao.kt`, `TrackFingerprint.kt`, `SafDataSource.kt`, `SafDataSourceImpl.kt`, `CatalogRepositoryImpl.kt` | Borrado por carpeta y por grupos, y actualización por tandas |
| + | `core/data (pruebas)`: `TrackPurge.kt`, `SafDataSourceImplTest.kt`, `MediaStoreChangeSourceTest.kt`, `SettableTimeProvider.kt`, `FileSettlingTest.kt` | Pruebas nuevas |
| ~ | `core/data (pruebas)`: `CatalogSynchronizerTest.kt`, `CatalogBrowseDaoTest.kt`, `PlaylistDeletionTest.kt`, `PlaylistTracksTest.kt`, `SavedSessionTest.kt`, `TrackDeletionTest.kt`, `ScanFakes.kt`, `CatalogRepositoryImplTest.kt` | Adaptadas y ampliadas |
| + | `core/domain (main)`: `LibraryUpdateState.kt`, `WaitingFiles.kt`, `LibraryChangeSource.kt`, `LibraryUpdateKeeper.kt`, `LibraryUpdateCoordinator.kt`, `ObserveLibraryUpdateUseCase.kt`, `UpdateLibraryWhileVisibleUseCase.kt`, `UpdateLibraryWithFolderUseCase.kt` | Coordinador, estado, puertos y casos de uso |
| ~ | `core/domain (main)`: `ScanSummary.kt`, `CatalogRepository.kt`, `LibraryWriteLock.kt`, `CompleteOnboardingUseCase.kt`, `RemoveSourceFolderUseCase.kt`, `RescanLibraryUseCase.kt`, `ScanLibraryUseCase.kt` | Turno que cede, carpetas no leídas y cambios pendientes |
| + | `core/domain (pruebas)`: `FakeLibraryChangeSource.kt`, `LibraryUpdates.kt`, `LibraryUpdateCoordinatorTest.kt` | Dobles y pruebas del coordinador |
| ~ | `core/domain (pruebas)`: `FakeCatalogRepository.kt`, `LibraryWriteLockTest.kt`, `CompleteOnboardingUseCaseTest.kt`, `RemoveSourceFolderUseCaseTest.kt`, `RescanLibraryUseCaseTest.kt`, `ScanLibraryUseCaseTest.kt` | Adaptadas y ampliadas |
| + | `feature/library (main)`: `AnchoredListState.kt`, `ContentOrder.kt` | La lista mantiene su fila |
| ~ | `feature/library (main)`: `EmptyMessage.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `ScanProgressOverlay.kt`, `ScanProgressUiState.kt`, `ScanProgressViewModel.kt`, `strings.xml` | Biblioteca vacía y carpetas no leídas en el resumen |
| + | `feature/library (pruebas)`: `AnchoredIndexTest.kt` | Pruebas nuevas |
| ~ | `feature/library (pruebas)`: `EmptyMessageTest.kt`, `LibraryViewModelTabsTest.kt`, `LibraryViewModelTest.kt`, `ScanProgressViewModelTest.kt` | Adaptadas y ampliadas |
| + | `feature/settings (main)`: `LibraryUpdateUseCases.kt` | Agrupa los casos de uso |
| ~ | `feature/settings (main)`: `SettingsSourceFoldersScreen.kt`, `SettingsSourceFoldersUiState.kt`, `SettingsSourceFoldersViewModel.kt`, `strings.xml` | Avisos de actualización y de carpeta no leída |
| ~ | `feature/settings (pruebas)`: `SettingsSourceFoldersViewModelTest.kt` | Adaptadas y ampliadas |
| + | `service/indexer (main)`: `LibraryUpdateWorker.kt`, `WorkManagerLibraryUpdateKeeper.kt` | Acompaña la actualización si Sonus se oculta |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/domain/definition/system_definition_document.md`, `docs/domain/definition/requirements_specification.md` | Documentos actualizados |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Un archivo en espera que ya no había que leer provocaba revisiones sin fin | `FileSettling.kt`, `CatalogRepositoryImpl.kt` | Corregido, con prueba |
| Los fallos de lectura de QA-09 solo se probaban con un doble | `SafDataSourceImplTest.kt` | Corregido: siete pruebas |
| Comentarios en español, fases mezcladas y colecciones mutables expuestas en pruebas | Varias pruebas | Corregido |
| Implementación de un puerto sin `Impl` (§2.3) | `MediaStoreChangeSource.kt` | No aplicado: nombra la plataforma, como dice el plan aprobado |
| Captura de `RuntimeException` (§4.3) | `SafDataSourceImpl.kt` | No aplicado: el proveedor vive en otro proceso y puede lanzar cualquiera. Igual que `presenceOf`, de US-029 |
| Traducción de `SQLiteException` sin `ErrorMapper` (§4.3) | `CatalogRepositoryImpl.kt` | No aplicado: es un solo caso, como estaba antes |
| Instrumentadas sin acentos graves y objetos sin *builder* (§5.2, §5.3) | Pruebas | No aplicado: es la convención de las pruebas que ya había |
| Reglas con dos lecturas: `catch` de cancelación, estado privado en *singletons*, orden de imports | Varios | No aplicado: `ktlint` y `detekt` lo aceptan |

**Revisar primero:** `CatalogSynchronizer.purgeMissing` y `SafDataSourceImpl.listAudioFiles`, que deciden cuándo se quita una pista. Después, `LibraryWriteLock.yielding` y `LibraryUpdateCoordinator`.
