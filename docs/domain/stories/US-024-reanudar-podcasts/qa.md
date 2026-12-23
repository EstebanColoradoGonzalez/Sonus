# Casos de Prueba — Historia #024: Reanudar podcasts desde su marcador de progreso

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, salvo que el caso diga otra cosa.
- **Álbum A:** M1 (música, 3:00), P (podcast, 60:00), M2 (música, 4:00).
- **Álbum B:** N1 y N2 (música). **Álbum C:** todas sus pistas no reproducibles.
- **C1:** podcast de 0:08.
- **D:** podcast cuyo archivo no permite buscar una posición.
- **U:** pista de tipo desconocido, 50:00.
- "Punto" es el punto de escucha guardado de P.
- El tipo podcast se asigna en los datos de prueba: la aplicación todavía no permite hacerlo.
- **Tolerancia de posición:** ±1 segundo.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-04, QA-05 |
| Escenario 4 | QA-06 |
| Escenario 5 | QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-06, QA-11 |
| Escenario 10 | QA-12 |
| RN-01 | QA-13 |
| RN-02 | QA-02, QA-04, QA-05, QA-11, QA-14 |
| RN-03 | QA-01, QA-03, QA-16 |
| RN-04 | QA-02 |
| RN-05 | QA-06, QA-15 |
| RN-06 | QA-09, QA-11, QA-16 |
| RN-07 | QA-16 |
| RN-08 | QA-17 |
| RN-09 | QA-18 |
| RN-10 | QA-19 |
| RN-11 | QA-20 |
| RN-12 | QA-21 |
| RN-13 | QA-22 |

## Casos

### QA-01: Cambiar de cola guarda el punto

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-03
- **Datos de prueba:** Punto en 10:00; P sonando en 40:00. Variantes: P en pausa en 40:00, con el punto ya en 40:00; P sonando en 40:00 con un toque de "Siguiente" pendiente; "Reproducir en aleatorio" en lugar de tocar N1.
- **Pasos:** Tocar N1 en el álbum B.
- **Resultado esperado:** Suena la cola de B y el punto es 40:00.

### QA-02: Tocar el podcast actual continúa donde va

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02, RN-04
- **Datos de prueba:** Punto en 10:00; P sonando en 40:00. Variantes: en pausa y detenido en 40:00, con el punto en 40:00.
- **Pasos:** Tocar P en el álbum A.
- **Resultado esperado:** P suena desde 40:00.

### QA-03: Cambiar de cola cuando no hay un punto nuevo

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-03
- **Datos de prueba:** Punto en 40:00. Variantes: P en pausa en su final exacto; P preparándose sin haber sonado; P reiniciado con "Anterior" y en 0:02; P detenido en 40:00; M1 en 1:00 con un toque de "Siguiente" hacia P pendiente.
- **Pasos:** Tocar N1 en el álbum B.
- **Resultado esperado:** Suena B y el punto sigue en 40:00.

### QA-04: La cola llega sola al podcast

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02
- **Datos de prueba:** Punto en 40:00; M1 sonando en 2:55. Repetir con el aleatorio activo y P después de M1.
- **Pasos:** Esperar a que M1 termine.
- **Resultado esperado:** P suena desde 40:00. No se oye su comienzo y la pantalla no muestra 0:00.

### QA-05: Otras llegadas automáticas

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02
- **Datos de prueba:** Punto en 40:00. Variantes: M1 falla al sonar; M2 suena, se pulsa "Anterior" y falla una pista situada entre P y M2; "Toda la cola" con P en primer lugar y termina la última; sesión detenida en M1, que ya no se puede reproducir, y se pulsa "Reproducir".
- **Pasos:** Provocar cada variante.
- **Resultado esperado:** P suena desde 40:00 en todas. Sin punto guardado, desde 0:00.

### QA-06: Terminar borra el punto

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, Escenario 9, RN-05
- **Datos de prueba:** Punto en 40:00; P sonando en 59:55. Variantes: P es la última de la cola; el Oyente lleva la barra al final mientras suena; P detenido en su final exacto y se pulsa "Reproducir"; C1 con punto en 0:06, reiniciado con "Anterior" y escuchado hasta el final.
- **Pasos:** Dejar que P termine. Después, tocar P en el álbum A.
- **Resultado esperado:** Al terminar suena M2, o la cola termina si P era la última. El podcast ya no tiene punto y al tocarlo empieza en 0:00.

### QA-07: Repetir empieza de cero

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 5
- **Datos de prueba:** Punto en 40:00. Variantes: "Una pista"; "Toda la cola" con P como única reproducible.
- **Pasos:** Dejar que P termine.
- **Resultado esperado:** P vuelve a sonar desde 0:00 y no tiene punto hasta el siguiente guardado.

### QA-08: Dejarlo en los créditos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6
- **Datos de prueba:** P sonando en 59:30. Variantes: pausar, detener, "Siguiente", cambiar de cola.
- **Pasos:** Dejar P y volver a tocarlo en el álbum A.
- **Resultado esperado:** El punto es 59:30 y P suena desde ahí.

### QA-09: Cierre forzado mientras suena

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-06
- **Datos de prueba:** P sonando desde 40:00.
- **Pasos:** Dejar sonar hasta 45:00 sin tocar nada y forzar el cierre. Abrir la aplicación y tocar P en el álbum A.
- **Resultado esperado:** P suena desde un punto entre 44:50 y 45:00.

### QA-10: Interrupciones del sistema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Datos de prueba:** P sonando en 40:00, con el último guardado periódico en 39:55. Variantes: llamada entrante, otra aplicación de audio, desconectar los auriculares.
- **Pasos:** Provocar la interrupción y consultar el punto.
- **Resultado esperado:** El punto es 40:00.

### QA-11: Empezar de nuevo con "Anterior"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-02, RN-06
- **Datos de prueba:** P sonando en 40:00. Tras "Anterior": a) "Siguiente" en 0:02; b) "Siguiente" en 0:05; c) pausa en 0:02; d) buscar 10:00; e) sonar hasta 0:12; f) desconectar los auriculares en 0:02; g) desconectarlos en 0:05; h) desconectarlos en 0:02, reproducir y "Siguiente" en 0:03. Repetir a) con P como única reproducible y "Toda la cola", reiniciándolo con "Siguiente" y cambiando de cola en 0:02.
- **Pasos:** Pulsar "Anterior" y aplicar cada variante.
- **Resultado esperado:** P reinicia en 0:00. El punto queda en: a) 40:00; b) 0:05; c) 0:02; d) 10:00; e) 0:10; f) 40:00; g) 0:05; h) 40:00. En la repetición de a), 40:00.

### QA-12: Álbum sin pistas reproducibles

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:** Punto en 40:00; P reiniciado con "Anterior" y sonando.
- **Pasos:** En los 3 primeros segundos, pulsar "Reproducir en aleatorio" en el álbum C y después "Siguiente".
- **Resultado esperado:** Con el primer toque, P sigue sonando sin cortes y la cola no cambia. Tras "Siguiente", el punto sigue en 40:00.

### QA-13: Solo los podcasts tienen punto

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-01
- **Datos de prueba:** U y M2.
- **Pasos:** Reproducir cada una más de 10 segundos, pausar, cambiar de cola y volver a tocarla.
- **Resultado esperado:** Empiezan en 0:00 y no se guarda ningún punto.

### QA-14: Las llegadas y reinicios existentes no cambian

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-02
- **Datos de prueba:** Punto en 40:00.
- **Pasos:** a) Llegar a P con "Siguiente" desde M1; b) con "Anterior" desde M2; c) quitar M1 mientras suena; d) con P en último lugar, dejarlo en 40:00 con "Siguiente" y, con la cola terminada, pulsar "Anterior"; e) reiniciar P con "Anterior", detener en 0:02 y reproducir; f) "Reproducir en aleatorio" en un álbum cuya única pista reproducible es P; g) P primero en la cola, sonando en 40:00, y "Anterior".
- **Resultado esperado:** a), b) y c) suena desde 40:00; d) desde 0:00, con el punto en 40:00; e) desde 0:02, con el punto en 40:00; f) desde 40:00; g) desde 0:00.

### QA-15: Lo que no es terminar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Datos de prueba:** Punto en 40:00. Variantes: P en pausa y la barra llevada al final; P falla mientras suena en 40:05, antes del siguiente guardado.
- **Pasos:** Provocar cada variante. En la primera, pulsar después "Reproducir".
- **Resultado esperado:** El punto sigue en 40:00. En la primera, se borra al pulsar "Reproducir".

### QA-16: El guardado periódico no interfiere

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-03, RN-06, RN-07
- **Datos de prueba:** a) P en pausa durante 30 s; b) P termina justo al vencer un guardado; c) varios toques de "Siguiente" al vencer un guardado; d) cambio de cola al vencer un guardado.
- **Pasos:** Provocar cada variante y consultar los puntos.
- **Resultado esperado:** a) No hay guardados nuevos; b) P queda sin punto; c) y d) P conserva la posición en que se dejó y ninguna otra pista recibe un punto.

### QA-17: El mismo podcast dos veces en la cola

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-08
- **Datos de prueba:** Punto en 40:00; cola P, P.
- **Pasos:** Reproducir la primera copia hasta el final.
- **Resultado esperado:** La primera empieza en 40:00 y la segunda en 0:00. Si en lugar de terminar se pulsa "Siguiente" en 45:00, la segunda empieza en 45:00.

### QA-18: Punto fuera de rango

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-09
- **Datos de prueba:** Punto en 60:00 y en 70:00, con P de 60:00.
- **Pasos:** Llegar a P tocándolo, con "Siguiente" y por avance automático.
- **Resultado esperado:** Suena desde 0:00 en todos los casos.

### QA-19: El podcast sale de la biblioteca

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-10
- **Datos de prueba:** P sonando, con punto guardado.
- **Pasos:** Remover su Carpeta Fuente y dejar que P suene más de 10 segundos.
- **Resultado esperado:** El punto se borra y no se vuelve a crear. El audio sigue y la aplicación no falla.

### QA-20: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-11
- **Pasos:** Escuchar P por partes, terminarlo y revisar la base de datos.
- **Resultado esperado:** Mientras se escucha hay una sola fila para P, con su posición. Al terminar no queda ninguna, ni fechas, conteos o tiempos.

### QA-21: Continuidad entre pistas

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-12
- **Datos de prueba:** Colas N1→N2 y M1→P, con punto en 40:00.
- **Pasos:** Dejar que la primera pista termine en cada cola.
- **Resultado esperado:** N2 empieza sin pausa, como antes de esta historia. P se oye en menos de 1 segundo.

### QA-22: Podcast que no permite saltar

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-13
- **Pasos:** Reproducir D más de 10 segundos, cambiar de cola y volver a él tocándolo y por avance automático.
- **Resultado esperado:** Empieza siempre en 0:00, sin errores, y no se guarda ningún punto.
