# Historia de Usuario

**Como** El Oyente,
**Quiero** encontrar mi sesión donde la dejé cuando Android cierra Sonus,
**Para** seguir escuchando con un toque, sin buscar de nuevo la pista, la posición ni la cola.

## Descripción

Sonus ya guarda la cola, los modos y la pista actual, pero no los recupera: tras un cierre se abre sin sesión. Además, mientras suena música no guarda la posición. Esta historia guarda la posición cada pocos segundos y restaura la sesión al abrir Sonus, siempre sin sonar.

En esta historia:

- **Sesión guardada:** la pista actual, su posición, la cola con sus dos órdenes, la repetición, el aleatorio y si estaba en pausa o detenida.
- **Sesión cargada:** la que Sonus muestra y puede reproducir.
- **Restaurar:** cargar la sesión guardada sin reproducirla.

**Limitación conocida:** una cola terminada se guarda igual que una detenida, así que vuelve como detenida (Escenario 5).

---

## Criterios de Aceptación

### Escenario 1: Android cierra Sonus mientras suena música

- **Dado** que una pista lleva sonando más de 10 segundos sin que el Oyente toque nada
- **Cuando** Android cierra Sonus y el Oyente lo abre desde su icono
- **Entonces** en menos de 2 segundos la biblioteca muestra la barra inferior con esa pista en pausa, como máximo 10 segundos antes de lo último que sonó, y no suena nada

### Escenario 2: Continuar la sesión restaurada

- **Dado** que se restauró una sesión en pausa o detenida
- **Cuando** el Oyente pulsa "Reproducir"
- **Entonces** la pista suena desde la posición mostrada, salvo en los casos de la RN-08, y la cola sigue en el orden que tenía

### Escenario 3: Cola y modos

- **Dado** que la cola tenía el aleatorio activo, la repetición en "Toda la cola", y pistas encoladas, quitadas y movidas
- **Cuando** Sonus se cierra y se vuelve a abrir
- **Entonces** "Cola" muestra las mismas pistas en el mismo orden, con la misma pista actual y los mismos modos, y desactivar el aleatorio recupera el orden original

### Escenario 4: Sesión en pausa o detenida

- **Dado** que la sesión estaba en pausa o detenida desde hacía 1 segundo o más
- **Cuando** Sonus se cierra y se vuelve a abrir
- **Entonces** vuelve en el mismo estado, con la pista y la posición exactas

### Escenario 5: Cola terminada

- **Dado** que la cola había terminado
- **Cuando** Sonus se cierra y se vuelve a abrir
- **Entonces** la sesión aparece detenida en 0:00 de la pista en la que terminó, y "Reproducir" la inicia

### Escenario 6: Detener y volver a reproducir

- **Dado** que el Oyente detuvo la sesión, volvió a pulsar "Reproducir" y la pista lleva sonando más de 10 segundos
- **Cuando** Android cierra Sonus y el Oyente lo abre
- **Entonces** la sesión aparece en pausa, no detenida, con el margen del Escenario 1

### Escenario 7: Volver a la pantalla en la que estaba

- **Dado** que la reproducción completa o "Cola" estaba abierta cuando Android cerró Sonus en segundo plano
- **Cuando** el Oyente vuelve y Android recupera esa pantalla
- **Entonces** la ve con la sesión restaurada, sin pasar por la biblioteca. Si no hay nada que restaurar, ve la biblioteca

### Escenario 8: Volver con Sonus todavía abierta

- **Dado** que la sesión estaba en pausa o detenida, y Android cerró solo la reproducción mientras Sonus estaba en segundo plano
- **Cuando** el Oyente vuelve a Sonus
- **Entonces** la sesión se restaura igual, en la pantalla en la que estaba

### Escenario 9: Quitar Sonus de recientes

- **Dado** que hay una sesión
- **Cuando** el Oyente quita Sonus de recientes y lo vuelve a abrir
- **Entonces** si la reproducción seguía, ve la sesión que está sonando, sin cortes ni retrocesos; si se había cerrado, ve la sesión restaurada

### Escenario 10: Tocar la notificación después del cierre

- **Dado** que Android cerró Sonus y su notificación sigue visible
- **Cuando** el Oyente la toca fuera de sus botones
- **Entonces** se abre la reproducción completa con la sesión restaurada, sin sonar, "atrás" lleva a la biblioteca y la notificación antigua se retira. Si no hay nada que restaurar, se abre la biblioteca

### Escenario 11: La pista actual ya no se puede reproducir

- **Dado** que la pista de la sesión guardada salió de la biblioteca o está marcada como no reproducible
- **Cuando** se restaura la sesión
- **Entonces** la pista actual es la que indica la RN-06, en el mismo estado de pausa o detenida y sin heredar la posición de la anterior

### Escenario 12: Nada que restaurar

- **Dado** que nunca se reprodujo nada, la cola quedó vacía o todas sus pistas salieron de la biblioteca o están marcadas
- **Cuando** el Oyente abre Sonus
- **Entonces** ve la biblioteca sin barra inferior y sin ningún error

### Escenario 13: Reproducir otra cosa enseguida

- **Dado** que Sonus se acaba de abrir y la sesión todavía se está restaurando
- **Cuando** el Oyente toca una pista de un álbum
- **Entonces** suena esa pista con su cola, y la sesión anterior no aparece ni la reemplaza después

---

## Reglas de Negocio

- **RN-01 [Guardado mientras suena]:** Mientras una pista suena, de cualquier tipo, la sesión se guarda cada 10 segundos. El plazo empieza de nuevo cuando la pista empieza, se reinicia o se reanuda. No se guarda en pausa, detenida ni durante una ráfaga de toques. En un podcast, la posición de la sesión y el punto de escucha se guardan juntos, con las reglas de US-024 para el punto.
- **RN-02 [Los demás guardados siguen]:** Pausar, buscar, detener, cambiar de pista, cambiar la cola o los modos, y las interrupciones guardan en el momento, como hoy.
- **RN-03 [Estado guardado]:** Desde que el Oyente pide que suene una pista, la sesión queda guardada como en pausa, aunque antes estuviera detenida o la cola hubiera terminado. Una sesión que sonaba, se preparaba o estaba interrumpida vuelve en pausa.
- **RN-04 [Nunca suena sola]:** Restaurar no reproduce, no calla a otras aplicaciones, no muestra la notificación ni cambia la sesión guardada, salvo por la RN-06, la RN-07 y una posición corregida por la RN-08. La notificación aparece cuando una pista va a sonar (US-025).
- **RN-05 [Cuándo se restaura]:** Cada vez que Sonus pasa a estar visible sin sesión cargada, sin importar por qué se cerró: Android, un cierre forzado, un fallo, una actualización, reiniciar el dispositivo o quitarla de recientes. Con una sesión cargada no se hace nada.
- **RN-06 [Pista que falta]:** Si la pista actual salió de la biblioteca o está marcada (US-029), se restaura la siguiente reproducible en el orden en que suena la cola. Si no hay ninguna después, la primera reproducible de la cola, sin importar la repetición. Si no hay ninguna, Sonus se abre sin sesión. La nueva empieza en 0:00 o, si es un podcast, en su punto de escucha. No hay aviso.
- **RN-07 [Archivo que falla después]:** Si el archivo no se puede leer aunque su pista figure como disponible, se aplican las reglas de US-029 si la sesión está en pausa: la siguiente queda en pausa, con su aviso, y si fallan todas la cola termina. Si está detenida, el archivo se comprueba al retomarla (US-017).
- **RN-08 [Posición]:** Una sesión en pausa en el final exacto vuelve ahí, y "Reproducir" se comporta como el fin natural de la pista (US-016). Si la posición guardada es mayor que la duración, porque el archivo cambió, la pista vuelve en 0:00. Si el archivo no permite saltar (US-016), se reproduce desde 0:00; en pausa ya se ve en 0:00.
- **RN-09 [En menos de 2 segundos]:** Desde que se abre Sonus hasta que la sesión se ve y "Reproducir" responde ([RNF-05]). Mientras tanto la biblioteca se puede usar, y ninguna pantalla muestra que no hay sesión.
- **RN-10 [Manda el Oyente]:** Si el Oyente reproduce otra cosa mientras se restaura, vale lo último que pidió; si ese contenido no se puede reproducir, la restauración continúa. Si encola una pista, se añade a la cola restaurada; si al final no hay sesión, aparece el aviso de US-020, "Reproduce algo primero para poder añadir pistas a la cola".
- **RN-11 [Fallos al guardar o leer]:** Si no se puede guardar, la reproducción sigue y se intenta en el siguiente guardado. Si no se puede leer, Sonus muestra la biblioteca sin sesión, aunque se estuviera volviendo a otra pantalla, y conserva lo guardado. En ningún caso hay un mensaje.
- **RN-12 [Sin datos de comportamiento]:** Hay una sola sesión guardada, que se reemplaza. No se registran cierres, fechas ni sesiones anteriores ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [030.preview.txt](./030.preview.txt). No hay pantallas, controles ni textos nuevos.

| Superficie | Al restaurar |
|---|---|
| Biblioteca y "Carpetas fuente" | Aparece la barra inferior, con "Reproducir" y el progreso guardado |
| Reproducción completa | La pista, la posición, los modos, y "En pausa" o "Detenido" |
| "Cola" | Las pistas en su orden, con la actual señalada |
| Notificación y pantalla de bloqueo | Nada hasta que una pista vaya a sonar |

- **Vacío:** sin nada que restaurar, no hay barra inferior.
- **Carga:** no hay indicador. La biblioteca se ve sin la barra hasta que esta aparece; la reproducción completa y "Cola" se ven sin datos ni controles, y sin el texto "Inactivo".
- **Error:** no hay mensajes nuevos.
- **Éxito:** no hay aviso: la pista en pausa o detenida ya lo muestra.

---

## Alcance y Continuidad

**Extiende:** el guardado de la sesión de US-013 a US-022 y US-027, el guardado periódico de US-024 y el comportamiento tras un cierre de US-025.

**Fuera de alcance:**

- Retomar desde los auriculares o los controles del sistema con Sonus cerrada. US-026 lo dejó para esta historia; el PO decidió separarlo en otra, todavía sin crear. Hasta entonces, esos botones no reproducen nada (US-025, Escenario 8; US-026, Escenario 10)
- Reproducir automáticamente al abrir Sonus o al encender el dispositivo
- Distinguir una cola terminada de una detenida después de un cierre
- Guardar varias sesiones o un historial
- Impedir que Android cierre Sonus (US-025)

**Historias relacionadas:** US-013 a US-029, ya implementadas.

**Referencias:** EPIC-05, Release 1.0 | [RF-14] | [RNF-05], [RNF-07] | CT-02, CT-04, CT-08, CT-10 | SDD §4.2, Perturbación 3; Invariantes 2, 3 y 6 | ADR-007 | `TRG-ENV-05`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Datos guardados (`PlaybackState`, `QueueItem`) | Existen, con los dos órdenes y los modos, pero al purgar la pista actual se pierde su lugar | Extender (RN-06) |
| Guardado ante cada acción (`SessionPersistenceCoordinator`) | Existe | Conservar |
| Guardado periódico | Solo el punto de escucha de los podcasts, cada 10 s (`ListeningPointCoordinator`) | Extender a la sesión y a toda pista (RN-01) |
| Estado al volver a sonar | No se guarda: `resumeStatus` sigue en `STOPPED` después de detener y reproducir | Construir (RN-03) |
| Cargar la cola guardada (`SonusPlayer.prepareAndPlayCurrentSession`) | Existe, pero siempre reproduce, y vuelve a barajar con el aleatorio activo (`TrackShuffleCoordinator.onQueueLoaded`) | Cargar sin sonar y con el orden guardado |
| Pista actual eliminada | Toma la primera de la cola con la posición de la eliminada | Corregir (RN-06) |
| Restaurar al abrir | No existe: `RestoreSessionUseCase` solo está en el blueprint | Construir |
| Volver a la pantalla anterior | `SonusAppViewModel.hasLostSession` lleva a la biblioteca si no hay sesión | Esperar a la restauración |
| Tocar la notificación tras un cierre | `resolvePlayerRequest` lleva a la biblioteca si no hay sesión | Esperar a la restauración |
| Barra inferior | Aparece sola con cualquier sesión (`toMiniPlayerUiState`) | Reutilizar |

**Avisos para el desarrollo:**

- `PlaybackState.currentQueueItemId` no es una clave foránea: al purgar una pista queda apuntando a una fila que no existe, y con ella se pierde su lugar en la cola. Hay que conservarlo para cumplir la RN-06.
- La purga también deja huecos en los dos órdenes de la cola.
- La cola guardada puede estar vacía, con el puntero en `NULL` (US-021), y `originalPosition` puede ser el orden que hizo el Oyente (US-022).
- El motor necesita que el servicio esté iniciado, y sin sonar no está en primer plano: Android puede cerrarlo de nuevo en segundo plano (Escenario 8).
- Un botón de una notificación antigua también inicia el servicio. No debe restaurar ni reproducir.
- La duración de la biblioteca y la del reproductor pueden diferir en milisegundos (RN-08).
- `allowBackup` está activo: una copia restaurada en otro dispositivo puede traer una sesión sin acceso a sus archivos.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| SDD §4.2, Perturbación 3 | Restaura el último estado "y notifica al Oyente" | No hay aviso: basta con mostrar la sesión |
| `interfaces_contract.md`, `TRG-ENV-05` | Restaura al reiniciar la aplicación | También al volver a Sonus sin sesión cargada (RN-05). Se añaden la pista que falta y la cola terminada |
| `interfaces_contract.md`, `TRG-OBS-01` | Si el sistema cerró Sonus, tocar la notificación abre la biblioteca | Abre la reproducción completa con la sesión restaurada; la biblioteca, solo si no hay nada que restaurar |
| `interfaces_contract.md`, `TRG-PLAY-01` y `TRG-PLAY-02` | No dicen qué se guarda al empezar a sonar o al retomar | La sesión queda guardada como en pausa (RN-03) |
| `domain_and_state_model.md` §2 y §4 (`ResumeStatus`) | `STOPPED`: sesión cerrada por el Oyente | También la cola terminada. `PAUSED` incluye la sesión que sonaba |
| `domain_and_state_model.md` §5.1 | La restauración parte de la terminación forzada. Al quitar Sonus de recientes en pausa, queda en `IDLE` | Se restaura en ambos casos al volver a abrir. Falta el guardado cada 10 segundos |
| `architecture_blueprint.md` §3 y ADR-007 | `RestoreSessionUseCase`, invocado por el servicio al arrancar; persistencia periódica del estado; en pausa, la sesión se pierde | Se documenta lo que se construya, y se retira esa consecuencia. El arranque del servicio por sí solo no restaura |
| `requirements_specification.md`, [RF-14] y [RNF-05] | Estado exacto y posición en milisegundos tras un cierre forzado | Exactos si la sesión no sonaba. Si sonaba, hasta 10 segundos antes (Escenario 1) |
| `interfaces_contract.md` §2.3, introducción | El guardado cada 10 segundos no toca el resto de la sesión, y es solo para podcasts | Guarda la sesión de toda pista (RN-01) |
| `interfaces_contract.md`, `TRG-QUEUE-01`, y US-020 | Sin cola cargada en el motor, no se encola | Durante la restauración se espera a que termine (RN-10) |
| `interfaces_contract.md`, `TRG-PLAY-02`, y US-017, RN-04 | Si la pista actual falta y ninguna la sigue, sin repetición la cola termina | Al restaurar, se vuelve a la primera reproducible (RN-06). Con Sonus abierta no cambia |
| `domain_and_state_model.md` §3 | Al purgar la pista actual, el puntero queda en `NULL`, y los órdenes no tienen huecos ([F-8]) | Se conserva el lugar de la pista para hallar la siguiente (RN-06). Hoy la purga no cumple ninguna de las dos |
| US-025, Escenario 8, RN-05 y RN-06 | Tras un cierre, tocar la notificación abre la biblioteca sin sesión | Escenario 10. No se edita aquella |
| US-024, RN-06 | El guardado periódico solo cambia el punto de escucha | También guarda la sesión (RN-01) |
