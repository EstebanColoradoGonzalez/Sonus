# Historia de Usuario

**Como** El Oyente,
**Quiero** cambiar de lugar las pistas de la cola que estoy escuchando,
**Para** decidir en qué orden suenan sin empezar otra cola.

## Descripción

En la pantalla "Cola", cada pista tiene un control "≡". Al arrastrarlo, la pista se mueve por la lista; al soltarla, queda en su nuevo lugar y la cola sigue ese orden.

Mover una pista no interrumpe lo que suena, aunque sea la actual. Solo cambia qué suena después y a qué pista lleva "Anterior".

---

## Criterios de Aceptación

En los ejemplos, el orden original de la cola es P1, P2, P3, P4, P5. Salvo que se indique otra cosa, todas las pistas son reproducibles y el aleatorio y la repetición están desactivados.

### Escenario 1: Mover una pista que no es la actual

- **Dado** que P2 es la pista actual, sonando, en preparación, en error transitorio, en pausa o detenida
- **Cuando** el Oyente arrastra otra pista desde "≡" y la suelta en otro lugar
- **Entonces** la pista queda donde la soltó y la cola sigue el orden nuevo en menos de 500 ms; la pista actual, la posición, el estado y los modos no cambian:

| Se mueve | Cola resultante | Después de P2 suena |
|---|---|---|
| P5, justo después de P2 | P1, P2, P5, P3, P4 | P5 |
| P3, al final | P1, P2, P4, P5, P3 | P4 |
| P4, al principio | P4, P1, P2, P3, P5 | P3 |
| P1, justo después de P3 | P2, P3, P1, P4, P5 | P3 |

### Escenario 2: Mover la pista actual

- **Dado** que P2 es la pista actual y va por 1:00, en cualquiera de los estados del Escenario 1
- **Cuando** el Oyente la mueve
- **Entonces** sigue siendo la actual, destacada en su nuevo lugar, con la misma posición y estado, y después suena la que queda debajo:

| Lugar nuevo | Cola resultante | Al terminar P2 |
|---|---|---|
| Al principio | P2, P1, P3, P4, P5 | Suena P1 |
| Entre P4 y P5 | P1, P3, P4, P2, P5 | Suena P5 |
| Al final | P1, P3, P4, P5, P2 | Desactivada: la cola queda terminada. "Toda la cola": suena P1. "Una pista": se repite P2 |

### Escenario 3: "Siguiente" y "Anterior" siguen el orden nuevo

- **Dado** que P2 suena, va por 3 segundos o menos y la cola quedó P1, P3, P2, P5, P4 después de mover pistas
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** suena P5 o P3, respectivamente, con las reglas de US-015 y US-018

### Escenario 4: Mover con el aleatorio desactivado

- **Dado** que el aleatorio está desactivado y el Oyente movió P5 justo después de P2
- **Cuando** activa el aleatorio y luego lo desactiva
- **Entonces** la cola vuelve a ser P1, P2, P5, P3, P4: se conserva el orden que hizo el Oyente

### Escenario 5: Mover con el aleatorio activo

- **Dado** que el aleatorio está activo, la cola suena en el orden P3, P5, P1, P4, P2 y la pista actual es P5
- **Cuando** el Oyente mueve P2 justo después de P5
- **Entonces** la cola suena P3, P5, P2, P1, P4, sin que se barajen las demás; al desactivar el aleatorio, vuelve a P1, P2, P3, P4, P5

### Escenario 6: Mover con la cola terminada

- **Dado** que la cola terminó en P5
- **Cuando** el Oyente mueve una pista
- **Entonces** no suena nada, la cola sigue terminada en P5 y "Siguiente" depende de lo que quede después de P5:

| Situación | Se mueve | Cola resultante | "Siguiente" |
|---|---|---|---|
| Nada después de P5 | P2, al final | P1, P3, P4, P5, P2 | Suena P2, en cualquier modo de repetición |
| Nada después de P5 | P5, al principio | P5, P1, P2, P3, P4 | Suena P1, en cualquier modo de repetición |
| Nada después de P5 | P2, al principio | P2, P1, P3, P4, P5 | Suena P2 con "Toda la cola". Deshabilitado en los demás modos |
| Con X encolada después de P5 (US-020) | X, al principio | X, P1, P2, P3, P4, P5 | Suena X con "Toda la cola". Deshabilitado en los demás modos |

"Anterior" reproduce P5 desde el inicio, como en US-019 (Escenario 9), y después continúa el orden nuevo.

### Escenario 7: Mover una de varias copias

- **Dado** que la cola es P1, P2, P4, P3, P4, P5
- **Cuando** el Oyente mueve la primera P4 al principio
- **Entonces** la cola queda P4, P1, P2, P3, P4, P5: la otra copia no se mueve

### Escenario 8: Mover una pista no reproducible

- **Dado** que P2 suena y la biblioteca marca P4 como "No reproducible"
- **Cuando** el Oyente mueve P4 justo después de P2
- **Entonces** P4 queda en ese lugar con el texto "No reproducible" y, al terminar P2, se omite y suena P3

### Escenario 9: Mover en una cola larga

- **Dado** que la cola no cabe en la pantalla
- **Cuando** el Oyente mantiene la pista que arrastra en el borde superior o inferior de la lista
- **Entonces** la lista se desplaza en esa dirección hasta su extremo, y la pista se puede soltar en cualquier lugar de la cola; al soltarla, la lista no se desplaza

### Escenario 10: Soltar sin cambiar de lugar

- **Dado** que el Oyente está arrastrando una pista
- **Cuando** la suelta en su lugar de partida
- **Entonces** no cambia nada: ni el orden, ni los controles, ni la cola guardada

### Escenario 11: La cola cambia durante el arrastre

- **Dado** que el Oyente está arrastrando una pista
- **Cuando** ocurre un cambio que no viene del arrastre
- **Entonces** el resultado depende del cambio:

| Cambio | Resultado |
|---|---|
| La pista actual, la posición o el estado de la reproducción | El arrastre sigue y la pista actual nueva se destaca |
| El contenido o el orden de la cola | El arrastre se cancela: la lista muestra la cola vigente, sin el movimiento y sin aviso |
| La cola queda vacía o la sesión se cierra | El arrastre se cancela y se muestra "La cola está vacía" |

### Escenario 12: El arrastre se interrumpe

- **Dado** que el Oyente está arrastrando una pista
- **Cuando** sale de la pantalla, gira el dispositivo o la aplicación pasa a segundo plano antes de soltarla
- **Entonces** la cola no cambia, y la pista está en su lugar de partida al volver a verla

### Escenario 13: Mover con el lector de pantalla

- **Dado** que el lector de pantalla está activo
- **Cuando** el Oyente elige la acción "Subir" o "Bajar" de una pista
- **Entonces** la pista cambia de lugar con la vecina, con el mismo efecto que al arrastrarla, y se anuncia "Movida al lugar N de M"

### Escenario 14: El orden nuevo se guarda

- **Dado** que el Oyente soltó una pista en otro lugar hace 1 segundo o más
- **Cuando** la aplicación se cierra de forma forzada
- **Entonces** la cola guardada tiene los dos órdenes que resultan de la RN-02 y señala la misma pista actual

---

## Reglas de Negocio

- **RN-01 [No interrumpe]:** Mover nunca reproduce, pausa ni cambia la pista actual, su posición o los modos de aleatorio y repetición. Tampoco cambia ningún punto de escucha.
- **RN-02 [Los dos órdenes]:** Con el aleatorio desactivado, mover cambia el orden de reproducción y el original. Con el aleatorio activo, cambia solo el de reproducción, y ese orden se pierde al desactivarlo. Modifica la RN-05 de US-019, que conservaba el orden original mientras existiera la cola.
- **RN-03 [Orden de las demás]:** Las demás pistas conservan su orden relativo.
- **RN-04 [Un lugar, no una pista]:** Se mueve el lugar elegido de la cola, no las demás copias de la misma pista.
- **RN-05 [Cualquier lugar]:** Toda pista de la lista se puede mover a cualquier lugar, también antes de la actual. Las que quedan antes solo suenan con "Anterior", con "Toda la cola" o si un cambio del aleatorio las deja después de la actual.
- **RN-06 [Continuar una cola terminada]:** Si se mueve una pista con la cola terminada, "Siguiente" reproduce la primera reproducible que sigue a la actual, en cualquier modo de repetición, como al encolar (US-020, RN-06). Vale también si esa pista ya estaba después de la actual porque el aleatorio cambió con la cola terminada (US-019). Si no la sigue ninguna reproducible, rigen las reglas de US-018.
- **RN-07 [Toques pendientes]:** Si hay toques pendientes de "Siguiente" o "Anterior", se cuentan desde la pista de partida y sobre el orden nuevo, como en US-019 (RN-09).
- **RN-08 [Pistas que fallaron]:** Mover pistas no permite reintentar las que ya fallaron en una racha de fallos seguidos, como en US-019 (RN-08).
- **RN-09 [Se aplica al soltar]:** Mientras se arrastra, la reproducción sigue el orden anterior. Cada arrastre es un solo cambio.
- **RN-10 [Un arrastre a la vez]:** Mientras se arrastra una pista, los demás "≡" y los "✕" no responden.
- **RN-11 [Pista actual eliminada de la biblioteca]:** Si la pista actual se eliminó de la biblioteca, no aparece en la lista (US-021, RN-11), pero conserva su lugar entre las demás, como cualquier otra (RN-03), en todos los estados de la sesión. Si otra se suelta justo en ese lugar, queda después de ella. Por ejemplo, si P2 suena oculta entre P1 y P3, mover P4 al principio no cambia lo que sigue: suena P3. Si P4 se suelta entre P1 y P3, suena P4.
- **RN-12 [Sin datos de comportamiento]:** Solo se guarda el orden vigente de la cola. No se registran movimientos ni órdenes anteriores ([RNF-07] / Invariante 3).

---

## Interfaz

- **Fila de la pantalla "Cola":** se añade "≡" a la izquierda del título. Lo demás no cambia. Si la cola tiene una sola pista, "≡" no aparece.
- **Arrastre:** empieza al deslizar el dedo desde "≡", sin pulsación larga. Deslizar desde el resto de la fila desplaza la lista, como hoy.
- **Durante el arrastre:** la fila sigue al dedo, elevada sobre las demás, que se apartan para mostrar dónde quedará. Si se suelta más allá del principio o del final de la lista, queda en ese extremo.
- **Lector de pantalla:** cada fila ofrece "Subir" y "Bajar". La primera no ofrece "Subir" ni la última "Bajar". Tras mover, se anuncia "Movida al lugar N de M", con el lugar nuevo y el total de pistas de la lista. "≡" no se anuncia por separado.

| Estado | Qué se ve |
|---|---|
| Carga y vacío | Como en US-021 |
| Éxito al mover | La pista en su nuevo lugar. No hay aviso en pantalla |
| Error | No hay mensajes propios: si no se puede aplicar, la lista muestra la cola vigente |

**Boceto:** [022.preview.txt](./022.preview.txt)

---

## Alcance y Continuidad

**Extiende:** la pantalla "Cola" (US-021) y los cambios de la cola en tiempo real (US-020, US-021).

**Fuera de alcance:**

- Mover varias pistas a la vez
- Deshacer un movimiento o volver al orden inicial del álbum
- Ordenar la cola por título, artista u otro criterio
- Reordenar playlists (US-036)
- Abrir la cola desde la biblioteca (US-023)

**Limitación conocida:** hasta US-023, la pantalla "Cola" solo se abre desde la reproducción completa a la que se llega al reproducir un álbum, como en US-021.

**Historias relacionadas:**

- **US-015, US-017, US-018, US-019, US-020 y US-021:** prerrequisitos, ya implementados
- **US-023:** permitirá volver a la cola desde la biblioteca
- **US-030:** restaurará el orden guardado aquí
- **US-036:** reordenará playlists; puede reutilizar el mismo gesto

**Referencias:** EPIC-04, Release 1.1 | [RF-08], [RF-14] | [RNF-01], [RNF-05], [RNF-07] | CT-01, CT-02, CT-04, CT-07, CT-08, CT-10 | SDD §3.2 | `TRG-QUEUE-03`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Pantalla "Cola" con la lista en el orden de reproducción (`QueueScreen`, `QueueViewModel`) | Existe (US-021) | Añadir "≡", el arrastre y las acciones del lector de pantalla |
| Cola guardada con dos órdenes e identidad por lugar (`QueueItem`) | Existe (US-013, US-019) | Reutilizar |
| Guardar un orden de reproducción nuevo (`QueueDao.reorderPlayback`) | Existe para el aleatorio (US-019) | Reutilizar con el aleatorio activo. Falta cambiar los dos órdenes a la vez |
| Cambiar el orden al azar del motor sin interrumpir (`SkipEngine.shuffledOrder`) | Existe (US-019) | Reutilizar con el aleatorio activo |
| Mover una pista en el orden original del motor | No existe | Construir |
| Corrección de posiciones desplazadas | Existe para insertar y quitar (`QueueInsertion`, `QueueRemoval`) | Construir la equivalente para mover |
| Continuar una cola terminada | Existe, depende de las pistas encoladas (US-020, US-021) | Extender a las movidas (RN-06) |
| Cambios de la cola de uno en uno (`Mutex` compartido) | Existe (US-020, US-021) | Usar el mismo |
| Orden de mover y error `ReorderMismatch` | No existen; solo están en el contrato (`TRG-QUEUE-03`) | Construir |

**Avisos para el desarrollo:**

- El motor identifica las pistas por su lugar en el orden original. Con el aleatorio desactivado, mover una desplaza las referencias a la actual, la última que sonó, las que fallaron, la sesión detenida, los toques pendientes y la protección del punto de escucha.
- La lista de `QueueScreen` no tiene claves por fila a propósito: con ellas, seguiría a su primera fila visible al cambiar el orden. El arrastre probablemente las necesite, y la lista no debe desplazarse sola (US-021, Escenario 2).
- La cola guardada puede tener menos pistas que la cargada en el motor (RN-11). La orden de mover solo conoce las de la lista.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-QUEUE-03` | El orden original nunca cambia | Cambia con el aleatorio desactivado (RN-02) |
| `interfaces_contract.md`, `TRG-QUEUE-03` | No define el efecto con la cola terminada, con toques pendientes, sin sesión ni con la pista actual eliminada | Lo define (Escenarios 6 y 11, RN-07, RN-11) |
| `interfaces_contract.md`, `TRG-PLAY-03` | "Siguiente" continúa una cola terminada solo después de encolar | También después de mover (RN-06) |
| `interfaces_contract.md`, `ERR_REORDER_MISMATCH` | Solo lo asocia a las playlists | También a la cola: se descarta el movimiento sin aviso (Escenario 11) |
| `interfaces_contract.md`, `ERR_NO_ACTIVE_SESSION` | Solo lo asocia a encolar y quitar | También a mover |
| `domain_and_state_model.md`, `QueueItem.originalPosition` | Es un orden secuencial estable | Cambia al mover con el aleatorio desactivado (RN-02) |
| `architecture_blueprint.md`, `LoadedQueue` | Cambiar el orden no mueve ninguna posición del motor | Con el aleatorio desactivado, mover sí las cambia (RN-02) |
| `architecture_blueprint.md`, componentes de C-02 | No tiene un responsable de `TRG-QUEUE-03` en el motor; el caso de uso `ReorderQueueUseCase` ya está previsto | Añadirlo |
| `domain_and_state_model.md` [F-13] | Nombra el reordenamiento sin decir qué órdenes cambia | Precisarlo (RN-02) |
| `domain_and_state_model.md` §5.1 | No tiene transición para mover pistas | Añadirla: conserva el estado (RN-01) |
