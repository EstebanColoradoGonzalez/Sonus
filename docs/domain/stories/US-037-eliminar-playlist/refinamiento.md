# Refinamiento Técnico — Historia #037: Eliminar una playlist

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-033: `RenamePlaylistViewModel`, `PlaylistOptionsMenu` y `PlaylistDialogs`. US-035: aviso y fallo al quitar una pista. El diálogo sigue el modelo de `RemoveFolderDialog`, en `:feature:settings`.

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **Un solo `DELETE` de la playlist por `id`.** Sus vínculos con las pistas se borran por la cascada que ya existe, dentro de la misma transacción: si falla, no se pierde ninguno (RN-04). Si no se borra ninguna fila, la playlist no existe y se devuelve `EntityNotFound`.
2. **El diálogo guarda la playlist como estaba al abrirlo.** De ahí salen el nombre y el número de pistas (RN-07), y conserva ambos al girar.
3. **`EntityNotFound` cierra el diálogo sin aviso (RN-06).** Cualquier otro fallo lo deja abierto con el mensaje de error.
4. **Mientras se elimina, el `ViewModel` ignora toda orden (RN-03),** como al renombrar. Así tampoco lo cierran volver atrás ni tocar fuera.
5. **El mensaje del diálogo se desplaza si no cabe.** El título muestra el nombre completo, y los botones siguen a la vista.
6. **Las acciones de la lista de playlists se agrupan en `PlaylistActions`,** como `TrackActions`. `PlaylistList` llegaría a 6 parámetros, y `LibraryScreen`, con 58 líneas, pasaría de 60: son los límites de detekt.
7. **La lista no necesita cambios para conservar el desplazamiento:** sus filas ya se identifican por `id`.

## Interpretaciones a confirmar

1. **`coding-standards.md` §4.3 también exige `confirmed = true` en toda operación destructiva.** La historia resuelve esa diferencia para el principio P4 del contrato, pero no menciona el estándar. Propuesta: precisar en §4.3 que rige para borrar archivos de audio, y que al eliminar una playlist la confirmación la pide la pantalla.
2. **Si Android cierra Sonus en segundo plano con el diálogo abierto, el diálogo no vuelve a aparecer,** como al renombrar. No se elimina nada. Al girar la pantalla se conserva.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| Cascada de `PlaylistTrackCrossRef`, `inTransaction`, `EntityNotFound`, `StorageIo` | Se reutilizan | Borrado completo y fallos del contrato |
| `PlaylistCommand`, `PlaylistRepository`, `PlaylistRepositoryImpl`, `PlaylistDao` | Se amplían | `TRG-PLST-06` |
| `PlaylistOptionsMenu`, `PlaylistList`, `PlaylistDialogs`, `LibraryUiEvent`, `LibraryEventsEffect` | Se amplían | Opción, diálogo y aviso |
| `DeletePlaylistUseCase`, `DeletePlaylistViewModel`, `DeletePlaylistUiState`, `DeletePlaylistCommand`, `DeletePlaylistDialog` | Se crean | Un caso de uso y un estado por interacción |
| `PlaylistActions` | Se crea | Decisión 6 |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Command`, `ViewModel`, `UiState` | §2.3 | T1, T3 |
| Puertos en el dominio; `:feature` no usa `:core:data` ni otro `:feature` | §4.1 | T1 a T4 |
| Estado inmutable con respaldo privado y `update`; avisos fuera del estado; `when` exhaustivo; una transacción | §4.2 | T2 a T4 |
| Errores como valores, capturados solo en datos | §4.3 | T1, T2 |
| 3A, *builders*, *fakes*; Room en `androidTest` | §5 | T5 a T7 |

## Tareas

**Dominio y datos**

- [x] T1: orden, puerto y caso de uso — `PlaylistCommand.kt`, `PlaylistRepository.kt`, `DeletePlaylistUseCase.kt`
- [x] T2: borrado en la base, con sus fallos traducidos — `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`

**Pantalla (`:feature:library`)**

- [x] T3: diálogo de confirmación con su estado — `DeletePlaylistCommand.kt`, `DeletePlaylistUiState.kt`, `DeletePlaylistViewModel.kt`, `DeletePlaylistDialog.kt`, `PlaylistDialogs.kt`, `strings.xml`
- [x] T4: opción "Eliminar" y aviso — `PlaylistOptionsMenu.kt`, `PlaylistActions.kt`, `PlaylistList.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryEventsEffect.kt`

**Pruebas**

- [x] T5: dominio — elimina solo la pedida, y fallo sin reintento — `DeletePlaylistUseCaseTest`, `DeletePlaylistBuilder`, `FakePlaylistRepository` (cubre: QA-01, QA-07, QA-08)
- [x] T6: datos — en la JVM, éxito, playlist inexistente y fallo; instrumentadas sobre Room, vínculos borrados, pistas y punto de escucha intactos, otras playlists, nombre repetido, última playlist, cola y sesión guardadas, fallo real con reintento, y escaneo posterior — `PlaylistRepositoryImplTest`, `PlaylistDeletionTest` (cubre: QA-01, QA-04, QA-05, QA-06, QA-07, QA-08, QA-09, QA-11)
- [x] T7: pantalla, en el `ViewModel` — abrir sin eliminar, cancelar, éxito con un aviso, fallo, reintento, reabrir sin error, pulsaciones repetidas, órdenes ignoradas al eliminar, y playlist que ya no existe — `DeletePlaylistViewModelTest` (cubre: QA-01, QA-02, QA-03, QA-08, QA-10, QA-11, QA-13)
- [x] T8: recorrido en el emulador, QA-01 a QA-13, más las pruebas instrumentadas de `:core:data`

**Documentos**

- [x] T9: las diferencias que enumera `historia.md`, los componentes nuevos y, si se confirma, §4.3 del estándar — `interfaces_contract.md`, `architecture_blueprint.md`, `coding-standards.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz en `:feature:library`. Lo que sigue se intenta en el emulador (T8), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: menú, cierre del diálogo, aviso y 500 ms | Alta | Es de pantalla. Se prueban el estado, el evento y los datos |
| QA-02: textos, y nombre de 100 caracteres | Alta | Es de pantalla. Se prueba que el diálogo recibe la playlist y no elimina |
| QA-03: volver atrás y tocar fuera | Alta | Es de pantalla. Las dos envían la misma orden que "Cancelar", que sí se prueba |
| QA-04: archivos en el dispositivo | Alta | Las pruebas usan una base en memoria. Eliminar una playlist no accede a archivos |
| QA-05: que el sonido no se corte, y restaurar la sesión | Alta | Exige el motor real. Se prueba que la cola y la sesión guardadas no cambian |
| QA-09: proceso terminado | Alta | Las pruebas usan una base en memoria |
| QA-10 y QA-13 con guardado lento | Media | No se puede provocar en la aplicación instalada: se simula en el `ViewModel` |
| QA-12: búsqueda y desplazamiento | Media | Es de pantalla |
