# Refinamiento Técnico — Historia #031: Editar los metadatos ID3 de una pista

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-029: `TrackAvailabilityRepositoryImpl` y `SafDataSource.isMissing` (consultar un archivo por SAF y marcar la pista), y el rechazo de archivos en `ExoPlayerCreation`. US-008: `CatalogSynchronizer` (escribir la biblioteca en una transacción). US-020: `TrackOptionsMenu` y los avisos de la biblioteca.

No cambia el esquema de Room ni se agregan permisos. **Se agrega una dependencia: JAudioTagger 3.0.1.**

## Prueba de concepto (ADR-004)

Hecha el 2026-12-24 fuera del repositorio, en el computador y en el emulador (Android 15), con un MP3, un M4A, un FLAC y un OGG Vorbis reales. Las etiquetas se verificaron con otra herramienta (mutagen) y con el lector de Android.

| Resultado | Consecuencia |
|---|---|
| JAudioTagger escribe los cuatro formatos en Android. El audio, la carátula, el artista del álbum y las etiquetas no editadas no cambian | Se adopta |
| Sus clases que usan `java.awt` y `javax.imageio` son solo de imágenes y de WMA | No se usan: la carátula está fuera de alcance |
| Por defecto escribe las tildes de un MP3 en Latin-1 y Android leyó "Ártista ń" en vez de "Ártista ñ" | Escribir siempre en Unicode: con eso se lee bien |
| No actualiza ID3v1. Al borrar una etiqueta, el valor antiguo sigue ahí para otras aplicaciones | Actualizar también ID3v1 si el archivo lo tiene |
| Si una etiqueta de FLAC tiene varios valores, solo reemplaza el primero, y Android muestra el último | Quitar todos antes de escribir |
| Al vaciar el número queda "0/12", y en FLAC un "2/12" pierde el total al cambiarlo | Tratar el total aparte (RN-02) |
| Android no da el año de un MP3 con ID3v2.4, y en FLAC y OGG lo da como fecha | Completar la lectura del año (decisión 6) |

**Alternativa descartada:** TagLib para Android (`io.github.kyant0:taglib`). Exige una versión de Kotlin posterior a la del proyecto, añade código nativo y no se puede probar en la JVM.

**Licencia:** LGPL 2.1 o posterior. Permite usarla sin publicar el código de Sonus, pero al distribuirlo hay que incluir el aviso y la licencia, y permitir sustituir la librería. Queda anotado en ADR-004; no es una revisión legal.

## Decisiones de diseño

1. **Se edita una copia y después se escribe sobre el archivo original,** que conserva su URI. En el almacenamiento privado, fuera de las copias de seguridad, se guardan el original y el editado. Antes de tocar el archivo se comprueba que la copia editada se lee y dura lo mismo.
2. **Un registro en disco permite recuperarse de un cierre** (Escenario 13). Si Sonus se cierra antes de crearlo, no ha cambiado nada. Después, al abrir se vuelve a escribir el editado completo y se actualiza la biblioteca, con el tipo. Si la escritura falla con Sonus abierto, el registro pasa a "restaurar" y se repone el original. Las copias se borran al terminar.
3. **Si el archivo no responde al recuperar** (tarjeta retirada), el registro se conserva y se reintenta al abrir, al escanear y al volver a guardar.
4. **La biblioteca cambia en una sola transacción:** etiquetas, tipo, fecha del archivo, punto de escucha y purga de artistas, álbumes y géneros. Si falla, se repone el archivo.
5. **Guardar y escanear comparten un bloqueo.** El escaneo lo espera (RN-10). Guardar no espera: si está ocupado, informa de que hay un escaneo (Escenario 12).
6. **La lectura del año se completa en `Id3DataSourceImpl`,** que también usa el escaneo: así la biblioteca no pierde el año en el siguiente escaneo. En FLAC y OGG se toma de la fecha, en MP3 con ID3v2.4 se lee de la cabecera, y de una fecha completa se toma el año.
7. **El motor reserva el archivo antes de escribirlo** (RN-09). En el hilo del motor se comprueba que no sea la pista actual, se cierra el paso a ese archivo y se descarta lo que hubiera precargado. Si la cola llega a la pista, el motor espera en "preparando". Una pista a la que se está saltando cuenta como actual.
8. **Descartar lo precargado exige cambiar el elemento en Media3,** porque con la misma URI no lo vuelve a abrir (comprobado en 1.4.1). Se conserva el orden aleatorio.
9. **El guardado no se cancela** al girar la pantalla ni al quitar Sonus de recientes; si Android cierra el proceso, actúa el registro.
10. **El formulario parte de lo que tiene el archivo,** no la biblioteca. Si no se puede leer, usa la biblioteca y la causa se informa al guardar. Se considera no editable solo si se leyó y no es de un formato de la RN-14.
11. **Marcar como podcast borra cualquier punto de escucha anterior,** además de borrarlo al dejar de serlo. Así, uno guardado en el último instante no reaparece.

## Interpretaciones a confirmar

1. **Se corrige la lectura del año (decisión 6), que la historia daba por conservada.** Sin eso, el año guardado en un FLAC, un OGG o muchos MP3 no se vería. En las pistas ya escaneadas aparece al editarlas, al cambiar su archivo o con un escaneo completo.
2. **Una fecha completa se muestra como año** ("1994-05-03" se ve "1994"). Si el Oyente no toca el campo, la fecha queda intacta; si lo cambia, se guarda solo el año.
3. **Si una etiqueta tiene varios valores,** el formulario muestra el que lee Android, y cambiarla los reemplaza todos.
4. **La capa de progreso del escaneo no cubre el formulario:** su botón "Ver biblioteca" haría perder lo escrito. El mensaje del Escenario 12 basta.
5. **Tocar la notificación con el formulario abierto no hace nada,** para no perder lo escrito.
6. **Guardar necesita espacio libre para dos copias del archivo.** Si no lo hay, se informa "Sin espacio" antes de tocar nada.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `CatalogSynchronizer` | Se amplía | Ya crea y purga artistas, álbumes y géneros. Conserva tipo y fecha de alta (RN-11) |
| `Id3DataSource` | Se amplía con el año y el formato | Única lectura para escaneo, formulario y guardado |
| `SafDataSource` | Se amplía: leer, escribir y fecha de modificación | Único acceso a archivos |
| `SafPermissionGateway` | Se amplía con el permiso de escritura | Hoy solo comprueba la lectura |
| `PlaybackProgressDao.delete`, `TrackDao.updateAvailability` | Se reutilizan | Escenarios 5 y 11 |
| Avisos de `SonusNavHost` y textos "Sin …" | Se reutilizan | Avisos en la biblioteca y ayudas del formulario |
| `MetadataEditor`, `MetadataEditorImpl`, `EditTrackTagsUseCase` | Se crean | Previstos en el blueprint |
| `TagWriterDataSource`, `TagEditJournal` | Se crean | Aíslan la librería y la recuperación |
| `TrackFileReservation` (puerto) y su implementación en el motor | Se crean | RN-09 sin que los datos dependan del motor |
| `LibraryWriteLock` | Se crea | Lo usan el guardado, la recuperación y el escaneo |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Impl`, `DataSource`, `ViewModel`, `Screen` | §2.3 | T2 a T9 |
| Puertos en el dominio; `:feature` no usa `:core:data` | §4.1 | T2, T8 |
| Una transacción; estado inmutable; avisos fuera del estado; `when` exhaustivo | §4.2 | T5, T8 |
| Errores como valores, capturados solo en datos | §4.3 | T3 a T5 |
| 3A, *builders*, *fakes*; la JVM no toca archivos reales | §5 | T10 a T13 |

## Tareas

**Dominio**

- [x] T1: dependencia JAudioTagger — `libs.versions.toml`, `core/data/build.gradle.kts`
- [x] T2: etiquetas editables, reglas de textos y números, cambios parciales, errores nuevos, puertos y casos de uso — `TagField.kt`, `TagRules.kt`, `EditableTrack.kt`, `MetadataCommand.kt`, `DomainError.kt`, `MetadataEditor.kt`, `TrackFileReservation.kt`, `LibraryWriteLock.kt`, `LoadEditableTrackUseCase.kt`, `EditTrackTagsUseCase.kt`, `ScanLibraryUseCase.kt`

**Datos (`:core:data`)**

- [x] T3: escribir las etiquetas en una copia y detectar el formato por contenido; completar la lectura del año — `TagWriterDataSource.kt`, `AudioFormatDetector.kt`, `Mp3Frame.kt`, `TagYear.kt`, `Id3Texts.kt`, `Id3DataSourceImpl.kt`
- [x] T4: leer y escribir por SAF, permiso de escritura, y registro de recuperación — `AudioFileDataSource.kt`, `SafPermissionGatewayImpl.kt`, `TagEditJournal.kt`
- [x] T5: orquestar el guardado en el orden de la RN-12, la vuelta atrás y la recuperación; actualizar la biblioteca y conservar tipo y fecha de alta — `MetadataEditorImpl.kt`, `TagEditTransaction.kt`, `CatalogSynchronizer.kt`, `TrackDao.kt`

**Motor (`:service:playback`)**

- [x] T6: reservar el archivo, descartar lo precargado y publicar los datos nuevos — `PlaybackFileReservation.kt`, `QueueFileCoordinator.kt`, `ExoPlayerCreation.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt`, `PlaybackService.kt`

**Pantallas y aplicación**

- [x] T7: "Editar información" en el menú — `TrackOptionsMenu.kt`, `LibraryRows.kt`, `LibraryScreen.kt`
- [x] T8: formulario — `EditTrackScreen.kt`, `EditTrackFields.kt`, `EditTrackViewModel.kt`, `EditTrackUiState.kt`, `strings.xml`
- [x] T9: destino, avisos, inyección y recuperación al abrir — `SonusNavHost.kt`, `SonusRoute.kt`, `MetadataModule.kt`, `SonusApplication.kt`

**Pruebas**

- [x] T10: dominio — reglas de los campos, casos de uso y espera del escaneo (cubre: QA-04, QA-07, QA-13, QA-17, QA-21, QA-25)
- [x] T11: datos, en la JVM — orden de las comprobaciones, fallos, vuelta atrás y recuperación en cada punto de cierre, con *fakes* (cubre: QA-05, QA-11, QA-12, QA-14, QA-22)
- [x] T12: datos, instrumentadas — cada formato, tildes, ID3v1, varios valores, total de pistas y biblioteca (cubre: QA-01, QA-02, QA-03, QA-04, QA-06, QA-10, QA-15, QA-18, QA-19, QA-24)
- [x] T13: motor y formulario — reserva, pista actual, espera, cambio de tipo, estados y salida sin guardar (cubre: QA-08, QA-09, QA-16, QA-20, QA-21, QA-23)
- [x] T14: recorrido en el emulador — QA-01, QA-02, QA-05, QA-08, QA-09, QA-14, QA-16, QA-20 y QA-23

**Documentos**

- [x] T15: las diferencias que enumera `historia.md`, la librería elegida, la recuperación y la reserva — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `requirements_specification.md`, `system_definition_document.md`, `README.md`

## Lo que no se puede automatizar

Las reglas tienen prueba. Lo que sigue se intenta en el emulador (T14), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-14: cierre real del proceso a mitad de la escritura | Alta | Las pruebas parten del registro guardado, no de un proceso terminado |
| QA-20: que el sonido no se corte | Alta | Exige oírlo. Se prueban la reserva y la espera |
| QA-02: que cada archivo suene completo | Alta | Se comprueban la duración y el audio, no la escucha |
| QA-11 (b): almacenamiento lleno | Alta | Se simula el error |
| QA-12 (c) y RN-12: tarjeta de memoria retirada | Media | Exige un dispositivo con tarjeta; se simula |
