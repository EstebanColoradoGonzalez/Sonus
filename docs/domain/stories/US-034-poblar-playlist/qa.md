# Casos de Prueba — Historia #034: Poblar una playlist (agregar pistas)

**Historia:** [historia.md](./historia.md)

## Datos base

- Pistas de música reproducibles A, B, C y D, con esos títulos. A y B están en la carpeta fuente "Rock"; C y D, en "Pop". P es un podcast de "Pop". S es una pista de "Pop" sin tipo asignado. N es una pista de música de "Pop" marcada "No reproducible".
- Playlists "Para correr", con C, A y B, en ese orden, y "Ánimo", vacía.
- Sin sesión de reproducción, sin escaneo, y con el aleatorio y la repetición desactivados, salvo que el caso diga otra cosa.
- **Añadir X a L:** pulsar "⋮" en X, elegir "Añadir a playlist" y tocar L.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06, QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10, QA-24 |
| Escenario 10 | QA-11, QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| Escenario 13 | QA-10, QA-15 |
| Escenario 14 | QA-16, QA-17 |
| Escenario 15 | QA-18, QA-24 |
| Escenario 16 | QA-19 |
| Escenario 17 | QA-20 |
| RN-01 | QA-01, QA-08, QA-21 |
| RN-02, RN-03 | QA-01 |
| RN-04 | QA-02 |
| RN-05 | QA-22 |
| RN-06 | QA-03, QA-07, QA-08 |
| RN-07 | QA-09, QA-15 |
| RN-08 | QA-15 |
| RN-09 | QA-12, QA-21 |
| RN-10 | QA-23 |
| RN-11 | QA-09, QA-24 |
| RN-12 | QA-17 |
| Interfaz: giro y carga | QA-25, QA-26 |

## Casos

### QA-01: Añadir pistas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02, RN-03
- **Pasos:** Añadir D a "Para correr" desde "Música", P desde "Podcasts" y S desde los resultados de una búsqueda. Añadir A a "Ánimo" desde su álbum. Abrir las dos playlists.
- **Resultado esperado:** Cada vez aparece "Añadida a «{nombre}»", y el Oyente sigue en la misma lista, con la misma búsqueda. "Para correr" queda C, A, B, D, P, S. "Ánimo" queda con A.

### QA-02: La pista ya está

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-04
- **Pasos:** Añadir C a "Para correr", desde "Música" y desde dentro de la propia playlist. Añadir C a "Ánimo".
- **Resultado esperado:** Las dos primeras veces aparece "Ya está en «Para correr»" y la playlist sigue C, A, B. La tercera aparece "Añadida a «Ánimo»".

### QA-03: Crear una playlist al añadir

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-06
- **Pasos:** En D, elegir "Añadir a playlist", pulsar "Nueva playlist", probar un nombre vacío, escribir "  Viajes  " y pulsar "Crear". Repetir con B y el nombre "Viajes", confirmando con el teclado.
- **Resultado esperado:** Con el nombre vacío, "Crear" está desactivado. Cada vez se cierran los diálogos y aparece solo "Añadida a «Viajes»", sin "Playlist creada". Hay dos playlists "Viajes": una con D y otra con B.

### QA-04: Sin playlists

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Datos de prueba:** ninguna playlist.
- **Pasos:** Elegir "Añadir a playlist" en A, pulsar "Nueva playlist" y crear "Primera".
- **Resultado esperado:** El diálogo muestra "No hay playlists en tu biblioteca." y "Nueva playlist". Al final existe "Primera", con A.

### QA-05: Cancelar

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 5
- **Pasos:** Abrir "Añadir a playlist" en D y cerrarlo con "Cancelar", atrás y tocando fuera. Abrirlo, pulsar "Nueva playlist", escribir "Prueba" y cerrar ese diálogo de las tres formas. Pulsar "Nueva playlist" otra vez.
- **Resultado esperado:** El primer diálogo vuelve a la lista de pistas; el segundo, a "Añadir a playlist". No aparece ningún aviso ni cambia ninguna playlist, y al reabrir "Nueva playlist" el campo está vacío.

### QA-06: Falla al añadir

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6
- **Pasos:** Provocar un fallo al guardar y añadir D a "Para correr". Pulsar "Nueva playlist" y cancelar. Quitar el fallo y tocar "Para correr".
- **Resultado esperado:** El diálogo sigue abierto con "No se pudo añadir la pista. Inténtalo de nuevo", y la playlist conserva C, A, B. El mensaje desaparece al pulsar "Nueva playlist". Al final aparece "Añadida a «Para correr»". Sonus no se cierra.

### QA-07: Falla al crear con la pista

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-06
- **Pasos:** Provocar un fallo solo al guardar la pista en la playlist, no al crear la playlist. En D, elegir "Añadir a playlist", "Nueva playlist", escribir "Viajes" y pulsar "Crear". Quitar el fallo y pulsar "Crear".
- **Resultado esperado:** La primera vez el diálogo conserva "Viajes" y muestra "No se pudo crear la playlist. Inténtalo de nuevo", y no existe ninguna playlist "Viajes". Al final hay una sola, con D.

### QA-08: La pista desaparece con el diálogo abierto

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7, RN-01, RN-06
- **Pasos:** Abrir "Añadir a playlist" en D, eliminar D de la biblioteca y tocar "Ánimo". Repetir con B, creando "Viajes". Repetir con A, haciendo que quede como no encontrada al reproducirla, y tocar "Ánimo". Repetir con S, haciendo que quede "No reproducible".
- **Resultado esperado:** Las tres primeras veces se cierran los diálogos y aparece "Esta pista ya no está en tu biblioteca"; "Ánimo" sigue vacía y "Viajes" no existe. La cuarta aparece "Añadida a «Ánimo»", y S se ve en ella con "No reproducible".

### QA-09: Abrir una playlist

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-07, RN-11
- **Pasos:** Mirar la pestaña "Playlists" y tocar "Para correr". Cambiar "Ordenar" a "Título Z→A". Pulsar "‹ Volver". Abrirla otra vez y usar el botón atrás.
- **Resultado esperado:** La lista muestra "0 pistas" en "Ánimo" y "3 pistas" en "Para correr". Dentro se ven el nombre, "Reproducir en aleatorio" y C, A, B, también después de cambiar "Ordenar". No aparece "Nueva playlist". Las dos veces se vuelve a la lista de playlists.

### QA-10: Playlist vacía

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 9, Escenario 13
- **Pasos:** Abrir "Ánimo". Buscar "a" y pulsar "Limpiar".
- **Resultado esperado:** Aparece "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista.", sin "Reproducir en aleatorio" y sin que quede el indicador de carga. Con texto aparece "No se encontraron pistas.", también sin el botón, y al limpiar vuelve el mensaje anterior.

### QA-11: Reproducir desde una pista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Pasos:** Con un álbum sonando, tocar A en "Para correr" y abrir "Cola". Activar el aleatorio, volver a la playlist y tocar B.
- **Resultado esperado:** Se abre la reproducción completa y suena A. La cola es C, A, B, sin pistas del álbum, y después de A suena B. Con el aleatorio suena B, y C y A quedan después.

### QA-12: Reproducir con pistas no reproducibles y podcasts

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-09
- **Datos de prueba:** playlist con A, N y P, en ese orden. N se marcó después de añadirla. P tiene su punto de escucha en 10:00.
- **Pasos:** Tocar N. Tocar A y dejarla terminar. Tocar P.
- **Resultado esperado:** Tocar N no hace nada. Al terminar A se omite N y suena P. Las dos veces P empieza en su punto de escucha.

### QA-13: Reproducir en aleatorio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Datos de prueba:** "Para correr" con C, A, B y N.
- **Pasos:** Con el aleatorio desactivado, pulsar "Reproducir en aleatorio" y abrir "Cola". Desactivar el aleatorio. Repetir varias veces.
- **Resultado esperado:** Suena siempre una pista reproducible, nunca N, y la cola contiene las cuatro. El aleatorio queda activo. Al desactivarlo, la cola vuelve a C, A, B, N.

### QA-14: Ninguna reproducible

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Datos de prueba:** playlist solo con N.
- **Pasos:** Con un álbum sonando, abrir la playlist y pulsar "Reproducir en aleatorio".
- **Resultado esperado:** Aparece "No hay pistas reproducibles en este contexto." y el Oyente sigue en la playlist. El álbum sigue sonando, con la misma cola y el aleatorio desactivado.

### QA-15: Buscar dentro de la playlist

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 13, RN-07, RN-08
- **Datos de prueba:** C y B son del artista "Zeta"; D también, pero no está en la playlist.
- **Pasos:** En "Para correr", buscar "zeta" y tocar B. Volver, buscar "xyz" y pulsar "Reproducir en aleatorio". Volver y pulsar "Limpiar". Buscar "zeta" y pulsar "‹ Volver".
- **Resultado esperado:** Con "zeta" se ven C y B, en ese orden, y no D. Al tocar B, la cola es C, A, B. Con "xyz" aparece "No se encontraron pistas." y el botón reproduce la playlist completa. Al limpiar se ven C, A, B. Al salir con "zeta" escrito, la pestaña conserva el texto y muestra B, C y D, y no las playlists.

### QA-16: Un escaneo elimina una pista

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 14
- **Datos de prueba:** "Ánimo" con A.
- **Pasos:** Borrar el archivo de A fuera de Sonus y escanear con "Para correr" abierta. Mirar "Ánimo". Añadir D a "Para correr" y reproducirla.
- **Resultado esperado:** A desaparece de la vista sin salir de ella, y quedan C y B. "Ánimo" sigue en la lista con "0 pistas". Después la playlist y su cola son C, B, D.

### QA-17: La pista vuelve a la biblioteca

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 14, RN-12
- **Pasos:** Quitar la carpeta "Rock", mirar "Para correr", volver a agregar la carpeta y escanear.
- **Resultado esperado:** Al quitarla queda solo C. Al volver, A y B están en la biblioteca, pero no en la playlist.

### QA-18: Aviso al quitar una carpeta

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 15
- **Datos de prueba:** "Ánimo" con A; carpeta "Jazz", con pistas que no están en ninguna playlist.
- **Pasos:** Pulsar "Quitar" en "Rock", en "Pop" y en "Jazz", y cancelar cada vez.
- **Resultado esperado:** "Rock" añade "También saldrán de 2 playlists.", aunque "Para correr" tenga dos de sus pistas. "Pop" añade "También saldrán de 1 playlist.". "Jazz" no añade nada. Al cancelar, las playlists no cambian.

### QA-19: El contenido se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 16
- **Pasos:** Terminar el proceso de Sonus y abrirlo. Escanear. Renombrar "Para correr" como "Gimnasio". Editar el título de A como "Z". Abrir la playlist después de cada paso.
- **Resultado esperado:** Siempre se ven C, A y B en ese orden; al final, la segunda se llama "Z".

### QA-20: Actualizar Sonus

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 17
- **Datos de prueba:** versión anterior a esta historia, con carpetas, pistas, dos playlists, un podcast con punto de escucha y una sesión en pausa.
- **Pasos:** Instalar la versión nueva encima, abrir Sonus y añadir una pista a una playlist.
- **Resultado esperado:** Todo se conserva. Las playlists aparecen con "0 pistas", y la pista se añade.

### QA-21: Pistas "No reproducible"

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-01, RN-09
- **Pasos:** Buscar N en "Música". Añadir D a "Ánimo", hacer que D quede "No reproducible" y abrir "Ánimo".
- **Resultado esperado:** N no tiene "⋮". D sigue en "Ánimo", con "No reproducible" y sin "⋮".

### QA-22: Pulsaciones repetidas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-05
- **Pasos:** Con un guardado lento simulado, tocar "Ánimo" varias veces seguidas al añadir D, e intentar tocar otra playlist, cancelar y volver atrás. Repetir con "Crear" al crear "Viajes".
- **Resultado esperado:** Mientras se guarda, el diálogo no responde. Aparece un solo aviso cada vez, "Añadida a…" y no "Ya está en…". D está una vez en "Ánimo" y hay una sola "Viajes".

### QA-23: No afecta a lo que suena

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-10
- **Pasos:** Reproducir "Para correr", añadirle D y abrir "Cola". Volver a reproducir la playlist.
- **Resultado esperado:** El sonido no se corta y la cola sigue siendo C, A, B. Al reproducirla de nuevo, es C, A, B, D.

### QA-24: Cuántas pistas tiene

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-11, Escenario 9, Escenario 15
- **Pasos:** Mirar "Ánimo" vacía, después de añadirle A, y después de añadirle D y que D quede "No reproducible". Hacer que A quede como no encontrada al reproducirla. En otra playlist solo con A, abrirla y después pulsar "Quitar" en "Rock", sin confirmar.
- **Resultado esperado:** La pestaña y el diálogo "Añadir a playlist" muestran "0 pistas", "1 pista", "2 pistas" y "1 pista". La otra playlist se ve vacía, con "0 pistas", y el diálogo de "Rock" cuenta solo "Para correr", por B: "También saldrán de 1 playlist.".

### QA-25: Girar la pantalla

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** Interfaz, Estados
- **Pasos:** Girar con "Añadir a playlist" abierto, con su mensaje de error, con "Nueva playlist" abierto y "Viajes" escrito, durante un guardado lento simulado, y dentro de una playlist.
- **Resultado esperado:** Se conservan el diálogo, el mensaje, el nombre y la playlist abierta. El guardado termina, se aplica una vez y el aviso aparece una sola vez.

### QA-26: Playlist grande

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Interfaz, Estados
- **Datos de prueba:** playlist con 2.000 pistas; 200 playlists; una con un nombre de 100 letras.
- **Pasos:** Abrir la pestaña, la playlist grande y el diálogo "Añadir a playlist". Desplazar las listas.
- **Resultado esperado:** Cada una aparece en menos de 500 ms y se desplaza sin trabarse. El nombre largo termina en "…" sin tapar el número de pistas ni "⋮". En el diálogo, "Nueva playlist" y "Cancelar" se ven siempre.
