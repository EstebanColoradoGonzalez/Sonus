# Refinamiento Técnico (Developer)

**Autor**: esteban.colorado | **Fecha**: 2026-12-22

## Plan: US-017 — Detener la reproducción

**Arquitectura**: Clean Architecture en tres capas (`Presentación → Dominio ← Datos`) más el host `:service:playback` (Media3 1.4.1), MVVM, Hilt. Sin cambio de esquema Room ni dependencias nuevas.

**Feature análoga**: US-016, `service/playback/.../TrackSeekCoordinator.kt` y su slice vertical (agregada 2026-12-22, commit `5a823cc`). Candidatas descartadas por más antiguas: US-015, `TrackSkipCoordinator.kt` (`c382919`), y US-014, `PersistingPlayer.kt` (`bd8f883`).

### Decisiones de diseño

1. **La cola terminada pasa a ser un estado propio.** Se agrega `PlaybackStatus.QUEUE_ENDED`; `STOPPED` queda solo para la sesión detenida. Así los controles, la barra y "Reproducir" se deciden con funciones puras y el compilador obliga a tratar ambos casos. Las dos muestran "Detenido" y se guardan igual que hoy (`resumeStatus=STOPPED`).
2. **Un solo punto para todas las superficies.** El reproductor sobre el que se construye la `MediaSession` intercepta `stop`, `play` y `prepare`. La pantalla, los auriculares y el descarte de la notificación llegan al mismo `TrackStopCoordinator`. En Media3 1.4.1, descartar la notificación envía "stop" (comprobado en el bytecode de la librería).
3. **Detener deja el motor en `IDLE`:** libera el foco de audio, impide la reanudación automática y hace que Media3 retire la notificación. La pista y la posición se recuerdan aparte, sin depender del motor.
4. **Detener cancela la ráfaga** de "Siguiente" y "Anterior" y vuelve a guardar el punto de partida, por si la ráfaga ya había guardado su destino.
5. **Punto de escucha:** se guarda solo si la pista llegó a sonar, no está protegida (RN-06) y no está en su final (RN-05).
6. **Retomar comprueba en silencio** que la pista se puede reproducir, con el mecanismo de las ráfagas de US-015. Si no se puede, busca la siguiente; si no queda ninguna, la cola termina sin sonar. `resolveResume` (dominio) es la regla pura.
7. **La notificación no aparece durante esa comprobación.** `PlaybackService` omite su actualización hasta que algo vaya a sonar. Cubre "los controles siguen retirados" del Escenario 4.
8. **Pistas eliminadas del catálogo:** hoy el motor y la base de datos se cruzan por posición, y al purgar una pista las posiciones se corren. `LoadedQueue` los cruza por identificador. También corrige ese desfase en siguiente, pausa y búsqueda.
9. **El servicio se mantiene vivo mientras viva la aplicación.** Al detener, deja de estar en primer plano y Android lo cerraría al cabo de un rato en segundo plano; la sesión se perdería y "Reproducir" no haría nada (Escenario 3). El servicio se enlaza (`bindService`) a sí mismo y suelta el enlace al quitar la aplicación de recientes.
10. **La carátula se encoge si falta alto**, para que el botón nuevo quepa en pantallas pequeñas.

### Interpretaciones a confirmar

- **La pista que reemplaza a una no reproducible al retomar** empieza en 0:00, aunque sea un podcast con punto de escucha, igual que el avance automático actual. Su punto guardado no se toca.
- **"Pausar" desde auriculares con la sesión detenida** no tiene efecto y conserva la protección del punto de escucha.
- **"Reproducir" y "Siguiente" muy seguidos con la sesión detenida:** cuenta "Siguiente", desde la pista detenida.
- **Auriculares en segundo plano:** funciona mientras Android conserve el proceso. Si lo congela o lo cierra, retomar es de US-030.

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `port/PlaybackController.kt`, `model/PlaybackStatus.kt`, `model/ToggleAction.kt` | Se reutilizan | Se amplían (T1) |
| `port/SessionRepository.kt` (`persistQueueEnd`), `PlaybackStateDao.markStopped` | Se reutilizan | Ya guardan pista, `STOPPED` y punto de escucha en una transacción. Se renombra a `persistStopped` y recibe la posición (T3) |
| `TrackSkipCoordinator.kt`, `SkipBurst.kt` | Se reutilizan | Comprobación en silencio, omisión de pistas y fin de cola (T6) |
| `ListeningPointProtection.kt` | Se reutiliza | Su regla de 3 s es la del Escenario 7 |
| `SkipEngine.kt`, `Media3SkipEngine.kt` | Se reutilizan | Se agrega `stop()` (T5) |
| `toToggleAction()` | Se reutiliza | Es la columna "Reproducir / Pausar" del Escenario 13; la pantalla deja de duplicarla (T10) |
| `SkipButton` (`FullPlayerScreen.kt`) | Se reutiliza | Se generaliza con el tamaño (T10) |
| `resolveResume` | Se crea en `SkipResolution.kt` | `resolveSkips` siempre se mueve; no contempla quedarse en la pista. Comparten la búsqueda de la siguiente |
| `TrackStopCoordinator` | Se crea | `TrackSkipCoordinator` está en el límite de funciones de detekt y es otra responsabilidad |
| `SessionClosure` + `PlaybackPoint` | Se crean una vez | Cómo quedó cerrada la sesión y dónde; los usan los tres coordinadores, el publicador y el reproductor |
| `Playthrough` | Se extrae de `TrackSeekCoordinator` | Lo necesitan la búsqueda y detener |
| `ClosedSessionPlayer` | Se crea | `PersistingPlayer` superaría el límite de funciones de detekt |
| `LoadedQueue` | Se crea una vez | La usan el guardado, el publicador y `SonusPlayer` |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código y KDoc en inglés; textos visibles en `strings.xml` | §2.1 | Todas; T10 |
| Sufijos por rol (`UseCase`, `Coordinator`); un tipo público por archivo, salvo jerarquías `sealed` | §2.3, §2.4 | T1–T10 |
| Líneas de 120, *trailing commas*, llaves en `if/else`, imports ordenados sin comodines | §3 | Todas |
| `:core:domain` sin Android; `:feature:*` sin `:core:data` ni Media3; el `ViewModel` solo usa casos de uso | §4.1 | T1, T2, T9, T10 |
| `when` exhaustivo sin `else`; estado inmutable; un solo dueño del estado | §4.2 | T1, T4, T8, T10 |
| Escritura en una única transacción; sin datos de comportamiento | §4.2 | T3; RN-10 |
| Un fallo de pista salta sin detener la sesión | §4.3 | T2, T6 |
| Patrón 3A, nombres `` `… when …` ``, un comportamiento por prueba, tiempo virtual, Turbine para `StateFlow` | §5.1, §5.2 | T11–T15 |
| *Fakes* para puertos, MockK para interacciones, sin Media3 en pruebas unitarias | §5.3 | T11–T15 |
| `ktlintCheck`, `detekt`, Konsist y sin permiso `INTERNET` | §6 | Cierre |

**Choques con la feature análoga:**

- `PlayerViewModel` expone un método por acción y el estándar (§3.2) pide un único `onCommand(...)`. Se mantiene lo aprobado en US-016 y se agrega `onStop`: cambiarlo exige rehacer US-014 a US-016.
- `PlayerCommand.Stop` figura en el contrato, pero no se declara: una orden sin datos quedaría sin uso, como hoy `Next` y `Previous`.

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [x] **T1: Orden y estados** — `port/PlaybackController.kt` (`stop`), `usecase/StopPlaybackUseCase.kt` (nuevo), `model/PlaybackStatus.kt` (`QUEUE_ENDED`), `model/ToggleAction.kt` (Base: `SkipToNextUseCase.kt`)
- [x] **T2: Regla para retomar** — `model/SkipResolution.kt`: `resolveResume(...)` (Base: `resolveSkips`)

#### Fase 2 — Datos (`:core:data`)

- [x] **T3: Guardado** — `port/SessionRepository.kt`, `SessionRepositoryImpl.kt`, `PlaybackStateDao.kt`: `persistStopped` con posición

#### Fase 3 — Motor (`:service:playback`)

- [x] **T4: Estado compartido** — `SessionClosure.kt`, `PlaybackPoint.kt`, `Playthrough.kt`, `LoadedQueue.kt` (nuevos)
- [x] **T5: Motor y guardado** — `SkipEngine.kt`, `Media3SkipEngine.kt` (`stop`), `SessionPersistenceCoordinator.kt` (`persistStop`, posiciones por `LoadedQueue`)
- [x] **T6: Cambio de pista** — `TrackSkipCoordinator.kt`, `SkipBurst.kt`: partir de la sesión detenida, retomar, cancelar la ráfaga
- [x] **T7: Detener y retomar** — `TrackStopCoordinator.kt` (nuevo), `TrackSeekCoordinator.kt` (sin búsqueda con la sesión cerrada) (Base: `TrackSeekCoordinator.kt`)
- [x] **T8: Punto común y cableado** — `ClosedSessionPlayer.kt` (nuevo), `PersistingPlayer.kt`, `SonusPlayer.kt`, `NowPlayingPublisher.kt`, `PlaybackService.kt` (`ACTION_STOP`, notificación, enlace), `ServicePlaybackController.kt` (orden)

#### Fase 4 — Presentación (`:feature:player`)

- [x] **T9: ViewModel y estados** — `PlayerViewModel.kt` (`onStop`), `StopControl.kt` (nuevo), `SkipControls.kt`, `SeekBarUiState.kt` (Base: `SkipControls.kt`)
- [x] **T10: Pantalla** — `FullPlayerScreen.kt` (botón, control central, carátula), `strings.xml`

#### Fase 5 — Pruebas

- [x] **T11: Dominio** — `SkipResolutionTest.kt` (`resolveResume`), `StopPlaybackUseCaseTest.kt`, `PlaybackToggleTest.kt`, *fakes* (cubre: `QA-16`, `QA-17`, `QA-18`)
- [x] **T12: Detener y retomar** — `TrackStopCoordinatorTest.kt`, con la persistencia real sobre *fakes* (cubre: `QA-01`, `QA-04`, `QA-05`, `QA-06`, `QA-07`, `QA-08`, `QA-09`, `QA-10`, `QA-11`, `QA-12`, `QA-14`, `QA-16`, `QA-17`, `QA-20`) (Base: `TrackSeekCoordinatorTest.kt`)
- [x] **T13: Guardado y cola** — `SessionPersistenceCoordinatorTest.kt`, `LoadedQueueTest.kt` (cubre: `QA-14`, `QA-16`), `PlaybackStateDaoTest.kt` (instrumentada, adaptada)
- [x] **T14: ViewModel** — `PlayerViewModelTest.kt`: `onStop` y arrastre interrumpido (cubre: `QA-01`, `QA-19`)
- [x] **T15: Controles y barra** — `StopControlTest.kt`, `SkipControlsTest.kt`, `SeekBarUiStateTest.kt` (cubre: `QA-06`, `QA-15`)

#### Fase 6 — Documentación

- [x] **T16: Arquitectura** — las seis diferencias que enumera `historia.md`, más `QUEUE_ENDED`, en `interfaces_contract.md` y `domain_and_state_model.md`; componentes nuevos en `architecture_blueprint.md`. Queda pendiente de validación del Arquitecto
- [x] **T17: README** — avance por épica (US-017)

### Lo que no se puede automatizar aquí

Queda para validación manual en dispositivo:

| Caso | Motivo |
|------|--------|
| `QA-02` (Alta): retiro de la notificación y la pantalla de bloqueo | Depende de Android |
| `QA-03` (Alta): no reanudarse tras una llamada u otra aplicación | Depende del foco de audio real |
| `QA-13` (Alta): descartar la notificación, auriculares | Las pruebas cubren el coordinador al que llegan, no el recorrido desde el sistema |
| `QA-04` (Alta): auriculares y segundo plano | Igual; además requiere audio real para medir 1 segundo |
| `QA-18` (Alta): "Reproducir" desde la notificación con la cola terminada | Se prueba la regla, no `ClosedSessionPlayer`, que depende de Media3 |
| `QA-14` (Alta): cierre forzado | Se prueba que detener escribe de inmediato, no el cierre del proceso |
| `QA-22`: lector de pantalla | Requiere TalkBack |
| `QA-21` | Se cubre por revisión: no se agregan columnas ni tablas |

### Medición

El proyecto no tiene Measurement Strategy aprobada (`docs/cosmic/measurement-strategy.json`), así que la medición COSMIC/PNF quedará pendiente. No bloquea el desarrollo; la genera el Arquitecto con `ceiba-generar-strategy`.

### Checklist

☑ Feature análoga (la más reciente) leída completa | ☑ Todos los artefactos identificados | ☑ Respeta la arquitectura | ☑ Inventario de reutilización hecho | ☑ Estándares leídos y aplicables extraídos
