# Dev Agent Record — Historia #026: Comandos de transporte desde notificación y pantalla de bloqueo

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** la notificación y la pantalla de bloqueo muestran aleatorio, anterior, reproducir o pausar, siguiente y repetición, con la barra de posición. Cada botón aparece solo si tiene efecto, con las mismas reglas que la reproducción completa. Los auriculares y las aplicaciones externas usan la misma sesión, que rechaza lo no permitido (velocidad, avance rápido, elegir pista, cargar otro contenido). Ninguna otra aplicación puede enviar órdenes directas al servicio.
- **Cobertura de QA:** 12/22 con pruebas automatizadas de las reglas (QA-01, QA-04 a QA-10, QA-13, QA-17, QA-20 y QA-21). Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-02, QA-03 | Alta | Las reglas tienen pruebas de US-015 y US-024. Recorridos en el emulador desde la notificación |
  | QA-11, QA-14, QA-15 | Alta | Dependen de Android. Recorridos en el emulador con teclas simuladas y una aplicación de control |
  | QA-16 | Alta | Lo dibuja Android. Recorrido en el emulador, solo en Android 15 |
  | QA-12, QA-18 | Media | Dependen de Android. Recorridos en el emulador |
  | QA-19 | Media | Cubierto por revisión y leyendo la base tras el recorrido: solo cambian la cola y la sesión |
  | QA-22 | Media | Simulado en Android 15 con la misma orden: se retira la notificación, sin sonido ni errores en 30 s |

- **No se cumple en Android 13 o posterior:** QA-21. Dos toques muy rápidos en el botón central dejan la pista en pausa si sonaba, o sonando si estaba en pausa, porque Android envía dos veces la misma orden. Es la limitación aceptada al aprobar el plan.
- **Cobertura parcial en el emulador (Android 15):**

  | Caso | Probado | Falta |
  |---|---|---|
  | QA-01 | Pausar y reproducir con PIN, tras 5 s, sin desbloquear | Los 500 ms |
  | QA-03 | Vuelve al punto guardado, 1:43. Se marcaron dos pistas como podcast en la base de prueba | Un episodio largo |
  | QA-04 | Sonando y en pausa. Con la cola terminada o preparando no se ofrece mover | Un archivo que no permite buscar |
  | QA-08 | Los modos en los dos sentidos | Los 500 ms y la barra inferior |
  | QA-11 | Uno, dos y tres toques, sonando y en pausa | Unos auriculares reales |
  | QA-16 | Notificación desplegada y pantalla de bloqueo; etiquetas de los modos leídas del árbol de accesibilidad | La contraída y el lector de pantalla |
  | QA-20 | Rechazadas encolar, quitar, reproducir, saltar y detener. Encolar desde Sonus funciona | Mover una pista |

- **Verificación:** `verificar.py completo` en verde: 723 pruebas unitarias, 0 fallos (2026-12-23).
- **Sin ejecutar:** las pruebas instrumentadas, que solo se compilan. `TransportControlsPlayer`, `MediaSessionCallback`, `PlaybackNotificationProvider` y `PlaybackService` no tienen pruebas unitarias: dependen de Android y de Media3.
- **Por probar en un dispositivo, en este orden:**
  1. HyperOS: qué botones deja ver y si funcionan con la pantalla bloqueada.
  2. Auriculares Bluetooth reales: uno, dos y tres toques, y con la sesión detenida.
  3. Android 12 o anterior: orden de los botones, notificación contraída, dos toques rápidos y QA-22.

## Cambios en comportamiento existente

- `PlaybackService` ya no es público (`exported="false"`). Los controles del sistema no lo necesitan.
- Mientras se prepara una pista, o el sistema silencia el audio un momento, la notificación ofrece "Pausar". Pulsarlo dos veces mientras se prepara no reanuda.
- Con la cola terminada y sin nada que siga, "Siguiente" desaparece de la notificación. Antes estaba siempre.
- Aviso para historias que añadan controles externos: cada orden nueva debe permitirse en `TransportControlsPlayer`.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (pruebas)`: `AutarkyManifestTest.kt` | Comprueba que el servicio no es público |
| + | `core/domain (main)`: `SkipControls.kt` | Regla de "Siguiente" y "Anterior", movida desde `feature/player` |
| + | `core/domain (pruebas)`: `SkipControlsTest.kt` | Sus pruebas, movidas |
| - | `feature/player (main)`: `SkipControls.kt` | Movido al dominio |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `MiniPlayerUiState.kt` | Importan la regla desde el dominio |
| - | `feature/player (pruebas)`: `SkipControlsTest.kt` | Movido al dominio |
| + | `service/playback (main)`: `MediaSessionCallback.kt`, `ModeButtons.kt`, `PlaybackNotificationProvider.kt`, `TransportControls.kt`, `TransportControlsPlayer.kt`, `ic_repeat_all.xml`, `ic_repeat_off.xml`, `ic_repeat_one.xml`, `ic_shuffle_off.xml`, `ic_shuffle_on.xml` | Controles de cada estado, órdenes permitidas, botones de modo, orden de los botones e iconos |
| - | `service/playback (main)`: `SkipCommandsPlayer.kt` | Lo reemplaza `TransportControlsPlayer` |
| ~ | `service/playback (main)`: `AndroidManifest.xml`, `ForegroundPromise.kt`, `NowPlayingPublisher.kt`, `PlaybackNotificationManager.kt`, `PlaybackService.kt`, `strings.xml` | Conexión con la sesión, actualización de la notificación, servicio no público y textos |
| + | `service/playback (pruebas)`: `ModeButtonsTest.kt`, `TransportControlsTest.kt` | Controles por estado; iconos y textos de los modos |
| ~ | `service/playback (pruebas)`: `NowPlayingPublisherTest.kt` | Controles en vivo, antes de publicarse el estado |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/interfaces_contract.md` | Sesión, órdenes permitidas y componentes nuevos |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Una variable local ocultaba a la propiedad del mismo nombre | `NowPlayingPublisher.kt` | Corregido |
| Dudoso: cuatro pruebas sin `// Arrange`, porque no preparan nada | `TransportControlsTest.kt` | Sin cambios: hay precedentes |
| Dudoso: una lectura previa dentro de `// Arrange` | `NowPlayingPublisherTest.kt` | Sin cambios: es el estado inicial |
| Dudoso: `if … else` de una línea, como expresión, sin llaves | `MediaSessionCallback.kt`, `ModeButtons.kt` | Sin cambios: hay precedentes |

**Revisar primero:** `TransportControlsPlayer.kt`, que decide lo que cualquier aplicación puede ordenar y no tiene pruebas unitarias; después, `onStartCommand` en `PlaybackService.kt` y `exported="false"` en el manifiesto.
