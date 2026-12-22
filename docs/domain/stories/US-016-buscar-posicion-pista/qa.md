# Casos de Prueba — Historia #016: Buscar posición dentro de la pista (seek)

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-22

## Alcance de las Pruebas

Se prueba la barra de progreso de la pantalla de reproducción completa (avance en vivo, arrastre, toque y estados), la búsqueda desde la notificación y la pantalla de bloqueo, y el guardado de la posición de la sesión y del punto de escucha de los podcasts.

Queda fuera: mini-reproductor, botones para saltar 10 o 30 segundos, búsqueda con auriculares, repetición, detención a mitad de la cola, podcasts que entran por avance automático, guardado periódico mientras suena y restauración de la sesión.

## Precondiciones y Datos Base

- Repetición y aleatorio desactivados.
- Todas las pistas están en una Carpeta Fuente ya escaneada.
- Salvo que el caso diga otra cosa, la búsqueda se hace en la pantalla de reproducción completa.

**Cola A (música),** álbum "Big Bang" de Enanitos Verdes, reproducido desde la vista de álbum:

| Pista | Título | Duración |
|---|---|---|
| P1 | Lamento Boliviano | 3:42 |
| P2 | Mi Primer Día Sin Ti | 4:05 |
| P3 | Eterna Soledad | 4:20 |
| P4 | Mejor No Hablemos de Amor | 3:55 |
| P5 | Big Bang | 3:30 |

**Cola B (mixta),** álbum de prueba "Mezcla":

| Pista | Título | Tipo | Duración | Punto guardado |
|---|---|---|---|---|
| M1 | Intro | Música | 2:00 | No aplica |
| M2 | Historia del Rock, episodio 1 | Podcast | 1:02:09 | Ninguno |
| M3 | Puente | Música | 3:00 | No aplica |
| M4 | Historia del Rock, episodio 2 | Podcast | 45:00 | 12:30 |

**Archivos especiales:**

- **Pista dañada:** archivo de audio truncado que ocupa el lugar indicado en cada caso.
- **Pista sin duración:** archivo que suena, pero cuya duración no se puede determinar.
- **Pista sin salto:** archivo de duración conocida que no permite saltar a otra posición.

**Tolerancia de posición:** ±1 segundo al comparar posiciones guardadas, mostradas o de inicio.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-01, QA-03 |
| Escenario 3 | QA-02 |
| Escenario 4 | QA-03 |
| Escenario 5 | QA-04 |
| Escenario 6 | QA-05 |
| Escenario 7 | QA-06 |
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11, QA-12 |
| Escenario 12 | QA-13 |
| Escenario 13 | QA-14 |
| RN-01 | QA-01, QA-03, QA-05 |
| RN-02 | QA-02 |
| RN-03 | QA-15 |
| RN-04 | QA-05, QA-10 |
| RN-05 | QA-06, QA-08 |
| RN-06 | QA-07 |
| RN-07 | QA-16 |
| RN-08 | QA-13 |
| RN-09 | QA-18 |
| Formato de los tiempos | QA-17 |
| Accesibilidad y texto de estado | QA-19 |

---

## Casos de Prueba

### QA-01: Buscar una posición mientras suena

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenarios 1 y 2, RN-01
- **Precondiciones:** Cola A, P1 sonando en 1:14
- **Datos de prueba:**

  | Gesto | Destino |
  | --- | --- |
  | Arrastrar hacia adelante y soltar | 2:28 |
  | Arrastrar hacia atrás y soltar | 0:20 |
  | Tocar un punto | 3:00 |

- **Pasos:**
  1. Hacer el gesto hasta el destino indicado.
- **Resultado esperado:** P1 sigue sonando desde el destino en menos de 1 segundo. La pantalla, la notificación y la pantalla de bloqueo muestran la nueva posición.

### QA-02: El audio no cambia durante el arrastre

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02
- **Precondiciones:** Cola A, P1 sonando en 1:14
- **Pasos:**
  1. Arrastrar la barra hasta 2:28 y mantenerla 5 segundos sin soltar.
  2. Consultar la sesión guardada.
  3. Soltar.
- **Resultado esperado:** En el paso 1, el audio continúa sin saltos, el indicador sigue al dedo y el tiempo transcurrido muestra 2:28. En el paso 2, la sesión no ha cambiado. Tras el paso 3, suena desde 2:28.

### QA-03: Buscar en pausa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenarios 2 y 4, RN-01
- **Precondiciones:** Cola A, P3 en pausa en 1:00
- **Datos de prueba:**

  | Gesto | Destino |
  | --- | --- |
  | Arrastrar y soltar | 3:10 |
  | Tocar un punto | 0:15 |

- **Pasos:**
  1. Hacer el gesto hasta el destino indicado.
  2. Pulsar "Reproducir".
- **Resultado esperado:** Tras el paso 1, la barra y el tiempo muestran el destino, no suena nada y el estado sigue "En pausa". Tras el paso 2, P3 suena desde el destino.

### QA-04: Avance en vivo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Precondiciones:** Cola A, P1 sonando desde el inicio
- **Pasos:**
  1. Observar la barra durante 10 segundos sin tocarla.
  2. Pausar y observar 5 segundos.
  3. Reproducir, volver a la biblioteca, esperar 20 segundos y abrir de nuevo la pantalla de reproducción completa.
- **Resultado esperado:** En el paso 1, la barra y el tiempo avanzan al menos una vez por segundo. En el paso 2 permanecen quietos. En el paso 3 muestran la posición real, unos 20 segundos más adelante.

### QA-05: Llevar la barra hasta el final

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01, RN-04
- **Precondiciones:** Cola A con las pistas dañadas indicadas
- **Datos de prueba:**

  | Pista actual | Estado | Pista dañada | Al llevar al final | Al pulsar "Reproducir" |
  | --- | --- | --- | --- | --- |
  | P2 | Reproduciendo | Ninguna | Suena P3 | No aplica |
  | P2 | Reproduciendo | P3 | Suena P4 | No aplica |
  | P5 | Reproduciendo | Ninguna | Cola terminada en P5 | No aplica |
  | P4 | Reproduciendo | P5 | Cola terminada en P4 | No aplica |
  | P2 | En pausa | Ninguna | P2 en pausa en 4:05 | Suena P3 |
  | P5 | En pausa | Ninguna | P5 en pausa en 3:30 | Cola terminada en P5 |

- **Pasos:**
  1. Arrastrar la barra hasta el final y soltar.
  2. Consultar la sesión guardada.
  3. Si la pista estaba en pausa, pulsar "Reproducir".
- **Resultado esperado:** El indicado en la tabla. Al pasar a otra pista, la sesión señala esa pista en 0:00. Con la cola terminada, la sesión está detenida y señala la pista indicada en 0:00. En pausa, señala la misma pista en su final.

### QA-06: Guardar el punto de escucha al buscar

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-05
- **Precondiciones:** Cola B
- **Datos de prueba:**

  | Pista | Estado | Destino | Punto guardado |
  | --- | --- | --- | --- |
  | M2, sin punto | Reproduciendo | 25:10 | 25:10 |
  | M4, con punto en 12:30 | Reproduciendo | 5:00 | 5:00 |
  | M4, con punto en 12:30 | En pausa | 30:00 | 30:00 |
  | M3 (música) | Reproduciendo | 1:30 | Ninguno |

- **Pasos:**
  1. Buscar el destino indicado.
  2. Consultar el punto de escucha antes de pausar o cambiar de pista.
- **Resultado esperado:** El indicado en la tabla.

### QA-07: El final nunca se guarda como punto de escucha

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-06
- **Precondiciones:** Cola B, M2 como pista actual
- **Datos de prueba:**

  | Preparación de M2 | Acciones | Punto guardado de M2 |
  | --- | --- | --- |
  | Pausado en 40:00, reanudado y sonando en 55:00 | Llevar al final | 40:00 |
  | Sin punto, sonando en 5:00 | Llevar al final | Ninguno |
  | En pausa en 55:00 | Llevar al final y pulsar "Siguiente" | 55:00 |
  | En pausa en 55:00 | Llevar al final, pulsar "Anterior" y, antes de 3 s, "Siguiente" | 55:00 |

- **Pasos:**
  1. Preparar M2 como se indica.
  2. Ejecutar las acciones.
  3. Consultar el punto de escucha de M2.
- **Resultado esperado:** El indicado en la tabla. En todos los casos termina sonando M3.

### QA-08: Buscar retira la protección del punto de escucha

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-05
- **Precondiciones:** Cola B, M2 en 40:00
- **Pasos:**
  1. Pulsar "Anterior" y comprobar que M2 se reinicia.
  2. Antes de 3 segundos, buscar 10:00 y consultar el punto de escucha.
  3. Pulsar "Siguiente" en 10:02 y consultarlo de nuevo.
- **Resultado esperado:** El punto de M2 es 10:00 tras el paso 2 y 10:02 tras el paso 3. En ningún momento vuelve a 40:00.

### QA-09: Buscar desde los controles del sistema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Precondiciones:** Cola B, aplicación en segundo plano
- **Datos de prueba:**

  | Superficie | Estado de M2 |
  | --- | --- |
  | Notificación | Reproduciendo |
  | Notificación | En pausa |
  | Pantalla de bloqueo | Reproduciendo |
  | Pantalla de bloqueo | En pausa |

- **Pasos:**
  1. Mover la barra de la superficie indicada hasta 25:10.
  2. Consultar la sesión guardada y el punto de escucha.
  3. Abrir la aplicación.
- **Resultado esperado:** M2 conserva su estado y queda en 25:10. La sesión y el punto de escucha guardan 25:10. La aplicación muestra la posición real.

### QA-10: La posición buscada sobrevive a un cierre forzado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-04
- **Precondiciones:** Cola A, reproducción iniciada en P1 y avance hasta P3
- **Datos de prueba:**

  | Estado de P3 |
  | --- |
  | Reproduciendo |
  | En pausa |

- **Pasos:**
  1. Buscar 3:10 en P3.
  2. Esperar 1 segundo y forzar el cierre de la aplicación.
  3. Consultar la sesión guardada.
- **Resultado esperado:** La sesión señala P3 en 3:10.

### QA-11: Estados de la barra

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 11
- **Datos de prueba:**

  | Situación | Barra | Tiempos |
  | --- | --- | --- |
  | Sin sesión: nunca se ha reproducido nada | Oculta | Ocultos |
  | Preparando P2 | Deshabilitada | 0:00 y 4:05, si se conoce |
  | Preparando M4 al llegar con "Siguiente" | Deshabilitada | 12:30 y 45:00, si se conoce |
  | Error en P2 dañada, mientras salta a P3 | Deshabilitada | 0:00 y el total, si se conoce |
  | Cola A terminada | Deshabilitada, al inicio | 0:00 y 3:30 |
  | Pista sin duración, sonando | Deshabilitada, al inicio | Transcurrido en vivo y "--:--" |
  | Pista sin salto, sonando | Deshabilitada, avanza en vivo | Transcurrido en vivo y total |

- **Pasos:**
  1. Llevar la pantalla de reproducción completa a la situación indicada.
  2. Intentar arrastrar y tocar la barra, si está visible.
- **Resultado esperado:** La barra y los tiempos coinciden con la tabla. El intento no mueve nada ni muestra errores.

### QA-12: Orden de buscar cuando no se admite

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 11
- **Datos de prueba:**

  | Situación |
  | --- |
  | Sin sesión |
  | Cola A terminada |
  | Pista sin salto, sonando |

- **Pasos:**
  1. Consultar la sesión guardada.
  2. Enviar una orden de buscar 1:00 desde los controles del sistema.
  3. Consultar la sesión de nuevo.
- **Resultado esperado:** La reproducción sigue como estaba, no aparece ningún error y la sesión guardada no cambia.

### QA-13: Arrastre cancelado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-08
- **Precondiciones:** Cola A y auriculares con botones conectados
- **Datos de prueba:**

  | Pista actual | Suceso durante el arrastre | Resultado al soltar |
  | --- | --- | --- |
  | P1 en 3:35 | P1 termina | P2 sigue sonando desde el inicio |
  | P1 en 1:00 | "Siguiente" en los auriculares | P2 sigue sonando desde el inicio |
  | P3 en 2:00 | "Anterior" en los auriculares | P3 sigue sonando tras reiniciarse |
  | P5 en 3:25 | P5 termina | Cola terminada, barra deshabilitada |
  | P1 en 1:00 | El Oyente sale de la pantalla | P1 sigue sonando donde iba |

- **Pasos:**
  1. Arrastrar la barra hasta 2:30 sin soltar.
  2. Provocar el suceso indicado.
  3. Soltar.
- **Resultado esperado:** El indicado en la tabla. Ninguna pista salta a 2:30 y esa posición no se guarda.

### QA-14: Búsquedas seguidas

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 13
- **Precondiciones:** Cola B, M2 sonando
- **Pasos:**
  1. Tocar en menos de 2 segundos los puntos 10:00, 45:00 y 20:00.
  2. Consultar la sesión guardada y el punto de escucha.
- **Resultado esperado:** M2 suena desde 20:00. La sesión y el punto de escucha guardan 20:00.

### QA-15: Límites de la pista

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Precondiciones:** Cola A, P1 en pausa en 1:14
- **Datos de prueba:**

  | Arrastre | Posición resultante |
  | --- | --- |
  | Hasta el extremo izquierdo | 0:00 |
  | Más allá del extremo izquierdo | 0:00 |
  | Más allá del extremo derecho | 3:42 |

- **Pasos:**
  1. Arrastrar como se indica y soltar.
- **Resultado esperado:** P1 sigue en pausa en la posición indicada.

### QA-16: "Anterior" después de buscar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Precondiciones:** Cola A, P3 en pausa
- **Datos de prueba:**

  | Posición antes de buscar | Destino | Al pulsar "Anterior" |
  | --- | --- | --- |
  | 2:00 | 0:02 | Suena P2 desde el inicio |
  | 0:01 | 2:00 | P3 suena desde el inicio |

- **Pasos:**
  1. Buscar el destino indicado.
  2. Pulsar "Anterior".
- **Resultado esperado:** El indicado en la tabla.

### QA-17: Formato de los tiempos

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Datos de prueba:**

  | Duración de la pista | Posición | Transcurrido | Total |
  | --- | --- | --- | --- |
  | 3:42 | 5 segundos | 0:05 | 3:42 |
  | 59:59 | 10 minutos | 10:00 | 59:59 |
  | 1:00:00 | 5 segundos | 0:00:05 | 1:00:00 |
  | 1:02:09 | 33 min 10 s | 0:33:10 | 1:02:09 |

- **Pasos:**
  1. Pausar una pista de la duración indicada y buscar la posición.
- **Resultado esperado:** Los tiempos se muestran como en la tabla, con el transcurrido a la izquierda y el total a la derecha.

### QA-18: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-09
- **Precondiciones:** Cola B
- **Pasos:**
  1. Hacer diez búsquedas, repartidas entre M2 y M3.
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo constan el estado de la sesión, la cola y un único punto de escucha por podcast. No hay conteos, historial ni registro de búsquedas.

### QA-19: Lector de pantalla y texto de estado

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P1 sonando y lector de pantalla activo
- **Pasos:**
  1. Llevar el foco a la barra.
  2. Ajustar la posición con el lector de pantalla.
  3. Observar la barra y el texto de estado justo después.
- **Resultado esperado:** La barra se anuncia como "Posición de la pista", con el tiempo transcurrido y el total. El ajuste mueve la posición. La barra sigue habilitada y el estado sigue en "Reproduciendo", sin pasar por "Preparando…".

---

**Total de casos:** 19
