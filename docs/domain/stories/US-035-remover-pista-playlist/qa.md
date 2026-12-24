# Casos de Prueba — Historia #035: Remover una pista de una playlist

**Historia:** [historia.md](./historia.md)

## Datos base

- Pistas de música reproducibles A, B, C y D, con esos títulos. N es una pista de música marcada "No reproducible" después de añadirla a su playlist.
- Playlists "Para correr", con A, B y C, en ese orden, y "Ánimo", con D y B.
- Sin sesión de reproducción, sin escaneo, y con el aleatorio y la repetición desactivados, salvo que el caso diga otra cosa.
- **Quitar X de L:** abrir L, pulsar "⋮" en X y elegir "Quitar de la playlist".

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
| RN-01 | QA-06, QA-07 |
| RN-02 | QA-01, QA-03 |
| RN-03, RN-04 | QA-01 |
| RN-05 | QA-01, QA-09, QA-10 |
| RN-06 | QA-02, QA-12 |
| RN-07 | QA-11 |
| RN-08 | QA-12 |
| Interfaz: lector de pantalla | QA-03 |
| Interfaz: varias seguidas, desplazamiento, salir y giro | QA-13, QA-14 |

## Casos

### QA-01: Quitar una pista

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-02, RN-03, RN-04, RN-05
- **Pasos:** Quitar B de "Para correr". Pulsar "‹ Volver". Repetir desde los datos base, quitando A, la primera, y otra vez quitando C, la última.
- **Resultado esperado:** Cada vez, sin ninguna pregunta y en menos de 500 ms, la pista desaparece y aparece "Quitada de «Para correr»". Quedan A, C; B, C; y A, B. El Oyente sigue en la playlist, y al volver la lista muestra "2 pistas".

### QA-02: Quitar la última pista

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-06
- **Datos de prueba:** playlist "Una", solo con A.
- **Pasos:** Quitar A de "Una". Pulsar "‹ Volver".
- **Resultado esperado:** Aparecen "Quitada de «Una»" y "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista.", sin "Reproducir en aleatorio" y sin que quede el indicador de carga. "Una" sigue en la lista, con "0 pistas".

### QA-03: Quitar una pista "No reproducible"

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-02, Interfaz (lector de pantalla)
- **Datos de prueba:** "Para correr" con A, N y C.
- **Pasos:** Abrir "Para correr" y tocar la fila de N. Con el lector de pantalla, situarse en su "⋮". Pulsar "⋮" en N y elegir "Quitar de la playlist".
- **Resultado esperado:** N muestra "No reproducible" y "⋮". Tocar su fila no hace nada. El botón se anuncia "Opciones de N". El menú solo tiene "Quitar de la playlist". Al final aparece "Quitada de «Para correr»" y quedan A y C.

### QA-04: Quitar con una búsqueda activa

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Escenario 4
- **Datos de prueba:** A y B son del artista "Zeta"; C, no.
- **Pasos:** Dentro de "Para correr", buscar "zeta" y quitar A. Quitar B. Pulsar "Limpiar". Buscar "c", quitar C y pulsar "Limpiar".
- **Resultado esperado:** Al quitar A se ve solo B, con "zeta" escrito. Al quitar B aparece "No se encontraron pistas." y sigue "Reproducir en aleatorio". Al limpiar se ve C. Al quitar C aparece "No se encontraron pistas.", sin "Reproducir en aleatorio", y al limpiar, el mensaje de playlist vacía.

### QA-05: La opción solo aparece dentro de una playlist

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Pasos:** Abrir "⋮" en A desde "Música", su álbum y los resultados de una búsqueda en la pestaña "Playlists". Abrir "⋮" en un podcast desde "Podcasts". Buscar N en "Música". Abrir "⋮" en A dentro de "Para correr".
- **Resultado esperado:** Solo el último menú tiene "Quitar de la playlist", al final, después de "Editar información". En "Música", N muestra "No reproducible" y no tiene "⋮".

### QA-06: La pista sigue en los demás lugares

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-01
- **Datos de prueba:** podcast P, con su punto de escucha en 10:00, en "Para correr".
- **Pasos:** Quitar B y P de "Para correr". Abrir "Ánimo", "Música" y "Podcasts". Escanear la biblioteca.
- **Resultado esperado:** "Ánimo" sigue D, B. B y P siguen en la biblioteca, con la misma información, también después de escanear. P conserva su punto de escucha en 10:00.

### QA-07: Quitar una pista que está en la cola

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 7, RN-01
- **Pasos:** Con la repetición en "Toda la cola", tocar B en "Para correr". Volver a la playlist, y quitar B y C. Abrir "Cola" y pulsar "Siguiente". Volver a la playlist y tocar A. Repetir desde los datos base con el aleatorio activo, anotando el orden de "Cola" antes de quitar B y C.
- **Resultado esperado:** B no se interrumpe al quitarla. La cola sigue A, B, C, con la repetición igual, y "Siguiente" reproduce C. Al tocar A, la cola es solo A. Con el aleatorio, la cola conserva el orden anotado y el modo sigue activo.

### QA-08: Falla al quitar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Pasos:** Provocar un fallo al guardar y quitar B de "Para correr". Quitar el fallo y repetir.
- **Resultado esperado:** La primera vez aparece "No se pudo quitar la pista. Inténtalo de nuevo" y se ven A, B, C. La segunda aparece "Quitada de «Para correr»" y quedan A y C. Sonus no se cierra.

### QA-09: El cambio se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-05
- **Pasos:** Quitar B de "Para correr". Terminar el proceso y abrir Sonus. Escanear la biblioteca. Abrir "Para correr".
- **Resultado esperado:** Se ven A y C, en ese orden.

### QA-10: Volver a añadir

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-05
- **Pasos:** Quitar A de "Para correr" y añadirla otra vez desde "Música". Quitar C y añadir D.
- **Resultado esperado:** Tras el primer paso aparece "Añadida a «Para correr»" y la playlist queda B, C, A. Al final queda B, A, D.

### QA-11: La pista ya no está en la playlist

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Enviar dos veces seguidas la orden de quitar B de "Para correr". Repetir con una pista que un escaneo eliminó de la biblioteca justo antes de la orden.
- **Resultado esperado:** B se quita una vez, con un solo aviso, y quedan A y C. Con la pista eliminada no hay aviso, ni de éxito ni de error, y las demás no cambian.

### QA-12: Pistas no encontradas

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-06, RN-08
- **Datos de prueba:** "Para correr" con A y B. El archivo de B se borró, y Sonus no lo encontró al reproducirla.
- **Pasos:** Abrir "Para correr" y quitar A. Escanear la biblioteca. Desde los datos base, abrir el menú de B, hacer que Sonus deje de encontrarla y enviar la orden de quitarla.
- **Resultado esperado:** B no se ve en ningún momento. Al quitar A aparecen el aviso y el mensaje de playlist vacía. Después de escanear, la playlist sigue vacía y en la lista, con "0 pistas". En el último paso, B sale de la playlist y aparece "Quitada de «Para correr»".

### QA-13: Varias seguidas y desplazamiento

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (varias seguidas, desplazamiento)
- **Datos de prueba:** playlist con 100 pistas, de T001 a T100.
- **Pasos:** Bajar hasta T050 y quitar T050, T051 y T052 sin esperar a que se cierre el aviso.
- **Resultado esperado:** Quedan 97 pistas, y T053 va justo después de T049. Se ve un solo aviso a la vez, y T049 y T053 siguen a la vista.

### QA-14: Salir de la playlist mientras se guarda

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** Interfaz (salir antes de que termine, giro)
- **Datos de prueba:** una sesión en pausa.
- **Pasos:** Con un guardado lento, quitar B de "Para correr" y pulsar "‹ Volver" antes de que termine. Repetir abriendo el reproductor en lugar de volver, y regresar después a la biblioteca. Repetir girando la pantalla.
- **Resultado esperado:** Cada vez B se quita una sola vez, con un solo aviso "Quitada de «Para correr»": en la lista de playlists, que muestra "2 pistas"; al regresar a la biblioteca; y en la playlist.
