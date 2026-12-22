# Historia de Usuario

**Como** El Oyente,
**Quiero** alternar entre reproducción y pausa con un solo gesto desde cualquier superficie de control disponible,
**Para** detener y reanudar mi sesión de escucha de forma inmediata sin perder la posición exacta en la pista actual.

## Descripción

Mientras el Motor de Reproducción tiene una sesión activa, el Oyente necesita poder interrumpir y retomar el flujo de audio en cualquier momento y desde cualquiera de las superficies de control que el sistema expone: el mini-reproductor persistente visible durante la navegación de la biblioteca, la pantalla de reproducción completa, la notificación persistente en segundo plano y la pantalla de bloqueo del dispositivo.

El comando es un conmutador puro: si el motor está reproduciendo, lo pausa; si está pausado, lo reanuda. Cuando el motor está en un estado inactivo (sin sesión en curso), el comando no tiene efecto y no genera error. Al pausar, el sistema persiste el estado de sesión (posición exacta y estado resumible) para garantizar la restauración correcta ante cualquier evento posterior — incluyendo una terminación forzada del proceso por el SO.

Esta historia se apoya sobre la infraestructura de reproducción establecida por **US-013** (PlaybackService, ExoPlayer, MediaSession, QueueManager, SessionPersistenceCoordinator ya operativos).

---

## Criterios de Aceptación

### Escenario 1: Toggle PLAYING → PAUSED desde la interfaz visual

- **Dado** que el Motor de Reproducción está en estado `PLAYING` con una pista activa
- **Cuando** el Oyente ejecuta el comando `TogglePlayPause` desde el mini-reproductor o la pantalla de reproducción completa (Canal C1)
- **Entonces** el motor transita a `PAUSED`, la emisión de audio se detiene de forma inmediata; el estado actualizado se refleja en tiempo real en el mini-reproductor, en la pantalla completa (Canal C2) y en la notificación persistente y pantalla de bloqueo (Canal C3); se persiste `PlaybackState.resumeStatus = PAUSED` y `PlaybackState.positionMs` con la posición exacta de corte.

### Escenario 2: Toggle PAUSED → PLAYING desde la interfaz visual

- **Dado** que el Motor de Reproducción está en estado `PAUSED` con una sesión activa
- **Cuando** el Oyente ejecuta `TogglePlayPause` desde el mini-reproductor o la pantalla de reproducción completa (Canal C1)
- **Entonces** el motor transita a `PLAYING`, la reproducción se reanuda exactamente desde el `positionMs` persistido en `PlaybackState` en tiempo sub-segundo ([RNF-02]); el estado actualizado se refleja de forma inmediata en C2 y C3.

### Escenario 3: Toggle desde notificación persistente y pantalla de bloqueo (segundo plano)

- **Dado** que el Motor de Reproducción está en estado `PLAYING` o `PAUSED` y la app no está en primer plano
- **Cuando** el Oyente pulsa el control de play/pause desde la notificación persistente o la pantalla de bloqueo (Canal C3 — `MediaButtonCommand.PlayPause`)
- **Entonces** el sistema procesa el comando a través del `MediaSessionCallback`, ejecuta el mismo toggle que en los escenarios 1 y 2, y refleja el nuevo estado en la notificación y en la pantalla de bloqueo de forma inmediata; cuando la app vuelve a primer plano, el estado es consistente con el cambio realizado en segundo plano.

### Escenario 4: No-op seguro en estado inactivo

- **Dado** que el Motor de Reproducción está en estado `IDLE` o `STOPPED` (sin sesión de reproducción activa)
- **Cuando** el Oyente ejecuta `TogglePlayPause` por cualquier superficie (C1 o C3)
- **Entonces** el sistema no realiza ninguna acción, no emite eventos de error, no modifica `PlaybackState` ni ninguna otra entidad; el motor permanece en su estado actual.

### Escenario 5: Persistencia del marcador de posición para podcasts al pausar

- **Dado** que el Motor de Reproducción está en estado `PLAYING` y la pista activa tiene `contentType = PODCAST`
- **Cuando** el Oyente ejecuta `TogglePlayPause` (pausa, desde cualquier superficie)
- **Entonces** además de persistir `PlaybackState.resumeStatus = PAUSED` y `positionMs`, el sistema persiste o actualiza el registro `PlaybackProgress` correspondiente a esa pista con la posición exacta de corte, para soportar la reanudación futura desde el marcador ([US-024]).

### Escenario 6: Reanudación solo por acción explícita del Oyente tras pérdida de foco

- **Dado** que la reproducción fue pausada automáticamente por el sistema ante una pérdida prolongada del foco de audio (llamada entrante, otra app de audio — manejado por `TRG-ENV-01` en US-027)
- **Cuando** el foco de audio es devuelto al sistema
- **Entonces** el motor permanece en `PAUSED` y NO reanuda la reproducción de forma automática; solo el Oyente puede reanudarla ejecutando `TogglePlayPause` explícitamente desde cualquier superficie.

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente — agente humano soberano, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional; opera sobre la sesión activa del Motor de Reproducción ya establecida
- **Valor de negocio:** Permite al Oyente ejercer control soberano e inmediato sobre su flujo de escucha desde cualquier superficie del sistema, cumpliendo el Equilibrio de Continuidad (SDD §1.2) y la Invariante 6 (Continuidad como Prioridad Operativa)

### Reglas de Negocio

- **RN-01 [Conmutador puro]:** `TogglePlayPause` es idempotente por diseño: alterna entre `PLAYING` y `PAUSED`. No distingue si la pausa fue iniciada por el Oyente o por el sistema (foco de audio); en ambos casos, el Oyente es quien autoriza la reanudación.
- **RN-02 [No-op en inactivos]:** El comando es un no-op seguro (sin error, sin efecto colateral) cuando el motor está en `IDLE` o `STOPPED`. No inicia una nueva sesión de reproducción — eso es responsabilidad de `PlayContext` (US-013).
- **RN-03 [Persistencia obligatoria al pausar]:** Al transitar a `PAUSED`, el sistema DEBE persistir `resumeStatus = PAUSED` y `positionMs` en `PlaybackState` para garantizar la restauración correcta ante un OOM kill posterior ([RNF-05], [RF-14]).
- **RN-04 [Marcador de podcast]:** Si la pista activa es `PODCAST`, la pausa también actualiza `PlaybackProgress.positionMs`. La reanudación puede retomar desde este marcador en la sesión actual (desde `PlaybackState.positionMs`) o en sesiones futuras (desde `PlaybackProgress`).
- **RN-05 [No auto-reanudación post-foco]:** La reanudación tras la devolución del foco de audio (pérdida prolongada) es responsabilidad exclusiva del Oyente. El sistema solo puede auto-reanudar ante pérdidas transitorias del foco (ducking — `TRG-ENV-01`), lo cual no forma parte de esta historia.
- **RN-06 [Sin captura de historial]:** El sistema NO registra cuántas veces el Oyente pausó, cuánto tiempo estuvo pausado, ni ningún dato comportamental derivado ([RNF-07] / Invariante 3).
- **RN-07 [Coalescencia de ráfagas]:** Pulsaciones repetidas en ráfaga rápida (< ~300ms) se colapsan al estado final resultante sin encolar transiciones intermedias (contrato §4.1).

### Interfaz

El comando `TogglePlayPause` se expone en las siguientes superficies de interacción, todas equivalentes en efecto:

| Superficie | Canal | Mecanismo |
|---|---|---|
| **Mini-reproductor persistente** | C1 (intra-proceso) | Botón play/pause visible durante la navegación de biblioteca |
| **Pantalla de reproducción completa** | C1 (intra-proceso) | Botón play/pause prominente en la vista expandida |
| **Notificación persistente** | C3 (MediaSession) | Control de transporte en la notificación del Motor de Reproducción |
| **Pantalla de bloqueo** | C3 (MediaSession) | Control de transporte en la pantalla de bloqueo del SO |

El estado resultante (`PLAYING` o `PAUSED`) se refleja inmediatamente en todas las superficies de forma coherente.

#### Detalle de Interfaz de Usuario

- **Diseño general:** El botón de play/pause es el control central y más prominente del mini-reproductor y de la pantalla de reproducción completa. Debe reflejar el estado actual de forma visual inequívoca (icono ▶ para PAUSED → reanudar, icono ⏸ para PLAYING → pausar).
- **Campos y controles:** Botón de acción única. No hay campos de texto ni configuración adicional. El ícono cambia según el estado observable de `PlaybackStatus` en `NowPlayingState`.
- **Flujo de navegación visual:** El Oyente puede ejecutar el toggle sin abandonar la pantalla en la que se encuentra — el mini-reproductor persiste en todas las pantallas de navegación de la biblioteca. No hay transición de pantalla ni diálogo de confirmación.
- **Mensajes y feedback:** Sin mensajes de texto. El feedback es exclusivamente visual (cambio de ícono) e implícito (el audio se detiene o reanuda). No se muestra ningún toast, snackbar ni diálogo.

### Sistemas Externos

Esta historia opera 100% dentro de los límites del dispositivo local. Las interacciones con el entorno son:

- **Sistema Operativo Android (C3):** El `MediaSession` publica el estado actualizado (`PLAYING`/`PAUSED`) al SO para reflejar el cambio en la notificación y pantalla de bloqueo. Los comandos de `MediaButton` desde notificación/lockscreen se reciben a través del `MediaSessionCallback`.
- **Hardware de Audio (C6):** La pausa detiene la emisión del flujo PCM al hardware; la reanudación la retoma. No hay interacción directa — está mediada por ExoPlayer dentro del `PlaybackService`.
- **Sin red:** Operación completamente offline, coherente con la Invariante 1.

### Preview de Interfaz

No aplica preview ASCII — el botón de play/pause es un control estándar del reproductor. El diseño de referencia son las convenciones visuales de reproductores de streaming modernos (Spotify-like), con ícono ▶/⏸ centrado y prominente.

---

## Contexto y Referencias

**Trigger del contrato:** `TRG-PLAY-02` — `PlayerCommand.TogglePlayPause` (interfaces_contract §2.3)
**Transición de estado:** `PLAYING → PAUSED` y `PAUSED → PLAYING` (domain_and_state_model §5.1)
**Requerimientos funcionales:** [RF-07] Decodificación y emisión continua, [RF-13] Control persistente en segundo plano, [RF-14] Persistencia del estado de sesión
**Requerimientos no funcionales:** [RNF-02] Latencia de reproducción sub-segundo, [RNF-05] Restauración de estado < 2s

**Arquitectura:**
- `PlaybackService` (C-02) — host del Motor de Reproducción con `SonusPlayer` (ExoPlayer) y `SessionPersistenceCoordinator`
- `MediaSessionCallback` — traduce `MediaButtonCommand.PlayPause` (C3) a operación interna
- `PlayerViewModel` — despacha `TogglePlayPause` desde la UI (C1) hacia `PlaybackController`
- `SessionRepository` — persiste `PlaybackState` y `PlaybackProgress` en Room (C-03)

**Historias relacionadas:**
- **US-013** (prerequisito directo): Construye la cola e inicia la reproducción. Establece toda la infraestructura de C-02 sobre la que opera esta historia (PlaybackService, ExoPlayer, MediaSession, QueueManager, SessionPersistenceCoordinator). La pausa/reanudación reutiliza directamente los mecanismos de ExoPlayer.pause()/play() ya disponibles.
- **US-015**: Siguiente/anterior — mismo módulo de reproducción; comparte el mismo `SonusPlayer` y `QueueManager`.
- **US-017**: Detener reproducción — operación complementaria (PLAYING/PAUSED → STOPPED); contexto de diferenciación pausa vs. detención.
- **US-023**: Observar estado de reproducción — la UI del mini-reproductor y pantalla completa que muestra el resultado de este toggle.
- **US-025**: Foreground Service — infraestructura de supervivencia del proceso y notificación persistente que hace posible el control en C3.
- **US-026**: Controles desde notificación/lockscreen — espejo en C3 del toggle; comparte el `MediaSessionCallback`.
- **US-024**: Reanudación de podcasts — beneficiario del `PlaybackProgress` persistido en el Escenario 5.

**Lecciones aprendidas:** US-013 ya establece el `PlaybackService` con ExoPlayer y la sesión de medios operativos. El delta de US-014 es principalmente la exposición del toggle en las superficies de UI y la lógica de persistencia de `resumeStatus=PAUSED` / `PlaybackProgress` al pausar. El equipo debe verificar si `PlayerCommand.TogglePlayPause` ya fue declarado en el `sealed interface` durante US-013 para evitar duplicación.

---

## Definición de Terminado (Inicial)

- [ ] El botón de play/pause en el mini-reproductor alterna correctamente entre estado PLAYING y PAUSED
- [ ] El botón de play/pause en la pantalla de reproducción completa alterna correctamente entre PLAYING y PAUSED
- [ ] Los controles de la notificación persistente y la pantalla de bloqueo ejecutan el toggle de forma equivalente (Canal C3)
- [ ] Al pausar, se persiste `PlaybackState.resumeStatus = PAUSED` y `positionMs` exacto
- [ ] Al pausar una pista PODCAST, se persiste/actualiza `PlaybackProgress.positionMs`
- [ ] Al reanudar, la reproducción se inicia desde el `positionMs` persistido sin salto perceptible (sub-segundo)
- [ ] El comando es no-op silencioso en estado IDLE y STOPPED (sin error, sin cambio de estado)
- [ ] Ráfagas rápidas de tap se colapsan al estado final sin transiciones intermedias visibles
- [ ] El ícono del botón refleja el estado actual de `PlaybackStatus` en tiempo real en todas las superficies
- [ ] No se registra ningún dato comportamental derivado del uso del toggle (conteos, tiempos, historial)
