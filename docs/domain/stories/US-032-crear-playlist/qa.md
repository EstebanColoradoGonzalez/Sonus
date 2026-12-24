# Casos de Prueba — Historia #032: Crear una playlist

**Historia:** [historia.md](./historia.md)

## Datos base

- Biblioteca con pistas, entre ellas "Eterna Soledad", de Enanitos Verdes.
- Sin playlists, sin sesión de reproducción y sin escaneo, salvo que el caso diga otra cosa.
- **Crear X:** en la pestaña "Playlists", pulsar "Nueva playlist", escribir X y pulsar "Crear".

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
| RN-01 | QA-04, QA-12 |
| RN-02 | QA-06 |
| RN-03 | QA-05 |
| RN-04 | QA-05, QA-13 |
| RN-05 | QA-14 |
| RN-06 | QA-03, QA-11 |
| RN-07 | QA-15 |
| RN-08 | QA-16 |
| Interfaz: carga y giro | QA-17, QA-18 |

## Casos

### QA-01: Crear una playlist

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1
- **Pasos:** Pulsar "Nueva playlist", escribir "Para correr" y pulsar "Crear". Repetir con "Viajes", confirmando con el teclado. Tocar una fila.
- **Resultado esperado:** El diálogo se abre con el campo activo y el teclado visible. Cada vez se cierra, aparece "Playlist creada" y la playlist se ve en la lista. Tocar la fila no hace nada.

### QA-02: La nueva queda a la vista en una lista larga

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 1
- **Datos de prueba:** 40 playlists, de "Lista 01" a "Lista 40".
- **Pasos:** Con la lista al principio, crear "Zamba". Con la lista al final, crear "Ánimo".
- **Resultado esperado:** Las dos veces, la playlist nueva se ve sin desplazar la lista a mano.

### QA-03: Pestaña sin playlists

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 2, RN-06
- **Pasos:** Abrir la pestaña "Playlists".
- **Resultado esperado:** Está después de "Álbumes". Muestra "No hay playlists en tu biblioteca." y "Nueva playlist".

### QA-04: Nombre vacío

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-01
- **Pasos:** Abrir el diálogo y, sin escribir nada, usar la tecla de confirmar. Repetir con tres espacios. Escribir "A" y borrarla.
- **Resultado esperado:** "Crear" solo está activo mientras el campo contiene "A". El diálogo sigue abierto y no se crea nada.

### QA-05: Nombre repetido

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 4, RN-03, RN-04
- **Pasos:** Crear "para correr" y después "Para correr" dos veces.
- **Resultado esperado:** Se crean las tres, sin aviso de repetición. La lista muestra "para correr", "Para correr" y "Para correr", en ese orden.

### QA-06: Largo máximo

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 5, RN-02
- **Datos de prueba:** textos de 99, 100 y 101 letras; 99 letras seguidas de un emoji y una letra.
- **Pasos:** Escribir 100 letras e intentar una más. Pegar cada texto en un campo vacío y crear la playlist.
- **Resultado esperado:** Los textos de 99 y 100 quedan completos y del de 101 quedan los primeros 100. Del último quedan las 99 letras y el emoji entero, sin la letra final. En la lista, el nombre ocupa una línea y termina en "…" si no cabe.

### QA-07: Cancelar

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 6
- **Pasos:** Escribir "Prueba" y pulsar "Cancelar". Repetir volviendo atrás y tocando fuera. Abrir el diálogo otra vez.
- **Resultado esperado:** El diálogo se cierra sin preguntar, no se crea nada y el campo vuelve a abrirse vacío.

### QA-08: Biblioteca sin pistas

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Pasos:** Sin pistas en la biblioteca, abrir "Playlists", crear "Para correr" y abrir "Álbumes".
- **Resultado esperado:** "Playlists" muestra primero "No hay playlists en tu biblioteca." y después "Para correr". "Álbumes" sigue mostrando "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar."

### QA-09: Falla el guardado

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Pasos:** Provocar un fallo al guardar y crear "Para correr". Pulsar "Crear" otra vez, con un guardado lento simulado. Cambiar el nombre. Quitar el fallo y pulsar "Crear".
- **Resultado esperado:** El diálogo sigue abierto con "Para correr" y "No se pudo crear la playlist. Inténtalo de nuevo". El mensaje desaparece al volver a pulsar "Crear", reaparece si falla de nuevo y desaparece al cambiar el nombre. Al final se crea una sola playlist. Sonus no se cierra.

### QA-10: Las playlists se conservan

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Pasos:** Crear "Para correr". Terminar el proceso de Sonus y abrirlo. Escanear. Quitar la única carpeta fuente.
- **Resultado esperado:** "Para correr" sigue en la lista después de cada paso.

### QA-11: Actualizar desde una versión sin playlists

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 10, RN-06
- **Datos de prueba:** versión anterior con una carpeta, pistas, un podcast con punto de escucha y una sesión en pausa.
- **Pasos:** Instalar la versión nueva encima, abrir Sonus y crear una playlist.
- **Resultado esperado:** Todo lo anterior se conserva. "Playlists" aparece vacía y la playlist se crea.

### QA-12: El nombre se guarda como se escribió

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Datos de prueba:** "  Para  correr  "; "Mañana ☀ (2026)"; "Rock" y "Pop" pegados en dos líneas.
- **Pasos:** Crear una playlist con cada texto.
- **Resultado esperado:** Quedan "Para  correr", con sus dos espacios intermedios, "Mañana ☀ (2026)" y "Rock Pop".

### QA-13: Orden alfabético

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** RN-04
- **Pasos:** Crear, en este orden, "viajes", "Zamba", "Ánimo", "concentración", "Árbol", "Banda", "Ñame" y "Nube". Cambiar "Ordenar" a "Título Z→A".
- **Resultado esperado:** La lista muestra "Ánimo", "Árbol", "Banda", "concentración", "Nube", "Ñame", "viajes" y "Zamba", y no cambia con "Ordenar".

### QA-14: Pulsaciones repetidas

- **Tipo:** Borde
- **Prioridad:** Alta
- **Cubre:** RN-05
- **Pasos:** Escribir "Para correr" y pulsar "Crear" varias veces muy seguidas. Repetir combinando el botón y la tecla de confirmar. Con un guardado lento simulado, intentar cambiar el nombre, cancelar y volver atrás.
- **Resultado esperado:** Cada vez se crea una sola playlist. Mientras se guarda, el diálogo no responde.

### QA-15: No afecta a la reproducción

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-07
- **Pasos:** Con un álbum sonando, crear una playlist y abrir "Cola".
- **Resultado esperado:** El sonido no se corta, y la cola y la biblioteca no cambian.

### QA-16: Buscar en la pestaña

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** RN-08
- **Pasos:** Crear "Soledad". En "Playlists", buscar "soledad" y después pulsar "Limpiar".
- **Resultado esperado:** Con texto aparece la pista "Eterna Soledad", y no la playlist ni "Nueva playlist". Al limpiar vuelven las dos.

### QA-17: Girar la pantalla

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** Interfaz, Estados
- **Pasos:** Abrir el diálogo, escribir "Para correr" y girar la pantalla. Repetir con el mensaje de error visible y durante un guardado lento simulado.
- **Resultado esperado:** El diálogo sigue abierto con "Para correr", y con el mensaje de error si estaba. El guardado en curso termina y se crea una sola playlist.

### QA-18: Carga de la lista

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** Interfaz, Estados
- **Datos de prueba:** 200 playlists.
- **Pasos:** Abrir la pestaña "Playlists" desde "Géneros".
- **Resultado esperado:** La lista aparece en menos de 500 ms, sin mostrar antes "No hay playlists en tu biblioteca."
