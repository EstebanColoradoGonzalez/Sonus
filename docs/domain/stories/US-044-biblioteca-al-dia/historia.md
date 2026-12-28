# Historia de Usuario

**Como** El Oyente,
**Quiero** que las canciones que llegan a mis carpetas aparezcan solas en Sonus,
**Para** escucharlas enseguida, sin tener que pulsar "Re-escanear biblioteca".

## Descripción

Hoy la biblioteca solo cambia cuando el Oyente pulsa "Re-escanear biblioteca", y entonces un aviso tapa la pantalla. Con esta historia, Sonus se da cuenta de los cambios en las carpetas fuente y actualiza la biblioteca en silencio: añade las pistas nuevas, renueva las que cambiaron y quita las que se borraron.

Lo hace mientras está abierto o sonando y cada vez que se abre. Con Sonus cerrado no trabaja, para no gastar batería. El botón se conserva para cuando el Oyente quiera forzar la revisión.

Como ahora ocurre sin que nadie lo vigile, también se corrige un riesgo: si una carpeta no responde, sus pistas ya no se quitan de la biblioteca ni de las playlists.

En esta historia, **actualización automática** es la que empieza Sonus, y **escaneo manual**, la del botón.

---

## Criterios de Aceptación

### Escenario 1: Llega una canción con Sonus abierto

- **Dado** que Sonus está en pantalla o sonando
- **Cuando** termina de copiarse o descargarse una canción en una carpeta fuente
- **Entonces** aparece en la biblioteca en menos de 10 segundos, en "Todo" y en "Sin definir", sin tocar nada

### Escenario 2: Llega una canción con Sonus cerrado

- **Dado** que Sonus está cerrado, o en segundo plano sin sonar
- **Cuando** llegan canciones y después el Oyente abre Sonus o vuelve a él
- **Entonces** ve enseguida la biblioteca que había, y las canciones nuevas aparecen solas

### Escenario 3: Cambia o se borra un archivo

- **Dado** que Sonus está en pantalla o sonando
- **Cuando** otra aplicación cambia las etiquetas de un archivo, o lo borra
- **Entonces** la biblioteca muestra los datos nuevos, o deja de mostrar la pista, también en las playlists y en la cola

### Escenario 4: En silencio

- **Dado** que hay una actualización automática en curso
- **Cuando** el Oyente navega, busca o escucha
- **Entonces** nada tapa la pantalla ni aparece ningún aviso, lo que suena no se corta y la lista no salta del lugar en el que estaba

### Escenario 5: Agregar una carpeta fuente

- **Dado** que el Oyente está en "Carpetas Fuente"
- **Cuando** agrega una carpeta
- **Entonces** sus canciones se incorporan sin pulsar nada más, y la pantalla dice "Actualizando tu biblioteca…" hasta que termina

### Escenario 6: Llegan muchos archivos

- **Dado** que se están copiando cientos de canciones
- **Cuando** la copia dura varios minutos
- **Entonces** van apareciendo por tandas, como mucho con un minuto de retraso, y todas están menos de 10 segundos después de la última

### Escenario 7: Archivo a medio copiar

- **Dado** que un archivo todavía se está copiando
- **Cuando** Sonus revisa la carpeta
- **Entonces** no lo añade todavía, ni como "No reproducible" ni con datos a medias: espera a que esté completo

### Escenario 8: Una carpeta no responde

- **Dado** que una carpeta fuente no se puede leer, por ejemplo porque se retiró la tarjeta de memoria o el permiso
- **Cuando** hay una actualización automática o un escaneo manual
- **Entonces** las pistas de esa carpeta siguen en la biblioteca y en las playlists, y las demás carpetas se actualizan. Cuando la carpeta vuelve a responder, se actualiza en cuanto Android avisa o, como tarde, al volver a Sonus

### Escenario 9: Escaneo manual

- **Dado** que el Oyente pulsa "Re-escanear biblioteca"
- **Cuando** no hay nada en curso, o hay una actualización automática
- **Entonces** ve el aviso de progreso y el resumen de siempre, y se revisan todas las carpetas

### Escenario 10: Guardar mientras se actualiza

- **Dado** que hay una actualización automática en curso
- **Cuando** el Oyente guarda los cambios de una pista, cambia una carátula, elimina un archivo o quita una carpeta fuente
- **Entonces** la actualización le cede el turno, la orden se completa sin pedirle que lo intente de nuevo, y la actualización sigue después

### Escenario 11: Falla la actualización automática

- **Dado** que hay una actualización automática en curso
- **Cuando** falla o Android cierra Sonus
- **Entonces** la biblioteca queda como tras la última tanda completada, no aparece ningún mensaje y se intenta otra vez con el siguiente cambio o al volver a Sonus

---

## Reglas de Negocio

- **RN-01 [Cuándo]:** Con Sonus en pantalla o sonando, aunque la pantalla esté apagada; cada vez que se abre o se vuelve a él; y al agregar una carpeta. En los demás casos no empieza ninguna; si ya había empezado al dejar de usar Sonus, termina. Durante la primera configuración no actúa: ahí rige su propio escaneo (US-003).
- **RN-02 [Qué se revisa]:** Solo las carpetas fuente y sus subcarpetas (CT-05). Sonus no pide permisos nuevos ni muestra audio de otras carpetas.
- **RN-03 [Solo lo que cambió]:** Los archivos sin cambios no se vuelven a leer (US-008), tampoco los de las pistas "No reproducible". Así no se les quita la marca una y otra vez, ni se repite el aviso de pista omitida. El escaneo manual sí los revisa, como hoy (US-029, RN-09).
- **RN-04 [Una a la vez]:** No hay dos escaneos simultáneos. Si se pide uno manual durante una actualización automática, esta se interrumpe y el aviso de progreso aparece al pulsar. Los cambios que llegan durante uno se recogen en otro al terminar: ninguno se pierde.
- **RN-05 [Pistas nuevas]:** Entran como "Sin definir" (US-041) y no se añaden a la cola ni a las playlists.
- **RN-06 [Mover o renombrar]:** Un archivo movido o renombrado es una pista nueva: pierde su tipo, sus playlists y su punto de escucha (SDD §4.2).
- **RN-07 [Nada se borra sin certeza]:** Una pista solo se quita si su carpeta fuente se pudo leer entera y el archivo no está. Si la carpeta fuente, o cualquiera de sus subcarpetas, no responde, no se quita ninguna pista de esa carpeta fuente. Las nuevas que se encuentren sí se añaden. Una lista vacía no basta como prueba: la carpeta fuente también tiene que responder.
- **RN-08 [Carpeta fuente borrada]:** Si la propia carpeta ya no existe, Sonus no lo distingue de una que no responde: conserva sus pistas hasta que el Oyente la quite. Al reproducirlas se omiten (US-029).
- **RN-09 [Carpeta vacía]:** Si la carpeta se lee y no tiene audio, sus pistas sí se quitan.
- **RN-10 [Archivo completo]:** Un archivo nuevo o cambiado se lee cuando su tamaño y su fecha llevan 3 segundos sin cambiar. Mientras tanto, una pista que ya existía sigue como estaba. Si no se puede leer, se añade como "No reproducible" solo después de 30 segundos sin cambios, y se corrige si el archivo cambia o con un escaneo manual.
- **RN-11 [Cambios de Sonus]:** Guardar etiquetas o carátulas y eliminar archivos desde Sonus no provoca ningún cambio adicional en la biblioteca.
- **RN-12 [Turnos]:** La actualización automática espera a que terminen los guardados en curso, también el de un álbum entero (US-043). Las órdenes del Oyente tienen preferencia sobre ella: empiezan en menos de 2 segundos, y la actualización se reanuda después. Frente a un escaneo manual siguen los mensajes de hoy. Si la pista salió de la biblioteca mientras tanto, se ve "Esta pista ya no está en tu biblioteca", como hoy.
- **RN-13 [Pista actual borrada]:** Se aplica lo mismo que hoy cuando un escaneo quita la pista actual (US-021, RN-11).
- **RN-14 [Batería]:** Mientras no cambie nada, Sonus no recorre las carpetas de forma continua.
- **RN-15 [Límite conocido]:** Sonus depende de que Android le avise. Si no lo hace, el cambio entra la próxima vez que se abra Sonus o con "Re-escanear biblioteca".

---

## Interfaz

Boceto: [044.preview.txt](./044.preview.txt).

| Lugar | Hoy | Con esta historia |
|---|---|---|
| Biblioteca con pistas | El aviso de progreso la tapa | La actualización automática no se ve |
| Biblioteca vacía | "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar." | Durante una actualización automática, "Actualizando tu biblioteca…". Después, el texto de hoy si sigue vacía |
| "Carpetas Fuente", al agregar una | "Hay contenido nuevo pendiente de escanear." | "Actualizando tu biblioteca…" mientras dura. El texto de hoy desaparece. Si la carpeta no responde, al terminar dice "No se pudo leer «{carpeta}»." |
| "Re-escanear biblioteca" | Aviso de progreso y resumen | Igual, con todas sus líneas |
| Resumen del escaneo manual, si una carpeta no respondió | El escaneo se interrumpe o la carpeta parece vacía | Se añade "No se pudo leer «{carpeta}». Sus pistas se conservan." Una línea por carpeta |
| Guardar durante una actualización automática | "Espera a que termine el escaneo para guardar" | "Guardando…" hasta que termina de guardar |
| Eliminar un archivo durante una actualización automática | "Espera a que termine el escaneo o el guardado para eliminar" | Se elimina, como sin escaneo |
| Cambiar la carátula de un álbum durante una actualización automática | "Espera a que termine el escaneo o el guardado para cambiar la carátula" (US-043) | Empieza, como sin escaneo |

- **Primera configuración:** su pantalla de escaneo no cambia.
- **Listas:** al entrar o salir pistas, la primera fila visible sigue en su sitio, si aún existe.

---

## Alcance y Continuidad

**Extiende:** el escaneo (US-007 y US-008), su progreso (US-009) y las carpetas fuente (US-005).

**Depende de:** US-041, por la pestaña "Sin definir". Lo que se dice de la carátula de un álbum se aplica si US-043 ya está implementada.

**Fuera de alcance:**

- Actualizar con Sonus cerrado, o a una hora fija
- Avisar de las canciones nuevas o marcarlas en la lista. "Más recientes primero" ya las muestra arriba
- Reconocer un archivo movido o renombrado
- Una opción para desactivar la actualización automática
- Recuperar el permiso perdido de una carpeta sin quitarla

**Historias relacionadas:** US-003, US-005 a US-009, US-021, US-029, US-031 y US-038, ya implementadas. US-041 y US-043, pendientes.

**Referencias:** EPIC-08, Release 1.2 | [RF-01], [RF-02], [RF-03] | [RNF-01], [RNF-03], [RNF-07] | CT-04, CT-05, CT-07, CT-08, CT-10 | SDD §4.1 (Detección de archivos nuevos), Invariantes 2 y 6, Restricciones 5 y 6 | ADR-003, ADR-006 | `TRG-LIB-01`, `TRG-LIB-03`, `TRG-LIB-04`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Escaneo que solo lee lo que cambió (`ScanMode.INCREMENTAL`) | Existe (US-008) | Reutilizar |
| Un escaneo a la vez (`WorkManagerScanScheduler`, `KEEP`) | Existe, pero `KEEP` ignora lo que se pide durante otro | Recoger esos cambios después (RN-04) |
| Darse cuenta de los cambios en las carpetas | No existe | Construir |
| Escanear al agregar una carpeta | No existe: solo se avisa de que falta | Construir |
| Aviso de progreso (`ScanProgressOverlay`) | Se muestra con cualquier escaneo, porque `ScanState` no dice quién lo pidió | Distinguir el automático |
| Turno de escritura (`LibraryWriteLock`) | Guardar y eliminar se rechazan si está ocupado | Que la actualización automática lo ceda |
| Quitar una carpeta (`RemoveSourceFolderUseCase`) | No usa ese turno: hoy lo evita el aviso que tapa la pantalla | Incluirlo, o un escaneo podría guardar pistas de una carpeta ya quitada |
| Fallos distintos de la falta de permiso (`CatalogRepositoryImpl.synchronize`) | No se capturan, y el estado puede quedarse en `Scanning` o `Syncing` | Capturarlos (Escenarios 8 y 11) |
| Protección de las pistas de una carpeta que no responde | **No existe.** `SafDataSourceImpl.collectChildren` trata una consulta sin respuesta como una carpeta vacía, y `CatalogSynchronizer` borra lo que falta, incluso todo | Corregir (RN-07) |
| Permiso retirado de una carpeta | Interrumpe el escaneo de todas | Seguir con las demás (Escenario 8) |

**Avisos para el desarrollo:**

- Conviene empezar por la RN-07: hoy afecta también al escaneo manual, y puede vaciar playlists sin vuelta atrás. Se ha comprobado leyendo el código; falta ver en un teléfono qué responde Android al retirar la tarjeta.
- SAF no avisa de forma fiable de los cambios en subcarpetas. Hay que probar en un teléfono real qué señal sirve. Si se usa la de `MediaStore`, solo puede ser como aviso de que algo cambió: ADR-003 no permite leer de ahí la biblioteca, y Sonus no tiene permiso para hacerlo.
- La tardanza de `WorkManager`, mayor en HyperOS, puede impedir los 10 segundos del Escenario 1.
- Las escrituras de Sonus también disparan la señal (RN-11).

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `system_definition_document.md` §4.1, Detección de archivos nuevos | Depende de escaneos periódicos o del Oyente, y ofrece el manual como mitigación | Es automática con Sonus en uso o al abrirlo. El manual queda como respaldo |
| `system_definition_document.md`, Invariante 2 y Perturbación 5 | El catálogo solo tiene archivos que existen. Un cambio de carpetas lleva a un escaneo completo | Mientras una carpeta no responde, se conservan sus pistas (RN-07 y RN-08). Solo se lee lo que cambió |
| `requirements_specification.md`, [RF-03] | Elimina las entradas de los archivos que ya no existen | Añadir cuándo se actualiza, y que no se elimina nada de una carpeta que no responde |
| `requirements_specification.md`, [RNF-03] | Informar del progreso si pasa de 1 segundo | La automática lo hace solo en "Carpetas Fuente" y con la biblioteca vacía |
| `interfaces_contract.md`, `TRG-LIB-01` y `TRG-LIB-03` | Escanean la primera ejecución, el Oyente o un cambio de carpetas. Una carpeta inaccesible interrumpe | Añadir la actualización automática y la conservación de las pistas |
| `interfaces_contract.md`, `ScanSummary` y `TRG-LIB-04` | No dicen quién pidió el escaneo ni qué carpetas fallaron | Añadirlo |
| `interfaces_contract.md` §3.2 (`ERR_SCAN_ABORTED`, `ERR_PERMISSION_REVOKED`, `ERR_SCAN_IN_PROGRESS`) y §4.1 | Un permiso retirado aborta. La edición se rechaza durante un escaneo, y lo pedido durante otro se ignora o se encola | Solo falla esa carpeta. La automática cede el turno, y los cambios siempre se recogen después |
| `domain_and_state_model.md` §5.3 y §6.2 | `SCANNING` empieza a mano. Cada escaneo purga lo que falta | Añadir el origen automático y la condición de la RN-07 |
| `architecture_blueprint.md`, ADR-003 y ADR-006 | No contemplan la detección de cambios. El trabajo único usa `KEEP` | Registrar la señal elegida y revisar esa política (RN-04) |
| US-005, Escenario de contenido pendiente | Agregar una carpeta no escanea | Sí. No se edita aquella historia |
| US-029, RN-09 y RN-10 | Todo escaneo revisa las pistas marcadas, y sin acceso a una carpeta se interrumpe | La automática no revisa las "No reproducible" sin cambios. Solo falla esa carpeta. No se edita aquella historia |
| US-043, RN-13 | Un escaneo en curso impide cambiar la carátula de un álbum | Solo si es manual |
| US-009 | El aviso sale con cualquier escaneo | Solo con el manual. No se edita aquella historia |
| US-031, Escenario 12, y US-038, RN-06 | Con un escaneo en curso se rechaza la orden | Solo si es manual. No se editan aquellas historias |
| `README.md`, avance | — | Actualizarlo |
