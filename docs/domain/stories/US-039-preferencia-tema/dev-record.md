# Dev Agent Record — Historia #039: Fijar la preferencia de tema visual

**Fecha:** 2026-12-24 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** la pantalla "Configuración", que se abre desde la biblioteca, permite elegir "Según el sistema", "Claro" u "Oscuro" y da acceso a "Carpetas Fuente". El tema se aplica a toda la aplicación y a los iconos de las barras en cuanto queda guardado, y se conserva al cerrarla. Sonus no dibuja nada hasta conocerlo.
- **Cobertura de QA:** 9/19 con pruebas automatizadas de las reglas (QA-01, 02, 04, 05, 06, 11, 12, 15 y 16). El resto depende de la pantalla o de Android, y se recorrió en el emulador salvo lo que sigue. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-13 | Media | Android 8: solo hay una imagen de Android 15 en el emulador |

- **Cobertura parcial:**
  - QA-03: no se probó el cambio de tema por horario, solo el manual.
  - QA-05: no se probó actualizar desde la versión anterior. La columna y su valor inicial existen desde US-004 y el esquema no cambia.
  - QA-08: se comprobó el recorrido y el re-escaneo desde la nueva ruta, no agregar ni quitar una carpeta desde ella.
  - QA-09: la pista, el estado y el avance se leyeron de la sesión de Android. Nadie escuchó si hay cortes, y no se probó con aleatorio y repetición activados.
  - QA-10: con Sonus claro y el teléfono oscuro se vieron el menú, los diálogos de eliminar y de añadir a playlist, la edición, el reproductor y "Cola". Con Sonus oscuro y el teléfono claro, la elección de carpetas, el aviso de escaneo, la biblioteca, "Configuración" y los avisos breves. No se vieron la pantalla del permiso de notificaciones, el teclado ni los demás diálogos de playlist.
  - QA-14: se cambió el color del sistema en Android 15. No se probó Android 11.
  - QA-17: se comprobó que cada fila es un solo elemento con su nombre y su estado, no la voz de TalkBack.
  - QA-19: la falta de permiso se simuló con una carpeta sin acceso en la base, no retirándolo desde Ajustes.
- **Recorrido en el emulador (Android 15):** las seis combinaciones de tema con sus barras; el cambio, visible en menos de 350 ms tras el toque; el arranque grabado cuadro a cuadro, sin ninguna pantalla en otro tema; el reinicio del teléfono; un fallo real de guardado y su reintento; un valor guardado no válido y su reparación; toques seguidos; la vuelta al mismo álbum y orden; el giro; el mini-reproductor, la notificación y el aviso de pista omitida; y el aviso de escaneo. Sin cierres inesperados.
- **Pruebas instrumentadas de `:core:data`:** 147 ejecutadas, con las 3 nuevas en verde. Fallan 2 de `CatalogBrowseDaoTest` (`browseAlbumTracksAppliesTextFilter` y `genresListVisibleGenresWithSentinelLast`), que ya fallaban desde US-031.
- **Verificación:** `verificar.py completo` en verde sobre el código final, con 1161 pruebas unitarias y 0 fallos. Lo único que cambió después del recorrido en el emulador fueron dos anotaciones para detekt.
- **Por probar en un dispositivo, en este orden:** (1) cambiar de tema con música y escuchar que no se corta; (2) un teléfono con Android 8 a 11, con sus barras; (3) el cambio de tema por horario; (4) TalkBack.

## Cambios en comportamiento existente

- La biblioteca ya no abre "Carpetas Fuente" directamente: se llega desde "Configuración".
- "Volver" en "Carpetas Fuente" cierra solo esa pantalla, aunque se toque dos veces.
- La ventana de arranque sigue al teléfono; antes era siempre clara.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| + | `app (main)`: `ThemePreferenceMapper.kt`, `themes.xml` | La tabla que decide entre claro y oscuro, y la ventana de arranque oscura |
| ~ | `app (main)`: `MainActivity.kt`, `SonusAppViewModel.kt`, `SonusNavHost.kt`, `SonusRoute.kt` | Espera y aplicación del tema, barras, ruta de "Configuración" y "Volver" |
| + | `app (pruebas)`: `ThemePreferenceMapperTest.kt` | Las seis combinaciones de tema |
| ~ | `app (pruebas)`: `PlayerRequestOutcomeTest.kt`, `SonusAppViewModelTest.kt`, `SonusRouteTest.kt` | "Configuración" como pantalla principal, y el tema en el arranque |
| ~ | `core/data (main)`: `SettingsDao.kt`, `AppSettings.kt`, `SettingsRepositoryImpl.kt` | Observar, leer y guardar el tema |
| ~ | `core/data (pruebas)`: `SettingsDaoTest.kt`, `SettingsRepositoryImplTest.kt` | Valor inicial, guardado, fallos y recuperación |
| + | `core/domain (main)`: `ObserveThemeUseCase.kt`, `SetThemeUseCase.kt` | Observar el tema, con "Según el sistema" si no se puede leer, y guardarlo sin repetir |
| ~ | `core/domain (main)`: `SettingsCommand.kt`, `DomainError.kt`, `ThemePreference.kt`, `SettingsRepository.kt` | Orden `SetTheme`, puerto y comentarios |
| + | `core/domain (pruebas)`: `ObserveThemeUseCaseTest.kt`, `SetThemeUseCaseTest.kt` | Reglas de los dos casos de uso |
| ~ | `core/domain (pruebas)`: `FakeSettingsRepository.kt` | Lectura y guardado del tema, con sus fallos |
| ~ | `feature/library (main)`: `LibraryScreen.kt`, `strings.xml` | El botón "Configuración" reemplaza a "Carpetas fuente" |
| + | `feature/settings (main)`: `SettingsEvent.kt`, `SettingsScreen.kt`, `SettingsUiState.kt`, `SettingsViewModel.kt` | Pantalla, estado, aviso y `ViewModel` |
| ~ | `feature/settings (main)`: `strings.xml` | Textos de la pantalla |
| + | `feature/settings (pruebas)`: `SettingsViewModelTest.kt` | Opción marcada, fallo, reintento, orden de los toques y cierre de la pantalla |
| ~ | Documentos y configuración: `docs/architecture/architecture_blueprint.md`, `docs/architecture/interfaces_contract.md` | `TRG-CFG-01`, `ERR_SETTINGS_PERSISTENCE_FAILED` y componentes |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| §4.3: captura genérica de `Exception` | `SettingsRepositoryImpl.kt` | Corregido en el código nuevo: `SQLiteException` y, al leer, `IllegalArgumentException`. `completeOnboarding`, de US-004, no se tocó |
| §5.1: los `Flow` se verifican con Turbine | `SettingsRepositoryImplTest.kt`, `ObserveThemeUseCaseTest.kt` | No se aplica: Turbine no es dependencia de `:core`, y agregarla no la exige la historia |
| §5.1: `runBlocking` en lugar de `runTest` | `SettingsDaoTest.kt` | Se mantiene: Room avisa de los cambios desde sus propios hilos, en tiempo real |
| §5.2: nombres sin acentos graves, y una prueba del repositorio en la clase del DAO | `SettingsDaoTest.kt` | Se mantiene: con `minSdk` 26 no se admiten espacios en `androidTest`, y la prueba comparte la base en memoria |
| §2.1: "›" escrito en el código | `SettingsScreen.kt` | Se mantiene: es decorativo, no se anuncia y ya se usa así en `LibraryRows.kt` |
| §3.2: `onThemeSelected` en lugar de `onCommand` | `SettingsViewModel.kt` | Se mantiene: hay una sola acción, como en `PlayerViewModel` |
| §4.3: `WARNING` se muestra como aviso breve | `SettingsScreen.kt` | Se mantiene: lo pide el Escenario 6 |
| §5.3: orden sin *builder*, y estado mutable en el *fake* | `SetThemeUseCaseTest.kt`, `FakeSettingsRepository.kt` | No se aplica: la orden tiene un solo dato, y el estado es el que las pruebas inspeccionan |

**Revisar primero:** `SettingsRepositoryImpl.observeTheme`, que observa los cambios de la tabla y lee el tema aparte para seguir tras un fallo, y `MainActivity.ThemedApp`, que ajusta las barras. No hay migraciones. `SettingsRepository` tiene dos funciones nuevas.
