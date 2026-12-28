# Refinamiento Técnico — Historia #046: Conservar el tipo de cada pista en su archivo

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Funciones análogas:** US-031 para escribir un archivo todo o nada (`MetadataEditorImpl`, `TagEditTransaction`, `TagEditJournalImpl`). US-044 para un trabajo que no pertenece a ninguna pantalla y empieza al abrir Sonus (`LibraryUpdateCoordinator`, `LibraryUpdateWorker`).

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Prueba de concepto

Hecha el 2026-12-28 en el computador, fuera del repositorio, con JAudioTagger 3.0.1 y los tonos de las pruebas. Repetida en Android, en las pruebas instrumentadas (T11).

| Resultado | Consecuencia |
|---|---|
| `SONUS_TYPE` se escribe, se reemplaza sin duplicarse y se quita en MP3, M4A, FLAC y OGG. Las demás etiquetas siguen ahí | Se usa la librería actual |
| Un MP3 con ID3v2.2 o 2.4 conserva su versión al guardarse | La lectura debe entender las tres versiones, no solo 2.3 y 2.4 como `Id3Texts` |
| En M4A el dato va dentro de `moov`, que puede estar al final del archivo | La lectura salta el audio sin leerlo |

## Decisiones de diseño

1. **Lectura propia y en una sola pasada.** Recorre solo las cabeceras y salta el resto: marco `TXXX` (`TXX` en 2.2) en MP3, `----:com.apple.iTunes:SONUS_TYPE` en M4A, y comentario Vorbis en FLAC y OGG. JAudioTagger exigiría copiar cada archivo.
2. **La biblioteca manda y los pendientes solo dicen "falta escribirlo".** El tipo que se escribe se toma de la biblioteca en ese momento, así que el último cambio gana solo (RN-06).
3. **Los pendientes son un archivo por pista en el almacenamiento privado sin copia de seguridad** (`noBackupFilesDir`), como las ediciones a medias. En Room irían en la copia de Android (RN-07). Se anota el pendiente antes de cambiar la biblioteca: un cierre entre ambos pasos no pierde nada. Se descartan los de pistas que ya no están.
4. **Un pendiente se resuelve comparando con el archivo.** Si ya coinciden, se olvida sin escribir, también con la pista sonando (RN-06). Solo se olvida si la biblioteca sigue teniendo el tipo que se escribió.
5. **Guardar solo el tipo se separa de escribirlo.** Lo primero cambia la biblioteca y cierra el formulario. Lo segundo lo hace `TypeWriteCoordinator`, de uno en uno, y no pertenece a ninguna pantalla.
6. **Tres resultados:** escrito, en el reproductor o fallido. "En el reproductor" se reintenta cuando cambia la pista actual, que el dominio ya observa. "Fallido" no se reintenta hasta abrir Sonus o volver a guardar (RN-05).
7. **`LibraryWriteLock` gana un turno de fondo.** Quien escribe un tipo ocupa los archivos, pero no el turno del Oyente: lo que él pida espera al archivo en curso y pasa delante de los demás tipos. Guardar solo el tipo comprueba ese turno sin esperar a los archivos (RN-08).
8. **Toda escritura de un archivo lleva su tipo pendiente,** también la carátula de un álbum. El registro de recuperación distingue el tipo que cambia la biblioteca del que solo va al archivo; así, recuperar una escritura de fondo no pisa un tipo elegido después (Escenario 10).
9. **La copia editada se comprueba también por su tipo** antes de tocar el archivo original.
10. **Con Sonus oculto, un trabajo de WorkManager acompaña la escritura,** como en US-043 y US-044: Android podría congelar la aplicación con el archivo a medias.

## Interpretaciones a confirmar

1. **"Abrir Sonus" es también volver a él** desde otra aplicación, como en US-044. Con un archivo que falla siempre, hay un intento cada vez que se vuelve.
2. **La actualización automática cede el turno a los tipos,** como a las órdenes del Oyente, y sigue después. Si no, un tipo podría esperar minutos.
3. **Al terminar la cola, la última pista sigue siendo la actual** (US-031): su tipo se escribe al detener o al poner otra.
4. **Si el archivo no se puede leer al guardar solo el tipo,** se supone editable y queda pendiente. Hoy el formulario ya lo supone.
5. **Si al escribir se descubre que el archivo ya no existe,** la pista queda "No reproducible", como en US-031, y conserva su pendiente.
6. **Editar otra etiqueta de una pista "Sin definir"** cuyo archivo trae un tipo puesto por otra aplicación la clasifica, porque Sonus vuelve a leer el archivo (RN-04).

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `TagEditTransaction`, `TagEditJournal` | Se reutilizan; reciben el tipo para el archivo | RN-09 |
| `TagWriterDataSourceImpl` | Se amplía con la etiqueta propia | Único lugar que conoce la librería |
| `AudioFileDataSource`, `Id3DataSourceImpl` | Se amplían con la lectura del tipo | La usan el escaneo, la comprobación de la copia y la comparación |
| `TagStreams.kt` | Se reutiliza | Lectura y salto de bytes |
| `CatalogSynchronizer` | Se ajusta | Adoptar el tipo del archivo en las "Sin definir" sin pendiente |
| `MetadataEditorImpl` | Se amplía: escribir un tipo pendiente | Ya tiene reserva, permisos y recuperación |
| `PlaybackController.observeNowPlaying`, `trackInPlayerId` | Se reutilizan | Saber cuándo cambia la pista actual, sin ampliar el motor |
| `LibraryWriteLock` | Se amplía | Decisión 7 |
| Lectura del tipo (`SonusType.kt` y uno por formato) | Se crea | Decisión 1 |
| `PendingTypeStore` | Se crea | Decisión 3 |
| `TrackTypeRepository` (puerto) e implementación, `TypeFileState` | Se crean | Cambiar el tipo, pendientes y estado para el formulario |
| `TypeWriteCoordinator`, `ObserveTypeFileStateUseCase` | Se crean | Decisiones 5 y 6, y Escenario 7 |
| `TypeWriteKeeper`, `WorkManagerTypeWriteKeeper`, `TypeWriteWorker` | Se crean | Decisión 10 |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Impl`, `Coordinator`, `Repository`, `Worker`, `State` | §2.3 | T1 a T8 |
| Puertos en el dominio, sin Android; `:feature` no usa `:core:data` | §4.1 | T1 a T8 |
| Estado inmutable con un único dueño; `when` exhaustivo; `Dispatchers` inyectados | §4.2 | T4 a T8 |
| Errores como valores, capturados solo en datos | §4.3 | T2 a T5 |
| 3A, *builders*, *fakes*; la JVM no toca archivos reales | §5 | T9 a T12 |

## Tareas

**Datos (`:core:data`)**

- [x] T1: leer `SONUS_TYPE` en los cuatro formatos y usarlo al leer una pista — `id3/SonusType.kt` y lectores por formato, `Id3DataSourceImpl.kt`, `AudioFileDataSource.kt`
- [x] T2: escribirlo, quitarlo y comprobarlo en la copia — `TagWriterDataSource.kt`, `TagWriterDataSourceImpl.kt`, `TagEditJournal.kt`, `TagEditJournalImpl.kt`, `TagEditTransaction.kt`
- [x] T3: guardar los pendientes y adoptar el tipo del archivo en las "Sin definir" — `PendingTypeStore.kt`, `CatalogSynchronizer.kt`
- [x] T4: cambiar solo el tipo, escribir un pendiente, y llevarlo con cualquier otro guardado — `TrackTypeRepositoryImpl.kt`, `MetadataEditorImpl.kt`

**Dominio y servicios**

- [x] T5: puertos, estado del tipo y turno de fondo — `TrackTypeRepository.kt`, `MetadataEditor.kt`, `TypeFileState.kt`, `LibraryWriteLock.kt`
- [x] T6: cuándo se escribe, y el trabajo que acompaña con Sonus oculto — `TypeWriteCoordinator.kt`, `EditTrackTagsUseCase.kt`, `ObserveTypeFileStateUseCase.kt`, `TypeWriteWorker.kt`

**Pantalla y aplicación**

- [x] T7: texto bajo "Tipo", que cambia con el formulario abierto, y texto del formato no editable — `EditTrackViewModel.kt`, `EditTrackUiState.kt`, `EditTrackFields.kt`, `strings.xml`
- [x] T8: inyección y aviso de que Sonus se abre o se oculta — `MetadataModule.kt`, `SonusAppViewModel.kt`

**Pruebas**

- [x] T9: lectura en la JVM, con bytes construidos: cada formato y versión, valores, mayúsculas, archivos cortados y marcas de otras aplicaciones (cubre: QA-10, QA-11)
- [x] T10: dominio y datos en la JVM, con *fakes*: turno, reintentos, cambio durante la escritura, fallos, permiso y pendientes olvidados (cubre: QA-05, QA-06, QA-07, QA-08, QA-09, QA-13, QA-14, QA-15, QA-18, QA-19, QA-20)
- [x] T11: instrumentadas: escribir y leer en cada formato, ID3v1, sin tocar lo demás; adopción en la biblioteca y fecha de alta (cubre: QA-01, QA-02, QA-03, QA-04, QA-12, QA-16, QA-17)
- [x] T12: formulario: textos y su desaparición (cubre: QA-05, QA-06, QA-08)
- [x] T13: medir cuánto alarga la lectura de cada archivo. Se midió en el computador, no en el emulador: como máximo 0,25 ms y 18 KB leídos por archivo, también con uno de 143 MB. Falta medirlo en un teléfono
- [x] T14: recorrido en el emulador, 10 minutos como máximo: QA-01, QA-05, QA-02 y QA-09. Intentado dos veces: falló el guion y no se completó ningún caso. Quedan por probar en un teléfono

**Documentos**

- [x] T15: las diferencias que enumera `historia.md` — `requirements_specification.md`, `system_definition_document.md`, `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

Las reglas tienen prueba. Lo que sigue se intenta en el emulador, y lo que no quepa queda para un teléfono.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-02: reinstalar de verdad | Alta | Se prueba que una pista nueva toma el tipo de su archivo, no la reinstalación |
| QA-03: otro teléfono | Alta | Exige dos dispositivos; para Sonus es un archivo nuevo |
| QA-05 y QA-15: que el sonido no se corte | Alta | Exige oírlo. Se prueban la espera y la reserva |
| QA-09: cierre real a mitad de la escritura | Alta | Se prueba desde el registro guardado, no con un proceso terminado |
| QA-06 (a): almacenamiento lleno | Alta | Se simula el error |
