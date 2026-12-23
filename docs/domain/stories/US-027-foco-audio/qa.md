# Casos de Prueba — Historia #027: Gestión activa del foco de audio

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, y P2 sonando en 1:14, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **E:** podcast de 60:00, marcado en los datos de prueba.
- **Aplicación de audio de prueba:** pide el audio a Android como interrupción breve, temporal o definitiva, y lo suelta cuando se le indica. Cede el audio si otra lo pide.
- **Llamada:** real o simulada en el emulador. Android rechaza el audio a las demás aplicaciones mientras dura.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-02 |
| Escenario 2 | QA-03, QA-04 |
| Escenario 3 | QA-04, QA-05 |
| Escenario 4 | QA-06 |
| Escenario 5 | QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09 |
| Escenario 8 | QA-10, QA-11, QA-12 |
| Escenario 9 | QA-13, QA-14 |
| Escenario 10 | QA-15 |
| Escenario 11 | QA-16 |
| Escenario 12 | QA-17 |
| RN-01 | QA-01, QA-03 |
| RN-02 | QA-01, QA-02 |
| RN-03 | QA-04, QA-05 |
| RN-04 | QA-05, QA-06, QA-08, QA-10, QA-14 |
| RN-05 | QA-09, QA-13, QA-14 |
| RN-06 | QA-10, QA-11 |
| RN-07 | QA-06, QA-10, QA-12 |
| RN-08 | QA-17, QA-18 |
| RN-09 | QA-19 |
| RN-10 | QA-20 |

## Casos

### QA-01: Bajar y restaurar el volumen

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02
- **Pasos:** Iniciar una interrupción breve de 5 segundos y terminarla. Leer la sesión guardada antes y durante la interrupción. Repetir con E sonando.
- **Resultado esperado:** La pista sigue sonando, claramente más baja, y recupera el volumen. El estado es "Reproduciendo" todo el tiempo y el volumen del dispositivo y la sesión guardada no cambian. E se comporta igual.

### QA-02: Volumen reducido prolongado

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 1, RN-02
- **Pasos:** Con P2 en 3:50, iniciar una interrupción breve y mantenerla 3 minutos.
- **Resultado esperado:** P3 empieza sola, también a volumen reducido, y no se pausa a los 2 minutos. Al terminar la interrupción recupera el volumen.

### QA-03: Llamada corta

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-01
- **Pasos:** Recibir una llamada, atenderla y colgar a los 30 segundos. Repetir rechazándola.
- **Resultado esperado:** P2 calla al empezar a sonar la llamada y no se oye durante ella. Al terminar continúa sola desde 1:14 en menos de 1 segundo.

### QA-04: Límite de 2 minutos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 2, Escenario 3, RN-03
- **Datos de prueba:** Interrupciones temporales de 1:59, 2:00 y 2:01, con reloj simulado
- **Pasos:** Terminar cada interrupción en el momento indicado.
- **Resultado esperado:** Continúa sola con 1:59 y con 2:00. Con 2:01 queda en pausa en 1:14 y no suena.

### QA-05: Interrupciones seguidas y pantalla apagada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03, RN-04
- **Pasos:** (a) Interrupción temporal de 1:30 y, antes de que Sonus vuelva a sonar, otra de 1:00. (b) Interrupción de 1:30, dejar que P2 suene 5 segundos y otra de 1:30. (c) Interrupción de 3 minutos con la pantalla apagada; leer la sesión y los bloqueos de activación a los 2:10. (d) Interrupción breve y, sin que termine, una temporal de 30 segundos; durante ella, otra breve.
- **Resultado esperado:** (a) Queda en pausa a los 2 minutos de la primera y no continúa. (b) Continúa las dos veces. (c) A los 2:10 ya está en pausa y Sonus no mantiene activo el procesador; al terminar no suena, y "Reproducir" continúa desde 1:14. (d) Baja el volumen, calla y espera; la segunda breve no cambia nada, y continúa sola al terminar la temporal.

### QA-06: Otra aplicación de música

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-04, RN-07
- **Pasos:** Reproducir música en otra aplicación, detenerla a los 10 segundos y cerrarla. Repetir cuando Sonus ya está en espera por una interrupción temporal.
- **Resultado esperado:** En los dos casos Sonus queda "En pausa" en 1:14, con "Reproducir", y no vuelve a sonar solo. No aparece ningún aviso.

### QA-07: Qué se ve durante la espera

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Pasos:** Iniciar una interrupción temporal y mirar la reproducción completa, la barra inferior, la notificación y la pantalla de bloqueo. Esperar a que se supere el límite.
- **Resultado esperado:** En menos de 500 ms, la reproducción completa muestra "Interrumpido por otra aplicación", no "Preparando…". Todas ofrecen "Pausar" y el progreso no avanza. En la reproducción completa están habilitados "Anterior", "Siguiente", "Detener", el aleatorio y la repetición. Tras el límite, "En pausa" y "Reproducir".

### QA-08: Evitar que continúe

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-04
- **Datos de prueba:** (a) "Pausar" en la pantalla; (b) "Pausar" en la notificación; (c) "Detener" en la pantalla; (d) desconectar los auriculares; (e) descartar la notificación, si Android lo permite
- **Pasos:** Durante una interrupción temporal, hacer cada variante por separado y terminar la interrupción a los 30 segundos.
- **Resultado esperado:** No suena nada. Queda en pausa en (a), (b) y (d), y detenida en (c) y (e), siempre en 1:14.

### QA-09: Recuperar el audio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-05
- **Pasos:** Con la aplicación de prueba sonando como interrupción temporal: (a) "Siguiente"; (b) "Anterior"; (c) tocar P4 en el álbum; (d) "Reproducir en aleatorio"; (e) "Pausar" y después "Reproducir". (f) enviar "Reproducir" desde un control externo durante la espera. Repetir (e) tras una interrupción definitiva.
- **Resultado esperado:** La aplicación de prueba calla y suena P3; P2 desde 0:00; P4; una pista del álbum; y P2 desde 1:14 en (e) y (f). No aparece ningún aviso.

### QA-10: Reproducir durante una llamada

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-04, RN-06, RN-07
- **Pasos:** Con P2 en espera por una llamada, pulsar "Siguiente" en la reproducción completa. Después, "Reproducir". Colgar antes de 2 minutos. Leer la sesión guardada y mirar la notificación tras cada orden. Repetir tocando P4 en la biblioteca, y con E sonando en 40:00 y "Siguiente".
- **Resultado esperado:** No suena nada. Con "Siguiente" queda P3 en pausa en 0:00; con el toque, P4. Cada orden muestra "No se puede reproducir ahora: otra aplicación está usando el audio" en la pantalla donde se dio. La sesión guardada está en pausa en esa pista y en 0:00, y la notificación muestra la misma pista con "Reproducir". El punto de escucha de E es 40:00. Al colgar no suena nada.

### QA-11: Orden rechazada con la sesión detenida o la cola agotada

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 8, RN-06
- **Pasos:** Durante una llamada: (a) con P2 detenida en 1:14, pulsar "Reproducir"; (b) con P5 en espera, pulsar "Siguiente".
- **Resultado esperado:** (a) P2 queda en pausa en 1:14, aparece el aviso y no hay notificación. (b) La cola queda terminada, sin aviso. Al colgar no suena nada.

### QA-12: Cuándo aparece el aviso

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 8, RN-07
- **Pasos:** Durante una llamada, pulsar "Siguiente" tres veces rápidas en la reproducción completa. Pulsar "Reproducir" en la barra inferior, en la biblioteca y en "Carpetas fuente". Después, "Reproducir" en la notificación y en los auriculares, y abrir Sonus. Recorrer el primer aviso con el lector de pantalla.
- **Resultado esperado:** Los tres toques muestran un solo aviso, que el lector anuncia, y dejan P5 en pausa. Desde la barra inferior aparece en cada pantalla, por encima de la barra. Las órdenes de la notificación y los auriculares no muestran ninguno, tampoco al abrir Sonus.

### QA-13: Cambios durante la espera

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-05
- **Pasos:** En una interrupción temporal de la aplicación de prueba, mover la barra a 2:00, activar y desactivar el aleatorio, cambiar la repetición, encolar P1 y mover P4. Terminar la interrupción a los 60 segundos. Repetir terminándola a los 2:30.
- **Resultado esperado:** Ningún cambio hace sonar a Sonus ni callar a la otra aplicación, y el estado sigue siendo el de espera. A los 60 segundos P2 suena desde 2:00, con los cambios aplicados. En la repetición queda en pausa a los 2 minutos.

### QA-14: La pista actual cambia durante la espera

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 9, RN-04, RN-05
- **Pasos:** En una interrupción temporal: (a) quitar P2 desde "Cola"; (b) llevar la barra de P2 al final; (c) llevar la barra de P5 al final; (d) quitar la única pista de la cola. Terminar la interrupción a los 30 segundos.
- **Resultado esperado:** En (a) y (b), P3 queda en espera, sin callar a la otra aplicación, y suena al terminar. En (c), la cola queda terminada y no suena nada. En (d), se cierra la sesión y no suena nada.

### QA-15: Interrupción sin nada sonando

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Datos de prueba:** (a) P2 en pausa; (b) P2 detenida; (c) cola terminada; (d) sin sesión
- **Pasos:** En cada caso, iniciar y terminar una interrupción breve, una temporal y una definitiva.
- **Resultado esperado:** No suena nada y no cambian el estado, la pista ni la posición.

### QA-16: Interrupción al preparar una pista

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Pasos:** Pulsar "Siguiente" dos veces e iniciar una interrupción temporal antes de que suene P4; terminarla a los 30 segundos. Repetir con una temporal de 2:01 y con una definitiva. Leer la sesión guardada en los tres casos. Se simula con una prueba automatizada.
- **Resultado esperado:** P4 no se oye antes de tiempo. Con la temporal queda en espera y suena desde 0:00 al terminar. Con la de 2:01 y con la definitiva queda en pausa en 0:00. La sesión guardada es P4, en pausa, en 0:00.

### QA-17: Sesión guardada

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-08
- **Pasos:** Iniciar una interrupción temporal, esperar 1 segundo, forzar el cierre y leer la sesión guardada. Repetir con una definitiva. Sin forzar el cierre, dejar que P2 continúe sola tras una temporal y leer la sesión 2 segundos después.
- **Resultado esperado:** En pausa, P2, 1:14 y la cola A completa, las tres veces.

### QA-18: Punto de escucha de un podcast

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** E sonando en 40:00, con el último guardado en 39:55
- **Pasos:** Iniciar una interrupción breve y leer el punto; después, una temporal, y leerlo de nuevo. Repetir la temporal 2 segundos después de reiniciar E con "Anterior".
- **Resultado esperado:** La breve no lo cambia por sí misma; el guardado periódico sigue. La temporal lo guarda en la posición en que calló. Tras el reinicio, el punto anterior se conserva (US-024).

### QA-19: En espera, en segundo plano

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-09
- **Pasos:** En una interrupción temporal, quitar Sonus de recientes y terminarla a los 60 segundos. Repetir superando el límite y quitarlo después de recientes.
- **Resultado esperado:** La notificación se mantiene y P2 continúa sola desde 1:14. En la repetición, al quitarlo en pausa se cierra la sesión y se retira la notificación.

### QA-20: Sin permisos ni registros

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-10
- **Pasos:** Revisar los permisos de la aplicación instalada y los datos guardados después de varias interrupciones.
- **Resultado esperado:** No hay permisos nuevos, tampoco `READ_PHONE_STATE`. Solo cambian la sesión y el punto de escucha.
