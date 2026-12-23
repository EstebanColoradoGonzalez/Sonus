"""Finds in the uncommitted code the breaches of the standards that Gradle does not report.

Usage: python revisar.py [US-NNN]   With a story, also checks its plan against its test cases.
"""

import re
import sys

from common import ROOT, changed_files, git, qa_cases, read, story_dir, story_id

MAX_LINE = 120
FUNCTION = re.compile(r"fun (?:<[^>]+> )?(?:[\w<>?.]+\.)?(\w+|`[^`]+`)\(")
MOVES_TIME = re.compile(r"\b(advanceUntilIdle|advanceTimeBy|runCurrent)\(")


def changed_lines(path: str, action: str) -> set[int] | None:
    """Numbers of the new or changed lines, or `None` when all of them are."""
    if action == "+":
        return None
    lines = set()
    for start, count in re.findall(r"(?m)^@@ -\S+ \+(\d+)(?:,(\d+))? @@", git("diff", "HEAD", "-U0", "--", path)):
        lines.update(range(int(start), int(start) + int(count or 1)))
    return lines


def functions(lines: list[str]) -> list[tuple[str, int, int]]:
    """Every function as (name, first line, last line), counting from zero, found by its indentation."""
    found = []
    for start, line in enumerate(lines):
        match = FUNCTION.search(line)
        if not match or line.lstrip().startswith(("*", "//")):
            continue
        indent = len(line) - len(line.lstrip())
        end = start
        for end in range(start + 1, len(lines)):
            text = lines[end]
            if text.strip() and len(text) - len(text.lstrip()) <= indent and not text.strip().startswith(")"):
                # A closing brace belongs to the function; anything else starts the next member.
                end = end if text.strip().startswith("}") else end - 1
                break
        found.append((match[1], start, end))
    return found


def check_test(lines: list[str]) -> list[tuple[int, str]]:
    problems = []
    members = functions(lines)
    # Helpers that make time go by are actions too, however innocent their name.
    acting = {name for name, start, end in members if not name.startswith("`")
              and MOVES_TIME.search("\n".join(lines[start:end + 1]))}
    acts = re.compile(r"\b(" + "|".join(["advanceUntilIdle", "advanceTimeBy", "runCurrent", *sorted(acting)]) + r")\b\s*[({]")
    for name, start, end in members:
        previous = "\n".join(lines[max(0, start - 3):start])
        if "@Test" not in previous:
            continue
        if name.startswith("`") and " when " not in name:
            problems.append((start, "§5.2 el nombre de la prueba no dice 'when <escenario>'"))
        # A test may need no Arrange, or join two phases in one comment, like `// Act + Assert`.
        phases = [(n, word) for n in range(start, end + 1) if "//" in lines[n]
                  for word in re.findall(r"\b(Arrange|Act|Assert)\b", lines[n].split("//", 1)[1])]
        names = [word for _, word in phases]
        if names not in (["Arrange", "Act", "Assert"], ["Act", "Assert"]):
            problems.append((start, f"§5.1 fases {', '.join(names) or 'ausentes'}; se espera Arrange, Act, Assert"))
            continue
        act, check = phases[-2][0], phases[-1][0]
        if act != check:
            problems += [(n, "§5.1 acción dentro de // Assert") for n in range(check + 1, end + 1) if acts.search(lines[n])]
    return problems


def check_kotlin(path: str, lines: list[str]) -> list[tuple[int, str]]:
    problems = [(n, f"§3.1 línea de {len(line)} caracteres") for n, line in enumerate(lines) if len(line) > MAX_LINE]
    for n, line in enumerate(lines):
        if re.search(r"\bif \(.*\bis OperationResult\.", line):
            problems.append((n, "§4.3 OperationResult se consume con 'when' exhaustivo"))
        if re.match(r"import .*\.\*$", line):
            problems.append((n, "§3.3 import con comodín"))
        if re.match(r"\s*(private |internal )?companion object", line):
            indent = len(line) - len(line.lstrip())
            for later in range(n + 1, len(lines)):
                text = lines[later]
                if len(text) - len(text.lstrip()) < indent and text.strip():
                    break
                if re.match(rf" {{{indent}}}(@Test|(override |private |internal |suspend )*(fun|val|var|class) )", text):
                    problems.append((later, "§3.2 miembro después del companion object"))
                    break
    if ("/src/test/" in path or "/src/androidTest/" in path) and path.endswith("Test.kt"):
        problems += check_test(lines)
    return problems


def mentioned_cases(text: str) -> set[str]:
    """Test cases named in [text], including the ones within a range like `QA-01 a QA-08`."""
    numbers = {int(number) for number in re.findall(r"QA-(\d+)", text)}
    for first, last in re.findall(r"QA-(\d+) a QA-(\d+)", text):
        numbers.update(range(int(first), int(last) + 1))
    return {f"QA-{number:02d}" for number in numbers}


def check_plan(story: str) -> list[str]:
    folder = story_dir(story)
    plan = folder / "refinamiento.md"
    if not plan.exists():
        return [f"{plan.name}: no existe"]
    mentioned = mentioned_cases(read(plan))
    return [
        f"refinamiento.md: {case} (prioridad {priority}) no tiene prueba ni motivo"
        for case, priority in qa_cases(folder).items()
        if case not in mentioned
    ]


def main() -> int:
    problems = []
    for path, action in changed_files().items():
        if action == "-" or not path.startswith("Sonus/"):
            continue
        if path.endswith("AndroidManifest.xml") and "android.permission.INTERNET" in read(ROOT / path):
            problems.append(f"{path}: declara el permiso INTERNET, prohibido")
        if path.endswith(".kt"):
            touched = changed_lines(path, action)
            for n, message in sorted(set(check_kotlin(path, read(ROOT / path).split("\n")))):
                if touched is None or n + 1 in touched:
                    problems.append(f"{path.removeprefix('Sonus/')}:{n + 1} {message}")
    if len(sys.argv) > 1:
        problems += check_plan(story_id(sys.argv[1]))
    print("\n".join(problems) or "Sin hallazgos.")
    return 1 if problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
