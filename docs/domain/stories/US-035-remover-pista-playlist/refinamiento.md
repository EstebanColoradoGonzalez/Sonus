# Refinamiento Técnico — Historia #035: Remover una pista de una playlist

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Función análoga:** US-034, el camino inverso: `PlaylistCommand.AddTracks` → `AddTracksToPlaylistUseCase` → `PlaylistRepositoryImpl` → `PlaylistDao`, y `AddToPlaylistViewModel` para los avisos.

No cambia el esquema de la base. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **Quitar devuelve `OperationResult<Boolean>`: si la pista estaba.** Con `false` no hay aviso ni cambia `updatedAtMs` (RN-07). Dos órdenes seguidas dan un solo aviso sin bloquear nada en la pantalla, y así se pueden quitar varias pistas seguidas.
2. **Borrar el vínculo y cambiar la fecha van en una transacción.** Si falla, la pista sigue en su lugar (Escenario 8). No se mira si la pista existe ni su estado, y por eso sirve también para las `UNSUPPORTED` y las `MISSING` (RN-02, RN-08).
3. **No se renumera.** `nextPosition` y las consultas ya admiten huecos (RN-05).
4. **`RemoveFromPlaylistViewModel` propio, como crear, renombrar y añadir.** No tiene estado, solo avisos. Vive con la biblioteca: el guardado termina aunque el Oyente salga de la playlist, abra el reproductor o gire la pantalla, y el aviso espera a que vuelva. Además, `LibraryViewModel` está en el límite de funciones y de complejidad de detekt.
5. **El menú recibe una lista de opciones (`TrackOption`).** La fila decide cuáles: las cuatro actuales si la pista es reproducible, y "Quitar de la playlist" al final si la lista es una playlist. Sin opciones no hay botón, así que las "No reproducible" siguen sin él en las demás listas (Escenario 5).
6. **`TrackActions` agrupa lo que se puede hacer con una pista fuera de `LibraryViewModel`:** añadirla, editarla y quitarla. Evita pasar otro parámetro por tres funciones, que superaría el límite de detekt.

## Interpretaciones a confirmar

1. **Si Sonus deja de encontrar una pista con su menú abierto, lo normal es que la fila y el menú desaparezcan juntos,** porque la lista se actualiza sola. RN-08 cubre el instante anterior: si la orden llega a salir, la pista se quita, con su aviso. Se prueba en datos, no en pantalla.
2. **Si la playlist ya no existe, es como si la pista no estuviera:** sin cambios ni aviso. Hoy no puede ocurrir (US-037).

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `inTransaction`, `PlaylistDao.updateDate`, `PlaylistDao.nextPosition` | Se reutilizan | Misma transacción y mismo fallo tipado que al añadir |
| `LibraryContent.PlaylistTracks`, `EmptyBody`, `shuffleSource` | Se reutilizan | Vacía, búsqueda y aleatorio ya se actualizan solos (Escenarios 2 y 4) |
| `PlaylistCommand`, `PlaylistRepository`, `PlaylistDao`, `PlaylistRepositoryImpl` | Se amplían | Orden de quitar |
| `LibraryUiEvent` | Se amplía | `TrackRemovedFromPlaylist` y `TrackNotRemoved` |
| `TrackOptionsMenu`, `ContentList` | Se amplían | Lista de opciones y acciones agrupadas |
| `TrackRow` | Se mueve a `TrackRow.kt` | `LibraryRows.kt` está en el límite de funciones |
| `RemoveTrackFromPlaylistUseCase`, `RemoveFromPlaylistViewModel`, `TrackOption`, `TrackActions` | Se crean | Orden, avisos y menú |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | T1 a T4 |
| Sufijos `UseCase`, `Command`, `ViewModel` | §2.3 | T1, T3 |
| Puertos en el dominio; el `ViewModel` solo usa casos de uso | §4.1 | T1 a T3 |
| Escritura en una sola transacción; avisos por `Channel`; `when` exhaustivo | §4.2 | T2, T3, T4 |
| Errores como valores, capturados solo en datos | §4.3 | T2 |
| 3A, *builders*, *fakes*; Room en `androidTest` | §5 | T5 a T7 |

## Tareas

**Código**

- [x] T1: orden, puerto y caso de uso — `PlaylistCommand.kt`, `PlaylistRepository.kt`, `RemoveTrackFromPlaylistUseCase.kt`
- [x] T2: quitar en una transacción — `PlaylistDao.kt`, `PlaylistRepositoryImpl.kt`, KDoc de `PlaylistTrackCrossRef.kt`
- [x] T3: `ViewModel`, avisos y textos — `RemoveFromPlaylistViewModel.kt`, `LibraryUiEvent.kt`, `strings.xml`
- [x] T4: menú y fila dentro de una playlist — `TrackOption.kt`, `TrackActions.kt`, `TrackOptionsMenu.kt`, `TrackRow.kt`, `LibraryRows.kt`, `LibraryScreen.kt`

**Pruebas**

- [x] T5: dominio — quitar con la fecha, y fallo sin reintento — `FakePlaylistRepository.kt`, `RemoveTrackBuilder.kt`, `RemoveTrackFromPlaylistUseCaseTest.kt` (cubre: QA-01, QA-08)
- [x] T6: datos — en la JVM, quitada, ausente y fallo; instrumentadas sobre Room, quitar la primera, la del medio y la última, la única, `UNSUPPORTED` y `MISSING`, repetida, pista purgada, las demás playlists y la biblioteca, fallo real, añadir después, escanear, y la cola al volver a reproducir — `PlaylistRepositoryImplTest.kt`, `PlaylistTracksTest.kt` (cubre: QA-01, QA-02, QA-03, QA-06, QA-07, QA-08, QA-09, QA-10, QA-11, QA-12)
- [x] T7: `ViewModel` — aviso al quitar, sin aviso si no estaba, fallo y reintento, varias seguidas, y aviso que espera si nadie lo recoge; en `LibraryViewModel`, la lista que se actualiza al quitar, con y sin búsqueda, hasta quedar vacía — `RemoveFromPlaylistViewModelTest.kt`, `LibraryViewModelTest.kt` (cubre: QA-01, QA-02, QA-04, QA-08, QA-11, QA-13, QA-14)
- [x] T8: recorrido en el emulador, QA-01 a QA-14, más las pruebas instrumentadas de `:core:data`. Incluye encolar, añadir y editar desde el menú, porque su código cambia

**Documentos**

- [x] T9: las diferencias que enumera `historia.md`, los componentes nuevos y el avance — `interfaces_contract.md`, `domain_and_state_model.md`, `requirements_specification.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

`:feature:library` no tiene pruebas de interfaz. Lo que sigue se intenta en el emulador (T8), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02, QA-03: menú, avisos y fila en pantalla | Alta | Se prueban los datos y los avisos, no la pantalla |
| QA-05: dónde aparece la opción | Alta | La decide la fila, que es de pantalla |
| QA-07: que B no se interrumpa y la cola no cambie | Alta | Exige una sesión real. Quitar no usa el motor ni la cola |
| QA-09: proceso terminado | Alta | Las pruebas usan una base en memoria |
| QA-12: pista que deja de encontrarse con el menú abierto | Baja | Depende del instante; se prueba en datos |
| QA-13: desplazamiento | Media | Es de pantalla |
| QA-14: guardado lento | Baja | No se puede provocar en la aplicación instalada: se simula en el `ViewModel` |
