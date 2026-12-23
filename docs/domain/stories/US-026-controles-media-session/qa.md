# Casos de Prueba — Historia #026: Comandos de transporte desde notificación y pantalla de bloqueo

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, aplicación en segundo plano y notificación desplegada, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **E:** podcast de 60:00, con punto de escucha en 20:00.
- **Dispositivos:** uno con Android 13 o posterior, preferiblemente con HyperOS, y otro con Android 12 o anterior.
- **Control externo:** aplicación de prueba que se conecta a la sesión de medios y envía órdenes.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-21 |
| Escenario 2 | QA-02, QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05, QA-07 |
| Escenario 5 | QA-06, QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09, QA-10 |
| Escenario 8 | QA-11 |
| Escenario 9 | QA-12 |
| Escenario 10 | QA-13, QA-22 |
| Escenario 11 | QA-14, QA-15, QA-20 |
| RN-01 | QA-02, QA-03, QA-14 |
| RN-02 | QA-16 |
| RN-03 | QA-04, QA-09, QA-10, QA-17 |
| RN-04 | QA-07, QA-21 |
| RN-05 | QA-11, QA-14, QA-15, QA-20 |
| RN-06 | QA-11 |
| RN-07 | QA-01, QA-18 |
| RN-08 | QA-19 |

## Casos

### QA-01: Reproducir y pausar con la pantalla bloqueada

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-07
- **Pasos:** Con P2 sonando en 1:14, bloquear el dispositivo. Pulsar "Pausar", esperar 10 segundos y pulsar "Reproducir". Repetir desde la notificación.
- **Resultado esperado:** El audio se pausa y continúa desde el mismo punto. El botón cambia en menos de 500 ms. No se pide desbloquear ni se abre Sonus.

### QA-02: Siguiente y anterior

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Pasos:** Con P2 en 1:14: "Anterior"; antes de 3 segundos, "Anterior"; "Siguiente" tres veces rápidas; pausar y "Siguiente".
- **Resultado esperado:** P2 se reinicia; suena P1; suena P4, sin oírse P2 ni P3; suena P5, aunque estaba en pausa.

### QA-03: Podcast desde la notificación

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Datos de prueba:** Cola con E y otro podcast sin punto
- **Pasos:** Reproducir E, que empieza en 20:00. En 21:00, pulsar "Siguiente" en la notificación. A los 2 segundos, pulsar "Anterior".
- **Resultado esperado:** E vuelve a sonar desde 21:00, aproximadamente.

### QA-04: Mover la barra

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03
- **Pasos:** Mover la barra a 2:00 con P2 sonando; repetir en pausa; llevarla al final sonando. Dejar que la cola termine e intentar moverla. Intentarlo también mientras se prepara una pista y en un archivo que no permite buscar.
- **Resultado esperado:** Suena desde 2:00; sigue en pausa en 2:00; pasa a P3. Con la cola terminada no cambia nada y la barra muestra 0:00. En los otros dos intentos tampoco cambia nada.

### QA-05: Aleatorio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4
- **Pasos:** Con P3 sonando, pulsar "Aleatorio" en la notificación y abrir "Cola". Volver a pulsarlo desde la pantalla de bloqueo. Repetir en pausa.
- **Resultado esperado:** El audio no se corta. Primero, P3 encabeza la cola y las demás la siguen al azar; después, la cola vuelve a P1 a P5 con P3 como actual. El icono cambia en menos de 500 ms cada vez. En pausa ocurre lo mismo, sin que suene nada.

### QA-06: Repetición

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Pasos:** Con P5 sonando, pulsar "Repetición" tres veces, con una pausa entre ellas. Pulsarla una vez más y dejar que P5 termine.
- **Resultado esperado:** El icono pasa a toda la cola, una pista y desactivada, en menos de 500 ms, sin cortar el audio. Al terminar P5 con "Toda la cola", suena P1.

### QA-07: Toques rápidos en los modos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 4, Escenario 5, RN-04
- **Pasos:** Pulsar "Aleatorio" dos veces y "Repetición" dos veces, lo más rápido posible.
- **Resultado esperado:** El aleatorio queda desactivado y la repetición en "una pista", en la notificación y en la pantalla.

### QA-08: Mismo estado en todas partes

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 6
- **Pasos:** Con Sonus en pantalla, pausar, activar el aleatorio y elegir "Toda la cola"; mirar la notificación. Deshacer los tres cambios desde la notificación y mirar la pantalla.
- **Resultado esperado:** Ambas muestran el mismo estado en menos de 500 ms tras cada cambio. La barra inferior muestra la pausa y la reproducción.

### QA-09: Cola terminada sin nada que siga

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-03
- **Pasos:** Dejar que P5 termine y mirar la notificación. Pulsar "Anterior".
- **Resultado esperado:** "Reproducir" y "Siguiente" no aparecen o están deshabilitados; los otros tres botones funcionan. "Anterior" hace sonar P5 desde 0:00 y los botones vuelven.

### QA-10: Cola terminada que puede seguir

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-03
- **Datos de prueba:** (a) elegir "Toda la cola" en la notificación; (b) encolar P1 al final; (c) mover P1 después de P5 en "Cola"
- **Pasos:** Con la cola terminada en P5, hacer cada variante por separado, mirar la notificación y pulsar "Siguiente". En (a), antes de pulsarlo, volver a "desactivada" y elegir otra vez "Toda la cola".
- **Resultado esperado:** "Siguiente" aparece en los tres casos y hace sonar P1. En (a), desaparece con la repetición desactivada. Al sonar P1, aparece "Pausar".

### QA-11: Auriculares con un botón

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-05, RN-06
- **Datos de prueba:** Auriculares con cable y un botón, y auriculares Bluetooth que envían sus propias órdenes
- **Pasos:** Con P2 sonando: un toque; otro toque; dos toques seguidos; tres toques seguidos. Con los Bluetooth, usar su gesto de "Anterior" y, si lo tienen, el de avance rápido. Repetir los dos y los tres toques partiendo de P2 en pausa.
- **Resultado esperado:** Se pausa; continúa; suena P3; suena P4 y queda en pausa. Con los Bluetooth se aplica "Anterior" y se ignora el avance rápido. Desde la pausa, dos toques hacen sonar P3; tres, llevan a P3 y la dejan en pausa.

### QA-12: Auriculares con la sesión detenida

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 9
- **Pasos:** Detener P2 en 1:14 desde la pantalla, sin cerrar Sonus, y pulsar "Reproducir" en los auriculares. Repetir con "Siguiente" y con "Anterior".
- **Resultado esperado:** Al detener no hay notificación. P2 continúa desde 1:14; con "Siguiente" suena P3; con "Anterior", P2 desde 0:00. En los tres casos la notificación reaparece.

### QA-13: Órdenes sin efecto

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Datos de prueba:** (a) cola terminada en P5; (b) sin sesión, tras quitar la única pista de la cola
- **Pasos:** En cada caso, enviar "Reproducir" y "Siguiente" desde los auriculares y esperar 30 segundos.
- **Resultado esperado:** No suena nada, no hay errores y Sonus no se cierra. En (a), la pista sigue siendo P5 en 0:00 y la cola sigue terminada.

### QA-14: Órdenes externas permitidas

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-01, RN-05
- **Pasos:** Con P2 sonando, enviar desde el control externo: pausar, reproducir, siguiente, anterior, buscar 2:00, fijar el aleatorio activado dos veces, fijar "una pista", reproducir de nuevo mientras suena y detener.
- **Resultado esperado:** Cada orden da el mismo resultado que en la pantalla. Fijar por segunda vez el aleatorio no cambia el orden de la cola, y reproducir mientras suena no cambia nada.

### QA-15: Órdenes externas no permitidas

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-05
- **Pasos:** Con P2 sonando, enviar desde el control externo: vaciar la cola, añadir una pista, reproducir otro contenido, saltar a P5, avanzar unos segundos, velocidad 2x y volumen de Sonus a 0. Después, usar la notificación, los auriculares y las teclas de volumen.
- **Resultado esperado:** P2 sigue sonando igual, y la cola y la sesión guardada no cambian. La notificación, los auriculares y las teclas de volumen siguen funcionando.

### QA-16: Botones visibles

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** RN-02
- **Pasos:** Con P2 sonando, mirar la notificación, contraída y desplegada, y la pantalla de bloqueo en los dos dispositivos. Recorrer los botones con el lector de pantalla y cambiar los modos.
- **Resultado esperado:** Desplegada, muestra los cinco botones, si el fabricante no los limita; si no caben, se mantienen "Anterior", "Pausar" y "Siguiente". No hay "Detener". Cada modo tiene un icono distinto y se lee como indica la historia.

### QA-17: Botón mientras se prepara una pista

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Datos de prueba:** Cola A con los archivos de P3 y P4 dañados después del escaneo
- **Pasos:** Con P2 en pausa, pulsar "Siguiente" y observar los botones. Con una prueba automatizada, pausar antes de que P5 esté lista.
- **Resultado esperado:** Se ofrece "Pausar" desde que empieza a prepararse la pista. En la prueba automatizada no llega a sonar nada y la sesión queda en pausa en P5, en 0:00.

### QA-18: Contenido oculto y desbloqueo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Con bloqueo por PIN, tocar la notificación fuera de sus botones. Después, ocultar en los ajustes de Android el contenido de las notificaciones y volver a bloquear.
- **Resultado esperado:** Android pide el PIN antes de abrir la reproducción completa. Con el contenido oculto, se ve lo que permita Android y Sonus no muestra errores.

### QA-19: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** Usar todos los controles y el control externo, y revisar los datos guardados por Sonus.
- **Resultado esperado:** Solo cambian la sesión, los modos, el orden de la cola y el punto de escucha. No hay registros de uso ni de dispositivos.

### QA-20: Órdenes directas de otra aplicación

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-05
- **Pasos:** Con P2 sonando, enviar al servicio de Sonus desde otra aplicación, sin usar la sesión de medios, las órdenes internas de encolar, quitar y mover una pista, y de reproducir la cola guardada.
- **Resultado esperado:** P2 sigue sonando igual, y la cola y la sesión guardada no cambian. Las mismas acciones desde la pantalla de Sonus siguen funcionando.

### QA-21: Dos toques rápidos en "Pausar"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-04
- **Datos de prueba:** Los dos dispositivos
- **Pasos:** Con P2 sonando, pulsar dos veces, lo más rápido posible, el botón central de la notificación. Repetir en pausa.
- **Resultado esperado:** P2 sigue sonando; en la repetición, sigue en pausa. No cambia de pista.

### QA-22: Botones de modo tras cerrarse Sonus

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:** Dispositivo con Android 12 o anterior
- **Pasos:** Pausar P2, forzar que Android cierre el proceso y, si la notificación sigue visible, pulsar "Aleatorio". Repetir con "Repetición".
- **Resultado esperado:** No suena nada, la notificación se retira y no aparece ningún error, tampoco en los 30 segundos siguientes.
