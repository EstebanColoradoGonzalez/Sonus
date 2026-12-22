# Historia de Usuario

**Como** El Oyente,
**Quiero** detener la reproducción con un solo toque,
**Para** terminar mi sesión de escucha, silenciar la aplicación y retirar sus controles del sistema sin perder el punto en el que iba.

## Descripción

La pantalla de reproducción completa incorpora un botón "Detener". Al pulsarlo, el audio cesa, la notificación desaparece y la sesión queda guardada como detenida, con su pista, su posición y su cola.

Detener no es lo mismo que pausar: la pausa mantiene la sesión abierta y sus controles en el sistema; detener la cierra. El Oyente puede retomarla después con "Reproducir", "Siguiente" o "Anterior".

La historia distingue dos situaciones que hoy se ven igual, como "Detenido":

- **Sesión detenida:** el Oyente la detuvo. Conserva la posición y se puede retomar.
- **Cola terminada:** ya no quedaban pistas (US-015). Vuelve al inicio de la última pista y su comportamiento no cambia.

---

## Criterios de Aceptación

### Escenario 1: Detener mientras suena o en pausa

- **Dado** que hay una pista en reproducción o en pausa
- **Cuando** el Oyente pulsa "Detener"
- **Entonces** el audio cesa y la pantalla muestra "Detenido" en menos de 500 ms, sin pedir confirmación y sin salir de la pantalla; la pista, la posición y la cola se conservan

### Escenario 2: Retiro de los controles del sistema

- **Dado** que hay una sesión activa con la notificación visible
- **Cuando** el Oyente detiene la reproducción
- **Entonces** los controles de Sonus desaparecen de la notificación y de la pantalla de bloqueo en menos de 500 ms, y la reproducción no se reanuda por sí sola, tampoco al terminar una llamada o al cerrarse otra aplicación de audio

### Escenario 3: Reproducir después de detener

- **Dado** que la sesión está detenida y la aplicación sigue abierta, aunque haya pasado a segundo plano
- **Cuando** el Oyente pulsa "Reproducir" en la pantalla o en unos auriculares
- **Entonces** la misma pista suena desde la posición guardada en menos de 1 segundo, sea música o podcast, y los controles del sistema vuelven a aparecer

### Escenario 4: "Siguiente" y "Anterior" después de detener

- **Dado** que la sesión está detenida y la aplicación sigue abierta
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** se aplican las reglas de US-015 sobre la pista y la posición guardadas:

| Situación | Control | Resultado |
|---|---|---|
| Hay una pista reproducible después | Siguiente | Suena esa pista |
| No hay una pista reproducible después | Siguiente | La cola queda terminada sin que suene nada, y los controles del sistema siguen retirados |
| Posición guardada mayor a 3 segundos | Anterior | La misma pista suena desde el inicio |
| Posición guardada de 3 segundos o menos | Anterior | Suena la pista reproducible anterior; si no hay, la misma pista desde el inicio |

### Escenario 5: Barra de progreso con la sesión detenida

- **Dado** que la sesión está detenida
- **Cuando** el Oyente mira la pantalla de reproducción completa o llega una orden de buscar desde cualquier superficie
- **Entonces** la barra aparece deshabilitada en la posición guardada, con el tiempo transcurrido y el total (si la duración se desconoce, la barra queda al inicio y el total muestra "--:--", como en US-016), y la orden no tiene efecto ni muestra error

### Escenario 6: Punto de escucha de un podcast

- **Dado** que la pista actual es un podcast que ya empezó a sonar, en reproducción o en pausa, en una posición anterior al final
- **Cuando** el Oyente detiene la reproducción
- **Entonces** esa posición queda guardada como punto de escucha, salvo en el caso del Escenario 7; en la música no se guarda ningún punto de escucha

### Escenario 7: Detener un podcast recién reiniciado con "Anterior"

- **Dado** que un podcast iba en 40:00 y el Oyente lo reinició con "Anterior", sin pausarlo ni buscar una posición después
- **Cuando** lo detiene a los 3 segundos o menos de haberlo reiniciado
- **Entonces** el punto de escucha sigue siendo 40:00 y la sesión conserva la posición en que se detuvo; si lo detiene después de más de 3 segundos, el punto de escucha es la posición en que se detuvo

### Escenario 8: Detener mientras se prepara una pista

- **Dado** que una pista se está preparando, o se está saltando una pista que falló
- **Cuando** el Oyente pulsa "Detener"
- **Entonces** no llega a sonar nada y la sesión queda detenida en la pista que mostraba la pantalla, en la posición que mostraba; si esa pista es un podcast que aún no había empezado a sonar, su punto de escucha no cambia

### Escenario 9: Detener durante toques rápidos

- **Dado** que el Oyente pulsó "Siguiente" o "Anterior" una o varias veces seguidas y la pantalla aún muestra la pista original (si ya muestra la de destino, rige el Escenario 8)
- **Cuando** pulsa "Detener"
- **Entonces** los toques pendientes se descartan, no suena ninguna pista y la sesión queda detenida en la pista original, en la posición que tenía antes de los toques; si es un podcast, se aplican los Escenarios 6 y 7. Si antes de los toques la cola estaba terminada, vuelve a quedar terminada

### Escenario 10: Detener sin nada que detener

- **Dado** que no hay sesión, la sesión ya está detenida o la cola está terminada
- **Cuando** llega una orden de detener desde cualquier superficie
- **Entonces** no ocurre nada, no se muestra error y la sesión guardada no cambia; si la cola está terminada y la orden viene de descartar la notificación, esta desaparece

### Escenario 11: Orden de detener desde el sistema

- **Dado** que hay una sesión activa, con la aplicación en primer plano o no
- **Cuando** el Oyente descarta la notificación deslizándola, o el sistema operativo o unos auriculares envían la orden de detener
- **Entonces** se obtiene el mismo resultado que con el botón de la pantalla, incluido el guardado de la sesión y del punto de escucha

### Escenario 12: Guardado de la sesión

- **Dado** que el Oyente acaba de detener la reproducción
- **Cuando** la aplicación se cierra de forma forzada 1 segundo después o más
- **Entonces** la sesión guardada queda como detenida y conserva la pista, la posición y la cola

### Escenario 13: Controles visibles según la situación

- **Dado** que el Oyente está en la pantalla de reproducción completa
- **Cuando** cambia la situación de la reproducción
- **Entonces** los controles se muestran según esta tabla:

| Situación | Detener | Reproducir / Pausar | Anterior | Siguiente |
|---|---|---|---|---|
| Reproduciendo o preparando | Habilitado | Pausar | Habilitado | Habilitado |
| En pausa | Habilitado | Reproducir | Habilitado | Habilitado |
| Error transitorio, mientras salta de pista | Habilitado | Oculto | Habilitado | Habilitado |
| Sesión detenida | Deshabilitado | Reproducir | Habilitado | Habilitado |
| Cola terminada | Deshabilitado | Oculto | Habilitado | Deshabilitado |
| Sin sesión | Oculto | Oculto | Oculto | Oculto |

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Da al Oyente un cierre voluntario de la escucha, previsto en el SDD (§1.3), y libera el audio y los controles del dispositivo. Forma parte del MVP (Release 1.0)

### Reglas de Negocio

- **RN-01 [Detener conserva la sesión]:** Detener guarda la sesión como detenida, con la pista, la posición exacta y la cola. No vacía la cola ni vuelve al inicio.
- **RN-02 [Detener libera el dispositivo]:** La aplicación deja de ocupar el audio y retira sus controles del sistema. Solo una acción del Oyente vuelve a reproducir.
- **RN-03 [Detener prevalece]:** Detener se impone sobre una pista en preparación, un salto automático o toques pendientes de "Siguiente" y "Anterior".
- **RN-04 [Retomar]:** "Reproducir" continúa la sesión detenida desde la posición guardada. Si la pista ya no se puede reproducir, o se eliminó del catálogo, suena la siguiente pista reproducible, sin heredar la posición guardada; si no queda ninguna, la cola queda terminada.
- **RN-05 [Detenida al final]:** Si la pista estaba en pausa en su final exacto (US-016), la sesión se detiene ahí y al retomar ocurre lo mismo que en el fin natural de la pista. Ese final no se guarda como punto de escucha.
- **RN-06 [Punto de escucha]:** Detener un podcast equivale a abandonarlo: guarda su punto de escucha con las reglas de US-015 y US-016. Si el punto estaba protegido tras reiniciar con "Anterior", la protección se mantiene con la sesión detenida y al retomarla, hasta que se cumpla una de las condiciones de esas historias.
- **RN-07 [Cola terminada sin cambios]:** La cola terminada mantiene las reglas de US-015: "Anterior" repite la última pista desde el inicio, y "Siguiente" no tiene efecto. "Reproducir" tampoco lo tiene, desde ninguna superficie (US-014).
- **RN-08 [Gesto en curso]:** Si la reproducción se detiene mientras el Oyente arrastra la barra, el gesto se cancela y no mueve nada.
- **RN-09 [Nueva reproducción]:** Reproducir otro contenido desde la biblioteca reemplaza la sesión detenida, como en US-013.
- **RN-10 [Sin datos de comportamiento]:** No se registra cuándo ni cuántas veces se detiene la reproducción ([RNF-07] / Invariante 3).

### Interfaz

El botón "Detener" está en la pantalla de reproducción completa, debajo de los controles de "Anterior", "Reproducir / Pausar" y "Siguiente".

#### Detalle de Interfaz de Usuario

- **Diseño general:** El control "Reproducir / Pausar" sigue siendo el principal y permanece en el centro de su fila. "Detener" es un control secundario: va centrado debajo de esa fila y es más pequeño.
- **Campos y controles:** Botón con el símbolo de detener (cuadrado). Con lector de pantalla se identifica como "Detener".
- **Flujo de navegación visual:** El Oyente permanece en la misma pantalla al detener y al retomar.
- **Mensajes y feedback:** Sin mensajes ni diálogos. El texto de estado muestra "Detenido".

### Sistemas Externos

- **Sistema operativo Android:** muestra y retira los controles de la notificación y la pantalla de bloqueo, y puede entregar la orden de detener. Solo integración.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente pulsa "Detener" en la pantalla de reproducción completa. Puede repetirse; con la sesión ya detenida no tiene efecto.
- El Oyente descarta la notificación deslizándola.
- El sistema operativo o unos auriculares envían la orden de detener. Puede repetirse.
- El Oyente pulsa "Reproducir" con la sesión detenida, en la pantalla o en unos auriculares.
- El Oyente pulsa "Siguiente" o "Anterior" con la sesión detenida.

### Entidades del Dominio

- Sesión de Reproducción
- Cola de Reproducción
- Archivo de Audio
- Marcador de Progreso (punto de escucha de un podcast)

### Alcance y Continuidad

Esta historia extiende la reproducción de un contexto (US-013), la pausa (US-014), el cambio de pista (US-015) y la búsqueda de posición (US-016). El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-22, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Estado "Detenido" y su texto en pantalla | Existe (US-013) | Reutilizar y distinguir la sesión detenida de la cola terminada |
| Guardar la sesión como detenida | Parcial: solo al terminar la cola, con la posición en 0 (US-015) | Extender para conservar la posición |
| Guardar el punto de escucha y protegerlo tras reiniciar con "Anterior" | Existe para pausa, cambio de pista y búsqueda (US-014 a US-016) | Extender a detener |
| Iniciar la sesión guardada desde su pista y posición | Parcial (US-013): si la pista se eliminó del catálogo, usa la primera de la cola con la posición guardada; además, retira la protección del punto de escucha | Reutilizar para retomar, con las RN-04 y RN-06 |
| "Reproducir" con la reproducción detenida | Sin efecto y oculto en la pantalla (US-014). Desde el sistema no hay esa protección: con la cola terminada, repetiría la última pista. Por confirmar en dispositivo | Habilitar en la sesión detenida, y dejar sin efecto en la cola terminada desde todas las superficies |
| "Siguiente", "Anterior" y barra con la reproducción detenida | Existen solo para la cola terminada (US-015, US-016) | Extender a la sesión detenida |
| Punto común para las órdenes de la pantalla y de los controles del sistema | Existe para pausa, cambio de pista y búsqueda | Extender a detener |
| Orden de detener desde el sistema | Llegaría al motor sin guardar nada, y la pantalla pasaría a "Inactivo", sin controles. Por confirmar en dispositivo | Unificar con las reglas de esta historia |
| Botón y orden de detener en la aplicación | No existe | Construir |

**Fuera de alcance:**

- Botón "Detener" visible en la notificación y la pantalla de bloqueo (US-026)
- Mini-reproductor (US-023)
- Modos de repetición (US-018). Aquí la repetición se considera desactivada
- Restauración de la sesión detenida al volver a abrir la aplicación, tras quitarla de recientes o tras cerrarla el sistema (US-030), que depende de lo guardado aquí
- Detención automática por tiempo o por inactividad

### Preview de Interfaz

**Preview:** [017.preview.txt](./017.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-07], [RF-13], [RF-14] | [RNF-02], [RNF-05], [RNF-07]. El [RF-07] no nombra "detener" entre sus controles; la capacidad proviene del SDD (§1.3 y la lista de acciones del Oyente) y del contrato `TRG-PLAY-06`
**Restricciones transversales:** CT-01, CT-02, CT-07, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-PLAY-06`) y §2.4 (`TRG-ENV-03`) | `docs/architecture/domain_and_state_model.md` §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-22) que obligan a actualizar o precisar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-06` | Solo detalla el guardado del estado detenido; la introducción de §2.3 ya prevé el punto de escucha | También guarda la posición y, si es un podcast, el punto de escucha (RN-01, RN-06) |
| `interfaces_contract.md`, `TRG-PLAY-06` | La notificación se retira o se degrada | Siempre se retira (RN-02) |
| `interfaces_contract.md`, `TRG-PLAY-02` | "Reproducir" no tiene efecto con la reproducción detenida | Retoma la sesión detenida; en la cola terminada sigue sin efecto (RN-04, RN-07) |
| `interfaces_contract.md`, `TRG-PLAY-05` | No admite búsqueda con la cola terminada | Tampoco con la sesión detenida (Escenario 5) |
| `domain_and_state_model.md` §5.1 | Solo se detiene desde reproducción o pausa | También mientras se prepara una pista o se salta un fallo (RN-03) |
| `domain_and_state_model.md` §5.1 | "Siguiente" y "Anterior" desde detenido solo están definidos para la cola terminada | Se definen para la sesión detenida (Escenario 4) |

**Notas de la revisión de código, para el Arquitecto** (deducidas del código, sin comprobar en dispositivo):

- El inicio de US-013 arranca el servicio en primer plano. Si al retomar no llega a sonar nada, Android podría cerrar la aplicación. US-016 resolvió un caso similar.
- El motor no publica hoy el estado de error transitorio: mientras salta una pista se ve "Preparando…". Esa fila del Escenario 13 solo se puede comprobar con pruebas automatizadas.
- El Escenario 12 se comprueba en los datos guardados, porque la aplicación no restaura la sesión hasta US-030.

**Historias relacionadas:**

- **US-013, US-014, US-015 y US-016:** prerrequisitos, ya implementados
- **US-018:** cambiará los bordes de la cola
- **US-023 y US-026:** reutilizarán la orden de detener en otras superficies
- **US-030:** restaurará la sesión detenida al volver a abrir la aplicación

**Lecciones aprendidas:** Desde US-014, todas las superficies pasan por un único punto que aplica las reglas y guarda. Conviene mantener ese criterio. La reproducción real y los controles del sistema aún no se han probado en un dispositivo.

---

## Definición de Terminado (Inicial)

- [ ] Los 13 escenarios de aceptación se cumplen
- [ ] Detener da el mismo resultado desde la pantalla completa y desde el sistema
- [ ] La sesión detenida se puede retomar con "Reproducir", "Siguiente" y "Anterior"
- [ ] La cola terminada conserva el comportamiento de US-015
- [ ] La posición de la sesión y el punto de escucha de los podcasts se guardan al detener
- [ ] El botón respeta los estados definidos y se puede usar con lector de pantalla
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
