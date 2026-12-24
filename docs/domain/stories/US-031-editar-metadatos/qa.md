# Casos de Prueba — Historia #031: Editar los metadatos ID3 de una pista

**Historia:** [historia.md](./historia.md)

## Datos base

- **P1:** MP3 "Mi Primer Dia Sin Ti", de Enanitos Verdes, álbum "Big Bang", género "Rock", pista 2/12, año 1994, con carátula y artista del álbum. Es la única pista de su artista, álbum y género.
- **P2:** MP3 "Eterna Soledad", de otro artista, álbum y género.
- **E:** MP3 de 60:00, tipo "Podcast", con punto de escucha en 20:00.
- **M:** MP3 de tipo "Música".
- **W:** WAV que Sonus puede reproducir.
- Todas están disponibles y con tipo "Sin definir", salvo E y M. No hay sesión ni escaneo, salvo que el caso diga otra cosa.
- **Leer el archivo:** ver sus etiquetas con una herramienta externa.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-02 |
| Escenario 2 | QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05 |
| Escenario 5 | QA-06 |
| Escenario 6 | QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10 |
| Escenario 10 | QA-11 |
| Escenario 11 | QA-12 |
| Escenario 12 | QA-13 |
| Escenario 13 | QA-14 |
| Escenario 14 | QA-15 |
| RN-01 | QA-16 |
| RN-02 | QA-01, QA-05, QA-24 |
| RN-03 | QA-04, QA-17 |
| RN-04 | QA-07 |
| RN-05 | QA-07, QA-17, QA-25 |
| RN-06 | QA-11, QA-14 |
| RN-07 | QA-18 |
| RN-08 | QA-19 |
| RN-09 | QA-20 |
| RN-10 | QA-21 |
| RN-11 | QA-05, QA-15 |
| RN-12 | QA-12, QA-22 |
| RN-13 | QA-23 |
| RN-14 | QA-02, QA-10 |

## Casos

### QA-01: Corregir una etiqueta

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-02
- **Pasos:** Editar P1, cambiar el título a "Mi Primer Día Sin Ti", guardar y leer el archivo.
- **Resultado esperado:** El formulario se abre en menos de 500 ms. Al guardar se cierra y aparece "Cambios guardados". La biblioteca y el archivo tienen el título nuevo. El audio, la carátula, el artista del álbum, "2/12" y las demás etiquetas no cambian.

### QA-02: Todas las etiquetas en cada formato

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-14
- **Datos de prueba:** Un archivo MP3, uno M4A, uno M4B, uno FLAC y uno OGG con Vorbis, un MP3 sin ninguna etiqueta y un FLAC con la extensión .mp3. Valores con tildes, "ñ" y un carácter japonés.
- **Pasos:** En cada uno, cambiar las seis etiquetas, guardar, leer el archivo y reproducirlo.
- **Resultado esperado:** La biblioteca y el archivo tienen los seis valores exactos, y el archivo suena completo.

### QA-03: Reorganización de la biblioteca

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 2
- **Pasos:** En P1, cambiar el artista y el género por los de P2, y el álbum por uno que no existe. Guardar y ver "Artistas", "Álbumes" y "Géneros".
- **Resultado esperado:** P1 está con el artista y el género de P2, sin duplicarlos, y en el álbum nuevo. "Enanitos Verdes", "Big Bang" y "Rock" ya no aparecen.

### QA-04: Borrar etiquetas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03
- **Pasos:** En P1, vaciar título, álbum, género, número y año, dejar el artista con tres espacios y guardar. Leer el archivo y volver a abrir el formulario.
- **Resultado esperado:** La biblioteca muestra "Sin título", "Sin artista", "Sin álbum" y "Sin género". El archivo no tiene esas etiquetas ni ningún texto "Sin …". El formulario muestra los campos vacíos con sus textos de ayuda.

### QA-05: Marcar como podcast

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-02, RN-11
- **Pasos:** Cambiar el tipo de P1 a "Podcast" y guardar. Reproducirla hasta 1:00, pausar, reproducir P2 y volver a reproducir P1. Comparar el archivo con el original.
- **Resultado esperado:** P1 aparece en "Podcasts" y continúa en 1:00. El archivo es idéntico al original.

### QA-06: Dejar de ser podcast

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Datos de prueba:** (a) "Música". (b) "Sin definir".
- **Pasos:** Cambiar el tipo de E y guardar. Volver a marcarla como "Podcast" y reproducirla.
- **Resultado esperado:** Tras el primer cambio, E sale de "Podcasts"; con (a) aparece en "Música". Al final empieza en 0:00.

### QA-07: Límites del número y del año

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-04, RN-05
- **Datos de prueba:** Número: 0, 1, 999, 1000, vacío. Año: 0, 1, 9999, 10000, vacío. Pegar "abc" y "-1" en los dos.
- **Pasos:** Escribir cada valor en P1.
- **Resultado esperado:** 1, 999, 9999 y vacío se aceptan. Los demás muestran "Escribe un número del 1 al 999" o "Escribe un año del 1 al 9999" y desactivan "Guardar"; al corregirlos, el mensaje desaparece.

### QA-08: Salir sin guardar

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Datos de prueba:** Volver con el botón de la pantalla y con el gesto del sistema.
- **Pasos:** Abrir P1 y volver. Abrirla, cambiar el título, volver y elegir "Seguir editando"; girar la pantalla, volver otra vez y elegir "Descartar".
- **Resultado esperado:** Sin cambios se cierra sin preguntar. Con cambios aparece "¿Descartar los cambios?"; "Seguir editando" y el giro conservan el título escrito, y "Descartar" cierra sin cambiar el archivo ni la biblioteca.

### QA-09: Pista actual

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Datos de prueba:** P1 es la actual y está (a) sonando, (b) en pausa, (c) con la cola terminada.
- **Pasos:** Cambiar el título y el tipo, y guardar. Restaurar el título y guardar solo el tipo. Detener la reproducción, cambiar el título, guardar y pulsar "Reproducir".
- **Resultado esperado:** Primero aparece "Esta pista está en el reproductor. Cambia de pista o detén la reproducción para guardar", se conserva lo escrito y no cambian el archivo, el tipo ni la reproducción; el mensaje desaparece al restaurar el título. Después el tipo se guarda. Con la reproducción detenida, el título también, y P1 continúa desde donde estaba.

### QA-10: Formato no editable

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 9, RN-14
- **Datos de prueba:** W, y un OGG con audio Opus.
- **Pasos:** Editar cada uno, intentar cambiar el título, elegir "Música" y guardar.
- **Resultado esperado:** Aparece "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo". Las etiquetas no se pueden cambiar. La pista aparece en "Música" y su archivo no cambia.

### QA-11: Fallos de escritura

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-06
- **Datos de prueba:** (a) Permiso de la carpeta retirado. (b) Sin espacio. (c) Error simulado a mitad de la escritura.
- **Pasos:** Cambiar el título y el tipo de P1, y guardar.
- **Resultado esperado:** Se muestra (a) "Sonus no tiene permiso para modificar este archivo. Quita su carpeta fuente y vuelve a agregarla", (b) "No hay espacio suficiente para guardar los cambios" o (c) "No se pudieron guardar los cambios. El archivo quedó como estaba". Se conserva lo escrito. El archivo es idéntico al original, la biblioteca no cambia, tampoco el tipo, y no quedan copias del archivo.

### QA-12: Archivo o pista ausente

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 11, RN-12
- **Datos de prueba:** Con el formulario de P1 abierto: (a) borrar el archivo con otra aplicación y cambiar el título; (b) quitar la pista de la biblioteca y cambiar solo el tipo; (c) carpeta que no responde, simulada, y cambiar el título.
- **Pasos:** Guardar.
- **Resultado esperado:** Con (a) y (b), el formulario se cierra, aparece "Esta pista ya no está en tu biblioteca" y P1 no se ve en la biblioteca. Con (c) aparece "No se pudieron guardar los cambios. El archivo quedó como estaba", el formulario sigue abierto y P1 sigue disponible.

### QA-13: Escaneo en curso

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Datos de prueba:** Escaneo simulado, en una prueba automatizada: en el dispositivo, la capa de progreso bloquea los toques.
- **Pasos:** Con el escaneo en curso, cambiar el título de P1 y guardar. Esperar a que termine y guardar otra vez.
- **Resultado esperado:** Primero aparece "Espera a que termine el escaneo para guardar", con lo escrito y sin cambios en el archivo. Después se guarda.

### QA-14: Cierre mientras guarda

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-06
- **Datos de prueba:** Terminar el proceso (a) antes de escribir en el archivo, (b) a mitad de la escritura, (c) después de escribir y antes de actualizar la biblioteca.
- **Pasos:** Cambiar el título, el artista y el tipo de E, guardar, terminar el proceso y abrir Sonus.
- **Resultado esperado:** El archivo suena completo, tiene los dos valores anteriores o los dos nuevos, y la biblioteca muestra los mismos, con el tipo del mismo momento. No quedan copias del archivo.

### QA-15: Escanear después de un cambio externo

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 14, RN-11
- **Datos de prueba:** E, y P1 con tipo "Sin definir".
- **Pasos:** Cambiar sus títulos con otra aplicación, escanear y ordenar por "Más recientes primero".
- **Resultado esperado:** Se ven los títulos nuevos. E sigue siendo podcast, con su punto en 20:00, y P1 sigue "Sin definir". Ninguna cambia de lugar por fecha de alta.

### QA-16: Dónde aparece la opción

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** RN-01
- **Pasos:** Abrir el menú "⋮" de P1 en un álbum y en una búsqueda, de E en "Podcasts" y de M en "Música". Editar P1 desde la búsqueda y volver. Ver una pista no reproducible.
- **Resultado esperado:** "Editar información" es la última opción en todas las listas. Al volver, la búsqueda y el orden siguen igual. La pista no reproducible no tiene menú "⋮".

### QA-17: Espacios y cambios reales

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03, RN-05
- **Pasos:** En P1, añadir un espacio al final del título; cambiar una letra y restaurarla; escribir "  Eterna  Soledad  " y guardar.
- **Resultado esperado:** En los dos primeros casos "Guardar" sigue desactivado. En el tercero se guarda "Eterna  Soledad", con sus dos espacios interiores.

### QA-18: La biblioteca toma lo que hay en el archivo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Cambiar el género de P1 con otra aplicación y, sin escanear, cambiar su título en Sonus y guardar. Después escanear.
- **Resultado esperado:** Tras guardar, la biblioteca muestra el título nuevo y el género de la otra aplicación. El escaneo no vuelve a leer el archivo de P1.

### QA-19: La pista conserva su lugar

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** Cola con P2 sonando, P1 y E.
- **Pasos:** Cambiar los títulos de P1 y E, abrir "Cola" y reproducir E.
- **Resultado esperado:** Las dos siguen en su lugar, con los títulos nuevos. E empieza según su punto de 20:00 (US-024). Sus fechas de alta no cambian.

### QA-20: Guardar mientras suena otra pista

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-09
- **Datos de prueba:** Cola con P2 y E. Guardado de E retenido de forma simulada.
- **Pasos:** (a) Con P2 a mitad, guardar E. (b) Con P2 a 5 segundos del final, guardar E y dejar que P2 termine; soltar el guardado.
- **Resultado esperado:** (a) P2 no se corta. (b) E suena cuando termina el guardado, sin omitirse, sin avisos y sin quedar como "No reproducible".

### QA-21: Acciones mientras se guarda

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-10
- **Datos de prueba:** Guardado retenido de forma simulada.
- **Pasos:** Pulsar "Guardar" dos veces, tocar un campo, volver atrás, girar la pantalla y pedir un escaneo de forma simulada. Soltar el guardado.
- **Resultado esperado:** Se ve "Guardando…" y nada responde. Se guarda una sola vez, aparece un solo "Cambios guardados" y después empieza el escaneo.

### QA-22: Varios problemas a la vez

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-12
- **Datos de prueba:** P1 es la actual, en pausa, hay un escaneo simulado y el permiso está retirado.
- **Pasos:** Cambiar el título y guardar. Repetir cuando termine el escaneo, y otra vez después de cambiar de pista.
- **Resultado esperado:** Aparecen, en orden, el mensaje del escaneo, el de la pista actual y el del permiso, uno cada vez.

### QA-23: Cambiar el tipo de la pista actual

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-13
- **Pasos:** Con P1 sonando en 1:00, marcarla como "Podcast". Pausar en 1:30, reproducir P2 y volver a P1. Con P1 sonando, marcarla como "Música", pausar, reproducir P2 y volver a P1.
- **Resultado esperado:** Ningún cambio corta el sonido ni mueve la posición. La primera vez P1 continúa en 1:30; la segunda empieza en 0:00.

### QA-24: Número con total de pistas

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Pasos:** Cambiar el número de P1 a 5, guardar y leer el archivo. Vaciar el número, guardar y volver a leerlo.
- **Resultado esperado:** Primero el archivo tiene "5/12". Después no tiene número ni total.

### QA-25: Valores del archivo fuera de los límites

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Datos de prueba:** MP3 con número de pista 1005.
- **Pasos:** Cambiar solo el título y guardar. Después cambiar el número a 1006.
- **Resultado esperado:** El título se guarda y el número sigue en 1005. Con 1006 aparece "Escribe un número del 1 al 999" y "Guardar" está desactivado.
