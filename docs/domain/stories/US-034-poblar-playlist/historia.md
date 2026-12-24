# Historia de Usuario

**Como** El Oyente,
**Quiero** añadir pistas a mis playlists, verlas y reproducirlas,
**Para** escuchar mi audio en las selecciones que yo armo, sin depender de sus etiquetas.

## Descripción

US-032 y US-033 permiten crear y renombrar playlists, pero no llenarlas ni abrirlas. Con esta historia, el menú "⋮" de cada pista permite añadirla a una playlist. Al tocar una playlist se ven sus pistas, en el orden en que se añadieron, y se pueden reproducir como las de un álbum.

---

## Criterios de Aceptación

### Escenario 1: Añadir una pista a una playlist

- **Dado** que existe la playlist "Para correr"
- **Cuando** el Oyente abre "⋮" en una pista, elige "Añadir a playlist" y toca "Para correr"
- **Entonces** el diálogo se cierra, aparece el aviso "Añadida a «Para correr»", la pista queda al final de la playlist y el Oyente sigue en la misma lista

### Escenario 2: La pista ya está en la playlist

- **Dado** que la pista ya está en "Para correr"
- **Cuando** el Oyente la añade otra vez a "Para correr"
- **Entonces** el diálogo se cierra, aparece el aviso "Ya está en «Para correr»", y la pista sigue una sola vez y en el mismo lugar

### Escenario 3: Crear una playlist al añadir

- **Dado** que el diálogo "Añadir a playlist" está abierto
- **Cuando** el Oyente pulsa "Nueva playlist", escribe "Viajes" y pulsa "Crear"
- **Entonces** se crea "Viajes" con la pista dentro, se cierran los diálogos y aparece solo el aviso "Añadida a «Viajes»"

### Escenario 4: Todavía no hay playlists

- **Dado** que no hay ninguna playlist
- **Cuando** el Oyente elige "Añadir a playlist"
- **Entonces** el diálogo muestra "No hay playlists en tu biblioteca." y el botón "Nueva playlist"

### Escenario 5: Cancelar

- **Dado** que uno de los diálogos está abierto
- **Cuando** el Oyente pulsa "Cancelar", vuelve atrás o toca fuera
- **Entonces** no se añade ni se crea nada. Desde "Añadir a playlist" vuelve a la lista de pistas; desde "Nueva playlist" vuelve a "Añadir a playlist"

### Escenario 6: No se puede guardar

- **Dado** que uno de los diálogos está abierto
- **Cuando** falla el guardado
- **Entonces** no cambia ninguna playlist ni se crea ninguna, y el diálogo sigue abierto con su mensaje de error:

| Acción | Mensaje |
|---|---|
| Tocar una playlist | "No se pudo añadir la pista. Inténtalo de nuevo" |
| Crear una playlist con la pista | "No se pudo crear la playlist. Inténtalo de nuevo" |

### Escenario 7: La pista ya no está en la biblioteca

- **Dado** que el diálogo está abierto y la pista sale de la biblioteca, o Sonus no encuentra su archivo al reproducirla
- **Cuando** el Oyente toca una playlist, o crea una
- **Entonces** los diálogos se cierran, aparece el aviso "Esta pista ya no está en tu biblioteca", y no se añade ni se crea nada

### Escenario 8: Abrir una playlist

- **Dado** que "Para correr" tiene pistas
- **Cuando** el Oyente la toca en la pestaña "Playlists"
- **Entonces** ve sus pistas en el orden de la playlist, el nombre "Para correr" y el botón "Reproducir en aleatorio"; "‹ Volver" y el botón atrás lo devuelven a la lista de playlists

### Escenario 9: Playlist vacía

- **Dado** que una playlist no tiene pistas
- **Cuando** el Oyente la abre
- **Entonces** ve "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista." y no aparece "Reproducir en aleatorio"

### Escenario 10: Reproducir desde una pista

- **Dado** que el Oyente está dentro de una playlist
- **Cuando** toca una pista reproducible
- **Entonces** la cola se reemplaza por todas las pistas de la playlist, en su orden, suena la pista tocada y se abre la pantalla de reproducción completa. Con el aleatorio activo, las demás quedan después al azar (US-019)

### Escenario 11: Reproducir en aleatorio

- **Dado** que la playlist tiene alguna pista reproducible
- **Cuando** el Oyente pulsa "Reproducir en aleatorio"
- **Entonces** suena una pista reproducible al azar, las demás quedan después al azar y se abre la pantalla de reproducción completa, con el aleatorio activo

### Escenario 12: Ninguna pista reproducible

- **Dado** que todas las pistas de la playlist están marcadas "No reproducible"
- **Cuando** el Oyente pulsa "Reproducir en aleatorio"
- **Entonces** aparece el aviso "No hay pistas reproducibles en este contexto.", sigue en la playlist y no cambian la cola, lo que suena ni el modo aleatorio

### Escenario 13: Buscar dentro de la playlist

- **Dado** que el Oyente está dentro de una playlist
- **Cuando** escribe en el buscador
- **Entonces** ve solo las pistas de esa playlist que coinciden, en el orden de la playlist, o "No se encontraron pistas." si no hay ninguna, también si la playlist está vacía. Si vuelve atrás sin borrar el texto, este se conserva y la pestaña muestra las pistas de toda la biblioteca que coinciden (US-032, RN-08)

### Escenario 14: Una pista desaparece de la biblioteca

- **Dado** que una pista está en una o más playlists
- **Cuando** sale de la biblioteca, por un escaneo o al quitar su carpeta fuente
- **Entonces** sale de todas las playlists, las demás pistas conservan su orden, y una playlist que se queda sin pistas no se elimina

### Escenario 15: Quitar una carpeta con pistas en playlists

- **Dado** que hay pistas de una carpeta fuente en 2 playlists
- **Cuando** el Oyente pulsa "Quitar" en esa carpeta
- **Entonces** el diálogo de confirmación añade "También saldrán de 2 playlists.". Si no hay ninguna playlist afectada, el diálogo no cambia

### Escenario 16: El contenido se conserva

- **Dado** que el Oyente añadió pistas a una playlist
- **Cuando** cierra y abre Sonus, escanea la biblioteca, renombra la playlist o edita la información de una pista
- **Entonces** la playlist conserva las mismas pistas en el mismo orden

### Escenario 17: Actualizar Sonus

- **Dado** que el Oyente usaba una versión en la que las playlists no se podían llenar
- **Cuando** actualiza Sonus
- **Entonces** conserva sus playlists, con su nombre y sin pistas, y también sus carpetas, pistas, sesión y puntos de escucha

---

## Reglas de Negocio

- **RN-01 [Qué se puede añadir]:** Cualquier pista reproducible, de música, podcast o sin tipo. Las marcadas "No reproducible" no tienen botón "⋮" y no se pueden añadir. Si la pista queda así con el diálogo ya abierto, se añade y se aplica la RN-09.
- **RN-02 [Una por vez]:** Cada orden añade una pista a una playlist.
- **RN-03 [Lugar]:** La pista queda siempre al final de la playlist.
- **RN-04 [Sin repetir]:** Una pista está como máximo una vez en cada playlist, y puede estar en varias.
- **RN-05 [Una por orden]:** Tocar varias veces seguidas añade la pista, o crea la playlist, una sola vez y muestra un solo aviso. Mientras se guarda, el diálogo no responde.
- **RN-06 [Crear y añadir]:** Crear una playlist al añadir es una sola operación: o se crea con la pista dentro, o no se crea. El nombre cumple las reglas RN-01, RN-02 y RN-03 de US-032. Es la única excepción a su RN-06, según la cual una playlist nace vacía.
- **RN-07 [Orden de la vista]:** Dentro de la playlist rige su propio orden. "Ordenar" no lo cambia, como en un álbum.
- **RN-08 [Playlist completa]:** Tocar una pista y "Reproducir en aleatorio" usan todas las pistas de la playlist, aunque haya una búsqueda activa que muestre solo algunas o ninguna.
- **RN-09 [Pistas no reproducibles]:** Una pista que deja de ser reproducible sigue en la playlist, con la etiqueta "No reproducible". Tocarla no hace nada, y se omite al llegar a ella en la cola.
- **RN-10 [Cola independiente]:** La cola es una copia de la playlist en el momento de reproducirla. Añadir pistas después no cambia la cola ni lo que suena.
- **RN-11 [Cuántas pistas]:** Cada playlist muestra cuántas pistas tiene, incluidas las "No reproducible". No cuenta las que Sonus no encontró al intentar reproducirlas, que tampoco se ven en ninguna lista. Si solo tiene de esas, se ve como vacía (Escenario 9), y tampoco cuentan para el aviso al quitar una carpeta (Escenario 15).
- **RN-12 [Pista que vuelve]:** Una pista que salió de la biblioteca y vuelve es una pista nueva: no regresa a las playlists en las que estaba.

---

## Interfaz

Boceto: [034.preview.txt](./034.preview.txt).

**Menú "⋮" de la pista:** añade "Añadir a playlist", entre "Añadir al final de la cola" y "Editar información". Está en todas las listas de pistas de la biblioteca, también dentro de una playlist.

**Diálogo "Añadir a playlist":** el botón "Nueva playlist" está arriba y se ve siempre. Debajo va la lista de playlists, en el orden de US-032 (RN-04), con el nombre en una línea, terminado en "…" si no cabe, y cuántas pistas tiene. Abajo, "Cancelar". "Nueva playlist" abre el diálogo de US-032, sin cambios.

**Fila de la pestaña "Playlists":** ahora se puede tocar para abrir la playlist. Muestra el nombre, cuántas pistas tiene ("0 pistas", "1 pista", "12 pistas") y el botón "⋮" de US-033, que sigue igual.

**Vista de la playlist:** igual que la de un álbum, con "‹ Volver", el nombre, "Reproducir en aleatorio" encima de la lista y las pistas. "Nueva playlist" no aparece aquí.

**Diálogo de quitar una carpeta fuente:** la frase nueva va después de la que dice cuántas pistas se eliminarán.

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Añadida | "Añadida a «{nombre}»" | Aviso en la biblioteca |
| Ya estaba | "Ya está en «{nombre}»" | Aviso en la biblioteca |
| La pista ya no existe | "Esta pista ya no está en tu biblioteca" | Aviso en la biblioteca |
| Fallo al añadir | "No se pudo añadir la pista. Inténtalo de nuevo" | Diálogo "Añadir a playlist", hasta volver a tocar una playlist o pulsar "Nueva playlist" |
| Fallo al crear | "No se pudo crear la playlist. Inténtalo de nuevo" | Diálogo "Nueva playlist", como en US-032 |
| Sin playlists | "No hay playlists en tu biblioteca." | Pestaña y diálogo "Añadir a playlist" |
| Playlist vacía | "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista." | Vista de la playlist |
| Sin pistas reproducibles | "No hay pistas reproducibles en este contexto." | Aviso en la biblioteca |
| Playlists afectadas | "También saldrán de {n} playlists.", o "También saldrán de 1 playlist." | Diálogo de quitar una carpeta |

**Estados:**

- **Carga:** el indicador que ya usan las demás listas. La playlist se abre en menos de 500 ms.
- **Cambios con la playlist abierta:** si una pista sale de la biblioteca, desaparece de la vista sin salir de ella.
- **Giro de la pantalla:** conserva el diálogo abierto, el nombre escrito y el mensaje de error. Si se estaba guardando, termina y se aplica una sola vez.

---

## Alcance y Continuidad

**Extiende:** el menú "⋮" de US-020, la pestaña "Playlists" de US-032 y US-033, y el diálogo de quitar una carpeta de US-006.

**Completa lo aplazado en otras historias:**

- Ver las pistas de una playlist (US-010, Escenario 7) y buscar dentro de ella (US-011)
- Reproducir una playlist (US-013, Escenario 4), también en aleatorio (US-013, Escenario 5)
- Sacar de las playlists las pistas que desaparecen (US-006, Escenario 3; US-007 y US-008) e informarlo al quitar una carpeta (US-006, Escenario 1)

**Fuera de alcance:**

- Quitar pistas de una playlist (US-035), reordenarlas (US-036) y eliminar la playlist (US-037)
- Añadir varias pistas a la vez, o un álbum, artista o género completo
- Añadir desde la cola o el reproductor, o desde dentro de la playlist con un botón propio
- Encolar una playlist completa, y renombrarla desde dentro
- Reproducir desde las demás listas de pistas, que siguen como hoy

**Para otras historias:**

- **US-035:** las pistas "No reproducible" no tienen botón "⋮", y también habrá que poder quitarlas.
- **US-037:** hoy una playlist no puede desaparecer con el diálogo o su vista abiertos, porque no se pueden eliminar.

**Historias relacionadas:** US-006, US-007, US-008, US-010, US-011, US-013, US-019, US-020, US-032 y US-033, ya implementadas. US-035 a US-037, pendientes.

**Referencias:** EPIC-06, Release 1.2 | [RF-03], [RF-05], [RF-12] | [RNF-01], [RNF-07], [RNF-08] | CT-02, CT-04, CT-07, CT-08, CT-10 | SDD §1.2 (vía subjetiva), §1.3 (Ciclo de Gestión de Playlist), Invariantes 2 y 3 | `TRG-PLST-03`, `TRG-PLAY-01`, `TRG-NAV-01`, `TRG-NAV-02`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Tabla `playlist` | Existe. `SonusDatabase` está en la versión 5 | Ninguno |
| Tabla `playlist_track` | Solo en el modelo de dominio | Construir, con su migración |
| `PlaylistCommand`, `PlaylistRepository` y `PlaylistDao` | Crean, renombran y listan | Extender |
| `PlaylistView` | Solo `id` y nombre | Añadir cuántas pistas tiene |
| Menú de la pista (`TrackOptionsMenu`) | Encolar y editar | Extender |
| Fila de la playlist (`PlaylistList`) | No se puede abrir | Extender |
| Niveles de la biblioteca (`LibraryNode`) | Género, artista y álbum | Añadir la playlist |
| Consulta de pistas (`BrowseQuery`, `CatalogBrowseDao`) | Sin filtro por playlist | Extender |
| Reproducir un contexto (`PlaybackSource`, `QueueSourceResolverImpl`) | Solo `Album` | Añadir la playlist |
| Botón de aleatorio (`ShuffleAlbumButton`) | Existe, propio del álbum | Reutilizar |
| Diálogo del nombre (`PlaylistNameDialog`, `CreatePlaylistViewModel`) | Existe, solo crea playlists vacías | Reutilizar |
| Impacto de quitar una carpeta (`GetSourceFolderRemovalImpactUseCase`) | Solo cuenta pistas | Extender |

**Avisos para el desarrollo:**

- `canCreatePlaylist` e `isContentPending` (`LibraryUiState`) suponen que la pestaña "Playlists" solo muestra playlists. Dentro de una, el primero dejaría visible "Nueva playlist" y el segundo, el indicador de carga sin fin.
- `PlaylistList` busca la playlist recién guardada comparándola entera (`indexOfPlaylist`). Al añadir a `PlaylistView` cuántas pistas tiene, esa comparación cambia.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `domain_and_state_model.md` §3, `[F-8]` | Las posiciones de una playlist no tienen huecos. US-006 (Escenario 3) pide recompactarlas | Cuando una pista sale de la biblioteca puede quedar un hueco, como en la cola. No cambia el orden ni se ve (Escenario 14) |
| `interfaces_contract.md`, `TRG-PLST-03` | No limita qué pistas se añaden ni dice qué ve el Oyente si ya están | Solo pistas reproducibles (RN-01), y aviso si ya está (Escenario 2) |
| `interfaces_contract.md`, `TRG-PLST-03` | El único fallo es que la playlist o la pista no exista | También puede fallar el guardado (Escenario 6), con `ERR_STORAGE_IO` |
| `interfaces_contract.md`, `TRG-PLST-01` | La playlist se crea siempre vacía | Se puede crear con una pista, en una sola operación (RN-06) |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar, con excepciones | Al añadir una pista, Sonus también informa al primer fallo (Escenario 6) |
| `interfaces_contract.md`, `TRG-NAV-01` | `sort` ordena la vista, sin excepción para las playlists | Dentro de una playlist rige su orden (RN-07) |
| `interfaces_contract.md`, `TRG-NAV-02` | `PlaylistView` tiene `id` y nombre | Añade cuántas pistas tiene (RN-11) |
| `interfaces_contract.md`, `TRG-LIB-02` | No describe el aviso de impacto en las playlists | El diálogo dice de cuántas playlists saldrán (Escenario 15) |
| `architecture_blueprint.md` §3 (`C-01`) | Prevé un `PlaylistViewModel` propio | La vista de la playlist es un nivel más de la biblioteca, como el álbum |
