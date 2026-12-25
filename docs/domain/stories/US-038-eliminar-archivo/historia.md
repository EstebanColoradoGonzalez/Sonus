# Historia de Usuario

**Como** El Oyente,
**Quiero** borrar de mi dispositivo los archivos de audio que ya no quiero,
**Para** depurar mi colección y liberar espacio sin salir de Sonus.

## Descripción

Hoy, para borrar un archivo de audio hay que usar otra aplicación y volver a escanear. Con esta historia, el menú "⋮" de cada pista de la biblioteca tiene la opción "Eliminar del dispositivo". Sonus pide confirmación, porque el archivo no se puede recuperar.

Al confirmar se borra el archivo, y la pista sale de la biblioteca, de las playlists y de la cola.

En esta historia, **pista actual** es la que muestra el reproductor, en cualquier estado de la sesión, también detenida o con la cola terminada.

---

## Criterios de Aceptación

En los ejemplos, "Intro" es una pista cuyo archivo se llama `01 - Intro.mp3`. Salvo que se indique otra cosa, no es la pista actual.

### Escenario 1: Eliminar un archivo

- **Dado** que "Intro" está en la biblioteca
- **Cuando** el Oyente pulsa su botón "⋮", elige "Eliminar del dispositivo" y confirma con "Eliminar"
- **Entonces** el archivo se borra del dispositivo, el diálogo se cierra, la pista desaparece de la lista sin volver a escanear y aparece el aviso "Archivo eliminado"

### Escenario 2: Confirmación

- **Dado** que el Oyente abrió el menú de "Intro"
- **Cuando** elige "Eliminar del dispositivo"
- **Entonces** no se borra nada todavía, y se abre un diálogo con el título "Eliminar «Intro»", el nombre `01 - Intro.mp3` y un mensaje según las playlists en las que está:

| Playlists | Mensaje |
|---|---|
| 0 | "El archivo se borrará de tu dispositivo. Esta acción no se puede deshacer." |
| 1 | "El archivo se borrará de tu dispositivo y saldrá de 1 playlist. Esta acción no se puede deshacer." |
| 3 | "El archivo se borrará de tu dispositivo y saldrá de 3 playlists. Esta acción no se puede deshacer." |

### Escenario 3: Cancelar

- **Dado** que el diálogo de confirmación está abierto
- **Cuando** el Oyente pulsa "Cancelar", vuelve atrás o toca fuera del diálogo
- **Entonces** el diálogo se cierra sin aviso, y no cambian el archivo, la biblioteca, las playlists ni la cola

### Escenario 4: La pista sale de todos los lugares

- **Dado** que "Intro" está en dos playlists y es la única pista de su artista, de su álbum y de su género
- **Cuando** el Oyente la elimina
- **Entonces** sale de las dos playlists, que conservan sus demás pistas en el mismo orden, y su artista, su álbum y su género desaparecen de la biblioteca. Una playlist que queda sin pistas no se elimina

### Escenario 5: Está en la cola, pero no es la actual

- **Dado** que suena otra pista e "Intro" está dos veces en la cola
- **Cuando** el Oyente la elimina
- **Entonces** salen de la cola las dos copias, y la pista actual sigue sonando sin cortes, en la misma posición y con los mismos modos de aleatorio y repetición

### Escenario 6: Es la pista actual

- **Dado** que "Intro" es la pista actual y la cola tiene después otra pista reproducible
- **Cuando** el Oyente la elimina
- **Entonces** la siguiente pasa a ser la actual, desde su punto de inicio, y el estado de la sesión queda así:

| Estado con "Intro" | Estado con la siguiente |
|---|---|
| Sonando | Suena en menos de 1 segundo desde que "Intro" sale de la cola |
| En pausa | En pausa |
| Detenida, o con la cola terminada | Detenida |
| Interrumpida, por ejemplo por una llamada | Interrumpida. Al recuperar el audio, suena la siguiente |

### Escenario 7: Es la única pista de la cola

- **Dado** que todas las posiciones de la cola son de "Intro"
- **Cuando** el Oyente la elimina, en cualquier estado y modo de repetición
- **Entonces** el sonido se detiene, la sesión se cierra y los controles del sistema se retiran

### Escenario 8: Pista "No reproducible"

- **Dado** que una pista se muestra como "No reproducible"
- **Cuando** el Oyente pulsa su botón "⋮"
- **Entonces** puede eliminarla igual que a las demás. Fuera de una playlist, "Eliminar del dispositivo" es la única opción del menú

### Escenario 9: El archivo ya no existía

- **Dado** que otra aplicación borró el archivo y Sonus no ha vuelto a escanear
- **Cuando** el Oyente confirma la eliminación
- **Entonces** el diálogo se cierra, la pista sale de todos los lugares, como en los escenarios 4 a 7, y aparece el aviso "Esta pista ya no está en tu biblioteca"

### Escenario 10: No se puede eliminar

- **Dado** que el diálogo de confirmación está abierto
- **Cuando** el Oyente pulsa "Eliminar" y el archivo no se puede borrar
- **Entonces** el diálogo sigue abierto con el mensaje de la causa (ver Interfaz). No cambian el archivo, la biblioteca, las playlists, la cola ni lo que suena. Desde ahí puede reintentar o cancelar

### Escenario 11: El archivo se borra, pero falla la biblioteca

- **Dado** que el Oyente confirmó y el archivo ya se borró
- **Cuando** falla el guardado del cambio en la biblioteca
- **Entonces** el diálogo sigue abierto con "El archivo se borró, pero no se pudo actualizar la biblioteca. Inténtalo de nuevo". La pista sigue en la biblioteca, las playlists y la cola y, si es la actual, no se interrumpe. Al reintentar se aplica el Escenario 9. Si el Oyente cancela, se trata como cualquier archivo ausente (US-029) y sale con el siguiente escaneo

### Escenario 12: El cambio se conserva

- **Dado** que el Oyente eliminó un archivo
- **Cuando** cierra y abre Sonus, o escanea la biblioteca
- **Entonces** la pista no vuelve a aparecer en la biblioteca, las playlists ni la cola restaurada

---

## Reglas de Negocio

- **RN-01 [Siempre con confirmación]:** Ningún archivo se borra sin que el Oyente lo confirme en el diálogo (Invariante 5). Una orden sin confirmación se rechaza y no cambia nada.
- **RN-02 [Dónde se ofrece]:** En el menú "⋮" de toda pista visible en la biblioteca, también en búsquedas y dentro de una playlist, sea o no reproducible.
- **RN-03 [Qué se borra]:** El archivo y todo lo que Sonus guarda de esa pista: su registro, sus lugares en playlists y cola, y su punto de escucha. También el artista, el álbum y el género que queden sin pistas. No se borran carpetas, playlists ni otros archivos.
- **RN-04 [Una por vez]:** Cada confirmación elimina una pista. Pulsar "Eliminar" varias veces seguidas la elimina una sola vez, con un solo aviso. Mientras se elimina, el diálogo no responde y no se puede cerrar.
- **RN-05 [Primero el archivo]:** La biblioteca, las playlists y la cola solo cambian después de borrar el archivo o de comprobar que ya no existe. Hasta entonces, la pista actual sigue sonando.
- **RN-06 [Orden de las comprobaciones]:** Se comprueba, en este orden: que la pista siga en la biblioteca, que no haya un escaneo ni un guardado en curso, que haya permiso, y que el archivo exista y se pueda borrar. Solo se informa del primer problema.
- **RN-07 [Archivo ausente]:** El archivo se da por ausente solo si su carpeta se puede consultar (US-029, RN-03). Si no responde, por ejemplo con la tarjeta de memoria retirada, es "Otro fallo" y no se quita nada.
- **RN-08 [La pista ya salió de la biblioteca]:** Si un escaneo la quitó con el diálogo abierto, al confirmar no se borra ningún archivo, el diálogo se cierra y aparece "Esta pista ya no está en tu biblioteca". Si solo dejó de verse porque el reproductor no encontró su archivo (US-029, Escenario 2), rige el Escenario 9.
- **RN-09 [Efecto en la cola]:** Salen todas las copias de la pista, de los dos órdenes. Las demás conservan su orden relativo y los modos no cambian. Si es la actual, rigen las reglas de quitarla de la cola (US-021, RN-05 a RN-09), sin elegir otra copia de la misma pista ni guardar su punto de escucha. No aparece "Quitada de la cola" ni un aviso de pista omitida.
- **RN-10 [Sesión sin abrir]:** Si no hay sesión pero queda una guardada, la pista también sale de ella, y se restaura según US-030 (RN-06). El resultado es el mismo si se elimina mientras la sesión se restaura.
- **RN-11 [Sin deshacer]:** No hay papelera ni opción de deshacer.
- **RN-12 [Cierre a mitad]:** Si Android cierra Sonus después de borrar el archivo y antes de actualizar la biblioteca, la pista sale con el siguiente escaneo. Hasta entonces se trata como cualquier archivo ausente (US-029).
- **RN-13 [Número de playlists]:** Es el número de playlists que contienen la pista al abrir el diálogo.
- **RN-14 [Sin datos de comportamiento]:** No se registra qué archivos se eliminaron ni cuándo ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [038.preview.txt](./038.preview.txt).

**Menú "⋮" de la pista:** añade "Eliminar del dispositivo" como última opción; dentro de una playlist, después de "Quitar de la playlist".

**Diálogo de confirmación:**

| Elemento | Detalle |
|---|---|
| Título | "Eliminar «{título}»", completo aunque ocupe varias líneas. Si falta, "Eliminar «Sin título»" |
| Nombre del archivo | Debajo del título, completo y con su extensión. Si no se puede leer, no se muestra y se puede continuar |
| Mensaje | Según el número de playlists (Escenario 2) |
| "Cancelar" | Cierra sin eliminar |
| "Eliminar" | Borra el archivo |

**Mensajes:**

| Caso | Texto | Dónde |
|---|---|---|
| Éxito | "Archivo eliminado" | Aviso en la biblioteca |
| Archivo o pista ausente | "Esta pista ya no está en tu biblioteca" (ya existe) | Aviso en la biblioteca |
| Escaneo o guardado en curso | "Espera a que termine el escaneo o el guardado para eliminar" | Diálogo |
| Sin permiso | "Sonus no tiene permiso para eliminar este archivo. Quita su carpeta fuente y vuelve a agregarla" | Diálogo |
| Otro fallo | "No se pudo eliminar el archivo. Inténtalo de nuevo" | Diálogo |
| Falla la biblioteca | "El archivo se borró, pero no se pudo actualizar la biblioteca. Inténtalo de nuevo" | Diálogo |

El mensaje de error del diálogo desaparece al volver a pulsar "Eliminar".

**Estados:**

- **Carga:** el diálogo se abre en menos de 500 ms. Al eliminar, el botón dice "Eliminando…" hasta que termina.
- **Vista que queda vacía:** "No hay pistas en esta vista." o, en una playlist, "Esta playlist no tiene pistas. Añádelas desde el menú «⋮» de cada pista." (ya existen). En una búsqueda, "No se encontraron pistas."; si era la última pista de la biblioteca, "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar." (ya existen).
- **Desplazamiento y búsqueda:** la lista no vuelve al principio, y se conservan la búsqueda y el orden.
- **Giro de la pantalla:** conserva el diálogo y el mensaje de error. Si se estaba eliminando, termina y se aplica una sola vez.

---

## Alcance y Continuidad

**Extiende:** el menú "⋮" de la pista (US-020, US-031, US-034 y US-035) y las reglas de la cola de US-021.

**Fuera de alcance:**

- Eliminar varias pistas, un álbum o una carpeta a la vez
- Eliminar desde el reproductor o "Cola"
- Papelera o deshacer
- Recuperar el permiso de una carpeta sin quitarla (US-005)
- Cambiar qué pasa con lo que suena cuando una pista sale por un escaneo o al quitar su carpeta (US-021, RN-11)

**Limitación conocida:** si dos carpetas fuente se solapan (US-005), el mismo archivo puede aparecer como dos pistas. Al eliminar una, la otra queda sin archivo y sale con el siguiente escaneo.

**Historias relacionadas:** US-005, US-008, US-020, US-021, US-029, US-030, US-031, US-034, US-035 y US-037, ya implementadas.

**Referencias:** EPIC-06, Release 1.2 | [RF-06] | [RNF-01], [RNF-03], [RNF-07] | CT-02, CT-04, CT-05, CT-07, CT-08, CT-10 | SDD §1.3 (Ciclo de Eliminación de Archivo), Invariantes 2, 3, 5 y 6 | ADR-003 | `TRG-FILE-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Orden de eliminar, `DeleteFileUseCase`, `FileSystemGateway` y error `ConfirmationRequired` | Solo en los documentos | Construir |
| Borrar un archivo por SAF | No existe. `AudioFileDataSource` lee y sobrescribe | Construir |
| Nombre del archivo | No se lee ni se guarda | Leer al abrir el diálogo |
| Saber si el archivo falta (`SafDataSource.isMissing`) y si hay permiso de escritura (`SafPermissionGateway.hasWritePermission`) | Existen | Reutilizar |
| Borrado en cascada de playlists, cola y punto de escucha al borrar un `Track` | Existe en el esquema | Reutilizar: no hace falta migración |
| Borrar una sola pista (`TrackDao`) | No existe. Solo borra las que faltan tras un escaneo, o todas | Construir |
| Purga de artistas, álbumes y géneros vacíos (`CatalogSynchronizer`) y lugar de la sesión guardada (`SessionPointerKeeper`) | Existen | Reutilizar |
| Turno con el escaneo y la edición (`LibraryWriteLock`) | Existe | Reutilizar |
| Quitar de la cola cargada (`TrackRemovalCoordinator`) | Existe, un lugar por vez y pedido desde "Cola" | Extender a todas las copias de una pista |
| Pista purgada mientras hay sesión (`LoadedQueue`) | El motor la conserva y sigue sonando | Sacarla también del motor en esta historia |
| Menú de la pista (`TrackRow`, `TrackOptionsMenu`) | Existe. Las "No reproducible" solo lo tienen dentro de una playlist | Extender |
| Diálogo de confirmación (`DeletePlaylistDialog`, `DeletePlaylistViewModel`) | Existe para playlists | Tomar como modelo |

**Avisos para el desarrollo:**

- `TrackFileReservation.reserve` rechaza la pista actual, y aquí sí se puede eliminar (Escenario 6).
- El reproductor puede tener abierto el archivo que se borra, o el de la siguiente. Por confirmar con SAF: que se pueda borrar así, y que la actual siga sonando hasta salir de la cola (RN-05).
- `TrackRemovalCoordinator` usa la cola guardada para elegir la siguiente. Si la cascada quita antes la pista, ya no la encuentra.
- Una edición interrumpida de la misma pista (US-031) puede tener copias pendientes: no deben quedar ni volver a crear el archivo.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md` §3.2, `ERR_FILE_UNAVAILABLE` | Si el archivo no existe, la pista pasa a `MISSING` y se ofrece volver a escanear | Al eliminar, se purga en ese momento, como dice `TRG-FILE-01` (Escenario 9) |
| `interfaces_contract.md`, `TRG-FILE-01` | Solo prevé `ConfirmationRequired`, `PermissionRevoked` y `FileUnavailable` | También la pista fuera del catálogo, el escaneo en curso, otro fallo al borrar y el fallo de la biblioteca tras borrar (RN-06, Escenario 11) |
| `interfaces_contract.md`, `TRG-FILE-01` | Si la pista está en la cola, el motor salta a la siguiente | Solo si es la actual, y conserva el estado de la sesión. Con otra pista, lo que suena no cambia (Escenarios 5 a 7) |
| `interfaces_contract.md`, `TRG-QUEUE-02` | Si la pista actual sale de la biblioteca, sigue sonando | No rige cuando el Oyente elimina el archivo (RN-09) |
| `interfaces_contract.md` §3.2, `ERR_SCAN_IN_PROGRESS`, `ERR_ENTITY_NOT_FOUND` y `ERR_STORAGE_IO` | No mencionan la eliminación. El último se reintenta una vez | También se dan al eliminar, y se informa al primer fallo (Escenario 10) |
| `domain_and_state_model.md` §5.2 | Eliminar parte de `AVAILABLE` o `UNSUPPORTED`, sin prever que el archivo falte | Se añade ese caso, también desde `MISSING`, con destino *(purgado)* (Escenario 9, RN-08) |
| `domain_and_state_model.md` §3, "Purga de la pista actual" | Si ninguna la sigue, el puntero pasa a la primera de la cola | Al eliminar con la sesión abierta, pasa a la reproducible anterior más cercana, con la cola terminada (RN-09; US-021, RN-07) |
| `interfaces_contract.md` §3.2, `ERR_PERMISSION_REVOKED` | Pide volver a conceder el permiso desde la configuración | El mensaje pide quitar la carpeta y volver a agregarla, como en US-031 |
| `domain_and_state_model.md` §6.2 | La purga de huérfanos ocurre tras escanear, editar o quitar una carpeta | También tras eliminar un archivo (RN-03) |
| `interfaces_contract.md`, `TRG-PLST-03`; US-029, Interfaz; US-035, Escenarios 3 y 5 | La pista "No reproducible" no tiene menú, o solo dentro de una playlist y para quitarla | Lo tiene en toda la biblioteca, con esta opción (Escenario 8). No se editan aquellas historias |
