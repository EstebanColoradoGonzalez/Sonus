# Dev Agent Record — Historia #023: Observar el estado de reproducción (mini-reproductor y pantalla completa)

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** una barra inferior en la biblioteca y en "Carpetas fuente" con la inicial, el título, el artista, el progreso, reproducir o pausar y "Siguiente". Aparece siempre que hay sesión y se oculta con el teclado abierto. Tocarla fuera de los botones abre la pantalla de reproducción completa.
- **Cobertura de QA:** 10/18 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-02, QA-14 | Alta | La colocación tiene pruebas instrumentadas sin ejecutar. El recorrido y las dos navegaciones del sistema requieren un dispositivo |
  | QA-03 | Alta | Requiere un dispositivo: tiempos, notificación y auriculares |
  | QA-08 | Alta | Requiere la navegación real con datos |
  | QA-10 | Alta | Requiere el proceso y el servicio reales |
  | QA-11 | Media | Requiere un teclado real |
  | QA-15 | Media | Cubierto por revisión: no se guarda nada nuevo |
  | QA-16 | Media | Los textos anunciados tienen una prueba instrumentada sin ejecutar. TalkBack y la letra máxima requieren un dispositivo |

- **Cobertura parcial:** 
  - QA-01, QA-06, QA-13, QA-17 y QA-18: se prueba qué debe mostrar la barra en cada estado, no la pantalla ni el recorrido.
  - QA-04 y QA-05: se prueba que cada toque llega al motor (`PlayerViewModelTest`), no el audio.
  - QA-07: se prueba desde qué pantallas se puede abrir la completa, no los toques rápidos ni los 500 ms.
  - QA-09: se prueba que sin sesión no hay barra, no el arranque ni la configuración.
  - QA-12: se prueba cuándo está visible el aviso. Que la barra quede fuera de TalkBack tiene una prueba instrumentada sin ejecutar.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 625 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** las seis pruebas instrumentadas de `MiniPlayerScaffoldTest`. Solo se compilaron, porque necesitan un dispositivo. La aplicación no se ha abierto con este cambio.
- **Por probar en un dispositivo, en este orden:** ver la barra al volver de la pantalla completa, sin tapar la última fila, los botones de "Carpetas fuente", los avisos ni la navegación del sistema; abrir la pantalla completa con la lista al final y volver a la misma posición; tocar la barra varias veces muy rápido; abrir y cerrar el teclado, también en Android 8 a 10; cerrar y reabrir la aplicación con audio; quitar la única pista en "Cola" y volver; escanear con TalkBack; letra máxima y pantalla horizontal, donde "Carpetas fuente" tiene poco alto.

## Cambios en comportamiento existente

- Todos los cambios de pantalla duran 250 ms en lugar de 700 ms, aprobado en el plan.
- Tocar una pista de un álbum ya no abre una segunda pantalla completa si hay una abierta.
- La `Activity` usa `adjustResize`.
- La pantalla completa usa los mismos botones, ahora en `TransportButtons.kt`. No cambia de aspecto.

**Límite conocido (RN-06):** si preparar la cola tarda más que la transición y el Oyente ya abrió la pantalla completa con la barra, esta puede abrirse otra vez al volver. Aceptado en el plan.

**Para US-030 (restaurar la sesión):** la barra aparece en cuanto el motor publica un estado con sesión, sin trabajo adicional.

**Para US-040 (carátula):** la inicial está en `TrackInitial`, dentro de `MiniPlayerBar.kt`, y en `ArtworkPlaceholder`, en `FullPlayerScreen.kt`.

**Documentación:** el blueprint y el SDD §2.1 precisan cuándo se ve la barra. Pendiente de validación del Arquitecto.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `app (main)`: `MiniPlayerScaffold.kt`, `SonusRoute.kt` | Colocar la barra y rutas |
| ~ | `app (main)`: `AndroidManifest.xml`, `SonusNavHost.kt` | Conexión, transiciones, apertura única y teclado |
| + | `app (pruebas)`: `MiniPlayerScaffoldTest.kt`, `SonusRouteTest.kt` | Colocación de la barra (instrumentada, sin ejecutar) y rutas principales |
| ~ | `feature/library (main)`: `ScanProgressOverlay.kt`, `ScanProgressUiState.kt` | `isVisible`: si el aviso cubre la pantalla |
| + | `feature/library (pruebas)`: `ScanProgressUiStateTest.kt` | Fases en que el aviso es visible |
| + | `feature/player (main)`: `MiniPlayerActions.kt`, `MiniPlayerBar.kt`, `MiniPlayerUiState.kt`, `TrackInitial.kt`, `TransportButtons.kt` | Barra, su estado y botones compartidos |
| ~ | `feature/player (main)`: `FullPlayerScreen.kt`, `strings.xml` | Botones extraídos y textos |
| + | `feature/player (pruebas)`: `MiniPlayerUiStateTest.kt`, `TrackInitialTest.kt`, `TrackViewBuilder.kt` | Reglas de la barra, inicial y *builder* de `TrackView` |
| ~ | Documentos: `../docs/architecture/architecture_blueprint.md`, `../docs/domain/definition/system_definition_document.md` | Cuándo y dónde se ve la barra |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| `TrackView` construido a mano (§5.3) | `MiniPlayerUiStateTest.kt` | Aplicado: `TrackViewBuilder` |
| Símbolos como literales (§2.1) | `MiniPlayerBar.kt`, `TransportButtons.kt` | Aplicado: `strings.xml` |
| "♪" como literal (§2.1) | `TrackInitial.kt` | No aplicado: ya estaba así en la pantalla completa y mantiene la función pura |
| Prueba de otra unidad (§5.2) | `MiniPlayerUiStateTest.kt` | Aplicado: `TrackInitialTest` |
| Pruebas sin `// Arrange` (§5.1) | `MiniPlayerUiStateTest.kt`, `ScanProgressUiStateTest.kt` | No aplicado: no tienen preparación propia, como otras del proyecto |
| Nombres sin acentos graves (§5.2) | `MiniPlayerScaffoldTest.kt` | No aplicado: `minSdk 26` no admite espacios en pruebas instrumentadas |
| Función de más de 60 líneas (detekt) | `SonusNavHost.kt` | Aplicado |

**Revisar primero:** `MiniPlayerScaffold.kt`, que reparte el espacio inferior y decide cuándo se oculta la barra, y `SonusNavHost.kt`. No tienen pruebas ejecutadas. No hay migraciones ni cambios de contrato.
