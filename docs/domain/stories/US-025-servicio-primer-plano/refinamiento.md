# Refinamiento Técnico — Historia #025: Servicio en primer plano y notificación persistente

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-017, `service/playback/…/PlaybackService.kt` y `SessionClosure.kt`: cuándo se retiran los controles del sistema. US-023 (`SonusNavHost.kt`, `SonusRoute.kt`) para abrir el reproductor.

No cambia el esquema de Room, no hay pantallas nuevas ni se agregan dependencias.

## Hallazgo previo

**La notificación que la historia da por existente no llega a mostrarse.** Media3 1.4.1 solo gestiona la notificación y el primer plano de las sesiones registradas con `addSession`. Eso ocurre cuando otro componente se conecta al servicio, y en Sonus nadie lo hace. Como además se arranca con `startForegroundService`, Android cerraría la aplicación segundos después de reproducir **cualquier** pista, no solo un álbum dañado.

Sale de leer el código de Media3 y de Sonus; no se ha ejecutado. T1 lo comprueba en el emulador antes de cambiar nada.

## Decisiones de diseño

1. **Registrar la sesión en el servicio** (`addSession`) y dar a Media3 un proveedor con el icono y el canal propios. Media3 sigue construyendo la notificación.
2. **Arrancar con `startService`.** La orden siempre sale de una pantalla visible, como las demás. Así no se promete a Android un primer plano que quizá no llegue (Escenario 10). Media3 lo activa cuando la pista va a sonar.
3. **Los botones de la notificación sí hacen esa promesa.** "Reproducir" en pausa arranca el servicio en primer plano. Si nada va a sonar (cola terminada, proceso cerrado, foco de audio denegado), el servicio la cumple con la misma notificación y sale enseguida. Sin sesión, además la retira y se cierra (Escenario 8).
4. **La notificación lee el mismo estado que la pantalla.** Una capa sobre `PersistingPlayer`, usada solo por la `MediaSession`, toma título y artista de `NowPlayingBus`. Coinciden por construcción, también en ráfagas y con pistas eliminadas. La carátula es la del archivo, solo si el motor tiene cargada esa misma pista.
5. **Entre dos pistas se conserva la anterior hasta que la siguiente esté lista.** Hoy una pista dañada se publica un instante antes de omitirse. Se corrige en `NowPlayingPublisher`, así que cambia igual en la pantalla: es la única forma de cumplir a la vez el Escenario 4 y la RN-03.
6. **Cuándo hay notificación lo decide una política pura:** no aparece hasta que una pista está lista; no se retira mientras se comprueban pistas en silencio, porque Android 12+ puede impedir recuperar el primer plano desde segundo plano; y se retira si nada llegó a sonar.
7. **Si nada llegó a sonar, el motor queda inactivo** en lugar de volver a preparar la última pista dañada.
8. **`setWakeMode(WAKE_MODE_LOCAL)`** cumple la RN-01 y no usa la red. Se declara `WAKE_LOCK` en el manifiesto.
9. **Quitar de recientes** se decide por si algo suena o va a sonar, no por si el servicio está en primer plano: al retomar una sesión detenida todavía no lo está.
10. **El servicio no se recrea solo** (`START_NOT_STICKY`, RN-07). Al iniciar el proceso se borran el canal antiguo y cualquier notificación de una sesión que ya no existe.
11. **Tocar la notificación** abre `MainActivity` con una acción propia, que `:app` entrega al servicio mediante una interfaz. La petición se consume una vez: girar, el icono y recientes no la repiten. Una función pura decide el destino según la sesión, el aviso de escaneo y la pantalla actual.
12. **Si Android restaura el reproductor o "Cola" sin sesión, se abre la biblioteca,** también al entrar desde el icono (QA-10).

## Interpretaciones a confirmar

1. **Aviso de escaneo ya cerrado:** hoy reaparece si la pantalla se crea de nuevo, porque el resultado queda en memoria, y taparía el reproductor al tocar la notificación. Propongo que cerrarlo lo descarte del todo. Es un cambio pequeño en código de US-009.
2. **Primera pista de una cola nueva, dañada:** si otra cola estaba sonando, su título puede verse un instante, igual que en la pantalla. Sin nada sonando antes, no aparece.
3. **Botón pulsado tras cerrarse Sonus:** la notificación desaparece, porque ya no controla nada.
4. **Selector de carpetas abierto:** si se toca la notificación mientras está encima de Sonus, el selector se cierra.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `DefaultMediaNotificationProvider` (Media3) | Se reutiliza, configurado | Icono, canal, botones y carátula |
| `NowPlayingBus`, `ObserveNowPlayingUseCase` | Se reutilizan | Única fuente de lo que se muestra |
| `SkipCommandsPlayer` | Se imita | Cómo corregir lo que oye la `MediaSession` |
| `QueueProgress`, `SessionClosure`, `TrackSkipCoordinator` | Se amplían | Si algo sonó, si se está entre pistas y si algo va a sonar |
| `SkipEngine`, `Media3SkipEngine` | Se amplían | Terminar sin preparar |
| `SonusRoute.isMain`, `openPlayer` | Se reutilizan | Apertura única del reproductor |
| `SonusAppViewModel` | Se amplía | Petición pendiente de abrir el reproductor |
| `LibraryMetadataPlayer`, `NotificationPolicy`, `PlaybackNotifications` | Se crean | Datos, visibilidad, y canal y retiro |
| `PlayerIntentProvider`, `PlayerRequest` | Se crean | Abrir `:app` desde el servicio; destino del toque |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| `:service:playback` no usa `:app` ni `:feature:*`; sin red | §4.1 | T3, T6, T7 |
| `when` exhaustivo; eventos de una vez fuera del `UiState`; sin datos de comportamiento | §4.2 | T5, T7 |
| 3A, *fakes* sin reglas y tiempo virtual | §5 | T9 a T11 |

## Tareas

**Comprobación previa**

- [x] T1: reproducir en el emulador (API 35) el comportamiento actual y anotarlo en `dev-record.md`

**Motor (`:service:playback`)**

- [x] T2: saber si algo sonó, si se está entre pistas y si algo va a sonar; terminar sin preparar — `QueueProgress.kt`, `TrackSkipCoordinator.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt`, `NowPlayingPublisher.kt`
- [x] T3: notificación: sesión registrada, icono, canal, textos y retiro — `PlaybackService.kt`, `PlaybackNotificationManager.kt`, `NotificationPolicy.kt`, `res/drawable/ic_notification.xml`, `res/values/strings.xml`, `SonusApplication.kt`
- [x] T4: datos de la biblioteca y carátula — `LibraryMetadataPlayer.kt`
- [x] T5: ciclo de vida: arranque, botones sin sesión, recientes, `START_NOT_STICKY` y procesador activo — `PlaybackService.kt`, `ServicePlaybackController.kt`, `app/…/AndroidManifest.xml`

**Navegación (`:app`)**

- [x] T6: acción para abrir el reproductor — `PlayerIntentProvider.kt`, `MainActivity.kt`, `PlaybackModule.kt`
- [x] T7: destino del toque y restauración sin sesión — `PlayerRequestOutcome.kt`, `SonusAppViewModel.kt`, `SonusNavHost.kt`
- [x] T8: descartar del todo el aviso de escaneo cerrado, si se aprueba — `ScanProgressViewModel.kt` y un caso de uso en `:core:domain`

**Pruebas**

- [x] T9: motor — `TrackSkipCoordinatorTest`, `NotificationPolicyTest`, textos y transición entre pistas (cubre: QA-03, QA-04, QA-05, QA-11, QA-12, QA-15, QA-16, QA-20, QA-21)
- [x] T10: navegación — `PlayerRequestOutcomeTest`, `SonusAppViewModelTest`, `ScanProgressViewModelTest` (cubre: QA-06, QA-07, QA-08, QA-10)
- [x] T11: manifiesto: `WAKE_LOCK` declarado y sin red — `AutarkyManifestTest` (cubre: QA-14, en parte)
- [x] T12: recorrido en el emulador, con archivos de prueba y `adb` — QA-01 (acortado), QA-02 a QA-18, QA-20 y QA-21, y anotar el resultado de cada uno

**Documentos**

- [x] T13: las diferencias que enumera `historia.md`, los componentes nuevos y la publicación entre pistas — `architecture_blueprint.md`, `interfaces_contract.md`, `domain_and_state_model.md`, `README.md`

## Lo que no se puede automatizar

Todo lo de la tabla se intenta en el emulador (T12). Lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: 30 minutos con la pantalla apagada | Alta | El emulador no reproduce el ahorro de batería de un teléfono ni el de HyperOS. Requiere un dispositivo físico |
| QA-02, QA-09, QA-13 | Alta | Dependen de la notificación y de los permisos del sistema |
| QA-05, QA-21: menos de 500 ms, y qué se ve en cada fotograma | Alta, Media | Requieren grabar la pantalla con audio. Se prueba qué se publica y cuándo |
| QA-06, QA-10, QA-11, QA-12, QA-15 | Alta | Las decisiones tienen pruebas; el recorrido real depende de Android |
| QA-14 | Alta | Se mide con `dumpsys` |
| QA-17, QA-18 | Media | Dependen del proceso, del reinicio y de los ajustes de Android |
| QA-19: sin datos de comportamiento | Media | Se cubre por revisión: no hay tablas ni columnas nuevas |

`PlaybackService`, `LibraryMetadataPlayer` y `Media3SkipEngine` siguen sin pruebas unitarias, porque dependen de Android y de Media3. Por eso sus decisiones se separan en clases puras.
