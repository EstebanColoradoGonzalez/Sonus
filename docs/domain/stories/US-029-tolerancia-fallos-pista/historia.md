# Historia de Usuario

**Como** El Oyente,
**Quiero** que Sonus omita las pistas que no puede reproducir, me diga cuáles fueron y las señale en mi biblioteca,
**Para** que un archivo dañado o borrado no corte mi escucha, y yo sepa qué archivos debo revisar.

## Descripción

Cuando una pista falla, Sonus ya pasa a la siguiente, pero lo hace en silencio: el Oyente no sabe qué se omitió y la pista vuelve a fallar cada vez que le llega el turno. Esta historia añade un aviso breve, marca la pista y la recupera si el archivo vuelve a poder leerse.

En esta historia:

- **Fallo:** Sonus intenta reproducir una pista y no puede, antes de que suene o a mitad de ella.
- **Pista marcada:** la que quedó como "No reproducible" o como ausente. Puede marcarla un fallo; el escaneo también marca como "No reproducible" los archivos que no puede leer.
- **Racha:** fallos seguidos, sin que ninguna pista llegue a sonar o a quedar lista en pausa entre ellos.

**Limitación conocida:** si el escaneo puede leer un archivo que el reproductor no puede reproducir, cada re-escaneo quita la marca y el siguiente intento la vuelve a poner, con su aviso.

---

## Criterios de Aceptación

### Escenario 1: Archivo dañado o formato no soportado

- **Dado** que suena una pista y la siguiente tiene un archivo dañado o en un formato no soportado
- **Cuando** le llega el turno
- **Entonces** se omite, la siguiente reproducible suena sin que el Oyente haga nada, aparece el aviso «Se omitió "{título}": no se puede reproducir», y la pista muestra "No reproducible" en la biblioteca y en la cola

### Escenario 2: Archivo ausente

- **Dado** que el archivo de una pista de la cola se borró del dispositivo después del último escaneo
- **Cuando** le llega el turno
- **Entonces** se omite igual, aparece el aviso «Se omitió "{título}": no se encontró el archivo», la pista deja de verse en la biblioteca, y en la cola muestra "No reproducible" hasta el próximo re-escaneo

### Escenario 3: Fallo a mitad de la pista

- **Dado** que una pista suena
- **Cuando** Sonus encuentra una parte dañada que no puede reproducir
- **Entonces** pasa a la siguiente reproducible, con el aviso y la marca del Escenario 1

### Escenario 4: Varias pistas seguidas

- **Dado** que las tres pistas siguientes fallan y la cuarta se puede reproducir
- **Cuando** termina la pista actual
- **Entonces** suena la cuarta y aparece un solo aviso, «Se omitieron 3 pistas que no se pueden reproducir»

### Escenario 5: Ninguna pista se puede reproducir

- **Dado** que el Oyente reproduce un álbum cuyas pistas figuran como disponibles
- **Cuando** las intenta desde la primera y fallan todas
- **Entonces** la cola queda terminada y aparece un solo aviso, «No se pudo reproducir ninguna pista de la cola»

### Escenario 6: Fallan las últimas pistas

- **Dado** que ya sonó alguna pista de la cola, la repetición está desactivada y solo quedan pistas que fallan
- **Cuando** les llega el turno
- **Entonces** la cola queda terminada en la última pista que sonó y aparece el aviso del Escenario 1, 2 o 4, según cuántas fallaron

### Escenario 7: Fallo al pulsar "Siguiente" o "Anterior"

- **Dado** que la pista contigua falla y aún no está marcada y, para "Anterior", que la actual lleva 3 segundos o menos (US-015)
- **Cuando** el Oyente pulsa "Siguiente" o "Anterior", una o varias veces
- **Entonces** se omite en el sentido del movimiento, se marca, y aparece un solo aviso cuando se conoce la pista elegida

### Escenario 8: Pista ya marcada

- **Dado** que la cola contiene una pista ya marcada
- **Cuando** le llega el turno, por avance automático o por una orden
- **Entonces** se omite sin intentar reproducirla y sin aviso

### Escenario 9: Fallo con la aplicación en segundo plano

- **Dado** que Sonus no está visible
- **Cuando** una pista falla
- **Entonces** se omite y se marca igual, sin ninguna notificación, y el aviso tampoco aparece al volver a Sonus

### Escenario 10: Sin acceso al archivo o error pasajero

- **Dado** que Android retiró a Sonus el acceso a una carpeta, o la lectura de un archivo falla por otra causa que no prueba que esté dañado ni que falte
- **Cuando** le llega el turno a una de sus pistas
- **Entonces** se omite con el aviso «Se omitió "{título}": no se puede reproducir», pero no se marca: sigue en la biblioteca como disponible y se puede volver a intentar

### Escenario 11: Recuperar una pista marcada

- **Dado** que una pista está marcada y su archivo se puede leer de nuevo, aunque conserve la misma fecha de modificación
- **Cuando** el Oyente vuelve a escanear la biblioteca
- **Entonces** la pista vuelve a estar disponible en la biblioteca y en la cola, con su lugar en la cola y su punto de escucha

### Escenario 12: Re-escanear una pista que sigue mal

- **Dado** que una pista está marcada
- **Cuando** el Oyente vuelve a escanear y el archivo sigue sin poder leerse, o ya no existe
- **Entonces** en el primer caso sigue como "No reproducible", con el título, artista y álbum que tenía; en el segundo se elimina del catálogo, también de la cola

### Escenario 13: Fallo sin nada sonando

- **Dado** que una interrupción o una desconexión de auriculares impide sonar a la pista que se prepara (US-027, US-028)
- **Cuando** esa pista falla
- **Entonces** la siguiente reproducible queda en pausa, con el mismo aviso y la misma marca

---

## Reglas de Negocio

- **RN-01 [La escucha sigue]:** Un fallo nunca detiene la sesión mientras quede una pista reproducible. El sentido y los límites de la búsqueda son los ya definidos (US-015, US-018, US-019). Avisar o marcar no retrasa el salto, y si la marca no se puede guardar, la reproducción continúa. No se reintenta la pista que falla. La siguiente suena en menos de 1 segundo desde que terminó o falló la anterior; en una racha, cada pista omitida puede añadir hasta 1 segundo.
- **RN-02 [Qué es un fallo]:** También lo es un archivo cuyo audio no se puede decodificar aunque el reproductor no comunique un error. Una pista nunca avanza en silencio por esa causa.
- **RN-03 [Marca según la causa]:**

  | Causa | Marca | Motivo en el aviso |
  |---|---|---|
  | Archivo dañado, formato no soportado o sin audio | `UNSUPPORTED` | no se puede reproducir |
  | El archivo no existe, y Sonus puede consultar la Carpeta Fuente de la que salió | `MISSING` | no se encontró el archivo |
  | Sin acceso, Carpeta Fuente que no se puede consultar (borrada, renombrada o en una tarjeta retirada), error de lectura pasajero o causa dudosa | Ninguna | no se puede reproducir |

- **RN-04 [Efecto de la marca]:** Se ve sin volver a abrir la pantalla y se conserva al cerrar Sonus. Vale para todos los lugares de la cola que ocupe la pista. No cambia su archivo, sus metadatos, su lugar en la cola ni su punto de escucha.
- **RN-05 [Pistas marcadas]:** Se omiten sin intentarlas y sin aviso, y no cuentan en el aviso de una racha. Si solo quedan pistas marcadas, la cola termina sin aviso.
- **RN-06 [Un aviso por racha]:** Aparece cuando la racha termina: al sonar o quedar lista en pausa una pista, aunque sea la misma de partida, o al terminar la cola. Cuenta pistas, no intentos.

  | Situación al terminar la racha | Aviso |
  |---|---|
  | La cola termina, ninguna de sus pistas ha sonado ni quedado lista desde que se cargó, y todas fallaron o ya estaban marcadas | «No se pudo reproducir ninguna pista de la cola», también si solo tiene una |
  | En otro caso, falló una pista | «Se omitió "{título}": {motivo}» |
  | En otro caso, fallaron dos o más | «Se omitieron {n} pistas que no se pueden reproducir», sin importar las causas |

- **RN-07 [Racha interrumpida]:** Si el Oyente detiene la reproducción, reproduce otra cosa o la sesión se cierra antes de que la racha termine, no hay aviso. Las pistas que ya fallaron conservan su marca.
- **RN-08 [Dónde y cuándo avisa]:** En la biblioteca, "Carpetas fuente", la reproducción completa y "Cola", sin importar desde dónde se dio la orden. Solo si Sonus está visible en ese momento; si no, el aviso se pierde. No bloquea ni pide ninguna acción, y uno nuevo reemplaza al anterior. Dura lo mismo que el de US-027. Si la misma orden también es rechazada por Android (US-027, RN-07), solo se muestra el aviso de rechazo, que explica por qué no suena nada. No hay notificaciones de Android por un fallo.
- **RN-09 [Recuperación]:** Todo re-escaneo revisa las pistas marcadas, aunque su archivo no haya cambiado. Si el archivo se lee, la pista vuelve a estar disponible con los metadatos del archivo, y conserva su tipo de contenido y su fecha de alta. Si no se lee, sigue marcada como "No reproducible" y conserva los datos que tenía. No cuenta como pista nueva en el resultado del escaneo.
- **RN-10 [Sin acceso durante el escaneo]:** Si Sonus no puede entrar a una carpeta, el escaneo se interrumpe como hoy y ninguna marca cambia.
- **RN-11 [Sin datos de comportamiento]:** Solo se guarda la disponibilidad de la pista. No se registran fallos, conteos, fechas ni causas ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [029.preview.txt](./029.preview.txt). No hay pantallas ni controles nuevos.

| Superficie | Qué cambia |
|---|---|
| Biblioteca, "Carpetas fuente", reproducción completa y "Cola" | Aviso breve en la parte inferior; con barra inferior, encima de ella |
| Listas de pistas de la biblioteca | La pista marcada muestra "No reproducible", sin menú y sin responder al toque. La ausente no se ve |
| "Cola" | La pista marcada o ausente muestra "No reproducible" y se puede quitar o mover |
| Notificación y pantalla de bloqueo | Solo cambia la pista |

**Textos exactos:**

- `Se omitió "{título}": no se puede reproducir`
- `Se omitió "{título}": no se encontró el archivo`
- `Se omitieron {n} pistas que no se pueden reproducir`
- `No se pudo reproducir ninguna pista de la cola`

Si la pista no tiene título, se usa "Sin título". Un título largo no oculta el motivo: el aviso ocupa las líneas que necesite. El lector de pantalla lee el aviso.

- **Carga:** durante una racha se mantiene la pista anterior con "Preparando…", como hoy; las que fallan no se ven.
- **Error:** los avisos anteriores. **Vacío y éxito:** sin cambios. Si se pide reproducir un contexto con todas sus pistas marcadas, sigue "No hay pistas reproducibles en este contexto." (US-013).

---

## Alcance y Continuidad

**Extiende:** el salto automático de US-013, US-015 y US-018, y el re-escaneo de US-007 y US-008.

**Fuera de alcance:**

- Reparar archivos, o eliminarlos (US-038)
- Restaurar la sesión tras un cierre forzado (US-030)
- Un historial de fallos o el detalle técnico de la causa
- Volver a pedir el acceso a una carpeta desde el aviso
- Un botón para reintentar una pista marcada: se recupera al re-escanear

**Historias relacionadas:** US-007, US-008, US-010, US-013, US-015, US-018, US-021, US-024, US-025, US-027 y US-028, ya implementadas; US-030 y US-038, posteriores.

**Referencias:** EPIC-05, Release 1.0 | [RF-03], [RF-09] | [RNF-02], [RNF-07] | CT-02, CT-03, CT-04, CT-08, CT-10 | SDD §4.2, Perturbaciones 1 y 4; Invariantes 2 y 6; Restricción 2 | `TRG-ENV-04`, `TRG-LIB-03`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Salto automático en ambos sentidos, con repetición, aleatorio, podcasts, interrupciones y fin de cola | Existe, con pruebas (`TrackSkipCoordinator.onTrackFailed`, `SkipBurst`, `QueueProgress`) | Conservar |
| Causa del fallo | `SonusPlayer.EngineListener.onPlayerError` la recibe y la descarta | Clasificar (RN-03) |
| Marcar la pista | No existe: ningún código cambia `availability` tras un fallo, y `TrackDao` no tiene esa operación | Construir |
| Omitir las marcadas sin intentarlas | Parcial: lo hacen "Siguiente", "Anterior" y la reanudación (`SessionPersistenceCoordinator.knownPlayability`); el avance automático las intenta | Completar (RN-05) |
| Aviso de pista omitida | No existe, aunque US-013 lo pedía | Construir. Precedente: `RejectedOrderBus` y `RejectedOrderNotice` (US-027) |
| "No reproducible" en la biblioteca y la cola | Existe (`LibraryRows`, `QueueScreen`), y las ausentes ya se excluyen de la biblioteca | Reutilizar |
| Purgar los archivos ausentes al re-escanear | Existe (`CatalogSynchronizer`) | Conservar |
| Revisar las marcadas al re-escanear | No existe: `CatalogRepositoryImpl` omite todo archivo con la misma fecha | Construir (RN-09) |

**Avisos para el desarrollo:**

- Por confirmar en Media3 1.4.1: con un formato de audio no soportado, el reproductor puede no comunicar un error y avanzar en silencio (RN-02).
- Por confirmar con SAF: qué devuelve Android al abrir un archivo borrado y al abrir uno sin permiso. Puede no distinguirlos, y la duda no marca (RN-03).
- `CatalogSynchronizer.sync` reescribe la fila entera, con otra fecha de alta y el tipo `UNKNOWN`. `Id3DataSourceImpl` devuelve los metadatos vacíos cuando no puede leer el archivo. Sin cuidado, la revisión borraría el título de una pista marcada (RN-09).
- "Cola" tiene sus propios avisos (`QueueScreen`), aparte de los que comparten la barra inferior y la reproducción completa.
- El motor puede pasar por sí solo a la pista siguiente, sin consultar el catálogo: ahí es donde hoy se intentan las marcadas.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-ENV-04` | Todo fallo marca la pista, con dos causas: `DecodeError` y `FileMissing` | Una tercera causa, sin marca (RN-03) |
| `interfaces_contract.md`, `TRG-ENV-04` y §3.2 (`ERR_TRACK_UNSUPPORTED`, `ERR_TRACK_MISSING`) | Un aviso genérico, "pista omitida" | Textos exactos, un aviso por racha y solo con Sonus visible (RN-06 a RN-08). Falta el canal que los comunica |
| `interfaces_contract.md`, `TRG-LIB-03` | No menciona las pistas marcadas | El re-escaneo las revisa siempre (RN-09) |
| `interfaces_contract.md` §3.2, `ERR_STORAGE_IO` | Reintentar una vez un error de lectura | Durante la reproducción no se reintenta (RN-01) |
| `domain_and_state_model.md` §5.1 | Todo error al preparar marca la pista | Solo según RN-03 |
| `domain_and_state_model.md` §5.2 | Falta el paso de `UNSUPPORTED` a `AVAILABLE`, y de `MISSING` a `UNSUPPORTED` | Se añaden (Escenarios 11 y 12) |
| `architecture_blueprint.md`, trazabilidad de [RF-03] y [RF-09] | No incluye el aviso ni la revisión de las marcadas | Se documentan los componentes que se construyan |
| US-013, Escenario 10 | Avisa siempre que se omite una pista, también si ya figuraba como no reproducible | Solo si el fallo se descubre al intentarla (RN-05) |
| US-008, Escenario 1 | El re-escaneo omite todo archivo sin cambios | Excepto los de pistas marcadas (RN-09) |
| SDD §2.2 y §4.2 (Perturbación 1) | "Notifica al Oyente", sin límites | Solo con Sonus visible y por fallos nuevos (RN-05, RN-08) |
| SDD §4.2 (Perturbación 4) | Un archivo ausente se omite, sin mencionar un aviso | También se avisa (Escenario 2) |
