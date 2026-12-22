## Dev Agent Record — Dev-Rápido

**Historia:** US-015 — Avanzar y retroceder de pista (siguiente / anterior)
**Fecha:** 2026-12-22 | **Autor:** esteban.colorado (Developer)

### Debug Log

| # | Tipo | Descripción | Resolución |
|---|------|-------------|------------|
| 1 | Pruebas | 17 pruebas de `:service:playback` fallaban porque `advanceUntilIdle` no avanza las tareas de `backgroundScope` | Era el arnés: ahora usa un scope propio sobre el mismo reloj virtual |
| 2 | Estático (detekt, ktlint) | Exceso de funciones o parámetros en tres archivos y dos líneas largas | Código reorganizado, sin suprimir reglas |
| 3 | Lint | 32 errores `UnsafeOptInUsageError` en `PersistingPlayer.kt`; la clase ya usaba `ForwardingPlayer` sin declararlo desde US-014 | Se agregó `@OptIn(UnstableApi::class)` |
| 4 | Lint | Una caída interna de `lint` en `:app`: no encontró un archivo generado por Hilt para release | No se repitió en la segunda corrida completa; causa probable, compilar debug y release en paralelo |

### Completion Notes

- ⚡ Dev-Rápido: "Siguiente" y "Anterior" desde la pantalla de reproducción y los controles del sistema, con ráfagas, bordes de la cola, omisión de pistas dañadas en ambos sentidos y punto de escucha de podcasts. Corrige el defecto por el que la sesión guardada seguía señalando la pista inicial tras el avance automático.
- 🧪 Cobertura QA: 14/16; pendientes: QA-12 (Alta): depende de los controles de Android y requiere dispositivo · QA-15 (Media): cubierto por revisión, no se agregaron tablas ni columnas.
- **Cobertura parcial:** QA-01, QA-02 y QA-08 no miden el tiempo ni el silencio con audio real. QA-07 simula el fallo de la pista. QA-16 cubre la tabla de estados, no el lector de pantalla.
- **Regla de recorrido:** `resolveSkips` (dominio) es una función pura. `TrackSkipCoordinator` la aplica, prepara las candidatas en silencio e inicia solo la pista final tras 300 ms sin toques.
- **Punto común:** pantalla, notificación, bloqueo y auriculares llegan a `PersistingPlayer`, que mantiene "Siguiente" disponible en la última pista (Media3 lo retira). Verificado por lectura de código, no en dispositivo.
- **Verificación:** `check`, `:app:assembleDebug` y compilación de las pruebas instrumentadas en verde; 200 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** la prueba instrumentada nueva de `PlaybackStateDao.markStopped` compila, pero requiere dispositivo o emulador. La reproducción real tampoco se ha probado.

**Decisiones que la historia no define** (aprobadas con el plan):

- Pausar durante los 300 ms de la ráfaga completa el cambio de pista, pero la deja en pausa.
- "Anterior" con la cola terminada en un podcast también protege su punto de escucha.
- "Reproducir" desde la notificación con la cola terminada hace sonar la última pista desde el inicio.

**Documentación de arquitectura:** `interfaces_contract.md` y `domain_and_state_model.md` recogen las cuatro diferencias que enumera `historia.md`, y `architecture_blueprint.md` los componentes nuevos del motor. Pendiente de validación del Arquitecto.

### File List

Rutas relativas a `Sonus/`; `…` abrevia el paquete.

| Acción | Archivo | Descripción |
|--------|---------|-------------|
| + | `core/domain/…/model/SkipResolution.kt` | Regla de recorrido `resolveSkips` y umbral de 3 s |
| + | `core/domain/…/model/SkipDirection.kt`, `SkipOrigin.kt`, `ResumeMarker.kt` | Tipos de apoyo |
| + | `core/domain/…/usecase/SkipToNextUseCase.kt`, `SkipToPreviousUseCase.kt` | Casos de uso |
| ~ | `core/domain/…/command/PlayerCommand.kt` | + `Next`, `Previous` |
| ~ | `core/domain/…/port/PlaybackController.kt` | + `skipToNext`, `skipToPrevious` |
| ~ | `core/domain/…/port/SessionRepository.kt` | + `persistCurrentTrack`, `persistQueueEnd` |
| ~ | `core/data/…/dao/PlaybackStateDao.kt` | + `markStopped` |
| ~ | `core/data/…/repository/SessionRepositoryImpl.kt` | Escrituras transaccionales nuevas |
| + | `service/playback/…/TrackSkipCoordinator.kt` | Dueño de todo cambio de pista |
| + | `service/playback/…/SkipBurst.kt` | Una ráfaga de toques |
| + | `service/playback/…/SkipEngine.kt`, `Media3SkipEngine.kt`, `TrackCut.kt` | Contrato del motor y su adaptador |
| + / − | `service/playback/…/SessionPersistenceCoordinator.kt` (reemplaza a `PauseStatePersister.kt`) | Guardado de sesión en serie |
| ~ | `service/playback/…/PersistingPlayer.kt` | Punto común de siguiente/anterior |
| ~ | `service/playback/…/SonusPlayer.kt` | Eventos al coordinador y estado publicado |
| ~ | `service/playback/…/PlaybackService.kt`, `ServicePlaybackController.kt` | Cableado de las órdenes |
| ~ | `service/playback/build.gradle.kts` | Habilita pruebas unitarias |
| ~ | `feature/player/…/PlayerViewModel.kt`, `FullPlayerScreen.kt` | Órdenes y botones |
| + | `feature/player/…/SkipControls.kt` | Estados de los controles |
| ~ | `feature/player/src/main/res/values/strings.xml` | "Pista anterior", "Pista siguiente" |
| + | `SkipResolutionTest`, `SkipToNextUseCaseTest`, `SkipToPreviousUseCaseTest`, `TrackSkipCoordinatorTest`, `SessionPersistenceCoordinatorTest`, `SkipControlsTest` | Pruebas nuevas |
| + | `service/playback/src/test/…/FakeActivePlaybackDao.kt`, `FakeSessionRepository.kt`, `FakeSkipEngine.kt` | Dobles de prueba |
| ~ | `PlayerViewModelTest`, `PlaybackStateDaoTest`, `FakePlaybackController`, `FakeSessionRepository` (dominio) | Ampliados |

### Revisión del diff

Herramienta: propia + revisor de estándares independiente

| # | Categoría | Hallazgo | Archivo | Resultado |
|---|-----------|----------|---------|-----------|
| 1 | bug | Reanudar con `setPlayWhenReady(true)` no pasa por `play()`: el estado seguía en "Detenido" mientras sonaba | `PersistingPlayer.kt`, `SonusPlayer.kt` | ✅ Aplicado |
| 2 | estandares | Métodos públicos por acción en vez de `onCommand(...)`; `PlayerCommand.Next` y `Previous` quedan sin uso | `PlayerViewModel.kt` | — No aplicado: exige rehacer también `onTogglePlayPause` de US-014; `TogglePlayPause` ya estaba igual |
| 3 | estandares | Palabra en español en un KDoc | `PersistingPlayer.kt` | ✅ Aplicado |
| 4 | estandares | Palabra en español en un KDoc | `TrackSkipCoordinator.kt` | ✅ Aplicado |
| 5 | estandares | Modifica una lista creada en otra clase | `SkipBurst.kt` | ✅ Aplicado |
| 6 | estandares | Mapa mutable público | `FakeSessionRepository.kt` | ✅ Aplicado |
| 7 | estandares | Listas mutables públicas | `FakeSkipEngine.kt` | ✅ Aplicado |
| 8 | estandares | Nombres de prueba sin `when` | `SkipResolutionTest.kt` | ✅ Aplicado |
| 9 | estandares | Clases anidadas antes de las funciones | `SkipResolutionTest.kt` | ✅ Aplicado |
| 10 | estandares | Nombre de prueba sin `when` | `SessionPersistenceCoordinatorTest.kt` | ✅ Aplicado |
| 11 | estandares | Nombres de prueba sin `when` | `TrackSkipCoordinatorTest.kt` | ✅ Aplicado |
| 12 | estandares | Clases anidadas antes de las funciones | `TrackSkipCoordinatorTest.kt` | ✅ Aplicado |
| 13 | estandares | `if/else` sin llaves | `TrackSkipCoordinatorTest.kt` | ✅ Aplicado |
| 14 | estandares | Nombres de prueba sin `when` | `PlayerViewModelTest.kt` | ✅ Aplicado |

Revisar primero: `PlayerViewModel.kt` (hallazgo #2 sin aplicar)

### Métricas Dev-Rápido

- Tiempo sesión IA: 28 min
- Tareas manuales DoD: 0 min
- Tiempo total: 28 min
