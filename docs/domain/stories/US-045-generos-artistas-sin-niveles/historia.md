# Historia de Usuario

**Como** El Oyente,
**Quiero** ver todas las canciones de un género o de un artista en una sola lista al abrirlo,
**Para** escucharlas de manera seguida, sin entrar álbum por álbum.

## Descripción

Hoy, al abrir un género aparecen sus artistas, después los álbumes de cada uno y, por último, las pistas. Al abrir un artista aparecen sus álbumes. Desde esas pestañas solo se puede reproducir al llegar a un álbum, así que no hay forma de escuchar seguido todo el rock o todo lo de un artista.

Con esta historia:

- Abrir un género muestra todas sus pistas, de cualquier artista y álbum, en una sola lista.
- Abrir un artista muestra todas sus pistas, de cualquier álbum y género, en una sola lista.
- Tocar una pista la reproduce y sigue con las demás de la lista. También se puede reproducir la lista en aleatorio.

"Álbumes" ya funciona así y no cambia: abrir un álbum muestra sus pistas y tocar una reproduce el álbum.

---

## Criterios de Aceptación

### Escenario 1: Abrir un género

- **Dado** que un género tiene pistas de varios artistas y álbumes
- **Cuando** el Oyente lo toca en "Géneros"
- **Entonces** ve directamente todas sus pistas en una sola lista, sin artistas ni álbumes intermedios, en el orden elegido en "Ordenar"

### Escenario 2: Abrir un artista

- **Dado** que un artista tiene pistas en varios álbumes, y alguna sin álbum
- **Cuando** el Oyente lo toca en "Artistas"
- **Entonces** ve directamente todas sus pistas en una sola lista, sin álbumes intermedios, en el orden elegido en "Ordenar"

### Escenario 3: Volver

- **Dado** que el Oyente está en la lista de un género o de un artista, sin una búsqueda escrita
- **Cuando** pulsa "Volver" o el botón atrás del teléfono
- **Entonces** vuelve en un solo paso a la lista de géneros o de artistas

### Escenario 4: Reproducir

- **Dado** que el Oyente está en un género o un artista, con el aleatorio desactivado
- **Cuando** toca una pista disponible
- **Entonces** esa pista suena en menos de 1 segundo, se abre la pantalla de reproducción completa y la cola contiene todas las pistas del género o del artista, en el mismo orden que la lista

### Escenario 5: Dejar que continúe

- **Dado** que suena una pista reproducida desde un género o un artista, con el aleatorio y la repetición desactivados
- **Cuando** termina
- **Entonces** suena la siguiente reproducible de la lista, aunque sea de otro artista o álbum y, después de la última, la cola queda terminada

### Escenario 6: Reproducir en aleatorio

- **Dado** que el Oyente está en un género o un artista con alguna pista disponible
- **Cuando** pulsa "Reproducir en aleatorio"
- **Entonces** suena una de sus pistas disponibles al azar, las demás quedan después en un orden al azar, el aleatorio queda activo y se abre la pantalla de reproducción completa

### Escenario 7: Tocar una pista con el aleatorio activo

- **Dado** que el aleatorio está activo
- **Cuando** el Oyente toca una pista de un género o de un artista
- **Entonces** suena esa pista, las demás de la lista quedan después en un orden al azar y el aleatorio sigue activo

### Escenario 8: Cambiar el orden

- **Dado** que el Oyente está en un género o un artista
- **Cuando** elige otra opción en "Ordenar"
- **Entonces** la lista se reordena, y la próxima pista que toque crea la cola en ese orden

### Escenario 9: Reproducir un resultado de búsqueda

- **Dado** que el Oyente busca dentro de un género o de un artista y ve solo algunas de sus pistas
- **Cuando** toca una de ellas
- **Entonces** suena esa pista, y la cola contiene todas las del género o del artista, no solo los resultados

### Escenario 10: Sin pistas disponibles

- **Dado** que ninguna pista del género o del artista se puede reproducir
- **Cuando** el Oyente pulsa "Reproducir en aleatorio"
- **Entonces** ve "No hay pistas reproducibles en este contexto.", y la sesión, la cola y sus modos no cambian

### Escenario 11: La lista cambia mientras se ve

- **Dado** que el Oyente está en un género
- **Cuando** cambia el género de una de sus pistas en "Editar información" y guarda
- **Entonces** vuelve a la lista del género, donde esa pista ya no está. Ocurre lo mismo en un artista al cambiar el artista

---

## Reglas de Negocio

- **RN-01 [Contenido]:** La lista de un género tiene todas las pistas con ese género, y la de un artista, todas las pistas con ese artista. En los dos casos, de música y podcasts, pero no las "Sin definir" (US-041, RN-02). El número de pistas que muestra su fila coincide con las de la lista.
- **RN-02 [Sin datos]:** "Sin género" y "Sin artista" se abren y se reproducen igual que los demás.
- **RN-03 [Orden]:** Rige "Ordenar", que empieza en "Título A→Z", y es el mismo para todas las listas de pistas. Los empates y las pistas sin el dato se ordenan como en "Todo" (US-012). Dentro de un álbum sigue rigiendo el número de pista y, dentro de una playlist, su propio orden.
- **RN-04 [Cola]:** Contiene toda la lista, incluidas las pistas no reproducibles, que se omiten al llegar a ellas. Queda fija al empezar: cambiar después el orden, la búsqueda o las etiquetas de una pista no cambia qué pistas tiene ni su orden.
- **RN-05 [Pista no reproducible]:** Se ve marcada como "No reproducible" y tocarla no hace nada.
- **RN-06 [Modos]:** Reproducir desde un género o un artista desactiva la repetición (US-041, RN-09). El aleatorio solo cambia con "Reproducir en aleatorio", que lo activa (US-019).
- **RN-07 [Podcasts]:** Al tocar un podcast, o cuando la cola llega a él, empieza en su punto de escucha (US-024).
- **RN-08 [Aleatorio y búsqueda]:** "Reproducir en aleatorio" usa todas las pistas del género o del artista, aunque una búsqueda muestre solo algunas o ninguna. El botón sigue visible durante la búsqueda, como en los álbumes.
- **RN-09 [Bibliotecas grandes]:** Con 5000 pistas en un género, la lista se muestra en menos de 500 ms y la pista tocada suena en menos de 1 segundo ([RNF-01], [RNF-02]).
- **RN-10 [Volver con una búsqueda]:** Volver no borra la búsqueda, como en los álbumes. Se ven las pistas de toda la pestaña que coinciden, y la lista de géneros o de artistas aparece al limpiarla.

---

## Interfaz

Boceto: [045.preview.txt](./045.preview.txt).

- **"Géneros" y "Artistas":** sus listas no cambian.
- **Dentro de un género o un artista, de arriba abajo:** la búsqueda, "Ordenar", "‹ Volver" con el nombre del género o del artista, "Reproducir en aleatorio" y las pistas.
- **Filas de las pistas:** las mismas que en "Todo", con la carátula, el título, el artista y el álbum, y el menú "⋮". El lector de pantalla anuncia como pulsables las disponibles.
- **Sin textos nuevos.**

| Estado | Texto o comportamiento |
|---|---|
| Carga | El indicador actual |
| La lista se queda sin pistas mientras se ve | "No hay pistas en esta vista." (actual) |
| Búsqueda sin resultados | "No se encontraron pistas." (actual) |
| Error al reproducir | "No hay pistas reproducibles en este contexto." (actual) |

---

## Alcance y Continuidad

**Extiende:** la navegación (US-010), la reproducción de un contexto (US-013), el aleatorio (US-019) y las listas reproducibles (US-041). Construye los Escenarios 2 y 3 de US-013, artista y género, que se habían aplazado.

**Release:** 1.2, como US-041.

**Fuera de alcance:**

- Ver los álbumes de un artista desde "Artistas", o los artistas de un género desde "Géneros". Los álbumes siguen en "Álbumes"
- Cambiar la pestaña "Álbumes"
- Unir álbumes con el mismo nombre y distinto artista: siguen separados, por la decisión del PO en US-041. Un álbum con pistas de varios artistas no suena completo de una vez
- Un orden que siga los números de pista dentro de cada álbum: "Álbum A→Z" ordena por álbum y después por título, como hoy
- Reproducir los resultados de buscar en la lista de "Géneros", "Artistas", "Álbumes" o "Playlists", sin abrir ninguno: siguen sin responder

**US-046, guardar el tipo en el archivo.** El PO partió el pedido original el 2026-12-28. Hoy el tipo (música o podcast) se pierde al reinstalar Sonus o cambiar de teléfono. Esa historia se escribe cuando el PO la pida, con estas decisiones:

- El tipo se guarda como metadato dentro del archivo y se lee al agregar la pista
- Se prefiere una etiqueta que ya usen otras aplicaciones; si ninguna sirve, una propia de Sonus. Falta investigarlo para MP3, M4A, FLAC y OGG
- No hay migración: el PO vuelve a guardar a mano las pistas ya clasificadas. En la fase beta, cada prueba parte de una instalación limpia
- Si el archivo no se puede escribir en ese momento, por ejemplo porque la pista está sonando, el tipo se guarda en Sonus y se escribe en el archivo cuando se pueda
- Cambia lo que hoy dicen [RF-02], [RF-04], el SDD, `domain_and_state_model.md` §5.2, `TRG-META-01` y US-031 (RN-02): que el tipo se guarda solo en Sonus y no toca el archivo

**Historias relacionadas:** US-010 a US-013, US-019, US-024, US-031, US-040 y US-041, ya implementadas.

**Referencias:** EPIC-08, Release 1.2 | [RF-07], [RF-08], [RF-12] | [RNF-01], [RNF-02] | CT-03, CT-07, CT-08 | Invariantes 2 y 4 | `[F-7]` | `TRG-NAV-01`, `TRG-PLAY-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, con US-044 implementada y sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Niveles de la biblioteca (`LibraryNode`) | `GenreArtists` y `ArtistAlbums` llevan a artistas y a álbumes | Que lleven a las pistas |
| Contenido de cada nivel (`LibraryViewModel.contentFor`) | Lista artistas y álbumes. Solo con una búsqueda lista las pistas del género o del artista | Listar siempre las pistas |
| Pistas de un género o de un artista (`BrowseQuery.genreId`, `artistId`, `isDefinedOnly`) | Existe, con su orden (`TRACK_ORDER`), y ya lo usa la búsqueda | Reutilizar |
| Origen de la cola (`PlaybackSource`, `QueueSourceDao`) | `Album`, `PlaylistRef` y `Library`. Faltan género y artista, aunque el contrato los nombra | Construir, con el mismo orden que la lista |
| Tocar una pista (`LibraryNode.trackSource`, `TrackRow`) | Funciona si el nivel tiene origen. En género y artista no lo tiene | Extender |
| "Reproducir en aleatorio" (`LibraryUiState.shuffleSource`) | Existe para álbumes y playlists | Extender |
| Repetición desactivada, aleatorio y podcasts al crear una cola | Existe para cualquier origen | Conservar |
| Álbum: lista y reproducción | Existe | Conservar |

**Avisos para el desarrollo:**

- `ListArtistsUseCase` y `ListAlbumsUseCase` admiten filtrar por género y por artista. Sin los niveles intermedios, esos filtros quedan sin uso en la pantalla.
- La lista y la cola deben coincidir también en los empates y en las pistas sin datos.
- Los textos `library_empty_artists` y `library_empty_albums` solo se muestran en los niveles intermedios, así que también quedan sin uso.
- En una instalación limpia, todas las pistas están "Sin definir": hay que darles un tipo para que aparezcan en "Géneros" y "Artistas".

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-01` | `Artist` y `Genre` no llevan orden ni dicen qué pasa con las pistas sin definir | Siguen el orden de la lista y excluyen `UNKNOWN` (RN-01, RN-03). Lo que dice de `Library` vale también para ellos: la cola tiene toda la lista, aunque se toque un resultado de búsqueda, y queda fija (RN-04) |
| `domain_and_state_model.md`, `[F-7]` | "Artista → álbumes" se resuelve por `Album.artistId` y "artista → pistas" por `Track.artistId` | La biblioteca solo ofrece "artista → pistas" |
| `architecture_blueprint.md`, `PlaybackSource` | Solo `Library` lleva orden | También género y artista |
| `requirements_specification.md`, [RF-12] | Se explora intersectando las dimensiones, sin decir qué muestra cada una | Abrir un género, un artista o un álbum muestra todas sus pistas, y se pueden reproducir seguidas |
| US-010, Escenarios 4 a 6 | Género → artistas → álbumes → pistas | El género y el artista llevan a las pistas, y a un álbum solo se llega desde "Álbumes". No se edita aquella historia |
| US-013, Escenarios 2 y 3 | La cola sigue el orden del catálogo | Sigue "Ordenar". No se edita aquella historia |
| US-019, Alcance | "Reproducir en aleatorio" es solo para álbumes | También para géneros y artistas. No se edita aquella historia |
| US-041, Alcance | Los resultados de buscar en "Géneros" y "Artistas" no responden | Dentro de un género o un artista, sí. No se edita aquella historia |
| US-040, Escenario del álbum | La carátula del álbum se ve también dentro de un artista | Dentro de un artista se ven pistas, con su carátula. No se edita aquella historia |
| `README.md` | Se reproduce desde las listas de pistas, los álbumes y las playlists | Añadir géneros y artistas, y actualizar el avance |
