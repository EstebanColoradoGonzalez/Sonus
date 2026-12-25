# Casos de Prueba — Historia #038: Eliminar físicamente un archivo con confirmación explícita

**Historia:** [historia.md](./historia.md)

## Datos base

- Pistas de música reproducibles A, B, C y D, con esos títulos y los archivos `a.mp3`, `b.mp3`, `c.mp3` y `d.mp3`, en una carpeta fuente con permiso de escritura.
- A es la única de su artista, de su álbum y de su género. B, C y D comparten los suyos.
- Playlists "Ánimo", con D, A y B; "Viajes", solo con A; y "Calma", con C.
- Sin sesión de reproducción, sin escaneo, sin búsqueda, y con el aleatorio y la repetición desactivados, salvo que el caso diga otra cosa.
- **Eliminar X:** pulsar "⋮" en X, elegir "Eliminar del dispositivo" y pulsar "Eliminar" en el diálogo.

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
| Escenario 9 | QA-10 |
| Escenario 10 | QA-11, QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| RN-01 | QA-02, QA-15 |
| RN-02 | QA-09 |
| RN-03 | QA-01, QA-04 |
| RN-04 | QA-16 |
| RN-05 | QA-11 |
| RN-06 | QA-12 |
| RN-07 | QA-11 |
| RN-08 | QA-17 |
| RN-09 | QA-05, QA-06, QA-07, QA-22 |
| RN-10 | QA-18 |
| RN-11 | QA-01 |
| RN-12 | QA-19 |
| RN-13 | QA-02 |
| RN-14 | QA-14 |
| Interfaz: vista vacía, desplazamiento y búsqueda | QA-20 |
| Interfaz: giro de la pantalla | QA-21 |

## Casos

### QA-01: Eliminar un archivo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-03, RN-11
- **Pasos:** Eliminar B desde su álbum. Mirar la carpeta con un explorador de archivos.
- **Resultado esperado:** El diálogo se cierra, B desaparece y aparece "Archivo eliminado", sin opción de deshacer. En la carpeta falta `b.mp3`; los demás archivos siguen iguales.

### QA-02: Texto de la confirmación

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01, RN-13, Interfaz (diálogo)
- **Datos de prueba:** además, E, sin título, en ninguna playlist, con el archivo `pista_sin_etiquetas.mp3`; F, con título y nombre de archivo de 100 caracteres; y G, cuyo nombre de archivo no se puede leer (simulado).
- **Pasos:** En A, C, E, F y G, elegir "Eliminar del dispositivo", leer el diálogo en vertical y en horizontal, y cancelar.
- **Resultado esperado:** El diálogo se abre en menos de 500 ms y no se borra nada. Los textos de F se leen completos y los botones siguen a la vista. G no muestra nombre de archivo y "Eliminar" está disponible. En los demás:
  - A: "Eliminar «A»", `a.mp3`, "El archivo se borrará de tu dispositivo y saldrá de 2 playlists. Esta acción no se puede deshacer."
  - C: "Eliminar «C»", `c.mp3`, "El archivo se borrará de tu dispositivo y saldrá de 1 playlist. Esta acción no se puede deshacer."
  - E: "Eliminar «Sin título»", `pista_sin_etiquetas.mp3`, "El archivo se borrará de tu dispositivo. Esta acción no se puede deshacer."

### QA-03: Cancelar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Abrir el diálogo de A y pulsar "Cancelar". Repetir volviendo atrás y tocando fuera.
- **Resultado esperado:** Las tres veces el diálogo se cierra sin aviso. `a.mp3`, la biblioteca y las playlists siguen iguales.

### QA-04: Sale de playlists, artista, álbum y género

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-03
- **Datos de prueba:** A es un podcast con punto de escucha.
- **Pasos:** Eliminar A. Revisar las playlists, los artistas, los álbumes, los géneros y los datos guardados.
- **Resultado esperado:** "Ánimo" queda con D y B, en ese orden. "Viajes" sigue en la lista con "0 pistas", y "Calma" no cambia. Desaparecen el artista, el álbum y el género de A; los de B, C y D siguen. No queda el punto de escucha de A.

### QA-05: Está en la cola, pero no es la actual

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-09
- **Datos de prueba:** cola A, B, A, C, D, con B sonando. Repetir con el aleatorio activo y con la repetición en "Toda la cola".
- **Pasos:** Eliminar A. Abrir "Cola" y dejar que termine B. Después, desactivar el aleatorio.
- **Resultado esperado:** B sigue sonando sin cortes, en la misma posición. La cola tiene B, C y D, en el orden relativo que tenían. Al terminar B suena la que la seguía sin contar A. Los modos no cambian, y al desactivar el aleatorio el orden es B, C, D. Solo aparece "Archivo eliminado".

### QA-06: Es la pista actual

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-09
- **Datos de prueba:** cola A, B, C, D con B como actual en 1:00: a) sonando; b) en pausa; c) detenida; d) interrumpida por una llamada. Además, e) cola B, C, con la cola terminada en B después de encolar C.
- **Pasos:** En cada caso, eliminar B. En d), terminar después la llamada.
- **Resultado esperado:** La cola queda A, C, D (en e, solo C) y la actual es C desde 0:00: a) suena en menos de 1 segundo desde que B sale de la cola; b) en pausa; c) detenida; d) no suena hasta que termina la llamada; e) detenida. Solo aparece "Archivo eliminado".

### QA-07: Es la actual, en los bordes de la cola

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-09
- **Datos de prueba:** en todos suena la actual:

| Caso | Cola | Actual | Repetición |
|---|---|---|---|
| a | B, B, C | primera B | Desactivada |
| b | B, C | B | "Una pista" |
| c | A, B | B | "Toda la cola" |
| d | A, B, C | C | Desactivada |

- **Pasos:** En cada caso, eliminar la pista actual.
- **Resultado esperado:** a) suena C, sin intentar la otra copia de B; b) suena C, que pasa a repetirse; c) suena A; d) no suena nada y la cola queda terminada en B.

### QA-08: Es la única de la cola

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Datos de prueba:** cola A, A: a) sonando; b) en pausa; c) detenida, con la repetición en "Toda la cola".
- **Pasos:** En cada caso, eliminar A y abrir el reproductor.
- **Resultado esperado:** No suena nada, desaparecen el mini-reproductor y los controles del sistema, y el reproductor muestra "Inactivo".

### QA-09: Dónde aparece la opción

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-02
- **Datos de prueba:** además, N, "No reproducible", en "Calma".
- **Pasos:** Abrir el menú de A en su álbum, en una búsqueda y en "Ánimo"; y el de N en su álbum, en una búsqueda y en "Calma". Eliminar N.
- **Resultado esperado:** "Eliminar del dispositivo" es siempre la última opción; en una playlist va después de "Quitar de la playlist". Fuera de la playlist es la única de N. Al eliminar N, se borra su archivo, sale de "Calma" y aparece "Archivo eliminado".

### QA-10: El archivo ya no existía

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:** `a.mp3` se borra con otra aplicación, sin volver a escanear, con la cola: a) A, B y B sonando; b) A, B y A en pausa; c) solo A, en pausa; d) A, B y B sonando, y con el diálogo de A ya abierto el reproductor marca A como ausente (simulado).
- **Pasos:** En cada caso, eliminar A.
- **Resultado esperado:** El diálogo se cierra y aparece "Esta pista ya no está en tu biblioteca". A sale de la biblioteca, de "Ánimo", de "Viajes" y de la cola: a) y d) B sigue sonando; b) B queda en pausa en 0:00; c) la sesión se cierra.

### QA-11: No se puede borrar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-05, RN-07
- **Datos de prueba:** A suena, con la cola A, B: a) carpeta sin permiso de escritura (simulado, para poder devolverlo); b) escaneo en curso y, aparte, guardado de una edición en curso (simulados); c) el almacenamiento rechaza el borrado (simulado); d) la carpeta no responde, como con la tarjeta de memoria retirada (simulado).
- **Pasos:** En cada caso, eliminar A. Después, quitar la causa y volver a pulsar "Eliminar".
- **Resultado esperado:** El diálogo sigue abierto y A sigue sonando. El archivo, la biblioteca, las playlists y la cola no cambian. Al reintentar, el mensaje desaparece y A se elimina. Los mensajes son:
  - a) "Sonus no tiene permiso para eliminar este archivo. Quita su carpeta fuente y vuelve a agregarla"
  - b) "Espera a que termine el escaneo o el guardado para eliminar"
  - c) y d) "No se pudo eliminar el archivo. Inténtalo de nuevo"

### QA-12: Varios problemas a la vez

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 10, RN-06
- **Datos de prueba:** a) pista fuera de la biblioteca y escaneo en curso; b) escaneo en curso y sin permiso; c) sin permiso y archivo ausente.
- **Pasos:** En cada caso, confirmar la eliminación.
- **Resultado esperado:** Un solo mensaje: a) aviso "Esta pista ya no está en tu biblioteca"; b) el de escaneo; c) el de permiso, y la pista sigue en la biblioteca.

### QA-13: Falla la biblioteca después de borrar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Datos de prueba:** el guardado en la base de datos falla una vez (simulado). Cola A, B con A sonando.
- **Pasos:** Eliminar A y volver a pulsar "Eliminar". Repetir con C, pero cancelar y escanear.
- **Resultado esperado:** Las dos veces aparece "El archivo se borró, pero no se pudo actualizar la biblioteca. Inténtalo de nuevo", y la pista conserva sus lugares en las playlists. Tras el fallo, A sigue sonando y en la cola. Al reintentar, suena B y A sale con el aviso "Esta pista ya no está en tu biblioteca". C sale con el escaneo.

### QA-14: El cambio se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-14
- **Datos de prueba:** cola A, B, C con B en pausa.
- **Pasos:** Eliminar A. Cerrar Sonus de forma forzada, abrirlo y escanear. Revisar los datos guardados.
- **Resultado esperado:** A no aparece en la biblioteca, las playlists ni la cola, y la sesión se restaura en B. No hay ningún registro de la eliminación.

### QA-15: Orden sin confirmación

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-01
- **Pasos:** Enviar la orden de eliminar A sin la confirmación.
- **Resultado esperado:** Se rechaza con `ERR_CONFIRMATION_REQUIRED`. `a.mp3` y la biblioteca no cambian.

### QA-16: Pulsaciones repetidas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Datos de prueba:** el borrado tarda 2 segundos (simulado).
- **Pasos:** Pulsar "Eliminar" tres veces seguidas. Mientras tanto, pulsar "Cancelar", volver atrás y tocar fuera.
- **Resultado esperado:** El botón dice "Eliminando…" y el diálogo no se cierra hasta terminar. Se elimina una sola pista, con un solo aviso.

### QA-17: La pista sale de la biblioteca con el diálogo abierto

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** con el diálogo de A abierto, A se quita del catálogo, pero `a.mp3` sigue en el dispositivo (simulado).
- **Pasos:** Pulsar "Eliminar".
- **Resultado esperado:** El diálogo se cierra, aparece "Esta pista ya no está en tu biblioteca" y `a.mp3` no se borra.

### QA-18: Sesión guardada sin abrir

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-10
- **Datos de prueba:** sesión guardada con la cola A, B, C y B como actual en 1:00, sin cargar en el reproductor (simulado: la orden se envía antes de restaurarla).
- **Pasos:** Eliminar B y abrir Sonus de nuevo.
- **Resultado esperado:** La sesión se restaura en C, en pausa y en 0:00, con la cola A, C.

### QA-19: Sonus se cierra a mitad

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-12
- **Datos de prueba:** el proceso termina después de borrar `a.mp3` y antes de actualizar la biblioteca (simulado).
- **Pasos:** Abrir Sonus, reproducir "Ánimo" hasta pasar por A, y escanear.
- **Resultado esperado:** Sonus abre sin errores. A se omite con el aviso «Se omitió "A": no se encontró el archivo». Tras el escaneo, A no está en la biblioteca ni en las playlists.

### QA-20: Vista vacía, desplazamiento y búsqueda

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (vista vacía, desplazamiento y búsqueda)
- **Datos de prueba:** además, un álbum con 50 pistas cuyo título empieza por "Pista".
- **Pasos:** a) Eliminar A desde "Viajes". b) En el álbum de 50, bajar hasta la 30 y eliminarla. c) Buscar "Pista 4" y eliminar un resultado. d) Buscar una pista con un único resultado y eliminarla. e) Eliminar la única pista de una biblioteca.
- **Resultado esperado:** a) "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista."; b) la lista no vuelve al principio; c) se conservan el texto y los demás resultados; d) "No se encontraron pistas."; e) "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar."

### QA-21: Giro de la pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (giro de la pantalla)
- **Pasos:** Girar la pantalla: a) con el diálogo abierto; b) con un mensaje de error; c) mientras se elimina.
- **Resultado esperado:** a) y b) se conservan el diálogo y el mensaje; c) la pista se elimina una sola vez, con un solo aviso.

### QA-22: Podcasts y toques pendientes

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-09
- **Datos de prueba:** a) cola P, Q, dos podcasts, con P sonando en 5:00 y Q con punto de escucha en 2:00; b) cola A, B, C, D con A sonando.
- **Pasos:** a) Eliminar P y revisar los datos guardados. b) Con el diálogo de B abierto, pulsar "Siguiente" dos veces seguidas en la notificación y confirmar de inmediato.
- **Resultado esperado:** a) suena Q desde 2:00 y no queda ningún punto de escucha de P; b) B sale de la cola, y los toques aún pendientes se cuentan sobre la cola reducida: si lo estaban los dos, suena D.
