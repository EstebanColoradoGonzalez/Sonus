# Historia de Usuario

**Como** El Oyente,
**Quiero** añadir pistas a la cola que estoy escuchando, justo después de la actual o al final,
**Para** decidir qué suena después sin interrumpir la escucha ni empezar otra cola.

## Descripción

Cada pista reproducible de la biblioteca tiene un botón "⋮" con dos opciones:

- **"Reproducir a continuación":** añade la pista justo después de la actual.
- **"Añadir al final de la cola":** añade la pista después de todas las demás.

Encolar nunca interrumpe el audio, no inicia la reproducción y no cambia de pantalla. Un aviso breve confirma el resultado.

Para encolar debe haber una sesión, es decir, una cola cargada en el reproductor. También cuenta la que siguió sonando con la aplicación cerrada, pero no una cola que solo quedó guardada de una vez anterior (US-030). La sesión puede estar preparando una pista, sonando, en pausa, en error transitorio, detenida o con la cola terminada.

---

## Criterios de Aceptación

En los ejemplos, el orden original de la cola es P1, P2, P3, P4, P5, y X, A y B son pistas de la biblioteca. Salvo que se indique otra cosa, el aleatorio y la repetición están desactivados.

### Escenario 1: Reproducir a continuación

- **Dado** que P2 es la pista actual, sonando o en pausa
- **Cuando** el Oyente elige "Reproducir a continuación" en X
- **Entonces** la cola queda P1, P2, X, P3, P4, P5 y aparece el aviso "Añadida después de la pista actual" en menos de 500 ms; la pista actual, la posición y el estado de la reproducción no cambian, y al terminar P2 suena X

### Escenario 2: Añadir al final de la cola

- **Dado** que P2 es la pista actual, sonando o en pausa
- **Cuando** el Oyente elige "Añadir al final de la cola" en X
- **Entonces** la cola queda P1, P2, P3, P4, P5, X y aparece el aviso "Añadida al final de la cola" en menos de 500 ms; la pista actual, la posición y el estado de la reproducción no cambian, y al terminar P5 suena X

### Escenario 3: Encolar varias pistas

- **Dado** que P2 es la pista actual
- **Cuando** el Oyente encola varias pistas, una tras otra
- **Entonces** la cola queda así:

| Acciones, en orden | Cola resultante |
|---|---|
| "Reproducir a continuación" en A y luego en B | P1, P2, B, A, P3, P4, P5 |
| "Añadir al final" en A y luego en B | P1, P2, P3, P4, P5, A, B |
| "Reproducir a continuación" en A, dos veces | P1, P2, A, A, P3, P4, P5 |
| "Añadir al final" en P4, que ya está en la cola | P1, P2, P3, P4, P5, P4 |

### Escenario 4: Encolar desde cualquier lista de pistas

- **Dado** que hay una sesión
- **Cuando** el Oyente abre "⋮" en una pista reproducible de Música, Podcasts, un álbum o los resultados de una búsqueda
- **Entonces** ve las dos opciones y funcionan igual en todas las listas; después de elegir, sigue en la misma lista, con la misma búsqueda y el mismo orden

### Escenario 5: Encolar con el aleatorio activo

- **Dado** que el aleatorio está activo, la cola suena en el orden P3, P5, P1, P4, P2 y la pista actual es P5
- **Cuando** el Oyente encola X
- **Entonces** X queda en el lugar pedido, sin que se barajen las demás, y conserva un lugar definido al desactivar el aleatorio:

| Opción | Orden con el aleatorio activo | Orden al desactivarlo |
|---|---|---|
| Reproducir a continuación | P3, P5, **X**, P1, P4, P2 | P1, P2, P3, P4, P5, **X** |
| Añadir al final | P3, P5, P1, P4, P2, **X** | P1, P2, P3, P4, P5, **X** |

Si la pista actual fuera P1, con el orden P3, P5, P1, P4, P2, "Reproducir a continuación" daría P3, P5, P1, **X**, P4, P2 y, al desactivar el aleatorio, P1, **X**, P2, P3, P4, P5.

### Escenario 6: Encolar según el modo de repetición

- **Dado** que P5, la última de la cola, está sonando
- **Cuando** el Oyente encola X con cualquiera de las dos opciones
- **Entonces** se aplican las reglas de US-018 sobre la cola ampliada:

| Situación | Desactivada | Toda la cola | Una pista |
|---|---|---|---|
| Termina P5 | Suena X | Suena X | Suena P5 desde el inicio |
| "Siguiente" en P5 | Suena X | Suena X | Suena X, que pasa a ser la que se repite |
| Termina X | La cola queda terminada | Suena P1, y X vuelve a sonar en cada vuelta | Suena X desde el inicio |

### Escenario 7: Sesión detenida

- **Dado** que la sesión está detenida en P2 (US-017)
- **Cuando** el Oyente encola X
- **Entonces** X se añade en el lugar pedido y aparece el aviso; no suena nada y la sesión sigue detenida en la misma pista y posición. "Reproducir" continúa P2 desde ahí, y X suena cuando le corresponde

### Escenario 8: Cola terminada

- **Dado** que la cola terminó en P5
- **Cuando** el Oyente encola X con cualquiera de las dos opciones
- **Entonces** aparece el aviso, no suena nada, P5 sigue siendo la pista actual y los controles funcionan así:

| Control | Resultado |
|---|---|
| Siguiente | Habilitado en todos los modos de repetición. Suena X |
| Anterior | Suena P5 desde el inicio, como hoy. Al terminar se aplica el Escenario 6: suena X, salvo con "Una pista", que repite P5 |
| Reproducir | Oculto, como hoy |

### Escenario 9: Sin sesión

- **Dado** que no hay sesión: el reproductor no tiene ninguna cola cargada
- **Cuando** el Oyente elige cualquiera de las dos opciones en una pista
- **Entonces** aparece el aviso "Reproduce algo primero para poder añadir pistas a la cola"; no se encola nada, no suena nada y no cambia la cola guardada de una sesión anterior

### Escenario 10: Pistas no reproducibles

- **Dado** que la biblioteca marca una pista como "No reproducible"
- **Cuando** el Oyente la ve en cualquier lista
- **Entonces** la pista no tiene botón "⋮" y no se puede encolar

### Escenario 11: La pista encolada deja de estar disponible

- **Dado** que el Oyente eligió encolar X
- **Cuando** X desaparece o no se puede reproducir
- **Entonces** el resultado depende del momento:

| Momento | Resultado |
|---|---|
| X ya no está en la biblioteca al elegir la opción | Aparece el aviso "Esta pista ya no está en tu biblioteca" y la cola no cambia |
| X se elimina de la biblioteca después de encolarla | Todas sus copias salen de la cola (US-008) |
| X no se puede reproducir al llegar a ella | Se omite, según las reglas de US-015 y US-018 |

### Escenario 12: Encolar un podcast

- **Dado** que el Oyente encoló un podcast con punto de escucha en 40:00
- **Cuando** la reproducción llega a él
- **Entonces** su punto de inicio sigue las reglas vigentes: si el Oyente llega con "Siguiente" o "Anterior", empieza en 40:00 (US-015); si la cola llega por sí sola, empieza en 0:00 y el punto guardado no cambia (US-018)

### Escenario 13: La cola ampliada se guarda

- **Dado** que el Oyente encoló X hace 1 segundo o más
- **Cuando** la aplicación se cierra de forma forzada
- **Entonces** la cola guardada incluye X en su lugar, tanto en el orden de reproducción como en el original, y sigue señalando la misma pista actual

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Permite modificar la cola en tiempo real, como prevé el SDD (§3.2). Pertenece a la Iteración de Expansión (Release 1.1), no al MVP

### Reglas de Negocio

- **RN-01 [No interrumpe]:** Encolar nunca reproduce, pausa ni cambia la pista actual o su posición. Tampoco cambia los modos de aleatorio y repetición.
- **RN-02 [La última elegida va primero]:** "Reproducir a continuación" siempre ubica la pista justo después de la actual, delante de las que se encolaron antes de la misma forma.
- **RN-03 [Copias permitidas]:** Una pista puede estar varias veces en la cola. Cada elección añade una copia independiente, también si es la pista actual.
- **RN-04 [Lugar en los dos órdenes]:** La pista encolada ocupa un lugar en el orden de reproducción y otro en el original. En los dos queda después de la pista actual, o al final, según la opción elegida. Las demás pistas conservan su orden relativo.
- **RN-05 [Pertenece a la cola]:** Una vez encolada, la pista se trata como cualquier otra: se baraja al volver a activar el aleatorio, se repite con "Toda la cola" y se puede alcanzar con "Anterior".
- **RN-06 [Continuar una cola terminada]:** Después de encolar en una cola terminada, "Siguiente" continúa desde la pista actual: suena la primera reproducible que la sigue en el orden vigente, en cualquier modo de repetición. Normalmente es la encolada. Si el orden cambió con la cola ya terminada (US-019), puede haber otras antes. Se aplica hasta que vuelva a sonar una pista. Si después de la actual no queda ninguna reproducible, rigen las reglas de US-018 para la cola terminada. Esta regla modifica, solo después de encolar, lo que definieron US-015 (Escenario 5), US-017 (Escenario 13 y RN-07), US-018 (Escenario 9) y US-019 (Escenario 9).
- **RN-07 [Ráfaga en curso]:** Si el Oyente encola mientras hay toques pendientes de "Siguiente" o "Anterior", la pista actual es la que muestra la pantalla. Los toques se cuentan sobre la cola ya ampliada, como en US-019.
- **RN-08 [Pista actual eliminada]:** Si la pista que suena se eliminó de la biblioteca, "Reproducir a continuación" ubica la nueva justo después de ella, y suena cuando le corresponde según el modo de repetición.
- **RN-09 [Contenido nuevo]:** Reproducir otro contenido reemplaza la cola completa, incluidas las pistas encoladas (US-013). Si el Oyente encola justo después, la pista va a la cola nueva.
- **RN-10 [Pista en preparación]:** Mientras se prepara una pista o se salta un fallo, se aplican los Escenarios 1 y 2 sobre la pista que muestra el reproductor.
- **RN-11 [Sin datos de comportamiento]:** Solo se guarda la cola actual. No se registra qué pistas se encolaron, cuándo ni desde dónde ([RNF-07] / Invariante 3).

### Interfaz

- **Listas de pistas de la biblioteca:** Música, Podcasts, vista de álbum y resultados de búsqueda. Cada pista reproducible tiene un botón "⋮" a la derecha.
- **Pantalla de reproducción completa:** solo cambia la disponibilidad de "Siguiente" con la cola terminada (Escenario 8).

#### Detalle de Interfaz de Usuario

- **Diseño general:** El botón "⋮" ocupa el extremo derecho de la fila, donde las pistas no reproducibles muestran "No reproducible".
- **Campos y controles:** "⋮" abre un menú con "Reproducir a continuación" y "Añadir al final de la cola", en ese orden. Tocar "⋮" no reproduce la pista. Tocar el resto de la fila funciona como hoy: reproduce dentro de un álbum y no hace nada en las demás listas.
- **Lector de pantalla:** El botón se anuncia como "Opciones de" seguido del título de la pista, o de "Sin título" si no lo tiene. Los avisos también se anuncian.
- **Flujo de navegación visual:** El Oyente abre el menú, elige una opción, el menú se cierra y permanece en la misma lista. Tocar fuera del menú lo cierra sin encolar.
- **Mensajes y feedback:** Los avisos son breves y no bloquean. Si se encolan varias pistas seguidas, el aviso más reciente reemplaza al anterior. Si no hay sesión y la pista tampoco existe ya, aparece el aviso de que no hay sesión.

| Situación | Aviso |
|---|---|
| Reproducir a continuación | Añadida después de la pista actual |
| Añadir al final de la cola | Añadida al final de la cola |
| Sin sesión | Reproduce algo primero para poder añadir pistas a la cola |
| La pista ya no existe | Esta pista ya no está en tu biblioteca |

### Sistemas Externos

- **Sistema operativo Android:** sus controles de "Siguiente" y "Anterior" recorren la cola ampliada. Solo integración. No se encola desde el sistema.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente elige "Reproducir a continuación" en una pista de la biblioteca. Puede repetirse.
- El Oyente elige "Añadir al final de la cola" en una pista de la biblioteca. Puede repetirse.
- El Oyente pulsa "Siguiente" con la cola terminada, después de encolar.

### Entidades del Dominio

- Cola de Reproducción (incluye el orden original y el de reproducción)
- Sesión de Reproducción
- Archivo de Audio

### Alcance y Continuidad

Esta historia amplía la reproducción y la cola ya construidas (US-013 a US-019). Encolar es una capacidad nueva. El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-23, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Cola guardada con orden original y de reproducción | Existe (US-013, US-019) | Reutilizar |
| Pista repetida en la cola | El modelo guardado la admite: cada lugar de la cola tiene identidad propia (US-013) | Reutilizar |
| Guardar cambios de la cola | Solo se reemplaza completa o se cambia su orden de reproducción | Construir la inserción |
| Cola cargada en el motor de audio | Queda fija al cargarse | Añadir pistas sin cortar el audio |
| "Siguiente", "Anterior", fin de pista, fallos y repetición | Existen (US-015, US-018, US-019) | Reutilizar sobre la cola ampliada |
| "Siguiente" con la cola terminada | Solo funciona con "Toda la cola", y va a la primera pista | Aplicar la RN-06 después de encolar |
| Avisos breves en la biblioteca | Existen (US-013) | Reutilizar, con textos nuevos |
| Opciones por pista en la biblioteca | No existen | Construir |
| Orden de encolar | No existe; solo está descrita en el contrato (`TRG-QUEUE-01`) | Construir |

**Limitación conocida:** al salir de la pantalla de reproducción completa hacia la biblioteca, hoy solo se vuelve a ella reproduciendo un álbum, lo que reemplaza la cola. Mientras no exista el mini-reproductor (US-023), después de encolar el Oyente solo puede controlar la reproducción desde la notificación, la pantalla de bloqueo o unos auriculares. Con la sesión detenida, la notificación tampoco está disponible (US-017).

**Fuera de alcance:**

- Encolar un álbum, artista, género o playlist completos, o varias pistas seleccionadas a la vez
- Iniciar la reproducción desde las listas de Música, Podcasts o búsqueda fuera de un álbum (US-013)
- Quitar pistas de la cola (US-021), reordenarla (US-022) o deshacer lo encolado
- Ver la cola
- Mini-reproductor (US-023)
- Restauración de la sesión al volver a abrir la aplicación (US-030). Aquí solo se guarda la cola ampliada

### Preview de Interfaz

**Preview:** [020.preview.txt](./020.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-08], [RF-14] | [RNF-01], [RNF-05], [RNF-07]
**Restricciones transversales:** CT-01, CT-02, CT-04, CT-07, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-QUEUE-01`, `TRG-PLAY-03/04`) | `docs/architecture/domain_and_state_model.md` §3 ([F-2], [F-3], [F-8], [F-13]) y §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-23) que obligan a actualizar o precisar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `domain_and_state_model.md` [F-13] | El orden original solo cambia al reordenar. Contradice a `TRG-QUEUE-01`, que lo reescribe al encolar | Encolar inserta la pista en los dos órdenes (RN-04) |
| `interfaces_contract.md`, `TRG-QUEUE-01` | No define el lugar en cada orden con el aleatorio activo | Lo define (Escenario 5) |
| `interfaces_contract.md`, `TRG-QUEUE-01` | Con la cola vacía y sin sesión, encola sin iniciar la reproducción | No encola y muestra un aviso (Escenario 9) |
| `interfaces_contract.md`, `TRG-QUEUE-01` | No define el efecto con la sesión detenida o la cola terminada | Encola sin sonar (Escenarios 7 y 8) |
| `interfaces_contract.md`, `TRG-PLAY-03`, y `domain_and_state_model.md` §5.1 | Con la cola terminada, "Siguiente" no tiene efecto, salvo con "Toda la cola", que va a la primera pista | Después de encolar, continúa desde la pista actual en cualquier modo (RN-06) |

**Notas de la revisión de código, para el Arquitecto** (deducidas del código, sin comprobar en dispositivo):

- El motor identifica las pistas por su lugar en el orden original. Insertar una pista desplaza a las siguientes, y con ellas las referencias a la pista actual, la última que sonó, las que fallaron, la sesión detenida y la protección del punto de escucha.
- El motor de audio decide por su cuenta el lugar de las pistas añadidas a un orden aleatorio. Habrá que fijar el orden de esta historia después de insertar.
- La cola guardada puede tener menos pistas que la cargada en el motor, si alguna se eliminó de la biblioteca.
- La pantalla decide si "Siguiente" está disponible con la cola terminada según el modo de repetición. Ahora también necesita saber si se encoló algo.
- La biblioteca muestra hoy los avisos uno tras otro. Para que el más reciente reemplace al anterior hará falta cambiarlo.
- La lista se actualiza sola, así que la fila de una pista eliminada puede desaparecer antes de elegir la opción. Ese caso del Escenario 11 quizá solo se pueda comprobar con pruebas automatizadas.
- Hasta US-023, el estado de los botones de los Escenarios 7 y 8 se comprueba con pruebas automatizadas. Su efecto se puede comprobar a mano con unos auriculares o, con la cola terminada, desde la notificación si sigue visible.
- Al abrir la aplicación puede haber una cola guardada de una sesión anterior. No cuenta como sesión hasta US-030.

**Historias relacionadas:**

- **US-010, US-011, US-013, US-015, US-017, US-018 y US-019:** prerrequisitos, ya implementados
- **US-021 y US-022:** completan la modificación de la cola
- **US-023:** permitirá volver al reproductor desde la biblioteca
- **US-024 y US-030:** completan los podcasts y la restauración de la sesión
- **US-031, US-034 y US-038:** podrán añadir sus opciones al menú de cada pista

**Lecciones aprendidas:** Desde US-014, todas las órdenes de reproducción pasan por un único punto que aplica las reglas y guarda. Conviene mantener ese criterio. La reproducción real y los controles del sistema aún no se han probado en un dispositivo.

---

## Definición de Terminado (Inicial)

- [ ] Los 13 escenarios de aceptación se cumplen
- [ ] Sin encolar nada, el comportamiento de US-013 a US-019 no cambia
- [ ] Encolar no corta el audio ni mueve la posición
- [ ] Los dos órdenes de la cola quedan sin huecos ni lugares repetidos después de encolar
- [ ] El menú y los avisos se pueden usar con lector de pantalla
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
