# Casos de Prueba — Historia #029: Tolerancia a fallos de pista con salto automático

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, P2 sonando, Sonus visible y todas las pistas disponibles, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **E:** podcast de 60:00 con punto de escucha en 20:00, marcado como podcast en los datos de prueba.
- **Cola B:** P1, E, P5.
- **Retener:** detener de forma simulada la preparación de una pista, para actuar antes de que suene o falle.
- **Dañar:** sustituir el contenido por datos que no son audio después del escaneo. **Borrar:** eliminar el archivo después del escaneo. **Sin acceso:** retirar a Sonus el permiso de la carpeta.
- "Marcada" significa "No reproducible" en la biblioteca y en la cola.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-02 |
| Escenario 2 | QA-03 |
| Escenario 3 | QA-04 |
| Escenario 4 | QA-05 |
| Escenario 5 | QA-06 |
| Escenario 6 | QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10 |
| Escenario 10 | QA-11 |
| Escenario 11 | QA-12 |
| Escenario 12 | QA-13 |
| Escenario 13 | QA-14 |
| RN-01 | QA-01, QA-07, QA-15 |
| RN-02 | QA-02 |
| RN-03 | QA-01, QA-02, QA-03, QA-11 |
| RN-04 | QA-01, QA-04, QA-16 |
| RN-05 | QA-05, QA-09 |
| RN-06 | QA-05, QA-06, QA-07, QA-08 |
| RN-07 | QA-17 |
| RN-08 | QA-10, QA-14, QA-18 |
| RN-09 | QA-12, QA-13 |
| RN-10 | QA-11 |
| RN-11 | QA-19 |

## Casos

### QA-01: Archivo dañado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-03, RN-04
- **Pasos:** Dañar P3 y dejar que P2 termine.
- **Resultado esperado:** P4 suena en menos de 1 segundo desde que terminó P2. Aviso: `Se omitió "Eterna Soledad": no se puede reproducir`. P3 queda marcada sin volver a abrir la pantalla.

### QA-02: Formato no soportado

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-02, RN-03
- **Datos de prueba:** (a) P3 con un formato de audio que el dispositivo no decodifica. (b) P3 sin ninguna pista de audio.
- **Pasos:** Dejar que P2 termine.
- **Resultado esperado:** En los dos casos, igual que en QA-01. P3 nunca aparece como pista actual avanzando en silencio.

### QA-03: Archivo borrado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-03
- **Pasos:** Borrar P3 y dejar que P2 termine. Mirar la biblioteca y la cola.
- **Resultado esperado:** Suena P4 en menos de 1 segundo. Aviso: `Se omitió "Eterna Soledad": no se encontró el archivo`. P3 no se ve en la biblioteca, y en la cola muestra "No reproducible".

### QA-04: Fallo a mitad de la pista

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-04
- **Pasos:** (a) Simular un fallo de decodificación con P2 en 1:14. (b) Lo mismo en la cola B, con E en 25:00; leer su punto de escucha justo antes y después del fallo.
- **Resultado esperado:** (a) Suena P3. (b) Suena P5. En los dos, con el aviso de "no se puede reproducir" y la marca. El punto de E es idéntico en las dos lecturas.

### QA-05: Racha de fallos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-05, RN-06
- **Datos de prueba:** P1 sonando. (a) P2 y P4 dañadas y P3 borrada. (b) P2 dañada, P3 ya marcada y P4 borrada. (c) P2 dañada y P3 ya marcada.
- **Pasos:** Dejar que P1 termine.
- **Resultado esperado:** Un solo aviso cuando empieza la pista que suena, con 1 segundo como máximo por pista omitida. (a) Suena P5: `Se omitieron 3 pistas que no se pueden reproducir`. (b) Suena P5: `Se omitieron 2 pistas que no se pueden reproducir`. (c) Suena P4: `Se omitió "Mi Primer Día Sin Ti": no se puede reproducir`.

### QA-06: Ninguna se puede reproducir

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-06
- **Pasos:** (a) Dañar las cinco pistas y reproducir el álbum. (b) Reproducir un álbum de una sola pista, dañada. (c) Volver a reproducir el álbum de (a). (d) Con el álbum sin marcar y solo P4 y P5 dañadas, tocar P4. (e) Con P1 marcada y las demás dañadas, reproducir el álbum.
- **Resultado esperado:** (a), (b) y (e) La cola queda terminada, con un solo aviso: `No se pudo reproducir ninguna pista de la cola`. (c) "No hay pistas reproducibles en este contexto." (d) Cola terminada, con `Se omitieron 2 pistas que no se pueden reproducir`: P1 a P3 no se intentaron.

### QA-07: Fallan las últimas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01, RN-06
- **Datos de prueba:** P4 sonando y P5 dañada
- **Pasos:** Dejar que P4 termine. Repetir con P3 sonando, y P4 y P5 dañadas.
- **Resultado esperado:** Cola terminada en P4, con `Se omitió "Big Bang": no se puede reproducir`. En la repetición, terminada en P3, con `Se omitieron 2 pistas que no se pueden reproducir`.

### QA-08: Fallos al saltar

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-06
- **Pasos:** (a) Dañar P3 y pulsar "Siguiente" en P2. (b) Dañar P3 y pulsar "Anterior" en P4, a menos de 3 s. (c) Dañar P2 y P3, y pulsar "Siguiente" en P1. (d) Repetir (a) desde la notificación, con Sonus visible. (e) Dañar P1 y pulsar "Anterior" en P2, a menos de 3 s.
- **Resultado esperado:** (a) y (d) Suena P4. (b) Suena P2. En los tres, un aviso con "Eterna Soledad". (c) Suena P4 y un solo aviso de 2 pistas. (e) P2 se reinicia y suena, con el aviso de "Lamento Boliviano". Todas las que fallan quedan marcadas.

### QA-09: Pistas ya marcadas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-05
- **Pasos:** Con P3 marcada: (a) dejar que P2 termine; (b) pulsar "Siguiente" en P2; (c) repetir (a) con P3, P4 y P5 marcadas; (d) pulsar "Anterior" en P4, a menos de 3 s.
- **Resultado esperado:** (a) y (b) Suena P4, sin que el motor abra el archivo de P3 y sin aviso. (c) Cola terminada en P2, sin aviso. (d) Suena P2, sin aviso.

### QA-10: Segundo plano

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-08
- **Pasos:** Dañar P3, apagar la pantalla, dejar que P2 termine y volver a Sonus 10 segundos después.
- **Resultado esperado:** Suena P4 y la notificación solo cambia de pista. No hay otra notificación ni aparece ningún aviso al volver. P3 está marcada.

### QA-11: Sin acceso o error pasajero

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-03, RN-10
- **Pasos:** (a) Simular un error de lectura pasajero en P3 y dejar que P2 termine; después, tocar P3 en la biblioteca, ya sin error. (b) Dejar la carpeta sin acceso y reproducir el álbum. (c) Con otra pista ya marcada, re-escanear sin acceso. (d) Renombrar la Carpeta Fuente, o retirar la tarjeta que la contiene, y reproducir el álbum.
- **Resultado esperado:** (a) Suena P4, con `Se omitió "Eterna Soledad": no se puede reproducir`; P3 sigue disponible y suena al tocarla. (b) y (d) `No se pudo reproducir ninguna pista de la cola`; ninguna queda marcada ni desaparece. (c) El escaneo se interrumpe con su mensaje actual y ninguna marca cambia.

### QA-12: Recuperar pistas marcadas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-09
- **Datos de prueba:** Cola P1, P3, E, P4; P3 marcada como dañada, P4 como ausente y E como dañada, con los archivos correctos de nuevo en su sitio y la misma fecha de modificación
- **Pasos:** Leer la fecha de alta, el tipo y el punto de escucha. Re-escanear y repetir la lectura.
- **Resultado esperado:** Las tres vuelven a estar disponibles, en su mismo lugar de la cola, y suenan. La fecha de alta, el tipo y el punto de E (20:00) no cambian. El resultado del escaneo no las cuenta como nuevas.

### QA-13: Re-escanear pistas que siguen mal

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 12, RN-09
- **Pasos:** Con P3 dañada y P4 borrada, ambas marcadas, re-escanear. Repetir con P4 presente de nuevo, pero dañada.
- **Resultado esperado:** P3 sigue marcada, con "Eterna Soledad", "Enanitos Verdes" y "Big Bang". P4 desaparece del catálogo y de la cola. En la repetición, P4 se ve como "No reproducible" con sus datos.

### QA-14: Fallo sin poder sonar

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 13, RN-08
- **Pasos:** Dañar P3, retenerla, pulsar "Siguiente" y, antes de que falle, (a) desconectar los auriculares; (b) iniciar una interrupción temporal. (c) Durante una llamada, pulsar "Siguiente" en la reproducción completa con P3 dañada.
- **Resultado esperado:** P4 queda en pausa donde iba a empezar, y P3 queda marcada. No suena sola. En (a) y (b) aparece el aviso de P3; en (c), solo `No se puede reproducir ahora: otra aplicación está usando el audio`.

### QA-15: Modos de la cola y fallo al guardar

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Pasos:** (a) Repetir la cola, con P5 sonando y P1 dañada. (b) Repetir una pista, con un fallo en P2 a mitad. (c) Aleatorio, con la siguiente del orden dañada. (d) Impedir que se guarde la marca y repetir QA-01.
- **Resultado esperado:** (a) Suena P2. (b) Suena P3, que pasa a repetirse. (c) Suena la siguiente del orden aleatorio. (d) Suena P4 con su aviso y sin cierre de la aplicación; P3 queda sin marcar.

### QA-16: La marca se conserva

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-04
- **Datos de prueba:** P3 dañada y dos veces en la cola
- **Pasos:** Provocar el fallo de P3, dejar que llegue el turno de la segunda, cerrar Sonus y abrirlo.
- **Resultado esperado:** Un solo aviso, por la primera. Los dos lugares muestran "No reproducible". Al abrir, P3 sigue marcada en la biblioteca, con sus metadatos.

### QA-17: Racha interrumpida

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Con P3 y P4 dañadas, y P4 retenida después de que P3 falle: (a) detener; (b) reproducir otro álbum; (c) cerrar la sesión quitando todas las pistas de la cola.
- **Resultado esperado:** No aparece ningún aviso de pista omitida y P3 queda marcada. (a) Queda detenida según US-017, sin que suene P4 ni P5. (b) Suena el otro álbum. (c) No queda sesión.

### QA-18: Aviso en cada pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** P3 dañada; después, sin título; después, con un título de 120 caracteres
- **Pasos:** Provocar el fallo en la biblioteca, "Carpetas fuente", la reproducción completa y "Cola". Provocar otro fallo con un aviso en pantalla. Repetir con el lector de pantalla.
- **Resultado esperado:** El aviso aparece una vez en cada pantalla, sin tapar la barra inferior ni impedir su uso. El nuevo reemplaza al anterior. Sin título: `Se omitió "Sin título": no se puede reproducir`. Con el título largo se lee el motivo completo. El lector lo anuncia.

### QA-19: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-11
- **Pasos:** Comparar la base de datos antes y después de QA-01 y QA-03.
- **Resultado esperado:** Además de la sesión, solo cambia la disponibilidad de P3. No hay tablas, columnas ni registros sobre fallos.
