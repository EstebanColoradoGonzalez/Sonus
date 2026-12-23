# Historia de Usuario

**Como** El Oyente,
**Quiero** que cada podcast continúe donde lo dejé, sin importar cómo lo dejé ni cómo vuelvo a él,
**Para** escuchar episodios largos por partes sin buscar a mano el punto en el que iba.

## Descripción

El punto de escucha es la posición en la que el Oyente dejó un podcast. Las historias US-013 a US-021 ya lo guardan y lo usan en parte. Esta historia lo completa: el punto también se guarda al cambiar de cola, mientras el podcast suena y cuando el sistema lo pausa; se borra cuando el podcast termina; y se usa también cuando la cola llega al podcast por sí sola.

**Limitación conocida:** hoy Sonus deja todas las pistas con tipo desconocido al escanearlas y el Oyente no puede cambiarlo. Hasta que pueda hacerlo (US-031), ninguna pista es un podcast y esta historia no tiene efecto visible: solo se puede comprobar con pruebas automatizadas o con datos preparados.

---

## Criterios de Aceptación

### Escenario 1: Cambiar de cola

- **Dado** que un podcast suena o está en pausa en 40:00
- **Cuando** el Oyente reproduce otro álbum, tocando una pista o con "Reproducir en aleatorio"
- **Entonces** la nueva cola suena y el punto de escucha del podcast es 40:00

### Escenario 2: Tocar en la biblioteca el podcast actual

- **Dado** que un podcast es la pista actual en 40:00, sonando, en pausa o detenido
- **Cuando** el Oyente lo toca en su álbum
- **Entonces** se crea la cola del álbum y el podcast suena desde 40:00

### Escenario 3: La cola llega sola a un podcast

- **Dado** que un podcast tiene su punto de escucha en 40:00
- **Cuando** la reproducción llega a él sin que el Oyente lo pida, por cualquiera de las causas de la RN-02
- **Entonces** suena desde 40:00, sin que se oiga antes su comienzo, y desde que pasa a ser la pista actual la pantalla muestra esa posición

### Escenario 4: El podcast termina

- **Dado** que un podcast tiene un punto de escucha guardado
- **Cuando** suena hasta su final
- **Entonces** el punto se borra, la cola continúa según el modo de repetición y, la próxima vez que se reproduzca, el podcast empieza en 0:00

### Escenario 5: Repetir un podcast

- **Dado** que la repetición es "Una pista", o "Toda la cola" con el podcast como única pista reproducible
- **Cuando** el podcast termina
- **Entonces** vuelve a sonar desde 0:00

### Escenario 6: Dejarlo cerca del final

- **Dado** que un podcast de 60:00 va en 59:30
- **Cuando** el Oyente lo pausa, lo detiene, cambia de pista o cambia de cola
- **Entonces** el punto de escucha es 59:30: solo llegar al final cuenta como terminado

### Escenario 7: La aplicación se cierra mientras suena

- **Dado** que un podcast lleva sonando más de 10 segundos sin que el Oyente toque nada
- **Cuando** la aplicación se cierra de forma forzada
- **Entonces** el punto de escucha guardado está como máximo 10 segundos antes de lo último que sonó

### Escenario 8: El sistema interrumpe el audio

- **Dado** que un podcast suena en 40:00
- **Cuando** el sistema lo hace callar, por una llamada, otra aplicación de audio o la desconexión de los auriculares
- **Entonces** el punto de escucha pasa a ser 40:00 en ese momento

### Escenario 9: Empezar de nuevo

- **Dado** que un podcast suena en 40:00
- **Cuando** el Oyente pulsa "Anterior"
- **Entonces** suena desde 0:00 y su punto sigue siendo 40:00 (US-015), hasta que se cumpla una de estas condiciones:

| Qué pasa después | Punto de escucha |
|---|---|
| Lo deja, o el sistema lo interrumpe, a 3 segundos o menos | 40:00 |
| Lo deja, o el sistema lo interrumpe, después de 3 segundos | Donde quedó |
| El Oyente pausa o busca una posición | Esa posición (US-014, US-016) |
| Suena 10 segundos desde el reinicio | La posición actual, por el guardado periódico |
| Termina | Se borra |

Lo mismo ocurre si lo reinicia "Siguiente" por ser la única pista reproducible con "Toda la cola" (US-018). Si el sistema lo interrumpe a 3 segundos o menos y luego sigue sonando, el punto continúa protegido.

### Escenario 10: El álbum no se puede reproducir

- **Dado** que un podcast suena
- **Cuando** el Oyente intenta reproducir un álbum sin pistas reproducibles
- **Entonces** el podcast sigue sonando y no cambia nada (US-013)

---

## Reglas de Negocio

- **RN-01 [Solo podcasts]:** Solo las pistas de tipo podcast tienen punto de escucha. La música y las de tipo desconocido empiezan siempre en 0:00 y nunca guardan uno. Sonus no deduce el tipo (Invariante 4).
- **RN-02 [Dónde empieza]:** Un podcast empieza en su punto de escucha, o en 0:00 si no tiene, en todos estos casos:

  | Origen | Casos |
  |---|---|
  | El Oyente | Lo toca en un álbum, es la primera de "Reproducir en aleatorio", llega desde otra pista con "Siguiente" o "Anterior", o quita la pista actual (US-021) |
  | La cola | Termina la pista anterior, la anterior falla, también al retroceder, "Toda la cola" vuelve al principio, o sustituye a una que ya no se puede reproducir al retomar la sesión |

  Reiniciarlo empieza en 0:00, como hasta ahora: "Anterior" a más de 3 segundos, sin otra pista a la que ir o con la cola terminada, y "Siguiente" si es la única reproducible con "Toda la cola". Retomar una sesión en pausa o detenida continúa en la posición de la sesión.
- **RN-03 [Cambiar de cola es abandonar]:** Reemplazar la cola guarda el punto con las mismas reglas que "Siguiente" (US-015 a US-017): no se guarda el final exacto, ni una pista que no llegó a sonar, ni un punto protegido por el Escenario 9. Con toques pendientes de "Siguiente" o "Anterior", se guarda el de la pista de partida. Si la sesión estaba detenida o la cola terminada, no hay nada nuevo que guardar.
- **RN-04 [Primero se guarda, después se lee]:** Si la nueva cola empieza por el mismo podcast, usa el punto recién guardado, no el anterior.
- **RN-05 [Terminado]:** Un podcast termina cuando suena hasta su final, también si el Oyente llega a él buscando una posición o retoma una sesión detenida en el final exacto. Entonces se borra su punto, estuviera protegido o no. En pausa sobre el final no ha terminado: conserva el último punto hasta que se reproduzca (US-016). Un fallo a mitad de la pista tampoco es terminar: conserva el último punto guardado.
- **RN-06 [Guardado periódico]:** Mientras un podcast suena, su punto se guarda cada 10 segundos. El plazo vuelve a empezar cuando el podcast empieza, se reinicia o se reanuda, así que nunca vence dentro de los 3 segundos protegidos por el Escenario 9. No se guarda en pausa ni durante una ráfaga de toques. Solo cambia el punto de escucha: guardar la sesión completa pertenece a US-030.
- **RN-07 [Lo terminado no reaparece]:** Ningún guardado pendiente puede volver a crear el punto de un podcast que terminó, ni cambiar el de una pista distinta de la que sonaba.
- **RN-08 [Un punto por podcast]:** Si el mismo podcast está varias veces en la cola, todas sus copias comparten el punto: al terminar una, la siguiente empieza en 0:00; al pasar de una a otra con "Siguiente", la otra empieza en el punto recién guardado.
- **RN-09 [Punto fuera de rango]:** Si el punto guardado es igual o mayor que la duración, porque el archivo cambió, el podcast empieza en 0:00.
- **RN-10 [Fuera de la biblioteca]:** Al salir un podcast de la biblioteca se borra su punto. Si todavía suena, deja de guardarse, sin errores ni cortes.
- **RN-11 [Sin datos de comportamiento]:** Se guarda una sola posición por podcast, que se reemplaza. No se registran fechas, tiempos de escucha ni episodios terminados ([RNF-07] / Invariante 3).
- **RN-12 [La música no cambia]:** El paso automático entre pistas sin punto de escucha sigue sin pausas. Al pasar a un podcast con punto, el audio comienza en menos de 1 segundo ([RNF-02]).
- **RN-13 [Archivo que no permite saltar]:** Si el archivo de un podcast no permite buscar una posición (US-016), empieza siempre en 0:00 y su punto no se guarda ni se usa.

---

## Interfaz

No cambia: no hay controles, textos ni avisos nuevos, y por eso no hay boceto.

- La pantalla completa y la barra inferior muestran desde el primer momento la posición en la que empieza el podcast.
- Para empezarlo de nuevo se usa "Anterior" o la barra de progreso.

---

## Alcance y Continuidad

**Extiende:** el punto de escucha de US-013 a US-021. Completa el Escenario 8 de US-013, aplazado hasta esta historia.

**Fuera de alcance:**

- Marcar una pista como podcast (US-031) o reconocerla al escanear
- Reproducir desde la pestaña "Podcasts" o la búsqueda: hoy solo se puede desde un álbum (US-013)
- Restaurar la sesión tras un cierre forzado (US-030)
- Cambiar qué hace el reproductor ante una llamada o al desconectar los auriculares, y guardar entonces la sesión (US-027, US-028). Aquí solo se guarda el punto
- Mostrar el punto o el avance en las listas, velocidad de reproducción y lista de episodios terminados

**Historias relacionadas:**

- **US-013 a US-021:** prerrequisitos, ya implementados
- **US-027 y US-028:** amplían la respuesta a las interrupciones; el punto ya quedará guardado
- **US-030:** restaura la sesión. Su posición puede diferir de la del punto de escucha
- **US-031:** al permitir cambiar el tipo, hace visible esta historia

**Referencias:** EPIC-04, Release 1.1 | [RF-07], [RF-08], [RF-09] | [RNF-02], [RNF-07] | CT-02, CT-03, CT-04, CT-08, CT-10 | `[F-11]` | `TRG-PLAY-01` a `TRG-PLAY-04`, `TRG-ENV-01`, `TRG-ENV-02`, `TRG-ENV-04`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Tabla y acceso al punto (`PlaybackProgress`, `PlaybackProgressDao`) | Leer y guardar; no se puede borrar | Añadir el borrado |
| Guardar al pausar, buscar, detener, cambiar de pista o quitar la actual (`SessionPersistenceCoordinator`) | Existe | Reutilizar |
| Protección tras "Anterior" (`ListeningPointProtection`) | Existe | Reutilizar |
| Empezar en el punto al tocarlo en un álbum (`PlayContextUseCase`) | Existe | Ordenarlo con el guardado (RN-04) |
| Empezar en el punto con "Siguiente", "Anterior" o al quitar la actual | Existe | Sin cambios, salvo la RN-09 |
| Guardar al reemplazar la cola | No existe | Construir |
| Empezar en el punto cuando la cola llega sola (`persistTrackEntered`) | Siempre empieza en 0:00 | Cambiar |
| Borrar al terminar | No existe: se conserva el punto antiguo | Construir |
| Guardado periódico y ante interrupciones del sistema | No existe | Construir |
| Tipo podcast | El escaneo asigna siempre `UNKNOWN` (`Id3DataSourceImpl`) | Ninguno: limitación conocida |

**Avisos para el desarrollo:**

- Al reemplazar la cola, `PlayContextUseCase` lee el punto y borra la cola guardada antes de que el motor sepa que hay otra. El punto del podcast que suena debe guardarse antes.
- Al terminar una pista, Media3 pasa solo a la siguiente y empieza en 0:00. Hay que evitar que se oiga el comienzo del podcast (Escenario 3) sin perder la continuidad de la música (RN-12).
- Las pausas del sistema no pasan por `PersistingPlayer.pause`.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-ENV-04` | Un podcast que se repite o entra por avance automático inicia en 0 y conserva su punto | Si entra solo, inicia en su punto; al terminar, el punto se borra (RN-02, RN-05) |
| `interfaces_contract.md`, `TRG-PLAY-01` | No menciona el punto de escucha | Guarda el del podcast que se abandona e inicia en el de la primera pista (RN-02 a RN-04) |
| `interfaces_contract.md`, `TRG-PLAY-02`, sesión detenida | La pista que sustituye a una no reproducible suena desde 0 | Si es un podcast, desde su punto (RN-02) |
| `interfaces_contract.md`, §2.3 y `TRG-PLAY-04` | El punto se guarda al abandonar la pista; la protección dura hasta abandonarla tras 3 s, pausar o buscar | También se guarda cada 10 s, y ese guardado termina la protección (RN-06, Escenario 9) |
| `interfaces_contract.md`, `TRG-ENV-01` y `TRG-ENV-02` | No mencionan el punto de escucha | Se guarda cuando el sistema calla el audio (Escenario 8) |
| `interfaces_contract.md`, `TRG-PLAY-03/04` y `TRG-QUEUE-02` | El podcast de destino inicia siempre en su marcador | En 0:00 si el punto está fuera de rango o el archivo no permite saltar (RN-09, RN-13) |
| `domain_and_state_model.md` §2, `PlaybackProgress` | Se actualiza al pausar, buscar o salir | También cada 10 s, al interrumpirse y al cambiar de cola; se borra al terminar |
| `domain_and_state_model.md` §5.1, fin de pista, error y retomar desde `STOPPED` | La pista que sigue empieza en `positionMs = 0` | Si es un podcast con punto, empieza en él (RN-02) |
| `domain_and_state_model.md` §5.1, pérdida de foco y desconexión de la salida | No mencionan el punto de escucha | Se guarda (Escenario 8) |
| `architecture_blueprint.md`, `SessionPersistenceCoordinator` | Enumera cuándo escribe | Añadir el cambio de cola, el guardado periódico, las interrupciones y el borrado |
| US-015 (RN-06), US-016 (RN-05), US-017 (RN-06) y US-018 (RN-09) | La protección tras reiniciar termina al abandonar tras 3 s, pausar o buscar | También con el guardado periódico (Escenario 9). No se editan aquellas |
| US-018 (Escenario 11) | Al repetirse un podcast, su punto no cambia | Se borra, porque terminó (RN-05) |
| US-017 (refinamiento), US-018 (Escenario 11), US-019 (Escenario 10) y US-020 (Escenario 12) | Si la cola llega sola, el podcast empieza en 0:00 y conserva su punto | Prevalece esta historia. No se editan aquellas |

**Sin resolver aquí:** [RF-02] pide extraer el tipo de contenido al escanear y el código no lo hace. El PO decidió documentarlo como limitación.
