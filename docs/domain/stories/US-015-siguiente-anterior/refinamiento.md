# Refinamiento Técnico (Developer)

**Autor**: esteban.colorado | **Fecha**: 2026-12-22

## Plan: US-015 — Avanzar y retroceder de pista (siguiente / anterior)

**Arquitectura**: Clean Architecture en tres capas (`Presentación → Dominio ← Datos`) más el host `:service:playback` (Media3), MVVM, Hilt. Sin cambio de esquema Room y sin dependencias nuevas en el catálogo de versiones.

**Feature análoga**: US-014, `service/playback/.../PersistingPlayer.kt` y su slice vertical (agregada 2026-12-22). Candidata descartada por más antigua: US-013, `SonusPlayer.kt` (agregada 2026-08-07).

### Decisiones de diseño

1. **La regla es una función pura del dominio.** `resolveSkips(origen, toques, reproducibilidad)` recibe todos los toques de la ráfaga y devuelve la pista final, el fin de la cola o "falta comprobar la pista N". Así los Escenarios 2 a 7 se prueban en JVM sin Media3.
2. **Una pista dañada solo se descubre al prepararla.** El catálogo puede no saberlo (archivo truncado o borrado tras el escaneo). Por eso las pistas candidatas se preparan **en silencio**, y las que fallan se omiten sin consumir un toque ("P1 con P2 no reproducible, 2 × Siguiente → P4").
3. **La nueva pista suena al cerrarse la ráfaga:** 300 ms sin toques nuevos. Un toque aislado también espera esos 300 ms, que es el precio de no dejar oír las intermedias. El presupuesto de 1 s deja unos 700 ms para preparar. Se silencia con volumen 0 y no con pausa, para no sacar al servicio de primer plano.
4. **Un solo punto para todas las superficies.** Pantalla, notificación, bloqueo y auriculares llegan a `PersistingPlayer`, que delega en `TrackSkipCoordinator`.
5. **"Siguiente" en la última pista.** Media3 1.4.1 retira ese comando cuando no hay pista posterior (verificado en `Util.getAvailableCommands`). `PersistingPlayer` lo mantiene disponible mientras haya cola; si no, la notificación no podría terminarla (Escenarios 5 y 10).
6. **Cola terminada:** el motor queda en pausa, en el inicio de la última pista reproducible, y publica `STOPPED`. Hoy, si falla la última pista, se llama a `player.stop()`, que se confunde con "sin sesión" y retira la notificación.
7. **Escrituras de sesión en serie** (`Mutex`): una pausa inmediata tras un cambio de pista no puede quedar sobrescrita por él.
8. **`startService` para "Siguiente" y "Anterior"**, en lugar de `startForegroundService`: terminar la cola desde una pausa nunca pasa a primer plano y Android cerraría la aplicación. La orden solo sale de la pantalla visible, donde `startService` está permitido.

### Interpretaciones a confirmar

- **Pausar durante los 300 ms de la ráfaga:** la navegación se completa, pero la pista final queda en pausa.
- **"Anterior" con la cola terminada en un podcast:** cuenta como reinicio, así que el Escenario 13 también protege ahí su punto de escucha.
- **"Reproducir" desde la notificación con la cola terminada:** la última pista suena desde el inicio (comportamiento estándar de Android). La historia no lo define.

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `core/domain/.../port/PlaybackController.kt`, `SessionRepository.kt` | Se reutilizan | Se amplían (T1, T3) |
| `core/data/.../dao/PlaybackStateDao.kt` (`updatePointer`) | Se reutiliza | Registrar la pista actual (T5) |
| `core/data/.../dao/PlaybackProgressDao.kt` (`upsert`, `positionMsFor`) | Se reutiliza | Guardar y leer el punto de escucha (T5) |
| `core/data/.../dao/ActivePlaybackDao.kt` (`activeQueue`, `trackViewById`) | Se reutiliza | Resolver ítem, tipo y disponibilidad (T6) |
| `service/playback/.../PersistingPlayer.kt` | Se reutiliza | Punto común de pantalla y sistema (T9) |
| `service/playback/.../PauseStatePersister.kt` | Se reemplaza por `SessionPersistenceCoordinator` | Pasa a guardar también cambios de pista y fin de cola; el nombre es el del blueprint §3 C-02 |
| `resolveSkips` + tipos `Skip*` | Se crea | `ToggleAction` solo cubre reproducir/pausar; no hay política de recorrido de cola |
| `ResumeMarker` | Se crea una vez | Lo usan T3, T5 y T6 |
| `SkipEngine` + `Media3SkipEngine` | Se crea | Permite probar la coordinación sin Media3, como exige el estándar §5.3 |
| `TrackSkipCoordinator` | Se crea | Ráfaga, pruebas en silencio y Escenario 13; no hay equivalente |
| `TransportButton` (composable privado) | Se crea una vez | Lo usan los tres botones de la fila (T13) |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código y KDoc en inglés; textos visibles en `strings.xml` | §2.1 | Todas; T13 |
| Sufijos por rol (`UseCase`, `Coordinator`); un tipo público por archivo, salvo jerarquías `sealed` | §2.3, §2.4 | T1–T9 |
| `:core:domain` sin Android; `:feature:*` sin `:core:data` ni Media3 | §4.1 | T1–T4, T12, T13 |
| `when` exhaustivo sin `else`; estado inmutable; sin datos de comportamiento | §4.2 | T2, T7, T13; RN-09 |
| Escrituras relacionadas en una sola transacción Room | §4.2 | T5 |
| Un fallo de pista salta sin detener la sesión | §4.3 | T7, T8 |
| Patrón 3A, nombres `` `… when …` ``, un comportamiento por prueba | §5.1, §5.2 | T14–T18 |
| *Fakes* para puertos, MockK para interacciones, sin Media3 en pruebas unitarias | §5.3 | T14–T18 |
| `ktlintCheck`, `detekt`, Konsist y sin permiso `INTERNET` | §6 | Cierre |

**Choques con la feature análoga** (se sigue el estándar): los tests de US-014 omiten los comentarios `// Arrange / Act / Assert`, y la descripción de `FullPlayerScreen` usa un `when` con `else`. Ninguno se replica.

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [x] **T1: Órdenes** — `command/PlayerCommand.kt` (`Next`, `Previous`), `port/PlaybackController.kt` (`skipToNext()`, `skipToPrevious()`) (Base: `TogglePlayPause`)
- [x] **T2: Regla de recorrido** — `model/SkipResolution.kt`, `model/SkipDirection.kt`, `model/SkipOrigin.kt`: `resolveSkips(...)`, umbral de 3 s, bordes, sentido del salto y ráfagas (Base: `model/ToggleAction.kt`)
- [x] **T3: Puerto de sesión** — `port/SessionRepository.kt` (`persistCurrentTrack`, `persistQueueEnd`), `model/ResumeMarker.kt` (Base: `persistPause`)
- [x] **T4: Casos de uso** — `usecase/SkipToNextUseCase.kt`, `usecase/SkipToPreviousUseCase.kt` (Base: `TogglePlayPauseUseCase.kt`)

#### Fase 2 — Datos (`:core:data`)

- [x] **T5: Persistencia transaccional** — `dao/PlaybackStateDao.kt` (`markStopped`), `repository/SessionRepositoryImpl.kt` (Base: `markPaused`, `persistPause`)

#### Fase 3 — Motor (`:service:playback`)

- [x] **T6: Guardado de sesión** — `SessionPersistenceCoordinator.kt`, reemplaza a `PauseStatePersister.kt`
- [x] **T7: Coordinación** — `TrackSkipCoordinator.kt`, `SkipEngine.kt`: ráfagas de 300 ms, comprobación en silencio, guardado, Escenario 13, avance automático, fallos y fin de cola
- [x] **T8: Adaptador Media3** — `Media3SkipEngine.kt`
- [x] **T9: Punto común** — `PersistingPlayer.kt`: intercepta las cuatro variantes de siguiente/anterior y mantiene ambos comandos disponibles
- [x] **T10: Estado publicado** — `SonusPlayer.kt`: avisa al coordinador de pista lista, fallo y fin; publica `PREPARING` al navegar y `STOPPED` con la cola terminada
- [x] **T11: Cableado** — `PlaybackService.kt`, `ServicePlaybackController.kt` (Base: `ACTION_TOGGLE_PLAY_PAUSE`)

#### Fase 4 — Presentación (`:feature:player`)

- [x] **T12: ViewModel** — `PlayerViewModel.kt` (`onSkipToNext`, `onSkipToPrevious`)
- [x] **T13: Pantalla** — `FullPlayerScreen.kt`, `SkipControls.kt` (estados de los controles, función pura), `strings.xml` ("Pista anterior", "Pista siguiente")

#### Fase 5 — Pruebas

- [x] **T14: Regla** — `core/domain/src/test/.../model/SkipResolutionTest.kt` (cubre: `QA-01`, `QA-02`, `QA-03`, `QA-04`, `QA-06`, `QA-08`) (Base: `PlaybackToggleTest.kt`)
- [x] **T15: Casos de uso** — `SkipToNextUseCaseTest.kt`, `SkipToPreviousUseCaseTest.kt` y *fakes* ampliados (Base: `TogglePlayPauseUseCaseTest.kt`)
- [x] **T16: Coordinación y guardado** — `service/playback/src/test/.../TrackSkipCoordinatorTest.kt`, `SessionPersistenceCoordinatorTest.kt`, con tiempo virtual (cubre: `QA-03`, `QA-05`, `QA-06`, `QA-07`, `QA-08`, `QA-09`, `QA-10`, `QA-11`, `QA-13`, `QA-14`). El módulo no tiene pruebas: se habilitan en `build.gradle.kts` con librerías ya presentes en el catálogo
- [x] **T17: Pantalla** — `PlayerViewModelTest.kt` (ampliado), `SkipControlsTest.kt` (cubre: `QA-16`, solo la tabla de estados)
- [x] **T18: DAO instrumentado** — `PlaybackStateDaoTest.kt` (`markStopped`) (cubre: `QA-05`)

### Lo que no se puede automatizar aquí

No hay dispositivo ni emulador conectado. Quedan para validación manual en dispositivo:

| Caso | Motivo |
|------|--------|
| `QA-12` (Alta): notificación, bloqueo y auriculares | Depende de Android; se prueba por código que las superficies comparten el mismo punto |
| Menos de 1 segundo y ausencia de sonido intermedio (`QA-01`, `QA-02`, `QA-08`) | Requiere audio real |
| `QA-16`: lector de pantalla | Requiere TalkBack |
| T18 | El test se compila, pero solo corre en dispositivo o emulador |
| `QA-15` | Se cubre por revisión: no se agregan columnas ni tablas |

### Checklist

☑ Feature análoga (la más reciente) leída completa | ☑ Todos los artefactos identificados | ☑ Respeta la arquitectura | ☑ Inventario de reutilización hecho | ☑ Estándares leídos y aplicables extraídos
