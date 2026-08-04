# Historia de Usuario

**Como** El Oyente (agente humano soberano y único usuario del sistema),
**Quiero** cambiar el criterio de ordenamiento de las pistas mostradas en la vista del catálogo, eligiendo entre orden por título, artista, álbum, fecha de incorporación y número de pista,
**Para** explorar mi biblioteca organizada según el criterio más útil para mi contexto de navegación actual, sin depender exclusivamente de la jerarquía taxonómica.

## Descripción

El Oyente necesita controlar el orden en que las pistas aparecen en la lista de la pantalla de biblioteca. Independientemente de los filtros taxonómicos (US-010) o textuales (US-011) que tenga activos, el ordenamiento determina cómo se presentan las pistas resultantes: por título, artista, álbum, fecha en que se incorporaron al catálogo o número de pista.

El ordenamiento es un parámetro de la consulta al catálogo (`BrowseQuery.sort`) y se aplica a nivel de base de datos para garantizar la respuesta sub-500 ms incluso sobre bibliotecas de decenas de miles de pistas. No es un ordenamiento de la interfaz sino una instrucción de recuperación indexada. No se persiste entre sesiones: es estado transitorio de la navegación actual, coherente con la prohibición de registrar comportamientos del Oyente.

---

## Criterios de Aceptación

### Escenario 1: Criterio por defecto al cargar la pantalla

- **Dado** que el Oyente navega a la pantalla de biblioteca sin haber seleccionado un criterio de ordenamiento previo en la sesión actual
- **Cuando** la pantalla termina de cargarse
- **Entonces** las pistas se muestran ordenadas por Título A→Z (`TITLE_ASC`), que es el criterio por defecto del `BrowseQuery`

### Escenario 2: Cambiar el criterio de ordenamiento

- **Dado** que el Oyente está en la pantalla de biblioteca con pistas visibles
- **Cuando** el Oyente abre el selector de ordenamiento y elige un criterio diferente (por ejemplo, Artista A→Z)
- **Entonces** la lista de pistas se reordena según el nuevo criterio en menos de 500 ms, sin recargar la pantalla ni perder los filtros taxonómicos o textuales activos, y el selector muestra el nuevo criterio como activo

### Escenario 3: Todos los criterios de ordenamiento disponibles

- **Dado** que el Oyente abre el selector de ordenamiento
- **Cuando** el selector se despliega
- **Entonces** se presentan exactamente los 6 criterios disponibles: Título A→Z, Título Z→A, Álbum A→Z, Artista A→Z, Más recientes primero y Número de pista (ascendente)

### Escenario 4: Criterio activo resaltado en el selector

- **Dado** que el Oyente tiene un criterio de ordenamiento activo (por ejemplo, Álbum A→Z)
- **Cuando** el Oyente abre el selector de ordenamiento
- **Entonces** el criterio activo aparece visualmente marcado o resaltado, de modo que el Oyente identifique de inmediato cuál está vigente

### Escenario 5: Combinación con filtros taxonómicos activos

- **Dado** que el Oyente tiene uno o más filtros taxonómicos activos (por ejemplo, un género o un tipo de contenido) aplicados desde US-010
- **Cuando** el Oyente cambia el criterio de ordenamiento
- **Entonces** el ordenamiento se aplica sobre el subconjunto ya filtrado taxonómicamente, sin resetear ni alterar los filtros activos

### Escenario 6: Combinación con filtro textual activo

- **Dado** que el Oyente tiene un filtro textual activo ingresado desde US-011
- **Cuando** el Oyente cambia el criterio de ordenamiento
- **Entonces** el ordenamiento se aplica sobre las pistas que coinciden con el filtro textual, sin limpiar el término de búsqueda ni alterar el debounce en curso

### Escenario 7: Ordenamiento sobre catálogo vacío o sin coincidencias

- **Dado** que el catálogo está vacío o los filtros activos no producen ninguna coincidencia
- **Cuando** el Oyente selecciona cualquier criterio de ordenamiento
- **Entonces** la lista permanece vacía sin mostrar error; el criterio seleccionado queda activo en el selector para cuando haya contenido

### Escenario 8: Pistas con campo ausente en la dimensión de ordenamiento

- **Dado** que existen pistas cuyo campo relevante para el criterio de ordenamiento activo es el centinela de ausencia (artista vacío, álbum vacío, título NULL, número de pista NULL)
- **Cuando** la lista se ordena por ese criterio
- **Entonces** las pistas con valor ausente se ubican de forma consistente y predecible al final de la lista (en criterios ascendentes) o al inicio (en criterios descendentes), sin error y sin inventar datos para ordenar (Invariante 4)

---

## Información Recopilada

### Usuario y Contexto

- **Tipo de usuario:** El Oyente — agente humano soberano, único usuario del sistema en Fase 1. Alta competencia tecnológica, estándares elevados de calidad de UX comparables a plataformas de streaming.
- **Permisos requeridos:** Ninguno adicional. El catálogo ya fue indexado con los permisos SAF existentes. Esta historia es de solo lectura sobre el catálogo.
- **Valor de negocio:** Permitir al Oyente presentar su biblioteca en el orden que mejor se adapta a su intención de navegación en cada momento. Cuando busca un álbum específico ordenar por álbum es más eficaz; cuando quiere explorar artistas ordenar por artista acelera la exploración; cuando quiere revisar incorporaciones recientes ordenar por fecha es el acceso natural.

### Reglas de Negocio

- El ordenamiento es un parámetro del `BrowseQuery` (campo `sort: TrackSort`). Su valor por defecto es `TrackSort.TITLE_ASC` (contrato `TRG-NAV-01`, interfaces_contract §2.5).
- Los 6 criterios disponibles y sus etiquetas en la interfaz son:
  - `TITLE_ASC` → Título A→Z
  - `TITLE_DESC` → Título Z→A
  - `ALBUM_ASC` → Álbum A→Z
  - `ARTIST_ASC` → Artista A→Z
  - `DATE_ADDED_DESC` → Más recientes primero
  - `TRACK_NUMBER_ASC` → Número de pista
- El ordenamiento opera sobre el resultado del `BrowseQuery` ya filtrado; es independiente de los filtros taxonómicos y del filtro textual. Cambiar el criterio no resetea ningún filtro activo.
- El criterio de ordenamiento **no se persiste en base de datos** entre sesiones. Vive exclusivamente en el `ViewModel` como estado transitorio de navegación. Su persistencia constituiría un dato comportamental prohibido (CT-02 — cero datos comportamentales / RNF-07 / Invariante 3).
- El ordenamiento aplica a la lista de pistas resultante del `BrowseQuery`; no aplica a las listas de dimensiones (géneros, artistas, álbumes como entidades propias).
- Pistas con campos ausentes en la dimensión de ordenamiento (centinela `id = 1` con `name = ""`, o `title = NULL`) se ordenan consistentemente al final (criterios ASC) o al inicio (criterios DESC). El sistema no inventa valores para ordenar (Invariante 4 — No Invención de Datos).
- No se registra qué criterio usa el Oyente con qué frecuencia ni en qué contexto (CT-02).
- La respuesta visual al cambio de criterio debe ocurrir en menos de 500 ms (CT-07 / RNF-01). El ordenamiento se ejecuta como cláusula `ORDER BY` indexada en Room/SQLite, nunca en memoria sobre la lista completa cargada.
- El hilo principal no ejecuta consultas a la base de datos; toda operación de ordenamiento corre en `Dispatchers.IO` (CT-08 / RNF-03).

### Interfaz

La funcionalidad de ordenamiento vive en la pantalla de biblioteca (`LibraryScreen`), la misma pantalla donde operan US-010 (filtros taxonómicos) y US-011 (filtro textual). El control de ordenamiento es accesible desde esta pantalla sin navegar a ningún destino adicional. Coexiste con el campo de búsqueda (US-011) y con los controles de filtrado taxonómico (US-010) sin reemplazarlos.

#### Detalle de Interfaz de Usuario

- **Diseño general:** Control de ordenamiento ubicado en la barra de herramientas o encabezado de la pantalla de biblioteca. Puede materializarse como un botón con icono de ordenamiento (por ejemplo, dos flechas o líneas escalonadas) que despliega un menú contextual o un bottom sheet con las 6 opciones.
- **Campos y controles:** Selector con 6 opciones etiquetadas en español. El botón que abre el selector puede mostrar el nombre del criterio activo o solo el icono. La opción activa aparece resaltada (por ejemplo, con una marca de verificación o color diferente).
- **Flujo de navegación visual:** El Oyente está en la pantalla de biblioteca → toca el control de ordenamiento → se despliega el selector con las 6 opciones, la activa resaltada → el Oyente toca una opción → el selector se cierra → la lista de pistas se reordena de forma animada en menos de 500 ms.
- **Mensajes y feedback:** No hay mensajes de error. Si la lista queda vacía tras aplicar el criterio (por combinación con filtros activos sin coincidencias), se muestra el estado vacío estándar del catálogo. El criterio activo siempre está visualmente identificado en el selector.

### Sistemas Externos

Ninguno. Esta historia opera íntegramente sobre el catálogo local Room/SQLite del dispositivo. No hay integración con red, servicios en la nube ni APIs remotas (Invariante 1 / CT-01).

### Preview de Interfaz

**Preview:** [`US-012.preview.md`](./US-012.preview.md) | **Formato:** Mermaid (diagrama de flujo de navegación)

---

## Contexto y Referencias

**Épica:** EPIC-03 — Exploración del Catálogo (Navegación y Descubrimiento)
**Requisito funcional:** [RF-12] Navegación Taxonómica Multicapa — el campo `sort: TrackSort` es parte del `BrowseQuery` definido en `TRG-NAV-01` (interfaces_contract §2.5)
**Requisitos no funcionales:** [RNF-01] Latencia visual <500 ms | [RNF-03] Escaneo asíncrono / hilo principal libre | [RNF-07] Cero datos comportamentales
**Restricciones transversales:** CT-01 (air-gapped) | CT-02 (cero datos comportamentales) | CT-07 (latencia sub-500 ms) | CT-08 (interfaz siempre responsiva)
**Contrato técnico:** `TRG-NAV-01` (`BrowseQuery.sort: TrackSort`) | enum `TrackSort { TITLE_ASC, TITLE_DESC, ALBUM_ASC, ARTIST_ASC, DATE_ADDED_DESC, TRACK_NUMBER_ASC }` | `LibraryViewModel` (estado transitorio) | `CatalogRepositoryImpl` → `TrackDao` (ORDER BY indexado)
**Arquitectura:** `docs/architecture/architecture_blueprint.md`, `docs/architecture/interfaces_contract.md`, `docs/architecture/domain_and_state_model.md`
**Historias relacionadas:** US-010 (Exploración taxonómica — comparte pantalla y `BrowseQuery`) | US-011 (Filtro textual — comparte pantalla y resultado observable)
**Lecciones aprendidas:** El ordenamiento debe ejecutarse como `ORDER BY` en la consulta Room/SQLite (nivel de datos), no como ordenamiento en memoria sobre la lista cargada. Hacerlo en memoria sobre un `PagingSource` viola RNF-01 en catálogos grandes y rompe la paginación. El estado del criterio activo vive en el `ViewModel`; persistirlo en `AppSettings` o en `PlaybackState` constituiría un dato comportamental prohibido por CT-02 y RNF-07.

---

## Definición de Terminado (Inicial)

- [ ] El selector de ordenamiento está visible y accesible en la pantalla de biblioteca sin scroll adicional
- [ ] Los 6 criterios de ordenamiento están disponibles con sus etiquetas en español: Título A→Z, Título Z→A, Álbum A→Z, Artista A→Z, Más recientes primero, Número de pista
- [ ] El criterio por defecto al cargar la pantalla es Título A→Z (`TITLE_ASC`)
- [ ] El criterio activo está visualmente marcado en el selector en todo momento
- [ ] La lista se reordena en menos de 500 ms al cambiar el criterio (RNF-01)
- [ ] El hilo principal no ejecuta consultas a la base de datos; el `ORDER BY` corre en `Dispatchers.IO` (RNF-03)
- [ ] El cambio de criterio no resetea los filtros taxonómicos activos de US-010
- [ ] El cambio de criterio no resetea el filtro textual activo de US-011
- [ ] El criterio de ordenamiento NO se persiste en base de datos entre sesiones (CT-02 / RNF-07)
- [ ] Pistas con campos ausentes en la dimensión de ordenamiento se ubican de forma consistente al final (ASC) o al inicio (DESC), sin error ni datos inventados (Invariante 4)
- [ ] La lista vacía se muestra correctamente cuando no hay coincidencias, sin error
- [ ] No hay llamadas de red ni permisos de internet involucrados (CT-01 / Invariante 1)
