# Casos de Prueba — Historia #019: Alternar el modo aleatorio reversible

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-22

## Alcance de las Pruebas

Se prueba el botón "Aleatorio", el botón "Reproducir en aleatorio" de la vista de álbum, el recorrido de la cola en cada orden, la vuelta al orden original y la conservación del modo. También se comprueba que, con el aleatorio desactivado, nada cambia.

Queda fuera: aleatorio en la notificación, "Reproducir en aleatorio" en artista, género y playlist, modificar la cola, mini-reproductor y restauración de la sesión al volver a abrir la aplicación.

## Precondiciones y Datos Base

- Repetición desactivada, salvo que el caso diga otra cosa.
- Todas las pistas están en una Carpeta Fuente ya escaneada.
- Salvo que el caso diga otra cosa, las acciones se hacen en la pantalla de reproducción completa.

**Cola A (música),** álbum "Big Bang" de Enanitos Verdes, en su orden original:

| Pista | Título | Duración |
|---|---|---|
| P1 | Lamento Boliviano | 3:42 |
| P2 | Mi Primer Día Sin Ti | 4:05 |
| P3 | Eterna Soledad | 4:20 |
| P4 | Mejor No Hablemos de Amor | 3:55 |
| P5 | Big Bang | 3:30 |

**Cola B (mixta),** álbum de prueba "Mezcla", en su orden original:

| Pista | Título | Tipo | Duración | Punto guardado |
|---|---|---|---|---|
| M1 | Intro | Música | 2:00 | No aplica |
| M2 | Historia del Rock, episodio 1 | Podcast | 1:02:09 | 40:00 |
| M3 | Puente | Música | 3:00 | No aplica |
| M4 | Historia del Rock, episodio 2 | Podcast | 45:00 | 12:30 |

**Álbum "Rarezas":** una sola pista, "Maqueta 1", marcada como "No reproducible" en la biblioteca.

**Órdenes al azar de referencia:**

| Nombre | Orden | Cómo se llega |
|---|---|---|
| Orden X | P3, P5, P1, P4, P2 | Aleatorio activado con P3 como pista actual |
| Orden Y | P5, P2, P4, P1, P3 | Aleatorio activado con P5 como pista actual |

En las pruebas automatizadas el azar se fija para obtener estos órdenes. En las manuales, el orden real se descubre pulsando "Siguiente", y las pistas de cada tabla se sustituyen por las que ocupen el mismo lugar.

**Pista dañada:** archivo que la biblioteca muestra como disponible, pero que no llega a sonar.

**Tolerancia de posición:** ±1 segundo al comparar posiciones.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-02 |
| Escenario 2 | QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05, QA-06 |
| Escenario 5 | QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-02 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10, QA-11 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| Escenario 13 | QA-15 |
| RN-01 | QA-01, QA-15 |
| RN-02 | QA-01, QA-03 |
| RN-03 | QA-02 |
| RN-04 | QA-02, QA-05 |
| RN-05 | QA-03, QA-16 |
| RN-06 | QA-04, QA-09 |
| RN-07 | QA-06 |
| RN-08 | QA-17, QA-18 |
| RN-09 | QA-19 |
| RN-10 | QA-05 |
| RN-11 | QA-13 |
| RN-12 | QA-20 |
| RN-13 | QA-21 |
| Accesibilidad y aspecto | QA-22 |

---

## Casos de Prueba

### QA-01: Activar el aleatorio no altera la reproducción

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02
- **Precondiciones:** Cola A, primera vez que se usa la aplicación
- **Datos de prueba:**

  | Estado de P3 | Posición |
  | --- | --- |
  | Reproduciendo | 1:14 |
  | En pausa | 1:14 |

- **Pasos:**
  1. Observar el botón "Aleatorio".
  2. Pulsarlo.
- **Resultado esperado:** El botón empieza desactivado y pasa a activo en menos de 500 ms. El audio no se corta ni salta, y P3 en pausa sigue en pausa en 1:14.

### QA-02: Cada activación genera un orden completo y nuevo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, Escenario 7, RN-03, RN-04
- **Precondiciones:** Cola A, P3 como pista actual
- **Pasos:**
  1. Activar el aleatorio y anotar el orden de la cola.
  2. Desactivarlo.
  3. Repetir hasta reunir 20 órdenes.
- **Resultado esperado:** En los 20 órdenes P3 está primera y P1, P2, P4 y P5 aparecen después, una sola vez cada una. Los 20 órdenes no son todos iguales. Se comprueba con una prueba automatizada.

### QA-03: Desactivar recupera el orden original

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02, RN-05
- **Precondiciones:** Cola A en Orden X
- **Datos de prueba:**

  | Pista actual | Estado | Cambios previos del modo | Pista que sigue |
  | --- | --- | --- | --- |
  | P4 en 1:00 | Reproduciendo | 1 | P5 |
  | P4 en 1:00 | En pausa | 1 | P5 |
  | P1 en 1:00 | Reproduciendo | 11 | P2 |
  | P5 en 1:00 | Reproduciendo | 1 | Ninguna: la cola queda terminada |

- **Pasos:**
  1. Pulsar "Aleatorio" para desactivarlo.
  2. Pulsar "Siguiente".
- **Resultado esperado:** El botón se muestra desactivado en menos de 500 ms, sin cambiar la pista, la posición ni el estado. La cola queda en P1, P2, P3, P4, P5 y "Siguiente" lleva a lo indicado en la tabla.

### QA-04: Recorrer la cola en el orden al azar

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-06
- **Precondiciones:** Cola A en Orden X
- **Datos de prueba:**

  | Repetición | Situación | Resultado |
  | --- | --- | --- |
  | Desactivada | Termina P5 | Suena P1 |
  | Desactivada | Termina P2 | Cola terminada en P2 |
  | Desactivada | Siguiente en P5 | Suena P1 |
  | Desactivada | Anterior en P1, a 0:02 | Suena P5 |
  | Desactivada | Anterior en P3, a 0:02 | Suena P3 desde el inicio |
  | Toda la cola | Termina P2 | Suena P3; después siguen P5, P1, P4 y P2 |
  | Toda la cola | Anterior en P3, a 0:02 | Suena P2 |
  | Una pista | Termina P5 | Suena P5 desde el inicio |
  | Una pista | Siguiente en P5 | Suena P1 |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada.
- **Resultado esperado:** El indicado en la tabla. Los dos modos siguen como estaban.

### QA-05: Reproducir un álbum en aleatorio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-04, RN-10
- **Precondiciones:** Vista del álbum "Big Bang", con otro álbum sonando
- **Datos de prueba:**

  | Aleatorio previo | Búsqueda en el álbum | Pistas a la vista |
  | --- | --- | --- |
  | Desactivado | Ninguna | 5 |
  | Activo | Ninguna | 5 |
  | Desactivado | "Soledad" | 1 |
  | Desactivado | "zzz" | 0 |

- **Pasos:**
  1. Pulsar "Reproducir en aleatorio".
  2. Recorrer la cola con "Siguiente" hasta que termine.
  3. Repetir la primera fila 20 veces y anotar la primera pista (prueba automatizada).
- **Resultado esperado:** El botón está visible en las cuatro filas. Se abre la pantalla de reproducción completa con el aleatorio activo y suena una pista en menos de 1 segundo. Suenan las cinco pistas, una vez cada una. En las 20 repeticiones la primera pista no es siempre la misma.

### QA-06: Pistas que no se pueden reproducir en un álbum en aleatorio

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-07
- **Precondiciones:** Vista del álbum "Big Bang"
- **Datos de prueba:**

  | Situación | Resultado |
  | --- | --- |
  | P1 a P4 marcadas como "No reproducible" | Suena P5, siempre |
  | P1 dañada y elegida como primera | Suena la siguiente pista del orden que se pueda reproducir |

- **Pasos:**
  1. Pulsar "Reproducir en aleatorio". Repetir 10 veces la primera fila.
- **Resultado esperado:** El indicado en la tabla. La segunda fila se comprueba con una prueba automatizada.

### QA-07: Álbum sin pistas disponibles

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Precondiciones:** Cola A sonando en P3, aleatorio desactivado
- **Pasos:**
  1. Abrir el álbum "Rarezas" y pulsar "Reproducir en aleatorio".
  2. Volver a la pantalla de reproducción completa.
- **Resultado esperado:** Aparece "No hay pistas reproducibles en este contexto." y se permanece en el álbum. P3 no deja de sonar, la cola A no cambia y el aleatorio sigue desactivado.

### QA-08: Elegir una pista del álbum según el modo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6
- **Precondiciones:** Cola B sonando
- **Datos de prueba:**

  | Aleatorio | Resultado al tocar P3 en "Big Bang" |
  | --- | --- |
  | Activo | Suena P3; después, las otras cuatro en un orden al azar, incluidas P1 y P2 |
  | Desactivado | Suena P3; después, P4 y P5, y la cola termina |

- **Pasos:**
  1. Abrir el álbum "Big Bang" y tocar P3.
  2. Recorrer la cola con "Siguiente" hasta que termine.
- **Resultado esperado:** El indicado en la tabla. El modo no cambia.

### QA-09: Cambiar el modo con la sesión detenida

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 8, RN-06
- **Precondiciones:** Cola A, sesión detenida en la situación indicada
- **Datos de prueba:**

  | Situación | Cambio | Control | Resultado |
  | --- | --- | --- | --- |
  | P3 en 1:00 | Activar (Orden X) | Reproducir | Suena P3 desde 1:00 y, al terminar, P5 |
  | P3 en 1:00 | Activar (Orden X) | Siguiente | Suena P5 |
  | P4 en 1:00, en Orden X | Desactivar | Siguiente | Suena P5 |
  | P4 en 1:00, en Orden X | Ninguno | Siguiente | Suena P2 |

- **Pasos:**
  1. Hacer el cambio y esperar 5 segundos.
  2. Pulsar el control indicado.
- **Resultado esperado:** El cambio no reproduce nada ni mueve la pista o la posición. Después ocurre lo indicado en la tabla.

### QA-10: Cambiar el modo con la cola terminada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Cola terminada en | Cambio | Repetición | Control | Resultado |
  | --- | --- | --- | --- | --- |
  | P5, orden original | Activar (Orden Y) | Desactivada | Anterior | Suena P5 desde el inicio y, al terminar, P2 |
  | P5, orden original | Activar (Orden Y) | Desactivada | Siguiente | Deshabilitado |
  | P5, orden original | Activar (Orden Y) | Toda la cola | Siguiente | Suena P5 desde el inicio |
  | P2, Orden X | Desactivar | Desactivada | Anterior | Suena P2 desde el inicio y, al terminar, P3 |
  | P2, Orden X | Desactivar | Toda la cola | Siguiente | Suena P1 |

- **Pasos:**
  1. Terminar la cola, fijar la repetición, cambiar el aleatorio y esperar 5 segundos.
  2. Observar los controles y pulsar el indicado.
- **Resultado esperado:** Tras el cambio no suena nada, la pista actual es la misma y "Reproducir" está oculto. Después ocurre lo indicado en la tabla.

### QA-11: "Anterior" con la cola terminada y la pista final perdida

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Precondiciones:** Cola A terminada, repetición desactivada
- **Datos de prueba:**

  | Cola terminada en | Cambio | Archivos borrados después | Resultado de "Anterior" |
  | --- | --- | --- | --- |
  | P5, orden original | Activar (Orden Y) | P5 | Suena P3, la última del orden |
  | P5, orden original | Activar (Orden Y) | P5 y P3 | Suena P1 |
  | P2, Orden X | Desactivar | P2 | Suena P1 |

- **Pasos:**
  1. Cambiar el modo y borrar los archivos indicados, sin volver a escanear.
  2. Pulsar "Anterior".
- **Resultado esperado:** El indicado en la tabla, desde el inicio de la pista.

### QA-12: Punto de inicio de los podcasts en aleatorio

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Precondiciones:** Cola B, con el azar fijado para llegar a cada situación
- **Datos de prueba:**

  | Situación | Inicio | Punto guardado al empezar |
  | --- | --- | --- |
  | "Reproducir en aleatorio" elige M2 como primera | M2 en 40:00 | 40:00 |
  | El Oyente toca M4 en el álbum, con el aleatorio activo | M4 en 12:30 | 12:30 |
  | Orden M1, M4, M3, M2: Siguiente en M1 | M4 en 12:30 | 12:30 |
  | Orden M1, M4, M3, M2: M1 termina | M4 en 0:00 | 12:30 |
  | Cola terminada en M4, se activa el aleatorio, "Toda la cola" y Siguiente | M4 en 0:00 | 12:30 |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada. En la última fila, M4 llegó a sonar por avance automático y terminó sin que el Oyente interviniera.
  2. Consultar el punto de escucha en cuanto empiece a sonar el podcast.
- **Resultado esperado:** El indicado en la tabla.

### QA-13: El modo y el orden se conservan

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-11
- **Precondiciones:** Cola A sonando y el modo indicado elegido hace 1 segundo
- **Datos de prueba:**

  | Modo | Suceso |
  | --- | --- |
  | Activo | Tocar una pista del álbum "Mezcla" |
  | Activo | Detener la reproducción y volver a reproducir |
  | Activo | Cerrar la aplicación, abrirla y tocar P3 en "Big Bang" |
  | Activo | Forzar el cierre, abrir la aplicación y tocar P3 en "Big Bang" |
  | Desactivado, tras haber estado activo | Forzar el cierre, abrir la aplicación y tocar P3 en "Big Bang" |

- **Pasos:**
  1. Consultar el modo y el orden guardados.
  2. Provocar el suceso indicado.
  3. Observar el botón y recorrer la cola.
- **Resultado esperado:** El modo y el orden guardados coinciden con los de la cola. Tras el suceso, el botón muestra el modo elegido y la cola se recorre según ese modo.

### QA-14: Orden de aleatorio desde el sistema

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Precondiciones:** Cola A, P3 sonando y un control externo de prueba
- **Datos de prueba:**

  | Modo de partida | Orden | Modo final | Cola |
  | --- | --- | --- | --- |
  | Desactivado | Activar | Activo | P3 primera y las demás al azar |
  | Activo (Orden X) | Desactivar | Desactivado | Orden original |
  | Activo (Orden X) | Activar, dos veces | Activo | Orden X, sin cambios |

- **Pasos:**
  1. Enviar la orden, con la aplicación en primer plano y en segundo plano.
  2. Consultar el botón, el modo guardado y la cola.
- **Resultado esperado:** El indicado en la tabla. El audio no se corta.

### QA-15: Disponibilidad del botón "Aleatorio"

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-01
- **Datos de prueba:**

  | Situación | Botón "Aleatorio" |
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
  2. Sin sesión, enviar además una orden de aleatorio desde el sistema.
- **Resultado esperado:** El botón coincide con la tabla. Sin sesión, la orden no cambia el modo ni muestra error. La fila del error transitorio se comprueba con una prueba automatizada.

### QA-16: Pistas que desaparecen de la biblioteca con el aleatorio activo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Precondiciones:** Cola A en Orden X, P3 sonando
- **Datos de prueba:**

  | Pista borrada | Cambio | Pista que sigue a P3 |
  | --- | --- | --- |
  | P5 | Ninguno | P1 |
  | P4 | Desactivar | P5 |
  | P3 | Desactivar | P4 |

- **Pasos:**
  1. Borrar el archivo indicado y volver a escanear la biblioteca.
  2. Hacer el cambio indicado y comprobar que P3 no se interrumpe.
  3. Pulsar "Siguiente".
- **Resultado esperado:** Suena la pista indicada y la borrada no vuelve a aparecer.

### QA-17: El aleatorio y la repetición no se afectan

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Precondiciones:** Cola A, P3 sonando
- **Datos de prueba:**

  | Repetición | Aleatorio de partida |
  | --- | --- |
  | Desactivada | Desactivado |
  | Toda la cola | Desactivado |
  | Una pista | Activo (Orden X) |

- **Pasos:**
  1. Pulsar "Aleatorio" y observar "Repetición".
  2. Pulsar "Repetición" y observar "Aleatorio" y la cola.
- **Resultado esperado:** Cada botón cambia solo su modo. Cambiar la repetición no altera el orden de la cola.

### QA-18: Cambiar el orden durante una racha de fallos

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Precondiciones:** Cola A, repetición "Toda la cola", orden original
- **Datos de prueba:**

  | Pistas dañadas | Momento del cambio | Resultado |
  | --- | --- | --- |
  | P2, P3 y P4 | P2 y P3 ya fallaron y P4 se está preparando | P4 falla y suena P1 o P5, la primera que toque; P2 y P3 no se reintentan antes |
  | Todas, tras sonar P1 | P2 y P3 ya fallaron y P4 se está preparando | Se intentan P4, P5 y P1 una vez cada una, y la cola queda terminada |
  | P2 | P2 falló y P3 suena | P3 termina y, cuando toca P2, se intenta de nuevo y se omite |

- **Pasos:**
  1. Dejar que P1 termine.
  2. Activar el aleatorio en el momento indicado.
- **Resultado esperado:** El indicado en la tabla. Por el tiempo que exige, se comprueba con una prueba automatizada.

### QA-19: Cambiar el modo durante una ráfaga

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-09
- **Precondiciones:** Cola A, P3 sonando en 1:00
- **Datos de prueba:**

  | Partida | Ráfaga | Cambio | Resultado |
  | --- | --- | --- | --- |
  | Orden original | 2 × Siguiente | Activar (Orden X) | Suena P1 |
  | Orden X | 2 × Siguiente | Desactivar | Suena P5 |

- **Pasos:**
  1. Hacer los toques con menos de 300 ms entre ellos.
  2. Cambiar el modo antes de que pasen 300 ms desde el último.
- **Resultado esperado:** El indicado en la tabla, sin que suenen pistas intermedias. Se comprueba con una prueba automatizada.

### QA-20: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-12
- **Precondiciones:** Cola A
- **Pasos:**
  1. Cambiar el aleatorio diez veces y pulsar tres veces "Reproducir en aleatorio".
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo constan el modo activo y los dos órdenes de la cola actual. No hay conteos, fechas ni órdenes anteriores.

### QA-21: Toques rápidos en "Aleatorio"

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-13
- **Precondiciones:** Cola A, P3 sonando, aleatorio desactivado
- **Datos de prueba:**

  | Toques seguidos | Modo final | Cola |
  | --- | --- | --- |
  | 2 | Desactivado | Orden original |
  | 5 | Activo | P3 primera y las demás al azar |

- **Pasos:**
  1. Pulsar "Aleatorio" las veces indicadas, con menos de 100 ms entre toques.
- **Resultado esperado:** El indicado en la tabla. El modo guardado coincide con el botón y el audio no se corta.

### QA-22: Aspecto de los botones y lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P1 sonando y lector de pantalla activo
- **Datos de prueba:**

  | Botón | Aspecto | Anuncio |
  | --- | --- | --- |
  | Aleatorio desactivado | Símbolo normal, sin marca | "Aleatorio", "desactivado" |
  | Aleatorio activo | Resaltado, con un punto debajo | "Aleatorio", "activado" |
  | Reproducir en aleatorio | Símbolo y texto, visible sin desplazarse | "Reproducir en aleatorio" |

- **Pasos:**
  1. Llevar el foco a cada botón y alternar "Aleatorio".
  2. Repetir con la pantalla en escala de grises.
- **Resultado esperado:** El aspecto y el anuncio coinciden con la tabla, y el estado nuevo se anuncia al cambiarlo. Los dos estados se distinguen en escala de grises. "Aleatorio" está a la izquierda de "Detener", que sigue centrado, y tiene su mismo tamaño.

---

**Total de casos:** 22
