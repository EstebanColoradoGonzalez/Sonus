# Casos de Prueba — Historia #043: Cambiar la carátula de una pista o de un álbum

**Historia:** [historia.md](./historia.md)

## Datos base

- **Álbum "The Wall"**, de Pink Floyd, todas de música:
  - P1 "In the Flesh?", MP3, número 1, carátula roja.
  - P2 "Hey You", FLAC, número 2, sin carátula.
  - P3 "Vera", M4A, número 3, carátula azul.
  - P4 "Mother", OGG Vorbis, número 4, sin carátula.
- **Imágenes:** I1, verde, JPEG de 800 x 800. I2, foto vertical de 4000 x 3000 y 6 MB, con orientación y lugar en sus datos. I3, PNG transparente de 500 x 500. I4, archivo dañado con extensión .jpg.
- Sin sesión, con permiso y con espacio, salvo que el caso diga otra cosa.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05, QA-24 |
| Escenario 6 | QA-06, QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10 |
| Escenario 10 | QA-11 |
| Escenario 11 | QA-12 |
| Escenario 12 | QA-13 |
| RN-01 | QA-14 |
| RN-02 | QA-15 |
| RN-03 | QA-15 |
| RN-04 | QA-15 |
| RN-05 | QA-16 |
| RN-06 | QA-01 |
| RN-07 | QA-01, QA-11, QA-17 |
| RN-08 | QA-18 |
| RN-09 | QA-07 |
| RN-10 | QA-19 |
| RN-11 | QA-06, QA-23 |
| RN-12 | QA-20 |
| RN-13 | QA-21 |
| RN-14 | QA-22, QA-26 |
| RN-15 | QA-13 |
| RN-16 | QA-25 |
| Interfaz: giro | QA-02, QA-08 |

## Casos

### QA-01: Cambiar la de una pista en cada formato

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-06, RN-07
- **Pasos:** En P1, P2, P3 y P4, elegir I1 y guardar. En P1, cambiar además el título.
- **Resultado esperado:** "Cambios guardados". Se ve I1 en la biblioteca, en "Cola", en el mini-reproductor y en la pantalla completa, sin escanear. Otra aplicación también la muestra. El audio y las demás etiquetas no cambian, salvo el título de P1.

### QA-02: Vista previa y descarte

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 2, Interfaz
- **Pasos:** En P1, elegir I1, girar el teléfono, volver atrás y descartar.
- **Resultado esperado:** Se ve I1 en el formulario, también tras girar, y "Guardar" está activo. Al volver se pregunta "¿Descartar los cambios?". P1 conserva la roja.

### QA-03: Quitar la de una pista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** En P1, pulsar "Quitar carátula" y guardar. Abrirla otra vez.
- **Resultado esperado:** El archivo no tiene imagen. P1 muestra la de Sonus, y el formulario no ofrece "Quitar carátula".

### QA-04: Cambiar la de un álbum

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Pasos:** En "The Wall", "Carátula del álbum", "Elegir imagen", I1. Cancelar, repetirlo y confirmar.
- **Resultado esperado:** "¿Cambiar la carátula de 4 pistas?", con I1. Al cancelar no cambia nada. Al confirmar, el avance llega a "Guardando 4 de 4…", aparece "Carátula del álbum cambiada", y los cuatro archivos y el álbum tienen I1.

### QA-05: Quitar la de un álbum

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 5
- **Pasos:** En "The Wall", elegir "Quitar carátula" y confirmar. Volver a abrir el menú.
- **Resultado esperado:** "¿Quitar la carátula de 2 pistas?" y "Carátula del álbum quitada". Los archivos de P2 y P4 no se tocan. El álbum muestra la imagen de Sonus y el menú ya no ofrece "Quitar carátula".

### QA-06: Pista actual en el álbum

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-11
- **Datos de prueba:** P1 como actual: sonando, en pausa y con la cola terminada. Después, detenida.
- **Pasos:** Cambiar la carátula del álbum a I1. Reproducir otra cosa y repetir.
- **Resultado esperado:** La confirmación dice 3 pistas y "«In the Flesh?» está en el reproductor y no cambiará." Al terminar, "Se cambiaron 3 de 3 pistas" y P1 con "Está en el reproductor". El sonido no se corta. El álbum sigue mostrando la roja, y la verde al repetir. Con P1 detenida, la confirmación dice 4 pistas y cambian todas.

### QA-07: Fallos en algunas pistas

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-09
- **Datos de prueba:** Se añaden al álbum P5, Opus, y P6, no reproducible. El archivo de P2 falla al escribir, y el de P3 se borra después de confirmar.
- **Pasos:** Cambiar la carátula del álbum a I1.
- **Resultado esperado:** La confirmación dice 4 pistas. "Se cambiaron 2 de 4 pistas". P2: "No se pudo guardar". P3: "Ya no está en tu biblioteca". P5: "Su formato no lo permite". P6: "No se puede reproducir". P1 y P4 tienen I1, y P2, su archivo intacto. Repetido sin permiso en la carpeta de P2 y sin espacio para P3, los motivos son "Sin permiso en su carpeta" y "Sin espacio suficiente".

### QA-08: Detener

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, Interfaz
- **Pasos:** Con una escritura simulada lenta, durante "Guardando 2 de 4…", girar el teléfono, tocar fuera, volver atrás y pulsar "Detener".
- **Resultado esperado:** Solo responde "Detener". Termina P2 y aparece "Se cambiaron 2 de 4 pistas", con P3 y P4 como "No se llegó a cambiar". Sus archivos no cambian. Si se pulsa en "Guardando 4 de 4…", aparece "Carátula del álbum cambiada".

### QA-09: Pista actual en el formulario

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Pasos:** Con P1 sonando, elegir I1 y guardar. Pasar a otra pista desde la notificación y guardar otra vez.
- **Resultado esperado:** Primero, "Esta pista está en el reproductor. Cambia de pista o detén la reproducción para guardar", con I1 aún en el formulario. Después, se guarda.

### QA-10: Imagen que no sirve

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Pasos:** En P1 y en el álbum: elegir I4; cerrar el selector sin elegir.
- **Resultado esperado:** Con I4, "No se pudo abrir la imagen. Elige otra." Al cerrar, ningún mensaje. En los dos casos se conserva la carátula, y en el álbum no se pide confirmación.

### QA-11: Fallo al guardar una pista

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-07
- **Datos de prueba:** a) Sin permiso. b) Sin espacio. c) Fallo al escribir.
- **Pasos:** En P1, elegir I1, cambiar el título y el tipo, y guardar.
- **Resultado esperado:** El mensaje de US-031 para cada causa. La carátula, el título y el tipo siguen como antes, y el formulario conserva lo hecho.

### QA-12: Cierre a mitad

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Datos de prueba:** Archivos de más de 100 MB.
- **Pasos:** Cerrar Sonus a la fuerza durante "Guardando 2 de 4…" y abrirlo.
- **Resultado esperado:** P1 tiene I1; P2, la imagen anterior o I1; P3 y P4, la anterior. Todas suenan, la biblioteca coincide con los archivos y no se sigue solo.

### QA-13: Imagen de Sonus

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-15
- **Datos de prueba:** P2, una pista sin título ni carátula, y una con la imagen dañada.
- **Pasos:** Verlas en la biblioteca, en una playlist, en "Cola", en el mini-reproductor y en la pantalla completa, en claro y en oscuro. Ver "Sin álbum" y un álbum sin carátula.
- **Resultado esperado:** Siempre la imagen de Sonus, sin letras ni "♪", y el lector de pantalla no la anuncia. Los archivos no cambian, y el menú de ese álbum no ofrece "Quitar carátula".

### QA-14: Sin permisos nuevos

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-01
- **Pasos:** Elegir una imagen por primera vez, también en Android 8. Revisar los permisos de Sonus y la foto original.
- **Resultado esperado:** Android no pide permiso, Sonus no tiene ninguno nuevo ni de red, y la foto no cambia.

### QA-15: Cómo queda la imagen

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-02, RN-03, RN-04
- **Pasos:** Guardar I1, I2, I3 y una foto con mucho detalle, que a 1500 píxeles pese más de 1 MB, en P1, y extraer cada imagen del archivo.
- **Resultado esperado:** Las cuatro son JPEG de 1 MB o menos. I1 mide 800 x 800. I2 está derecha y completa, su lado mayor mide 1500 y no lleva lugar, fecha ni cámara. I3 mide 500 x 500, con fondo blanco. Android lee todas las etiquetas de P1.

### QA-16: Archivo con varias imágenes

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Datos de prueba:** Un MP3 y un FLAC con portada y contraportada.
- **Pasos:** Cambiar la carátula a I1. Después, quitarla.
- **Resultado esperado:** Primero queda I1 como única imagen. Después, ninguna.

### QA-17: Formato no editable

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Abrir "Editar información" de una pista Opus con carátula. Abrir un álbum que solo tenga pistas Opus y pulsar "Carátula del álbum".
- **Resultado esperado:** En el formulario se ve la carátula, sin botones. En el álbum se abre el menú y, al pulsar cualquiera de sus opciones, "Ninguna pista de este álbum se puede cambiar ahora".

### QA-18: Búsqueda y pistas sin definir

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** P4 está sin definir.
- **Pasos:** Dentro de "The Wall", buscar "Vera" y cambiar la carátula del álbum a I1.
- **Resultado esperado:** Cambian P1, P2 y P3. P4 no cambia ni se menciona.

### QA-19: "Sin álbum"

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-10
- **Pasos:** Abrir "Sin álbum".
- **Resultado esperado:** No está "Carátula del álbum". "Editar información" de sus pistas sí permite cambiar la carátula.

### QA-20: La cola llega a una pista que se guarda

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-12
- **Datos de prueba:** P2 de más de 100 MB.
- **Pasos:** Con una pista de otro álbum sonando y P2 como siguiente, cambiar la carátula de "The Wall" y pulsar "Siguiente" mientras se guarda P2.
- **Resultado esperado:** P2 suena al terminar de guardarse. No se omite ni se marca como no reproducible.

### QA-21: Escaneo y álbum a la vez

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-13
- **Pasos:** a) Confirmar el cambio con un escaneo manual en curso, y con un guardado en curso, simulados. b) Pedir un escaneo durante el cambio.
- **Resultado esperado:** a) En los dos casos, "Espera a que termine el escaneo o el guardado para cambiar la carátula", y no cambia nada. b) El escaneo empieza después del último archivo.

### QA-22: Sin restos

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-14
- **Pasos:** Revisar el almacenamiento de Sonus después de QA-01, QA-02, QA-04, QA-08, QA-10 y QA-12.
- **Resultado esperado:** No quedan imágenes ni copias de archivos.

### QA-23: La cola avanza durante el cambio

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-11
- **Datos de prueba:** Escritura simulada lenta. P1 suena al confirmar.
- **Pasos:** a) Pasar a P4 mientras se guarda P2. b) Repetirlo y pasar a una pista de otro álbum.
- **Resultado esperado:** La confirmación dice 3 pistas. a) "Se cambiaron 2 de 3 pistas", con P1 y P4 como "Está en el reproductor". b) "Se cambiaron 3 de 3 pistas", con P1: no se cambia aunque ya no sea la actual.

### QA-24: Quitar con pocas o ninguna que se pueda

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 5, Interfaz
- **Pasos:** Pulsar "Quitar carátula" en "The Wall": a) con P1 sonando; b) con P1 sonando y P3 sin carátula.
- **Resultado esperado:** a) "¿Quitar la carátula de 1 pista?" y "«In the Flesh?» está en el reproductor y no cambiará." Al terminar, "Se cambió 1 de 1 pista", y en la lista solo P1. b) "Ninguna pista de este álbum se puede cambiar ahora". "Elegir imagen" sí funciona, con 3 pistas.

### QA-25: Salir durante el cambio

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-16
- **Pasos:** Con archivos de más de 100 MB, confirmar el cambio, apagar la pantalla o pasar a otra aplicación, y volver un minuto después.
- **Resultado esperado:** El cambio siguió, y se ve el avance o el resultado.

### QA-26: Android cierra Sonus con una imagen elegida

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-14
- **Pasos:** En P1, elegir I1 y pasar a otra aplicación. Terminar el proceso como lo haría Android. a) Volver desde las aplicaciones recientes. b) Quitar Sonus de recientes y abrirlo.
- **Resultado esperado:** a) El formulario conserva I1 y lo escrito. b) Se abre la biblioteca, P1 tiene la roja y no queda ninguna copia de I1.
