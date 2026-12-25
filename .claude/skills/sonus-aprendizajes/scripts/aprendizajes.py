"""Keeps the lessons learned while implementing stories.

Usage:
  python aprendizajes.py ver [area ...]   (without areas, all but `emulador`)
  python aprendizajes.py buscar TEXTO
  python aprendizajes.py agregar --area AREA --error "qué pasó" --regla "qué hacer" [--control "qué lo detecta"]
  python aprendizajes.py repetir A-NNN [--regla "regla más clara"] [--control "qué lo detecta"]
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


def show(rows: list[list[str]]) -> None:
    for code, area, error, rule, control, times in rows:
        repeated = f" (ocurrió {times} veces)" if int(times) > 1 else ""
        print(f"{code} [{area}]{repeated} {rule}\n    Error: {error}\n    Lo detecta: {control}")
    if not rows:
        print("Sin aprendizajes.")


def main() -> int:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("ver").add_argument("areas", nargs="*", choices=[*AREAS, []])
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
    args = parser.parse_args()
    header, rows = load()

    if args.command == "ver":
        show([row for row in rows if (row[1] in args.areas if args.areas else row[1] != "emulador")])
        if not args.areas:
            hidden = sum(row[1] == "emulador" for row in rows)
            print(f"Hay {hidden} más del emulador. Antes de usarlo, ejecuta: ver emulador")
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
    else:
        row = next((row for row in rows if row[0] == args.codigo.upper()), None)
        if row is None:
            print(f"No existe {args.codigo}.")
            return 1
        row[5] = str(int(row[5]) + 1)
        row[3] = cell(args.regla) if args.regla else row[3]
        row[4] = cell(args.control) if args.control else row[4]
        save(header, rows)
        print(f"{row[0]} ha ocurrido {row[5]} veces.")
        if row[4] == "nada":
            print("Se repitió y nada lo detecta: conviértelo en una comprobación de revisar.py o verificar.py.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
