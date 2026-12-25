# Casos de Prueba — Historia #037: Eliminar una playlist

**Historia:** [historia.md](./historia.md)

## Datos base

- Pistas de música reproducibles A, B, C y D, con esos títulos.
- Playlists "Ánimo", con D y B; "Para correr", con A, B y C; y "Viajes", solo con A. Los contenidos van en ese orden.
- Sin sesión de reproducción, sin escaneo, sin búsqueda, y con el aleatorio y la repetición desactivados, salvo que el caso diga otra cosa.
- **Eliminar L:** en la pestaña "Playlists", pulsar "⋮" en L, elegir "Eliminar" y pulsar "Eliminar" en el diálogo.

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
| RN-01 | QA-04, QA-05 |
| RN-02 | QA-02 |
| RN-03 | QA-10 |
| RN-04 | QA-08 |
| RN-05 | QA-01 |
| RN-06 | QA-11 |
| RN-07 | QA-02 |
| RN-08 | QA-09 |
| Interfaz: nombre largo | QA-02 |
| Interfaz: búsqueda y desplazamiento | QA-12 |
| Interfaz: giro de la pantalla | QA-13 |

## Casos

### QA-01: Eliminar una playlist

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-05
- **Pasos:** Eliminar "Para correr".
- **Resultado esperado:** En menos de 500 ms el diálogo se cierra, "Para correr" desaparece y aparece "Playlist eliminada", sin opción de deshacer. Quedan "Ánimo" y "Viajes", en ese orden.

### QA-02: Texto de la confirmación

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-02, RN-07, Interfaz (nombre largo)
- **Datos de prueba:** además, "Vacía", sin pistas; "Mixta", con A, una pista "No reproducible" y otra que Sonus no encontró al reproducirla; y una playlist vacía con un nombre de 100 caracteres.
- **Pasos:** En cada playlist, pulsar "⋮", elegir "Eliminar", leer el diálogo y cancelar.
- **Resultado esperado:** El menú tiene "Renombrar" y "Eliminar", en ese orden. El título es "Eliminar «{nombre}»"; el de 100 caracteres se lee completo y los botones siguen a la vista. Ninguna playlist se elimina. Los mensajes son:
  - "Para correr": "Sus 3 pistas seguirán en tu biblioteca. Esta acción no se puede deshacer."
  - "Mixta": "Sus 2 pistas seguirán en tu biblioteca. Esta acción no se puede deshacer."
  - "Viajes": "Su pista seguirá en tu biblioteca. Esta acción no se puede deshacer."
  - "Vacía" y la del nombre largo: "Esta playlist no tiene pistas. Esta acción no se puede deshacer."

### QA-03: Cancelar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Abrir la confirmación de "Para correr" y pulsar "Cancelar". Repetir volviendo atrás, y otra vez tocando fuera del diálogo. Abrir "Para correr".
- **Resultado esperado:** Cada vez el diálogo se cierra sin aviso y la playlist sigue en la lista, con "3 pistas". Al abrirla se ven A, B y C.

### QA-04: Las pistas siguen en los demás lugares

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-01
- **Datos de prueba:** podcast P, con su punto de escucha en 10:00, también en "Para correr".
- **Pasos:** Eliminar "Para correr". Abrir "Ánimo", "Viajes", "Música" y "Podcasts". Comprobar los archivos de A, B, C y P en el dispositivo.
- **Resultado esperado:** "Ánimo" sigue D, B, y "Viajes" sigue con A. A, B, C y P siguen en la biblioteca, con la misma información, y sus archivos existen. P conserva su punto de escucha en 10:00.

### QA-05: Eliminar la playlist que suena

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-01
- **Pasos:** Con la repetición en "Toda la cola", tocar B en "Para correr". Volver a la lista y eliminar "Para correr". Abrir "Cola" y pulsar "Siguiente". Terminar el proceso y abrir Sonus. Repetir desde los datos base con el aleatorio activo, anotando el orden de "Cola" antes de eliminar.
- **Resultado esperado:** B no se interrumpe. La cola sigue A, B, C, con la repetición igual, y "Siguiente" reproduce C. Al abrir Sonus se restauran la cola A, B, C, la pista C y la repetición. Con el aleatorio, la cola conserva el orden anotado y el modo sigue activo.

### QA-06: Eliminar la última playlist

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6
- **Datos de prueba:** solo existe "Viajes".
- **Pasos:** Eliminar "Viajes". Pulsar "Nueva playlist" y crear "Otra".
- **Resultado esperado:** Aparecen "Playlist eliminada" y "No hay playlists en tu biblioteca.". Después, la lista muestra solo "Otra", con "0 pistas".

### QA-07: Playlists con el mismo nombre

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** Escenario 7
- **Datos de prueba:** otra playlist "Viajes", con B y C.
- **Pasos:** Eliminar la "Viajes" que tiene 1 pista. Abrir la que queda.
- **Resultado esperado:** Queda una sola "Viajes", con "2 pistas": B y C.

### QA-08: Falla al eliminar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8, RN-04
- **Pasos:** Provocar un fallo al guardar y eliminar "Para correr". Cancelar y abrir la playlist. Volver y abrir otra vez su confirmación. Pulsar "Eliminar", quitar el fallo y pulsar "Eliminar" de nuevo.
- **Resultado esperado:** Con el fallo, el diálogo sigue abierto con "No se pudo eliminar la playlist. Inténtalo de nuevo". Al cancelar, la playlist conserva A, B y C, en ese orden. Al abrir otra vez la confirmación no se ve el mensaje de error. Sin el fallo, la playlist se elimina y aparece "Playlist eliminada".

### QA-09: El cambio se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9, RN-08
- **Pasos:** Eliminar "Para correr". Terminar el proceso y abrir Sonus. Escanear la biblioteca. Abrir "Playlists", y el diálogo "Añadir a playlist" desde A. Revisar la base de datos.
- **Resultado esperado:** "Para correr" no aparece en ningún sitio. En la base no quedan la playlist, sus vínculos con las pistas ni un registro de que se eliminó.

### QA-10: Confirmar varias veces

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-03
- **Pasos:** Con un guardado lento, pulsar "Eliminar" tres veces seguidas en la confirmación de "Para correr". Antes de que termine, pulsar "Cancelar", volver atrás y tocar fuera.
- **Resultado esperado:** El diálogo no se cierra hasta que termina. Se elimina solo "Para correr", con un solo aviso.

### QA-11: La playlist ya no existe

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-06
- **Pasos:** Abrir la confirmación de "Para correr", eliminarla directamente en la base y pulsar "Eliminar".
- **Resultado esperado:** El diálogo se cierra sin aviso ni error, y las demás playlists no cambian.

### QA-12: Búsqueda y desplazamiento

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (búsqueda, desplazamiento)
- **Datos de prueba:** 50 playlists, de P01 a P50, en lugar de las de base.
- **Pasos:** Bajar hasta P25 y eliminarla. Escribir "a" en el buscador, y después borrarlo.
- **Resultado esperado:** P24 y P26 quedan juntas y a la vista. Con texto escrito se ven pistas, sin ninguna opción para eliminar playlists. Al borrarlo vuelven las 49 playlists.

### QA-13: Giro de la pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (giro de la pantalla)
- **Pasos:** Abrir la confirmación de "Para correr" y girar. Provocar un fallo, pulsar "Eliminar" y girar. Quitar el fallo y, con un guardado lento, pulsar "Eliminar" y girar antes de que termine.
- **Resultado esperado:** El diálogo sigue abierto tras los dos primeros giros, el segundo con su mensaje de error. Al final "Para correr" se elimina una sola vez, con un solo aviso.
