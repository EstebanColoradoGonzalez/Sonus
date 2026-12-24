# Refinamiento Técnico — Historia #029: Tolerancia a fallos de pista con salto automático

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-23

**Función análoga:** US-027: `RejectedOrderBus`, `ObserveRejectedOrdersUseCase` y `RejectedOrderNotice` (aviso del servicio a las pantallas). US-024: `LoadedQueue.followListeningPoints` y `updateEnd` (el motor no sigue solo cuando no debe). US-008: `CatalogRepositoryImpl` y `CatalogSynchronizer`.

No cambia el esquema de Room, no hay pantallas nuevas ni se agregan dependencias ni permisos.

## Hallazgos previos

Los de Media3 1.4.1 salen de leer su código decompilado. No se ha ejecutado nada todavía.

- **Un formato no soportado, o un archivo sin audio, avanza en silencio y sin error.** Sin decodificador para la pista, el reproductor sigue con su propio reloj. Confirma la sospecha de RN-02.
- **Media3 reintenta los errores de lectura** hasta tres veces, con esperas de 0, 1 y 2 segundos. Con un archivo borrado se incumpliría el plazo de 1 segundo por pista (RN-01).
- **Media3 abre la pista siguiente por adelantado,** aunque se le pida parar al final de la actual. No basta con saltar las marcadas para no abrir su archivo (QA-09). El error de esa apertura solo aparece cuando le llega el turno, así que la pista que falla siempre es la actual.
- **Un archivo borrado y uno sin permiso llegan con el mismo código genérico** cuando Android responde con una excepción que no es de lectura. Por eso la ausencia se comprueba aparte. Lo que responde SAF en cada caso se verifica en el emulador (T13).

## Decisiones de diseño

1. **`TrackFailureCoordinator`, nuevo, lleva la racha.** `TrackSkipCoordinator` le informa de cada fallo y de cuándo termina o se abandona la racha, y sigue decidiendo el salto. Marcar ocurre aparte y no lo retrasa; solo el aviso espera a conocer la causa (RN-01, RN-06, RN-07).
2. **La causa se decide en dos pasos** (RN-03). El motor distingue "dañada" de "no se pudo leer" por el código de error. Solo en el segundo caso, la capa de datos consulta el archivo y su Carpeta Fuente: si la carpeta responde y el archivo no está, la pista es ausente. Cualquier otra respuesta no marca.
3. **Una pista preparada sin audio seleccionado es un fallo** (RN-02). Se comprueba en `SonusPlayer` antes de darla por lista.
4. **Las marcadas se conocen sin consultar la base de datos.** `LoadedQueue` las mantiene al día observando el catálogo. Con ellas, el avance automático las salta, y el motor para al final de la pista actual si la siguiente está marcada (RN-05).
5. **El motor no abre el archivo de una pista marcada ni reintenta lecturas.** Se logra al crear el reproductor, con piezas de Media3: un origen de datos que rechaza esas pistas y una política sin reintentos.
6. **El aviso es un evento de dominio, `SkipNotice`, sin textos.** La pantalla elige el texto. Los avisos de orden rechazada y de pista omitida comparten un solo receptor, así que el nuevo reemplaza al anterior (RN-08).
7. **"Cola" pasa a usar los avisos compartidos.** Hoy tiene los suyos, y se verían dos a la vez.
8. **El re-escaneo trata las marcadas como archivos sin huella,** y por eso siempre las lee. Si el archivo se lee, se actualizan sus metadatos y se conservan tipo y fecha de alta; si no, solo cambia la marca (RN-09).
9. **Si no se puede guardar la marca,** el error se captura en la capa de datos, y el salto y el aviso siguen igual (RN-01, QA-15).

## Interpretaciones a confirmar

1. **Archivo disponible que se modificó y ya no se puede leer:** al re-escanear también conserva su título, artista y álbum. La historia solo lo pide para las ya marcadas; hoy esos datos se borran. Así el resultado no depende de si se escaneó o se reprodujo primero.
2. **Archivo cortado** (termina antes de lo que debería y no se puede abrir): se marca como dañado.
3. **El decodificador no arranca:** no se marca. Puede ser el archivo o que el dispositivo no tenga recursos en ese momento, y la duda no marca (RN-03).

**Limitaciones:**

- Si un archivo dañado a la mitad hace que Media3 lo dé por terminado sin error, la pista acaba antes, sin aviso ni marca. No hay forma fiable de distinguirlo de un final normal.
- El plazo de 1 segundo por pista depende de que Android responda al abrir el archivo. No se corta la espera, porque se omitirían pistas buenas en tarjetas lentas.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `TrackSkipCoordinator`, `SkipBurst`, `QueueProgress` | Se reutilizan; el primero informa de la racha | El salto ya existe |
| `nextIndexAfterEnd` | Se amplía | Saltar las marcadas |
| `nextIndexAfterFailure` | Se reutiliza | Ya admite pistas excluidas |
| `LoadedQueue` | Se amplía | Pistas marcadas de la cola |
| `SafDataSource`, `TrackDao`, `CatalogSynchronizer` | Se amplían | Archivo ausente, marca y recuperación |
| `RejectedOrderNotice` | Se convierte en `PlaybackNotices` | Un solo receptor de avisos |
| "No reproducible" en `LibraryRows` y `QueueScreen` | Se reutiliza | Ya existe |
| `TrackFailureCoordinator`, `SkipNoticeBus` | Se crean | Racha, y aviso hacia las pantallas |
| `TrackAvailabilityRepository`, `SkipNotice`, `ObserveSkipNoticesUseCase` | Se crean | Puerto para marcar, evento y su caso de uso |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `Coordinator`, `UseCase` e `Impl` | §2.3 | T1, T2, T5 |
| `:feature` solo usa el dominio; puertos en el dominio | §4.1 | T1, T8 |
| Eventos efímeros fuera del estado; `when` exhaustivo; E/S en un dispatcher inyectado | §4.2 | T2, T5, T8 |
| Excepciones capturadas solo en la capa de datos | §4.3 | T2 |
| Sin datos de comportamiento | §4.2 | T2, T5 |
| 3A, *builders*, *fakes* y tiempo virtual | §5 | T9 a T12 |

## Tareas

**Dominio**

- [x] T1: aviso, puerto para marcar y avance que salta las marcadas — `SkipNotice.kt`, `TrackAvailabilityRepository.kt`, `PlaybackController.kt`, `ObserveSkipNoticesUseCase.kt`, `QueueAdvance.kt`

**Datos (`:core:data`)**

- [x] T2: marcar una pista según la causa y detectar el archivo ausente — `TrackAvailabilityRepositoryImpl.kt`, `SafDataSource.kt`, `SafDataSourceImpl.kt`, `TrackDao.kt`, y su enlace en `:app` (`PlaybackModule.kt`)
- [x] T3: revisar las marcadas al re-escanear, sin perder sus datos — `TrackDao.kt`, `CatalogSynchronizer.kt`, `CatalogRepositoryImpl.kt`

**Motor (`:service:playback`)**

- [x] T4: pistas marcadas de la cola, y avance que no las intenta — `LoadedQueue.kt`, `TrackSkipCoordinator.kt`
- [x] T5: racha y aviso — `TrackFailureCoordinator.kt`, `TrackSkipCoordinator.kt`, `TrackStopCoordinator.kt`, `PlaybackCoordinators.kt`
- [x] T6: causa del error, pista sin audio, y reproductor sin reintentos que no abre las marcadas — `SonusPlayer.kt`, `PlaybackService.kt`, y un archivo nuevo para crear el reproductor
- [x] T7: llevar el aviso a las pantallas — `SkipNoticeBus.kt`, `ServicePlaybackController.kt`

**Pantallas**

- [x] T8: textos y aviso en la biblioteca, "Carpetas fuente", la reproducción completa y "Cola" — `PlaybackNotices.kt`, `PlayerViewModel.kt`, `QueueScreen.kt`, `SonusNavHost.kt`, `strings.xml` de `:feature:player`

**Pruebas**

- [x] T9: dominio y pantallas — `QueueAdvanceTest`, `ObserveSkipNoticesUseCaseTest`, `PlayerViewModelTest`, elección del texto del aviso (cubre: QA-18)
- [x] T10: datos — `TrackAvailabilityRepositoryImplTest`, `CatalogRepositoryImplTest`, y la instrumentada `CatalogSynchronizerTest`, que incluye las consultas nuevas de `TrackDao` (cubre: QA-03, QA-11, QA-12, QA-13, QA-15, QA-19)
- [x] T11: racha, marcas y avance — `TrackFailureCoordinatorTest`, `TrackSkipCoordinatorFailureTest`, `LoadedQueueTest`, con `FakeActivePlaybackDao` y `PlayerUnderTest` ampliados (cubre: QA-01, QA-03, QA-04, QA-05, QA-06, QA-07, QA-08, QA-09, QA-11, QA-14, QA-15, QA-16, QA-17)
- [x] T12: clasificación de los códigos de error — prueba de la función que los traduce (cubre: QA-01, QA-02, QA-04, QA-11)
- [x] T13: recorrido en el emulador con archivos de prueba, y las pruebas instrumentadas de T10 — QA-01, QA-02, QA-03, QA-05, QA-06, QA-09, QA-10, QA-11, QA-12, QA-13 y QA-18; anotar el resultado de cada uno

**Documentos**

- [x] T14: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `system_definition_document.md`, `README.md`. US-008 y US-013 no se editan: sus diferencias quedan en `historia.md`

## Lo que no se puede automatizar

Las reglas tienen prueba. Lo que sigue depende de Android o de Media3 y se intenta en el emulador (T13); lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-05: menos de 1 segundo por pista | Alta | El tiempo real depende de Media3 y del almacenamiento |
| QA-02 | Alta | La pista sin audio se detecta en `SonusPlayer`, que no tiene pruebas unitarias |
| QA-03, QA-11 (b) y (d) | Alta | La respuesta de SAF a un archivo borrado, sin permiso o en una carpeta renombrada |
| QA-04 (a) | Alta | Un fallo real de decodificación a mitad; la regla se prueba con el error simulado |
| QA-09: el archivo no se abre | Alta | El rechazo ocurre dentro de Media3 |
| QA-10 | Alta | Pantalla apagada y notificación |
| QA-11 (d): retirar la tarjeta | Alta | Requiere un dispositivo con tarjeta; en el emulador se renombra la carpeta |
| QA-14 | Media | Auriculares y llamada reales |
| QA-18: lector de pantalla | Media | Requiere TalkBack |
