# Historia de Usuario

**Como** El Oyente,
**Quiero** que Sonus guarde en cada archivo si es música o podcast,
**Para** no volver a clasificar mi biblioteca al reinstalar Sonus o cambiar de teléfono.

## Descripción

Las etiquetas que se corrigen en Sonus se escriben en el archivo, así que sobreviven a una reinstalación. El tipo no: hoy se guarda solo en Sonus, y al reinstalarlo todas las pistas vuelven a estar "Sin definir".

Con esta historia:

- Al elegir "Música" o "Podcast", Sonus lo escribe también dentro del archivo.
- Al agregar una pista, Sonus lee ese dato y la pista entra ya clasificada.

En esta historia:

- **Etiqueta de tipo:** el metadato `SONUS_TYPE` del archivo, con el valor `music` o `podcast`.
- **Tipo pendiente:** el que ya está guardado en Sonus, pero todavía no en el archivo.
- **Formatos editables:** MP3, M4A (también M4B), FLAC y OGG con audio Vorbis (US-031, RN-14).

**Por qué una etiqueta propia:** el PO prefería una que ya usaran otras aplicaciones, pero no se encontró ninguna que distinga música de podcast en los cuatro formatos. M4A tiene `stik` (1 música, 21 podcast); MP3 tiene `PCST`, que solo marca podcasts; en FLAC y OGG no se encontró ninguna. Las demás aplicaciones no usan `SONUS_TYPE`, aunque un editor de etiquetas puede mostrarla.

---

## Criterios de Aceptación

### Escenario 1: Guardar el tipo en el archivo

- **Dado** que una pista disponible, en un formato editable, no es la actual del reproductor
- **Cuando** el Oyente cambia su tipo a "Música" o "Podcast" y pulsa "Guardar"
- **Entonces** el formulario se cierra con "Cambios guardados", la pista aparece en la pestaña de su tipo y, a continuación, el archivo queda con la etiqueta de tipo, sin otro aviso

### Escenario 2: Reinstalar Sonus

- **Dado** que unos archivos tienen la etiqueta de tipo
- **Cuando** el Oyente reinstala Sonus, elige su carpeta y termina el primer escaneo
- **Entonces** esas pistas están en "Música" o "Podcasts", y en "Géneros", "Artistas" y "Álbumes", sin clasificarlas de nuevo

### Escenario 3: Archivos llevados a otro teléfono

- **Dado** que el Oyente copió a otro teléfono archivos con la etiqueta de tipo
- **Cuando** Sonus los agrega a la biblioteca, en un escaneo o al actualizarse sola
- **Entonces** cada pista entra con el tipo de su archivo

### Escenario 4: Volver a "Sin definir"

- **Dado** que el archivo de una pista tiene la etiqueta de tipo
- **Cuando** el Oyente cambia el tipo a "Sin definir" y guarda
- **Entonces** la etiqueta de tipo se elimina del archivo y, si se reinstala Sonus, la pista entra "Sin definir"

### Escenario 5: La pista está en el reproductor

- **Dado** que la pista es la actual del reproductor
- **Cuando** el Oyente cambia solo su tipo y guarda
- **Entonces** el tipo cambia en Sonus de inmediato, el sonido no se corta, y el archivo se escribe cuando la pista deja de ser la actual

### Escenario 6: El archivo no se puede escribir

- **Dado** que el archivo no se puede escribir, por falta de permiso, de espacio u otra causa
- **Cuando** el Oyente cambia solo el tipo y guarda
- **Entonces** el tipo queda guardado en Sonus, el archivo queda como estaba y Sonus lo vuelve a intentar al abrirse de nuevo (RN-05)

### Escenario 7: Saber que falta escribirlo

- **Dado** que una pista tiene un tipo pendiente
- **Cuando** el Oyente abre "Editar información"
- **Entonces** ve bajo "Tipo" el texto "Aún no está guardado en el archivo. Sonus lo hará cuando pueda" o, si falta el permiso de escritura, "Sonus no tiene permiso para modificar este archivo. Quita su carpeta fuente y vuelve a agregarla"

### Escenario 8: Cambiar el tipo y otras etiquetas a la vez

- **Dado** que el Oyente cambia el tipo y alguna etiqueta o la carátula
- **Cuando** guarda
- **Entonces** todo se escribe junto en el archivo antes de cerrar el formulario. Si algo falla, no cambia nada, ni siquiera el tipo, y ve el mensaje de la causa (US-031)

### Escenario 9: Formato no editable

- **Dado** que el archivo no está en un formato editable
- **Cuando** el Oyente abre "Editar información"
- **Entonces** puede cambiar el tipo, que se guarda solo en Sonus, y ve "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo, que se perderá si reinstalas Sonus"

### Escenario 10: Sonus se cierra mientras escribe

- **Dado** que se está escribiendo la etiqueta de tipo
- **Cuando** Android cierra Sonus antes de terminar
- **Entonces** al volver a abrirlo el archivo está completo y se puede reproducir, la pista conserva el tipo elegido y el archivo termina teniéndolo

---

## Reglas de Negocio

- **RN-01 [Solo cambia el tipo]:** Al escribir la etiqueta de tipo no cambian el audio, la carátula ni las demás etiquetas, incluido el género. No se escribe ninguna otra marca de podcast.
- **RN-02 [Valores]:** "Música" es `music` y "Podcast" es `podcast`. "Sin definir" no se escribe: es la ausencia de la etiqueta. Al leer no importan las mayúsculas, y cualquier otro valor cuenta como "Sin definir" y no se modifica.
- **RN-03 [No se deduce]:** El tipo solo sale de `SONUS_TYPE` o de lo que elija el Oyente. No se deduce del género, la duración, la carpeta ni las marcas de otras aplicaciones, como `stik` o `PCST` (Invariante 4).
- **RN-04 [Sonus manda]:** El tipo del archivo se usa al agregar una pista y cuando Sonus vuelve a leer el archivo de una que está "Sin definir" y no tiene un tipo pendiente. En los demás casos rige el de Sonus, y leer un archivo distinto no lo cambia ni lo reescribe.
- **RN-05 [Cuándo se escribe]:** Justo después de guardar, o en cuanto la pista deja de ser la actual. Si falla, queda pendiente y se intenta una sola vez cada vez que se abre Sonus. Los pendientes se conservan aunque Sonus se cierre. Si el Oyente guarda antes otra etiqueta o la carátula de esa pista, también desde su álbum, el tipo pendiente se escribe con ella; si ese guardado falla, sigue pendiente.
- **RN-06 [Último cambio]:** Si el tipo cambia varias veces antes de escribirse, solo cuenta el último. Si coincide con el que ya tiene el archivo, deja de estar pendiente y no se escribe nada.
- **RN-07 [Pendientes que se olvidan]:** Si la pista sale de la biblioteca, también al quitar su carpeta o al mover o renombrar su archivo, su tipo pendiente se descarta. Al reinstalar Sonus, también, y no se recupera de una copia de seguridad de Android.
- **RN-08 [No estorba]:** Escribir solo el tipo no muestra progreso ni bloquea la pantalla:
  - Lo que suena no se corta y, si la cola llega a la pista mientras se escribe, el reproductor espera y la reproduce (US-031, RN-09).
  - Se puede cambiar el tipo de otras pistas sin esperar: cada una cambia en Sonus al momento, y sus archivos se escriben uno tras otro.
  - Si el Oyente pide guardar etiquetas, eliminar un archivo, cambiar la carátula de un álbum o escanear, se espera a que termine el archivo en curso y se hace, sin rechazarlo. Los demás tipos siguen después.
  - Durante un escaneo pedido por el Oyente, otro guardado o un cambio de carátula de un álbum, guardar se sigue rechazando como hoy (US-031, Escenario 12), también si solo cambia el tipo.
- **RN-09 [Archivo íntegro]:** El archivo nunca queda dañado ni a medias, y no quedan copias de él (US-031, RN-06).
- **RN-10 [La biblioteca no se altera]:** Escribir el tipo no cambia la fecha de alta, el lugar en la cola ni el punto de escucha de la pista, y el siguiente escaneo no trata el archivo como modificado.
- **RN-11 [Mismo archivo, otro lugar]:** Un archivo renombrado, movido o copiado, o cuya carpeta se quita y se vuelve a agregar, entra como pista nueva con el tipo de su etiqueta.
- **RN-12 [Sin migración]:** Los tipos definidos antes de esta historia no se escriben solos. Sonus está en fase beta y cada versión se prueba con una instalación limpia: el PO los define de nuevo una vez.

---

## Interfaz

Boceto: [046.preview.txt](./046.preview.txt).

Solo cambia "Editar información":

| Caso | Texto | Dónde |
|---|---|---|
| Tipo pendiente, en un formato editable | "Aún no está guardado en el archivo. Sonus lo hará cuando pueda" (nuevo) | Bajo "Tipo". Desaparece al escribirse, también con el formulario abierto |
| Tipo pendiente, sin permiso de escritura | "Sonus no tiene permiso para modificar este archivo. Quita su carpeta fuente y vuelve a agregarla" (el de US-031) | Bajo "Tipo", en lugar del anterior |
| Formato no editable | "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo, que se perderá si reinstalas Sonus" (cambia) | Fijo en el formulario, donde está hoy |
| Éxito | "Cambios guardados" (actual) | Aviso en la biblioteca |
| Falla al guardar también etiquetas o carátula | Los de US-031 (actuales) | Formulario |

- **Carga:** no hay. Con solo el tipo cambiado, el formulario se cierra sin esperar al archivo.
- **Vacío:** no aplica.

---

## Alcance y Continuidad

**Extiende:** la edición de una pista (US-031), el escaneo (US-007 y US-008) y la actualización automática (US-044).

**Release:** 1.2, como el resto de la edición de metadatos.

**Fuera de alcance:**

- Conservar al reinstalar las playlists, el punto de escucha, la fecha de alta o los ajustes
- Conservar el tipo de los formatos no editables, como Opus o WAV
- Leer o escribir las marcas de podcast de otras aplicaciones
- Definir el tipo de varias pistas a la vez
- Un aviso o una lista de las pistas con un tipo pendiente: solo se ve en su formulario

**Limitaciones conocidas:**

- Un tipo pendiente se pierde si antes de escribirlo se desinstala Sonus, se quita la carpeta o se mueve el archivo. Por eso, recuperar un permiso retirado obliga a definir otra vez los tipos pendientes de esa carpeta.
- Si otra aplicación borra o cambia la etiqueta, la pista conserva su tipo en Sonus, pero el archivo no se corrige ni se avisa. Para escribirla otra vez hay que cambiar el tipo, guardar y volver a elegirlo.

**Historias relacionadas:** US-007, US-008, US-024, US-029, US-031, US-041, US-043 y US-044, ya implementadas. US-045, de la que se partió, es independiente; lo que anota allí sobre esta historia queda reemplazado por este documento.

**Referencias:** EPIC-08, Release 1.2 | [RF-02], [RF-03], [RF-04] | [RNF-03] | CT-01, CT-03, CT-08, CT-10 | Invariantes 2, 3 y 4, Restricción 3 | ADR-004 | `TRG-LIB-03`, `TRG-META-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, con US-044 implementada y sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Leer el tipo (`Id3DataSourceImpl`) | Devuelve siempre `UNKNOWN`. Lee con `MediaMetadataRetriever`, que no ofrece etiquetas propias | Construir la lectura en los cuatro formatos |
| Lectura propia de textos ID3 (`Id3Texts.kt`) | Solo MP3 y solo textos fijos | Extender o reutilizar |
| Llevar el tipo leído a la pista nueva (`RawTrackMetadata`, `ScannedTrack`, `CatalogSynchronizer`) | Existe: una pista nueva toma el que le llega | Conservar |
| Pista ya registrada (`CatalogSynchronizer.updatedWith`) | Conserva siempre su tipo | Ajustar para las "Sin definir" (RN-04) |
| Escribir etiquetas (`TagWriterDataSourceImpl`, JAudioTagger 3.0.1) | Las seis de `TagField` y la carátula | Añadir la de tipo |
| Cambiar solo el tipo (`MetadataEditorImpl.editWhileLocked`) | Cambia la biblioteca y no toca el archivo | Escribirlo también, después |
| Archivo todo o nada y recuperación (`TagEditTransaction`, `TagEditJournal`) | Existe | Reutilizar |
| Tipos pendientes | No existen | Construir, guardados en el dispositivo |
| Formulario (`EditableTrack`, `EditTrackViewModel`) | No sabe si el tipo está en el archivo | Mostrar el tipo pendiente |
| Reserva del archivo (`PlaybackFileReservation`) | Dice si la pista es la actual. Falta saber cuándo deja de serlo | Extender |
| Turno de los archivos (`LibraryWriteLock`) | La actualización automática cede el turno; un guardado en curso hace que se rechacen otros | Ajustar (RN-08) |

**Avisos para el desarrollo:**

- Leer la etiqueta no debe copiar cada archivo: el primer escaneo lee la biblioteca entera. Hay que medir cuánto lo alarga.
- Un MP3 puede tener solo ID3v1, que no admite etiquetas propias: hay que añadirle ID3v2, como ya hace la edición.
- Escribir por SAF necesita espacio para dos copias, y un podcast puede ocupar cientos de megas.
- Conviene empezar con una prueba de concepto: escribir y volver a leer `SONUS_TYPE` en los cuatro formatos.
- Escribir un archivo puede provocar el aviso de cambios de US-044 y otra actualización. No debe provocar otro intento (RN-05).
- `allowBackup` está activo y Android puede restaurar la base de datos al reinstalar. Los pendientes no deben ir en esa copia.
- La recuperación de una edición a medias puede deshacerla. En ese caso el tipo sigue siendo el de Sonus y queda pendiente (Escenario 10).

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `requirements_specification.md`, [RF-02] | El tipo no es una etiqueta del archivo | Se lee de `SONUS_TYPE` al agregar la pista. Los escaneos siguen conservando el que asignó el Oyente |
| `requirements_specification.md`, [RF-04] | El tipo se guarda solo en Sonus | También en el archivo, si su formato lo permite |
| SDD, funciones del Oyente (§2) y Metadatos Embebidos (§3.1 y §3.2) | El tipo se guarda solo en Sonus y no está entre las etiquetas | Añadirlo. El §1.2, que ya lo cuenta como etiqueta, pasa a ser correcto |
| SDD §4.2 | Un archivo movido o renombrado es una pista nueva | Lo sigue siendo, pero entra con el tipo de su etiqueta (RN-11) |
| `interfaces_contract.md`, `TRG-META-01` | El tipo se guarda solo en Sonus; si es lo único que cambia, el archivo no se toca | Se escribe después de guardar y puede quedar pendiente (RN-05) |
| `interfaces_contract.md`, `TRG-LIB-03` | Todo escaneo conserva el tipo de las pistas registradas | Salvo las "Sin definir" (RN-04). Las nuevas toman el de su archivo |
| SDD §4.1 e `interfaces_contract.md`, persistencia de metadatos | Si la escritura falla, nada cambia | Si solo cambia el tipo, queda en Sonus y pendiente |
| `interfaces_contract.md`, `TRG-META-01`, `ERR_SCAN_IN_PROGRESS` y reglas de concurrencia | Una edición rechaza a las demás órdenes | La escritura de solo el tipo no rechaza: se espera (RN-08) |
| `domain_and_state_model.md`, §5.2, `UNSUPPORTED` y `MISSING` a `AVAILABLE` | Conservan `contentType` | Salvo las "Sin definir" (RN-04) |
| `domain_and_state_model.md`, §4 (`ContentType`) y §5.2 | `UNKNOWN` es etiqueta ausente. Si solo cambia el tipo, el archivo no se toca | Precisar qué etiqueta es, y que el archivo se escribe después |
| `domain_and_state_model.md`, §2 | No hay tipos pendientes | Añadirlos |
| `architecture_blueprint.md`, ADR-004 y componentes de edición y lectura | JAudioTagger solo escribe, y las etiquetas se leen con `MediaMetadataRetriever` | Añadir la etiqueta propia y cómo se lee |
| US-031, RN-02, RN-06, RN-11, Escenarios 4 y 9 y limitaciones | El archivo no cambia si solo cambia el tipo, que se pierde al reinstalar. Un escaneo no lo cambia, y si algo falla no se guarda | Cambia según RN-04 y RN-05. No se edita aquella historia |
| US-041, RN-03 | Una pista nueva entra como "Sin definir" | Solo si su archivo no tiene la etiqueta. No se edita aquella historia |
| US-029, RN-09 | Una pista que se recupera conserva su tipo | Salvo si está "Sin definir" (RN-04). No se edita aquella historia |
| US-038, RN-06, y US-043, RN-13 | Se rechazan si hay un guardado en curso | No, si solo se está escribiendo un tipo (RN-08). No se editan aquellas historias |
| US-044, Escenario 1, RN-05 y RN-06 | Las pistas nuevas, movidas o renombradas entran "Sin definir" | Entran con el tipo de su etiqueta. No se edita aquella historia |
| `README.md` | No dice dónde se guarda el tipo | Añadirlo y actualizar el avance |
