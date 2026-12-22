# Historia de Usuario

**Como** El Oyente,
**Quiero** avanzar a la pista siguiente o retroceder a la anterior desde la pantalla de reproducción completa, la notificación o la pantalla de bloqueo,
**Para** recorrer la cola a mi voluntad sin volver a la biblioteca ni perder el punto en el que dejé cada podcast.

## Descripción

Con una cola en curso, el Oyente puede saltar a la pista siguiente o volver a la anterior con un solo toque. "Anterior" tiene doble función: si la pista ya superó los 3 segundos, la reinicia; si no, retrocede a la pista previa.

El recorrido respeta el orden efectivo de la cola y omite las pistas no reproducibles en el mismo sentido en que se mueve el Oyente. Al cambiar de pista, el sistema registra cuál es la pista actual y, si se abandona un podcast, conserva su punto de escucha.

La historia también corrige un defecto de la base existente: hoy, cuando una pista termina y entra la siguiente, la sesión guardada sigue señalando la pista inicial. La pista actual debe quedar registrada ante cualquier cambio de pista, sea manual o automático.

---

## Criterios de Aceptación

### Escenario 1: Avanzar a la pista siguiente

- **Dado** que hay una pista en reproducción y existe al menos una pista disponible después de ella en la cola
- **Cuando** el Oyente pulsa "Siguiente"
- **Entonces** comienza a sonar la siguiente pista disponible según el orden efectivo de la cola, en menos de 1 segundo desde el toque, y la pantalla, la notificación y la pantalla de bloqueo muestran la nueva pista

### Escenario 2: Retroceder a la pista anterior

- **Dado** que la pista actual lleva 3 segundos o menos y existe una pista disponible antes de ella en la cola
- **Cuando** el Oyente pulsa "Anterior"
- **Entonces** comienza a sonar la pista disponible inmediatamente anterior, en menos de 1 segundo desde el toque, y todas las superficies muestran la nueva pista

### Escenario 3: Reiniciar la pista actual con "Anterior"

- **Dado** que la pista actual lleva más de 3 segundos
- **Cuando** el Oyente pulsa "Anterior"
- **Entonces** la misma pista vuelve a sonar desde el inicio y la posición en la cola no cambia

### Escenario 4: Cambiar de pista estando en pausa

- **Dado** que la reproducción está en pausa y el control pulsado tiene una pista de destino (los bordes se rigen por el Escenario 5)
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** la pista resultante comienza a sonar, sin necesidad de pulsar "Reproducir"

### Escenario 5: Bordes de la cola

- **Dado** que el Oyente está en un extremo de la cola y la repetición está desactivada
- **Cuando** pulsa un control que apunta más allá de ese extremo
- **Entonces** el resultado es el siguiente:

| Situación | Control | Resultado |
|---|---|---|
| Primera pista, en cualquier posición | Anterior | La primera pista se reinicia y suena desde el inicio |
| Última pista en curso | Siguiente | La reproducción se detiene y la cola queda terminada |
| Cola terminada | Anterior | La última pista reproducible vuelve a sonar desde el inicio, aunque sea un podcast con punto guardado |
| Cola terminada | Siguiente | Sin efecto y sin error |

La cola queda terminada tanto por "Siguiente" como por el fin natural de la última pista. En ambos casos la sesión guardada queda detenida y señala la última pista reproducible, en la posición de inicio.

### Escenario 6: Omitir pistas no reproducibles en el sentido del movimiento

- **Dado** que la pista contigua no se puede reproducir (formato no soportado, archivo dañado o ausente)
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior"
- **Entonces** el sistema continúa en el mismo sentido hasta la primera pista reproducible; si hacia adelante no queda ninguna, la cola queda terminada (Escenario 5); si hacia atrás no queda ninguna, la pista actual se reinicia

### Escenario 7: Toques rápidos consecutivos

- **Dado** que el Oyente pulsa el mismo control varias veces con menos de 300 ms entre toques
- **Cuando** termina la ráfaga
- **Entonces** los toques se aplican uno a uno, en orden, y solo suena la pista final, en menos de 1 segundo desde el último toque y sin que se escuchen las intermedias

Ejemplos con una cola de cinco pistas (P1 a P5):

| Pista actual | Ráfaga | Resultado |
|---|---|---|
| P1 | 3 × Siguiente | Suena P4 |
| P1, con P2 no reproducible | 2 × Siguiente | Suena P4 (P2 se omite y no consume un toque) |
| P4, a 3 s o menos | 3 × Anterior | Suena P1 |
| P4, a más de 3 s | 3 × Anterior | Suena P2 (el primer toque reinicia P4) |
| P4 | 3 × Siguiente | Cola terminada |
| P2, a 3 s o menos | 3 × Anterior | Suena P1 desde el inicio |

### Escenario 8: Conservar el punto de escucha al abandonar un podcast

- **Dado** que la pista actual es un podcast
- **Cuando** el Oyente la abandona con "Siguiente" o "Anterior", incluido "Siguiente" sobre la última pista
- **Entonces** el sistema guarda la posición exacta en la que dejó el podcast antes de iniciar la nueva pista o de terminar la cola, salvo en el caso del Escenario 13

### Escenario 9: Llegar a un podcast con punto de escucha guardado

- **Dado** que la pista de destino es un podcast con un punto de escucha guardado
- **Cuando** el Oyente llega a ella con "Siguiente" o "Anterior"
- **Entonces** el podcast comienza a sonar desde ese punto; la música y los podcasts sin punto guardado comienzan desde el inicio

### Escenario 10: Control desde notificación, pantalla de bloqueo y auriculares

- **Dado** que hay una sesión activa y la aplicación no está en primer plano
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior" en la notificación, en la pantalla de bloqueo o en unos auriculares con botones
- **Entonces** se obtiene el mismo resultado que desde la pantalla de reproducción completa, incluido el guardado de la pista actual y del punto de escucha del podcast

### Escenario 11: Registro de la pista actual ante cualquier cambio de pista

- **Dado** que hay una cola en reproducción
- **Cuando** la pista cambia, ya sea por "Siguiente", "Anterior", fin natural de la pista o salto por fallo
- **Entonces** la sesión guardada señala la nueva pista y su posición de inicio, y una pausa posterior guarda la posición sobre esa misma pista

### Escenario 12: Sin sesión activa

- **Dado** que no hay ninguna cola cargada
- **Cuando** llega una orden de "Siguiente" o "Anterior" desde cualquier superficie
- **Entonces** no ocurre nada, no se muestra error y la sesión guardada no cambia

### Escenario 13: Doble "Anterior" en un podcast

- **Dado** que un podcast va en el minuto 40:00 y el Oyente pulsa "Anterior", con lo que el podcast se reinicia
- **Cuando** lo abandona con "Anterior" o "Siguiente" a los 3 segundos o menos de haberlo reiniciado
- **Entonces** el punto de escucha guardado sigue siendo 40:00; si lo abandona después de más de 3 segundos, se guarda la nueva posición de salida

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Completa los controles básicos de reproducción del [RF-07] y da al Oyente control directo sobre la cola (Equilibrio de Continuidad). Forma parte del MVP (Release 1.0)

### Reglas de Negocio

- **RN-01 [Orden efectivo]:** El recorrido sigue el orden efectivo de reproducción de la cola, no el orden original.
- **RN-02 [Umbral de "Anterior"]:** El umbral es de 3 segundos. Con más de 3 s, "Anterior" reinicia la pista; con 3 s o menos, retrocede.
- **RN-03 [Siempre suena]:** Todo cambio de pista o reinicio solicitado por el Oyente termina en reproducción, aunque se partiera de una pausa. Excepción: avanzar más allá de la última pista, que detiene la reproducción.
- **RN-04 [Sentido del salto]:** Las pistas no reproducibles se omiten en el sentido del movimiento. Una pista que falla antes de empezar a sonar al retroceder nunca devuelve al Oyente hacia adelante. Si falla cuando ya estaba sonando, se aplica el salto normal a la siguiente.
- **RN-05 [Ráfagas]:** En una ráfaga (< 300 ms entre toques) los toques se aplican en orden, también si se mezclan "Siguiente" y "Anterior". El umbral de 3 s se evalúa solo en el primer toque; los siguientes mueven una pista reproducible cada uno. Las pistas intermedias no suenan y sus puntos de escucha no se modifican.
- **RN-06 [Punto de escucha]:** Solo los podcasts tienen punto de escucha. Se guarda al abandonarlos y se usa al llegar a ellos con "Siguiente" o "Anterior". Reiniciar con "Anterior" siempre lleva al inicio, pero conserva como punto de escucha la posición previa al reinicio hasta que el podcast se abandone tras más de 3 s o se pause (la pausa sigue la regla de US-014).
- **RN-07 [Pista actual registrada]:** Todo cambio de pista actualiza la sesión guardada, sin importar la causa.
- **RN-08 [Cola terminada]:** Al terminar la cola, la sesión queda detenida, señalando la última pista reproducible desde el inicio.
- **RN-09 [Sin datos de comportamiento]:** No se registran saltos, conteos ni historial ([RNF-07] / Invariante 3).

### Interfaz

Los controles están en la pantalla de reproducción completa, junto al botón de reproducir/pausar que ya existe, y en los controles del sistema (notificación y pantalla de bloqueo).

#### Detalle de Interfaz de Usuario

- **Diseño general:** Fila horizontal centrada: "Anterior", reproducir/pausar y "Siguiente". El botón central conserva la mayor jerarquía visual.
- **Campos y controles:** Dos botones de icono con descripción accesible: "Pista anterior" y "Pista siguiente".
- **Flujo de navegación visual:** El Oyente permanece en la misma pantalla. Título, artista, álbum y carátula se actualizan con la nueva pista.
- **Mensajes y feedback:** Sin mensajes de texto ni diálogos. Mientras carga la nueva pista se muestra el estado "Preparando…" existente.
- **Estados de los controles:**

| Estado | Anterior | Reproducir/pausar (sin cambios) | Siguiente |
|---|---|---|---|
| Reproduciendo, en pausa o preparando | Habilitado | Visible | Habilitado |
| Error transitorio, mientras salta de pista | Habilitado | Oculto | Habilitado |
| Cola terminada | Habilitado | Oculto | Deshabilitado |
| Sin sesión | Oculto | Oculto | Oculto |

### Sistemas Externos

- **Sistema operativo Android:** muestra los controles en la notificación y la pantalla de bloqueo, y entrega las órdenes del Oyente, incluidas las de auriculares con botones. Solo integración.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente pulsa "Siguiente" en la pantalla de reproducción completa, la notificación, la pantalla de bloqueo o unos auriculares con botones. Puede repetirse en ráfaga.
- El Oyente pulsa "Anterior" en la pantalla de reproducción completa, la notificación, la pantalla de bloqueo o unos auriculares con botones. Puede repetirse en ráfaga.
- La pista actual termina o falla y entra otra pista de la cola.

### Entidades del Dominio

- Cola de Reproducción
- Sesión de Reproducción
- Archivo de Audio
- Marcador de Progreso (punto de escucha de un podcast)

### Alcance y Continuidad

Esta historia extiende la reproducción de un contexto (US-013) y la pausa con guardado de posición (US-014). El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-22, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Cola guardada con orden efectivo y pista actual | Existe (US-013) | Reutilizar |
| Omitir hacia adelante una pista que falla | Existe (US-013) | Extender para que respete el sentido del movimiento |
| Guardar el punto de escucha de un podcast | Parcial: solo al pausar (US-014) | Extender al cambio de pista |
| Consultar el punto de escucha de una pista | Existe (US-013) | Reutilizar al llegar a un podcast |
| "Siguiente" y "Anterior" desde notificación y bloqueo | Probable, por comportamiento estándar del componente de medios; sin guardado. Por confirmar en dispositivo | Unificar con las reglas de esta historia |
| Órdenes y botones de "Siguiente" y "Anterior" en la aplicación | No existe | Construir |
| Registrar la pista actual al cambiar de pista | No existe (defecto) | Construir |

**Fuera de alcance:**

- Mini-reproductor (US-023)
- Modos de repetición (US-018) y aleatorio (US-019). Aquí la repetición se considera desactivada
- Controles enriquecidos de notificación y pantalla de bloqueo (US-026)
- Aviso de "pista omitida" y marcado de pistas defectuosas en el catálogo (US-029)
- Uso de "Siguiente" y "Anterior" tras detener la reproducción a mitad de la cola (US-017)
- Punto de escucha cuando el podcast entra por avance automático o termina de forma natural (US-024)
- Restauración de la sesión tras el cierre forzado (US-030), que depende del registro de la pista actual construido aquí

### Preview de Interfaz

**Preview:** [015.preview.txt](./015.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-07], [RF-08], [RF-09], [RF-13], [RF-14] | [RNF-02], [RNF-05], [RNF-07]
**Restricciones transversales:** CT-01, CT-02, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-PLAY-03`, `TRG-PLAY-04`), §2.4 (`TRG-ENV-03`, `TRG-ENV-04`) y §4.1 | `docs/architecture/domain_and_state_model.md` §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-22) que obligan a actualizar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-03/04` | Toda pista nueva inicia en la posición 0 | Un podcast con punto guardado inicia en ese punto (Escenario 9) |
| `interfaces_contract.md` §4.1 | Las ráfagas se colapsan al estado final | El estado final se obtiene contando cada toque (Escenario 7) |
| `interfaces_contract.md`, `TRG-ENV-04`, y `domain_and_state_model.md` §5.1 | Ante un fallo se salta siempre a la siguiente | Al retroceder, se salta hacia atrás (RN-04) |
| `domain_and_state_model.md` §5.1 | "Siguiente" desde detenido prepara una pista | Con la cola terminada no tiene efecto (Escenario 5) |

**Historias relacionadas:**

- **US-013 y US-014:** prerrequisitos, ya implementados
- **US-018 y US-019:** cambiarán los bordes y el orden de la cola
- **US-023 y US-026:** reutilizarán estas órdenes en otras superficies
- **US-024, US-029 y US-030:** completan podcasts, fallos de pista y restauración

**Lecciones aprendidas:** En US-014, el guardado se concentró en un único punto común a la pantalla y a los controles del sistema. Conviene mantener ese criterio para que todas las superficies se comporten igual. La reproducción real y los controles del sistema solo se validaron por código en US-013 y US-014, por lo que su prueba en dispositivo sigue pendiente.

---

## Definición de Terminado (Inicial)

- [ ] Los 13 escenarios de aceptación se cumplen
- [ ] "Siguiente" y "Anterior" dan el mismo resultado en la pantalla completa, la notificación, la pantalla de bloqueo y los auriculares con botones
- [ ] La sesión guardada señala siempre la pista actual, también tras el avance automático
- [ ] El punto de escucha de los podcasts se conserva al cambiar de pista
- [ ] Retroceder sobre una pista no reproducible nunca devuelve al Oyente hacia adelante
- [ ] Los botones tienen descripción accesible y respetan los estados definidos
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
