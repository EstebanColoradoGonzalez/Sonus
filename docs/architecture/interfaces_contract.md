# Contrato de Interfaces e Interacciones

> Este documento define los "puertos" de comunicación del sistema. Debe detallar estrictamente cómo el entorno interactúa con el sistema (entradas) y cómo el sistema responde (salidas). **Debe mantenerse agnóstico a la presentación visual**, enfocándose puramente en la estructura de los datos, eventos, comandos o llamadas.
>

## 1. Protocolos y Canales de Comunicación

*Define los canales a través de los cuales el sistema escucha y emite información.*

> **Premisa rectora — Ausencia total de red.** Sonus es un sistema *air-gapped* por diseño (**Invariante 1 — Autarquía Absoluta** / **[RNF-06]**). En consecuencia, **no existe ningún protocolo de red** (HTTP, WebSockets, gRPC, sockets remotos) ni formato de intercambio *on-the-wire*. Todos los "puertos" del sistema son **locales** y se resuelven en tres planos: (a) **intra-proceso**, mediante flujo de datos reactivo entre las capas de Arquitectura Limpia bajo el patrón **Model–ViewModel–View** con enfoque **Single-Activity**; (b) **inter-proceso con el Sistema Operativo** (IPC vía *Binder*/callbacks: sesión de medios, foco de audio, servicio en primer plano); y (c) **contra el sistema de archivos** local a través del *Storage Access Framework* (SAF). Esta sección describe la **estructura** de esos puertos (comandos, eventos, estado), permaneciendo **agnóstica a la presentación visual**: no define pantallas ni layouts, sino los contratos de datos que cruzan cada frontera.

### 1.1. Inventario de Canales (Puertos del Sistema)

Materializa las cinco interfaces Sistema ↔ Entorno del SDD (§2.1) sobre mecanismos nativos de Android. La Interfaz Visual se desdobla en dos canales —comando (C1) y estado (C2)—, de ahí seis canales para cinco interfaces:

| # | Canal (Puerto) | Dirección | Mecanismo Android nativo | Naturaleza del intercambio | Trazabilidad |
|---|---|---|---|---|---|
| **C1** | **Comando del Oyente** (superficie de interacción) | Entrada: Oyente → Sistema | Invocación intra-proceso View → ViewModel (funciones sobre el `ViewModel`; sin serialización) | Comandos discretos modelados como objetos inmutables Kotlin (`sealed interface` de intenciones/acciones) | [RF-01, RF-04..RF-08, RF-12], SDD §3.1 "Comando del Oyente" |
| **C2** | **Estado del Sistema** (retroalimentación) | Salida: Sistema → Oyente | Flujo reactivo `StateFlow<UiState>` / `Flow` expuesto por el ViewModel; eventos de una sola vez (*one-shot*) vía canal separado | Estado inmutable observable (UiState) + eventos efímeros (errores, avisos) | [RNF-01], SDD §3.1 "Evento de Estado de Reproducción", Bucle de Control de Reproducción |
| **C3** | **Sesión de Medios** (control en segundo plano) | Bidireccional: Sistema ↔ SO ↔ Oyente | `MediaSession` (androidx.media3.session) publicando estado y recibiendo `MediaButton`/comandos de transporte desde notificación y pantalla de bloqueo | Estado de reproducción (metadatos de pista, posición) hacia el SO; comandos de transporte (play/pause/next/prev/seek/stop/repeat/shuffle) hacia el sistema | [RF-13], SDD §2.1 "Controles en Notificación" |
| **C4** | **Negociación con el SO** (supervivencia y foco) | Bidireccional: Sistema ↔ SO | `Foreground Service` (tipo `mediaPlayback`) + callbacks de `AudioManager` (`AudioFocusRequest`, broadcast `ACTION_AUDIO_BECOMING_NOISY`) | Señales de ciclo de vida y foco de audio; el sistema reacciona (pausa/*ducking*/resume) a eventos que no origina | [RNF-04, RNF-05], [RF-10, RF-11], SDD §2.1 "Negociación con el SO", Perturbaciones 3/6/7 |
| **C5** | **Acceso al Sistema de Archivos** (descubrimiento y persistencia física) | Bidireccional: Sistema ↔ Sistema de archivos | *Storage Access Framework* (`ACTION_OPEN_DOCUMENT_TREE`, `DocumentFile`, URIs de árbol con permiso persistido) para lectura/escritura de bytes y etiquetas ID3 | Bytes de archivos de audio (lectura de metadatos ID3, escritura de modificaciones, eliminación física) | [RF-01, RF-02, RF-03, RF-04, RF-06], Invariante 2, SDD §2.1 "Acceso al Sistema de Archivos" |
| **C6** | **Salida de Audio** (emisión acústica) | Salida: Sistema → Hardware | APIs de decodificación/emisión de la capa estándar del SO (`MediaCodec`/`AudioTrack` a través del reproductor de medios de AndroidX) | Flujo de audio decodificado (PCM) entregado al *pipeline* de audio del dispositivo | [RF-07], [RNF-02, RNF-09], SDD §3.1 "Flujo de Audio Decodificado" |

**Nota de frontera arquitectónica (MVVM / Single-Activity).** El límite entre C1/C2 (intra-proceso) y el resto de canales (IPC/archivos) es deliberado: la capa de **presentación** (única `Activity` anfitriona + destinos de navegación internos) solo conoce C1 y C2. Los canales C3–C6 son operados por las capas de **dominio** y **datos** (repositorios, casos de uso, el `Service` del Motor de Reproducción y el Motor de Biblioteca), nunca directamente por la View. Esto preserva la agnosticidad a la presentación exigida por este documento y la separación de responsabilidades de la Arquitectura Limpia.

### 1.2. Canal Principal, Formato y Autorización

- **Canal Principal:** **Flujo de datos reactivo unidireccional intra-proceso** entre View y ViewModel (canales **C1 + C2**), que constituye la vía primaria de interacción del Oyente soberano. Los **comandos ascienden** (View → ViewModel, canal C1) y el **estado desciende** (ViewModel → View vía `StateFlow<UiState>`, canal C2). Este canal principal se complementa —no se sustituye— con el canal de control en segundo plano **C3 (MediaSession)**, que expone un subconjunto reducido de esos mismos comandos cuando la aplicación no está en primer plano ([RF-13]). No existe un canal de red porque el sistema es autárquico ([RNF-06] / Invariante 1).

- **Formato de Intercambio Base:** **Objetos inmutables en memoria de Kotlin**; no hay serialización a un formato textual de transporte (JSON/XML) porque no se cruza ninguna frontera de red ni de proceso remoto. Concretamente:
  - **Comandos (C1):** jerarquías `sealed interface` / `sealed class` que modelan cada intención del Oyente como un tipo cerrado y exhaustivo (habilita `when` sin rama `else`), coherente con los Dominios Cerrados del modelo de estado (§4 del *domain_and_state_model*).
  - **Estado y eventos (C2):** `data class` inmutable de UiState transportada por `StateFlow`; los avisos efímeros (errores de pista, fin de escaneo) viajan por un flujo *one-shot* separado (p. ej. `Channel`/`SharedFlow`) para no re-emitirse ante recomposiciones o cambios de configuración.
  - **Persistencia (C5, interno):** entidades **Room (SQLite)** para el Catálogo, playlists, configuración y estado de sesión; los enums se serializan por **nombre estable** de constante, nunca por *ordinal* (§1 del modelo de dominio).
  - **Metadatos (C5, externo):** etiquetas **ID3 binarias** leídas/escritas sobre los bytes del archivo (ID3v1/ID3v2, Vorbis Comments según formato — [Restricción 3]).
  - **Audio (C6):** **flujo binario decodificado (PCM)** gestionado por el *framework* de medios estándar; nunca se materializa como dato de aplicación.
  - **Carátulas:** **bytes embebidos** leídos *on-demand* desde el propio archivo, y escritos en él por orden del Oyente (`hasEmbeddedArtwork = true`); huella en disco cero ([RNF-08], [F-5] del modelo de dominio). Nunca URLs remotas.

- **Autenticación/Autorización:** **No existe autenticación** en sentido clásico: el sistema es monousuario y el Oyente es la **autoridad soberana absoluta** (Invariante 3), sin cuentas, credenciales, tokens ni sesiones de identidad. La **autorización se delega íntegramente al modelo de permisos del Sistema Operativo Android**, que constituye la única frontera de control de acceso del sistema:
  - **Mecanismo único de acceso — SAF con permisos persistidos por carpeta:** el descubrimiento y el acceso a los archivos se realizan **exclusivamente** vía *Storage Access Framework*. Cada `SourceFolder.treeUri` conserva permiso de lectura/escritura de árbol mediante `takePersistableUriPermission()` ([RF-01], §2 del modelo de dominio). Es el **único** modelo de acceso al almacenamiento, coherente con la identidad natural del `Track` (URI de contenido SAF, `domain_and_state_model §1`). El permiso lo concede el Oyente en el flujo de primera ejecución (Apalancamiento 5, SDD §4.1; [Restricción 6]).
  - **Permisos de media *runtime* deliberadamente NO requeridos:** al descubrir por SAF (no por *MediaStore*), el sistema **no declara ni solicita** `READ_MEDIA_AUDIO` (API 33+) ni `READ_EXTERNAL_STORAGE` (legado). El permiso de árbol persistido es la única concesión de acceso a los archivos de audio; añadir permisos de media runtime sería redundante y divergiría del modelo SAF adoptado en el dominio.
  - **`POST_NOTIFICATIONS`** (API 33+) para la notificación persistente del control en segundo plano ([RF-13]).
  - **`FOREGROUND_SERVICE`** + **`FOREGROUND_SERVICE_MEDIA_PLAYBACK`** para el proceso de alta prioridad del Motor de Reproducción ([RNF-04]).
  - **`WAKE_LOCK`** para mantener activo el procesador solo mientras una pista suena o se prepara para sonar. Es de instalación y no se pide al Oyente. Nunca se mantiene activa la red.
  - **Ausencia deliberada y verificable de `android.permission.INTERNET`:** su no declaración en el manifiesto es la garantía estructural de la autarquía y debe auditarse como criterio de aceptación ([RNF-06] / Invariante 1). Ningún canal de este documento requiere red.

  En síntesis: la "frontera de autorización" de Sonus **no es un intercambio de credenciales, sino el conjunto de permisos concedidos por el SO**; revocarlos (p. ej. el permiso de almacenamiento) cierra el canal C5 y degrada el sistema de forma grácil y comunicada, nunca de forma silenciosa ([Restricción 6], §5.3 del modelo de dominio).

## 2. Catálogo de Triggers e Interacciones

*Esta es la sección central. Por cada acción o evento que el sistema pueda recibir, define el contrato exacto de entrada y salida.*

### 2.0. Convenciones del Catálogo (Semántica común a todos los triggers)

Todo trigger se clasifica por su **canal de origen** (ver §1.1): **C1** (comando del Oyente, intra-proceso View→ViewModel), **C3** (comando de transporte vía `MediaSession`) o **C4/C5** (evento originado por el SO, el hardware o el motor). Reglas transversales:

- **Formato de entrada:** objeto inmutable Kotlin, **no JSON de red** (§1.2). Los comandos del Oyente se modelan como jerarquías `sealed interface` despachadas al ViewModel/caso de uso correspondiente. Los identificadores de entidad son la **clave subrogada** `id: Long` del modelo de dominio (`Track.id`, `Playlist.id`, `SourceFolder.id`).
- **Semántica de salida:** la mayoría de comandos son *fire-and-forget*: **no retornan un valor síncrono**; su efecto se refleja en el **estado observable** (Canal C2, `StateFlow<UiState>`). Las operaciones que pueden **fallar de forma significativa** (I/O de disco, escritura ID3, permisos) además emiten un desenlace puntual por el flujo *one-shot* de eventos, tipado como `OperationResult`. Los códigos de `DomainError` se catalogan en la **Sección 3**.
- **Envelope de resultado y comando base** (referenciado por los bloques siguientes):

```kotlin
// Desenlace puntual de una operación (viaja por el flujo one-shot de eventos, no por UiState).
sealed interface OperationResult<out T> {
    data class Success<out T>(val data: T) : OperationResult<T>
    data class Failure(val error: DomainError) : OperationResult<Nothing>   // DomainError -> Sección 3
}

typealias TrackId    = Long   // == Track.id  (identidad natural subyacente: Track.uri, §2 modelo de dominio)
typealias PlaylistId = Long   // == Playlist.id
typealias FolderId   = Long   // == SourceFolder.id
```

- **Trazabilidad:** cada trigger referencia su(s) requerimiento(s) de origen ([RF-xx]/[RNF-xx]), invariantes aplicables y la transición de estado que dispara en el `domain_and_state_model` (§5).

---

### 2.1. Módulo: Indexación y Descubrimiento (Motor de Biblioteca)

*Canales C1 (comando) y C5 (acceso a archivos). Gobierna el **Equilibrio de Organización**. Todo escaneo corre en *background thread* ([RNF-03]).*

#### `TRG-LIB-01`: Agregar Carpeta Fuente

- **Tipo de Trigger (Entrada):** Comando C1 `LibraryCommand.AddSourceFolder`, precedido por el selector SAF del SO (`ACTION_OPEN_DOCUMENT_TREE`) que devuelve el `treeUri` con permiso persistible.
- **Descripción:** Registra un directorio como origen de escaneo, toma el permiso persistido (`takePersistableUriPermission`) y **encola un escaneo** de la nueva carpeta ([RF-01]). Acto de apalancamiento crítico (SDD §4.1, Apalancamiento 2).

**Payload / Parámetros (Input):**

```kotlin
data class AddSourceFolder(
    val treeUri: String,      // Obligatorio. URI de árbol SAF devuelto por el selector del SO. Único (Index unique en SourceFolder.treeUri).
    val displayPath: String   // Obligatorio. Ruta legible derivada del treeUri para mostrar al Oyente.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** alta de una fila `SourceFolder`; el catálogo comienza a poblarse con la actualización automática (`TRG-LIB-03`), sin que el Oyente la pida. Se observa vía C2: la lista de carpetas y `LibraryUpdateState`, que dice qué carpetas agregadas se están leyendo y cuáles no se pudieron leer. En la primera ejecución lo hace el escaneo inicial.
- **Evento emitido:** `OperationResult<FolderId>`.

```kotlin
// Success -> FolderId de la carpeta creada.
// Failure(DomainError.PermissionDenied)        -> el SO no otorgó permiso persistible sobre el treeUri.
// Failure(DomainError.DuplicateSourceFolder)   -> el treeUri ya estaba registrado.
```

#### `TRG-LIB-02`: Remover Carpeta Fuente

- **Tipo de Trigger (Entrada):** Comando C1 `LibraryCommand.RemoveSourceFolder`.
- **Descripción:** Elimina una carpeta fuente. En cascada (`onDelete = CASCADE`, §3 modelo de dominio) purga todos los `Track` descubiertos bajo ella y, transitivamente, sus vínculos de playlist, cola y marcadores; a continuación dispara **purga de dimensiones huérfanas** (Artist/Album/Genre no referenciados, salvo centinela id=1) ([RF-01]/[RF-03], Invariante 2).

**Payload / Parámetros (Input):**

```kotlin
data class RemoveSourceFolder(
    val folderId: FolderId    // Obligatorio. Carpeta a remover. Debe existir.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** baja de `SourceFolder` + purga en cascada; el catálogo observable (C2) se contrae. Se libera el permiso SAF (`releasePersistableUriPermission`).
- **Evento emitido:** `OperationResult<Unit>` — `Failure(DomainError.EntityNotFound)` si `folderId` no existe.
- **Impacto antes de confirmar:** se informa cuántas pistas se eliminarán y de cuántas playlists saldrán (`SourceFolderRemovalImpact`). No cuentan para las playlists las pistas `MISSING`. Si no hay ninguna playlist afectada, no se menciona (US-034).

#### `TRG-LIB-03`: Ejecutar Escaneo / Re-escaneo

- **Tipo de Trigger (Entrada):** Comando C1 `LibraryCommand.Scan`. Disparadores: primera ejecución (onboarding) o re-escaneo manual del Oyente. Transición `IDLE → SCANNING` (§5.3 modelo de dominio).
- **Descripción:** Recorre recursivamente las carpetas fuente vigentes vía SAF, extrae etiquetas ID3 ([RF-02]) y **sincroniza el Catálogo de forma determinista**: da de alta archivos nuevos, marca/purga los inexistentes (`MISSING`) y elimina sus referencias en playlists ([RF-03], Invariante 2). Campos ausentes → centinela id=1 / `NULL`, **nunca inferidos** (Invariante 4).
- **Carpetas que no se leen enteras:** se conservan todas sus pistas y se sigue con las demás; sus nombres van en `ScanSummary.unreadFolders`. Solo se purga lo que falta en una carpeta leída entera.
- **Archivos sin terminar de copiar:** no se leen hasta que su fecha y su tamaño llevan 3 s sin cambiar. Uno que no se puede leer no se marca `UNSUPPORTED` hasta que lleva 30 s sin cambiar.
- **Pistas marcadas (`UNSUPPORTED`/`MISSING`):** se revisan en todo escaneo que pide el Oyente, aunque su archivo no haya cambiado. Si el archivo se lee, la pista vuelve a `AVAILABLE` con sus metadatos actuales y conserva identidad, `contentType` y `dateAddedMs`. Si no se lee, queda `UNSUPPORTED` con los metadatos que tenía; esto vale también para una pista `AVAILABLE` cuyo archivo cambió. No cuenta como nueva en `ScanSummary`.
- **Tipo de contenido:** una pista nueva toma el de la etiqueta `SONUS_TYPE` de su archivo, y entra `UNKNOWN` si no la tiene. No se deduce de ninguna otra (US-046).
- **Pistas ya registradas:** todo escaneo conserva su `contentType`, que asigna el Oyente (`TRG-META-01`), y su `dateAddedMs`, aunque el archivo haya cambiado. Solo una pista `UNKNOWN` sin tipo pendiente toma el de su archivo cuando este se vuelve a leer.
- **Actualización automática (`LibraryUpdateCoordinator`):** no es un comando. Ocurre al mostrar Sonus, al agregar una carpeta y cuando `LibraryChangeSource` avisa de un cambio con Sonus en pantalla o sonando. Lee solo lo nuevo o cambiado y guarda por tandas de 50 pistas. No vuelve a leer una `UNSUPPORTED` cuyo archivo no cambió. Cede el turno a cualquier orden del Oyente y se repite después. No emite `ScanState`: su estado es `LibraryUpdateState`, y si falla no lo dice y lo reintenta con el siguiente cambio o al volver a abrir Sonus.

**Payload / Parámetros (Input):**

```kotlin
data class Scan(
    val mode: ScanMode = ScanMode.INCREMENTAL   // Opcional. FULL = reconstrucción total; INCREMENTAL = diff por fileLastModifiedMs.
)
enum class ScanMode { FULL, INCREMENTAL }
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** el Catálogo (`Track` + dimensiones) queda como reflejo fiel del sistema de archivos; estado del ciclo `SCANNING → SYNCING → IDLE` observable por `TRG-LIB-04`.
- **Evento emitido:** al cierre, `OperationResult<ScanSummary>`.

```kotlin
data class ScanSummary(
    val added: Int,          // Tracks nuevos indexados.
    val purged: Int,         // Tracks MISSING eliminados del catálogo.
    val unsupported: Int,    // Archivos indexados como UNSUPPORTED ([Restricción 2]).
    val orphanDimsPurged: Int,// Artist/Album/Genre huérfanos eliminados ([RNF-08]).
    val unreadFolders: List<String> // Nombres de las carpetas que no se pudieron leer enteras; sus pistas se conservan.
)
// Failure(DomainError.ScanAborted(reason)) -> escaneo interrumpido; 'reason' = causa subyacente: StorageIo si no se puede escribir el catálogo,
//   o PermissionRevoked si en el escaneo FULL no se pudo leer ninguna carpeta ([Restricción 6]). Se conserva el último catálogo coherente (§5.3). ERR_SCAN_ABORTED envuelve la causa en 'details' (ver §3.2).
```

#### `TRG-LIB-04`: Progreso de Escaneo *(salida / evento de estado)*

- **Tipo de Trigger (Entrada):** No es un comando; es el **canal de salida C2** que emite el progreso del ciclo de escaneo. Obligatorio si la operación supera 1 s ([RNF-03]) para evitar la percepción de fallo.
- **Descripción:** Publica de forma continua el estado del Motor de Biblioteca hacia la capa de presentación. Solo lo emiten el escaneo inicial y el manual; el manual pasa a `Scanning` en cuanto el Oyente lo pide. La actualización automática no lo cambia.

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `StateFlow<ScanState>` (Canal C2).

```kotlin
sealed interface ScanState {
    data object Idle : ScanState
    data class Scanning(val processed: Int, val total: Int?) : ScanState  // total NULL mientras se enumera; progreso determinista ([RNF-03]).
    data object Syncing : ScanState
    data class Finished(val summary: ScanSummary) : ScanState
    data class Aborted(val reason: DomainError) : ScanState               // p. ej. permiso revocado.
}
```

---

### 2.2. Módulo: Soberanía Informacional (Metadatos, Playlists y Eliminación)

*Canal C1 (comando) + C5 (escritura física). Materializa la **soberanía del Oyente** (Invariante 3) y la **no invención de datos** (Invariante 4).*

#### `TRG-META-01`: Editar Metadatos de Pista

- **Tipo de Trigger (Entrada):** Comando C1 `MetadataCommand.EditTags`. El formulario se llena antes con `MetadataEditor.load`, que lee el archivo, y observa las demás pistas del álbum escrito.
- **Descripción:** Escribe las etiquetas cambiadas **directamente en el archivo físico** ([RF-04]) vía SAF y propaga al Catálogo todo lo que el archivo dice después: recalcula FKs `artistId/albumId/genreId` (creando dimensiones si no existen), guarda la nueva fecha de modificación y **purga dimensiones que queden huérfanas** (Bucle de Coherencia del Catálogo, SDD §4.1). Transición `AVAILABLE → AVAILABLE` (§5.2). El formulario espera a que termine; la biblioteca cambia después.
- **Tipo de contenido:** lo asigna el Oyente. Se guarda en el Catálogo y en la etiqueta `SONUS_TYPE` del archivo (`music` o `podcast`; `UNKNOWN` es no tenerla). Al cambiarlo se borra el punto de escucha.
- **Si solo cambia el tipo (US-046):** el Catálogo cambia en el momento y el comando termina, también con la pista actual. Después `TypeWriteCoordinator` escribe los archivos, uno tras otro. El de la pista actual espera a que deje de serlo. Uno que falla queda pendiente y se intenta una vez cada vez que se muestra Sonus, o al guardar otra cosa de esa pista. Si el archivo ya dice ese tipo, no se escribe. `TrackTypeRepository.observeFileState` dice si falta escribirlo o el permiso.
- **Formatos:** MP3, M4A, FLAC y Ogg Vorbis, reconocidos por su contenido. En los demás solo se cambia el tipo, que se guarda solo en Sonus.
- **Ayuda para el número de pista (US-042):** `CatalogBrowseRepository.albumNumbers(AlbumKey)` observa las pistas del álbum y el artista escritos en el formulario, aunque no se hayan guardado, y `AlbumNumbering` da el primer número libre y los repetidos. Solo informa: no cambia lo que se guarda. Si la lectura falla emite `StorageIo` y el formulario sigue sin la ayuda.
- **Carátula (US-043):** `ArtworkPreparer.prepare` abre la imagen elegida y la convierte en un JPEG nuevo, derecho, sin recortar, sin los datos de la foto, con blanco donde era transparente, de 1500 px y 1 MB como máximo. Si no se puede abrir, `ImageUnreadable`, y el formulario sigue como estaba. Se guarda junto con lo demás. Mientras no se guarda, hay una copia privada (`ArtworkDraftRepository`), por si el sistema cierra la app; se borra al cerrar el formulario.
- **Todo o nada:** si algo falla, el archivo y el Catálogo quedan como estaban. Si solo cambiaba el tipo, el Catálogo conserva el nuevo. Si el sistema cierra la app a mitad, la edición se termina o se deshace al volver a abrirla, antes de reproducir o escanear.

**Payload / Parámetros (Input):**

```kotlin
data class EditTags(
    val trackId: TrackId,                      // Obligatorio. Pista objetivo.
    val tagChanges: Map<TagField, String?>,    // Solo las etiquetas que cambian. NULL = borrarla del archivo.
    val contentType: ContentType?,             // Opcional. MUSIC|PODCAST|UNKNOWN. NULL = no cambia.
    val artwork: ArtworkChange? = null         // Opcional. NULL = la carátula queda como está (US-043).
)
sealed interface ArtworkChange {
    data class Replace(val image: PreparedArtwork) : ArtworkChange   // La única imagen del archivo pasa a ser esta.
    data object Remove : ArtworkChange                               // El archivo queda sin ninguna imagen.
}
enum class TagField { TITLE, ARTIST, ALBUM, GENRE, TRACK_NUMBER, YEAR }   // Número: 1 a 999. Año: 1 a 9999.
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** etiquetas reescritas en disco + fila `Track` y dimensiones actualizadas; la vista del catálogo (C2) refleja la nueva clasificación. Las etiquetas que no se editan y el audio no cambian.
- **Evento emitido:** `OperationResult<Unit>`. Se informa solo el primer problema, en este orden:

```kotlin
// Failure(DomainError.EntityNotFound)     -> la pista ya no está en el catálogo.
// Failure(DomainError.ScanInProgress)     -> hay un escaneo u otra edición en curso. Escribir solo un tipo no cuenta.
// Failure(DomainError.TrackInUse)         -> es la pista actual del reproductor.
// Failure(DomainError.PermissionRevoked)  -> sin permiso de escritura SAF sobre la carpeta origen.
// Failure(DomainError.FileUnavailable)    -> el archivo ya no existe (=> pasa a MISSING, §5.2).
// Failure(DomainError.StorageFull)        -> no hay espacio para las copias de seguridad.
// Failure(DomainError.TagWriteFailed)     -> falló la escritura del archivo o del catálogo.
```

#### `TRG-META-02`: Cambiar o Quitar la Carátula de un Álbum

- **Tipo de Trigger (Entrada):** `ChangeAlbumArtworkUseCase(plan, change)`, tras la confirmación del Oyente (US-043). "Sin álbum" no la ofrece.
- **Descripción:** aplica el mismo `ArtworkChange` a cada pista del álbum, una tras otra y en su orden, con las reglas de `TRG-META-01`. No depende de la búsqueda activa. Sigue al salir de la pantalla o de la app: un trabajo de WorkManager mantiene el proceso, con el límite de Android de unos 10 minutos.
- **Antes de confirmar:** `ObserveAlbumArtworkPlanUseCase` observa qué pistas cambiarían y por qué no las demás: está en el reproductor, no se puede reproducir o su formato no lo permite, con un solo motivo y en ese orden. Al quitar, las que no tienen carátula no se mencionan. Se cambia lo que el Oyente vio al confirmar.

**Payload / Parámetros (Input):**

```kotlin
data class AlbumArtworkPlan(val entries: List<AlbumArtworkEntry>)
data class AlbumArtworkEntry(
    val trackId: TrackId,
    val title: String?,
    val exclusion: UnchangedReason?   // NULL = se cambiará.
)
```

**Respuesta / Salida (Output Esperado):**

- **Evento emitido:** `OperationResult<Unit>` al empezar: `Failure(DomainError.ScanInProgress)` si hay un escaneo u otra edición, y nada cambia.
- **Avance y resultado:** `ObserveAlbumArtworkStateUseCase` emite `AlbumArtworkState`. Un fallo en una pista no detiene las demás ni deshace las guardadas.

```kotlin
sealed interface AlbumArtworkState {
    data object Idle : AlbumArtworkState
    data class Saving(val current: Int, val total: Int, val isStopping: Boolean) : AlbumArtworkState
    data class Finished(val report: AlbumArtworkReport) : AlbumArtworkState   // Hasta que el Oyente lo ve.
}
data class AlbumArtworkReport(
    val isRemoval: Boolean,
    val changed: Int,
    val total: Int,                       // Las que se iban a cambiar al confirmar.
    val unchanged: List<UnchangedTrack>   // Todas las que no cambiaron, cada una con su motivo.
)
enum class UnchangedReason {
    IN_PLAYER, UNPLAYABLE, FORMAT_NOT_EDITABLE, NO_PERMISSION, STORAGE_FULL, GONE, NOT_SAVED, NOT_REACHED
}
```

- **Detener:** `StopAlbumArtworkUseCase` termina la pista en curso y deja las demás como `NOT_REACHED`.

#### `TRG-PLST-01`: Crear Playlist

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.Create`.
- **Descripción:** Crea una agrupación personalizada, vacía o con una primera pista ([RF-05]). Organización subjetiva independiente de los metadatos.

**Payload / Parámetros (Input):**

```kotlin
data class CreatePlaylist(
    val name: String,  // Obligatorio. No vacío tras trim. Máximo 100 caracteres visibles, contados antes del trim, y sin saltos de línea. No se exige unicidad global (el Oyente es soberano).
    val firstTrackId: TrackId? = null   // Opcional. Pista con la que se crea, al añadirla desde su menú (US-034). NULL => vacía.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** alta de fila `Playlist`, y de su primera pista si la lleva, en una sola transacción: se crea con la pista o no se crea. Visible en C2.
- **Evento emitido:** `OperationResult<PlaylistId>` — `Failure(DomainError.ValidationBlankName)` si el nombre queda vacío; `Failure(DomainError.EntityNotFound)` si `firstTrackId` no está en la biblioteca o está `MISSING`; `Failure(DomainError.StorageIo)` si no se puede guardar. En todos los casos, sin crear nada ni reintentar.
- **Nombre:** los saltos de línea se cambian por espacios y se quitan los espacios de los extremos. Lo que pase de 100 caracteres se descarta; un emoji cuenta como uno.

#### `TRG-PLST-02`: Renombrar Playlist

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.Rename`.
- **Descripción:** Cambia el nombre y actualiza `updatedAtMs` ([RF-05]).

**Payload / Parámetros (Input):**

```kotlin
data class RenamePlaylist(
    val playlistId: PlaylistId,  // Obligatorio. Debe existir.
    val newName: String          // Obligatorio. Mismas reglas que `name` en TRG-PLST-01.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** solo cambian `name` y `updatedAtMs` de esa `Playlist`; visible en C2.
- **Evento emitido:** `OperationResult<Unit>` — `Failure(DomainError.ValidationBlankName)` si el nombre queda vacío; `Failure(DomainError.EntityNotFound)` si la playlist no existe; `Failure(DomainError.StorageIo)` si no se puede guardar, sin cambiar nada ni reintentar.
- **Nombre:** se trata igual que en `TRG-PLST-01`. Si es el mismo que ya tiene, la pantalla no permite confirmar (US-033).

#### `TRG-PLST-03`: Poblar Playlist (Agregar Pistas)

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.AddTracks`.
- **Descripción:** Anexa una o más pistas al final de la playlist, asignando `position` contigua desde el máximo actual ([RF-05]/[F-8]). Operación **idempotente**: los `trackId` ya presentes se ignoran. La **clave primaria compuesta `(playlistId, trackId)`** de `PlaylistTrackCrossRef` (§2 modelo de dominio) hace que una pista aparezca **como máximo una vez** por playlist — los duplicados son imposibles por esquema.

**Payload / Parámetros (Input):**

```kotlin
data class AddTracksToPlaylist(
    val playlistId: PlaylistId,      // Obligatorio.
    val trackIds: List<TrackId>      // Obligatorio. No vacío. Orden de la lista = orden de anexado. Los ya presentes se ignoran (PK compuesta).
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** altas en `PlaylistTrackCrossRef` después de la última posición, en una sola transacción; `updatedAtMs` actualizado si se añadió alguna. No cambia la cola ni lo que suena.
- **Evento emitido:** `OperationResult<Int>` (nº de pistas efectivamente añadidas; 0 si ya estaban) — `EntityNotFound` si la playlist o algún track no existe, o si el track está `MISSING`; `StorageIo` si no se puede guardar, sin añadir nada ni reintentar.
- **Qué ve el Oyente (US-034):** añade las pistas de una en una, y solo desde las reproducibles: el menú de las `UNSUPPORTED` solo permite eliminar el archivo (`TRG-FILE-01`) y, dentro de una playlist, quitarlas (`TRG-PLST-04`). Si la pista ya estaba, se le avisa. Si pasa a `UNSUPPORTED` con el diálogo abierto, se añade.

#### `TRG-PLST-04`: Remover Pista de Playlist

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.RemoveTrack`.
- **Descripción:** Quita el vínculo pista↔playlist. Las demás pistas conservan su orden y no se renumeran, así que puede quedar un hueco ([F-8]). No afecta al `Track`, al archivo, a las demás playlists, a la cola ni al punto de escucha.

**Payload / Parámetros (Input):**

```kotlin
data class RemoveTrackFromPlaylist(
    val playlistId: PlaylistId,  // Obligatorio.
    val trackId: TrackId         // Obligatorio.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** baja en `PlaylistTrackCrossRef` y `updatedAtMs` actualizado, en una sola transacción. Si la pista no estaba, no cambia nada.
- **Evento emitido:** `OperationResult<Boolean>` — `true` si se quitó y `false` si ya no estaba, también si la pista o la playlist no existen (idempotente). `StorageIo` si no se puede guardar, sin quitar nada ni reintentar.
- **Qué ve el Oyente (US-035):** quita las pistas de una en una, sin confirmación, desde el menú de cada una dentro de la playlist. Se puede quitar cualquiera que se vea, también las `UNSUPPORTED`. Solo hay aviso si la pista se quitó o si falló.

#### `TRG-PLST-05`: Reordenar Pistas de Playlist

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.Reorder`.
- **Descripción:** Mueve una pista a otro lugar de la playlist. Reescribe todas las posiciones en **una sola transacción**, que quedan sin huecos aunque los hubiera, y preserva la unicidad `(playlistId, position)` ([F-8]).

**Payload / Parámetros (Input):**

```kotlin
data class Reorder(
    val playlistId: PlaylistId,          // Obligatorio.
    val orderedTrackIds: List<TrackId>,  // Obligatorio. Las pistas que se ven, todas, con la movida en su lugar nuevo. Sin las MISSING.
    val movedTrackId: TrackId            // Obligatorio. La pista que se movió.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** posiciones de `PlaylistTrackCrossRef` y `updatedAtMs` de la playlist, que solo cambia si cambió el orden. Las pistas `MISSING` no van en la lista y conservan su lugar: la movida queda justo antes de la que la sigue en la lista, o al final de la playlist. No cambian la cola, lo que suena ni las demás playlists.
- **Evento emitido:** `OperationResult<Unit>` — `ReorderMismatch` si la lista no es la que se ve hoy con esa pista movida, porque la playlist cambió. `StorageIo` si no se puede guardar. En los dos casos no cambia nada, y no se reintenta.
- **Qué ve el Oyente (US-036):** arrastra cada pista desde "≡", o usa "Subir" y "Bajar" con el lector de pantalla. No se puede con una búsqueda activa ni con una sola pista a la vista. Solo hay aviso si falla el guardado; si la playlist cambió, el movimiento se descarta sin aviso.

#### `TRG-PLST-06`: Eliminar Playlist

- **Tipo de Trigger (Entrada):** Comando C1 `PlaylistCommand.Delete`.
- **Descripción:** Borra la playlist; en cascada elimina sus vínculos `PlaylistTrackCrossRef` (no los tracks) ([RF-05], §3 modelo de dominio).

**Payload / Parámetros (Input):**

```kotlin
data class Delete(
    val playlistId: PlaylistId   // Obligatorio.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** desaparecen la `Playlist` y sus vínculos, en una sola transacción; visible en C2. No cambian las pistas, sus archivos ni sus puntos de escucha, las demás playlists, la cola ni lo que suena.
- **Evento emitido:** `OperationResult<Unit>` — `Failure(DomainError.EntityNotFound)` si la playlist no existe; `Failure(DomainError.StorageIo)` si no se puede guardar, sin cambiar nada ni reintentar.
- **Confirmación (US-037):** la pantalla la pide siempre, también con una playlist vacía. La orden no la lleva (P4).
- **Qué ve el Oyente (US-037):** el aviso "Playlist eliminada". Si falla el guardado, el diálogo sigue abierto con el mensaje de error; si la playlist ya no existía, se cierra sin aviso.

#### `TRG-FILE-01`: Eliminar Archivo Físico *(acción destructiva irreversible)*

- **Tipo de Trigger (Entrada):** Comando C1 `LibraryCommand.DeleteFile`, **precedido obligatoriamente por confirmación explícita del Oyente** (Invariante 5). La confirmación es un prerrequisito del contrato, no un parámetro opcional.
- **Descripción:** Elimina físicamente el archivo del dispositivo vía SAF y purga en cascada su `Track`, vínculos de playlist, `QueueItem` y `PlaybackProgress` ([RF-06], Invariante 2). Transición `AVAILABLE|UNSUPPORTED|MISSING → (purgado)` (§5.2). La purga y la limpieza de dimensiones huérfanas van en una sola transacción.
- **Orden:** primero se borra el archivo, después se purga el catálogo y al final cambia el motor. Si el archivo no se puede borrar, no cambia nada.
- **Qué ve el Oyente (US-038):** la opción está en el menú de cualquier pista de la biblioteca, también `UNSUPPORTED` y `MISSING`. El diálogo dice el nombre del archivo y de cuántas playlists saldrá. Un fallo se dice en el diálogo, que sigue abierto; si la pista o el archivo ya no estaban, se cierra y se avisa.

**Payload / Parámetros (Input):**

```kotlin
data class DeleteFile(
    val trackId: TrackId,        // Obligatorio. Pista/archivo a eliminar.
    val confirmed: Boolean       // Obligatorio. DEBE ser true; el caso de uso rechaza la operación si es false (Invariante 5).
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** archivo borrado del sistema de archivos + purga en cascada.
- **En la cola activa:** salen todos los lugares de la pista. Si es la actual, pasa a serlo la que sigue con las reglas de `TRG-QUEUE-02`, conservando el estado de la sesión, pero nunca otro lugar de la misma pista, y su punto de escucha no se guarda. Si no es la actual, lo que suena no cambia. Si no queda ninguna, la sesión se cierra.
- **Evento emitido:** `OperationResult<Unit>`.

```kotlin
// Failure(DomainError.ConfirmationRequired) -> confirmed=false (guardia de Invariante 5).
// Failure(DomainError.PermissionRevoked)    -> sin permiso SAF de borrado.
// Failure(DomainError.FileUnavailable)      -> el archivo ya no existía (se purga el registro igualmente => coherencia Invariante 2).
// Failure(DomainError.EntityNotFound)       -> la pista ya no está en el catálogo; no se borra ningún archivo.
// Failure(DomainError.ScanInProgress)       -> hay un escaneo o una edición en curso.
// Failure(DomainError.StorageIo)            -> el archivo no se pudo borrar; no cambia nada.
// Failure(DomainError.CatalogNotUpdated)    -> el archivo se borró, pero la purga falló. Se completa al repetir la orden o con el próximo escaneo.
```

---

### 2.3. Módulo: Ejecución Acústica (Motor de Reproducción)

*Canal C1/C3 (comandos de transporte) → efecto sobre `PlaybackState` (singleton persistido) y la máquina de estados runtime `PlaybackStatus` (§5.1). Gobierna el **Equilibrio de Continuidad** e **Invariante 6**. Al abandonar una pista `PODCAST` (pausa, detención, salto o cambio de cola), se persiste su marcador `PlaybackProgress` (§2 modelo de dominio), salvo la excepción del reinicio descrita en `TRG-PLAY-04`. Se borra cuando la pista termina (`TRG-ENV-04`). Mientras suena una pista de cualquier tipo, cada 10 s se guardan la sesión, como en pausa, y ese marcador si es `PODCAST`.*

*`TRG-PLAY-01` a `04` necesitan que el SO conceda el foco de audio. Si lo rechaza, la pista queda en `PAUSED`: ver "Orden rechazada" en `TRG-ENV-01`.*

*Un `PODCAST` empieza en su marcador siempre que pasa a ser la pista actual, lo pida el Oyente o llegue la cola por sí sola. Empieza en 0 si no tiene marcador, si este es igual o mayor que la duración del archivo o si el archivo no permite saltar; en este último caso tampoco se guarda. Reiniciarlo empieza siempre en 0.*

#### `TRG-PLAY-01`: Reproducir Contexto (Construir Cola)

- **Tipo de Trigger (Entrada):** Comando C1 `PlayerCommand.PlayContext`.
- **Descripción:** Construye la **Cola de Reproducción** a partir de un contexto de origen (álbum, artista, género, playlist, pestaña de pistas de la biblioteca, o selección ad-hoc) e inicia la reproducción desde una pista dada. Persiste `QueueItem` (doble orden `originalPosition`/`playbackPosition`, [F-3]) y actualiza `PlaybackState`. Transición `IDLE/STOPPED → PREPARING → PLAYING` (§5.1).

**Payload / Parámetros (Input):**

```kotlin
data class PlayContext(
    val source: PlaybackSource,      // Obligatorio. Define el conjunto y su orden secuencial base.
    val startTrackId: TrackId?,      // Opcional. Pista inicial; NULL => primera del contexto.
    val startShuffled: Boolean = false   // true => activa el aleatorio; false => rige el modo ya activo.
)
sealed interface PlaybackSource {
    data class Album(val albumId: Long) : PlaybackSource             // Sin las pistas UNKNOWN (US-041).
    data class Artist(val artistId: Long, val sort: TrackSort) : PlaybackSource  // Por Track.artistId, sin las UNKNOWN (US-045).
    data class Genre(val genreId: Long, val sort: TrackSort) : PlaybackSource    // Sin las pistas UNKNOWN (US-045).
    data class PlaylistRef(val playlistId: PlaylistId) : PlaybackSource
    data class Library(val contentType: ContentType?, val sort: TrackSort) : PlaybackSource  // Pestaña de pistas; NULL = "Todo".
    data class AdHoc(val trackIds: List<TrackId>) : PlaybackSource   // Selección explícita del Oyente.
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** cola persistida + `PlaybackState.currentQueueItemId` apuntando a la pista inicial; emisión de audio (C6) en tiempo sub-segundo ([RNF-02]).
- **Sesión guardada:** desde que se construye la cola queda como `PAUSED`, y así se mantiene mientras suena: es lo que se restaura si el SO cierra la aplicación (`TRG-ENV-05`).
- **Pestañas de pistas, géneros y artistas (`Library`, `Genre`, `Artist`):** la cola contiene toda la lista, en su mismo orden, aunque se toque un resultado de búsqueda. Queda fija: cambiar después el orden, la búsqueda o las etiquetas o el tipo de una pista no la modifica.
- **Repetición:** queda en `OFF`, guardada en la misma transacción que la cola (US-041). Si el contexto no tiene pistas reproducibles, no cambia.
- **Aleatorio activo o pedido:** la pista inicial queda primera y todas las demás después, al azar. Con `startShuffled = true` y sin `startTrackId`, la inicial es una pista `AVAILABLE` al azar. El motor baraja al cargar la cola, porque tiene el modo más reciente.
- **Punto de escucha (`PODCAST`):** antes de reemplazar la cola se guarda el de la pista que se abandona, con las reglas de `Next` (`TRG-PLAY-03`); con pulsaciones pendientes, el de la pista de partida. Solo después se lee el de la primera pista, que puede ser la misma. Si el contexto no tiene pistas reproducibles, no se guarda ni cambia nada.
- **Ninguna pista llega a sonar:** si todas figuran como `AVAILABLE` pero sus archivos fallan, la cola queda terminada (`QUEUE_ENDED`), sin notificación y con el servicio fuera del primer plano. La orden no promete al sistema un primer plano que quizá no llegue.
- **Evento emitido:** `OperationResult<Unit>` — `Failure(DomainError.EmptyPlayableQueue)` si ninguna pista del contexto es `AVAILABLE`.

#### `TRG-PLAY-02`: Alternar Play / Pausa

- **Tipo de Trigger (Entrada):** Comando C1 o C3 `PlayerCommand.TogglePlayPause` (equivale a `MediaButton` PLAY/PAUSE desde notificación/lockscreen, [RF-13]).
- **Descripción:** Conmuta entre `PLAYING` y `PAUSED`, y retoma la sesión detenida (`STOPPED`). Desde C3, reproducir y pausar también pueden llegar por separado (`TRG-ENV-03`). Al pausar persiste `resumeStatus=PAUSED`, `positionMs` y, si es PODCAST, `PlaybackProgress` (§5.1).

**Payload / Parámetros (Input):** `object TogglePlayPause` *(sin parámetros; opera sobre la pista actual)*

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** transición de estado reflejada en C2/C3 (mini-reproductor y notificación) y persistida en `PlaybackState`.
- **Sesión guardada:** al retomar una sesión detenida o terminada, también con `TRG-PLAY-03/04`, queda enseguida como `PAUSED`.
- **Sesión detenida:** continúa la misma pista desde `positionMs`. Si se detuvo en su final exacto, ocurre lo mismo que en su fin natural. Si ya no se puede reproducir o se eliminó del catálogo, suena la siguiente pista reproducible desde 0 o, si es `PODCAST`, desde su marcador, continuando por el principio con `RepeatMode.ALL`; si no queda ninguna, cola terminada.
- **Evento emitido:** ninguno (fire-and-forget); *no-op* seguro si el estado es `IDLE` o `QUEUE_ENDED`, desde cualquier superficie.

#### `TRG-PLAY-03` / `TRG-PLAY-04`: Siguiente / Anterior

- **Tipo de Trigger (Entrada):** Comandos C1/C3 `PlayerCommand.Next` / `PlayerCommand.Previous`.
- **Descripción:** Avanza/retrocede según `playbackPosition` respetando `RepeatMode`/`shuffle` ([RF-08]). `Previous` reinicia la pista actual si `positionMs > 3000`; con 3 s o menos salta a la anterior. Transición `→ PREPARING` (§5.1). Todo salto o reinicio termina en reproducción, aunque se partiera de `PAUSED`, salvo que agote la cola.
- **Pistas no reproducibles:** se omiten **en el sentido del movimiento** y no consumen una pulsación. `Previous` nunca lleva hacia adelante, salvo de la primera pista a la última con `RepeatMode.ALL` o con la cola terminada.
- **Bordes de la cola (`RepeatMode.OFF` y `ONE`):** `ONE` solo repite cuando la pista termina; el modo se mantiene sobre la pista que quede sonando.

  | Situación | Comando | Resultado |
  | --- | --- | --- |
  | Sin pista reproducible anterior | `Previous` | Reinicia la pista actual |
  | Sin pista reproducible posterior | `Next` | Cola terminada: `QUEUE_ENDED` |
  | Cola terminada | `Previous` | La pista en la que terminó suena desde 0, aunque sea `PODCAST` con marcador. Si ya no se puede reproducir, la reproducible más cercana hacia atrás; si no hay, la última reproducible del orden vigente |
  | Cola terminada, o sin cola | `Next` | *No-op* seguro, salvo después de encolar o mover |
  | Sin cola | `Previous` | *No-op* seguro |

- **Bordes de la cola (`RepeatMode.ALL`):** la cola se recorre como un círculo, también dentro de una ráfaga.

  | Situación | Comando | Resultado |
  | --- | --- | --- |
  | Última pista reproducible | `Next` | Suena la primera pista reproducible |
  | Primera pista reproducible, a 3 s o menos | `Previous` | Suena la última pista reproducible |
  | Única pista reproducible | `Next` / `Previous` | Reinicia la misma pista |
  | Cola terminada | `Next` | Suena la primera pista reproducible |
  | Cola terminada | `Previous` | Suena desde 0 la pista que señala la sesión; si no se puede reproducir, se sigue hacia atrás |

- **Cola terminada después de encolar (`TRG-QUEUE-01`) o de mover una pista (`TRG-QUEUE-03`):** en cualquier `RepeatMode`, `Next` reproduce la primera pista reproducible que sigue a la actual en el orden vigente. Si no hay ninguna, se aplican las reglas anteriores de la cola terminada. Dura hasta que vuelva a sonar una pista o la cola termine otra vez.

- **Cambio de modo durante una ráfaga:** todas las pulsaciones se resuelven con el modo activo al terminar la ráfaga.

- **Sesión detenida:** se aplican las mismas reglas sobre la pista y la posición guardadas. Si la cola termina, la notificación sigue retirada.
- **Punto de escucha (`PODCAST`):** se guarda al abandonar la pista. Reiniciar con `Previous`, o con `Next` si es la única pista reproducible, conserva la posición previa al reinicio hasta que la pista se abandone tras más de 3 s, se pause, se busque una posición (`TRG-PLAY-05`) o suene 10 s, cuando la reemplaza el guardado periódico. El final exacto de la pista nunca se guarda como punto de escucha.

**Payload / Parámetros (Input):** `object Next` / `object Previous`

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** nuevo `currentQueueItemId` y nueva emisión de audio. `positionMs=0`, salvo al **llegar** a un `PODCAST` con marcador, que inicia en `PlaybackProgress.positionMs`.
- **Cola terminada:** `resumeStatus=STOPPED`, `positionMs=0` y `currentQueueItemId` en la última pista reproducible. Igual si la cola se agota por `Next` o por el fin natural de la última pista.
- **Evento emitido:** ninguno; salto automático de pistas no `AVAILABLE` conforme a [RF-09].

#### `TRG-PLAY-05`: Buscar Posición (Seek)

- **Tipo de Trigger (Entrada):** Comando C1/C3 `PlayerCommand.SeekTo`.
- **Descripción:** Reposiciona el cursor de reproducción dentro de la pista actual sin cambiar de estado (`PLAYING`/`INTERRUPTED`/`PAUSED` se preservan; §5.1). Única excepción: llegar al final mientras suena.
- **Final de la pista:**

  | Estado | Resultado |
  | --- | --- |
  | `PLAYING` | Equivale al fin natural según `RepeatMode` (`TRG-ENV-04`) |
  | `INTERRUPTED` | Igual que en `PLAYING`, y la pista que sigue queda en `INTERRUPTED` |
  | `PAUSED` | Sigue en `PAUSED` al final. Al reproducir, ocurre lo de la fila anterior |

- **No admitido (*no-op* seguro):** sin sesión, sesión detenida, cola terminada, pista en preparación, duración desconocida, archivo que no permite saltar, o `playthroughId` distinto del actual.

**Payload / Parámetros (Input):**

```kotlin
data class SeekTo(
    val positionMs: Long   // Obligatorio. 0 <= positionMs <= Track.durationMs. Fuera de rango => se clampa.
    val playthroughId: Long // Obligatorio desde C1. Si la pista cambió o se reinició, la orden se descarta. C3 no lo envía.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** `PlaybackState.positionMs` se guarda de inmediato, en `PLAYING` y en `PAUSED`; C2/C3 reflejan la nueva posición. Si la pista es `PODCAST`, también se actualiza `PlaybackProgress`, salvo en el final exacto, que conserva el último punto.
- **Evento emitido:** ninguno.

#### `TRG-PLAY-06`: Detener

- **Tipo de Trigger (Entrada):** Comando C1/C3 `PlayerCommand.Stop`.
- **Descripción:** Cierra la sesión activa: `→ STOPPED`, persiste `resumeStatus=STOPPED`, la pista y `positionMs`, conserva la cola y libera el foco de audio ([RF-07]). La sesión se puede retomar con `TRG-PLAY-02` a `04`. El servicio deja de estar en primer plano, pero sigue vivo mientras la aplicación siga abierta.
- **Prevalece** sobre una pista en preparación, un salto automático y las pulsaciones pendientes de `Next`/`Previous`: estas se descartan y la sesión queda en la pista y la posición de partida.
- **Punto de escucha (`PODCAST`):** se guarda la posición, salvo que la pista no haya empezado a sonar, esté en su final exacto o siga vigente la excepción del reinicio (`TRG-PLAY-04`). La excepción se mantiene con la sesión detenida y al retomarla.
- **Origen C3:** descartar la notificación equivale a detener.
- ***No-op* seguro:** sin sesión, sesión ya detenida o cola terminada.

**Payload / Parámetros (Input):** `object Stop`

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** motor en `STOPPED`; notificación siempre retirada. No reaparece hasta que una pista vaya a sonar.
- **Evento emitido:** ninguno.

#### `TRG-PLAY-07`: Cambiar Modo de Repetición

- **Tipo de Trigger (Entrada):** C1 y botón "Repetición" de los controles del sistema (C3): orden de avanzar el modo, sin parámetros. Otras aplicaciones y dispositivos (C3): orden de fijar un modo concreto.
- **Descripción:** Establece `RepeatMode` (OFF|ONE|ALL) y lo persiste en `PlaybackState` ([RF-08]).
- **Avance (C1 y botón de C3):** `OFF → ALL → ONE → OFF`. Lo resuelve el motor sobre el modo vigente, para no perder pulsaciones rápidas.
- **No interrumpe:** no reproduce, pausa ni mueve la posición. Se aplica desde el siguiente fin de pista, fallo u orden.
- **Se conserva** al cambiar de pista, al modificar la cola, al detener y al cerrar la aplicación. **Se desactiva** al reproducir contenido desde la biblioteca (`TRG-PLAY-01`).
- ***No-op* seguro:** sin sesión, o si el modo pedido ya es el activo.

**Payload / Parámetros (Input):** al avanzar, ninguno. Al fijar: `mode: RepeatMode` (OFF | ONE | ALL, §4 modelo de dominio).

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** `PlaybackState.repeatMode` actualizado; reflejado en C2/C3.
- **Evento emitido:** ninguno.

#### `TRG-PLAY-08`: Fijar Aleatorio (Shuffle)

- **Tipo de Trigger (Entrada):** C1 y botón "Aleatorio" de los controles del sistema (C3): orden de alternar, sin parámetros. Otras aplicaciones y dispositivos (C3): orden de fijar un valor concreto.
- **Descripción:** Activa/desactiva shuffle de forma **reversible** ([F-3]): al activar recalcula `playbackPosition` preservando `originalPosition`; al desactivar restaura `playbackPosition ← originalPosition`. Persiste `shuffleEnabled` y el orden en una sola transacción.
- **Orden al activar:** la pista actual queda primera y todas las demás después, al azar, incluidas las ya escuchadas. Cada activación genera un orden nuevo, que no cambia entre vueltas de `RepeatMode.ALL`.
- **Alternancia (C1 y botón de C3):** la resuelve el motor sobre el modo vigente, para no perder pulsaciones rápidas.
- **No interrumpe:** no reproduce, pausa ni mueve la posición, tampoco con la sesión detenida o la cola terminada. Durante una ráfaga de saltos, todas las pulsaciones se cuentan sobre el orden vigente al terminar.
- **Independiente de `RepeatMode`.** En una racha de fallos, cambiar el orden no permite reintentar las pistas que ya fallaron.
- **Se conserva** al cambiar de contenido, al detener y al cerrar la aplicación.
- ***No-op* seguro:** sin sesión, o si el modo pedido ya es el activo (no se vuelve a barajar).

**Payload / Parámetros (Input):** al alternar, ninguno. Al fijar: `enabled: Boolean`.

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** cola reordenada por `playbackPosition`, puntero `currentQueueItemId` preservado; `PlaybackState.shuffleEnabled` persistido.
- **Evento emitido:** ninguno.

#### `TRG-QUEUE-01`: Encolar una Pista (Añadir a la cola / Reproducir a continuación)

- **Tipo de Trigger (Entrada):** Comando C1 `PlayerCommand.Enqueue`.
- **Descripción:** Inserta una pista en la **cola activa sin reconstruirla** (SDD §3.2: la cola "puede ser modificada en tiempo real"). Reescribe `originalPosition`/`playbackPosition` sin huecos en una sola transacción ([F-8]). A diferencia de las playlists, la cola **admite el mismo `trackId` repetido** (§2/§3 modelo de dominio).
- **Lugar en los dos órdenes:** la pista ocupa el mismo lugar relativo en el orden de reproducción y en el original, también con el aleatorio activo. Las demás conservan su orden relativo.

  | Modo | Orden de reproducción | Orden original |
  | --- | --- | --- |
  | `PLAY_NEXT` | Justo después de la pista actual, delante de las encoladas antes así | Justo después de la pista actual |
  | `APPEND` | Al final | Al final |

- **No interrumpe:** no reproduce, pausa ni mueve la posición. Con la sesión detenida o la cola terminada, tampoco inicia la reproducción.
- **Pista actual:** la que muestran las superficies. Durante una ráfaga de saltos, las pulsaciones se cuentan sobre la cola ya ampliada.
- **Cola terminada:** después de encolar, `Next` continúa desde la pista actual en cualquier `RepeatMode` (`TRG-PLAY-03`).
- **Sin cola cargada en el motor:** no encola ni cambia la cola guardada de una sesión anterior. Si se está restaurando (`TRG-ENV-05`), espera a que termine y añade la pista a la cola restaurada.
- **Orden de llegada:** si se encola justo después de `TRG-PLAY-01`, la pista va a la cola nueva.

**Payload / Parámetros (Input):**

```kotlin
data class Enqueue(
    val trackId: TrackId,      // Obligatorio.
    val mode: EnqueueMode      // Obligatorio.
)
enum class EnqueueMode { PLAY_NEXT, APPEND }
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** alta en `QueueItem` con los dos órdenes recompactados; `currentQueueItemId` inalterado.
- **Evento emitido:** `OperationResult<Unit>`: `Failure(DomainError.NoActiveSession)` si no hay cola cargada, que prevalece; `Failure(DomainError.EntityNotFound)` si la pista ya no está en la biblioteca.

#### `TRG-QUEUE-02`: Remover de la Cola

- **Tipo de Trigger (Entrada):** Comando C1 `PlayerCommand.RemoveFromQueue`.
- **Descripción:** Elimina un `QueueItem` de la cola activa y **recompacta** ambos órdenes ([F-8]). Las demás pistas conservan su orden relativo en los dos. No cambia la biblioteca, el archivo ni los modos de aleatorio y repetición.
- **Si no es la pista actual:** no altera lo que suena, la posición ni el estado.
- **Si es la pista actual:** pasa a serlo la primera reproducible que la sigue en el orden vigente; con `RepeatMode.ALL`, se continúa por el principio. Empieza en su punto de inicio: si es `PODCAST`, en su marcador. Se guarda el punto de escucha de la quitada con las reglas de `Next`.

  | Estado antes de quitar la actual | Hay una pista que sigue | No hay ninguna |
  | --- | --- | --- |
  | `PLAYING`, `PREPARING`, `ERROR` | Suena. Si no llega a cargar, se prueba la siguiente | `QUEUE_ENDED` |
  | `INTERRUPTED` | Queda en `INTERRUPTED`, sin pedir el foco. Si no llega a cargar, se prueba la siguiente, que queda en `PAUSED` | `QUEUE_ENDED` |
  | `PAUSED` | Queda en `PAUSED`. Si no llega a cargar, se prueba la siguiente | `QUEUE_ENDED` |
  | `STOPPED` | Queda en `STOPPED`; se comprueba al reproducir | `QUEUE_ENDED` |
  | `QUEUE_ENDED` | `STOPPED` en esa pista | `QUEUE_ENDED` |

- **Cola terminada al quitar:** señala la pista reproducible más cercana antes de la quitada o, si no hay, la más cercana que quede, primero hacia atrás. Si se quitan las pistas encoladas después del final, `Next` vuelve a depender solo de `RepeatMode`.
- **Cola vacía:** la sesión se cierra y queda en `IDLE`, sin controles del sistema. **Excepción:** si la pista actual se eliminó de la biblioteca y está en `PLAYING` o `PAUSED`, la sesión sigue hasta que termina o hasta `Next`, `Previous` o `Stop`, en cualquier `RepeatMode`. Encolar una pista antes anula ese cierre. No rige si el Oyente eliminó el archivo (`TRG-FILE-01`).
- **Ráfaga de saltos en curso:** al quitar otra pista, las pulsaciones se cuentan sobre la cola reducida. Al quitar la actual, se descartan y se actúa como en `PLAYING`, salvo que el Oyente haya pausado durante la ráfaga.

**Payload / Parámetros (Input):**

```kotlin
data class RemoveFromQueue(
    val queueItemId: Long   // Obligatorio. Identifica la POSICIÓN de cola (QueueItem.id), no el trackId (evita ambigüedad con repetidos, [F-2]).
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** baja de `QueueItem` + recompactación, puntero y punto de escucha en una sola transacción. Con la cola vacía, el puntero queda en `NULL`.
- **Evento emitido:** `OperationResult<Unit>`: `Failure(DomainError.NoActiveSession)` si no hay cola cargada; `Failure(DomainError.EntityNotFound)`, sin efecto, si el item ya no está en la cola.

#### `TRG-QUEUE-03`: Reordenar la Cola

- **Tipo de Trigger (Entrada):** Comando C1 `PlayerCommand.ReorderQueue`.
- **Descripción:** Cambia de lugar un `QueueItem` de la cola activa y reescribe los dos órdenes sin huecos en una sola transacción ([F-8]). Las demás pistas conservan su orden relativo. El puntero `currentQueueItemId` se conserva (apunta a la posición, no al índice, [F-2]).
- **Órdenes que cambian:**

  | Aleatorio | Orden de reproducción | Orden original |
  | --- | --- | --- |
  | Desactivado | Cambia | Cambia igual: el orden hecho a mano se conserva al alternar el aleatorio |
  | Activo | Cambia | No cambia: al desactivar el aleatorio, el movimiento se pierde ([F-3]) |

- **No interrumpe:** no reproduce, pausa ni cambia la pista actual, su posición, los modos ni ningún punto de escucha, aunque se mueva la actual.
- **Cola terminada:** sigue terminada. Después de mover, `Next` continúa desde la pista actual en cualquier `RepeatMode` (`TRG-PLAY-03`).
- **Ráfaga de saltos en curso:** las pulsaciones se cuentan desde la pista de partida y sobre el orden nuevo.
- **Pistas eliminadas de la biblioteca:** no están en la lista que se reordena, pero conservan su lugar en el motor, también la actual. Si otra se suelta justo en ese lugar, queda después.
- **Cola distinta de la que se reordenó:** si cambió su contenido o su orden, el movimiento se descarta. Soltar una pista donde estaba no tiene efecto.

**Payload / Parámetros (Input):**

```kotlin
data class ReorderQueue(
    val orderedQueueItemIds: List<Long>,  // Obligatorio. Permutación EXACTA de los QueueItem.id de la cola actual, en el orden de reproducción pedido.
    val movedQueueItemId: Long            // Obligatorio. El QueueItem que cambia de lugar; sin él, las dos listas deben coincidir.
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** los dos órdenes recompactados en `QueueItem`; `currentQueueItemId` inalterado.
- **Evento emitido:** `OperationResult<Unit>`: `Failure(DomainError.NoActiveSession)` si no hay cola cargada; `Failure(DomainError.ReorderMismatch)`, sin efecto, si la lista no es la cola actual con `movedQueueItemId` en otro lugar.

---

### 2.4. Módulo: Interacciones Originadas por el Entorno (SO / Hardware / Motor)

*Triggers **no iniciados por el Oyente** (Canales C4/C6 y eventos internos del motor). El sistema es el **consumidor**: reacciona para preservar los equilibrios de Continuidad y Soberanía.*

#### `TRG-ENV-01`: Cambio de Foco de Audio

- **Tipo de Trigger (Entrada):** Evento C4 — callback `AudioManager.OnAudioFocusChangeListener` del SO.
- **Descripción:** El SO notifica ganancia/pérdida del foco de audio (llamada, otra app, notificación). El motor reacciona según [RF-10] / Perturbación 6 (§4.2 SDD).

**Payload / Parámetros (Input):**

```kotlin
sealed interface AudioFocusEvent {
    data object LossTransient : AudioFocusEvent           // Exige silencio y va a terminar, p. ej. una llamada => INTERRUPTED.
    data object LossTransientCanDuck : AudioFocusEvent    // Permite seguir sonando => atenúa el volumen, sigue PLAYING.
    data object LossPermanent : AudioFocusEvent           // Otra aplicación reproduce música o video => PAUSED (no autoreanuda).
    data object Gain : AudioFocusEvent                    // Restaura el volumen, o reanuda si sigue en INTERRUPTED.
}
```

**Respuesta / Salida (Output Esperado):**

- **Punto de escucha (`PODCAST`):** se guarda en el momento en que el audio se calla, salvo que siga vigente la excepción del reinicio (`TRG-PLAY-04`), que se mantiene. Atenuar el volumen no lo guarda.
- **Estado / Efecto:** transición `PLAYING → PLAYING(ducking)`, `PLAYING → INTERRUPTED` o `PLAYING → PAUSED` según el tipo (§5.1). El audio de Sonus **nunca se superpone** a una app con prioridad ([RF-10]). El tipo lo eligen el SO y la otra aplicación. En pausa, detenida, con la cola terminada o sin sesión, no cambia nada.
- **Límite de la espera (`INTERRUPTED`):** 2 minutos, incluidos, desde que empieza la interrupción, también con el dispositivo en reposo y si la pista aún se preparaba. Al superarlo, `PAUSED`. Otra interrupción antes de volver a sonar no lo reinicia.
- **Fin de la espera sin reanudar:** límite superado, `LossPermanent`, pausar, detener, `TRG-ENV-02`, cola terminada, sesión cerrada, orden rechazada por el SO, o un archivo que falla al prepararse durante la espera: la sesión pasa a la siguiente pista reproducible, en `PAUSED`.
- **Órdenes durante la espera:** solo reproducir, `Next`, `Previous` y `PlayContext` piden el foco, una vez cada una; `Next` y `Previous`, al llegar a su destino. Buscar, encolar, quitar, mover y cambiar los modos no lo piden, y la espera sigue con el mismo límite.
- **Orden rechazada:** si el SO no concede el foco, por ejemplo durante una llamada, la orden se cumple en todo menos en sonar: la pista queda en `PAUSED` donde iba a empezar, y se guarda la sesión. Si `Next` agota la cola, no se pide el foco. La notificación no aparece hasta que una pista vaya a sonar; si ya estaba, se mantiene. A las órdenes de C1 se les avisa por `TRG-OBS-03`.
- **Sesión guardada:** al callar, `resumeStatus=PAUSED` con la posición exacta. Al continuar no se guarda nada. Atenuar el volumen tampoco la guarda.
- **Segundo plano:** en `INTERRUPTED`, el servicio sigue en primer plano y quitar Sonus de recientes no lo cierra.
- **Evento emitido:** actualización de estado por C2/C3.

#### `TRG-ENV-02`: Desconexión de Salida de Audio (Becoming Noisy)

- **Tipo de Trigger (Entrada):** Evento C4 — broadcast `AudioManager.ACTION_AUDIO_BECOMING_NOISY` (auriculares desconectados / Bluetooth desvinculado).
- **Descripción:** **Pausa instantánea** de la reproducción para evitar emisión inesperada por el altavoz ([RF-11] / Perturbación 7). Sonus no reanuda por sí mismo: hace falta una orden.

**Payload / Parámetros (Input):** *(broadcast sin datos de payload relevantes)*

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** `PLAYING`, `PREPARING` e `INTERRUPTED` pasan a `PAUSED`. En los demás estados no cambia nada, tampoco lo guardado. No hay autoreanudación al reconectar.
- **Órdenes de un dispositivo:** un "Reproducir" que envíen unos auriculares o un coche al conectarse se cumple como cualquier otro (`TRG-ENV-03`).
- **Órdenes en curso:** la que se dio antes de la desconexión se cumple en todo menos en sonar: la pista queda en `PAUSED` donde iba a empezar. Si no se puede reproducir, queda en pausa la siguiente reproducible, o `QUEUE_ENDED` si no hay. Una orden posterior suena con normalidad, aunque la anterior siga en curso.
- **Limitación:** si la desconexión llega antes de que el servicio reciba la orden de `PlayContext`, la cola nueva suena por la salida activa.
- **Sesión guardada:** `resumeStatus=PAUSED` con la posición exacta o, si la pista se preparaba, con la posición en la que iba a empezar.
- **Punto de escucha (`PODCAST`):** se guarda con las mismas reglas que en `TRG-ENV-01`.
- **Foco de audio:** se suelta. Al pausar el Oyente, en cambio, se conserva.
- **Notificación:** se mantiene. Si aún no había, no aparece hasta que una pista vaya a sonar.
- **Evento emitido:** actualización de estado por C2/C3.

#### `TRG-ENV-03`: Comando de Transporte de Medios (MediaButton)

- **Tipo de Trigger (Entrada):** Evento C3 — `MediaSession.Callback` desde la notificación persistente, la pantalla de bloqueo o auriculares con botón ([RF-13]).
- **Descripción:** Traduce comandos de transporte del SO a los comandos internos del módulo 2.3 (play/pause/next/previous/seek/stop/repeat/shuffle). Es el **espejo en segundo plano** del Canal C1.
- **Botones:** "Aleatorio", "Anterior", "Reproducir" o "Pausar", "Siguiente" y "Repetición". Si no caben, tienen prioridad los tres centrales. No hay botón "Detener": equivale a descartar la notificación.
- **Qué se ofrece en cada estado:** lo mismo que en la pantalla de reproducción completa.

  | Estado | Anterior | Reproducir o pausar | Siguiente | Aleatorio y Repetición | Buscar |
  | --- | --- | --- | --- | --- | --- |
  | `PLAYING` | Sí | Pausar | Sí | Sí | Si la pista lo permite |
  | `INTERRUPTED` | Sí | Pausar | Sí | Sí | Si la pista lo permite |
  | `PREPARING` | Sí | Pausar | Sí | Sí | No |
  | `PAUSED` | Sí | Reproducir | Sí | Sí | Si la pista lo permite |
  | `QUEUE_ENDED` | Sí | No | Con `RepeatMode.ALL` o `canContinueQueue` | Sí | No |
  | `ERROR` | Sí | No | Sí | Sí | No |
  | `STOPPED` (sin notificación; solo auriculares y otras aplicaciones) | Sí | Reproducir | Sí | Sí | No |

- **Órdenes permitidas:** solo las de `MediaButtonCommand`, y solo si el estado las ofrece. Cualquier otra se ignora: cambiar la cola, reproducir otro contenido, saltar a una pista, avanzar o retroceder unos segundos, o cambiar la velocidad o el volumen de Sonus. El servicio no es público, así que otra aplicación tampoco puede enviarle órdenes sin pasar por la sesión de medios.
- **Reproducir o pausar por separado:** reproducir mientras suena, o pausar en pausa, no cambia nada. Reproducir en `INTERRUPTED` intenta recuperar el foco (`TRG-ENV-01`).
- **Auriculares:** un toque alterna y cada dos toques seguidos avanzan una pista. El tercero cuenta como un toque nuevo. El doble toque no se aplica a la notificación.
- ***No-op* seguro:** sin sesión, o si el estado no ofrece la orden. Un botón pulsado sin sesión retira la notificación.

**Payload / Parámetros (Input):**

```kotlin
sealed interface MediaButtonCommand {
    data object PlayPause : MediaButtonCommand   // -> TRG-PLAY-02
    data object Play : MediaButtonCommand        // -> TRG-PLAY-02
    data object Pause : MediaButtonCommand       // -> TRG-PLAY-02
    data object Next : MediaButtonCommand        // -> TRG-PLAY-03
    data object Previous : MediaButtonCommand    // -> TRG-PLAY-04
    data class SeekTo(val positionMs: Long) : MediaButtonCommand  // -> TRG-PLAY-05
    data object Stop : MediaButtonCommand        // -> TRG-PLAY-06
    data class SetRepeatMode(val mode: RepeatMode) : MediaButtonCommand  // -> TRG-PLAY-07
    data class SetShuffle(val enabled: Boolean) : MediaButtonCommand     // -> TRG-PLAY-08
    data object CycleRepeatMode : MediaButtonCommand  // -> TRG-PLAY-07, botón "Repetición"
    data object ToggleShuffle : MediaButtonCommand    // -> TRG-PLAY-08, botón "Aleatorio"
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** idéntico al del comando interno equivalente; el `MediaSession` publica el nuevo `PlaybackState` al SO.
- **Evento emitido:** actualización de metadatos y estado en la sesión de medios (C3).

#### `TRG-ENV-04`: Fin o Fallo de Pista *(evento interno del motor)*

- **Tipo de Trigger (Entrada):** Evento interno del Motor de Reproducción (callback del reproductor de medios): pista completada, error de decodificación o archivo ausente.
- **Descripción:** Núcleo de la **Invariante 6** y [RF-09]. Ante fin normal avanza según `RepeatMode`; ante error marca el `Track` según la causa y **salta automáticamente a la siguiente pista `AVAILABLE`**, sin interrumpir la sesión. Si la pista falla **antes de empezar a sonar** tras un `Previous`, el salto continúa hacia atrás (`TRG-PLAY-04`); si ya estaba sonando, salta a la siguiente. Solo cae a `QUEUE_ENDED` si no queda ninguna pista válida. Todo cambio de pista, también el automático, actualiza `currentQueueItemId`.
- **Según `RepeatMode`:**

  | Modo | Fin normal | Fallo |
  | --- | --- | --- |
  | `OFF` | Siguiente pista; en la última, cola terminada | Siguiente pista; si no queda ninguna, cola terminada |
  | `ALL` | Siguiente pista; en la última, la primera | Siguiente pista, continuando por el principio |
  | `ONE` | La misma pista desde 0 | Siguiente pista, que pasa a ser la que se repite; si no queda ninguna, cola terminada |

- **Marca según la causa:**

  | Causa | Marca |
  | --- | --- |
  | Archivo dañado o cortado, formato no soportado, o sin audio aunque el reproductor no comunique un error | `UNSUPPORTED` |
  | El archivo no existe, y su Carpeta Fuente se puede consultar | `MISSING` |
  | Sin acceso, Carpeta Fuente que no se puede consultar, error de lectura pasajero, decodificador que no arranca o causa dudosa | Ninguna |

- **Pistas ya marcadas:** se omiten sin abrir su archivo y sin aviso, también en el avance automático.
- **Sin espera:** no se reintenta la lectura. Ni marcar ni avisar retrasan el salto; si la marca no se puede guardar, la reproducción continúa.
- **Sin bucles vacíos (`ALL`):** una pista que falló no se reintenta hasta que otra llegue a su final o el Oyente cambie de pista. Si fallan todas, cola terminada en la última que llegó a sonar.
- **Repetir es reiniciar:** la sesión guardada queda en `positionMs = 0` de la misma pista y cambia `playthroughId`. Un `PODCAST` que se repite inicia en 0.
- **Punto de escucha (`PODCAST`):** al terminar la pista se borra su `PlaybackProgress`, aunque lo protegiera un reinicio y también si el Oyente la llevó hasta el final. Un fallo lo conserva. La pista que entra por avance automático o tras un fallo inicia en su marcador, sin que se oiga antes su comienzo.

**Payload / Parámetros (Input):**

```kotlin
sealed interface TrackEndEvent {
    data object Completed : TrackEndEvent                     // Fin normal => siguiente según RepeatMode/shuffle.
    data class DecodeError(val trackId: TrackId) : TrackEndEvent   // => Track.availability = UNSUPPORTED; salta.
    data class FileMissing(val trackId: TrackId) : TrackEndEvent   // => Track.availability = MISSING; salta y marca para purga.
    data class Unreadable(val trackId: TrackId) : TrackEndEvent    // => Sin marca: sigue AVAILABLE; salta.
}
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** transición `PLAYING/PREPARING → ERROR → PREPARING(siguiente)` o `→ QUEUE_ENDED` (§5.1); el `Track` afectado cambia de disponibilidad (§5.2).
- **Evento emitido:** un solo aviso por fallos seguidos, por `TRG-OBS-04`, sin detener el flujo de escucha.

#### `TRG-ENV-05`: Terminación Forzada y Restauración de Sesión

- **Tipo de Trigger (Entrada):** Evento C4 — el SO termina el proceso (OOM kill, políticas MIUI/HyperOS); posteriormente, la aplicación pasa a estar visible sin sesión cargada, sin importar por qué se cerró. Que el servicio arranque por sí solo no restaura nada.
- **Descripción:** Al volver, el sistema **restaura la sesión** releyendo `PlaybackState` + `QueueItem` (ordenados por `playbackPosition`) y reposicionando con `currentQueueItemId`, en **< 2 s** ([RNF-05] / Perturbación 3). Transición `IDLE → restauración`. **Sin autoplay:** se restaura según `resumeStatus` (`PAUSED`/`STOPPED`), nunca en `PLAYING`.
- **Exactitud:** la sesión que no sonaba vuelve exacta. La que sonaba, en el último guardado: hasta 10 s antes.
- **No cambia nada más:** no pide el foco de audio, no muestra la notificación ni avisa al Oyente, y solo reescribe lo guardado si corrige la pista o la posición.
- **Pista actual eliminada o marcada:** la siguiente reproducible en el orden vigente y, si no hay, la primera de la cola, en cualquier `RepeatMode`. Empieza en 0 o, si es `PODCAST`, en su marcador.
- **Archivo que falla:** en pausa se comprueba al restaurar y se aplica `TRG-ENV-04`, sin que suene nada. Detenida, se comprueba al retomarla.
- **Posición:** si es mayor que la duración o el archivo no permite buscar, 0. En el final exacto se conserva, y reproducir equivale al fin natural.
- **Cola terminada:** vuelve detenida en su última pista, desde 0.
- **Mientras se restaura:** manda el Oyente. Si reproduce otro contenido, la sesión guardada no llega a cargarse; si reproduce antes de que la pista esté lista, suena en cuanto lo está.

**Payload / Parámetros (Input):** *(no hay comando del Oyente; la presentación lo pide cada vez que pasa a estar visible)*

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** pista, `positionMs`, cola (doble orden) y modo restaurados; motor listo para reanudar desde `positionMs`.
- **Evento emitido:** estado de sesión rehidratado publicado por C2/C3; `NowPlayingState.isRestoring` mientras se lee. Sin nada que restaurar, o si no se puede leer, `Failure(DomainError.NoActiveSession)`: la presentación muestra la biblioteca sin mensaje y lo guardado se conserva.

---

### 2.5. Módulo: Navegación y Observación de Estado (Consulta)

*Canal C1 (consulta) → Canal C2 (flujo observable). Sirve al **Equilibrio de Organización** y a la latencia sub-500ms ([RNF-01]). Puramente estructural — sin definir presentación visual.*

#### `TRG-NAV-01`: Consultar / Filtrar Catálogo

- **Tipo de Trigger (Entrada):** Consulta C1 `LibraryQuery.Browse` (observada, no imperativa: retorna un flujo que se re-emite ante cambios del catálogo).
- **Descripción:** Intersecta las dimensiones taxonómicas (Género, Artista, Álbum, Tipo) y las agrupaciones (Playlist) para producir la vista filtrada ([RF-12]). Se apoya en los índices de navegación del modelo de dominio para cumplir [RNF-01].

**Payload / Parámetros (Input):**

```kotlin
data class BrowseQuery(
    val contentType: ContentType? = null,   // Filtro por tipo (MUSIC/PODCAST/UNKNOWN); NULL = todos.
    val genreId: Long? = null,               // Filtro por género (FK). NULL = todos.
    val artistId: Long? = null,              // Filtro por artista de la PISTA (Track.artistId, ver [F-7]).
    val albumId: Long? = null,               // Filtro por álbum.
    val playlistId: PlaylistId? = null,      // Restringe a los tracks de una agrupación, en su orden: `sort` y las dimensiones no se aplican.
    val availability: TrackAvailability? = null, // p. ej. ocultar UNSUPPORTED. NULL = todos.
    val sort: TrackSort = TrackSort.TITLE_ASC,   // Orden de presentación (dato NO comportamental).
    val textFilter: String? = null,         // Filtro textual local sobre título/artista/álbum. NULL = sin filtro.
    val isDefinedOnly: Boolean = false      // true = sin las pistas UNKNOWN.
)
enum class TrackSort { TITLE_ASC, TITLE_DESC, ALBUM_ASC, ARTIST_ASC, DATE_ADDED_DESC, TRACK_NUMBER_ASC }
```

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `Flow<List<TrackView>>` (Canal C2), donde `TrackView` es el modelo de dominio proyectado para presentación (los centinelas id=1 y `title=NULL` se resuelven a la etiqueta localizada en la capa de presentación, §1). La ausencia de coincidencias devuelve **lista vacía**, no un error.
- **Orden propio:** dentro de un álbum rige el número de pista y dentro de una playlist, el orden del Oyente. `sort` no los cambia (US-010, US-034).
- **Pistas sin definir (`UNKNOWN`):** géneros, artistas y álbumes no las muestran ni las cuentan, en ningún nivel, y buscar desde ellos tampoco las encuentra. La carátula del álbum no sale de ellas. Sí están en "Todo", en "Sin definir" y en las playlists (US-041).
- **Consulta aparte, los números de un álbum:** la ayuda de `TRG-META-01` busca el álbum por su nombre y su artista exactos, no por su identificador, e incluye las pistas `UNKNOWN`, porque su archivo ya ocupa un número (US-042).

#### `TRG-NAV-02`: Observar las Playlists

- **Tipo de Trigger (Entrada):** Consulta C1 observada: se vuelve a emitir cuando cambian las playlists.
- **Descripción:** Lista las playlists del Oyente para la pestaña "Playlists" de la biblioteca ([RF-05]/[RF-12]). Van en orden alfabético, sin distinguir mayúsculas ni tildes y con la "ñ" después de la "n". Entre nombres iguales para ese orden, va primero la creada antes. `TrackSort` y el filtro textual no la afectan.

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `Flow<List<PlaylistView>>` (Canal C2). Sin playlists es una lista vacía, no un error.

```kotlin
data class PlaylistView(
    val id: PlaylistId,
    val name: String,
    val trackCount: Int   // Incluye las UNSUPPORTED y no las MISSING, que no se ven en ninguna lista (US-034).
)
```

#### `TRG-OBS-01`: Observar Estado de Reproducción

- **Tipo de Trigger (Entrada):** Suscripción C2 `PlayerQuery.ObserveNowPlaying` (canal de salida continuo).
- **Descripción:** Expone el estado en tiempo real del Motor de Reproducción a la presentación (mini-reproductor y pantalla completa) y, en paralelo, alimenta el `MediaSession` (C3) para la notificación/lockscreen ([RF-13]). Alimenta el Bucle de Control de Reproducción (SDD §4.1).
- **Entre dos pistas:** cuando una termina o falla, `currentTrack` sigue siendo la anterior, en `PREPARING`, hasta que la siguiente se puede reproducir. Las pistas que se omiten no se publican.
- **Cambios en la biblioteca:** si un escaneo o una edición cambian la pista actual, `currentTrack` se renueva sin tocar la posición ni el estado (US-040). Si se elimina de la biblioteca, sus datos se mantienen hasta el siguiente cambio de la reproducción.
- **Notificación (C3):** muestra el mismo título y artista que este estado, con "Sin título" o "Sin artista" si faltan. Tocarla abre la pantalla de reproducción completa; con el aviso de un escaneo en pantalla se ve el aviso. Si el sistema cerró Sonus, se abre con la sesión restaurada (`TRG-ENV-05`), y la biblioteca solo si no hay nada que restaurar. Un botón pulsado sin sesión no reproduce nada y retira la notificación.

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `StateFlow<NowPlayingState>` (Canal C2).

```kotlin
data class NowPlayingState(
    val status: PlaybackStatus,      // IDLE|PREPARING|PLAYING|INTERRUPTED|PAUSED|STOPPED|QUEUE_ENDED|ERROR (runtime, §4/§5.1). NO se persiste.
    val currentTrack: TrackView?,    // Pista actual proyectada; NULL si IDLE/cola vacía.
    val positionMs: Long,            // Posición actual (ms).
    val durationMs: Long,            // Duración de la pista actual (ms). 0 si se desconoce.
    val repeatMode: RepeatMode,      // OFF|ONE|ALL.
    val shuffleEnabled: Boolean,     // Estado de aleatorio.
    val queueSize: Int,              // Nº de items en la cola activa.
    val isSeekable: Boolean,         // El archivo permite buscar una posición.
    val playthroughId: Long          // Identifica la reproducción en curso: cambia al cambiar o reiniciar la pista, no al buscar. NO se persiste.
    val canContinueQueue: Boolean,   // La cola terminó y después se encoló o se movió una pista, y hay una que puede seguir: "Siguiente" está disponible.
    val currentQueueItemId: Long?,   // Lugar de la pista actual en la cola. NULL sin sesión o si la pista ya no está en la biblioteca.
    val isRestoring: Boolean         // Aún no se sabe si hay sesión: se está leyendo la guardada. Las pantallas no muestran datos ni que falte.
)
```

#### `TRG-OBS-02`: Observar la Cola

- **Tipo de Trigger (Entrada):** Suscripción C2 `PlayerQuery.ObserveQueue` (canal de salida continuo).
- **Descripción:** Expone la cola guardada en el orden en que suena (`playbackPosition`), y la vuelve a emitir cuando cambia la cola o el catálogo. La pista actual la indica `NowPlayingState.currentQueueItemId`. Sin sesión, la presentación no muestra la cola guardada.

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `Flow<List<QueueTrackView>>` (Canal C2). Una cola vacía es una lista vacía, no un error.

```kotlin
data class QueueTrackView(
    val queueItemId: Long,               // Lugar en la cola: la misma pista puede estar en varios ([F-2]).
    val title: String?,                  // NULL si falta; la presentación muestra "Sin título".
    val artistName: String,              // Vacío si falta; la presentación muestra "Sin artista".
    val availability: TrackAvailability,
    val uri: String,                     // Archivo del que se lee la carátula ([F-5], US-040).
    val hasEmbeddedArtwork: Boolean,
    val fileLastModifiedMs: Long         // Versión del archivo: distingue una carátula de la anterior.
)
```

#### `TRG-OBS-03`: Observar Órdenes Rechazadas

- **Tipo de Trigger (Entrada):** Suscripción C2 `PlaybackController.observeRejectedOrders` (canal de salida de eventos).
- **Descripción:** Avisa cuando el SO no deja sonar una orden de C1 porque otra aplicación tiene el foco (`TRG-ENV-01`). La presentación muestra un aviso breve. No emite por órdenes de C3 ni por interrupciones sin orden.

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `Flow<Unit>` (Canal C2), una emisión por orden y una sola por ráfaga. Es un evento efímero: no se conserva para quien se suscriba después.

#### `TRG-OBS-04`: Observar Pistas Omitidas

- **Tipo de Trigger (Entrada):** Suscripción C2 `PlaybackController.observeSkipNotices` (canal de salida de eventos).
- **Descripción:** Avisa de las pistas que fallaron seguidas (`TRG-ENV-04`), una vez, cuando otra suena o queda lista en pausa, o cuando la cola termina. Cuenta pistas, no intentos, y no incluye las que ya estaban marcadas. La presentación muestra el texto solo si Sonus está visible; no hay notificación de Android.
- **No emite** si el Oyente detiene, reproduce otra cosa o la sesión se cierra antes, ni si la misma orden fue rechazada por el SO (`TRG-OBS-03`).

**Payload / Parámetros (Input):** *(N/A — solo salida)*

**Respuesta / Salida (Output Esperado):**

- **Código de Éxito / Estado:** flujo `Flow<SkipNotice>` (Canal C2). Es un evento efímero: no se conserva para quien se suscriba después.

```kotlin
sealed interface SkipNotice {
    data class OneTrack(val title: String?, val isMissing: Boolean) : SkipNotice // Falló una pista.
    data class SeveralTracks(val count: Int) : SkipNotice                        // Fallaron dos o más.
    data object NothingPlayable : SkipNotice                                     // La cola terminó sin que ninguna pudiera sonar.
}
```

---

### 2.6. Módulo: Configuración del Sistema (AppSettings)

*Canal C1 → persistencia local en el singleton `AppSettings` (§2/§6.1 modelo de dominio). Preferencias **operativas** del Oyente; jamás datos comportamentales ([RNF-07] / Invariante 3).*

#### `TRG-CFG-01`: Fijar Preferencia de Tema

- **Tipo de Trigger (Entrada):** Comando C1 `SettingsCommand.SetTheme`.
- **Descripción:** Actualiza `AppSettings.themePreference`. Preferencia visual pura, no comportamental.

**Payload / Parámetros (Input):**

```kotlin
data class SetTheme(
    val theme: ThemePreference   // Obligatorio. SYSTEM | LIGHT | DARK (§4 modelo de dominio).
)
```

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** `AppSettings.themePreference` persistido; el tema efectivo se propaga vía C2, siempre desde lo guardado. Fijar el que ya está guardado no escribe nada.
- **Errores:** `ERR_SETTINGS_PERSISTENCE_FAILED` si no se puede guardar. El tema no cambia y se informa al primer fallo, sin reintentar.
- **Si no se puede leer el tema guardado:** se aplica `SYSTEM` sin aviso y sin cambiar lo guardado. En ese caso, fijar cualquier tema lo guarda, también `SYSTEM` (US-039).
- **Evento emitido:** ninguno.

#### `TRG-CFG-02`: Completar Flujo de Primera Ejecución (Onboarding)

- **Tipo de Trigger (Entrada):** Comando C1 `SettingsCommand.CompleteOnboarding`.
- **Descripción:** Marca `AppSettings.onboardingCompleted = true` al cerrar el flujo de primera ejecución (permisos → selección de Carpetas Fuente → escaneo inicial; Apalancamiento 5, SDD §4.1). **Idempotente**: fijarlo cuando ya es `true` es *no-op*.

**Payload / Parámetros (Input):** `object CompleteOnboarding` *(sin parámetros)*

**Respuesta / Salida (Output Esperado):**

- **Estado / Efecto:** `onboardingCompleted = true` persistido; los arranques posteriores omiten el flujo de primera ejecución.
- **Evento emitido:** ninguno.

## 3. Manejo de Errores y Excepciones

*Define la estructura estandarizada que el sistema devolverá cuando una interacción falle, y los códigos específicos de error que las interfaces consumidoras deben manejar.*

### 3.0. Filosofía de Manejo de Errores (Principios Rectores)

El tratamiento de fallos en Sonus no es genérico: está subordinado a las invariantes del dominio. Cinco principios lo gobiernan:

- **P1 — Errores como valores, no como excepciones de control.** El error **nunca** cruza la frontera de dominio como `throw`. Las excepciones de infraestructura (SAF, Room, reproductor de medios) se **capturan en el borde** (repositorios/data sources) y se **mapean** a un `DomainError` tipado, transportado por `OperationResult.Failure` (§2.0). El dominio y la presentación operan sobre **valores exhaustivos** (`when` sin `else`), no sobre `try/catch` dispersos. Coherente con la Arquitectura Limpia (§1 modelo de dominio).
- **P2 — Continuidad sobre corrección (Invariante 6 / [RF-09]).** Los fallos de una **pista individual** (formato no soportado, archivo ausente, error de decodificación) **no abortan la sesión**: se absorben con salto automático a la siguiente pista `AVAILABLE`. Estos "errores" son de severidad `INFO` (aviso no bloqueante), no `ERROR`. Solo se detiene la reproducción si no queda ninguna pista válida.
- **P3 — Degradación grácil, nunca invención (Invariantes 2 y 4).** Ausencia de datos, permisos parciales o carpetas inaccesibles **degradan la funcionalidad de forma comunicada**, conservando el último estado coherente. El sistema jamás inventa metadatos ni borra por un error de acceso transitorio (§5.3 modelo de dominio).
- **P4 — Guardia de irreversibilidad (Invariante 5).** Toda operación destructiva exige confirmación explícita como **precondición del contrato**; su ausencia produce un `DomainError.ConfirmationRequired`, no una ejecución silenciosa. Rige para borrar archivos de audio (`TRG-FILE-01`). Al eliminar una playlist (`TRG-PLST-06`), la confirmación la pide la pantalla y la orden no la lleva (US-037).
- **P5 — Cero telemetría en el fallo ([RNF-06] / [RNF-07] / Invariante 1).** **Ningún error se reporta a servicios externos** (prohibido Crashlytics, Sentry, reportes remotos). El registro, de existir, es **estrictamente local** y **operativo**: nunca perfila hábitos del Oyente ni incluye datos de comportamiento. El `message` humano **no viaja dentro del error**: se resuelve en presentación desde el `code` (i18n desacoplada del dato, §1 del modelo de dominio).

### 3.1. Estructura Estándar de Error

*Formato unificado que siempre se devolverá en caso de fallo, sin importar el trigger. Consistente con el Formato de Intercambio de §1.2: objeto inmutable Kotlin, no JSON de red.*

```kotlin
// Contrato base de fallo. Viaja SIEMPRE dentro de OperationResult.Failure (§2.0).
sealed class DomainError(
    val code: String,          // Código estable MAYÚSCULAS_SNAKE. Es la CLAVE; nunca se traduce ni se persiste como literal.
    val severity: Severity,    // Determina el canal de notificación (aviso efímero, banner, diálogo).
    val recoverable: Boolean   // true = el Oyente puede corregir/reintentar; false = estructural (requiere cambio de contexto).
) {
    abstract val details: ErrorDetails?   // Contexto tipado opcional (id de entidad, campo inválido). NUNCA datos comportamentales.
    // NOTA: no hay campo 'message'. El texto legible se RESUELVE en la capa de presentación a partir de 'code'
    //       (localización, §1). Para logging LOCAL de desarrollo puede derivarse un texto técnico desde 'code' + 'details'.
}

enum class Severity {
    INFO,      // Aviso no bloqueante (p. ej. pista omitida). La sesión continúa (P2).
    WARNING,   // Degradación parcial (p. ej. carpeta inaccesible); se conserva estado coherente (P3).
    ERROR      // La operación solicitada se aborta sin efecto colateral; el sistema permanece íntegro.
}

// Detalle tipado y acotado del fallo. Sin URLs, sin identificadores de telemetría ([RNF-06]).
sealed interface ErrorDetails {
    data class Entity(val kind: String, val id: Long) : ErrorDetails        // Entidad implicada (p. ej. "Track", 42).
    data class Field(val name: String, val constraint: String) : ErrorDetails // Campo/validación fallida.
    data class Io(val cause: IoCauseCode) : ErrorDetails                     // Causa de I/O local acotada (enum, no stacktrace remoto).
    data class Cause(val error: DomainError) : ErrorDetails                  // Error subyacente envuelto (p. ej. ERR_SCAN_ABORTED envolviendo ERR_PERMISSION_REVOKED).
}
enum class IoCauseCode { NOT_FOUND, ACCESS_DENIED, WRITE_FAILED, DECODE_FAILED, UNKNOWN_LOCAL }
```

### 3.2. Diccionario de Códigos de Error

*Catálogo completo de los `DomainError` referenciados en la Sección 2, agrupados por categoría. La columna "Acción sugerida" es para el **consumidor** (capa de presentación), nunca implica reporte a red (P5).*

**Categoría A — Permisos del Sistema Operativo / SAF** *([Restricción 6], [RF-01])*

| Código (App) | Sev. | Escenario de Fallo (Trigger origen) | Acción Sugerida (Consumidor) |
| --- | --- | --- | --- |
| `ERR_PERMISSION_DENIED` | ERROR | El SO no otorgó el permiso persistible sobre el `treeUri` al agregar carpeta (`TRG-LIB-01`). | Reabrir el selector SAF y explicar por qué el permiso es necesario; no reintentar en bucle. |
| `ERR_PERMISSION_REVOKED` | WARNING | Permiso SAF revocado durante edición o borrado (`TRG-META-01`, `TRG-FILE-01`). En escaneo (`TRG-LIB-03`) solo falla esa carpeta y se conservan sus pistas; se emite **envuelto** en `ERR_SCAN_ABORTED` si en el escaneo inicial no se pudo leer ninguna. | Conservar el último catálogo coherente; solicitar re-concesión desde configuración (§5.3). Al editar o eliminar, el mensaje pide quitar la carpeta fuente y volver a agregarla. |

**Categoría B — Validación e Integridad de Entidades** *(Invariantes 2, 5)*

| Código (App) | Sev. | Escenario de Fallo (Trigger origen) | Acción Sugerida (Consumidor) |
| --- | --- | --- | --- |
| `ERR_ENTITY_NOT_FOUND` | ERROR | El `id` referenciado (folder/playlist/track) no existe (`TRG-LIB-02`, `TRG-PLST-02/03/06`, `TRG-QUEUE-01/02`, `TRG-META-01`, `TRG-FILE-01`). | Refrescar la vista desde el flujo observable (C2); la entidad pudo ser purgada por un escaneo. |
| `ERR_DUPLICATE_SOURCE_FOLDER` | WARNING | El `treeUri` ya estaba registrado como carpeta fuente (`TRG-LIB-01`). | Informar que la carpeta ya existe; no crear duplicado. |
| `ERR_VALIDATION_BLANK_NAME` | ERROR | Nombre de playlist vacío tras `trim` (`TRG-PLST-01`, `TRG-PLST-02`). | Bloquear la confirmación hasta que el nombre no esté vacío. `details = Field("name", "not_blank")`. |
| `ERR_REORDER_MISMATCH` | ERROR | La lista de reordenamiento no corresponde al contenido actual (`TRG-PLST-05`, `TRG-QUEUE-03`). | Descartar el reordenamiento y re-sincronizar desde el estado actual de la playlist o de la cola. Sin aviso, en los dos casos. |
| `ERR_CONFIRMATION_REQUIRED` | ERROR | Se invocó eliminación física con `confirmed=false` (`TRG-FILE-01`). Guardia de **Invariante 5**. | Mostrar diálogo de confirmación explícita antes de reintentar; jamás autoconfirmar. |

**Categoría C — Sistema de Archivos e I/O Local** *(Invariante 2, [Restricción 2/3])*

| Código (App) | Sev. | Escenario de Fallo (Trigger origen) | Acción Sugerida (Consumidor) |
| --- | --- | --- | --- |
| `ERR_FILE_UNAVAILABLE` | WARNING | El archivo objetivo ya no existe en disco al editar o borrar (`TRG-META-01`, `TRG-FILE-01`). | El `Track` pasa a `MISSING` (§5.2); informar y ofrecer re-escaneo. El registro se purga por fidelidad (Invariante 2). Al eliminar, se purga en ese momento y solo se avisa. |
| `ERR_TAG_WRITE_FAILED` | ERROR | Falló la escritura de las etiquetas, de la carátula o del catálogo (`TRG-META-01`, `TRG-META-02`, [Restricción 3]). | El archivo y el catálogo quedan como estaban; conservar lo escrito en el formulario para reintentar. |
| `ERR_IMAGE_UNREADABLE` | WARNING | La imagen elegida como carátula no se puede abrir (`TRG-META-01`, `TRG-META-02`). | Pedir que se elija otra; el formulario o el álbum quedan como estaban. `details = Io(DECODE_FAILED)`. |
| `ERR_STORAGE_FULL` | ERROR | No hay espacio para las copias que protegen el archivo (`TRG-META-01`). | Informar; nada cambió. |
| `ERR_TRACK_IN_USE` | WARNING | Se editan las etiquetas o la carátula de la pista actual del reproductor (`TRG-META-01`). | Pedir que se cambie de pista o se detenga la reproducción. En un álbum, esa pista no cambia y las demás sí (`TRG-META-02`). |
| `ERR_SCAN_IN_PROGRESS` | WARNING | Se guarda una edición, o la carátula de un álbum, durante un escaneo u otra edición (`TRG-META-01`, `TRG-META-02`), o se elimina un archivo durante un escaneo o una edición (`TRG-FILE-01`). La actualización automática no lo provoca: cede el turno. Escribir solo el tipo de una pista tampoco: se espera a que termine ese archivo. | Pedir que se espere a que termine. |
| `ERR_STORAGE_IO` | ERROR | Fallo genérico de I/O local no clasificado (lectura SAF, transacción Room). | Reintentar una vez, salvo durante la reproducción (`TRG-ENV-04`) y al crear, renombrar, poblar, reordenar o eliminar una playlist, o quitarle una pista (`TRG-PLST-01` a `TRG-PLST-06`), o eliminar un archivo (`TRG-FILE-01`), donde se informa al primer fallo; si persiste, informar sin bloquear el resto de la app. `details = Io(UNKNOWN_LOCAL)`. |
| `ERR_CATALOG_NOT_UPDATED` | ERROR | El archivo se borró, pero no se pudo purgar el catálogo (`TRG-FILE-01`). | Decirlo y permitir repetir la orden. La pista sigue en la biblioteca hasta entonces o hasta el próximo escaneo. |
| `ERR_SETTINGS_PERSISTENCE_FAILED` | WARNING | No se pudo leer o guardar la configuración (`TRG-CFG-01`, `TRG-CFG-02`). | Al fijar el tema, informar al primer fallo y conservar el anterior. Al completar la primera ejecución, continuar sin aviso; el siguiente arranque vuelve a mostrarla. |

**Categoría D — Reproducción** *(Invariante 6 / [RF-07], [RF-08], [RF-09] — mayormente absorbidos por P2)*

| Código (App) | Sev. | Escenario de Fallo (Trigger origen) | Acción Sugerida (Consumidor) |
| --- | --- | --- | --- |
| `ERR_EMPTY_PLAYABLE_QUEUE` | ERROR | Ninguna pista del contexto solicitado es `AVAILABLE` (`TRG-PLAY-01`). | Informar que no hay pistas reproducibles; no entrar en `PREPARING`. |
| `ERR_NO_ACTIVE_SESSION` | INFO | Se pidió cambiar la cola sin una cargada en el motor (`TRG-QUEUE-01/02/03`). | Aviso efímero: reproducir algo primero. |
| `ERR_TRACK_UNSUPPORTED` | INFO | Pista en formato no decodificable durante la reproducción (`TRG-ENV-04`). | **Salto automático** a la siguiente (P2); aviso efímero (`TRG-OBS-04`). Marca `Track = UNSUPPORTED`. |
| `ERR_TRACK_MISSING` | INFO | El archivo desapareció al intentar reproducirlo (`TRG-ENV-04`). | **Salto automático** (P2); aviso efímero (`TRG-OBS-04`); marca `Track = MISSING` para purga en el próximo escaneo. |
| `ERR_SCAN_ABORTED` | WARNING | Escaneo interrumpido porque no se pudo escribir el catálogo, o porque en el inicial no se pudo leer ninguna carpeta (`TRG-LIB-03`/`TRG-LIB-04`). Una carpeta inaccesible entre otras no lo interrumpe. **Envuelve** la causa subyacente (p. ej. `ERR_PERMISSION_REVOKED`) en `details`. | Emitir `ScanState.Aborted(reason)`; conservar catálogo previo; permitir reintento manual. |

**Nota de exhaustividad.** Los `INFO` de la Categoría D **no son fallos de una interacción del Oyente**, sino eventos internos del motor que el sistema **resuelve por sí mismo** (Invariante 6); se listan aquí por completitud del contrato, pero no interrumpen el flujo ni exigen acción correctiva del Oyente. No existe categoría de errores de red, autenticación, sesión expirada ni servidor: son **estructuralmente imposibles** en un sistema autárquico ([RNF-06] / Invariante 1).

## 4. Limitaciones y Restricciones de Interfaz (Rate Limits / Throttling)

*Define las barreras de protección de las interfaces para evitar abusos o sobrecargas sistémicas.*

> **No existe *rate limiting* de red.** Al ser monousuario, soberano (Invariante 3) y sin red ([RNF-06]), Sonus no tiene cuotas por cliente, penalizaciones `HTTP 429` ni bloqueos temporales. Las "barreras de protección" de este apartado son los límites reales de un sistema local reactivo: (a) **coalescencia** de comandos de alta frecuencia para no saturar el hilo principal ([RNF-01]); (b) **presupuestos de latencia** derivados de los RNF; y (c) **acotación de recursos** frente a las restricciones físicas del dispositivo ([Restricción 1/4]).

### 4.1. Control de Frecuencia de Comandos (Coalescencia, no Throttling punitivo)

*El sistema nunca rechaza un comando del Oyente por frecuencia; los fusiona o descarta de forma transparente para preservar la responsividad. No hay penalización.*

| Interacción | Mecanismo de control | Parámetro de referencia | Justificación |
| --- | --- | --- | --- |
| **Filtro textual / búsqueda** (`TRG-NAV-01`) | *Debounce* de la consulta observable | ~250–300 ms de inactividad antes de consultar | Evita re-ejecutar la consulta por cada pulsación; garantiza [RNF-01] sobre catálogos grandes ([Restricción 4]). |
| **Álbum y artista del formulario** (`TRG-META-01`) | *Debounce* de la consulta observable | 250 ms de inactividad; sin espera al abrir el formulario | Cuenta dentro de los 500 ms de US-042 RN-08 y no frena la escritura |
| **Seek / arrastre de barra de progreso** (`TRG-PLAY-05`) | Un solo *seek* al soltar | Durante el arrastre solo cambia la barra; el audio y lo guardado cambian al soltar | Reposicionar el decodificador en cada píxel saturaría el motor; se aplica el valor final. |
| **Play/Pause** (`TRG-PLAY-02`) | Coalescencia idempotente del último estado | Colapsar ráfagas < ~300 ms | Pulsaciones repetidas rápidas convergen al estado final sin encolar transiciones intermedias. En los auriculares, dos toques seguidos avanzan de pista (`TRG-ENV-03`). |
| **Next, Previous** (`TRG-PLAY-03/04`) | Acumulación: cada pulsación cuenta y se aplica en orden, también si se mezclan ambos sentidos | La pista final suena tras 300 ms sin pulsaciones; presupuesto total < 1 s desde la última | Las pistas intermedias no suenan ni modifican su punto de escucha. El umbral de 3 s se evalúa solo en la primera pulsación. |
| **Reordenar playlist / cola** (`TRG-PLST-05` / `TRG-QUEUE-03`) | *Batching* en una sola transacción | 1 transacción Room por gesto completo | Contigüidad y unicidad de posiciones se garantizan atómicamente ([F-8]). |
| **Escaneo** (`TRG-LIB-03`) | *Single-flight*: un escaneo activo a la vez. La actualización automática espera 1 s tras el primer aviso y deja al menos 2 s entre dos revisiones | Re-solicitudes se ignoran o encolan como uno solo. Lo que cambia durante un escaneo o una actualización se recoge siempre después | Evita escaneos concurrentes sobre las mismas carpetas; el ciclo `SCANNING` es exclusivo (§5.3). |
| **Edición de metadatos** (`TRG-META-01`) | Una edición o un escaneo a la vez (`LibraryWriteLock`) | La edición se rechaza si hay un escaneo; el escaneo espera a que termine la edición | Los dos escriben el catálogo y leen los mismos archivos. |
| **Escritura de un tipo pendiente** (`TRG-META-01`) | Un archivo a la vez, sin ocupar el turno del Oyente | Lo que pida el Oyente espera al archivo en curso y va antes que los demás tipos. La actualización automática cede | No debe estorbar: nadie la espera (US-046 RN-08). |
| **Carátula de un álbum** (`TRG-META-02`) | Ocupa el turno de `LibraryWriteLock` hasta la última pista | Se rechaza si está ocupado; un escaneo espera a que termine. El Oyente la puede detener entre dos pistas | Evita que un escaneo o una edición se cuelen a mitad del álbum. |

**Penalización por exceso:** **ninguna.** No hay bloqueo, ni código `429`, ni *cooldown* impuesto al Oyente. El "exceso" se absorbe por coalescencia/descarte silencioso del evento redundante. La única exclusión activa es el *single-flight* del escaneo, que **no penaliza** sino que reutiliza el ciclo en curso.

### 4.2. Presupuestos de Latencia (Timeouts y SLAs internos)

*El sistema no aborta interacciones por "timeout de red" (no hay red). En su lugar, se compromete con presupuestos de latencia derivados de los RNF; superarlos dispara comunicación de progreso, nunca cancelación silenciosa.*

| Interacción | Presupuesto (objetivo) | Comportamiento al superarlo | Trazabilidad |
| --- | --- | --- | --- |
| **Respuesta de navegación/filtrado** (`TRG-NAV-01`, C2) | **< 500 ms** (sub-segundo estricto) | Es un objetivo de diseño (índices del modelo de dominio), no un abort. Degradación se trata como defecto de rendimiento. | [RNF-01] |
| **Inicio de reproducción** (`TRG-PLAY-01`, `PREPARING → PLAYING`) | **Sub-segundo** | Si la preparación excede el umbral, mostrar estado `PREPARING` visible; nunca congelar la UI. | [RNF-02] |
| **Escaneo de biblioteca** (`TRG-LIB-03/04`) | Sin límite superior duro | Si supera **1 s**, emitir `ScanState.Scanning(processed, total)` con progreso determinista. Corre en *background thread*; jamás bloquea el hilo principal. | [RNF-03] |
| **Restauración de sesión** (`TRG-ENV-05`) | **< 2 s** al volver a abrir | Rehidratar `PlaybackState` + `QueueItem` dentro del presupuesto; sin autoplay. | [RNF-05] |
| **Persistencia de edición de metadatos** (`TRG-META-01`) | Según el tamaño del archivo | El formulario muestra "Guardando…" y no se puede cerrar. La biblioteca cambia al terminar; si falla, nada cambia (§3.2). Si solo cambia el tipo, la biblioteca cambia en el momento y el archivo después, sin progreso. | SDD §4.1 (Retraso de persistencia) |
| **Carátula de un álbum** (`TRG-META-02`) | Según el número y el tamaño de los archivos | "Guardando {n} de {N}…", con "Detener". Cada pista cambia en la biblioteca al terminar la suya. | [RNF-03] |

**Tiempo Máximo de Ejecución (Timeout):** las operaciones locales de larga duración (escaneo, edición masiva) **no se abortan por reloj**; se ejecutan de forma asíncrona con reporte de progreso ([RNF-03]) y son **cancelables por el Oyente** (p. ej. detener un escaneo), no por un temporizador del sistema. La única "cancelación" legítima proviene de la voluntad del Oyente o de la revocación de permisos del SO (`ERR_SCAN_ABORTED`), nunca de un umbral temporal arbitrario.

### 4.3. Acotación de Recursos y Capacidad

*Límites impuestos por el entorno físico (no por la interfaz), que el sistema respeta para no degradar la continuidad ni la huella.*

- **Volumen del catálogo:** el diseño se orienta a **decenas de miles de `Track`** ([Restricción 4]); la interfaz de navegación (`TRG-NAV-01`) debe **paginar/virtualizar** los resultados (p. ej. `PagingSource` de Room) para mantener [RNF-01], sin cargar la colección completa en memoria.
- **Huella de almacenamiento propia:** el sistema **no** persiste carátulas como archivos ni acumula históricos ([RNF-08], [F-5]); las imágenes se leen *on-demand* y se cachean **solo en memoria**. La cola (`QueueItem`) se reconstruye por sesión, no se acumula.
- **Concurrencia interna:** el Motor de Biblioteca opera en *background threads*; el Motor de Reproducción vive en un **Foreground Service** de alta prioridad ([RNF-04]). La presentación (única `Activity`) **jamás** ejecuta I/O de disco ni decodificación en el hilo principal — esta es la barrera de protección más importante contra el bloqueo de la interfaz.
- **Límite físico no gobernado por Sonus:** el tamaño máximo de la biblioteca lo impone el **almacenamiento del dispositivo** ([Restricción 1]); el sistema no lo controla, solo opera eficientemente dentro de él.
