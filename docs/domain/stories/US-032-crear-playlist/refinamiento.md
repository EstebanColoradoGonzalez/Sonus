# Refinamiento Técnico — Historia #032: Crear una playlist

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-031: `EditTrackViewModel` (guardar una sola vez, conservar lo escrito al girar y mostrar el error en la pantalla). US-013: `MIGRATION_3_4` (tabla nueva con su migración). US-010: `ListGenresUseCase` y las pestañas de `LibraryScreen`.

**Cambia el esquema de Room, de la versión 4 a la 5.** La migración solo agrega la tabla `playlist`. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **El diálogo va en `:feature:library`,** junto a la pestaña, con su propio `CreatePlaylistViewModel`. `LibraryViewModel` ya tiene la navegación, la búsqueda y la cola. `:feature:playlists` sigue sin código en esta historia.
2. **El orden se calcula en el dominio, no en SQL.** `COLLATE NOCASE` no cumple la RN-04 y `COLLATE LOCALIZED` depende del idioma del teléfono. Una clave de comparación quita mayúsculas y tildes y pone la "ñ" después de la "n". Da lo mismo en cualquier dispositivo y se prueba sin Android. Los empates se resuelven por `id`, que sigue el orden de creación aunque cambie el reloj.
3. **El largo se cuenta en caracteres visibles** (`\X` de las expresiones regulares), así un emoji compuesto cuenta como uno y no se parte (RN-02). El campo aplica la regla al escribir, y el caso de uso la vuelve a aplicar al crear.
4. **Mientras se guarda, el campo queda de solo lectura, no desactivado.** Desactivarlo cerraría el teclado y perdería el foco si el guardado falla. El `ViewModel` ignora toda orden mientras guarda (RN-05).
5. **El aviso lleva el `id` de la playlist creada.** La lista se desplaza hasta ella cuando Room la emite. Se deja espacio al final de la lista para que el aviso no tape la última fila, y se repite el desplazamiento cuando se va el teclado, porque entonces vuelve el minirreproductor y la lista se encoge.
6. **La pestaña muestra el indicador de carga hasta tener sus propios datos.** Hoy, al cambiar de pestaña, se ve por un instante el contenido de la anterior; con la biblioteca vacía, eso mostraría "Tu biblioteca está vacía…" en "Playlists" (Escenario 7, QA-18).
7. **Las consultas de las pestañas se agrupan en `DimensionUseCases`,** como ya se hizo con `QueueUseCases`: con una más, el constructor de `LibraryViewModel` pasaría del límite de parámetros.

## Interpretaciones a confirmar

1. **Los números se ordenan como texto:** "Lista 10" va antes que "Lista 2". Los nombres que empiezan por número van antes que las letras.
2. **Con 100 caracteres, escribir en medio del nombre descarta el último,** porque el campo conserva los primeros 100 (Escenario 5).
3. **Si Android cierra Sonus en segundo plano con el diálogo abierto, lo escrito se pierde,** como en el formulario de US-031. Al girar la pantalla se conserva.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `LibraryUiEvent` y el aviso de `LibraryScreen` | Se amplían | Un solo canal: el aviso nuevo reemplaza al anterior |
| `ContentList`, `LoadingBody`, `EmptyBody` | Se amplían | Misma lista, carga y mensaje vacío de las demás pestañas |
| `toBrowseQuery` | Se amplía | En "Playlists" busca en todas las pistas (RN-08) |
| `TimeProvider`, `OperationResult` | Se reutilizan | Fecha de creación y resultado |
| `LibraryModule`, `DatabaseModule` | Se amplían | Inyección del repositorio y del DAO |
| `Playlist`, `PlaylistDao`, `PlaylistRepository`, `PlaylistRepositoryImpl` | Se crean | Previstos en el blueprint y en el modelo de dominio |
| `PlaylistCommand`, `CreatePlaylistUseCase`, `ListPlaylistsUseCase` | Se crean | `TRG-PLST-01` y la consulta de la lista |
| `PlaylistNameRules` | Se crea | Reglas del nombre y del orden; US-033 las necesitará |
| `ValidationBlankName`, `StorageIo` | Se crean | Errores del contrato que aún no están en `DomainError` |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Command`, `Dao`, `Impl`, `ViewModel`; entidad en singular | §2.3 | T1 a T5 |
| Puertos en el dominio; `:feature` no usa `:core:data` ni otro `:feature` | §4.1 | T1, T4, T5 |
| Estado inmutable con respaldo privado; avisos fuera del estado; `when` exhaustivo | §4.2 | T4, T5 |
| Errores como valores, capturados solo en datos y sin `catch` genérico | §4.3 | T1, T3 |
| 3A, *builders*, *fakes*; DAO en `androidTest` | §5 | T6 a T8 |

## Tareas

**Dominio**

- [x] T1: modelo, reglas del nombre y del orden, orden, errores nuevos, puerto y casos de uso — `PlaylistId.kt`, `PlaylistView.kt`, `PlaylistNameRules.kt`, `PlaylistCommand.kt`, `DomainError.kt`, `PlaylistRepository.kt`, `CreatePlaylistUseCase.kt`, `ListPlaylistsUseCase.kt`; y los `when` de `DomainError` en `EditTrackFields.kt`, `SourceFoldersViewModel.kt` y `SettingsSourceFoldersViewModel.kt`

**Datos (`:core:data`) e inyección**

- [x] T2: tabla `playlist`, DAO y migración a la versión 5, con su esquema exportado — `Playlist.kt`, `PlaylistDao.kt`, `Migrations.kt`, `SonusDatabase.kt`, `5.json`
- [x] T3: repositorio, con los fallos de la base de datos traducidos a `StorageIo`, e inyección — `PlaylistRepositoryImpl.kt`, `PlaylistMappers.kt`, `DatabaseModule.kt`, `LibraryModule.kt`

**Pantalla (`:feature:library`)**

- [x] T4: pestaña, lista, mensaje vacío, carga, búsqueda y botón "Nueva playlist" — `BrowseDimension.kt`, `DimensionUseCases.kt`, `LibraryViewModel.kt`, `LibraryUiState.kt`, `LibraryScreen.kt`, `LibraryRows.kt`, `PlaylistList.kt`, `strings.xml`
- [x] T5: diálogo, aviso y desplazamiento hasta la nueva — `CreatePlaylistDialog.kt`, `CreatePlaylistViewModel.kt`, `CreatePlaylistUiState.kt`, `CreatePlaylistCommand.kt`, `LibraryUiEvent.kt`, `LibraryScreen.kt`

**Pruebas**

- [x] T6: dominio — nombre, espacios, saltos de línea, 99, 100 y 101 caracteres, emojis, orden, repetidos y nombre vacío (cubre: QA-04, QA-05, QA-06, QA-12, QA-13)
- [x] T7: datos — en la JVM, el fallo al guardar; instrumentadas, el DAO, la migración con datos de la versión 4 y que las playlists sigan tras escanear o quitar una carpeta (cubre: QA-09, QA-10, QA-11)
- [x] T8: pantalla, en los `ViewModel` y sus estados — crear, vacío, cancelar, biblioteca sin pistas, fallo y reintento, pulsaciones repetidas, búsqueda, carga y estado conservado (cubre: QA-01, QA-03, QA-04, QA-07, QA-08, QA-09, QA-14, QA-16, QA-17, QA-18)
- [x] T9: recorrido en el emulador — QA-01, QA-02, QA-03, QA-06, QA-07, QA-08, QA-10, QA-11, QA-13, QA-15, QA-16, QA-17 y QA-18

**Documentos**

- [x] T10: las diferencias que enumera `historia.md`, los componentes nuevos y el avance — `interfaces_contract.md`, `architecture_blueprint.md`, `domain_and_state_model.md`, `README.md`

## Lo que no se puede automatizar

Las reglas tienen prueba. El proyecto no tiene pruebas de interfaz en `:feature:library`, así que lo que sigue se intenta en el emulador (T9), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: foco, teclado visible y fila que no responde | Alta | Es de pantalla. Se prueba la creación y el aviso |
| QA-14 con guardado lento | Alta | No se puede provocar en la aplicación instalada: se simula. El fallo real de QA-09 sí se consiguió en el emulador |
| QA-10: proceso terminado | Alta | Las pruebas usan una base en memoria. Se hace en el emulador |
| QA-11: actualizar la aplicación instalada | Alta | La migración tiene prueba. La instalación encima se hace en el emulador |
| QA-02 y QA-17: desplazamiento y giro | Media, Baja | Son de pantalla |
| QA-15: que el sonido no se corte | Media | Exige oírlo. Crear una playlist no usa el motor |
