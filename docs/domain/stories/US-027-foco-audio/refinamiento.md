# Refinamiento Técnico — Historia #027: Gestión activa del foco de audio

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-024, `service/playback/…/ListeningPointCoordinator.kt`: un coordinador que reacciona a las interrupciones y mide el tiempo. US-017, `TrackStopCoordinator.kt` y `SessionClosure.kt`: qué queda guardado y cuándo aparece la notificación. US-020, `LibraryScreen.kt`: avisos breves.

No cambia el esquema de Room, no hay pantallas nuevas ni se agregan dependencias ni permisos.

## Hallazgos previos

Salen de leer el código de Sonus y el código compilado de Media3 1.4.1. No se ha ejecutado nada todavía.

- **Bajar el volumen ya cumple la historia.** Media3 lo aplica aparte del silencio que usa Sonus al cambiar de pista, así que se mantiene al pasar a la siguiente. También con podcasts, porque Sonus declara todo su audio como música.
- **Reproducir o preparar una pista vuelve a pedir el audio** si Sonus no lo tiene. Preparar solo ocurre con el motor detenido, por ejemplo tras un archivo dañado.
- **En la espera, Media3 mantiene activo el procesador,** porque la reproducción sigue solicitada. El límite se cumple con la pantalla apagada, y al pausar se libera (QA-05).
- **Media3 repite el motivo "audio perdido" sin que nada sonara,** por ejemplo al pausar después de una interrupción definitiva. Solo cuenta como interrupción si la reproducción estaba solicitada.

## Decisiones de diseño

1. **La espera se deduce del motor; no se guarda aparte.** Hay espera si la reproducción sigue solicitada, Android la tiene callada y la sesión está abierta. Así, pausar, detener, desconectar los auriculares, terminar la cola o cerrar la sesión la terminan sin código propio (RN-04).
2. **`InterruptionCoordinator`, nuevo, lleva el plazo y guarda la sesión** (RN-03, RN-08). El plazo empieza con la primera interrupción y solo se olvida cuando Sonus vuelve a sonar, se pausa o recibe una orden de sonar. Además del temporizador, al recuperar el audio compara la hora del dispositivo, que cuenta el reposo.
3. **Un movimiento interno del motor no pide el audio durante la espera.** `Media3SkipEngine.start` y `play` no tocan nada si la reproducción ya está solicitada y callada (RN-05, QA-14).
4. **"Siguiente" y "Anterior" en espera pausan primero el motor, en silencio,** y piden el audio una sola vez, al llegar al destino. Si la cola se agota, no se le quita el audio a nadie (RN-06). Una interrupción que llega después del toque no se confunde con una orden: la pista queda en espera (Escenario 11).
5. **Un rechazo se detecta justo después de pedir el audio:** si la reproducción no queda solicitada, Android la rechazó. No depende del motivo que informa Media3, que es el mismo que en una interrupción (RN-07).
6. **El aviso es un evento, no parte del estado.** Lo emite el servicio solo para las órdenes que llegan de las pantallas; en una ráfaga, una vez. Si Sonus no está a la vista, se pierde, y no aparece al volver a abrirlo.
7. **Un solo receptor del aviso, en `SonusNavHost`,** que lo muestra encima de la barra inferior en la biblioteca y en "Carpetas fuente", y en la reproducción completa. Evita repetirlo en tres pantallas y dos módulos.
8. **La notificación aparece cuando una pista va a sonar de verdad,** no al abrir la sesión. Hasta ahora una orden rechazada la habría mostrado (RN-06, QA-11).
9. **Estado nuevo: `PlaybackStatus.INTERRUPTED`.** No se guarda. Tiene los controles de `PLAYING`, sin avance.

## Interpretaciones a confirmar

1. **Álbum rechazado desde la biblioteca:** se abre la reproducción completa, como siempre, y el aviso aparece allí, con la pista en pausa. La historia pide mostrarlo "en la pantalla donde se dio la orden"; quedarse en la biblioteca exigiría esperar la respuesta de Android antes de navegar.
2. **Archivo dañado durante la espera:** si la pista que debía quedar en espera no se puede abrir, se pasa a la siguiente, pero en pausa y sin continuar sola. Prepararla en espera le quitaría el audio a la otra aplicación.
3. **Pausar antes de que suene la primera pista:** la notificación ya no aparece hasta que una pista vaya a sonar. Es un cambio pequeño en lo que hay hoy, por la decisión 8.
4. **"Siguiente" o "Anterior" en espera:** se ve "Preparando…" un instante, hasta que Android responde.

**Limitación:** si Sonus está en pausa, se pulsa "Siguiente" y la interrupción llega en los 0,3 s siguientes, Sonus pide el audio al llegar a la pista. Media3 no permite distinguirlo de una orden dada durante la interrupción (Escenario 7).

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| Gestión del audio de Media3 | Se reutiliza | Pide y suelta el audio, y baja el volumen |
| `ListeningPointCoordinator.onInterrupted` | Se reutiliza | Punto de escucha, reglas de US-024 |
| `SessionPersistenceCoordinator.persistPause` | Se reutiliza | Guardado de la sesión en pausa |
| `TrackSkipCoordinator.isPlaybackExpected` | Se reutiliza | Sesión que suena o va a sonar |
| `SkipEngine`, `Media3SkipEngine` | Se amplían | `isInterrupted` y `pause`; `start` y `play` respetan la espera |
| `TrackSkipCoordinator`, `SkipBurst`, `SessionClosure` | Se amplían | Órdenes en espera, rechazo y notificación |
| `PlaybackStatus` y sus `when` | Se amplían | Estado `INTERRUPTED` |
| `InterruptionCoordinator` | Se crea | Plazo y guardado |
| `RejectedOrderBus`, `ObserveRejectedOrdersUseCase` | Se crean | Llevar el aviso del servicio a las pantallas |
| `RejectedOrderNotice` | Se crea | Mostrar el aviso, una sola vez |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `Coordinator` y `UseCase` | §2.3 | T1, T3 |
| `:feature` solo usa el dominio; el aviso pasa por un puerto y un caso de uso | §4.1 | T1, T6, T7 |
| Eventos efímeros fuera del estado | §4.2 | T5, T7 |
| `when` exhaustivo, sin `else` | §4.2 | T1, T6 |
| 3A, *fakes* sin reglas y tiempo virtual; el reloj se inyecta | §5 | T8 a T10 |

## Tareas

**Dominio**

- [x] T1: estado `INTERRUPTED` y aviso de orden rechazada — `PlaybackStatus.kt`, `ToggleAction.kt`, `SkipControls.kt`, `PlaybackController.kt`, `ObserveRejectedOrdersUseCase.kt`

**Motor (`:service:playback`)**

- [x] T2: el motor informa de la espera y no pide el audio por su cuenta — `SkipEngine.kt`, `Media3SkipEngine.kt`
- [x] T3: plazo, guardado y fin de la espera — `InterruptionCoordinator.kt`, `PlaybackCoordinators.kt`, `PersistingPlayer.kt`, `SonusPlayer.kt`, `PlaybackService.kt`
- [x] T4: órdenes durante la espera, rechazo, archivo dañado y notificación — `TrackSkipCoordinator.kt`, `SkipBurst.kt`, `SessionClosure.kt`, `NotificationPolicy.kt`
- [x] T5: publicar el estado y los rechazos — `NowPlayingPublisher.kt`, `TransportControls.kt`, `RejectedOrderBus.kt`, `ServicePlaybackController.kt`, `SonusPlayer.kt`

**Pantallas**

- [x] T6: textos, barra de progreso y controles en espera — `FullPlayerScreen.kt`, `SeekBarUiState.kt`, `StopControl.kt`, `SessionAvailability.kt`, `strings.xml` de `:feature:player`
- [x] T7: aviso sobre la barra inferior y en la reproducción completa — `RejectedOrderNotice.kt`, `PlayerViewModel.kt`, `FullPlayerScreen.kt`, `MiniPlayerScaffold.kt`, `SonusNavHost.kt`

**Pruebas**

- [x] T8: dominio y pantallas — `PlaybackToggleTest`, `SkipControlsTest`, `ObserveRejectedOrdersUseCaseTest`, `SeekBarUiStateTest`, `StopControlTest`, `SessionAvailabilityTest`, `MiniPlayerUiStateTest`, `PlayerViewModelTest`, y sus *fakes* (cubre: QA-07)
- [x] T9: espera y plazo — `InterruptionCoordinatorTest`, `NowPlayingPublisherTest`, `TransportControlsTest`, con `FakeSkipEngine` y `PlayerUnderTest` ampliados (cubre: QA-04, QA-05, QA-06, QA-07, QA-08, QA-13, QA-15, QA-16, QA-17, QA-18, QA-19)
- [x] T10: órdenes, rechazos y cambios de pista — `TrackSkipCoordinatorInterruptionTest`, `NotificationPolicyTest`, `TrackStopCoordinatorTest` (cubre: QA-09, QA-10, QA-11, QA-12, QA-14, QA-16)
- [x] T11: recorrido en el emulador con Android 15, con archivos de prueba, llamadas simuladas y una aplicación de audio desechable, fuera del repositorio — QA-01 a QA-20, salvo lo que se indica abajo, y anotar el resultado de cada uno

**Documentos**

- [x] T12: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `system_definition_document.md`, `README.md`

## Lo que no se puede automatizar

Todo se intenta en el emulador (T11). Lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01 | Alta | El volumen lo baja Media3 o Android; oír la diferencia requiere una persona |
| QA-02 | Media | Igual que QA-01, al pasar de pista |
| QA-03 | Alta | Llamada simulada en el emulador. Una real requiere un dispositivo |
| QA-05 (c) | Alta | El plazo tiene prueba; la pantalla apagada y los bloqueos de activación se leen con `adb` |
| QA-08 (b), (d), (e) | Alta | La notificación y los auriculares dependen de Android. La regla tiene prueba |
| QA-12: lector de pantalla | Media | Requiere TalkBack |
| QA-17: cierre forzado | Alta | El guardado tiene prueba; el cierre se hace con `adb` |
| QA-19: quitar de recientes | Alta | Depende de Android. La regla tiene prueba |
| QA-20 | Media | Se cubre por revisión, con los permisos de la aplicación instalada |

`Media3SkipEngine`, `SonusPlayer`, `PersistingPlayer` y `PlaybackService` no tienen pruebas unitarias, porque dependen de Android y de Media3; por eso las decisiones están en los coordinadores. Quedan por probar en un dispositivo HyperOS con una llamada y unos auriculares reales.
