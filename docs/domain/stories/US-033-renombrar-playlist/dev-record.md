# Dev Agent Record — Historia #033: Renombrar una playlist

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** cada playlist de la pestaña "Playlists" tiene un botón "⋮" con la opción "Renombrar". Abre un diálogo con el nombre actual seleccionado y, al guardar, la lista muestra la playlist en su nuevo lugar.
- **Cobertura de QA:** 15/16 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-15 | Baja | La búsqueda ya tiene prueba en US-032. Con una playlist renombrada, comprobado en el emulador |

- **Cobertura parcial:** de QA-01, QA-02, QA-03, QA-08 y QA-16 se prueban los estados, no la pantalla. De QA-10 y QA-14, que en la base solo cambian el nombre y la fecha de esa playlist.
- **Emulador (Android 15, versión de depuración, sin audio):**
  - Menú, diálogo, botón y tecla de confirmar, nombre vacío, sin cambios, repetido y con cambios mínimos, y las tres formas de cancelar (QA-01, QA-02, QA-04, QA-05, QA-06, QA-08, QA-12).
  - 40 playlists: la renombrada se ve al final, al principio y sin cambiar de lugar, también con el minirreproductor y el aviso visibles (QA-03).
  - 100 y 101 letras, y una letra al final y al principio de un nombre de 100 (QA-07). Espacios en los extremos y en medio (QA-11).
  - Fallo real al guardar, provocado con un *trigger* en la base, reintento y cambio de nombre (QA-09).
  - Tres toques en "Guardar" y la tecla de confirmar a la vez: un solo aviso (QA-13).
  - Terminar el proceso y escanear (QA-10). Buscar y limpiar (QA-15).
  - Girar con el nombre seleccionado, con otro escrito y con el error; el aviso no se repite (QA-16).
  - Con un álbum sonando, la posición siguió avanzando y la cola no cambió (QA-14).
  - Crear una playlist, porque su diálogo ahora es compartido: igual que antes.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 997 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 96 de `:core:data`; pasan 94, incluidas las 2 de esta historia. Fallan 2 de `CatalogBrowseDaoTest`, las mismas que registraron US-031 y US-032.
- **Sin probar:** pegar textos en el campo, incluidos el de dos líneas y el emoji (se prueba la regla, no el portapapeles); el lector de pantalla, del que solo se comprobó la descripción del botón; y girar o volver atrás durante un guardado lento, que solo se simula en el `ViewModel`.
- **Por probar en un dispositivo, en este orden:** QA-14 escuchando, QA-07 y QA-11 pegando los textos, y QA-02 con el lector de pantalla.

## Cambios en comportamiento existente

- El diálogo de crear una playlist usa ahora `PlaylistNameDialog`, el mismo de renombrar. Su comportamiento no cambia.
- El evento `PlaylistCreated` lleva la playlist completa, y no solo su `id`: la lista se desplaza cuando la contiene con ese nombre.
- **Limitación en horizontal:** como en US-032, con el teclado abierto no caben los botones del diálogo. Se puede confirmar con el teclado, o cerrarlo para verlos. El mensaje de error sí se ve.
- **Para US-037:** si la playlist ya no existe, el diálogo muestra el mensaje de fallo al guardar. `PlaylistOptionsMenu` es el lugar para "Eliminar".

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt` | Cambio del nombre por `id`, con sus fallos traducidos |
| ~ | `core/data (pruebas)`: `PlaylistDaoTest.kt`, `PlaylistRepositoryImplTest.kt` | DAO, playlist inexistente y fallo al guardar |
| + | `core/domain (main)`: `RenamePlaylistUseCase.kt` | Caso de uso que valida y renombra |
| ~ | `core/domain (main)`: `PlaylistCommand.kt`, `PlaylistRepository.kt` | Orden y puerto |
| + | `core/domain (pruebas)`: `RenamePlaylistBuilder.kt`, `RenamePlaylistUseCaseTest.kt` | Reglas del nombre, orden tras renombrar y *builder* de la orden |
| ~ | `core/domain (pruebas)`: `FakePlaylistRepository.kt` | Renombrar en el doble |
| + | `feature/library (main)`: `PlaylistOptionsMenu.kt`, `PlaylistDialogs.kt`, `PlaylistNameDialog.kt`, `RenamePlaylistCommand.kt`, `RenamePlaylistDialog.kt`, `RenamePlaylistUiState.kt`, `RenamePlaylistViewModel.kt` | Menú "⋮", diálogo compartido, y diálogo de renombrar con su estado |
| ~ | `feature/library (main)`: `LibraryScreen.kt`, `LibraryUiEvent.kt`, `LibraryUiState.kt`, `PlaylistList.kt`, `CreatePlaylistDialog.kt`, `CreatePlaylistViewModel.kt`, `strings.xml` | Botón en la fila, aviso, desplazamiento por nombre, diálogo de crear sobre el compartido y textos |
| + | `feature/library (pruebas)`: `RenamePlaylistViewModelTest.kt` | Diálogo: abrir, sin cambios, recorte, cancelar, fallo y pulsaciones repetidas |
| ~ | `feature/library (pruebas)`: `LibraryUiStateTest.kt`, `CreatePlaylistViewModelTest.kt` | Lugar de la renombrada solo con su nombre nuevo, y evento de crear |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/interfaces_contract.md` | Contrato, arquitectura y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Órdenes construidas a mano repetidamente en las pruebas (§5.3) | `RenamePlaylistUseCaseTest.kt` | Corregido con `RenamePlaylistBuilder`. En las pruebas de los dos `ViewModel` queda una por archivo |
| Nombres de prueba sin acentos graves (§5.2) | `PlaylistDaoTest.kt` | Se mantiene: es instrumentada, y ninguna del proyecto los usa |
| Error traducido sin `ErrorMapper` (§4.3) | `PlaylistRepositoryImpl.kt` | Se mantiene, como en US-032: esa clase no existe en el proyecto |
| El estado guarda que falló y no el error (§4.3) | `RenamePlaylistUiState.kt` | Se mantiene: los dos fallos posibles muestran el mismo texto, aprobado en el plan |
| `if … else` de una línea sin llaves (§3.1) | `RenamePlaylistViewModel.kt`, `FakePlaylistRepository.kt` | Se mantiene: son expresiones, como en `CreatePlaylistViewModel` |

**Revisar primero:** `PlaylistNameDialog.kt`, que ahora usan crear y renombrar; después `indexOfPlaylist` en `LibraryUiState.kt` y `TRG-PLST-02` en `interfaces_contract.md`.
