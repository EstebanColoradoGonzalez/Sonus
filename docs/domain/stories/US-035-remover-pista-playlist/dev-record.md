# Dev Agent Record — Historia #035: Remover una pista de una playlist

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** dentro de una playlist, el menú "⋮" de cada pista tiene "Quitar de la playlist". La pista sale al momento, con un aviso, y sigue en la biblioteca, en las demás playlists y en la cola. Las pistas "No reproducible" también tienen "⋮" ahí, solo con esa opción.
- **Cobertura de QA:** 13/14 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-05 | Alta | Es de pantalla, y el módulo no tiene pruebas de interfaz. Comprobado en el emulador |

- **Cobertura parcial:** de QA-01 a QA-04 y QA-13 se prueban los datos, el estado y los avisos, no la pantalla. De QA-07, la cola al volver a reproducir, no lo que suena. De QA-09, todo menos terminar el proceso. De QA-14, el guardado lento, no la pantalla.
- **Emulador (Android 15, versión de depuración, sin audio):** con la biblioteca escrita directamente en la base y audios en silencio, no con un escaneo.
  - Quitar la del medio, la única y una "No reproducible"; tocar su fila no hace nada (QA-01, QA-02, QA-03).
  - Búsqueda activa hasta vaciar la playlist (QA-04). Opciones del menú en "Música", "Podcasts", un álbum, una búsqueda y la playlist (QA-05).
  - Otras playlists, información de la biblioteca y punto de escucha iguales (QA-06).
  - Quitar B y C mientras suena B, con repetición y con aleatorio: sigue sonando, y no cambian la cola, la pista actual ni los modos (QA-07).
  - Fallo real al guardar, provocado con un *trigger* en la base, y reintento correcto (QA-08). Proceso terminado (QA-09). Volver a añadir (QA-10).
  - Tres seguidas en una playlist de 100: la lista no se mueve y hay un solo aviso (QA-13). Salir y girar justo después de la orden (QA-14).
  - Además, porque su código cambia: añadir a una playlist, abrir el formulario de edición y encolar sin sesión. Sin cierres inesperados.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1037 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 118 de `:core:data`; pasan 116, incluidas las 9 nuevas. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban en US-031 a US-034.
- **Sin probar:**
  - Escanear desde la aplicación después de quitar (QA-06, QA-09): solo se prueba en datos la purga que hace el escaneo.
  - En pantalla, quitar la primera y la última (QA-01), y el segundo paso de QA-10; los dos se prueban en datos.
  - La pista que deja de encontrarse (QA-12) y la orden repetida (QA-11), que se prueban en datos y en el `ViewModel`.
  - Salir al reproductor mientras se guarda (QA-14): se simula en el `ViewModel`.
  - Los 500 ms, sin medir. El lector de pantalla: solo se comprobó que el botón se describe "Opciones de Pista N".
  - Encolar con una sesión activa desde el menú: solo se comprobó el aviso sin sesión.
- **Por probar en un dispositivo, en este orden:** QA-07 escuchando; QA-06 y QA-09 con un escaneo; QA-03 con el lector de pantalla; QA-01 atendiendo al tiempo; encolar con una sesión activa.

## Cambios en comportamiento existente

- Las pistas "No reproducible" tienen "⋮" dentro de una playlist. En las demás listas siguen sin él.
- **Para las historias que reordenen pistas de una playlist:** quitar una pista deja un hueco en las posiciones.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `PlaylistDao.kt`, `PlaylistTrackCrossRef.kt`, `PlaylistRepositoryImpl.kt` | Borrar el vínculo y cambiar la fecha en una transacción |
| ~ | `core/data (pruebas)`: `PlaylistTracksTest.kt`, `PlaylistRepositoryImplTest.kt` | Quitar sobre una base real y con fallos |
| + | `core/domain (main)`: `RemoveTrackFromPlaylistUseCase.kt` | Caso de uso de quitar |
| ~ | `core/domain (main)`: `PlaylistCommand.kt`, `PlaylistRepository.kt` | Orden de quitar y puerto |
| + | `core/domain (pruebas)`: `RemoveTrackBuilder.kt`, `RemoveTrackFromPlaylistUseCaseTest.kt` | *Builder* de la orden, y pruebas del caso de uso |
| ~ | `core/domain (pruebas)`: `FakePlaylistRepository.kt` | Quitar en el repositorio falso |
| + | `feature/library (main)`: `TrackActions.kt`, `TrackOption.kt`, `TrackRow.kt`, `RemoveFromPlaylistViewModel.kt` | Avisos al quitar, opciones del menú y fila de la pista en su propio archivo |
| ~ | `feature/library (main)`: `LibraryEventsEffect.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `TrackOptionsMenu.kt`, `strings.xml` | Menú con lista de opciones, acciones agrupadas, eventos reunidos y textos |
| + | `feature/library (pruebas)`: `RemoveFromPlaylistViewModelTest.kt` | Avisos, orden repetida, fallo y guardado lento |
| ~ | `feature/library (pruebas)`: `LibraryViewModelTest.kt` | La lista al quitar, con y sin búsqueda |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/domain/definition/requirements_specification.md` | Contrato, modelo, requisito RF-05, arquitectura y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| La entrada pública es `onRemove`, no `onCommand` (§3.2) | `RemoveFromPlaylistViewModel.kt` | Se mantiene: hay una sola orden, y los `ViewModel` del reproductor ya usan métodos `onX` |
| Orden construida a mano (§5.3) | `RemoveFromPlaylistViewModelTest.kt` | Se mantiene: son valores esperados, como en las pruebas vecinas, y el *builder* de `:core:domain` no es visible desde este módulo |
| Nombres de prueba sin acentos graves (§5.2) | `PlaylistTracksTest.kt` | Se mantiene: es el estilo de las pruebas instrumentadas del archivo |
| `javax` después de `kotlinx` en los imports (§3.3) | `RemoveFromPlaylistViewModel.kt` | Se mantiene: `ktlint` lo acepta así, y es el orden del resto del proyecto |

**Revisar primero:** `TRG-PLST-04` en `interfaces_contract.md`, que ahora devuelve si la pista estaba; después `removeTrack` en `PlaylistRepositoryImpl.kt` y las opciones de cada fila en `TrackRow.kt`. No hay migración de datos.
