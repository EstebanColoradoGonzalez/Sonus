# Historia de Usuario

**Como** El Oyente,
**Quiero** quitar pistas de mis playlists,
**Para** que cada una tenga solo lo que quiero escuchar en ella.

## Descripción

US-034 permite añadir pistas a una playlist, pero no quitarlas. Con esta historia, el menú "⋮" de cada pista tiene, dentro de una playlist, la opción "Quitar de la playlist". La pista sale de inmediato, sin confirmación.

Quitar una pista de una playlist no la elimina de la biblioteca ni borra el archivo.

---

## Criterios de Aceptación

En los ejemplos, "Para correr" tiene las pistas A, B y C, en ese orden.

### Escenario 1: Quitar una pista

- **Dado** que el Oyente está dentro de "Para correr"
- **Cuando** abre "⋮" en B y elige "Quitar de la playlist"
- **Entonces** B desaparece de la lista y aparece el aviso "Quitada de «Para correr»" en menos de 500 ms, quedan A y C, en ese orden, y el Oyente sigue en la playlist

### Escenario 2: Quitar la última pista

- **Dado** que una playlist solo tiene una pista
- **Cuando** el Oyente la quita
- **Entonces** aparecen el aviso y el mensaje "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista.", desaparece "Reproducir en aleatorio", y la playlist sigue en la pestaña "Playlists" con "0 pistas"

### Escenario 3: Quitar una pista "No reproducible"

- **Dado** que B está marcada "No reproducible"
- **Cuando** el Oyente abre "⋮" en B, dentro de la playlist
- **Entonces** la única opción es "Quitar de la playlist", y al elegirla B se quita como en el Escenario 1

### Escenario 4: Quitar con una búsqueda activa

- **Dado** que el Oyente buscó un texto dentro de la playlist y ve solo las pistas que coinciden
- **Cuando** quita una de ellas
- **Entonces** la pista sale de la playlist, el texto se conserva y se ven las demás coincidencias, o "No se encontraron pistas." si no queda ninguna

### Escenario 5: Solo dentro de una playlist

- **Dado** que el Oyente está en otra lista de pistas: "Música", "Podcasts", un álbum o una búsqueda fuera de una playlist
- **Cuando** mira las pistas y abre "⋮" en una
- **Entonces** no aparece "Quitar de la playlist", y las pistas "No reproducible" siguen sin "⋮"

### Escenario 6: La pista sigue en los demás lugares

- **Dado** que B está en "Para correr" y en "Ánimo"
- **Cuando** el Oyente la quita de "Para correr"
- **Entonces** B sigue en "Ánimo", en el mismo lugar, y en la biblioteca, con su información, su archivo y su punto de escucha

### Escenario 7: Quitar una pista que está en la cola

- **Dado** que el Oyente reproduce "Para correr" y suena B
- **Cuando** quita B de la playlist
- **Entonces** B sigue sonando, y no cambian la cola, la posición ni los modos de aleatorio y repetición. Al volver a reproducir la playlist, B ya no está en la cola

### Escenario 8: No se puede guardar

- **Dado** que el Oyente está dentro de una playlist
- **Cuando** quita una pista y falla el guardado
- **Entonces** la pista sigue en su lugar y aparece el aviso "No se pudo quitar la pista. Inténtalo de nuevo"

### Escenario 9: El cambio se conserva

- **Dado** que el Oyente quitó B
- **Cuando** cierra y abre Sonus, o escanea la biblioteca
- **Entonces** B sigue fuera de la playlist, y las demás conservan su orden

### Escenario 10: Volver a añadir la pista

- **Dado** que el Oyente quitó A de "Para correr"
- **Cuando** la añade otra vez a "Para correr"
- **Entonces** aparece "Añadida a «Para correr»" y la playlist queda B, C, A

---

## Reglas de Negocio

- **RN-01 [Solo la playlist]:** Quitar una pista la saca solo de la playlist abierta. No cambia la biblioteca, el archivo, las demás playlists, la cola ni el punto de escucha.
- **RN-02 [Cualquier pista visible]:** Se puede quitar cualquier pista que se vea en la playlist, también las "No reproducible".
- **RN-03 [Una por vez]:** Cada orden quita una pista de una playlist.
- **RN-04 [Sin confirmación]:** La pista se quita al elegir la opción, sin preguntar y sin poder deshacerlo. No es una eliminación de archivo, que sí exige confirmación (Invariante 5).
- **RN-05 [Orden de las demás]:** Las demás pistas conservan su orden.
- **RN-06 [Playlist vacía]:** Una playlist que se queda sin pistas no se elimina.
- **RN-07 [Pista que ya no está]:** Si la pista ya había salido de la playlist, la orden no cambia nada ni muestra aviso.
- **RN-08 [Pistas no encontradas]:** Las pistas que Sonus no encontró al reproducirlas no se ven en la playlist (US-034, RN-11), así que no se pueden quitar a mano. Salen con el siguiente escaneo. Si Sonus deja de encontrar una pista cuando su menú ya está abierto, la orden la quita igual, con su aviso.

---

## Interfaz

Boceto: [035.preview.txt](./035.preview.txt).

**Menú "⋮" de la pista:** dentro de una playlist añade "Quitar de la playlist", al final. Las demás opciones no cambian.

**Pista "No reproducible":** dentro de una playlist muestra su etiqueta y, a la derecha, el botón "⋮", solo con "Quitar de la playlist". Tocar el resto de la fila sigue sin hacer nada.

**Lector de pantalla:** el botón "⋮" se anuncia como en las demás pistas, "Opciones de {título}".

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Quitada | "Quitada de «{nombre}»" | Aviso en la biblioteca |
| Fallo | "No se pudo quitar la pista. Inténtalo de nuevo" | Aviso en la biblioteca |
| Playlist vacía | "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista." | Vista de la playlist |
| Búsqueda sin coincidencias | "No se encontraron pistas." | Vista de la playlist |

**Estados:**

- **Carga:** no hay indicador. La pista se ve en la lista hasta que se guarda el cambio.
- **Varias seguidas:** cada pista se quita, y el aviso más reciente reemplaza al anterior.
- **Desplazamiento:** la lista no vuelve al principio al quitar una pista.
- **Salir antes de que termine:** si el Oyente sale de la playlist mientras se guarda, el cambio se aplica y el aviso aparece en la lista donde esté. Si salió de la biblioteca, por ejemplo al reproductor, lo ve al volver.
- **Giro de la pantalla:** si se estaba guardando, termina y se aplica una sola vez.

---

## Alcance y Continuidad

**Extiende:** la vista de la playlist y el menú "⋮" de US-034.

**Completa lo aplazado:** US-034 dejó las pistas "No reproducible" sin forma de quitarlas de una playlist.

**Fuera de alcance:**

- Quitar varias pistas a la vez, vaciar la playlist o quitar deslizando la fila
- Deshacer
- Quitar desde el reproductor, la cola u otra lista
- Las demás opciones del menú para las pistas "No reproducible", como editar su información
- Reordenar las pistas (US-036), eliminar la playlist (US-037) y borrar el archivo (US-038)

**Historias relacionadas:** US-021, US-032 y US-034, ya implementadas. US-036 a US-038, pendientes.

**Referencias:** EPIC-06, Release 1.2 | [RF-05] | [RNF-01], [RNF-07] | CT-02, CT-04, CT-07, CT-08, CT-10 | SDD §1.3 (Ciclo de Gestión de Playlist), Invariantes 3 y 5 | `TRG-PLST-04`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Tabla `playlist_track` | Existe (US-034), con huecos admitidos | Ninguno: no hace falta migración |
| Orden de quitar | Solo en el contrato. No está en `PlaylistCommand`, `PlaylistRepository` ni `PlaylistDao` | Construir |
| Añadir después de la última posición (`PlaylistDao.nextPosition`) | Existe y admite huecos | Reutilizar |
| Vista de la playlist y su estado vacío (`LibraryContent.PlaylistTracks`) | Existe y se actualiza sola al cambiar los datos | Reutilizar |
| Menú de la pista (`TrackOptionsMenu`) | Encolar, añadir a playlist y editar. Es el mismo en todas las listas | Extender, solo dentro de una playlist |
| Fila de la pista (`TrackRow`) | Las "No reproducible" muestran la etiqueta en lugar del menú | Extender, solo dentro de una playlist |
| Avisos (`LibraryUiEvent`, `LibraryEventsEffect`) | Existen; el último reemplaza al anterior | Añadir los dos nuevos |

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-PLST-04` | Al quitar una pista se renumeran las demás, sin huecos | Puede quedar un hueco. No cambia el orden ni se ve (RN-05) |
| `domain_and_state_model.md` §2 (`PlaylistTrackCrossRef`) y §3, `[F-8]` | Solo admiten huecos cuando una pista sale de la biblioteca | También al quitarla de la playlist |
| `interfaces_contract.md`, `TRG-PLST-04` | Quitar una pista que ya no está es un éxito, igual que quitarla | Sigue siendo un éxito, pero la respuesta los distingue, porque solo hay aviso si se quitó (RN-07) |
| `interfaces_contract.md`, `TRG-PLST-03`, y US-034 (RN-01) | Las pistas "No reproducible" no tienen menú | Dentro de una playlist lo tienen, solo con "Quitar de la playlist". Siguen sin poder añadirse (Escenario 3) |
| `domain_and_state_model.md` §2 (`Playlist`) y `TRG-PLST-04` | La fecha de modificación (`updatedAtMs`) cambia al renombrar, reordenar o poblar | También al quitar una pista, solo si se quitó |
| `interfaces_contract.md`, `TRG-PLST-04` | No describe ningún fallo | Puede fallar el guardado (Escenario 8), con `ERR_STORAGE_IO` |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Se reintenta una vez antes de informar, con excepciones | Al quitar una pista, Sonus también informa al primer fallo (Escenario 8) |
| `requirements_specification.md`, [RF-05] | Crear, renombrar, reordenar, poblar y eliminar playlists | Añadir quitar pistas de ellas |
