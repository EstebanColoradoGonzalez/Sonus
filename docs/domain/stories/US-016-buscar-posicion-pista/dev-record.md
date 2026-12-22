## Dev Agent Record — Dev-Rápido

**Historia:** US-016 — Buscar posición dentro de la pista (seek)
**Fecha:** 2026-12-22 | **Autor:** esteban.colorado (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` apunta a un JDK 1.7 y Gradle no arranca | Se usó el JDK 17 instalado, solo en las corridas; la configuración del equipo no cambió |
| 2 | Estático (detekt) | Dos comentarios de más de 120 caracteres | Corregidos |
| 3 | Pruebas | Al pasar las pruebas del gesto a Turbine fallaron 10, por usar `testIn` fuera de su ámbito | Era el arnés: ahora usan `test { }` |

### Completion Notes

- ⚡ Dev-Rápido: barra de progreso con avance en vivo, arrastre y toque en la pantalla de reproducción completa. Las búsquedas de la aplicación y de los controles del sistema llegan al mismo coordinador, que guarda de inmediato la posición y el punto de escucha de los podcasts.
- 🧪 Cobertura QA: 16/19; pendientes: QA-09 (Alta): depende de la notificación y la pantalla de bloqueo, requiere dispositivo · QA-18 (Media): cubierto por revisión, no se agregaron tablas ni columnas · QA-19 (Media): requiere lector de pantalla.
- **Cobertura parcial:** QA-01 y QA-02 no miden el tiempo ni la continuidad con audio real. QA-04 prueba la frecuencia del avance, no la pantalla. QA-10 prueba la escritura inmediata, no el cierre forzado. QA-11 y QA-13 prueban la lógica, no el toque real sobre la barra.
- **Regla:** `resolveSeek` (dominio) es una función pura. `TrackSeekCoordinator` la aplica; el final de la pista sigue el mismo camino que el fin natural.
- **Verificación:** `check`, `:app:assembleDebug` y compilación de las pruebas instrumentadas en verde; 258 pruebas unitarias, 0 fallos.
- **Sin probar:** nada se ha ejecutado en un dispositivo. El comportamiento de Media3 (recarga del búfer al buscar, pausa en el final) se tuvo en cuenta por conocimiento de la librería, no se comprobó en ejecución.

**Cambio en código de US-014:** "Reproducir/Pausar" usa `startService` en vez de `startForegroundService`, para que Android no cierre la aplicación al terminar la cola desde una pausa al final.

**Decisiones que la historia no define** (aprobadas con el plan):

- Durante los 300 ms de "Siguiente"/"Anterior", la barra queda deshabilitada y muestra la pista original.
- Buscar desde la notificación no cancela un arrastre en curso en la aplicación.
- Si Android interrumpe el gesto, la búsqueda se cancela.

**Documentación de arquitectura:** `interfaces_contract.md` y `domain_and_state_model.md` recogen las cinco diferencias que enumera `historia.md`, y `architecture_blueprint.md` los componentes nuevos. Pendiente de validación del Arquitecto.

### File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/…/model/SeekResolution.kt` | Regla `resolveSeek` y final de pista |
| + | `core/domain/…/usecase/SeekToUseCase.kt` | Caso de uso |
| ~ | `core/domain/…/command/PlayerCommand.kt`, `port/PlaybackController.kt` | + `SeekTo`, `seekTo` |
| ~ | `core/domain/…/model/NowPlayingState.kt` | + `isSeekable`, `playthroughId` |
| ~ | `core/domain/…/port/SessionRepository.kt`, `core/data/…/repository/SessionRepositoryImpl.kt` | Parámetro renombrado a `podcastMarker` |
| + | `service/playback/…/TrackSeekCoordinator.kt` | Dueño de toda búsqueda |
| + | `service/playback/…/ListeningPointProtection.kt` | Protección del punto de escucha, extraída de `TrackSkipCoordinator` |
| + | `service/playback/…/NowPlayingPublisher.kt`, `PositionTicker.kt` | Estado publicado (extraído de `SonusPlayer`) y avance en vivo |
| + | `service/playback/…/SkipCommandsPlayer.kt` | Extraído de `PersistingPlayer` |
| ~ | `service/playback/…/PersistingPlayer.kt`, `SonusPlayer.kt`, `NowPlayingBus.kt` | Punto común, eventos y posición |
| ~ | `service/playback/…/TrackSkipCoordinator.kt`, `SessionPersistenceCoordinator.kt` | El final no es punto de escucha; guardado de la búsqueda |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt` | Duración, disponibilidad y búsqueda |
| ~ | `service/playback/…/PlaybackService.kt`, `ServicePlaybackController.kt` | Cableado de la orden |
| + | `feature/player/…/SeekBar.kt`, `SeekBarUiState.kt`, `PlaybackTimeFormat.kt` | Barra, estados y formato |
| ~ | `feature/player/…/PlayerViewModel.kt`, `FullPlayerScreen.kt`, `res/values/strings.xml` | Gesto, pantalla y textos |
| + | `SeekResolutionTest`, `SeekToUseCaseTest`, `TrackSeekCoordinatorTest`, `PositionTickerTest`, `SeekBarUiStateTest`, `PlaybackTimeFormatTest` | Pruebas nuevas |
| + | `service/playback/src/test/…/PlayerUnderTest.kt` | Arnés compartido, extraído de `TrackSkipCoordinatorTest` |
| ~ | `PlayerViewModelTest`, `SessionPersistenceCoordinatorTest`, `TrackSkipCoordinatorTest`, `FakePlaybackController`, `FakeSessionRepository` (×2), `FakeSkipEngine` | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | Métodos públicos por acción en vez de `onCommand(...)` | `PlayerViewModel.kt` | — No aplicado: aprobado en el plan; exige rehacer lo de US-014 y US-015 |
| 2 | duplicacion | "Pasar a la siguiente o terminar la cola" está también en `TrackSkipCoordinator.onTrackFailed` (unas 5 líneas) | `TrackSeekCoordinator.kt` | — No aplicado: unificarlo supera el límite de funciones de detekt en `TrackSkipCoordinator` |
| 3 | estandares | Comentario de más de 120 caracteres | `SessionPersistenceCoordinator.kt` | ✅ Aplicado |
| 4 | estandares | Comentario de más de 120 caracteres | `SonusPlayer.kt` | ✅ Aplicado |
| 5 | estandares | `if/else` sin llaves | `SeekBar.kt` | ✅ Aplicado |
| 6 | estandares | Palabra en español en un KDoc | `PlayerViewModel.kt` | ✅ Aplicado |
| 7 | estandares | Palabra en español en un KDoc | `SeekBarUiState.kt` | ✅ Aplicado |
| 8 | estandares | Palabra en español en un KDoc | `PositionTicker.kt` | ✅ Aplicado |
| 9 | estandares | `StateFlow` verificado sin Turbine | `PlayerViewModelTest.kt` | ✅ Aplicado |

Revisar primero: `PlayerViewModel.kt` (hallazgo #1 sin aplicar) · `TrackSeekCoordinator.kt` (hallazgo #2 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 22 min
- Tareas manuales DoD: 0 min
- Tiempo total: 22 min
