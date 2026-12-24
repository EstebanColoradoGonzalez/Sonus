# Casos de Prueba — Historia #028: Corte de seguridad ante desconexión de la salida de audio

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, y P2 sonando en 1:14 por unos auriculares, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **E:** podcast de 60:00, marcado en los datos de prueba.
- **Desconexión:** quitar unos auriculares con cable o apagar un dispositivo Bluetooth, en un dispositivo real. En pruebas automatizadas, el aviso simulado de Android.
- **Aplicación de audio de prueba:** la de US-027; pide el audio como interrupción breve, temporal o definitiva.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-02 |
| Escenario 2 | QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05 |
| Escenario 5 | QA-06, QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-11 |
| RN-01 | QA-01, QA-05, QA-09, QA-12 |
| RN-02 | QA-13 |
| RN-03 | QA-03, QA-08, QA-09 |
| RN-04 | QA-14 |
| RN-05 | QA-04, QA-05, QA-06, QA-07 |
| RN-06 | QA-05, QA-06, QA-11, QA-12 |
| RN-07 | QA-15 |
| RN-08 | QA-05, QA-16 |
| RN-09 | QA-01, QA-17 |

## Casos

### QA-01: Desconectar mientras suena

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-09
- **Pasos:** Quitar los auriculares con cable. Repetir apagando unos auriculares Bluetooth.
- **Resultado esperado:** P2 queda en pausa donde estaba y no se oye por el altavoz. No aparece ningún mensaje.

### QA-02: Estado en todas las superficies

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 1
- **Pasos:** Desconectar con la reproducción completa abierta. Repetir con la barra inferior, la notificación y la pantalla de bloqueo a la vista.
- **Resultado esperado:** En menos de 500 ms desde el aviso de Android, cada superficie muestra "Reproducir" con el progreso detenido. La reproducción completa muestra "En pausa".

### QA-03: Volver a conectar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-03
- **Pasos:** Desconectar, esperar 10 segundos y conectar los mismos auriculares. Repetir conectando otros. Usar auriculares que no envíen órdenes al conectarse.
- **Resultado esperado:** P2 sigue en pausa en el mismo punto.

### QA-04: Continuar con y sin auriculares

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-05
- **Pasos:** Tras la desconexión, (a) pulsar "Reproducir" en la reproducción completa sin auriculares; (b) reconectar y pulsar "Reproducir" en la notificación; (c) sin auriculares, pulsar "Siguiente".
- **Resultado esperado:** (a) Suena desde el punto del corte por el altavoz. (b) Suena desde ese punto por los auriculares. (c) Suena P3 desde 0:00 por el altavoz.

### QA-05: Desconectar mientras se prepara una pista

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-01, RN-05, RN-06, RN-08
- **Datos de prueba:** E con punto de escucha en 40:00. En (c), E está en la cola después de P2. En (e), el archivo de P1 está dañado
- **Pasos:** Simular la desconexión: (a) al reproducir el álbum desde P1, mientras se lee la cola; (b) al reproducirlo, con P1 ya cargándose; (c) cuando P2 terminó y E se prepara; (d) al reproducir E sin sesión previa; (e) como (b), con P1 dañado; (f) como (e), con todas las pistas dañadas. Leer la pantalla, la notificación y la sesión guardada.
- **Resultado esperado:** No se oye nada. La reproducción completa pasa de "Preparando…" a "En pausa", y queda guardada en pausa: (a) y (b) P1 en 0:00; (c) y (d) E en 40:00, con su punto de escucha en 40:00; (e) P2 en 0:00. En (f), la cola queda terminada. En (d), la notificación no aparece hasta pulsar "Reproducir".

### QA-06: Desconectar durante una ráfaga

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-05, RN-06
- **Datos de prueba:** En (e) y (f), E está en la cola después de P2; en (f), con punto de escucha en 40:00
- **Pasos:** Desconectar antes de que suene la pista elegida, y leer la sesión guardada, tras: (a) "Siguiente" dos veces; (b) lo mismo, empezando con P2 en pausa; (c) "Siguiente" en P5; (d) "Anterior" con P2 en 0:01; (e) "Siguiente" con E sonando en 40:00; (f) "Siguiente" en P2. (g) Pulsar "Siguiente", desconectar y pulsar "Siguiente" otra vez antes de que se resuelva el primero.
- **Resultado esperado:** No se oye nada de (a) a (f), y queda guardado en pausa: (a) y (b) P4 en 0:00; (d) P1 en 0:00; (e) P3 en 0:00, con el punto de E en 40:00; (f) E en 40:00. En (c), la cola queda terminada. En (g), suena P4 por el altavoz.

### QA-07: Dos desconexiones seguidas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-05
- **Pasos:** Desconectar con P2 sonando y reconectar. Sin pulsar "Reproducir", pulsar "Siguiente" y desconectar otra vez antes de que suene P3.
- **Resultado esperado:** P3 queda en pausa en 0:00, sin oírse.

### QA-08: Desconectar con el volumen reducido

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6, RN-03
- **Pasos:** Iniciar una interrupción breve, desconectar y terminar la interrupción. Después, pulsar "Reproducir".
- **Resultado esperado:** P2 queda en pausa y no suena al terminar la interrupción. Con "Reproducir" suena a su volumen normal.

### QA-09: Desconectar durante la espera

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-01, RN-03
- **Pasos:** Iniciar una interrupción temporal, desconectar y terminarla a los 30 segundos.
- **Resultado esperado:** Al desconectar, el estado pasa de "Interrumpido por otra aplicación" a "En pausa". P2 no suena al terminar la interrupción.

### QA-10: Desconectar sin nada sonando

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Pasos:** Leer lo guardado, desconectar y volver a leerlo con: (a) P2 en pausa en 1:14; (b) P2 en pausa con la barra llevada al final; (c) la sesión detenida; (d) la cola terminada; (e) sin sesión.
- **Resultado esperado:** El estado, la posición y lo guardado son iguales antes y después. No suena nada.

### QA-11: Cierre forzado tras la desconexión

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-06
- **Pasos:** Desconectar en 1:14, esperar 1 segundo, forzar el cierre y leer la sesión guardada.
- **Resultado esperado:** Sesión en pausa, con P2 en la posición del corte y las cinco pistas de la cola en su orden.

### QA-12: Podcast

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-01, RN-06
- **Pasos:** (a) Desconectar con E sonando en 40:00. (b) Con E en 40:00, pulsar "Anterior" y desconectar en 0:02. (c) Igual que (b), desconectando en 0:05. Leer la sesión y el punto de escucha.
- **Resultado esperado:** E queda en pausa en los tres casos. (a) Sesión y punto en 40:00. (b) Sesión en 0:02 y punto en 40:00. (c) Sesión y punto en 0:05.

### QA-13: Desconectar una salida que no se usa

- **Tipo:** Negativo
- **Prioridad:** Baja
- **Cubre:** RN-02
- **Pasos:** Con P2 sonando por Bluetooth y unos auriculares con cable también conectados, quitar los de cable. Comprobar en el registro del sistema que Android no envió el aviso; si lo envió, el caso no se puede ejecutar en ese dispositivo.
- **Resultado esperado:** P2 sigue sonando por Bluetooth, sin cortes.

### QA-14: Orden enviada al conectarse

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-04
- **Pasos:** Tras la desconexión, enviar "Reproducir" como lo haría un coche al conectarse.
- **Resultado esperado:** P2 suena desde el punto del corte.

### QA-15: Audio libre

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Desconectar y consultar qué aplicaciones ocupan el audio de Android (`adb shell dumpsys audio`). Repetir durante la espera de US-027.
- **Resultado esperado:** Sonus no figura en la lista.

### QA-16: Después, como cualquier pausa

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** Tras la desconexión, comprobar la notificación y descartarla. Repetir la desconexión y quitar Sonus de recientes.
- **Resultado esperado:** La notificación sigue visible con "Reproducir". Al descartarla, la sesión queda detenida. Al quitar Sonus de recientes, la sesión se cierra.

### QA-17: Sin permisos ni registros

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-09
- **Pasos:** Comparar los permisos de la aplicación con los de la versión anterior y revisar la base de datos después de varias desconexiones.
- **Resultado esperado:** No hay permisos nuevos, tampoco de Bluetooth. No se guardó ninguna desconexión ni ningún dispositivo.
