# Refinamiento Técnico (Developer)

**Autor**: Esteban Colorado González | **Fecha**: 2026-07-28

## Plan: Ordenamiento de la Vista del Catálogo (US-012)

**Arquitectura**: Clean Architecture en 3 capas (`Presentación → Dominio ← Datos`), MVVM, Single-Activity + Jetpack Compose, Room, Hilt. Se **extiende** la feature análoga ya implementada de US-010/US-011 (`feature:library/presentation/browse` + `CatalogBrowseRepository`/`CatalogBrowseDao` + `BrowseQuery`), materializando el campo `sort: TrackSort` de `TRG-NAV-01` (interfaces_contract §2.5) con su default `TITLE_ASC`. **No se crean capas nuevas ni se cambia el esquema Room**: el ordenamiento es una cláusula `ORDER BY` indexada sobre columnas existentes; cada artefacto de US-012 amplía uno existente.

### Decisión de alcance (confirmada con el PO)

El selector global de ordenamiento aplica a las **listas planas de pistas** (Música/Podcasts en la raíz y cualquier nivel con filtro textual/taxonómico activo). Al **abrir un álbum concreto** (drill Género→Artista→Álbum→Pistas) se **conserva el orden natural por número de pista** de US-010: la vista de álbum no honra el criterio global. Esto preserva el comportamiento de US-010 Esc 6 y limita el cambio de `ORDER BY` a la ruta `browseTracks`.

### Feature análoga (leída completa)

- `core/domain/model/BrowseQuery.kt` — su KDoc ya anticipa: *"The sort criterion (US-012, `TrackSort`) is still out of scope and will extend this query later"*.
- `core/domain/model/ContentType.kt` — patrón de `enum` de dominio (serializado por nombre estable, no ordinal).
- `core/domain/usecase/BrowseCatalogUseCase.kt`, `core/domain/port/CatalogBrowseRepository.kt` — puerto/caso de uso de lectura reactiva (`Flow<List<TrackView>>`); reenvían la `BrowseQuery` completa sin cambios.
- `core/data/repository/CatalogBrowseRepositoryImpl.kt`, `core/data/local/room/dao/CatalogBrowseDao.kt` — enrutado `browse()` → `browseTracks`/`browseAlbumTracks`; centinelas `id = 1` y `NULL` ordenados al final vía `ORDER BY … IS NULL` / `id = 1`.
- `core/data/local/room/converter/RoomTypeConverters.kt` — enums de dominio ↔ nombre estable para binding de Room.
- `feature/library/presentation/browse/{LibraryViewModel,LibraryUiState,LibraryCommand,LibraryScreen,LibraryRows}.kt` — MVVM: back-stack + `flatMapLatest` + `combine`, `StateFlow<UiState>`, `LazyColumn`; `SearchField` como componente en `LibraryRows`.
- Tests: `core/data/src/androidTest/.../CatalogBrowseDaoTest.kt`, `feature/library/src/test/.../LibraryViewModelTest.kt`, `core/domain/src/test/.../fake/FakeCatalogBrowseRepository.kt` (captura la `BrowseQuery` completa).

### Patrón identificado

| Capa / archivo | Responsabilidad | Cómo la extiende US-012 |
| --- | --- | --- |
| `TrackSort` (dominio, **nuevo**) | Criterios de ordenamiento del contrato | `enum` con los 6 valores de `TRG-NAV-01`; default de negocio `TITLE_ASC` |
| `BrowseQuery` (dominio) | Intersección de filtros; `null` = sin restricción | Añadir `sort: TrackSort = TrackSort.TITLE_ASC` |
| `RoomTypeConverters` (datos) | Enums de dominio ↔ nombre estable | Añadir converter `TrackSort` ↔ `name` (binding del parámetro `:sort`) |
| `CatalogBrowseDao` (datos) | Consultas `Flow` de solo lectura con `ORDER BY` en SQL | Parámetro `sort: TrackSort` + `ORDER BY` condicional (`CASE`) **solo en `browseTracks`**; `browseAlbumTracks` intacto |
| `CatalogBrowseRepositoryImpl` (datos) | Enruta `browse(query)` al DAO | Pasar `query.sort` a `browseTracks`; ruta de álbum sin cambios |
| `LibraryViewModel` (presentación) | Back-stack + contenido reactivo | `MutableStateFlow<TrackSort>` (default `TITLE_ASC`) → `combine` en el `contentFlow` (sin debounce; reordenar es inmediato) |
| `LibraryUiState` | Estado inmutable de la pantalla | `activeSort: TrackSort`; `toBrowseQuery(textFilter, sort)` inyecta el criterio en las rutas planas |
| `LibraryScreen`/`LibraryRows` | Pestañas, breadcrumb, listas, estados vacíos | `SortSelector` (botón + `DropdownMenu` con las 6 opciones, la activa resaltada) visible sin scroll |

### Decisiones técnicas derivadas

- **Sin cambio de esquema / sin migración** — el ordenamiento opera sobre columnas existentes (`track.title`, `album.name`, `artist.name`, `track.trackNumber`, `track.dateAddedMs`); la BD conserva su versión actual. `ORDER BY` en SQLite corre en la consulta indexada (lección aprendida de la HU: **nunca** ordenar en memoria sobre la lista cargada — rompe [RNF-01] y la paginación).
- **`ORDER BY` condicional por `CASE`** en `browseTracks`: un primer término coloca el valor ausente al extremo correcto (centinela `artistId/albumId = 1`, `title`/`trackNumber` `NULL` → **al final** en criterios ascendentes, **al inicio** en `TITLE_DESC`; `DATE_ADDED_DESC` no tiene ausencia — `dateAddedMs` siempre presente) y términos `CASE WHEN :sort = 'X' THEN col END` con la dirección `ASC`/`DESC` propia de cada criterio (Escenario 8 / Invariante 4). Desempate determinista final por `title`/`id`.
- **Binding del criterio vía converter** — `TrackSort` se pasa como tipo de dominio al DAO y Room lo serializa a su nombre estable (`'TITLE_ASC'`, …) con un `@TypeConverter`, coherente con `ContentType`/`TrackAvailability`. El `enum` se compara contra literales `snake`/`UPPER` en el `CASE`.
- **Álbum conserva número de pista** (decisión de alcance) — `browseAlbumTracks` **no** recibe `sort`; su `ORDER BY t.trackNumber IS NULL, t.trackNumber ASC, t.title` de US-010 permanece intacto. El `Repository` solo reenvía `query.sort` a la ruta `browseTracks`.
- **Sin debounce para el criterio** — a diferencia del filtro textual, cambiar el ordenamiento es una selección discreta e inmediata; el `activeSort` es un `MutableStateFlow` combinado directamente en el `contentFlow` (reordena vía `flatMapLatest` sin ventana de espera, [RNF-01] < 500 ms).
- **Cero persistencia del criterio** (CT-02 / RNF-07 / Invariante 3) — el `activeSort` vive **solo** en un `MutableStateFlow` transitorio del ViewModel; **no** se usa `SavedStateHandle`, `AppSettings` ni Room. Se restaura a `TITLE_ASC` al recrear el proceso, por diseño. No se registra qué criterio usa el Oyente ni con qué frecuencia.
- **Ordenamiento independiente de los filtros** (Esc 5/6) — el criterio se combina como tercera dimensión junto a `backStack` y `debouncedFilter`; cambiarlo **no** resetea filtros taxonómicos ni el término textual, y se aplica sobre el subconjunto ya filtrado.
- **No aplica a listas de dimensiones** (regla de negocio) — géneros/artistas/álbumes como entidades conservan su orden alfabético con centinela al final; el criterio solo afecta `LibraryContent.Tracks`.
- **Hilo principal libre** (RNF-03 / CT-08) — el `ORDER BY` corre dentro de la consulta `Flow` de Room, fuera del *Main Thread*. Sin cambios de dispatcher.
- **Sin dependencias nuevas, sin DI nueva** — no cambian constructores ni *bindings* Hilt; `FakeCatalogBrowseRepository` ya captura la `BrowseQuery` completa (incluye `sort` por ser `data class`).

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [ ] **T1: `TrackSort` (enum, nuevo)** — 6 criterios `TITLE_ASC, TITLE_DESC, ALBUM_ASC, ARTIST_ASC, DATE_ADDED_DESC, TRACK_NUMBER_ASC` con KDoc (contrato §2.5) — `core/domain/model/TrackSort.kt` (Base: `core/domain/model/ContentType.kt`)
- [ ] **T2: `BrowseQuery` + `sort`** — añadir `val sort: TrackSort = TrackSort.TITLE_ASC` y actualizar KDoc — `core/domain/model/BrowseQuery.kt`

#### Fase 2 — Datos (`:core:data`)

- [ ] **T3: `RoomTypeConverters`** — `@TypeConverter` `TrackSort` ↔ `name` — `core/data/local/room/converter/RoomTypeConverters.kt`
- [ ] **T4: `CatalogBrowseDao`** — parámetro `sort: TrackSort` y `ORDER BY` condicional (`CASE`) en `browseTracks` (colocación de ausentes + dirección por criterio); `browseAlbumTracks` sin cambios — `core/data/local/room/dao/CatalogBrowseDao.kt`
- [ ] **T5: `CatalogBrowseRepositoryImpl`** — reenviar `query.sort` a `browseTracks`; ruta de álbum intacta — `core/data/repository/CatalogBrowseRepositoryImpl.kt`

#### Fase 3 — Presentación (`:feature:library`)

- [ ] **T6: `LibraryCommand`** — añadir `SetSort(sort: TrackSort)` — `feature/library/.../browse/LibraryCommand.kt`
- [ ] **T7: `LibraryUiState`** — añadir `activeSort: TrackSort = TrackSort.TITLE_ASC`; extender `LibraryNode.toBrowseQuery(textFilter, sort)` para inyectar el criterio en las rutas planas — `feature/library/.../browse/LibraryUiState.kt`
- [ ] **T8: `LibraryViewModel`** — `MutableStateFlow<TrackSort>` (default `TITLE_ASC`), `combine` en `contentFlow` (nodo + filtro + criterio) y en `uiState`; manejar `SetSort`; aplicar el criterio a raíz Música/Podcasts y a la ruta filtrada, **no** a álbum — `feature/library/.../browse/LibraryViewModel.kt`
- [ ] **T9: `LibraryScreen` + `LibraryRows`** — `SortSelector` (botón con icono/etiqueta del criterio activo + `DropdownMenu` de 6 opciones, la activa con marca) visible sin scroll junto al `SearchField` — `feature/library/.../browse/LibraryScreen.kt` (+ componente en `LibraryRows.kt` si detekt `TooManyFunctions` lo exige)
- [ ] **T10: `strings.xml`** — claves inglés / valor español: `library_sort_label`, `library_sort_title_asc` («Título A→Z»), `library_sort_title_desc` («Título Z→A»), `library_sort_album_asc` («Álbum A→Z»), `library_sort_artist_asc` («Artista A→Z»), `library_sort_date_added_desc` («Más recientes primero»), `library_sort_track_number_asc` («Número de pista») — `feature/library/src/main/res/values/strings.xml`

#### Fase 4 — Pruebas

- [ ] **T11: `CatalogBrowseDaoTest`** (instrumentado) — `browseTracks` por cada criterio: `TITLE_ASC` (default), `TITLE_DESC`, `ALBUM_ASC`, `ARTIST_ASC`, `DATE_ADDED_DESC`, `TRACK_NUMBER_ASC`; colocación consistente de ausentes al final (ASC) y al inicio (`TITLE_DESC`) — Esc 8/Invariante 4; verificar que `browseAlbumTracks` conserva el orden por número de pista — `core/data/src/androidTest/.../CatalogBrowseDaoTest.kt`
- [ ] **T12: `LibraryViewModelTest`** — criterio por defecto `TITLE_ASC` al iniciar (Esc 1); `SetSort` reenvía el criterio en la `BrowseQuery` de una lista plana (Esc 2); cambiar criterio no resetea filtro textual/dimensión (Esc 5/6); el criterio persiste al cambiar de dimensión; abrir álbum **no** reenvía el criterio global — `feature/library/src/test/.../LibraryViewModelTest.kt`

#### Fase 5 — Calidad (quality gate)

- [ ] **T13: `./gradlew ktlintCheck detekt konsistTest testDebugUnitTest`** verdes (formato, estático, arquitectura, unitarias). Verificar ausencia de `android.permission.INTERNET` (CT-01). Los tests instrumentados (T11) requieren emulador/dispositivo.

### Checklist

☑ Feature análoga leída completa (US-010/US-011 `feature:library/browse`) | ☑ TODOS los artefactos identificados (dominio, converter, DAO/SQL, repositorio, presentación, strings, tests) | ☑ Sin cambio de esquema / migración | ☑ Sin dependencias ni DI nuevas | ☑ Respeta dirección de dependencias y estándares | ☑ `ORDER BY` indexado (no en memoria) | ☑ Álbum conserva número de pista (decisión PO) | ☑ Cero persistencia del criterio (CT-02/RNF-07)
