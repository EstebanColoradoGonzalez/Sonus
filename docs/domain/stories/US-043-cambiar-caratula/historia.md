# Historia de Usuario

**Como** El Oyente,
**Quiero** poner, cambiar o quitar la carátula de una pista o de un álbum entero,
**Para** que mi biblioteca se vea como quiero, también en otras aplicaciones.

## Descripción

Sonus muestra la carátula que trae cada archivo, pero no permite cambiarla. Con esta historia, el Oyente elige una imagen de su teléfono y Sonus la guarda dentro del archivo de audio:

- **De una pista:** en "Editar información", junto con sus etiquetas.
- **De un álbum:** al abrirlo, para todas sus pistas de una vez.

Además, las pistas y los álbumes sin carátula dejan de mostrar una letra: muestran la **imagen de Sonus**, igual para todos. Solo se ve en la pantalla y nunca se guarda en el archivo.

En esta historia, **pista actual** es, como en US-031, la que está en el reproductor. Con la reproducción detenida, ninguna lo es.

---

## Criterios de Aceptación

### Escenario 1: Cambiar la carátula de una pista

- **Dado** que el Oyente está en "Editar información" de una pista editable que no es la actual
- **Cuando** pulsa "Cambiar carátula", elige una imagen y pulsa "Guardar"
- **Entonces** el archivo contiene esa imagen, y Sonus la muestra en todos los lugares sin volver a escanear

### Escenario 2: Vista previa

- **Dado** que el Oyente eligió una imagen para una pista
- **Cuando** vuelve al formulario
- **Entonces** la ve entera, y el archivo no cambia hasta que pulse "Guardar". Si sale, se pregunta "¿Descartar los cambios?"

### Escenario 3: Quitar la carátula de una pista

- **Dado** que una pista tiene carátula
- **Cuando** el Oyente pulsa "Quitar carátula" y guarda
- **Entonces** el archivo queda sin imagen y Sonus muestra la suya

### Escenario 4: Cambiar la carátula de un álbum

- **Dado** que el Oyente está en un álbum
- **Cuando** elige una imagen con "Carátula del álbum" y confirma
- **Entonces** la imagen se guarda en el archivo de cada pista del álbum, se ve el avance y, al terminar, el álbum y sus pistas la muestran

### Escenario 5: Quitar la carátula de un álbum

- **Dado** que al menos una pista del álbum tiene carátula
- **Cuando** el Oyente elige "Quitar carátula" y confirma
- **Entonces** se quita de los archivos que la tienen, y el álbum muestra la imagen de Sonus

### Escenario 6: Pistas del álbum que no se pueden cambiar

- **Dado** que en el álbum está la pista actual, una no reproducible, una de formato no editable, o una cuyo archivo falla
- **Cuando** el Oyente confirma el cambio
- **Entonces** las demás se guardan, esas quedan como estaban, y al terminar se ve cuáles son y por qué

### Escenario 7: Detener el cambio de un álbum

- **Dado** que se está cambiando la carátula de un álbum
- **Cuando** el Oyente pulsa "Detener"
- **Entonces** se termina el archivo en curso y no se tocan los siguientes. Los ya guardados conservan la imagen nueva, y se dice cuántos fueron

### Escenario 8: La pista actual

- **Dado** que la pista del formulario es la actual
- **Cuando** el Oyente cambia su carátula y pulsa "Guardar"
- **Entonces** no se guarda nada, el formulario conserva la imagen elegida y muestra el mensaje actual de pista en el reproductor (US-031, Escenario 8)

### Escenario 9: La imagen no sirve

- **Dado** que el Oyente está eligiendo una imagen
- **Cuando** elige una que no se puede abrir, o cierra el selector sin elegir
- **Entonces** todo queda como estaba. Si la imagen no se puede abrir, ve "No se pudo abrir la imagen. Elige otra."

### Escenario 10: Falla al guardar una pista

- **Dado** que el Oyente guarda una carátula nueva, sola o con etiquetas
- **Cuando** el archivo no se puede escribir
- **Entonces** el archivo y la biblioteca quedan como estaban, y el formulario conserva lo hecho y muestra el mensaje de la causa (US-031, Escenario 10)

### Escenario 11: Sonus se cierra durante el cambio de un álbum

- **Dado** que se está cambiando la carátula de un álbum
- **Cuando** Android cierra Sonus
- **Entonces** al volver a abrirlo, cada archivo se puede reproducir y tiene la imagen anterior o la nueva, y la biblioteca coincide con los archivos. Los que faltaban no se cambian solos

### Escenario 12: Imagen de Sonus

- **Dado** que una pista no tiene carátula, o no se puede leer
- **Cuando** el Oyente la ve en la biblioteca, en una playlist, en "Cola", en el mini-reproductor o en la pantalla de reproducción completa
- **Entonces** ve la imagen de Sonus, sin letras. Lo mismo ocurre con un álbum sin carátula y con "Sin álbum"

---

## Reglas de Negocio

- **RN-01 [Origen]:** La imagen sale del teléfono, con el selector de Android. No se busca en Internet, y Sonus no pide permiso para ver las fotos: solo recibe la elegida. El original no se modifica.
- **RN-02 [Imagen completa]:** No se recorta. Si no es cuadrada, se ve como dice US-040: con el centro en las filas y entera en la pantalla completa.
- **RN-03 [Tamaño]:** Se guarda en JPEG, con 1500 píxeles como máximo en su lado mayor y hasta 1 MB. Si aún pesa más, baja la calidad y después el tamaño hasta cumplirlo. Una imagen más pequeña no se amplía. Lo transparente pasa a blanco.
- **RN-04 [Orientación y privacidad]:** Se guarda derecha, como se ve en la galería, y sin los datos de la foto: ni lugar, ni fecha, ni cámara.
- **RN-05 [Una sola imagen]:** La nueva sustituye a todas las que traiga el archivo, también a la contraportada, y "Quitar carátula" las quita todas. Así todas las aplicaciones muestran la misma.
- **RN-06 [Lo demás no cambia]:** El audio y las demás etiquetas quedan intactos (US-031, RN-02).
- **RN-07 [Una pista, todo o nada]:** Carátula, etiquetas y tipo se guardan juntos o no se guarda nada. Rigen las comprobaciones de US-031 (RN-12) y sus formatos: MP3, M4A, FLAC y OGG Vorbis (RN-14).
- **RN-08 [Pistas del álbum]:** Son las que se ven dentro de él. Una búsqueda activa no las reduce. Las que están sin definir no se ven en el álbum (US-041), así que no cambian.
- **RN-09 [Álbum, archivo por archivo]:** Cada archivo se guarda entero o queda como estaba. Un fallo no detiene los demás ni deshace los guardados.
- **RN-10 ["Sin álbum"]:** No ofrece cambiar la carátula: sus pistas no tienen relación entre sí.
- **RN-11 [Pista actual en un álbum]:** No se cambia aunque esté en pausa o con la cola terminada. La que lo es al confirmar queda fuera, aunque después deje de serlo; si otra pasa a serlo antes de que le llegue el turno, tampoco se cambia. Si es la primera del álbum y tiene carátula, el álbum sigue mostrando la suya (US-040, RN-02) hasta que el Oyente repita el cambio.
- **RN-12 [La reproducción no se corta]:** Si la cola llega a una pista que se está guardando, el reproductor la espera (US-031, RN-09).
- **RN-13 [Un trabajo a la vez]:** Si hay un escaneo o un guardado en curso al confirmar, no se empieza y se ve "Espera a que termine el escaneo o el guardado para cambiar la carátula". Un escaneo pedido durante el cambio espera a que termine el álbum. Con US-044, esto solo se aplica al escaneo manual.
- **RN-14 [Sin restos]:** Ni la imagen elegida ni las copias del archivo quedan guardadas en Sonus al terminar, cancelar o recuperarse de un cierre ([RNF-08]). Mientras tanto puede haber copias temporales. Si Android cierra Sonus con el formulario abierto y se recupera, también se recupera la imagen elegida; si no, su copia se borra al abrir.
- **RN-15 [Imagen de Sonus]:** Es una sola, incluida en la aplicación. No se escribe en ningún archivo ni cuenta como carátula (Invariante 4). Mientras una carátula carga se sigue viendo el recuadro vacío.
- **RN-16 [Salir durante el cambio de un álbum]:** Continúa con la pantalla apagada o con otra aplicación delante, mientras Android no cierre Sonus. El resultado se ve al volver.

---

## Interfaz

Boceto: [043.preview.txt](./043.preview.txt).

**"Editar información":** la carátula va encima de "Título", entera, con "Cambiar carátula" y, si hay una, "Quitar carátula". En un formato no editable se ve sin botones.

**Vista del álbum:** botón "Carátula del álbum", junto a "Reproducir en aleatorio". Abre un menú con "Elegir imagen" y, si alguna pista tiene carátula, "Quitar carátula". No está en "Sin álbum".

| Caso | Texto | Dónde |
|---|---|---|
| Confirmar cambio | Título: "¿Cambiar la carátula de {N} pistas?" Texto: "Se modificarán sus archivos. No se puede deshacer." Botones: "Cambiar" y "Cancelar" | Diálogo, con la imagen elegida |
| Confirmar que se quita | "¿Quitar la carátula de {N} pistas?", con el mismo texto y "Quitar" y "Cancelar" | Diálogo |
| La pista actual está en el álbum | "«{título}» está en el reproductor y no cambiará." | Se añade al diálogo |
| Avance | "Guardando {n} de {N}…" y "Detener" | Diálogo que no se cierra tocando fuera ni volviendo atrás |
| Todas cambiadas | "Carátula del álbum cambiada" o "Carátula del álbum quitada" | Aviso |
| Algunas no | Título: "Se cambiaron {n} de {N} pistas". Debajo, cada pista con su motivo, y "Entendido" | Diálogo |
| Detenido | El mismo diálogo. Las pendientes salen como "No se llegó a cambiar". Si ya no quedaba ninguna, se ve el resultado normal | Diálogo |
| Ninguna se puede cambiar | "Ninguna pista de este álbum se puede cambiar ahora" | Aviso, al pulsar "Elegir imagen" o "Quitar carátula". Cada opción cuenta las suyas |
| Escaneo o guardado en curso | El de la RN-13 | Aviso, al confirmar. El diálogo se cierra |
| Imagen no válida | "No se pudo abrir la imagen. Elige otra." | Aviso |
| Éxito en una pista | "Cambios guardados" (actual) | Aviso |

- **{N} en la confirmación:** las pistas que se pueden cambiar en ese momento. No cuentan la actual, las no reproducibles, las de formato no editable ni, al quitar, las que no tienen carátula.
- **{N} en el avance y en el resultado:** el mismo de la confirmación, aunque alguna deje de poder cambiarse. Si hay pistas excluidas, el resultado es el diálogo de "Algunas no". En la lista final se añaden las que no entraban en la cuenta, salvo las que no tenían carátula al quitarla.
- **Una sola pista:** "¿Cambiar la carátula de 1 pista?", y así en los demás textos.
- **Motivos:** "Está en el reproductor", "No se puede reproducir", "Su formato no lo permite", "Sin permiso en su carpeta", "Sin espacio suficiente", "Ya no está en tu biblioteca" y "No se pudo guardar".
- **Imagen de Sonus:** basada en el logotipo, legible en tamaño de fila y en grande, y en los temas claro y oscuro. El lector de pantalla no la anuncia.
- **Giro:** conserva la imagen elegida, el diálogo y el avance.

---

## Alcance y Continuidad

**Extiende:** "Editar información" (US-031), la vista del álbum (US-010) y las carátulas (US-040).

**Depende de:** US-041, que define qué pistas se ven en un álbum.

**Fuera de alcance:**

- Recortar, girar o ajustar la imagen
- Hacer una foto con la cámara
- Imágenes de artistas, géneros y playlists
- Cambiar la carátula desde el reproductor, "Cola" o una playlist
- La notificación y la pantalla de bloqueo: muestran la carátula nueva la próxima vez que suene la pista y, sin carátula, siguen sin imagen
- Elegir otra imagen por defecto

**Historias relacionadas:** US-025, US-031, US-038 y US-040, ya implementadas. US-041 y US-044, pendientes.

**Referencias:** EPIC-08, Release 1.2 | [RF-02], [RF-04] | [RNF-03], [RNF-06], [RNF-08] | CT-01, CT-03, CT-05, CT-08 a CT-10 | Invariantes 1, 3 y 4, Restricción 3 | `[F-5]`, ADR-003, ADR-004, ADR-009 | `TRG-META-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Escribir etiquetas (`TagWriterDataSourceImpl`, JAudioTagger) | Existe, sin carátula | Extender a la imagen |
| Guardar con copia y recuperarse de un cierre (`TagEditTransaction`, `TagEditJournal`) | Existe, para una pista | Reutilizar por cada archivo |
| Comprobaciones y reserva del archivo (`MetadataEditorImpl`) | Existe, para una pista | Reutilizar |
| Turno de escritura (`LibraryWriteLock`) | Existe | Mantenerlo durante todo el álbum |
| Leer y mostrar la carátula (`ArtworkRepositoryImpl`, `ArtworkImage`) | Existe. Se identifica por el archivo y su fecha, así que se renueva al guardar | Reutilizar |
| Inicial sin carátula (`ArtworkInitial`) | Existe en `:core:ui` | Sustituir por la imagen de Sonus |
| Logotipo (`logo.png`) | Existe en `:app`, que `:core:ui` no puede usar | Preparar la imagen por defecto |
| Selector de imágenes y preparación de la imagen | No existen | Construir |

**Avisos para el desarrollo:**

- Conviene empezar por una prueba de concepto en Android: que JAudioTagger escriba y quite la imagen en los cuatro formatos, y que `MediaMetadataRetriever` la lea después, sobre todo en OGG. Si algún formato no cumple, hay que consultarlo con el PO.
- Un MP3 con una carátula de 9 MB dejó de mostrar sus etiquetas en Android (US-040). De ahí el límite de la RN-03.
- `LibraryWriteLock` no se puede pedir dos veces a la vez: guardar un álbum no puede llamar a la edición de una pista tal como está.
- Conviene avanzar en este orden: imagen de Sonus, carátula de una pista y carátula de un álbum.
- El selector puede cerrar la pantalla de Sonus en teléfonos con poca memoria: lo escrito en el formulario debe sobrevivir.

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `system_definition_document.md` §2.2, acciones del Oyente | Las etiquetas que se modifican no incluyen la carátula | La incluyen |
| `system_definition_document.md` §4.1, Persistencia de metadatos modificados | Si falla, nada cambia | En un álbum, vale para cada archivo (RN-09) |
| `system_definition_document.md`, Invariante 4 | "Si no tiene carátula, se muestra sin carátula" | Se muestra la imagen de Sonus, que no se guarda ni cuenta como carátula (RN-15) |
| `requirements_specification.md`, [RF-04] | Modifica etiquetas de una pista | También la carátula, de una pista o de un álbum |
| `interfaces_contract.md`, `TRG-META-01` y `TagField` | Solo textos y números, de una pista | Añadir la carátula y la orden para un álbum, con su avance y su resultado por pista |
| `interfaces_contract.md` §4.1 y §4.2 | Una edición a la vez, de un archivo | Añadir la del álbum: ocupa el turno hasta terminar y se puede detener |
| `interfaces_contract.md` §3.2, errores de edición | Solo hablan de etiquetas. No hay error de imagen | Incluyen la carátula. Añadir el de imagen no válida |
| `domain_and_state_model.md`, `[F-5]` | Las carátulas solo se leen | También se escriben, con los límites de las RN-03 a RN-05 |
| `architecture_blueprint.md`, ADR-004, ADR-009 y `ArtworkImage` | Escritura sin carátula. Sin ella se ve la inicial | Añadir la escritura, y la imagen de Sonus en lugar de la inicial |
| US-040, RN-01 a RN-03, RN-07, RN-09 y Escenarios 5 a 7 y 9 | Sin carátula se ve la inicial o "♪" | Se ve la imagen de Sonus. No se edita aquella historia |
| US-040, RN-05 | No hay copias de imágenes, ni temporales | Las hay solo mientras se guarda (RN-14). No se edita aquella historia |
| US-031, RN-02 | La carátula queda intacta | Salvo que el Oyente la cambie. No se edita aquella historia |
| `README.md`, avance | — | Actualizarlo |
