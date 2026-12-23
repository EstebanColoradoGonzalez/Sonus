# Historia de Usuario

**Como** El Oyente,
**Quiero** ver la cola que estoy escuchando y quitar de ella las pistas que no me interesan,
**Para** decidir qué suena sin empezar otra cola.

## Descripción

La pantalla de reproducción completa tiene un botón "Cola" que abre una pantalla con todas las pistas de la cola, en el orden en que suenan y con la actual destacada. Cada pista tiene un botón "✕" que la quita de inmediato, sin confirmación.

Quitar una pista que no es la actual no altera lo que suena. Quitar la actual hace que la sesión pase a la siguiente y conserve su estado: si sonaba, sigue sonando; si estaba en pausa o detenida, no suena nada.

Quitar una pista de la cola no la elimina de la biblioteca ni borra el archivo.

---

## Criterios de Aceptación

En los ejemplos, el orden original de la cola es P1, P2, P3, P4, P5. Salvo que se indique otra cosa, todas las pistas son reproducibles y el aleatorio y la repetición están desactivados.

### Escenario 1: Ver la cola

- **Dado** que hay una sesión y P3 es la pista actual
- **Cuando** el Oyente toca "Cola" en la pantalla de reproducción completa
- **Entonces** ve en menos de 500 ms las cinco pistas en el orden en que suenan, incluidas las que ya sonaron, con P3 destacada y visible sin desplazarse; la reproducción no cambia

### Escenario 2: La vista se mantiene al día

- **Dado** que la pantalla "Cola" está abierta
- **Cuando** cambia la pista actual, el aleatorio o el contenido de la cola
- **Entonces** la lista y la pista destacada reflejan el cambio en menos de 500 ms, sin que el Oyente haga nada ni la lista se desplace

### Escenario 3: Quitar una pista que no es la actual

- **Dado** que P2 es la pista actual, en cualquier estado de la sesión
- **Cuando** el Oyente toca "✕" en otra pista
- **Entonces** esa pista desaparece de la lista y aparece el aviso "Quitada de la cola" en menos de 500 ms; la pista actual, la posición y el estado no cambian:

| Se quita | Cola resultante | Después de P2 suena |
|---|---|---|
| P1 | P2, P3, P4, P5 | P3 |
| P3 | P1, P2, P4, P5 | P4 |
| P5 | P1, P2, P3, P4 | P3 |

### Escenario 4: Quitar una de varias copias

- **Dado** que la cola es P1, P2, P4, P3, P4, P5
- **Cuando** el Oyente quita la primera P4
- **Entonces** la cola queda P1, P2, P3, P4, P5: la otra copia sigue en su lugar

### Escenario 5: Quitar la pista actual cuando hay otra después

- **Dado** que P2 es la pista actual y va por 1:00
- **Cuando** el Oyente la quita
- **Entonces** la cola queda P1, P3, P4, P5, aparece el aviso y P3 pasa a ser la actual desde su punto de inicio (RN-06). Si le toca sonar, lo hace en menos de 1 segundo:

| Estado con P2 | Estado con P3 |
|---|---|
| Sonando, preparando una pista o en error transitorio | Suena |
| En pausa | En pausa. "Reproducir" la inicia |
| Detenida | Detenida. "Reproducir" la inicia |

### Escenario 6: Quitar la pista actual cuando es la última

- **Dado** que P5 es la pista actual, sonando, en pausa o detenida
- **Cuando** el Oyente la quita
- **Entonces** el resultado depende del modo de repetición:

| Repetición | Resultado |
|---|---|
| Toda la cola | P1 pasa a ser la actual y conserva el estado, como en el Escenario 5 |
| Desactivada o "Una pista" | No suena nada: la cola queda terminada y señala P4. "Anterior" la reproduce desde el inicio |

### Escenario 7: Quitar la pista actual con "Una pista"

- **Dado** que P2 suena con la repetición en "Una pista"
- **Cuando** el Oyente la quita
- **Entonces** suena P3, que pasa a ser la que se repite

### Escenario 8: Quitar con el aleatorio activo

- **Dado** que el aleatorio está activo y la cola suena en el orden P3, P5, P1, P4, P2
- **Cuando** el Oyente quita una pista
- **Entonces** sale de los dos órdenes, sin que se barajen las demás:

| Pista actual | Se quita | Orden con el aleatorio activo | Orden al desactivarlo |
|---|---|---|---|
| P5 | P1 | P3, **P5**, P4, P2 | P2, P3, P4, **P5** |
| P5 | P5 | P3, **P1**, P4, P2 | **P1**, P2, P3, P4 |

En negrita, la pista actual después de quitar.

### Escenario 9: Quitar con la cola terminada

- **Dado** que la cola terminó en P5
- **Cuando** el Oyente quita una pista
- **Entonces** no suena nada y el resultado depende de la pista:

| Situación | Se quita | Resultado |
|---|---|---|
| Sin pistas después de P5 | P2 | La cola sigue terminada en P5 |
| Sin pistas después de P5, repetición desactivada o "Una pista" | P5 | La cola sigue terminada y señala P4 |
| Sin pistas después de P5, "Toda la cola" | P5 | P1 pasa a ser la actual, detenida |
| Con X encolada después de P5 (US-020) | X | La cola sigue terminada en P5 y "Siguiente" vuelve a depender solo del modo de repetición |
| Con X encolada después de P5 (US-020) | P5 | X pasa a ser la actual, detenida. "Reproducir" la inicia |
| Con P2 después de P5, porque el aleatorio cambió con la cola ya terminada (US-019) | P5 | P2 pasa a ser la actual, detenida |

### Escenario 10: Quitar la única pista que queda

- **Dado** que la cola solo tiene P1
- **Cuando** el Oyente la quita, en cualquier estado y modo de repetición
- **Entonces** la sesión se cierra: el audio se detiene, los controles del sistema se retiran y la pantalla "Cola" muestra "La cola está vacía", además del aviso; al volver, la pantalla de reproducción completa muestra "Inactivo", sin controles ni botón "Cola"

### Escenario 11: Pistas no reproducibles en la cola

- **Dado** que la cola es P1, P2, P3, P4, P5 y la biblioteca marca P3 como "No reproducible"
- **Cuando** el Oyente ve la cola
- **Entonces** P3 aparece en su lugar con el texto "No reproducible" y se puede quitar; si en cambio el Oyente quita P2 mientras suena, P3 se omite y suena P4

### Escenario 12: Sin sesión

- **Dado** que no hay sesión, aunque quede guardada una cola de una vez anterior
- **Cuando** el Oyente está en la pantalla de reproducción completa
- **Entonces** el botón "Cola" no aparece

### Escenario 13: La cola reducida se guarda

- **Dado** que el Oyente quitó una pista hace 1 segundo o más
- **Cuando** la aplicación se cierra de forma forzada
- **Entonces** la cola guardada no incluye esa pista, conserva el orden de las demás en los dos órdenes y señala la pista actual que quedó después de quitar; si se quitó la única, la cola guardada está vacía

---

## Reglas de Negocio

- **RN-01 [Solo la cola]:** Quitar una pista no cambia la biblioteca ni el archivo. Se puede volver a encolar.
- **RN-02 [Un lugar, no una pista]:** Se quita el lugar elegido de la cola. Las demás copias de la misma pista se quedan.
- **RN-03 [Orden de las demás]:** La pista sale del orden de reproducción y del original. Las demás conservan su orden relativo en los dos.
- **RN-04 [Modos]:** Quitar nunca cambia los modos de aleatorio y repetición, tampoco al vaciar la cola.
- **RN-05 [Qué pista sigue a la actual]:** Al quitar la actual, pasa a serlo la primera reproducible que la sigue en el orden vigente y, con "Toda la cola", se continúa por el principio. Si la elegida no llega a cargar, se prueba la siguiente con la misma regla; con la sesión detenida, eso se comprueba al tocar "Reproducir" (US-017). El estado se conserva; una cola terminada queda detenida en esa pista.
- **RN-06 [Punto de inicio y de escucha]:** Quitar la actual equivale a salir de ella con "Siguiente" (US-015): si es un podcast, se guarda su punto de escucha con las mismas reglas, y si la nueva actual es un podcast con punto guardado, empieza ahí. Quitar una pista que no es la actual, o cualquiera con la cola terminada, no cambia ningún punto de escucha.
- **RN-07 [Nada después]:** Si la RN-05 no encuentra ninguna pista, la cola queda terminada y señala la reproducible más cercana antes de la quitada. Si tampoco hay, señala la más cercana que quede en la cola, primero hacia atrás. Rigen las reglas vigentes de la cola terminada.
- **RN-08 [Cola vacía]:** Sin pistas en la cola no hay sesión, salvo en el caso de la RN-11. Encolar responde como en US-020 (Escenario 9) y para escuchar hay que reproducir un contenido.
- **RN-09 [Toques pendientes]:** Si hay toques pendientes de "Siguiente" o "Anterior", la pista actual es la que muestra la pantalla. Al quitar otra, los toques se cuentan sobre la cola reducida. Al quitar la actual, se descartan y se aplica la RN-05 como si sonara.
- **RN-10 [Un toque, una pista]:** Después de quitar una pista, los toques en "✕" durante los 300 ms siguientes no tienen efecto. Así, un doble toque no quita la pista que ocupa su lugar. Quitar una pista que ya salió de la cola no tiene efecto ni aviso.
- **RN-11 [Pista actual eliminada de la biblioteca]:** Si la pista que suena se eliminó de la biblioteca, sigue sonando pero no aparece en la lista, y ninguna otra se destaca. Quitar las demás no la interrumpe. Si se quitan todas, se muestra "La cola está vacía" y la sesión sigue mientras esa pista suene o esté en pausa: aún se puede encolar, como en US-020 (RN-08). Si no se encola nada, la sesión se cierra cuando la pista termina o el Oyente pulsa "Siguiente", "Anterior" o "Detener", en cualquier modo de repetición. Si ya estaba detenida o terminada, se cierra al quitar la última.
- **RN-12 [Sin datos de comportamiento]:** No se registra qué pistas se quitaron ni cuándo ([RNF-07] / Invariante 3).

---

## Interfaz

- **Pantalla de reproducción completa:** botón "Cola" en la barra superior, a la derecha. Aparece siempre que hay sesión, también detenida o terminada.
- **Pantalla "Cola":** título "Cola", botón para volver y la lista.
- **Fila:** título, y artista debajo. Si faltan, "Sin título" y "Sin artista". A la derecha, "✕". La actual se destaca con color y con el texto "Pista actual". Las no reproducibles muestran "No reproducible".
- **Interacción:** solo responde "✕"; tocar el resto de la fila no hace nada. Al quitar una pista, la lista conserva su desplazamiento. Solo se sitúa en la pista actual al abrirse.
- **Lector de pantalla:** "✕" se anuncia como "Quitar de la cola" seguido del título, o de "Sin título". La pista actual y los avisos también se anuncian.

| Estado | Qué se ve |
|---|---|
| Carga | La lista en blanco hasta tener los datos. Nunca "La cola está vacía" |
| Éxito al quitar | Aviso "Quitada de la cola". Si se quitan varias seguidas, el más reciente reemplaza al anterior |
| Vacío | "La cola está vacía" |
| Error | No hay mensajes de error propios: las pistas que fallan se omiten (US-015, US-018) |

**Boceto:** [021.preview.txt](./021.preview.txt)

---

## Alcance y Continuidad

**Extiende:** la pantalla de reproducción completa (US-013) y los cambios de la cola en tiempo real (US-020).

**Fuera de alcance:**

- Reordenar la cola (US-022)
- Vaciar la cola de una vez o quitar varias pistas a la vez
- Deshacer, y quitar deslizando la fila
- Reproducir una pista tocándola en la cola
- Abrir la cola desde la biblioteca o desde los controles del sistema
- Restaurar la sesión al volver a abrir la aplicación (US-030)

**Orden de implementación:** el del mapa: US-021, US-022 y US-023. Esta historia no depende de las otras dos.

**Limitación conocida:** hasta US-023, al volver a la biblioteca no se puede regresar a la reproducción completa sin reemplazar la cola. Mientras tanto, la pantalla "Cola" solo se abre desde la reproducción completa a la que se llega al reproducir un álbum, y una pista encolada desde la biblioteca no se puede quitar. US-023 lo resuelve sin cambiar esta historia.

**Historias relacionadas:**

- **US-013, US-015, US-017, US-018, US-019 y US-020:** prerrequisitos, ya implementados
- **US-022:** añadirá el reordenamiento a la pantalla "Cola"
- **US-023:** permitirá volver al reproductor desde la biblioteca
- **US-030:** restaurará la cola guardada aquí

**Referencias:** EPIC-04, Release 1.1 | [RF-08], [RF-09], [RF-14] | [RNF-01], [RNF-05], [RNF-07] | CT-01, CT-02, CT-03, CT-04, CT-07, CT-08, CT-10 | SDD §3.1 (contexto de la cola activa) y §3.2

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Cola guardada con dos órdenes e identidad por lugar (`QueueItem`) | Existe (US-013, US-019) | Reutilizar |
| Cambios de la cola atendidos de uno en uno (`TrackEnqueueCoordinator`) | Existe, solo para añadir (US-020) | Extender a quitar |
| Corrección de posiciones desplazadas (`QueueInsertion.relocate`) | Existe para insertar | Construir la equivalente para quitar |
| Guardado de los dos órdenes en una transacción (`QueueDao.enqueue`) | Existe para insertar | Construir la baja |
| Saltos, repetición, fallos y cola terminada | Existen (US-015, US-018) | Reutilizar. Pasar a otra pista sin sonar, en pausa o detenida, es nuevo |
| Observación de la cola guardada (`ActivePlaybackDao`) | Existe, en orden original y sin título ni artista | Construir la vista en el orden de reproducción |
| Cerrar la sesión por quedarse sin pistas | No existe | Construir |
| Orden de quitar | No existe; solo está en el contrato (`TRG-QUEUE-02`) | Construir |
| Pantalla de la cola | No existe | Construir |

**Avisos para el desarrollo:**

- El motor identifica las pistas por su lugar en el orden original. Quitar una desplaza las siguientes y, con ellas, las referencias a la pista actual, la última que sonó, las que fallaron, la sesión detenida y la protección del punto de escucha.
- El motor de audio podría pasar por su cuenta a otra pista al quitarle la actual. El destino y el estado los deciden las reglas de esta historia.
- La cola guardada puede tener menos pistas que la cargada en el motor, si alguna se eliminó de la biblioteca (RN-11).

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-QUEUE-02` | Si la cola queda vacía, `STOPPED` | La sesión se cierra y queda sin sesión, `IDLE` (Escenario 10) |
| `interfaces_contract.md`, `TRG-QUEUE-02` | El puntero avanza a la siguiente reproducible, sin decir si suena ni qué ocurre en la última | Define el estado y el final de la cola (Escenarios 5, 6 y 9) |
| `interfaces_contract.md` §2.5 | No hay consulta para observar la cola | La pantalla "Cola" la necesita (Escenarios 1 y 2) |
| `domain_and_state_model.md` [F-13] | El puntero se conserva ante los cambios de la cola | Cambia al quitar la pista actual (RN-05, RN-07) |
| `domain_and_state_model.md` §5.1 | No tiene transiciones para quitar pistas | Añadirlas, incluida `QUEUE_ENDED` → `STOPPED` (Escenario 9) |
