# Historia de Usuario

**Como** El Oyente,
**Quiero** activar y desactivar el orden aleatorio de lo que escucho,
**Para** variar la escucha sin perder el orden original del álbum.

## Descripción

El modo aleatorio se controla desde dos lugares:

- **Botón "Aleatorio"**, en la pantalla de reproducción completa: activa o desactiva el modo sobre la cola actual.
- **Botón "Reproducir en aleatorio"**, en la vista de álbum: reproduce el álbum completo en un orden al azar y deja el modo activo.

Al activarlo, la pista actual queda primera y las demás suenan después en un orden al azar. Al desactivarlo, la cola recupera su orden original y continúa desde la pista actual. Ningún cambio del modo interrumpe el audio ni mueve la posición.

El modo elegido se conserva hasta que el Oyente lo cambie, también al reproducir otro contenido o cerrar la aplicación.

---

## Criterios de Aceptación

En los ejemplos, el orden original de la cola es P1, P2, P3, P4, P5.

### Escenario 1: Activar el aleatorio

- **Dado** que suena P3, o está en pausa, y el aleatorio está desactivado
- **Cuando** el Oyente pulsa "Aleatorio"
- **Entonces** P3 queda primera en la cola y las otras cuatro pistas quedan después en un orden al azar, cada una una sola vez, incluidas las ya escuchadas; el botón muestra el modo activo en menos de 500 ms, y la pista, la posición y el estado de la reproducción no cambian

### Escenario 2: Desactivar el aleatorio

- **Dado** que el aleatorio está activo y la pista actual es P4
- **Cuando** el Oyente pulsa "Aleatorio"
- **Entonces** la cola vuelve a ser P1, P2, P3, P4, P5 y la pista actual sigue siendo P4, de modo que después suena P5; el botón muestra el modo desactivado en menos de 500 ms, y la pista, la posición y el estado de la reproducción no cambian

### Escenario 3: Recorrer la cola en aleatorio

- **Dado** que el aleatorio está activo y la cola quedó en el orden P3, P5, P1, P4, P2
- **Cuando** una pista termina o el Oyente cambia de pista
- **Entonces** se aplican las reglas de US-015 y US-018 sobre ese orden, que no cambia entre vueltas:

| Situación | Repetición desactivada | Toda la cola | Una pista |
|---|---|---|---|
| Termina P5 | Suena P1 | Suena P1 | Suena P5 desde el inicio |
| Termina P2 | La cola queda terminada | Suena P3 y se repite el mismo orden | Suena P2 desde el inicio |
| "Siguiente" en P5 | Suena P1 | Suena P1 | Suena P1 |
| "Anterior" en P1, a 3 segundos o menos | Suena P5 | Suena P5 | Suena P5 |
| "Anterior" en P3, a 3 segundos o menos | Suena P3 desde el inicio | Suena P2 | Suena P3 desde el inicio |

### Escenario 4: Reproducir un álbum en aleatorio

- **Dado** que el Oyente está en la vista de un álbum con al menos una pista disponible, es decir, que la biblioteca no marca como "No reproducible"
- **Cuando** pulsa "Reproducir en aleatorio"
- **Entonces** la cola se reemplaza por todas las pistas del álbum en un orden al azar, suena la primera, que siempre es una pista disponible, en menos de 1 segundo, y se abre la pantalla de reproducción completa con el aleatorio activo, estuviera como estuviera antes. Si esa pista falla al prepararse, se aplica US-018

### Escenario 5: Álbum sin pistas disponibles

- **Dado** que la biblioteca marca todas las pistas del álbum como "No reproducible"
- **Cuando** el Oyente pulsa "Reproducir en aleatorio"
- **Entonces** ve el aviso "No hay pistas reproducibles en este contexto." y permanece en el álbum; no cambian la sesión, la cola ni el modo aleatorio

### Escenario 6: Elegir una pista con el aleatorio activo

- **Dado** que el aleatorio está activo
- **Cuando** el Oyente toca una pista en la vista de un álbum
- **Entonces** suena esa pista y las demás del álbum quedan después en un orden al azar; el aleatorio sigue activo. Con el aleatorio desactivado, la cola sigue el orden original, como en US-013

### Escenario 7: Volver a activar el aleatorio

- **Dado** que el Oyente activó y desactivó el aleatorio
- **Cuando** lo activa otra vez
- **Entonces** el sistema genera un orden nuevo con la pista actual como primera

### Escenario 8: Sesión detenida

- **Dado** que la sesión está detenida (US-017)
- **Cuando** el Oyente cambia el aleatorio
- **Entonces** no suena nada y la sesión sigue detenida en la misma pista y posición; "Reproducir" continúa desde ahí, y lo que suene después sigue el orden nuevo

### Escenario 9: Cola terminada

- **Dado** que la cola terminó en P5
- **Cuando** el Oyente cambia el aleatorio
- **Entonces** no suena nada, la cola sigue terminada y P5 sigue siendo la pista actual; los controles funcionan así sobre el orden nuevo:

| Control | Resultado |
|---|---|
| Anterior | Suena P5 desde el inicio y después continúa el orden nuevo. Si P5 ya no se puede reproducir, suena desde el inicio la pista reproducible más cercana hacia atrás en el orden nuevo; si no hay ninguna antes, la última reproducible de ese orden |
| Siguiente, con "Toda la cola" | Suena la primera pista reproducible del orden nuevo. Al activar el aleatorio es P5, desde el inicio; al desactivarlo es P1 |
| Siguiente, en los demás modos de repetición | Deshabilitado |
| Reproducir | Oculto |

### Escenario 10: Podcasts en aleatorio

- **Dado** que la cola incluye podcasts
- **Cuando** el aleatorio se activa y la reproducción llega a uno de ellos
- **Entonces** los podcasts se han barajado como cualquier otra pista, y su punto de inicio sigue las reglas vigentes:

| Causa | Inicio del podcast |
|---|---|
| Es la primera pista de "Reproducir en aleatorio", o el Oyente lo toca en el álbum | Su punto de escucha (US-013) |
| El Oyente llega desde otra pista con "Siguiente" o "Anterior" | Su punto de escucha (US-015) |
| El Oyente reinicia la misma pista, también con la cola terminada | 0:00, y su punto de escucha se conserva según US-015 y US-018 |
| La cola llega a él por sí sola | 0:00, sin cambiar el punto guardado (US-018) |

### Escenario 11: El modo se conserva

- **Dado** que el Oyente cambió el aleatorio hace 1 segundo o más
- **Cuando** reproduce otro contenido, detiene la reproducción, o la aplicación se cierra, incluso de forma forzada, y vuelve a reproducir
- **Entonces** el modo sigue siendo el elegido, y la pantalla y la reproducción lo respetan

### Escenario 12: Orden de aleatorio desde el sistema

- **Dado** que hay una sesión y un control externo a la pantalla pide activar o desactivar el aleatorio
- **Cuando** la orden llega a la aplicación
- **Entonces** el resultado es el mismo que con el botón, incluido el guardado, y la pantalla lo muestra; si el modo ya era el pedido, no cambia nada, tampoco el orden de la cola

### Escenario 13: Disponibilidad del botón "Aleatorio"

- **Dado** que el Oyente está en la pantalla de reproducción completa
- **Cuando** cambia la situación de la reproducción
- **Entonces** el botón está oculto sin sesión y habilitado en todas las demás situaciones: reproduciendo, preparando, en pausa, error transitorio, sesión detenida y cola terminada. Sin sesión, una orden de aleatorio no tiene efecto ni muestra error

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Completa los modos de reproducción del [RF-08]. Pertenece a la Iteración de Expansión (Release 1.1), no al MVP

### Reglas de Negocio

- **RN-01 [Dos estados]:** El aleatorio está activo o desactivado. El valor inicial es desactivado.
- **RN-02 [No interrumpe]:** Cambiar el modo nunca reproduce, pausa ni mueve la posición. Solo cambia qué pistas suenan antes y después de la actual.
- **RN-03 [La pista actual va primera]:** Al activarlo, ninguna pista queda antes de la actual. Así todas las demás suenan después.
- **RN-04 [Azar]:** Las pistas que se barajan pueden ocupar cualquier lugar, salvo el primero, que es de la pista actual, de la elegida o, en "Reproducir en aleatorio", de una pista disponible al azar. El orden puede coincidir por azar con el original o con uno anterior, sobre todo en colas cortas.
- **RN-05 [Reversible]:** El orden original se conserva mientras exista la cola, sin importar cuántas veces se cambie el modo. Si una pista desaparece de la biblioteca, sale de los dos órdenes y las demás conservan su lugar. Si era la pista actual, cambiar el modo no la interrumpe, y después suena la que la seguía en el orden vigente.
- **RN-06 [Orden estable]:** El orden al azar solo se genera al activar el modo o al iniciar un contenido. No cambia al avanzar, retroceder, pausar, detener ni empezar otra vuelta.
- **RN-07 [Pistas no reproducibles]:** Se barajan como las demás y se omiten al llegar a ellas (US-015, US-018).
- **RN-08 [Independiente de la repetición]:** Cambiar un modo no altera el otro. Durante una racha de fallos seguidos, cambiar el orden no permite reintentar una pista que ya falló en ella. La racha acaba cuando una pista llega a su final o el Oyente elige otra (US-018).
- **RN-09 [Ráfaga en curso]:** Si el modo cambia mientras hay toques pendientes de "Siguiente" o "Anterior", todos se cuentan desde la pista de partida y sobre el orden vigente al terminar la ráfaga.
- **RN-10 [Álbum completo]:** "Reproducir en aleatorio" usa todas las pistas del álbum, aunque haya una búsqueda activa que muestre solo algunas o ninguna. El botón sigue visible durante la búsqueda.
- **RN-11 [Modo y orden guardados]:** El modo y el orden de la cola se guardan juntos al cambiar. El modo es una preferencia del Oyente; no depende del contenido.
- **RN-12 [Sin datos de comportamiento]:** Solo se guardan el modo activo y los dos órdenes de la cola actual. No se registran cambios de modo ni órdenes anteriores ([RNF-07] / Invariante 3).
- **RN-13 [Cada toque cuenta]:** Dos toques seguidos en "Aleatorio" dejan el modo como estaba, aunque la pantalla aún no haya mostrado el primero.

### Interfaz

- **Pantalla de reproducción completa:** el botón "Aleatorio" ocupa el espacio reservado a la izquierda de "Detener" (US-018).
- **Vista de álbum:** el botón "Reproducir en aleatorio" está encima de la lista de pistas, visible sin desplazarse.

#### Detalle de Interfaz de Usuario

- **Diseño general:** "Aleatorio" tiene el mismo tamaño que "Detener" y "Repetición". "Detener" permanece centrado.
- **Campos y controles:** "Aleatorio" tiene dos aspectos: símbolo de aleatorio normal, sin marca (desactivado), y resaltado con un punto debajo (activo), con el mismo estilo que "Repetición". La marca evita depender solo del color, y el modo desactivado no debe parecer un botón deshabilitado. "Reproducir en aleatorio" lleva el mismo símbolo y su texto. Se muestra en cuanto el álbum carga sus pistas, también si ninguna se puede reproducir.
- **Lector de pantalla:** "Aleatorio" anuncia su estado, "activado" o "desactivado", y también el estado nuevo al cambiarlo. "Reproducir en aleatorio" se anuncia con su texto.
- **Flujo de navegación visual:** Con "Aleatorio", el Oyente permanece en la misma pantalla. "Reproducir en aleatorio" lo lleva a la pantalla de reproducción completa.
- **Mensajes y feedback:** El propio botón muestra el modo. El único mensaje es el aviso del Escenario 5, que ya existe.

### Sistemas Externos

- **Sistema operativo Android:** puede entregar una orden de aleatorio enviada desde un control externo. Solo integración.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente pulsa "Aleatorio" en la pantalla de reproducción completa. Puede repetirse.
- El Oyente pulsa "Reproducir en aleatorio" en la vista de un álbum. Puede repetirse.
- El Oyente toca una pista de un álbum con el aleatorio activo. Puede repetirse.
- El sistema operativo entrega una orden de activar o desactivar el aleatorio. Puede repetirse.

### Entidades del Dominio

- Sesión de Reproducción (incluye el modo aleatorio)
- Cola de Reproducción (incluye el orden original y el de reproducción)
- Archivo de Audio
- Marcador de Progreso (punto de escucha de un podcast)

### Alcance y Continuidad

Esta historia extiende la reproducción de un contexto (US-013), el cambio de pista (US-015) y el modo de repetición (US-018). Incluye el Escenario 5 de US-013, "Reproducir en aleatorio", que se aplazó a esta historia, solo para álbumes. El modo aleatorio es un atributo de la Sesión de Reproducción, no una entidad distinta. El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-22, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Orden original y orden de reproducción de la cola | Se guardan los dos (US-013), siempre iguales | Reutilizar; falta barajar y restaurar |
| Lugar para guardar el modo en la sesión | Existe, con valor inicial "desactivado" (US-013). Las escrituras actuales no lo tocan | Reutilizar; falta la operación que lo cambia |
| Modo informado a la pantalla | Existe el dato, pero siempre dice "desactivado" | Informar el modo real |
| Opción de iniciar un contenido en aleatorio | La orden la admite, pero se ignora (US-013) | Aplicarla |
| Carga de la cola en el motor | Ya usa el orden de reproducción (US-013) | Reutilizar; falta cambiar el orden sin cortar el audio |
| "Siguiente", "Anterior", fin de pista, fallos y repetición | Ya recorren la cola en el orden cargado (US-015, US-018) | Reutilizar; mantener sus reglas cuando el orden cambia |
| Espacio para el botón en la fila de "Detener" | Reservado (US-018) | Ocuparlo |
| Aviso de álbum sin pistas reproducibles | Existe (US-013) | Reutilizar |
| Orden de aleatorio desde el sistema | Llegaría al motor sin guardarse ni verse en la pantalla. Por confirmar en dispositivo | Unificar con las reglas de esta historia |
| Los dos botones y la orden de aleatorio en la aplicación | No existen | Construir |

**Fuera de alcance:**

- "Reproducir en aleatorio" en artista, género y playlist: esas vistas aún no permiten reproducir (US-013)
- Botón de aleatorio visible en la notificación y la pantalla de bloqueo (US-026)
- Encolar, quitar o reordenar pistas con el aleatorio activo (US-020, US-021, US-022)
- Ver la cola y su orden
- Mini-reproductor (US-023)
- Guardar el punto de escucha de un podcast al reemplazar la cola (US-013, Escenario 8), aplazado a US-024
- Restauración de la sesión al volver a abrir la aplicación (US-030). Aquí solo se conserva el modo y se guarda el orden
- Aleatorio inteligente: por artista, por gustos o sin repetir lo escuchado hace poco

### Preview de Interfaz

**Preview:** [019.preview.txt](./019.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-08], [RF-14] | [RNF-02], [RNF-05], [RNF-07]
**Restricciones transversales:** CT-01, CT-02, CT-04, CT-07, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-PLAY-01`, `TRG-PLAY-08`) y §2.4 (`TRG-ENV-03`) | `docs/architecture/domain_and_state_model.md` §3 ([F-3], [F-8]) y §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-22) que obligan a actualizar o precisar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-08`, y `domain_and_state_model.md` [F-3] | Al activar, se permuta la cola, sin decir dónde queda la pista actual | La pista actual queda primera (RN-03) |
| `interfaces_contract.md`, `TRG-PLAY-08` | No define el efecto sin sesión, ni al pedir el modo que ya está activo | En ambos casos no cambia nada (Escenarios 12 y 13) |
| `interfaces_contract.md`, `TRG-PLAY-08` | La orden siempre fija un valor concreto | El botón alterna el modo vigente; solo el sistema fija un valor (RN-13), como en `TRG-PLAY-07` |
| `interfaces_contract.md`, `TRG-PLAY-08` | Solo guarda el modo | Se conserva entre contenidos (RN-11) |
| `interfaces_contract.md`, `TRG-PLAY-01` | `startShuffled` es `false` por defecto | Sin pedirlo expresamente, rige el modo activo (Escenario 6). Pedirlo deja el modo activo (Escenario 4) |
| `interfaces_contract.md`, `TRG-ENV-03` | No incluye el aleatorio entre las órdenes del sistema | Lo incluye (Escenario 12) |
| `interfaces_contract.md`, `TRG-PLAY-03/04`, y `domain_and_state_model.md` §5.1 | Con la cola terminada y sin "Toda la cola", "Anterior" reproduce la última pista reproducible | Reproduce la pista en la que terminó la cola, que puede no ser la última del orden nuevo. Si ya no se puede reproducir, busca hacia atrás y, si no hay ninguna, continúa por el final, también sin "Toda la cola" (Escenario 9) |
| `domain_and_state_model.md` §5.1 | No incluye el cambio de aleatorio | No altera el estado de la reproducción (RN-02) |

**Notas de la revisión de código, para el Arquitecto** (deducidas del código, sin comprobar en dispositivo):

- El motor identifica las pistas por su lugar en la cola. Al cambiar el orden, también cambian de lugar la pista actual, la última que sonó, las que fallaron, la sesión detenida y la protección del punto de escucha.
- La cola de un contenido nuevo se construye antes de llegar al motor, que es quien tiene el modo más reciente. Un cambio de modo seguido de inmediato por otro contenido no debe usar el modo anterior.
- El motor de audio tiene un aleatorio propio. La arquitectura fija que la fuente de verdad del orden es la cola guardada.
- La notificación no tendrá botón de aleatorio, así que el Escenario 12 se comprueba con pruebas automatizadas o con un control externo de prueba.
- El motor no publica hoy el error transitorio (US-017). Esa situación del Escenario 13 solo se puede comprobar con pruebas automatizadas.
- La aplicación no restaura la sesión hasta US-030. Tras un cierre, el Escenario 11 se comprueba al reproducir un contenido.

**Historias relacionadas:**

- **US-013, US-015, US-016, US-017 y US-018:** prerrequisitos, ya implementados
- **US-020, US-021 y US-022:** definirán cómo se modifica la cola con el aleatorio activo
- **US-023 y US-026:** podrán ofrecer el modo en otras superficies
- **US-024 y US-030:** completan los podcasts y la restauración de la sesión

**Lecciones aprendidas:** Desde US-014, todas las superficies pasan por un único punto que aplica las reglas y guarda. Conviene mantener ese criterio. La reproducción real y los controles del sistema aún no se han probado en un dispositivo.

---

## Definición de Terminado (Inicial)

- [ ] Los 13 escenarios de aceptación se cumplen
- [ ] Con el aleatorio desactivado, el comportamiento de US-013 a US-018 no cambia
- [ ] Activar o desactivar el modo no corta el audio ni mueve la posición
- [ ] El orden original se recupera exacto después de cualquier número de cambios
- [ ] El modo se conserva al cambiar de contenido y al cerrar la aplicación
- [ ] Los botones no dependen solo del color y se pueden usar con lector de pantalla
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
