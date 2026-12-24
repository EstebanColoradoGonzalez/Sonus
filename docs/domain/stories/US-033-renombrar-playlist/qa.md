# Casos de Prueba — Historia #033: Renombrar una playlist

**Historia:** [historia.md](./historia.md)

## Datos base

- Biblioteca con pistas, sin sesión de reproducción y sin escaneo, salvo que el caso diga otra cosa.
- Playlists creadas en este orden: "Para correr", "Viajes" y "Ánimo".
- **Renombrar X como Y:** en la pestaña "Playlists", pulsar "⋮" en X, elegir "Renombrar", sustituir el nombre por Y y pulsar "Guardar".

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
| RN-01 | QA-04, QA-06, QA-07, QA-11 |
| RN-02 | QA-05, QA-12 |
| RN-03 | QA-03, QA-06 |
| RN-04 | QA-13 |
| RN-05 | QA-01, QA-14 |
| Interfaz: fila, búsqueda y giro | QA-02, QA-15, QA-16 |

## Casos

### QA-01: Renombrar una playlist

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-05
- **Pasos:** Renombrar "Para correr" como "Gimnasio". Renombrar "Viajes" como "Ruta", confirmando con el teclado.
- **Resultado esperado:** Cada vez el diálogo se cierra y aparece "Playlist renombrada". La lista queda con tres playlists: "Ánimo", "Gimnasio" y "Ruta".

### QA-02: Menú y diálogo al abrirse

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 2, Interfaz
- **Datos de prueba:** además, una playlist con un nombre de 100 letras.
- **Pasos:** Mirar la lista y tocar el nombre de una fila. Pulsar "⋮" en "Para correr", elegir "Renombrar" y escribir "B" sin tocar antes el campo.
- **Resultado esperado:** Todas las filas tienen "⋮", también la del nombre largo, que termina en "…". Tocar el nombre no hace nada. El lector de pantalla anuncia el botón como "Opciones de Para correr". El menú solo contiene "Renombrar". El diálogo se abre con "Para correr" seleccionado, el teclado visible y "Guardar" desactivado. Al escribir, "B" sustituye todo el nombre y "Guardar" se activa.

### QA-03: Cambia de lugar en una lista larga

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 3, RN-03
- **Datos de prueba:** 40 playlists, de "Lista 01" a "Lista 40", en lugar de las de base.
- **Pasos:** Renombrar "Lista 01" como "Zamba". Con la lista al final, renombrar "Lista 40" como "Árbol".
- **Resultado esperado:** "Zamba" queda la última y "Árbol", la primera. Las dos veces, la playlist renombrada se ve sin desplazar la lista a mano.

### QA-04: Nombre vacío

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-01
- **Pasos:** Abrir el diálogo de "Para correr", borrar el nombre y usar la tecla de confirmar. Repetir con tres espacios.
- **Resultado esperado:** "Guardar" está desactivado, el diálogo sigue abierto y la playlist conserva su nombre.

### QA-05: Nombre sin cambios

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 5, RN-02
- **Pasos:** Abrir el diálogo de "Para correr" y usar la tecla de confirmar. Repetir con "  Para correr  ". Escribir "Para correr 2" y volver a dejar "Para correr".
- **Resultado esperado:** "Guardar" solo está activo mientras el campo contiene un nombre distinto. El diálogo sigue abierto y no aparece ningún aviso.

### QA-06: Nombre de otra playlist

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6, RN-01, RN-03
- **Pasos:** Renombrar "Viajes" como "Para correr". Después, renombrar la primera de las dos "Para correr" como "para correr".
- **Resultado esperado:** Las dos veces se guarda sin aviso de repetición. Al final la lista muestra "Ánimo", "para correr" y "Para correr": la primera creada sigue delante, aunque se renombró después.

### QA-07: Largo máximo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7, RN-01
- **Datos de prueba:** 100 letras "a"; 101 letras "b"; 99 letras "c" seguidas de un emoji y otra "c".
- **Pasos:** Renombrar "Para correr" con el primer texto, "Viajes" con el segundo y "Ánimo" con el tercero. Abrir el diálogo de la primera y añadir una "z" al final. Después, insertar una "z" al principio.
- **Resultado esperado:** Quedan las 100 "a", 100 "b", y las 99 "c" con el emoji entero. La "z" del final no entra y "Guardar" sigue desactivado. La del principio entra, se pierde la última "a" y "Guardar" se activa.

### QA-08: Cancelar

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 8
- **Pasos:** Abrir el diálogo de "Para correr" y pulsar "Cancelar" sin cambiar nada. Abrirlo, escribir "Prueba" y pulsar "Cancelar". Repetir volviendo atrás y tocando fuera. Abrirlo otra vez y cancelar. Abrir el diálogo de "Viajes".
- **Resultado esperado:** El diálogo se cierra sin preguntar y sin aviso, y la playlist sigue siendo "Para correr". Cada vez que se abre su diálogo, muestra "Para correr" y no "Prueba". El último diálogo muestra "Viajes".

### QA-09: Falla el guardado

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Pasos:** Provocar un fallo al guardar y renombrar "Para correr" como "Gimnasio". Pulsar "Guardar" otra vez, con un guardado lento simulado. Cambiar el nombre a "Gimnasio 2". Quitar el fallo y pulsar "Guardar".
- **Resultado esperado:** El diálogo sigue abierto con "Gimnasio" y "No se pudo renombrar la playlist. Inténtalo de nuevo", y la lista conserva "Para correr". El mensaje desaparece al volver a pulsar "Guardar", reaparece si falla de nuevo y desaparece al cambiar el nombre. Al final la playlist se llama "Gimnasio 2". Sonus no se cierra.

### QA-10: El nombre nuevo se conserva

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10
- **Pasos:** Renombrar "Para correr" como "Gimnasio". Terminar el proceso de Sonus y abrirlo. Escanear.
- **Resultado esperado:** Después de cada paso, la lista muestra "Gimnasio" y no "Para correr".

### QA-11: El nombre se guarda como se escribió

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Datos de prueba:** "  Para  andar  "; "Rock" y "Pop" pegados en dos líneas.
- **Pasos:** Renombrar "Viajes" con cada texto.
- **Resultado esperado:** Quedan "Para  andar", con sus dos espacios intermedios, y "Rock Pop".

### QA-12: Cambios mínimos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Pasos:** Renombrar "Ánimo" como "ánimo", después como "animo" y después como "ani mo". Renombrar "ani mo" como "ani  mo", con dos espacios.
- **Resultado esperado:** Las cuatro veces "Guardar" está activo, aparece "Playlist renombrada" y la lista muestra el nombre exacto.

### QA-13: Pulsaciones repetidas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-04
- **Pasos:** Escribir "Gimnasio" y pulsar "Guardar" varias veces muy seguidas, combinando el botón y la tecla de confirmar. Con un guardado lento simulado, intentar cambiar el nombre, cancelar y volver atrás.
- **Resultado esperado:** Aparece un solo aviso y la lista muestra "Gimnasio". Mientras se guarda, el diálogo no responde. Que se guarde una sola vez se comprueba con una prueba automatizada.

### QA-14: No afecta a lo demás

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-05
- **Pasos:** Con un álbum sonando, renombrar "Para correr" como "Gimnasio" y abrir "Cola".
- **Resultado esperado:** El sonido no se corta. La cola, las pistas, sus archivos y las otras dos playlists no cambian.

### QA-15: Durante una búsqueda

- **Tipo:** Integración
- **Prioridad:** Baja
- **Cubre:** Interfaz, Estados
- **Pasos:** Renombrar "Viajes" como "Ruta". En "Playlists", buscar "ruta" y pulsar "Limpiar".
- **Resultado esperado:** Con texto no aparece ninguna playlist ni la opción "Renombrar". Al limpiar vuelve la lista, con "Ruta".

### QA-16: Girar la pantalla

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** Interfaz, Estados
- **Pasos:** Abrir el diálogo de "Para correr", escribir "Gimnasio" y girar la pantalla. Repetir con el mensaje de error visible y durante un guardado lento simulado.
- **Resultado esperado:** El diálogo sigue abierto con "Gimnasio", y con el mensaje de error si estaba. El guardado en curso termina, el diálogo se cierra y el aviso aparece una sola vez. Que se guarde una sola vez se comprueba con una prueba automatizada.
