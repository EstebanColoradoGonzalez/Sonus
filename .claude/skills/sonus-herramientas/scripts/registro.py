"""Writes the skeleton of dev-record.md with what the repository already knows.

Usage: python registro.py US-NNN [--imprimir]   --imprimir shows it without writing, to update an existing one.
"""

import argparse
import datetime
from collections import defaultdict

from common import PLACEHOLDER, ROOT, changed_files, module_of, qa_cases, story_dir, story_id, verified_tests


def file_list() -> str:
    """Changed files by module, kind and action. What each group is for has to be told by whoever wrote it."""
    groups = defaultdict(list)
    for path, action in changed_files().items():
        module = module_of(path)
        if module is None:
            if path.startswith(("docs/architecture/", "Sonus/")) or path == "README.md":
                groups[("~ documentos y configuración", action)].append(path)
            continue
        kind = "main" if "/src/main/" in path else "pruebas"
        groups[(f"{module} ({kind})", action)].append(path.rsplit("/", 1)[-1])
    rows = [
        f"| {action} | `{group}`: {', '.join(f'`{name}`' for name in names)} | {PLACEHOLDER}descripción>> |"
        for (group, action), names in sorted(groups.items())
    ]
    return "\n".join(rows).replace("`~ documentos y configuración`", "Documentos y configuración")


def skeleton(story: str) -> str:
    folder = story_dir(story)
    title = (folder / "index.md").read_text(encoding="utf-8").split('title: "', 1)[-1].split('"', 1)[0]
    cases = qa_cases(folder)
    total = verified_tests()
    verification = (
        f"`verificar.py completo` (pruebas, ktlint, detekt, lint, arquitectura y APK) en verde; {total} pruebas "
        "unitarias, 0 fallos."
        if total is not None
        else f"{PLACEHOLDER}el código actual no ha pasado verificar.py completo>>"
    )
    return f"""# Dev Agent Record — Historia #{story[3:]}: {title}

**Fecha:** {datetime.date.today()} | **Autor:** esteban.colorado (Developer)

## Completion Notes

- **Qué se construyó:** {PLACEHOLDER}qué hace ahora la aplicación>>
- **Cobertura de QA:** {PLACEHOLDER}N>>/{len(cases)} con pruebas automatizadas de las reglas. Pendientes:

  | Caso | Prioridad | Motivo |
  |---|---|---|
  | {PLACEHOLDER}QA-NN>> | {PLACEHOLDER}prioridad>> | {PLACEHOLDER}motivo>> |

- **Cobertura parcial:** {PLACEHOLDER}qué parte de cada caso no se prueba>>
- **Verificación:** {verification}
- **Sin ejecutar:** {PLACEHOLDER}pruebas instrumentadas y lo que exige un dispositivo>>
- **Por probar en un dispositivo, en este orden:** {PLACEHOLDER}pasos>>

## Cambios en comportamiento existente

{PLACEHOLDER}cambios y avisos para otras historias, o quita la sección>>

## File List

Rutas relativas a `Sonus/`.

| Acción | Archivos | Descripción |
|---|---|---|
{file_list()}

## Revisión del diff

Revisión propia y revisor de estándares independiente.

| Hallazgo | Archivo | Resultado |
|---|---|---|
| {PLACEHOLDER}hallazgo>> | {PLACEHOLDER}archivo>> | {PLACEHOLDER}resultado>> |

**Revisar primero:** {PLACEHOLDER}qué debe mirar antes una persona>>
"""


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--imprimir", action="store_true")
    args = parser.parse_args()
    story = story_id(args.historia)
    target = story_dir(story) / "dev-record.md"
    if args.imprimir:
        print(skeleton(story))
        return 0
    if target.exists():
        print("dev-record.md ya existe y no se sobrescribe. Usa --imprimir para ver los datos actuales.")
        return 1
    target.write_bytes(skeleton(story).encode("utf-8"))
    print(f"Creado {target.relative_to(ROOT).as_posix()}. Completa cada '{PLACEHOLDER}…>>'.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
