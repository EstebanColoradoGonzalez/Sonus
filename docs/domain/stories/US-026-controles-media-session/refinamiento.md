# Refinamiento Técnico — Historia #026: Comandos de transporte desde notificación y pantalla de bloqueo

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-025, `service/playback/…/LibraryMetadataPlayer.kt` y `PlaybackService.kt`: cómo se corrige lo que oye la `MediaSession` y cuándo se actualiza la notificación. US-015 y US-020, `feature/player/…/SkipControls.kt`: la regla de "Siguiente".

No cambia el esquema de Room, no hay pantallas nuevas ni se agregan dependencias.

## Hallazgos previos

Salen de leer el código de Media3 1.4.1 y de Sonus; no se ha ejecutado nada todavía.

- **El doble toque ya no afecta a la notificación.** Media3 1.4.1 solo lo aplica a las órdenes de fuera de la aplicación, así que el botón de la notificación en Android 12 y anteriores no salta de pista (RN-04). Queda por comprobar.
- **Media3 consulta dos veces cada orden:** lo que se concedió al conectar y lo que el reproductor ofrece en ese momento. Basta con que el reproductor de la sesión no ofrezca una orden para que nadie de fuera pueda darla.
- **Los iconos de Media3 no sirven.** "Desactivado" es el mismo dibujo, más transparente, y la historia pide distinguirlos por la forma.

## Decisiones de diseño

1. **Una capa nueva, `TransportControlsPlayer`, decide qué ve y qué puede ordenar el sistema.** Sustituye a `SkipCommandsPlayer` y solo la usa la `MediaSession`. Ofrece las órdenes de la RN-05 que tengan efecto en cada estado (RN-03) y ninguna más. Cubre a la vez los botones, los auriculares y las otras aplicaciones, y evita que Media3 mueva la cola terminada antes de reproducir (Escenario 10).
2. **El estado que ve el sistema sale del mismo cálculo que la pantalla** (`NowPlayingPublisher.status`), no del motor. Mientras se prepara una pista se anuncia "reproduciendo" con el tiempo parado: si se anunciara "cargando", Android 13+ cambiaría "Pausar" por un indicador de espera. Se lee al momento, no del último estado publicado, para que dos toques rápidos se compensen (RN-04).
3. **La regla de "Siguiente" pasa a `:core:domain`.** Así la pantalla y el servicio usan la misma función, en lugar de copiarla. La pantalla no cambia.
4. **"Aleatorio" y "Repetición" son órdenes propias de la sesión,** que atiende `MediaSessionCallback` con las funciones de `SonusPlayer` que ya usa la pantalla. Alternan sobre el modo vigente, así que ningún toque se pierde.
5. **El orden es Aleatorio, Anterior, Reproducir o pausar, Siguiente y Repetición.** En Android 12 y anteriores lo pone un proveedor propio sobre el de Media3. En Android 13+ lo decide Android, y se le pide que reserve el hueco de "Siguiente" cuando no se ofrece, para que no lo ocupe otro botón.
6. **`PlaybackService` deja de ser público (`exported="false"`).** Cierra por completo las órdenes directas de otras aplicaciones, sin contraseñas ni comprobaciones en cada orden. La notificación, la pantalla de bloqueo, los auriculares, los relojes y los coches usan la sesión de medios de Android, que no depende de ello.
7. **Botón de modo sin sesión:** se retira la notificación y se cierra el servicio, sin pasar por primer plano, porque Android no lo exige para esos botones.
8. **La notificación se actualiza también cuando solo cambian las órdenes disponibles,** por ejemplo al encolar con la cola terminada. Media3 no lo hace por su cuenta.

## Interpretaciones a confirmar

1. **Servicio no público:** una aplicación que busque reproductores por su servicio, en vez de por la sesión activa, dejará de encontrar Sonus. Las que controlan lo que está sonando siguen funcionando.
2. **Dos toques rápidos en Android 13+:** Android envía "Reproducir" o "Pausar" según el botón que dibuja en ese instante. Si el segundo toque llega antes de que lo redibuje, repite la misma orden y no compensa la primera. Sonus no puede distinguirlo de una orden repetida, que según la RN-05 no cambia nada. Nunca cambia de pista. Quedaría como limitación conocida.
3. **"Pausar" mientras se prepara una pista:** como en la pantalla, un segundo toque no la reanuda; sigue la pausa hasta que la pista esté lista.
4. **Audio silenciado por el sistema un momento** (por ejemplo, un aviso): se ofrece "Pausar", como en la pantalla. Hoy la notificación ofrece "Reproducir".

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `PersistingPlayer`, `ClosedSessionPlayer` y coordinadores | Se reutilizan sin cambios | Reglas de US-014 a US-019 |
| `SonusPlayer.toggleShuffle`, `cycleRepeatMode` | Se reutilizan | Alternar sobre el modo vigente |
| `toToggleAction` | Se reutiliza | Qué estados ofrecen reproducir o pausar |
| `SkipControls`, `toSkipControls` | Se mueven a `:core:domain` | Los usan la pantalla y el servicio |
| `NowPlayingPublisher` | Se amplía | Calcula los controles del momento |
| `PlaybackNotificationManager` | Se amplía | Orden de los botones |
| `SkipCommandsPlayer` | Se elimina | Lo sustituye `TransportControlsPlayer` |
| `TransportControls`, `TransportControlsPlayer` | Se crean | Regla pura de la RN-03 y su aplicación en Media3 |
| `ModeButtons`, `MediaSessionCallback` | Se crean | Botones de modo y órdenes propias |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; iconos en `snake_case`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijo `Callback` | §2.3 | T4 |
| `:core:domain` sin Android; `:service:playback` no usa `:feature:*` | §4.1 | T1, T2 |
| `when` exhaustivo, sin `else`, sobre estados y modos | §4.2 | T1, T2, T4 |
| 3A, *fakes* sin reglas y tiempo virtual | §5 | T8 a T10 |

## Tareas

**Dominio y pantalla**

- [x] T1: mover la regla de "Siguiente" al dominio — `core/domain/…/model/SkipControls.kt`, y sus usos en `FullPlayerScreen.kt` y `MiniPlayerUiState.kt`

**Motor (`:service:playback`)**

- [x] T2: controles de cada estado — `TransportControls.kt`, `NowPlayingPublisher.kt`
- [x] T3: aplicarlos a la sesión y limitar las órdenes — `TransportControlsPlayer.kt`, `PlaybackService.kt`; eliminar `SkipCommandsPlayer.kt`
- [x] T4: botones de modo: iconos, textos y órdenes — `ModeButtons.kt`, `MediaSessionCallback.kt`, `res/drawable/ic_shuffle_*.xml`, `res/drawable/ic_repeat_*.xml`, `res/values/strings.xml`
- [x] T5: orden de los botones y actualización de la notificación — `PlaybackNotificationManager.kt`, `PlaybackService.kt`
- [x] T6: botón de modo sin sesión — `PlaybackService.kt`, `ForegroundPromise.kt`
- [x] T7: servicio no público — `service/playback/…/AndroidManifest.xml`

**Pruebas**

- [x] T8: dominio — `SkipControlsTest`, movida (cubre: QA-09, QA-10)
- [x] T9: motor — `TransportControlsTest`, `NowPlayingPublisherTest`, `ModeButtonsTest`, y los toques rápidos y las órdenes sin efecto en las pruebas de los coordinadores que falten (cubre: QA-01, QA-04, QA-05, QA-06, QA-07, QA-08, QA-09, QA-10, QA-13, QA-17, QA-21)
- [x] T10: servicio no público — `AutarkyManifestTest` (cubre: QA-20)
- [x] T11: recorrido en el emulador con Android 15, con archivos de prueba, `adb` y una aplicación de control desechable, fuera del repositorio — QA-01 a QA-22, salvo lo que se indica abajo, y anotar el resultado de cada uno

**Documentos**

- [x] T12: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `architecture_blueprint.md`, `system_definition_document.md`, `requirements_specification.md`, `README.md`

## Lo que no se puede automatizar

Todo se intenta en el emulador (T11). Lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-02, QA-03 | Alta | Las reglas ya tienen pruebas (US-015, US-024); falta el recorrido desde la notificación |
| QA-11: auriculares | Alta | Los toques se simulan con `adb`. Unos auriculares Bluetooth reales requieren un dispositivo |
| QA-12 | Media | Se simula con `adb` |
| QA-14, QA-15: control externo | Alta | Dependen de la sesión de medios de Android |
| QA-16: botones visibles | Alta | Los dibuja Android. Solo hay emulador con Android 15: la notificación de Android 12 y anteriores queda sin ver |
| QA-18 | Media | Depende del bloqueo y de los ajustes de Android |
| QA-19 | Media | Se cubre por revisión: no hay tablas, columnas ni registros nuevos |
| QA-22 | Media | Requiere Android 12 o anterior; se simula con la misma orden |

Quedan por probar en un dispositivo HyperOS, Android 12 o anterior y unos auriculares reales. `TransportControlsPlayer`, `MediaSessionCallback` y `PlaybackService` no tienen pruebas unitarias, porque dependen de Android y de Media3; por eso sus decisiones están en clases puras.
