# Dev Agent Record — Historia #046: Conservar el tipo de cada pista en su archivo

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** al elegir "Música" o "Podcast", Sonus lo guarda también dentro del archivo, en la etiqueta `SONUS_TYPE`, y las pistas nuevas entran con el tipo de su archivo. El tipo cambia al momento en la biblioteca y el archivo se escribe después, sin bloquear la pantalla. Si no se puede, queda pendiente, se reintenta al abrir Sonus y el formulario lo dice.
- **Cobertura de QA:** las reglas de los 20 casos tienen pruebas automatizadas. **Ningún caso se ha recorrido completo en la aplicación.**
- **Cobertura parcial:**

  | Caso | Prioridad | Qué falta |
  |---|---|---|
  | QA-01 | Alta | Hacerlo desde el formulario y con un M4B. La escritura en los cuatro formatos y con ID3v1 sí se probó en Android |
  | QA-02, QA-03, QA-04 | Alta | Reinstalar o llevar los archivos a otro teléfono. Se prueba que una pista nueva toma el tipo de su archivo |
  | QA-05, QA-15 | Alta | Que el sonido no se corte y que se escriba al cambiar de pista, con el motor real |
  | QA-06 | Alta | Sin espacio y sin permiso de verdad: se simulan |
  | QA-09 | Alta | Cerrar Sonus a mitad de la escritura. Se prueba desde el registro que deja |
  | QA-14, QA-16, QA-17, QA-18 | Media y Baja | Quitar carpetas, mover archivos y actualizar la aplicación de verdad |

- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1404 pruebas unitarias, 0 fallos.
- **Incidencias de la verificación:** el primer intento lo detuvo el sistema por falta de memoria. En el segundo, `lint` se cayó por un fallo interno al analizar `MiniPlayerScaffoldTest.kt`, que esta historia no toca; al repetirlo pasó.
- **Instrumentadas:** en el emulador (Android 15), 207 ejecutadas, sin fallos nuevos y con 2 ya conocidos. Se ejecutaron antes de corregir los hallazgos de la revisión; esas correcciones no tocan lo que prueban.
- **Recorrido en el emulador (5,9 de 10 minutos): sin resultado.** Se intentó dos veces con QA-01, QA-02, QA-05 y QA-09, y las dos falló el guion, no Sonus. Sí se vio que la configuración inicial, el primer escaneo, la entrada automática de un archivo nuevo y el formulario siguen funcionando.
- **Coste de leer el tipo:** medido solo en el computador, 0,25 ms y 18 KB como máximo por archivo, también con un MP3 de 143 MB. En Android, a través de SAF, está sin medir.
- **Por probar en un dispositivo, en este orden:** QA-01, QA-05, QA-09, QA-02, QA-15, QA-06, QA-04, QA-03, el tiempo del primer escaneo con la biblioteca real, y QA-14, QA-16, QA-17 y QA-18.

## Cambios en comportamiento existente

- **Guardar solo el tipo:** ya no espera al archivo, y también se puede con la pista en el reproductor. Se sigue rechazando durante un escaneo pedido por el Oyente u otro guardado.
- **Escaneos:** una pista "Sin definir" y sin tipo pendiente toma el de su archivo cuando este se vuelve a leer. Las demás conservan el suyo.
- **Guardar etiquetas o carátula, también desde un álbum:** escribe a la vez el tipo pendiente de esa pista.
- **Actualización automática:** cede el turno también a la escritura de tipos.
- **Formato no editable:** cambia su texto, que ahora avisa de que el tipo se pierde al reinstalar.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `MetadataModule.kt`, `SonusAppViewModel.kt` | Inyección, y aviso de que Sonus se abre o se oculta |
| ~ | `app (pruebas)`: `SonusAppViewModelTest.kt` | Prueba de ese aviso |
| + | `core/data (main)`: `PendingTypeManager.kt`, `PendingTypeStore.kt`, `PendingTypeStoreImpl.kt`, `BoundedInputStream.kt`, `Id3Type.kt`, `Mp4Type.kt`, `OggPacketInputStream.kt`, `SonusType.kt`, `SonusTypeWriting.kt`, `SynchronisedInputStream.kt`, `VorbisType.kt`, `TrackTypeRepositoryImpl.kt` | Lectura propia de `SONUS_TYPE` en cada formato, su escritura y los tipos pendientes |
| ~ | `core/data (main)`: `EditErrorMapper.kt`, `PendingTagEdit.kt`, `TagEditJournal.kt`, `TagEditJournalImpl.kt`, `TagEditTransaction.kt`, `Id3DataSourceImpl.kt`, `Id3Texts.kt`, `TagStreams.kt`, `TagWriterDataSource.kt`, `TagWriterDataSourceImpl.kt`, `CatalogSynchronizer.kt`, `AudioFileDataSource.kt`, `AudioFileDataSourceImpl.kt`, `MetadataEditorImpl.kt` | El tipo va en la copia comprobada, se adopta en las "Sin definir" y se escribe con cualquier otro guardado |
| + | `core/data (pruebas)`: `PendingTypeStoreImplTest.kt`, `TagWriterDataSourceImplTypeTest.kt`, `SonusTypeTest.kt`, `TrackTypeRepositoryImplTest.kt` | Lectura con bytes construidos, escritura real en Android, pendientes y repositorio |
| ~ | `core/data (pruebas)`: `TagEditJournalImplTest.kt`, `CatalogSynchronizerTest.kt`, `TrackDeletionTest.kt`, `TrackBuilder.kt`, `EditFakes.kt`, `MetadataEditorImplTest.kt` | Adaptadas y ampliadas |
| + | `core/domain (main)`: `TypeFileState.kt`, `TrackTypeRepository.kt`, `TypeWriteKeeper.kt`, `ObserveTypeFileStateUseCase.kt`, `ObserveTypeWritingUseCase.kt`, `TypeWriteCoordinator.kt`, `WritePendingTypesWhileVisibleUseCase.kt` | Coordinador de la escritura, puertos, estado y casos de uso |
| ~ | `core/domain (main)`: `MetadataCommand.kt`, `ContentType.kt`, `LibraryWriteLock.kt`, `MetadataEditor.kt`, `EditTrackTagsUseCase.kt` | Turno de fondo, y separación entre guardar solo el tipo y editar el archivo |
| + | `core/domain (pruebas)`: `FakeTrackTypeRepository.kt`, `TypeWriteCoordinatorTest.kt` | Doble y pruebas del coordinador |
| ~ | `core/domain (pruebas)`: `FakeMetadataEditor.kt`, `LibraryWriteLockTest.kt` | Adaptadas y ampliadas |
| ~ | `feature/library (main)`: `EditTrackFields.kt`, `EditTrackUiState.kt`, `EditTrackViewModel.kt`, `strings.xml` | Texto bajo "Tipo" y texto del formato no editable |
| + | `feature/library (pruebas)`: `TypeFileStates.kt` | Doble del estado del tipo |
| ~ | `feature/library (pruebas)`: `EditTrackViewModelAlbumTest.kt`, `EditTrackViewModelArtworkTest.kt`, `EditTrackViewModelTest.kt` | Adaptadas y ampliadas |
| + | `service/indexer (main)`: `TypeWriteWorker.kt`, `WorkManagerTypeWriteKeeper.kt` | Acompaña la escritura si Sonus se oculta |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/domain/definition/requirements_specification.md`, `docs/domain/definition/system_definition_document.md` | Documentos actualizados |
| ~ | Herramientas: `movil.py`, `aprendizajes.md` | Ayudante `shows()` y tres aprendizajes |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| El estado del tipo podía leer el disco en el hilo principal (§4.2) | `TrackTypeRepositoryImpl.kt` | Corregido |
| Un fallo de Room al consultar el permiso llegaba a la pantalla (§4.3) | `TrackTypeRepositoryImpl.kt` | Corregido, con prueba |
| Objetos de prueba sin *builder*, orden de propiedades, KDoc con palabras en español y una prueba con tres acciones | Varios | Corregido |
| `EditTags` sin *builder* en una prueba (§5.3) | `TypeWriteCoordinatorTest.kt` | No aplicado: no hay ninguno en el proyecto y se crea con tres valores |
| `pendingTrackIds` devuelve vacío si la biblioteca no se puede leer (§4.3) | `TrackTypeRepositoryImpl.kt` | No aplicado: no se olvida nada y se reintenta al volver a abrir Sonus. Tiene prueba |
| Implementación de un puerto sin `Impl` y `Coordinator` en el dominio (§2.3) | `WorkManagerTypeWriteKeeper.kt`, `TypeWriteCoordinator.kt` | No aplicado: igual que los de US-043 y US-044 |
| Instrumentadas sin acentos graves, y varios dobles en `EditFakes.kt` (§5.2, §2.4) | Pruebas | No aplicado: es la convención de las pruebas que ya había |

**Revisar primero:** `LibraryWriteLock.afterOrders` y `TypeWriteCoordinator`, que deciden cuándo se escribe un archivo; `MetadataEditorImpl.writePendingType` y `PendingTypeManager`, que deciden cuándo deja de estar pendiente; y `CatalogSynchronizer`, que adopta el tipo del archivo.
