# Historia de Usuario

**Como** El Oyente,
**Quiero** corregir la información de una pista desde Sonus,
**Para** mantener ordenada mi biblioteca sin depender de un computador.

## Descripción

Sonus organiza la biblioteca con las etiquetas de los archivos, que a menudo faltan o están mal. Esta historia permite corregirlas desde la biblioteca: el cambio se escribe en el archivo y la pista pasa a su nuevo lugar. También permite indicar si una pista es música o podcast, lo que da efecto visible a las pestañas "Música" y "Podcasts" y a la reanudación de podcasts (US-024).

En esta historia:

- **Etiquetas:** título, artista, álbum, género, número de pista y año. Se guardan en el archivo.
- **Tipo:** música, podcast o sin definir. Se guarda solo en Sonus.
- **Pista actual:** la que muestra el reproductor mientras se prepara, suena, está en pausa o interrumpida, o con la cola terminada. Si la reproducción está detenida, ninguna lo es: detener suelta el archivo.

**Limitaciones conocidas:**

- El tipo se pierde al quitar la carpeta fuente o reinstalar Sonus, y otras aplicaciones no lo ven. Recuperar un permiso retirado exige quitar la carpeta y agregarla de nuevo, así que también lo pierde.
- Sonus identifica un álbum por su nombre y el artista de la pista. Cambiar el artista de una sola pista la separa de su álbum: aparece otro con el mismo nombre.

---

## Criterios de Aceptación

### Escenario 1: Corregir las etiquetas de una pista

- **Dado** que una pista disponible en un formato editable no es la actual
- **Cuando** el Oyente abre "Editar información", cambia una o varias etiquetas y pulsa "Guardar"
- **Entonces** el formulario se cierra, aparece "Cambios guardados", el archivo contiene los valores nuevos y la biblioteca los muestra sin volver a escanear

### Escenario 2: La biblioteca se reorganiza

- **Dado** que una pista es la única de su artista, de su álbum y de su género
- **Cuando** el Oyente cambia los tres y guarda
- **Entonces** la pista aparece en los nuevos, que se crean si no existían, y los anteriores desaparecen de la biblioteca

### Escenario 3: Borrar una etiqueta

- **Dado** que una pista tiene un valor en una etiqueta
- **Cuando** el Oyente deja el campo vacío o solo con espacios, y guarda
- **Entonces** la etiqueta se elimina del archivo y la biblioteca muestra "Sin título", "Sin artista", "Sin álbum" o "Sin género"; el número y el año quedan vacíos

### Escenario 4: Marcar una pista como podcast

- **Dado** que una pista tiene el tipo sin definir
- **Cuando** el Oyente elige "Podcast" y guarda
- **Entonces** la pista aparece en la pestaña "Podcasts", se le aplican las reglas de reanudación de US-024 y su archivo no cambia

### Escenario 5: Una pista deja de ser podcast

- **Dado** que un podcast tiene un punto de escucha
- **Cuando** el Oyente cambia su tipo a "Música" o "Sin definir" y guarda
- **Entonces** sale de "Podcasts" y su punto de escucha se borra: si vuelve a marcarla como podcast, empieza desde 0:00, salvo que sea la pista actual (RN-13)

### Escenario 6: Datos no válidos

- **Dado** que el formulario está abierto
- **Cuando** el Oyente escribe un número de pista o un año fuera de los límites de la RN-04
- **Entonces** el campo muestra su mensaje de error y "Guardar" está desactivado hasta que lo corrija o lo vacíe

### Escenario 7: Salir sin guardar

- **Dado** que el formulario está abierto
- **Cuando** el Oyente vuelve atrás
- **Entonces** si no hay cambios, el formulario se cierra; si los hay, se pregunta "¿Descartar los cambios?": "Descartar" lo cierra sin guardar nada y "Seguir editando" conserva lo escrito

### Escenario 8: La pista actual

- **Dado** que la pista del formulario es la actual al pulsar "Guardar"
- **Cuando** hay cambios en sus etiquetas
- **Entonces** no se guarda nada, ni siquiera el tipo, la reproducción sigue igual, el formulario conserva lo escrito y muestra "Esta pista está en el reproductor. Cambia de pista o detén la reproducción para guardar". Si solo cambió el tipo, se guarda

### Escenario 9: Formato que no permite editar etiquetas

- **Dado** que el archivo no está en uno de los formatos editables de la RN-14
- **Cuando** el Oyente abre "Editar información"
- **Entonces** las etiquetas se ven pero no se pueden cambiar, aparece "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo" y el tipo sí se puede cambiar y guardar

### Escenario 10: Falla la escritura

- **Dado** que el Oyente pulsó "Guardar" con cambios en las etiquetas
- **Cuando** el archivo no se puede escribir, por falta de permiso, de espacio u otra causa
- **Entonces** el archivo y la biblioteca quedan como estaban, y el formulario conserva lo escrito y muestra el mensaje de la causa (ver Interfaz)

### Escenario 11: El archivo o la pista ya no están

- **Dado** que el formulario está abierto
- **Cuando** el Oyente guarda y la pista salió de la biblioteca, o hay cambios en las etiquetas y el archivo ya no existe
- **Entonces** el formulario se cierra, no se guarda nada y aparece "Esta pista ya no está en tu biblioteca"; la pista no se ve en la biblioteca

### Escenario 12: Hay un escaneo en curso

- **Dado** que Sonus empezó a escanear con el formulario abierto
- **Cuando** se pide guardar antes de que termine, por ejemplo con un toque hecho justo antes de que aparezca la capa de progreso (US-009)
- **Entonces** no se guarda nada, y el formulario conserva lo escrito y muestra "Espera a que termine el escaneo para guardar"

### Escenario 13: Sonus se cierra mientras guarda

- **Dado** que se están escribiendo las etiquetas
- **Cuando** Android cierra Sonus antes de terminar
- **Entonces** al volver a abrir Sonus, el archivo se puede reproducir y contiene todos los valores anteriores o todos los nuevos, y la biblioteca muestra los mismos que el archivo. Si se guardaba también el tipo, corresponde al mismo momento que las etiquetas

### Escenario 14: El tipo se conserva al escanear

- **Dado** que el Oyente marcó una pista como podcast
- **Cuando** otra aplicación cambia su archivo y Sonus vuelve a escanear
- **Entonces** la biblioteca toma las etiquetas del archivo, y la pista conserva su tipo, su punto de escucha y su fecha de alta

---

## Reglas de Negocio

- **RN-01 [Dónde se ofrece]:** "Editar información" está en el menú "⋮" de las pistas disponibles de la biblioteca, también en los resultados de búsqueda. Se edita una pista a la vez.
- **RN-02 [Solo cambia lo editado]:** En el archivo solo se modifican las etiquetas que el Oyente cambió. Las demás, incluidas la carátula y el artista del álbum, y el audio quedan intactos. Si el número incluye el total ("3/12"), cambiarlo conserva el total y vaciarlo elimina los dos. Si solo cambia el tipo, el archivo no se toca.
- **RN-03 [Textos]:** Se quitan los espacios del principio y del final; el resto se guarda tal como se escribió. Un campo vacío elimina la etiqueta: nunca se escribe "Sin …" (Invariante 4).
- **RN-04 [Números]:** El número de pista va de 1 a 999 y el año, de 1 a 9999, solo con cifras. Los dos pueden quedar vacíos.
- **RN-05 [Cuándo se puede guardar]:** "Guardar" está activo solo si algún valor es distinto del inicial, después de aplicar la RN-03, y todos los cambiados son válidos. Un valor del archivo fuera de los límites de la RN-04 se muestra tal cual y no impide guardar los demás.
- **RN-06 [Todo o nada]:** Las etiquetas y el tipo se guardan juntos. Si algo falla, no cambia nada, ni en el archivo ni en la biblioteca. El archivo nunca queda dañado ni a medias, y no quedan copias de él.
- **RN-07 [La biblioteca refleja el archivo]:** Tras escribir las etiquetas, la biblioteca toma todas las del archivo, también las que otra aplicación hubiera cambiado. El siguiente escaneo no trata ese archivo como modificado.
- **RN-08 [Identidad]:** La pista sigue siendo la misma: conserva su fecha de alta, su lugar en la cola y, si sigue siendo podcast, su punto de escucha. En "Cola" se ve con los datos nuevos.
- **RN-09 [Guardar no afecta a la reproducción]:** Lo que suena no se corta ni se atenúa. Si la cola llega a la pista mientras se guarda, o el Oyente la reproduce, el reproductor espera a que termine y la reproduce: no la omite ni la marca como no reproducible.
- **RN-10 [Un guardado a la vez]:** Mientras se guarda, los campos, "Guardar" y volver atrás no responden. Si se pide un escaneo, empieza cuando termina el guardado.
- **RN-11 [El tipo lo decide el Oyente]:** Sonus nunca deduce el tipo. Un escaneo no lo cambia, aunque el archivo sea distinto, ni cambia la fecha de alta.
- **RN-12 [Orden de las comprobaciones]:** Al guardar se comprueba, en este orden: que la pista siga en la biblioteca, que no haya un escaneo y, si cambian etiquetas, que no sea la pista actual, que haya permiso, que el archivo exista y que se pueda escribir. Solo se informa del primer problema. El archivo se da por ausente solo si su carpeta se puede consultar (US-029, RN-03); si no responde, por ejemplo con la tarjeta de memoria retirada, es "Otro fallo" y la pista no se marca.
- **RN-13 [Tipo de la pista actual]:** Cambiarlo rige desde ese momento y no mueve la posición ni corta el sonido. Si pasa a ser podcast, su punto de escucha se guarda desde entonces con las reglas de US-024; si deja de serlo, se borra y no se vuelve a guardar.
- **RN-14 [Formatos editables]:** MP3, M4A (también M4B), FLAC y OGG con audio Vorbis. Cuenta el contenido del archivo, no su extensión. Opus y los demás no son editables.

---

## Interfaz

Boceto: [031.preview.txt](./031.preview.txt).

**Menú "⋮" de la pista:** se añade "Editar información" después de "Añadir al final de la cola".

**Pantalla "Editar información":** se abre sobre la biblioteca. Al cerrarla, el Oyente vuelve a la misma vista, con su búsqueda y su orden.

| Control | Detalle |
|---|---|
| "Volver" y "Guardar" | En la barra superior |
| "Título", "Artista", "Álbum", "Género" | Texto de una línea. Vacíos si falta la etiqueta, con "Sin título", "Sin artista", "Sin álbum" o "Sin género" como texto de ayuda |
| "Número de pista", "Año" | Teclado numérico |
| "Tipo" | Una opción entre "Música", "Podcast" y "Sin definir" |

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Número no válido | "Escribe un número del 1 al 999" | Bajo el campo |
| Año no válido | "Escribe un año del 1 al 9999" | Bajo el campo |
| Formato no editable | "Este formato no permite editar las etiquetas. Solo puedes cambiar el tipo" | Fijo en el formulario |
| Pista actual | "Esta pista está en el reproductor. Cambia de pista o detén la reproducción para guardar" | Formulario |
| Escaneo en curso | "Espera a que termine el escaneo para guardar" | Formulario |
| Sin permiso | "Sonus no tiene permiso para modificar este archivo. Quita su carpeta fuente y vuelve a agregarla" | Formulario |
| Sin espacio | "No hay espacio suficiente para guardar los cambios" | Formulario |
| Otro fallo | "No se pudieron guardar los cambios. El archivo quedó como estaba" | Formulario |
| Pista ausente | "Esta pista ya no está en tu biblioteca" (ya existe) | Aviso en la biblioteca |
| Éxito | "Cambios guardados" | Aviso en la biblioteca |

El mensaje del formulario desaparece al cambiar un campo o volver a guardar, salvo el de formato.

**Estados:**

- **Vacío:** una pista sin etiquetas muestra los campos vacíos con sus textos de ayuda.
- **Carga:** el formulario se abre en menos de 500 ms. Al guardar, el botón dice "Guardando…" hasta que termina.
- **Vista que queda vacía:** si la pista era la última de la vista, se muestra "No hay pistas en esta vista." (ya existe).
- **Giro de la pantalla:** conserva lo escrito y el guardado en curso.

---

## Alcance y Continuidad

**Extiende:** el menú "⋮" de US-020, el escaneo de US-007 y US-008, y los podcasts de US-024.

**Fuera de alcance:**

- Cambiar o quitar la carátula. Sonus todavía no las muestra (US-040)
- Editar varias pistas a la vez, o renombrar un artista, álbum o género completo
- Editar pistas no reproducibles, o editar desde el reproductor o "Cola"
- Editar el artista del álbum
- Editar etiquetas en formatos distintos de los de la RN-14
- Recuperar el permiso de una carpeta sin quitarla: hoy, agregarla otra vez se rechaza por duplicada (US-005)
- Sugerir valores al escribir y deshacer un cambio guardado

**Historias relacionadas:** US-005, US-008, US-010, US-020, US-024 y US-029, ya implementadas. US-038 y US-040, pendientes.

**Referencias:** EPIC-06, Release 1.2 | [RF-04], [RF-02] | [RNF-01], [RNF-03], [RNF-08] | CT-01, CT-03, CT-04, CT-08, CT-10 | SDD §1.3 (Ciclo de Edición de Metadatos), Invariantes 2, 3, 4 y 6, Restricción 3 | ADR-003, ADR-004 | `TRG-META-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Menú de la pista (`TrackOptionsMenu`) | Existe, solo con las opciones de la cola | Extender |
| Formulario de edición | No existe | Construir |
| Lectura de etiquetas (`Id3DataSourceImpl`) | Existe, con `MediaMetadataRetriever`, que no escribe | Conservar |
| Escritura de etiquetas y su librería | No existe | Construir (ADR-004) |
| Permiso de escritura de la carpeta (`SafPermissionGatewayImpl`) | Se solicita al agregarla. `hasPersistedPermission` solo comprueba la lectura | Comprobar la escritura |
| Crear artista, álbum y género, y purgar los huérfanos | Existe, dentro de `CatalogSynchronizer` | Reutilizar |
| Tipo y fecha de alta al escanear | Si cambia el archivo de una pista disponible, `CatalogSynchronizer.updatedWith` los reemplaza | Corregir (RN-11) |
| Año en la vista de la pista (`TrackView`) | No está, aunque sí en la base de datos | Extender |
| Pestañas "Música" y "Podcasts" | Existen, sin contenido porque todo es `UNKNOWN` | Conservar |
| Punto de escucha (`PlaybackProgressDao.delete`) | Existe | Reutilizar (Escenario 5) |
| "Cola" con datos al día (`observeQueueTracks`) | Existe | Conservar |
| Errores `TagWriteFailed` y `FileUnavailable` | Solo en el contrato | Construir |

**Avisos para el desarrollo:**

- Hay que escribir sobre el mismo archivo, porque su URI es la identidad de la pista. Escribir en él no es atómico: el Escenario 13 exige poder recuperarlo tras un cierre.
- El reproductor puede tener abierto o precargado el archivo de la pista siguiente, no solo el de la actual (RN-09).
- La librería que escribe y `MediaMetadataRetriever`, que lee, pueden interpretar distinto una etiqueta, por ejemplo un género numérico o una fecha completa. Un archivo puede tener ID3v1 e ID3v2 a la vez.
- La fecha de modificación que devuelve SAF después de escribir es la que hay que guardar para cumplir la RN-07.
- La licencia de la librería está por auditar, y ADR-004 pide una prueba de concepto temprana de la escritura: conviene empezar por ella.
- `ScanProgressOverlay` cubre la pantalla y bloquea los toques durante un escaneo: el Escenario 12 es una protección que se prueba con un escaneo simulado.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| SDD §2.2, §3.1 y §3.2, y `requirements_specification.md`, [RF-02], [RF-04] y glosario | El tipo de contenido es una etiqueta del archivo, que se extrae y se escribe en él | Lo asigna el Oyente y se guarda solo en Sonus (RN-11) |
| SDD §2.2 | El Oyente puede modificar la carátula | Queda fuera de esta historia |
| SDD §4.1 (Persistencia de metadatos modificados) e `interfaces_contract.md`, `TRG-META-01`, §3.2 y §4.2 | El cambio se muestra de inmediato y se revierte si falla | El formulario espera con "Guardando…" y la biblioteca cambia al terminar |
| `interfaces_contract.md`, `TRG-META-01` | `NULL` significa a la vez "fijar ausente" y "sin cambio" | Hay que distinguirlos: solo se escribe lo editado (RN-02) y un campo vacío borra la etiqueta (RN-03) |
| `interfaces_contract.md`, `TRG-META-01` y §3.2 | No contempla la pista actual, el escaneo en curso, la falta de espacio ni la pista ausente del catálogo | Escenarios 8, 10, 11 y 12 |
| `interfaces_contract.md`, `TRG-LIB-03` | Solo dice que conservan el tipo y la fecha de alta las pistas marcadas que se recuperan | Los conserva toda pista ya registrada (RN-11) |
| US-029, RN-01 | La siguiente pista suena en menos de 1 segundo | Puede tardar más si se está guardando (RN-09). No se edita aquella |
| `domain_and_state_model.md` §5.2 | Editar reescribe siempre la etiqueta en disco | Si solo cambia el tipo, el archivo no se toca. Si el archivo no existe, la pista pasa a `MISSING` |
| `domain_and_state_model.md` §3, `[F-7]` | El artista del álbum puede diferir del de la pista | El código usa el de la pista para los dos. No se cambia: queda como limitación conocida |
| `architecture_blueprint.md` §3 (`MetadataEditorImpl`, `Id3DataSource`) y ADR-004 | Reversión optimista. El puente a SAF debe garantizar la atomicidad, sin decir cómo | Se documenta lo que se construya, con la recuperación tras un cierre |
