# Dev Agent Record — Historia #027: Gestión activa del foco de audio

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** Sonus baja el volumen con los avisos breves, calla y espera hasta 2 minutos cuando otra aplicación exige silencio, y queda en pausa si la pérdida es definitiva o se supera el límite. La espera se ve como "Interrumpido por otra aplicación". Si Android no concede el audio, por ejemplo en una llamada, la orden deja la pista elegida en pausa y la pantalla lo avisa.
- **Cobertura de QA:** 16/20 con pruebas automatizadas de las reglas (QA-04 a QA-19). Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-01 | Alta | Recorrido en el emulador: Android baja el volumen al 20 % y lo restaura. Falta oírlo |
  | QA-02 | Media | Recorrido con 2:05 de volumen reducido: pasa a P3 y no se pausa. Falta oírlo |
  | QA-03 | Alta | Recorrido con llamadas simuladas, atendida y rechazada. Falta una real |
  | QA-20 | Media | Permisos leídos de la aplicación instalada: ninguno nuevo, ni `READ_PHONE_STATE` ni `INTERNET` |

- **No se cumple del todo:** QA-19. Al quitar Sonus de recientes en pausa, la sesión se cierra, pero Android termina el proceso sin avisar al servicio y su notificación sigue en la lista interna del sistema. No se ve en el panel de Android 15 y se retira al abrir Sonus. Esta historia no cambia ese cierre; no se comprobó con la versión anterior.
- **Recorrido en el emulador (Android 15):** QA-01 a QA-03, QA-05 a QA-15 y QA-17 a QA-20, con la aplicación de prueba y llamadas simuladas. Lo que faltó de cada uno:

  | Caso | Falta en el emulador |
  |---|---|
  | QA-04, QA-16 | No se recorren: solo pruebas automatizadas, con reloj simulado |
  | QA-05 | (a) y (b), solo automatizadas. En (c), a los 2:06 estaba en pausa y sin bloqueos de activación |
  | QA-06 | Repetirlo durante una espera |
  | QA-07 | La pantalla de bloqueo y los 500 ms |
  | QA-08 | (d) `adb` no puede simular la desconexión de los auriculares; (e) no se intentó descartar la notificación |
  | QA-12 | Los auriculares y el lector de pantalla. La ráfaga se probó con dos toques |
  | QA-13 | Encolar, mover una pista y superar el límite después de los cambios |
  | QA-15 | (c) y (d), solo automatizadas |
  | QA-17 | La pérdida definitiva y la lectura a los 2 segundos |
  | QA-10, QA-18 | El podcast estaba solo en la cola, así que "Siguiente" la terminó; su punto de escucha se conservó |
- **Verificación:** `verificar.py completo` en verde: 758 pruebas unitarias, 0 fallos (2026-12-23).
- **Sin ejecutar:** las pruebas instrumentadas, que solo se compilan. `Media3SkipEngine`, `SonusPlayer`, `PersistingPlayer` y `PlaybackService` no tienen pruebas unitarias: dependen de Android y de Media3.
- **Por probar en un dispositivo, en este orden:** 
  1. HyperOS: una llamada real, atendida y rechazada, y otra de más de 2 minutos con la pantalla apagada.
  2. Desconectar unos auriculares durante la espera, y "Reproducir" desde ellos en una llamada.
  3. Indicaciones de navegación: que se note la bajada de volumen.
  4. El aviso con el lector de pantalla.

## Cambios en comportamiento existente

- Una llamada ya no deja siempre la pista en pausa (US-014, Escenario 6): continúa sola si dura 2 minutos o menos.
- "Reproducir" durante la espera intenta recuperar el audio (US-026, RN-05).
- La notificación no aparece hasta que una pista va a sonar. Al reemplazar una sesión detenida, se ve cuando la nueva pista está lista, no antes.
- "Siguiente" o "Anterior" durante la espera muestran "Preparando…" un instante.
- Un archivo dañado durante la espera pasa a la siguiente pista, en pausa.
- Limitación aceptada: con la pista en pausa, si se pulsa "Siguiente" y la interrupción llega en los 0,3 s siguientes, Sonus pide el audio igualmente.
- Aviso para otras historias: todo cambio de pista interno debe pasar por `SkipEngine`, que no pide el audio durante la espera.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `MiniPlayerScaffold.kt`, `SonusNavHost.kt` | Aviso sobre la barra inferior, compartido con la reproducción completa |
| ~ | `app (pruebas)`: `MiniPlayerScaffoldTest.kt` | Nuevo argumento |
| + | `core/domain (main)`: `ObserveRejectedOrdersUseCase.kt` | Observar las órdenes rechazadas |
| ~ | `core/domain (main)`: `PlaybackStatus.kt`, `SkipControls.kt`, `ToggleAction.kt`, `PlaybackController.kt` | Estado de espera, sus controles y el aviso de rechazo |
| + | `core/domain (pruebas)`: `ObserveRejectedOrdersUseCaseTest.kt` | Sus pruebas |
| ~ | `core/domain (pruebas)`: `FakePlaybackController.kt`, `PlaybackToggleTest.kt`, `SkipControlsTest.kt` | Estado de espera en los controles |
| + | `feature/player (main)`: `RejectedOrderNotice.kt` | Muestra el aviso de orden rechazada |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `PlayerViewModel.kt`, `SeekBarUiState.kt`, `SessionAvailability.kt`, `StopControl.kt`, `strings.xml` | Texto del estado, barra de progreso y controles en espera, y aviso |
| ~ | `feature/player (pruebas)`: `MiniPlayerUiStateTest.kt`, `PlayerViewModelTest.kt`, `SeekBarUiStateTest.kt`, `StopControlTest.kt` | Estado de espera y aviso |
| + | `service/playback (main)`: `InterruptionCoordinator.kt`, `RejectedOrderBus.kt` | Límite de la espera, guardado al callar y aviso de rechazo |
| ~ | `service/playback (main)`: `Media3SkipEngine.kt`, `NowPlayingPublisher.kt`, `PersistingPlayer.kt`, `PlaybackCoordinators.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `SessionClosure.kt`, `SkipBurst.kt`, `SkipEngine.kt`, `SonusPlayer.kt`, `TrackSkipCoordinator.kt`, `TransportControls.kt` | Órdenes durante la espera, rechazo, notificación y estado publicado |
| + | `service/playback (pruebas)`: `InterruptionCoordinatorTest.kt`, `TrackSkipCoordinatorInterruptionTest.kt` | Límite, guardado, órdenes, rechazos y cambios de pista |
| ~ | `service/playback (pruebas)`: `FakeSkipEngine.kt`, `NotificationPolicyTest.kt`, `NowPlayingPublisherTest.kt`, `PlayerUnderTest.kt`, `TrackStopCoordinatorTest.kt`, `TransportControlsTest.kt` | Motor simulado con interrupciones y rechazos; estados y notificación |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/domain/definition/system_definition_document.md` | Contrato, estados, componentes, definición del sistema y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Un flujo se comprobaba con `toList()` en lugar de Turbine | `PlayerViewModelTest.kt` | Corregido |
| Dudoso: el rechazo llega como `Flow<Unit>`, no como `DomainError` | `PlaybackController.kt` | Sin cambios: es un aviso efímero posterior a la orden |
| Dudoso: `toList()` y lectura directa del estado, sin Turbine | `ObserveRejectedOrdersUseCaseTest.kt`, `NowPlayingPublisherTest.kt` | Sin cambios: hay precedentes |
| Dudoso: los dobles simulan cómo concede Android el audio | `FakeSkipEngine.kt`, `PlayerUnderTest.kt` | Sin cambios: reproducen el contrato del motor |
| Dudosos menores: órdenes sin *builder*, nombre de una prueba, orden de una propiedad, orden de imports y pruebas sin `// Arrange` | Varios | Sin cambios: hay precedentes |

**Revisar primero:** `TrackSkipCoordinator.kt` y `SonusPlayer.EngineListener`, que deciden cuándo se pide el audio; después, `InterruptionCoordinator.kt`.
