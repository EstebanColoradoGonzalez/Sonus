# Refinamiento Técnico (Developer)

**Autor**: esteban.colorado | **Fecha**: 2026-12-22

## Plan: US-016 — Buscar posición dentro de la pista (seek)

**Arquitectura**: Clean Architecture en tres capas (`Presentación → Dominio ← Datos`) más el host `:service:playback` (Media3), MVVM, Hilt. Sin cambio de esquema Room ni dependencias nuevas.

**Feature análoga**: US-015, `core/domain/.../model/SkipResolution.kt` y su slice vertical (agregada 2026-12-22, commit `c382919`). Candidatas descartadas por más antiguas: US-014, `PersistingPlayer.kt` (2026-12-22, commit `bd8f883`), y US-013, `SonusPlayer.kt` (2026-08-07).

### Decisiones de diseño

1. **La regla es una función pura del dominio.** `resolveSeek(posición, duración, suena)` ajusta al rango (RN-03) y devuelve uno de tres resultados: reposicionar, terminar la pista o quedar en pausa al final.
2. **Un solo punto para todas las superficies.** `PersistingPlayer` intercepta `seekTo`, así que la pantalla, la notificación y la pantalla de bloqueo llegan al mismo `TrackSeekCoordinator`, que aplica la regla y guarda.
3. **Final mientras suena:** se avanza por el mismo camino del fin natural y del salto de pistas dañadas de US-015. No se guarda punto de escucha.
4. **Final en pausa:** el motor se coloca 1 ms antes del final y el coordinador recuerda que está "en pausa al final". Si se deja en el final exacto, Media3 puede dar por terminada la última pista aunque esté en pausa. Al pulsar "Reproducir" se aplica la decisión 3.
5. **El final no se guarda como punto de escucha (RN-06):** se aplica al buscar, al pausar y al abandonar la pista con "Siguiente" o "Anterior".
6. **La búsqueda no muestra "Preparando…".** Media3 recarga el búfer tras cada salto. Mientras eso ocurra por una búsqueda, se publica el estado que había: "Reproduciendo" o "En pausa".
7. **Avance en vivo:** el servicio publica la posición cada 500 ms mientras suena, sin consultar la base de datos.
8. **Cancelar el gesto (Escenario 12):** `NowPlayingState` incluye un `playthroughId` que cambia con cada pista nueva y con cada reinicio. La pantalla cancela el arrastre si cambia. La orden de buscar también lo lleva: si la pista cambia justo al soltar, el motor la descarta. No se persiste.
9. **Barra propia en vez del `Slider` de Material 3.** El `Slider` no distingue entre soltar el dedo y que Android cancele el gesto, y confirmaría la búsqueda al salir de la pantalla (contra RN-08).
10. **Duración:** la del motor y, si no la conoce, la del catálogo. Si tampoco está, "--:--".
11. **"Reproducir/Pausar" pasa de `startForegroundService` a `startService`** (código de US-014). Con la última pista en pausa al final, "Reproducir" termina la cola sin sonar, el servicio no pasa a primer plano y Android cerraría la aplicación. US-015 ya hizo este cambio en "Siguiente" y "Anterior".

### Interpretaciones a confirmar

- **Durante la ráfaga de "Siguiente"/"Anterior" (300 ms de US-015)** la pantalla sigue mostrando la pista original, con la barra deshabilitada en la posición donde iba. La posición inicial de la pista nueva aparece al cerrarse la ráfaga.
- **Buscar desde la notificación mientras se arrastra en la aplicación** no cancela el arrastre: la pista no cambió ni se reinició. Prevalece lo último que se suelte.
- **Gesto cancelado por Android** (gesto de inicio, llamada, bloqueo): cuenta como salir de la pantalla sin soltar (RN-08).

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `core/domain/.../port/PlaybackController.kt`, `command/PlayerCommand.kt`, `model/NowPlayingState.kt` | Se reutilizan | Se amplían (T1) |
| `core/domain/.../port/SessionRepository.kt` (`persistCurrentTrack`) | Se reutiliza | Ya guarda pista, posición y punto de escucha en una transacción. Solo se renombra el parámetro `abandonedPodcast` a `podcastMarker` (T4). Sin DAO nuevo |
| `service/playback/.../SessionPersistenceCoordinator.kt` | Se reutiliza | Escrituras en serie; se agrega la búsqueda (T5) |
| `service/playback/.../TrackSkipCoordinator.kt` | Se reutiliza | Fin natural, fin de cola y protección del punto de escucha (T6) |
| `service/playback/.../SkipEngine.kt`, `Media3SkipEngine.kt` | Se reutilizan | Se amplían con duración, disponibilidad y búsqueda (T6) |
| `resolveSeek` + `SeekResolution` | Se crea | `resolveSkips` recorre la cola; no hay regla para posiciones dentro de una pista |
| `TrackSeekCoordinator` | Se crea | `TrackSkipCoordinator` ya está en el límite de funciones de detekt y es otra responsabilidad |
| `SkipCommandsPlayer` | Se extrae de `PersistingPlayer` | Mismo límite de detekt al agregar la búsqueda; sin cambio de comportamiento |
| `NowPlayingPublisher` | Se extrae de `SonusPlayer` | Publica estado y avance; evita superar el límite de parámetros |
| `PositionTicker` | Se crea | No hay ningún temporizador periódico en el proyecto |
| `formatPlaybackTime` | Se crea una vez | No hay formato de tiempos; lo usan los dos textos y el lector de pantalla (T12, T13) |
| `SeekBarUiState`, `SeekBar` | Se crean | No hay barra de progreso |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código y KDoc en inglés; textos visibles en `strings.xml` | §2.1 | Todas; T13 |
| Sufijos por rol (`UseCase`, `Coordinator`); un tipo público por archivo, salvo jerarquías `sealed` | §2.3, §2.4 | T1–T12 |
| Líneas de 120, *trailing commas*, imports ordenados sin comodines | §3 | Todas |
| `:core:domain` sin Android; `:feature:*` sin `:core:data` ni Media3; el `ViewModel` solo usa casos de uso | §4.1 | T1–T3, T11–T13 |
| `when` exhaustivo sin `else`; `StateFlow` inmutable con respaldo privado; estado transitorio de UI en el `ViewModel`, sin persistir | §4.2 | T2, T7, T11, T12 |
| Sin datos de comportamiento | §4.2 | T5; RN-09 |
| Un fallo de pista salta sin detener la sesión | §4.3 | T6, T7 |
| Patrón 3A, nombres `` `… when …` ``, un comportamiento por prueba, tiempo virtual | §5.1, §5.2 | T14–T18 |
| *Fakes* para puertos, MockK para interacciones, sin Media3 en pruebas unitarias | §5.3 | T14–T18 |
| `ktlintCheck`, `detekt`, Konsist y sin permiso `INTERNET` | §6 | Cierre |

**Choques con la feature análoga:**

- `PlayerViewModel` expone un método por acción, y el estándar (§3.2) pide un único `onCommand(...)`. US-015 lo dejó sin aplicar porque exige rehacer también US-013/US-014. Aquí se propone mantener los métodos: el inicio, avance y cancelación del arrastre son gestos de pantalla, no comandos del dominio.
- `PlayerCommand.Next` y `Previous` no se usan. No se replica: `PlayerCommand.SeekTo` sí es la entrada de su caso de uso.

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [x] **T1: Orden y estado** — `command/PlayerCommand.kt` (`SeekTo`), `port/PlaybackController.kt` (`seekTo`), `model/NowPlayingState.kt` (`isSeekable`, `playthroughId`) (Base: `Next`, `skipToNext()`)
- [x] **T2: Regla de búsqueda** — `model/SeekResolution.kt`: `resolveSeek(...)` y `isTrackEnd(...)` (Base: `model/SkipResolution.kt`)
- [x] **T3: Caso de uso** — `usecase/SeekToUseCase.kt` (Base: `SkipToNextUseCase.kt`)
- [x] **T4: Puerto de sesión** — `port/SessionRepository.kt`, `SessionRepositoryImpl.kt`: renombrar el parámetro `abandonedPodcast` de `persistCurrentTrack`

#### Fase 2 — Motor (`:service:playback`)

- [x] **T5: Guardado** — `SessionPersistenceCoordinator.kt`: `persistSeek(...)`; la pausa y el abandono no guardan el final como punto de escucha
- [x] **T6: Coordinación** — `TrackSeekCoordinator.kt` (nuevo), `TrackSkipCoordinator.kt` (fin de pista a petición, retirar la protección, `playthroughId`), `SkipEngine.kt`, `Media3SkipEngine.kt`
- [x] **T7: Estado publicado** — `NowPlayingPublisher.kt`, `PositionTicker.kt` (nuevos), `SonusPlayer.kt`, `NowPlayingBus.kt`
- [x] **T8: Punto común** — `PersistingPlayer.kt` (`seekTo`), `SkipCommandsPlayer.kt` (extraído)
- [x] **T9: Cableado** — `PlaybackService.kt` (`ACTION_SEEK_TO`), `ServicePlaybackController.kt` (búsqueda y decisión 11) (Base: `ACTION_SKIP_TO_NEXT`)

#### Fase 3 — Presentación (`:feature:player`)

- [x] **T10: Formato** — `PlaybackTimeFormat.kt`: `m:ss` y `h:mm:ss`
- [x] **T11: Estados de la barra** — `SeekBarUiState.kt`: tabla del Escenario 11, función pura (Base: `SkipControls.kt`)
- [x] **T12: ViewModel** — `PlayerViewModel.kt`: inicio, avance, soltar y cancelar el gesto; cancelación automática (Escenario 12)
- [x] **T13: Pantalla** — `SeekBar.kt` (barra, tiempos y lector de pantalla), `FullPlayerScreen.kt`, `strings.xml`

#### Fase 4 — Pruebas

- [x] **T14: Regla y caso de uso** — `SeekResolutionTest.kt`, `SeekToUseCaseTest.kt`, *fakes* ampliados (cubre: `QA-05`, `QA-15`) (Base: `SkipResolutionTest.kt`)
- [x] **T15: Coordinación y guardado** — `TrackSeekCoordinatorTest.kt`, `SessionPersistenceCoordinatorTest.kt`, con la persistencia real sobre *fakes* (cubre: `QA-01`, `QA-03`, `QA-05`, `QA-06`, `QA-07`, `QA-08`, `QA-10`, `QA-12`, `QA-14`, `QA-16`) (Base: `TrackSkipCoordinatorTest.kt`)
- [x] **T16: Avance** — `PositionTickerTest.kt`, con tiempo virtual (cubre: `QA-04`)
- [x] **T17: Gesto** — `PlayerViewModelTest.kt` ampliado (cubre: `QA-01`, `QA-02`, `QA-13`)
- [x] **T18: Barra y formato** — `SeekBarUiStateTest.kt`, `PlaybackTimeFormatTest.kt` (cubre: `QA-11`, `QA-17`)

#### Fase 5 — Documentación

- [x] **T19: Arquitectura** — las cinco diferencias que enumera `historia.md` en `interfaces_contract.md` y `domain_and_state_model.md`, más los componentes nuevos en `architecture_blueprint.md`. Queda pendiente de validación del Arquitecto, como en US-015
- [x] **T20: README** — avance por épica (US-016)

### Lo que no se puede automatizar aquí

Queda para validación manual en dispositivo:

| Caso | Motivo |
|------|--------|
| `QA-09` (Alta): notificación y pantalla de bloqueo | Depende de Android. Las pruebas cubren el coordinador al que llegan todas las superficies, no el recorrido desde el sistema |
| `QA-01`, `QA-02` (Alta): menos de 1 segundo y audio sin saltos | Requiere audio real |
| `QA-10` (Alta): cierre forzado | Se prueba que la búsqueda escribe de inmediato, no el cierre del proceso |
| `QA-04` (Alta): volver a la pantalla y ver la posición real | Se prueba la frecuencia del avance, no la pantalla |
| `QA-19`: lector de pantalla | Requiere TalkBack |
| Toque y arrastre reales sobre la barra | El módulo no tiene pruebas de Compose; se prueba la lógica del gesto en el `ViewModel` |
| `QA-18` | Se cubre por revisión: no se agregan columnas ni tablas |

### Medición

El proyecto no tiene Measurement Strategy aprobada (`docs/cosmic/measurement-strategy.json`), así que la medición COSMIC/PNF quedará pendiente. No bloquea el desarrollo; la genera el Arquitecto con `ceiba-generar-strategy`.

### Checklist

☑ Feature análoga (la más reciente) leída completa | ☑ Todos los artefactos identificados | ☑ Respeta la arquitectura | ☑ Inventario de reutilización hecho | ☑ Estándares leídos y aplicables extraídos
