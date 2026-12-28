# Refinamiento Técnico — Historia #042: Elegir el número de pista viendo los que ya usa el álbum

**Autor:** esteban.colorado (Developer) | **Fecha:** 2026-12-28

**Función análoga:** US-031, `EditTrackViewModel` y `EditTrackFields` (el formulario que se amplía). US-010: `LibraryViewModel` (consulta observada con espera al escribir) y `CatalogBrowseDao.browseAlbumTracks` (orden dentro del álbum). US-039: `SettingsRepositoryImpl.observeTheme` (fallo de lectura como valor).

No cambia el esquema de Room, ni se agregan permisos o dependencias.

## Decisiones de diseño

1. **Consulta propia por nombre de álbum y de artista,** con comparación exacta. Los índices únicos de `album` y `artist` ya la cubren. Sin artista equivale al nombre vacío del centinela, sin tratarlo aparte.
2. **El número libre y los repetidos se calculan en el dominio** (`AlbumNumbering`), no en SQL ni en la pantalla.
3. **El resultado lleva el álbum y el artista a los que pertenece.** Si no son los escritos, la lista es la anterior: se muestra sin aviso y con el botón desactivado. Se deduce al comparar, sin un indicador que pueda quedar desfasado.
4. **Espera de 250 ms al escribir,** dentro del rango de `interfaces_contract.md` §4.1; deja 250 ms para consultar y dibujar. Al abrir el formulario y al vaciar el álbum no se espera.
5. **La consulta no se lanza** sin álbum escrito ni con un formato no editable.
6. **Un fallo de lectura llega como valor** (`StorageIo`) y oculta la ayuda. Se vuelve a intentar al cambiar el álbum o el artista.
7. **Si la lista está desplegada se guarda en el `ViewModel`,** que sobrevive al giro. Se pliega al llegar la lista de otro álbum, no cuando cambia la del mismo.

## Interpretaciones a confirmar

1. **Si falla la lectura, tampoco se ve "Su lugar en el álbum".** La historia dice que el formulario "funciona como hoy".
2. **Al desplegar la lista se dibujan todas las filas a la vez,** porque el formulario es una sola página que se desplaza. Con cientos de pistas en un mismo álbum, desplegarla puede notarse; plegada, no.

## Reutilización

| Componente | Se reutiliza o se crea | Motivo |
|---|---|---|
| `TagField.normalize`, `TagField.isValid` | Se reutilizan | Quitar espacios y ceros, y validar el número (RN-01, RN-06) |
| `CatalogBrowseRepository`, `CatalogBrowseDao` | Se amplían con `albumNumbers` | Es el puerto de lectura de la biblioteca |
| `EditTrackViewModel`, `EditTrackUiState`, `EditTrackCommand`, `EditTrackFields` | Se amplían | Es el mismo formulario |
| `library_no_title` | Se reutiliza | "Sin título" |
| `AlbumTrackNumber`, `AlbumNumbering`, `ObserveAlbumNumberingUseCase` | Se crean | Reglas RN-01 a RN-06 |
| `AlbumNumberingSection` | Se crea | Lista y botones; `EditTrackFields.kt` ya es largo |

## Estándares aplicables

| Regla | Sección | Aplica a |
|---|---|---|
| Código y KDoc en inglés; textos en `strings.xml`; un tipo público por archivo | §2.1, §2.4 | Todas |
| Sufijo `UseCase`; el `ViewModel` solo usa casos de uso; `:feature` no usa `:core:data` | §2.3, §4.1 | T1 a T4 |
| Estado inmutable; `when` exhaustivo | §4.2 | T3 |
| Errores como valores, capturados solo en datos | §4.3 | T2 |
| 3A, un comportamiento por prueba, *builders* y *fakes*; DAO en `androidTest` | §5 | T5 a T7 |

## Tareas

**Código**

- [x] T1: pistas de un álbum con su número, número libre, repetidos y caso de uso — `AlbumTrackNumber.kt`, `AlbumNumbering.kt`, `ObserveAlbumNumberingUseCase.kt`, `CatalogBrowseRepository.kt`
- [x] T2: consulta por nombre y artista, y su fallo como valor — `CatalogBrowseDao.kt`, `CatalogBrowseRepositoryImpl.kt`
- [x] T3: estado, espera, lista anterior, número libre y plegado — `EditTrackCommand.kt`, `EditTrackUiState.kt`, `EditTrackViewModel.kt`
- [x] T4: texto de apoyo, aviso, lista y botones — `EditTrackFields.kt`, `AlbumNumberingSection.kt`, `strings.xml`

**Pruebas**

- [x] T5: dominio — número libre y límites, repetidos, ceros delante, espacios y exclusión de la pista editada (cubre: QA-02, QA-03, QA-09, QA-11, QA-12)
- [x] T6: datos, instrumentadas — mismo álbum, orden, sin definir, no reproducibles, ausentes, sin artista, sin título y cambios de la biblioteca; y en la JVM, el fallo de lectura (cubre: QA-01, QA-04, QA-09, QA-10, QA-13, QA-18)
- [x] T7: formulario — usar el número, aviso al abrir y al escribir, cambio de álbum, álbum nuevo, sin álbum, formato no editable, más de cinco pistas, cambio sin perder lo escrito, guardado en curso, consulta retenida y fallo (cubre: QA-01 a QA-08, QA-12, QA-13, QA-15, QA-16, QA-17, QA-18)
- [x] T8: recorrido en el emulador — lo que dibuja el formulario en QA-01 a QA-05, y el giro de QA-16

**Documentos**

- [x] T9: las diferencias que enumera `historia.md` — `interfaces_contract.md` (`TRG-META-01`, `TRG-NAV-01`, §4.1), `architecture_blueprint.md`, `README.md`

## Lo que no se puede automatizar

Los casos de prioridad Alta tienen prueba de sus reglas. Los textos en pantalla se comprueban en el emulador (T8).

| Caso | Prioridad | Motivo |
|---|---|---|
| QA-14: rapidez con 5000 pistas | Media | Exige un teléfono real y grabar la pantalla |
| QA-16: anuncio del lector de pantalla | Baja | Exige oír el lector. El plegado sí tiene prueba |
| QA-18: tocar una fila no hace nada | Baja | Es de pantalla: las filas no llevan ninguna acción |
