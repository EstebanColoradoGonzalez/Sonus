# Casos de Prueba — Historia #020: Encolar pistas

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-23

## Alcance de las Pruebas

Se prueban las dos opciones del menú "⋮" en todas las listas de pistas, el lugar que ocupa la pista en la cola, los avisos y el recorrido de la cola ampliada en cada situación de la sesión. También se comprueba que encolar no interrumpe la reproducción.

Queda fuera: encolar álbumes completos o varias pistas a la vez, quitar o reordenar pistas, ver la cola, mini-reproductor y restauración de la sesión al volver a abrir la aplicación.

## Precondiciones y Datos Base

- Aleatorio y repetición desactivados, salvo que el caso diga otra cosa.
- Todas las pistas están en una Carpeta Fuente ya escaneada.
- "A continuación" abrevia "Reproducir a continuación", y "Al final", "Añadir al final de la cola".

**Cola A (música),** álbum "Big Bang" de Enanitos Verdes, en su orden original:

| Pista | Título | Duración |
|---|---|---|
| P1 | Lamento Boliviano | 3:42 |
| P2 | Mi Primer Día Sin Ti | 4:05 |
| P3 | Eterna Soledad | 4:20 |
| P4 | Mejor No Hablemos de Amor | 3:55 |
| P5 | Big Bang | 3:30 |

**Pistas para encolar,** de otros álbumes:

| Pista | Título | Tipo | Duración | Punto guardado |
|---|---|---|---|---|
| X | De Música Ligera | Música | 3:33 | No aplica |
| A | Persiana Americana | Música | 4:52 | No aplica |
| B | Trátame Suavemente | Música | 3:20 | No aplica |
| Z | Historia del Rock, episodio 1 | Podcast | 1:02:09 | 40:00 |

**Pista "No reproducible":** "Maqueta 1", del álbum "Rarezas".

**Órdenes al azar de referencia:**

| Nombre | Orden | Cómo se llega |
|---|---|---|
| Orden R | P3, P5, P1, P4, P2 | Aleatorio activado con P3 como pista actual |
| Orden S | P5, P2, P4, P1, P3 | Aleatorio activado con P5 como pista actual |

En las pruebas automatizadas el azar se fija para obtener estos órdenes.

**Pista dañada:** archivo que la biblioteca muestra como disponible, pero que no llega a sonar.

**Cómo comprobar el orden:** la cola no se puede ver en la aplicación. Se consulta en los datos guardados o se recorre con "Siguiente".

**Cómo manejar la reproducción después de encolar:** hasta US-023, a mano solo se puede desde la notificación, la pantalla de bloqueo o unos auriculares. El estado de los botones de la pantalla de reproducción completa se comprueba con pruebas automatizadas.

**Tolerancia de posición:** ±1 segundo al comparar posiciones.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-01 |
| Escenario 3 | QA-02 |
| Escenario 4 | QA-03 |
| Escenario 5 | QA-04 |
| Escenario 6 | QA-05 |
| Escenario 7 | QA-06 |
| Escenario 8 | QA-07 |
| Escenario 9 | QA-09 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11, QA-12 |
| Escenario 12 | QA-13 |
| Escenario 13 | QA-14 |
| RN-01 | QA-01, QA-05 |
| RN-02 | QA-02, QA-04 |
| RN-03 | QA-02 |
| RN-04 | QA-04, QA-14 |
| RN-05 | QA-05, QA-15 |
| RN-06 | QA-07, QA-08 |
| RN-07 | QA-16 |
| RN-08 | QA-17 |
| RN-09 | QA-18 |
| RN-10 | QA-19 |
| RN-11 | QA-20 |
| Interfaz y accesibilidad | QA-21, QA-22 |
| Controles del sistema | QA-23 |

---

## Casos de Prueba

### QA-01: Encolar una pista sin interrumpir la reproducción

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, Escenario 2, RN-01
- **Precondiciones:** Cola A, P2 en 1:00 en el estado indicado
- **Datos de prueba:**

  | Estado de P2 | Opción en X | Aviso | Cola resultante |
  | --- | --- | --- | --- |
  | Reproduciendo | A continuación | Añadida después de la pista actual | P1, P2, X, P3, P4, P5 |
  | En pausa | A continuación | Añadida después de la pista actual | P1, P2, X, P3, P4, P5 |
  | Reproduciendo | Al final | Añadida al final de la cola | P1, P2, P3, P4, P5, X |
  | En pausa | Al final | Añadida al final de la cola | P1, P2, P3, P4, P5, X |

- **Pasos:**
  1. Elegir la opción en X.
  2. Reproducir, si estaba en pausa, y dejar que la cola avance sola hasta X.
- **Resultado esperado:** El aviso aparece en menos de 500 ms. El audio no se corta ni salta, y P2 en pausa sigue en pausa en 1:00. La cola es la indicada y X suena cuando termina la pista anterior.

### QA-02: Encolar varias pistas seguidas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02, RN-03
- **Precondiciones:** Cola A, P2 sonando
- **Datos de prueba:**

  | Acciones, en orden | Cola resultante |
  | --- | --- |
  | A continuación en A y en B | P1, P2, B, A, P3, P4, P5 |
  | Al final en A y en B | P1, P2, P3, P4, P5, A, B |
  | A continuación en A, dos veces | P1, P2, A, A, P3, P4, P5 |
  | Al final en P4 | P1, P2, P3, P4, P5, P4 |
  | A continuación en P2, la pista actual | P1, P2, P2, P3, P4, P5 |
  | A continuación en A y Al final en B | P1, P2, A, P3, P4, P5, B |

- **Pasos:**
  1. Hacer las acciones indicadas.
  2. Recorrer la cola con "Siguiente" hasta el final.
- **Resultado esperado:** La cola es la indicada y cada copia suena en su lugar. Si las acciones se hacen antes de que desaparezca el primer aviso, el último lo reemplaza.

### QA-03: Encolar desde cada lista de pistas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Precondiciones:** Cola A, P2 sonando
- **Datos de prueba:**

  | Lista | Búsqueda | Orden | Pista |
  | --- | --- | --- | --- |
  | Música | Ninguna | Título Z→A | X |
  | Podcasts | Ninguna | Título A→Z | Z |
  | Vista del álbum de A | Ninguna | El del álbum | A |
  | Resultados de búsqueda | "ligera" | Título A→Z | X |

- **Pasos:**
  1. Abrir "⋮" en la pista y comprobar las opciones.
  2. Elegir "Reproducir a continuación".
  3. Abrirlo otra vez y elegir "Añadir al final de la cola".
- **Resultado esperado:** Las dos opciones aparecen en todas las listas. La pista queda después de P2 y también al final. La lista, la búsqueda y el orden no cambian.

### QA-04: Encolar con el aleatorio activo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-02, RN-04
- **Precondiciones:** Cola A en Orden R
- **Datos de prueba:**

  | Pista actual | Acción | Orden con el aleatorio activo | Orden al desactivarlo |
  | --- | --- | --- | --- |
  | P5 | A continuación en X | P3, P5, X, P1, P4, P2 | P1, P2, P3, P4, P5, X |
  | P5 | Al final en X | P3, P5, P1, P4, P2, X | P1, P2, P3, P4, P5, X |
  | P1 | A continuación en X | P3, P5, P1, X, P4, P2 | P1, X, P2, P3, P4, P5 |
  | P1 | A continuación en A y en B | P3, P5, P1, B, A, P4, P2 | P1, B, A, P2, P3, P4, P5 |

- **Pasos:**
  1. Hacer la acción y consultar los dos órdenes.
  2. Desactivar el aleatorio.
- **Resultado esperado:** Los órdenes son los indicados. La pista actual no cambia ni se interrumpe, y el aleatorio sigue activo hasta que se desactiva.

### QA-05: Recorrer la cola ampliada según la repetición

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01, RN-05
- **Precondiciones:** Cola A, P5 sonando y X encolada con cada una de las dos opciones
- **Datos de prueba:**

  | Repetición | Situación | Resultado |
  | --- | --- | --- |
  | Desactivada | Termina P5 | Suena X |
  | Desactivada | Siguiente en P5 | Suena X |
  | Desactivada | Termina X | Cola terminada en X |
  | Toda la cola | Termina P5 | Suena X |
  | Toda la cola | Termina X | Suena P1, y X vuelve a sonar después de P5 |
  | Una pista | Termina P5 | Suena P5 desde el inicio |
  | Una pista | Siguiente en P5 | Suena X |
  | Una pista | Termina X | Suena X desde el inicio |

- **Pasos:**
  1. Llevar la reproducción a la situación indicada.
- **Resultado esperado:** El indicado en la tabla, igual con las dos opciones. El modo de repetición no cambia al encolar.

### QA-06: Encolar con la sesión detenida

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Precondiciones:** Cola A, sesión detenida en P2 en 1:00
- **Datos de prueba:**

  | Opción en X | Pista que suena después de P2 |
  | --- | --- |
  | A continuación | X |
  | Al final | P3 |

- **Pasos:**
  1. Elegir la opción y esperar 5 segundos.
  2. Pulsar "Reproducir" en unos auriculares y después "Siguiente".
- **Resultado esperado:** Aparece el aviso y no suena nada. P2 continúa desde 1:00 y después suena la pista indicada.

### QA-07: Encolar con la cola terminada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-06
- **Precondiciones:** Cola A terminada en P5 y X encolada con cada una de las dos opciones
- **Datos de prueba:**

  | Repetición | Control | Resultado |
  | --- | --- | --- |
  | Desactivada | Siguiente | Suena X y, al terminar, la cola queda terminada en X, con "Siguiente" deshabilitado |
  | Toda la cola | Siguiente | Suena X y, al terminar, P1 |
  | Una pista | Siguiente | Suena X y se repite |
  | Desactivada | Anterior | Suena P5 desde el inicio y, al terminar, X |
  | Una pista | Anterior | Suena P5 desde el inicio y se repite |

- **Pasos:**
  1. Encolar X y esperar 5 segundos.
  2. Observar los controles y pulsar el indicado.
- **Resultado esperado:** Tras encolar aparece el aviso, no suena nada y P5 sigue siendo la pista actual. "Siguiente" y "Anterior" están habilitados, y "Reproducir", oculto. Después ocurre lo indicado en la tabla.

### QA-08: Continuar una cola terminada cuando X no es la que sigue

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Precondiciones:** Cola A terminada en P5
- **Datos de prueba:**

  | Preparación | Repetición | Resultado de "Siguiente" |
  | --- | --- | --- |
  | Activar el aleatorio (Orden S) y encolar X al final | Desactivada | Suena P2 |
  | Activar el aleatorio (Orden S) y encolar X a continuación | Desactivada | Suena X y, al terminar, P2 |
  | Encolar X, que está dañada | Desactivada | No suena nada, y la cola sigue terminada en P5 |
  | Encolar X, que está dañada | Toda la cola | Suena P1 |
  | Encolar X y eliminarla de la biblioteca | Desactivada | Deshabilitado |
  | Encolar X y eliminarla de la biblioteca | Toda la cola | Suena P1 |

- **Pasos:**
  1. Hacer la preparación.
  2. Pulsar "Siguiente", si está habilitado.
- **Resultado esperado:** El indicado en la tabla.

### QA-09: Encolar según haya sesión o no

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:**

  | Situación | Resultado |
  | --- | --- |
  | Primera vez que se usa la aplicación | Aviso de que no hay sesión |
  | Aplicación recién abierta tras un cierre forzado, con la Cola A guardada | Aviso de que no hay sesión; la Cola A guardada no cambia |
  | Aplicación quitada de recientes mientras sonaba P2 y abierta otra vez, con P2 aún sonando | X queda en la cola y aparece el aviso de la opción elegida |
  | Sin sesión, y X eliminada mientras se elige la opción | Aviso de que no hay sesión |

- **Pasos:**
  1. Elegir "Reproducir a continuación" en X.
  2. Repetir con "Añadir al final de la cola".
- **Resultado esperado:** El indicado en la tabla. El aviso sin sesión es "Reproduce algo primero para poder añadir pistas a la cola", y en ese caso no suena nada. La última fila se comprueba con una prueba automatizada.

### QA-10: Las pistas no reproducibles no se pueden encolar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Precondiciones:** Cola A, P2 sonando
- **Pasos:**
  1. Buscar "Maqueta 1" en Música, en el álbum "Rarezas" y en los resultados de búsqueda.
- **Resultado esperado:** En las tres listas muestra "No reproducible" y no tiene botón "⋮".

### QA-11: La pista desaparece de la biblioteca

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 11
- **Precondiciones:** Cola A, P2 sonando
- **Datos de prueba:**

  | Momento en que se elimina X | Resultado |
  | --- | --- |
  | Mientras el Oyente elige la opción | Aviso "Esta pista ya no está en tu biblioteca"; la cola sigue siendo P1, P2, P3, P4, P5 |
  | Después de encolarla a continuación y al final | Las dos copias salen; la cola queda P1, P2, P3, P4, P5 |

- **Pasos:**
  1. Borrar el archivo de X y volver a escanear en el momento indicado.
  2. Recorrer la cola con "Siguiente".
- **Resultado esperado:** El indicado en la tabla. P2 no se interrumpe. La primera fila se comprueba con una prueba automatizada.

### QA-12: La pista encolada no se puede reproducir al llegar a ella

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Precondiciones:** Cola A, X dañada
- **Datos de prueba:**

  | Pista actual al encolar | Opción | Situación | Resultado |
  | --- | --- | --- | --- |
  | P2 | A continuación | Termina P2 | Suena P3 |
  | P2 | A continuación | Siguiente en P2 | Suena P3 |
  | P2 | A continuación | Anterior en P3, a 0:02 | Suena P2 |
  | P5 | Al final | Termina P5 | Cola terminada en P5 |

- **Pasos:**
  1. Encolar X y llevar la reproducción a la situación indicada.
- **Resultado esperado:** El indicado en la tabla.

### QA-13: Punto de inicio de un podcast encolado

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Precondiciones:** Cola A, P2 sonando y Z encolado a continuación
- **Datos de prueba:**

  | Cómo se llega a Z | Inicio de Z | Punto guardado al empezar |
  | --- | --- | --- |
  | Siguiente en P2 | 40:00 | 40:00 |
  | Anterior en P3, a 0:02 | 40:00 | 40:00 |
  | P2 termina | 0:00 | 40:00 |

- **Pasos:**
  1. Llegar a Z de la forma indicada. En la segunda fila se llega a P3 con dos toques rápidos de "Siguiente" en P2, así Z no suena antes.
  2. Consultar el punto de escucha en cuanto empiece a sonar.
- **Resultado esperado:** El indicado en la tabla.

### QA-14: La cola ampliada se guarda

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-04
- **Precondiciones:** Cola A en la situación indicada
- **Datos de prueba:**

  | Situación | Opción en X | Orden de reproducción guardado | Orden original guardado |
  | --- | --- | --- | --- |
  | P2 sonando | A continuación | P1, P2, X, P3, P4, P5 | P1, P2, X, P3, P4, P5 |
  | Orden R, P1 sonando | A continuación | P3, P5, P1, X, P4, P2 | P1, X, P2, P3, P4, P5 |
  | Sesión detenida en P2 | Al final | P1, P2, P3, P4, P5, X | P1, P2, P3, P4, P5, X |

- **Pasos:**
  1. Encolar X y forzar el cierre de la aplicación 1 segundo después.
  2. Consultar los datos guardados.
- **Resultado esperado:** Los dos órdenes son los indicados, sin huecos ni lugares repetidos, y la pista actual guardada es la misma que antes de encolar.

### QA-15: Las pistas encoladas se comportan como las demás

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-05
- **Precondiciones:** Cola A, P2 sonando y X encolada a continuación
- **Datos de prueba:**

  | Acción | Resultado |
  | --- | --- |
  | Avanzar hasta P3 y pulsar Anterior a 0:02 | Suena X |
  | Activar el aleatorio | P2 queda primera, y X, P1, P3, P4 y P5 después, una sola vez cada una |
  | Activar y desactivar el aleatorio | La cola vuelve a ser P1, P2, X, P3, P4, P5 |

- **Pasos:**
  1. Hacer la acción indicada.
  2. Repetir 20 veces la segunda fila y anotar el lugar de X (prueba automatizada).
- **Resultado esperado:** El indicado en la tabla. En las 20 repeticiones X no ocupa siempre el mismo lugar.

### QA-16: Encolar durante una ráfaga

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-07
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Pista de partida | Ráfaga | Acción | Resultado |
  | --- | --- | --- | --- |
  | P2 | 2 × Siguiente | A continuación en X | Suena P3 |
  | P4 | 2 × Siguiente | Al final en X | Suena X |

- **Pasos:**
  1. Hacer los toques con menos de 300 ms entre ellos.
  2. Encolar antes de que pasen 300 ms desde el último.
- **Resultado esperado:** El indicado en la tabla, sin que suenen pistas intermedias. En la primera fila la cola queda P1, P2, X, P3, P4, P5. Se comprueba con una prueba automatizada.

### QA-17: Encolar cuando la pista que suena ya no está en la biblioteca

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Precondiciones:** Cola A, P3 sonando, con su archivo borrado y la biblioteca escaneada otra vez
- **Datos de prueba:**

  | Opción en X | Pistas que suenan después de P3 |
  | --- | --- |
  | A continuación | X, P4, P5 |
  | Al final | P4, P5, X |

- **Pasos:**
  1. Elegir la opción en X.
  2. Recorrer la cola con "Siguiente".
- **Resultado esperado:** P3 no se interrumpe al encolar y después suenan las pistas indicadas, en ese orden.

### QA-18: Reproducir otro contenido reemplaza lo encolado

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-09
- **Precondiciones:** Cola A, P2 sonando y A encolada al final
- **Pasos:**
  1. Tocar la primera pista de otro álbum de tres pistas.
  2. Encolar X al final de inmediato, antes de que la pista empiece a sonar.
  3. Recorrer la cola.
- **Resultado esperado:** La cola tiene las tres pistas del álbum nuevo y X al final. No quedan A ni pistas de la Cola A. El segundo paso se comprueba con una prueba automatizada.

### QA-19: Encolar mientras se prepara una pista

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-10
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Situación | Pista que muestra el reproductor | Cola tras "A continuación" en X |
  | --- | --- | --- |
  | P2 terminó y P3 se prepara | P3 | P1, P2, P3, X, P4, P5 |
  | P3, dañada, falló y P4 se prepara | P4 | P1, P2, P3, P4, X, P5 |

- **Pasos:**
  1. Encolar X en la situación indicada.
- **Resultado esperado:** La cola es la indicada, la pista que se preparaba llega a sonar y X suena después. Se comprueba con una prueba automatizada.

### QA-20: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-11
- **Precondiciones:** Cola A, P2 sonando
- **Pasos:**
  1. Encolar X, A y B varias veces, desde listas distintas.
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo consta la cola actual con sus dos órdenes. No hay fechas, conteos, ni la lista o la opción desde la que se encoló cada pista.

### QA-21: Menú de opciones de la pista

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P2 sonando
- **Datos de prueba:**

  | Gesto | Resultado |
  | --- | --- |
  | Tocar "⋮" en P4, en la vista del álbum | Se abre el menú y P4 no suena |
  | Tocar fuera del menú | El menú se cierra; no hay aviso y la cola no cambia |
  | Tocar el resto de la fila de X, en Música | No ocurre nada, como hoy |
  | Tocar el resto de la fila de P4, en la vista del álbum | Suena P4 y se abre la pantalla de reproducción completa, como hoy |

- **Pasos:**
  1. Hacer el gesto indicado.
- **Resultado esperado:** El indicado en la tabla. El menú muestra "Reproducir a continuación" y "Añadir al final de la cola", en ese orden.

### QA-22: Lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A, P2 sonando y lector de pantalla activo
- **Datos de prueba:**

  | Elemento | Anuncio |
  | --- | --- |
  | "⋮" en X | "Opciones de De Música Ligera" |
  | "⋮" en una pista sin título | "Opciones de Sin título" |
  | Aviso tras "A continuación" | "Añadida después de la pista actual" |

- **Pasos:**
  1. Llevar el foco a cada botón, abrir el menú y elegir una opción.
- **Resultado esperado:** Cada elemento se anuncia como indica la tabla, y las dos opciones del menú se pueden recorrer y elegir.

### QA-23: Recorrer la cola ampliada desde los controles del sistema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 1, Escenario 8, Sistemas Externos
- **Precondiciones:** Cola A y X encolada a continuación, con la aplicación en segundo plano
- **Datos de prueba:**

  | Situación | Superficie | Resultado de "Siguiente" |
  | --- | --- | --- |
  | P2 sonando | Notificación | Suena X |
  | P2 sonando | Pantalla de bloqueo | Suena X |
  | P2 sonando | Auriculares con botones | Suena X |
  | Cola terminada en P5, repetición desactivada | Auriculares con botones | Suena X |

- **Pasos:**
  1. Pulsar "Siguiente" en la superficie indicada.
- **Resultado esperado:** El indicado en la tabla. La notificación y la pantalla de bloqueo, si están visibles, muestran X.

---

**Total de casos:** 23
