# Casos de Prueba — Historia #021: Remover una pista de la cola activa

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes, en su orden original:

| Pista | Título | Duración |
|---|---|---|
| P1 | Lamento Boliviano | 3:42 |
| P2 | Mi Primer Día Sin Ti | 4:05 |
| P3 | Eterna Soledad | 4:20 |
| P4 | Mejor No Hablemos de Amor | 3:55 |
| P5 | Big Bang | 3:30 |

- **X:** "De Música Ligera", música, 3:33. **Z:** "Historia del Rock, episodio 1", podcast de 1:02:09 con punto guardado en 40:00.
- **Orden R:** P3, P5, P1, P4, P2, con el aleatorio activo. En las pruebas automatizadas se fija el azar.
- **Pista dañada:** la biblioteca la da por disponible, pero no llega a cargar.
- **Tolerancia de posición:** ±1 segundo.
- **Pruebas a mano:** los casos que encolan desde la biblioteca y vuelven a "Cola" (QA-04, QA-09, QA-18) se comprueban con pruebas automatizadas. A mano solo se podrán probar cuando exista US-023.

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
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11 |
| Escenario 12 | QA-12 |
| Escenario 13 | QA-13 |
| RN-01 | QA-04 |
| RN-02 | QA-04 |
| RN-03 | QA-08, QA-13 |
| RN-04 | QA-08, QA-10 |
| RN-05 | QA-05, QA-06, QA-11 |
| RN-06 | QA-14 |
| RN-07 | QA-06, QA-15 |
| RN-08 | QA-10 |
| RN-09 | QA-16 |
| RN-10 | QA-17 |
| RN-11 | QA-18 |
| RN-12 | QA-19 |
| Interfaz | QA-01, QA-20 |

## Casos

### QA-01: Abrir la cola

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, Interfaz
- **Datos de prueba:** Cola A con P3 sonando; repetir con una cola de 500 pistas y la 300 como actual
- **Pasos:** Tocar "Cola". Tocar una fila fuera de "✕". Volver.
- **Resultado esperado:** En menos de 500 ms se ve la cola completa en orden, con la actual destacada, con el texto "Pista actual" y visible sin desplazarse. Tocar la fila no hace nada. El audio no se interrumpe.

### QA-02: La vista refleja los cambios

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 2
- **Pasos:** Con "Cola" abierta y P2 sonando: 1) dejar que termine P2; 2) pulsar "Siguiente" en la notificación; 3) eliminar P5 de la biblioteca con un escaneo; 4) activar el aleatorio con una orden externa a la pantalla. El paso 4 se comprueba con pruebas automatizadas.
- **Resultado esperado:** 1) se destaca P3; 2) se destaca P4; 3) P5 desaparece; 4) la lista muestra el orden barajado. Cada cambio se ve en menos de 500 ms y la lista no se desplaza sola.

### QA-03: Quitar una pista que no es la actual

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Datos de prueba:** P2 en 1:00; quitar P1, P3 o P5, en cada estado: sonando, preparándose, en error transitorio, en pausa, detenida
- **Pasos:** Quitar la pista. Reproducir, si no sonaba, y pasar de P2.
- **Resultado esperado:** Aviso "Quitada de la cola" en menos de 500 ms. El audio no se corta y la posición y el estado no cambian. Después de P2 suena P3, P4 o P3, respectivamente.

### QA-04: Quitar una copia

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-01, RN-02
- **Datos de prueba:** Cola P1, P2, P4, P3, P4, P5, con P2 sonando. Variante: la primera P4 es la actual
- **Pasos:** Quitar la primera P4. Buscar P4 en la biblioteca y encolarla al final.
- **Resultado esperado:** Queda P1, P2, P3, P4, P5. En la variante suena P3. P4 sigue en la biblioteca, su archivo existe y se puede encolar.

### QA-05: Quitar la pista actual con otra después

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-05
- **Datos de prueba:** P2 en 1:00: sonando, preparándose, en error transitorio, en pausa y detenida
- **Pasos:** Quitar P2. En pausa y detenida, tocar "Reproducir" después.
- **Resultado esperado:** Queda P1, P3, P4, P5 con P3 como actual en 0:00. En los tres primeros estados, suena en menos de 1 segundo. En pausa y detenida, no se oye nada y el estado se conserva; "Reproducir" inicia P3.

### QA-06: Quitar la pista actual siendo la última

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-05, RN-07
- **Datos de prueba:** P5 sonando, en pausa y detenida, con cada modo de repetición
- **Pasos:** Quitar P5. Con la cola terminada, tocar "Anterior".
- **Resultado esperado:** Con "Toda la cola", P1 es la actual y conserva el estado. En los otros modos no suena nada, se muestra "Detenido" con P4, sin "Reproducir", y "Anterior" reproduce P4 desde 0:00.

### QA-07: Quitar la pista que se repite

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Pasos:** Con P2 sonando y "Una pista", quitar P2 y dejar que termine la siguiente.
- **Resultado esperado:** Suena P3 y, al terminar, vuelve a sonar. El modo sigue en "Una pista".

### QA-08: Quitar con el aleatorio activo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-03, RN-04
- **Datos de prueba:** Orden R, P5 sonando; quitar P1 o P5
- **Pasos:** Quitar la pista. Desactivar el aleatorio.
- **Resultado esperado:** Al quitar P1: P3, P5, P4, P2 y sigue P5; después, P2, P3, P4, P5. Al quitar P5: P3, P1, P4, P2 y suena P1; después, P1, P2, P3, P4. El aleatorio sigue activo hasta que se desactiva.

### QA-09: Quitar con la cola terminada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:** Cola terminada en P5, en cada fila de la tabla del Escenario 9
- **Pasos:** Quitar la pista indicada y comprobar "Siguiente", "Anterior" y "Reproducir".
- **Resultado esperado:** Nunca suena nada al quitar. La pista actual y el estado son los de la tabla. Al quitar X con la repetición desactivada, "Siguiente" se deshabilita. Al quitar P5 con X encolada, "Reproducir" aparece e inicia X. Con P2 después de P5, inicia P2.

### QA-10: Vaciar la cola

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-04, RN-08
- **Datos de prueba:** Cola con solo P1: sonando, en pausa, detenida y terminada; con cada modo de repetición
- **Pasos:** Quitar P1. Volver. Encolar X desde la biblioteca. Reproducir el álbum "Big Bang".
- **Resultado esperado:** El audio para y los controles del sistema desaparecen. Se ven "La cola está vacía" y el aviso. Al volver se muestra "Inactivo", sin controles ni "Cola". Encolar muestra "Reproduce algo primero para poder añadir pistas a la cola". El álbum suena con normalidad y con el mismo modo de repetición.

### QA-11: Pistas no reproducibles

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-05
- **Datos de prueba:** a) P3 marcada "No reproducible"; b) P3 dañada. P2 sonando, en pausa y detenida
- **Pasos:** Abrir la cola y quitar P2. Aparte, en a), quitar P3 en lugar de P2.
- **Resultado esperado:** En a), P3 muestra "No reproducible". Al quitar P2, en a) y b), P4 pasa a ser la actual y conserva el estado. Con P3 dañada y la sesión detenida, se muestra P3 y "Reproducir" inicia P4. Al quitar P3, sale de la cola y P2 no se altera.

### QA-12: Sin sesión

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Pasos:** Publicar un estado sin sesión, con una cola guardada de una vez anterior, y ver la pantalla de reproducción completa.
- **Resultado esperado:** "Cola" no aparece. En los demás estados (sonando, en pausa, preparando, error, detenida, terminada) sí aparece.

### QA-13: La cola reducida se guarda

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-03
- **Datos de prueba:** a) orden R, quitar P1 con P5 actual; b) orden R, quitar P5, que es la actual; c) quitar la única pista
- **Pasos:** Quitar, esperar 1 segundo, forzar el cierre y consultar los datos guardados.
- **Resultado esperado:** Los dos órdenes son los del Escenario 8, contiguos desde 0 y sin repetidos. La sesión señala P5 en a) y P1 en b). En c) la cola está vacía y la sesión no señala ninguna pista.

### QA-14: Puntos de escucha de los podcasts

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-06
- **Datos de prueba:** a) Z sonando en 50:00, quitar Z; b) P1 sonando y Z después, quitar P1; c) P1 sonando y Z después, quitar Z; d) cola terminada en Z, quitar Z
- **Resultado esperado:** a) el punto guardado de Z es 50:00; b) Z suena desde 40:00; c) y d) el punto de Z sigue en 40:00.
- **Pasos:** Quitar la pista indicada y consultar el punto guardado de Z.

### QA-15: No queda ninguna pista reproducible

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Datos de prueba:** Cola N1, P1, N2, con N1 y N2 "No reproducible"; P1 sonando, con cada modo de repetición
- **Pasos:** Quitar P1.
- **Resultado esperado:** La cola queda terminada y señala N1. No suena nada y la lista muestra N1 y N2.

### QA-16: Quitar con toques pendientes

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-09
- **Datos de prueba:** P1 sonando, dos toques de "Siguiente" y, antes de que se resuelvan, quitar a) P2; b) P1
- **Pasos:** Hacer los toques desde los controles del sistema con "Cola" abierta y quitar la pista. Se comprueba con pruebas automatizadas.
- **Resultado esperado:** a) suena P4; b) suena P2.

### QA-17: Toques repetidos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-10
- **Pasos:** 1) Dos toques en "✕" de P3 separados por menos de 300 ms. 2) Enviar dos veces la orden de quitar el mismo lugar. 3) Quitar P4 y después P5, con toques separados por más de 300 ms.
- **Resultado esperado:** 1) y 2) solo sale una pista y hay un solo aviso. 3) salen las dos y el segundo aviso reemplaza al primero.

### QA-18: La pista actual se eliminó de la biblioteca

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-11
- **Datos de prueba:** P2 sonando, en pausa y detenida; cada modo de repetición
- **Pasos:** Eliminar P2 de la biblioteca. Abrir la cola y quitar las demás. Con P2 sonando, y por separado: a) dejar que termine; b) "Siguiente"; c) "Anterior"; d) "Detener"; e) encolar X.
- **Resultado esperado:** P2 no aparece en la lista, ninguna fila se destaca y su estado no cambia al quitar las demás. Al quitar todas se ve "La cola está vacía". De a) a d) la sesión se cierra, en cualquier modo. En e) X se añade a la cola. En pausa la sesión sigue; detenida, se cierra al quitar la última.

### QA-19: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-12
- **Pasos:** Quitar varias pistas y revisar los datos guardados.
- **Resultado esperado:** Solo cambian la cola, la sesión y, si procede, el punto de escucha. No hay registro de lo quitado.

### QA-20: Accesibilidad y textos

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz
- **Datos de prueba:** Una pista con título, y otra sin título ni artista
- **Pasos:** Recorrer la cola con TalkBack y quitar una pista.
- **Resultado esperado:** Se anuncia "Quitar de la cola" con el título, o con "Sin título". Se anuncian la pista actual y el aviso. La pista sin datos muestra "Sin título" y "Sin artista". Durante la carga nunca aparece "La cola está vacía".
