# Casos de Prueba — Historia #040: Mostrar la carátula de las pistas y los álbumes

**Historia:** [historia.md](./historia.md)

## Datos base

- **Álbum "Big Bang"**, de Enanitos Verdes. Todas son MP3:
  - P1 "Lamento Boliviano", número 1, sin carátula.
  - P2 "Mi Primer Día Sin Ti", número 2, carátula roja apaisada, de 1200 x 600.
  - P3 "Eterna Soledad", número 3, carátula azul cuadrada.
- **Álbum "Camino"**, de Los Andes: P4 "Norte", sin carátula.
- **Sin álbum:** P5, sin título ni artista, con carátula verde. P6 "Suelta", sin carátula.
- **Playlist "Viaje":** P3, P1 y P5.
- P1 a P6 están marcadas como música en Sonus, para que salgan en la pestaña "Música".
- Los tiempos se miden en un teléfono real, no en el emulador.
- Imágenes de menos de 1 MB. Biblioteca escaneada, con permiso en la carpeta y sin sesión, salvo que el caso diga otra cosa.
- **Inicial:** recuadro con la primera letra. La de P1 es "L"; la de P4, "N"; la de P5, si no se puede leer su imagen, "♪".

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-01, QA-02, QA-05 |
| Escenario 7 | QA-06 |
| Escenario 8 | QA-07 |
| Escenario 9 | QA-08, QA-18 |
| RN-01 | QA-09 |
| RN-02 | QA-01, QA-10 |
| RN-03 | QA-01, QA-02 |
| RN-04 | QA-11 |
| RN-05 | QA-12 |
| RN-06 | QA-07 |
| RN-07 | QA-07 |
| RN-08 | QA-13 |
| RN-09 | QA-14 |
| Interfaz: imágenes no cuadradas | QA-04 |
| Interfaz: tocar la carátula | QA-15 |
| Interfaz: lector de pantalla | QA-16 |
| Interfaz: tema, giro y poco alto | QA-17 |

## Casos

### QA-01: Lista de álbumes

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenarios 1 y 6, RN-02, RN-03
- **Pasos:** Abrir la pestaña "Álbumes". Después, abrir el artista Enanitos Verdes.
- **Resultado esperado:** "Big Bang" muestra la carátula roja en los dos lugares. "Camino" muestra "C". "Sin álbum" muestra "S", no la carátula verde.

### QA-02: Listas de pistas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenarios 2 y 6, RN-03
- **Pasos:** Ver las pistas dentro de "Big Bang" y de "Sin álbum", en la pestaña "Música", al buscar "soledad" y "lamento", y en la playlist "Viaje".
- **Resultado esperado:** P2, P3 y P5 muestran su propia carátula, y P1 y P6, "L" y "S", en todas las listas donde aparecen. En la playlist, "≡" está a la izquierda de la carátula y sigue permitiendo mover la pista.

### QA-03: Cola

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Reproducir "Viaje" desde P3 y abrir "Cola". Mover P3 al final. Quitar P1 y después P5.
- **Resultado esperado:** Cada fila muestra la carátula o la inicial de su pista, también durante el arrastre y después de mover y quitar. Con una sola pista no hay "≡" y la carátula sigue visible.

### QA-04: Mini-reproductor y pantalla completa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, Interfaz (imágenes no cuadradas)
- **Pasos:** Reproducir P2, ver la pantalla completa y volver a la biblioteca. Repetir con P3.
- **Resultado esperado:** Con P2, la pantalla completa muestra la imagen roja entera, sin deformar, con el fondo del recuadro arriba y abajo. El mini-reproductor muestra su centro y llena el recuadro. Con P3, las dos muestran la imagen azul completa.

### QA-05: Cambio de pista

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenarios 5 y 6
- **Pasos:** Grabando la pantalla, reproducir "Big Bang" desde P2. Pasar a P3 con "Siguiente". Volver a P1 con "Anterior" dos veces, cada una antes de los 3 segundos de la pista. Dejar que P1 termine y pase a P2. Volver a P1 y pulsar "Siguiente" dos veces muy rápido. Repetir desde el mini-reproductor lo que permite y desde la notificación.
- **Resultado esperado:** En ningún fotograma se ve el título de una pista con la carátula de otra. P1 muestra "L". Tras los toques rápidos queda la carátula de la pista que suena.

### QA-06: La imagen no se puede leer

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Pasos:** Probar por separado, con Sonus recién abierto: a) un archivo cuya carátula tiene los bytes dañados; b) borrar P3 con otra aplicación, sin escanear; c) retirar el permiso de la carpeta en los ajustes de Android; d) dañar la carátula de P2, con la de P3 bien, y escanear.
- **Resultado esperado:** Se ve la inicial en las pistas afectadas, sin aviso ni cierre. En a), la pista suena con normalidad. En b), las demás pistas conservan su carátula. En c), la biblioteca se puede seguir recorriendo. En d), "Big Bang" muestra "B", no la azul.

### QA-07: Lista larga

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-06, RN-07
- **Datos de prueba:** Un solo álbum de 5000 pistas con una carátula distinta cada una, con su número dibujado y también en el título, de hasta 1 MB.
- **Pasos:** Con una pista sonando y la pantalla grabada, abrir el álbum, desplazarse rápido hasta el final y volver.
- **Resultado esperado:** La lista se abre con sus textos en menos de 500 ms. El desplazamiento no se detiene y el audio no se corta. Al parar, las filas visibles muestran su carátula en menos de 1 segundo, y su número coincide siempre con el del título. Mientras carga se ve el recuadro vacío, no la inicial, y los textos no se mueven. Al repetir el recorrido, la memoria que usa Sonus se estabiliza.

### QA-08: La carátula cambió en el archivo

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Pasos:** Con Sonus abierto y las carátulas ya vistas, cambiar con otra aplicación la de P3 por una amarilla, quitar la de P2 y añadir una a P4. Volver a Sonus y escanear.
- **Resultado esperado:** Al terminar, sin cerrar Sonus, P3 muestra la amarilla, P2 su inicial "M" y P4 su carátula. "Big Bang" pasa a la amarilla y "Camino" muestra la de P4.

### QA-18: La carátula cambió en la pista actual

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Pasos:** Con P3 sonando y su carátula a la vista, cambiarla con otra aplicación por una amarilla y escanear. Mirar el mini-reproductor, la pantalla completa y "Cola". Repetir en pausa, con otro color.
- **Resultado esperado:** Al terminar el escaneo, los tres lugares muestran la carátula nueva, sin cambiar de pista ni tocar nada. La posición y el estado no cambian, y el escaneo no corta el audio.

### QA-09: Solo la imagen del archivo

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-01
- **Pasos:** Poner `cover.jpg` y `folder.jpg` en la carpeta de P4 y escanear. Revisar los permisos del manifiesto final del APK.
- **Resultado esperado:** P4 y "Camino" siguen con su inicial. El manifiesto final no incluye `android.permission.INTERNET`.

### QA-10: Qué pista da la carátula del álbum

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Pasos:** Comprobar "Big Bang" en estas situaciones: a) datos base; b) P2 sin número y P3 con número 3; c) P2 y P3 sin número; d) tras eliminar P2 y P3; e) P2 y P3 con el mismo número y título, y P2 añadida antes.
- **Resultado esperado:** a) Roja. b) Azul. c) Azul, porque "Eterna Soledad" va antes por título. d) La inicial "B". e) Roja.

### QA-11: Varias imágenes en un archivo

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-04
- **Datos de prueba:** Un MP3 con portada y contraportada.
- **Pasos:** Ver la pista en una lista, en el mini-reproductor y en la pantalla completa.
- **Resultado esperado:** Los tres lugares muestran la misma imagen, que es una de las dos del archivo.

### QA-12: Nada en el almacenamiento

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-05
- **Datos de prueba:** Compilación de depuración, para ver el almacenamiento privado.
- **Pasos:** Anotar los archivos de Sonus en su almacenamiento privado y en su caché. Recorrer las listas, reproducir varias pistas y cerrar la aplicación. Comparar durante el recorrido y al final.
- **Resultado esperado:** No hay ninguna imagen ni archivo temporal de carátulas.

### QA-13: Imagen muy grande

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-08
- **Datos de prueba:** 20 pistas con carátulas de 6000 x 6000 y unos 10 MB.
- **Pasos:** Con otra pista sonando, recorrer su lista y después reproducir varias, abriendo la pantalla completa.
- **Resultado esperado:** Sonus no se cierra, el audio no se corta y las carátulas acaban apareciendo.

### QA-14: Pista actual eliminada de la biblioteca

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-09
- **Pasos:** Con P3 sonando y su carátula a la vista en el mini-reproductor, sin haber abierto la pantalla completa desde que se abrió Sonus: a) borrar su archivo con otra aplicación y escanear; b) abrir la pantalla completa; c) pulsar "Pausar".
- **Resultado esperado:** a) La barra sigue con "Eterna Soledad" y la carátula azul. b) "Eterna Soledad", con "E". c) "Sin título", con "♪". Nunca se ve la carátula azul con "Sin título".

### QA-15: Tocar la carátula

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Interfaz (tocar la carátula)
- **Pasos:** Tocar la carátula en la fila de "Big Bang", en la de P3 dentro del álbum y en la pantalla completa que se abre. Volver a la biblioteca y tocarla en el mini-reproductor. Abrir "Cola" y tocarla en una fila.
- **Resultado esperado:** En la fila del álbum, se abre el álbum. En la de P3, suena P3 y se abre la pantalla completa. En el mini-reproductor, se abre la pantalla completa. En la pantalla completa y en "Cola" no ocurre nada.

### QA-16: Lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (lector de pantalla)
- **Pasos:** Con TalkBack, recorrer una fila de álbum, una de pista con carátula y otra sin ella, una de "Cola", el mini-reproductor y la pantalla completa.
- **Resultado esperado:** No se anuncia la carátula ni la inicial como elemento aparte ni como letra suelta. Los demás textos se anuncian como antes.

### QA-17: Tema, giro y poco alto

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (tema, giro y pantalla completa)
- **Pasos:** Con P3 sonando, ver la pantalla completa y una lista en claro y en oscuro. Girar el teléfono en cada una.
- **Resultado esperado:** La carátula conserva sus colores en los dos temas y sigue visible tras girar. En horizontal, la de la pantalla completa se reduce como hoy la inicial, sin tapar los controles más que antes de esta historia.
