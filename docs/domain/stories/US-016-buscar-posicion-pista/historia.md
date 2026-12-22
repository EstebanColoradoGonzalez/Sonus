# Historia de Usuario

**Como** El Oyente,
**Quiero** ver el avance de la pista y moverme a cualquier punto de ella desde la pantalla de reproducción completa, la notificación o la pantalla de bloqueo,
**Para** volver a un fragmento o saltar a la parte que me interesa sin escuchar la pista entera.

## Descripción

La pantalla de reproducción completa incorpora una barra de progreso que avanza en vivo, con el tiempo transcurrido y la duración total. El Oyente puede arrastrarla o tocar un punto para mover la reproducción hasta allí.

Buscar una posición no cambia el estado: lo que sonaba sigue sonando y lo que estaba en pausa sigue en pausa. Mientras el Oyente arrastra, el audio continúa sin alterarse y el salto ocurre al soltar.

Cada búsqueda guarda de inmediato la nueva posición de la sesión. Si la pista es un podcast, también actualiza su punto de escucha.

---

## Criterios de Aceptación

### Escenario 1: Arrastrar la barra mientras suena

- **Dado** que hay una pista en reproducción
- **Cuando** el Oyente arrastra la barra hasta un punto anterior al final y la suelta
- **Entonces** la misma pista sigue sonando desde ese punto, en menos de 1 segundo desde que la suelta, y todas las superficies muestran la nueva posición

### Escenario 2: Tocar un punto de la barra

- **Dado** que hay una pista en reproducción o en pausa
- **Cuando** el Oyente toca un punto de la barra sin arrastrar
- **Entonces** se obtiene el mismo resultado que al arrastrar hasta ese punto y soltar

### Escenario 3: Durante el arrastre

- **Dado** que hay una pista en reproducción
- **Cuando** el Oyente arrastra la barra sin soltarla
- **Entonces** el audio continúa desde donde iba, el indicador sigue al dedo y el tiempo transcurrido muestra el tiempo de destino; no se guarda ninguna posición hasta soltar

### Escenario 4: Buscar en pausa

- **Dado** que la reproducción está en pausa
- **Cuando** el Oyente busca una posición anterior al final
- **Entonces** la barra y el tiempo muestran la nueva posición y la reproducción sigue en pausa; al pulsar "Reproducir", suena desde ese punto

### Escenario 5: Avance en vivo

- **Dado** que la pantalla de reproducción completa está visible y nadie arrastra la barra
- **Cuando** la pista suena
- **Entonces** la barra y el tiempo transcurrido se actualizan al menos una vez por segundo; en pausa permanecen quietos, y al volver a la pantalla muestran la posición real

### Escenario 6: Llevar la barra hasta el final

- **Dado** que hay una sesión activa y la repetición está desactivada
- **Cuando** el Oyente lleva la barra hasta el final de la pista
- **Entonces** el resultado es el siguiente:

| Estado | Pista | Resultado |
|---|---|---|
| Reproduciendo | Con otra pista reproducible después | Comienza a sonar la siguiente pista reproducible, como en el fin natural |
| Reproduciendo | Última pista reproducible | La cola queda terminada, según las reglas de US-015 |
| En pausa | Cualquiera | La pista queda en pausa al final. Al pulsar "Reproducir", ocurre lo indicado en las dos filas anteriores |

### Escenario 7: Punto de escucha de un podcast

- **Dado** que la pista actual es un podcast, en reproducción o en pausa
- **Cuando** el Oyente busca una posición anterior al final
- **Entonces** esa posición queda guardada de inmediato como punto de escucha; en la música no se guarda ningún punto de escucha

### Escenario 8: Buscar en un podcast recién reiniciado con "Anterior"

- **Dado** que un podcast iba en 40:00, el Oyente pulsó "Anterior" y el podcast se reinició conservando 40:00 como punto de escucha
- **Cuando** el Oyente busca la posición 10:00 y abandona el podcast en 10:02
- **Entonces** el punto de escucha guardado es 10:02 y los 40:00 dejan de estar protegidos

### Escenario 9: Buscar desde la notificación y la pantalla de bloqueo

- **Dado** que hay una sesión activa y la aplicación no está en primer plano
- **Cuando** el Oyente mueve la barra de la notificación o de la pantalla de bloqueo
- **Entonces** se obtiene el mismo resultado que desde la pantalla de reproducción completa, incluido el guardado de la posición y del punto de escucha

### Escenario 10: Guardado inmediato de la sesión

- **Dado** que el Oyente acaba de buscar una posición anterior al final, en reproducción o en pausa
- **Cuando** la aplicación se cierra de forma forzada 1 segundo después o más
- **Entonces** la sesión guardada conserva la pista actual y la posición buscada

### Escenario 11: Barra no disponible

- **Dado** que la pista no admite búsqueda en ese momento
- **Cuando** el Oyente mira la pantalla de reproducción completa o llega una orden de buscar desde cualquier superficie
- **Entonces** la barra se muestra según esta tabla, y la orden no tiene efecto, no muestra error y no cambia la sesión guardada:

| Situación | Barra | Tiempos |
|---|---|---|
| Sin sesión | Oculta | Ocultos |
| Preparando una pista nueva | Deshabilitada | Posición inicial de la pista, y total si se conoce |
| Error transitorio, mientras salta de pista | Deshabilitada | 0:00, y total si se conoce |
| Cola terminada | Deshabilitada, al inicio | 0:00 y total |
| Duración desconocida | Deshabilitada, al inicio | Transcurrido en vivo y total "--:--" |
| El archivo no permite saltar | Deshabilitada, avanza en vivo | Transcurrido en vivo y total |

### Escenario 12: La pista cambia o se reinicia durante el arrastre

- **Dado** que el Oyente arrastra la barra sin soltarla
- **Cuando** la pista actual cambia o se reinicia, la cola termina o la barra deja de estar disponible, por cualquier causa
- **Entonces** el gesto se cancela, la barra muestra la posición y el estado que correspondan (Escenario 11) y soltar el dedo no mueve nada

### Escenario 13: Búsquedas seguidas

- **Dado** que hay una sesión activa
- **Cuando** el Oyente hace varias búsquedas seguidas en la misma pista, sin que ninguna la termine y la última a una posición anterior al final
- **Entonces** prevalece la última: la pista queda en esa posición, que es la que se guarda en la sesión y, si es un podcast, como punto de escucha. El final se rige por el Escenario 6 y la RN-06

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente, único usuario del sistema en Fase 1
- **Permisos requeridos:** Ninguno adicional
- **Valor de negocio:** Completa los controles de reproducción del [RF-07] y da al Oyente control dentro de cada pista, sobre todo en podcasts y grabaciones largas. Forma parte del MVP (Release 1.0)

### Reglas de Negocio

- **RN-01 [El estado se conserva]:** Buscar una posición no reproduce ni pausa. Única excepción: llegar al final mientras suena, que equivale al fin natural de la pista.
- **RN-02 [El salto ocurre al soltar]:** Arrastrar solo cambia lo que se ve. El audio y los datos guardados cambian al soltar.
- **RN-03 [Límites]:** La posición siempre queda entre el inicio y el final de la pista. Una orden fuera de ese rango se ajusta al extremo más cercano.
- **RN-04 [Posición guardada]:** Toda búsqueda aplicada guarda de inmediato la posición de la sesión, tanto en reproducción como en pausa. Si la búsqueda termina la pista mientras suena, se guarda lo que corresponde al cambio de pista o a la cola terminada (US-015).
- **RN-05 [Punto de escucha]:** Solo los podcasts tienen punto de escucha. Una búsqueda lo reemplaza de inmediato, incluso si estaba protegido tras reiniciar con "Anterior" (US-015, RN-06), porque es una elección deliberada.
- **RN-06 [El final no es un punto de escucha]:** El final exacto de un podcast nunca se guarda como punto de escucha, ni al buscarlo, ni al abandonar el podcast desde ahí, ni al reiniciarlo con "Anterior". En ese caso se conserva el último punto de escucha guardado; si no había ninguno, el podcast sigue sin punto. Así se evita que el podcast termine nada más volver a él.
- **RN-07 ["Anterior" tras una búsqueda]:** El umbral de 3 segundos de "Anterior" se evalúa sobre la posición resultante de la búsqueda.
- **RN-08 [Gesto interrumpido]:** Si el Oyente sale de la pantalla sin soltar la barra, la búsqueda se cancela.
- **RN-09 [Sin datos de comportamiento]:** No se registran búsquedas, repeticiones de fragmentos ni historial ([RNF-07] / Invariante 3).

### Interfaz

La barra está en la pantalla de reproducción completa, entre el estado de la reproducción y la fila de controles. En la notificación y la pantalla de bloqueo, la barra la dibuja Android.

#### Detalle de Interfaz de Usuario

- **Diseño general:** Barra horizontal a todo el ancho del contenido. Debajo, el tiempo transcurrido a la izquierda y la duración total a la derecha.
- **Campos y controles:** Una barra con indicador que se puede arrastrar o tocar. Con lector de pantalla se identifica como "Posición de la pista", anuncia el tiempo transcurrido y el total, y se puede ajustar.
- **Formato de los tiempos:** `m:ss` en pistas de menos de una hora (3:45) y `h:mm:ss` desde una hora (1:02:09). Si el total es de una hora o más, ambos tiempos usan `h:mm:ss`.
- **Flujo de navegación visual:** El Oyente permanece en la misma pantalla.
- **Mensajes y feedback:** Sin mensajes ni diálogos. Después de una búsqueda en la misma pista, la barra sigue habilitada y el texto de estado no pasa a "Preparando…".

### Sistemas Externos

- **Sistema operativo Android:** muestra la barra en la notificación y la pantalla de bloqueo, y entrega las búsquedas del Oyente. Solo integración.
- **Red:** ninguna (Invariante 1).

### Disparadores

- El Oyente suelta la barra tras arrastrarla, o toca un punto de ella, en la pantalla de reproducción completa. Puede repetirse.
- El Oyente mueve la barra de la notificación o de la pantalla de bloqueo. Puede repetirse.
- El Oyente observa el avance de la pista en la pantalla de reproducción completa mientras suena.

### Entidades del Dominio

- Sesión de Reproducción
- Archivo de Audio
- Marcador de Progreso (punto de escucha de un podcast)

### Alcance y Continuidad

Esta historia extiende la reproducción de un contexto (US-013), la pausa con guardado de posición (US-014) y el cambio de pista (US-015). El sistema operativo Android está fuera de alcance; solo hay integración con él.

**Qué existe hoy en el código** (revisión de código del 2026-12-22, sin ejecutar la aplicación):

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Posición y duración de la pista publicadas a la pantalla | Parcial: solo se actualizan cuando cambia algo en la reproducción | Extender para que avancen en vivo |
| Guardar la posición de la sesión y el punto de escucha | Existe para la pausa y el cambio de pista (US-014, US-015) | Extender a la búsqueda |
| Punto común para las órdenes de la pantalla y de los controles del sistema | Existe para pausa, siguiente y anterior (US-015) | Extender a la búsqueda |
| Protección del punto de escucha tras reiniciar con "Anterior" | Existe (US-015) | Retirarla cuando el Oyente busca una posición |
| Buscar desde la notificación y la pantalla de bloqueo | Probable, por comportamiento estándar del componente de medios; sin guardado. Por confirmar en dispositivo | Unificar con las reglas de esta historia |
| Barra de progreso, tiempos y orden de buscar en la aplicación | No existe | Construir |

**Fuera de alcance:**

- Progreso en el mini-reproductor (US-023)
- Botones para saltar 10 o 30 segundos, y búsqueda con botones de auriculares
- Controles enriquecidos de notificación y pantalla de bloqueo (US-026)
- Búsqueda tras detener la reproducción a mitad de la cola (US-017)
- Modos de repetición (US-018). Aquí la repetición se considera desactivada
- Punto de escucha cuando un podcast termina o entra por avance automático (US-024)
- Guardado periódico de la posición mientras suena y restauración de la sesión tras el cierre forzado (US-030)

### Preview de Interfaz

**Preview:** [016.preview.txt](./016.preview.txt) | **Formato:** ASCII

---

## Contexto y Referencias

**Épica:** EPIC-04, Continuidad del Sonido (Motor de Reproducción)
**Requerimientos:** [RF-07], [RF-13], [RF-14] | [RNF-02], [RNF-05], [RNF-07]
**Restricciones transversales:** CT-01, CT-02, CT-08, CT-10
**Arquitectura:** `docs/architecture/interfaces_contract.md` §2.3 (`TRG-PLAY-05`), §2.4 (`TRG-ENV-03`), §2.5 (`TRG-OBS-01`) y §4.1 | `docs/architecture/domain_and_state_model.md` §2 (`PlaybackProgress`) y §5.1

**Diferencias con los documentos técnicos, para el Arquitecto.** Esta historia fija decisiones del PO (2026-12-22) que obligan a actualizar o precisar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-05` | Solo actualiza la posición de la sesión | También actualiza el punto de escucha si es un podcast (RN-05, RN-06) |
| `interfaces_contract.md`, `TRG-PLAY-05`, y `domain_and_state_model.md` §5.1 | El estado siempre se conserva | Llegar al final mientras suena equivale al fin natural (Escenario 6) |
| `interfaces_contract.md`, `TRG-PLAY-04` | El punto protegido se conserva hasta abandonar la pista tras más de 3 s o pausar | La protección también termina al buscar una posición (RN-05) |
| `interfaces_contract.md` §4.1 | Hay emisión intermedia durante el arrastre | Esa emisión es solo visual; el audio cambia al soltar (RN-02) |
| `domain_and_state_model.md` §2, `PlaybackProgress` | Se actualiza al pausar o salir de un podcast | También se actualiza al buscar una posición |

**Historias relacionadas:**

- **US-013, US-014 y US-015:** prerrequisitos, ya implementados
- **US-018:** cambiará lo que ocurre al llegar al final
- **US-023 y US-026:** reutilizarán el avance en vivo y la búsqueda en otras superficies
- **US-024 y US-030:** completan la reanudación de podcasts y la restauración de la sesión

**Lecciones aprendidas:** En US-014 y US-015, todas las superficies pasan por un único punto que aplica las reglas y guarda. Conviene mantener ese criterio. La reproducción real y los controles del sistema aún no se han probado en un dispositivo.

---

## Definición de Terminado (Inicial)

- [ ] Los 13 escenarios de aceptación se cumplen
- [ ] La barra avanza en vivo y responde tanto al arrastre como al toque
- [ ] Buscar da el mismo resultado en la pantalla completa, la notificación y la pantalla de bloqueo
- [ ] La posición de la sesión y el punto de escucha de los podcasts se guardan en cada búsqueda
- [ ] La barra respeta los estados definidos y se puede usar con lector de pantalla
- [ ] No se registra ningún dato de comportamiento
- [ ] Pruebas automatizadas de las reglas en verde y validación manual en dispositivo realizada
