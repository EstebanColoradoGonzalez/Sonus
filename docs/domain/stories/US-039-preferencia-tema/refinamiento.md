# Refinamiento Técnico — Historia #039: Fijar la preferencia de tema visual

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-24

**Funciones análogas:** US-004 para la configuración guardada (`SettingsDao`, `SettingsRepositoryImpl`, `CompleteOnboardingUseCase`) y la espera en el arranque (`SonusAppViewModel`). US-005 para la pantalla (`SettingsSourceFoldersScreen`). US-031 para las opciones con círculo (`TypeSelector`, en `EditTrackFields.kt`).

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **El tema visible sale siempre de lo guardado.** La pantalla no cambia por su cuenta: guarda, Room avisa del cambio y tanto el tema como la opción marcada se actualizan. Así se cumple RN-04 sin tener que deshacer nada si falla el guardado.
2. **Un fallo de lectura es un valor, no el fin de la observación.** Un `Flow` de Room termina con la primera excepción, y lo que se guardara después no se vería. Por eso se observan los cambios de la tabla y el tema se lee aparte en cada uno, con su propia captura. Si el valor guardado no es válido, guardar otro lo repara y se ve al momento (RN-07).
3. **"Según el sistema" ante un fallo de lectura se decide en `ObserveThemeUseCase`.** El puerto sí distingue el fallo, y `SetThemeUseCase` lo usa: si el tema guardado se leyó y es el mismo, no escribe; si no se pudo leer, guarda también la opción marcada (RN-05, RN-07).
4. **Los toques se guardan de uno en uno, en orden, y terminan aunque se cierre la pantalla.** `SettingsViewModel` usa un `Mutex`, que respeta el orden de llegada, dentro de `NonCancellable`. Queda la última opción guardada (RN-05), también si el Oyente toca y vuelve atrás enseguida.
5. **Guardar sin que cambie ninguna fila es un fallo.** Si faltara la fila de configuración, el `UPDATE` no daría error y el cambio se perdería en silencio.
6. **`MainActivity` no dibuja nada hasta conocer el tema** (RN-06). `SonusAppViewModel` lo expone como `null` mientras tanto, y lo conserva al girar o al recrearse la pantalla.
7. **Los iconos de las barras se ajustan con `enableEdgeToEdge`, llamado de nuevo cuando cambia el tema visible** (RN-03). Se le pasa el tema visible, no el del teléfono.
8. **La ventana de arranque usa un recurso `values-night`.** Sigue al teléfono sin código. En Android 8 y 9 se queda clara, salvo que el teléfono ofrezca modo noche.
9. **"Volver" cierra solo su propia pantalla,** en "Configuración" y en "Carpetas Fuente". Con el `popBackStack()` actual, un doble toque podría cerrar también la pantalla de debajo.

## Interpretaciones a confirmar

1. **Si el tema se guarda pero su lectura sigue fallando,** Sonus se queda en "Según el sistema" hasta que se pueda leer. El tema elegido no se pierde. La historia solo describe el fallo que desaparece.
2. **El texto de la biblioteca vacía no cambia:** "Tu biblioteca está vacía. Agrega carpetas fuente para comenzar". Ahora se llega a las carpetas desde "Configuración", y la historia no menciona este texto.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `ThemePreference`, `AppSettings`, `RoomTypeConverters`, `SettingsPersistenceFailed` | Se reutilizan | Ya cubren las opciones, la columna y el error |
| `SettingsDao`, `SettingsRepository`, `SettingsRepositoryImpl`, `SettingsCommand` | Se amplían | Leer, observar y guardar el tema (`TRG-CFG-01`) |
| `SonusAppViewModel`, `MainActivity` | Se amplían | Espera y aplicación del tema |
| `SonusTheme` | Se reutiliza | Ya recibe `darkTheme` |
| `SonusRoute`, `SonusNavHost`, `MiniPlayerScaffold`, `resolvePlayerRequest` | Se amplían o reutilizan | Con `isMain`, "Configuración" hereda el mini-reproductor, el aviso de escaneo y la notificación |
| `LibraryScreen` | Se amplía | El botón pasa a ser "Configuración" |
| `SetThemeUseCase`, `ObserveThemeUseCase` | Se crean | Una interacción cada uno |
| `SettingsScreen`, `SettingsViewModel`, `SettingsUiState`, `SettingsEvent` | Se crean | Pantalla nueva |
| `isDark`, en `ThemePreferenceMapper.kt` | Se crea | La tabla del Escenario 2, como función que se puede probar |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `ViewModel`, `UiState`, `Event`, `Screen` | §2.3 | T1, T4 |
| Orden interno de la clase y del `ViewModel` | §3.2 | T3, T4 |
| El `ViewModel` solo usa casos de uso; un `:feature` no usa otro | §4.1 | T3 a T5 |
| Estado inmutable; avisos fuera del estado; `when` exhaustivo | §4.2 | T3, T4 |
| Errores como valores, capturados solo en datos | §4.3 | T1, T2 |
| 3A, *fakes* para los puertos; Room en `androidTest` | §5 | T6 a T9 |

## Tareas

**Dominio y datos**

- [x] T1: orden, puerto y casos de uso — `SettingsCommand.kt`, `SettingsRepository.kt`, `SetThemeUseCase.kt`, `ObserveThemeUseCase.kt`; y los comentarios que anuncian US-039 en `ThemePreference.kt`, `AppSettings.kt` y `DomainError.kt`
- [x] T2: observar, leer y guardar el tema — `SettingsDao.kt`, `SettingsRepositoryImpl.kt`

**Aplicación (`:app`)**

- [x] T3: esperar el tema, aplicarlo a las pantallas y a las barras, y ventana de arranque — `SonusAppViewModel.kt`, `MainActivity.kt`, `ThemePreferenceMapper.kt`, `values-night/themes.xml`

**Pantallas**

- [x] T4: pantalla "Configuración" — `SettingsScreen.kt`, `SettingsViewModel.kt`, `SettingsUiState.kt`, `SettingsEvent.kt`, `strings.xml` de `:feature:settings`
- [x] T5: ruta, destinos en una función propia, "Volver" y botón de la biblioteca — `SonusRoute.kt`, `SonusNavHost.kt`, `LibraryScreen.kt`, `strings.xml` de `:feature:library`

**Pruebas**

- [x] T6: dominio — guardar, no reescribir la misma, guardarla si no se pudo leer, fallo, y "Según el sistema" por defecto — `SetThemeUseCaseTest`, `ObserveThemeUseCaseTest`, `FakeSettingsRepository` (cubre: QA-01, QA-05, QA-06, QA-11, QA-12)
- [x] T7: datos — en la JVM, fallos de lectura y de guardado, recuperación y fila ausente; instrumentadas, valor inicial, guardado, aviso del cambio, valor no válido y que solo cambia esa columna — `SettingsRepositoryImplTest`, `SettingsDaoTest` (cubre: QA-04, QA-05, QA-06, QA-12, QA-15)
- [x] T8: aplicación — tema desconocido hasta leerlo, cambio en vivo, tabla de temas, y "Configuración" como pantalla principal — `SonusAppViewModelTest`, `ThemePreferenceMapperTest`, `SonusRouteTest`, `PlayerRequestOutcomeTest` (cubre: QA-02, QA-04, QA-16)
- [x] T9: pantalla, en el `ViewModel` — opción marcada, aviso de fallo y reintento, toques seguidos en orden, fallo solo en el segundo, y guardado que termina al cerrar la pantalla — `SettingsViewModelTest` (cubre: QA-01, QA-06, QA-11)
- [x] T10: recorrido en el emulador, más las pruebas instrumentadas de `:core:data`. Los fallos se provocan en la base: un *trigger* que rechaza el guardado y un valor no válido (cubre: QA-01 a QA-19, lo que se pueda provocar)

**Documentos**

- [x] T11: las diferencias que enumera `historia.md` y los componentes nuevos — `interfaces_contract.md`, `architecture_blueprint.md`

## Lo que no se puede automatizar

El proyecto no tiene pruebas de interfaz. Lo que sigue se intenta en el emulador (T10), y lo que no se consiga queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01: 500 ms y toque en toda la fila | Alta | Es de pantalla. Se prueba que tocar guarda y marca la opción |
| QA-02: contraste de las barras | Alta | Lo dibuja Android. Se prueba la tabla de temas |
| QA-03: cambio de tema del teléfono | Alta | Exige que Android recree la pantalla |
| QA-04: arranque sin verse antes en claro | Alta | Exige grabar un arranque real. Se prueba que no hay tema hasta leerlo |
| QA-07, QA-08: volver a la biblioteca y a "Configuración" | Media y Alta | Es navegación real |
| QA-09: sonido sin cortes | Alta | Exige el motor real |
| QA-10: todas las pantallas | Alta | Es de aspecto; se revisa con capturas |
| QA-13: Android 8 | Media | Exige una imagen de ese sistema en el emulador |
| QA-14: colores del fondo de pantalla | Baja | Los da Android. El código que los elige no cambia |
| QA-17: TalkBack | Media | Se revisa lo que la pantalla expone a accesibilidad, no la voz |
| QA-18: giro de la pantalla | Baja | Es de pantalla |
| QA-19: aviso de escaneo | Media | Exige un permiso SAF revocado de verdad |
