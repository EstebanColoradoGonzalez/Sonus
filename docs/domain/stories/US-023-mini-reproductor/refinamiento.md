# Refinamiento Técnico — Historia #023: Observar el estado de reproducción

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** la pantalla de reproducción completa, `feature/player/…/FullPlayerScreen.kt` y `PlayerViewModel.kt` (US-014 a US-020). Para la capa superpuesta sobre la navegación, `MainScanProgressOverlay` en `SonusNavHost.kt` (US-009).

Solo cambian `:feature:player` y `:app`, más una propiedad en `:feature:library`. No cambian el motor, el dominio ni Room, y no se agregan dependencias.

## Decisiones de diseño

1. **La barra va dentro de cada destino que la muestra** (biblioteca y "Carpetas fuente"), no debajo del `NavHost`. Si estuviera fuera, al abrir la pantalla completa la lista crecería durante la transición; con la lista al final, eso cambiaría la posición guardada (Escenario 8).
2. **La biblioteca y "Carpetas fuente" no se modifican.** La barra ocupa el borde inferior y declara consumido el espacio de la navegación del sistema. El `Scaffold` de cada pantalla ya respeta ese consumo, así que listas, botones y avisos quedan por encima (RN-07).
3. **Se reutiliza `PlayerViewModel`,** como prevé el blueprint, con una instancia de la `Activity`. Su estado se observa siempre desde `SonusNavHost`, también con la barra oculta, para que al volver no aparezca un instante la pista o la sesión anterior (Escenario 9, QA-17).
4. **Lo que muestra la barra sale de una función pura,** `NowPlayingState.toMiniPlayerUiState()`, que devuelve `null` sin sesión y usa las mismas reglas que la pantalla completa (RN-02). Así se prueban sin pantalla los botones, los datos ausentes y el progreso.
5. **Los botones de la pantalla completa se extraen a un archivo compartido,** con el tamaño como parámetro. La pantalla completa no cambia de aspecto.
6. **"Siguiente" deshabilitado absorbe el toque.** Compose lo dejaría pasar a la barra y abriría la pantalla completa. El espacio del botón central oculto sí la abre, porque ahí no hay botón.
7. **Una sola pantalla completa (RN-06):** se navega solo si el destino actual es la biblioteca o "Carpetas fuente", y con `launchSingleTop`. La misma guarda sirve para la barra y para tocar una pista.
8. **Teclado:** `adjustResize` en el manifiesto. Sin él, en Android 8 a 10 el sistema puede desplazar la ventana sin informar que el teclado está abierto. Con `enableEdgeToEdge`, no redimensiona el contenido.
9. **Escaneo:** el aviso ya bloquea los toques. La barra quita además su semántica mientras el aviso está visible, según el mismo `ScanProgressViewModel` que lo muestra.

## Comprobado en el código

- **Posición de la lista (Escenario 8):** debería conservarse. `LazyColumn` guarda su posición con el destino, y `LibraryViewModel` mantiene el último contenido, así que la lista vuelve con datos desde el primer instante. Falta verlo en un dispositivo.
- **Volver a abrir la aplicación (Escenario 10):** el estado vive en `NowPlayingBus`, en el proceso. La `Activity` nueva lo recibe al suscribirse.

## Interpretaciones a confirmar

1. **Transiciones más cortas en toda la aplicación.** Hoy cada cambio de pantalla se funde en 700 ms, el valor por defecto, y el Escenario 7 pide abrir la pantalla completa en menos de 500 ms. Se propone 250 ms para todos los cambios, para que sean iguales entre sí.
2. **Barra al cambiar entre la biblioteca y "Carpetas fuente":** se funde con la pantalla, en lugar de quedar fija. Es la consecuencia de la decisión 1.
3. **Título vacío:** se trata como ausente, "Sin título" y "♪", también si el archivo trae un título en blanco. La pantalla completa mostraría ese título en blanco y no se toca.
4. **Límite de la RN-06:** si preparar la cola tarda más que la transición y el Oyente ya abrió la pantalla completa con la barra, el aviso de "abrir" llega al volver y la abre otra vez. Exige una demora poco probable; se acepta y se documenta.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `PlayerViewModel`, `TransportUseCases` | Se reutilizan sin cambios | Mismo estado y mismas órdenes |
| `hasSession`, `toToggleAction`, `toSkipControls`, `toSeekBarUiState` | Se reutilizan sin cambios | Reglas de sesión, botones y progreso |
| `PlayPauseButton`, `SecondaryButton` | Se extraen de `FullPlayerScreen.kt` a `TransportButtons.kt` | Los usan las dos superficies |
| `ScanProgressViewModel` | Se reutiliza | Saber si el aviso está visible |
| `ScanProgressUiState.isVisible` | Se crea | La usan el aviso y la barra |
| `MiniPlayerUiState`, `MiniPlayerBar` | Se crean en `:feature:player` | `MiniPlayerBar` es el nombre del blueprint |
| `MiniPlayerScaffold`, `SonusRoute` en su archivo | Se crean en `:app` | Colocar la barra y decidir cuándo se puede abrir la pantalla completa |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml` | §2.1 | Todas |
| Sufijos por rol; un tipo público por archivo | §2.3, §2.4 | T1, T2, T4 |
| Un `:feature` no usa otro; la navegación se resuelve en `:app` | §4.1 | T2 a T4 |
| Estado inmutable y `when` exhaustivo | §4.2 | T1 |
| 3A y nombres `resultado when escenario` | §5 | T6 a T8 |

## Tareas

**Reproductor (`:feature:player`)**

- [x] T1: estado de la barra — `MiniPlayerUiState.kt`
- [x] T2: barra, botones compartidos y textos — `MiniPlayerBar.kt`, `MiniPlayerActions.kt`, `TransportButtons.kt`, `TrackInitial.kt`, `FullPlayerScreen.kt`, `strings.xml`

**Biblioteca (`:feature:library`)**

- [x] T3: saber si el aviso de escaneo está visible — `ScanProgressUiState.kt`, `ScanProgressOverlay.kt`

**Aplicación (`:app`)**

- [x] T4: colocar la barra, ocultarla con el teclado, desactivarla durante el escaneo, abrir una sola pantalla completa y acortar las transiciones — `MiniPlayerScaffold.kt`, `SonusRoute.kt`, `SonusNavHost.kt`
- [x] T5: `adjustResize` — `AndroidManifest.xml`

**Pruebas**

- [x] T6: estado de la barra por cada estado de la reproducción, datos ausentes, progreso y sesión que se cierra — `MiniPlayerUiStateTest`, `TrackInitialTest`, `TrackViewBuilder` (cubre: QA-01, QA-05, QA-06, QA-09, QA-13, QA-17, QA-18)
- [x] T7: destinos desde los que se abre la pantalla completa y visibilidad del aviso — `SonusRouteTest`, `ScanProgressUiStateTest` (cubre: QA-07, QA-12)
- [x] T8: barra y su colocación, instrumentada: se compila, no se ejecuta sin dispositivo — `MiniPlayerScaffoldTest` en `:app` (cubre: QA-02 con la lista cargando, QA-04, QA-06, QA-07, QA-09, QA-12, QA-14, QA-16)

Las órdenes de los botones ya están probadas en `PlayerViewModelTest` (QA-04, QA-05).

**Documentos**

- [x] T9: cuándo y dónde se ve la barra — `architecture_blueprint.md` (`MiniPlayerBar`), `system_definition_document.md` §2.1, `README.md`. La diferencia con US-010 queda en `historia.md`: no se edita otra historia

## Lo que no se puede automatizar

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02: audio sin cortes y recorrido completo | Alta | Requiere un dispositivo. Se prueban los datos y que la barra no depende del contenido |
| QA-03: cambios en menos de 500 ms, notificación y auriculares | Alta | Requiere un dispositivo. El motor ya publica cada cambio y la posición cada 0,5 s |
| QA-07: menos de 500 ms y toques rápidos | Alta | Se prueba la guarda, no el gesto ni el tiempo |
| QA-08: volver a donde estaba | Alta | Requiere la navegación real con datos |
| QA-10: volver a abrir la aplicación | Alta | Requiere el proceso y el servicio reales |
| QA-14: las dos navegaciones del sistema | Alta | Se prueba que la barra no se superpone al contenido, no cada pantalla |
| QA-11: teclado | Media | Requiere un teclado real, y conviene probarlo también en Android 8 a 10 |
| QA-15: sin datos de comportamiento | Media | Se cubre por revisión: no se guarda nada nuevo |
| QA-16: TalkBack y letra máxima | Media | Se prueban los textos anunciados, no el recorrido |
