# Refinamiento Técnico (Developer)

**Autor**: esteban.colorado | **Fecha**: 2026-12-22

## Plan: US-018 — Alternar el modo de repetición

**Arquitectura**: Clean Architecture en tres capas (`Presentación → Dominio ← Datos`) más el host `:service:playback` (Media3 1.4.1), MVVM, Hilt. Sin cambio de esquema Room ni dependencias nuevas.

**Feature análoga**: US-017, `service/playback/.../TrackStopCoordinator.kt` y su slice vertical (agregada 2026-12-22, commit `4aff5b2`). Candidatas descartadas por más antiguas: US-016, `TrackSeekCoordinator.kt` (`5a823cc`), y US-015, `TrackSkipCoordinator.kt` (`c382919`).

### Decisiones de diseño

1. **El motor repite de forma nativa.** El modo se fija en Media3 (`repeatMode`), que encadena la repetición y la vuelta al inicio sin pausa. Es también la única copia del modo en ejecución: las reglas, la pantalla y los controles externos leen el mismo valor.
2. **Las reglas siguen en el dominio.** `resolveSkips` y `resolveResume` reciben el modo. Dos funciones puras nuevas deciden qué suena tras el final o el fallo de una pista.
3. **Una pista repetida cuenta como una reproducción nueva.** Media3 avisa del final natural con los motivos `AUTO` y `REPEAT`, siempre antes que un error (comprobado en el bytecode de la librería). Con ese aviso, la sesión se guarda en el inicio, el arrastre de la barra se cancela y la protección del punto de escucha termina (RN-06).
4. **Fin de los bucles vacíos (RN-05).** Se recuerdan las pistas que fallaron desde el último final natural y ninguna se reintenta. Si fallaron todas, la cola termina en la última que llegó a sonar. Una orden de "Siguiente" o "Anterior" empieza una cuenta nueva.
5. **La pantalla pide "avanzar modo" y el motor calcula cuál sigue**, como ya hace con reproducir/pausar. Así los toques rápidos no se pierden aunque la pantalla vaya atrasada. El sistema, en cambio, fija un modo concreto. Las dos órdenes pasan por el mismo punto, que ignora la orden sin sesión o con el modo ya activo, y guarda el cambio.
6. **El modo guardado se aplica solo en la primera carga.** Después manda el del motor, para que una lectura atrasada no deshaga un cambio reciente.
7. **Ráfagas (RN-07):** si el modo cambia antes de que la ráfaga termine, el destino se vuelve a calcular.

### Interpretaciones a confirmar

- **`TRG-PLAY-07`:** el contrato define `SetRepeatMode(mode)` también para la pantalla. Con la decisión 5, ese comando queda solo para el sistema. Se actualiza el contrato; el Arquitecto debe validarlo.
- **"Anterior" con la cola terminada por fallos en "Toda la cola":** se prueba primero la pista que señala la sesión y, si no se puede reproducir, se sigue hacia atrás dando la vuelta.
- **Cambiar el modo en los últimos segundos de una pista** puede causar un microcorte: Media3 ya tiene cargado lo que sigue y debe descartarlo. No se puede evitar con la repetición nativa; hay que escucharlo en dispositivo.

### Reutilización

| Componente | Decisión | Motivo |
|------------|----------|--------|
| `model/RepeatMode.kt`, `NowPlayingState.repeatMode`, columna `playback_state.repeatMode` y su conversor | Se reutilizan | Ya existen (US-013) |
| `SkipResolution.kt` (`resolveSkips`, `resolveResume`) | Se reutiliza | Se extiende con el modo (T2) |
| `TrackSkipCoordinator.kt`, `SkipBurst.kt`, `TrackSeekCoordinator.kt` | Se reutilizan | Fin de pista, fallos, ráfaga y barra al final (T6, T7) |
| `SessionPersistenceCoordinator.kt`, `SessionRepository`, `PlaybackStateDao` | Se reutilizan | Se agrega guardar el modo (T4, T5) |
| `SkipEngine.kt`, `Media3SkipEngine.kt` | Se reutilizan | Se agrega `repeatMode` (T5) |
| `SkipControls.kt` | Se reutiliza | "Siguiente" depende del modo con la cola terminada (T9) |
| `RepeatMode.next()` | Se crea en `RepeatMode.kt` | No hay función que avance el modo |
| `QueueAdvance.kt` | Se crea una vez | Qué suena tras un final o un fallo; lo usan el coordinador en ambos casos. `resolveSkips` resuelve órdenes del Oyente, no esto |
| `TrackRepeatCoordinator` | Se crea | Dueño de la orden de repetición, como `TrackStopCoordinator` lo es de detener |
| `QueueProgress` | Se extrae de `TrackSkipCoordinator` | Estado del recorrido y pistas fallidas. El coordinador está en el límite de funciones de detekt |
| `RepeatModeMapper.kt` | Se crea una vez | Traducción con las constantes de Media3; la usan el motor, el reproductor y el publicador |
| `TransportUseCases` | Se crea | `PlayerViewModel` superaría el límite de parámetros de detekt con un séptimo caso de uso |
| `SessionAvailability.kt` (`hasSession()`) | Se crea (agregado al implementar) | Decide cuándo se muestra la fila de "Detener" y "Repetición"; aparte para poder probarlo |
| `RepeatButton.kt` | Se crea | `SecondaryButton` solo muestra un símbolo; este lleva punto, "1" y estado anunciado. En archivo propio por el límite de funciones |

### Estándares aplicables

| Regla | Sección del estándar | Aplica a |
|-------|----------------------|----------|
| Código y KDoc en inglés; textos visibles en `strings.xml` | §2.1 | Todas; T10 |
| Sufijos por rol (`UseCase`, `Coordinator`, `Mapper`); un tipo público por archivo | §2.3, §2.4 | T1–T10 |
| Líneas de 120, *trailing commas*, imports ordenados sin comodines | §3 | Todas |
| `:core:domain` sin Android; `:feature:*` sin `:core:data` ni Media3; el `ViewModel` solo usa casos de uso | §4.1 | T1–T3, T9, T10 |
| `when` exhaustivo sin `else`; estado inmutable; un solo dueño del estado | §4.2 | T2, T5, T6, T9 |
| Enums guardados por nombre; sin datos de comportamiento | §4.2 | T4; RN-11 |
| Un fallo de pista salta sin detener la sesión | §4.3 | T6 |
| Patrón 3A, nombres `` `… when …` ``, un comportamiento por prueba, tiempo virtual | §5.1, §5.2 | T11–T15 |
| *Fakes* para puertos, MockK para interacciones, sin Media3 en pruebas unitarias | §5.3 | T11–T15 |
| `ktlintCheck`, `detekt`, Konsist y sin permiso `INTERNET` | §6 | Cierre |

**Choques con la feature análoga:**

- `PlayerViewModel` expone un método por acción y el estándar (§3.2) pide un único `onCommand(...)`. Se mantiene lo aprobado en US-016 y US-017 y se agrega `onCycleRepeatMode`.

### Tareas de Implementación

#### Fase 1 — Dominio (`:core:domain`)

- [x] **T1: Modo siguiente** — `model/RepeatMode.kt`: `next()`
- [x] **T2: Reglas con repetición** — `model/SkipResolution.kt` (modo en `resolveSkips` y `resolveResume`), `model/QueueAdvance.kt` (nuevo)
- [x] **T3: Orden** — `port/PlaybackController.kt` (`cycleRepeatMode`), `usecase/CycleRepeatModeUseCase.kt` (nuevo) (Base: `StopPlaybackUseCase.kt`)

#### Fase 2 — Datos (`:core:data`)

- [x] **T4: Guardado** — `port/SessionRepository.kt`, `SessionRepositoryImpl.kt`, `PlaybackStateDao.kt`: guardar solo el modo

#### Fase 3 — Motor (`:service:playback`)

- [x] **T5: Modo en el motor** — `SkipEngine.kt`, `Media3SkipEngine.kt`, `RepeatModeMapper.kt` (nuevo), `SessionPersistenceCoordinator.kt`, `TrackRepeatCoordinator.kt` (nuevo) (Base: `TrackStopCoordinator.kt`)
- [x] **T6: Recorrido** — `QueueProgress.kt` (nuevo), `TrackSkipCoordinator.kt`: fin, repetición, fallos, extremos y modo guardado
- [x] **T7: Ráfaga y barra** — `SkipBurst.kt` (recalcular si cambia el modo), `TrackSeekCoordinator.kt` (final de la pista)
- [x] **T8: Cableado** — `PersistingPlayer.kt` (punto común), `SonusPlayer.kt`, `NowPlayingPublisher.kt` (modo real), `PlaybackService.kt`, `ServicePlaybackController.kt`

#### Fase 4 — Presentación (`:feature:player`)

- [x] **T9: ViewModel y controles** — `PlayerViewModel.kt`, `TransportUseCases.kt` (nuevo), `SkipControls.kt`
- [x] **T10: Pantalla** — `RepeatButton.kt` (nuevo), `FullPlayerScreen.kt` (fila con "Detener" centrado), `strings.xml`

#### Fase 5 — Pruebas

- [x] **T11: Dominio** — `SkipResolutionTest.kt`, `QueueAdvanceTest.kt`, `RepeatModeTest.kt`, `CycleRepeatModeUseCaseTest.kt`, *fakes* (cubre: `QA-01` a `QA-07`, `QA-11`, `QA-12`, `QA-20`)
- [x] **T12: Repetición en el motor** — `TrackRepeatCoordinatorTest.kt`, con la persistencia real sobre *fakes* (cubre: `QA-02` a `QA-16`, `QA-18`, `QA-19`, `QA-20`) (Base: `TrackStopCoordinatorTest.kt`)
- [x] **T13: ViewModel** — `PlayerViewModelTest.kt`: orden y cancelación del arrastre (cubre: `QA-01`, `QA-18`)
- [x] **T14: Controles** — `SkipControlsTest.kt`, y prueba de disponibilidad del botón (cubre: `QA-11`, `QA-17`)
- [x] **T15: DAO** — `PlaybackStateDaoTest.kt` (instrumentada: se compila, no se ejecuta sin dispositivo) (cubre: `QA-15`, `QA-21`)

#### Fase 6 — Documentación

- [x] **T16: Arquitectura** — las diferencias que enumera `historia.md` y la de `TRG-PLAY-07`, en `interfaces_contract.md` y `domain_and_state_model.md`; componentes nuevos en `architecture_blueprint.md`. Queda pendiente de validación del Arquitecto
- [x] **T17: README** — avance por épica (US-018)

### Lo que no se puede automatizar aquí

Queda para validación manual en dispositivo:

| Caso | Motivo |
|------|--------|
| `QA-01`, `QA-02`, `QA-05` (Alta): tiempos y continuidad del audio | Requieren audio real. Se prueban las reglas y el orden de los modos |
| `QA-15` (Alta): cierre forzado | Se prueba que el cambio se guarda de inmediato y se aplica al cargar, no el cierre del proceso |
| `QA-16`: control externo | Se prueba el coordinador al que llega la orden, no el recorrido desde el sistema |
| `QA-17` (Alta) y `QA-22`: pantalla y lector de pantalla | El proyecto no tiene pruebas de interfaz. Se prueba cuándo aparece el botón |
| `QA-21` | Se cubre por revisión: no se agregan columnas ni tablas |

El enlace con Media3 (`SonusPlayer`, `PersistingPlayer`, `Media3SkipEngine`) tampoco tiene pruebas automatizadas, igual que en US-017.

### Medición

El proyecto no tiene Measurement Strategy aprobada (`docs/cosmic/measurement-strategy.json`), así que la medición COSMIC/PNF quedará pendiente. No bloquea el desarrollo; la genera el Arquitecto con `ceiba-generar-strategy`.

### Checklist

☑ Feature análoga (la más reciente) leída completa | ☑ Todos los artefactos identificados | ☑ Respeta la arquitectura | ☑ Inventario de reutilización hecho | ☑ Estándares leídos y aplicables extraídos
