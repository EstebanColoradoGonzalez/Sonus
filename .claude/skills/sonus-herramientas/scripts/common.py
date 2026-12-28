"""Shared helpers of the Sonus scripts. Standard library only."""

import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
PROJECT = ROOT / "Sonus"
STORIES = ROOT / "docs" / "domain" / "stories"
STORY_MAP = STORIES / "story_mapping_index.md"
STATE_DIR = PROJECT / "build" / "sonus"  # Ignored by git.
STAMP = STATE_DIR / "verified.json"
IMPLEMENTED = "Lista para Revisión"
PLACEHOLDER = "<<"

# Windows consoles default to a legacy code page.
for stream in (sys.stdout, sys.stderr):
    stream.reconfigure(encoding="utf-8")


def stay_awake() -> None:
    """Asks Windows not to sleep from inactivity until this process ends. It changes no setting, and the screen may
    still turn off. On battery, Windows only grants it for some minutes."""
    if sys.platform == "win32":
        import ctypes

        continuous, system_required = 0x80000000, 0x00000001
        ctypes.windll.kernel32.SetThreadExecutionState(continuous | system_required)


def fail(message: str) -> None:
    print(f"ERROR: {message}")
    raise SystemExit(1)


def git(*args: str) -> str:
    result = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, encoding="utf-8", check=False)
    if result.returncode != 0:
        fail(f"git {' '.join(args)}: {result.stderr.strip()}")
    return result.stdout


def is_ours(path: str) -> bool:
    """The IDE keeps a stale copy of the code in core/domain/bin."""
    return "/bin/" not in path


def changed_files() -> dict[str, str]:
    """Uncommitted files from the root of the repository: `+` added, `~` modified, `-` deleted."""
    changes = {}
    fields = git("diff", "HEAD", "--no-renames", "--name-status", "-z").split("\0")
    for status, path in zip(fields[::2], fields[1::2]):
        changes[path] = {"A": "+", "D": "-"}.get(status, "~")
    for path in git("ls-files", "--others", "--exclude-standard", "-z").split("\0"):
        if path:
            changes[path] = "+"
    return {path: action for path, action in sorted(changes.items()) if is_ours(path)}


def modules() -> list[str]:
    """Gradle modules, as `core/domain`."""
    settings = (PROJECT / "settings.gradle.kts").read_text(encoding="utf-8")
    return [name.replace(":", "/") for name in re.findall(r'include\(":([^"]+)"\)', settings)]


def module_of(path: str) -> str | None:
    return next((module for module in modules() if path.startswith(f"Sonus/{module}/")), None)


def gradle_path(module: str) -> str:
    return ":" + module.replace("/", ":")


def fingerprint() -> str:
    """Identifies the exact code of the Android project, committed or not."""
    digest = hashlib.sha256()
    listed = git("ls-files", "--cached", "--others", "--exclude-standard", "-z", "--", "Sonus").split("\0")
    for path in sorted(set(filter(None, listed))):
        file = ROOT / path
        if is_ours(path) and file.is_file():
            digest.update(path.encode())
            # The same code whatever the line endings git checks out.
            digest.update(file.read_bytes().replace(b"\r\n", b"\n"))
    return digest.hexdigest()


def verified_tests() -> int | None:
    """Unit tests that passed with exactly the current code, or `None` if it has not been fully verified."""
    stamp = json.loads(STAMP.read_text(encoding="utf-8")) if STAMP.exists() else {}
    return stamp["tests"] if stamp.get("fingerprint") == fingerprint() else None


def read(path: Path) -> str:
    return path.read_bytes().decode("utf-8").replace("\r\n", "\n")


def write(path: Path, text: str) -> None:
    """Keeps the line endings the file already has."""
    if path.exists() and b"\r\n" in path.read_bytes():
        text = text.replace("\n", "\r\n")
    path.write_bytes(text.encode("utf-8"))


def story_id(text: str) -> str:
    match = re.fullmatch(r"(?:US-)?(\d{1,3})", text.strip(), re.IGNORECASE)
    if not match:
        fail(f"'{text}' no es una historia. Usa US-NNN.")
    return f"US-{int(match[1]):03d}"


def story_dir(story: str) -> Path:
    found = [path for path in STORIES.glob(f"{story}[-_]*") if path.is_dir()]
    if len(found) != 1:
        fail(f"Se esperaba una carpeta para {story} y hay {len(found)}.")
    return found[0]


def map_entries() -> list[tuple[str, str, str]]:
    """Every story of the map in its order, as (epic, story, status)."""
    entries = []
    epic = ""
    for line in read(STORY_MAP).splitlines():
        if heading := re.match(r"###? \[(EPIC-\d+)\]", line):
            epic = heading[1]
        elif entry := re.match(r"- \*\*\[(US-\d+)\]\*\*.*\*\*Estado:\*\* `([^`]+)`", line):
            entries.append((epic, entry[1], entry[2]))
    return entries


def qa_cases(folder: Path) -> dict[str, str]:
    """Priority of each test case."""
    file = folder / "qa.md"
    if not file.exists():
        return {}
    cases = {}
    for block in re.split(r"(?m)^### ", read(file))[1:]:
        case = re.match(r"QA-\d+", block)
        priority = re.search(r"\*\*Prioridad:\*\* (\w+)", block)
        if case:
            cases[case[0]] = priority[1] if priority else "?"
    return cases


def test_totals() -> tuple[int, int]:
    """Unit tests and failures in the last results. The release variant repeats the debug one."""
    total = failed = 0
    for module in modules():
        for variant in ("test", "testDebugUnitTest"):
            for file in (PROJECT / module / "build" / "test-results" / variant).glob("*.xml"):
                head = re.search(r"<testsuite [^>]*>", file.read_text(encoding="utf-8"))
                if head:
                    count = dict(re.findall(r'(tests|failures|errors)="(\d+)"', head[0]))
                    total += int(count["tests"])
                    failed += int(count["failures"]) + int(count["errors"])
    return total, failed
