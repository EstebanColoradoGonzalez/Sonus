# Historia de Usuario

**Como** El Oyente,
**Quiero** eliminar las playlists que ya no uso,
**Para** que mi lista de playlists tenga solo las que me sirven.

## Descripción

Hoy las playlists se pueden crear, renombrar y modificar, pero no eliminar. Con esta historia, el menú "⋮" de cada playlist, en la pestaña "Playlists", tiene la opción "Eliminar". Sonus pide confirmación antes de hacerlo, porque la selección de pistas y su orden no se pueden recuperar.

Eliminar una playlist no elimina sus pistas de la biblioteca ni borra ningún archivo.

---

## Criterios de Aceptación

En los ejemplos, "Para correr" tiene 12 pistas.

### Escenario 1: Eliminar una playlist

- **Dado** que existe la playlist "Para correr"
- **Cuando** el Oyente pulsa su botón "⋮", elige "Eliminar" y confirma con "Eliminar"
- **Entonces** en menos de 500 ms el diálogo se cierra, la playlist desaparece de la lista y aparece el aviso "Playlist eliminada". Las demás playlists conservan su orden

### Escenario 2: Confirmación

- **Dado** que el Oyente abrió el menú de una playlist
- **Cuando** elige "Eliminar"
- **Entonces** no se elimina nada todavía, y se abre un diálogo con el nombre de la playlist en el título y un mensaje según sus pistas:

| Pistas | Mensaje |
|---|---|
| 12 | "Sus 12 pistas seguirán en tu biblioteca. Esta acción no se puede deshacer." |
| 1 | "Su pista seguirá en tu biblioteca. Esta acción no se puede deshacer." |
| 0 | "Esta playlist no tiene pistas. Esta acción no se puede deshacer." |

### Escenario 3: Cancelar

- **Dado** que el diálogo de confirmación está abierto
- **Cuando** el Oyente pulsa "Cancelar", vuelve atrás o toca fuera del diálogo
- **Entonces** el diálogo se cierra, y la playlist sigue en la lista con las mismas pistas, sin aviso

### Escenario 4: Las pistas siguen en los demás lugares

- **Dado** que una pista está en "Para correr" y en "Ánimo"
- **Cuando** el Oyente elimina "Para correr"
- **Entonces** la pista sigue en "Ánimo", en el mismo lugar, y en la biblioteca, con su información, su archivo y su punto de escucha

### Escenario 5: Eliminar la playlist que suena

- **Dado** que el Oyente reproduce "Para correr"
- **Cuando** la elimina
- **Entonces** la pista actual sigue sonando, y no cambian la cola, la posición ni los modos de aleatorio y repetición. Al cerrar y abrir Sonus, la sesión se restaura como siempre

### Escenario 6: Eliminar la última playlist

- **Dado** que solo existe una playlist
- **Cuando** el Oyente la elimina
- **Entonces** aparecen el aviso y el mensaje "No hay playlists en tu biblioteca.", y "Nueva playlist" sigue disponible

### Escenario 7: Playlists con el mismo nombre

- **Dado** que existen dos playlists llamadas "Viajes", una con 3 pistas y otra con 5
- **Cuando** el Oyente elimina la de 3 pistas
- **Entonces** solo desaparece esa, y la otra conserva sus 5 pistas

### Escenario 8: No se puede eliminar

- **Dado** que el diálogo de confirmación está abierto
- **Cuando** el Oyente pulsa "Eliminar" y falla el guardado
- **Entonces** la playlist conserva sus pistas y su orden, y el diálogo sigue abierto con el mensaje "No se pudo eliminar la playlist. Inténtalo de nuevo". Desde ahí puede reintentar o cancelar

### Escenario 9: El cambio se conserva

- **Dado** que el Oyente eliminó una playlist
- **Cuando** cierra y abre Sonus, o escanea la biblioteca
- **Entonces** la playlist no vuelve a aparecer en la pestaña "Playlists" ni en el diálogo "Añadir a playlist"

---

## Reglas de Negocio

- **RN-01 [Solo la playlist]:** Se eliminan la playlist y su lista de pistas. No cambian la biblioteca, los archivos, las demás playlists, la cola, lo que suena ni los puntos de escucha.
- **RN-02 [Siempre con confirmación]:** Toda eliminación se confirma, también la de una playlist vacía.
- **RN-03 [Una por vez]:** Cada confirmación elimina una playlist. Pulsar "Eliminar" varias veces seguidas la elimina una sola vez, con un solo aviso. Mientras se elimina, el diálogo no responde y no se puede cerrar.
- **RN-04 [Todo o nada]:** Si falla, no se pierde ninguna pista de la playlist ni su orden.
- **RN-05 [Sin deshacer]:** No hay papelera ni opción de deshacer.
- **RN-06 [Playlist que ya no existe]:** Si la playlist ya no existía al confirmar, el diálogo se cierra sin aviso ni error.
- **RN-07 [Número de pistas]:** El diálogo muestra el mismo número que la lista de playlists al abrirlo. Incluye las pistas "No reproducible", pero no las que Sonus no encontró al reproducirlas (US-034, RN-11).
- **RN-08 [Sin datos de comportamiento]:** No se registra qué playlists se eliminaron ni cuándo ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [037.preview.txt](./037.preview.txt).

**Menú "⋮" de la playlist:** añade "Eliminar", después de "Renombrar". El botón y lo demás de la fila no cambian.

**Diálogo de confirmación:**

| Elemento | Detalle |
|---|---|
| Título | "Eliminar «{nombre}»", con el nombre completo aunque ocupe varias líneas |
| Mensaje | Según el número de pistas (Escenario 2) |
| "Cancelar" | Cierra sin eliminar |
| "Eliminar" | Elimina la playlist |

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Éxito | "Playlist eliminada" | Aviso en la biblioteca |
| Fallo | "No se pudo eliminar la playlist. Inténtalo de nuevo" | Diálogo, hasta volver a pulsar "Eliminar" |
| Sin playlists | "No hay playlists en tu biblioteca." | Pestaña "Playlists" |

**Estados:**

- **Carga:** no hay indicador. La playlist se ve en la lista hasta que se elimina.
- **Búsqueda:** con texto escrito, la pestaña muestra pistas y no playlists (US-032, RN-08), así que no se puede eliminar hasta borrarlo.
- **Desplazamiento:** la lista no vuelve al principio al eliminar una playlist.
- **Giro de la pantalla:** conserva el diálogo y el mensaje de error. Si se estaba eliminando, termina y se aplica una sola vez.

---

## Alcance y Continuidad

**Extiende:** el menú "⋮" de la pestaña "Playlists" (US-033).

**Fuera de alcance:**

- Eliminar desde dentro de la playlist
- Eliminar varias playlists a la vez
- Deshacer o recuperar una playlist eliminada
- Quitar de la cola las pistas de la playlist eliminada
- Borrar archivos de audio (US-038)

**Historias relacionadas:** US-032 a US-036, ya implementadas. US-038, pendiente.

**Referencias:** EPIC-06, Release 1.2 | [RF-05] | [RNF-01], [RNF-07] | CT-02, CT-07, CT-08, CT-10 | SDD §1.3 (Ciclo de Gestión de Playlist), Invariantes 3 y 5 | `TRG-PLST-06`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Borrado en cascada de `PlaylistTrackCrossRef` al borrar su `Playlist` | Existe en el esquema. No toca `Track` | Reutilizar: no hace falta migración |
| Orden de eliminar | Solo en el contrato. No está en `PlaylistCommand`, `PlaylistRepository` ni `PlaylistDao` | Construir |
| Errores `EntityNotFound` y `StorageIo`, y escritura en una transacción (`PlaylistRepositoryImpl`) | Existen | Reutilizar |
| Menú de la playlist (`PlaylistOptionsMenu`) | Existe, solo con "Renombrar" | Añadir "Eliminar" |
| Diálogos de playlists (`PlaylistDialogs`, `RenamePlaylistViewModel`) | Existen | Añadir el de confirmación, con el mismo patrón |
| Diálogo de confirmación de quitar una carpeta (`SettingsSourceFoldersScreen`) | Existe en `:feature:settings` | Tomar como modelo: un `:feature` no puede usar otro |
| Avisos (`LibraryUiEvent`, `LibraryEventsEffect`) | Existen | Añadir "Playlist eliminada" |
| Cola y sesión guardada (`QueueItem`, `PlaybackState`) | No guardan de qué playlist salieron | Ninguno: eliminarla no les afecta |

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLST-06` | No menciona confirmación. El Invariante 5 del SDD solo la exige para archivos de audio | La pantalla siempre la pide (RN-02). No cambia el Invariante 5 |
| `interfaces_contract.md` §3.0, P4 | Toda operación destructiva exige la confirmación en el contrato, con `ConfirmationRequired` | Eso rige para borrar archivos de audio (`TRG-FILE-01`). Al eliminar una playlist, la confirmación la pide la pantalla y la orden no la lleva (RN-02) |
| `interfaces_contract.md`, `TRG-PLST-06` | El único fallo es `EntityNotFound` | También puede fallar el guardado (Escenario 8), con `ERR_STORAGE_IO` |
| `interfaces_contract.md`, `TRG-PLST-06` | No dice qué ve el Oyente si la playlist no existe | El diálogo se cierra sin aviso (RN-06) |
| `interfaces_contract.md`, `TRG-PLST-06` | No menciona el efecto en la cola | La cola y lo que suena no cambian (RN-01) |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar, con excepciones | Al eliminar una playlist, Sonus también informa al primer fallo (Escenario 8) |
