# Dev Agent Record — Historia #037: Eliminar una playlist

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** el menú "⋮" de cada playlist tiene la opción "Eliminar". Un diálogo pide confirmación, con el nombre y el número de pistas. Al confirmar, la playlist desaparece con un aviso. No cambian las pistas, sus archivos, las demás playlists, la cola ni lo que suena.
- **Cobertura de QA:** 12/13 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-12 | Media | Búsqueda y desplazamiento son de pantalla. Comprobado en el emulador |

- **Cobertura parcial:** de QA-01, QA-02, QA-03, QA-10 y QA-13 se prueban el estado y los avisos, no la pantalla. De QA-04, QA-05 y QA-09, los datos guardados, no los archivos, el sonido ni el proceso terminado.
- **Emulador (Android 15, versión de depuración, sin audio ni animaciones).** Tras el último cambio, que solo desplaza el diálogo hasta el error, se repitieron QA-08, QA-13 y el nombre largo en horizontal. La biblioteca se escribió directamente en la base, con audios en silencio.
  - Menú, los cinco textos y el nombre de 100 caracteres, también en horizontal (QA-02). Eliminar y las tres formas de cancelar (QA-01, QA-03).
  - Las demás playlists, la biblioteca, los archivos y el punto de escucha no cambian (QA-04). No vuelve tras terminar el proceso (QA-09).
  - Eliminar la que suena, sin y con aleatorio, "Siguiente" y restaurar la sesión (QA-05).
  - La última, y dos con el mismo nombre (QA-06, QA-07).
  - Fallo real, cancelar, reabrir, girar y reintentar (QA-08, QA-13).
  - Guardado lento real, de un par de segundos: tres toques en "Eliminar", "Cancelar", atrás y tocar fuera no cierran el diálogo. Al girar, un solo aviso (QA-10, QA-13).
  - Orden que no encuentra la playlist (QA-11, simulado en la base). Buscar y desplazarse con 50 playlists (QA-12).
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1085 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** ejecutadas las 136 de `:core:data`; pasan 134, incluidas las 8 nuevas. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban en US-031 a US-036.
- **Sin probar:**
  - Escanear desde la aplicación después de eliminar (QA-09): se prueba en datos.
  - Los 500 ms, sin medir (QA-01). La continuidad del sonido, sin escuchar (QA-05).
  - El lector de pantalla.
- **Por probar en un dispositivo, en este orden:** QA-05 escuchando; QA-09 con un escaneo; QA-08 con el lector de pantalla, que debe leer el error.

## Cambios en comportamiento existente

- `PlaylistList` recibe sus acciones agrupadas en `PlaylistActions`. Abrir y renombrar una playlist se comportan igual.
- **Limitación, como en las demás historias de playlists:** si se gira la pantalla justo después de que aparezca el aviso, el aviso se pierde. La playlist queda eliminada.
- **Para US-038:** la confirmación de `TRG-FILE-01` sí va en la orden. La excepción de P4 y de `coding-standards.md` §4.3 es solo para eliminar playlists.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt` | Borrado por `id`, con sus fallos traducidos |
| + | `core/data (pruebas)`: `PlaylistDeletionTest.kt` | Room: vínculos, biblioteca, cola, sesión, nombre repetido, fallo real y escaneo |
| ~ | `core/data (pruebas)`: `PlaylistRepositoryImplTest.kt` | Éxito, playlist inexistente y fallo |
| + | `core/domain (main)`: `DeletePlaylistUseCase.kt` | Caso de uso |
| ~ | `core/domain (main)`: `PlaylistCommand.kt`, `PlaylistRepository.kt` | Orden y puerto |
| + | `core/domain (pruebas)`: `DeletePlaylistBuilder.kt`, `DeletePlaylistUseCaseTest.kt` | Eliminar solo la pedida, fallo sin reintento, y *builder* de la orden |
| ~ | `core/domain (pruebas)`: `FakePlaylistRepository.kt` | Eliminar en el doble |
| + | `feature/library (main)`: `PlaylistActions.kt`, `DeletePlaylistCommand.kt`, `DeletePlaylistDialog.kt`, `DeletePlaylistUiState.kt`, `DeletePlaylistViewModel.kt` | Diálogo de confirmación con su estado, y acciones de la lista |
| ~ | `feature/library (main)`: `LibraryEventsEffect.kt`, `LibraryScreen.kt`, `LibraryUiEvent.kt`, `PlaylistList.kt`, `PlaylistOptionsMenu.kt`, `PlaylistDialogs.kt`, `strings.xml` | Opción "Eliminar", aviso, diálogo y textos |
| + | `feature/library (pruebas)`: `DeletePlaylistViewModelTest.kt` | Diálogo: abrir, cancelar, fallo, reintento, pulsaciones repetidas y playlist inexistente |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/coding-standards.md`, `docs/architecture/interfaces_contract.md` | Contrato, arquitectura, precisión de §4.3 y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| En horizontal, con un nombre muy largo, el mensaje de error quedaba bajo la parte visible | `DeletePlaylistDialog.kt` | Corregido: el diálogo se desplaza hasta el error |
| §5.2: nombres de prueba sin acentos graves | `PlaylistDeletionTest.kt` | No se aplica: con `minSdk` 26, un nombre con espacios no es válido en `androidTest`. Todas las instrumentadas usan esa forma |
| §5.2: la clase de prueba no lleva el nombre de la clase probada | `PlaylistDeletionTest.kt` | No se aplica: agrupa por tema, como `PlaylistTracksTest` y `SavedSessionTest` |
| §3.3: `javax` después de `kotlinx` en los imports | `DeletePlaylistViewModel.kt` | No se aplica: es el orden que acepta ktlint en el proyecto |
| Error interno de lint al analizar `MiniPlayerScaffoldTest.kt`, ajeno a la historia | — | Sin causa conocida. No se repitió al ejecutar de nuevo, sin cambios |

**Revisar primero:** la precisión de `coding-standards.md` §4.3 y de P4 en `interfaces_contract.md`: la orden de eliminar una playlist no lleva la confirmación. No hay migración de datos.
