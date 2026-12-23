# Historia de Usuario

**Como** El Oyente,
**Quiero** que Sonus ceda el audio a las llamadas, los avisos y otras aplicaciones, y continúe solo cuando la interrupción es corta,
**Para** no oír dos sonidos a la vez ni tener que reanudar después de cada interrupción.

## Descripción

Android decide qué aplicación puede sonar y avisa a las demás. Sonus ya responde a esos avisos de forma básica. Esta historia fija cuándo baja el volumen, cuándo calla, hasta cuándo espera para continuar solo, qué muestra mientras tanto y qué ocurre si el Oyente usa los controles.

| Interrupción | Qué la causa | Qué hace Sonus |
|---|---|---|
| **Breve** | Un sonido que permite seguir sonando, como un aviso o una indicación del GPS | Baja el volumen y después lo restaura |
| **Temporal** | Un sonido que exige silencio y va a terminar, como una llamada o un mensaje de voz | Calla, espera y continúa solo si dura 2 minutos o menos |
| **Definitiva** | Otra aplicación empieza a reproducir música o video | Se pausa y no continúa solo |

**Limitación conocida:** el tipo de interrupción lo eligen Android y la otra aplicación, no Sonus. Una misma aplicación puede causar una u otra según la versión y el fabricante.

---

## Criterios de Aceptación

### Escenario 1: Interrupción breve

- **Dado** que una pista suena
- **Cuando** otra aplicación emite un sonido que permite seguir sonando
- **Entonces** Sonus sigue sonando a menor volumen, sin cambiar de estado, y recupera el volumen anterior cuando ese sonido termina

### Escenario 2: Interrupción temporal corta

- **Dado** que una pista suena en 1:14
- **Cuando** una llamada u otra aplicación exige silencio y termina a los 2 minutos o menos
- **Entonces** Sonus calla al empezar la interrupción y, al terminar, continúa solo desde 1:14 en menos de 1 segundo

### Escenario 3: Interrupción temporal larga

- **Dado** que una interrupción temporal hizo callar la pista en 1:14
- **Cuando** pasan más de 2 minutos sin que termine
- **Entonces** la pista queda en pausa en 1:14 y no suena al terminar la interrupción, hasta que el Oyente la reproduzca

### Escenario 4: Interrupción definitiva

- **Dado** que una pista suena
- **Cuando** otra aplicación empieza a reproducir música o video
- **Entonces** la pista queda en pausa en ese punto y no continúa sola, aunque la otra aplicación se detenga o se cierre

### Escenario 5: Estado durante la espera

- **Dado** que una interrupción temporal hizo callar la pista
- **Cuando** el Oyente mira Sonus o la notificación durante la espera
- **Entonces** en menos de 500 ms la reproducción completa muestra "Interrumpido por otra aplicación", y todas las superficies ofrecen "Pausar", con el progreso detenido

### Escenario 6: Evitar que continúe

- **Dado** que Sonus espera a que termine una interrupción temporal
- **Cuando** el Oyente pulsa "Pausar" o "Detener" en cualquier superficie, o se desconectan los auriculares
- **Entonces** la reproducción queda en pausa, o detenida si pulsó "Detener", y no suena al terminar la interrupción

### Escenario 7: Pedir que suene, y Android lo permite

- **Dado** que otra aplicación tiene el audio, y Sonus está en espera o en pausa
- **Cuando** el Oyente pulsa "Reproducir", "Siguiente" o "Anterior", o reproduce un álbum, y Android cede el audio
- **Entonces** suena la pista que corresponde a esa orden, con sus reglas de siempre, y la espera termina

### Escenario 8: Pedir que suene, y Android no lo permite

- **Dado** que otra aplicación tiene el audio, por ejemplo por una llamada
- **Cuando** el Oyente pide que suene una pista, como en el Escenario 7, y Android lo rechaza
- **Entonces** no suena nada, la pista elegida queda en pausa donde iba a empezar y no suena sola después. Si la orden se dio en una pantalla de Sonus, aparece "No se puede reproducir ahora: otra aplicación está usando el audio"

### Escenario 9: Cambios que no piden sonido

- **Dado** que Sonus espera a que termine una interrupción temporal
- **Cuando** el Oyente mueve la barra de progreso, cambia el aleatorio o la repetición, o encola, quita o mueve pistas
- **Entonces** el cambio se aplica con las reglas de siempre, no suena nada y la espera continúa con el mismo límite, salvo que la cola termine o se cierre la sesión (RN-04)

### Escenario 10: Interrupción sin nada sonando

- **Dado** que la reproducción está en pausa, detenida o con la cola terminada, o que no hay sesión
- **Cuando** empieza y termina una interrupción de cualquier tipo
- **Entonces** no cambia nada y no suena nada

### Escenario 11: Interrupción mientras se prepara una pista

- **Dado** que una pista se prepara para sonar, también tras varios toques en "Siguiente" o "Anterior"
- **Cuando** empieza una interrupción temporal o definitiva
- **Entonces** la pista no llega a oírse; si es temporal, queda en espera y suena al terminar dentro del límite; si es definitiva, queda en pausa

### Escenario 12: Cierre forzado durante la interrupción

- **Dado** que una interrupción temporal o definitiva hizo callar la pista en 1:14
- **Cuando** la aplicación se cierra de forma forzada 1 segundo después o más
- **Entonces** la sesión guardada está en pausa, con esa pista, en 1:14 y con su cola

---

## Reglas de Negocio

- **RN-01 [Nunca encima]:** Sonus no suena sobre una aplicación que exige silencio. Solo baja el volumen cuando Android indica que puede seguir sonando.
- **RN-02 [Volumen reducido]:** Es claramente menor que el normal, sin llegar al silencio. No cambia el volumen del dispositivo, no tiene límite de tiempo y se mantiene si la cola pasa sola a otra pista. Música y podcasts se tratan igual. No guarda la sesión ni el punto de escucha.
- **RN-03 [Límite de espera]:** Sonus espera 2 minutos, incluidos, desde que empieza la interrupción, también si la pista aún se preparaba. Vale para cualquier interrupción temporal, sea o no una llamada, y también con la pantalla apagada. Si llega otra interrupción antes de volver a sonar, el plazo no se reinicia; si Sonus ya volvió a sonar, empieza uno nuevo. Una interrupción breve no termina la espera, y una temporal con el volumen reducido la inicia.
- **RN-04 [Fin de la espera]:** La espera termina, sin que después suene nada solo, al superar el límite, al recibir una interrupción definitiva, al pausar o detener, al desconectarse los auriculares, al terminar la cola, al cerrarse la sesión por quitar la única pista (US-021) o cuando Android rechaza una orden de sonar.
- **RN-05 [Órdenes que piden sonido]:** Solo "Reproducir", "Siguiente", "Anterior" y reproducir un álbum, también en aleatorio, intentan recuperar el audio, desde cualquier superficie. Cada orden lo intenta una vez. Durante la espera las pantallas ofrecen "Pausar", pero unos auriculares, un reloj o un coche pueden enviar "Reproducir": también cuenta. Quitar la pista actual en espera deja en espera a la que sigue (US-021), y llevar la barra al final equivale a que la pista termine (US-016).
- **RN-06 [Orden rechazada]:** La orden se cumple en todo menos en sonar: cambia la pista o la cola, y se guardan la sesión y el punto de escucha con las reglas de siempre. La pista queda en pausa, también si la sesión estaba detenida. Si "Siguiente" agota la cola, esta queda terminada, sin aviso, porque no había nada que sonar. La notificación no aparece hasta que una pista vaya a sonar (US-017, US-025); si ya estaba, se mantiene.
- **RN-07 [Aviso]:** Aparece solo si la orden se dio en la biblioteca, en "Carpetas fuente" o en la reproducción completa, una vez por orden y una sola vez por ráfaga de toques. No aparece por órdenes de la notificación, la pantalla de bloqueo, los auriculares u otras aplicaciones, ni cuando Sonus se interrumpe sin una orden del Oyente.
- **RN-08 [Guardado]:** Al callar por una interrupción temporal o definitiva se guarda la sesión en pausa con la posición exacta; si la pista aún se preparaba, con la posición en la que iba a empezar. El punto de escucha de los podcasts conserva las reglas de US-024. Al continuar solo no se guarda nada nuevo.
- **RN-09 [En espera sigue activo]:** Durante la espera, la notificación se mantiene, Sonus sigue en primer plano y quitarlo de recientes no lo cierra, como cuando suena (US-025). Al terminar la espera en pausa, rigen las reglas de la pausa.
- **RN-10 [Sin permisos ni registros]:** No se pide permiso para leer el estado del teléfono ni se distingue quién interrumpe. No se registran interrupciones ni aplicaciones ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [027.preview.txt](./027.preview.txt).

Durante la espera, los controles son los mismos que con la pista sonando:

| Superficie | Qué se ve |
|---|---|
| Reproducción completa | "Interrumpido por otra aplicación" en el lugar del estado; "Pausar", "Anterior", "Siguiente", "Detener", aleatorio y repetición habilitados; la barra se puede mover si la pista lo permite |
| Barra inferior | "Pausar" y "Siguiente", con el progreso detenido. No muestra textos de estado (US-023) |
| Notificación y pantalla de bloqueo | "Pausar" y los demás botones de US-026, con el progreso detenido. Sin texto propio |

- **Volumen reducido:** no cambia nada; el estado sigue siendo "Reproduciendo".
- **Límite superado:** "En pausa", con "Reproducir".
- **Error:** el aviso "No se puede reproducir ahora: otra aplicación está usando el audio" aparece en la pantalla donde se dio la orden, por encima de la barra inferior si la hay, y desaparece solo.
- **Vacío, carga y éxito:** sin cambios. "Preparando…" queda solo para una pista que se prepara.
- **Lector de pantalla:** anuncia el aviso al aparecer. El estado se lee al recorrer la pantalla.

---

## Alcance y Continuidad

**Extiende:** la respuesta básica de US-013 y el guardado del punto de escucha de US-024. Concreta lo que US-014 (Escenario 6 y RN-05) dejó para esta historia.

**Fuera de alcance:**

- Cambiar qué ocurre al desconectar los auriculares mientras suena una pista (US-028). Aquí solo se asegura que terminan la espera
- Restaurar la sesión después de un cierre forzado (US-030)
- Ajustes para cambiar el límite o el volumen reducido
- Pausar los podcasts en las interrupciones breves, por decisión del PO

**Historias relacionadas:** US-014 a US-026, ya implementadas; US-028 y US-030, posteriores.

**Referencias:** EPIC-05, Release 1.0 | [RF-10], [RF-14] | [RNF-02], [RNF-07] | CT-02, CT-08, CT-10, CT-11 | SDD §4.2, Perturbación 6 | `TRG-ENV-01` a `TRG-ENV-03`, `TRG-PLAY-01` a `TRG-PLAY-06`, `TRG-QUEUE-02`, `TRG-OBS-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación. Se comprobó además el código compilado de Media3 1.4.1.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Pedir y soltar el audio, bajar el volumen, callar y pausar | Lo hace Media3 (`setAudioAttributes(…, true)` en `PlaybackService`) | Conservar y comprobar |
| Continuar tras una interrupción temporal | Continúa siempre, dure lo que dure | Añadir el límite (RN-03) |
| Estado durante la espera | `NowPlayingPublisher.status` da `PREPARING`: se ve "Preparando…" y la barra no se puede mover | Añadir un estado propio |
| "Pausar" durante la espera | Se ofrece, y evita que continúe | Conservar |
| Guardado del punto de escucha | Existe (`ListeningPointCoordinator.onInterrupted`) | Conservar |
| Guardado de la sesión | No ocurre en las interrupciones: solo en `PersistingPlayer.pause` | Construir |
| Orden rechazada por Android | Media3 la deja en pausa, sin avisar | Añadir el aviso y comprobar la RN-06 |
| Avisos breves | Hay en la biblioteca, en "Carpetas fuente" y en "Cola"; no en la reproducción completa | Añadir ahí |

**Avisos para el desarrollo:**

- Media3 informa de la interrupción temporal como una supresión, sin quitar `playWhenReady`, y de la definitiva y del rechazo como `AUDIO_FOCUS_LOSS`. Hay que distinguir el rechazo de una orden de una interrupción sin orden (RN-07).
- Al fijar `playWhenReady`, Media3 vuelve a pedir el audio si no lo tiene, aunque el valor no cambie. Los movimientos internos del motor (`Media3SkipEngine.start`), como al quitar la pista actual o pasar a la siguiente, no deben hacerlo durante la espera (RN-05).
- Durante una ráfaga, `SonusPlayer` ya trata la interrupción definitiva, pero no la temporal (Escenario 11).
- El límite debe contar el tiempo con el dispositivo en reposo.
- La sesión de medios toma "sonando" y los controles de `TransportControls`: el estado nuevo debe conservar "Pausar" y el primer plano (RN-09).
- Desde Android 8, el sistema puede bajar el volumen de la música sin avisar a la aplicación.
- En Android 15, el sistema rechaza el audio a algunas órdenes en segundo plano (aprendizaje A-024): no confundirlo con un fallo.
- `AudioFocusManager`, que describe el blueprint, no existe en Sonus. US-013 decidió usar el de Media3.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| SDD §4.2, Perturbación 6 | Reduce el volumen si la interrupción es transitoria; no reanuda tras una llamada prolongada, sin definirla | Solo reduce el volumen si Android lo permite; prolongada es más de 2 minutos, para cualquier interrupción (RN-01, RN-03) |
| `interfaces_contract.md`, `TRG-ENV-01` | `LossTransient` baja el volumen y sigue en `PLAYING` | Calla y espera (Escenario 2) |
| `interfaces_contract.md`, `TRG-ENV-01` | `LossPermanent` es la pérdida prolongada, y `Gain` reanuda siempre tras una transitoria | Una llamada suele llegar como transitoria; `Gain` reanuda solo dentro del límite y si la espera sigue (RN-03, RN-04) |
| `interfaces_contract.md`, `TRG-ENV-01` | No menciona guardar la sesión, los controles ni el rechazo | RN-05 a RN-08 |
| `interfaces_contract.md`, `TRG-PLAY-01` a `04` | No contemplan que Android rechace el audio | Escenario 8 y RN-06 |
| `interfaces_contract.md`, `TRG-ENV-03`, tabla de controles, y `TRG-OBS-01` | No incluyen la espera | Se añade el estado, con los controles de `PLAYING` |
| `interfaces_contract.md`, `TRG-ENV-03`, y US-026, RN-05 | "Reproducir" mientras suena no cambia nada | En espera, intenta recuperar el audio (RN-05). No se edita aquella |
| `interfaces_contract.md`, `TRG-ENV-02` | Solo define el paso de `PLAYING` a `PAUSED` | También de la espera a `PAUSED` (RN-04) |
| `interfaces_contract.md`, `TRG-PLAY-05` | Solo mientras suena, llegar al final equivale a terminar la pista | También en espera (RN-05) |
| `interfaces_contract.md`, `TRG-QUEUE-02` | Al quitar la actual mientras suena o se prepara, suena la siguiente | En espera, la siguiente queda en espera (RN-05) |
| `domain_and_state_model.md` §4, `PlaybackStatus`, y §5.1 | No hay estado de espera; la pérdida transitoria solo baja el volumen y toda llamada pausa | Se añaden el estado, que no se guarda, y sus transiciones |
| `architecture_blueprint.md` §3 (C-02) y trazabilidad de [RF-10] | `AudioFocusManager` propio | Lo gestiona Media3; se documentan los componentes que se construyan |
| US-014, Escenario 6 | Una llamada pausa y nunca continúa sola | Solo si supera los 2 minutos. No se edita aquella |
| US-026, RN-03 | No incluye la espera entre los estados | Mismos controles que sonando. No se edita aquella |
