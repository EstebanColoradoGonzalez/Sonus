# Modelo de Dominio y Estado

> Este documento define la arquitectura estructural de la memoria del sistema y el ciclo de vida de sus entidades. Actúa simultáneamente como Modelo Entidad-Relación, Diccionario de Datos y Máquina de Estados. Se debe utilizar una sintaxis declarativa (pseudo-código, TypeScript types o Prisma schema) para definir las estructuras, utilizando los comentarios inline como el diccionario de datos.
>

> **Fuentes de verdad:** `docs/domain/definition/system_definition_document.md` (SDD) y `docs/domain/definition/requirements_specification.md` (RF/RNF).
> **Contexto tecnológico:** Aplicación móvil Android nativa (Kotlin), 100% local sin red, Arquitectura Limpia con patrón **Model–ViewModel–View** y enfoque **Single-Activity**. La sintaxis declarativa se expresa en **Kotlin/Room (SQLite)**, la persistencia local nativa del sistema.
>
> **Alcance de este documento.** Define la **memoria durable** del sistema (lo que sobrevive a un reinicio o a una terminación forzada del SO — ver [RNF-05]) y los **ciclos de vida** de sus entidades. El estado transitorio de UI (scroll, foco, animaciones) vive en `ViewModel`/`StateFlow` de la capa de presentación y **no** se persiste. El límite entre ambos es la tabla `PlaybackState`: es el puente que permite restaurar la sesión tras un OOM kill.

## 1. Convenciones Base (Dominios Universales)

*Define las normas absolutas aplicadas en el almacenamiento y manejo de la información en todo el sistema para garantizar la homeostasis de los datos.*

- **Identidad y claves:** Toda entidad persistida usa una clave subrogada interna `id: Long` (`@PrimaryKey(autoGenerate = true)`). La **identidad natural** de un `Track` es su **URI de contenido persistido** (Storage Access Framework), no su ruta textual ni sus metadatos. Esto materializa la **Invariante 2 (Fidelidad al Sistema de Archivos)**: la verdad del track es su existencia física, no su etiqueta.
- **Indexación para navegación:** Toda columna usada como eje de filtrado taxonómico ([RF-12]) o como clave foránea debe estar **indexada**, para garantizar la latencia sub-500ms de **[RNF-01]** sobre catálogos de decenas de miles de filas ([Restricción 4]). Room exige, además, índice explícito en toda columna FK.
- **Manejo de Tiempos y Fechas:** Todos los instantes se almacenan como **epoch en milisegundos UTC** (`Long`). Solo se persisten marcas de tiempo **operativas** (fecha de alta en el catálogo, fecha de última modificación del archivo en disco para detección de cambios). Queda **terminantemente prohibido** persistir marcas de tiempo de comportamiento de escucha (ver anti-convención abajo).
- **Manejo de Estados Lógicos:** Uso estricto de `Boolean` (`true`/`false`), **no nulos** para lógicas binarias, siempre con valor por defecto explícito (`@ColumnInfo(defaultValue = "0")`).
- **Manejo de Valores de Alta Precisión (posiciones y duraciones de audio):** Toda posición temporal y duración de reproducción se almacena como **enteros de milisegundos** (`Long`), nunca como punto flotante de segundos. Esto evita la deriva por coma flotante y garantiza la restauración exacta de la posición exigida por **[RNF-05]** ("posición en milisegundos").
- **Ausencia de datos (No Invención — Invariante 4 / [RF-02]):** La ausencia de un metadato **no se representa con un literal de presentación persistido**, sino con un **centinela a nivel de datos**, y el texto visible ("Sin información") se **renderiza en la capa de presentación**. Dos mecanismos según el tipo de campo:
  - *Dimensiones normalizadas* (Artista, Álbum, Género): la ausencia apunta al **registro semilla reservado `id = 1`** de cada tabla (ver §6.1), cuya `name` es una cadena vacía sentinela; la UI mapea `id = 1` → etiqueta localizada.
  - *Campos textuales directos* (p. ej. `title`): la ausencia se representa con `NULL`; la UI renderiza la etiqueta localizada.
  - **Motivación:** (a) preserva la Invariante 4 (el sistema nunca infiere ni inventa); (b) mantiene distinguible un archivo *sin etiqueta* de uno legítimamente etiquetado con el texto "Sin información"; (c) desacopla el idioma de los datos, habilitando la internacionalización de Fase 3 sin migración de contenido.
- **Anti-convención — Prohibición de Datos Comportamentales ([RNF-07] / Invariante 3):** Está **arquitectónicamente prohibido** introducir columnas o tablas que perfilen al Oyente. Quedan expresamente vetadas, entre otras: `playCount`, `lastPlayedAt`, `skipCount`, `totalListeningTimeMs`, `sessionHistory`, `favoriteScore`. La memoria del sistema se limita a datos **operativos** (catálogo, configuración, estado de sesión, playlists). Ver la nota de frontera en `PlaybackProgress` (§2) sobre por qué la posición de reanudación es estado operativo y no comportamental.
- **Aislamiento de red ([RNF-06] / Invariante 1):** Ninguna entidad contiene URLs remotas, tokens, identificadores de dispositivo con fines de telemetría, ni referencias a recursos de red. Las carátulas se resuelven desde bytes embebidos en el archivo o desde almacenamiento local.
- **Conversión de tipos (Room):** Todos los `enum` de §4 requieren un `@TypeConverter` (o `@TypeConverters` a nivel de base de datos) que los serialice a `String` estable (el nombre de la constante, nunca su ordinal, para resistir reordenamientos futuros del enum).
- **Persistencia y Arquitectura Limpia:** Los modelos de la capa de **dominio** (data classes puras de Kotlin) son agnósticos a la persistencia. Las declaraciones `@Entity` de esta sección pertenecen a la **capa de datos** (Room) y se mapean a/desde el dominio vía repositorios. El catálogo, las playlists y la configuración residen en una única base de datos SQLite local; el estado de reproducción se materializa en la tabla `PlaybackState`.

## 2. Esquema de Estructuras y Diccionario Integrado

*Inventario ontológico del sistema. Define las entidades fundamentales, sus propiedades y relaciones. Los comentarios junto a cada propiedad actúan como el Diccionario de Datos estricto (indicando propósito, límites y valores por defecto).*

Kotlin / Room (SQLite)

```kotlin
// ==========================================
// ENTIDAD: Track  (materializa "Archivo de Audio" + "Metadatos Embebidos" + una entrada del "Catálogo de Biblioteca")
// PROPÓSITO: Unidad atómica del sistema. Representa un archivo de audio físico descubierto en las
//            Carpetas Fuente, junto con las etiquetas ID3 extraídas. El conjunto de Tracks ES el Catálogo.
// ==========================================
@Entity(
    tableName = "track",
    indices = [
        Index(value = ["uri"], unique = true),                   // Identidad natural = URI física (Invariante 2)
        Index("artistId"), Index("albumId"),                     // [F-1] Índices de navegación taxonómica ([RF-12]/[RNF-01])
        Index("genreId"), Index("sourceFolderId")                // [F-1] Room exige índice en toda columna FK
    ],
    foreignKeys = [
        ForeignKey(Artist::class, ["id"], ["artistId"], onDelete = RESTRICT),
        ForeignKey(Album::class,  ["id"], ["albumId"],  onDelete = RESTRICT),
        ForeignKey(Genre::class,  ["id"], ["genreId"],  onDelete = RESTRICT),
        ForeignKey(SourceFolder::class, ["id"], ["sourceFolderId"], onDelete = CASCADE)
    ]
)
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK subrogada interna.
    val uri: String,                                             // Obligatorio, ÚNICO. URI de contenido persistido (SAF). Identidad natural del track.
    val title: String?,                                          // Título ID3. NULL = etiqueta ausente; la UI renderiza "Sin información" ([RF-02], §1).
    val artistId: Long,                                          // FK -> Artist. Intérprete de LA PISTA (puede diferir del artista del álbum: "feat.", compilaciones). Ausente => id=1.
    val albumId: Long,                                           // FK -> Album. Álbum al que pertenece la pista. Ausente => id=1.
    val genreId: Long,                                           // FK -> Genre. Género de la pista. Ausente => id=1. (Nota: modelo mono-género, ver §4/F-12.)
    val sourceFolderId: Long,                                    // FK -> SourceFolder. Carpeta fuente que originó el descubrimiento del track.
    val contentType: ContentType,                                // Enum. MUSIC | PODCAST | UNKNOWN. Frontera semántica música/podcast (§4).
    val trackNumber: Int?,                                       // Opcional. Nº de pista dentro del álbum. NULL admitido (dato numérico posicional, no clasificador).
    val releaseYear: Int?,                                       // Opcional. Año de publicación. NULL si ausente (dato numérico, no clasificador).
    val durationMs: Long,                                        // Obligatorio. Duración total en milisegundos (entero de alta precisión, §1).
    val hasEmbeddedArtwork: Boolean,                             // [F-5/F-6] Obligatorio. true si el archivo trae carátula embebida. La imagen NO se persiste: se lee on-demand desde 'uri'. @default(false).
    val availability: TrackAvailability,                         // Enum. Estado de disponibilidad (ver Máquina de Estados §5.2). @default(AVAILABLE).
    val fileLastModifiedMs: Long,                                // Obligatorio. mtime del archivo (epoch ms UTC). Insumo para detección de cambios en re-escaneo ([RF-03]).
    val dateAddedMs: Long                                        // Obligatorio. Fecha de alta en el catálogo (epoch ms UTC). Dato OPERATIVO, no comportamental.
)

// ==========================================
// ENTIDAD: Artist   (dimensión normalizada de "Metadatos Embebidos")
// PROPÓSITO: Eje objetivo de organización por intérprete. Derivado del escaneo; minimiza la huella ([RNF-08]).
// ==========================================
@Entity(tableName = "artist", indices = [Index(value = ["name"], unique = true)])
data class Artist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK. id=1 reservado: registro centinela de artista ausente (§6.1). name="" ; la UI lo rotula.
    val name: String                                             // Obligatorio, ÚNICO. Nombre del artista. Cadena vacía SOLO en el registro centinela id=1 (§1).
)

// ==========================================
// ENTIDAD: Album   (dimensión normalizada de "Metadatos Embebidos")
// PROPÓSITO: Eje objetivo de organización por álbum. Derivado del escaneo.
//            [F-5/F-6] La carátula del álbum NO se almacena: se resuelve on-demand desde su primera pista visible con hasEmbeddedArtwork=true, en el orden del álbum. 'Sin álbum' (id = 1) no tiene.
// ==========================================
@Entity(
    tableName = "album",
    indices = [Index(value = ["name", "artistId"], unique = true), Index("artistId")],
    foreignKeys = [ForeignKey(Artist::class, ["id"], ["artistId"], onDelete = RESTRICT)]
)
data class Album(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK. id=1 reservado: registro centinela de álbum ausente (§6.1).
    val name: String,                                            // Obligatorio. Nombre del álbum. Cadena vacía SOLO en el registro centinela id=1.
    val artistId: Long                                           // FK -> Artist. Artista del ÁLBUM (distingue álbumes homónimos de distintos artistas; ver nota topológica §3).
)

// ==========================================
// ENTIDAD: Genre   (dimensión normalizada de "Metadatos Embebidos")
// PROPÓSITO: Eje objetivo de organización por género. Derivado del escaneo.
// ==========================================
@Entity(tableName = "genre", indices = [Index(value = ["name"], unique = true)])
data class Genre(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK. id=1 reservado: registro centinela de género ausente (§6.1).
    val name: String                                             // Obligatorio, ÚNICO. Nombre del género. Cadena vacía SOLO en el registro centinela id=1.
)

// ==========================================
// ENTIDAD: SourceFolder   (materializa "Carpetas Fuente")
// PROPÓSITO: Directorio elegido explícitamente por el Oyente que delimita el perímetro de escaneo ([RF-01]).
//            Punto de apalancamiento crítico: define el universo completo de la biblioteca (SDD §4.1 Apalancamiento 2).
// ==========================================
@Entity(tableName = "source_folder", indices = [Index(value = ["treeUri"], unique = true)])
data class SourceFolder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK.
    val treeUri: String,                                         // Obligatorio, ÚNICO. URI de árbol SAF con permiso persistido de lectura/escritura.
    val displayPath: String,                                     // Obligatorio. Ruta legible para mostrar al Oyente en la configuración.
    val dateAddedMs: Long                                       // Obligatorio. Fecha en que el Oyente agregó la carpeta (epoch ms UTC, dato operativo).
)

// ==========================================
// ENTIDAD: Playlist   (materializa "Agrupación Personalizada")
// PROPÓSITO: Colección lógica subjetiva del Oyente. Organización independiente de los metadatos ([RF-05]).
// ==========================================
@Entity(tableName = "playlist")
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK.
    val name: String,                                            // Obligatorio. Nombre definido por el Oyente. Editable. Máximo 100 caracteres visibles; se puede repetir.
    val createdAtMs: Long,                                       // Obligatorio. Fecha de creación (epoch ms UTC, dato operativo).
    val updatedAtMs: Long                                        // Obligatorio. Última modificación estructural de la playlist (renombrar/reordenar/poblar/quitar pistas). Reordenar solo la cambia si cambió el orden.
)

// ==========================================
// ENTIDAD: PlaylistTrackCrossRef   (tabla puente N:M ordenada)
// PROPÓSITO: Resuelve la pertenencia "un track pertenece a 0..N playlists" con orden definido por el Oyente.
// ==========================================
@Entity(
    tableName = "playlist_track",
    primaryKeys = ["playlistId", "trackId"],
    indices = [
        Index("trackId"),
        Index(value = ["playlistId", "position"], unique = true)  // [F-8] Orden determinista: no se admiten dos posiciones iguales en una misma playlist.
    ],
    foreignKeys = [
        ForeignKey(Playlist::class, ["id"], ["playlistId"], onDelete = CASCADE),  // Borrar playlist => borra sus vínculos (no los tracks).
        ForeignKey(Track::class,    ["id"], ["trackId"],    onDelete = CASCADE)   // Borrar/purgar track => se elimina de toda playlist (Invariante 2 / [RF-06]).
    ]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,                                        // FK -> Playlist.
    val trackId: Long,                                           // FK -> Track.
    val position: Int                                            // Obligatorio. Orden del track dentro de la playlist (>= 0, contiguo salvo tras una purga o al quitar una pista, ver [F-8]). Reordenar reescribe posiciones (ver §3, nota reordenamiento).
)

// ==========================================
// ENTIDAD: QueueItem   (materializa "Cola de Reproducción" — cola única de la sesión activa)
// PROPÓSITO: Secuencia de la sesión activa. Se PERSISTE para restaurar la sesión tras un OOM kill ([RF-14]/[RNF-05]).
//            [F-3] Guarda DOS órdenes para que alternar shuffle sea reversible y la restauración determinista.
// ==========================================
@Entity(
    tableName = "queue_item",
    indices = [
        Index("trackId"),
        Index(value = ["originalPosition"], unique = true),      // [F-3][F-8] Orden secuencial, único.
        Index(value = ["playbackPosition"], unique = true)       // [F-3][F-8] Orden efectivo (con shuffle aplicado), único.
    ],
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = CASCADE)]  // Track purgado => sale de la cola.
)
data class QueueItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,           // PK. Referenciado por PlaybackState.currentQueueItemId como puntero de reproducción.
    val trackId: Long,                                           // FK -> Track. Pista encolada (puede repetirse el mismo trackId en distintos QueueItem).
    val originalPosition: Int,                                   // [F-3] Obligatorio. Orden secuencial ([RF-08] modo secuencial). Base a la que se vuelve al desactivar shuffle. Cambia al mover una pista con shuffle=OFF ([F-13]).
    val playbackPosition: Int                                    // [F-3] Obligatorio. Orden efectivo de reproducción. Igual a originalPosition si shuffle=OFF; permutado si shuffle=ON.
)

// ==========================================
// ENTIDAD: PlaybackState   (SINGLETON — estado del Motor de Reproducción / puente durable)
// PROPÓSITO: Snapshot de la sesión activa. Única fuente para restaurar reproducción en < 2s tras terminación forzada ([RNF-05]).
// ==========================================
@Entity(tableName = "playback_state")
data class PlaybackState(
    @PrimaryKey val id: Int = 1,                                 // SINGLETON. Siempre id=1 (fila única, §6.1).
    val currentQueueItemId: Long?,                               // [F-2] Puntero AUTORITATIVO a la posición actual en la cola (QueueItem.id). NULL si la cola está vacía. Resuelve la ambigüedad de tracks repetidos.
    val positionMs: Long,                                        // Obligatorio. Posición exacta de reproducción en ms (§1). @default(0).
    val repeatMode: RepeatMode,                                  // Enum. OFF | ONE | ALL ([RF-08]). @default(OFF).
    val shuffleEnabled: Boolean,                                 // Obligatorio. true si el modo aleatorio está activo ([RF-08]). @default(false).
    val resumeStatus: ResumeStatus                               // [F-10] Enum resumible persistido: STOPPED | PAUSED. NUNCA se persiste un estado transitorio (PLAYING/PREPARING). Al restaurar no hay autoplay. @default(STOPPED).
)

// ==========================================
// ENTIDAD: PlaybackProgress   (posición de reanudación por pista)
// PROPÓSITO: [F-11] Recuerda la posición donde el Oyente dejó una pista de consumo secuencial largo (PODCAST),
//            para retomarla. Se pobla EXCLUSIVAMENTE para tracks contentType=PODCAST.
// FRONTERA [RNF-07]: NO es dato comportamental. No cuenta reproducciones, no mide hábitos, no perfila. Es estado
//            operativo de una única pista (equivalente a la posición de un marcador de lectura), coherente con la
//            soberanía del Oyente.
// ==========================================
@Entity(
    tableName = "playback_progress",
    foreignKeys = [ForeignKey(Track::class, ["id"], ["trackId"], onDelete = CASCADE)]  // Track purgado => se olvida su marcador.
)
data class PlaybackProgress(
    @PrimaryKey val trackId: Long,                               // PK y FK -> Track. Un único marcador por pista.
    val positionMs: Long                                         // Obligatorio. Última posición conocida (ms). Se actualiza al pausar, buscar una posición, salir de un PODCAST, cambiar de cola o interrumpirlo el sistema, y cada 10 s mientras suena. Nunca guarda el final exacto; al terminar la pista, la fila se borra.
)

// ==========================================
// ENTIDAD: AppSettings   (SINGLETON — materializa "Configuración del Sistema": preferencias)
// PROPÓSITO: Parámetros persistentes de comportamiento/visualización. Las Carpetas Fuente viven en su propia tabla.
// ==========================================
@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,                                 // SINGLETON. Siempre id=1.
    val onboardingCompleted: Boolean,                            // true tras completar el flujo de primera ejecución (SDD §4.1 Apalancamiento 5). @default(false).
    val themePreference: ThemePreference                         // Enum. SYSTEM | LIGHT | DARK. Preferencia visual. @default(SYSTEM).
)
```

## 3. Matriz de Relaciones y Topología

*Define explícitamente las reglas matemáticas de existencia, dependencia y cardinalidad entre las entidades definidas en la sección anterior, así como el comportamiento de las eliminaciones.*

| **Entidad Origen** | **Cardinalidad** | **Entidad Destino** | **Verbo / Naturaleza** | **Regla de Integridad (Comportamiento en Cascada)** |
| --- | --- | --- | --- | --- |
| `Artist` | `1 : N` | `Album` | "Publica" | `RESTRICT`: un artista no se borra si tiene álbumes. Los artistas son derivados; se purgan solo al quedar huérfanos tras un escaneo (§6.2). |
| `Artist` | `1 : N` | `Track` | "Interpreta" | `RESTRICT`. El track siempre apunta a un artista válido (real o centinela id=1). |
| `Album` | `1 : N` | `Track` | "Agrupa" | `RESTRICT`. Idem; purga de álbumes huérfanos tras escaneo. |
| `Genre` | `1 : N` | `Track` | "Clasifica" | `RESTRICT`. Idem; purga de géneros huérfanos tras escaneo. |
| `SourceFolder` | `1 : N` | `Track` | "Origina / Delimita" | `CASCADE`: quitar una Carpeta Fuente elimina del Catálogo todos los tracks descubiertos bajo ella, y en cascada sus vínculos de playlist, cola y marcadores ([RF-01]/[RF-03], Invariante 2). Debe dispararse purga de dimensiones huérfanas a continuación (§6.2). |
| `Playlist` | `N : M` | `Track` | "Referencia (subjetiva)" | Vía `PlaylistTrackCrossRef`. `CASCADE` en ambos extremos: borrar la playlist borra los vínculos (no los tracks); purgar el track lo elimina de toda playlist ([RF-05]/[RF-06]). |
| `Track` | `1 : N` | `PlaylistTrackCrossRef` | "Es referenciado por" | `CASCADE`. Materializa la eliminación automática de referencias de la Invariante 2. |
| `Track` | `1 : N` | `QueueItem` | "Es encolado como" | `CASCADE`: un track purgado desaparece de la cola activa (coherente con [RF-09] y salto de pista ausente). |
| `Track` | `1 : 0..1` | `PlaybackProgress` | "Tiene marcador de reanudación" | `CASCADE`. El marcador (solo podcasts) se olvida al purgar la pista. |
| `QueueItem` | `1 : 0..1` | `PlaybackState` | "Es la posición actual de" | `currentQueueItemId` **nullable**, `SET NULL` semántico gestionado por la app. `[F-2]` El puntero de reproducción apunta a una **posición** de la cola, no a un track (evita ambigüedad con tracks repetidos). |
| `AppSettings` | `1 : 1` | *(sistema)* | "Configura" | Singleton. No cascada. |

**Notas topológicas:**

- **`[F-7]` Doble artista (pista vs. álbum):** `Track.artistId` es el **intérprete de la pista**; `Album.artistId` es el **artista del álbum**. En compilaciones o colaboraciones ("feat.") pueden diferir. Consecuencia para [RF-12]: la biblioteca solo ofrece "artista → pistas", que se resuelve por `Track.artistId` (US-045). `Album.artistId` identifica y nombra al álbum en su lista. **Limitación conocida:** hoy el Catálogo no lee el artista del álbum y usa el de la pista para los dos, también al editar ([RF-04]).
- **`[F-8]` Reordenamiento y contigüidad:** Tanto `PlaylistTrackCrossRef.position` como los órdenes de `QueueItem` se mantienen **contiguos desde 0 y sin huecos**. Reordenar/insertar/eliminar reescribe las posiciones afectadas dentro de una única transacción. La unicidad `(playlistId, position)` y la de los órdenes de cola lo garantizan a nivel de esquema. **Excepción:** cuando una pista sale de la biblioteca, el `CASCADE` puede dejar huecos en las playlists que la tenían, como en la cola. Quitar una pista de una playlist también deja un hueco (US-035). No cambian el orden, y una pista nueva va después de la última posición (US-034). Al reordenar una playlist, sus posiciones vuelven a quedar sin huecos, y las pistas `MISSING` conservan su lugar entre las demás (US-036).
- **`[F-3]` Reversibilidad del shuffle:** Al activar shuffle se recalcula `playbackPosition` preservando `originalPosition`: la pista actual queda primera y las demás después, al azar; al desactivarlo, `playbackPosition ← originalPosition`. La restauración tras OOM reconstruye la cola por `playbackPosition` y reposiciona el puntero con `currentQueueItemId`.
- **Doble eje de organización (Equifinalidad, SDD §1.2):** El eje **objetivo** (`Artist`/`Album`/`Genre` → `Track`) coexiste con el eje **subjetivo** (`Playlist` N:M `Track`). Un mismo track pertenece simultáneamente a su clasificación por metadatos y a 0..N playlists — sin conflicto.
- **Efimeridad vs. durabilidad:** `QueueItem` y `PlaybackState` son conceptualmente transitorios (SDD §3.2), pero se **persisten deliberadamente** como excepción controlada para cumplir la restauración de sesión ([RF-14]/[RNF-05]). Se reconstruyen/vacían al iniciar una nueva sesión. Mientras suena una pista, `PlaybackState` se guarda cada 10 s.
- **Purga de la pista actual:** `currentQueueItemId` no es una clave foránea, y al borrar la pista se pierde su lugar. Por eso, en la misma transacción de la purga pasa a la que la seguía en `playbackPosition` o, si no hay, a la primera, con `positionMs = 0` o el marcador si es `PODCAST`; `NULL` si la cola queda vacía. Al eliminar un archivo con la sesión abierta, después manda el motor: si ninguna reproducible la sigue, pasa a la anterior más cercana, con la cola terminada (`TRG-FILE-01`). La purga sí deja huecos en los dos órdenes: es la excepción a `[F-8]`. No afectan al orden relativo y desaparecen con la siguiente mutación de la cola.
- **`[F-13]` Mutación de la cola en caliente:** además de construirse al iniciar reproducción, la cola admite **modificación en tiempo real** durante la sesión activa — encolar (añadir al final / reproducir a continuación), remover y reordenar — conforme a SDD §3.2 ("puede ser modificada en tiempo real"). Toda mutación reescribe `originalPosition`/`playbackPosition` de los items afectados en **una única transacción**, preservando contigüidad y unicidad ([F-8]). El puntero `PlaybackState.currentQueueItemId` apunta a la **posición** (no al índice) y se conserva ante estas mutaciones, salvo al quitar la pista actual: entonces pasa a la que ocupa su lugar (`TRG-QUEUE-02`), o a `NULL` si la cola queda vacía. Apuntar a la posición evita la ambigüedad con `trackId` repetidos ([F-2]). Encolar inserta la pista en los **dos** órdenes: después de la pista actual o al final, según el modo (`TRG-QUEUE-01`). Las demás conservan su orden relativo en ambos, lo que preserva la reversibilidad del shuffle ([F-3]). Quitar saca la pista de los dos órdenes, con la misma garantía. Reordenar cambia los dos órdenes si el shuffle está desactivado, y solo `playbackPosition` si está activo (`TRG-QUEUE-03`).
- **`[F-14]` Tipos pendientes (US-046):** el tipo de una pista está primero en `Track.contentType` y después en la etiqueta `SONUS_TYPE` de su archivo. Mientras falta escribirlo, la pista es un **tipo pendiente**: un archivo vacío con su identificador en almacenamiento privado, fuera de Room y de la copia de seguridad de Android. No guarda el tipo, porque el bueno es siempre el del Catálogo. Deja de estar pendiente cuando el archivo lo dice, o cuando la pista sale del Catálogo.
- **Preparación multi-perfil (Fase 2 — SDD §Adaptación):** El modelo actual asume un único Oyente. La evolución a múltiples perfiles se logra añadiendo `profileId` a `Playlist`, `AppSettings`, `PlaybackState` y `PlaybackProgress` — **sin tocar** `Track`, `Artist`, `Album`, `Genre` ni los motores. Se documenta aquí como costura de migración prevista, no implementada en Fase 1.

## 4. Dominios Cerrados (Enums y Catálogos)

*Conjuntos de valores estáticos predefinidos que limitan la entrada de datos, previniendo la entropía y asegurando la consistencia semántica.*

Kotlin

```kotlin
// Frontera semántica entre tipos de contenido (SDD §1.1: música vs. podcast).
enum class ContentType {
    MUSIC     // Pieza corta, consumo aleatorio. Habilita shuffle como modo natural.
    PODCAST   // Pieza larga, consumo secuencial. Elegible para marcador de reanudación (PlaybackProgress).
    UNKNOWN   // Sin etiqueta SONUS_TYPE en el archivo, o con otro valor. NO se infiere (Invariante 4). El Oyente puede corregirla ([RF-04]).
              // Hasta entonces la pista no está en la navegación por género, artista y álbum (US-041).
}

// Estado de disponibilidad de un Track frente a la realidad del sistema de archivos (Invariante 2).
enum class TrackAvailability {
    AVAILABLE     // Archivo existe y es reproducible por el Motor de Reproducción.
    UNSUPPORTED   // Formato no decodificable ([Restricción 2]): detectado en escaneo o al fallar la decodificación durante la reproducción (§5.2). Visible, no reproducible.
    MISSING       // Detectado como inexistente en reproducción; pendiente de purga en el próximo escaneo ([RF-03]).
}

// Modo de reproducción de la cola ([RF-08]). Construir una cola desde la biblioteca lo deja en OFF (US-041).
enum class RepeatMode {
    OFF   // Al agotar la cola, la reproducción se detiene (cierre del Ciclo de Reproducción, SDD §1.3).
    ONE   // Repite indefinidamente la pista actual.
    ALL   // Al agotar la cola, reinicia desde el principio.
}

// [F-10] Estado RESUMIBLE del motor que se persiste (subconjunto de PlaybackStatus). Nunca se persisten
// estados transitorios (PLAYING/PREPARING/INTERRUPTED/ERROR): al restaurar tras OOM no debe haber autoplay ([RNF-05]).
enum class ResumeStatus {
    STOPPED   // Sesión cerrada por el Oyente, o cola terminada.
    PAUSED    // Sesión abierta, en pausa o sonando; se restaura en pausa, lista para reanudar desde positionMs.
}

// Estado RUNTIME (en memoria, ViewModel/Service) del Motor de Reproducción — NO se persiste; ver Máquina de Estados §5.1.
enum class PlaybackStatus {
    IDLE       // Inactivo, sin pista cargada. Estado de arranque nominal (SDD §4.1, secuencia de arranque paso 5).
    PREPARING  // Decodificando/inicializando el flujo antes de emitir sonido ([RNF-02]).
    PLAYING    // Emitiendo flujo de audio al hardware.
    INTERRUPTED // Callado por otra aplicación que va a terminar. Continúa solo si dura 2 minutos o menos ([RF-10]).
    PAUSED     // Pausado por el Oyente, por pérdida de foco, o por desconexión de periférico.
    STOPPED    // Detenido explícitamente por el Oyente; sesión cerrada que se puede retomar.
    QUEUE_ENDED // Cola terminada: no quedan pistas. En pantalla también es "Detenido" y se persiste como ResumeStatus.STOPPED.
    ERROR      // Fallo irrecuperable de la pista actual; dispara salto a la siguiente ([RF-09]).
}

// Preferencia de tema visual (dato de configuración; no comportamental).
enum class ThemePreference {
    SYSTEM  // Sigue el tema del sistema operativo.
    LIGHT
    DARK
}
```

> **`[F-12]` Limitación conocida — mono-género:** `Track` referencia un único `Genre`. Algunos esquemas ID3 admiten múltiples géneros; el modelo adopta uno solo, coherente con la organización por género único del SDD. De requerirse multi-género en el futuro, se introduciría una tabla puente `Track` N:M `Genre` sin alterar el resto del esquema.

## 5. Máquina de Estados (Ciclos de Vida)

*Para las entidades que mutan con el tiempo, esta sección define estrictamente los estados posibles y las transiciones legales. Evita estados huérfanos o transiciones imposibles.*

### 5.1. Ciclo de Vida de: Motor de Reproducción (`PlaybackStatus` runtime; snapshot en `PlaybackState`)

Es el ciclo de vida **crítico** del sistema: gobierna el **Equilibrio de Continuidad** (SDD §1.2) y la **Invariante 6 (Continuidad como Prioridad Operativa)**. El estado transita en memoria (`PlaybackStatus`); solo su subconjunto **resumible** (`ResumeStatus`) + `positionMs` + puntero de cola se persiste en `PlaybackState`. Se refleja en tiempo real en el Foreground Service, la notificación persistente ([RF-13]) y la UI (mini-reproductor y pantalla completa).

- **Estado Inicial (Nacimiento):** `IDLE` (motor posicionado tras el arranque, sin pista cargada).
- **Estados Finales (Terminación):** No hay estado final absoluto — el motor es cíclico (SDD §1.3). `STOPPED` es el cierre voluntario de una sesión, desde el cual siempre se puede reiniciar el ciclo.

| **Estado Origen** | **Evento / Trigger (Acción)** | **Estado Destino (Resultado)** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| `IDLE` | Oyente pulsa "Reproducir" | `PREPARING` | La cola tiene ≥ 1 `QueueItem` con `Track.availability = AVAILABLE`. Si el track es `PODCAST`, `positionMs` se inicializa desde `PlaybackProgress` si existe. |
| *(cualquiera)* | Oyente reproduce contenido desde la biblioteca | `PREPARING` | El contexto tiene ≥ 1 pista `AVAILABLE`; si no, nada cambia. Reemplaza la cola y persiste `repeatMode=OFF` en la misma transacción. `shuffleEnabled` no cambia, salvo con "Reproducir en aleatorio". |
| `PREPARING` | Decodificador listo, hardware negociado | `PLAYING` | Inicio sub-segundo ([RNF-02]). Se adquiere el foco de audio. |
| `PREPARING` | Error de decodificación / archivo ausente | `ERROR` | Marca el `Track` como `UNSUPPORTED` o `MISSING`, según la causa (§5.2). Sin acceso o ante la duda, no lo marca. |
| `PLAYING` | Oyente pulsa "Pausa" | `PAUSED` | Persiste `resumeStatus=PAUSED`, `positionMs`, y `PlaybackProgress` si es PODCAST. |
| `PLAYING` | Pérdida de foco que permite seguir sonando (aviso, GPS) | `PLAYING` *(ducking)* | Atenúa volumen sin cambiar de estado ([RF-10]). |
| `PLAYING` / `PREPARING` | Pérdida transitoria de foco que exige silencio (llamada, mensaje de voz) | `INTERRUPTED` | El audio nunca se superpone a una app con prioridad ([RF-10] / Perturbación 6). Persiste `resumeStatus=PAUSED`, `positionMs` y `PlaybackProgress` si es `PODCAST`. |
| `PLAYING` / `PREPARING` / `INTERRUPTED` | Pérdida definitiva de foco (otra app reproduce música o video) | `PAUSED` | Igual que la anterior. No reanuda. |
| `INTERRUPTED` | Retorno de foco en 2 minutos o menos | `PLAYING` | Continúa desde el mismo punto. No persiste nada. |
| `INTERRUPTED` | Pasan más de 2 minutos | `PAUSED` | Requiere reanudación manual. |
| `INTERRUPTED` | Oyente pulsa "Pausar", o desconexión de salida | `PAUSED` | No suena al terminar la interrupción. |
| `INTERRUPTED` | Oyente pulsa "Detener" o descarta la notificación | `STOPPED` | Igual que desde `PLAYING`. |
| `INTERRUPTED` | Oyente quita la pista actual o la lleva a su final | `INTERRUPTED` | La siguiente reproducible queda en espera, con el mismo límite; `QUEUE_ENDED` si no hay. |
| `INTERRUPTED` / `PAUSED` / `STOPPED` | Oyente pide que suene y el SO rechaza el foco | `PAUSED` | La pista elegida queda donde iba a empezar. Reglas en `interfaces_contract` `TRG-ENV-01`. |
| `PLAYING` / `PREPARING` | Desconexión de salida (`ACTION_AUDIO_BECOMING_NOISY`) | `PAUSED` | Pausa instantánea; no reanuda sin una orden, que también puede enviar un dispositivo al conectarse ([RF-11] / Perturbación 7). Persiste `resumeStatus=PAUSED`, `positionMs` y `PlaybackProgress` si es `PODCAST`. Desde `PREPARING`, la pista queda donde iba a empezar, o `QUEUE_ENDED` si no hay ninguna reproducible. |
| `PLAYING` | Fin de pista y hay siguiente en cola | `PREPARING` | Avanza según `RepeatMode`/`shuffle` usando `playbackPosition`. Se persiste `positionMs = 0`, o el marcador si la siguiente es `PODCAST`, y nuevo `currentQueueItemId`. Si la que termina es `PODCAST`, se borra su `PlaybackProgress`, también en las tres filas siguientes. El puntero se actualiza ante **cualquier** cambio de pista, manual o automático. |
| `PLAYING` | Fin de la última pista y `RepeatMode = ALL` | `PREPARING` | Suena la primera pista reproducible. La cola no se reconstruye ni cambia de orden. |
| `PLAYING` | Fin de pista y `RepeatMode = ONE` | `PLAYING` | La misma pista suena desde 0. Se persiste `positionMs = 0`. |
| `PLAYING` | Fin de pista sin siguiente y `RepeatMode = OFF` | `QUEUE_ENDED` | Cierre del Ciclo de Reproducción (SDD §1.3): **cola terminada**. Se persiste `resumeStatus=STOPPED`, `positionMs = 0` y el puntero en la última pista reproducible. |
| `PLAYING` / `PREPARING` | Error de la pista actual | `ERROR` → `PREPARING` | **Invariante 6 / [RF-09]:** salta automáticamente a la siguiente pista `AVAILABLE`, que inicia en su marcador si es `PODCAST`; solo cae a `QUEUE_ENDED` si no queda ninguna. Con `RepeatMode = ALL` continúa por el principio y termina tras una vuelta completa de fallos. Si falla antes de sonar tras un "Anterior", el salto continúa hacia atrás. |
| `PAUSED` | Oyente pulsa "Reproducir" | `PLAYING` | Reanuda desde `positionMs` persistido. |
| `PAUSED` / `STOPPED` / `QUEUE_ENDED` | Oyente quita Sonus de recientes, o Android cierra el servicio en segundo plano | `IDLE` | Se cierra la sesión y se retira la notificación; lo guardado se restaura al volver a abrir. Con una pista que suena o se prepara para sonar, quitar Sonus de recientes no cambia nada. |
| `PAUSED` / `PLAYING` / `PREPARING` / `ERROR` | Oyente pulsa "Detener" o descarta la notificación | `STOPPED` | Persiste `resumeStatus=STOPPED`, la pista, `positionMs` y, si es `PODCAST`, `PlaybackProgress`. Descarta los saltos pendientes. Reglas en `interfaces_contract` `TRG-PLAY-06`. |
| `STOPPED` | Oyente pulsa "Reproducir" | `PREPARING` | Continúa desde `positionMs`. Si la pista ya no se puede reproducir, suena la siguiente reproducible desde 0, o desde su marcador si es `PODCAST` (con `RepeatMode = ALL`, continuando por el principio); si no queda ninguna, `QUEUE_ENDED`. |
| `STOPPED` | Oyente selecciona "Siguiente" o "Anterior" | `PREPARING` | Mismas reglas que desde `PAUSED`, sobre la pista y la posición guardadas. |
| `PAUSED` / `PLAYING` / `INTERRUPTED` | Oyente selecciona "Siguiente" o "Anterior" | `PREPARING` | Termina en `PLAYING`, también desde `PAUSED`. Si la pista que se abandona es `PODCAST`, persiste su `PlaybackProgress`; si lo es la de destino, inicia en su marcador. Reglas en `interfaces_contract` `TRG-PLAY-03/04`. |
| `PAUSED` / `PLAYING` / `STOPPED` | Oyente selecciona "Siguiente" sin pista reproducible posterior y `RepeatMode` en `OFF` u `ONE` | `QUEUE_ENDED` | Cola terminada, con la misma persistencia que el fin de la última pista. |
| `QUEUE_ENDED` | Oyente selecciona "Anterior" | `PREPARING` | Reproduce desde 0 la pista en la que terminó la cola. Si ya no se puede reproducir, la más cercana hacia atrás o, si no hay, la última reproducible del orden vigente. |
| `QUEUE_ENDED` | Oyente selecciona "Siguiente" y `RepeatMode = ALL` | `PREPARING` | Suena la primera pista reproducible. |
| `QUEUE_ENDED` | Oyente encola una pista | `QUEUE_ENDED` | No suena nada. Desde ese momento, "Siguiente" pasa a `PREPARING` en cualquier `RepeatMode` y suena la primera pista reproducible que sigue a la actual; si no hay ninguna, se aplican las demás filas. |
| `QUEUE_ENDED` | Oyente selecciona "Siguiente" (`RepeatMode` en `OFF` u `ONE`), "Reproducir" o "Detener" | `QUEUE_ENDED` | Sin efecto. |
| *(cualquiera con sesión)* | Cambio de `RepeatMode` | *(mismo)* | Persiste `repeatMode`. No altera la reproducción. |
| *(cualquiera con sesión)* | Oyente encola una pista | *(mismo)* | Persiste los dos órdenes ([F-13]). No altera la reproducción ni el puntero. |
| *(cualquiera con sesión)* | Oyente mueve una pista, también la actual | *(mismo)* | Persiste los órdenes que cambian ([F-13]). No altera la reproducción ni el puntero. En `QUEUE_ENDED`, "Siguiente" pasa a comportarse como después de encolar. |
| *(cualquiera con sesión)* | Oyente quita una pista que no es la actual | *(mismo)* | Persiste los dos órdenes ([F-13]). No altera la reproducción ni el puntero. |
| `PLAYING` / `PREPARING` / `ERROR` | Oyente quita la pista actual y hay otra que sigue | `PREPARING` | Suena la primera reproducible que sigue, según `RepeatMode`. Persiste el puntero y, si la quitada es `PODCAST`, su `PlaybackProgress`. Reglas en `interfaces_contract` `TRG-QUEUE-02`. |
| `PAUSED` / `STOPPED` | Oyente quita la pista actual y hay otra que sigue | *(mismo)* | La pista que sigue pasa a ser la actual, sin sonar. |
| `PLAYING` / `PREPARING` / `ERROR` / `PAUSED` / `STOPPED` | Oyente quita la pista actual y ninguna sigue | `QUEUE_ENDED` | El puntero queda en la reproducible más cercana antes de la quitada o, si no hay, en la más cercana que quede. |
| `QUEUE_ENDED` | Oyente quita la pista en la que terminó y hay otra que sigue | `STOPPED` | No suena nada. "Reproducir" inicia la nueva pista actual. |
| `QUEUE_ENDED` | Oyente quita la pista en la que terminó y ninguna sigue | `QUEUE_ENDED` | El puntero queda en la reproducible más cercana antes de la quitada. |
| *(cualquiera con sesión)* | Oyente quita la última pista que queda en la cola | `IDLE` | Se cierra la sesión. Si la pista actual ya no está en la biblioteca y está en `PLAYING` o `PAUSED`, el cierre espera a que termine o el Oyente salga de ella. |
| *(cualquiera con sesión)* | Cambio de aleatorio | *(mismo)* | Persiste `shuffleEnabled` y `playbackPosition` ([F-3]). No altera la reproducción. |
| `PAUSED` / `PLAYING` | Oyente usa "Seek" | *(mismo)* | Persiste `positionMs` sin salir de `PLAYING`/`PAUSED`, y `PlaybackProgress` si es `PODCAST`. En `PAUSED` puede quedar al final de la pista. |
| `PLAYING` | Oyente usa "Seek" hasta el final | `PREPARING` / `QUEUE_ENDED` | Equivale al fin natural de la pista, según `RepeatMode`. También ocurre al reproducir una pista que quedó en `PAUSED` al final. |
| `PLAYING` | Cada 10 s | *(mismo)* | Persiste `resumeStatus=PAUSED`, la pista, `positionMs` y, si es `PODCAST`, `PlaybackProgress`. |
| *(cualquiera)* | **Terminación forzada del SO (OOM kill)** o cierre de la sesión | `IDLE` → restauración | Cuando la aplicación vuelve a estar visible sin sesión, se relee `PlaybackState` + `QueueItem` (por `playbackPosition`) y se reposiciona con `currentQueueItemId`, restaurando pista, `positionMs`, cola y modo en **< 2s** ([RNF-05] / Perturbación 3). **Sin autoplay:** se restaura según `resumeStatus` (`PAUSED`/`STOPPED`), nunca en `PLAYING`. Reglas en `interfaces_contract` `TRG-ENV-05`. |

### 5.2. Ciclo de Vida de: `Track` (Disponibilidad frente al Sistema de Archivos)

Gobierna el **Equilibrio de Organización** y la **Invariante 2 (Fidelidad al Sistema de Archivos)**.

- **Estado Inicial (Nacimiento):** `AVAILABLE` (al ser descubierto e indexado con metadatos extraíbles y formato soportado).
- **Estados Finales (Terminación):** Purga (el registro se **elimina** del Catálogo; no hay estado "fantasma" — Invariante 2).

| **Estado Origen** | **Evento / Trigger (Acción)** | **Estado Destino (Resultado)** | **Condiciones / Validaciones Previas** |
| --- | --- | --- | --- |
| *(no existe)* | Escaneo descubre archivo con formato soportado | `AVAILABLE` | Metadatos extraídos; campos ausentes → centinela id=1 / `NULL` ([RF-02], Invariante 4, §1). |
| *(no existe)* | Escaneo descubre archivo con formato **no** soportado | `UNSUPPORTED` | Indexado pero no reproducible ([Restricción 2]); visible en biblioteca. |
| `AVAILABLE` | Motor intenta reproducir y el archivo no existe | `MISSING` | Solo si su Carpeta Fuente se puede consultar. Dispara salto a la siguiente pista ([RF-09] / Perturbación 4). |
| `AVAILABLE` | Motor intenta reproducir y falla la **decodificación** (formato no soportado detectado en runtime / archivo corrupto) | `UNSUPPORTED` | Coherente con el error en `PREPARING` de §5.1. El track permanece **visible pero no reproducible** ([Restricción 2]); dispara salto a la siguiente pista ([RF-09] / Invariante 6). |
| `AVAILABLE` | Motor intenta reproducir y no puede leer el archivo por otra causa (sin acceso, carpeta que no responde, error pasajero) | `AVAILABLE` | No se marca; dispara salto a la siguiente pista. |
| `UNSUPPORTED` | Próximo escaneo puede leer el archivo, aunque no haya cambiado | `AVAILABLE` | Metadatos del archivo; conserva identidad, `contentType` y `dateAddedMs`. Si está `UNKNOWN` y sin tipo pendiente, toma el de su archivo. |
| `MISSING` | Próximo escaneo encuentra el archivo, pero no lo puede leer | `UNSUPPORTED` | Conserva los metadatos que tenía. |
| `AVAILABLE` | Oyente edita metadato ([RF-04]) | `AVAILABLE` | Se reescriben en disco solo las etiquetas cambiadas; si cambia `contentType` se borra el marcador, y si es lo único que cambia, el archivo se escribe después (`[F-14]`). Se recalculan FKs `artistId`/`albumId`/`genreId` y se purgan dimensiones huérfanas (Bucle de Coherencia del Catálogo, SDD §4.1). |
| `AVAILABLE` | Oyente edita metadato y el archivo no existe | `MISSING` | Nada se guarda. |
| `AVAILABLE` / `UNSUPPORTED` | Oyente confirma **eliminación física** ([RF-06]) | *(purgado)* | **Invariante 5:** requiere confirmación explícita. Se borra el archivo, el registro `Track` y en cascada sus vínculos de playlist, cola y marcador. |
| `AVAILABLE` / `UNSUPPORTED` / `MISSING` | Oyente confirma la eliminación y el archivo ya no está | *(purgado)* | Se purga en ese momento, igual que si se hubiera borrado, y se avisa que la pista ya no está. |
| `MISSING` | Próximo escaneo confirma ausencia | *(purgado)* | Se elimina del Catálogo y de todas las playlists automáticamente ([RF-03] / Invariante 2). |
| `MISSING` | Próximo escaneo re-descubre el archivo en la misma URI | `AVAILABLE` | Reaparición del archivo; se re-habilita para reproducción, con la misma identidad, `contentType` y `dateAddedMs`. Si está `UNKNOWN` y sin tipo pendiente, toma el de su archivo. |

### 5.3. Ciclo del Proceso de Escaneo (Motor de Biblioteca)

Ciclo operativo, no entidad persistida, pero define transiciones observables por la UI (indicador de progreso, [RNF-03]). Estado inicial `IDLE`; sin estado final (cíclico).

| **Estado Origen** | **Evento / Trigger** | **Estado Destino** | **Condiciones / Validaciones** |
| --- | --- | --- | --- |
| `IDLE` | Primera ejecución / re-escaneo manual | `SCANNING` | Debe existir ≥ 1 `SourceFolder` con permiso vigente ([RF-01]). Corre en background thread ([RNF-03]). |
| `SCANNING` | Recorrido recursivo completado | `SYNCING` | Reporta progreso determinista si supera 1s ([RNF-03]). |
| `SYNCING` | Altas, bajas y purga de huérfanos aplicadas | `IDLE` (Catálogo actualizado) | Estado de cierre del Ciclo de Escaneo (SDD §1.3): sin archivos sin procesar ni entradas huérfanas. |
| `SCANNING` | Una carpeta no responde, perdió el permiso o no se lee entera ([Restricción 6]) | `SCANNING` | Conserva sus pistas y sigue con las demás. El resumen la nombra. No borra por error de acceso. |
| `SCANNING` / `SYNCING` | No se puede escribir el Catálogo, o el escaneo inicial no pudo leer ninguna carpeta | `IDLE` (con aviso) | Notifica al Oyente; conserva el último Catálogo coherente. |

La **actualización automática** queda fuera de este ciclo: tiene su propio estado (`LibraryUpdateState`), no muestra progreso ni fallos, y solo trabaja tras la primera ejecución. Empieza al mostrar Sonus, al agregar una carpeta o con un aviso de cambios mientras Sonus está en pantalla o sonando. No coincide con un escaneo, una edición ni un borrado: les cede el turno y se repite después.

## 6. Datos Semilla y Retención (Termodinámica del Dato)

*Reglas de inicialización y envejecimiento de la memoria del sistema.*

### 6.1. Condiciones de Inicialización (Big Bang)

Registros que deben existir en el momento cero del despliegue (creados en la migración/`onCreate` de la base de datos Room):

- **`Artist`, `Album`, `Genre` — Registro centinela reservado:** Cada una de estas tablas se siembra con **una fila fija `id = 1`** cuyo `name` es una cadena vacía sentinela. Es el destino por defecto de las FKs de cualquier `Track` cuya etiqueta ID3 correspondiente esté ausente. La **capa de presentación** renderiza `id = 1` como la etiqueta localizada ("Sin artista", "Sin álbum", "Sin género"). Materializa la **Invariante 4** sin inventar datos y sin acoplar el idioma a los datos (§1). Para `Album` semilla, `artistId = 1`. **Estos registros nunca se purgan.**
- **`PlaybackState` — Fila singleton:** Una única fila `id = 1` con `currentQueueItemId = NULL`, `positionMs = 0`, `repeatMode = OFF`, `shuffleEnabled = false`, `resumeStatus = STOPPED`. Es el motor en su estado de arranque nominal (SDD §4.1, paso 5).
- **`AppSettings` — Fila singleton:** Una única fila `id = 1` con `onboardingCompleted = false`, `themePreference = SYSTEM`. `onboardingCompleted = false` fuerza el flujo de primera ejecución (permisos → selección de Carpetas Fuente → escaneo inicial; Apalancamiento 5, SDD §4.1).
- **`SourceFolder`, `Track`, `Playlist`, `QueueItem`, `PlaybackProgress`:** **Vacíos** en el Big Bang. La biblioteca nace vacía; se puebla exclusivamente por acción del Oyente (agregar carpetas) y del Motor de Biblioteca (escaneo). Ningún contenido precargado (coherente con la autarquía, Invariante 1, y la soberanía, Invariante 3).

### 6.2. Volumen y Depuración (Purge / Archiving)

- **Tasa de Crecimiento Esperada:**
  - `Track`: **1 registro por archivo de audio** en las Carpetas Fuente. Es la tabla dominante en volumen; acotada por la capacidad de almacenamiento del dispositivo ([Restricción 1], Bucle de Crecimiento de Biblioteca). Diseño orientado a decenas de miles de filas ([Restricción 4]).
  - `Artist`/`Album`/`Genre`: crecimiento sublineal (varias pistas comparten dimensión). Normalización exigida por **[RNF-08]** para minimizar la huella.
  - `PlaylistTrackCrossRef`: crece con la actividad de curación del Oyente (Bucle de Enriquecimiento de Playlists).
  - `QueueItem`: acotado al tamaño de la sesión activa; se reconstruye por sesión.
  - `PlaybackProgress`: acotado al número de podcasts con reanudación pendiente; nunca crece con la música.
  - `PlaybackState`/`AppSettings`: **cardinalidad fija = 1** (singletons). No crecen.
- **`[F-5]` Huella de carátulas:** Las carátulas **no se persisten** como archivos propios. Se leen *on-demand* desde los bytes embebidos del archivo de audio (`hasEmbeddedArtwork = true`), y se guardan solo en memoria (ADR-009). Cada imagen se identifica por la `uri` **y** `fileLastModifiedMs`, porque la `uri` no cambia cuando cambia el archivo. Huella en disco = **cero**, honrando [RNF-08]. La carátula de álbum es la de su primera pista visible con `hasEmbeddedArtwork = true`, en el orden en que se ven dentro de él: por número, después las que no tienen, por título y, si empatan, la que llegó antes a la biblioteca. Si esa imagen no se puede leer, no se prueba con otra. "Sin álbum" (`id = 1`) nunca tiene (US-040). **Escritura (US-043):** el Oyente puede cambiarla o quitarla. El archivo queda con una sola imagen, un JPEG de 1500 px y 1 MB como máximo, o con ninguna. La imagen de Sonus que se ve cuando no hay carátula es de la interfaz: no se guarda ni cambia `hasEmbeddedArtwork`. La única copia fuera del archivo es la de un formulario sin guardar, privada, y se borra al cerrarlo.
- **Políticas de Depuración:**
  - **Purga por fidelidad (Invariante 2 / [RF-03]):** Cada escaneo y cada actualización automática eliminan los `Track` cuyo archivo ya no está en su Carpeta Fuente, solo si esa carpeta se pudo leer entera, y en cascada sus vínculos en `PlaylistTrackCrossRef`, `QueueItem` y su `PlaybackProgress`. No se conservan entradas fantasma.
  - **Purga de dimensiones huérfanas:** Tras cada escaneo, tras cada edición de metadatos ([RF-04]), tras eliminar un archivo ([RF-06]) y tras eliminar una `SourceFolder`, se eliminan los `Artist`/`Album`/`Genre` que ya no son referenciados por ningún `Track` — **excepto los registros centinela `id = 1`**. Mantiene la huella mínima ([RNF-08]).
  - **Vaciado de cola:** `QueueItem` se purga/reconstruye al iniciar una nueva sesión de reproducción; no se acumula histórico de colas.
  - **Retención de datos comportamentales: PROHIBIDA (`0 días`).** El sistema **no genera** registros de comportamiento del Oyente ([RNF-07] / Invariante 3), por lo que no existe política de archivado ni caducidad para ellos: simplemente **no se crean**. `PlaybackProgress` no es una excepción: guarda una única posición operativa por pista (marcador de reanudación), no un historial ni una métrica de hábitos. La única "memoria" del sistema es su estado operativo actual, nunca su historia de uso.
