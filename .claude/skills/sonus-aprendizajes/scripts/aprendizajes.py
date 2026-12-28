"""Keeps the lessons learned while implementing stories.

Usage:
  python aprendizajes.py ver [area ...]   what nothing detects, so it has to be read. Without areas, all but `emulador`
  python aprendizajes.py ver --todo       everything, with the error and what detects it
  python aprendizajes.py buscar TEXTO
  python aprendizajes.py agregar --area AREA --error "qué pasó" --regla "qué hacer" [--control "qué lo detecta"]
  python aprendizajes.py repetir A-NNN [--regla "regla más clara"] [--control "qué lo detecta"]
  python aprendizajes.py quitar A-NNN --motivo "por qué ya no aplica"
"""

import argparse
import re
import sys
from pathlib import Path

FILE = Path(__file__).resolve().parents[1] / "aprendizajes.md"
AREAS = ("entorno", "emulador", "gradle", "dominio", "datos", "motor", "pantalla", "pruebas", "documentos")
ROW = re.compile(r"^\| (A-\d{3}) \| (\w+) \| (.*?) \| (.*?) \| (.*?) \| (\d+) \|$")

for stream in (sys.stdout, sys.stderr):
    stream.reconfigure(encoding="utf-8")


def load() -> tuple[str, list[list[str]]]:
    """What precedes the rows, and the rows."""
    lines = FILE.read_bytes().decode("utf-8").replace("\r\n", "\n").rstrip("\n").split("\n")
    rows = [list(match.groups()) for line in lines if (match := ROW.match(line))]
    header = [line for line in lines if not ROW.match(line)]
    if any(line.startswith("| A-") for line in header):
        raise SystemExit("ERROR: hay una fila mal formada en aprendizajes.md. Corrígela antes de seguir.")
    return "\n".join(header), rows


def save(header: str, rows: list[list[str]]) -> None:
    text = "\n".join([header, *("| " + " | ".join(row) + " |" for row in rows)]) + "\n"
    FILE.write_bytes(text.encode("utf-8"))


def cell(text: str) -> str:
    """A row is one line, and `|` would split it."""
    return " ".join(text.split()).replace("|", "/")


def words(text: str) -> set[str]:
    return {word for word in re.findall(r"\w+", text.lower()) if len(word) > 4}


def similar(rows: list[list[str]], text: str) -> list[list[str]]:
    wanted = words(text)
    return [row for row in rows if wanted and len(wanted & words(row[2] + " " + row[3])) / len(wanted) >= 0.5]


def is_detected(row: list[str]) -> bool:
    """A script tells it by itself, so nobody has to remember it."""
    return re.search(r"\b(verificar|revisar|emulador|movil|contexto|cerrar)\.py", row[4]) is not None


def show_rules(rows: list[list[str]]) -> None:
    for row in rows:
        print(f"{row[0]} [{row[1]}] {row[3]}")
    if not rows:
        print("Sin aprendizajes.")


def show(rows: list[list[str]]) -> None:
    for code, area, error, rule, control, times in rows:
        repeated = f" (ocurrió {times} veces)" if int(times) > 1 else ""
        print(f"{code} [{area}]{repeated} {rule}\n    Error: {error}\n    Lo detecta: {control}")
    if not rows:
        print("Sin aprendizajes.")


def main() -> int:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    see = commands.add_parser("ver")
    see.add_argument("areas", nargs="*", choices=[*AREAS, []])
    see.add_argument("--todo", action="store_true")
    commands.add_parser("buscar").add_argument("texto")
    add = commands.add_parser("agregar")
    add.add_argument("--area", required=True, choices=AREAS)
    add.add_argument("--error", required=True)
    add.add_argument("--regla", required=True)
    add.add_argument("--control", default="nada")
    add.add_argument("--forzar", action="store_true", help="agrega aunque haya uno parecido")
    repeat = commands.add_parser("repetir")
    repeat.add_argument("codigo")
    repeat.add_argument("--regla")
    repeat.add_argument("--control")
    remove = commands.add_parser("quitar")
    remove.add_argument("codigo")
    remove.add_argument("--motivo", required=True)
    args = parser.parse_args()
    header, rows = load()

    if args.command == "ver":
        if args.todo:
            show([row for row in rows if not args.areas or row[1] in args.areas])
            return 0
        chosen = [row for row in rows if (row[1] in args.areas if args.areas else row[1] != "emulador")]
        show_rules([row for row in chosen if not is_detected(row)])
        print(f"Los scripts detectan solos otros {sum(map(is_detected, chosen))}: no hace falta leerlos (ver --todo).")
    elif args.command == "buscar":
        text = args.texto.lower()
        show([row for row in rows if text in " ".join(row).lower()])
    elif args.command == "agregar":
        alike = similar(rows, args.error + " " + args.regla)
        if alike and not args.forzar:
            print("Ya hay aprendizajes parecidos. Usa 'repetir' si es el mismo, o --forzar si es otro:")
            show(alike)
            return 1
        code = f"A-{max((int(row[0][2:]) for row in rows), default=0) + 1:03d}"
        rows.append([code, args.area, cell(args.error), cell(args.regla), cell(args.control), "1"])
        save(header, rows)
        print(f"Agregado {code}.")
    elif args.command == "quitar":
        kept = [row for row in rows if row[0] != args.codigo.upper()]
        if len(kept) == len(rows):
            print(f"No existe {args.codigo}.")
            return 1
        save(header, kept)
        print(f"Quitado {args.codigo.upper()}: {args.motivo}")
    else:
        row = next((row for row in rows if row[0] == args.codigo.upper()), None)
        if row is None:
            print(f"No existe {args.codigo}.")
            return 1
        if row[4].startswith("nada") and not args.control:
            print(f"{row[0]} se repitió y nada lo detecta: otra nota no lo evitará. Conviértelo antes en una comprobación "
                  "de revisar.py, verificar.py o movil.py y nómbrala en --control. Si es imposible, di por qué: "
                  '--control "imposible: motivo".')
            return 1
        row[5] = str(int(row[5]) + 1)
        row[3] = cell(args.regla) if args.regla else row[3]
        row[4] = cell(args.control) if args.control else row[4]
        save(header, rows)
        print(f"{row[0]} ha ocurrido {row[5]} veces.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
