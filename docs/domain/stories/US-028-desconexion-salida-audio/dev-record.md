# Dev Agent Record — Historia #028: Corte de seguridad ante desconexión de la salida de audio

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** al desconectarse la salida de audio, Sonus se pausa, suelta el audio de Android y guarda la sesión en pausa. Si una pista se preparaba, queda en pausa donde iba a empezar. Nada vuelve a sonar sin una orden. Media3 ya pausaba; lo demás es nuevo.
- **Cobertura de QA:** 13/17 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-02 | Media | Pantalla, notificación y 500 ms: requiere un dispositivo |
  | QA-13 | Baja | Depende de Android y de dos salidas reales |
  | QA-14 | Media | Requiere la orden de un coche o de unos auriculares. No cambia el camino de US-026 |
  | QA-17 | Media | Por revisión: no cambian el manifiesto ni la base de datos |

- **Cobertura parcial:** las pruebas simulan el aviso en los coordinadores.

  | Caso | Prioridad | Qué falta |
  |---|---|---|
  | QA-01, QA-03 | Alta | Que no se oiga por el altavoz, y volver a conectar |
  | QA-04 | Alta | (a) y (b): "Reproducir" después del corte |
  | QA-05 | Alta | (a): solo se prueba la cuenta de desconexiones, no su uso en `SonusPlayer` |
  | QA-07 | Alta | Que Media3 comunique la segunda desconexión: se dedujo de su código |
  | QA-08 | Media | Que el volumen vuelva a su nivel normal: se dedujo del código de Media3 |
  | QA-11 | Alta | El cierre forzado |
  | QA-15 | Media | La lista de Android: solo se prueba que se pide soltar el audio |
  | QA-16 | Media | Descartar la notificación y quitar Sonus de recientes |
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 780 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** ninguna desconexión real, ni en el emulador, que no permite simularla. Las pruebas instrumentadas solo se compilan. `Media3SkipEngine`, `SonusPlayer` y `PlaybackService` no tienen pruebas unitarias.
- **Por probar en un dispositivo, en este orden:** 
  1. Quitar unos auriculares con cable y apagar unos Bluetooth con una pista sonando; reconectar y pulsar "Reproducir" (QA-01 a QA-04).
  2. Con la pista ya en pausa por una desconexión, pulsar "Siguiente" y desconectar otra vez antes de que suene (QA-07).
  3. Leer `adb shell dumpsys audio` después del corte (QA-15).
  4. Desconectar durante una llamada o con el volumen reducido (QA-08, QA-09).
  5. Desconectar justo después de pedir un álbum, y forzar el cierre después de un corte (QA-05, QA-11).

## Cambios en comportamiento existente

- "Siguiente" o "Anterior" después de pausar en plena ráfaga ahora suenan, como pide US-015 (RN-03). Antes, el destino quedaba en pausa.
- La notificación de una sesión nueva ya no aparece si se pausa antes de que la primera pista esté lista.
- Limitación aceptada: si la desconexión llega antes de que el servicio reciba la orden de reproducir un álbum, este suena por el altavoz.
- Al pausar el Oyente, Sonus sigue ocupando el audio de Android; solo lo suelta en la desconexión.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `service/playback (main)`: `OutputLossCoordinator.kt` | Reglas de la desconexión |
| ~ | `service/playback (main)`: `Media3SkipEngine.kt`, `PlaybackCoordinators.kt`, `PlaybackService.kt`, `SkipBurst.kt`, `SkipEngine.kt`, `SonusPlayer.kt`, `TrackSkipCoordinator.kt` | Soltar el audio, orden posterior en una ráfaga, carga en pausa y notificación. `PlaybackService` solo conecta el coordinador y extrae la creación del motor |
| + | `service/playback (pruebas)`: `OutputLossCoordinatorTest.kt` | Sus pruebas |
| ~ | `service/playback (pruebas)`: `FakeSkipEngine.kt`, `NotificationPolicyTest.kt`, `PlayerUnderTest.kt`, `TrackSkipCoordinatorTest.kt` | Desconexión simulada, orden posterior a una pausa y notificación |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/coding-standards.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md`, `docs/domain/definition/requirements_specification.md`, `docs/domain/definition/system_definition_document.md` | Contrato, estados, componentes y requisito |
| ~ | Herramientas: `aprendizajes.md`, `verificar.py` | A-015 ampliado, A-027 y A-028; reconoce el fallo de lint con archivos de Hilt |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| detekt: dos funciones de 60 líneas y una condición de cuatro partes | `PlaybackService.kt`, `PlayerUnderTest.kt`, `TrackSkipCoordinator.kt` | Corregido |
| El revisor no encontró incumplimientos claros | — | — |
| Dudoso: pruebas que reúnen varios escenarios o momentos | `OutputLossCoordinatorTest.kt`, `NotificationPolicyTest.kt` | Sin cambios: hay precedentes |
| Dudoso: la raíz del paquete no es la que dice el estándar | Todo el módulo | Sin cambios: el desfase es del documento |

**Revisar primero:** `SonusPlayer.kt` (`prepareAndPlayCurrentSession` y `onPlayWhenReadyChanged`) y `Media3SkipEngine.releaseAudio`, que no tienen pruebas; después, `SkipBurst.add`, que cambia un comportamiento existente.
