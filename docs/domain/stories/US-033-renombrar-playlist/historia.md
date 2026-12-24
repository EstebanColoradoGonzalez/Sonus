# Historia de Usuario

**Como** El Oyente,
**Quiero** cambiar el nombre de una playlist,
**Para** corregirlo o adaptarlo sin tener que crearla de nuevo.

## Descripción

US-032 permite crear playlists, pero su nombre no se puede cambiar. Esta historia añade a cada playlist de la pestaña "Playlists" un botón "⋮" con la opción "Renombrar". El nombre nuevo sigue las mismas reglas que al crearla.

---

## Criterios de Aceptación

### Escenario 1: Renombrar una playlist

- **Dado** que existe la playlist "Para correr"
- **Cuando** el Oyente pulsa su botón "⋮", elige "Renombrar", escribe "Gimnasio" y pulsa "Guardar"
- **Entonces** el diálogo se cierra, aparece el aviso "Playlist renombrada" y la lista muestra "Gimnasio" en lugar de "Para correr"

### Escenario 2: El diálogo parte del nombre actual

- **Dado** que existe la playlist "Para correr"
- **Cuando** el Oyente elige "Renombrar" en su menú
- **Entonces** el diálogo se abre con "Para correr" escrito y seleccionado, el teclado visible y "Guardar" desactivado

### Escenario 3: Cambia de lugar en la lista

- **Dado** que el nombre nuevo lleva la playlist a otra posición del orden alfabético
- **Cuando** el Oyente la renombra
- **Entonces** la playlist pasa a su nueva posición y se ve sin que el Oyente tenga que desplazar la lista

### Escenario 4: Nombre vacío

- **Dado** que el diálogo está abierto
- **Cuando** el nombre está vacío o solo tiene espacios
- **Entonces** "Guardar" está desactivado y no se puede renombrar, tampoco desde el teclado

### Escenario 5: Nombre sin cambios

- **Dado** que el diálogo de "Para correr" está abierto
- **Cuando** el campo contiene "Para correr", con o sin espacios en los extremos
- **Entonces** "Guardar" está desactivado y no se puede renombrar, tampoco desde el teclado

### Escenario 6: Nombre de otra playlist

- **Dado** que existen las playlists "Para correr" y "Viajes"
- **Cuando** el Oyente renombra "Viajes" como "Para correr"
- **Entonces** se guarda sin aviso de repetición, y la lista muestra las dos

### Escenario 7: Nombre demasiado largo

- **Dado** que el diálogo está abierto
- **Cuando** el Oyente escribe o pega texto hasta superar los 100 caracteres
- **Entonces** el campo conserva solo los primeros 100, también si el texto se inserta al principio o en medio del nombre

### Escenario 8: Cancelar

- **Dado** que el diálogo está abierto, con o sin cambios
- **Cuando** el Oyente pulsa "Cancelar", vuelve atrás o toca fuera del diálogo
- **Entonces** el diálogo se cierra sin preguntar, la playlist conserva su nombre y, al abrirlo de nuevo, el campo muestra el nombre actual

### Escenario 9: No se puede guardar

- **Dado** que el Oyente escribió un nombre válido y distinto
- **Cuando** pulsa "Guardar" y falla el guardado
- **Entonces** la playlist conserva su nombre anterior, y el diálogo sigue abierto con lo escrito y el mensaje "No se pudo renombrar la playlist. Inténtalo de nuevo"

### Escenario 10: El nombre nuevo se conserva

- **Dado** que el Oyente renombró una playlist
- **Cuando** cierra y vuelve a abrir Sonus, o escanea la biblioteca
- **Entonces** la playlist sigue en la lista con el nombre nuevo

---

## Reglas de Negocio

- **RN-01 [Mismas reglas del nombre]:** El nombre nuevo cumple las reglas RN-01, RN-02 y RN-03 de US-032: sin espacios en los extremos, los saltos de línea pegados pasan a ser espacios, no puede quedar vacío, admite 100 caracteres y se puede repetir.
- **RN-02 [Qué es un cambio]:** Se compara el nombre actual con el que se guardaría. Cambiar mayúsculas, tildes o espacios intermedios cuenta como cambio; añadir espacios en los extremos, no.
- **RN-03 [Orden]:** La lista mantiene el orden de US-032 (RN-04). Entre nombres iguales para ese orden, va primero la creada antes, aunque se haya renombrado después.
- **RN-04 [Una por orden]:** Pulsar "Guardar" varias veces seguidas renombra una sola vez y muestra un solo aviso. Mientras se guarda, el diálogo no responde.
- **RN-05 [Solo cambia el nombre]:** Sigue siendo la misma playlist. Renombrarla no cambia las demás playlists, los archivos, las pistas, la cola ni lo que suena.

---

## Interfaz

Boceto: [033.preview.txt](./033.preview.txt).

**Fila de la pestaña "Playlists":** añade al final un botón "⋮", con la descripción accesible "Opciones de {nombre}". Abre un menú con una sola opción, "Renombrar". Tocar el resto de la fila sigue sin hacer nada. El nombre sigue en una línea y termina en "…" si no cabe, sin tapar el botón.

**Diálogo "Renombrar playlist":**

| Control | Detalle |
|---|---|
| "Nombre" | Texto de una línea, con el nombre actual seleccionado al abrirse. La tecla de confirmar del teclado equivale a "Guardar" |
| "Cancelar" | Cierra sin renombrar |
| "Guardar" | Activo solo con un nombre válido y distinto del actual |

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Éxito | "Playlist renombrada" | Aviso en la biblioteca |
| Fallo al guardar | "No se pudo renombrar la playlist. Inténtalo de nuevo" | Diálogo, hasta cambiar el nombre o volver a pulsar "Guardar" |

**Estados:**

- **Vacío y carga:** no cambian. Sin playlists no hay filas ni botones "⋮".
- **Búsqueda:** con texto escrito, la pestaña muestra pistas y no playlists (US-032, RN-08), así que no se puede renombrar hasta borrarlo.
- **Giro de la pantalla:** conserva el diálogo abierto, lo escrito y el mensaje de error. Si se estaba guardando, termina y se renombra una sola vez.

---

## Alcance y Continuidad

**Extiende:** la pestaña "Playlists" de US-032.

**Fuera de alcance:**

- Abrir una playlist y agregarle pistas (US-034), quitarlas (US-035), reordenarlas (US-036) y eliminar la playlist (US-037)
- Renombrar desde dentro de la playlist, que todavía no se puede abrir
- Deshacer el cambio, o renombrar varias a la vez

**Para US-037:** hoy una playlist no puede desaparecer con el diálogo abierto, porque no se pueden eliminar. El contrato ya prevé ese fallo (`ERR_ENTITY_NOT_FOUND`), sin un texto propio.

**Historias relacionadas:** US-032, ya implementada. US-034 a US-037, pendientes.

**Referencias:** EPIC-06, Release 1.2 | [RF-05] | [RNF-01], [RNF-07] | CT-02, CT-07, CT-08, CT-10 | SDD §1.3 (Ciclo de Gestión de Playlist), Invariante 3 | `TRG-PLST-02`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Tabla `playlist`, con `name` y `updatedAtMs` | Existe | Ninguno: no hace falta migración |
| Reglas del nombre y del orden (`PlaylistNameRules`) | Existen | Reutilizar |
| Errores `ValidationBlankName`, `StorageIo` y `EntityNotFound` | Existen | Reutilizar |
| `PlaylistCommand`, `PlaylistRepository` y `PlaylistDao` | Solo crean y listan | Extender |
| Fila de la playlist (`PlaylistList`) | Solo muestra el nombre | Añadir el botón y su menú |
| Desplazamiento hasta una playlist (`PlaylistList`) | Existe para la recién creada | Extender a la renombrada. Esta ya está en la lista antes de guardar: hay que esperar a su nombre nuevo para no ir a la posición antigua |
| Menú "⋮" (`TrackOptionsMenu`) | Existe, propio de las pistas | Tomar como modelo |
| Diálogo del nombre (`CreatePlaylistDialog`, `CreatePlaylistViewModel`) | Existe, solo para crear | Tomar como modelo o compartir |
| Avisos de la biblioteca (`LibraryUiEvent`) | Existen | Extender |

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLST-02` | El nombre solo debe no quedar vacío | Además, 100 caracteres como máximo y sin saltos de línea (RN-01) |
| `interfaces_contract.md`, `TRG-PLST-02` | No dice qué pasa si el nombre es el mismo | No se puede confirmar (Escenario 5) |
| `interfaces_contract.md`, `TRG-PLST-02` | Los únicos fallos son el nombre vacío y la playlist inexistente | También puede fallar el guardado (Escenario 9), con `ERR_STORAGE_IO` |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar, salvo en la reproducción y al crear una playlist | Al renombrar, Sonus también informa al primer fallo y el Oyente decide si reintenta (Escenario 9) |
