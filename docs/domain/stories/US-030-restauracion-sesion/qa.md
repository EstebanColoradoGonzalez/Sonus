# Casos de Prueba — Historia #030: Persistencia y restauración de sesión tras terminación forzada

**Historia:** [historia.md](./historia.md)

## Datos base

- Aleatorio y repetición desactivados, y todas las pistas disponibles, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30).
- **E:** podcast de 60:00 con punto de escucha en 20:00, marcado como podcast en los datos de prueba.
- **Cerrar:** terminar el proceso de Sonus sin avisarle, con la aplicación en segundo plano. **Abrir:** tocar su icono.
- **Retener:** detener de forma simulada la restauración, para actuar antes de que termine.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07, QA-21 |
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09 |
| Escenario 10 | QA-10 |
| Escenario 11 | QA-11 |
| Escenario 12 | QA-12 |
| Escenario 13 | QA-13 |
| RN-01 | QA-01, QA-14 |
| RN-02 | QA-04, QA-15 |
| RN-03 | QA-05, QA-06, QA-15 |
| RN-04 | QA-16 |
| RN-05 | QA-08, QA-09, QA-17 |
| RN-06 | QA-11, QA-12 |
| RN-07 | QA-18 |
| RN-08 | QA-19 |
| RN-09 | QA-07, QA-20 |
| RN-10 | QA-13 |
| RN-11 | QA-21 |
| RN-12 | QA-22 |

## Casos

### QA-01: Cierre mientras suena música

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01
- **Pasos:** Reproducir P2 desde 0:00, cerrar cuando va en 1:27 y abrir.
- **Resultado esperado:** Barra inferior con P2 en pausa, entre 1:17 y 1:27. No suena nada.

### QA-02: Continuar

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2
- **Datos de prueba:** (a) Sesión en pausa. (b) Sesión detenida. Las dos en P2, 1:20.
- **Pasos:** Cerrar, abrir, pulsar "Reproducir" y dejar que P2 termine.
- **Resultado esperado:** P2 suena desde 1:20 y después suena P3.

### QA-03: Cola y modos

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Con la Cola A, quitar P5, encolar P1 al final, mover P4 al principio, activar el aleatorio y "Toda la cola". Anotar el orden de "Cola", cerrar y abrir. Comparar y desactivar el aleatorio.
- **Resultado esperado:** El mismo orden, pista actual y modos. Al desactivar el aleatorio: P4, P1, P2, P3, P1.

### QA-04: En pausa y detenida

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-02
- **Datos de prueba:** (a) En pausa. (b) Detenida. Las dos en P2, 1:20.
- **Pasos:** Esperar 1 segundo, cerrar y abrir.
- **Resultado esperado:** P2 en 1:20 exacto, con (a) "En pausa" y (b) "Detenido".

### QA-05: Cola terminada

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 5, RN-03
- **Pasos:** Dejar que P5 termine, cerrar, abrir y pulsar "Reproducir".
- **Resultado esperado:** P5 "Detenido" en 0:00. Al pulsar, suena desde 0:00. Si se cierra 15 segundos después, vuelve en pausa.

### QA-06: Detener y volver a reproducir

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-03
- **Pasos:** Detener P2 en 1:00, reproducir, cerrar en 1:15 y abrir.
- **Resultado esperado:** P2 "En pausa", entre 1:05 y 1:15.

### QA-07: Pantalla recuperada

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-09
- **Datos de prueba:** (a) Reproducción completa. (b) "Cola". (c) Reproducción completa, con la cola guardada vacía.
- **Pasos:** Poner Sonus en segundo plano, cerrar y volver desde recientes.
- **Resultado esperado:** (a) y (b) La misma pantalla con la sesión, sin ver antes la biblioteca ni "Inactivo". (c) Biblioteca sin barra.

### QA-08: Se cierra solo la reproducción

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-05
- **Datos de prueba:** P2 en 1:20: (a) en pausa, en la reproducción completa. (b) detenida, en la biblioteca.
- **Pasos:** Pasar a segundo plano, destruir el servicio sin terminar el proceso y volver.
- **Resultado esperado:** La misma pantalla, con P2 en 1:20: (a) "En pausa" y (b) detenida, con la barra inferior.

### QA-09: Quitar de recientes

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-05
- **Datos de prueba:** (a) P2 sonando. (b) P2 en pausa en 1:20.
- **Pasos:** Quitar Sonus de recientes y abrir.
- **Resultado esperado:** (a) P2 sigue sonando sin corte ni retroceso. (b) P2 en pausa en 1:20.

### QA-10: Tocar la notificación tras el cierre

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 10
- **Datos de prueba:** (a) Tocar la notificación. (b) Pulsar su botón "Reproducir". (c) Tocarla, con todas las pistas purgadas antes.
- **Pasos:** Cerrar con P2 en pausa y la notificación visible, y hacer (a). Pulsar "atrás". Repetir desde el principio con (b) y con (c).
- **Resultado esperado:** (a) Reproducción completa con P2 en pausa, sin sonar; "atrás" lleva a la biblioteca y la notificación se retira. (b) No suena nada y la notificación se retira. (c) Biblioteca sin barra.

### QA-11: La pista actual falta

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-06
- **Datos de prueba:** Sesión en 1:20: (a) P2, purgada. (b) P2, marcada. (c) P2 purgada y P3 marcada. (d) P5, purgada, con la repetición desactivada. (e) P2 purgada, con E después. (f) Como (a), con la sesión detenida. (g) Como (a), con aleatorio y el orden P2, P4, P1, P5, P3.
- **Pasos:** Cerrar, preparar los datos y abrir.
- **Resultado esperado:** Sin aviso, en pausa: (a) P3 en 0:00. (b) P3 en 0:00. (c) P4 en 0:00. (d) P1 en 0:00. (e) E en 20:00. (f) P3 "Detenido" en 0:00. (g) P4 en 0:00.

### QA-12: Nada que restaurar

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12, RN-06
- **Datos de prueba:** (a) Sin haber reproducido nada. (b) Cola vaciada pista a pista. (c) Todas las pistas marcadas. (d) Todas purgadas.
- **Pasos:** Cerrar y abrir.
- **Resultado esperado:** Biblioteca sin barra inferior ni errores. Reproducir un álbum funciona con normalidad.

### QA-13: Actuar mientras se restaura

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-10
- **Datos de prueba:** (a) Tocar una pista de otro álbum. (b) "Añadir al final de la cola" con esa pista. (c) "Reproducir a continuación" con esa pista. (d) Como (b), con la cola guardada vacía. (e) Reproducir en aleatorio un álbum con todas sus pistas marcadas.
- **Pasos:** Retener la restauración de la Cola A, en P2, hacer cada acción por separado, y dejar que continúe.
- **Resultado esperado:** (a) Suena la pista tocada, con su álbum como cola, y la Cola A no aparece. (b) La Cola A se restaura en pausa, con la pista al final. (c) Igual, con la pista después de P2. (d) Aviso `Reproduce algo primero para poder añadir pistas a la cola`, sin sesión. (e) Aviso `No hay pistas reproducibles en este contexto.`, y la Cola A se restaura.

### QA-14: Guardado periódico

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-01
- **Datos de prueba:** (a) P2 suena 35 segundos. (b) P2 suena 8 segundos, se pausa y se reanuda. (c) P2 en pausa, y después detenida, 60 segundos cada vez. (d) E suena 35 segundos. (e) E se reinicia con "Anterior" y suena 2 segundos. (f) Ráfaga de "Siguiente", con el plazo venciendo durante ella.
- **Pasos:** Observar lo guardado.
- **Resultado esperado:** (a) Guardados a los 10, 20 y 30 segundos. (b) El siguiente guardado periódico es 10 segundos después de reanudar. (c) Ninguno periódico. (d) Posición y punto de escucha iguales en cada guardado. (e) El punto sigue protegido (US-024). (f) Ningún guardado periódico hasta que suena la pista elegida.

### QA-15: Cierre justo después de una acción

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02, RN-03
- **Datos de prueba:** (a) "Siguiente" de P2 a P3. (b) Buscar 3:00 en P2 mientras suena. (c) Activar "Una pista". (d) Una llamada calla P2 en 1:20. (e) Pulsar "Reproducir" con P2 detenida en 1:20, y retener su preparación.
- **Pasos:** Cerrar 1 segundo después y abrir.
- **Resultado esperado:** En pausa: (a) P3, entre 0:00 y 0:01. (b) P2, entre 3:00 y 3:01. (c) P2 con "Una pista". (d) P2 en 1:20. (e) P2 en 1:20.

### QA-16: Restaurar en silencio

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Pasos:** Con otra aplicación de música sonando y P2 guardada en pausa, abrir Sonus y esperar 30 segundos. Después, pulsar "Reproducir".
- **Resultado esperado:** La otra aplicación no se corta, no hay notificación de Sonus y la sesión guardada no cambia. Al pulsar, suena P2 y aparece la notificación.

### QA-17: Otras causas de cierre

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-05
- **Datos de prueba:** (a) "Forzar detención" en los ajustes. (b) Reiniciar el dispositivo. (c) Instalar una actualización. (d) Un fallo simulado de Sonus.
- **Pasos:** Con P2 en pausa en 1:20, provocar el cierre y abrir.
- **Resultado esperado:** P2 en pausa en 1:20. Nada suena antes de abrir ni al abrir.

### QA-18: Archivo que falla después

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Datos de prueba:** Archivo de P2 borrado, sin re-escanear: (a) en pausa, (b) detenida. (c) En pausa, con los cinco archivos borrados.
- **Pasos:** Abrir y, en (b), pulsar "Reproducir".
- **Resultado esperado:** (a) P3 queda en pausa en 0:00, con el aviso `Se omitió "Mi Primer Día Sin Ti": no se encontró el archivo`. (b) P2 se ve detenida sin aviso; al pulsar, suena P3 con ese aviso. (c) Cola terminada, con el aviso `No se pudo reproducir ninguna pista de la cola`.

### QA-19: Posición en los límites

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** P2 en pausa: (a) en su final exacto, 4:05. (b) en 4:00, con el archivo sustituido y re-escaneado con 2:00 de duración. (c) en 1:20, con un archivo que no permite saltar.
- **Pasos:** Cerrar, abrir y pulsar "Reproducir".
- **Resultado esperado:** (a) Se ve al final; al pulsar, suena P3. (b) Se ve en 0:00; al pulsar, suena desde ahí. (c) Igual que (b).

### QA-20: Tiempo de restauración

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-09
- **Datos de prueba:** (a) Cola A. (b) Una cola de 1.000 pistas, con aleatorio. (c) Cola A, tocando la notificación antigua.
- **Pasos:** En un dispositivo físico, cerrar, abrir y medir hasta que la sesión se ve y "Reproducir" responde. Cinco veces por caso. Desplazar la biblioteca mientras tanto.
- **Resultado esperado:** Menos de 2 segundos en todas las mediciones. La biblioteca responde.

### QA-21: Fallos al guardar o leer

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 7, RN-11
- **Datos de prueba:** Error simulado: (a) en un guardado periódico, (b) al leer la sesión, (c) como (b), volviendo a la reproducción completa.
- **Pasos:** (a) Seguir escuchando 20 segundos. (b) Abrir Sonus; quitar el error, cerrar y abrir de nuevo.
- **Resultado esperado:** (a) P2 no se corta y el siguiente guardado funciona. (b) Sonus abre sin sesión ni mensaje; la segunda vez, la sesión se restaura. (c) Biblioteca sin sesión ni mensaje.

### QA-22: Sin historial

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-12
- **Pasos:** Reproducir dos álbumes, cerrar y abrir tres veces, y revisar la base de datos.
- **Resultado esperado:** Una sola sesión y una sola cola guardadas. Ninguna fecha, conteo ni registro de cierres.
