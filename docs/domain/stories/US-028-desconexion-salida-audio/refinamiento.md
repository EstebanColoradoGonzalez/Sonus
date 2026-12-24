# Refinamiento Técnico — Historia #028: Corte de seguridad ante desconexión de la salida de audio

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-027, `service/playback/…/InterruptionCoordinator.kt`: guarda la sesión cuando el sistema calla la pista. US-015, `TrackSkipCoordinator.kt` y `SkipBurst.kt`: ráfagas y su destino en pausa.

No cambia el esquema de Room, no hay pantallas ni textos nuevos, ni se agregan dependencias o permisos.

## Hallazgos previos

Salen de leer el código de Sonus y el código compilado de Media3 1.4.1. No se ha ejecutado nada todavía.

- **Pausar no suelta el audio, tampoco cuando pausa el Oyente.** Con Sonus en pausa, `setPlayWhenReady(false)` conserva el foco; Media3 solo lo abandona al detener, al liberar el motor, con una pérdida definitiva o si se desactiva su gestión del foco. `historia.md` (RN-07 y "Avisos para el desarrollo") supone lo contrario. Ver la interpretación 1.
- **El motivo de la desconexión no se repite.** Media3 no avisa de una segunda desconexión si la pausa anterior tenía ese mismo motivo. Al soltar el audio, el motivo cambia y la siguiente vuelve a comunicarse (QA-07).
- **"Siguiente" después de una pausa en plena ráfaga no suena:** la ráfaga conserva la decisión de quedar en pausa. Contradice RN-05 y también US-015, RN-03 ("Siempre suena").
- **La notificación se da por visible al pedir que suene la primera pista,** no cuando está lista. Si la desconexión llega en medio, aparecería en pausa (RN-08).

## Decisiones de diseño

1. **Media3 sigue recibiendo el aviso y pausando.** No se crea un receptor propio.
2. **`OutputLossCoordinator`, nuevo, decide lo que sigue:** suelta el audio siempre, y guarda la sesión solo si una pista sonaba, se preparaba o esperaba (Escenario 8). En una ráfaga, deja su destino en pausa, y la ráfaga lo guarda al resolverse.
3. **Soltar el audio es una operación nueva del motor,** `SkipEngine.releaseAudio`. Desactiva y vuelve a activar la gestión del foco de Media3 con los mismos atributos: no toca la pista, la posición ni la salida, y devuelve el volumen a su nivel normal (Escenario 6).
4. **Desconexión mientras se lee la cola:** el coordinador cuenta las desconexiones. `prepareAndPlayCurrentSession` compara la cuenta al empezar y al terminar; si cambió, carga la pista en pausa y la guarda, sin el aviso de orden rechazada de US-027 (RN-09).
5. **Una orden de salto durante una ráfaga vuelve a pedir que suene su destino,** sea cual sea la causa de la pausa (RN-05, QA-06 g).
6. **La notificación solo se da por visible cuando la pista está lista y va a sonar** (RN-08, QA-05 d).

## Interpretaciones confirmadas

El usuario aprobó las tres propuestas el 2026-12-23.

1. **Soltar el audio (RN-07, QA-15):** hoy Sonus conserva el audio cuando pausa el Oyente, así que "igual que cuando pausa el Oyente" no se puede cumplir como está escrito. Propuesta: soltarlo solo en la desconexión, sin cambiar la pausa del Oyente, y corregir ese texto en `historia.md` y `qa.md`. La alternativa es soltarlo también en la pausa del Oyente: es un cambio pequeño, pero altera US-014.
2. **"Siguiente" o "Anterior" tras pausar en plena ráfaga:** por la decisión 5, también sonará si quien pausó fue el Oyente. Es lo que pide US-015, pero cambia lo que hace hoy.
3. **Desconexión antes de que el servicio reciba la orden:** entre tocar "Reproducir" en un álbum y que el servicio empiece a leer la cola, esta se guarda en la base de datos. Una desconexión en ese instante pausa lo que sonaba, pero el álbum nuevo suena por el altavoz. Propuesta: aceptarlo como limitación.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| Aviso y pausa de Media3 | Se reutiliza | Ya pausa al recibir el aviso |
| `InterruptionCoordinator.onInterrupted` y `savePaused` | Se reutilizan | Guardan la sesión y el punto de escucha, con las reglas de US-024 |
| `TrackSkipCoordinator.onPlayRequestChanged` | Se reutiliza y se corrige | Destino en pausa; notificación (decisión 6) |
| `SkipBurst.add` | Se corrige | Orden posterior a la desconexión (decisión 5) |
| `SkipEngine`, `Media3SkipEngine` | Se amplían | `releaseAudio` |
| `SonusPlayer`, `PlaybackCoordinators`, `PlaybackService` | Se amplían | Conectar el coordinador nuevo |
| `OutputLossCoordinator` | Se crea | Reglas de la desconexión, comprobables sin Android |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijo `Coordinator` | §2.3 | T1 |
| Sin estado global mutable; el estado de reproducción vive en el servicio | §4.2 | T1 |
| 3A, *fakes* sin reglas y tiempo virtual | §5 | T4, T5 |

## Tareas

**Motor (`:service:playback`)**

- [x] T1: reglas de la desconexión y soltar el audio — `OutputLossCoordinator.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt`, `PlaybackCoordinators.kt`, `PlaybackService.kt`
- [x] T2: avisar al coordinador y cargar en pausa si hubo una desconexión al leer la cola — `SonusPlayer.kt`
- [x] T3: orden posterior en una ráfaga y notificación — `SkipBurst.kt`, `TrackSkipCoordinator.kt`

**Pruebas**

- [x] T4: desconexión al sonar, preparar, esperar y sin nada sonando — `OutputLossCoordinatorTest.kt`, con `FakeSkipEngine` y `PlayerUnderTest` ampliados (cubre: QA-01, QA-03, QA-04, QA-05, QA-08, QA-09, QA-10, QA-11, QA-12, QA-15)
- [x] T5: ráfagas, desconexiones seguidas y notificación — `OutputLossCoordinatorTest.kt`, `TrackSkipCoordinatorTest.kt`, `NotificationPolicyTest.kt` (cubre: QA-05, QA-06, QA-07, QA-16)

**Documentos**

- [x] T6: las diferencias que enumera `historia.md`, los componentes nuevos y el texto de RN-07 y QA-15 según la interpretación 1 — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `system_definition_document.md`, `requirements_specification.md`, `coding-standards.md`, `historia.md`, `qa.md`

## Lo que no se puede automatizar

Las pruebas simulan el aviso en los coordinadores. Que Android lo envíe y que Media3 lo entregue exige un dispositivo real: el emulador instalado no permite simularlo, porque su imagen no da acceso de administrador.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-03, QA-04 | Alta | La regla tiene prueba; que no se oiga por el altavoz requiere auriculares reales |
| QA-02 | Media | Pantalla, notificación y 500 ms, en un dispositivo |
| QA-05 (a) | Alta | La cuenta de desconexiones tiene prueba; su uso está en `SonusPlayer`, que depende de Media3 |
| QA-07 | Alta | La regla tiene prueba; que Media3 comunique la segunda desconexión se dedujo de su código |
| QA-11 | Alta | El guardado tiene prueba; el cierre forzado, en un dispositivo |
| QA-13 | Baja | Depende de Android y de dos salidas reales |
| QA-14 | Media | Orden de un coche o de unos auriculares; no cambia nada de US-026 |
| QA-15 | Media | Se prueba que se pide soltar el audio; la lista de Android se lee en un dispositivo |
| QA-16 | Media | Descartar la notificación y quitar de recientes dependen de Android |
| QA-17 | Media | Se cubre por revisión: no cambian el manifiesto ni la base de datos |

`Media3SkipEngine`, `SonusPlayer` y `PlaybackService` no tienen pruebas unitarias, porque dependen de Android y de Media3.
