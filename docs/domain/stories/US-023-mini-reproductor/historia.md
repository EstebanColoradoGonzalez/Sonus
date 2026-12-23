# Historia de Usuario

**Como** El Oyente,
**Quiero** ver y controlar lo que suena mientras navego por mi biblioteca,
**Para** no perder de vista la reproducción ni tener que empezar otra cola para volver a ella.

## Descripción

Cuando hay una sesión, la biblioteca y "Carpetas fuente" muestran en la parte inferior una barra con la pista actual, su progreso y dos botones: reproducir o pausar, y "Siguiente". Tocar el resto de la barra abre la pantalla de reproducción completa. Al volver, el Oyente encuentra la pantalla como la dejó.

"Sesión" significa lo mismo que en US-020: una cola cargada en el reproductor. Puede estar preparando una pista, sonando, en pausa, en error transitorio, detenida o con la cola terminada.

---

## Criterios de Aceptación

### Escenario 1: Ver qué suena desde la biblioteca

- **Dado** que una pista está sonando
- **Cuando** el Oyente vuelve de la pantalla de reproducción completa a la biblioteca
- **Entonces** ve en la parte inferior la barra con la inicial, el título y el artista de la pista, su progreso, "Pausar" y "Siguiente"

### Escenario 2: La barra permanece al navegar

- **Dado** que la barra está visible
- **Cuando** el Oyente cambia de pestaña, entra en un género, artista o álbum, busca, ordena o abre "Carpetas fuente"
- **Entonces** la barra sigue visible, también si la lista está cargando o vacía y salvo con el teclado abierto (Escenario 11), y la reproducción no cambia

### Escenario 3: La barra se mantiene al día

- **Dado** que la barra está visible
- **Cuando** cambia la pista o el estado de la reproducción, por cualquier causa
- **Entonces** la barra lo refleja en menos de 500 ms, y mientras la pista suena el progreso avanza al menos una vez por segundo

### Escenario 4: Pausar y reproducir

- **Dado** que la barra está visible
- **Cuando** el Oyente toca "Pausar" o "Reproducir"
- **Entonces** ocurre lo mismo que con ese botón en la pantalla completa (US-014, US-017), y el Oyente sigue donde estaba

### Escenario 5: Pasar a la siguiente pista

- **Dado** que la barra está visible y "Siguiente" está habilitado
- **Cuando** el Oyente lo toca una o varias veces
- **Entonces** ocurre lo mismo que con ese botón en la pantalla completa (US-015, US-018, US-020), y el Oyente sigue donde estaba

### Escenario 6: Botones según el estado

- **Dado** que hay una sesión
- **Cuando** el Oyente ve la barra
- **Entonces** los botones son los mismos que ofrecería la pantalla completa:

| Estado | Botón central | "Siguiente" |
|---|---|---|
| Sonando o preparando una pista | Pausar | Habilitado |
| En pausa o detenida | Reproducir | Habilitado |
| En error transitorio | Oculto | Habilitado |
| Cola terminada | Oculto | Habilitado con "Toda la cola", o si después de terminar se encoló o se movió una pista y hay una reproducible después de la actual (US-020, US-022); si no, deshabilitado |

### Escenario 7: Abrir la pantalla completa

- **Dado** que la barra está visible, en cualquier estado de la sesión
- **Cuando** el Oyente toca la barra fuera de los botones
- **Entonces** se abre en menos de 500 ms la pantalla de reproducción completa, con la misma pista, posición y estado, sin interrumpir ni reiniciar nada

### Escenario 8: Volver a donde estaba

- **Dado** que el Oyente abrió la pantalla completa desde la barra
- **Cuando** vuelve atrás, con el botón de la pantalla o el del sistema
- **Entonces** regresa a la pantalla de origen como la dejó, también si desde la pantalla completa abrió "Cola" y volvió de ella: en la biblioteca, la misma pestaña, nivel, búsqueda, orden y posición de la lista

### Escenario 9: Sin sesión

- **Dado** que no hay sesión, aunque quede guardada una cola de una vez anterior
- **Cuando** el Oyente está en cualquier pantalla
- **Entonces** la barra no aparece ni deja un espacio vacío. Si la sesión se cierra con la barra visible, la barra desaparece; si se cierra al quitar la única pista en "Cola" (US-021), ya no está al volver a la biblioteca

### Escenario 10: Volver a abrir la aplicación con una sesión

- **Dado** que la sesión sigue en el reproductor y la aplicación está en segundo plano, o se cerró su pantalla
- **Cuando** el Oyente la abre y llega a la biblioteca
- **Entonces** la barra aparece en menos de 500 ms desde que se muestra la biblioteca, con la pista, la posición y el estado reales

### Escenario 11: Buscar con el teclado abierto

- **Dado** que la barra está visible
- **Cuando** el Oyente abre el teclado para buscar
- **Entonces** la barra se oculta mientras el teclado está abierto y reaparece al cerrarlo, también si la búsqueda sigue activa

### Escenario 12: Escaneo en curso

- **Dado** que hay una sesión
- **Cuando** se muestra el aviso de progreso de un escaneo (US-009)
- **Entonces** el aviso cubre la barra y esta no responde, tampoco con el lector de pantalla; el audio sigue y, al cerrarse el aviso, la barra muestra el estado vigente

---

## Reglas de Negocio

- **RN-01 [Cuándo se ve]:** La barra aparece siempre que hay sesión, en la biblioteca y en "Carpetas fuente". No aparece en la primera configuración, en la pantalla de reproducción completa ni en "Cola". Solo se oculta con el teclado abierto. El aviso de escaneo, los menús y los diálogos se muestran por encima. La condición de sesión es la misma que usa la pantalla completa.
- **RN-02 [Un solo estado]:** La barra y la pantalla completa muestran el mismo estado de la reproducción. La barra no tiene reglas propias: cada botón hace lo mismo que su equivalente. Vale también al volver de "Cola" después de quitar o mover pistas: si la actual es otra, la barra la muestra con su estado.
- **RN-03 [Progreso informativo]:** La línea de progreso no se puede tocar ni arrastrar. Si no se conoce la duración, no se muestra. Detenida, señala la posición guardada; con la cola terminada o en error transitorio, el inicio.
- **RN-04 [Pista durante los saltos]:** Con toques pendientes de "Siguiente" o "Anterior", la barra muestra la misma pista que la pantalla completa (US-015).
- **RN-05 [Datos ausentes]:** Si faltan el título o el artista, se muestran "Sin título" y "Sin artista". No se guardan (CT-03). Sin título, la inicial es "♪"; si solo falta el artista, sigue siendo la del título.
- **RN-06 [Una sola pantalla completa]:** Aunque el Oyente toque la barra varias veces seguidas, o una pista de un álbum y enseguida la barra, se abre una sola pantalla completa, y volver atrás una vez basta para salir de ella.
- **RN-07 [No tapa nada]:** La última fila de cada lista y los botones de "Carpetas fuente" se pueden ver y tocar completos. Los avisos breves aparecen por encima de la barra.
- **RN-08 [Sin datos de comportamiento]:** Usar la barra no registra ningún dato ([RNF-07] / Invariante 3).
- **RN-09 [Pista actual eliminada de la biblioteca]:** Si la pista actual se eliminó de la biblioteca, la barra sigue visible mientras haya sesión (US-021, RN-11), con los mismos datos y botones que la pantalla completa.

---

## Interfaz

- **Barra:** ocupa todo el ancho, en la parte inferior, sobre la zona de navegación del sistema. De izquierda a derecha: inicial de la pista, título con el artista debajo, botón central y "Siguiente". La línea de progreso va en el borde superior.
- **Textos largos:** título y artista ocupan una línea cada uno y se cortan con "…".
- **Botón central oculto:** su espacio se conserva, para que "Siguiente" no se mueva.
- **Lector de pantalla:** la barra se anuncia como "Abrir reproductor" seguido del título y el artista. Los botones, como "Pausar", "Reproducir" y "Pista siguiente", igual que en la pantalla completa. El avance del progreso no se anuncia.
- **Pantalla de reproducción completa:** no cambia.

| Estado | Qué se ve |
|---|---|
| Sin sesión | Nada |
| Carga | No hay indicador propio. Mientras se prepara una pista se ven sus datos y "Pausar" |
| Error | No hay mensajes propios: las pistas que fallan se omiten (US-015, US-018) |

**Boceto:** [023.preview.txt](./023.preview.txt)

---

## Alcance y Continuidad

**Extiende:** la biblioteca (US-010), "Carpetas fuente" (US-005, US-006) y los controles de la pantalla completa (US-014, US-015, US-020, US-022).

**Fuera de alcance:**

- Carátula real de la pista (US-040, nueva). La barra usa la inicial del título, como la pantalla completa
- "Anterior", "Detener", aleatorio y repetición en la barra
- Buscar una posición desde la barra
- Gestos de deslizar para abrir, cerrar o cambiar de pista
- Abrir, ver o modificar la cola desde la barra. Se hace en la pantalla "Cola", a la que se llega por la pantalla completa (US-021, US-022)
- Notificación y pantalla de bloqueo (US-025, US-026)
- Restaurar la sesión después de que el sistema cierre la aplicación (US-030)

**Historias relacionadas:**

- **US-009, US-010, US-014, US-015, US-017, US-018, US-020, US-021 y US-022:** prerrequisitos, ya implementados
- **US-020, US-021 y US-022:** esta historia resuelve su limitación conocida: desde la biblioteca, el Oyente podrá volver a la pantalla completa y a "Cola" sin reemplazar la cola, también después de encolar
- **US-030:** al restaurar la sesión, la barra aparecerá al abrir la aplicación
- **US-040:** sustituirá la inicial por la carátula

**Referencias:** EPIC-04, Release 1.0 | [RF-07], [RF-12] | [RNF-01], [RNF-07] | CT-01, CT-02, CT-03, CT-07, CT-08, CT-10 | SDD §2.1 (mini-reproductor persistente) | `TRG-OBS-01`, `TRG-PLAY-02`, `TRG-PLAY-03`

---

## Qué existe hoy en el código

Revisión del 2026-12-23, con US-021 y US-022 ya implementadas y sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Estado en tiempo real (`NowPlayingState`), con la posición cada 0,5 s | Existe (US-013, US-016) | Reutilizar |
| Órdenes de reproducir, pausar y siguiente | Existen (US-014, US-015) | Reutilizar |
| Reglas de los botones (`toToggleAction`, `toSkipControls`), del progreso (`toSeekBarUiState`) y de sesión (`hasSession`) | Existen en `:core:domain` y `:feature:player` | Reutilizar |
| "Siguiente" con la cola terminada, después de encolar o mover (`canContinueQueue`) | Existe (US-020, US-022) | Reutilizar |
| Cierre de la sesión al quedarse sin pistas, que vuelve a `IDLE` con la aplicación abierta | Existe (US-021) | Ocultar la barra |
| Pantalla "Cola" (`QueueScreen`) | Existe (US-021, US-022), solo se abre desde la pantalla completa | Sin cambios |
| Pantalla de reproducción completa | Existe | Sin cambios |
| Abrir la pantalla completa | Solo al reproducir un álbum | Añadir la apertura desde la barra |
| Barra persistente | No existe | Construir |

**Avisos para el desarrollo:**

- Un `:feature` no puede usar otro: la barra pertenece a `:feature:player` y la coloca `:app`, que tiene la navegación.
- La biblioteca y "Carpetas fuente" reservan su propio espacio para los avisos y el borde inferior. Hay que ajustarlo para cumplir la RN-07.
- El motor no publica hoy el estado `ERROR`: al fallar una pista pasa a preparar otra. Ese caso solo se puede comprobar con una prueba automatizada.
- Al eliminarse de la biblioteca la pista actual, el motor no publica un estado nuevo, salvo con la cola terminada si después se encoló o se movió una pista: sus datos se siguen viendo hasta el siguiente cambio de la reproducción y después pasan a "Sin título" y "Sin artista". La pantalla completa ya se comporta así (RN-09).
- El aviso de escaneo (`ScanProgressOverlay`) solo intercepta los toques. Para el lector de pantalla hay que desactivar además la barra (Escenario 12).
- La biblioteca abre hoy la pantalla completa sin evitar duplicados (RN-06).
- Falta comprobar si hoy la biblioteca conserva la posición de la lista al volver de la pantalla completa (Escenario 8).

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-23. No cambian las órdenes ni el estado del contrato.

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `architecture_blueprint.md`, componentes de C-01 | Nombra `MiniPlayerBar`, sin decir cuándo ni dónde se ve | Precisarlo (RN-01) |
| SDD §2.1 | El mini-reproductor está "siempre visible" durante la navegación | No se ve sin sesión ni con el teclado abierto (RN-01, Escenarios 9 y 11) |
| US-010, Interfaz | La barra se ve "cuando hay reproducción activa" | Se ve siempre que hay sesión, también detenida o terminada (RN-01) |
