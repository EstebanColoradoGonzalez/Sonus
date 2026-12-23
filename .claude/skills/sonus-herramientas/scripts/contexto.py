"""Shows what has to be read to plan a story: its state and the code of the most similar one.

Usage: python contexto.py US-NNN [--analoga US-NNN] [--lote N]
Without --lote, lists the files. With it, prints their content in parts that fit in one tool result.
"""

import argparse
import re

from common import IMPLEMENTED, ROOT, git, is_ours, map_entries, read, story_dir, story_id

# The Bash tool cuts the output at 30,000 characters.
MAX_BATCH = 28_000


def files_of(story: str) -> list[str]:
    """Files of every commit of the story: some needed more than one."""
    files = {}
    for commit in git("log", "--reverse", "--format=%H", f"--grep=^feat: {story} ").split():
        for path in git("show", "--name-only", "--no-renames", "--format=", "-z", commit).split("\0"):
            if path.startswith("Sonus/") and is_ours(path) and (ROOT / path).is_file():
                files[path] = None
    return list(files)


def content(path: str) -> str:
    """The imports only matter when writing, and by then the file is read anyway."""
    return re.sub(r"(?m)^(package|import) .*\n", "", read(ROOT / path)).strip()


def batches(paths: list[str]) -> list[str]:
    parts = [""]
    for path in paths:
        for line in f"=== {path}\n{content(path)}\n".splitlines(keepends=True):
            if len(parts[-1]) + len(line) > MAX_BATCH:
                parts.append(f"=== {path} (continúa)\n")
            parts[-1] += line
    return parts


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("historia")
    parser.add_argument("--analoga")
    parser.add_argument("--lote", type=int)
    args = parser.parse_args()
    story = story_id(args.historia)
    folder = story_dir(story)
    done = [entry[1] for entry in map_entries() if entry[2] == IMPLEMENTED and entry[1] != story]
    similar = story_id(args.analoga) if args.analoga else done[-1]
    paths = files_of(similar)
    sources = [path for path in paths if "/src/main/" in path and path.endswith((".kt", ".xml"))]
    parts = batches(sources)
    if args.lote:
        if not 1 <= args.lote <= len(parts):
            print(f"Hay {len(parts)} lotes.")
            return 1
        print(parts[args.lote - 1])
        return 0

    status = re.search(r"(?m)^estado: ['\"]?([^'\"\n]+)", read(folder / "index.md"))
    log = folder / "cambios.md"
    is_approved = log.exists() and bool(re.search(r"(?i)el PO aprob", read(log)))
    print(f"{story}: {status[1] if status else '?'} | aprobada por el PO: {'sí' if is_approved else 'NO CONSTA'}")
    print(f"Carpeta: {folder.relative_to(ROOT).as_posix()}")
    for file in sorted(folder.iterdir()):
        if file.is_file():
            print(f"  {file.name} ({file.stat().st_size // 1024 + 1} KB)")
    print(f"\nAnáloga: {similar}, {story_dir(similar).relative_to(ROOT).as_posix()}")
    if not paths:
        print("  Sin commit 'feat: US-NNN …': busca su código a mano.")
        return 0
    print(f"Código principal: {len(sources)} archivos en {len(parts)} lotes (--lote 1 a {len(parts)}):")
    print("\n".join(f"  {path.removeprefix('Sonus/')}" for path in sources))
    print("Pruebas (léelas solo si las vas a ampliar o imitar):")
    for path in paths:
        if path not in sources and path.endswith(".kt"):
            print(f"  {path.removeprefix('Sonus/')} ({(ROOT / path).stat().st_size // 1024 + 1} KB)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
