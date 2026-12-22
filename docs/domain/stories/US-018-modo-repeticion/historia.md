# Historia de Usuario

**Como** El Oyente,
**Quiero** elegir si la reproducción repite toda la cola, repite una sola pista o no repite,
**Para** seguir escuchando lo que me gusta sin tener que volver a iniciarlo cada vez que termina.

## Descripción

La pantalla de reproducción completa incorpora un botón "Repetición" que recorre tres modos:

- **Desactivada:** al terminar la última pista, la cola queda terminada. Es el comportamiento actual.
- **Toda la cola:** al terminar la última pista, la cola vuelve a empezar por la primera.
- **Una pista:** la pista actual vuelve a empezar cada vez que termina.

Cambiar de modo no interrumpe el audio ni mueve la posición: solo decide qué ocurre después. El modo elegido se conserva hasta que el Oyente lo cambie, también al reproducir otro contenido o cerrar la aplicación.

---

## Criterios de Aceptación

### Escenario 1: Cambiar el modo con el botón

- **Dado** que hay una sesión y la repetición está desactivada
- **Cuando** el Oyente pulsa "Repetición" varias veces
- **Entonces** cada toque avanza un modo, en el orden desactivada → toda la cola → una pista → desactivada, y el botón muestra el modo nuevo en menos de 500 ms; la pista, la posición y el estado de la reproducción no cambian

### Escenario 2: Fin natural de una pista

- **Dado** que hay una pista en reproducción
- **Cuando** la pista termina
- **Entonces** el resultado depende del modo activo en ese momento, y lo que deba sonar empieza en menos de 1 segundo:

| Modo | Hay una pista reproducible después | Es la última pista reproducible |
|---|---|---|
| Desactivada | Suena la siguiente | La cola queda terminada |
| Toda la cola | Suena la siguiente | Suena la primera pista reproducible de la cola |
| Una pista | La misma pista suena desde el inicio | La misma pista suena desde el inicio |

### Escenario 3: "Siguiente" y "Anterior" con "Toda la cola"

- **Dado** que el modo es "Toda la cola" y hay más de una pista reproducible
- **Cuando** el Oyente pulsa un control en un extremo de la cola
- **Entonces** el recorrido continúa por el otro extremo:

| Situación | Control | Resultado |
|---|---|---|
| Última pista reproducible | Siguiente | Suena la primera pista reproducible |
| Primera pista reproducible, a 3 segundos o menos | Anterior | Suena la última pista reproducible |
| Primera pista reproducible, a más de 3 segundos | Anterior | La misma pista suena desde el inicio |

### Escenario 4: "Siguiente" y "Anterior" con "Una pista"

- **Dado** que el modo es "Una pista"
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** se aplican las reglas de US-015, extremos incluidos ("Siguiente" en la última pista termina la cola), y el modo sigue activo sobre la pista que quede sonando

### Escenario 5: Toques rápidos con "Toda la cola"

- **Dado** que el modo es "Toda la cola" y la cola tiene cinco pistas reproducibles (P1 a P5)
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior" en ráfaga (US-015)
- **Entonces** los toques se cuentan uno a uno a través de los extremos y solo suena la pista final:

| Pista actual | Ráfaga | Resultado |
|---|---|---|
| P4 | 3 × Siguiente | Suena P2 |
| P1, a 3 s o menos | 2 × Anterior | Suena P4 |
| P1, a más de 3 s | 2 × Anterior | Suena P5 (el primer toque reinicia P1) |

### Escenario 6: Una sola pista reproducible con "Toda la cola"

- **Dado** que el modo es "Toda la cola" y solo una pista de la cola se puede reproducir
- **Cuando** esa pista termina, o el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** la misma pista suena desde el inicio

### Escenario 7: Pista que no se puede reproducir

- **Dado** que la repetición está activa
- **Cuando** la pista que debe sonar, o la que está sonando, falla
- **Entonces** el modo no cambia y el resultado es el siguiente:

| Modo | Resultado |
|---|---|
| Toda la cola | Se busca otra pista reproducible en el sentido del movimiento (US-015), continuando por el otro extremo. Si se completa una vuelta sin que ninguna pista llegue a su final por fallos, la cola queda terminada |
| Una pista | Suena la siguiente pista reproducible, que pasa a ser la que se repite. Si no hay ninguna después, la cola queda terminada. Si falla al llegar con "Anterior", se aplica US-015 |

### Escenario 8: Llevar la barra hasta el final

- **Dado** que hay una sesión activa y la repetición está activa
- **Cuando** el Oyente lleva la barra hasta el final de la pista
- **Entonces** si está sonando, ocurre lo mismo que en su fin natural (Escenario 2); si está en pausa, queda en pausa al final y eso mismo ocurre al pulsar "Reproducir"

### Escenario 9: Modo de repetición con la cola terminada

- **Dado** que la cola está terminada
- **Cuando** el Oyente cambia el modo
- **Entonces** no suena nada y la cola sigue terminada; los controles dependen del modo activo, se haya elegido antes o después de terminar la cola:

| Modo activo | Siguiente | Anterior | Reproducir |
|---|---|---|---|
| Toda la cola | Habilitado: suena la primera pista reproducible | Habilitado: suena la última pista reproducible desde el inicio | Oculto |
| Una pista o desactivada | Deshabilitado | Habilitado: suena la última pista reproducible desde el inicio | Oculto |

### Escenario 10: Sesión detenida

- **Dado** que la sesión está detenida (US-017)
- **Cuando** el Oyente cambia el modo y después pulsa "Reproducir", "Siguiente" o "Anterior"
- **Entonces** el cambio de modo no reproduce nada; "Reproducir" continúa desde la posición guardada, y "Siguiente" y "Anterior" siguen los Escenarios 3 y 4

### Escenario 11: Podcasts

- **Dado** que la repetición está activa y la cola incluye un podcast con punto de escucha guardado
- **Cuando** la reproducción llega a él o lo repite
- **Entonces** el punto de inicio depende de la causa:

| Causa | Inicio del podcast |
|---|---|
| Se repite al terminar, o la cola llega a él por sí sola | 0:00, sin cambiar el punto guardado |
| El Oyente llega desde otra pista con "Siguiente" o "Anterior", también a través de un extremo | Su punto de escucha |
| El Oyente reinicia la misma pista: "Anterior" a más de 3 segundos, "Anterior" con la cola terminada, o el caso del Escenario 6 | 0:00 |

Después de una repetición o un avance automáticos, el punto guardado cambia en cuanto el Oyente pausa, busca una posición, detiene o cambia de pista, con las reglas de US-014 a US-017 y sin protección especial. Ejemplo: con el punto en 40:00, el podcast termina, se repite y el Oyente pulsa "Siguiente" en 0:02; el punto pasa a ser 0:02.

### Escenario 12: El modo se conserva

- **Dado** que el Oyente eligió un modo hace 1 segundo o más
- **Cuando** reproduce otro contenido, detiene la reproducción, o la aplicación se cierra, incluso de forma forzada, y vuelve a reproducir
- **Entonces** el modo sigue siendo el elegido, y la pantalla y la reproducción lo respetan

### Escenario 13: Orden de repetición desde el sistema

- **Dado** que hay una sesión y un control externo a la pantalla envía un modo de repetición
- **Cuando** la orden llega a la aplicación
- **Entonces** se fija el modo pedido con el mismo resultado que desde el botón, incluido el guardado, y la pantalla lo muestra; si ya era el modo activo, no cambia nada

### Escenario 14: Disponibilidad del botón

- **Dado** que el Oyente está en la pantalla de reproducción completa
- **Cuando** cambia la situación de la reproducción
- **Entonces** el botón está oculto sin sesión y habilitado en todas las demás situaciones: reproduciendo, preparando, en pausa, error transitorio, sesión detenida y cola terminada. Sin sesión, una orden de repetición no tiene efecto ni muestra error

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Cubre la repetición del [RF-08] y da al Oyente control sobre lo que ocurre cuando termina una pista o la cola. Pertenece a la Iteración de Expansión (Release 1.1), no al MVP

### Reglas de Negocio

- **RN-01 [Tres modos]:** Siempre hay un único modo activo. El valor inicial es desactivada.
- **RN-02 [No interrumpe]:** Cambiar el modo nunca reproduce, pausa ni mueve la posición. Se aplica desde el siguiente fin de pista, fallo u orden del Oyente.
- **RN-03 [Toda la cola]:** La cola se recorre como un círculo, según su orden efectivo. Al volver a empezar no se reconstruye ni cambia de orden.
- **RN-04 [Una pista]:** Solo repite cuando la pista termina. "Siguiente", "Anterior" y los fallos cambian de pista, y el modo se mantiene.
- **RN-05 [Sin bucles vacíos]:** Con "Toda la cola", la cola queda terminada si se completa una vuelta de fallos seguidos sin que ninguna pista llegue a su final, aunque alguna empiece a sonar. La pista que inició la vuelta no se reintenta. El sistema no sigue intentándolo, y la sesión señala la última pista que llegó a sonar, en su inicio.
- **RN-06 [Repetir es reiniciar]:** Al repetirse una pista, la sesión guardada queda en esa pista y en su inicio. Si el Oyente arrastraba la barra, el gesto se cancela (US-016).
- **RN-07 [Ráfaga en curso]:** Si el modo cambia mientras hay toques pendientes de "Siguiente" o "Anterior", todos se resuelven con el modo activo al terminar la ráfaga.
- **RN-08 [Retomar una sesión detenida]:** Si la pista detenida ya no se puede reproducir, se aplica el Escenario 7. Si se detuvo en su final exacto, se aplica el Escenario 2.
- **RN-09 [Podcast como única pista]:** En el Escenario 6, "Siguiente" y "Anterior" reinician el podcast desde 0:00 y conservan su punto de escucha con la protección de US-015 (RN-06).
- **RN-10 [Modo guardado]:** El modo se guarda al cambiarlo. Es una preferencia del Oyente; no depende de la cola ni del contenido.
- **RN-11 [Sin datos de comportamiento]:** Solo se guarda el modo activo. No se registran cambios de modo ni número de repeticiones ([RNF-07] / Invariante 3).

### Interfaz

El botón "Repetición" está en la pantalla de reproducción completa, a la derecha de "Detener". El espacio a la izquierda de "Detener" queda libre para el modo aleatorio (US-019).

#### Detalle de Interfaz de Usuario

- **Diseño general:** Control secundario, del mismo tamaño que "Detener". "Detener" permanece centrado.
- **Campos y controles:** Un botón con tres aspectos: símbolo de repetir normal, sin marca (desactivada); resaltado y con un punto debajo (toda la cola); resaltado, con el punto y un "1" (una pista). La marca evita depender solo del color, y el modo desactivado no debe parecer un botón deshabilitado.
- **Lector de pantalla:** Se identifica como "Repetición" y anuncia el modo activo: "desactivada", "toda la cola" o "una pista". También anuncia el modo nuevo al cambiarlo.
- **Flujo de navegación visual:** El Oyente permanece en la misma pantalla.
- **Mensajes y feedback:** Sin mensajes ni diálogos. El propio botón muestra el modo.

### Sistemas Externos

- **Sistema operativo Android:** puede entregar una orden de repetición enviada desde un control externo. Solo integración.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente pulsa "Repetición" en la pantalla de reproducción completa. Puede repetirse.
- El sistema operativo entrega una orden con un modo de repetición. Puede repetirse.
- La pista actual termina o falla con la repetición activa.
- El Oyente pulsa "Siguiente" o "Anterior" con la repetición activa.

### Entidades del Dominio

- Sesión de Reproducción (incluye el modo de repetición)
- Cola de Reproducción
- Archivo de Audio
- Marcador de Progreso (punto de escucha de un podcast)

### Alcance y Continuidad

Esta historia extiende la reproducción de un contexto (US-013), el cambio de pista (US-015), la búsqueda de posición (US-016) y la detención (US-017). El modo de repetición es un atributo de la Sesión de Reproducción, no una entidad distinta. El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-22, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Los tres modos de repetición | Definidos (US-013) | Reutilizar |
| Lugar para guardar el modo en la sesión | Existe, con valor inicial "desactivada" (US-013). Las escrituras actuales de la sesión no lo tocan, tampoco al cambiar de contenido | Reutilizar; faltan la operación que lo cambia y aplicar el modo guardado al iniciar la reproducción |
| Modo informado a la pantalla | Existe el dato, pero siempre dice "desactivada" | Informar el modo real |
| Reglas de "Siguiente", "Anterior" y retomar | Existen solo sin repetición (US-015, US-017) | Extender a los otros dos modos |
| Fin de pista, barra hasta el final y salto por fallo | Existen solo sin repetición (US-013, US-015, US-016) | Extender a los otros dos modos |
| Habilitar "Siguiente" con la cola terminada | No depende del modo (US-015) | Habilitarlo con "Toda la cola" |
| Orden de repetición desde el sistema | Llegaría al motor sin guardarse ni verse en la pantalla. Por confirmar en dispositivo | Unificar con las reglas de esta historia |
| Botón y orden de repetición en la aplicación | No existen | Construir |

**Fuera de alcance:**

- Botón de repetición visible en la notificación y la pantalla de bloqueo (US-026)
- Modo aleatorio (US-019) y su combinación con la repetición
- Mini-reproductor (US-023)
- Cambiar el punto de inicio de un podcast que entra por avance automático, o su punto de escucha al terminar (US-024)
- Restauración de la sesión al volver a abrir la aplicación (US-030). Aquí solo se conserva el modo
- Repetir un fragmento de la pista o un número fijo de veces

### Preview de Interfaz

**Preview:** [018.preview.txt](./018.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-08], [RF-09], [RF-14] | [RNF-02], [RNF-05], [RNF-07]
**Restricciones transversales:** CT-01, CT-02, CT-07, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-PLAY-07`) y §2.4 (`TRG-ENV-03`, `TRG-ENV-04`) | `docs/architecture/domain_and_state_model.md` §4 (`RepeatMode`) y §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-22) que obligan a actualizar o precisar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-07` | Solo fija y guarda el modo | No altera la reproducción en curso y se conserva entre contenidos (RN-02, RN-10) |
| `interfaces_contract.md`, `TRG-PLAY-03/04` | Define los extremos de la cola solo con la repetición desactivada | Los define para los otros dos modos (Escenarios 3 y 4) |
| `interfaces_contract.md`, `TRG-PLAY-03/04`, y `domain_and_state_model.md` §5.1 | "Siguiente" no tiene efecto con la cola terminada | Con "Toda la cola" reproduce la primera pista (Escenario 9) |
| `interfaces_contract.md`, `TRG-PLAY-03/04` | "Anterior" nunca lleva hacia adelante | Con "Toda la cola", lleva de la primera pista a la última (Escenario 3) |
| `interfaces_contract.md`, `TRG-PLAY-03/04` | Protege el punto de escucha solo al reiniciar con "Anterior" | También al reiniciar con "Siguiente" la única pista reproducible (RN-09) |
| `domain_and_state_model.md` §5.1 | Define el fin de la última pista solo con la repetición desactivada | Lo define para los otros dos modos (Escenario 2) |
| `interfaces_contract.md`, `TRG-PLAY-05` | Define el final de la pista solo con la repetición desactivada | Lo define para los otros dos modos (Escenario 8) |
| `interfaces_contract.md`, `TRG-PLAY-02`, y `domain_and_state_model.md` §5.1 | Al retomar, si no queda una pista reproducible después, la cola termina | Con "Toda la cola" continúa por el principio (RN-08) |
| `interfaces_contract.md`, `TRG-ENV-03` | No incluye la repetición entre las órdenes del sistema | La incluye (Escenario 13) |
| `interfaces_contract.md`, `TRG-ENV-04` | Ante un fallo, busca la siguiente pista | Precisa el recorrido circular y su límite (Escenario 7, RN-05) |

**Notas de la revisión de código, para el Arquitecto** (deducidas del código, sin comprobar en dispositivo):

- Al repetirse una pista, el motor no cambia de posición en la cola. Hoy la aplicación solo reconoce una pista nueva cuando esa posición cambia, así que la RN-06 necesita un tratamiento propio.
- El motor no publica hoy el estado de error transitorio (US-017). Esa situación del Escenario 14 solo se puede comprobar con pruebas automatizadas.
- La notificación no tendrá botón de repetición, así que el Escenario 13 se comprueba con pruebas automatizadas o con un control externo de prueba.
- La aplicación no restaura la sesión hasta US-030. Tras un cierre, el Escenario 12 se comprueba al reproducir un contenido.

**Historias relacionadas:**

- **US-013, US-015, US-016 y US-017:** prerrequisitos, ya implementados
- **US-019:** compartirá la fila de "Detener" y definirá cómo se combina el aleatorio con la repetición
- **US-023 y US-026:** podrán ofrecer el modo en otras superficies
- **US-024 y US-030:** completan los podcasts y la restauración de la sesión

**Lecciones aprendidas:** Desde US-014, todas las superficies pasan por un único punto que aplica las reglas y guarda. Conviene mantener ese criterio. La reproducción real y los controles del sistema aún no se han probado en un dispositivo.

---

## Definición de Terminado (Inicial)

- [ ] Los 14 escenarios de aceptación se cumplen
- [ ] Con la repetición desactivada, el comportamiento de US-013 a US-017 no cambia
- [ ] El fin de pista, "Siguiente", "Anterior", la barra y los fallos respetan el modo activo
- [ ] Una cola sin pistas reproducibles nunca queda en un bucle
- [ ] El modo se conserva al cambiar de contenido y al cerrar la aplicación
- [ ] El botón muestra los tres modos sin depender solo del color y se puede usar con lector de pantalla
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
