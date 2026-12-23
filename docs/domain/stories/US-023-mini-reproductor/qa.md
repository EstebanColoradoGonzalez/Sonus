# Casos de Prueba — Historia #023: Observar el estado de reproducción

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **X:** "De Música Ligera", de Soda Stereo.
- **S:** pista sin título ni artista, de duración desconocida.
- Biblioteca con más pistas de las que caben en pantalla.
- **Tolerancia de posición:** ±1 segundo.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03, QA-17 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07 |
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09, QA-18 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11 |
| Escenario 12 | QA-12 |
| RN-01 | QA-02, QA-06, QA-09, QA-11, QA-17 |
| RN-02 | QA-04, QA-05, QA-06, QA-17 |
| RN-03 | QA-13 |
| RN-04 | QA-05 |
| RN-05 | QA-13 |
| RN-06 | QA-07 |
| RN-07 | QA-14 |
| RN-08 | QA-15 |
| RN-09 | QA-18 |
| Accesibilidad | QA-16 |

## Casos

### QA-01: La barra aparece al volver a la biblioteca

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1
- **Pasos:** Reproducir P2 desde el álbum y volver a la biblioteca.
- **Resultado esperado:** El audio no se corta. La barra muestra "M", "Mi Primer Día Sin Ti", "Enanitos Verdes", el progreso, "Pausar" y "Siguiente".

### QA-02: La barra permanece al navegar

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Pasos:** Con P2 sonando, recorrer las cinco pestañas, entrar en un género, un artista y un álbum, ordenar, buscar algo sin resultados y cerrar el teclado, y abrir "Carpetas fuente". La lista cargando se comprueba con una prueba automatizada.
- **Resultado esperado:** La barra se ve en todas, también con la lista vacía. El audio no se interrumpe.

### QA-03: La barra se actualiza sola

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Con P2 sonando y la barra visible: 1) observar 10 segundos; 2) pausar desde la notificación; 3) reanudar y pasar a la siguiente desde unos auriculares; 4) dejar que termine la pista.
- **Resultado esperado:** 1) el progreso avanza al menos una vez por segundo; 2) aparece "Reproducir"; 3) se ve P3; 4) se ve P4. Cada cambio se refleja en menos de 500 ms.

### QA-04: Pausar y reproducir desde la barra

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-02
- **Datos de prueba:** P2 en 1:00: sonando, en pausa y detenida
- **Pasos:** Tocar el botón central y volver a tocarlo.
- **Resultado esperado:** Sonando, se pausa en 1:00 y luego continúa. En pausa y detenida, continúa desde 1:00 y luego se pausa. El Oyente sigue en la misma lista y no se abre la pantalla completa.

### QA-05: Siguiente desde la barra

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-02, RN-04
- **Pasos:** Con P1 sonando: 1) tocar "Siguiente" una vez; 2) tocarlo dos veces seguidas; 3) con P5 sonando, tocarlo una vez.
- **Resultado esperado:** 1) suena P2; 2) suena solo P4 y, hasta entonces, la barra muestra lo mismo que la pantalla completa; 3) la cola queda terminada en P5. No se abre la pantalla completa.

### QA-06: Botones según el estado

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01, RN-02
- **Datos de prueba:** Cada estado del Escenario 6; el error transitorio, con una prueba automatizada. Con la cola terminada en P5: a) repetición desactivada; b) "Una pista"; c) "Toda la cola"; d) desactivada, tras encolar X; e) desactivada, tras mover P1 al final; f) desactivada, tras encolar X y quitarla
- **Pasos:** Observar la barra y compararla con la pantalla completa.
- **Resultado esperado:** La barra se ve en todos y los botones son los de la tabla, iguales a los de la pantalla completa. "Siguiente" no se mueve al ocultarse el botón central. Con la cola terminada, está deshabilitado en a), b) y f), y habilitado en c), d) y e).

### QA-07: Abrir la pantalla completa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-06
- **Datos de prueba:** P2 en 1:00 sonando, en pausa y detenida; cola terminada
- **Pasos:** Tocar el título. Volver. Tocar la barra tres veces muy rápido. Volver una vez. Tocar una pista de un álbum y enseguida la barra. Volver una vez.
- **Resultado esperado:** La pantalla completa se abre en menos de 500 ms con la misma pista, posición y estado, sin cortes. Tras los tres toques, y tras tocar la pista y la barra, volver una vez lleva a la biblioteca.

### QA-08: Volver a donde estaba

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Datos de prueba:** a) Música, orden "Título Z→A", lista desplazada; b) un álbum al que se llegó desde un género; c) una búsqueda de "enanitos"; d) "Carpetas fuente"; e) como a), pero abriendo "Cola" desde la pantalla completa y volviendo de las dos
- **Pasos:** Abrir la pantalla completa desde la barra y volver, con el botón de la pantalla y con el del sistema.
- **Resultado esperado:** Se regresa a la misma pantalla, con la misma pestaña, nivel, búsqueda, orden y posición de la lista.

### QA-09: Sin sesión

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-01
- **Datos de prueba:** a) instalación nueva, durante toda la configuración y al llegar a la biblioteca; b) aplicación forzada a cerrar con una cola guardada y abierta de nuevo; c) la sesión pasa a no existir con la barra visible (prueba automatizada); d) cola de una sola pista, que se quita en "Cola" antes de volver a la biblioteca
- **Pasos:** Observar la parte inferior de cada pantalla.
- **Resultado esperado:** En a), b) y d) no hay barra ni espacio vacío. En c) la barra desaparece.

### QA-10: Volver a abrir la aplicación

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Pasos:** Con P2 sonando: 1) ir a la pantalla de inicio, esperar a que suene P3 y volver; 2) salir de la biblioteca con el botón atrás del sistema y abrir la aplicación desde su icono; 3) quitar la aplicación de recientes mientras suena y abrirla de nuevo.
- **Resultado esperado:** En menos de 500 ms desde que se ve la biblioteca, la barra muestra la pista que suena, con su posición y estado reales.

### QA-11: Teclado abierto

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 11, RN-01
- **Pasos:** Con P2 sonando, tocar el campo de búsqueda, escribir "enanitos" y cerrar el teclado sin borrar el texto.
- **Resultado esperado:** La barra no se ve con el teclado abierto. Al cerrarlo reaparece y los resultados siguen en pantalla.

### QA-12: Escaneo en curso

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Pasos:** Con P2 sonando, iniciar un escaneo desde "Carpetas fuente" y tocar la zona de la barra durante el aviso. Recorrer la pantalla con TalkBack durante el aviso. Pausar con unos auriculares antes de que termine.
- **Resultado esperado:** El toque no tiene efecto, TalkBack no llega a la barra y el audio sigue hasta la pausa. Al cerrarse el aviso, la barra muestra P2 y "Reproducir".

### QA-13: Datos ausentes y progreso

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03, RN-05
- **Datos de prueba:** a) S sonando; b) título de 120 caracteres; c) P2 detenida en 1:00; d) cola terminada; e) error transitorio (prueba automatizada)
- **Pasos:** Observar la barra e intentar arrastrar la línea de progreso.
- **Resultado esperado:** a) "♪", "Sin título", "Sin artista" y sin línea de progreso; b) una línea terminada en "…", sin desplazar los botones; c) línea en 1:00; d) y e) línea al inicio. Arrastrar no cambia la posición.

### QA-14: La barra no tapa nada

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** RN-07
- **Pasos:** Con la barra visible, llegar al final de cada pestaña, de un álbum, de unos resultados de búsqueda y de "Carpetas fuente", y tocar los botones de la última fila. Encolar X al final. En "Carpetas fuente", tocar los botones de agregar carpeta y de escanear, y cancelar la selección de carpeta para ver su aviso. Repetir con navegación por gestos y de tres botones.
- **Resultado esperado:** El menú "⋮" se ve por encima de la barra. La última fila y los botones de "Carpetas fuente" se ven y se tocan completos. Los avisos, como "Añadida al final de la cola", se leen enteros, por encima de la barra. La barra no queda bajo la navegación del sistema.

### QA-15: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** Usar los botones y abrir la pantalla completa varias veces. Revisar los datos guardados.
- **Resultado esperado:** Solo cambian la sesión y, si procede, el punto de escucha, igual que desde la pantalla completa.

### QA-16: Accesibilidad

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz
- **Pasos:** Con TalkBack y P2 sonando, recorrer la barra, pausar y abrir la pantalla completa. Repetir con el tamaño de letra máximo del sistema.
- **Resultado esperado:** Se anuncian "Abrir reproductor" con el título y el artista, "Pausar" y "Pista siguiente"; tras pausar, "Reproducir". El progreso no interrumpe la lectura. Con letra máxima, los botones siguen visibles y se pueden tocar.

### QA-17: Cambios hechos en la pantalla "Cola"

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-01, RN-02
- **Pasos:** Con P2 sonando, abrir la pantalla completa desde la barra y después "Cola". Tras cada paso, volver a la biblioteca: 1) quitar P2; 2) pausar y quitar P3; 3) mover P4 al final. Por último, tocar "Siguiente" en la barra.
- **Resultado esperado:** En "Cola" no se ve la barra. En la biblioteca: 1) P3 sonando, con "Pausar"; 2) P4 con "Reproducir", sin sonar; 3) P4 sin cambios. Al tocar "Siguiente", la cola queda terminada en P4, sin botón central y con "Siguiente" deshabilitado.

### QA-18: Pista actual eliminada de la biblioteca

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 9, RN-09
- **Pasos:** Con P2 sonando, borrar su archivo con otra aplicación y volver a escanear desde "Carpetas fuente". Comparar la barra con la pantalla completa. Quitar las demás pistas en "Cola", volver a la biblioteca y tocar "Siguiente" en la barra antes de que P2 termine.
- **Resultado esperado:** Hasta tocar "Siguiente", el audio sigue y la barra se ve con los mismos datos y botones que la pantalla completa. Al tocarlo, la sesión se cierra y la barra desaparece.
