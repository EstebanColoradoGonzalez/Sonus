# Historia de Usuario

**Como** El Oyente,
**Quiero** que la música siga sonando con la pantalla apagada o mientras uso otras aplicaciones, con una notificación que muestre qué suena y me lleve a Sonus,
**Para** escuchar sin cortes y volver al reproductor con un toque.

## Descripción

Sonus ya reproduce en un servicio en primer plano, con la notificación automática del componente de medios (US-013). Esta historia lo completa: mantiene el audio con la pantalla apagada, muestra en la notificación los datos de la biblioteca, la identifica como de Sonus, abre el reproductor al tocarla y evita un cierre inesperado cuando ninguna pista llega a sonar.

**Limitación conocida:** Android, y sobre todo MIUI y HyperOS, puede cerrar Sonus aunque esté sonando ([Restricción 5] del SDD). Esta historia reduce esa posibilidad, pero no la elimina. Recuperar la sesión después pertenece a US-030.

---

## Criterios de Aceptación

### Escenario 1: Pantalla apagada

- **Dado** que una cola suena, con el dispositivo sin cargar
- **Cuando** el Oyente apaga la pantalla y no toca el dispositivo durante 30 minutos
- **Entonces** el audio no se corta y las pistas avanzan solas según el modo de repetición y el aleatorio

### Escenario 2: Usar otras aplicaciones

- **Dado** que una pista suena
- **Cuando** el Oyente va a la pantalla de inicio o abre otra aplicación que no emite audio
- **Entonces** el audio no se corta y la notificación de Sonus está visible

### Escenario 3: Qué muestra la notificación

- **Dado** que hay una sesión con la notificación visible
- **Cuando** el Oyente la mira
- **Entonces** ve el icono de Sonus, y el mismo título y artista que en la pantalla de reproducción completa, con "Sin título" o "Sin artista" si faltan

### Escenario 4: Cambio de pista

- **Dado** que la notificación muestra la pista actual
- **Cuando** empieza a sonar otra, sola o por orden del Oyente
- **Entonces** la notificación muestra el título y el artista de la nueva en menos de 500 ms desde que suena, y no conserva ningún dato ni carátula de la anterior. Las pistas que se omiten o se saltan sin sonar no aparecen en ella

### Escenario 5: Tocar la notificación

- **Dado** que hay una sesión con la notificación visible
- **Cuando** el Oyente toca la notificación fuera de sus botones
- **Entonces** se abre la pantalla de reproducción completa con la pista actual, sin cortar ni reiniciar el audio, y "atrás" lleva a donde indica la RN-05

### Escenario 6: Tocarla durante un escaneo

- **Dado** que una pista suena y el aviso de un escaneo está en pantalla, con el progreso, el resumen o el error (US-009)
- **Cuando** el Oyente toca la notificación
- **Entonces** Sonus se muestra con ese aviso y no abre el reproductor, tampoco al cerrarlo

### Escenario 7: En pausa en segundo plano

- **Dado** que la sesión está en pausa y la aplicación en segundo plano
- **Cuando** el Oyente mira la notificación
- **Entonces** sigue visible y puede descartarla deslizándola, lo que equivale a detener (US-017)

### Escenario 8: Android cierra Sonus en pausa

- **Dado** que la sesión estaba en pausa y Android cerró Sonus en segundo plano
- **Cuando** el Oyente usa la notificación, si sigue visible
- **Entonces** tocarla abre la biblioteca sin sesión, pulsar sus botones no reproduce nada, y en ningún caso aparece un error ni el aviso de que Sonus se cerró

### Escenario 9: Quitar Sonus de recientes

- **Dado** que hay una sesión
- **Cuando** el Oyente quita Sonus de las aplicaciones recientes
- **Entonces** si una pista suena o se prepara para sonar, la reproducción sigue con su notificación; en los demás casos, el servicio se cierra y la notificación desaparece

### Escenario 10: Ninguna pista llega a sonar

- **Dado** que todas las pistas de un álbum figuran como disponibles, pero sus archivos están dañados o ya no existen
- **Cuando** el Oyente reproduce el álbum y espera 30 segundos, con Sonus en pantalla o en segundo plano
- **Entonces** Sonus no se cierra, la cola queda terminada (US-015), no queda notificación y se puede reproducir otro álbum con normalidad

### Escenario 11: Sin permiso de notificaciones

- **Dado** que el Oyente no concedió el permiso de notificaciones (US-001)
- **Cuando** reproduce una pista y apaga la pantalla o usa otra aplicación
- **Entonces** el audio suena igual que con el permiso, y Sonus no muestra errores ni vuelve a pedirlo

---

## Reglas de Negocio

- **RN-01 [Procesador activo solo al sonar]:** Sonus pide a Android mantener activo el procesador mientras una pista suena o se prepara para sonar, también si el sistema la silencia un momento y va a continuar sola, como en una llamada. En pausa, detenida, con la cola terminada o sin sesión, no lo pide. Nunca pide mantener activa la red (Invariante 1).
- **RN-02 [Cuándo hay notificación]:** Aparece cuando una pista va a sonar y permanece en pausa y con la cola terminada. Si ninguna pista de la cola llegó a sonar, no queda notificación (Escenario 10). Se retira al detener, al descartarla y al cerrarse la sesión (US-017, US-021).
- **RN-03 [Mismos datos que el reproductor]:** El título y el artista salen de la biblioteca, no de las etiquetas del archivo, y coinciden siempre con los de la pantalla de reproducción completa, también durante una ráfaga de "Siguiente" o "Anterior", si un escaneo cambia los datos de la pista o si esta se eliminó de la biblioteca (US-023, RN-09). "Sin título" y "Sin artista" solo se muestran: no se guardan (Invariante 4).
- **RN-04 [Carátula]:** Si el componente de medios ya entrega la carátula incluida en el archivo, se muestra. Si no hay, la notificación se ve sin carátula, sin imagen inventada. No se guarda ninguna.
- **RN-05 [Destino al tocarla]:**

  | Dónde estaba Sonus | Qué se ve | "Atrás" lleva a |
  |---|---|---|
  | Cerrada, o hay que abrirla de nuevo | Reproducción completa | Biblioteca |
  | Biblioteca o "Carpetas fuente" | Reproducción completa | Esa misma pantalla |
  | Reproducción completa | La misma, sin duplicarse | Donde llevaba antes |
  | "Cola" | Reproducción completa | Donde llevaba antes desde ella |
  | Biblioteca o "Carpetas fuente", con el aviso de un escaneo encima | El aviso (Escenario 6) | Sin cambios |
  | Cerrada por Android, sin sesión (Escenario 8) | Biblioteca, estuviera donde estuviera | Fuera de Sonus |

  Tocarla varias veces seguidas da el mismo resultado que una. Volver a Sonus después desde su icono o desde recientes no abre el reproductor por sí solo.
- **RN-06 [Pausa prolongada]:** En pausa, Sonus no impide que Android cierre el servicio. No se retiene, porque gastaría recursos sin que suene nada. Hasta US-030, la sesión cerrada no se puede retomar.
- **RN-07 [Nada se inicia solo]:** Sonus no reproduce por sí solo después de que Android lo cierre ni al encender el dispositivo.
- **RN-08 [Canal propio]:** En los ajustes de Android, las notificaciones de reproducción aparecen en un único canal, "Reproducción", que no emite sonido ni vibración. Al actualizar Sonus, el canal anterior, "Está sonando", desaparece.
- **RN-09 [Sin datos de comportamiento]:** La notificación no registra qué se escucha ni cuándo se usa ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [025.preview.txt](./025.preview.txt). Android dibuja la notificación: la disposición, los colores y la barra cambian según la versión y el fabricante.

| Elemento | Contenido |
|---|---|
| Icono pequeño | Silueta de Sonus de un solo color |
| Título | El de la pista, o "Sin título" |
| Texto | El artista, o "Sin artista" |
| Carátula | La del archivo, si está disponible (RN-04) |
| Botones y progreso | Los actuales. Cambiarlos pertenece a US-026 |
| Nombre del canal | "Reproducción" |

- **Vacío:** sin sesión no hay notificación.
- **Carga:** mientras una pista se prepara, la notificación no muestra ningún aviso propio.
- **Error:** no hay mensajes nuevos.

Las pantallas de Sonus no cambian.

---

## Alcance y Continuidad

**Extiende:** el servicio y la notificación de US-013, su retiro (US-017) y la navegación al reproductor (US-023).

**Fuera de alcance:**

- Botones y órdenes de la notificación, la pantalla de bloqueo y los auriculares (US-026)
- Respuesta a llamadas, a otras aplicaciones de audio y a la desconexión de los auriculares (US-027, US-028)
- Avisar de las pistas omitidas (US-029)
- Guardado periódico y restauración de la sesión (US-030)
- Carátula en la biblioteca, la barra inferior y la pantalla de reproducción completa (US-040)
- Guiar al Oyente para quitar las restricciones de batería de MIUI o HyperOS, por decisión del PO

**Historias relacionadas:** US-001 (permiso), US-013, US-015, US-017, US-021 y US-023, ya implementadas.

**Referencias:** EPIC-05, Release 1.0 | [RF-13] | [RNF-04], [RNF-06], [RNF-07] | CT-01, CT-02, CT-03, CT-10, CT-11 | ADR-002, ADR-007 | `TRG-PLAY-01`, `TRG-PLAY-06`, `TRG-OBS-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Servicio de reproducción y permisos (`PlaybackService`, manifiestos) | Existe | Reutilizar |
| Notificación | Automática de Media3 1.4.1, con su icono y su canal "Está sonando" | Icono y canal propios |
| Retiro al detener (`onUpdateNotification`, `SessionClosure`) | Existe | Sin cambios |
| Servicio al quitar de recientes (`onTaskRemoved`) | Existe, sin probar en dispositivo | Comprobar |
| Procesador activo | No se pide (`setWakeMode`) | Construir |
| Título y artista | `SonusPlayer` y `Media3SkipEngine.insert` entregan solo la ruta del archivo; se ve lo que digan sus etiquetas | Entregar los de la biblioteca |
| Carátula | Media3 podría entregar la incluida en el archivo. Sin confirmar | Conservarla si aparece |
| Tocar la notificación | Sin destino: la `MediaSession` no tiene `sessionActivity` | Construir, con la navegación |
| Ninguna pista llega a sonar | Riesgo de cierre: `ServicePlaybackController.prepareAndPlay` usa `startForegroundService`, y `SonusPlayer` no prepara nada si la cola guardada está vacía | Corregir |
| Botones tras cerrarse el proceso | Sin definir: no hay sesión que retomar | Comprobar y corregir |

**Avisos para el desarrollo:**

- `:service:playback` no puede depender de `:app`, donde está `MainActivity`.
- `SonusNavHost.openPlayer` solo navega desde las pantallas principales, y el aviso de escaneo no es una ruta.
- La notificación refleja el motor, no lo que publica `NowPlayingPublisher`. Difieren durante las ráfagas y al comprobar pistas en silencio, y la pantalla vuelve a leer los datos en cada publicación. Entregarlos solo al cargar la cola no basta para la RN-03.
- Con todas las pistas dañadas, al terminar la cola el motor vuelve a preparar la última y falla otra vez.
- "Sin título" y "Sin artista" están en `:feature:player` y `:feature:library`, que el servicio no puede usar.
- Tras cerrarse el proceso, Android puede restaurar la reproducción completa o "Cola" sin sesión (RN-05).
- El permiso `WAKE_LOCK` ya llega a la aplicación por WorkManager, pero no está declarado en los manifiestos propios.
- La mayor parte solo se puede comprobar en un dispositivo, preferiblemente con HyperOS.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `architecture_blueprint.md` §3, C-02, y trazabilidad de [RF-13] | `PlaybackNotificationManager` construye la notificación | No existe: la construye Media3 y Sonus la configura |
| `architecture_blueprint.md` §1.2 e `interfaces_contract.md` §1.3, permisos | No mencionan `WAKE_LOCK` | Se usa para la RN-01. Es de instalación y no se pide al Oyente |
| `architecture_blueprint.md`, ADR-007 | La notificación requiere `POST_NOTIFICATIONS` | Android exime a las notificaciones multimedia, así que puede verse sin el permiso. Se confirma en un dispositivo |
| `interfaces_contract.md`, `TRG-PLAY-01` | No define qué pasa con el servicio si nada llega a sonar | La aplicación no se cierra y la cola queda terminada (Escenario 10) |
| `interfaces_contract.md` y `domain_and_state_model.md` §5.1 | No definen la pausa prolongada ni el toque en la notificación | RN-05 y RN-06 |
| US-009 (Escenarios 6 y 7) | No definen qué pasa al tocar la notificación con el aviso abierto | Se ve el aviso (Escenario 6). No se edita aquella |
| US-001 (Descripción y Escenario de negación) | Sin permiso, no hay controles en la notificación | Pueden verse igualmente. No se edita aquella |

**Sin cambiar aquí:** el blueprint nombra `RestoreSessionUseCase` y `MediaSessionCallback`, y `TRG-ENV-05` exige restaurar la sesión. No existen todavía: pertenecen a US-030 y US-026.
