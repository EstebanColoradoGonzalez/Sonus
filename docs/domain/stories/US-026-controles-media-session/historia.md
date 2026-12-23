# Historia de Usuario

**Como** El Oyente,
**Quiero** manejar la reproducción desde la notificación, la pantalla de bloqueo y los auriculares,
**Para** controlar lo que escucho sin abrir Sonus ni desbloquear el dispositivo.

## Descripción

La notificación de Sonus ya ofrece anterior, reproducir o pausar, siguiente y la barra de progreso (US-025). Esta historia añade los botones "Aleatorio" y "Repetición", hace que los controles reflejen siempre lo que se puede hacer, asegura el mismo resultado que en la pantalla de reproducción completa y limita lo que otras aplicaciones y dispositivos pueden ordenar a Sonus.

**Limitación conocida:** Android dibuja estos controles. Según la versión y el fabricante, puede mostrar menos botones, cambiarlos de orden u ocultar el contenido con la pantalla bloqueada.

---

## Criterios de Aceptación

### Escenario 1: Reproducir y pausar

- **Dado** que hay una pista sonando o en pausa, con la aplicación en segundo plano o la pantalla bloqueada
- **Cuando** el Oyente pulsa "Pausar" o "Reproducir" en la notificación o en la pantalla de bloqueo
- **Entonces** el audio se pausa, o continúa desde la misma posición, salvo que estuviera en su final exacto (US-016), sin abrir Sonus ni desbloquear el dispositivo, y el botón cambia en menos de 500 ms

### Escenario 2: Cambiar de pista

- **Dado** que hay una sesión en reproducción o en pausa
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior" en la notificación o en la pantalla de bloqueo, una o varias veces seguidas
- **Entonces** suena la misma pista, y desde el mismo punto, que con los botones de la pantalla de reproducción completa (US-015, US-018, US-019)

### Escenario 3: Mover la barra

- **Dado** que la pista actual está sonando o en pausa y permite buscar
- **Cuando** el Oyente mueve la barra de la notificación o de la pantalla de bloqueo
- **Entonces** la pista queda en ese punto, sin cambiar entre reproducción y pausa, salvo al llevarla al final (US-016)

### Escenario 4: Cambiar el aleatorio

- **Dado** que la notificación está visible
- **Cuando** el Oyente pulsa "Aleatorio" en ella o en la pantalla de bloqueo
- **Entonces** el modo se activa o se desactiva con las reglas de US-019, sin interrumpir el audio, y el icono muestra el modo nuevo en menos de 500 ms

### Escenario 5: Cambiar la repetición

- **Dado** que la notificación está visible
- **Cuando** el Oyente pulsa "Repetición" en ella o en la pantalla de bloqueo
- **Entonces** el modo avanza de desactivada a toda la cola, a una pista y a desactivada, sin interrumpir el audio, y el icono muestra el modo nuevo en menos de 500 ms

### Escenario 6: Mismo estado en todas partes

- **Dado** que la notificación está visible
- **Cuando** el estado de la reproducción, el aleatorio o la repetición cambian desde cualquier lugar
- **Entonces** la notificación, la pantalla de bloqueo, la barra inferior y la pantalla de reproducción completa muestran el mismo estado en menos de 500 ms, cada una con los controles que tiene

### Escenario 7: Cola terminada

- **Dado** que la cola terminó y la notificación sigue visible
- **Cuando** el Oyente la mira
- **Entonces** no ofrece "Reproducir"; ofrece "Anterior", "Aleatorio" y "Repetición", y "Siguiente" solo si la pantalla de reproducción completa lo tiene habilitado (RN-03)

### Escenario 8: Auriculares con un botón

- **Dado** que hay una pista sonando o en pausa, y unos auriculares que envían cada toque sin interpretarlo
- **Cuando** el Oyente pulsa el botón
- **Entonces** un toque alterna entre reproducir y pausar, y dos toques seguidos pasan a la pista siguiente

### Escenario 9: Auriculares con la sesión detenida

- **Dado** que el Oyente detuvo la sesión y Sonus sigue abierta, sin notificación (US-017)
- **Cuando** pulsa "Reproducir", "Siguiente" o "Anterior" en los auriculares y Android entrega la orden a Sonus
- **Entonces** la sesión se retoma con las reglas de US-017, y la notificación reaparece cuando una pista va a sonar

### Escenario 10: Orden sin efecto

- **Dado** que no hay sesión, o que la cola terminó
- **Cuando** llega una orden que no se puede cumplir, como "Reproducir" desde unos auriculares, o "Aleatorio" y "Repetición" en una notificación que sigue visible después de que Android cerrara Sonus
- **Entonces** no suena nada, no cambian la pista, la posición ni la sesión guardada, y no aparece ningún error. Sin sesión, además, la notificación se retira (US-025)

### Escenario 11: Otras aplicaciones y dispositivos

- **Dado** que hay una sesión y otra aplicación o dispositivo, como un reloj, un coche o un asistente, está conectado a Sonus
- **Cuando** envía una orden
- **Entonces** Sonus la cumple si está permitida (RN-05), con el mismo resultado que desde su pantalla; si no, la ignora, sin cambiar la cola, el audio ni la sesión guardada

---

## Reglas de Negocio

- **RN-01 [Mismas reglas en todas partes]:** Una orden da el mismo resultado desde cualquier lugar, incluidos el guardado de la sesión y el punto de escucha de los podcasts. Esta historia no cambia las reglas de US-014 a US-019.
- **RN-02 [Botones]:** Los controles del sistema ofrecen "Aleatorio", "Anterior", "Reproducir" o "Pausar", "Siguiente" y "Repetición". "Detener" no tiene botón: equivale a descartar la notificación (US-025). Si no caben todos, "Anterior", "Reproducir" o "Pausar" y "Siguiente" tienen prioridad.
- **RN-03 [Qué se ofrece en cada estado]:** Los controles siguen a la pantalla de reproducción completa:

  | Estado | Anterior | Reproducir o pausar | Siguiente | Aleatorio y Repetición | Barra |
  |---|---|---|---|---|---|
  | Sonando | Sí | Pausar | Sí | Sí | Se puede mover, si la pista lo permite |
  | Preparando una pista | Sí | Pausar | Sí | Sí | No tiene efecto |
  | En pausa | Sí | Reproducir | Sí | Sí | Se puede mover, si la pista lo permite |
  | Cola terminada, con "Toda la cola" o si puede continuar tras encolar o mover una pista (US-020, US-022) | Sí | No | Sí | Sí | No tiene efecto |
  | Cola terminada, en los demás casos | Sí | No | No | Sí | No tiene efecto |
  | Error transitorio, al saltar una pista | Sí | No | Sí | Sí | No tiene efecto |
  | Detenida o sin sesión | No hay notificación, salvo si Android cerró Sonus (Escenario 10) | | | | |

  "No" significa que el botón no aparece, o que Android lo muestra deshabilitado. Si Android deja mover la barra cuando no tiene efecto, vuelve a la posición real.
- **RN-04 [Cada toque cuenta]:** Dos toques rápidos en "Reproducir" o "Pausar" dejan la reproducción como estaba (US-014) y nunca cambian de pista: el doble toque es solo de los auriculares. Los toques seguidos en "Aleatorio" o "Repetición" se aplican todos, sobre el modo vigente, aunque el icono aún no haya cambiado.
- **RN-05 [Órdenes permitidas]:** Sonus solo acepta del exterior reproducir, pausar, siguiente, anterior, buscar en la pista actual, detener, aleatorio y repetición. Ignora todas las demás, como cambiar o vaciar la cola, reproducir otro contenido, saltar a una pista concreta, avanzar o retroceder unos segundos y cambiar la velocidad o el volumen de Sonus. "Reproducir" mientras suena y "Pausar" en pausa no cambian nada. El límite vale para cualquier vía por la que otra aplicación pueda llegar a Sonus. El volumen del dispositivo se sigue controlando igual.
- **RN-06 [Auriculares]:** Un toque suelto alterna y cada dos toques seguidos avanzan una pista. No hay una acción para el triple toque: el tercero cuenta como un toque nuevo. Si los auriculares interpretan los toques y envían su propia orden, se cumple esa orden si está permitida (RN-05); avanzar o retroceder unos segundos, por ejemplo, se ignora.
- **RN-07 [Pantalla bloqueada]:** Los botones funcionan sin desbloquear. Tocar el resto de la notificación abre Sonus (US-025) después de que Android pida desbloquear, si corresponde. Sonus respeta los ajustes de Android que ocultan el contenido.
- **RN-08 [Sin datos de comportamiento]:** No se registra qué controles se usan, desde dónde ni qué dispositivos se conectan ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [026.preview.txt](./026.preview.txt).

| Control | Icono | Descripción accesible |
|---|---|---|
| Aleatorio | Distinto si está activado o desactivado | "Aleatorio, activado" / "Aleatorio, desactivado" |
| Repetición | Distinto en cada modo; "una pista" lleva un 1 | "Repetición, desactivada" / "Repetición, toda la cola" / "Repetición, una pista" |
| Anterior, reproducir, pausar y siguiente | Los actuales | Los que ponga Android |

- El modo se distingue por la forma del icono, no solo por el color, porque Android elige los colores.
- **Vacío:** sin sesión no hay controles.
- **Carga:** mientras una pista se prepara se ofrece "Pausar", sin avisos propios.
- **Error y éxito:** no hay mensajes nuevos.

Las pantallas de Sonus no cambian.

---

## Alcance y Continuidad

**Extiende:** la notificación de US-025 y las órdenes de US-014 a US-019. Resuelve los botones que US-017, US-018 y US-019 dejaron para esta historia.

**Fuera de alcance:**

- Botón "Detener" y triple toque en los auriculares, por decisión del PO
- Llamadas, otras aplicaciones de audio y desconexión de los auriculares (US-027, US-028)
- Avisar de las pistas omitidas (US-029)
- Retomar la sesión desde los controles después de que Android cierre Sonus (US-030)
- Botones para avanzar o retroceder unos segundos, widgets, y navegar la biblioteca desde un coche o un reloj

**Historias relacionadas:** US-014 a US-020, US-022, US-023 y US-025, ya implementadas.

**Referencias:** EPIC-05, Release 1.0 | [RF-07], [RF-08], [RF-13] | [RNF-07] | CT-02, CT-10, CT-11 | ADR-002 | `TRG-PLAY-02` a `TRG-PLAY-08`, `TRG-ENV-03`, `TRG-OBS-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Anterior, reproducir o pausar, siguiente y barra | Existen; los dibujan Media3 1.4.1 y Android | Ajustarlos a la RN-03 |
| Reglas comunes (`PersistingPlayer`, `ClosedSessionPlayer`) | Existen para todas las órdenes permitidas | Reutilizar |
| Botones "Aleatorio" y "Repetición" | No existen: la `MediaSession` no define botones propios ni `Callback` | Construir |
| "Siguiente" con la cola terminada | `SkipCommandsPlayer` lo ofrece siempre que haya cola | Ofrecerlo según la RN-03 |
| "Reproducir" con la cola terminada | Se ofrece y no hace nada (`ClosedSessionPlayer.play`) | Retirarlo |
| Doble toque en los auriculares | Lo resuelve Media3 | Comprobar |
| Botón pulsado sin sesión (`PlaybackService.onStartCommand`) | Existe para los botones actuales | Extender a "Aleatorio" y "Repetición" |
| Límite a otras aplicaciones | No existe: el servicio es público y Media3 acepta todas las conexiones y órdenes. Además, `onStartCommand` atiende las órdenes internas sin comprobar quién las envía | Construir, en las dos vías |

**Avisos para el desarrollo:**

- La regla de cuándo se habilita "Siguiente" está en `:feature:player` (`toSkipControls`), que el servicio no puede usar.
- La sesión toma el estado del motor, no de `NowPlayingPublisher`. Difieren durante una ráfaga y al comprobar pistas en silencio, donde la RN-03 pide "Pausar".
- `PersistingPlayer` no intercepta algunas órdenes, como avanzar unos segundos, cambiar la velocidad o saltar a otra pista: hoy llegarían directas al motor.
- Si el motor está en `STATE_ENDED`, Media3 llama a `seekToDefaultPosition` antes de reproducir, sin pasar por las reglas de Sonus. Hay que asegurar el Escenario 10 también en ese caso.
- `PlaybackService` está exportado sin permiso: otra aplicación puede enviarle directamente órdenes como `ENQUEUE` o `REMOVE_FROM_QUEUE`. Limitar la `MediaSession` no lo impide.
- En Android 12 y anteriores, el botón de la notificación llega como `MEDIA_BUTTON`, al que Media3 aplica el doble toque: podría saltar de pista, contra la RN-04. Los botones propios llegan con otra acción, que hoy no pasa por el cierre del servicio sin sesión.
- Limitar las órdenes no debe quitar a la notificación ni a los auriculares las suyas.
- Los textos de aleatorio y repetición están en `:feature:player`; el servicio necesita los suyos.
- Los controles reales solo se comprueban en un dispositivo, preferiblemente con HyperOS.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| SDD §2.1, "Controles en Notificación / Pantalla de Bloqueo" | El Oyente emite comandos básicos: play, pause, siguiente, anterior | Se añaden buscar, aleatorio y repetición (RN-02) |
| `requirements_specification.md`, [RF-13] | La interfaz de segundo plano ofrece controles básicos | Incluye también aleatorio y repetición (RN-02) |
| `interfaces_contract.md` §1.1, C3, y `architecture_blueprint.md` §1, canal C3 | Listan las órdenes sin aleatorio ni repetición | Se incluyen |
| `interfaces_contract.md`, `TRG-ENV-03` y `TRG-PLAY-02` | Solo definen un conmutador | "Reproducir" y "Pausar" también pueden llegar por separado (RN-05) |
| `interfaces_contract.md` §4.1 | Los toques rápidos de reproducir y pausar convergen al estado final | En los auriculares, dos toques avanzan de pista (RN-06) |
| `interfaces_contract.md`, `TRG-ENV-03` | No dice qué botones se ven, qué se ofrece en cada estado ni quién puede enviar órdenes | RN-02, RN-03, RN-05 y RN-06 |
| `interfaces_contract.md`, `TRG-PLAY-07` y `TRG-PLAY-08` | Desde C3 se fija un valor concreto | Los botones de la notificación avanzan o alternan sobre el modo vigente, como en C1 (RN-04). Otras aplicaciones siguen fijando un valor |
| `architecture_blueprint.md` §3, C-02 | `SkipCommandsPlayer` mantiene "siguiente" disponible en la última pista, sin mencionar la cola terminada | Con la cola terminada depende de la RN-03 |
| `architecture_blueprint.md` §3, C-02 | `MediaSessionCallback` traduce todas las órdenes de C3 | No existe. Las órdenes ya llegan por `PersistingPlayer`; falta atender los botones propios y limitar las órdenes |
