---
name: sonus-docs
description: "Mapa de la documentación de Sonus y convenciones de sus historias de usuario. Úsalo antes de buscar, leer, crear o actualizar documentación del proyecto: historias (US-NNN), mapa de historias, requerimientos (RF/RNF), definición del sistema, arquitectura, contrato de interfaces (TRG-*), modelo de dominio ([F-n]), ADR o estándares. Para crear, planear o implementar una historia, usa además el skill sonus-flujo."
---

# Documentación de Sonus

No se usan tablero, sprints, mediciones ni estimaciones. La planificación se hace por épicas y releases, en el mapa de historias. Los pasos para crear e implementar una historia están en el skill `sonus-flujo`.

## Dónde está cada cosa

Todo está en `docs/`.

| Documento | Responde a | Cómo buscar |
|---|---|---|
| `domain/definition/system_definition_document.md` (SDD) | Por qué existe el sistema, límites, entidades e invariantes. Fuente de verdad del negocio | `Invariante N`, `§3.2` |
| `domain/definition/requirements_specification.md` | Qué debe hacer. Es corto e incluye el glosario | `RF-NN`, `RNF-NN` |
| `domain/stories/story_mapping_index.md` | Épicas, lista y estado de las historias, restricciones comunes y releases | `US-NNN`, `EPIC-NN`, `CT-NN` |
| `domain/stories/US-NNN-*/` | El detalle de una historia | Ver abajo |
| `architecture/architecture_blueprint.md` | Contenedores, componentes, trazabilidad y decisiones | `C-NN`, `ADR-NNN`, nombre de la clase |
| `architecture/domain_and_state_model.md` | Entidades, relaciones, enumeraciones y máquinas de estado (§5) | `[F-n]`, nombre de la entidad |
| `architecture/interfaces_contract.md` | Órdenes, eventos, errores y tiempos | `TRG-*`, `ERR_*` |
| `architecture/coding-standards.md` | Nombres, estilo, dependencias y pruebas | Número de sección |

No existe `docs/architecture/index.md`, aunque el Método Ceiba lo espera: usa esta tabla en su lugar. Tampoco existe `docs/cosmic/`, porque el proyecto no hace mediciones.

**Si dos documentos se contradicen:** en negocio manda el SDD. Las historias pueden fijar decisiones más recientes del PO que cambian los documentos técnicos: están en su sección "Diferencias con los documentos técnicos". Si la contradicción no está resuelta ahí, señálala; no elijas en silencio.

## Cómo se organiza una historia

Carpeta `docs/domain/stories/US-NNN-slug-en-kebab-case/`. De US-007 a US-013 se usó `_` en el nombre; no las renombres.

| Archivo | Contenido | Se escribe al |
|---|---|---|
| `index.md` | Estado, fases y metadatos | Crear; cada fase lo actualiza |
| `historia.md` | Narrativa, escenarios, reglas (RN-NN), interfaz, alcance y diferencias con los documentos técnicos | Crear |
| `NNN.preview.txt` | Boceto de la interfaz | Crear |
| `qa.md` | Casos de prueba (QA-NN) | Crear |
| `especificacion.md` | Notas técnicas del equipo, si las hay. Con solo el texto de ayuda, no aporta nada | Crear |
| `refinamiento.md` | Plan técnico, decisiones de diseño y tareas | Desarrollar |
| `dev-record.md` | Qué se construyó, archivos tocados, qué quedó sin probar y avisos para otras historias | Desarrollar |
| `cambios.md` | Registro cronológico | Todas las fases |

Las historias anteriores a US-015 no tienen `qa.md` ni `especificacion.md`, y su boceto, si existe, es `US-NNN.preview.md` o `NNN.preview.md`.

Hasta US-020, el `index.md` y otros archivos traen campos, filas y secciones de medición, tablero y tiempos, y algunas carpetas tienen `.medicion/`. Ya no se usan: ignóralos y no los copies.

**Estados:** `Todo` (solo en el mapa) → `Borrador (PO)` → `Lista para Revisión` (implementada). El estado está en el `index.md` de la historia y en el mapa: cámbialo en los dos.

**Autor de las historias:** "Esteban Colorado González", no el `user_name` de la configuración.

## Qué leer según la tarea

| Tarea | Leer | Evitar |
|---|---|---|
| Crear una historia | Su línea en el mapa, las secciones relacionadas de los cinco documentos base (SDD, requerimientos, modelo de dominio, contrato y blueprint), `historia.md` y `dev-record.md` de las historias relacionadas, y el código. El detalle y el formato, en `sonus-flujo` | Leer todas las historias, o quedarse solo con el mapa |
| Saber qué ya existe | "Qué existe hoy en el código" de la historia más reciente del área, y después el código | Fiarse solo del contrato: describe también lo que falta construir |
| Implementar una historia | Su `historia.md` y `qa.md`, los estándares, y `refinamiento.md` y `dev-record.md` de la historia más parecida | Leer el blueprint completo |
| Entender por qué algo es así | `refinamiento.md` y `dev-record.md` de la historia que lo construyó | - |

## Qué actualizar

- **Al crear una historia:** su ruta y estado en `story_mapping_index.md`.
- **Al implementarla:** el estado en `index.md` y en el mapa, los documentos de `architecture/` que cambien según "Diferencias con los documentos técnicos", y el avance en `README.md`.
- **Siempre:** una fila en el `cambios.md` de la historia.
