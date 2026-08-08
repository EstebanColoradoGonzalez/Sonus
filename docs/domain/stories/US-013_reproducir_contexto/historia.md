# Historia de Usuario

**Como** El Oyente (agente humano soberano y único usuario del sistema),
**Quiero** iniciar la reproducción de una pista tocándola en cualquier vista de contexto (álbum, artista, género o playlist), de modo que el sistema construya automáticamente una cola con todas las pistas de ese contexto y comience a reproducir desde la pista seleccionada,
**Para** escuchar mi biblioteca de audio de forma continua e ininterrumpida sin configurar manualmente una lista de reproducción, ejerciendo control soberano sobre qué contexto escucho y desde qué pista empieza.

## Descripción

Al tocar una pista en una vista de lista de contexto (álbum, artista, género o playlist), el sistema construye la Cola de Reproducción con todas las pistas del contexto, posiciona el puntero en la pista tocada y arranca la reproducción. La transición es directa: el Oyente pasa de la navegación de biblioteca a la pantalla de reproducción completa en un único gesto.

La cola se persiste en `QueueItem` con doble orden (`originalPosition` / `playbackPosition`) para soportar la reversibilidad del shuffle. Si la pista seleccionada es PODCAST y existe un marcador de reanudación (`PlaybackProgress`), la reproducción retoma desde esa posición. La operación entra en estado `PREPARING` en tiempo sub-segundo y alcanza `PLAYING` sin bloquear la interfaz.

Adicionalmente, cada vista de contexto expone un botón "Reproducir en aleatorio" que construye la misma cola con `startShuffled = true`, permutando el `playbackPosition` desde el inicio y preservando `originalPosition` para reversibilidad futura.

---

## Criterios de Aceptación

### Escenario 1: Reproducir desde una pista en la vista de álbum

- **Dado** que el Oyente está en la vista de lista de un álbum con al menos una pista en estado `AVAILABLE`
- **Cuando** el Oyente toca una pista de la lista
- **Entonces** el sistema construye la cola con todas las pistas del álbum en su orden de `trackNumber`, posiciona el inicio en la pista tocada, comienza la reproducción en tiempo sub-segundo ([RNF-02]) y navega automáticamente a la pantalla de reproducción completa

### Escenario 2: Reproducir desde una pista en la vista de artista

- **Dado** que el Oyente está en la vista de lista de pistas de un artista con al menos una pista `AVAILABLE`
- **Cuando** el Oyente toca una pista de la lista
- **Entonces** el sistema construye la cola con todas las pistas del artista, posiciona el inicio en la pista tocada y navega automáticamente a la pantalla de reproducción completa

### Escenario 3: Reproducir desde una pista en la vista de género

- **Dado** que el Oyente está en la vista de lista de pistas de un género con al menos una pista `AVAILABLE`
- **Cuando** el Oyente toca una pista de la lista
- **Entonces** el sistema construye la cola con todas las pistas del género, posiciona el inicio en la pista tocada y navega automáticamente a la pantalla de reproducción completa

### Escenario 4: Reproducir desde una pista en la vista de playlist

- **Dado** que el Oyente está en la vista de una playlist con al menos una pista `AVAILABLE`
- **Cuando** el Oyente toca una pista de la lista
- **Entonces** el sistema construye la cola con todas las pistas de la playlist en su orden subjetivo (`position`), posiciona el inicio en la pista tocada y navega automáticamente a la pantalla de reproducción completa

### Escenario 5: Reproducir en aleatorio desde cualquier vista de contexto

- **Dado** que el Oyente está en cualquier vista de contexto (álbum, artista, género o playlist) con al menos una pista `AVAILABLE`
- **Cuando** el Oyente toca el botón "Reproducir en aleatorio"
- **Entonces** el sistema construye la cola con todas las pistas del contexto, permuta el `playbackPosition` (shuffle ON) preservando `originalPosition`, inicia la reproducción desde la primera posición permutada y navega automáticamente a la pantalla de reproducción completa

### Escenario 6: Pista inicial es PODCAST con marcador de progreso

- **Dado** que el Oyente toca una pista de tipo PODCAST que tiene un marcador de reanudación (`PlaybackProgress.positionMs > 0`)
- **Cuando** el sistema construye la cola e inicia la reproducción
- **Entonces** la reproducción comienza desde el `positionMs` guardado en `PlaybackProgress`, no desde el inicio del archivo (0 ms)

### Escenario 7: Nueva reproducción reemplaza la cola activa anterior

- **Dado** que el Motor de Reproducción tiene una sesión activa (`PLAYING` o `PAUSED`) con una cola existente
- **Cuando** el Oyente inicia la reproducción de un nuevo contexto
- **Entonces** la cola anterior se destruye y se construye la nueva cola en una única transacción; la reproducción comienza desde la pista seleccionada en el nuevo contexto sin vestigios de la cola anterior

### Escenario 8: Preservación del marcador de PODCAST al reemplazar cola

- **Dado** que el Motor de Reproducción tiene una sesión activa con un PODCAST en progreso (con posición en `PlaybackProgress`)
- **Cuando** el Oyente inicia la reproducción de un nuevo contexto
- **Entonces** el sistema persiste el `PlaybackProgress` del PODCAST anterior antes de destruir la cola, de modo que el Oyente pueda reanudar ese podcast en el futuro

### Escenario 9: Contexto sin pistas disponibles (AVAILABLE)

- **Dado** que el Oyente intenta reproducir un contexto cuyas pistas no tienen ninguna en estado `AVAILABLE` (todas `UNSUPPORTED` o `MISSING`)
- **Cuando** el Oyente toca una pista o el botón "Reproducir en aleatorio"
- **Entonces** el sistema no inicia la reproducción, no entra en estado `PREPARING`, y muestra un aviso no bloqueante al Oyente (`ERR_EMPTY_PLAYABLE_QUEUE`), sin alterar la sesión activa anterior

### Escenario 10: La cola incluye pistas no reproducibles (UNSUPPORTED / MISSING)

- **Dado** que el contexto seleccionado contiene pistas mixtas (algunas `AVAILABLE`, otras `UNSUPPORTED` o `MISSING`)
- **Cuando** la cola se construye y la reproducción avanza a una pista no disponible
- **Entonces** el sistema salta automáticamente a la siguiente pista `AVAILABLE` sin interrumpir el flujo de escucha (Invariante 6 / [RF-09]), y el Oyente recibe un aviso efímero no bloqueante

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente — agente humano soberano, único usuario del sistema en Fase 1. Alta competencia tecnológica, estándares elevados de calidad de UX comparables a plataformas de streaming.
- **Permisos requeridos:** Permisos SAF sobre las Carpetas Fuente (ya otorgados en US-001/US-002). No se requieren permisos adicionales para esta historia; opera sobre el catálogo ya indexado.
- **Valor de negocio:** Materializa el Equilibrio de Continuidad del sistema (SDD §1.2). Sin esta historia, el Oyente no puede escuchar su biblioteca; es el acto fundacional de toda sesión de audio. La fluidez de este gesto —tap a sonido en tiempo sub-segundo— es el parámetro más crítico de la percepción de calidad del sistema ([RNF-02], Apalancamiento 4 del SDD).

### Reglas de Negocio

- El gesto de inicio es tocar una pista en una vista de contexto. El tipo de contexto determina el `PlaybackSource` y el universo de la cola:
  - Vista de álbum → `PlaybackSource.Album(albumId)` → todas las pistas del álbum ordenadas por `trackNumber`
  - Vista de artista → `PlaybackSource.Artist(artistId)` → todas las pistas del artista en el orden del catálogo
  - Vista de género → `PlaybackSource.Genre(genreId)` → todas las pistas del género en el orden del catálogo
  - Vista de playlist → `PlaybackSource.PlaylistRef(playlistId)` → pistas de la playlist en su orden subjetivo (`position`)
- La cola incluye TODAS las pistas del contexto (incluyendo `UNSUPPORTED`). Solo las `AVAILABLE` se reproducen; las demás se saltan automáticamente al alcanzarlas (Invariante 6 / [RF-09]).
- Si no hay ninguna pista `AVAILABLE` en el contexto → `OperationResult.Failure(DomainError.EmptyPlayableQueue)`. No se entra en `PREPARING`.
- `startTrackId` especifica la pista inicial; si es NULL → primera pista del contexto según el orden del `PlaybackSource`.
- La cola persiste en `QueueItem` con doble orden: `originalPosition` (orden secuencial estable) y `playbackPosition` (orden efectivo). Si `startShuffled = true`, `playbackPosition` es una permutación de `originalPosition`; si es `false`, ambos son iguales ([F-3]).
- `PlaybackState.currentQueueItemId` apunta al `QueueItem.id` de la pista inicial, no al `trackId`, para evitar ambigüedad cuando la misma pista aparece múltiples veces en la cola ([F-2]).
- Si la pista inicial es PODCAST y existe `PlaybackProgress.positionMs > 0` → la reproducción comienza desde ese `positionMs`. Para tipos `MUSIC` y `UNKNOWN` siempre desde 0 ms.
- Construir una nueva cola destruye la cola anterior (`QueueItem` se purga y se reconstruye en una única transacción). Antes de destruir, si había un PODCAST en progreso en la sesión anterior, su `PlaybackProgress` se persiste.
- La transición de estado es `IDLE/STOPPED/PLAYING/PAUSED → PREPARING → PLAYING`. Debe alcanzar `PLAYING` en tiempo sub-segundo ([RNF-02]).
- Al iniciar la reproducción, el Oyente navega automáticamente a la pantalla de reproducción completa (Full Player). La navegación se dispara al pasar a `PREPARING`, no al alcanzar `PLAYING`, para que el Oyente vea el estado de carga sin permanecer en la pantalla de lista.
- `PlaybackSource.AdHoc` (lista explícita de `trackIds`) está soportado en el contrato técnico (`TRG-PLAY-01`). El gesto de UI para la selección múltiple no está definido en este sprint; se documenta como gap conocido de UI para el análisis arquitectónico.
- No se persiste qué contexto fue seleccionado como dato comportamental. Solo se persiste el estado operativo de la cola (`QueueItem`, `PlaybackState`, `PlaybackProgress`) (CT-02 / [RNF-07] / Invariante 3).

### Interfaz

Esta historia se manifiesta en múltiples pantallas de navegación: vista de álbum, vista de artista, vista de género y vista de playlist. El punto de entrada es consistente en todas: tocar una pista de la lista.

Cada vista de contexto expone adicionalmente un botón "Reproducir en aleatorio" accesible sin scroll, que construye la misma cola con `startShuffled = true`.

Al iniciar la reproducción, el Oyente navega automáticamente a la pantalla de reproducción completa (Full Player), donde puede ver la carátula, los controles de transporte completos y el estado de la cola activa.

#### Detalle de Interfaz de Usuario

- **Diseño general:** Cada vista de contexto (álbum, artista, género, playlist) presenta una lista de pistas. En el encabezado o barra de herramientas de la vista se ubica el botón "Reproducir en aleatorio". Cada ítem de pista en la lista es interactivo para iniciar la reproducción al ser tocado.
- **Campos y controles:** Botón "Reproducir en aleatorio" (icono shuffle + etiqueta). Cada ítem de la lista de pistas actúa como control de inicio de reproducción al recibir el tap del Oyente.
- **Flujo de navegación visual:** El Oyente está en una vista de contexto (ej. álbum) → toca una pista → el sistema inicia `PREPARING` y navega automáticamente a la pantalla de reproducción completa (Full Player) → el audio comienza en tiempo sub-segundo → el Oyente ve la carátula de la pista actual, el título, los controles de transporte y el estado de la cola. Alternativa: el Oyente toca "Reproducir en aleatorio" → misma secuencia con cola permutada.
- **Mensajes y feedback:** Si no hay pistas reproducibles (`ERR_EMPTY_PLAYABLE_QUEUE`), se muestra un aviso efímero no bloqueante al Oyente. La transición a la pantalla de reproducción completa debe ser fluida y emular los estándares de interacción de aplicaciones de streaming modernas (SDD §2.1 / Apalancamiento 4). Las pistas omitidas por error (`UNSUPPORTED` / `MISSING`) generan un aviso efímero no bloqueante sin detener el flujo.

### Sistemas Externos

Ninguno. La operación es 100% local: lee del Catálogo Room/SQLite, persiste la cola y el estado de sesión en Room, y emite audio a través de las APIs de audio estándar del SO. No hay integración con red, servidores ni APIs remotas (Invariante 1 / CT-01).

### Preview de Interfaz

**Preview:** [`US-013.preview.md`](./US-013.preview.md) | **Formato:** Mermaid (diagrama de flujo de navegación) — a generar en análisis arquitectónico.

---

## Contexto y Referencias

**Épica:** EPIC-04 — Continuidad del Sonido (Motor de Reproducción)
**Requisitos funcionales:** [RF-07] Decodificación y Emisión Continua | [RF-08] Gestión de Cola Multimodal
**Requisitos no funcionales:** [RNF-02] Latencia de reproducción sub-segundo | [RNF-04] Supervivencia ante el SO | [RNF-05] Restauración de estado <2s
**Restricciones transversales:** CT-01 (air-gapped) | CT-02 (cero datos comportamentales) | CT-08 (interfaz responsiva) | CT-10 (degradación grácil ante fallos) | CT-11 (portabilidad sobre APIs estándar)
**Contrato técnico:** `TRG-PLAY-01` (`PlayerCommand.PlayContext`) | `PlaybackSource` (Album/Artist/Genre/PlaylistRef/AdHoc) | `QueueItem` (doble orden [F-3]) | `PlaybackState` (singleton) | `PlaybackProgress` (PODCAST) | `DomainError.EmptyPlayableQueue`
**Arquitectura:** `PlayContextUseCase` → `PlaybackController` → `PlaybackService` (C-02) → `SonusPlayer` + `QueueManager` → `SessionRepository` → C-03 (Room)
**Referencia docs:** `docs/architecture/architecture_blueprint.md` | `docs/architecture/interfaces_contract.md` §2.3 | `docs/architecture/domain_and_state_model.md` §5.1
**Historias relacionadas:** US-014 (play/pausa) | US-015 (siguiente/anterior) | US-016 (seek) | US-017 (detener) | US-018 (modo repetición) | US-019 (shuffle reversible) | US-020 (encolar pistas) | US-021 (remover de cola) | US-022 (reordenar cola) | US-023 (observar now-playing) | US-024 (reanudación podcast) | US-010 (navegación taxonómica — origen de los contextos)
**Lecciones aprendidas:** La cola usa doble orden desde su construcción para que la reversibilidad del shuffle ([F-3]) sea posible sin reconstruirla. El puntero `currentQueueItemId` apunta a `QueueItem.id` (no a `trackId`) para resolver la ambigüedad cuando la misma pista aparece múltiples veces ([F-2]). La navegación a la pantalla completa se dispara al entrar en `PREPARING`, no al alcanzar `PLAYING`, para que el Oyente vea progreso visual desde el primer instante. `PlaybackSource.AdHoc` está en el contrato técnico pero su gesto de UI (multi-selección) es un gap conocido para el análisis arquitectónico.

---

## Definición de Terminado (Inicial)

- [ ] Tocar una pista en la vista de álbum construye la cola con todas las pistas del álbum y comienza la reproducción desde la pista tocada en tiempo sub-segundo ([RNF-02])
- [ ] Tocar una pista en la vista de artista construye la cola con todas las pistas del artista en el orden del catálogo
- [ ] Tocar una pista en la vista de género construye la cola con todas las pistas del género en el orden del catálogo
- [ ] Tocar una pista en la vista de playlist construye la cola con las pistas de la playlist en su orden subjetivo (`position`)
- [ ] El botón "Reproducir en aleatorio" está disponible en todas las vistas de contexto y construye la cola con `startShuffled = true`
- [ ] Al iniciar la reproducción, el Oyente navega automáticamente a la pantalla de reproducción completa al entrar en `PREPARING`
- [ ] La cola se persiste en `QueueItem` con doble orden (`originalPosition` / `playbackPosition`) en una única transacción ([F-3] / [F-8])
- [ ] `PlaybackState.currentQueueItemId` apunta al `QueueItem.id` de la pista inicial ([F-2])
- [ ] Si la pista inicial es PODCAST con `PlaybackProgress.positionMs > 0` → la reproducción comienza desde esa posición, no desde 0 ms
- [ ] Si no hay pistas `AVAILABLE` en el contexto → aviso no bloqueante al Oyente (`ERR_EMPTY_PLAYABLE_QUEUE`), sin entrar en `PREPARING` ni alterar la sesión activa anterior
- [ ] Construir una nueva cola preserva el `PlaybackProgress` del PODCAST en progreso antes de destruir la cola anterior
- [ ] Pistas `UNSUPPORTED` o `MISSING` se saltan automáticamente al alcanzarlas, con aviso efímero al Oyente, sin detener el flujo ([RF-09] / Invariante 6)
- [ ] El hilo principal no ejecuta I/O; la construcción de la cola y el inicio del reproductor corren fuera del hilo principal (CT-08 / [RNF-03])
- [ ] No se persiste dato comportamental alguno sobre el contexto seleccionado (CT-02 / [RNF-07] / Invariante 3)
- [ ] No hay llamadas de red ni permisos de internet involucrados (CT-01 / Invariante 1)
