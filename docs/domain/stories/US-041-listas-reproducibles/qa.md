# Casos de Prueba — Historia #041: Reproducir desde las listas de la biblioteca, con las pestañas "Todo" y "Sin definir"

**Historia:** [historia.md](./historia.md)

## Datos base

| Pista | Título | Tipo | Género | Artista | Álbum, número |
|---|---|---|---|---|---|
| P1 | Alba | Música | Rock | Los Andes | Camino, 2 |
| P2 | Bruma | Sin definir | Rock | Los Andes | Camino, 1, con carátula |
| P3 | Charla | Podcast | Entrevista | Radio Local | Sin álbum. Punto de escucha en 10:00 |
| P4 | Duna | Sin definir | Ambiental | Nadia | Arena, 1 |
| P5 | Eco | Música | Rock | Los Andes | Camino, 3 |
| P6 | Faro | Música, no reproducible | Rock | Los Andes | Camino, 4 |

- P1 y P5 no tienen carátula.
- **Playlist "Viaje":** P4, P1.
- Orden "Título A→Z", aleatorio y repetición desactivados, y sin sesión, salvo que el caso diga otra cosa.
- Los tiempos se miden en un teléfono real.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03, QA-04 |
| Escenario 4 | QA-05 |
| Escenario 5 | QA-06, QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-11 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| Escenario 13 | QA-15 |
| RN-01 | QA-01, QA-16 |
| RN-02 | QA-01, QA-02, QA-03, QA-04, QA-17 |
| RN-03 | QA-18 |
| RN-04 | QA-03, QA-04, QA-19 |
| RN-05 | QA-17 |
| RN-06 | QA-06, QA-20 |
| RN-07 | QA-21 |
| RN-08 | QA-22 |
| RN-09 | QA-11, QA-13 |
| RN-10 | QA-23 |
| RN-11 | QA-10, QA-11 |
| RN-12 | QA-24 |
| Interfaz: textos vacíos | QA-15, QA-25 |
| Interfaz: lector de pantalla | QA-21 |

## Casos

### QA-01: Pestaña inicial

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02
- **Pasos:** a) En "Álbumes", quitar Sonus de las aplicaciones recientes y abrirlo. b) Con una instalación nueva, terminar la primera configuración.
- **Resultado esperado:** En los dos casos se ve "Todo" con P1 a P6, en ese orden; en b), todas sin definir. Las pestañas son "Todo", "Música", "Podcasts", "Sin definir", "Géneros", "Artistas", "Álbumes" y "Playlists".

### QA-02: Lista "Sin definir"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02
- **Pasos:** Abrir "Sin definir", "Música" y "Podcasts".
- **Resultado esperado:** "Sin definir": P2 y P4. "Música": P1, P5 y P6. "Podcasts": P3.

### QA-03: Dimensiones sin pistas sin definir

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02, RN-04
- **Pasos:** Abrir "Géneros", "Artistas" y "Álbumes". Entrar en Rock, Los Andes y "Camino".
- **Resultado esperado:** Géneros: Entrevista (1 pista) y Rock (3). Artistas: Los Andes (3) y Radio Local (1). Álbumes: "Camino" (3) y "Sin álbum" (1). No aparecen Ambiental, Nadia ni "Arena". Dentro de Rock, Los Andes tiene 3. "Camino" muestra P1, P5 y P6, y su fila la inicial "C", porque la única carátula es la de P2.

### QA-04: Buscar desde las dimensiones

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 3, RN-02, RN-04
- **Pasos:** Buscar "Bruma" en "Todo", en "Géneros", en "Artistas", en "Álbumes", en "Playlists", y dentro de Rock, de Los Andes y de "Camino". Tocar el resultado en "Playlists".
- **Resultado esperado:** Solo aparece en "Todo" y en "Playlists", donde tocarlo no hace nada. En los demás lugares: "No se encontraron pistas."

### QA-05: Definir una pista

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Pasos:** En "Sin definir", cambiar P4 a "Música" y guardar. Después, devolverla a "Sin definir" desde "Arena". Por último, cambiar P2 a "Podcast".
- **Resultado esperado:** Tras el primer cambio se vuelve a "Sin definir", que solo tiene P2. P4 está en "Música", y aparecen Ambiental, Nadia y "Arena". Tras el segundo, "Arena" muestra "No hay pistas en esta vista." y todo lo demás vuelve a estar como al principio. Tras el tercero, P2 está en "Podcasts" y en "Camino".

### QA-06: Reproducir desde cada pestaña

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-06
- **Pasos:** Tocar P5 en "Todo", P1 en "Música", P3 en "Podcasts" y P2 en "Sin definir". Abrir "Cola" cada vez.
- **Resultado esperado:** Suena la pista tocada en menos de 1 segundo y se abre la pantalla de reproducción completa. Las colas son P1 a P6 con P5 como actual; P1, P5 y P6; P3; P2 y P4.

### QA-07: La cola sigue el orden elegido

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Datos de prueba:** Una pista más, de música, sin título ni número, y otras dos con el mismo título.
- **Pasos:** Con cada opción de "Ordenar", tocar una pista en "Todo" y abrir "Cola".
- **Resultado esperado:** La cola tiene el mismo orden que la lista en las seis opciones, también con los empates y la pista sin datos.

### QA-08: Continuar hasta el final

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6
- **Pasos:** En "Música", tocar P1 y dejar que la cola termine.
- **Resultado esperado:** Suena P1 y después P5. P6 se omite y la cola queda terminada: no suena nada más.

### QA-09: Reproducir desde una búsqueda

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Pasos:** En "Todo", buscar "Duna" y tocar P4.
- **Resultado esperado:** Suena P4. La cola tiene P1 a P6, y P5 es la siguiente.

### QA-10: Con el aleatorio activo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 8, RN-11
- **Pasos:** Con el aleatorio activo, tocar P4 en "Todo". Después, desactivar el aleatorio.
- **Resultado esperado:** Suena P4, primera de la cola, y las otras cinco van después. El aleatorio sigue activo. Al desactivarlo, la cola vuelve a P1 a P6 con P4 como actual.

### QA-11: Contenido nuevo desactiva la repetición

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-09, RN-11
- **Datos de prueba:** Cada paso, con "toda la cola" y con "una pista".
- **Pasos:** Con una sesión activa, reproducir: a) una pista de "Todo"; b) una de "Camino"; c) otra del mismo álbum; d) una de "Viaje"; e) "Camino" con "Reproducir en aleatorio".
- **Resultado esperado:** Siempre queda "Repetición" desactivada en la pantalla completa y en la notificación. El aleatorio solo cambia en e), donde se activa.

### QA-12: Elegir la repetición

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Pasos:** En "Música", tocar P5, elegir "toda la cola" y dejar que termine. Después, tocar P1 en "Música".
- **Resultado esperado:** Tras P5 suena P1, sin que cambie el modo. Al tocar P1, la repetición queda desactivada.

### QA-13: La misma sesión conserva la repetición

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-09
- **Pasos:** Con "toda la cola" elegida: a) pausar y reanudar; b) detener y reproducir; c) "Siguiente" y "Anterior"; d) añadir, mover y quitar una pista de la cola; e) cerrar Sonus a la fuerza, abrirlo y reproducir.
- **Resultado esperado:** El modo sigue en "toda la cola" después de cada paso.

### QA-14: Contenido sin pistas reproducibles

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Datos de prueba:** Un álbum de música y una playlist, cada uno con una sola pista, no reproducible.
- **Pasos:** Con "Viaje" sonando y "una pista" elegida, pulsar "Reproducir en aleatorio" en ese álbum y en esa playlist.
- **Resultado esperado:** En los dos: "No hay pistas reproducibles en este contexto." Sigue sonando lo mismo, con la misma cola y el mismo modo.

### QA-15: Nada definido

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 13
- **Datos de prueba:** Biblioteca recién escaneada, con todas las pistas sin definir.
- **Pasos:** Abrir cada pestaña.
- **Resultado esperado:** "Todo" y "Sin definir" muestran todas las pistas. "Géneros", "Artistas" y "Álbumes" muestran "Aún no has definido ninguna pista. En «Sin definir», abre el menú «⋮» de una pista, elige «Editar información» y cambia su tipo." "Música" y "Podcasts" muestran "No hay pistas en esta vista."

### QA-16: Volver a la biblioteca

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** RN-01
- **Pasos:** En "Podcasts": a) abrir la pantalla completa y volver; b) abrir "Configuración" y volver; c) girar el teléfono; d) pasar a otra aplicación y volver.
- **Resultado esperado:** Siempre se sigue en "Podcasts".

### QA-17: Playlists con pistas sin definir

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-02, RN-05
- **Pasos:** Abrir "Playlists" y "Viaje". Tocar P4.
- **Resultado esperado:** "Viaje" cuenta 2 pistas y muestra P4 y P1. Suena P4 y después P1.

### QA-18: Pista nueva

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-03
- **Pasos:** Copiar en la carpeta un archivo con género "Podcast" y escanear.
- **Resultado esperado:** Aparece en "Todo" y en "Sin definir", y en ninguna otra pestaña.

### QA-19: Reproducir un álbum con pistas sin definir

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Pasos:** a) Tocar P1 en "Camino". b) Pulsar "Reproducir en aleatorio".
- **Resultado esperado:** Las dos colas tienen P1, P5 y P6. P2 no está.

### QA-20: La cola no cambia después

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Pasos:** Tocar P2 en "Sin definir". Mientras suena, cambiar el orden a "Título Z→A", buscar "Duna" y definir P4 como música.
- **Resultado esperado:** La cola sigue siendo P2 y P4, en ese orden, y P4 suena al terminar P2.

### QA-21: Pista no reproducible

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-07, Interfaz
- **Pasos:** Tocar P6 en "Todo". Recorrer P5 y P6 con el lector de pantalla.
- **Resultado esperado:** No suena nada ni cambia la pantalla. El lector anuncia P5 como pulsable, y P6 no. El menú "⋮" responde en las dos.

### QA-22: Punto de inicio

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-08
- **Pasos:** a) Tocar P3 en "Podcasts". b) Con el punto otra vez en 10:00, tocar P2 en "Todo" y dejar que termine. c) Escuchar P4 hasta la mitad, reproducir P1 y volver a tocar P4.
- **Resultado esperado:** a) P3 empieza en 10:00. b) Tras P2 suena P3, desde 10:00. c) P4 empieza en 0:00.

### QA-23: Cierre justo después de reproducir

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-10
- **Pasos:** Con "toda la cola" elegida, tocar P1 en "Música", cerrar Sonus a la fuerza en cuanto suene y abrirlo.
- **Resultado esperado:** Se recupera la cola de "Música" con la repetición desactivada.

### QA-24: Biblioteca de 5000 pistas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-12
- **Pasos:** Abrir "Todo", desplazarse, tocar una pista del final y abrir "Cola". Después, cerrar Sonus a la fuerza y abrirlo.
- **Resultado esperado:** La lista y "Cola" aparecen en menos de 500 ms, la pista suena en menos de 1 segundo y la sesión se recupera en menos de 2 segundos.

### QA-25: Pestañas vacías

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz
- **Pasos:** a) Abrir "Sin definir" con todas las pistas definidas. b) Abrir cada pestaña con la biblioteca vacía.
- **Resultado esperado:** a) "No tienes pistas sin definir." b) "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar.", salvo en "Playlists", que muestra las playlists o su mensaje actual.
