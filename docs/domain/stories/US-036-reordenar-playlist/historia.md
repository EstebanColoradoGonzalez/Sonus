# Historia de Usuario

**Como** El Oyente,
**Quiero** cambiar de lugar las pistas de mis playlists,
**Para** que suenen en el orden que yo elija.

## Descripción

Hoy las pistas de una playlist quedan en el orden en que se añadieron. Con esta historia, cada pista tiene un control "≡" dentro de la playlist. Al arrastrarlo, la pista se mueve por la lista; al soltarla, el orden nuevo se guarda.

Reordenar una playlist no cambia la cola ni lo que suena.

---

## Criterios de Aceptación

En los ejemplos, "Para correr" tiene las pistas A, B, C y D, en ese orden, y no hay ninguna búsqueda activa.

### Escenario 1: Mover una pista

- **Dado** que el Oyente está dentro de "Para correr"
- **Cuando** arrastra una pista desde "≡" y la suelta en otro lugar
- **Entonces** la pista queda donde la soltó, las demás conservan su orden y el cambio se ve en menos de 500 ms, sin aviso:

| Se mueve | Playlist resultante |
|---|---|
| D, al principio | D, A, B, C |
| A, al final | B, C, D, A |
| B, justo después de C | A, C, B, D |

### Escenario 2: Mover una pista "No reproducible"

- **Dado** que B está marcada "No reproducible"
- **Cuando** el Oyente la mueve al final
- **Entonces** la playlist queda A, C, D, B, y B conserva su etiqueta

### Escenario 3: Mover en una playlist larga

- **Dado** que la playlist no cabe en la pantalla
- **Cuando** el Oyente mantiene la pista que arrastra en el borde superior o inferior de la lista
- **Entonces** la lista se desplaza en esa dirección hasta su extremo, y la pista se puede soltar en cualquier lugar; al soltarla, la lista no se desplaza

### Escenario 4: Soltar sin cambiar de lugar

- **Dado** que el Oyente está arrastrando una pista
- **Cuando** la suelta en su lugar de partida
- **Entonces** no cambia ni se guarda nada

### Escenario 5: Cuándo no aparece "≡"

- **Dado** que se cumple una de estas condiciones: hay una búsqueda activa dentro de la playlist, en la playlist solo se ve una pista, o el Oyente está en otra lista de pistas, como "Música", "Podcasts" o un álbum
- **Cuando** mira las pistas
- **Entonces** no aparece "≡" ni el lector de pantalla ofrece "Subir" o "Bajar". Al borrar el texto de la búsqueda, "≡" vuelve a aparecer

### Escenario 6: La playlist suena mientras se reordena

- **Dado** que el Oyente reproduce "Para correr" y suena B
- **Cuando** mueve B al final
- **Entonces** B sigue sonando, y no cambian la cola, la posición ni los modos de aleatorio y repetición. Al volver a reproducir la playlist con el aleatorio desactivado, la cola es A, C, D, B

### Escenario 7: No se puede guardar

- **Dado** que el Oyente soltó una pista en otro lugar
- **Cuando** falla el guardado
- **Entonces** la lista vuelve al orden anterior y aparece el aviso "No se pudo cambiar el orden. Inténtalo de nuevo"

### Escenario 8: La playlist cambia durante el arrastre

- **Dado** que el Oyente está arrastrando una pista, o acaba de soltarla y aún se guarda
- **Cuando** ocurre un cambio que no viene del arrastre
- **Entonces** el resultado depende del cambio:

| Cambio | Resultado |
|---|---|
| Una pista entra o sale de la lista, por ejemplo por un escaneo | El movimiento se cancela sin aviso y se ve la playlist vigente |
| La playlist queda sin pistas | El movimiento se cancela y aparece "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista." |
| Cambia la información de una pista, o si es reproducible | El movimiento sigue y la fila muestra los datos nuevos |
| Cambia lo que suena, o el Oyente cambia "Ordenar" | El movimiento sigue |
| El Oyente escribe en el buscador | Si aún no soltó la pista, el movimiento se cancela sin aviso. Si ya la soltó, se guarda |

### Escenario 9: El arrastre se interrumpe

- **Dado** que el Oyente está arrastrando una pista
- **Cuando** sale de la playlist, gira el dispositivo o la aplicación pasa a segundo plano antes de soltarla
- **Entonces** la playlist no cambia, y la pista está en su lugar de partida al volver a verla

### Escenario 10: Mover con el lector de pantalla

- **Dado** que el lector de pantalla está activo
- **Cuando** el Oyente elige la acción "Subir" o "Bajar" de una pista
- **Entonces** la pista cambia de lugar con la vecina, el orden se guarda como al arrastrarla y se anuncia "Movida al lugar N de M"

### Escenario 11: El orden se conserva

- **Dado** que el Oyente dejó la playlist en el orden D, A, B, C
- **Cuando** cierra y abre Sonus, escanea la biblioteca, renombra la playlist o cambia "Ordenar"
- **Entonces** la playlist sigue en el orden D, A, B, C

### Escenario 12: Añadir y quitar después de mover

- **Dado** que la playlist quedó D, A, B, C
- **Cuando** el Oyente quita A y después la añade otra vez
- **Entonces** la playlist queda D, B, C, A

---

## Reglas de Negocio

- **RN-01 [Solo el orden de la playlist]:** Mover una pista cambia solo el orden de la playlist abierta. No cambia sus pistas, las demás playlists, la biblioteca, los archivos, la cola, lo que suena ni los puntos de escucha.
- **RN-02 [Cualquier pista, cualquier lugar]:** Toda pista que se vea en la playlist se puede mover a cualquier lugar, también las "No reproducible".
- **RN-03 [Orden de las demás]:** Las demás pistas conservan su orden relativo.
- **RN-04 [Una por vez]:** Cada arrastre mueve una pista y es un solo cambio. Se aplica al soltar.
- **RN-05 [Un movimiento a la vez]:** Mientras se arrastra una pista o se guarda su lugar, no se puede empezar otro movimiento, y los demás controles de las filas no responden. "Subir" y "Bajar" tampoco: se ignoran, sin quedar en espera.
- **RN-06 [Solo con la lista completa]:** No se puede reordenar con una búsqueda activa, porque solo se ve una parte de la playlist.
- **RN-07 [Pistas no encontradas]:** Las pistas que Sonus no encontró al reproducirlas no se ven en la playlist (US-034, RN-11), pero no impiden reordenarla y conservan su lugar entre las demás (RN-03). Si otra se suelta justo en ese lugar, queda después de ellas. Si un escaneo las encuentra de nuevo, se ven en ese lugar.
- **RN-08 [Sin deshacer]:** No hay opción de deshacer. Para volver al orden anterior, se mueve la pista otra vez.
- **RN-09 [Sin datos de comportamiento]:** Solo se guarda el orden vigente y la fecha de modificación de la playlist, que cambia únicamente si cambió el orden. No se registran movimientos ni órdenes anteriores ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [036.preview.txt](./036.preview.txt).

**Fila de la pista, dentro de una playlist:** se añade "≡" a la izquierda del título. Lo demás no cambia: tocar la fila la reproduce y "⋮" abre su menú.

**Arrastre:** empieza al deslizar el dedo desde "≡", sin pulsación larga. Deslizar desde el resto de la fila desplaza la lista, como hoy.

**Durante el arrastre:** la fila sigue al dedo, elevada sobre las demás, que se apartan para mostrar dónde quedará. Si se suelta más allá del principio o del final de la lista, queda en ese extremo.

**Lector de pantalla:** cada fila ofrece "Subir" y "Bajar". La primera no ofrece "Subir" ni la última "Bajar". "≡" no se anuncia por separado. En "Movida al lugar N de M", N es el lugar nuevo y M, cuántas pistas se ven en la playlist. Solo se anuncia si el orden se guardó.

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Fallo | "No se pudo cambiar el orden. Inténtalo de nuevo" | Aviso en la biblioteca |
| Movida con el lector de pantalla | "Movida al lugar N de M" | Solo se anuncia |

**Estados:**

- **Carga y vacío:** como en US-034.
- **Guardando:** no hay indicador. La pista se ve en su lugar nuevo desde que se suelta.
- **Éxito:** la pista en su nuevo lugar, sin aviso.
- **Salir o girar después de soltar:** el cambio se aplica una sola vez. Si falla, el aviso aparece en la lista donde esté el Oyente o, si salió de la biblioteca, al volver.

---

## Alcance y Continuidad

**Extiende:** la vista de la playlist de US-034 y US-035, con el mismo gesto de la pantalla "Cola" (US-022).

**Fuera de alcance:**

- Mover varias pistas a la vez
- Ordenar la playlist por título, artista u otro criterio
- Deshacer
- Reordenar la lista de playlists, que sigue por nombre (US-032, RN-04), o las pistas de un álbum
- Reordenar la cola a la vez que la playlist
- Eliminar la playlist (US-037)

**Historias relacionadas:** US-022, US-032, US-034 y US-035, ya implementadas. US-037, pendiente.

**Referencias:** EPIC-06, Release 1.2 | [RF-05] | [RNF-01], [RNF-07] | CT-02, CT-04, CT-07, CT-08, CT-10 | SDD §1.3 (Ciclo de Gestión de Playlist), Invariante 3 | `TRG-PLST-05`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Posición de cada pista (`PlaylistTrackCrossRef.position`) | Existe, única por playlist y con huecos admitidos | Reutilizar: no hace falta migración |
| Ver y reproducir la playlist en su orden (`CatalogBrowseDao.browsePlaylistTracks`, `QueueSourceDao.playlistTracks`) | Existe. La vista se actualiza sola | Reutilizar |
| Orden de reordenar | Solo en el contrato. No está en `PlaylistCommand`, `PlaylistRepository` ni `PlaylistDao` | Construir |
| Error `ReorderMismatch` | Existe (US-022) | Reutilizar |
| Arrastre, desplazamiento en los bordes y "Subir" / "Bajar" (`QueueDrag`, `QueueDragState`, `QueueDragGeometry`, `QueueListDrag`) | Existe en `:feature:player`, ligado a la cola | Llevarlo a un módulo común o duplicarlo: un `:feature` no puede usar otro |
| Fila de la pista (`TrackRow`) y lista (`ContentList`) | Existen, compartidas por todas las listas. Las filas ya tienen claves | Extender, solo dentro de una playlist |
| Avisos (`LibraryUiEvent`, `LibraryEventsEffect`) | Existen | Añadir el del fallo y el anuncio del lector de pantalla |

**Avisos para el desarrollo:**

- La posición es única por playlist, y SQLite lo comprueba en cada fila: reescribir las posiciones una a una puede chocar con las que aún no cambian. La cola ya lo resuelve en `QueueDao.reorderPlayback`.
- La vista no incluye las pistas no encontradas, pero siguen en la tabla (RN-07).
- Al cambiar el orden, una lista con claves sigue a su primera fila visible. En la cola lo evita `KeepScroll`.
- En `LibraryEventsEffect`, un evento sin mensaje abre el reproductor. El anuncio "Movida al lugar N de M" no se muestra como aviso, así que necesita su propio tratamiento.
- Al borrar la búsqueda, el texto cambia antes de que llegue la lista completa. "≡" no debe aparecer sobre la lista parcial (RN-06).

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLST-05` | La lista enviada es una permutación exacta del contenido de la playlist | Es una permutación de las pistas que se ven. Las no encontradas no van en ella y conservan su lugar (RN-07) |
| `interfaces_contract.md`, `TRG-PLST-05` | La orden solo lleva la playlist y la lista ordenada | También dice qué pista se movió, como en la cola: sin ese dato no se sabe dónde quedan las no encontradas (RN-07) |
| `interfaces_contract.md`, `TRG-PLST-05` | Preserva las posiciones sin huecos, aunque `[F-8]` los admite | Puede partir de una playlist con huecos. Al reordenar, las posiciones quedan sin ellos |
| `interfaces_contract.md`, `TRG-PLST-05` | El único fallo es `ReorderMismatch` | También puede fallar el guardado (Escenario 7), con `ERR_STORAGE_IO` |
| `interfaces_contract.md`, `TRG-PLST-05` | No menciona la fecha de modificación ni el efecto en la cola | La fecha cambia solo si cambió el orden (RN-09). La cola no cambia (RN-01) |
| `interfaces_contract.md` §3.2, `ERR_REORDER_MISMATCH` | Solo en la cola se descarta sin aviso | También en las playlists (Escenario 8) |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar, con excepciones | Al reordenar una playlist, Sonus también informa al primer fallo (Escenario 7) |
