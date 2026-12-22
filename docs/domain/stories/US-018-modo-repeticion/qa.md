# Casos de Prueba — Historia #018: Alternar el modo de repetición

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-22

## Alcance de las Pruebas

Se prueba el botón "Repetición", el efecto de cada modo al terminar una pista, al cambiar de pista, al llevar la barra al final y ante fallos, y la conservación del modo. También se comprueba que, con la repetición desactivada, nada cambia.

Queda fuera: botón de repetición en la notificación, aleatorio, mini-reproductor y restauración de la sesión al volver a abrir la aplicación.

## Precondiciones y Datos Base

- Aleatorio desactivado. El modo de repetición es el que indica cada caso.
- Todas las pistas están en una Carpeta Fuente ya escaneada.
- Salvo que el caso diga otra cosa, las acciones se hacen en la pantalla de reproducción completa.

**Cola A (música),** álbum "Big Bang" de Enanitos Verdes:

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
| M2 | Historia del Rock, episodio 1 | Podcast | 1:02:09 | 40:00 |
| M3 | Puente | Música | 3:00 | No aplica |
| M4 | Historia del Rock, episodio 2 | Podcast | 45:00 | 12:30 |

**Cola C (una pista),** solo M2, con punto guardado en 40:00.

**Archivos especiales:**

- **Pista dañada:** archivo que no llega a sonar y ocupa el lugar indicado en cada caso.
- **Pista cortada:** archivo que suena 2 segundos y falla.

**Tolerancia de posición:** ±1 segundo al comparar posiciones guardadas, mostradas o de inicio.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07, QA-08, QA-09 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-11 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13, QA-14 |
| Escenario 12 | QA-15 |
| Escenario 13 | QA-16 |
| Escenario 14 | QA-17 |
| RN-01 | QA-01, QA-17 |
| RN-02 | QA-01, QA-11, QA-12 |
| RN-03 | QA-02, QA-03 |
| RN-04 | QA-04, QA-07 |
| RN-05 | QA-08, QA-09 |
| RN-06 | QA-18 |
| RN-07 | QA-19 |
| RN-08 | QA-20 |
| RN-09 | QA-06 |
| RN-10 | QA-15 |
| RN-11 | QA-21 |
| Accesibilidad y aspecto | QA-22 |

---

## Casos de Prueba

### QA-01: El botón recorre los tres modos sin alterar la reproducción

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02
- **Precondiciones:** Cola A, primera vez que se usa la aplicación
- **Datos de prueba:**

  | Estado de P1 | Posición |
  | --- | --- |
  | Reproduciendo | 1:14 |
  | En pausa | 1:14 |

- **Pasos:**
  1. Observar el botón "Repetición".
  2. Pulsarlo tres veces, observando el modo tras cada toque.
- **Resultado esperado:** El modo inicial es desactivada. Los toques llevan a toda la cola, una pista y desactivada, y cada cambio se ve en menos de 500 ms. El audio no se corta ni salta, y P1 en pausa sigue en pausa en 1:14.

### QA-02: Fin natural de la pista según el modo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-03
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Modo | Pista que termina | Resultado |
  | --- | --- | --- |
  | Desactivada | P3 | Suena P4 |
  | Desactivada | P5 | Cola terminada en P5 |
  | Toda la cola | P3 | Suena P4 |
  | Toda la cola | P5 | Suena P1; después siguen P2, P3, P4 y P5 en el mismo orden |
  | Una pista | P3 | Suena P3 desde el inicio, al menos tres veces seguidas |
  | Una pista | P5 | Suena P5 desde el inicio |

- **Pasos:**
  1. Fijar el modo y dejar que la pista termine.
- **Resultado esperado:** El indicado en la tabla. Lo que deba sonar empieza en menos de 1 segundo y el modo no cambia.

### QA-03: Los extremos se conectan con "Toda la cola"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03
- **Precondiciones:** Cola A, modo "Toda la cola"
- **Datos de prueba:**

  | Pista y posición | Control | Resultado |
  | --- | --- | --- |
  | P5 en 1:00 | Siguiente | Suena P1 |
  | P1 en 0:02 | Anterior | Suena P5 |
  | P1 en 0:10 | Anterior | Suena P1 desde el inicio |

- **Pasos:**
  1. Pulsar el control indicado.
- **Resultado esperado:** El indicado en la tabla, y el modo sigue en "Toda la cola".

### QA-04: Cambiar de pista con "Una pista"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-04
- **Precondiciones:** Cola A, modo "Una pista"
- **Datos de prueba:**

  | Pista y posición | Control | Resultado |
  | --- | --- | --- |
  | P2 en 1:00 | Siguiente | Suena P3 y, al terminar, se repite P3 |
  | P3 en 0:02 | Anterior | Suena P2 y, al terminar, se repite P2 |
  | P3 en 0:10 | Anterior | Suena P3 desde el inicio |
  | P1 en 0:02 | Anterior | Suena P1 desde el inicio |
  | P5 en 1:00 | Siguiente | Cola terminada en P5 |

- **Pasos:**
  1. Pulsar el control indicado.
  2. Si suena una pista, dejar que termine.
- **Resultado esperado:** El indicado en la tabla, y el modo sigue en "Una pista".

### QA-05: Ráfagas que cruzan los extremos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Precondiciones:** Cola A, modo "Toda la cola"
- **Datos de prueba:**

  | Pista y posición | Ráfaga | Resultado |
  | --- | --- | --- |
  | P4 en 1:00 | 3 × Siguiente | Suena P2 |
  | P1 en 0:02 | 2 × Anterior | Suena P4 |
  | P1 en 0:10 | 2 × Anterior | Suena P5 |

- **Pasos:**
  1. Hacer los toques con menos de 300 ms entre ellos.
- **Resultado esperado:** El indicado en la tabla, en menos de 1 segundo desde el último toque y sin que se escuchen las pistas intermedias.

### QA-06: Una sola pista reproducible con "Toda la cola"

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6, RN-09
- **Precondiciones:** Modo "Toda la cola"
- **Datos de prueba:**

  | Situación | Acción | Resultado | Punto de escucha de M2 |
  | --- | --- | --- | --- |
  | Cola A, con P1, P2, P4 y P5 dañadas; suena P3 | P3 termina | P3 desde el inicio | No aplica |
  | Cola A, con P1, P2, P4 y P5 dañadas; suena P3 | Siguiente | P3 desde el inicio | No aplica |
  | Cola C, M2 en 50:00 | Siguiente, y pulsar "Detener" en 0:02 | M2 desde 0:00 | 50:00 |
  | Cola C, M2 en 50:00 | Anterior, y pulsar "Detener" en 0:02 | M2 desde 0:00 | 50:00 |

- **Pasos:**
  1. Ejecutar la acción indicada.
  2. Consultar el punto de escucha.
- **Resultado esperado:** El indicado en la tabla.

### QA-07: Saltar pistas que fallan con la repetición activa

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-04
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Modo | Pistas con fallo | Situación | Resultado |
  | --- | --- | --- | --- |
  | Toda la cola | P5 dañada | P4 termina | Suena P1 |
  | Toda la cola | P1 dañada | Siguiente en P5 | Suena P2 |
  | Toda la cola | P5 dañada | Anterior en P1, a 0:02 | Suena P4 |
  | Una pista | P3 cortada | P3 falla mientras suena | Suena P4 y, al terminar, se repite P4 |
  | Una pista | P5 cortada | P5 falla mientras suena | Cola terminada |
  | Una pista | P2 dañada | Anterior en P3, a 0:02 | Suena P1 |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada.
- **Resultado esperado:** El indicado en la tabla. El modo no cambia y la aplicación no se cierra.

### QA-08: Ninguna pista se puede reproducir

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-05
- **Precondiciones:** Cola A, modo "Toda la cola", P3 sonando
- **Pasos:**
  1. Hacer que P3 falle y que las otras cuatro pistas tampoco se puedan reproducir.
  2. Esperar 30 segundos.
- **Resultado esperado:** La cola queda terminada, señalando P3 en 0:00, y no hay más intentos. El modo sigue en "Toda la cola".

### QA-09: Pistas que empiezan a sonar y fallan

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-05
- **Precondiciones:** Modo "Toda la cola"
- **Datos de prueba:**

  | Cola | Inicio | Resultado |
  | --- | --- | --- |
  | Dos pistas, ambas cortadas | La primera | Suenan 2 segundos cada una, una sola vez, y la cola queda terminada en la segunda |
  | Una sola pista, cortada | Esa pista | Suena 2 segundos una vez y la cola queda terminada en ella |
  | Tres pistas: la primera y la segunda cortadas, la tercera normal | La primera | La tercera suena completa; después la cola vuelve a la primera y continúa |

- **Pasos:**
  1. Reproducir la cola desde la pista indicada y no tocar nada.
- **Resultado esperado:** El indicado en la tabla.

### QA-10: Llevar la barra hasta el final

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 8
- **Precondiciones:** Cola A, P5 como pista actual
- **Datos de prueba:**

  | Modo | Estado | Resultado |
  | --- | --- | --- |
  | Toda la cola | Reproduciendo | Suena P1 |
  | Una pista | Reproduciendo | Suena P5 desde el inicio |
  | Toda la cola | En pausa | Sigue en pausa al final; al pulsar "Reproducir", suena P1 |
  | Una pista | En pausa | Sigue en pausa al final; al pulsar "Reproducir", suena P5 desde el inicio |

- **Pasos:**
  1. Llevar la barra hasta el final y soltarla.
  2. Si estaba en pausa, pulsar "Reproducir".
- **Resultado esperado:** El indicado en la tabla.

### QA-11: Modo de repetición con la cola terminada

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-02
- **Precondiciones:** Cola A terminada en P5, con el modo de partida indicado
- **Datos de prueba:**

  | Modo de partida | Modo elegido | Siguiente | Anterior |
  | --- | --- | --- | --- |
  | Desactivada | Toda la cola | Habilitado: suena P1 | Habilitado: suena P5 desde el inicio |
  | Desactivada | Una pista | Deshabilitado | Habilitado: suena P5 desde el inicio |
  | Una pista (terminada con "Siguiente") | Sin cambio | Deshabilitado | Habilitado: suena P5 desde el inicio |

- **Pasos:**
  1. Elegir el modo indicado y esperar 5 segundos.
  2. Observar los controles.
  3. Pulsar cada control habilitado, partiendo cada vez de la misma situación.
- **Resultado esperado:** Al cambiar el modo no suena nada y "Reproducir" sigue oculto. Los controles se comportan según la tabla.

### QA-12: Modo de repetición con la sesión detenida

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 10, RN-02
- **Precondiciones:** Cola A, repetición desactivada, sesión detenida en 1:00 de la pista indicada
- **Datos de prueba:**

  | Pista | Modo elegido | Control | Resultado |
  | --- | --- | --- | --- |
  | P5 | Toda la cola | Reproducir | Suena P5 desde 1:00 |
  | P5 | Toda la cola | Siguiente | Suena P1 |
  | P5 | Una pista | Siguiente | Cola terminada en P5 |

- **Pasos:**
  1. Cambiar el modo y esperar 5 segundos.
  2. Pulsar el control indicado.
- **Resultado esperado:** El cambio de modo no reproduce nada. Después ocurre lo indicado en la tabla.

### QA-13: Punto de inicio de un podcast

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Precondiciones:** Cola B
- **Datos de prueba:**

  | Modo | Situación | Inicio | Punto guardado al empezar |
  | --- | --- | --- | --- |
  | Una pista | M2 termina y se repite | M2 en 0:00 | 40:00 |
  | Toda la cola | M3 termina y la cola avanza sola | M4 en 0:00 | 12:30 |
  | Toda la cola | Anterior en M1, a 0:02 | M4 en 12:30 | 12:30 |
  | Una pista | Siguiente en M1 | M2 en 40:00 | 40:00 |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada.
  2. Consultar el punto de escucha en cuanto empiece a sonar el podcast.
- **Resultado esperado:** El indicado en la tabla.

### QA-14: El punto de escucha cambia después de una repetición

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 11
- **Precondiciones:** Cola B, modo "Una pista", M2 con punto en 40:00, que acaba de terminar y repetirse
- **Datos de prueba:**

  | Acción | Punto de escucha de M2 |
  | --- | --- |
  | Siguiente en 0:02 | 0:02 |
  | Pausar en 0:02 | 0:02 |
  | Detener en 0:02 | 0:02 |
  | Buscar 10:00 | 10:00 |

- **Pasos:**
  1. Ejecutar la acción indicada.
  2. Consultar el punto de escucha.
- **Resultado esperado:** El indicado en la tabla.

### QA-15: El modo se conserva

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-10
- **Precondiciones:** Cola A sonando y el modo indicado elegido hace 1 segundo
- **Datos de prueba:**

  | Modo | Suceso |
  | --- | --- |
  | Toda la cola | Reproducir el álbum "Mezcla" desde la biblioteca |
  | Una pista | Detener la reproducción y volver a reproducir |
  | Toda la cola | Cerrar la aplicación, abrirla y reproducir la cola A |
  | Una pista | Forzar el cierre, abrir la aplicación y reproducir la cola A |

- **Pasos:**
  1. Provocar el suceso indicado.
  2. Observar el botón y dejar que termine la última pista de la cola.
- **Resultado esperado:** El botón muestra el modo elegido. Con "Toda la cola" suena la primera pista; con "Una pista" se repite la última.

### QA-16: Orden de repetición desde el sistema

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 13
- **Precondiciones:** Cola A, P5 sonando y un control externo de prueba que envíe modos de repetición
- **Datos de prueba:**

  | Modo de partida | Orden | Modo final |
  | --- | --- | --- |
  | Desactivada | Una pista | Una pista |
  | Desactivada | Toda la cola | Toda la cola |
  | Toda la cola | Toda la cola, dos veces | Toda la cola |

- **Pasos:**
  1. Enviar la orden, con la aplicación en primer plano y en segundo plano.
  2. Consultar el botón y el modo guardado.
  3. Dejar que P5 termine.
- **Resultado esperado:** El botón y el modo guardado coinciden con la tabla. Al terminar P5 se aplica ese modo.

### QA-17: Disponibilidad del botón

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 14, RN-01
- **Datos de prueba:**

  | Situación | Botón "Repetición" |
  | --- | --- |
  | P1 reproduciendo | Habilitado |
  | P2 preparándose | Habilitado |
  | P1 en pausa | Habilitado |
  | Error en P2 dañada, mientras salta a P3 | Habilitado |
  | Sesión detenida en P1 | Habilitado |
  | Cola A terminada | Habilitado |
  | Sin sesión | Oculto |

- **Pasos:**
  1. Llevar la pantalla a la situación indicada.
  2. Sin sesión, enviar además una orden de repetición desde el sistema.
- **Resultado esperado:** El botón coincide con la tabla. Sin sesión, la orden no cambia el modo ni muestra error. La fila del error transitorio se comprueba con una prueba automatizada.

### QA-18: La pista se repite durante el arrastre de la barra

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Precondiciones:** Cola A, modo "Una pista", P1 sonando en 3:35
- **Pasos:**
  1. Arrastrar la barra hasta 1:00 sin soltar.
  2. Esperar a que P1 termine y se repita, y consultar la sesión guardada.
  3. Soltar.
- **Resultado esperado:** Al repetirse P1, el gesto se cancela y la barra vuelve al inicio. La sesión señala P1 en 0:00. Soltar no mueve nada.

### QA-19: Cambiar el modo durante una ráfaga

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-07
- **Precondiciones:** Cola A, P5 sonando en 1:00
- **Datos de prueba:**

  | Modo de partida | Modo final | Resultado |
  | --- | --- | --- |
  | Desactivada | Toda la cola | Suena P1 |
  | Toda la cola | Una pista | Cola terminada en P5 |

- **Pasos:**
  1. Pulsar "Siguiente".
  2. Cambiar el modo antes de que pasen 300 ms.
- **Resultado esperado:** El indicado en la tabla. Por el tiempo que exige, se comprueba con una prueba automatizada.

### QA-20: Retomar una sesión detenida que no puede continuar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Precondiciones:** Cola A, sesión detenida en la pista indicada
- **Datos de prueba:**

  | Modo | Situación | Resultado |
  | --- | --- | --- |
  | Toda la cola | P5 detenida en 2:00 y su archivo borrado | Suena P1 desde el inicio |
  | Una pista | P3 detenida en 2:00 y su archivo borrado | Suena P4 desde el inicio |
  | Toda la cola | P5 detenida en su final exacto | Suena P1 |
  | Una pista | P5 detenida en su final exacto | Suena P5 desde el inicio |

- **Pasos:**
  1. Pulsar "Reproducir".
- **Resultado esperado:** El indicado en la tabla.

### QA-21: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-11
- **Precondiciones:** Cola A
- **Pasos:**
  1. Cambiar el modo diez veces y dejar que P1 se repita tres veces.
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo consta el modo activo. No hay conteos, fechas ni historial de cambios o repeticiones.

### QA-22: Aspecto del botón y lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P1 sonando y lector de pantalla activo
- **Datos de prueba:**

  | Modo | Aspecto | Anuncio |
  | --- | --- | --- |
  | Desactivada | Símbolo normal, sin marca | "Repetición", "desactivada" |
  | Toda la cola | Resaltado, con un punto | "Repetición", "toda la cola" |
  | Una pista | Resaltado, con un punto y un "1" | "Repetición", "una pista" |

- **Pasos:**
  1. Llevar el foco al botón y recorrer los tres modos.
  2. Repetir con la pantalla en escala de grises.
- **Resultado esperado:** El aspecto y el anuncio coinciden con la tabla, y el modo nuevo se anuncia al cambiarlo. Los tres modos se distinguen en escala de grises. El botón está a la derecha de "Detener", que sigue centrado, y tiene su mismo tamaño.

---

**Total de casos:** 22
