# Sonus

Reproductor de audio local para Android, sin red. Kotlin, Compose, Room, Media3 y Hilt. Producto, stack y avance: `README.md`.

## Gestión del proyecto

- **Para crear, planear o implementar una historia, usa el skill `sonus-flujo`** (`.claude/skills/sonus-flujo/SKILL.md`), también si se pide con un comando o agente del Método Ceiba. Reemplaza los workflows `crear-historia-usuario` y `dev-rapido`: no los cargues, ni sus pasos.
- **No se usan tablero, sprints, mediciones (COSMIC, PNF) ni estimaciones, y no se registran tiempos.** No preguntes por ellos ni los anotes como pendientes. El trabajo se ordena por épicas y releases en `docs/domain/stories/story_mapping_index.md`.
- **Las historias están en `docs/domain/stories/`.** `.ceiba-metodo/metodo-ceiba/config.yaml` apunta a `docs/stories`, que no existe: usa siempre la primera ruta.
- La documentación se escribe en español. El código y el KDoc, en inglés; los textos de la interfaz, en español en `strings.xml`.

## Documentación

Antes de buscar, crear o actualizar documentación, usa el skill `sonus-docs` (`.claude/skills/sonus-docs/SKILL.md`): dice qué contiene cada documento, cómo se organiza una historia y qué leer en cada tarea.

Los documentos de `docs/architecture/` y el SDD son largos. Busca primero el identificador (`US-020`, `RF-08`, `TRG-QUEUE-01`, `[F-3]`, `ADR-002`) y lee solo esa sección.

## Código

El proyecto Android está en `Sonus/`, dentro de la raíz del repositorio:

| Módulo | Contenido |
|---|---|
| `:app` | Navegación, inyección de dependencias y pruebas de arquitectura |
| `:core:domain` | Reglas, casos de uso y puertos. Sin Android |
| `:core:data` | Room, acceso a archivos y metadatos |
| `:core:ui` | Piezas de Compose que comparten varias pantallas. Solo depende de Compose |
| `:feature:library`, `:feature:player`, `:feature:settings` | Pantallas. Un `:feature` no puede usar otro ni `:core:data` |
| `:feature:playlists` | Sin código: las pantallas de playlists están en `:feature:library` |
| `:service:playback` | Motor de reproducción (Media3) |
| `:service:indexer` | Escaneo de la biblioteca |

- **Ignora `Sonus/core/domain/bin/` al buscar:** es una copia antigua del código que quedó en el repositorio. El código vigente está en `src/`.
- Las reglas de nombres, estilo, dependencias y pruebas están en `docs/architecture/coding-standards.md`.

## Compilar y probar

Usa el skill `sonus-herramientas`, no Gradle directamente: `JAVA_HOME` apunta a un JDK 1.7 que no sirve, y el script elige el JDK 17, formatea y resume los fallos.

```bash
python .claude/skills/sonus-herramientas/scripts/verificar.py            # lo afectado por los cambios
python .claude/skills/sonus-herramientas/scripts/verificar.py completo   # pruebas, lint, detekt, ktlint, arquitectura y APK
```

Para probar en el emulador usa `emulador.py`, del mismo skill, nunca `adb` ni guiones propios. Tiene un tope de 10 minutos por historia: lo que falte se anota para probarlo en un teléfono.

Cuando algo falle y se entienda la causa, regístralo con el skill `sonus-aprendizajes`.

## Reglas que no se rompen

- Sin red: ni permiso `INTERNET` ni telemetría.
- No se guardan datos de comportamiento del usuario.
- No se inventan metadatos: si faltan, se muestra "Sin …" y no se guarda.
- Eliminar un archivo de audio exige confirmación explícita.
