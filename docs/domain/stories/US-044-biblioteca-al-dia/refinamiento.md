# Refinamiento Técnico — Historia #044: Mantener la biblioteca al día sin escanear a mano

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Funciones análogas:** US-008 para leer solo lo que cambió (`CatalogRepositoryImpl`, `CatalogSynchronizer`). US-043 para un trabajo largo que no pertenece a ninguna pantalla (`AlbumArtworkCoordinator`, `AlbumArtworkWorker`). US-029 para distinguir "no existe" de "no responde" (`SafDataSourceImpl.isMissing`).

No cambia el esquema de Room. No se agregan dependencias ni permisos.

## Decisiones de diseño

1. **Primero la protección de las pistas (RN-07), también en el escaneo manual.** Listar una carpeta devuelve sus archivos y si se leyó entera. No se leyó entera si una consulta falla, no responde o avisa de que sigue cargando, o si al terminar la carpeta fuente no contesta. El borrado se decide carpeta por carpeta, y solo en las que se leyeron enteras.
2. **El borrado se calcula en Kotlin y se ejecuta por identificador, en grupos de 999 como máximo.** Hoy todas las direcciones van en una sola sentencia (`NOT IN`), y en los Android más antiguos que admite Sonus SQLite no acepta más de 999.
3. **La señal es un aviso de cambios de `MediaStore`, y solo un aviso.** No se lee nada de ahí: la biblioteca se sigue leyendo por SAF (ADR-003). La alternativa, un observador de SAF por subcarpeta, exige una consulta abierta por cada una y no ve lo que llega por USB. T1 lo comprueba antes de construir nada encima. **Resultado:** en el emulador avisa en menos de 100 ms cuando un audio llega, se renombra o se borra, también en subcarpetas y sin permisos. No avisa si otra aplicación reescribe un archivo por su ruta sin decírselo a Android, ni cuando termina una copia. El Oyente aceptó ese límite: ese cambio se recoge al volver a abrir Sonus (RN-15).
4. **La actualización automática corre dentro de Sonus, no en WorkManager,** cuya espera puede superar los 10 segundos. Solo trabaja con Sonus en pantalla o sonando, cuando el proceso está vivo. Al salir con una en curso, un trabajo de WorkManager la acompaña para que Android no la congele, como en US-043. El escaneo manual y el inicial siguen en WorkManager, con `KEEP`.
5. **Tiene su propio estado (`LibraryUpdateState`), separado de `ScanState`.** Así el aviso que tapa la pantalla no puede aparecer con ella, y sus fallos no llegan a la interfaz.
6. **`LibraryWriteLock` distingue un turno que cede.** Una orden del Oyente, o un escaneo manual, interrumpe la actualización automática y toma el turno en cuanto esta lo suelta. Frente a otro trabajo, guardar y eliminar se rechazan como hoy. La actualización interrumpida se repite después. Lo ya guardado no se vuelve a leer.
7. **La automática guarda por tandas de 50 pistas,** cada una en su transacción. Si falla o la interrumpen, queda la última tanda completa.
8. **Cuándo está completo un archivo (RN-10):** su fecha de modificación tiene al menos 3 segundos, y ni ella ni el tamaño han cambiado en ese tiempo entre dos revisiones. Tras leerlo se comprueba otra vez. Así, al abrir Sonus, lo que llegó hace rato entra sin esperar.
9. **Los avisos se agrupan.** Se espera 1 segundo tras el primero, sin reiniciar la espera, y entre dos revisiones pasan al menos 2 segundos. Como Android no avisa del final de una copia, mientras haya archivos sin terminar se miran solo ellos, cada segundo, sin recorrer las carpetas. Con Sonus oculto y en silencio, como mucho un minuto. Sin nada pendiente no se recorre nada (RN-14).
10. **La lista mantiene su fila con ayuda propia.** Compose conserva la primera fila visible por su clave, pero solo la busca unas 100 posiciones alrededor. Al borrar muchas pistas, o si se juntan varias tandas, saltaría.
11. **La cola no necesita cambios.** Una pista que sale de la biblioteca ya sale de la cola guardada y de la lista, y la que suena sigue sonando (US-021, RN-11). Es lo que pide la RN-13.

## Interpretaciones a confirmar

1. **El escaneo manual también deja fuera lo que se está copiando** (Escenario 7), sin esperar: la automática lo recoge después. En la primera configuración, eso ocurre al entrar en la biblioteca.
2. **Un archivo ilegible que lleva más de 30 segundos sin cambiar** se marca al momento en un escaneo manual. La automática espera siempre 30 segundos desde que lo ve.
3. **Si una copia se detiene más de 3 segundos,** Sonus puede añadir la pista con datos incompletos. Se corrige sola cuando la copia sigue.
4. **Empezar a sonar en segundo plano no provoca una revisión:** desde ese momento se atienden los avisos nuevos. Lo que llegó mientras Sonus estaba en silencio y oculto entra al volver a él (Escenario 2).
5. **"No se pudo leer «{carpeta}»."** se queda en "Carpetas Fuente" hasta que la carpeta responda, se quite, o se cierre Sonus.
6. **Guardar una pista cuyo archivo se acaba de borrar** muestra "Esta pista ya no está en tu biblioteca" aunque la actualización aún no la haya quitado. Es lo que ya hace hoy.
7. **Quitar una carpeta espera** si hay un guardado o un escaneo manual en curso, en lugar de rechazarse: hoy no existe un mensaje para ese caso.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `SafDataSource`, `SafDataSourceImpl` | Se amplían: carpeta leída entera o no, tamaño, y fecha y tamaño actuales de un archivo | RN-07, RN-10 |
| `CatalogRepository`, `CatalogRepositoryImpl` | Se amplían con la actualización por tandas | Comparten el recorrido y la lectura con el escaneo manual |
| `CatalogSynchronizer`, `TrackDao` | Se amplían: guardar una tanda, quitar por carpeta y huellas de las "No reproducible" | RN-03, RN-07 |
| `LibraryWriteLock` | Se amplía | RN-12. Lo usan ya guardar, eliminar, álbum y escaneo |
| `ScanSummary` | Se amplía con las carpetas que no se leyeron | Escenario 8 |
| `ScanLibraryUseCase`, `RescanLibraryUseCase`, `RemoveSourceFolderUseCase` | Se modifican | Turno, aviso al pulsar y cambios pendientes |
| `ObserveNowPlayingUseCase`, `IsOnboardingCompletedUseCase`, `TimeProvider`, `DispatcherProvider` | Se reutilizan | Saber si suena, y la primera configuración |
| `ScanProgressOverlay`, `ScanProgressViewModel` | Se reutilizan; se añaden las líneas de carpetas | Escenario 9 |
| `FileSettling` (datos) | Se crea | RN-10. Lo usan la automática y el manual |
| `LibraryChangeSource` (puerto) y `MediaStoreChangeSource` | Se crean | Decisión 3 |
| `LibraryUpdateState`, `LibraryUpdateCoordinator` y casos de uso | Se crean | Cuándo empieza, se agrupa, cede y se repite |
| `LibraryUpdateKeeper` (puerto), `WorkManagerLibraryUpdateKeeper`, `LibraryUpdateWorker` | Se crean | Decisión 4 |
| `AnchoredListState` | Se crea | Decisión 10. Lo usa la biblioteca. Las pistas de una playlist conservan la ayuda de Compose: de ahí solo salen pistas, y haría falta quitar más de 100 anteriores a la vez |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijos `UseCase`, `Impl`, `Worker`, `Coordinator`, `State`, `DataSource` | §2.3 | T2 a T9 |
| Puertos en el dominio; `:feature` no usa `:core:data`; el dominio, sin Android | §4.1 | T2 a T9 |
| Estado inmutable con un único dueño; `when` exhaustivo; `Dispatchers` inyectados | §4.2 | T5 a T9 |
| Errores como valores, capturados solo en datos y sin `catch` genérico que calle el fallo | §4.3 | T2 a T4 |
| 3A, *builders*, *fakes*; tiempo inyectado; la JVM no toca archivos reales | §5 | T10 a T13 |

`MediaStoreChangeSource` nombra la plataforma como `SafDataSourceImpl`, y es la única clase que menciona `MediaStore`.

## Tareas

**Comprobación previa**

- [x] T1: en el emulador, copiar, cambiar, renombrar y borrar un audio desde otra aplicación, en una carpeta y en una subcarpeta, y ver que Sonus recibe el aviso sin permisos y en cuánto tiempo. **Si no llega, se detiene y se consulta al PO** — `LibraryChangeSource.kt`, `MediaStoreChangeSource.kt`, `MediaStoreChangeSourceTest` (cubre: QA-01, QA-03, QA-13)

**Datos**

- [x] T2: carpeta leída entera o no, tamaño, y borrado por carpeta y por grupos; el permiso perdido ya no interrumpe las demás; los demás fallos se devuelven como valor — `SafDataSource.kt`, `SafDataSourceImpl.kt`, `CatalogSynchronizer.kt`, `TrackDao.kt`, `CatalogRepositoryImpl.kt`, `ScanSummary.kt` (cubre: QA-08, QA-09, QA-12, QA-16, QA-17)
- [x] T3: archivo completo y los 30 segundos de los ilegibles, también en el escaneo manual — `FileSettling.kt`, `CatalogRepositoryImpl.kt` (cubre: QA-07)
- [x] T4: actualización por tandas, sin releer las "No reproducible" sin cambios — `CatalogRepository.kt`, `CatalogRepositoryImpl.kt`, `CatalogSynchronizer.kt`, `TrackDao.kt` (cubre: QA-06, QA-14, QA-15, QA-18)

**Dominio**

- [x] T5: turno que cede, y quitar una carpeta dentro del turno — `LibraryWriteLock.kt`, `RemoveSourceFolderUseCase.kt` (cubre: QA-11, QA-19)
- [x] T6: coordinador: cuándo empieza, agrupar avisos, repetir lo interrumpido o fallido, carpetas recién agregadas y primera configuración — `LibraryUpdateState.kt`, `LibraryUpdateCoordinator.kt`, `ScanLibraryUseCase.kt`, `RescanLibraryUseCase.kt`, casos de uso (cubre: QA-01, QA-02, QA-05, QA-06, QA-10, QA-12, QA-21, QA-22)

**Segundo plano y aplicación**

- [x] T7: avisar de que Sonus se ve o se oculta, sin contar los giros, trabajo que acompaña e inyección — `MainActivity.kt`, `SonusAppViewModel.kt`, `LibraryUpdateKeeper.kt`, `LibraryUpdateWorker.kt`, `WorkManagerLibraryUpdateKeeper.kt`, `CatalogModule.kt` (cubre: QA-02, QA-21)

**Pantallas**

- [x] T8: "Carpetas Fuente" con "Actualizando tu biblioteca…" y "No se pudo leer «…»."; se elimina el texto de contenido pendiente — `SettingsSourceFoldersViewModel.kt`, `SettingsSourceFoldersUiState.kt`, `SettingsSourceFoldersScreen.kt`, `strings.xml` (cubre: QA-05, QA-09)
- [x] T9: biblioteca vacía durante una actualización, lista que no salta y carpetas no leídas en el resumen — `LibraryViewModel.kt`, `LibraryUiState.kt`, `EmptyMessage.kt`, `AnchoredListState.kt`, `LibraryRows.kt`, `ScanProgressOverlay.kt`, `ScanProgressUiState.kt`, `ScanProgressViewModel.kt`, `strings.xml` (cubre: QA-04, QA-05, QA-08)

**Pruebas**

- [x] T10: dominio, en la JVM — turno: cede a cada orden, no cede ante otro guardado, y no se pierde si coinciden; coordinador: en pantalla, sonando, oculto, avisos seguidos, aviso durante una revisión, interrupción, fallo y reposo (cubre: QA-02, QA-06, QA-10, QA-11, QA-12, QA-19, QA-21, QA-22)
- [x] T11: datos, en la JVM — los cuatro casos de QA-09, carpeta vacía, archivo creciendo, dañado y sustituido, tandas, solo lo nuevo, renombrado y cambios hechos desde Sonus (cubre: QA-07, QA-08, QA-09, QA-12, QA-14 a QA-18)
- [x] T12: pantallas, en la JVM — carpetas, biblioteca vacía, resumen con carpetas y posición de la lista (cubre: QA-04, QA-05, QA-08, QA-10)
- [x] T13: instrumentadas — borrado por carpeta con más de 999 pistas, playlists y cola intactas, y tipo y fecha de alta conservados (cubre: QA-03, QA-09, QA-17, QA-18, QA-20)
- [x] T14: recorrido en el emulador, con el tope de 10 minutos, en este orden: QA-01, QA-03, QA-05, QA-04, QA-11, QA-02

**Documentos**

- [x] T15: las diferencias que enumera `historia.md`, con la señal elegida en ADR-003 y el reparto con WorkManager en ADR-006 — SDD, `requirements_specification.md`, `interfaces_contract.md`, `domain_and_state_model.md`, `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

Se prueban las reglas de cada caso. Lo que sigue depende de Android, del motor o de un teléfono; lo que no quepa en T14 queda anotado como sin probar.

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-01, QA-02, QA-03: menos de 10 segundos | Alta | Hay que medirlo en un Xiaomi con HyperOS. Por USB y con la pantalla apagada, solo en un teléfono |
| QA-04: que el sonido no se corte y la fila no se mueva | Alta | Exige el motor y la pantalla reales |
| QA-05: aspecto de los avisos | Alta | Es de pantalla |
| QA-06: 500 canciones durante 5 minutos | Alta | No cabe en el tope. Se simula con el reloj de las pruebas |
| QA-07: copia lenta de 200 MB | Alta | Se simula. El ritmo real de escritura depende del teléfono |
| QA-08: retirar la tarjeta | Alta | El emulador no permite retirar una tarjeta como un teléfono. Se simula |
| QA-09 a): permiso retirado de verdad | Alta | Se simula. En el teléfono, desde Ajustes |
| QA-11: menos de 2 segundos | Alta | Se prueba que cede. El tiempo real depende del archivo que se esté leyendo |
| QA-13: permisos | Alta | El manifiesto se comprueba al compilar |
| QA-20: pista que suena, borrada | Media | Exige el motor real |
| QA-21: 30 minutos en reposo | Media | No cabe en el tope. Se simula |
