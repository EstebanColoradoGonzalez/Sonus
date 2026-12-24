# Refinamiento Técnico — Historia #033: Renombrar una playlist

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-032: `CreatePlaylistViewModel`, `CreatePlaylistDialog` y `PlaylistList`. US-031: `TrackOptionsMenu`.

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **Un `ViewModel` propio y un diálogo compartido.** `RenamePlaylistViewModel` tiene un estado distinto del de crear: la playlist y su nombre actual. El diálogo es el mismo salvo los textos, así que se extrae `PlaylistNameDialog` de `CreatePlaylistDialog` y lo usan los dos. Crear una playlist se ve y se comporta igual que hoy.
2. **El texto lo guarda el `ViewModel`, y la selección, el campo.** El campo pasa a usar `TextFieldValue` para abrirse con el nombre seleccionado. La selección se conserva al girar.
3. **La lista espera a la playlist con su nombre nuevo.** Al recibir el aviso, la lista todavía puede tener el nombre anterior. Los eventos de crear y renombrar llevan el `PlaylistView` completo, y la lista solo se desplaza cuando contiene ese `id` con ese nombre.
4. **"Sin cambios" se decide en el estado del diálogo,** comparando el nombre actual con `normalizePlaylistName` de lo escrito (RN-02). El caso de uso valida el nombre vacío y no consulta el nombre anterior.
5. **El cambio es un solo `UPDATE` de `name` y `updatedAtMs` por `id`.** Si no cambia ninguna fila, la playlist no existe y se devuelve `EntityNotFound`. Si falla, no queda nada a medias.
6. **Los diálogos salen de `LibraryScreen.kt` a `PlaylistDialogs.kt`,** porque ese archivo y su función principal están cerca de los límites de detekt.

## Interpretaciones a confirmar

1. **La playlist renombrada queda arriba de la lista visible,** si hay suficientes debajo, igual que la recién creada. Ocurre también si no cambia de posición.
2. **Si la playlist ya no existe, el diálogo muestra el mismo mensaje que si falla el guardado.** Hoy no puede ocurrir (US-037).
3. **Si Android cierra Sonus en segundo plano con el diálogo abierto, lo escrito se pierde,** como al crear. Al girar la pantalla se conserva.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `limitPlaylistName`, `normalizePlaylistName`, `sortedByName` | Se reutilizan | Mismas reglas del nombre y del orden (RN-01, RN-03) |
| `ValidationBlankName`, `StorageIo`, `EntityNotFound`, `TimeProvider` | Se reutilizan | Errores del contrato y fecha del cambio |
| `PlaylistCommand`, `PlaylistRepository`, `PlaylistRepositoryImpl`, `PlaylistDao` | Se amplían | `TRG-PLST-02` |
| `LibraryUiEvent`, `indexOfPlaylist`, `PlaylistList` | Se amplían | Aviso, desplazamiento y botón "⋮" |
| `PlaylistNameDialog` | Se crea, a partir de `CreatePlaylistDialog` | Lo usan crear y renombrar |
| `RenamePlaylistUseCase`, `RenamePlaylistViewModel`, `RenamePlaylistUiState`, `RenamePlaylistCommand` | Se crean | Un caso de uso y un estado por interacción |
| `PlaylistOptionsMenu` | Se crea, con `TrackOptionsMenu` como modelo | El menú de las pistas tiene otras opciones |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Command`, `ViewModel`, `UiState` | §2.3 | T1, T3 |
| Puertos en el dominio; `:feature` no usa `:core:data` | §4.1 | T1 a T4 |
| Estado inmutable con respaldo privado y `update`; avisos fuera del estado; `when` exhaustivo | §4.2 | T3, T4 |
| Errores como valores, capturados solo en datos y sin `catch` genérico | §4.3 | T1, T2 |
| 3A, *builders*, *fakes*; DAO en `androidTest` | §5 | T5 a T7 |

## Tareas

**Dominio y datos**

- [x] T1: orden, puerto y caso de uso — `PlaylistCommand.kt`, `PlaylistRepository.kt`, `RenamePlaylistUseCase.kt`
- [x] T2: actualización en la base, con sus fallos traducidos — `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`

**Pantalla (`:feature:library`)**

- [x] T3: diálogo compartido y diálogo de renombrar, con su estado — `PlaylistNameDialog.kt`, `CreatePlaylistDialog.kt`, `RenamePlaylistDialog.kt`, `RenamePlaylistCommand.kt`, `RenamePlaylistUiState.kt`, `RenamePlaylistViewModel.kt`, `strings.xml`
- [x] T4: botón "⋮", aviso y desplazamiento hasta la renombrada — `PlaylistOptionsMenu.kt`, `PlaylistList.kt`, `PlaylistDialogs.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryUiState.kt`, `CreatePlaylistViewModel.kt`

**Pruebas**

- [x] T5: dominio — nombre normalizado, vacío, repetido, 100 caracteres, fallo sin reintento, y orden tras renombrar (cubre: QA-01, QA-03, QA-04, QA-06, QA-07, QA-09, QA-11)
- [x] T6: datos — en la JVM, el fallo al guardar y la playlist inexistente; instrumentada, que el DAO cambia solo el nombre y la fecha de esa playlist (cubre: QA-09, QA-10, QA-14)
- [x] T7: pantalla, en los `ViewModel` y sus estados — abrir con el nombre actual, vacío, sin cambios, cambios mínimos, recorte, cancelar, fallo y reintento, pulsaciones repetidas, y lugar de la renombrada solo con su nombre nuevo (cubre: QA-01, QA-02, QA-03, QA-04, QA-05, QA-07, QA-08, QA-09, QA-12, QA-13, QA-16)
- [x] T8: recorrido en el emulador — QA-01 a QA-16, y crear una playlist, porque su diálogo cambia

**Documentos**

- [x] T9: las diferencias que enumera `historia.md`, los componentes nuevos y el avance — `interfaces_contract.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz en `:feature:library`. Lo que sigue se intenta en el emulador (T8), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: menú, cierre del diálogo y aviso | Alta | Es de pantalla. Se prueban el estado y el evento |
| QA-10: proceso terminado y escaneo | Alta | Las pruebas usan una base en memoria |
| QA-13 con guardado lento | Alta | No se puede provocar en la aplicación instalada: se simula en el `ViewModel` |
| QA-02, QA-03 y QA-16: selección, teclado, desplazamiento y giro | Media, Baja | Son de pantalla |
| QA-14: que el sonido no se corte | Media | Exige oírlo. Renombrar no usa el motor |
| QA-15: búsqueda | Baja | La regla ya tiene prueba en US-032. Se recorre en el emulador |
