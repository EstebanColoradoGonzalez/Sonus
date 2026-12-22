# Casos de Prueba — Historia #015: Avanzar y retroceder de pista (siguiente / anterior)

**Historia:** [historia.md](./historia.md) | **Autor:** Esteban Colorado González | **Fecha:** 2026-12-22

## Alcance de las Pruebas

Se prueba el avance y retroceso de pista desde la pantalla de reproducción completa, la notificación, la pantalla de bloqueo y los auriculares con botones, junto con el guardado de la pista actual y del punto de escucha de los podcasts.

Queda fuera: mini-reproductor, repetición, aleatorio, aviso de "pista omitida", detención a mitad de la cola, podcasts que entran por avance automático y restauración tras cierre forzado.

## Precondiciones y Datos Base

- Repetición y aleatorio desactivados.
- Todas las pistas están en una Carpeta Fuente ya escaneada.

**Cola A (música),** álbum "Big Bang" de Enanitos Verdes, reproducido desde la vista de álbum:

| Pista | Título | Duración |
|---|---|---|
| P1 | Lamento Boliviano | 3:42 |
| P2 | Mi Primer Día Sin Ti | 4:05 |
| P3 | Eterna Soledad | 4:20 |
| P4 | Mejor No Hablemos de Amor | 3:55 |
| P5 | Big Bang | 3:30 |

**Cola B (mixta),** álbum de prueba "Mezcla":

| Pista | Título | Tipo | Duración | Punto guardado |
|---|---|---|---|---|
| M1 | Intro | Música | 2:00 | No aplica |
| M2 | Historia del Rock, episodio 1 | Podcast | 60:00 | Ninguno |
| M3 | Puente | Música | 3:00 | No aplica |
| M4 | Historia del Rock, episodio 2 | Podcast | 45:00 | 12:30 |

**Pista dañada:** archivo de audio truncado que ocupa el lugar indicado en cada caso.

**Tolerancia de posición:** ±1 segundo al comparar posiciones guardadas o de inicio. No aplica al umbral de 3 s.

## Matriz de Cobertura

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-02 |
| Escenario 4 | QA-03 |
| Escenario 5 | QA-04, QA-05 |
| Escenario 6 | QA-06, QA-07 |
| Escenario 7 | QA-08 |
| Escenario 8 | QA-09 |
| Escenario 9 | QA-10 |
| Escenario 10 | QA-12 |
| Escenario 11 | QA-13 |
| Escenario 12 | QA-14 |
| Escenario 13 | QA-11 |
| RN-01 | QA-01 |
| RN-02 | QA-02 |
| RN-03 | QA-03, QA-04 |
| RN-04 | QA-06, QA-07 |
| RN-05 | QA-08 |
| RN-06 | QA-09, QA-10, QA-11 |
| RN-07 | QA-13 |
| RN-08 | QA-05 |
| RN-09 | QA-15 |
| Estados de los controles | QA-16 |

---

## Casos de Prueba

### QA-01: Avanzar a la pista siguiente

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01
- **Precondiciones:** Cola A, P1 sonando
- **Pasos:**
  1. Pulsar "Siguiente" en la pantalla de reproducción completa.
- **Resultado esperado:** P2 suena desde el inicio en menos de 1 segundo. La pantalla, la notificación y la pantalla de bloqueo muestran "Mi Primer Día Sin Ti".

### QA-02: Umbral de 3 segundos de "Anterior"

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenarios 2 y 3, RN-02
- **Precondiciones:** Cola A, P3 sonando
- **Datos de prueba:**

  | Posición en P3 | Resultado esperado |
  | --- | --- |
  | 0:01.000 | Suena P2 desde el inicio |
  | 0:03.000 | Suena P2 desde el inicio |
  | 0:03.001 | P3 se reinicia |
  | 2:15.000 | P3 se reinicia |

- **Pasos:**
  1. Llevar P3 a la posición indicada.
  2. Pulsar "Anterior" una vez.
- **Resultado esperado:** El indicado en la tabla, en menos de 1 segundo cuando cambia de pista. Al reiniciar, la posición en la cola no cambia.

### QA-03: Cambiar de pista estando en pausa

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-03
- **Precondiciones:** Cola A, P3 en pausa
- **Datos de prueba:**

  | Posición en P3 | Control | Pista que suena |
  | --- | --- | --- |
  | 1:00 | Siguiente | P4 |
  | 0:02 | Anterior | P2 |
  | 1:00 | Anterior | P3 desde el inicio |

- **Pasos:**
  1. Pausar P3 en la posición indicada.
  2. Pulsar el control.
- **Resultado esperado:** La pista indicada suena sin pulsar "Reproducir".

### QA-04: Primera pista y cola terminada

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-03
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Situación | Control | Resultado |
  | --- | --- | --- |
  | P1 en 0:02 | Anterior | P1 suena desde el inicio |
  | P5 en 1:00 | Siguiente | Se detiene; cola terminada |
  | Cola terminada | Siguiente | Sin efecto y sin error |
  | Cola terminada | Anterior | P5 suena desde el inicio |

- **Pasos:**
  1. Poner la cola en la situación indicada.
  2. Pulsar el control.
- **Resultado esperado:** El indicado en la tabla.

### QA-05: Sesión guardada al terminar la cola

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-08
- **Precondiciones:** Cola A
- **Datos de prueba:**

  | Forma de terminar | Cola | Pista señalada |
  | --- | --- | --- |
  | "Siguiente" en P5 | Completa | P5 |
  | Fin natural de P5 | Completa | P5 |
  | "Siguiente" en P4 | Con P5 dañada | P4 |

- **Pasos:**
  1. Terminar la cola de la forma indicada.
  2. Consultar la sesión guardada.
  3. Pulsar "Anterior".
- **Resultado esperado:** La sesión está detenida, señala la pista indicada y su posición es 0:00. Tras el paso 3, esa pista suena desde el inicio.

### QA-06: Omitir pistas no reproducibles en ambos sentidos

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-04
- **Precondiciones:** Cola A con las pistas dañadas indicadas
- **Datos de prueba:**

  | Pistas dañadas | Pista actual | Control | Resultado |
  | --- | --- | --- | --- |
  | P3 | P2 | Siguiente | Suena P4 |
  | P3 (archivo borrado tras el escaneo) | P2 | Siguiente | Suena P4 |
  | P3 | P4 en 0:02 | Anterior | Suena P2 |
  | P2 y P3 | P4 en 0:02 | Anterior | Suena P1 |
  | P1 y P2 | P3 en 0:02 | Anterior | P3 suena desde el inicio |

- **Pasos:**
  1. Situarse en la pista actual indicada.
  2. Pulsar el control una vez.
- **Resultado esperado:** El indicado en la tabla. Al retroceder, nunca suena una pista posterior a la actual.

### QA-07: Pista que falla cuando ya estaba sonando tras retroceder

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-04
- **Precondiciones:** Cola A con P2 dañada a partir de 1:00
- **Pasos:**
  1. Con P3 en 0:02, pulsar "Anterior".
  2. Dejar sonar P2 hasta el punto dañado.
- **Resultado esperado:** P2 suena y, al fallar, continúa P3.

### QA-08: Ráfagas de toques

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-05
- **Precondiciones:** Cola A, menos de 300 ms entre toques
- **Datos de prueba:**

  | Pista actual | Ráfaga | Resultado |
  | --- | --- | --- |
  | P1 | 3 × Siguiente | Suena P4 |
  | P1, con P2 dañada | 2 × Siguiente | Suena P4 |
  | P4 en 0:02 | 3 × Anterior | Suena P1 |
  | P4 en 1:00 | 3 × Anterior | Suena P2 |
  | P4 | 3 × Siguiente | Cola terminada |
  | P2 en 0:02 | 3 × Anterior | P1 suena desde el inicio |
  | P2 | 2 × Siguiente y 1 × Anterior | Suena P3 |

- **Pasos:**
  1. Situarse en la pista actual indicada.
  2. Ejecutar la ráfaga.
- **Resultado esperado:** El indicado en la tabla, en menos de 1 segundo desde el último toque. No se escucha ninguna pista intermedia.

### QA-09: Guardar el punto de escucha al abandonar un podcast

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-06
- **Precondiciones:** Cola B
- **Datos de prueba:**

  | Pista y posición | Control | Punto guardado |
  | --- | --- | --- |
  | M2 en 25:10 | Siguiente | M2: 25:10 |
  | M4 en 20:00 | Siguiente (última pista) | M4: 20:00 |
  | M3 en 1:30 | Siguiente | Ninguno para M3, por ser música |

- **Pasos:**
  1. Llevar la pista a la posición indicada.
  2. Pulsar el control.
  3. Consultar el punto de escucha.
- **Resultado esperado:** El indicado en la tabla.

### QA-10: Llegar a un podcast con y sin punto guardado

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenarios 5 y 9, RN-06
- **Precondiciones:** Cola B
- **Datos de prueba:**

  | Situación | Control | Resultado |
  | --- | --- | --- |
  | M3 sonando | Siguiente | M4 suena desde 12:30 |
  | M3 en 0:02, M2 con punto en 25:10 | Anterior | M2 suena desde 25:10 |
  | M1 sonando, M2 sin punto | Siguiente | M2 suena desde el inicio |
  | Cola terminada, M4 con punto en 20:00 | Anterior | M4 suena desde el inicio |

- **Pasos:**
  1. Preparar la situación indicada.
  2. Pulsar el control.
- **Resultado esperado:** El indicado en la tabla.

### QA-11: Doble "Anterior" en un podcast

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 13, RN-06
- **Precondiciones:** Cola B, M2 en 40:00
- **Datos de prueba:**

  | Tiempo tras el reinicio | Control de salida | Punto guardado de M2 |
  | --- | --- | --- |
  | 0:00.200 (ráfaga) | Anterior | 40:00 |
  | 0:03.000 | Anterior | 40:00 |
  | 0:02.000 | Siguiente | 40:00 |
  | 0:10.000 | Siguiente | 0:10 |

- **Pasos:**
  1. Pulsar "Anterior" y comprobar que M2 se reinicia.
  2. Esperar el tiempo indicado y pulsar el control de salida.
  3. Consultar el punto de escucha de M2.
- **Resultado esperado:** El indicado en la tabla. Con "Anterior" suena M1; con "Siguiente" suena M3.

### QA-12: Mismo resultado desde los controles del sistema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Precondiciones:** Cola B, aplicación en segundo plano
- **Datos de prueba:**

  | Superficie |
  | --- |
  | Notificación |
  | Pantalla de bloqueo |
  | Auriculares con botones |

- **Pasos:**
  1. Con M2 en 25:10, pulsar "Siguiente" en la superficie indicada.
  2. Antes de que M3 supere 3 s, pulsar "Anterior" en la misma superficie.
  3. Abrir la aplicación.
- **Resultado esperado:** Tras el paso 1 suena M3 y el punto de M2 queda en 25:10. Tras el paso 2 suena M2 desde 25:10. La aplicación muestra M2 y la sesión guardada señala M2.

### QA-13: Pista actual guardada ante cualquier cambio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 11, RN-07
- **Precondiciones:** Cola A, reproducción iniciada en P1
- **Datos de prueba:**

  | Causa del cambio | Pista señalada |
  | --- | --- |
  | "Siguiente" en P1 | P2 |
  | "Anterior" en P2 en 0:02 | P1 |
  | Fin natural de P1 | P2 |
  | Fin natural de P1, con P2 dañada | P3 |

- **Pasos:**
  1. Provocar el cambio de pista.
  2. Consultar la sesión guardada.
  3. Pausar en 0:45 y consultarla de nuevo.
- **Resultado esperado:** Tras el paso 2, la sesión señala la pista indicada en 0:00. Tras el paso 3, señala la misma pista en 0:45.

### QA-14: Sin sesión activa

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 12
- **Precondiciones:** Aplicación recién instalada, sin haber reproducido nada
- **Pasos:**
  1. Enviar "Siguiente" desde unos auriculares con botones.
  2. Enviar "Anterior".
- **Resultado esperado:** No suena nada, no aparece ningún error y la sesión guardada no cambia.

### QA-15: Sin datos de comportamiento

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-09
- **Precondiciones:** Cola A
- **Pasos:**
  1. Cambiar de pista diez veces, alternando ambos controles.
  2. Revisar los datos guardados por la aplicación.
- **Resultado esperado:** Solo consta el estado de la sesión y de la cola. No hay conteos, historial ni registro de saltos.

### QA-16: Estados y accesibilidad de los controles

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Detalle de Interfaz de Usuario
- **Precondiciones:** Cola A y lector de pantalla activo
- **Datos de prueba:**

  | Estado | Anterior | Reproducir/pausar | Siguiente |
  | --- | --- | --- | --- |
  | Reproduciendo | Habilitado | Visible | Habilitado |
  | En pausa | Habilitado | Visible | Habilitado |
  | Preparando | Habilitado | Visible | Habilitado |
  | Error transitorio | Habilitado | Oculto | Habilitado |
  | Cola terminada | Habilitado | Oculto | Deshabilitado |
  | Sin sesión | Oculto | Oculto | Oculto |

- **Pasos:**
  1. Llevar la pantalla de reproducción completa a cada estado.
  2. Recorrer los controles con el lector de pantalla.
- **Resultado esperado:** Los controles coinciden con la tabla y se anuncian como "Pista anterior" y "Pista siguiente".

---

**Total de casos:** 16
