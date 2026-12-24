# Casos de Prueba — Historia #036: Reordenar las pistas de una playlist

**Historia:** [historia.md](./historia.md)

## Datos base

- Pistas de música reproducibles A, B, C y D, con esos títulos. N es una pista marcada "No reproducible" después de añadirla a su playlist.
- Playlists "Para correr", con A, B, C y D, en ese orden, y "Ánimo", con D y B.
- Sin sesión de reproducción, sin escaneo, sin búsqueda, y con el aleatorio y la repetición desactivados, salvo que el caso diga otra cosa.
- **Mover X:** abrir "Para correr", arrastrar X desde "≡" y soltarla en el lugar indicado.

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
| Escenario 8 | QA-08, QA-09 |
| Escenario 9 | QA-10 |
| Escenario 10 | QA-11 |
| Escenario 11 | QA-12 |
| Escenario 12 | QA-13 |
| RN-01 | QA-06, QA-14 |
| RN-02 | QA-01, QA-02 |
| RN-03 | QA-01, QA-15 |
| RN-04 | QA-01, QA-04 |
| RN-05 | QA-16 |
| RN-06 | QA-05 |
| RN-07 | QA-15 |
| RN-08 | QA-01 |
| RN-09 | QA-04, QA-14 |
| Interfaz: gesto, extremos y toques en la fila | QA-17 |
| Interfaz: salir o girar después de soltar | QA-18 |

## Casos

### QA-01: Mover una pista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-02, RN-03, RN-04, RN-08
- **Pasos:** Desde los datos base cada vez: mover D al principio; mover A al final; mover B justo después de C. En el último, mover B otra vez justo después de A.
- **Resultado esperado:** Queda D, A, B, C; B, C, D, A; y A, C, B, D. El último movimiento la devuelve a A, B, C, D. Cada cambio se ve en menos de 500 ms, sin aviso ni opción de deshacer.

### QA-02: Mover una pista "No reproducible"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02
- **Datos de prueba:** "Para correr" con A, N, C y D.
- **Pasos:** Mover N al final. Después, mover A justo después de N.
- **Resultado esperado:** Queda A, C, D, N y luego C, D, N, A. N conserva la etiqueta "No reproducible".

### QA-03: Mover en una playlist larga

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 3
- **Datos de prueba:** playlist con 100 pistas.
- **Pasos:** Arrastrar la primera, mantenerla en el borde inferior hasta el final y soltarla. Arrastrarla de vuelta hasta el principio. Después, mover una del centro a un lugar vecino.
- **Resultado esperado:** La lista se desplaza hasta cada extremo y la pista queda última, y luego primera. Al soltar, la lista no se desplaza.

### QA-04: Soltar sin cambiar de lugar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 4, RN-04, RN-09
- **Pasos:** Arrastrar B hasta el final y, sin soltarla, devolverla a su lugar y soltarla.
- **Resultado esperado:** Queda A, B, C, D, sin aviso. En la base de datos no cambia la fecha de modificación de la playlist.

### QA-05: Cuándo no aparece "≡"

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-06
- **Datos de prueba:** playlist "Una", solo con A.
- **Pasos:** Mirar "Para correr" sin búsqueda, con un texto que coincide con varias pistas y tras borrarlo. Mirar "Una", "Música", "Podcasts", un álbum y una búsqueda fuera de una playlist. Quitar pistas de "Para correr" hasta dejar una.
- **Resultado esperado:** "≡", "Subir" y "Bajar" solo están en "Para correr" sin búsqueda, también tras borrar el texto, y desaparecen cuando queda una sola pista.

### QA-06: Reordenar la playlist que suena

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01
- **Pasos:** Reproducir "Para correr" desde B. Mover B al final. Abrir "Cola". Volver a la playlist y tocar A. Repetir desde los datos base con el aleatorio y la repetición activos, hasta abrir "Cola".
- **Resultado esperado:** B sigue sonando sin cortes. La cola, la posición y los modos no cambian con el movimiento. Al tocar A, con el aleatorio desactivado, la cola es A, C, D, B.

### QA-07: Fallo al guardar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Pasos:** Provocar un fallo de escritura y mover D al principio. Quitar el fallo y repetir.
- **Resultado esperado:** La lista vuelve a A, B, C, D y aparece una vez "No se pudo cambiar el orden. Inténtalo de nuevo". La segunda vez queda D, A, B, C, sin aviso.

### QA-08: La playlist cambia durante el arrastre

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Datos de prueba:** en el quinto paso, "Para correr" tiene A, X, B, C y D, y Sonus no encontró X al reproducirla.
- **Pasos:** Desde los datos base cada vez, arrastrar D hacia el principio y:
  1. Sin soltarla, hacer que B salga de la biblioteca.
  2. Sin soltarla, hacer que salga D.
  3. Sin soltarla, hacer que salgan todas.
  4. Soltarla y hacer que salga B antes de que se guarde.
  5. Sin soltarla, hacer que un escaneo encuentre X de nuevo.
  6. Sin soltarla, escribir con otro dedo un texto en el buscador, y después borrarlo.
- **Resultado esperado:** El movimiento se cancela sin aviso y se ven: A, C, D; A, B, C; el mensaje de playlist vacía; A, C, D; A, X, B, C, D; y, al borrar el texto, A, B, C, D. Soltar el dedo después no cambia nada.

### QA-09: Cambios que no cancelan el arrastre

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 8
- **Pasos:** Arrastrar D hacia el principio y, sin soltarla: que cambie el título de B; que C pase a "No reproducible"; que empiece a sonar otra pista; que cambie "Ordenar". Soltar D al principio. Repetir desde los datos base, con un guardado lento, escribiendo en el buscador justo después de soltar D, y borrar el texto.
- **Resultado esperado:** El arrastre sigue, las filas muestran los datos nuevos y queda D, A, B, C. La segunda vez también.

### QA-10: El arrastre se interrumpe

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Pasos:** Arrastrar D hacia el principio y, sin soltarla, salir de la playlist. Repetir girando el dispositivo y pasando la aplicación a segundo plano. Volver a la playlist cada vez.
- **Resultado esperado:** Siempre se ve A, B, C, D, y se puede empezar otro arrastre.

### QA-11: Mover con el lector de pantalla

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Pasos:** Con el lector activo, elegir "Subir" en C y después "Bajar" en A. Mirar las acciones de la primera y de la última. Repetir "Subir" con un fallo de escritura.
- **Resultado esperado:** Queda A, C, B, D, con "Movida al lugar 2 de 4", y luego C, A, B, D, con "Movida al lugar 2 de 4". La primera no ofrece "Subir" ni la última "Bajar". "≡" no se anuncia. Con el fallo no se anuncia el movimiento, sino el aviso del fallo.

### QA-12: El orden se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Pasos:** Mover D al principio. Cerrar y abrir Sonus, escanear la biblioteca, renombrar la playlist y cambiar "Ordenar" a otro criterio, mirando la playlist después de cada paso.
- **Resultado esperado:** Siempre se ve D, A, B, C.

### QA-13: Añadir y quitar después de mover

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Pasos:** Mover D al principio. Quitar A. Añadir A otra vez. Mover A al principio.
- **Resultado esperado:** Queda D, A, B, C; D, B, C; D, B, C, A; y A, D, B, C.

### QA-14: Solo cambia el orden de esa playlist

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-01, RN-09
- **Pasos:** Mover D al principio de "Para correr". Mirar "Ánimo", la biblioteca, los puntos de escucha y los datos guardados de la playlist.
- **Resultado esperado:** "Ánimo" sigue con D y B, y no cambian la biblioteca ni los puntos de escucha. "Para correr" sigue con "4 pistas"; en la base de datos solo cambian las posiciones y la fecha de modificación. No hay registro del movimiento.

### QA-15: Pistas no encontradas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-03, RN-07
- **Datos de prueba:** "Para correr" con A, X, B y C. Sonus no encontró X al reproducirla, así que se ven A, B y C.
- **Pasos:** Desde esos datos cada vez: mover A al final; mover C justo después de A; mover C al principio; "Subir" en B; "Bajar" en A. Tras cada uno, hacer que un escaneo encuentre X de nuevo.
- **Resultado esperado:** Se ve B, C, A; A, C, B; C, A, B; B, A, C; y B, A, C, sin aviso de fallo. Al volver X, se ve X, B, C, A; A, X, C, B; C, A, X, B; B, A, X, C; y X, B, A, C.

### QA-16: Un movimiento a la vez

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Pasos:** Mientras se arrastra D, intentar con otro dedo arrastrar A, abrir "⋮" en B y tocar C. Con un guardado lento, soltar D al principio e intentar mover A antes de que termine; repetirlo cuando termine. Desde los datos base, con el lector de pantalla y un guardado lento, elegir "Subir" en D dos veces seguidas.
- **Resultado esperado:** Durante el arrastre y el guardado, los demás controles de las filas no responden. Queda D, A, B, C, y después A se puede mover. Con el lector, la segunda acción se ignora: queda A, B, D, C.

### QA-17: El gesto no cambia el resto de la fila

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (arrastre)
- **Pasos:** Deslizar desde el título de una pista. Tocar una pista. Abrir "⋮". Arrastrar B más allá del final de la lista y soltarla. Repetir más allá del principio.
- **Resultado esperado:** Deslizar desplaza la lista, tocar reproduce y "⋮" abre su menú. B queda última y luego primera.

### QA-18: Salir o girar después de soltar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Interfaz (salir o girar después de soltar)
- **Pasos:** Desde los datos base cada vez, con un guardado lento, mover D al principio y, antes de que termine: salir de la playlist; girar la pantalla; ir a otra pantalla, como el reproductor, y volver. Repetir los tres con un fallo de escritura.
- **Resultado esperado:** Queda D, A, B, C, guardado una sola vez. Con el fallo queda A, B, C, D y el aviso aparece una vez, en la lista donde esté el Oyente o al volver a la biblioteca.
