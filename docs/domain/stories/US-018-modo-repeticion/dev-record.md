## Dev Agent Record — Dev-Rápido

**Historia:** US-018 — Alternar el modo de repetición
**Fecha:** 2026-12-22 | **Autor:** esteban.colorado (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Entorno | `JAVA_HOME` no sirve para Gradle | Se usó el JDK 17 instalado, solo en las corridas |
| 2 | Estático (detekt) | Tres comentarios de más de 120 caracteres y tres avisos en los auxiliares de prueba | Corregidos, sin cambiar la configuración |

### Completion Notes

- ⚡ Dev-Rápido: botón "Repetición" en la pantalla de reproducción completa, con tres modos: desactivada, toda la cola y una pista. El modo se aplica al terminar una pista, al fallar, al cambiar de pista, al llevar la barra al final y al retomar una sesión detenida. Se guarda de inmediato y se conserva entre contenidos.
- 🧪 Cobertura QA: 19/22; pendientes: QA-16 (Media): recorrido desde un control externo, requiere dispositivo · QA-21 (Media): cubierto por revisión, no se agregaron tablas ni columnas · QA-22 (Media): requiere pantalla y lector de pantalla.
- **Cobertura parcial:** QA-01, QA-02 y QA-05 prueban las reglas, no los tiempos ni la continuidad del audio. QA-15 prueba el guardado inmediato y su aplicación al cargar, no el cierre forzado. QA-17 prueba cuándo aparece el botón, no la pantalla. En QA-16 solo se prueba el coordinador que recibe la orden.
- **Verificación:** `check` (pruebas, ktlint, detekt, Konsist y lint), `assembleDebug` y compilación de las pruebas instrumentadas de `:core:data` en verde; 399 pruebas unitarias, 0 fallos.
- **Sin probar:** nada se ha ejecutado en un dispositivo, tampoco las pruebas instrumentadas. `SonusPlayer`, `PersistingPlayer`, `Media3SkipEngine` y `RepeatModeMapper` no tienen pruebas automatizadas. Que Media3 avisa del final natural antes que de un error se comprobó en el bytecode de la versión 1.4.1, no en ejecución.
- **Por escuchar en dispositivo:** cambiar el modo en los últimos segundos de una pista puede causar un microcorte.

**Cambios en comportamiento existente:**

- "Detener" comparte fila con "Repetición" y sigue centrado.
- `PlayerViewModel` recibe las órdenes sin parámetros agrupadas en `TransportUseCases`.

**Decisiones aprobadas con el plan:** la pantalla pide avanzar el modo y el motor calcula cuál sigue; solo el sistema fija un modo concreto. Si la cola terminó por fallos con "Toda la cola", "Anterior" prueba primero la pista que señala la sesión y después sigue hacia atrás.

**Documentación de arquitectura:** los tres documentos recogen las diferencias que enumera `historia.md`, el cambio de `TRG-PLAY-07` y los componentes nuevos. Pendiente de validación del Arquitecto.

### File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| ~ | `core/domain/…/model/RepeatMode.kt` | + `next()` |
| ~ | `core/domain/…/model/SkipResolution.kt` | Órdenes y reanudación según el modo |
| + | `core/domain/…/model/QueueAdvance.kt` | Qué suena tras un final o un fallo |
| ~ | `core/domain/…/model/SeekResolution.kt` | Solo comentario |
| ~ | `core/domain/…/port/PlaybackController.kt`, `SessionRepository.kt` | + `cycleRepeatMode`, `persistRepeatMode` |
| + | `core/domain/…/usecase/CycleRepeatModeUseCase.kt` | Caso de uso |
| ~ | `core/data/…/SessionRepositoryImpl.kt`, `PlaybackStateDao.kt` | Guardar solo el modo |
| + | `service/playback/…/TrackRepeatCoordinator.kt` | Dueño del cambio de modo |
| + | `service/playback/…/QueueProgress.kt` | Reproducción en curso y pistas fallidas |
| + | `service/playback/…/RepeatModeMapper.kt` | Traducción con Media3 |
| ~ | `service/playback/…/TrackSkipCoordinator.kt`, `SkipBurst.kt`, `TrackSeekCoordinator.kt` | Final, fallos, ráfaga y barra según el modo |
| ~ | `service/playback/…/SessionPersistenceCoordinator.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt` | Guardar y fijar el modo |
| ~ | `service/playback/…/SonusPlayer.kt`, `PersistingPlayer.kt`, `NowPlayingPublisher.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt` | Cableado y modo publicado |
| + | `feature/player/…/RepeatButton.kt`, `SessionAvailability.kt`, `TransportUseCases.kt` | Botón, disponibilidad y órdenes agrupadas |
| ~ | `feature/player/…/FullPlayerScreen.kt`, `PlayerViewModel.kt`, `SkipControls.kt`, `res/values/strings.xml` | Fila de controles, orden y "Siguiente" con la cola terminada |
| + | `RepeatModeTest`, `QueueAdvanceTest`, `SkipResolutionRepeatTest`, `CycleRepeatModeUseCaseTest`, `TrackRepeatCoordinatorTest`, `SessionAvailabilityTest` | Pruebas nuevas |
| ~ | `TrackSkipCoordinatorTest`, `TrackSeekCoordinatorTest`, `TrackStopCoordinatorTest`, `PlayerViewModelTest`, `SkipControlsTest`, `PlaybackStateDaoTest` (instrumentada), `PlayerUnderTest` y *fakes* | Ampliados o adaptados |
| ~ | `../docs/architecture/` (3 documentos), `../README.md` | Decisiones de la historia y avance |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente — despachado tarde. La revisión propia no encontró errores.

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | estandares | Pruebas sin la fase `// Arrange` (§5.1) | `QueueAdvanceTest.kt` | ✅ Aplicado |
| 2 | estandares | Pruebas sin la fase `// Arrange` (§5.1) | `RepeatModeTest.kt` | ✅ Aplicado |
| 3 | estandares | Pruebas sin la fase `// Arrange` (§5.1) | `SkipResolutionRepeatTest.kt` | ✅ Aplicado |
| 4 | estandares | Prueba sin la fase `// Arrange` (§5.1) | `CycleRepeatModeUseCaseTest.kt` | ✅ Aplicado |
| 5 | estandares | Prueba sin la fase `// Arrange` (§5.1) | `SessionAvailabilityTest.kt` | ✅ Aplicado |
| 6 | estandares | Pruebas sin la fase `// Arrange` (§5.1) | `SkipControlsTest.kt` | ✅ Aplicado |
| 7 | estandares | Pruebas sin la fase `// Arrange` (§5.1) | `TrackRepeatCoordinatorTest.kt` | ✅ Aplicado |
| 8 | estandares | Símbolos "↻" y "1" escritos en el código (§2.1) | `RepeatButton.kt` | ✅ Aplicado |
| 9 | estandares | Símbolo "■" escrito en el código (§2.1) | `FullPlayerScreen.kt` | ✅ Aplicado |
| 10 | estandares | "Escenario" en un comentario en inglés (§2.1) | `SonusPlayer.kt` | ✅ Aplicado |
| 11 | estandares | `onCycleRepeatMode()` es una función pública más, en lugar de un comando por `onCommand(...)` (§3.2) | `PlayerViewModel.kt` | — No aplicado: sigue el patrón de US-016 y US-017, aprobado con el plan; cambiar solo esta acción dejaría dos estilos |

Revisar primero: `PlayerViewModel.kt` (hallazgo #11 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 43 min
- Tareas manuales DoD: 0 min
- Tiempo total: 43 min
