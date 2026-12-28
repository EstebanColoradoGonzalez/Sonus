# Historia de Usuario

**Como** El Oyente,
**Quiero** abrir Sonus en una lista con todo mi audio, reproducir desde ella y tener aparte lo que aún no he clasificado,
**Para** empezar a escuchar enseguida y ordenar mi biblioteca con facilidad.

## Descripción

La prueba piloto en un teléfono real mostró cuatro problemas:

- Sonus se abre en "Géneros", que obliga a navegar antes de ver una pista.
- Tocar una pista en "Música" o "Podcasts" no la reproduce.
- Las pistas nuevas no tienen tipo, así que no salen en "Música" ni en "Podcasts", y se mezclan con las clasificadas en "Géneros", "Artistas" y "Álbumes".
- Un modo de repetición elegido hace días sigue activo al reproducir otra cosa.

Con esta historia:

- La primera pestaña es "Todo", y Sonus se abre en ella.
- "Sin definir" reúne las pistas sin tipo, que dejan de verse en "Géneros", "Artistas" y "Álbumes".
- Tocar una pista en "Todo", "Música", "Podcasts" o "Sin definir" la reproduce y sigue con las demás de la pestaña.
- La repetición vuelve a "desactivada" cada vez que se reproduce contenido desde la biblioteca.

En esta historia, **pista sin definir** es la que tiene el tipo "Sin definir", y **pestañas de pistas** son "Todo", "Música", "Podcasts" y "Sin definir".

---

## Criterios de Aceptación

### Escenario 1: Abrir Sonus

- **Dado** que la biblioteca tiene pistas
- **Cuando** el Oyente abre Sonus después de haberlo cerrado, o termina la primera configuración
- **Entonces** ve la pestaña "Todo", la primera de la fila, con todas las pistas de la biblioteca en una sola lista, sea cual sea su tipo

### Escenario 2: Pistas sin definir

- **Dado** que hay pistas sin definir
- **Cuando** el Oyente abre "Sin definir"
- **Entonces** ve todas esas pistas, y ninguna de música ni podcast

### Escenario 3: Las dimensiones solo muestran lo definido

- **Dado** que una pista sin definir tiene género, artista y álbum
- **Cuando** el Oyente recorre "Géneros", "Artistas" o "Álbumes", en cualquier nivel, o busca desde ellas
- **Entonces** la pista no aparece ni se cuenta, y un género, artista o álbum que solo tenga pistas sin definir tampoco aparece

### Escenario 4: Definir una pista

- **Dado** que el Oyente está en "Sin definir"
- **Cuando** cambia el tipo de una pista a "Música" o "Podcast" en "Editar información" y guarda
- **Entonces** vuelve a "Sin definir", donde la pista ya no está, y la encuentra en la pestaña de su tipo, en "Géneros", en "Artistas" y en "Álbumes"

### Escenario 5: Reproducir desde una pestaña de pistas

- **Dado** que el Oyente está en una pestaña de pistas, con el aleatorio desactivado
- **Cuando** toca una pista disponible
- **Entonces** esa pista suena en menos de 1 segundo, se abre la pantalla de reproducción completa y la cola contiene todas las pistas de la pestaña, en el orden elegido en "Ordenar"

### Escenario 6: Dejar que continúe

- **Dado** que suena una pista reproducida desde una pestaña de pistas, con el aleatorio y la repetición desactivados
- **Cuando** termina
- **Entonces** suena la siguiente reproducible de la pestaña y, después de la última, la cola queda terminada sin volver a empezar

### Escenario 7: Reproducir un resultado de búsqueda

- **Dado** que el Oyente busca en una pestaña de pistas y ve solo algunas
- **Cuando** toca una de ellas
- **Entonces** suena esa pista, y la cola contiene todas las de la pestaña, no solo los resultados

### Escenario 8: Aleatorio activo

- **Dado** que el aleatorio está activo
- **Cuando** el Oyente toca una pista en una pestaña de pistas
- **Entonces** suena esa pista, las demás de la pestaña quedan después en un orden al azar y el aleatorio sigue activo

### Escenario 9: Reproducir contenido nuevo desactiva la repetición

- **Dado** que la repetición está en "toda la cola" o en "una pista"
- **Cuando** el Oyente reproduce desde una pestaña de pistas, un álbum o una playlist, tocando una pista o con "Reproducir en aleatorio"
- **Entonces** la repetición queda desactivada, y así se ve en la pantalla de reproducción completa y en la notificación

### Escenario 10: Repetir sigue siendo una opción

- **Dado** que suena contenido nuevo y la repetición está desactivada
- **Cuando** el Oyente elige "toda la cola" y termina la última pista
- **Entonces** la cola vuelve a empezar, y el modo se mantiene hasta que el Oyente lo cambie o vuelva a reproducir desde la biblioteca (RN-09)

### Escenario 11: Continuar la misma sesión conserva la repetición

- **Dado** que el Oyente eligió un modo de repetición
- **Cuando** pausa y reanuda, detiene y vuelve a reproducir, cambia de pista, modifica la cola, o cierra y abre Sonus
- **Entonces** el modo sigue siendo el elegido

### Escenario 12: Contenido que no se puede reproducir

- **Dado** que hay una sesión con la repetición activa
- **Cuando** el Oyente intenta reproducir un álbum o una playlist sin ninguna pista disponible
- **Entonces** ve "No hay pistas reproducibles en este contexto.", y la sesión, la cola y la repetición no cambian

### Escenario 13: Nada definido todavía

- **Dado** que todas las pistas de la biblioteca están sin definir, por ejemplo tras el primer escaneo
- **Cuando** el Oyente abre "Géneros", "Artistas" o "Álbumes"
- **Entonces** ve un mensaje que explica que debe definir el tipo de sus pistas y dónde hacerlo

---

## Reglas de Negocio

- **RN-01 [Pestaña inicial]:** Es "Todo" siempre que Sonus se abre de nuevo. No se recuerda la última pestaña. Al volver de otra pantalla de Sonus, o de otra aplicación sin que Sonus se haya cerrado, se conserva la pestaña en la que se estaba. Si Android cerró Sonus mientras tanto, cuenta como abrirlo de nuevo.
- **RN-02 [Contenido de cada pestaña]:**

  | Pestaña | Música | Podcast | Sin definir |
  |---|---|---|---|
  | Todo | Sí | Sí | Sí |
  | Música | Sí | No | No |
  | Podcasts | No | Sí | No |
  | Sin definir | No | No | Sí |
  | Géneros, Artistas y Álbumes, en todos sus niveles | Sí | Sí | No |
  | Playlists, también al buscar desde ellas | Sí | Sí | Sí |

- **RN-03 [El tipo no se deduce]:** Una pista nueva entra como "Sin definir" y solo el Oyente cambia su tipo (US-031, RN-11).
- **RN-04 [Coherencia en las dimensiones]:** Los conteos, la carátula del álbum, la búsqueda y la cola que se crea al reproducir un álbum, también en aleatorio, solo tienen en cuenta las pistas definidas.
- **RN-05 [Playlists]:** Una playlist muestra y reproduce todas sus pistas, también las que están sin definir: las eligió el Oyente.
- **RN-06 [Cola de la pestaña]:** Contiene todas las pistas de la pestaña, incluidas las no reproducibles, que se omiten al llegar a ellas. Queda fija al tocar la pista: cambiar después el orden de la lista, el tipo de una pista o la búsqueda no la modifica.
- **RN-07 [Pista no reproducible]:** Tocarla no hace nada, como dentro de un álbum.
- **RN-08 [Podcasts]:** Al tocar un podcast, o cuando la cola llega a él, empieza en su punto de escucha (US-024). Una pista sin definir empieza siempre desde el inicio.
- **RN-09 [Contenido nuevo]:** Es toda orden de reproducir dada desde la biblioteca, aunque sea otra pista de la misma lista. No lo son las del Escenario 11 ni añadir pistas a la cola.
- **RN-10 [Repetición guardada]:** El modo "desactivada" se guarda junto con la cola nueva. Si Sonus se cierra justo después, no reaparece el anterior.
- **RN-11 [El aleatorio no cambia]:** Reproducir contenido nuevo no altera el modo aleatorio, salvo "Reproducir en aleatorio", que lo activa (US-019).
- **RN-12 [Bibliotecas grandes]:** Con 5000 pistas, "Todo" se muestra en menos de 500 ms y la pista tocada suena en menos de 1 segundo. "Cola" se abre en menos de 500 ms, y al volver a abrir Sonus la sesión se recupera en menos de 2 segundos ([RNF-01], [RNF-02], [RNF-05]).

---

## Interfaz

Boceto: [041.preview.txt](./041.preview.txt).

- **Pestañas, en este orden:** "Todo", "Música", "Podcasts", "Sin definir", "Géneros", "Artistas", "Álbumes", "Playlists". La fila se desplaza en horizontal, como hoy.
- **Filas de las pestañas de pistas:** no cambian de aspecto. Ahora responden al toque, y el lector de pantalla las anuncia como pulsables si la pista está disponible. El menú "⋮" sigue igual.
- **Buscar y "Ordenar":** funcionan en "Todo" y "Sin definir" como en "Música".
- **Botón "Repetición":** no cambia. Sigue en la pantalla de reproducción completa y en la notificación.
- **Carga:** la actual.
- **Error al reproducir:** el aviso actual, "No hay pistas reproducibles en este contexto."

| Estado vacío | Texto |
|---|---|
| Biblioteca vacía, en todas las pestañas menos "Playlists" | "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar." (actual) |
| "Sin definir", con pistas en la biblioteca | "No tienes pistas sin definir." |
| "Géneros", "Artistas" y "Álbumes", sin ninguna pista definida | "Aún no has definido ninguna pista. En «Sin definir», abre el menú «⋮» de una pista, elige «Editar información» y cambia su tipo." |
| "Música" y "Podcasts" | "No hay pistas en esta vista." (actual) |
| Género, artista o álbum abierto que se queda sin pistas definidas | El actual de ese nivel, por ejemplo "No hay pistas en esta vista." |
| Búsqueda sin resultados | "No se encontraron pistas." (actual) |

---

## Alcance y Continuidad

**Extiende:** la navegación (US-010), la búsqueda (US-011), el orden (US-012), la reproducción de un contexto (US-013), la repetición (US-018) y el tipo de cada pista (US-031).

**Release:** 1.2, porque necesita la edición del tipo (US-031).

**Fuera de alcance:**

- Definir el tipo de varias pistas a la vez. Se hace una por una
- Definir el tipo de una pista no reproducible: su menú no ofrece "Editar información" (US-031, RN-01), así que se queda en "Sin definir"
- Reproducir tocando un resultado de búsqueda en "Géneros", "Artistas", "Álbumes" o "Playlists", fuera de un álbum o una playlist: sigue sin responder
- Botón "Reproducir en aleatorio" en las pestañas de pistas
- Elegir otra pestaña inicial o recordar la última

**Decisión del PO sobre los álbumes:** en la prueba, "Cyberpunk 2077" salía dos veces porque sus pistas son de artistas distintos. No es un error y la agrupación no cambia: un álbum se distingue por su nombre y su artista.

**Resto de la prueba piloto:**

| Historia | Contenido |
|---|---|
| US-042 | Ver los números de pista que ya usa el álbum. El PO descartó añadir etiquetas nuevas |
| US-043 | Cambiar o quitar la carátula de una pista o de un álbum |
| US-044 | Que las canciones nuevas aparezcan solas, sin escanear a mano |

**Historias relacionadas:** US-010 a US-013, US-018, US-019, US-024, US-026, US-030, US-031, US-034 y US-040, ya implementadas.

**Referencias:** EPIC-08, Release 1.2 | [RF-07], [RF-08], [RF-12], [RF-14] | [RNF-01], [RNF-02], [RNF-05], [RNF-07] | CT-02, CT-03, CT-07 | Invariantes 3 y 4 | `TRG-NAV-01`, `TRG-PLAY-01`, `TRG-PLAY-07`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, con US-040 implementada y sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Pestañas (`BrowseDimension`) | Seis. El inicio, "Géneros", está fijo en `LibraryViewModel` y en `LibraryUiState` | Añadir dos y cambiar el inicio |
| Lista de pistas por tipo (`BrowseQuery.contentType`) | Existe. Sin tipo devuelve todas; admite `UNKNOWN` | Reutilizar para "Todo" y "Sin definir" |
| Excluir las pistas sin definir (`CatalogBrowseDao`) | No existe: `genres`, `artists`, `albums` y las listas de pistas solo filtran por un tipo concreto | Construir, también en los conteos y la carátula del álbum |
| Reproducir al tocar (`TrackRow`, `LibraryNode.playbackSource`) | Solo en álbumes y playlists | Extender a las pestañas de pistas |
| Origen de la cola (`PlaybackSource`, `QueueSourceDao`) | Solo `Album` y `PlaylistRef`. El de álbum incluye las pistas sin definir | Añadir el de las pestañas, con su orden, y ajustar el de álbum |
| Modo de repetición | Nace desactivado. `replaceActiveQueue` no lo cambia, y el motor mantiene el suyo al cargar otra cola (`TrackSkipCoordinator.onSessionLoaded`) | Desactivarlo en los dos lugares |
| Cambiar el tipo ("Editar información") | Existe (US-031) | Reutilizar |

**Avisos para el desarrollo:**

- `shuffleSource` sale de `playbackSource`: al dar origen a las pestañas aparecería el botón "Reproducir en aleatorio", que está fuera de alcance.
- La cola debe quedar en el mismo orden que la lista, incluidos los empates y las pistas a las que les falta el dato (US-012).
- La cola pasa de decenas a miles de pistas. Hay que medir su guardado, su carga y la pantalla "Cola" (RN-12).
- La captura de la prueba muestra "Repetición" en "toda la cola". Coincide con el modo guardado; no se encontró nada que lo active solo.

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLAY-07` | La repetición se conserva al cambiar de contenido | Se desactiva al reproducir contenido nuevo (RN-09). Se conserva al detener y al cerrar |
| `interfaces_contract.md`, `TRG-PLAY-01` | Los orígenes son álbum, artista, género, playlist y selección. No habla de la repetición | Añadir las pestañas de pistas con su orden, el álbum sin las pistas sin definir y la repetición desactivada |
| `interfaces_contract.md`, `TRG-NAV-01` | Las dimensiones incluyen todos los tipos | Género, artista y álbum excluyen `UNKNOWN` (RN-02) |
| `domain_and_state_model.md`, §4 (`ContentType`, `RepeatMode`) y §5.1 | No mencionan que `UNKNOWN` afecte a la navegación ni que construir una cola cambie `repeatMode` | Añadir los dos |
| `architecture_blueprint.md`, `PlaybackSource` y `TrackRepeatCoordinator` | No hay origen para las pestañas, y el coordinador es el único que cambia la repetición | Añadir el origen y precisar que reproducir contenido nuevo también la desactiva |
| `requirements_specification.md`, [RF-08] y [RF-12] | No mencionan el modo inicial de cada contenido ni las pistas sin definir | Añadirlo |
| `system_definition_document.md` §1.2, organización por metadatos | El sistema genera la taxonomía de los archivos con etiquetas completas | Precisar que una pista entra en ella cuando el Oyente define su tipo |
| `system_definition_document.md` §4.2, Perturbación 2 | Un archivo sin etiquetas aparece en "Sin género" o "Sin artista" | Solo si su tipo está definido. Si no, está en "Todo" y en "Sin definir" |
| US-018, Escenario 12 y RN-10 | El modo se conserva al reproducir otro contenido | Ya no al reproducir otro contenido; al detener y al cerrar sí. No se edita aquella historia |
| US-010, Escenarios 4 a 6 y 8 | Muestran todas las pistas de cada dimensión, también en "Sin género", "Sin artista" y "Sin álbum" | Solo las definidas. No se edita aquella historia |
| US-040, RN-02 | La carátula del álbum es la de su primera pista visible | Las pistas sin definir no cuentan. No se edita aquella historia |
| US-034, Alcance | Las demás listas de pistas no reproducen | Las pestañas de pistas sí. No se edita aquella historia |
| `README.md` | Solo se puede reproducir desde la vista de álbum. Falta validar en un dispositivo | Actualizar las dos cosas y el avance |
