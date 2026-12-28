# Casos de Prueba — Historia #046: Conservar el tipo de cada pista en su archivo

**Historia:** [historia.md](./historia.md)

## Datos base

| Pista | Título | Formato | Otros datos |
|---|---|---|---|
| P1 | Alba | MP3 | Género Rock, pista 2/12, con carátula |
| P2 | Bruma | M4A | Con carátula |
| P3 | Charla | FLAC | Sin género |
| P4 | Duna | OGG con Vorbis | |
| P5 | Eco | Opus | Formato no editable |
| P6 | Sin título (archivo faro.mp3) | MP3 | Sin ninguna etiqueta |

- Ningún archivo tiene `SONUS_TYPE`, y todas las pistas están "Sin definir". No hay sesión ni escaneo, salvo que el caso diga otra cosa.
- **Leer el archivo:** ver sus etiquetas con una herramienta externa.
- **Reinstalar:** desinstalar Sonus, instalarlo, elegir la misma carpeta y terminar el primer escaneo. Hay que comprobar que Android no restauró datos: la app debe pedir la carpeta.
- **Archivo no escribible:** se simula en una prueba automatizada, o se retira el permiso de la carpeta.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-05, QA-06 |
| Escenario 8 | QA-07 |
| Escenario 9 | QA-08 |
| Escenario 10 | QA-09 |
| RN-01 | QA-01 |
| RN-02 | QA-01, QA-04, QA-10 |
| RN-03 | QA-11 |
| RN-04 | QA-12 |
| RN-05 | QA-05, QA-06, QA-19 |
| RN-06 | QA-13 |
| RN-07 | QA-06, QA-14 |
| RN-08 | QA-15, QA-20 |
| RN-09 | QA-09 |
| RN-10 | QA-16 |
| RN-11 | QA-17 |
| RN-12 | QA-18 |

## Casos

### QA-01: Guardar el tipo en cada formato

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02
- **Pasos:** Cambiar P1, P3 y P6 a "Música", y P2 y P4 a "Podcast", guardando cada una. Leer los archivos y reproducirlos. Repetir con un M4B y con un MP3 que solo tiene ID3v1.
- **Resultado esperado:** Cada vez aparece "Cambios guardados" y la pista pasa a la pestaña de su tipo. Los archivos tienen `SONUS_TYPE` con `music` o `podcast`. El audio, la carátula, "2/12" y los valores de las demás etiquetas no cambian. El MP3 con ID3v1 pasa a tener también ID3v2, con los mismos valores.

### QA-02: Reinstalar

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 2
- **Pasos:** Después de QA-01, reinstalar.
- **Resultado esperado:** "Música" tiene P1, P3 y P6; "Podcasts", P2 y P4; "Sin definir", solo P5. "Géneros", "Artistas" y "Álbumes" incluyen P1, P2, P3, P4 y P6.

### QA-03: Archivos de otro teléfono

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Copiar P1 y P2, ya clasificadas, a la carpeta fuente de otro teléfono: P1 antes de un escaneo manual y P2 con Sonus abierto, sin escanear.
- **Resultado esperado:** P1 entra en "Música" y P2, en "Podcasts".

### QA-04: Volver a "Sin definir"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-02
- **Pasos:** Cambiar P1 a "Música" y guardar. Cambiarla a "Sin definir", guardar, leer el archivo y reinstalar.
- **Resultado esperado:** El archivo ya no tiene `SONUS_TYPE`. Tras reinstalar, P1 está en "Sin definir".

### QA-05: Pista en el reproductor

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 5, Escenario 7, RN-05
- **Pasos:** Con P1 sonando y P2 después en la cola, cambiar P1 a "Podcast" y guardar. Leer el archivo y abrir "Editar información". Volver, pulsar "Siguiente", leer el archivo y abrir otra vez el formulario. Repetir con P2 en pausa y detener la reproducción en lugar de pulsar "Siguiente".
- **Resultado esperado:** El sonido no se corta y la pista pasa a "Podcasts" de inmediato. Mientras es la actual, el archivo no cambia y el formulario dice "Aún no está guardado en el archivo. Sonus lo hará cuando pueda". Al dejar de serlo, el archivo tiene `podcast` y el texto ya no está.

### QA-06: Archivo que no se puede escribir

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, Escenario 7, RN-05, RN-07
- **Datos de prueba:** (a) Sin espacio. (b) Falla la escritura. (c) Sin permiso de escritura.
- **Pasos:** Cambiar P1 a "Música" y guardar. Copiar otra canción, para que la biblioteca se actualice sola, y escanear. En (a) y (b), resolver la causa, cerrar Sonus y abrirlo. En (c), quitar la carpeta y agregarla de nuevo.
- **Resultado esperado:** Aparece "Cambios guardados", P1 está en "Música" y el archivo es idéntico al original. Ni la actualización ni el escaneo provocan otro intento. En (a) y (b) el formulario dice "Aún no está guardado en el archivo. Sonus lo hará cuando pueda"; al abrir Sonus el archivo queda con `music` y el texto desaparece. En (c) dice "Sonus no tiene permiso para modificar este archivo. Quita su carpeta fuente y vuelve a agregarla"; después, P1 entra "Sin definir" y su tipo ya se puede guardar.

### QA-07: Tipo y etiquetas a la vez

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Datos de prueba:** (a) P1 libre. (b) P1 sonando. (c) Falla la escritura.
- **Pasos:** Cambiar el título de P1 a "Alba 2" y el tipo a "Podcast", y guardar.
- **Resultado esperado:** (a) El archivo tiene el título y `podcast` cuando el formulario se cierra. (b) "Esta pista está en el reproductor. Cambia de pista o detén la reproducción para guardar". (c) "No se pudieron guardar los cambios. El archivo quedó como estaba". En (b) y (c) no cambian el archivo, la biblioteca ni el tipo, y no queda nada pendiente.

### QA-08: Formato no editable

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Pasos:** Abrir "Editar información" en P5, cambiar el tipo a "Música", guardar y volver a abrir el formulario. Después, reinstalar.
- **Resultado esperado:** Se ve "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo, que se perderá si reinstalas Sonus", y nunca el texto del tipo pendiente. P5 pasa a "Música" y su archivo no cambia. Tras reinstalar está en "Sin definir".

### QA-09: Cierre mientras escribe

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-09
- **Datos de prueba:** Un FLAC grande. Cortar (a) antes de escribir, (b) a mitad y (c) al terminar, antes de actualizar la biblioteca.
- **Pasos:** Cambiar su tipo a "Podcast", guardar, terminar el proceso en ese momento y abrir Sonus.
- **Resultado esperado:** El archivo suena completo, la pista está en "Podcasts", el archivo termina con `podcast` y no quedan copias en el almacenamiento de Sonus.

### QA-10: Valores del archivo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Datos de prueba:** `SONUS_TYPE` con `music`, `PODCAST`, `Music`, `audiobook` y vacío.
- **Pasos:** Agregar un archivo con cada valor.
- **Resultado esperado:** Entran, en ese orden, como "Música", "Podcast", "Música", "Sin definir" y "Sin definir". Ningún archivo cambia.

### QA-11: El tipo no se deduce

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-03
- **Datos de prueba:** Un MP3 con género "Podcast" y `PCST`, un M4A con `stik` 21 y otro con `stik` 1, todos sin `SONUS_TYPE`.
- **Pasos:** Agregarlos.
- **Resultado esperado:** Los tres entran en "Sin definir".

### QA-12: Sonus y el archivo no coinciden

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Datos de prueba:** (a) P1 es "Música" y otra aplicación cambia su etiqueta a `podcast`. (b) P1 es "Música" y otra aplicación borra su etiqueta. (c) P1 está "Sin definir" y otra aplicación le pone `podcast`. (d) P1, con `podcast` en el archivo, es la pista actual en pausa, se cambia a "Sin definir" y otra aplicación cambia su título.
- **Pasos:** En cada caso, escanear.
- **Resultado esperado:** (a) y (b) Sigue en "Música" y Sonus no reescribe el archivo. (c) Pasa a "Podcasts". (d) Sigue en "Sin definir", con el título nuevo y, al detener la reproducción, el archivo queda sin `SONUS_TYPE`.

### QA-13: Varios cambios antes de escribir

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Pasos:** Con P1 sonando, cambiarla a "Podcast", a "Sin definir" y a "Música", guardando cada vez. Detener la reproducción. Con P4, sin etiqueta y sonando, cambiarla a "Podcast" y otra vez a "Sin definir", y detener.
- **Resultado esperado:** El archivo de P1 queda con `music`, y P1 en "Música". En P4, el texto del tipo pendiente desaparece al volver a "Sin definir" y el archivo no se escribe.

### QA-14: Pendientes que se olvidan

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Datos de prueba:** P1 con un tipo pendiente porque está en pausa en el reproductor. (a) Se elimina del dispositivo. (b) Se quita su carpeta y se vuelve a agregar. (c) Se reinstala.
- **Pasos:** Hacer cada acción y abrir Sonus.
- **Resultado esperado:** (a) No hay errores ni reaparece el archivo. (b) y (c) P1 entra en "Sin definir", su archivo no cambia y su formulario no muestra el texto del tipo pendiente.

### QA-15: No estorba

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-08
- **Datos de prueba:** Un FLAC grande, F.
- **Pasos:** Con P4 sonando, cambiar el tipo de F y, mientras se escribe: a) recorrer la biblioteca; b) cambiar el tipo de P1 y de P3; c) guardar un título nuevo en P1; d) eliminar P6; e) cambiar la carátula del álbum de P2; f) pedir un escaneo; g) reproducir F. Volver a cambiar el tipo de F antes de cada paso.
- **Resultado esperado:** No hay avisos de progreso por el tipo ni mensajes de rechazo, y P4 no se corta. b) Las dos cambian de pestaña al momento, y sus archivos se escriben después. c) a f) se completan. g) F suena en cuanto se puede y no se marca como no reproducible. Al final cada archivo tiene el último tipo elegido.

### QA-16: La biblioteca no se altera

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-10
- **Datos de prueba:** P2 es "Podcast", con punto de escucha en 1:00, y está en la cola sin ser la actual. Su tipo quedó pendiente por un fallo de escritura simulado.
- **Pasos:** Quitar el fallo y abrir Sonus de nuevo, para que se escriba. Ordenar "Todo" por "Más recientes primero", abrir "Cola" y escanear.
- **Resultado esperado:** P2 conserva su lugar en la lista y en la cola, y su punto de escucha. En una prueba automatizada, el escaneo no vuelve a leer su archivo.

### QA-17: Mover, renombrar y copiar

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-11
- **Pasos:** Con P1 en "Música" y ya escrita: a) renombrar su archivo; b) moverlo a otra subcarpeta; c) copiarlo; d) quitar la carpeta fuente y agregarla de nuevo.
- **Resultado esperado:** En los cuatro casos entra en "Música". En c) están las dos.

### QA-18: Tipos anteriores

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-12
- **Pasos:** Actualizar, sin reinstalar, desde la versión anterior, con P1 en "Música". Leer su archivo.
- **Resultado esperado:** P1 sigue en "Música", su archivo no cambia y su formulario no muestra el texto del tipo pendiente.

### QA-19: Guardar otra cosa con un tipo pendiente

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-05
- **Datos de prueba:** P1 pasó a "Podcast" y quedó pendiente por un fallo de escritura simulado. Se guarda (a) un título nuevo, (b) la carátula de su álbum, (c) un título nuevo, pero vuelve a fallar.
- **Pasos:** Guardar, leer el archivo y abrir el formulario.
- **Resultado esperado:** (a) y (b) El archivo tiene el cambio y `podcast`, y ya no se ve el texto del tipo pendiente. (c) El archivo y el título no cambian, P1 sigue en "Podcasts" y su tipo sigue pendiente.

### QA-20: Cambiar el tipo mientras Sonus está ocupado

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** Está en curso (a) un escaneo pedido por el Oyente, simulado, o (b) un cambio de carátula de un álbum.
- **Pasos:** Cambiar solo el tipo de P1 y guardar.
- **Resultado esperado:** "Espera a que termine el escaneo para guardar". No cambian el tipo ni el archivo, y no queda nada pendiente.
