# Historia de Usuario

**Como** El Oyente,
**Quiero** ver la carátula de mis pistas y álbumes,
**Para** reconocerlos de un vistazo, sin tener que leer cada título.

## Descripción

Sonus ya sabe qué archivos traen carátula, pero solo la muestra la notificación. En el resto de la aplicación se ve la inicial del título o del álbum, o nada. Con esta historia, la carátula aparece en las listas de álbumes y de pistas, en "Cola", en el mini-reproductor y en la pantalla de reproducción completa.

La imagen sale siempre del propio archivo de audio. Si no la trae, se ve la inicial.

En esta historia, **carátula** es la imagen incluida en el archivo, e **inicial** es el recuadro con la primera letra que ya usa Sonus, o "♪" si la pista no tiene título.

---

## Criterios de Aceptación

### Escenario 1: Lista de álbumes

- **Dado** que un álbum tiene al menos una pista con carátula
- **Cuando** el Oyente ve ese álbum en la biblioteca, en la pestaña "Álbumes" o dentro de un artista
- **Entonces** su fila muestra la carátula en lugar de la inicial

### Escenario 2: Listas de pistas

- **Dado** que una pista tiene carátula
- **Cuando** el Oyente la ve en cualquier lista de pistas de la biblioteca, también al buscar, dentro de un álbum o dentro de una playlist
- **Entonces** su fila muestra la carátula a la izquierda del título

### Escenario 3: Cola

- **Dado** que hay pistas con carátula en la cola
- **Cuando** el Oyente abre "Cola"
- **Entonces** cada fila muestra la carátula de su pista, que se mueve con ella al reordenar

### Escenario 4: Mini-reproductor y pantalla completa

- **Dado** que la pista actual tiene carátula
- **Cuando** el Oyente ve el mini-reproductor o la pantalla de reproducción completa
- **Entonces** los dos muestran la carátula de esa pista en lugar de la inicial

### Escenario 5: Cambia la pista

- **Dado** que se ve la carátula de la pista actual
- **Cuando** empieza otra pista, por cualquier causa
- **Entonces** la carátula anterior desaparece a la vez que cambia el título, y aparece la de la nueva, o su inicial si no tiene

### Escenario 6: Sin carátula

- **Dado** que una pista no tiene carátula, o que ninguna pista de un álbum la tiene
- **Cuando** el Oyente la ve en cualquiera de esos lugares
- **Entonces** se muestra la inicial, sin ningún aviso, aunque otras pistas del mismo álbum sí tengan carátula

### Escenario 7: La imagen no se puede leer

- **Dado** que Sonus sabe que una pista tiene carátula
- **Cuando** la imagen está dañada, el archivo ya no está o se retiró el permiso de la carpeta
- **Entonces** se muestra la inicial, sin aviso, y la lista y la reproducción siguen funcionando. Si la carátula ya estaba cargada, puede seguir viéndose hasta que haya que leerla otra vez

### Escenario 8: Desplazarse por una lista larga

- **Dado** que la biblioteca tiene miles de pistas con carátula
- **Cuando** el Oyente abre una lista y se desplaza rápido por ella
- **Entonces** los textos aparecen sin esperar a las imágenes, el desplazamiento no se detiene y ninguna fila llega a mostrar la carátula de otra

### Escenario 9: La carátula cambió en el archivo

- **Dado** que otra aplicación cambió, añadió o quitó la carátula de un archivo
- **Cuando** termina un escaneo que detecta el cambio
- **Entonces** Sonus muestra la carátula nueva, o la inicial si ya no tiene, en todos los lugares, también en la pista actual, sin tener que cerrarlo ni cambiar de pista

---

## Reglas de Negocio

- **RN-01 [Solo del archivo]:** La carátula sale únicamente de la imagen incluida en el archivo de audio. No se busca en Internet, no se usan imágenes sueltas de la carpeta y no se toma prestada la de otra pista (Invariantes 1 y 4).
- **RN-02 [Carátula del álbum]:** Es la de la primera pista visible del álbum que tenga carátula, en el orden en que se ven dentro de él: por número, después las que no tienen número, y por título. Si empatan, la que se añadió antes a la biblioteca. Si su imagen no se puede leer, el álbum muestra su inicial: no se prueba con otra pista.
- **RN-03 ["Sin álbum"]:** Reúne pistas sin relación entre sí, así que siempre muestra la inicial. Sus pistas sí muestran su propia carátula.
- **RN-04 [Varias imágenes]:** Si el archivo trae varias, se muestra la que entrega Android. Puede no ser la misma que la de la notificación.
- **RN-05 [Nada en el almacenamiento]:** Sonus no guarda las imágenes ni copias reducidas en el almacenamiento, tampoco temporales. Solo las conserva en memoria mientras está abierto, con un límite ([RNF-08] / CT-09).
- **RN-06 [Primero el texto]:** Las imágenes se leen aparte y nunca retrasan los textos, los botones ni el audio. Las listas siguen abriéndose en menos de 500 ms ([RNF-01]).
- **RN-07 [Mientras carga]:** Se ve el recuadro vacío, del mismo tamaño, para que nada se mueva. La inicial solo aparece cuando se sabe que no hay carátula o que no se puede leer. Con imágenes de hasta 1 MB, las de las filas visibles aparecen en menos de 1 segundo desde que la lista se detiene.
- **RN-08 [Imágenes grandes]:** Una imagen muy grande se reduce al leerla. No puede cerrar Sonus ni cortar el audio.
- **RN-09 [Pista actual eliminada de la biblioteca]:** Mientras se sigan viendo sus datos (US-023, RN-09), se mantiene la carátula ya cargada en ese lugar. Si no estaba cargada en él, o cuando pasa a "Sin título", se ve la inicial o "♪".

---

## Interfaz

Boceto: [040.preview.txt](./040.preview.txt).

| Lugar | Hoy | Con esta historia |
|---|---|---|
| Fila de álbum | Inicial | Carátula o inicial, del mismo tamaño |
| Fila de pista en la biblioteca | Solo texto | Carátula o inicial a la izquierda, del tamaño de la del álbum |
| Fila de pista en una playlist | "≡" y texto | "≡", carátula o inicial, y texto |
| Fila de "Cola" | "≡" y texto. Con una sola pista, sin "≡" | "≡", si lo hay, carátula o inicial, y texto |
| Mini-reproductor | Inicial | Carátula o inicial, del mismo tamaño |
| Reproducción completa | Inicial grande | Carátula o inicial, en el mismo espacio. Se sigue reduciendo si falta alto |

- **Imágenes que no son cuadradas:** en las filas y en el mini-reproductor, se recorta el sobrante y se ve el centro. En la pantalla completa se ve la imagen entera, sin deformar, sobre el fondo del recuadro.
- **Tocar la carátula:** hace lo mismo que tocar esa parte de la fila o de la barra. En la pantalla completa, nada.
- **Lector de pantalla:** ni la carátula ni la inicial se anuncian, porque el título ya se lee.
- **Carga:** recuadro vacío (RN-07).
- **Vacío y error:** la inicial, sin aviso.
- **Tema y giro de la pantalla:** la carátula se ve igual en claro y en oscuro, y se mantiene al girar.

---

## Alcance y Continuidad

**Extiende:** las listas de la biblioteca (US-010), la vista de playlist (US-034 y US-036), "Cola" (US-021 y US-022), el mini-reproductor (US-023) y la pantalla completa (US-013).

**Ajustes sobre la idea original:** se planteó durante US-022 y se anotó en US-023 para la biblioteca, el mini-reproductor y la pantalla completa. Se añaden las playlists y "Cola", que muestran las mismas pistas. La notificación queda fuera porque ya muestra la carátula desde US-025.

**Fuera de alcance:**

- Cambiar, añadir o quitar la carátula de un archivo
- Imágenes de artistas, géneros y playlists
- Carátula en "Editar información" y en los diálogos
- Ampliar la carátula, o verla en cuadrícula
- Colores de la interfaz tomados de la carátula
- Cambiar la notificación o la pantalla de bloqueo

**Historias relacionadas:** US-003, US-008, US-010, US-013, US-021, US-022, US-023, US-025, US-031, US-034 y US-036, ya implementadas.

**Referencias:** EPIC-08, Release 1.0 | [RF-02], [RF-12] | [RNF-01], [RNF-03], [RNF-06], [RNF-08] | CT-01, CT-03, CT-07 a CT-11 | SDD §2.1 y §3.1 (carátula prominente), Invariantes 1 y 4 | `[F-5]`, ADR-009, ADR-010 | `TRG-NAV-01`, `TRG-OBS-01`, `TRG-OBS-02`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, con US-039 implementada y sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Saber si un archivo trae carátula (`Track.hasEmbeddedArtwork`) | Existe. La fijan el escaneo y la edición | Reutilizar: no hace falta volver a escanear |
| Dato en las pistas de la biblioteca y en la pista actual (`TrackView`) | Existe, con la `uri` del archivo. Ninguna pantalla lo usa | Reutilizar |
| Dato en los álbumes (`AlbumView.hasArtwork`) | Existe, pero no dice de qué pista sale y también se activa en "Sin álbum" | Añadir la pista (RN-02) y excluir "Sin álbum" (RN-03) |
| Dato en "Cola" (`QueueTrackView`) | No existe | Añadir |
| Leer la imagen del archivo | `Id3DataSourceImpl` solo comprueba si existe | Construir la lectura, reducida y en memoria |
| Inicial | Tres versiones: `ArtworkPlaceholder` en `LibraryRows` y en `FullPlayerScreen`, y `TrackInitial` en `MiniPlayerBar`. Solo esta última se oculta al lector de pantalla | Unificar con la carátula y ocultar todas |
| Recuadro en `TrackRow` y en `QueueRow` | No existe. Ese lugar lo ocupa "≡" | Construir |
| Texto `library_track_artwork_placeholder` ("Sin carátula") | Existe sin uso | Quitar |
| Carátula en la notificación (`LibraryMetadataPlayer`) | Existe (US-025) | Sin cambios |
| Coil y `ArtworkImage` | Solo en los documentos | Decidir al planear |

**Avisos para el desarrollo:**

- La `uri` no cambia cuando cambia el archivo. Si la imagen en memoria se identifica solo por ella, no se cumple el Escenario 9. `Track.fileLastModifiedMs` lo distingue, pero hoy no llega a las pantallas.
- La pista actual (`NowPlayingState.currentTrack`) se lee al publicar el estado, y un escaneo no la renueva. Hay que hacerlo para cumplir el Escenario 9.
- La lista de pistas de un álbum (`browseAlbumTracks`) no desempata. Debe usar el mismo orden que RN-02.
- ADR-009 elige Coil. Hay que comprobar si lee la carátula de un archivo de audio sin código propio y si arrastra librerías o permisos de red. `AutarkyManifestTest` y la tarea `verifyNoInternetPermission` solo leen el manifiesto propio, así que no ven los permisos que añade una librería. Si entra una nueva, la comprobación debe hacerse sobre el manifiesto final.
- `:core:ui` solo depende de Compose, y un `:feature` no puede usar `:core:data`. La lectura de la imagen necesita un camino que respete esas reglas.

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `domain_and_state_model.md`, `[F-5]` | La carátula del álbum sale de "una pista representativa" | Precisar cuál (RN-02) y que "Sin álbum" no tiene (RN-03). La imagen no se identifica solo por la `uri` (Escenario 9) |
| `architecture_blueprint.md`, ADR-009, `ArtworkImage` y [RNF-08] | Las imágenes se cargan con Coil, desde la `uri` | Actualizarlos si al planear se descarta Coil, y precisar cómo se identifica la imagen |
| `architecture_blueprint.md`, ADR-010, y `coding-standards.md` | El *build* falla si el manifiesto final pide red | Hoy solo se revisa el propio. Corregir la comprobación o el texto |
| `interfaces_contract.md`, `QueueTrackView` | No incluye la carátula | Añadir lo necesario para mostrarla |
| `architecture_blueprint.md`, `ArtworkImage` | No dice dónde se ve | Los lugares de "Interfaz" |
| US-021 y US-036, Interfaz | Describen las filas sin carátula | Las filas la incluyen. No se editan aquellas historias |
| US-023, Interfaz | El mini-reproductor muestra la inicial | Muestra la carátula, o la inicial si no hay. No se edita aquella historia |
| `README.md`, avance por épica | US-040 en EPIC-03 | Está en EPIC-08 Estabilización, como en el mapa |
