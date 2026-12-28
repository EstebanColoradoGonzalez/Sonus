# Casos de Prueba — Historia #045: Escuchar seguido todo un género o un artista

**Historia:** [historia.md](./historia.md)

## Datos base

| Pista | Título | Tipo | Género | Artista | Álbum, número |
|---|---|---|---|---|---|
| P1 | Alba | Música | Rock | Los Andes | Camino, 2 |
| P2 | Bruma | Música | Rock | Nadia | Arena, 1 |
| P3 | Charla | Podcast | Rock | Radio Local | Sin álbum ni número. Punto de escucha en 10:00 |
| P4 | Duna | Sin definir | Rock | Los Andes | Camino, 1 |
| P5 | Eco | Música | Balada | Los Andes | Retorno, 1 |
| P6 | Faro | Música, no reproducible | Rock | Los Andes | Camino, 3 |
| P7 | Gira | Música | Sin género | Sin artista | Sin álbum ni número |

- Tras una instalación limpia todas están "Sin definir": el tipo se asigna en "Editar información". P6 se define primero y después se daña su archivo y se escanea.
- P2 se copia y se escanea después que las demás, que entran en un solo escaneo.
- Orden "Título A→Z", aleatorio y repetición desactivados, y sin sesión, salvo que el caso diga otra cosa.
- Los tiempos se miden en un teléfono real.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07 |
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11 |
| RN-01 | QA-01, QA-02 |
| RN-02 | QA-12 |
| RN-03 | QA-08, QA-13 |
| RN-04 | QA-04, QA-14 |
| RN-05 | QA-15 |
| RN-06 | QA-06, QA-07, QA-16 |
| RN-07 | QA-17 |
| RN-08 | QA-18 |
| RN-09 | QA-19 |
| RN-10 | QA-20 |
| Interfaz: estados vacíos | QA-11, QA-18 |
| Interfaz: lector de pantalla | QA-15 |

## Casos

### QA-01: Abrir un género

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01
- **Pasos:** Abrir "Géneros" y tocar "Rock".
- **Resultado esperado:** "Rock" indica 4 pistas. Al tocarlo se ven P1, P2, P3 y P6, en ese orden, sin pasar por artistas ni álbumes. P4 no aparece.

### QA-02: Abrir un artista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Datos de prueba:** Además, P8, "Hielo", música, de Los Andes, sin álbum.
- **Pasos:** Abrir "Artistas" y tocar "Los Andes".
- **Resultado esperado:** "Los Andes" indica 4 pistas. Al tocarlo se ven P1, P5, P6 y P8, en ese orden, sin pasar por álbumes. P4 no aparece.

### QA-03: Volver en un paso

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 3
- **Pasos:** Desde "Rock" y desde "Los Andes", volver con "Volver" y con el botón atrás.
- **Resultado esperado:** Siempre se vuelve en un paso a la lista de géneros o de artistas.

### QA-04: Reproducir desde un género y un artista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-04
- **Pasos:** Tocar P2 en "Rock" y abrir "Cola". Después, tocar P5 en "Los Andes" y abrir "Cola".
- **Resultado esperado:** Cada pista suena en menos de 1 segundo y se abre la pantalla de reproducción completa. Las colas son P1, P2, P3 y P6, con P2 como actual; y P1, P5 y P6, con P5 como actual.

### QA-05: Continuar hasta el final

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Pasos:** En "Rock", tocar P1 y dejar que la cola termine.
- **Resultado esperado:** Suenan P1, P2 y P3. P6 se omite y la cola queda terminada.

### QA-06: Reproducir en aleatorio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-06
- **Pasos:** Pulsar "Reproducir en aleatorio" en "Rock" y en "Los Andes". Después de cada uno, abrir "Cola" y desactivar el aleatorio.
- **Resultado esperado:** Se abre la pantalla de reproducción completa y suena una pista disponible, que va primera en la cola. Nunca es P6. El aleatorio queda activo. Al desactivarlo, la cola es P1, P2, P3 y P6 en el primero, y P1, P5 y P6 en el segundo.

### QA-07: Tocar una pista con el aleatorio activo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 7, RN-06
- **Pasos:** Con el aleatorio activo, tocar P3 en "Rock".
- **Resultado esperado:** Suena P3, primera de la cola, y P1, P2 y P6 van después. El aleatorio sigue activo.

### QA-08: Cambiar el orden

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-03
- **Pasos:** En "Rock", elegir cada opción de "Ordenar", tocar P1 y abrir "Cola".
- **Resultado esperado:** La lista y la cola coinciden siempre:
  - "Título A→Z": P1, P2, P3, P6
  - "Título Z→A": P6, P3, P2, P1
  - "Álbum A→Z": P2, P1, P6, P3
  - "Artista A→Z": P1, P6, P2, P3
  - "Más recientes primero": P2, P1, P3, P6
  - "Número de pista": P2, P1, P6, P3

### QA-09: Reproducir desde una búsqueda

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Pasos:** En "Rock", buscar "Nadia" y tocar P2. Después, en "Los Andes", buscar "Retorno" y tocar P5.
- **Resultado esperado:** Cada búsqueda muestra solo la pista tocada, que suena. Las colas son P1, P2, P3 y P6; y P1, P5 y P6.

### QA-10: Sin pistas disponibles

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:** Un género y un artista cuya única pista es de música y no reproducible.
- **Pasos:** Con "Los Andes" sonando y la repetición en "toda la cola", pulsar "Reproducir en aleatorio" en ese género y en ese artista.
- **Resultado esperado:** En los dos: "No hay pistas reproducibles en este contexto." Sigue sonando lo mismo, con la misma cola, la misma repetición y el aleatorio desactivado.

### QA-11: La lista cambia mientras se ve

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 11, Interfaz
- **Pasos:** a) En "Rock", cambiar el género de P2 a "Balada". b) En "Los Andes", cambiar el artista de P1 a "Nadia". c) En "Sin género", cambiar el género de P7 a "Balada".
- **Resultado esperado:** a) Se vuelve a "Rock", sin P2, que ahora está en "Balada". b) Se vuelve a "Los Andes", sin P1, que ahora está en "Nadia". c) Se ve "No hay pistas en esta vista." y, al volver, "Sin género" ya no aparece en "Géneros".

### QA-12: Sin género y sin artista

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Pasos:** Abrir "Sin género" y tocar P7. Repetir con "Sin artista".
- **Resultado esperado:** Los dos van al final de su lista, muestran P7 y la reproducen, con una cola de una sola pista.

### QA-13: Empates y alcance del orden

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Datos de prueba:** Además, en "Rock", dos pistas de música con el título "Alba" y otra sin título ni número.
- **Pasos:** Con cada opción de "Ordenar", comparar la lista de "Rock" con la cola y con el orden de esas mismas pistas en "Todo". Dejar "Título Z→A" y abrir "Los Andes", "Todo" y el álbum "Camino".
- **Resultado esperado:** Los tres órdenes coinciden en las seis opciones. La pista sin título va al final en "Título A→Z" y al principio en "Título Z→A"; en "Número de pista", las que no tienen número van al final. "Los Andes" y "Todo" siguen en "Título Z→A". "Camino" va por número de pista.

### QA-14: La cola queda fija

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-04
- **Pasos:** Tocar P1 en "Rock". Cambiar el orden a "Título Z→A", buscar "Nadia" y cambiar el género de P2 a "Balada".
- **Resultado esperado:** Después de cada paso, la cola sigue siendo P1, P2, P3 y P6, y P1 no se interrumpe.

### QA-15: Pista no reproducible

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-05, Interfaz
- **Pasos:** Tocar P6 en "Rock" y en "Los Andes". Recorrer "Rock" con el lector de pantalla.
- **Resultado esperado:** P6 dice "No reproducible" y no responde. El lector anuncia como pulsables P1, P2 y P3, y P6 no.

### QA-16: La repetición se desactiva

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-06
- **Pasos:** Con la repetición en "toda la cola", tocar una pista de "Rock". Volver a activarla y tocar una de "Los Andes". Activarla otra vez y pulsar "Reproducir en aleatorio" en "Rock".
- **Resultado esperado:** La repetición queda desactivada las tres veces. El aleatorio solo cambia en la última, donde se activa.

### QA-17: Podcast dentro de un género

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** a) Tocar P3 en "Rock". b) Con P3 otra vez en 10:00, tocar P2 y dejar que termine.
- **Resultado esperado:** En los dos casos, P3 empieza en 10:00.

### QA-18: Aleatorio con una búsqueda activa

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08, Interfaz
- **Pasos:** En "Rock", buscar "zzz" y pulsar "Reproducir en aleatorio". Repetir en "Los Andes".
- **Resultado esperado:** Se ve "No se encontraron pistas." y el botón sigue visible. La cola contiene todas las pistas del género o del artista: 4 y 3.

### QA-19: Tiempos con 5000 pistas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-09
- **Datos de prueba:** Un género y un artista con 5000 pistas de música.
- **Pasos:** Abrir cada uno y tocar una pista del final.
- **Resultado esperado:** La lista se muestra en menos de 500 ms y la pista suena en menos de 1 segundo.

### QA-20: Volver con una búsqueda escrita

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-10
- **Pasos:** En "Rock", buscar "Los Andes" y pulsar "Volver". Después, pulsar "Limpiar".
- **Resultado esperado:** Al volver, la búsqueda sigue escrita y se ven P1, P5 y P6, que no responden al toque. Al limpiarla aparece la lista de géneros.
