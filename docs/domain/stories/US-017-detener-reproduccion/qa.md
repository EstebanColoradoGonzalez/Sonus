# Casos de Prueba — Historia #017: Detener la reproducción

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-22

## Alcance de las Pruebas

Se prueba detener la reproducción desde la pantalla de reproducción completa y desde el sistema, el guardado de la sesión y del punto de escucha, el retiro de los controles del sistema y la forma de retomar la sesión detenida. También se comprueba que la cola terminada conserva su comportamiento.

Queda fuera: botón "Detener" en la notificación, mini-reproductor, repetición, restauración de la sesión al volver a abrir la aplicación y detención automática.

## Precondiciones y Datos Base

- Repetición y aleatorio desactivados.
- Todas las pistas están en una Carpeta Fuente ya escaneada.
- Salvo que el caso diga otra cosa, las acciones se hacen en la pantalla de reproducción completa.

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

**Tolerancia de posición:** ±1 segundo al comparar posiciones guardadas, mostradas o de inicio.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02, QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05 |
| Escenario 5 | QA-06 |
| Escenario 6 | QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-11 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| Escenario 13 | QA-15 |
| RN-01 | QA-01, QA-14 |
| RN-02 | QA-02, QA-03 |
| RN-03 | QA-10, QA-11 |
| RN-04 | QA-04, QA-16 |
| RN-05 | QA-17 |
| RN-06 | QA-07, QA-08, QA-09 |
| RN-07 | QA-18 |
| RN-08 | QA-19 |
| RN-09 | QA-20 |
| RN-10 | QA-21 |
| Accesibilidad | QA-22 |

---

## Casos de Prueba

### QA-01: Detener conserva la pista, la posición y la cola

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Pista | Estado | Posición |
  | --- | --- | --- |
  | P1 | Reproduciendo | 1:14 |
  | P3 | En pausa | 2:00 |

- **Pasos:**
  1. Pulsar "Detener".
  2. Consultar la sesión guardada.
- **Resultado esperado:** El audio cesa y la pantalla muestra "Detenido" en menos de 500 ms. No aparece ninguna confirmación y la pantalla no cambia. La sesión está detenida, señala la misma pista en la misma posición y conserva las cinco pistas.

### QA-02: Los controles del sistema se retiran

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02
- **Precondiciones:** Cola A, P1 como pista actual, con los controles visibles en la notificación
- **Datos de prueba:**

  | Estado de P1 |
  | --- |
  | Reproduciendo |
  | En pausa |

- **Pasos:**
  1. Pulsar "Detener" y mirar la notificación.
  2. Bloquear el dispositivo y mirar la pantalla de bloqueo.
- **Resultado esperado:** Los controles de Sonus desaparecen en menos de 500 ms y no están en la pantalla de bloqueo.

### QA-03: La reproducción no se reanuda sola

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02
- **Precondiciones:** Cola A, P1 sonando en 1:14
- **Datos de prueba:**

  | Suceso |
  | --- |
  | Entra una llamada, se detiene la reproducción durante ella y la llamada termina |
  | Se detiene la reproducción, otra aplicación reproduce audio y se cierra |

- **Pasos:**
  1. Provocar el suceso indicado.
  2. Esperar 10 segundos.
- **Resultado esperado:** Sonus no emite sonido, la pantalla sigue en "Detenido" y los controles del sistema no reaparecen.

### QA-04: Retomar con "Reproducir"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-04
- **Precondiciones:** Sesión detenida en la pista y la posición indicadas
- **Datos de prueba:**

  | Cola | Pista | Posición | Dónde se pulsa "Reproducir" | Aplicación |
  | --- | --- | --- | --- | --- |
  | A | P1 | 1:14 | Pantalla | En primer plano |
  | B | M2 (podcast) | 25:10 | Pantalla | En primer plano |
  | A | P1 | 1:14 | Auriculares | En primer plano |
  | A | P1 | 1:14 | Auriculares | En segundo plano |

- **Pasos:**
  1. Pulsar "Reproducir" donde se indica.
- **Resultado esperado:** La misma pista suena desde la posición indicada en menos de 1 segundo y los controles del sistema vuelven a aparecer.

### QA-05: "Siguiente" y "Anterior" con la sesión detenida

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Precondiciones:** Sesión detenida en la pista y la posición indicadas
- **Datos de prueba:**

  | Cola | Pista y posición | Pista dañada | Control | Resultado |
  | --- | --- | --- | --- | --- |
  | A | P2 en 1:00 | Ninguna | Siguiente | Suena P3 desde el inicio |
  | A | P2 en 1:00 | P3 | Siguiente | Suena P4 desde el inicio |
  | B | M3 en 1:00 | Ninguna | Siguiente | Suena M4 desde 12:30 |
  | A | P5 en 1:00 | Ninguna | Siguiente | Cola terminada en P5 |
  | A | P4 en 1:00 | P5 | Siguiente | Cola terminada en P4 |
  | A | P3 en 0:10 | Ninguna | Anterior | Suena P3 desde el inicio |
  | A | P3 en 0:02 | Ninguna | Anterior | Suena P2 desde el inicio |
  | A | P1 en 0:02 | Ninguna | Anterior | Suena P1 desde el inicio |

- **Pasos:**
  1. Pulsar el control indicado.
  2. Mirar la notificación.
- **Resultado esperado:** El indicado en la tabla. Si suena una pista, los controles del sistema reaparecen. Si la cola queda terminada, no suena nada y siguen retirados.

### QA-06: Barra de progreso con la sesión detenida

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 5
- **Precondiciones:** Sesión detenida en 1:14 de la pista indicada
- **Datos de prueba:**

  | Pista | Barra | Total |
  | --- | --- | --- |
  | P1 | Deshabilitada, en 1:14 | 3:42 |
  | Pista sin duración | Deshabilitada, al inicio | --:-- |

- **Pasos:**
  1. Observar la barra y los tiempos.
  2. Intentar arrastrarla y tocarla.
  3. Enviar una orden de buscar 2:00 desde un control del sistema.
  4. Consultar la sesión guardada.
- **Resultado esperado:** La barra y el total coinciden con la tabla, y el tiempo transcurrido muestra 1:14. Los intentos no mueven nada ni muestran errores, y la sesión sigue en 1:14.

### QA-07: Guardar el punto de escucha al detener

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-06
- **Precondiciones:** Cola B
- **Datos de prueba:**

  | Pista | Estado | Posición | Punto guardado |
  | --- | --- | --- | --- |
  | M2, sin punto | Reproduciendo | 25:10 | 25:10 |
  | M4, con punto en 12:30 | Reproduciendo | 14:00 | 14:00 |
  | M4, con punto en 12:30 | En pausa | 14:00 | 14:00 |
  | M3 (música) | Reproduciendo | 1:30 | Ninguno |

- **Pasos:**
  1. Pulsar "Detener" en la posición indicada.
  2. Consultar el punto de escucha.
- **Resultado esperado:** El indicado en la tabla.

### QA-08: Detener un podcast reiniciado con "Anterior"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-06
- **Precondiciones:** Cola B, M2 sonando en 40:00
- **Datos de prueba:**

  | Acciones tras pulsar "Anterior" | Sesión guardada | Punto de escucha |
  | --- | --- | --- |
  | Detener en 0:02 | M2 en 0:02 | 40:00 |
  | Detener en 0:10 | M2 en 0:10 | 0:10 |
  | Pausar en 0:02 y detener | M2 en 0:02 | 0:02 |
  | Buscar 10:00 y detener en 10:02 | M2 en 10:02 | 10:02 |

- **Pasos:**
  1. Pulsar "Anterior" y comprobar que M2 se reinicia.
  2. Ejecutar las acciones indicadas.
  3. Consultar la sesión y el punto de escucha.
- **Resultado esperado:** El indicado en la tabla.

### QA-09: La protección del punto de escucha sobrevive a la detención

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Precondiciones:** Cola B, M2 reiniciado con "Anterior" desde 40:00 y detenido en 0:01
- **Datos de prueba:**

  | Acciones con la sesión detenida | Punto de escucha de M2 |
  | --- | --- |
  | "Siguiente" | 40:00 |
  | "Reproducir" y "Siguiente" en 0:02 | 40:00 |
  | "Reproducir" y "Siguiente" en 0:20 | 0:20 |
  | "Reproducir" y pausar en 0:02 | 0:02 |

- **Pasos:**
  1. Ejecutar las acciones indicadas.
  2. Consultar el punto de escucha de M2.
- **Resultado esperado:** El indicado en la tabla.

### QA-10: Detener mientras se prepara una pista

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-03
- **Datos de prueba:**

  | Situación al detener | Sesión guardada | Punto de escucha |
  | --- | --- | --- |
  | La pantalla ya muestra P2, preparándose tras pulsar "Siguiente" | P2 en 0:00 | No aplica |
  | La pantalla ya muestra M4, preparándose tras pulsar "Siguiente" | M4 en 12:30 | 12:30 |
  | M3 terminó y M4 se prepara por avance automático | M4 en la posición mostrada | 12:30 |
  | P2 está dañada y se salta a P3 | La pista mostrada, en la posición mostrada | No aplica |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada y pulsar "Detener" antes de que suene la pista.
  2. Esperar 5 segundos.
  3. Consultar la sesión y el punto de escucha.
- **Resultado esperado:** No suena nada, la pantalla muestra "Detenido" y los datos coinciden con la tabla.

### QA-11: Detener durante toques rápidos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-03
- **Precondiciones:** La pantalla aún muestra la pista original al pulsar "Detener"
- **Datos de prueba:**

  | Punto de partida | Toques | Resultado |
  | --- | --- | --- |
  | P1 sonando en 1:14 | 1 × Siguiente | Sesión detenida en P1, 1:14 |
  | P1 sonando en 1:14 | 3 × Siguiente | Sesión detenida en P1, 1:14 |
  | P4 en pausa en 0:02 | 2 × Anterior | Sesión detenida en P4, 0:02 |
  | M2 sonando en 25:10 | 1 × Siguiente | Sesión detenida en M2, 25:10; punto de escucha en 25:10 |
  | Cola A terminada | 1 × Anterior | Cola terminada en P5 |

- **Pasos:**
  1. Hacer los toques con menos de 300 ms entre ellos.
  2. Pulsar "Detener" menos de 300 ms después del último toque.
  3. Esperar 5 segundos y consultar la sesión guardada.
- **Resultado esperado:** No suena ninguna pista y el resultado es el de la tabla.

### QA-12: Detener sin nada que detener

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:**

  | Situación | Origen de la orden |
  | --- | --- |
  | Sin sesión: nunca se ha reproducido nada | Auriculares o sistema |
  | Sesión detenida en P1, 1:14 | Auriculares o sistema |
  | Cola A terminada | Auriculares o sistema |
  | Cola A terminada, con la notificación visible | Descartar la notificación |

- **Pasos:**
  1. Consultar la sesión guardada.
  2. Enviar la orden de detener dos veces; si se descarta la notificación, una sola.
  3. Consultar la sesión de nuevo.
- **Resultado esperado:** No suena nada, no aparece ningún error, la pantalla no cambia y la sesión es la misma. Al descartar la notificación, esta desaparece y no vuelve.

### QA-13: Detener desde el sistema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Precondiciones:** Cola B, M2 en 25:10
- **Datos de prueba:**

  | Origen de la orden | Estado de M2 | Aplicación |
  | --- | --- | --- |
  | Descartar la notificación | En pausa | En segundo plano |
  | Orden de detener de los auriculares o del sistema | Reproduciendo | En segundo plano |
  | Orden de detener de los auriculares o del sistema | Reproduciendo | En primer plano |

- **Pasos:**
  1. Enviar la orden desde el origen indicado.
  2. Consultar la sesión y el punto de escucha.
  3. Abrir la pantalla de reproducción completa.
- **Resultado esperado:** No suena nada y los controles del sistema desaparecen. La sesión está detenida en M2, 25:10, y el punto de escucha es 25:10. La pantalla muestra "Detenido", con "Reproducir" disponible.

### QA-14: La sesión detenida sobrevive a un cierre forzado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-01
- **Precondiciones:** Cola A, reproducción iniciada en P1 y avance hasta P3 en 2:00
- **Pasos:**
  1. Pulsar "Detener".
  2. Esperar 1 segundo y forzar el cierre de la aplicación.
  3. Consultar los datos guardados.
- **Resultado esperado:** La sesión está detenida, señala P3 en 2:00 y conserva las cinco pistas en su orden.

### QA-15: Controles visibles según la situación

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 13
- **Datos de prueba:**

  | Situación | Detener | Control central | Anterior | Siguiente |
  | --- | --- | --- | --- | --- |
  | P1 reproduciendo | Habilitado | Pausar | Habilitado | Habilitado |
  | P2 preparándose | Habilitado | Pausar | Habilitado | Habilitado |
  | P1 en pausa | Habilitado | Reproducir | Habilitado | Habilitado |
  | Error en P2 dañada, mientras salta a P3 | Habilitado | Oculto | Habilitado | Habilitado |
  | Sesión detenida en P1 | Deshabilitado | Reproducir | Habilitado | Habilitado |
  | Cola A terminada | Deshabilitado | Oculto | Habilitado | Deshabilitado |
  | Sin sesión | Oculto | Oculto | Oculto | Oculto |

- **Pasos:**
  1. Llevar la pantalla de reproducción completa a la situación indicada.
- **Resultado esperado:** Los controles coinciden con la tabla. "Detener", cuando es visible, está centrado debajo de los otros tres y es más pequeño. La fila del error transitorio se comprueba con una prueba automatizada.

### QA-16: Retomar una pista que ya no se puede reproducir

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Precondiciones:** Cola A, sesión detenida en 2:00 de la pista indicada
- **Datos de prueba:**

  | Pista detenida | Suceso con la sesión detenida | Resultado |
  | --- | --- | --- |
  | P3 | El archivo de P3 se borra del dispositivo, sin escanear | Suena P4 desde el inicio |
  | P3 | El archivo de P3 se borra y se vuelve a escanear la biblioteca | Suena P4 desde el inicio |
  | P5 | El archivo de P5 se borra del dispositivo, sin escanear | Cola terminada en P4 |

- **Pasos:**
  1. Provocar el suceso indicado.
  2. Pulsar "Reproducir".
- **Resultado esperado:** El indicado en la tabla. Ninguna pista empieza en 2:00 y la aplicación no se cierra.

### QA-17: Detener con la pista en pausa en su final

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Precondiciones:** La pista indicada está en pausa y la barra se llevó hasta el final
- **Datos de prueba:**

  | Pista | Punto de escucha antes de llevarla al final | Al pulsar "Reproducir" | Punto de escucha final |
  | --- | --- | --- | --- |
  | P2 | No aplica | Suena P3 desde el inicio | No aplica |
  | P5 | No aplica | Cola terminada en P5 | No aplica |
  | M2 | 55:00 | Suena M3 desde el inicio | 55:00 |

- **Pasos:**
  1. Pulsar "Detener" y consultar la sesión guardada.
  2. Pulsar "Reproducir".
  3. Consultar el punto de escucha.
- **Resultado esperado:** Tras el paso 1, la sesión está detenida en la misma pista, en su final. Después ocurre lo indicado en la tabla y la aplicación no se cierra.

### QA-18: La cola terminada conserva su comportamiento

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-07
- **Precondiciones:** Cola A terminada por el fin natural de P5
- **Datos de prueba:**

  | Orden | Superficie | Resultado |
  | --- | --- | --- |
  | Reproducir | Notificación | Sin efecto |
  | Reproducir | Auriculares | Sin efecto |
  | Siguiente | Auriculares | Sin efecto |
  | Anterior | Pantalla | P5 suena desde el inicio |

- **Pasos:**
  1. Enviar la orden desde la superficie indicada.
  2. Consultar la sesión guardada.
- **Resultado esperado:** El indicado en la tabla. Si no hay efecto, no suena nada, no aparece ningún error y la sesión sigue detenida en P5, 0:00.

### QA-19: Detener durante el arrastre de la barra

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Precondiciones:** Cola A, P1 sonando en 1:14, y auriculares o control del sistema que envíe la orden de detener
- **Pasos:**
  1. Arrastrar la barra hasta 2:28 sin soltar.
  2. Enviar la orden de detener.
  3. Soltar.
- **Resultado esperado:** El gesto se cancela. La barra queda deshabilitada en la posición en que se detuvo la pista, no en 2:28, y esa es la posición guardada.

### QA-20: Reproducir otro contenido con la sesión detenida

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-09
- **Precondiciones:** Cola A, sesión detenida en P3, 2:00
- **Pasos:**
  1. Volver a la biblioteca y reproducir el álbum "Mezcla" desde M1.
  2. Consultar la sesión guardada.
- **Resultado esperado:** M1 suena desde el inicio, los controles del sistema aparecen y la sesión contiene solo la cola B, con M1 como pista actual.

### QA-21: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-10
- **Precondiciones:** Cola B
- **Pasos:**
  1. Detener y retomar la reproducción cinco veces en M2.
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo constan el estado de la sesión, la cola y un único punto de escucha por podcast. No hay conteos, fechas ni historial de detenciones.

### QA-22: Botón "Detener" con lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P1 sonando y lector de pantalla activo
- **Pasos:**
  1. Llevar el foco al botón y activarlo.
  2. Volver a llevar el foco al botón.
- **Resultado esperado:** El botón se anuncia como "Detener" y detiene la reproducción. Después se anuncia como deshabilitado.

---

**Total de casos:** 22
