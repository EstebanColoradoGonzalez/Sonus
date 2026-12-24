# Historia de Usuario

**Como** El Oyente,
**Quiero** que Sonus se pause en cuanto se desconectan mis auriculares o mi dispositivo Bluetooth,
**Para** que mi audio no suene por el altavoz sin que yo lo pida, y pueda continuar después donde quedó.

## Descripción

Cuando se pierde la salida de audio, Android avisa a las aplicaciones de que el sonido va a pasar al altavoz. Sonus ya se pausa con ese aviso. Esta historia fija qué ocurre en cada situación, guarda la sesión en ese momento y asegura que nada vuelva a sonar sin una orden.

En esta historia, **desconexión** es ese aviso de Android: al quitar unos auriculares con cable, o cuando un dispositivo Bluetooth se apaga, se desvincula o sale del alcance.

**Limitaciones conocidas:**

- Android decide cuándo avisa. Si el Bluetooth sale del alcance, el aviso puede tardar unos segundos, y la pista queda donde estaba al recibirlo.
- Si la desconexión llega justo después de pedir un álbum, antes de que el servicio reciba la orden, el álbum suena por el altavoz.
- Algunos auriculares y coches envían "Reproducir" al conectarse. Sonus no puede distinguirlo de un toque del Oyente (RN-04).

---

## Criterios de Aceptación

### Escenario 1: Desconexión mientras suena

- **Dado** que una pista suena en 1:14 por unos auriculares
- **Cuando** se desconectan
- **Entonces** la pista queda en pausa en ese punto, no se oye por el altavoz, y en menos de 500 ms desde el aviso de Android todas las superficies muestran "Reproducir", con el progreso detenido

### Escenario 2: Volver a conectar

- **Dado** que una desconexión pausó la pista
- **Cuando** el Oyente vuelve a conectar los mismos auriculares u otros, sin que llegue ninguna orden de reproducir
- **Entonces** la pista sigue en pausa en el mismo punto

### Escenario 3: Continuar después

- **Dado** que una desconexión pausó la pista en 1:14
- **Cuando** el Oyente pulsa "Reproducir" en cualquier superficie, con los auriculares conectados o sin ellos
- **Entonces** suena desde 1:14 por la salida que Android tenga activa, también si es el altavoz

### Escenario 4: Desconexión mientras se prepara una pista

- **Dado** que una pista se prepara para sonar, por una orden del Oyente o porque terminó la anterior
- **Cuando** se produce la desconexión
- **Entonces** la pista no llega a oírse y queda en pausa donde iba a empezar

### Escenario 5: Desconexión durante varios toques seguidos

- **Dado** que el Oyente pulsó varias veces "Siguiente" o "Anterior" y aún no suena la pista elegida
- **Cuando** se produce la desconexión
- **Entonces** los toques se cumplen, y la pista elegida queda en pausa donde iba a empezar, sin oírse

### Escenario 6: Desconexión con el volumen reducido

- **Dado** que la pista suena a menor volumen por una interrupción breve (US-027)
- **Cuando** se produce la desconexión y después termina la interrupción
- **Entonces** la pista queda en pausa y no vuelve a sonar sola; al reproducirla, suena a su volumen normal

### Escenario 7: Desconexión durante la espera

- **Dado** que Sonus espera a que termine una interrupción temporal (US-027)
- **Cuando** se produce la desconexión
- **Entonces** la espera termina, la pista queda en pausa y no suena al terminar la interrupción

### Escenario 8: Desconexión sin nada sonando

- **Dado** que la reproducción está en pausa, detenida o con la cola terminada, o que no hay sesión, y no hay ninguna orden en curso (RN-05)
- **Cuando** se produce la desconexión
- **Entonces** no cambia nada: ni el estado, ni la posición, ni lo guardado

### Escenario 9: Cierre forzado después de la desconexión

- **Dado** que una desconexión pausó la pista en 1:14
- **Cuando** la aplicación se cierra de forma forzada 1 segundo después o más
- **Entonces** la sesión guardada está en pausa, con esa pista, en 1:14 y con su cola

---

## Reglas de Negocio

- **RN-01 [Pausa inmediata]:** La desconexión pausa la pista que suena, se prepara o espera, sea música o podcast. No se puede desactivar.
- **RN-02 [Solo la salida en uso]:** Android determina si la salida perdida era la que se usaba. Si no envía el aviso, por ejemplo al quitar unos auriculares que no se estaban usando, Sonus no hace nada.
- **RN-03 [Nada se reanuda solo]:** Después de la desconexión, ni reconectar, ni el fin de una interrupción, ni el paso del tiempo hacen sonar la pista. Solo una orden que pide sonido: "Reproducir", "Siguiente", "Anterior" o reproducir un álbum.
- **RN-04 [Órdenes de un dispositivo]:** Una orden enviada por unos auriculares, un reloj o un coche se cumple como en US-026, también si el dispositivo la envía por sí mismo al conectarse.
- **RN-05 [Órdenes en curso]:** Una orden dada antes de la desconexión se cumple en todo menos en sonar: cambia la pista o la cola, y la pista queda en pausa donde iba a empezar. Si esa pista no se puede reproducir, queda en pausa la siguiente reproducible, con el sentido de búsqueda de siempre (US-015), o la cola terminada si no hay ninguna. Si "Siguiente" agota la cola, esta queda terminada. Una orden dada después, aunque la anterior siga en curso, suena con normalidad, también por el altavoz. Vale para cada desconexión, aunque haya habido otras antes.
- **RN-06 [Guardado]:** Al pausar se guarda la sesión en pausa con la posición exacta o, si la pista se preparaba, con la posición en la que iba a empezar. El punto de escucha de los podcasts conserva las reglas de US-024.
- **RN-07 [Audio libre]:** Al pausar por la desconexión, Sonus deja de ocupar el audio de Android. La pausa del Oyente no cambia: lo conserva.
- **RN-08 [Igual que una pausa]:** Después rigen las reglas de la pausa: la notificación se mantiene, se puede descartar, y quitar Sonus de recientes cierra la sesión (US-025). Si aún no había notificación, no aparece hasta que una pista vaya a sonar (US-027, RN-06).
- **RN-09 [Sin aviso ni registro]:** No se muestra ningún mensaje sobre la desconexión. No se registran desconexiones ni dispositivos ([RNF-07] / Invariante 3), y no se pide ningún permiso nuevo, tampoco de Bluetooth.

---

## Interfaz

Boceto: [028.preview.txt](./028.preview.txt). No hay pantallas, controles ni textos nuevos.

| Superficie | Qué se ve tras la desconexión |
|---|---|
| Reproducción completa | "En pausa", "Reproducir" y el progreso detenido |
| Barra inferior | "Reproducir", con el progreso detenido |
| Notificación y pantalla de bloqueo | "Reproducir" y los demás botones de US-026, con el progreso detenido |

- **Vacío, carga, error y éxito:** sin cambios. Si la desconexión llega con "Preparando…", pasa a "En pausa" cuando se conoce la pista elegida, o a la cola terminada (RN-05).

---

## Alcance y Continuidad

**Extiende:** la pausa básica de US-013 y el guardado del punto de escucha de US-024. Completa el Escenario 6 de US-027.

**Fuera de alcance:**

- Restaurar la sesión después de un cierre forzado (US-030)
- Elegir o mostrar la salida de audio
- Un ajuste para desactivar el corte o para continuar al reconectar
- Explicar en pantalla por qué se pausó, por decisión del PO

**Historias relacionadas:** US-013 a US-017 y US-024 a US-027, ya implementadas; US-030, posterior.

**Referencias:** EPIC-05, Release 1.0 | [RF-11], [RF-14] | [RNF-07] | CT-02, CT-08, CT-10, CT-11 | SDD §4.2, Perturbación 7 | `TRG-ENV-02`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación. Se comprobó además el código compilado de Media3 1.4.1.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Pausar con el aviso de Android | Lo hace Media3 (`setHandleAudioBecomingNoisy(true)` en `PlaybackService`) | Conservar y comprobar |
| Desconexión durante varios toques | `SonusPlayer.EngineListener` hace que el destino quede en pausa, y `TrackSkipCoordinator.navigate` lo guarda | Conservar y cubrir las desconexiones repetidas |
| Desconexión durante la espera | La espera termina, porque se deduce del motor (`InterruptionCoordinator.isWaiting`) | Conservar |
| Guardado del punto de escucha | Existe (`ListeningPointCoordinator.onInterrupted`) | Conservar |
| Guardado de la sesión | No ocurre: `EngineListener` solo guarda el punto. `InterruptionCoordinator.onInterrupted` ya guarda ambos para otras interrupciones | Construir (RN-06) |
| Dejar libre el audio | No ocurre: Media3 pausa sin soltar el foco | Construir (RN-07) |
| Pruebas | Solo la de la espera, en `InterruptionCoordinatorTest` | Añadir |

**Avisos para el desarrollo:**

- Media3 pasa a no reproducir con el motivo `AUDIO_BECOMING_NOISY`, pero no suelta el foco. `setPlayWhenReady(false)` tampoco lo suelta.
- También comunica ese motivo cuando la pista ya estaba en pausa, si el motivo anterior era otro. Guardar entonces incumpliría el Escenario 8, por ejemplo con la pista llevada a su final en pausa.
- Si el motivo anterior ya era ese, no comunica nada. Tras una desconexión, una ráfaga de "Siguiente" iniciada en pausa podría no enterarse de la segunda (RN-05).
- Mientras `SonusPlayer.prepareAndPlayCurrentSession` lee la cola, el motor aún no tiene orden de reproducir: una desconexión en ese momento se perdería (Escenario 4).
- `adb` no puede simular la desconexión: hace falta un dispositivo real.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-ENV-02` | Solo define el paso a `PAUSED` desde `PLAYING` e `INTERRUPTED` | También desde `PREPARING`, y sin efecto en los demás estados (Escenarios 4, 5 y 8) |
| [RF-11], SDD §4.2 (Perturbación 7), `domain_and_state_model.md` §5.1 y `TRG-ENV-02` | Solo se reanuda con una acción manual del Oyente, y no al reconectar | Sonus no reanuda por sí mismo, pero cumple la orden "Reproducir" que un dispositivo envíe al conectarse (RN-04) |
| `interfaces_contract.md`, `TRG-ENV-02` | No menciona las órdenes en curso, una pista que falla, la notificación ni el foco | RN-05, RN-07 y RN-08 |
| `domain_and_state_model.md` §5.1 | La desconexión desde `PLAYING` solo menciona guardar `PlaybackProgress`, y falta `PREPARING` | Se guarda también la sesión (RN-06) y se añade la transición |
| `architecture_blueprint.md` §3 (C-02), C-02 en contenedores y trazabilidad de [RF-11] | `BecomingNoisyReceiver` propio | Lo gestiona Media3; se documentan los componentes que se construyan |
| `coding-standards.md`, tabla de nombres | Usa `BecomingNoisyReceiver` como ejemplo | Se cambia por una clase que exista |
