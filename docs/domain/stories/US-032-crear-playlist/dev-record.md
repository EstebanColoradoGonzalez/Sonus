# Dev Agent Record — Historia #032: Crear una playlist

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** "Mi Biblioteca" tiene una pestaña "Playlists", después de "Álbumes", con el botón "Nueva playlist" y la lista en orden alfabético. El botón abre un diálogo que pide el nombre y crea la playlist vacía. Todavía no se pueden abrir ni llenar (US-034).
- **Cobertura de QA:** 16/18 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-02 | Media | Es de pantalla. Comprobado en el emulador, con 40 playlists |
  | QA-15 | Media | Exige oír el sonido. En el emulador, la posición avanzó sin saltos y la cola no cambió |

- **Cobertura parcial:** de QA-01, QA-03, QA-08 y QA-17 se prueban los estados, no la pantalla. De QA-18, que no se muestre el contenido de otra pestaña; **los 500 ms con 200 playlists no se midieron**.
- **Emulador (Android 15, versión de depuración, sin audio):**
  - Actualizar sobre el APK anterior a esta historia, con una carpeta, pistas, un podcast con punto de escucha y una sesión en pausa: todo se conserva, y la pestaña aparece vacía (QA-11).
  - Crear con el botón y con el teclado, nombre vacío o con espacios, y las tres formas de cancelar (QA-01, QA-03, QA-04, QA-07). Con el teclado abierto, el primer "atrás" lo cierra y el segundo cierra el diálogo, como en el resto de Android.
  - Fallo real al guardar, provocado con un *trigger* en la base, reintento y cambio de nombre (QA-09).
  - Cuatro toques en "Crear" y la tecla de confirmar a la vez: una sola playlist (QA-14).
  - Lista larga, 100 letras, orden, búsqueda y biblioteca vacía (QA-02, QA-06, QA-08, QA-13, QA-16).
  - Terminar el proceso, escanear y quitar la única carpeta (QA-10), y girar con el nombre escrito y con el error (QA-17).
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 975 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 94 de `:core:data`; pasan 92, incluidas las 7 de esta historia. Fallan 2 de `CatalogBrowseDaoTest`, las mismas que registró US-031.
- **Sin probar:** pegar textos en el campo (se prueba la regla, también en Android, pero no el portapapeles), y girar o volver atrás durante un guardado lento, que solo se simula en el `ViewModel`.
- **Por probar en un dispositivo, en este orden:** QA-15 escuchando, QA-06 y QA-12 pegando los textos, y QA-18 con 200 playlists.

## Cambios en comportamiento existente

- La base de datos pasa a la versión 5. No se puede volver a una versión anterior de Sonus sin borrar sus datos.
- Al entrar en "Playlists" o salir de ella se ve el indicador de carga hasta tener los datos de esa pestaña. Entre las demás pestañas no cambia nada.
- **Limitación en horizontal:** con el teclado abierto no caben los botones del diálogo ni el mensaje de error. Se puede confirmar con el teclado, o cerrarlo para verlos.
- **Para US-033:** `limitPlaylistName` y `normalizePlaylistName` ya aplican las reglas del nombre.
- **Para US-034:** falta la tabla `playlist_track`, con otra migración.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `DatabaseModule.kt`, `LibraryModule.kt` | Inyección del repositorio y del DAO, y registro de la migración |
| + | `core/data (main)`: `PlaylistDao.kt`, `Playlist.kt`, `PlaylistMappers.kt`, `PlaylistRepositoryImpl.kt` | Tabla, consulta y alta de playlists, con el fallo de la base traducido a `StorageIo` |
| ~ | `core/data (main)`: `SonusDatabase.kt`, `Migrations.kt` | Versión 5 y su migración |
| + | `core/data (pruebas)`: `5.json`, `PlaylistNameRulesTest.kt`, `PlaylistBuilder.kt`, `PlaylistDaoTest.kt`, `PlaylistRepositoryImplTest.kt` | Esquema exportado; reglas del nombre en Android, DAO y fallo al guardar |
| ~ | `core/data (pruebas)`: `CatalogSynchronizerTest.kt`, `MigrationTest.kt`, `SourceFolderRemovalDaoTest.kt` | Las playlists siguen tras escanear y quitar una carpeta; migración con datos |
| + | `core/domain (main)`: `PlaylistCommand.kt`, `PlaylistId.kt`, `PlaylistNameRules.kt`, `PlaylistView.kt`, `PlaylistRepository.kt`, `CreatePlaylistUseCase.kt`, `ListPlaylistsUseCase.kt` | Orden, reglas del nombre y del orden, puerto y casos de uso |
| ~ | `core/domain (main)`: `DomainError.kt` | Errores `ValidationBlankName` y `StorageIo` |
| + | `core/domain (pruebas)`: `PlaylistViewBuilder.kt`, `FakePlaylistRepository.kt`, `PlaylistNameRulesTest.kt`, `CreatePlaylistUseCaseTest.kt`, `ListPlaylistsUseCaseTest.kt` | Reglas, casos de uso y dobles |
| + | `feature/library (main)`: `DimensionUseCases.kt`, `PlaylistList.kt`, `CreatePlaylistCommand.kt`, `CreatePlaylistDialog.kt`, `CreatePlaylistUiState.kt`, `CreatePlaylistViewModel.kt` | Lista, diálogo y su estado, y agrupación de las consultas de las pestañas |
| ~ | `feature/library (main)`: `BrowseDimension.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `EditTrackFields.kt`, `strings.xml` | Pestaña, botón, aviso, carga, búsqueda y textos |
| + | `feature/library (pruebas)`: `PlaylistViewBuilder.kt`, `CreatePlaylistViewModelTest.kt` | Diálogo: crear, cancelar, fallo y pulsaciones repetidas |
| ~ | `feature/library (pruebas)`: `LibraryUiStateTest.kt`, `LibraryViewModelTest.kt` | Pestaña, búsqueda, carga y lugar de la nueva |
| ~ | `feature/settings (main)`: `SourceFoldersViewModel.kt`, `SettingsSourceFoldersViewModel.kt` | Errores nuevos en sus `when` |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contrato, modelo, arquitectura y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| La playlist nueva quedaba tapada por el aviso si era la última: al cerrarse el teclado vuelve el minirreproductor y la lista se encoge. Se vio en el emulador | `PlaylistList.kt` | Corregido |
| Estado asignado sin `update` (§4.2) | `CreatePlaylistViewModel.kt` | Corregido |
| Playlists construidas a mano en las pruebas (§5.3), lista mutable pública en un *fake* (§4.2) y prueba fuera del paquete de su clase (§5.2) | Varias pruebas | Corregido. Queda una entidad y una lista construidas a mano, en `PlaylistRepositoryImplTest` y en la prueba instrumentada de las reglas |
| `createdPlaylistId` y el desplazamiento se guardan en la pantalla y no en el `ViewModel` (§4.2) | `LibraryScreen.kt`, `PlaylistList.kt` | Se mantiene: solo dicen a qué fila ir, como en `QueueScreen` |
| Error traducido sin `ErrorMapper` (§4.3) | `PlaylistRepositoryImpl.kt` | Se mantiene: es un único caso |
| El estado guarda que falló y no el error (§4.3) | `CreatePlaylistUiState.kt` | Se mantiene: con el nombre validado, el guardado es el único fallo posible |
| Estados leídos sin Turbine (§5.1), `Command` en la presentación (§2.3) y `java.text` en el dominio (§4.1) | Varios | Se mantienen: los dos primeros tienen precedente en el proyecto, y `java.text` es del JDK y no está prohibido |

**Revisar primero:** `Migrations.kt` (`MIGRATION_4_5`), que cambia la base del Oyente; después `PlaylistNameRules.kt` y el efecto de `PlaylistList.kt`.
