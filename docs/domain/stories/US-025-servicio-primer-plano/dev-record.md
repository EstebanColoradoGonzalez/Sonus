# Dev Agent Record — Historia #025: Supervivencia mediante servicio en primer plano y notificación persistente

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** el audio continúa con la pantalla apagada o en otra aplicación, con una notificación que muestra la pista de la biblioteca y sus controles. Tocarla abre la reproducción completa. Si Android cierra Sonus, no quedan controles que no funcionen ni pantallas de una sesión que ya no existe.
- **Punto de partida (T1):** antes no había notificación ni primer plano, porque Media3 solo los gestiona para las sesiones registradas con `addSession`. Además, unos 30 s después de reproducir **cualquier** pista, Android 15 mostraba "Sonus no responde": se le prometía un primer plano que no llegaba. Ya no ocurre.
- **Cobertura de QA:** 14/21 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-01, QA-02, QA-09, QA-13 | Alta | Dependen de Android. Recorridos en el emulador; QA-01, acortado |
  | QA-17, QA-18 | Media | Dependen de Android. Recorridos en el emulador |
  | QA-19 | Media | Cubierto por revisión: no hay tablas ni columnas nuevas |

- **Cobertura parcial:** recorrido en el emulador con Android 15 (API 35), mediante `adb`. Lo comprobado salió como se esperaba. De estos casos faltó una parte:

  | Caso | Comprobado | Falta |
  |---|---|---|
  | QA-01 | 40 s con la pantalla apagada y otros 48 s en reposo profundo (Doze), con cambio de pista | Los 30 minutos y la repetición de la cola |
  | QA-03 | Mismo título y artista que la pantalla, e icono | Reproducir una pista cuyo título cambió en el archivo y aún no se ha escaneado |
  | QA-05 | La notificación cambia con la pista; el color de la carátula aparece | Los 500 ms y los fotogramas |
  | QA-08 | Toque con el resumen en pantalla; al cerrarlo no se abre el reproductor | Toque con el progreso y con el error |
  | QA-10 | Desde la biblioteca, la reproducción completa y "Cola". Android 15 oculta la notificación al morir el proceso, así que el botón se simuló con la misma orden | Pulsar y tocar una notificación que siga visible, en otras versiones |
  | QA-13 | 12 s con la pantalla apagada y después Ajustes | Los 10 minutos |
  | QA-14 | Sonando, en pausa, detenida y con la cola terminada; sin bloqueo de wifi al sonar ni en pausa | Llamada entrante y quitar la única pista |
  | QA-15 | Todas las filas, salvo la última | Quitar la única pista de la cola |
  | QA-17 | 42 s tras forzar el cierre, y tras reiniciar | Los 2 minutos |
  | QA-18 | Un solo canal, "Reproducción", sin sonido, al actualizar desde la versión anterior | Una instalación nueva |
  | QA-20 | Pista dañada en medio, en Doze | Aleatorio y podcast con punto |
  | QA-21 | Suena P5 | Los fotogramas intermedios; que no se publican lo cubre `NowPlayingPublisherTest` |
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 707 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las pruebas instrumentadas, que solo se compilaron. `PlaybackService`, `ForegroundPromise`, `LibraryMetadataPlayer` y `PlaybackNotificationManager` no tienen pruebas propias. Nada se probó en un teléfono, en HyperOS ni en un Android distinto del 15.
- **Por probar en un dispositivo, en este orden:** 
  1. Los 30 minutos con la pantalla apagada, con el ahorro de batería de HyperOS activo.
  2. Pausar, dejar que el sistema cierre Sonus y, si la notificación sigue visible, pulsar sus botones y tocarla.
  3. Una llamada entrante con una pista sonando.
  4. "Siguiente" con la notificación desplegada: la carátula y el tiempo que tarda en cambiar.
  5. Las demás partes que faltan en la tabla anterior.

## Cambios en comportamiento existente

- Al pasar de una pista a otra, la pantalla y la notificación mantienen la anterior hasta que la siguiente puede sonar.
- Si ninguna pista de la cola se puede reproducir, el motor queda sin preparar y no se reintenta la última.
- Cerrar el resultado de un escaneo lo descarta del todo; antes reaparecía al recrear la pantalla (US-009).
- Quitar Sonus de recientes en pausa, detenido o con la cola terminada cierra la sesión.
- Limitación: quitar Sonus de recientes durante la primera carga de una cola, antes de que exista la sesión, cancela la reproducción. En un emulador lento esa carga duró hasta 5 s.

**Para US-030 (restaurar la sesión):** hoy, si Android cierra Sonus en pausa, la sesión se pierde y se abre la biblioteca. `SonusAppViewModel.hasLostSession` es el punto que habrá que cambiar.

**Herramientas del proyecto:** `verificar.py` ahora se detiene solo a los 6 minutos (`rapido`) o 10 (`completo`), y corta a los 60 s cualquier prueba que no termine, con su nombre. Una prueba nueva de esta historia no terminaba y lo dejó más de 40 minutos en espera.

**Documentación de arquitectura:** los tres documentos recogen las diferencias. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `app (main)`: `PlayerRequestOutcome.kt` | Destino de un toque en la notificación |
| ~ | `app (main)`: `AndroidManifest.xml`, `MainActivity.kt`, `SonusApplication.kt`, `PlaybackModule.kt`, `SonusAppViewModel.kt`, `SonusNavHost.kt`, `SonusRoute.kt` | Permiso `WAKE_LOCK`, acción para abrir el reproductor y salida de las pantallas sin sesión |
| + | `app (pruebas)`: `PlayerRequestOutcomeTest.kt` | Pruebas de los destinos |
| ~ | `app (pruebas)`: `build.gradle.kts`, `AutarkyManifestTest.kt`, `SonusAppViewModelTest.kt` | Turbine, permiso declarado y toques atendidos una sola vez |
| + | `core/domain (main)`: `DismissScanResultUseCase.kt` | Descartar el resultado de un escaneo |
| + | `core/domain (pruebas)`: `DismissScanResultUseCaseTest.kt` | Pruebas del caso de uso |
| ~ | `feature/library (main)`: `ScanProgressViewModel.kt` | Lo invoca al cerrar el aviso |
| ~ | `feature/library (pruebas)`: `ScanProgressViewModelTest.kt` | Su prueba |
| + | `service/playback (main)`: `ForegroundPromise.kt`, `LibraryMetadataPlayer.kt`, `NotificationPolicy.kt`, `PlaybackNotificationManager.kt`, `PlaybackOrders.kt`, `PlayerIntentProvider.kt`, `SessionTrack.kt`, `ic_notification.xml`, `strings.xml` | Notificación, política de cuándo cambia, datos de la biblioteca, promesa de primer plano y órdenes separadas del servicio |
| ~ | `service/playback (main)`: `Media3SkipEngine.kt`, `NowPlayingPublisher.kt`, `PlaybackService.kt`, `QueueProgress.kt`, `ServicePlaybackController.kt`, `SkipEngine.kt`, `TrackSkipCoordinator.kt` | Sesión registrada, procesador activo solo al sonar, recientes, pista mostrada entre dos y cola sin nada que reproducir |
| + | `service/playback (pruebas)`: `NotificationPolicyTest.kt`, `NowPlayingPublisherTest.kt`, `SessionTrackTest.kt` | Pruebas de la política, de los textos y de la transición entre pistas |
| ~ | `service/playback (pruebas)`: `FakeSkipEngine.kt`, `PlayerUnderTest.kt`, `TrackSkipCoordinatorTest.kt` | Motor simulado, y cola sin pistas reproducibles |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Decisiones de la historia y avance |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Una prueba no terminaba nunca: el reloj de posición corría en el ámbito principal de `runTest` | `NowPlayingPublisherTest.kt` | Corregido (A-019) |
| `PlaybackService` llegó a 16 funciones | `PlaybackService.kt` | Separado en `PlaybackOrders` y `ForegroundPromise` |
| Uso de una API de Media3 sin `@OptIn`, detectado por lint | `PlaybackService.kt` | Corregido |
| Comentario en español (§2.1) | `AndroidManifest.xml` | Corregido |
| `Flow` probado sin Turbine (§5.1) | `SonusAppViewModelTest.kt` | Corregido |
| `if … else` sin llaves (§3.1) | `ForegroundPromise.kt`, `NowPlayingPublisherTest.kt` | Corregido |
| Orden de un `import` (§3.3) | `NowPlayingPublisherTest.kt` | No se aplica: es el orden que impone ktlint |
| Dudosos: lectura de `StateFlow.value` y objetos sin *builder* en pruebas, y sufijos de clases | Varios | No se aplican: siguen lo que ya hace el módulo |

**Revisar primero:** `PlaybackService.onStartCommand` y `onTaskRemoved`, `ForegroundPromise` y `NotificationPolicy`: deciden cuándo el servicio vive y cuándo está en primer plano, y no tienen pruebas de integración, salvo el recorrido en el emulador.
