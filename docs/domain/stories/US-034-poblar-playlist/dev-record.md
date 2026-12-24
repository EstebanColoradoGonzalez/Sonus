# Dev Agent Record — Historia #034: Poblar una playlist (agregar pistas)

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** el menú "⋮" de cada pista tiene "Añadir a playlist", que la pone al final de una playlist, o de una nueva que se crea ahí mismo. Cada playlist muestra cuántas pistas tiene y se abre: sus pistas se ven en su orden, se buscan y se reproducen desde una de ellas o en aleatorio. Al quitar una carpeta se avisa de cuántas playlists pierden pistas.
- **Cobertura de QA:** 24/26 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-23 | Alta | Exige una sesión real. Comprobado en el emulador: siguió sonando y la cola no cambió |
  | QA-26 | Media | **Sin probar.** El emulador se detuvo por falta de memoria en el equipo antes de este caso, el último del recorrido |

- **Cobertura parcial:** de QA-01, QA-03, QA-04, QA-05 y QA-25 se prueban los estados, no la pantalla. De QA-11, QA-12 y QA-13, la cola y la pista inicial, no lo que suena. De QA-19, todo menos terminar el proceso.
- **Emulador (Android 15, versión de depuración, sin audio):**
  - Actualización desde la versión de US-033 con dos carpetas, siete pistas, dos playlists, un podcast con su punto de escucha y una sesión en pausa: la base pasa de la versión 5 a la 6 y las diez tablas anteriores quedan idénticas (QA-20).
  - Añadir, repetida, crear con la pista, sin playlists y cancelar (QA-01 a QA-05).
  - Fallo real al guardar, provocado con un *trigger* en la base: mensaje, nada a medias y reintento correcto, al añadir y al crear (QA-06, QA-07).
  - Pista cuyo archivo se borra y que queda como no encontrada al reproducirla con el diálogo abierto (QA-08).
  - Abrir, "Ordenar" sin efecto, volver de las dos formas, playlist vacía y búsqueda (QA-09, QA-10, QA-15).
  - Reproducir desde una pista, omitir la no reproducible, podcast desde su punto de escucha, aleatorio cuatro veces y ninguna reproducible (QA-11 a QA-14).
  - Escaneo que elimina una pista, carpeta que se quita y vuelve, aviso con 2 y con 1 playlist (QA-16, QA-17, QA-18).
  - Proceso terminado, renombrar y editar el título (QA-19); cuentas y pistas "No reproducible" (QA-21, QA-24).
  - Tres toques a la vez: un solo aviso (QA-22). Girar con el error, con el nombre escrito y dentro de una playlist (QA-25).
  - Además, porque su código cambia: reproducir un álbum desde una pista y en aleatorio, encolar, y crear una playlist desde su pestaña. Igual que antes.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1026 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 109 de `:core:data`; pasan 107, incluidas las 13 nuevas. Fallan 2 de `CatalogBrowseDaoTest`, las mismas que registraron US-031 a US-033.
- **Cambios posteriores a esas ejecuciones:** los del revisor de estándares. En la aplicación solo cambia que el texto "3 pistas  ›" sale de `strings.xml`, además de comentarios; en las instrumentadas, los nombres de 8 pruebas y un ayudante. Compilan, pero no se han vuelto a ejecutar en un dispositivo.
- **Sin probar:**
  - QA-26 entero: 2.000 pistas, 200 playlists y un nombre de 100 letras.
  - En pantalla, partes de otros casos: añadir desde "Podcasts", una búsqueda, un álbum o la propia playlist (QA-01, QA-02); dos playlists nuevas con el mismo nombre (QA-03); añadir una pista que se vuelve "No reproducible" con el diálogo abierto (QA-08); empezar con un álbum sonando (QA-11, QA-14); desactivar el aleatorio (QA-11, QA-13); escanear con la playlist a la vista (QA-16); y una carpeta sin pistas en playlists (QA-18).
  - El lector de pantalla, y el guardado lento, que solo se simula en el `ViewModel`.
- **Por probar en un dispositivo, en este orden:** QA-26; QA-11 y QA-13 escuchando, con un álbum sonando antes y desactivando el aleatorio; QA-16 con la playlist abierta; y las pruebas instrumentadas.

## Cambios en comportamiento existente

- **La base pasa a la versión 6.** Después de actualizar no se puede volver a instalar una versión anterior sin borrar los datos.
- Tocar una playlist ahora la abre; antes no hacía nada. Muestra "1 pista" en singular; géneros, artistas y álbumes siguen con "1 pistas".
- El diálogo de quitar una carpeta añade una línea cuando hay playlists afectadas.
- Al volver de una playlist, la lista de playlists empieza arriba.
- **Limitación en horizontal:** dentro de una playlist solo cabe una pista a la vez, porque la cabecera ocupa casi toda la altura.
- **Para las historias que quiten o muevan pistas de una playlist:** las posiciones pueden tener huecos y no se repiten dentro de una playlist.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `DatabaseModule.kt` | Registro de la migración |
| + | `core/data (main)`: `PlaylistTrackCrossRef.kt` | Tabla de las pistas de cada playlist |
| - | `core/data (main)`: `PlaylistMappers.kt` | Sin uso: la consulta ya devuelve `PlaylistView` |
| ~ | `core/data (main)`: `SonusDatabase.kt`, `CatalogBrowseDao.kt`, `PlaylistDao.kt`, `QueueSourceDao.kt`, `Playlist.kt`, `Migrations.kt`, `CatalogBrowseRepositoryImpl.kt`, `PlaylistRepositoryImpl.kt`, `QueueSourceResolverImpl.kt` | Migración 5→6, cuentas, añadir en una transacción, y pistas de la playlist para ver y para la cola |
| + | `core/data (pruebas)`: `6.json`, `TrackBuilder.kt`, `PlaylistTracksTest.kt`, `TrackBuilder.kt` | Esquema 6, *builders* de `Track` (JVM e instrumentadas) y pruebas sobre una base real |
| ~ | `core/data (pruebas)`: `PlaylistNameRulesTest.kt`, `MigrationTest.kt`, `PlaylistDaoTest.kt`, `PlaylistRepositoryImplTest.kt` | Migración, cuenta, y fallos y pistas ausentes al añadir |
| + | `core/domain (main)`: `SourceFolderRemovalImpact.kt`, `AddTracksToPlaylistUseCase.kt` | Caso de uso de añadir, e impacto de quitar una carpeta |
| ~ | `core/domain (main)`: `PlaylistCommand.kt`, `BrowseQuery.kt`, `PlaybackSource.kt`, `PlaylistView.kt`, `PlaylistRepository.kt`, `CreatePlaylistUseCase.kt`, `GetSourceFolderRemovalImpactUseCase.kt` | Crear con una pista, orden de añadir, playlist como origen de la cola, y puerto |
| + | `core/domain (pruebas)`: `AddTracksBuilder.kt`, `AddTracksToPlaylistUseCaseTest.kt` | Añadir, y *builder* de la orden |
| ~ | `core/domain (pruebas)`: `PlayContextBuilder.kt`, `PlaylistViewBuilder.kt`, `FakePlaylistRepository.kt`, `CreatePlaylistUseCaseTest.kt`, `GetSourceFolderRemovalImpactUseCaseTest.kt`, `PlayContextUseCaseTest.kt` | Crear con pista, impacto de la carpeta y reproducir una playlist |
| + | `feature/library (main)`: `LibraryEventsEffect.kt`, `PlaylistContent.kt`, `ShuffleButton.kt`, `AddToPlaylistCommand.kt`, `AddToPlaylistDialog.kt`, `AddToPlaylistUiState.kt`, `AddToPlaylistViewModel.kt` | Diálogo de añadir con su estado, contenido de una playlist, avisos y botón de aleatorio común |
| - | `feature/library (main)`: `ShuffleAlbumButton.kt` | Ahora es `ShuffleButton.kt` |
| ~ | `feature/library (main)`: `LibraryCommand.kt`, `LibraryNode.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `PlaylistList.kt`, `TrackOptionsMenu.kt`, `EditTrackScreen.kt`, `CreatePlaylistCommand.kt`, `CreatePlaylistUiState.kt`, `CreatePlaylistViewModel.kt`, `PlaylistDialogs.kt`, `strings.xml` | Nivel de la playlist, opción del menú, fila que se abre, crear con la pista y textos |
| + | `feature/library (pruebas)`: `AddToPlaylistViewModelTest.kt` | Diálogo de añadir: avisos, cancelar, fallo y pulsaciones repetidas |
| ~ | `feature/library (pruebas)`: `LibraryUiStateTest.kt`, `LibraryViewModelTest.kt`, `PlaylistViewBuilder.kt`, `CreatePlaylistViewModelTest.kt` | Abrir, buscar, reproducir y vacía; crear con la pista |
| ~ | `feature/settings (main)`: `SettingsSourceFoldersScreen.kt`, `SettingsSourceFoldersUiState.kt`, `SettingsSourceFoldersViewModel.kt`, `strings.xml` | Playlists afectadas al quitar una carpeta |
| ~ | `feature/settings (pruebas)`: `SettingsSourceFoldersViewModelTest.kt` | Número de playlists afectadas |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contrato, modelo, arquitectura, avance y aprendizajes |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| `Track` simulado con `mockk` (§5.3) | `PlaylistRepositoryImplTest.kt` | Corregido con `TrackBuilder` |
| `SourceFolderRemovalImpact` y `SourceFolder` construidos a mano varias veces (§5.3) | `SettingsSourceFoldersViewModelTest.kt`, `PlaylistTracksTest.kt` | Corregido: una función por archivo |
| Flecha "›" como literal en Compose (§2.1) | `PlaylistList.kt` | Corregido. Sigue así en `LibraryRows.kt`, que ya la tenía |
| "Escenario" y "multi-selección" en KDoc modificados (§2.1) | Siete archivos | Corregido en las líneas de esta historia |
| Nombres de prueba sin "when" (§5.2) | `PlaylistTracksTest.kt`, `MigrationTest.kt` | Corregido |
| La clase no se llama como una unidad (§5.2) | `PlaylistTracksTest.kt` | Se mantiene: prueba juntos tres repositorios sobre una base real |
| Órdenes sueltas construidas a mano (§5.3) | `CreatePlaylistUseCaseTest.kt`, `CreatePlaylistViewModelTest.kt`, `AddToPlaylistViewModelTest.kt`, `LibraryViewModelTest.kt` | Se mantiene: son una o dos por archivo, casi todas valores esperados |
| `when` con `else` que incluye un `LibraryNode` (§4.2) | `LibraryViewModel.kt` | Se mantiene: no es un `when` sobre el tipo; `toBrowseQuery` sí es exhaustivo |

**Revisar primero:** `MIGRATION_5_6` en `Migrations.kt` contra `6.json`; después `PlaylistRepositoryImpl.kt` (transacción y pista ausente), `isContentPending` en `LibraryUiState.kt`, y los contratos modificados en `interfaces_contract.md`.
