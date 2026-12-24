# Refinamiento Técnico — Historia #034: Poblar una playlist (agregar pistas)

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-033 y US-032 para los diálogos, el puerto y el DAO. US-010, US-013 y US-019 para el nivel del álbum, su cola y "Reproducir en aleatorio". US-006 para el aviso al quitar una carpeta.

La base pasa de la versión 5 a la 6, con una tabla nueva. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **Tabla `playlist_track` como en el modelo de dominio.** La clave `(playlistId, trackId)` impide repetir (RN-04). El `CASCADE` saca la pista de todas las playlists cuando sale de la biblioteca, por un escaneo o al quitar su carpeta, sin tocar esos dos flujos (Escenario 14). Una pista que vuelve tiene otro `id`, así que no regresa (RN-12). La migración solo crea la tabla.
2. **La posición nueva es el máximo más uno.** Los huecos que deja una purga no cambian el orden.
3. **Añadir, y crear con una pista, son una transacción en `PlaylistRepositoryImpl`.** Primero comprueba que la pista exista y no esté `MISSING`, y después escribe. Si algo falla, no queda nada (Escenarios 6 y 7, RN-06). `updatedAtMs` solo cambia si se añadió algo.
4. **`AddTracks` recibe una lista y devuelve cuántas añadió, como fija `TRG-PLST-03`.** La pantalla manda siempre una pista (RN-02): un 0 significa que ya estaba. `Create` gana `firstTrackId`, opcional.
5. **La playlist abierta es un nivel más (`LibraryNode.PlaylistTracks`), con su propio contenido (`LibraryContent.PlaylistTracks`).** Lleva a qué playlist pertenece y si está vacía sin contar la búsqueda. Con eso se decide el botón de aleatorio (QA-10 y QA-15), el mensaje de vacío y el fin de la carga, que son los dos avisos de `historia.md`.
6. **`PlayTrack` y `Shuffle` llevan el `PlaybackSource`, no el álbum.** Sirven igual para álbum y playlist. `ShuffleAlbumButton` pasa a llamarse `ShuffleButton`.
7. **El diálogo "Añadir a playlist" tiene su `ViewModel`; "Nueva playlist" sigue con `CreatePlaylistViewModel`,** que se abre con la pista. Se muestra encima, y al cancelarlo se ve el anterior. Cuando termina, con la pista añadida o ya inexistente, su evento cierra también el primero.
8. **La lista busca la playlist recién guardada por `id` y nombre,** no por el objeto entero, que ahora incluye cuántas pistas tiene.
9. **"1 pista" y "12 pistas" son dos textos, no un `plurals`.** Los textos están en `values/`, y Android elegiría la forma según el idioma del teléfono: en francés, 0 usaría la de uno.

## Interpretaciones a confirmar

1. **Si la playlist ya no existe al añadir, el diálogo muestra "No se pudo añadir la pista. Inténtalo de nuevo".** Hoy no puede ocurrir (US-037).
2. **Al volver de una playlist, la lista de playlists empieza desde arriba,** no en el lugar donde estaba.
3. **"1 pista" en singular se aplica solo a las playlists.** Géneros, artistas y álbumes siguen mostrando "1 pistas", como hoy.
4. **Si Android cierra Sonus en segundo plano, se pierden el diálogo y la playlist abierta,** como ya pasa con los demás diálogos y niveles. Al girar se conservan.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `PlaylistNameDialog`, `CreatePlaylistDialog`, reglas del nombre, `sortedByName` | Se reutilizan | Mismo diálogo y mismo orden (RN-06, Interfaz) |
| `PlayContextUseCase` y el motor | Se reutilizan | Ya cubren pista inicial, aleatorio, podcasts y ninguna reproducible |
| `StorageIo`, `EntityNotFound`, `ValidationBlankName` | Se reutilizan | No hace falta ningún error nuevo |
| `CreatePlaylistViewModel`, `CreatePlaylistUseCase`, `PlaylistCommand`, `PlaylistRepository`, `PlaylistDao` | Se amplían | Crear con una pista y añadir |
| `PlaylistView` | Se amplía | Cuántas pistas tiene (RN-11), calculado en la consulta sin las `MISSING` |
| `BrowseQuery`, `CatalogBrowseDao`, `PlaybackSource`, `QueueSourceDao` | Se amplían | Pistas de la playlist en su orden, para ver y para reproducir |
| `GetSourceFolderRemovalImpactUseCase` | Se amplía | Devuelve `SourceFolderRemovalImpact`: pistas y playlists |
| Evento `EnqueueTrackMissing` | Se renombra a `TrackMissing` | El mismo aviso sirve al encolar y al añadir |
| `PlaylistTrackCrossRef`, `MIGRATION_5_6`, `AddTracksToPlaylistUseCase`, `SourceFolderRemovalImpact` | Se crean | Tabla, regla e impacto nuevos |
| `AddToPlaylistViewModel`, `AddToPlaylistUiState`, `AddToPlaylistCommand`, `AddToPlaylistDialog` | Se crean | Diálogo nuevo, con su estado |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Command`, `ViewModel`, `UiState`, `CrossRef`; tabla en `snake_case` | §2.3, §2.4 | T1 a T7 |
| Puertos en el dominio; `:feature` no usa `:core:data` ni otro `:feature` | §4.1 | T1 a T8 |
| Posiciones escritas en una sola transacción | §4.2 | T3 |
| Estado inmutable con respaldo privado y `update`; avisos fuera del estado; `when` exhaustivo | §4.2 | T5 a T8 |
| Errores como valores, capturados solo en datos y sin `catch` genérico | §4.3 | T3 |
| 3A, *builders*, *fakes*; Room en `androidTest` | §5 | T9 a T12 |

## Tareas

**Dominio y datos**

- [x] T1: órdenes, modelos, puerto y casos de uso — `PlaylistCommand.kt`, `PlaylistView.kt`, `BrowseQuery.kt`, `PlaybackSource.kt`, `SourceFolderRemovalImpact.kt`, `PlaylistRepository.kt`, `AddTracksToPlaylistUseCase.kt`, `CreatePlaylistUseCase.kt`, `GetSourceFolderRemovalImpactUseCase.kt`
- [x] T2: tabla y migración — `PlaylistTrackCrossRef.kt`, `SonusDatabase.kt`, `Migrations.kt`, `6.json`, `DatabaseModule.kt`
- [x] T3: añadir, crear con una pista, contar pistas y contar playlists de una carpeta — `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`; se elimina `PlaylistMappers.kt`, que queda sin uso
- [x] T4: pistas de la playlist, para ver y para la cola — `CatalogBrowseDao.kt`, `CatalogBrowseRepositoryImpl.kt`, `QueueSourceDao.kt`, `QueueSourceResolverImpl.kt`

**Pantallas**

- [x] T5: nivel de la playlist, su contenido, carga, vacío, búsqueda y reproducción — `LibraryNode.kt`, `LibraryCommand.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `LibraryScreen.kt`, `LibraryRows.kt`, `ShuffleButton.kt`, `strings.xml`
- [x] T6: fila de la playlist que se abre y muestra cuántas pistas tiene — `PlaylistList.kt`
- [x] T7: opción del menú, diálogo "Añadir a playlist", crear con la pista y avisos — `TrackOptionsMenu.kt`, `AddToPlaylist*.kt`, `CreatePlaylist*.kt`, `PlaylistDialogs.kt`, `LibraryUiEvent.kt`
- [x] T8: playlists afectadas al quitar una carpeta (`:feature:settings`) — `SettingsSourceFoldersViewModel.kt`, `SettingsSourceFoldersUiState.kt`, `SettingsSourceFoldersScreen.kt`, `strings.xml`

**Pruebas**

- [x] T9: dominio — añadir, crear con pista, nombre vacío, fallo sin reintento, impacto de la carpeta, y reproducir una playlist con pistas no reproducibles y podcasts (cubre: QA-01, QA-03, QA-06, QA-07, QA-12, QA-13, QA-14, QA-18)
- [x] T10: datos en la JVM — fallo al guardar, pista inexistente o `MISSING`, pista `UNSUPPORTED`, playlist inexistente (cubre: QA-06, QA-07, QA-08)
- [x] T11: datos instrumentadas — orden al final, sin repetir, dos playlists con el mismo nombre, fallo real sin dejar nada, cuenta, búsqueda en orden, purga con hueco y añadir después, pista que vuelve, playlists por carpeta, renombrar, editar y escanear, cola en el orden de la playlist, y migración de 5 a 6 (cubre: QA-01, QA-02, QA-03, QA-07, QA-08, QA-09, QA-11, QA-15, QA-16, QA-17, QA-18, QA-19, QA-20, QA-21, QA-24)
- [x] T12: pantallas, en los `ViewModel` y sus estados — abrir y volver, "Ordenar" sin efecto, vacía con y sin búsqueda, sin "Nueva playlist" dentro, reproducir la playlist completa durante una búsqueda, los tres avisos, cancelar, fallo y reintento, pulsaciones repetidas, sin playlists, e impacto de la carpeta (cubre: QA-01 a QA-11, QA-13, QA-14, QA-15, QA-18, QA-22, QA-25)
- [x] T13: recorrido en el emulador — QA-01 a QA-26, incluida la actualización desde la versión anterior, y además reproducir un álbum, crear una playlist y encolar, porque su código cambia. Sin QA-26, que queda pendiente en `dev-record.md`

**Documentos**

- [x] T14: las diferencias que enumera `historia.md`, los componentes nuevos y el avance — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz en `:feature:library`. Lo que sigue se intenta en el emulador (T13), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-03, QA-04: menú, diálogos y avisos en pantalla | Alta | Se prueban el estado y el evento, no la pantalla |
| QA-05: atrás y tocar fuera | Media | Son de pantalla |
| QA-11, QA-12, QA-13: lo que suena | Alta | Se prueban la cola y la pista inicial. El motor ya tiene sus pruebas |
| QA-19: proceso terminado | Alta | Las pruebas usan una base en memoria |
| QA-20: instalar encima | Alta | La migración sí tiene prueba |
| QA-22 y QA-25 con guardado lento | Alta, Baja | No se puede provocar en la aplicación instalada: se simula en el `ViewModel` |
| QA-23: que el sonido no se corte y la cola no cambie | Alta | Exige una sesión real. Añadir no usa el motor ni la cola |
| QA-26: tiempos y desplazamiento | Media | Depende del dispositivo; en el emulador solo es orientativo |
