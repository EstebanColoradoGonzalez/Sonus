# Casos de Prueba — Historia #022: Reordenar la cola activa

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
- **Tolerancia de posición:** ±1 segundo.
- **Solo con pruebas automatizadas:** los pasos que encolan desde la biblioteca (QA-06, QA-07, QA-15), que a mano se podrán probar cuando exista US-023; los estados pasajeros (QA-01, QA-02); los cambios de la cola durante el arrastre (QA-11, pasos 2 a 5), y QA-17, QA-18 y QA-24.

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
| Escenario 14 | QA-14 |
| RN-01 | QA-01, QA-02, QA-15, QA-25 |
| RN-02 | QA-04, QA-05, QA-14 |
| RN-03 | QA-01, QA-05 |
| RN-04 | QA-07 |
| RN-05 | QA-01, QA-03 |
| RN-06 | QA-06, QA-16 |
| RN-07 | QA-17 |
| RN-08 | QA-18 |
| RN-09 | QA-19 |
| RN-10 | QA-20 |
| RN-11 | QA-21 |
| RN-12 | QA-22 |
| Interfaz | QA-13, QA-23, QA-24 |

## Casos

### QA-01: Mover una pista que no es la actual

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-03, RN-05
- **Datos de prueba:** Cola A con P2 en 1:00. Cada fila de la tabla del Escenario 1, partiendo de la cola original; repetir la primera con P2 en pausa, detenida, en preparación y en error transitorio
- **Pasos:** Arrastrar la pista desde "≡" y soltarla. Dejar que P2 termine; si está en pausa o detenida, pulsar antes "Reproducir". En preparación o en error, esperar a que se resuelva.
- **Resultado esperado:** La cola queda como indica la tabla en menos de 500 ms. P2 sigue siendo la actual, en la misma posición y estado, sin cortes de audio. Después suena la pista indicada. Los modos no cambian. En preparación, P2 llega a sonar; en error, se omite y suena P5.

### QA-02: Mover la pista actual

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Datos de prueba:** P2 en 1:00. Los tres lugares del Escenario 2; el último, con cada modo de repetición. Repetir el segundo en pausa, detenida, en preparación y en error transitorio
- **Pasos:** Mover P2. Dejar que termine.
- **Resultado esperado:** P2 sigue destacada, en su nuevo lugar, sin cortes ni cambio de posición o estado. Al terminar ocurre lo que indica la tabla. En preparación, P2 llega a sonar; en error, se omite y suena P5.

### QA-03: Saltar sobre el orden nuevo

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-05
- **Datos de prueba:** Cola A con P2 en pausa en 0:02
- **Pasos:** Mover P3 justo antes de P2 y P5 justo después. 1) Pulsar "Siguiente". 2) Repetir desde el inicio y pulsar "Anterior".
- **Resultado esperado:** 1) Suena P5. 2) Suena P3.

### QA-04: Conservar el orden manual al alternar el aleatorio

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-02
- **Datos de prueba:** Cola A con P2 sonando
- **Pasos:** Mover P5 justo después de P2. Activar el aleatorio. Desactivarlo.
- **Resultado esperado:** Al activarlo, P2 queda primera y las demás al azar. Al desactivarlo, la cola es P1, P2, P5, P3, P4 y P2 sigue siendo la actual.

### QA-05: Mover con el aleatorio activo

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-02, RN-03
- **Datos de prueba:** Orden R con P5 sonando
- **Pasos:** Mover P2 justo después de P5. Desactivar el aleatorio.
- **Resultado esperado:** El orden queda P3, P5, P2, P1, P4, sin barajar las demás. Al desactivarlo, queda P1, P2, P3, P4, P5, con P5 como actual.

### QA-06: Mover con la cola terminada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-06
- **Datos de prueba:** Cola A terminada en P5. Cada fila del Escenario 6 con los tres modos de repetición
- **Pasos:** 1) Mover la pista y pulsar "Siguiente" si está habilitado. 2) Repetir la primera fila y pulsar "Anterior".
- **Resultado esperado:** Al mover no suena nada y la cola sigue terminada en P5. 1) "Siguiente" está habilitado o deshabilitado, y reproduce, según la tabla. 2) Suena P5 desde el inicio.

### QA-07: Mover una de varias copias

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7, RN-04
- **Datos de prueba:** Cola P1, P2, P4, P3, P4, P5; repetir con la segunda P4 como actual
- **Pasos:** Mover la primera P4 al principio.
- **Resultado esperado:** La cola queda P4, P1, P2, P3, P4, P5. En la repetición, la destacada sigue siendo la segunda copia.

### QA-08: Mover una pista no reproducible

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 8
- **Datos de prueba:** P4 marcada como "No reproducible", P2 sonando
- **Pasos:** Mover P4 justo después de P2. Dejar que P2 termine.
- **Resultado esperado:** P4 conserva el texto "No reproducible" en su nuevo lugar. Se omite y suena P3.

### QA-09: Mover en una cola larga

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:** Cola de 500 pistas
- **Pasos:** 1) Arrastrar la primera hasta el borde inferior, mantenerla hasta llegar al final y soltarla. 2) Llevarla de vuelta al principio.
- **Resultado esperado:** La lista se desplaza hasta el extremo en ambos sentidos. La pista queda última y después primera. Al soltar, la lista no se desplaza. La interfaz no se bloquea.

### QA-10: Soltar en el mismo lugar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:** 1) Cola A con P2 sonando. 2) Cola terminada en P5 con P2 después, porque el aleatorio cambió con la cola ya terminada, y repetición desactivada
- **Pasos:** Arrastrar P3 a otro lugar y, sin soltarla, devolverla al suyo. Soltarla.
- **Resultado esperado:** El orden y la cola guardada no cambian. En 2), "Siguiente" sigue deshabilitado.

### QA-11: La cola cambia durante el arrastre

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Datos de prueba:** Cola A con P2 sonando y P4 en arrastre
- **Pasos:** Durante el arrastre: 1) dejar que P2 termine; 2) eliminar P5 de la biblioteca; 3) eliminar P4 de la biblioteca; 4) cambiar el aleatorio con una orden externa; 5) cerrar la sesión. Cada paso parte del estado inicial.
- **Resultado esperado:** 1) El arrastre sigue y se destaca P3. Al soltar P4 al principio, la cola queda P4, P1, P2, P3, P5, con P3 sonando. 2), 3) y 4) El arrastre se cancela y se ve la cola vigente, sin aviso; levantar el dedo no cambia nada. 5) Se ve "La cola está vacía".

### QA-12: Interrumpir el arrastre

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Datos de prueba:** Cola A con P4 en arrastre sobre P1
- **Pasos:** Sin soltarla: 1) volver atrás; 2) girar el dispositivo; 3) pasar a otra aplicación. Regresar a "Cola".
- **Resultado esperado:** En los tres casos la cola sigue siendo P1, P2, P3, P4, P5.

### QA-13: Mover con el lector de pantalla

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 13, Interfaz
- **Datos de prueba:** Cola A con el lector de pantalla activo
- **Pasos:** 1) Elegir "Subir" en P3. 2) Elegir "Bajar" en P3 dos veces seguidas. 3) Revisar las acciones de la primera y la última.
- **Resultado esperado:** 1) Queda P1, P3, P2, P4, P5 y se anuncia "Movida al lugar 2 de 5". 2) Queda P1, P2, P4, P3, P5 y el último anuncio es "Movida al lugar 4 de 5". 3) La primera no ofrece "Subir" ni la última "Bajar". "≡" no se anuncia por separado.

### QA-14: Guardar el orden

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 14, RN-02
- **Datos de prueba:** 1) QA-04 después de mover. 2) QA-05 después de mover
- **Pasos:** Esperar 1 segundo. Forzar el cierre. Revisar la cola guardada.
- **Resultado esperado:** 1) Los dos órdenes son P1, P2, P5, P3, P4 y la actual es P2. 2) El de reproducción es P3, P5, P2, P1, P4, el original P1, P2, P3, P4, P5 y la actual es P5. No hay lugares repetidos ni huecos.

### QA-15: Mover no cambia los puntos de escucha

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Datos de prueba:** Cola P1, Z, P2 con P1 sonando
- **Pasos:** Mover Z al final. Pulsar "Siguiente" dos veces, esperando a que suene cada pista.
- **Resultado esperado:** Al mover, el punto de Z sigue en 40:00. Suena P2 y después Z desde 40:00.

### QA-16: Cola terminada con pistas ya presentes después de la actual

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Datos de prueba:** Repetición desactivada. 1) Orden R terminado en P2; se desactiva el aleatorio, y quedan P3, P4 y P5 después de P2. 2) Cola A terminada en P5, con P2 "No reproducible"
- **Pasos:** 1) Mover P5 al principio y pulsar "Siguiente". 2) Mover P2 al final.
- **Resultado esperado:** 1) "Siguiente" se habilita y suena P3. 2) "Siguiente" queda deshabilitado.

### QA-17: Mover con toques pendientes

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Datos de prueba:** Cola A con P1 sonando
- **Pasos:** Pulsar "Siguiente" dos veces y, antes de que se resuelvan, aplicar el movimiento de P5 justo después de P1.
- **Resultado esperado:** Los toques se cuentan desde P1 sobre P1, P5, P2, P3, P4: suena P2.

### QA-18: Mover durante una racha de fallos

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** "Toda la cola". P2 y P3 no llegan a cargar, aunque la biblioteca las da por disponibles. P1 termina, P2 falla y P3 se está preparando
- **Pasos:** Mover P2 justo después de P3.
- **Resultado esperado:** Cuando P3 falla, P2 no se reintenta y suena P4.

### QA-19: El orden se aplica al soltar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-09
- **Datos de prueba:** Cola A con P2 a 5 segundos del final
- **Pasos:** Arrastrar P5 justo después de P2 y mantenerla sin soltar hasta que P2 termine. Soltarla.
- **Resultado esperado:** Al terminar P2 suena P3. Al soltar, la cola queda P1, P2, P5, P3, P4, con P3 sonando sin interrupción.

### QA-20: Un arrastre a la vez

- **Tipo:** Negativo
- **Prioridad:** Baja
- **Cubre:** RN-10
- **Pasos:** Mientras se arrastra P4 con un dedo, tocar con otro el "✕" de P1 y arrastrar el "≡" de P2. Soltar P4 al final.
- **Resultado esperado:** Solo se mueve P4: la cola queda P1, P2, P3, P5, P4.

### QA-21: La pista actual ya no está en la biblioteca

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-11
- **Datos de prueba:** Cola P1, P2, P3, P4 con P2 sonando; P2 se elimina de la biblioteca
- **Pasos:** 1) Mover P4 al principio y dejar que P2 termine. 2) Repetir desde el inicio, soltando P4 entre P1 y P3. 3) Repetir 2) en pausa y detenida, y pulsar "Reproducir". 4) Con P2 terminada como última de la cola P1, P3, P4, P2, mover P1 al final y pulsar "Siguiente".
- **Resultado esperado:** Mover no interrumpe P2 y ninguna fila se destaca. 1) La lista queda P4, P1, P3 y después suena P3. 2) La lista queda P1, P4, P3 y después suena P4. 3) El estado no cambia al mover. 4) La lista queda P3, P4, P1 y "Siguiente" reproduce P1.

### QA-22: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-12
- **Pasos:** Mover varias pistas. Revisar los datos guardados.
- **Resultado esperado:** Solo está el orden vigente de la cola. No hay registro de movimientos ni órdenes anteriores.

### QA-23: Controles y gesto

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz
- **Datos de prueba:** Cola A; después, una cola de una sola pista
- **Pasos:** 1) Deslizar desde el título de una fila. 2) Deslizar desde "≡", sin pulsación larga. 3) Soltar por encima de la primera fila. 4) Ver la cola de una pista.
- **Resultado esperado:** 1) No se mueve ninguna pista. 2) La fila sigue al dedo, elevada, y las demás se apartan. 3) La pista queda primera, sin aviso en pantalla. 4) No hay "≡".

### QA-24: Movimiento sobre una cola que ya cambió

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Interfaz
- **Datos de prueba:** Cola A; P5 sale de la cola entre soltar P4 y aplicar el movimiento
- **Pasos:** Soltar P4 al principio.
- **Resultado esperado:** El movimiento se descarta sin aviso. La lista muestra P1, P2, P3, P4 y la reproducción no cambia.

### QA-25: Punto de escucha protegido después de mover

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Datos de prueba:** Cola P1, Z, P2 con Z sonando en 40:00
- **Pasos:** Pulsar "Anterior", que reinicia Z. Mover P1 al final. A los 3 segundos o menos del reinicio, pulsar "Siguiente".
- **Resultado esperado:** Suena P2 y el punto guardado de Z sigue en 40:00, como en US-015 (Escenario 13).
