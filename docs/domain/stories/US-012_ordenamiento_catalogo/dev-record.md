## Dev Agent Record — Dev-Rápido

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Detekt | `browseTracks` alcanzó 6 parámetros al añadir `sort` y superó `LongParameterList` (umbral 6) | Se aplicó `@Suppress("LongParameterList")` al método del DAO, misma convención ya usada por `insertTrack` en `CatalogBrowseDaoTest` |
| 2 | Ktlint | La línea del `combine(backStack, debouncedFilter, activeSort)` en `LibraryViewModel` superó 120 caracteres (no autocorregible) | Se partió el lambda a multilínea; `./gradlew ktlintFormat` normalizó el resto |

### Completion Notes

- ⚡ Dev-Rápido: **Ordenamiento de la vista del catálogo (US-012)**. Se extendió la feature de US-010/US-011 sin crear capas nuevas ni cambiar el esquema Room: `BrowseQuery` gana `sort: TrackSort = TITLE_ASC`, un nuevo `enum TrackSort` (6 criterios de `TRG-NAV-01`), `CatalogBrowseDao.browseTracks` aplica un `ORDER BY` condicional (`CASE`) que coloca los valores ausentes (centinela `id = 1`, `title`/`trackNumber` `NULL`) al final en criterios ascendentes y al inicio en `TITLE_DESC` (Esc 8 / Invariante 4), y `LibraryViewModel` incorpora el criterio como tercera dimensión del flujo reactivo **sin debounce** (reordenar es inmediato, [RNF-01]).
- **Decisión de alcance (PO)**: la vista de un álbum concreto **conserva el orden por número de pista** de US-010; el selector global aplica solo a las listas planas. Por eso `browseAlbumTracks` queda intacto y el `Repository` solo reenvía `query.sort` a `browseTracks`.
- El criterio **no se persiste** (CT-02 / RNF-07): vive solo en un `MutableStateFlow` transitorio del ViewModel. El `ORDER BY` corre indexado en la consulta `Flow` de Room, fuera del hilo principal (RNF-03), nunca en memoria.
- **Sin cambio de esquema, sin migración, sin dependencias ni DI nuevas** (`FakeCatalogBrowseRepository` ya captura la `BrowseQuery` completa por ser `data class`).
- Quality gate JVM verde: `./gradlew check` (ktlint, detekt, unitarias, Android lint y pruebas de arquitectura/autarquía/no-INTERNET de `:app`). El `kspDebugKotlin` compiló el `@Query`, validando el SQL del `ORDER BY` condicional. Se añadieron 5 casos a `LibraryViewModelTest`.
- **Pendiente de entorno**: `CatalogBrowseDaoTest` (instrumentado, +6 casos de ordenamiento por criterio y colocación de ausentes) requiere emulador/dispositivo; no ejecutable en este entorno de sesión.

### File List

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| Creado | `core/domain/.../model/TrackSort.kt` | `enum TrackSort` con los 6 criterios (contrato §2.5), default `TITLE_ASC` |
| Modificado | `core/domain/.../model/BrowseQuery.kt` | Campo `sort: TrackSort = TrackSort.TITLE_ASC` + KDoc |
| Modificado | `core/domain/.../port/CatalogBrowseRepository.kt` | KDoc de `browse`: orden por criterio salvo dentro de un álbum |
| Modificado | `core/data/.../local/room/converter/RoomTypeConverters.kt` | Converter `TrackSort` ↔ nombre estable (binding de `:sort`) |
| Modificado | `core/data/.../local/room/dao/CatalogBrowseDao.kt` | Parámetro `sort` y `ORDER BY` condicional (`CASE`) en `browseTracks`; `browseAlbumTracks` intacto |
| Modificado | `core/data/.../repository/CatalogBrowseRepositoryImpl.kt` | Reenvío de `query.sort` a `browseTracks` (ruta de álbum sin cambios) |
| Modificado | `feature/library/.../browse/LibraryCommand.kt` | Comando `SetSort(sort: TrackSort)` |
| Modificado | `feature/library/.../browse/LibraryUiState.kt` | Campo `activeSort` y `toBrowseQuery(textFilter, sort)` |
| Modificado | `feature/library/.../browse/LibraryViewModel.kt` | `MutableStateFlow<TrackSort>` sin debounce, combinado en `contentFlow`/`uiState`; manejo de `SetSort` |
| Modificado | `feature/library/.../browse/LibraryScreen.kt` | Integración del `SortSelector` en el scaffold |
| Modificado | `feature/library/.../browse/LibraryRows.kt` | Componente `SortSelector` (botón + `DropdownMenu` de 6 opciones, activa marcada) |
| Modificado | `feature/library/src/main/res/values/strings.xml` | `library_sort_button` + 6 etiquetas de criterio en español |
| Modificado | `core/data/src/androidTest/.../dao/CatalogBrowseDaoTest.kt` | Parámetro `sort` en llamadas existentes + `dateAddedMs` en el helper + 6 casos de ordenamiento |
| Modificado | `feature/library/src/test/.../browse/LibraryViewModelTest.kt` | +5 casos (default, reenvío del criterio, no-reset de filtro, persistencia entre dimensiones, álbum sin criterio global) |
| Creado | `docs/domain/stories/US-012_ordenamiento_catalogo/refinamiento.md` | Plan técnico |
| Creado | `docs/domain/stories/US-012_ordenamiento_catalogo/dev-record.md` | Este registro |
| Modificado | `docs/domain/stories/US-012_ordenamiento_catalogo/index.md` | Fase Refinamiento → ✅ Completada |

### Métricas Dev-Rápido

- Tiempo sesión IA: ~35 min
- Tareas manuales DoD: 0 min
- Tiempo total: ~35 min
