# Casos de Prueba — Historia #044: Mantener la biblioteca al día sin escanear a mano

**Historia:** [historia.md](./historia.md)

## Datos base

- **Carpetas fuente:** "Music", con la subcarpeta "Rock", en el teléfono, y "Tarjeta", en la tarjeta de memoria. Cada una tiene 5 pistas escaneadas.
- **Playlist "Viaje":** dos pistas de "Music" y dos de "Tarjeta".
- **N1:** MP3 nuevo de 5 MB, con todas sus etiquetas.
- **Simulado:** el caso se prueba de forma automática, con dobles o contadores.
- Los tiempos se miden con una biblioteca de 1000 pistas, en un Xiaomi con HyperOS, desde que el archivo queda completo.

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
| RN-01 | QA-01, QA-02, QA-05 |
| RN-02 | QA-13 |
| RN-03 | QA-07, QA-14 |
| RN-04 | QA-06, QA-10 |
| RN-05 | QA-01 |
| RN-06 | QA-15 |
| RN-07 | QA-08, QA-09 |
| RN-08 | QA-16 |
| RN-09 | QA-17 |
| RN-10 | QA-07 |
| RN-11 | QA-18 |
| RN-12 | QA-11, QA-19 |
| RN-13 | QA-20 |
| RN-14 | QA-21 |
| RN-15 | QA-22 |
| Interfaz: biblioteca vacía | QA-05 |

## Casos

### QA-01: Llega una canción

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-05
- **Datos de prueba:** N1 llega a "Rock" a) con el explorador de archivos, b) desde un computador por USB y c) descargada con otra aplicación.
- **Pasos:** Probar con Sonus en pantalla, y sonando con la pantalla apagada.
- **Resultado esperado:** N1 está en "Todo" y en "Sin definir" en menos de 10 segundos. No está en la cola ni en "Viaje".

### QA-02: Llega con Sonus cerrado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Pasos:** Copiar N1 con Sonus a) cerrado y b) en segundo plano sin sonar. Abrirlo.
- **Resultado esperado:** Se ven enseguida las pistas que había, se puede navegar, y N1 aparece en menos de 10 segundos.

### QA-03: Cambios y borrados de otra aplicación

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Con Sonus en pantalla, cambiar el título de una pista de "Music" con otra aplicación, y borrar una que está en "Viaje" y en la cola.
- **Resultado esperado:** En menos de 10 segundos, la primera muestra el título nuevo y conserva su tipo, y la segunda sale de la biblioteca, de "Viaje" y de la cola.

### QA-04: Sin interrumpir

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Datos de prueba:** Biblioteca de 5000 pistas, con música sonando.
- **Pasos:** A mitad de "Todo", copiar 50 canciones cuyos títulos van antes. Repetirlo con una búsqueda escrita.
- **Resultado esperado:** La fila de arriba sigue siendo la misma, no hay avisos, la búsqueda se conserva y el sonido no se corta.

### QA-05: Agregar una carpeta

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-01, Interfaz
- **Pasos:** Agregar una carpeta con 300 pistas. Repetirlo con la biblioteca vacía y abrir "Todo" enseguida. Hacer la primera configuración en una instalación nueva.
- **Resultado esperado:** "Actualizando tu biblioteca…" en "Carpetas Fuente" hasta terminar, sin el aviso que tapa la pantalla ni el texto de contenido pendiente. Con la biblioteca vacía, "Todo" dice lo mismo hasta que aparecen las pistas. En la primera configuración solo hay un escaneo, el de siempre.

### QA-06: Copia grande

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-04
- **Pasos:** Copiar 500 canciones durante unos 5 minutos.
- **Resultado esperado:** Ninguna tarda más de un minuto en aparecer. Las 500 están menos de 10 segundos después de la última.

### QA-07: Archivo incompleto

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-03, RN-10
- **Datos de prueba:** a) Un FLAC y un MP3 de 200 MB que tardan en copiarse. Una pista existente que se sobrescribe despacio. b) Un archivo dañado. c) El mismo, sustituido después por uno sano.
- **Pasos:** Copiarlos con Sonus en pantalla.
- **Resultado esperado:** a) No aparecen hasta estar completos, y entonces con su duración correcta. La existente sigue como estaba hasta el final. b) Aparece así, pasados al menos 30 segundos. c) Se corrige solo. Con b) sin tocar, otra actualización automática no le quita la marca; un escaneo manual sí lo revisa.

### QA-08: Tarjeta retirada

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-07
- **Pasos:** Retirar la tarjeta y copiar N1 en "Music". Después, pulsar "Re-escanear biblioteca". Volver a ponerla con una canción más.
- **Resultado esperado:** N1 aparece. Las 5 pistas de "Tarjeta" siguen, y "Viaje" conserva las cuatro. El resumen dice "No se pudo leer «Tarjeta». Sus pistas se conservan." Al volver la tarjeta y volver a Sonus desde otra aplicación, aparece la canción nueva.

### QA-09: Permiso retirado y subcarpeta que falla

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-07
- **Datos de prueba:** a) Sin permiso en "Tarjeta". b) "Rock" no responde y "Music" sí. c) Ninguna carpeta responde. d) "Rock" se lista vacía y "Music" no responde. b), c) y d), simulados.
- **Pasos:** En cada caso, provocar una actualización automática y un escaneo manual.
- **Resultado esperado:** No se quita ninguna pista de la biblioteca ni de "Viaje". En a) se actualiza "Music". En b), una canción nueva en "Music" se añade. El resumen manual nombra las carpetas que no se leyeron. Al agregar una carpeta que no responde, "Carpetas Fuente" dice "No se pudo leer «Tarjeta»."

### QA-10: Escaneo manual

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 9, RN-04
- **Pasos:** Pulsar "Re-escanear biblioteca" a) sin nada en curso y b) durante una actualización automática.
- **Resultado esperado:** En los dos casos el aviso de progreso aparece al pulsar y termina con el resumen, y no hay dos escaneos a la vez.

### QA-11: Órdenes durante una actualización automática

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-12
- **Pasos:** Con una actualización automática larga en curso: a) guardar un título; b) eliminar un archivo; c) cambiar la carátula de una pista y, con US-043, la de un álbum; d) quitar "Tarjeta"; e) guardar una pista cuyo archivo se acaba de borrar. Repetir a) con un escaneo manual simulado.
- **Resultado esperado:** a) "Guardando…" y después "Cambios guardados". b) El archivo se elimina. c) La carátula cambia. d) Sus pistas salen y no vuelven. e) "Esta pista ya no está en tu biblioteca". Cada orden empieza en menos de 2 segundos, y la actualización termina después. Con el manual, "Espera a que termine el escaneo para guardar".

### QA-12: Fallo o cierre

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 11
- **Pasos:** a) Simulado: hacer fallar la lectura de una carpeta y la escritura de la biblioteca, con errores distintos del permiso. b) Cerrar Sonus a la fuerza durante otra. Abrirlo.
- **Resultado esperado:** Sin mensajes, y Sonus no se queda escaneando. La biblioteca queda como tras la última tanda completada, y completa después de volver a abrir Sonus.

### QA-13: Fuera de las carpetas fuente

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-02
- **Pasos:** Copiar N1 en una carpeta que no es fuente. Revisar los permisos de Sonus.
- **Resultado esperado:** N1 no aparece. No hay permisos nuevos.

### QA-14: Solo lo nuevo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Pasos:** Simulado: con 10 pistas, copiar N1 y contar los archivos leídos.
- **Resultado esperado:** Solo se leen las etiquetas de N1.

### QA-15: Renombrar un archivo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Pasos:** Renombrar el archivo de una pista de música que está en "Viaje".
- **Resultado esperado:** Aparece una vez, en "Sin definir", y ya no está en "Viaje".

### QA-16: Carpeta fuente borrada

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** Borrar "Music" entera con otra aplicación. Tocar una de sus pistas. Después, quitarla en "Carpetas Fuente".
- **Resultado esperado:** Sus pistas siguen en la biblioteca y no suenan. Al quitar la carpeta, desaparecen.

### QA-17: Carpeta que queda vacía

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-09
- **Pasos:** Borrar todo el audio de "Music" y "Rock", sin borrar las carpetas.
- **Resultado esperado:** Sus 5 pistas salen de la biblioteca y de "Viaje". Las de "Tarjeta" siguen.

### QA-18: Cambios hechos desde Sonus

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-11
- **Pasos:** Guardar un título y eliminar un archivo desde Sonus. Esperar 30 segundos.
- **Resultado esperado:** La biblioteca cambia una sola vez en cada caso, y la pista editada conserva su tipo y su fecha de alta.

### QA-19: Llega una canción mientras se guarda

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-12
- **Pasos:** Copiar N1 mientras se guarda un archivo grande o, con US-043, la carátula de un álbum.
- **Resultado esperado:** El guardado termina bien y N1 aparece después.

### QA-20: Se borra la pista que suena

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-13
- **Pasos:** Con otra aplicación, borrar el archivo que está sonando, con otra pista después en la cola.
- **Resultado esperado:** La pista sale de la biblioteca y la reproducción sigue como cuando la quita un escaneo manual hoy. Sonus no se cierra.

### QA-21: En reposo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-14
- **Pasos:** Con un contador en la versión de depuración, dejar Sonus sonando 30 minutos con la pantalla apagada, sin cambiar ningún archivo, y contar los recorridos de carpetas.
- **Resultado esperado:** Ninguno después del primero, el de abrir Sonus.

### QA-22: Android no avisa

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-15
- **Pasos:** Simulado: con la señal de Android anulada, copiar N1. Pasar a otra aplicación y volver.
- **Resultado esperado:** N1 aparece al volver a Sonus. Con "Re-escanear biblioteca" también.
