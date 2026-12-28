# Dev Agent Record — Historia #042: Elegir el número de pista viendo los que ya usa el álbum

**Fecha:** 2026-12-28 | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** "Editar información" muestra las demás pistas del álbum escrito con su número, ofrece el primer número libre y avisa si el escrito se repite. Sigue lo que se escribe en "Álbum" y "Artista" sin guardarlo.
- **Cobertura de QA:** 17/18 con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | QA-14 | Media | Exige un teléfono real con 5000 pistas y grabar la pantalla. La espera al escribir es de 250 ms; no se midió el total |

- **Cobertura parcial:** las pruebas comprueban las reglas y el estado del formulario, no los textos en pantalla. De QA-02, QA-03 y QA-05 no se probó guardar de verdad en el archivo y volver a abrir el formulario: guardar no cambió y lo cubre US-031. De QA-16 falta el anuncio del lector, y de QA-18, tocar una fila (no lleva ninguna acción).
- **Emulador (Android 15, versión de depuración):** la lista, el texto de apoyo, el aviso y "Usar el 3" (QA-01 a QA-03, sin guardar); otro álbum y álbum nuevo (QA-04 y QA-05, sin guardar); y la lista desplegada que se conserva al girar (QA-16). Se usaron pistas cuyo archivo no existe, así que el formulario mostró los datos de la biblioteca y no los de un archivo.
- **Verificación:** `verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; 1228 pruebas unitarias, 0 fallos.
- **Pruebas instrumentadas:** 172 ejecutadas, sin fallos nuevos, incluidas las 5 de esta historia. Fallan 2 que ya fallaban antes.
- **Por probar en un dispositivo, en este orden:** QA-14; QA-02 y QA-05 guardando en un MP3 real; QA-16 con el lector de pantalla.

## Cambios en comportamiento existente

- "Número de pista" lleva el texto "Su lugar en el álbum" siempre que hay un álbum escrito y la biblioteca se puede leer.
- "Ver las N pistas" dibuja todas las filas a la vez (interpretación aprobada). Con cientos de pistas en un álbum puede notarse.

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
| ~ | `core/data (main)`: `CatalogBrowseDao.kt`, `CatalogBrowseRepositoryImpl.kt` | Consulta por nombre y artista, y su fallo como valor |
| + | `core/data (pruebas)`: `AlbumNumbersTest.kt`, `CatalogBrowseRepositoryImplTest.kt` | Mismo álbum, orden, disponibilidad, cambios de la biblioteca y fallo de lectura |
| + | `core/domain (main)`: `AlbumKey.kt`, `AlbumNumbering.kt`, `AlbumTrackNumber.kt`, `ObserveAlbumNumberingUseCase.kt` | Álbum del formulario, número libre, repetidos y caso de uso |
| ~ | `core/domain (main)`: `TagRules.kt`, `CatalogBrowseRepository.kt` | Límite del número compartido y consulta nueva del puerto |
| + | `core/domain (pruebas)`: `AlbumTrackNumberBuilder.kt`, `AlbumKeyTest.kt`, `AlbumNumberingTest.kt`, `ObserveAlbumNumberingUseCaseTest.kt` | Reglas y su *builder* |
| ~ | `core/domain (pruebas)`: `FakeCatalogBrowseRepository.kt` | Consulta nueva en el doble |
| + | `feature/library (main)`: `AlbumNumberingSection.kt` | Lista, botones y aviso |
| ~ | `feature/library (main)`: `EditTrackCommand.kt`, `EditTrackFields.kt`, `EditTrackUiState.kt`, `EditTrackViewModel.kt`, `strings.xml` | Estado, espera al escribir, texto de apoyo y textos |
| + | `feature/library (pruebas)`: `AlbumTrackNumberBuilder.kt`, `EditTrackViewModelAlbumTest.kt` | Ayuda completa en el formulario, y su *builder* |
| ~ | `feature/library (pruebas)`: `EditTrackViewModelTest.kt` | Dependencia nueva del `ViewModel` |
| ~ | Documentos y configuración: `README.md`, `docs/architecture/architecture_blueprint.md`, `docs/architecture/interfaces_contract.md` | Contratos, casos de uso, trazabilidad y resumen |

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| Funciones privadas antes de `onCommand` (§3.2) | `EditTrackViewModel.kt` | Corregido |
| Objetos de dominio construidos a mano (§5.3) | `AlbumNumbersTest.kt` | Corregido: compara número y título |
| *Builder* repetido en dos módulos (§5.3) | `AlbumTrackNumberBuilder.kt` | Se mantiene: el proyecto no tiene un *source set* de pruebas compartido, y otros *builders* están igual |
| Clases de prueba que no se llaman como la clase probada, y nombres sin *backticks* en `androidTest` (§5.2) | `AlbumNumbersTest.kt`, `EditTrackViewModelAlbumTest.kt` | Se mantiene: hay precedentes, y con `minSdk` 26 no se admiten espacios en los nombres de `androidTest` |
| Flujos comprobados sin Turbine (§5.1) | Pruebas nuevas | Se mantiene, como en las pruebas análogas |
| `DomainError` sin pasar por un `ErrorMapper` (§4.3) | `CatalogBrowseRepositoryImpl.kt` | Se mantiene: esa clase no existe, y `SettingsRepositoryImpl` hace lo mismo |

**Revisar primero:** `EditTrackViewModel.kt` y `EditTrackUiState.kt`, donde se decide si la lista es la del álbum escrito. `CatalogBrowseRepository` tiene una operación nueva. No hay migración de datos.
