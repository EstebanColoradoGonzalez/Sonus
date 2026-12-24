# Historia de Usuario

**Como** El Oyente,
**Quiero** crear una playlist con el nombre que yo elija,
**Para** organizar mi audio según mis propios criterios, además de por sus etiquetas.

## Descripción

Sonus organiza la biblioteca por las etiquetas de los archivos. Las playlists añaden una segunda forma de organizarla, que decide el Oyente. Esta historia pone la base: una pestaña "Playlists" en "Mi Biblioteca", donde el Oyente crea playlists vacías y ve las que tiene.

**Limitación conocida:** las playlists todavía no se pueden abrir ni llenar. Eso llega con US-034.

---

## Criterios de Aceptación

### Escenario 1: Crear una playlist

- **Dado** que el Oyente está en la pestaña "Playlists"
- **Cuando** pulsa "Nueva playlist", escribe un nombre y pulsa "Crear"
- **Entonces** el diálogo se cierra, aparece el aviso "Playlist creada" y la playlist se ve en la lista, sin que el Oyente tenga que desplazarla

### Escenario 2: Todavía no hay playlists

- **Dado** que no hay ninguna playlist
- **Cuando** el Oyente abre la pestaña "Playlists"
- **Entonces** ve "No hay playlists en tu biblioteca." y el botón "Nueva playlist"

### Escenario 3: Nombre vacío

- **Dado** que el diálogo está abierto
- **Cuando** el nombre está vacío o solo tiene espacios
- **Entonces** "Crear" está desactivado y no se puede crear la playlist, tampoco desde el teclado

### Escenario 4: Nombre repetido

- **Dado** que existe la playlist "Para correr"
- **Cuando** el Oyente crea otra llamada "Para correr"
- **Entonces** se crea, y la lista muestra las dos

### Escenario 5: Nombre demasiado largo

- **Dado** que el diálogo está abierto
- **Cuando** el Oyente escribe o pega un texto de más de 100 caracteres
- **Entonces** el campo conserva solo los primeros 100

### Escenario 6: Cancelar

- **Dado** que el diálogo está abierto, con o sin un nombre escrito
- **Cuando** el Oyente pulsa "Cancelar", vuelve atrás o toca fuera del diálogo
- **Entonces** el diálogo se cierra sin preguntar, no se crea nada y, al abrirlo de nuevo, el campo está vacío

### Escenario 7: Biblioteca sin pistas

- **Dado** que la biblioteca no tiene pistas
- **Cuando** el Oyente abre la pestaña "Playlists"
- **Entonces** puede crear una playlist y ver las que tiene, y la pestaña no muestra "Tu biblioteca está vacía…"

### Escenario 8: No se puede guardar

- **Dado** que el Oyente escribió un nombre válido
- **Cuando** pulsa "Crear" y falla el guardado
- **Entonces** no se crea nada, y el diálogo sigue abierto con el nombre escrito y el mensaje "No se pudo crear la playlist. Inténtalo de nuevo"

### Escenario 9: Las playlists se conservan

- **Dado** que el Oyente creó una playlist
- **Cuando** cierra y vuelve a abrir Sonus, escanea la biblioteca o quita una carpeta fuente
- **Entonces** la playlist sigue en la lista con el mismo nombre

### Escenario 10: Actualizar Sonus

- **Dado** que el Oyente usaba una versión de Sonus sin playlists
- **Cuando** la actualiza
- **Entonces** conserva sus carpetas, sus pistas, los tipos que asignó, su sesión y sus puntos de escucha, y la pestaña "Playlists" aparece vacía

---

## Reglas de Negocio

- **RN-01 [Nombre]:** Se quitan los espacios del principio y del final, y los saltos de línea pegados se cambian por espacios. El resto se guarda tal como se escribió. No puede quedar vacío. Sonus no propone un nombre.
- **RN-02 [Largo máximo]:** El campo admite 100 caracteres, contados antes de quitar los espacios de los extremos. Un emoji cuenta como un carácter y nunca se parte.
- **RN-03 [Repetidos]:** Se permiten nombres iguales, sin aviso.
- **RN-04 [Orden]:** La lista va en orden alfabético, sin distinguir mayúsculas ni tildes; la "ñ" va después de la "n". Entre nombres iguales para ese orden, va primero la creada antes. "Ordenar" no la afecta, como en "Géneros", "Artistas" y "Álbumes".
- **RN-05 [Una por orden]:** Pulsar "Crear" varias veces seguidas crea una sola playlist. Mientras se guarda, el diálogo no responde.
- **RN-06 [Nace vacía]:** La playlist se crea sin pistas. Sonus nunca crea playlists por su cuenta.
- **RN-07 [Independiente de lo demás]:** Crear una playlist no cambia los archivos, las pistas, la cola ni lo que suena.
- **RN-08 [Búsqueda]:** El buscador sigue encontrando pistas, no playlists. Con texto escrito, la pestaña "Playlists" muestra las pistas de toda la biblioteca que coinciden y oculta "Nueva playlist". Al borrarlo, vuelve la lista de playlists.

---

## Interfaz

Boceto: [032.preview.txt](./032.preview.txt).

**Pestaña "Playlists":** en "Mi Biblioteca", después de "Álbumes". El botón "Nueva playlist" está encima de la lista y se ve siempre, salvo durante una búsqueda. Cada fila muestra solo el nombre, en una línea; si no cabe, termina en "…". Tocar una fila no hace nada, y no aparenta ser un botón.

**Diálogo "Nueva playlist":** se abre con el campo activo y el teclado visible.

| Control | Detalle |
|---|---|
| "Nombre" | Texto de una línea. La tecla de confirmar del teclado equivale a "Crear" |
| "Cancelar" | Cierra sin crear |
| "Crear" | Activo solo con un nombre válido |

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Lista vacía | "No hay playlists en tu biblioteca." | Pestaña |
| Éxito | "Playlist creada" | Aviso en la biblioteca |
| Fallo al guardar | "No se pudo crear la playlist. Inténtalo de nuevo" | Diálogo, hasta cambiar el nombre o volver a pulsar "Crear" |

**Estados:**

- **Carga:** el indicador que ya usan las demás pestañas. La lista aparece en menos de 500 ms.
- **Giro de la pantalla:** conserva el diálogo abierto, lo escrito y el mensaje de error. Si se estaba guardando, termina y se crea una sola playlist.

---

## Alcance y Continuidad

**Extiende:** las pestañas de US-010 y la búsqueda de US-011.

**Fuera de alcance:**

- Renombrar (US-033), agregar pistas (US-034), quitarlas (US-035), reordenarlas (US-036) y eliminar la playlist (US-037)
- Abrir una playlist, y crearla desde el menú "⋮" de una pista
- Mostrar cuántas pistas tiene
- Buscar playlists, o elegir cómo se ordenan

**Queda para US-034**, por decisión del PO, porque ninguna historia del mapa lo cubría:

- Ver las pistas de una playlist en su orden (US-010, Escenario 7)
- Reproducir una playlist (US-013, Escenario 4)

**Historias relacionadas:** US-010, US-011 y US-013, ya implementadas. US-033 a US-037, pendientes.

**Referencias:** EPIC-06, Release 1.2 | [RF-05], [RF-12] | [RNF-01], [RNF-07], [RNF-08] | CT-02, CT-07, CT-08, CT-10 | SDD §1.2 (vía subjetiva), §1.3 (Ciclo de Gestión de Playlist), Invariante 3 | `TRG-PLST-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Pestañas de la biblioteca (`BrowseDimension`, `LibraryScreen`) | Existen cinco, sin "Playlists" | Extender |
| Mensaje de biblioteca vacía (`EmptyBody`) | Sale en cualquier pestaña sin contenido si no hay pistas | Exceptuar "Playlists" (Escenario 7) |
| Búsqueda y "Ordenar" (`LibraryViewModel`) | Existen, comunes a todas las pestañas | Conservar (RN-04, RN-08) |
| Avisos de la biblioteca (`LibraryUiEvent`) | Existen | Extender |
| Tabla de playlists | No existe. `SonusDatabase` está en la versión 4 | Construir, con su migración |
| Reglas, repositorio y casos de uso de playlists | No existen | Construir |
| Errores `ERR_VALIDATION_BLANK_NAME` y `ERR_STORAGE_IO` | Solo en el contrato | Construir |
| Módulo `:feature:playlists` | Solo su `build.gradle.kts` | Ver avisos |

**Avisos para el desarrollo:**

- Un `:feature` no puede usar otro. La pestaña está en `:feature:library`, así que hay que decidir en el plan dónde va el diálogo.
- Las listas actuales ordenan con `COLLATE NOCASE`, que distingue tildes y solo ignora mayúsculas en letras sin tilde: no cumple la RN-04.
- Para esta historia basta la tabla `playlist`. `playlist_track` hace falta desde US-034, junto con la purga que aplazaron US-006 (Escenario 3), US-007 y US-008.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `architecture_blueprint.md` §3 (`C-01`) | Las playlists tienen una ruta propia | La lista es una pestaña de la biblioteca |
| `interfaces_contract.md`, `TRG-PLST-01` | El nombre solo debe no quedar vacío | Además, 100 caracteres como máximo y sin saltos de línea (RN-01, RN-02) |
| `interfaces_contract.md`, `TRG-PLST-01` | El único fallo es el nombre vacío | También puede fallar el guardado (Escenario 8), con `ERR_STORAGE_IO` |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar | Al crear una playlist, Sonus informa al primer fallo y el Oyente decide si reintenta (Escenario 8) |
| `interfaces_contract.md` §2.5 | No describe cómo se consulta la lista de playlists | Se observa en orden alfabético (RN-04) |
