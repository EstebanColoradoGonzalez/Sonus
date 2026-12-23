"""Closes a story: status in index.md and the map, a row in cambios.md and the progress in README.md.

Usage: python cerrar.py US-NNN --nota "texto de cambios.md" [--simular]
Refuses unless the plan is done, dev-record.md is complete and the current code passed `verificar.py completo`.
"""

import argparse
import datetime
import re
from pathlib import Path

from common import (
    IMPLEMENTED, PLACEHOLDER, ROOT, STORY_MAP, fail, map_entries, read, story_dir, story_id, verified_tests, write,
)

README = ROOT / "README.md"


def pending_work(folder: Path) -> list[str]:
    problems = []
    plan = folder / "refinamiento.md"
    if not plan.exists():
        problems.append("falta refinamiento.md")
    else:
        problems += [f"tarea sin terminar: {task}" for task in re.findall(r"(?m)^- \[ \] (.{1,80})", read(plan))]
    record = folder / "dev-record.md"
    if not record.exists():
        problems.append("falta dev-record.md (registro.py lo crea)")
    elif PLACEHOLDER in read(record):
        problems.append(f"dev-record.md tiene {read(record).count(PLACEHOLDER)} huecos '{PLACEHOLDER}…>>' sin completar")
    if verified_tests() is None:
        problems.append("el código actual no ha pasado 'verificar.py completo'")
    return problems


def replace_once(text: str, pattern: str, replacement, where: str) -> str:
    result, count = re.subn(pattern, replacement, text, flags=re.MULTILINE)
    if count != 1:
        fail(f"{where}: se esperaba una coincidencia y hay {count}. No se escribió nada.")
    return result


def ranges(stories: list[str]) -> str:
    """`US-013 a US-022`, or a list when some are missing in between."""
    numbers = sorted(int(story[3:]) for story in stories)
    runs: list[list[int]] = []
    for number in numbers:
        if runs and number == runs[-1][-1] + 1:
            runs[-1].append(number)
        else:
            runs.append([number])
    names = [f"US-{run[0]:03d}" + (f" a US-{run[-1]:03d}" if len(run) > 1 else "") for run in runs]
    return ", ".join(names) or "—"


def updated_index(folder: Path, today: str) -> str:
    text = replace_once(read(folder / "index.md"), r"^estado: .*$", f'estado: "{IMPLEMENTED}"', "index.md, estado")
    for phase in ("Refinamiento Técnico", "Desarrollo"):
        text = replace_once(
            text,
            rf"^\| {phase} \| [^|]*\| *([^|\n]*?) *\|",
            lambda match: f"| {phase} | ✅ Completada | {match[1] or today} |",
            f"index.md, {phase}",
        )
    return text


def updated_readme(story: str) -> str:
    entries = [(epic, name, IMPLEMENTED if name == story else status) for epic, name, status in map_entries()]
    done = [name for _, name, status in entries if status == IMPLEMENTED]
    text = replace_once(
        read(README),
        r"Hay \d+ de \d+ historias implementadas \([^)]*\)",
        f"Hay {len(done)} de {len(entries)} historias implementadas ({ranges(done)})",
        "README.md, avance",
    )
    epic = next(epic for epic, name, _ in entries if name == story)
    own = [(name, status) for owner, name, status in entries if owner == epic]
    finished = ranges([name for name, status in own if status == IMPLEMENTED])
    pending = ranges([name for name, status in own if status != IMPLEMENTED])
    return replace_once(
        text, rf"^\| ({epic} [^|]*?) \| [^|]* \| [^|]* \|$", rf"| \1 | {finished} | {pending} |", f"README.md, {epic}",
    )


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--nota", required=True)
    parser.add_argument("--simular", action="store_true")
    args = parser.parse_args()
    if "|" in args.nota or "\n" in args.nota:
        fail("La nota es una celda de tabla: sin '|' ni saltos de línea.")
    story = story_id(args.historia)
    folder = story_dir(story)
    if problems := pending_work(folder):
        print("No se puede cerrar:\n" + "\n".join(f"  - {problem}" for problem in problems))
        return 1

    today = str(datetime.date.today())
    log = folder / "cambios.md"
    row = f"| {today} | Desarrollo | {args.nota.strip()} | esteban.colorado (Developer) |"
    history = read(log).rstrip("\n")
    # Everything is computed before writing, so a mismatch leaves no file half updated.
    outputs = {
        folder / "index.md": updated_index(folder, today),
        STORY_MAP: replace_once(
            read(STORY_MAP),
            rf"^(- \*\*\[{story}\]\*\*.*\*\*Estado:\*\* )`[^`]+`",
            rf"\1`{IMPLEMENTED}`",
            f"mapa, {story}",
        ),
        README: updated_readme(story),
        log: (history if row in history else f"{history}\n{row}") + "\n",
    }
    for path, text in outputs.items():
        has_changed = text != read(path)
        if has_changed and not args.simular:
            write(path, text)
        print(f"{'cambia' if has_changed else 'igual '}  {path.relative_to(ROOT).as_posix()}")
    print("Simulación: no se escribió nada." if args.simular else f"{story} queda en '{IMPLEMENTED}'.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
