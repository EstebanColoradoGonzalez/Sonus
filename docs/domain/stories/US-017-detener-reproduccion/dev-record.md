## Dev Agent Record — Dev-Rápido

**Historia:** US-017 — Detener la reproducción
**Fecha:** 2026-12-22 | **Autor:** esteban.colorado (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` no sirve para Gradle | Se usó el JDK 17 instalado, solo en las corridas |
| 2 | Estático (detekt) | Seis líneas de más de 120 caracteres | Corregidas |
| 3 | Build | `:app:lintAnalyzeDebugUnitTest` falló con `--parallel`: lint no encontró un archivo generado por Hilt | Sin `--parallel`, el mismo comando pasó. No se cambió código por esto |

### Completion Notes

- ⚡ Dev-Rápido: botón "Detener" en la pantalla de reproducción completa. La pantalla, los auriculares y el descarte de la notificación llegan al mismo coordinador, que guarda la pista, la posición y el punto de escucha. La sesión detenida se retoma con "Reproducir", "Siguiente" o "Anterior".
- 🧪 Cobertura QA: 17/22; pendientes: QA-02 (Alta): notificación y pantalla de bloqueo, requiere dispositivo · QA-03 (Alta): foco de audio real, requiere dispositivo · QA-13 (Alta): recorrido desde el sistema, requiere dispositivo · QA-21 (Media): cubierto por revisión, no se agregaron tablas ni columnas · QA-22 (Media): requiere lector de pantalla.
- **Cobertura parcial:** QA-04 y QA-18 prueban la regla, no los auriculares ni la notificación. QA-01 y QA-04 no miden tiempos con audio real. QA-14 prueba la escritura inmediata, no el cierre forzado. QA-15 prueba qué controles se habilitan, no la pantalla.
- **Verificación:** `check`, `:app:assembleDebug` y compilación de las pruebas instrumentadas en verde; 323 pruebas unitarias, 0 fallos.
- **Sin probar:** nada se ha ejecutado en un dispositivo, tampoco las pruebas instrumentadas. `ClosedSessionPlayer`, `PlaybackService` y `Media3SkipEngine` no tienen pruebas automatizadas. Que descartar la notificación envía "stop", y que Media3 la retira con el motor inactivo, se comprobó en el bytecode de Media3 1.4.1, no en ejecución.

**Cambios en comportamiento existente:**

- La cola terminada tiene estado propio (`QUEUE_ENDED`). En pantalla y en los datos guardados se ve igual.
- "Reproducir" con la cola terminada ya no repite la última pista desde ninguna superficie.
- Si un escaneo elimina una pista de la cola activa, "Siguiente", la pausa y la búsqueda ya no guardan sobre la pista equivocada.
- "Anterior" comprueba que la pista se puede reproducir antes de reiniciarla, si aún no se sabe.
- El servicio sigue vivo mientras la aplicación siga abierta. Al destruirse, la pantalla vuelve a "Inactivo".
- La carátula se reduce si falta alto.

**Decisiones que la historia no define** (aprobadas con el plan): la pista que reemplaza a una no reproducible empieza en 0:00; "Pausar" con la sesión detenida no hace nada; si "Siguiente" llega justo después de "Reproducir", cuenta "Siguiente".

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`, `QUEUE_ENDED` y los componentes nuevos. Pendiente de validación del Arquitecto.

### File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/…/usecase/StopPlaybackUseCase.kt` | Caso de uso |
| ~ | `core/domain/…/model/SkipResolution.kt` | + `resolveResume`; "Anterior" comprueba la pista |
| ~ | `core/domain/…/model/PlaybackStatus.kt`, `ToggleAction.kt` | + `QUEUE_ENDED`; "Reproducir" retoma |
| ~ | `core/domain/…/port/PlaybackController.kt`, `SessionRepository.kt` | + `stop`; `persistQueueEnd` pasa a `persistStopped`, con posición |
| ~ | `core/data/…/SessionRepositoryImpl.kt`, `PlaybackStateDao.kt` | Guardar la posición al detener |
| + | `service/playback/…/TrackStopCoordinator.kt` | Dueño de detener y retomar |
| + | `service/playback/…/ClosedSessionPlayer.kt` | Punto común de todas las superficies |
| + | `service/playback/…/SessionClosure.kt`, `PlaybackPoint.kt`, `Playthrough.kt` | Estado compartido |
| + | `service/playback/…/LoadedQueue.kt` | Posiciones del motor por identificador |
| ~ | `service/playback/…/TrackSkipCoordinator.kt`, `SkipBurst.kt`, `TrackSeekCoordinator.kt` | Partir de la sesión detenida, retomar, cancelar la ráfaga |
| ~ | `service/playback/…/SessionPersistenceCoordinator.kt`, `ListeningPointProtection.kt` | Guardado al detener; punto de escucha solo si sonó |
| ~ | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt` | + `stop` |
| ~ | `service/playback/…/SonusPlayer.kt`, `PersistingPlayer.kt`, `NowPlayingPublisher.kt` | Cableado y estado publicado |
| ~ | `service/playback/…/PlaybackService.kt`, `ServicePlaybackController.kt` | Orden, notificación y vida del servicio |
| + | `feature/player/…/StopControl.kt` | Cuándo se puede detener |
| ~ | `feature/player/…/FullPlayerScreen.kt`, `PlayerViewModel.kt`, `SkipControls.kt`, `SeekBarUiState.kt`, `res/values/strings.xml` | Botón, controles y barra |
| + | `TrackStopCoordinatorTest`, `LoadedQueueTest`, `StopPlaybackUseCaseTest`, `StopControlTest` | Pruebas nuevas |
| ~ | `SkipResolutionTest`, `PlaybackToggleTest`, `TrackSkipCoordinatorTest`, `SessionPersistenceCoordinatorTest`, `PlayerViewModelTest`, `SkipControlsTest`, `SeekBarUiStateTest`, `PlaybackStateDaoTest` (instrumentada), `PlayerUnderTest` y *fakes* | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | bug | Al quitar la aplicación de recientes en pausa, el servicio no se cerraba y podía dejar una notificación huérfana | `PlaybackService.kt` | ✅ Aplicado |
| 2 | bug | Al destruirse el servicio, la pantalla podía ofrecer controles que no responden | `PlaybackService.kt` | ✅ Aplicado |
| 3 | estandares | Métodos públicos por acción en vez de `onCommand(...)` | `PlayerViewModel.kt` | — No aplicado: aprobado en el plan; exige rehacer US-014 a US-016 |
| 4 | estandares | Palabra en español en un KDoc | `ToggleAction.kt` | ✅ Aplicado |
| 5 | estandares | Palabra en español en un KDoc | `FullPlayerScreen.kt` | ✅ Aplicado |
| 6 | estandares | Palabra en español en un KDoc | `SonusPlayer.kt` | ✅ Aplicado |
| 7 | estandares | Pruebas nuevas sin separar las fases 3A | `PlaybackToggleTest.kt` | ✅ Aplicado |
| 8 | estandares | Pruebas nuevas sin separar las fases 3A | `SkipResolutionTest.kt` | ✅ Aplicado |
| 9 | estandares | Nombres de prueba sin la forma "… when …" | `PlaybackToggleTest.kt` | ✅ Aplicado |
| 10 | estandares | Nombre de prueba sin la forma "… when …" | `TrackStopCoordinatorTest.kt` | ✅ Aplicado |

Revisar primero: `PlayerViewModel.kt` (hallazgo #3 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 19 min
- Tareas manuales DoD: 0 min
- Tiempo total: 19 min
