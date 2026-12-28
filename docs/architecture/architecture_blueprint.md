# Blueprint de Arquitectura de Software

> Este documento es el mapa topológico integral del sistema, unificando desde el contexto exterior hasta las estructuras atómicas de código. Se debe utilizar para gobernar las dependencias, responsabilidades y el stack tecnológico. Mantener el formato jerárquico estricto.
>

## 1. Contexto y Fronteras del Ecosistema

*Esta sección trata al sistema como una caja negra indivisible para mapear exclusivamente sus interacciones operativas con el mundo exterior*.

> **Encuadre.** Sonus es una **aplicación móvil Android nativa (Kotlin)**, **100% local y air-gapped** (Invariante 1 / [RNF-06]), con **Arquitectura Limpia**, patrón **Model–ViewModel–View** y enfoque **Single-Activity**. La frontera del sistema es el **artefacto `.apk` en ejecución** (proceso de aplicación + Foreground Service). El Motor de Biblioteca y el Motor de Reproducción (SDD §2.2) son agentes *lógicos internos* que residen dentro de esa frontera; se descomponen en las secciones 2 y 3. El único agente que cruza la frontera es **El Oyente**.

**Diagrama de Contexto del Sistema (C4 Nivel 1):**

```mermaid
graph TB
    Oyente(["👤 El Oyente<br/>(Agente humano soberano)"])
    Sonus["🎵 SONUS<br/>(App Android nativa · Kotlin · MVVM · Single-Activity)<br/>Gobierna la biblioteca de audio local"]

    subgraph Entorno["Entorno del Dispositivo (fuera de la frontera)"]
        SO["🤖 Sistema Operativo Android<br/>(+ capa MIUI/HyperOS)"]
        FS["📁 Sistema de Archivos Local<br/>(Almacenamiento del dispositivo)"]
        HW["🔊 Hardware de Audio<br/>(altavoz · auriculares · Bluetooth)"]
    end

    RED["☁️ Red / Nube / Servidores / Telemetría"]

    Oyente -->|"Comandos (C1): navegar, reproducir,<br/>editar metadatos, gestionar playlists"| Sonus
    Sonus -->|"Estado visual (C2): catálogo, mini-reproductor,<br/>pantalla completa"| Oyente

    Sonus <-->|"SAF (C5): leer/escribir ID3, eliminar archivos"| FS
    Sonus <-->|"AudioFocus · MediaSession · Foreground<br/>Service · notificaciones · permisos (C3/C4)"| SO
    Sonus -->|"Flujo PCM decodificado (C6)"| HW
    HW -->|"BECOMING_NOISY (C4)"| Sonus
    SO -->|"Controles de transporte · OOM kill (C3/C4)"| Sonus

    Sonus -. "❌ SIN INTEGRACIÓN<br/>(Invariante 1 / [RNF-06])" .-> RED

    style Sonus fill:#2d6a4f,color:#fff,stroke:#1b4332,stroke-width:3px
    style RED fill:#6c757d,color:#fff,stroke-dasharray: 5 5
    style Oyente fill:#1d3557,color:#fff
```

### 1.1. Actores (Agentes Operativos)

- **El Oyente (Agente humano — Autoridad soberana absoluta):** Único usuario del sistema (Fase 1) y máxima autoridad dentro de sus fronteras (SDD §2.2 / Invariante 3). Inyecta comandos y consume resultados a través de dos superficies:
  - **En primer plano — Interfaz visual (Canales C1↑ / C2↓):** emite comandos discretos (`sealed interface`) sobre el `ViewModel` — configurar Carpetas Fuente, navegar y filtrar el catálogo, controlar la reproducción, editar metadatos ID3, gestionar playlists, eliminar archivos — y recibe el estado observable (`StateFlow<UiState>`) que alimenta la navegación de biblioteca, el mini-reproductor persistente y la pantalla de reproducción completa (SDD §2.1; contrato §1.1; [RF-01, RF-04..RF-08, RF-12]).
  - **En segundo plano — Controles de transporte (Canal C3):** gobierna la reproducción sin abrir la aplicación, mediante notificación persistente, pantalla de bloqueo o botones de auriculares (`MediaButton` → play/pause/next/prev/seek/stop/repeat/shuffle) ([RF-13]; `TRG-ENV-03`).
  - **Nivel de autoridad:** soberano irrestricto. Ningún proceso interno puede anular, restringir ni anticipar su voluntad (Invariante 3). No existen roles secundarios, cuentas ni jerarquías de usuario.

### 1.2. Sistemas Externos (Dependencias)

*Software o hardware fuera de la jurisdicción del sistema pero de integración obligatoria (SDD §2.1 Out-of-Scope). Todas las dependencias son locales al dispositivo; ninguna es remota.*

- **Sistema Operativo Android (+ capa MIUI/HyperOS):** plataforma anfitriona y único proveedor de autorización (contrato §1.2). La integración se materializa sobre APIs de la capa estándar del SO ([RNF-09]):
  - **Storage Access Framework (SAF) — C5:** mecanismo único de acceso al almacenamiento (`ACTION_OPEN_DOCUMENT_TREE`, `DocumentFile`, permisos de árbol persistidos con `takePersistableUriPermission`); frontera de autorización efectiva por carpeta ([RF-01]; [Restricción 6]).
  - **Foco de Audio y salida — C4:** `AudioManager` / `AudioFocusRequest` (*ducking*/pausa — [RF-10]) y broadcast `ACTION_AUDIO_BECOMING_NOISY` (corte de seguridad periférica — [RF-11]).
  - **Sesión de Medios — C3:** `MediaSession` (androidx.media3.session) para publicar estado y recibir comandos de transporte en segundo plano ([RF-13]).
  - **Supervivencia del proceso — C4:** `Foreground Service` de tipo `mediaPlayback` anclado a notificación persistente, en tensión con las políticas de terminación de MIUI/HyperOS (Perturbación 3; [RNF-04]). El SO puede terminar el proceso por OOM, disparando la restauración de sesión (`TRG-ENV-05` / [RNF-05]).
  - **Decodificación de medios — C6:** `MediaCodec` / `AudioTrack` (vía el reproductor de AndroidX Media3) para decodificar y emitir audio ([RF-07]; [RNF-02, RNF-09]).
  - **Permisos declarados:** `POST_NOTIFICATIONS` (API 33+), `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, y `WAKE_LOCK`, de instalación, para que el audio no se corte con la pantalla apagada. Sin permisos de red ni de media runtime (ver §1.3).
- **Sistema de Archivos Local (Almacenamiento del dispositivo) — C5:** repositorio físico de los Archivos de Audio y sus Metadatos Embebidos (ID3). Fuente única de verdad del catálogo: el `Track` existe si y solo si su archivo existe (Invariante 2). Sonus lo lee (descubrimiento, extracción ID3, carátulas *on-demand*), escribe sobre él (etiquetas y carátula) y elimina archivos por orden explícita del Oyente, pero no gobierna su estructura general ([RF-02, RF-03, RF-04, RF-06]). Se accede siempre vía SAF, nunca por rutas textuales ni `MediaStore` (ver §1.3). Su volatilidad externa se absorbe por re-escaneo (Perturbaciones 4/5).
- **Hardware de Audio del dispositivo — C6:** destino físico del flujo de audio decodificado (PCM): altavoz, auriculares con cable y Bluetooth. Sonus emite hacia él a través del *pipeline* de audio del SO y reacciona a su desconexión (`BECOMING_NOISY` — [RF-11]); la mediación es del SO.

### 1.3. Exclusiones Explícitas (Anti-Alcance)

- **Cualquier red, servidor, servicio en la nube o API remota:** Sonus no establece comunicación de red. El binario **no declara `android.permission.INTERNET`**. *Justificación:* Invariante 1 (Autarquía Absoluta) / [RNF-06]. No existe "modo online" ni "funcionalidad premium remota".
- **Telemetría, analítica y reporte remoto de errores (Crashlytics, Sentry, analytics):** ningún paquete de reporte a terceros se compila en la aplicación. *Justificación:* [RNF-06] y principio P5; el registro, de existir, es estrictamente local y operativo. Refuerza la Invariante 3 ([RNF-07]).
- **`MediaStore` y permisos de media runtime (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`):** el descubrimiento se realiza exclusivamente por SAF. *Justificación:* la identidad natural del `Track` es la URI de contenido SAF (modelo §1); los permisos de media runtime serían redundantes y divergirían del modelo SAF (contrato §1.2).
- **Servicios de enriquecimiento de metadatos/carátulas en línea y motores de recomendación o ML:** el sistema no consulta bases externas, no descarga carátulas remotas y no infiere, sugiere ni reorganiza contenido. *Justificación:* Invariante 4 (No Invención de Datos) e Invariante 3. Las carátulas se resuelven solo desde bytes embebidos ([F-5]).
- **Cuentas de usuario, autenticación e identidad:** no hay credenciales, tokens, sesiones ni perfiles. *Justificación:* sistema monousuario; la autorización se delega al modelo de permisos del SO (contrato §1.2). La costura multi-perfil (Fase 2) está prevista en el modelo de dominio, fuera del alcance de Fase 1.
- **Otras aplicaciones que compiten por recursos de audio:** sin integración directa; toda interacción está mediada por el SO vía foco de audio (`TRG-ENV-01`). *Justificación:* Sonus reacciona a las señales del SO, nunca negocia con otras apps (Perturbación 6).

## 2. Unidades Desplegables y Stack Tecnológico (Nivel Contenedores)

*Identifica las piezas de software y almacenamiento que se ejecutan de forma independiente*. *Esta es la base tecnológica del proyecto.*

> **Topología.** Sonus se distribuye como un único `.apk` que corre en un solo proceso del SO. Los "contenedores" de este nivel no son procesos separados, sino unidades con ciclo de vida de ejecución o almacenamiento independiente: la `Activity` anfitriona (ligada a la UI), el `Foreground Service` de reproducción (que sobrevive a la destrucción de la UI), las operaciones de biblioteca en segundo plano y el almacén Room/SQLite. Comparten un único grafo Hilt y una única instancia de base de datos.
>
> **Stack base transversal:** Kotlin · Corrutinas + `Flow`/`StateFlow` · Hilt · Arquitectura Limpia en 3 capas (presentación → dominio → datos), MVVM, Single-Activity. `minSdk` API 26+ con manejo específico de API 33+ (`POST_NOTIFICATIONS`, tipos de FGS). Justificaciones en los ADR (§5).

**Diagrama de Contenedores (C4 Nivel 2):**

```mermaid
graph TB
    Oyente(["👤 El Oyente"])

    subgraph APK["📦 Proceso único de la App (.apk) — grafo Hilt compartido"]
        C1["🖼️ C-01 · Presentación<br/>Single-Activity + Jetpack Compose<br/>+ ViewModels (StateFlow)"]
        C4c["🔎 C-04 · Motor de Biblioteca<br/>Escaneo (WorkManager) · edición/borrado<br/>(Coroutines IO)"]
        C2["▶️ C-02 · Servicio de Reproducción<br/>Foreground Service · Media3<br/>(ExoPlayer + MediaSession)"]
        C3[("🗄️ C-03 · Almacén Local<br/>Room sobre SQLite")]
    end

    SO["🤖 SO Android (SAF · AudioManager ·<br/>MediaSession · notificaciones)"]
    FS["📁 Sistema de Archivos Local"]
    HW["🔊 Hardware de Audio"]

    Oyente -->|"C1: comandos"| C1
    C1 -->|"C2: UiState observable"| Oyente

    C1 -->|"comandos de transporte<br/>(MediaController ↔ MediaSession, IPC Binder local)"| C2
    C2 -->|"NowPlaying/estado (Flow)"| C1
    C1 -->|"consultas/comandos de dominio (in-proc)"| C4c

    C1 -->|"lee catálogo/playlists/config (Flow)"| C3
    C4c -->|"escribe Track/dimensiones (Room)"| C3
    C2 -->|"lee cola / persiste PlaybackState (Room)"| C3

    C4c <-->|"SAF (C5): leer/escribir ID3, borrar"| FS
    C4c -.->|"selección de carpetas · permisos"| SO
    C2 <-->|"AudioFocus · MediaSession · FGS (C3/C4)"| SO
    C2 -->|"PCM (C6)"| HW

    style C1 fill:#1d3557,color:#fff
    style C2 fill:#2d6a4f,color:#fff
    style C3 fill:#6a4c93,color:#fff
    style C4c fill:#e07a5f,color:#fff
    style APK fill:#f8f9fa,stroke:#adb5bd
```

### 2.1. Inventario de Contenedores

- **Contenedor `C-01`: `Presentación (Single-Activity Host)`**
  - **Naturaleza Técnica:** Capa de presentación Android nativa: una única `Activity` anfitriona + **Jetpack Compose** para la UI declarativa + **Navigation Compose** para los destinos internos (biblioteca, reproducción completa, configuración, onboarding). Los `ViewModel` exponen `StateFlow<UiState>` y consumen comandos modelados como `sealed interface`. Corre en el hilo principal; nunca ejecuta I/O de disco ni decodificación (contrato §4.3).
  - **Responsabilidad Central:** Materializar los canales C1 (comando) y C2 (estado). Traduce la voluntad del Oyente en comandos de dominio y proyecta el estado observable en las tres capas de interacción del SDD §2.1. Garantiza la latencia sub-500ms de navegación ([RNF-01]) mediante paginación (`PagingData`/`PagingSource`) y *debounce* del filtro textual (contrato §4.1). Es el único contenedor que conoce C1/C2 y desconoce C3–C6.
  - **Mapeo de Persistencia:** Ninguno durable. Solo estado transitorio de UI (scroll, foco, animaciones) en `ViewModel`/`SavedStateHandle`, que no se persiste.
- **Contenedor `C-02`: `Servicio de Reproducción en Primer Plano (Motor de Reproducción)`**
  - **Naturaleza Técnica:** `Foreground Service` de tipo `mediaPlayback` que hospeda **AndroidX Media3** (`ExoPlayer` + `MediaSession`/`MediaSessionService`). Anclado a notificación persistente ([RF-13]). Media3 gestiona el foco (`AudioManager`/`AudioFocusRequest`) y recibe `ACTION_AUDIO_BECOMING_NOISY`. Decodifica vía `MediaCodec`/`AudioTrack` de la capa estándar del SO ([RNF-09]).
  - **Responsabilidad Central:** Materializa el Motor de Reproducción (SDD §2.2) y el Equilibrio de Continuidad. Ejecuta la máquina de estados runtime `PlaybackStatus` (modelo §5.1), gestiona la cola, el foco de audio (C4), la sesión de medios (C3) y la emisión acústica (C6). Garante de la Invariante 6 y de la supervivencia ante MIUI/HyperOS ([RNF-04]); su ciclo de vida es independiente del de la `Activity`.
  - **Mapeo de Persistencia:** Escribe el estado durable de sesión en C-03: `PlaybackState` (singleton), `QueueItem` (doble orden `originalPosition`/`playbackPosition`) y marcadores `PlaybackProgress` de podcasts. Fuente para la restauración en <2s tras OOM ([RNF-05] / modelo §5.1).
- **Contenedor `C-03`: `Almacén Local (Base de Datos)`**
  - **Naturaleza Técnica:** **Room sobre SQLite** — persistencia nativa local, sin servidor. `@Database` único con `@TypeConverter` para los enums (serializados por nombre estable, no ordinal), DAOs con consultas indexadas y `PagingSource`. Migraciones versionadas; siembra del *Big Bang* (centinelas `id=1` de Artist/Album/Genre y singletons `PlaybackState`/`AppSettings`) en `onCreate` (modelo §6.1).
  - **Responsabilidad Central:** Resguardar la memoria durable con huella mínima ([RNF-08]) y garantizar integridad referencial (FKs `CASCADE`/`RESTRICT`, unicidad de posiciones) que materializa la Invariante 2. No contiene URLs remotas, tokens ni datos comportamentales ([RNF-06]/[RNF-07]).
  - **Mapeo de Persistencia:** Resguarda íntegramente el modelo de dominio: `Track`, `Artist`, `Album`, `Genre`, `SourceFolder`, `Playlist`, `PlaylistTrackCrossRef`, `QueueItem`, `PlaybackState`, `PlaybackProgress`, `AppSettings`. Las carátulas no se persisten (huella cero, [F-5]): se leen *on-demand* desde los bytes del archivo.
- **Contenedor `C-04`: `Motor de Biblioteca (Operaciones de Biblioteca en Segundo Plano)`**
  - **Naturaleza Técnica:** Unidad de ejecución en segundo plano, desacoplada del hilo principal ([RNF-03]), con dos modos: **(a)** escaneo/re-escaneo vía **WorkManager** (`CoroutineWorker`, diferible, cancelable, política single-flight — contrato §4.1); **(b)** edición de metadatos y borrado físico como corrutinas puntuales en `Dispatchers.IO` (operaciones inmediatas, no diferibles). Acceso a archivos vía **SAF** (`DocumentFile`, URIs de árbol persistidas); etiquetas mediante librería ID3 local sin red (ADR-004).
  - **Responsabilidad Central:** Materializa el Motor de Biblioteca (SDD §2.2). Ejecuta el ciclo de escaneo (`IDLE→SCANNING→SYNCING→IDLE`, modelo §5.3): descubre archivos, extrae ID3 sin inventar datos (Invariante 4), sincroniza el Catálogo de forma determinista ([RF-02/RF-03]), persiste ediciones de metadatos en disco ([RF-04]) y ejecuta eliminaciones físicas confirmadas ([RF-06]). Reporta progreso determinista (`ScanState`) por C2 si el escaneo supera 1s.
  - **Mapeo de Persistencia:** No posee almacén propio; escribe sobre C-03 (altas/bajas de `Track` y dimensiones, purga de huérfanos) y sobre el Sistema de Archivos (etiquetas ID3, borrado físico) vía C5.

### 2.2. Flujos y Protocolos de Comunicación *(intra-proceso, IPC local y sistema de archivos — sin red)*

> Al ser un sistema air-gapped ([RNF-06]), no existe ningún flujo sobre protocolo de red ni serialización *on-the-wire*. Todo flujo se resuelve en tres planos locales: intra-proceso (objetos inmutables Kotlin), IPC local con el SO (Binder/callbacks) y contra el sistema de archivos (SAF).

- **`C-01` View → ViewModel:** comandos del Oyente como `sealed interface` (C1); el estado desciende como `StateFlow<UiState>` (C2). **Transporte:** intra-proceso, objetos inmutables. **Naturaleza:** flujo reactivo unidireccional; *fire-and-forget* con desenlaces puntuales por flujo *one-shot* (`OperationResult`). [RNF-01]
- **`C-01` → `C-02`:** comandos de transporte (play/pause/next/prev/seek/stop, repeat/shuffle, construir/mutar cola). **Transporte:** `MediaController` ↔ `MediaSession` de Media3 (IPC Binder local), más un flujo `NowPlayingState` de vuelta. **Naturaleza:** asíncrona basada en eventos; el mismo puerto se refleja en segundo plano vía C3 (`MediaButton`). [RF-07/RF-08/RF-13]
- **`C-01` → `C-04`:** comandos de gestión (agregar/quitar carpeta, escanear, editar metadatos, playlists, eliminar archivo) y consultas observables. **Transporte:** invocación intra-proceso de casos de uso. **Naturaleza:** asíncrona en `Dispatchers.IO`; resultados por `OperationResult` + progreso por `ScanState` (C2). [RF-01..RF-06]
- **`C-01` → `C-03` (lectura):** catálogo, playlists y configuración se observan como `Flow`/`PagingSource` de Room. **Transporte:** consultas SQL locales. **Naturaleza:** reactiva; toda mutación re-emite automáticamente a la UI (Bucle de Coherencia del Catálogo, SDD §4.1). [RF-12]/[RNF-01]
- **`C-04` → `C-03` (escritura):** altas/bajas de `Track` y dimensiones, purga de huérfanos, ediciones. **Transporte:** DAOs Room en transacciones atómicas (contigüidad/unicidad, [F-8]). **Naturaleza:** asíncrona en segundo plano. [RF-02/RF-03/RF-04]
- **`C-02` → `C-03`:** lee la cola para reconstruir sesión; persiste `PlaybackState`, `QueueItem` y `PlaybackProgress`. **Transporte:** `SessionRepository` sobre DAOs Room. **Naturaleza:** asíncrona; escritura *snapshot* para restauración <2s ([RNF-05]).
- **`C-04` → `Sistema de Archivos` (C5):** lectura de bytes/ID3, escritura de etiquetas, borrado físico. **Transporte:** SAF (`DocumentFile` sobre URIs de árbol persistidas). **Naturaleza:** asíncrona; autorización delegada al permiso SAF por carpeta ([RF-01/RF-02/RF-04/RF-06], Invariante 2).
- **`C-02` → `SO`/`Hardware` (C3/C4/C6):** publica estado y recibe comandos por `MediaSession` (C3); negocia foco por `AudioManager` y recibe `BECOMING_NOISY` (C4); emite PCM al hardware (C6). **Transporte:** IPC Binder local y APIs de audio del SO. **Naturaleza:** bidireccional, basada en eventos; el sistema consume señales que no origina (contrato §2.4). [RF-10/RF-11/RF-13, RNF-04]

## 3. Topología Lógica (Componentes y Clases)

*Acercamiento microscópico al interior de los contenedores para identificar los bloques de código y las estructuras de datos atómicas*.

> **Regla de dependencia (Arquitectura Limpia).** Las dependencias apuntan hacia adentro: `Presentación → Dominio ← Datos`. El **Dominio** es Kotlin puro (sin Android): define modelos, contratos de comando (`sealed interface`), puertos (interfaces de repositorio) y casos de uso. La **capa de Datos** implementa los puertos e integra los frameworks (Room, SAF, Media3, ID3). La **capa de Presentación** (C-01) depende solo del dominio. Los contenedores C-02 y C-04 son hosts de infraestructura que ejecutan implementaciones de la capa de Datos, siempre a través de puertos. El cableado lo resuelve Hilt.
>
> **Módulos Gradle:** `:core:domain` (puro), `:core:data` (Room + SAF + ID3 + mappers), `:core:ui` (piezas de Compose que comparten varios `:feature`), `:feature:library`, `:feature:player`, `:feature:playlists`, `:feature:settings`, `:service:playback` (C-02), `:service:indexer` (C-04), `:app` (Single-Activity + grafo Hilt).

**Diagrama de Componentes (C4 Nivel 3 — capas y dependencias):**

```mermaid
graph TB
    subgraph PRES["🖼️ PRESENTACIÓN (C-01) — depende solo del Dominio"]
        VM["ViewModels<br/>(StateFlow&lt;UiState&gt;)"]
        UIS["UiState / UiEvent<br/>(one-shot)"]
        NAV["NavHost Single-Activity<br/>+ Pantallas Compose"]
    end

    subgraph DOM["🎯 DOMINIO (:core:domain) — Kotlin puro, sin Android"]
        UC["Casos de Uso<br/>(1:1 con Triggers §2 contrato)"]
        CMD["Contratos: *Command sealed<br/>OperationResult · DomainError"]
        PORTS["Puertos (interfaces):<br/>CatalogRepository · PlaybackController<br/>PlaylistRepository · MetadataEditor<br/>SessionRepository · SettingsRepository · FileSystemGateway"]
        DMODEL["Modelos de dominio<br/>(Track, TrackView, ScanState…)"]
    end

    subgraph DATA["🔌 DATOS (:core:data) — implementa los puertos"]
        REPOS["Implementaciones de Repositorio"]
        ROOMDS["Room DataSource<br/>(DAOs + @Entity + Converters)"]
        SAFDS["SAF DataSource"]
        ID3DS["ID3 Metadata DataSource"]
        MEDIADS["Media3 Player DataSource"]
    end

    subgraph INFRA["⚙️ HOSTS DE INFRAESTRUCTURA"]
        SVC["C-02 PlaybackService<br/>(Foreground · MediaSession)"]
        WRK["C-04 LibraryScanWorker<br/>(WorkManager)"]
        DB[("C-03 Room/SQLite")]
    end

    VM --> UC
    VM --> UIS
    NAV --> VM
    UC --> CMD
    UC --> PORTS
    UC --> DMODEL
    REPOS -.implementa.-> PORTS
    REPOS --> ROOMDS
    REPOS --> SAFDS
    REPOS --> ID3DS
    REPOS --> MEDIADS
    ROOMDS --> DB
    MEDIADS --> SVC
    SAFDS --> WRK
    ID3DS --> WRK

    style DOM fill:#2d6a4f,color:#fff
    style PRES fill:#1d3557,color:#fff
    style DATA fill:#6a4c93,color:#fff
    style INFRA fill:#e07a5f,color:#fff
```

---

### Núcleo Transversal — Capa de Dominio (`:core:domain`)

*Kotlin puro, sin dependencias de Android. Materializa el Ubiquitous Language del glosario y los contratos del `interfaces_contract`.*

- **Módulo / Componente:** `Contratos de Interacción (Comandos, Consultas y Resultados)`
  - **Responsabilidad (SRP):** Definir el vocabulario cerrado y exhaustivo de intenciones del Oyente y los desenlaces del sistema, para que la comunicación View→dominio sea *type-safe* (`when` sin `else`).
  - **Interfaces Expuestas:** Jerarquías `sealed interface` de comandos y el envelope de resultado, consumidos por los `ViewModel` (emisión) y los casos de uso (recepción).
  - **Dependencias Internas:** Ninguna — es la raíz. Referencia solo los enums del modelo de dominio (`ContentType`, `RepeatMode`, etc.).
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `LibraryCommand` / `PlayerCommand` / `PlaylistCommand` / `MetadataCommand` / `SettingsCommand`: `sealed interface` que encapsulan cada intención (`AddSourceFolder`, `PlayContext`, `Enqueue`, `EditTags`, `Create`, `SetTheme`…). Espejo de los `TRG-*` del contrato §2.
    - `OperationResult<T>` (`Success`/`Failure`): contrato de desenlace puntual (contrato §2.0).
    - `DomainError` + `ErrorDetails` + `Severity` + `IoCauseCode`: taxonomía de fallo como valor, nunca `throw` (principio P1, contrato §3). Sin campo `message` (i18n en presentación).
- **Módulo / Componente:** `Modelos de Dominio`
  - **Responsabilidad (SRP):** Representar las entidades del negocio de forma agnóstica a la persistencia (data classes puras), distintas de las `@Entity` de Room (modelo §1).
  - **Interfaces Expuestas:** Tipos inmutables consumidos por casos de uso y proyectados a la UI.
  - **Dependencias Internas:** Enums del dominio (§4 modelo).
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `TrackView`: proyección de presentación del `Track` con dimensiones resueltas (centinelas `id=1` y `title=NULL` mapeados a etiqueta localizada en presentación). Salida de `TRG-NAV-01`.
    - `NowPlayingState`, `ScanState`, `ScanSummary`: modelos de estado observable (contrato §2.4/§2.5), transportados por `Flow`.
    - `PlaybackSource` (`Album`/`Artist`/`Genre`/`PlaylistRef`/`Library`/`AdHoc`): `sealed interface` que define el contexto de construcción de cola (`TRG-PLAY-01`). `Library` es una pestaña de pistas, con su tipo y su orden; `Genre` y `Artist` también llevan el orden. En los tres, la lista y la cola comparten el mismo `ORDER BY` (`TRACK_ORDER`).
- **Módulo / Componente:** `Puertos (Interfaces de Repositorio)`
  - **Responsabilidad (SRP):** Declarar los contratos que la capa de Datos implementa, invirtiendo la dependencia.
  - **Interfaces Expuestas:** Interfaces `suspend`/`Flow` consumidas por los casos de uso.
  - **Dependencias Internas:** Modelos de dominio y contratos.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `CatalogRepository`: consulta observable **paginada** del catálogo (`browse(BrowseQuery): Flow<PagingData<TrackView>>`) y sincronización ([RF-12]/[RF-03]/[RNF-01]/[Restricción 4]).
    - `SourceFolderRepository`: alta/baja de carpetas y disparo de escaneo ([RF-01]).
    - `MetadataEditor`: **único** puerto de edición de ID3 + propagación al catálogo ([RF-04]).
    - `PlaylistRepository`: CRUD y reordenamiento de agrupaciones ([RF-05]).
    - `PlaybackController`: puerto hacia el Motor de Reproducción (comandos de transporte + `observeNowPlaying(): Flow<NowPlayingState>`) ([RF-07/08], [RF-13]).
    - `SessionRepository`: lectura/escritura del estado durable de sesión (`PlaybackState`/`QueueItem`/`PlaybackProgress`) — evita que C-02 toque DAOs directamente ([RF-14]/[RNF-05]).
    - `FileSystemGateway`: abstracción SAF (leer/escribir/borrar bytes, listar árbol) ([RF-06], Invariante 2). `FileSystemGatewayImpl` (C-03) borra el archivo y después purga la pista mediante `TrackWithdrawal`.
    - `TrackWithdrawal`: purga la pista de un archivo eliminado y la saca del motor en un solo turno (`TRG-FILE-01`). Lo implementa C-02.
    - `SettingsRepository`: preferencias y onboarding (contrato §2.6). `observeTheme()` emite un fallo de lectura como valor y sigue observando (US-039).
- **Módulo / Componente:** `Casos de Uso (Interactors)`
  - **Responsabilidad (SRP):** Orquestar una regla de negocio cada uno, aplicando invariantes y guardias. Relación 1:1 con los triggers del contrato §2.
  - **Interfaces Expuestas:** `operator fun invoke(command): OperationResult<T>` (o `Flow` para consultas).
  - **Dependencias Internas:** Consume los Puertos y Modelos; nunca implementaciones concretas.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `ScanLibraryUseCase`: aplica single-flight y determinismo del escaneo, con modos `FULL` e `INCREMENTAL` ([RF-02/03], `TRG-LIB-03`, §5.3).
    - `EditTrackTagsUseCase`: patrón parcial de campos + recálculo de FKs + purga de dimensiones huérfanas (Bucle de Coherencia, SDD §4.1).
    - `ObserveAlbumNumberingUseCase`: observa los números que ya usa el álbum escrito en el formulario, sin la pista que se edita. `AlbumNumbering` decide el libre y los repetidos (US-042).
    - `DeleteFileUseCase`: guardia de Invariante 5 (rechaza `confirmed=false` → `ERR_CONFIRMATION_REQUIRED`).
    - `PlayContextUseCase`, `EnqueueUseCase`, `ToggleShuffleUseCase`, `ReorderQueueUseCase`: construcción/mutación de cola preservando doble orden y reversibilidad ([F-3]/[F-8]/[F-13]).
    - `RestoreSessionUseCase`: rehidratación de sesión <2s sin autoplay; invocado por la presentación cada vez que la aplicación pasa a estar visible, a través de `PlaybackController` ([RNF-05], `TRG-ENV-05`). La política pura `toRestoration` decide la pista y la posición.
    - `BrowseCatalogUseCase`, `ObserveNowPlayingUseCase`: consultas observables ([RNF-01]).

### Núcleo Transversal — Capa de Datos (`:core:data`) · resguarda al `Contenedor C-03`

*Única capa que integra frameworks. Implementa los puertos del dominio y mapea entre `@Entity` (Room) y modelos de dominio.*

- **Módulo / Componente:** `Implementaciones de Repositorio`
  - **Responsabilidad (SRP):** Cumplir cada puerto del dominio, coordinando *data sources* (Room, SAF, ID3, Media3) y capturando las excepciones de infraestructura en el borde para mapearlas a `DomainError` (principio P1).
  - **Interfaces Expuestas:** Implementan `CatalogRepository`, `MetadataEditor`, `PlaylistRepository`, `PlaybackController`, `SessionRepository`, `SourceFolderRepository`, `SettingsRepository`.
  - **Dependencias Internas:** DAOs de Room, `SafDataSource`, `Id3DataSource`, `Media3PlayerDataSource`, mappers.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `CatalogRepositoryImpl`: traduce `BrowseQuery` a consultas Room paginadas (`PagingSource` → `Flow<PagingData<TrackView>>`) y proyecta `TrackView` ([RNF-01]).
    - `ArtworkPreparerImpl`: convierte la imagen elegida en la que se guarda (US-043): derecha, sin datos de la foto y dentro de los límites. Usa `ImageDecoder`, y `BitmapFactory` con `ExifInterface` en Android 8. `ArtworkDraftRepositoryImpl` guarda la del formulario sin guardar.
    - `MetadataEditorImpl`: **único orquestador** de edición ID3. Comprueba en orden que la pista se pueda guardar (`TRG-META-01`), reserva el archivo ante el motor y recupera las ediciones interrumpidas. También escribe los tipos pendientes, solos o con cualquier otra edición de la pista.
    - `TrackTypeRepositoryImpl`: cambia el tipo en el Catálogo y dice si falta escribirlo. `PendingTypeManager` y `PendingTypeStore` recuerdan los pendientes (modelo `[F-14]`).
    - `TagEditTransaction`: cambia el archivo y el Catálogo juntos, o ninguno. `TagEditJournal` guarda en almacenamiento privado el original, la copia editada y un registro de lo que se estaba haciendo (ADR-004).
    - `SessionRepositoryImpl`: persiste y rehidrata el estado de sesión sobre los DAOs (`PlaybackStateDao`/`QueueDao`/`PlaybackProgressDao`).
    - `ErrorMapper`: convierte excepciones SAF/Room/Media3 en `DomainError` tipados (borde de dominio, P1).
    - `EntityMappers`: funciones puras `Entity ↔ DomainModel`.
- **Módulo / Componente:** `Persistencia Room (Contenedor C-03)`
  - **Responsabilidad (SRP):** Materializar físicamente la memoria durable con integridad referencial y huella mínima ([RNF-08]).
  - **Interfaces Expuestas:** DAOs con métodos `suspend`/`Flow`/`PagingSource`; transacciones `@Transaction`.
  - **Dependencias Internas:** Ninguna hacia arriba; hoja de infraestructura.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `SonusDatabase` (`@Database`): agrega todas las `@Entity` del modelo §2 y siembra el *Big Bang* (§6.1) en `onCreate`.
    - `TrackDao`, `PlaylistDao`, `QueueDao`, `PlaybackStateDao`, `PlaybackProgressDao`, `SourceFolderDao`, `DimensionDao` (Artist/Album/Genre), `SettingsDao`: SRP por agregado; consultas indexadas para [RNF-01].
    - `RoomTypeConverters`: serializa enums por nombre estable, nunca ordinal (modelo §1).
    - Las `@Entity` (`Track`, `Artist`, `Album`, `Genre`, `SourceFolder`, `Playlist`, `PlaylistTrackCrossRef`, `QueueItem`, `PlaybackState`, `PlaybackProgress`, `AppSettings`) son las definidas en `domain_and_state_model §2`.
- **Módulo / Componente:** `Data Sources de Infraestructura Local`
  - **Responsabilidad (SRP):** Aislar cada tecnología externa tras una fachada delgada.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `SafDataSource`: envuelve `DocumentFile`/`ContentResolver`; recorrido recursivo, `takePersistableUriPermission`, lectura/escritura/borrado de bytes (C5).
    - `Id3DataSource`: lectura de etiquetas con `MediaMetadataRetriever`, completada en MP3 con el propio lector `readId3Texts`: Android adivina el alfabeto de los textos con tildes aunque la etiqueta lo indique, y no lee el año de ID3v2.4. El tipo lo lee `readSonusType`, propio, en los cuatro formatos: salta el audio sin leerlo ni copiarlo (ADR-004).
    - `TagWriterDataSource`: escritura de etiquetas con librería local sin red (ADR-004). `detectAudioFormat` reconoce por el contenido los formatos que la admiten ([Restricción 3]).
    - `AudioFileDataSource`: copia un archivo a almacenamiento privado y lo sobrescribe conservando su URI, que es la identidad de la pista.
    - `Media3PlayerDataSource`: puente hacia el `PlaybackService` (C-02) vía `MediaController`; expone `NowPlayingState`.

---

### Contenedor: `C-01` (Presentación — Single-Activity)

- **Módulo / Componente:** `ViewModels de Característica`
  - **Responsabilidad (SRP):** Mantener el estado de UI de su pantalla como `StateFlow<UiState>` inmutable, traducir gestos del Oyente en comandos de dominio y delegar en casos de uso. No contiene reglas de negocio ni I/O.
  - **Interfaces Expuestas:** `val uiState: StateFlow<UiState>`, `val events: SharedFlow<UiEvent>` (one-shot), y funciones `onCommand(cmd)` (canal C1).
  - **Dependencias Internas:** Casos de uso del dominio (inyectados por Hilt). Nunca repositorios ni data sources directamente.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `LibraryViewModel`: expone catálogo filtrado y paginado, y la lista de playlists; aplica *debounce* del filtro textual (contrato §4.1) y consume `BrowseCatalogUseCase` y `ListPlaylistsUseCase`. Una playlist abierta es un nivel más, como un álbum, sin `ViewModel` propio (US-034).
    - `CreatePlaylistViewModel`: diálogo que crea una playlist (US-032). Está en `:feature:library`, donde se abre, porque un `:feature` no puede usar otro.
    - `RenamePlaylistViewModel`: diálogo que renombra una playlist (US-033), junto al anterior. Los dos comparten `PlaylistNameDialog`.
    - `DeletePlaylistViewModel`: diálogo que confirma y elimina una playlist (US-037). La confirmación es de la pantalla: la orden no la lleva.
    - `AddToPlaylistViewModel`: diálogo que añade una pista a una playlist (US-034). Para crear una con la pista, `CreatePlaylistViewModel` se abre encima.
    - `RemoveFromPlaylistViewModel`: quita una pista de la playlist abierta (US-035). No tiene diálogo ni estado, solo avisos.
    - `ReorderPlaylistViewModel`: mueve las pistas de la playlist abierta (US-036). Guarda el movimiento en curso (`PlaylistDragState`), que la lista muestra hasta que llega lo guardado, y lo cancela si cambian las pistas.
    - `PlayerViewModel`: observa `NowPlayingState` y despacha comandos de transporte (mini-reproductor + pantalla completa) sobre `ObserveNowPlayingUseCase` + `PlaybackController`. Cada superficie tiene su instancia y ambas observan el mismo estado; `toMiniPlayerUiState` lo proyecta para la barra (US-023).
    - `MetadataEditorViewModel`, `SettingsViewModel`, `OnboardingViewModel`: uno por flujo funcional. `SettingsViewModel` es el de "Configuración", que fija el tema y da acceso a "Carpetas Fuente" (US-039).
    - `UiState` (por pantalla) y `UiEvent`: `data class`/`sealed interface` inmutables; los eventos efímeros (errores, "pista omitida") viajan por `SharedFlow`/`Channel` para no re-emitirse en recomposición (contrato §1.2).
- **Módulo / Componente:** `Navegación y Superficie Compose`
  - **Responsabilidad (SRP):** Alojar los destinos dentro de la única `Activity` y renderizar el estado; emular las transiciones fluidas tipo streaming del SDD §2.1.
  - **Interfaces Expuestas:** `NavHost` con rutas tipadas; funciones `@Composable` que reciben `UiState` y elevan eventos (*state hoisting*).
  - **Dependencias Internas:** `ViewModels` (vía `hiltViewModel()`).
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `MainActivity`: única `Activity` anfitriona; host del `NavHost` y del `ThemePreference` efectivo. No dibuja nada hasta que `SonusAppViewModel` conoce el tema, y ajusta a él los iconos de las barras del sistema (US-039).
    - `SonusNavHost` + `Screen` (rutas): biblioteca, reproducción completa, editor de metadatos, configuración, onboarding. La lista de playlists no tiene ruta propia: es una pestaña de la biblioteca (US-032).
    - `MiniPlayerBar` (persistente): visible siempre que hay sesión, también detenida o con la cola terminada, en la biblioteca, en "Configuración" y en "Carpetas Fuente". No se muestra en la primera configuración, en la reproducción completa ni en "Cola", y se oculta con el teclado abierto. Vive en `:feature:player`; `:app` la coloca con `MiniPlayerScaffold` dentro de cada destino, y el aviso de escaneo la cubre (US-023).
    - Arrastre de listas, en `:core:ui`: `ListDrag` (qué se mueve y a dónde), `ListDragState` (dónde está el dedo), `DragHandle` ("≡") y `moveActions` ("Subir" y "Bajar"). Lo usan la cola (US-022) y las playlists (US-036). El módulo solo depende de Compose, y cada `ViewModel` implementa `DragActions`.
    - `ArtworkImage`, en `:core:ui`: la carátula o la imagen de Sonus (`ic_artwork_default`, US-043), con un recuadro vacío mientras carga ([F-5], ADR-009, US-040). Se ve en las filas de álbumes y de pistas, también en las playlists, en "Cola", en el mini-reproductor y en la reproducción completa. `ArtworkLoader` la lee fuera del hilo principal, tres a la vez como máximo, y `ArtworkCache` guarda las últimas en memoria, con un límite. `:app` crea un único cargador con `LoadArtworkUseCase` (`ArtworkModule`) y lo entrega con `LocalArtworkLoader`, así que `:core:ui` no conoce el dominio.

### Contenedor: `C-02` (Servicio de Reproducción — Foreground Service)

- **Módulo / Componente:** `PlaybackService (Host de Sesión de Medios)`
  - **Responsabilidad (SRP):** Ser el `Foreground Service` de tipo `mediaPlayback` que mantiene vivo el Motor de Reproducción con independencia de la UI ([RNF-04]); publica la `MediaSession` y la notificación persistente ([RF-13]). Rehidrata la sesión cuando la aplicación lo pide ([RNF-05]); su arranque por sí solo no restaura nada.
  - **Interfaces Expuestas:** `MediaSession` hacia el SO (C3) y hacia `MediaController` de C-01; ciclo de vida de servicio.
  - **Dependencias Internas:** `SonusPlayer`, `MediaSessionCallback`, `InterruptionCoordinator`, `SessionPersistenceCoordinator`, `SessionRestoreCoordinator`.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `PlaybackService` (`MediaSessionService`): orquesta el arranque en primer plano y el retiro de la notificación al `STOP`. Registra la `MediaSession` con `addSession`: sin ello, Media3 no muestra la notificación ni activa el primer plano. Se enlaza a sí mismo para que la sesión detenida siga viva mientras la aplicación siga abierta; al quitarla de recientes suelta el enlace y se cierra, salvo que una pista suene o se prepare para sonar. Android no lo recrea por su cuenta (`START_NOT_STICKY`).
    - `PlaybackNotificationManager`: configura la notificación, que construye Media3: icono, canal "Reproducción" y retiro cuando ya no hay sesión, también al iniciar el proceso. `PlaybackNotificationProvider` pone los botones en orden; desde Android 13 lo decide el sistema.
    - `NotificationPolicy`: decide cuándo la notificación puede seguir al motor. No aparece hasta que una pista va a sonar, tampoco si el SO rechaza el foco de audio, y no se retira mientras se comprueban pistas en silencio.
    - `LibraryMetadataPlayer`: capa sobre `PersistingPlayer`, usada solo por la `MediaSession`, que muestra el título y el artista de `NowPlayingState` en lugar de las etiquetas del archivo. La carátula es la que Media3 lee del archivo.
    - `TransportControlsPlayer`: capa sobre `PersistingPlayer`, usada solo por la `MediaSession`, que muestra al sistema el mismo estado que la pantalla y ofrece únicamente las órdenes permitidas que tienen efecto en él. Media3 rechaza las demás, vengan de donde vengan. `TransportControls` contiene la regla, pura; "Siguiente" se resuelve en el dominio (`toSkipControls`), igual que en la pantalla.
    - `PlaybackOrders`: traduce en operaciones del motor las órdenes que llegan de la interfaz como *intents*. El servicio no se exporta, así que solo la aplicación puede enviarlas.
    - `ForegroundPromise`: cumple la promesa de pasar a primer plano que hacen los botones de la notificación cuando nada va a sonar: cola terminada, sin foco de audio o sin sesión. Sin ello, Android cierra la aplicación.
    - `PlayerIntentProvider`: interfaz que implementa `:app` para abrir la pantalla de reproducción completa al tocar la notificación.
- **Módulo / Componente:** `Motor de Reproducción (Núcleo Runtime)`
  - **Responsabilidad (SRP):** Ejecutar la máquina de estados `PlaybackStatus` (§5.1): decodificar, emitir PCM (C6), avanzar la cola y absorber fallos de pista (Invariante 6 / [RF-09]).
  - **Interfaces Expuestas:** Estado observable `Flow<NowPlayingState>` y operaciones de transporte (consumidas por `MediaSessionCallback`).
  - **Dependencias Internas:** `QueueManager` (orden), `SessionRepository` (durabilidad, vía `SessionPersistenceCoordinator`).
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `SonusPlayer`: fachada sobre `ExoPlayer` (Media3). Traduce eventos del reproductor en transiciones de estado e informa de cada fallo. También trata como fallo una pista preparada sin audio que pueda sonar, porque Media3 avanzaría en silencio sin comunicar un error.
    - `QueueManager`: gestiona `QueueItem` con doble orden (`originalPosition`/`playbackPosition`), reversibilidad de shuffle ([F-3]) y mutación en caliente ([F-13]); mantiene contigüidad ([F-8]) en transacción única.
    - Foco de audio ([RF-10], `TRG-ENV-01`): lo gestiona Media3, que lo pide, atenúa el volumen, calla y vuelve a sonar. `InterruptionCoordinator` decide lo demás: guarda la sesión al callar y limita la espera a 2 minutos. La espera no se guarda aparte: se deduce del motor. `Media3SkipEngine` evita que un cambio interno de pista pida el foco durante ella.
    - `RejectedOrderBus`: lleva a la presentación el aviso de una orden de C1 que el SO no dejó sonar (`TRG-OBS-03`).
    - `TrackFailureCoordinator`: lleva la cuenta de las pistas que fallan seguidas ([RF-09]), pide marcarlas y decide el único aviso (`TRG-OBS-04`), que `SkipNoticeBus` lleva a la presentación. No interviene en el salto ni lo retrasa.
    - `TrackAvailabilityRepository` (puerto del dominio, implementado en C-03): marca la pista según la causa. Si el archivo no se pudo leer, comprueba con `SafDataSource` que falta y que su Carpeta Fuente responde. Un error al guardar no llega al motor.
    - `createExoPlayer`: crea el reproductor sin reintentos de lectura y con un origen de datos que no abre los archivos de pistas marcadas, porque Media3 abre la siguiente por adelantado.
    - `PlaybackFileReservation`: implementa el puerto `TrackFileReservation`. Hace esperar al motor antes de abrir un archivo que se está editando (`TRG-META-01`) o eliminando (`TRG-FILE-01`) y, al abrir la app, antes de abrir cualquiera hasta saber qué ediciones quedaron interrumpidas. `QueueFileCoordinator` dice cuál es la pista actual y descarta lo que el motor había leído por adelantado de la editada.
    - Desconexión de la salida ([RF-11], `TRG-ENV-02`): Media3 recibe `ACTION_AUDIO_BECOMING_NOISY` y pausa. `OutputLossCoordinator` decide lo demás: suelta el foco, guarda la sesión si algo sonaba o iba a sonar, y deja en pausa el destino de una orden en curso.
    - `MediaSessionCallback`: atiende los botones "Aleatorio" y "Repetición" de los controles del sistema, que Media3 no tiene (`TRG-ENV-03`). Las demás órdenes de C3 llegan por `PersistingPlayer`.
    - `PersistingPlayer`: envoltura del `Player` sobre la que se construye la `MediaSession`. Es el punto común de C1 y C3 para pausa, siguiente, anterior, búsqueda, modo de repetición y aleatorio.
    - `ClosedSessionPlayer`: capa bajo `PersistingPlayer` que da a detener, y a reproducir con la sesión cerrada, el significado de `TRG-PLAY-06`/`02`. Recibe también el descarte de la notificación.
    - `TrackStopCoordinator`: dueño de detener y retomar la sesión (`TRG-PLAY-06`). `SessionClosure` recuerda si la sesión está detenida, dónde, o si la cola terminó.
    - `TrackSkipCoordinator`: dueño de todo cambio de pista (`TRG-PLAY-03/04`, `TRG-ENV-04`): ráfagas, omisión de pistas no reproducibles, avance automático y fin de cola. Aplica la política pura `resolveSkips` del dominio y opera sobre el puerto interno `SkipEngine` (implementado por `Media3SkipEngine`). Decide si Media3 puede pasar solo a la siguiente: cuando esta es un `PODCAST` con marcador, lo detiene al final de la actual, prepara la siguiente en silencio y la inicia en su marcador. También lo detiene si la siguiente está marcada como no reproducible, y pasa a la primera que no lo esté. En los demás casos no hay pausa entre pistas.
    - `QueueProgress`: estado del recorrido de `TrackSkipCoordinator`: reproducción en curso, última pista reproducible y fallos seguidos, que evitan los bucles vacíos con `RepeatMode.ALL`.
    - `TrackRepeatCoordinator`: dueño del cambio de modo de repetición que pide el Oyente (`TRG-PLAY-07`). Reproducir contenido nuevo también lo desactiva: `SessionRepository.replaceActiveQueue` lo guarda con la cola y el motor toma el modo guardado al cargarla. El modo vive en el motor (Media3), que repite sin pausa entre pistas; las políticas `nextIndexAfterEnd` y `nextIndexAfterFailure` del dominio deciden qué sigue cuando el motor no avanza solo.
    - `TrackShuffleCoordinator`: dueño del aleatorio (`TRG-PLAY-08`). Genera cada orden al azar (`QueueOrder` del dominio), lo entrega a Media3 y lo persiste con el modo. Media3 no baraja: solo recorre el orden recibido, sin pausa entre pistas.
    - `TrackEnqueueCoordinator`: dueño de encolar (`TRG-QUEUE-01`). Aplica la política pura `QueueOrder.inserting` del dominio, corrige las posiciones que se desplazan, inserta en el motor sin mover la reproducción y persiste. Atiende una orden sobre la cola a la vez, también la carga de una nueva: comparte turno con `TrackRemovalCoordinator` y `TrackReorderCoordinator`.
    - `TrackRemovalCoordinator`: dueño de quitar pistas (`TRG-QUEUE-02`). Si se quita la actual, primero lleva la sesión a la que indica la política pura `resolveSuccessor` del dominio y después retira la pista, así el motor nunca elige otra por su cuenta. Sin pistas, cierra la sesión. También retira todos los lugares de una pista cuyo archivo se eliminó (`TRG-FILE-01`).
    - `PlaybackTrackWithdrawal`: implementa el puerto `TrackWithdrawal`. Vive más que el servicio y es dueño del turno sobre la cola: lee la cola guardada, purga la biblioteca y avisa a `TrackRemovalCoordinator`. Una sesión que se restaura mientras tanto espera y ya no carga la pista.
    - `TrackReorderCoordinator`: dueño de mover pistas (`TRG-QUEUE-03`). Comprueba que la cola sea la que se reordenó, aplica la política pura `QueueOrder.moving` del dominio, corrige las posiciones que se desplazan, incluida la de la pista actual, y persiste los dos órdenes sin alterar la reproducción.
    - `QueueRequests`: devuelve a `PlaybackController` el resultado de cada orden que cambia la cola, que viaja al servicio como *intent* y no tiene respuesta propia.
    - `TrackSeekCoordinator`: dueño de toda búsqueda dentro de la pista (`TRG-PLAY-05`). Aplica la política pura `resolveSeek` del dominio, guarda la posición y recuerda la pista que quedó en pausa al final.
    - `NowPlayingPublisher`: proyecta el motor en `NowPlayingState`; mientras suena, `PositionTicker` actualiza la posición cada 500 ms. Entre dos pistas mantiene la anterior hasta que la siguiente se puede reproducir.
    - `LoadedQueue`: relaciona cada posición del motor con su `QueueItem` por identificador. El motor carga la cola en `originalPosition` y la recorre en el orden vigente, así que alternar el aleatorio, o mover una pista con él activo, no cambia ninguna posición. Mover una pista con el aleatorio desactivado sí las cambia (`QueueMove`), como encolar y quitar. Se usa el identificador porque una pista purgada del catálogo corre las posiciones de la cola guardada. Mantiene al día, observando el catálogo, qué pistas están marcadas como no reproducibles.
    - `SessionPersistenceCoordinator`: único punto donde el motor escribe la sesión (`PlaybackState`/`PlaybackProgress`), a través de `SessionRepository`. Escribe en serie ante cada pausa, búsqueda, detención, cambio de pista, fin de cola y cambio de modo de repetición o de aleatorio. La sesión se guarda además cada 10 s mientras suena, y queda como en pausa desde que se pide que suene. El punto de escucha se guarda también al cambiar de cola y ante interrupciones, y se borra al terminar la pista; el orden en serie impide que un guardado anterior lo recupere.
    - `SessionRestoreCoordinator`: carga en el motor la sesión guardada, con los dos órdenes y los modos, sin que suene (`TRG-ENV-05`). La pista en pausa la comprueba `TrackSkipCoordinator`; la detenida, solo al retomarla.
    - `ListeningPointCoordinator`: dueño de los guardados que no nacen de una orden sobre la pista: el de la sesión y el punto de escucha cada 10 s mientras suena, y el del punto de escucha cuando el sistema calla el audio y antes de que otra cola reemplace a la actual.

### Contenedor: `C-04` (Motor de Biblioteca — Operaciones en Segundo Plano)

- **Módulo / Componente:** `Orquestador de Escaneo`
  - **Responsabilidad (SRP):** Gobernar el ciclo `IDLE→SCANNING→SYNCING→IDLE` (§5.3) vía WorkManager ([RNF-03]) con política single-flight (contrato §4.1) y progreso determinista.
  - **Interfaces Expuestas:** `Worker` encolable/cancelable; emite `Flow<ScanState>` (C2) hacia presentación.
  - **Dependencias Internas:** `SafDataSource`, `Id3DataSource`, `CatalogSynchronizer`, DAOs de C-03.
  - **Estructuras Atómicas Clave (Clases/Tipos):**
    - `LibraryScanWorker` (`CoroutineWorker`): punto de entrada del escaneo; corre en `Dispatchers.IO`, reporta progreso vía `setProgress`/`Flow` y respeta cancelación por el Oyente.
    - `CatalogSynchronizer`: núcleo determinista de [RF-03] — diff sistema-de-archivos vs. catálogo (modos `FULL` e `INCREMENTAL` por `fileLastModifiedMs`/`uri`), altas, revisión de las pistas marcadas, aplicación de cada edición ([RF-04]), purga por fidelidad (Invariante 2) y purga de dimensiones huérfanas ([RNF-08]) en transacción. Con `SessionPointerKeeper` (C-03), purgar la pista actual deja la sesión guardada en la que la seguía.
    - `AlbumArtworkWorker`: mantiene vivo el proceso mientras `AlbumArtworkCoordinator`, del dominio, cambia la carátula de un álbum (`TRG-META-02`). No hace el cambio: si Android lo detiene, solo se pierde esa protección.
    - `ScanStateEmitter`: publica `ScanState.Scanning(processed,total)`/`Syncing`/`Finished`/`Aborted` ([RNF-03]); conserva el último catálogo coherente ante `ERR_SCAN_ABORTED`.
- **Módulo / Componente:** `Ejecución de Metadatos y Borrado`
  - **Responsabilidad (SRP):** Ejecutar la edición de metadatos ([RF-04]) y el borrado físico confirmado ([RF-06]) como corrutinas puntuales en `Dispatchers.IO`, delegando la orquestación en los repositorios del dominio (`MetadataEditor`, `FileSystemGateway`). No usa WorkManager. La carátula de un álbum, que puede tardar, sí tiene un trabajo que mantiene el proceso (`AlbumArtworkWorker`).
  - **Interfaces Expuestas:** Ejecución de los casos de uso `EditTrackTagsUseCase` y `DeleteFileUseCase` en segundo plano.
  - **Dependencias Internas:** `MetadataEditorImpl` → `TagEditTransaction`; borrado vía `SafDataSource`; re-sincronización de dimensiones huérfanas tras la operación.

## 4. Trazabilidad Funcional

*Matriz que garantiza la ejecución del código frente a las necesidades del negocio. Enlaza cada requisito con su trigger del `interfaces_contract` (§2) y con el componente responsable de la Sección 3.*

### 4.1. Requerimientos Funcionales → Componentes

| Requisito | Trigger(s) | Órgano(s) responsable(s) | Contenedor |
|---|---|---|---|
| **[RF-01]** Config. Carpetas Fuente | `TRG-LIB-01/02` | `AddSourceFolderUseCase` · `RemoveSourceFolderUseCase` → `SourceFolderRepository` → `SafDataSource` | C-04 / Datos |
| **[RF-02]** Escaneo + extracción ID3 | `TRG-LIB-03` | `LibraryScanWorker` → `SafDataSource` + `Id3DataSource` | C-04 |
| **[RF-03]** Sincronización determinista del Catálogo | `TRG-LIB-03/04` | `CatalogSynchronizer` (diff, altas, revisión de pistas marcadas, purga por fidelidad + huérfanos) | C-04 / C-03 |
| **[RF-04]** Edición directa de metadatos | `TRG-META-01` | `EditTrackTagsUseCase` → `MetadataEditor` → `MetadataEditorImpl` → `TagWriterDataSource`. Solo el tipo: `TypeWriteCoordinator` → `TrackTypeRepository`, y después `MetadataEditor`. Ayuda del número: `ObserveAlbumNumberingUseCase` → `CatalogBrowseRepository` → `CatalogBrowseDao` | Dominio / Datos / C-04 |
| **[RF-04]** Carátula de un álbum | `TRG-META-02` | `ChangeAlbumArtworkUseCase` → `AlbumArtworkCoordinator` → `MetadataEditor`; `ArtworkPreparer` prepara la imagen y `AlbumArtworkWorker` mantiene el proceso | Dominio / Datos / C-04 |
| **[RF-05]** Gestión de Playlists | `TRG-PLST-01…06`, `TRG-NAV-02` | `Create/Rename/Reorder/DeletePlaylistUseCase`, `AddTracksToPlaylistUseCase`, `RemoveTrackFromPlaylistUseCase`, `ListPlaylistsUseCase` → `PlaylistRepository` → `PlaylistDao` | Dominio / C-03 |
| **[RF-06]** Eliminación física con confirmación | `TRG-FILE-01` | `DeleteFileUseCase` (guardia Invariante 5) → `FileSystemGateway`/`AudioFileDataSource` + purga en cascada (Room) + `PlaybackTrackWithdrawal` | Dominio / C-04 / C-03 / C-02 |
| **[RF-07]** Decodificación y emisión continua | `TRG-PLAY-01/02/03/04/05/06` | `SonusPlayer` (ExoPlayer) y `TrackSkipCoordinator`, hospedados en `PlaybackService` | C-02 |
| **[RF-08]** Cola multimodal (seq/shuffle/repeat) | `TRG-PLAY-07/08`, `TRG-QUEUE-01/02/03` | `QueueManager` (doble orden [F-3], contigüidad [F-8]) + `SessionRepository` | C-02 / C-03 |
| **[RF-09]** Tolerancia a fallos de pista | `TRG-ENV-04`, `TRG-OBS-04` | `SonusPlayer` + `TrackSkipCoordinator` (salto automático) + `TrackFailureCoordinator` (marca y aviso) + `TrackAvailabilityRepository` + `SkipNoticeBus` | C-02 / C-03 |
| **[RF-10]** Gestión activa del foco de audio | `TRG-ENV-01` | Media3 (foco, *ducking* y silencio) + `InterruptionCoordinator` (límite de espera y guardado) + `RejectedOrderBus` | C-02 |
| **[RF-11]** Corte de seguridad periférica | `TRG-ENV-02` | Media3 (pausa instantánea) + `OutputLossCoordinator` (foco, guardado y órdenes en curso) | C-02 |
| **[RF-12]** Navegación taxonómica multicapa | `TRG-NAV-01` | `LibraryViewModel` → `BrowseCatalogUseCase` → `CatalogRepositoryImpl` → `TrackDao` (índices) | C-01 / Datos / C-03 |
| **[RF-13]** Control persistente en 2º plano | `TRG-OBS-01`, `TRG-ENV-03` | `PlaybackService` + `MediaSessionCallback` + `TransportControlsPlayer` + `PlaybackNotificationManager` + `LibraryMetadataPlayer` | C-02 |
| **[RF-14]** Persistencia del estado de sesión | `TRG-ENV-05` | `SessionPersistenceCoordinator` + `RestoreSessionUseCase` + `SessionRestoreCoordinator` → `SessionRepository` | C-02 / Dominio / C-03 |
| **Configuración y Onboarding** *(soporta Apalancamiento 5, SDD §4.1; sin RF asociado)* | `TRG-CFG-01/02` | `SetThemeUseCase` · `ObserveThemeUseCase` · `CompleteOnboardingUseCase` → `SettingsRepository` → `SettingsDao`; `SettingsViewModel`/`OnboardingViewModel` | C-01 / C-03 |

### 4.2. Requerimientos No Funcionales → Componentes / Estrategias

| Requisito | Órgano(s) / Estrategia arquitectónica | Contenedor |
|---|---|---|
| **[RNF-01]** Latencia visual < 500 ms | `CatalogRepositoryImpl` con `PagingSource`; índices de navegación (modelo §1); *debounce* en `LibraryViewModel` | C-01 / Datos / C-03 |
| **[RNF-02]** Latencia de reproducción sub-segundo | `SonusPlayer` (estado `PREPARING` visible; sin congelar UI) | C-02 |
| **[RNF-03]** Escaneo asíncrono con progreso | `LibraryScanWorker` (`CoroutineWorker`, `Dispatchers.IO`) + `ScanStateEmitter`; single-flight | C-04 |
| **[RNF-04]** Supervivencia ante el SO | `PlaybackService` como Foreground Service `mediaPlayback` + notificación persistente | C-02 |
| **[RNF-05]** Restauración de estado < 2 s | `RestoreSessionUseCase` + `SessionRestoreCoordinator` → `SessionRepository` (rehidrata sin autoplay) | Dominio / C-02 |
| **[RNF-06]** Aislamiento de red (air-gapped) | Ausencia de `android.permission.INTERNET`; sin data sources remotos; auditable en CI (ADR-010) | Transversal / `:app` |
| **[RNF-07]** Integridad de datos comportamentales | Anti-convención del esquema Room (sin `playCount`/`lastPlayedAt`…, modelo §1); sin componentes de *tracking* | C-03 / Transversal |
| **[RNF-08]** Huella de almacenamiento | Esquema Room normalizado; carátulas no persistidas (`ArtworkImage`/`ArtworkCache`, solo en memoria, [F-5]); purga de huérfanos (`CatalogSynchronizer`) | C-03 / C-01 / C-04 |
| **[RNF-09]** Portabilidad de hardware base | `SonusPlayer` sobre `MediaCodec`/`AudioTrack` estándar de AndroidX Media3; sin librerías propietarias | C-02 |

### 4.3. Invariantes del Dominio → Puntos de Enforcement

| Invariante | Punto(s) de garantía en el código |
|---|---|
| **Inv. 1 — Autarquía absoluta** | Manifiesto sin `INTERNET`; capa de Datos sin data source remoto ([RNF-06]) |
| **Inv. 2 — Fidelidad al sistema de archivos** | `CatalogSynchronizer` (purga `MISSING` + cascada); FKs `CASCADE` de Room; identidad natural = `uri` |
| **Inv. 3 — Soberanía y privacidad** | Sin motores de recomendación/ML; anti-convención de datos comportamentales; sin cuentas |
| **Inv. 4 — No invención de datos** | `Id3DataSource` + `CatalogSynchronizer` asignan centinela `id=1`/`NULL`, nunca infieren |
| **Inv. 5 — Irreversibilidad consciente** | `DeleteFileUseCase` rechaza `confirmed=false` (`ERR_CONFIRMATION_REQUIRED`) |
| **Inv. 6 — Continuidad como prioridad** | `SonusPlayer` (salto automático ante `DecodeError`/`FileMissing`); solo `QUEUE_ENDED` si no queda pista |
| **Inv. 7 — Gratuidad total** | Sin componentes de monetización/paywall/anuncios en ningún módulo |

## 5. Registros de Decisiones Arquitectónicas (ADR)

*El registro formal que justifica las elecciones tecnológicas de este documento.*

| ADR | Decisión |
|---|---|
| ADR-001 | Room sobre SQLite como persistencia local |
| ADR-002 | AndroidX Media3 (ExoPlayer + MediaSession) |
| ADR-003 | Storage Access Framework (SAF) en lugar de MediaStore |
| ADR-004 | Librería de metadatos ID3 local + puente SAF |
| ADR-005 | Jetpack Compose + Single-Activity + Navigation |
| ADR-006 | WorkManager para el escaneo en segundo plano |
| ADR-007 | Foreground Service `mediaPlayback` (defensa en profundidad) |
| ADR-008 | Hilt para inyección de dependencias |
| ADR-009 | Carátulas de huella cero (lectura propia, caché solo en memoria) |
| ADR-010 | Air-gapped verificable (sin permiso `INTERNET`, sin telemetría) |

### ADR-001: Uso de Room sobre SQLite para el almacenamiento local

- **Contexto:** El sistema requiere memoria durable normalizada, con integridad referencial estricta y consultas indexadas sub-500ms sobre decenas de miles de filas ([RNF-01]/[RNF-08]), 100% local (Invariante 1). El modelo de dominio ya está expresado en sintaxis Kotlin/Room.
- **Decisión:** Adoptar **Room** sobre **SQLite** como único motor de persistencia. SQLite es nativo del SO ([RNF-09]); Room aporta verificación de consultas en compilación, `@TypeConverter`, integración con corrutinas/`Flow` y `PagingSource`.
- **Consecuencias:**
  - **(+)** Integridad referencial declarativa (FKs `CASCADE`/`RESTRICT`) que materializa la Invariante 2 a nivel de esquema; observabilidad reactiva (`Flow`).
  - **(+)** Huella mínima y cero dependencias externas; alineado con el modelo de dominio.
  - **(−)** El filtro textual se resuelve con `LIKE` indexado; búsqueda avanzada requeriría FTS4/5 (extensión futura).
  - **(−)** Las migraciones de esquema exigen versionado y tests de migración.

### ADR-002: AndroidX Media3 (ExoPlayer + MediaSession) para reproducción y control en segundo plano

- **Contexto:** El Motor de Reproducción debe decodificar múltiples formatos con APIs estándar ([RNF-09]), mantener reproducción en segundo plano ([RNF-04]), exponer controles en notificación/lockscreen ([RF-13]) y gestionar foco de audio ([RF-10]).
- **Decisión:** Usar **AndroidX Media3**: `ExoPlayer` como reproductor y `MediaSession`/`MediaSessionService` para la integración con el SO.
- **Consecuencias:**
  - **(+)** Integración nativa entre reproductor, sesión y notificación; manejo robusto de foco de audio, `BECOMING_NOISY` y `MediaButton`.
  - **(+)** Decodificación sobre `MediaCodec` estándar, sin códecs propietarios ([RNF-09]).
  - **(−)** Dependencia pesada con evolución de API rápida; obliga a fijar versiones.
  - **(−)** La fuente de verdad de la cola es `QueueManager` (no el estado interno de ExoPlayer), para preservar la reversibilidad de shuffle ([F-3]) y la restauración.

### ADR-003: Storage Access Framework (SAF) en lugar de MediaStore

- **Contexto:** El descubrimiento se limita a Carpetas Fuente elegidas por el Oyente ([RF-01]); se requiere escribir etiquetas y borrar archivos ([RF-04]/[RF-06]); la identidad natural del `Track` es una URI persistida (modelo §1). `MediaStore` indexaría todo el audio del dispositivo (contaminando la biblioteca) y limita escritura/borrado bajo Scoped Storage.
- **Decisión:** Acceder al almacenamiento exclusivamente vía **SAF** (`ACTION_OPEN_DOCUMENT_TREE`, `DocumentFile`, `takePersistableUriPermission`). No declarar `READ_MEDIA_AUDIO` ni `READ_EXTERNAL_STORAGE`.
- **Consecuencias:**
  - **(+)** El Oyente delimita el perímetro exacto de escaneo (soberanía, Apalancamiento 2); permisos persistidos por carpeta.
  - **(+)** Coherente con la identidad natural del `Track` (URI SAF).
  - **(−)** SAF es más verboso y lento que el acceso por ruta; el recorrido recursivo con `DocumentFile` se mitiga en `Dispatchers.IO` con progreso ([RNF-03]).
  - **(−)** La escritura de metadatos sobre content-URIs requiere el puente del ADR-004.
- **Detección de cambios (US-044):** SAF no avisa de lo que cambia en una carpeta. Sonus observa la colección de audio de `MediaStore` solo como **aviso** de que algo cambió, y después lee las carpetas por SAF. No consulta `MediaStore` ni pide permisos, y `MediaStoreChangeSource` es la única clase que lo nombra. Se descartó un observador de SAF por subcarpeta: exige una consulta abierta por cada una y no ve lo que llega por USB.
  - **(−)** Android avisa cuando un archivo aparece, se renombra o se borra, pero no cuando otra aplicación reescribe uno por su ruta sin decirlo, ni cuando termina una copia. Lo primero se recoge al volver a abrir Sonus. Lo segundo se resuelve mirando, cada segundo, solo los archivos sin terminar.

### ADR-004: Librería de metadatos ID3 local con puente SAF

- **Contexto:** [RF-04] exige leer y escribir etiquetas ID3 (ID3v1/v2, Vorbis Comments — [Restricción 3]) sobre el archivo físico. `MediaMetadataRetriever` solo lee. Las librerías maduras operan sobre `java.io.File`, incompatible con content-URIs de SAF (ADR-003). Todo debe ser local, sin red ([RNF-06]).
- **Decisión:** Adoptar una librería JVM de *tagging* local (JAudioTagger o un *fork* para Android), encapsulada tras `TagWriterDataSource`. Puente SAF↔`File`: copiar a almacenamiento privado vía SAF, editar la copia y reescribir los bytes sobre el content-URI original.
- **Librería elegida (US-031):** JAudioTagger 3.0.1, solo para escribir; se sigue leyendo con `MediaMetadataRetriever`. La prueba de concepto escribió MP3, M4A, FLAC y Ogg Vorbis en Android sin alterar el audio, la carátula ni las demás etiquetas. Los textos de MP3 se escriben en UTF-16 (ID3v2.3) o UTF-8 (ID3v2.4), que declaran su alfabeto, y Sonus los lee por sí mismo cuando tienen tildes.
- **Carátula (US-043):** la misma librería la escribe en los cuatro formatos. En Android no admite imágenes en FLAC ni Ogg con sus clases propias, así que Sonus le entrega una (`AndroidArtwork`) con el tamaño ya medido. Se borran todas las que había. Al quitarla, MP3, M4A y FLAC pueden conservar su tamaño: el hueco queda en blanco.
- **Tipo de contenido (US-046):** no hay una etiqueta común a los cuatro formatos que distinga música de podcast, así que se usa una propia, `SONUS_TYPE`: marco `TXXX` en MP3, `----:com.apple.iTunes` en M4A y comentario Vorbis en FLAC y Ogg. La escribe la misma librería. La lee Sonus, porque `MediaMetadataRetriever` no ofrece etiquetas propias y la librería exigiría copiar cada archivo durante el escaneo.
- **Atomicidad:** sobrescribir por SAF no es atómico. Antes de tocar el archivo se guardan el original, la copia editada ya comprobada y un registro, todos sincronizados con el disco. Si falla la escritura o el Catálogo, se repone el original. Si el sistema cierra la app, al abrirla se termina o se deshace la edición. Requiere espacio libre para dos copias.
- **Consecuencias:**
  - **(+)** Cumple la escritura de ID3 manteniéndose 100% local; el resto del sistema solo ve el puerto `MetadataEditor`.
  - **(−)** El ciclo copiar-editar-reescribir sobre SAF puede ser lento para archivos grandes.
  - **(−)** La cobertura de escritura depende de la librería; formatos no soportados degradan a `ERR_TAG_WRITE_FAILED` (contrato §3.2).
  - **(−)** JAudioTagger es LGPL. Es compatible con la distribución gratuita (Invariante 7) si se usa sin modificar, se incluye el aviso de su licencia y se permite reemplazarla. El aviso debe añadirse antes de publicar la app.

### ADR-005: Jetpack Compose + Single-Activity + Navigation Compose

- **Contexto:** El SDD exige una interfaz fluida y estéticamente coherente al nivel de plataformas de streaming (Apalancamiento 4), con modelo reactivo (`StateFlow<UiState>`) y latencia sub-500ms ([RNF-01]), sobre MVVM + Single-Activity.
- **Decisión:** Construir la presentación con **Jetpack Compose** sobre una única `Activity`, con **Navigation Compose** para los destinos internos.
- **Consecuencias:**
  - **(+)** Encaje natural con el flujo unidireccional de estado; menos *boilerplate* que Vistas XML + Fragments; transiciones fluidas.
  - **(+)** Single-Activity simplifica el ciclo de vida y el *back stack*.
  - **(−)** Curva de aprendizaje y disciplina de rendimiento (estabilidad de estado, `remember`, listas con `key`).
  - **(−)** Requiere virtualización (`LazyColumn` + paginación Room) en catálogos grandes ([Restricción 4]).

### ADR-006: WorkManager para el escaneo en segundo plano

- **Contexto:** El escaneo debe correr fuera del hilo principal, ser cancelable, reportar progreso y sobrevivir a la presión de recursos ([RNF-03]); además debe ser single-flight (contrato §4.1).
- **Decisión:** Ejecutar el escaneo como **`CoroutineWorker` de WorkManager** con trabajo único (`ExistingWorkPolicy.KEEP`). La edición de metadatos y el borrado, al ser inmediatos, corren como corrutinas puntuales fuera de WorkManager.
- **Consecuencias:**
  - **(+)** Garantías de ejecución y cancelación; single-flight vía trabajo único con nombre; progreso observable ([RNF-03]).
  - **(+)** Desacopla el escaneo del ciclo de vida de la UI.
  - **(−)** WorkManager añade latencia de planificación; el escaneo manual inmediato usa `setExpedited`.
  - **(−)** Bajo políticas agresivas (MIUI/HyperOS) el trabajo diferido puede posponerse.
- **Revisión (US-044):** el escaneo inicial y el manual siguen aquí, con `KEEP`. La **actualización automática** corre dentro del proceso (`LibraryUpdateCoordinator`), porque la espera de WorkManager puede superar los 10 s y solo trabaja cuando Sonus está en uso. Si Sonus se oculta con una en curso, `LibraryUpdateWorker` la acompaña para que el sistema no congele la aplicación. `TypeWriteWorker` hace lo mismo mientras se escribe el tipo de una pista en su archivo (US-046). `KEEP` no pierde cambios: el coordinador recoge después de cada escaneo lo que cambió mientras tanto.

### ADR-007: Foreground Service `mediaPlayback` como estrategia de supervivencia (defensa en profundidad)

- **Contexto:** La perturbación más crítica es la terminación forzada de procesos por MIUI/HyperOS (Perturbación 3, [RNF-04]); el SO tiene la última palabra ([Restricción 5]).
- **Decisión:** Defensa en profundidad: (1) `Foreground Service` `mediaPlayback` con notificación persistente; (2) persistencia de `QueueItem` en cada cambio y de `PlaybackState` además cada 10 s mientras suena; (3) restauración <2s al volver a abrir, sin autoplay ([RNF-05]). La estrategia de supervivencia se aísla en un componente actualizable (SDD §4.2).
- **Consecuencias:**
  - **(+)** Maximiza la continuidad (Invariante 6) dentro de lo que el SO permite; la restauración evita perder el contexto de sesión.
  - **(+)** Aislar la estrategia permite adaptarla a futuras versiones del SO sin tocar el resto.
  - **(−)** La notificación persistente es obligatoria. Android exime a las notificaciones multimedia de `POST_NOTIFICATIONS` (API 33+), así que puede verse sin ese permiso; el audio no depende de él.
  - **(−)** En pausa, el servicio no se retiene en primer plano: Android puede cerrarlo. La sesión se restaura al volver a abrir la aplicación.
  - **(−)** No hay garantía absoluta de supervivencia; se acepta la tensión con el entorno como propiedad inherente (SDD Emergencia 4).

### ADR-008: Hilt para inyección de dependencias

- **Contexto:** La Arquitectura Limpia exige inversión de dependencias y un cableado consistente entre módulos (`:core`, `:feature`, `:service`), incluyendo `Service` y `Worker`.
- **Decisión:** Usar **Hilt** (sobre Dagger), con soporte de primera clase para `ViewModel`, `WorkManager` (`@HiltWorker`) y `Service`.
- **Consecuencias:**
  - **(+)** Cableado verificado en compilación; *scopes* claros; fuerza la regla de dependencia entre módulos.
  - **(−)** Sobrecoste de anotaciones y tiempo de compilación (KSP); configuración cuidadosa para `Worker` y `Service`.

### ADR-009: Carátulas de huella cero (lectura propia con caché solo en memoria)

- **Contexto:** [RNF-08] y [F-5] exigen no persistir carátulas como archivos; deben leerse *on-demand* desde los bytes embebidos (`hasEmbeddedArtwork = true`), sin URLs remotas (Invariante 1).
- **Decisión:** Leer la carátula con `MediaMetadataRetriever`, de Android (`ArtworkRepositoryImpl`), reducirla al decodificarla y guardarla solo en memoria, hasta un octavo de la que tiene la aplicación. La imagen se identifica por la `uri` **y** la fecha de modificación del archivo (`fileLastModifiedMs`): la `uri` no cambia cuando cambia el archivo.
- **Escritura (US-043, 2026-12-28):** la carátula se guarda en el archivo de audio, no aparte. Al cambiar la fecha del archivo, la caché deja de usar la anterior. Sin carátula se ve la imagen de Sonus, que sustituye a la inicial.
- **Cambio (US-040, 2026-12-24):** la decisión original era usar **Coil**. Se descartó antes de incorporarlo: no lee la carátula incluida en un archivo de audio, así que la lectura habría sido propia igualmente, y su serie 2 arrastra OkHttp, un cliente de red.
- **Consecuencias:**
  - **(+)** Huella en disco cero ([RNF-08]); sin librerías que auditar; sin red.
  - **(−)** La reducción, el límite de memoria y los turnos de lectura son código propio, que hay que mantener.
  - **(−)** Cada arranque en frío re-decodifica las imágenes visibles desde el archivo (coste de CPU/IO aceptable frente al ahorro de almacenamiento).

### ADR-010: Air-gapped verificable — sin permiso `INTERNET` ni telemetría

- **Contexto:** La Invariante 1 y [RNF-06] son inquebrantables: cero red, cero telemetría (P5). Debe ser estructural y auditable.
- **Decisión:** No declarar `android.permission.INTERNET` ni compilar ningún SDK de red/analítica/reporte de errores. Añadir una verificación automatizada en CI que falle el *build* si el manifiesto final (mergeado con dependencias) contiene el permiso de red. La hace la tarea `verifyNoInternetPermission`, parte de `check`, sobre el manifiesto final de cada variante (US-040).
- **Consecuencias:**
  - **(+)** La autarquía pasa de promesa a garantía verificable; cualquier dependencia transitiva que introduzca red rompe el *build*.
  - **(+)** Refuerza la privacidad absoluta (Invariante 3).
  - **(−)** Restringe el catálogo de librerías utilizables; obliga a auditar dependencias transitivas.
