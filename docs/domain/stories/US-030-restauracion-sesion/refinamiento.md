# Refinamiento Técnico — Historia #030: Persistencia y restauración de sesión tras terminación forzada

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-024: `ListeningPointCoordinator` (guardado cada 10 s). US-017: `TrackStopCoordinator` y `SkipBurst` (retomar una sesión detenida comprobando antes su archivo). US-020: `QueueRequests` (orden al servicio con respuesta). US-025: `SonusAppViewModel` y `PlayerRequests` (qué pantalla se ve sin sesión).

No cambia el esquema de Room, no hay pantallas ni textos nuevos, ni se agregan dependencias o permisos.

## Decisiones de diseño

1. **La pantalla pide restaurar, no el servicio.** `MainActivity.onStart` lo pide cada vez que Sonus pasa a estar visible (RN-05). Así, un botón de una notificación antigua, que también inicia el servicio, no restaura nada. Con una sesión cargada, la orden no hace nada.
2. **Una sesión en pausa se restaura como una "ráfaga" que termina en pausa.** `SkipBurst` ya prepara una pista en silencio, pasa a la siguiente si falla, avisa y admite que se pulse "Reproducir", "Siguiente" o "Detener" mientras tanto. Con eso se cumple la RN-07 sin otro mecanismo. Mientras se prepara, la sesión ya se ve en pausa.
3. **La posición se confirma con el archivo ya preparado** (RN-08). El motor carga la pista en 0:00 y salta después, cuando conoce la duración real y si admite saltos. Cargarla directamente en una posición posterior al final haría que Media3 la diera por terminada y pasara a la siguiente.
4. **Una sesión detenida se carga sin abrir su archivo,** que se comprueba al retomarla (RN-07, US-017).
5. **La sesión guardada se lee en una sola transacción y en la capa de datos,** que devuelve "nada" si no la puede leer, sin tocarla (RN-11). Qué pista se restaura lo decide una función pura del dominio (RN-06).
6. **El lugar de la pista purgada se conserva al purgar, sin migración.** En la misma transacción, si la pista actual desaparece, la sesión pasa a apuntar a la siguiente que queda, o a la primera, en 0:00 o en su punto de escucha. Al restaurar se aplica la misma búsqueda a las marcadas. Los huecos en los órdenes de la cola se toleran: la lectura solo usa el orden relativo.
7. **"En pausa" se guarda al pedir que suene** (RN-03): al crear la cola nueva, al salir de una sesión detenida o terminada, y con cada cambio de pista actual.
8. **`NowPlayingState.isRestoring` indica que se está restaurando.** La reproducción completa y "Cola" se ven sin datos mientras es verdadero (RN-09). Reproducir otra cosa lo apaga, y la restauración que estaba leyendo ya no carga nada (RN-10).
9. **Encolar mientras se restaura espera su turno** en el bloqueo de la cola que ya existe (RN-10).
10. **Los errores al guardar se capturan en `SessionRepositoryImpl`** (RN-11). Hoy cierran la aplicación.

## Interpretaciones a confirmar

1. **La pista que suena sale de la biblioteca con Sonus abierta.** Sigue sonando como hoy, pero lo guardado ya es la siguiente. Si Android cierra Sonus en ese momento, vuelve la siguiente, en pausa; también si el Oyente había detenido la que ya no existe.
2. **Volver a Sonus sin nada que restaurar lleva a la biblioteca** desde la reproducción completa o "Cola". Incluye el caso de haber vaciado la cola, salir y volver. Hoy se queda en esa pantalla, vacía.
3. **La RN-11 no cubre reproducir una cola nueva.** Si no se puede guardar, no hay qué cargar en el motor; queda como hoy.
4. **Detener en la última décima de segundo cuenta como el final de la pista.** La duración de la biblioteca y la del reproductor difieren en milisegundos, y una sesión detenida se restaura sin abrir el archivo.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `SkipBurst`, `TrackSkipCoordinator` | Se amplían con la restauración | Preparar en silencio, fallos y avisos |
| `SessionClosure`, `TrackStopCoordinator` | Se reutilizan | Retomar una sesión detenida |
| `TrackSeekCoordinator` | Se amplía | Pausa en el final exacto |
| `ListeningPointCoordinator`, `SessionPersistenceCoordinator` | Se amplían | Guardado cada 10 s de toda pista |
| `QueueRequests`, `PlaybackOrders`, `keepAlive` | Se reutilizan | Orden con respuesta, y servicio que vive con la aplicación |
| `resolvePlayerRequest`, barra inferior | Se reutilizan sin cambios | Ya deciden según haya sesión |
| `RestoreSessionUseCase`, `SavedSession` y su resolución | Se crean | Caso de uso del blueprint, y RN-06 y RN-08 |
| `SessionRestoreCoordinator` | Se crea | Lectura, carga y RN-10, con pruebas en la JVM |
| `SessionPointerKeeper` | Se crea | Lo usan las dos purgas: escaneo y quitar una carpeta |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Coordinator` | §2.3 | T1, T5 |
| `:feature` solo usa el dominio; puertos en el dominio | §4.1 | T1, T8 |
| Escrituras relacionadas en una transacción; estado inmutable; `when` exhaustivo | §4.2 | T2, T3, T8 |
| Excepciones capturadas solo en la capa de datos | §4.3 | T2 |
| Sin datos de comportamiento | §4.2 | T2, T4 |
| 3A, *builders*, *fakes* y tiempo virtual | §5 | T9 a T12 |

## Tareas

**Dominio**

- [x] T1: sesión guardada, qué pista y posición se restauran, caso de uso y puertos — `SavedSession.kt`, `SavedQueueTrack.kt`, `SessionRestoration.kt`, `RestoreSessionUseCase.kt`, `SessionRepository.kt`, `PlaybackController.kt`, `NowPlayingState.kt`

**Datos (`:core:data`)**

- [x] T2: leer la sesión, guardar "en pausa" al pedir que suene, y seguir si no se puede guardar — `SessionRepositoryImpl.kt`, `ActivePlaybackDao.kt`, `PlaybackStateDao.kt`
- [x] T3: conservar el lugar de la pista purgada — `SessionPointerKeeper.kt`, `QueueDao.kt`, `CatalogSynchronizer.kt`, `SourceFolderRepositoryImpl.kt`

**Motor (`:service:playback`)**

- [x] T4: guardado cada 10 s de toda pista, y "en pausa" al salir de una sesión cerrada — `ListeningPointCoordinator.kt`, `SessionPersistenceCoordinator.kt`, `TrackSkipCoordinator.kt`
- [x] T5: restaurar en pausa o detenida — `SessionRestoreCoordinator.kt`, `SkipBurst.kt`, `TrackSkipCoordinator.kt`, `TrackSeekCoordinator.kt`, `SkipEngine.kt`, `Media3SkipEngine.kt`, `PlaybackCoordinators.kt`
- [x] T6: orden de restaurar, estado visible y servicio — `ServicePlaybackController.kt`, `PlaybackOrders.kt`, `PlaybackService.kt`, `SonusPlayer.kt`, `NowPlayingPublisher.kt`, `ClosedSessionPlayer.kt`

**Aplicación y pantallas**

- [x] T7: restaurar al hacerse visible, esperar antes de ir a la biblioteca y al tocar la notificación — `MainActivity.kt`, `SonusAppViewModel.kt`, `SonusNavHost.kt`
- [x] T8: reproducción completa y "Cola" sin datos mientras se restaura — `PlayerViewModel.kt`, `FullPlayerScreen.kt`, `QueueViewModel.kt`

**Pruebas**

- [x] T9: dominio — elección de la pista y la posición, y `RestoreSessionUseCaseTest` (cubre: QA-04, QA-05, QA-11, QA-12, QA-19)
- [x] T10: datos — error al guardar y al leer, en la JVM; e instrumentadas de `SessionRepositoryImpl`, la lectura de la sesión y las dos purgas (cubre: QA-03, QA-05, QA-06, QA-11, QA-12, QA-21, QA-22)
- [x] T11: motor — `SessionRestoreCoordinatorTest`, y ampliar `ListeningPointCoordinatorTest` y las pruebas de detener y saltar, con los dobles ampliados (cubre: QA-01, QA-02, QA-03, QA-04, QA-05, QA-06, QA-13, QA-14, QA-15, QA-16, QA-18, QA-19)
- [x] T12: aplicación y pantallas — `SonusAppViewModelTest`, `PlayerViewModelTest`, `QueueViewModelTest` (cubre: QA-07, QA-08, QA-10, QA-21)
- [x] T13: recorrido en el emulador y pruebas instrumentadas de T10 — QA-01 a QA-04, QA-07, QA-09, QA-10, QA-16 y QA-17. No se pudieron hacer ahí y quedan para un dispositivo: QA-08, QA-13 y QA-20 (ver `dev-record.md`)

**Documentos**

- [x] T14: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `requirements_specification.md`, `system_definition_document.md`, `README.md`. US-017, US-020, US-024 y US-025 no se editan

## Lo que no se puede automatizar

Las reglas tienen prueba. Lo que sigue depende de Android o de Media3 y se intenta en el emulador (T13); lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01 a QA-04: cierre real del proceso | Alta | Las pruebas parten de lo guardado, no de un proceso terminado |
| QA-07 | Alta | Android recupera la pantalla; se prueba la decisión, no la navegación |
| QA-08 | Alta | Destrucción del servicio con la aplicación en segundo plano |
| QA-09 | Alta | Quitar de recientes |
| QA-16: otra aplicación sonando y notificación | Alta | Foco de audio y notificación reales |
| QA-20 | Alta | Exige un dispositivo físico; en el emulador el tiempo es solo orientativo |
| QA-10, QA-17 | Media | Notificación antigua, reinicio, actualización y cierre forzado |
