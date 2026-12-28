# Dev Agent Record — Historia #045: Escuchar seguido todo un género o un artista

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** abrir un género o un artista muestra directamente todas sus pistas definidas, en el orden de "Ordenar". Tocar una la reproduce y sigue con el resto, y "Reproducir en aleatorio" está también ahí. Una búsqueda no recorta la cola.
- **Cobertura de QA:** 16/20 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-05: continuar hasta el final | Alta | Exige el motor real. Recorrido en el emulador, bien |
  | QA-19: tiempos con 5000 pistas | Alta | **Sin validar:** exige un teléfono real. Ver "Tiempos con 5000 pistas" |
  | QA-15: pista no reproducible | Media | Se comprobó en el emulador, en un género, que se marca y no responde. Falta TalkBack |
  | QA-16: la repetición se desactiva | Media | Se comprobó en el emulador con "Reproducir en aleatorio". Tocar una pista usa la misma escritura |

- **Cobertura parcial:** sus reglas tienen pruebas, pero en la pantalla no se recorrió lo siguiente:
  - QA-07: tocar una pista con el aleatorio activo. Sus pruebas son las de US-019, comunes a cualquier origen.
  - QA-08 y QA-13: los seis órdenes. Las pruebas comparan la lista con la cola, no con "Todo".
  - QA-10: el mensaje sin pistas disponibles.
  - QA-11: volver a la lista después de "Editar información".
  - QA-12: "Sin género" y "Sin artista" con una sola pista.
- **Recorrido en el emulador (Android 15):** QA-03, QA-04, QA-05, QA-06, QA-17, QA-18 y QA-20, y parte de QA-15 y QA-16, sin fallos. Usa la biblioteca de `movil.py`, parecida a la de `qa.md`.
- **Pruebas instrumentadas:** 199 ejecutadas, sin fallos nuevos. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), conocidos desde antes. Después se agregó una prueba a `SavedSessionTest` y se ejecutó esa clase con `QueueSourceResolverImplTest`: 16 en verde.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1358 pruebas unitarias, 0 fallos.
- **Por probar en un dispositivo, en este orden:** (1) QA-19: con una biblioteca grande, abrir un género y un artista y tocar una pista del final; (2) QA-11: cambiar el género de una pista y volver; (3) TalkBack en la lista de un género.

## Tiempos con 5000 pistas

Desde el toque hasta que suena, medido en el emulador con el APK de depuración y el equipo cargado. Sirve para comparar, no para dar RN-09 por cumplida.

| Medida | Límite | 5000 pistas | 6 pistas |
|---|---|---|---|
| En un género, primera pista tras abrir Sonus | 1 s | **1,3 s** | 0,4 s |
| En un género, las siguientes | 1 s | mediana 0,93 s (**0,8 a 1,5 s**) | mediana 0,46 s |
| En un artista, primera pista tras abrir Sonus | 1 s | **1,4 s** | 0,7 s |
| En un artista, las siguientes | 1 s | mediana 0,84 s (0,8 a 1,0 s) | mediana 0,30 s |

- La primera pista ya superaba el límite en "Todo" (1,6 a 1,9 s, US-041). Las siguientes tardaban allí 0,5 s; no se repitió esa medida hoy, así que no se sabe si la diferencia es de la carga del equipo o de esta historia. No se optimizó nada.
- **Sin medir:** los 500 ms para mostrar la lista. Se tocaron las primeras pistas, no las del final.

## Cambios en comportamiento existente

- Los artistas de un género y los álbumes de un artista ya no se ven desde esas pestañas.
- Abrir algo desde una pestaña reemplaza el nivel abierto en lugar de apilarlo.
- `ListArtistsUseCase` y `ListAlbumsUseCase` ya no filtran por género ni por artista. Se quitaron los textos `library_empty_artists` y `library_empty_albums`.
- Herramientas: `emulador.py medir` acepta `genero` y `artista`, usa un servidor de adb propio y oculta los avisos de Android que tapaban Sonus.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `CatalogBrowseDao.kt`, `QueueSourceDao.kt`, `CatalogBrowseRepositoryImpl.kt`, `QueueSourceResolverImpl.kt` | Cola de un género y de un artista, y consultas sin los filtros que ya no se usan |
| + | `core/data (pruebas)`: `QueueSourceResolverImplTest.kt` | La cola coincide con la lista en los seis órdenes, "Sin género", "Sin artista" y cambios de etiquetas |
| ~ | `core/data (pruebas)`: `CatalogBrowseDaoTest.kt`, `SavedSessionTest.kt`, `UndefinedTracksTest.kt` | Consultas sin filtros, y cola guardada que no cambia al editar una pista |
| ~ | `core/domain (main)`: `PlaybackSource.kt`, `CatalogBrowseRepository.kt`, `ListAlbumsUseCase.kt`, `ListArtistsUseCase.kt` | Orígenes `Genre` y `Artist`, y filtros retirados |
| ~ | `core/domain (pruebas)`: `FakeCatalogBrowseRepository.kt`, `ListAlbumsUseCaseTest.kt`, `ListArtistsUseCaseTest.kt`, `PlayContextUseCaseTest.kt` | Reproducir desde un género y un artista, y filtros retirados |
| ~ | `feature/library (main)`: `BrowseDimension.kt`, `EmptyMessage.kt`, `LibraryNode.kt`, `LibraryRows.kt`, `LibraryScreen.kt`, `LibraryUiState.kt`, `LibraryViewModel.kt`, `strings.xml` | Niveles que llevan a las pistas, su origen, el aleatorio y los mensajes |
| ~ | `feature/library (pruebas)`: `EmptyMessageTest.kt`, `LibraryNodeTest.kt`, `LibraryUiStateTest.kt`, `LibraryViewModelTabsTest.kt`, `LibraryViewModelTest.kt` | Lista, origen, orden, búsqueda, volver y aleatorio en un género y un artista |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contratos, reglas, requisitos y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Una prueba resolvía las colas en la fase de comprobación (§5.1) | `QueueSourceResolverImplTest.kt` | Corregido |
| Abreviatura en español en un comentario (§2.1) | `LibraryViewModelTest.kt` | Corregido |
| Nombres de pruebas instrumentadas sin acentos graves ni "when" (§5.2) | `QueueSourceResolverImplTest.kt`, `CatalogBrowseDaoTest.kt` | Se mantiene: es la forma de todas las instrumentadas del proyecto. Falta la excepción en el estándar |
| Faltaba la prueba de QA-14 que pedía el plan | `SavedSessionTest.kt` | Corregido. Es posterior a la revisión independiente |

**Revisar primero:** el contrato `PlaybackSource`, con dos orígenes nuevos, y las consultas `genreTracks` y `artistTracks` de `QueueSourceDao.kt`. No hay migraciones.
