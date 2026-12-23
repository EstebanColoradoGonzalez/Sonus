# Casos de Prueba — Historia #025: Servicio en primer plano y notificación persistente

**Historia:** [historia.md](./historia.md)

## Datos base

- Permiso de notificaciones concedido, aleatorio y repetición desactivados, salvo que el caso diga otra cosa.
- **Cola A,** álbum "Big Bang" de Enanitos Verdes: P1 "Lamento Boliviano" (3:42), P2 "Mi Primer Día Sin Ti" (4:05), P3 "Eterna Soledad" (4:20), P4 "Mejor No Hablemos de Amor" (3:55), P5 "Big Bang" (3:30). P2 incluye carátula; P3, no.
- **S:** pista sin título ni artista, en un álbum propio.
- **Álbum D:** tres pistas que figuran como disponibles, con los archivos dañados después del escaneo.
- **Dispositivo:** físico, preferiblemente con HyperOS, sin cargar y con los ajustes de batería de fábrica.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-20 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03, QA-04 |
| Escenario 4 | QA-05, QA-21 |
| Escenario 5 | QA-06, QA-07 |
| Escenario 6 | QA-08 |
| Escenario 7 | QA-09 |
| Escenario 8 | QA-10 |
| Escenario 9 | QA-11 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13 |
| RN-01 | QA-01, QA-14 |
| RN-02 | QA-12, QA-15 |
| RN-03 | QA-03, QA-04, QA-16, QA-21 |
| RN-04 | QA-05 |
| RN-05 | QA-06, QA-07, QA-08, QA-10 |
| RN-06 | QA-10, QA-14 |
| RN-07 | QA-17 |
| RN-08 | QA-18 |
| RN-09 | QA-19 |

## Casos

### QA-01: Pantalla apagada

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01
- **Datos de prueba:** Cola A con repetición "Toda la cola"
- **Pasos:** Reproducir P1, apagar la pantalla y escuchar 30 minutos sin tocar el dispositivo.
- **Resultado esperado:** No hay cortes. Las pistas avanzan en orden y, tras P5, vuelve a sonar P1.

### QA-02: Usar otras aplicaciones

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2
- **Pasos:** Con P2 sonando, ir a la pantalla de inicio y abrir la calculadora y los ajustes.
- **Resultado esperado:** El audio no se corta y la notificación de Sonus sigue visible.

### QA-03: Datos de la biblioteca

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03
- **Datos de prueba:** P2, y una pista cuyo título se cambió en el archivo con otra herramienta después del escaneo
- **Pasos:** Reproducir cada una y comparar la notificación con la pantalla de reproducción completa.
- **Resultado esperado:** Aparece el icono de Sonus. El título y el artista son iguales en ambas; en la segunda pista, los de la biblioteca y no los del archivo.

### QA-04: Pista sin datos

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-03
- **Pasos:** Reproducir S, mirar la notificación y revisar después los datos guardados de la pista.
- **Resultado esperado:** Muestra "Sin título" y "Sin artista". En la base de datos y en el archivo no se guardó ninguno de esos textos.

### QA-05: Cambio de pista y carátula

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-04
- **Pasos:** Con P2 sonando: 1) dejar que termine y empiece P3; 2) volver a P2 con "Anterior" en los 3 primeros segundos; 3) pulsar "Siguiente".
- **Cómo medir:** Grabar la pantalla con audio y la notificación desplegada, y contar los fotogramas.
- **Resultado esperado:** En cada cambio, la notificación muestra el título y el artista de la nueva pista en menos de 500 ms desde que suena. Con P3 no se ve la carátula de P2 ni otra imagen. Si con P2 no aparece su carátula, se anota: no es un fallo.

### QA-06: Tocar la notificación según dónde estaba Sonus

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-05
- **Datos de prueba:**

  | Punto de partida | "Atrás" lleva a |
  |---|---|
  | Aplicación quitada de recientes con P2 sonando | Biblioteca |
  | Biblioteca, en segundo plano y en pantalla | Biblioteca |
  | "Carpetas fuente" | "Carpetas fuente" |
  | Reproducción completa abierta desde la biblioteca | Biblioteca |
  | "Cola", abierta desde la anterior | Biblioteca |

- **Pasos:** Con P2 sonando, desde cada punto tocar la notificación fuera de los botones y después pulsar "atrás" una vez.
- **Resultado esperado:** Se abre la reproducción completa con P2, sin cortar ni reiniciar el audio. "Atrás" lleva a lo indicado.

### QA-07: Toques repetidos y regreso posterior

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 5, RN-05
- **Pasos:** Con P2 sonando y Sonus en la biblioteca: 1) tocar la notificación tres veces seguidas; 2) pulsar "atrás" una vez; 3) ir a la pantalla de inicio y volver con el icono; 4) repetir volviendo desde recientes; 5) girar el dispositivo.
- **Resultado esperado:** Tras el paso 2 se ve la biblioteca. En los pasos 3 a 5 sigue la biblioteca: el reproductor no se abre solo.

### QA-08: Tocarla durante un escaneo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 6, RN-05
- **Pasos:** Con P2 sonando, iniciar un escaneo de una biblioteca grande, ir a la pantalla de inicio, tocar la notificación y esperar a que termine. Con el resumen en pantalla, volver a tocarla y cerrarlo. Repetir con un escaneo que termine en error.
- **Resultado esperado:** Se ve el aviso en los tres casos: progreso, resumen y error. Al cerrarlo, el reproductor no se abre solo y el audio no se cortó.

### QA-09: Descartar en pausa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Pasos:** Pausar P2 en 1:14, ir a la pantalla de inicio, comprobar la notificación y deslizarla. Volver a Sonus y pulsar "Reproducir".
- **Resultado esperado:** La notificación estaba visible y desaparece. P2 continúa desde 1:14.

### QA-10: Android cierra Sonus en pausa

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-05, RN-06
- **Datos de prueba:** Repetir saliendo desde la biblioteca, la reproducción completa y "Cola"
- **Pasos:** Pausar P2, ir a la pantalla de inicio y cerrar el proceso con `adb shell am kill com.estebancoloradogonzalez.sonus`. Si la notificación sigue visible: 1) pulsar "Reproducir" y "Siguiente"; 2) repetir la preparación y tocar la notificación. Si no sigue visible, abrir Sonus desde su icono.
- **Resultado esperado:** No suena nada y no aparece ningún error ni aviso de cierre. Al tocar la notificación o el icono se ve la biblioteca, sin barra inferior.

### QA-11: Quitar de recientes

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:**

  | Estado | Resultado |
  |---|---|
  | P2 sonando | Sigue sonando, pasa a P3 y la notificación continúa |
  | Pista en preparación, justo tras "Siguiente" | La pista suena y la notificación continúa |
  | P2 en pausa | La notificación desaparece y el servicio se cierra |
  | Sesión detenida | No hay notificación y el servicio se cierra |
  | Cola terminada | La notificación desaparece y el servicio se cierra |

- **Pasos:** En cada estado, quitar Sonus de recientes. Comprobar el servicio con `adb shell dumpsys activity services com.estebancoloradogonzalez.sonus`.
- **Resultado esperado:** El de la tabla.

### QA-12: Ninguna pista llega a sonar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-02
- **Pasos:** 1) Reproducir el álbum D y esperar 30 segundos en pantalla; 2) repetir yendo a la pantalla de inicio justo después de tocarlo; 3) repetir borrando los archivos en vez de dañarlos; 4) reproducir la cola A.
- **Resultado esperado:** Sonus no se cierra en ningún caso, la cola queda terminada y no queda notificación. En el paso 4, P1 suena con su notificación.

### QA-13: Sin permiso de notificaciones

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 11
- **Datos de prueba:** Android 13 o superior con el permiso denegado
- **Pasos:** Reproducir la cola A, apagar la pantalla 10 minutos y usar después otra aplicación. Anotar si se ven los controles de Sonus.
- **Resultado esperado:** El audio no se corta y Sonus no muestra errores ni pide el permiso. Que los controles se vean o no es válido.

### QA-14: Procesador activo solo al sonar

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** RN-01, RN-06
- **Pasos:** Consultar `adb shell dumpsys power` y `adb shell dumpsys wifi` con P2 sonando, durante una llamada entrante, en pausa, detenida, con la cola terminada y tras quitar la única pista de la cola.
- **Resultado esperado:** `dumpsys power` muestra un bloqueo de activación del reproductor de Sonus con P2 sonando y, si va a continuar sola, durante la llamada; en los demás estados, no. `dumpsys wifi` no muestra ninguno de Sonus.

### QA-15: Cuándo hay notificación

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** RN-02
- **Datos de prueba:**

  | Situación | Notificación |
  |---|---|
  | Aplicación recién abierta, sin sesión | No |
  | P2 sonando | Sí |
  | P2 en pausa | Sí |
  | Cola terminada tras P5 | Sí |
  | "Detener" | No |
  | Retomar después de detener | Sí, cuando la pista va a sonar |
  | Quitar la única pista de la cola | No |

- **Pasos:** Llegar a cada situación y mirar la notificación.
- **Resultado esperado:** El de la tabla.

### QA-16: La biblioteca cambia mientras suena

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Datos de prueba:** Archivo de P2 eliminado; y título de P2 cambiado en el archivo con otra herramienta
- **Pasos:** En cada caso, con P2 sonando, escanear, y pausar y reanudar.
- **Resultado esperado:** En cada momento, la notificación muestra el mismo título y artista que la pantalla de reproducción completa.

### QA-17: Nada se inicia solo

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** 1) Con P2 sonando, cerrar el proceso con `adb shell run-as com.estebancoloradogonzalez.sonus kill -9 <pid>` en una versión de depuración y esperar 2 minutos; 2) con P2 sonando, reiniciar el dispositivo.
- **Resultado esperado:** Sonus no vuelve a reproducir hasta que el Oyente lo pida.

### QA-18: Canal de notificaciones

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** En una instalación nueva, y en otra actualizada desde la versión anterior después de haber reproducido algo, reproducir P1, cambiar de pista varias veces y abrir los ajustes de notificaciones de Sonus.
- **Resultado esperado:** Hay un único canal de reproducción, "Reproducción", y no aparece "Está sonando". La notificación no emitió sonido ni vibración.

### QA-19: Sin datos de comportamiento

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-09
- **Pasos:** Comparar el esquema de la base de datos antes y después de la historia, y revisar los datos guardados tras usar la notificación.
- **Resultado esperado:** No hay tablas ni columnas nuevas, ni registros de uso de la notificación.

### QA-20: Pantalla apagada cuando la pista siguiente no entra sola

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 1
- **Datos de prueba:**

  | Cola | Resultado |
  |---|---|
  | Cola A en aleatorio | Suenan las cinco, en el orden de "Cola" |
  | P1, una pista dañada y P3 | Tras P1 suena P3 |
  | P1 y un podcast con punto en 40:00, preparado en la base de datos | Tras P1, el podcast suena desde 40:00 |

- **Pasos:** Reproducir cada cola desde el principio, apagar la pantalla y no tocar el dispositivo.
- **Resultado esperado:** El de la tabla, sin que la reproducción se detenga.

### QA-21: Pistas saltadas u omitidas

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 4, RN-03
- **Datos de prueba:** Cola A, con el archivo de P4 dañado
- **Pasos:** Con P1 sonando, grabar la pantalla con la notificación desplegada y pulsar "Siguiente" tres veces seguidas.
- **Resultado esperado:** Suena P5. La notificación pasa de P1 a P5 sin mostrar los datos de P2, P3 ni P4.
