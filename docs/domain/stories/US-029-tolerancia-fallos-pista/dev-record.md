# Dev Agent Record — Historia #029: Tolerancia a fallos de pista con salto automático

**Fecha:** 2026-12-23 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** cuando una pista no se puede reproducir, Sonus pasa a la siguiente, la marca según la causa y avisa una sola vez por fallos seguidos, solo si está visible. Las marcadas se omiten sin abrir su archivo ni avisar, y cada escaneo las vuelve a revisar.
- **Cobertura de QA:** 17/19 con pruebas automatizadas de las reglas. Sin ellas:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-02 | Alta | Depende de Media3. Recorrido en el emulador, (a) y (b) |
  | QA-10 | Alta | Depende de Android. Recorrido en el emulador |

- **Recorrido en el emulador (Android 15):** con MP3 de prueba de 20 s. Todo lo recorrido salió como se esperaba. El paso de P2 a P4 se midió con lecturas de la sesión cada pocas décimas de segundo, sin pausa visible; no se cronometró el límite de 1 s.

  | Caso | Recorrido | Falta |
  |---|---|---|
  | QA-01, QA-02, QA-03, QA-10 | Completo | — |
  | QA-05 | (a) | (b) y (c) |
  | QA-06 | (a) y (c) | (b), (d) y (e) |
  | QA-07 | Con P5 dañada | La repetición, con P4 y P5 |
  | QA-08 | (a) | (b) a (e) |
  | QA-09 | (a) | (b) a (d), y comprobar que no se abre el archivo |
  | QA-11 | (b), (c), y (d) al renombrar la carpeta | (a), y (d) al retirar la tarjeta |
  | QA-12 | P3 dañada y recuperada: conserva identidad, tipo y fecha de alta | El podcast con su punto de escucha, y una pista ausente que reaparece |
  | QA-13 | P3 dañada y otra borrada | P4 presente de nuevo, pero dañada |
  | QA-16 | La marca sigue tras cerrar y abrir Sonus | La pista dos veces en la cola |
  | QA-18 | Las cuatro pantallas, sin título y con título largo | Un aviso que reemplaza a otro, y el lector de pantalla |

- **Solo con pruebas automatizadas:** QA-04, QA-14, QA-15, QA-17 y QA-19. De QA-19 solo se prueba que marcar cambia la disponibilidad y nada más; no se comparó la base completa.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 832 pruebas unitarias, 0 fallos.
- **Sin ejecutar:** nada en un dispositivo real. `SonusPlayer`, `PlaybackService`, `ExoPlayerCreation` y `SafDataSourceImpl.isMissing` no tienen pruebas unitarias; se ejercitaron en el emulador.
- **Pruebas instrumentadas:** ejecutadas las 66 de `:core:data`; pasan 64, incluidas las 5 nuevas. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`). Son ajenas a esta historia: ni la prueba ni `CatalogBrowseDao` cambian desde US-012.
- **Por probar en un dispositivo, en este orden:** retirar la tarjeta de memoria con el álbum sonando (QA-11 d); desconectar los auriculares y recibir una llamada mientras falla una pista (QA-14); el aviso con el lector de pantalla (QA-18).

## Cambios en comportamiento existente

- Todo escaneo vuelve a leer las pistas marcadas, aunque su archivo no haya cambiado (US-008).
- Un archivo que cambió y ya no se puede leer conserva los metadatos que tenía, aunque su pista no estuviera marcada.
- Con "Repetir la cola", una pista que falló ya no se reintenta si quedó marcada (US-018). Se reintenta solo si no se pudo determinar la causa.
- Un error de lectura ya no se reintenta durante la reproducción.
- Limitación: si un archivo está dañado a la mitad y Media3 lo da por terminado sin error, no hay aviso ni marca.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `app (main)`: `PlaybackModule.kt`, `SonusNavHost.kt` | Enlace del puerto; avisos en todas las pantallas |
| + | `core/data (main)`: `TrackAvailabilityRepositoryImpl.kt` | Marca la pista según la causa |
| ~ | `core/data (main)`: `CatalogSynchronizer.kt`, `TrackDao.kt`, `SafDataSource.kt`, `SafDataSourceImpl.kt`, `CatalogRepositoryImpl.kt` | Presencia del archivo, marca, y revisión de las marcadas al escanear |
| + | `core/data (pruebas)`: `TrackDaoTest.kt`, `TrackAvailabilityRepositoryImplTest.kt` | Marca según la causa; consultas nuevas |
| ~ | `core/data (pruebas)`: `CatalogSynchronizerTest.kt`, `ScanFakes.kt`, `CatalogRepositoryImplTest.kt` | Recuperación, metadatos conservados y pistas sin huella |
| + | `core/domain (main)`: `SkipNotice.kt`, `TrackAvailabilityRepository.kt`, `ObserveSkipNoticesUseCase.kt` | Aviso, puerto y caso de uso |
| ~ | `core/domain (main)`: `QueueAdvance.kt`, `PlaybackController.kt` | Avance que salta las marcadas; canal del aviso |
| + | `core/domain (pruebas)`: `ObserveSkipNoticesUseCaseTest.kt` | Emisión del aviso |
| ~ | `core/domain (pruebas)`: `FakePlaybackController.kt`, `QueueAdvanceTest.kt` | Doble y avance con marcadas |
| + | `feature/player (main)`: `PlaybackNotices.kt` | Receptor único de los avisos de reproducción |
| - | `feature/player (main)`: `RejectedOrderNotice.kt` | Reemplazado por `PlaybackNotices.kt` |
| ~ | `feature/player (main)`: `PlayerViewModel.kt`, `QueueScreen.kt`, `strings.xml` | Avisos en "Cola"; textos |
| + | `feature/player (pruebas)`: `PlaybackNoticesTest.kt` | Texto de cada aviso |
| ~ | `feature/player (pruebas)`: `PlayerViewModelTest.kt` | Emisión del aviso |
| + | `service/playback (main)`: `ExoPlayerCreation.kt`, `FailureCause.kt`, `SkipNoticeBus.kt`, `TrackFailureCoordinator.kt` | Reproductor sin reintentos, causa del error, racha y canal del aviso |
| ~ | `service/playback (main)`: `LoadedQueue.kt`, `PlaybackService.kt`, `ServicePlaybackController.kt`, `SonusPlayer.kt`, `TrackSkipCoordinator.kt`, `TrackStopCoordinator.kt` | Marcadas en memoria, omisión, y pista sin audio tratada como fallo |
| + | `service/playback (pruebas)`: `FailureCauseTest.kt`, `FakeTrackAvailabilityRepository.kt`, `TrackFailureCoordinatorTest.kt`, `TrackSkipCoordinatorFailureTest.kt` | Racha, marcas, avance y causa |
| ~ | `service/playback (pruebas)`: `FakeActivePlaybackDao.kt`, `LoadedQueueTest.kt`, `PlayerUnderTest.kt`, `TrackRepeatCoordinatorTest.kt`, `TrackSkipCoordinatorTest.kt` | Dobles ampliados y pruebas ajustadas |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/domain_and_state_model.md`, `docs/architecture/interfaces_contract.md` | Contrato, estados y componentes |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Un cursor `null` de SAF contaba como archivo ausente (revisión propia) | `SafDataSourceImpl.kt` | Corregido: cuenta como desconocido |
| Un error de Room al buscar el archivo salía del repositorio y podía cerrar la aplicación | `TrackAvailabilityRepositoryImpl.kt` | Corregido, con prueba |
| Lo mismo si falla la lectura del título | `TrackFailureCoordinator.kt` | Sin cambios: el servicio lee la base igual en otros puntos, sin captura |
| Propiedad después de las funciones | `SonusPlayer.kt` | Corregido |
| Tres comportamientos en una prueba, y prueba de `TrackDao` en otra clase | `TrackSkipCoordinatorFailureTest.kt`, `CatalogSynchronizerTest.kt` | Corregido: separadas; nueva `TrackDaoTest` |
| `toList()` sin Turbine | `PlayerViewModelTest.kt`, `ObserveSkipNoticesUseCaseTest.kt` | Corregido en la primera; en la segunda hay precedentes y `:core:domain` no usa Turbine |
| El fallo al guardar no viaja como `OperationResult` | `TrackAvailabilityRepositoryImpl.kt` | Sin cambios: decisión del plan, porque la reproducción sigue igual (RN-01) |
| Captura genérica de `RuntimeException` | `SafDataSourceImpl.kt` | Sin cambios: el proveedor es de otro proceso; precedente en `Id3DataSourceImpl` |
| Referencia `@Volatile` entre hilos | `LoadedQueue.kt` | Sin cambios: Media3 abre los archivos en su hilo; el mapa es inmutable |
| Lógica en un doble, clase de prueba con `Failure` en el nombre, y nombres sin comillas en las instrumentadas | Varios | Sin cambios: hay precedentes |

**Revisar primero:** `TrackSkipCoordinator.kt` y `SonusPlayer.EngineListener`, que deciden cuándo una pista falla y cuál sigue; después, `CatalogSynchronizer.updatedWith`, que decide qué se conserva al re-escanear.
