"""Formats, compiles, checks and tests the project. Prints only what matters; the full log stays on disk.

Usage: python verificar.py [rapido|completo|apk]
"""

import json
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ElementTree
from pathlib import Path

import movil
from common import (
    PROJECT, STAMP, STATE_DIR, changed_files, fail, fingerprint, gradle_path, module_of, modules, stay_awake,
    test_totals,
)

MAX_FINDINGS = 40
# A quick run takes one or two minutes, and a complete one from two to six: beyond this, something hangs.
LIMITS_S = {"formato": 180, "rapido": 360, "completo": 600, "apk": 600}
APK_STAMP = STATE_DIR / "apk.json"  # emulador.py installs nothing older than the code.
TIMED_OUT = 124
TEST_LIMITS = Path(__file__).with_name("limites.init.gradle")
FINDING = re.compile(r"^(?:e: )?(?:file:///)?(.+?\.kts?):(\d+):(\d+):? (.+)$")


def java_home() -> str:
    """The JAVA_HOME of the machine is too old for Gradle, and it is lost between calls anyway."""
    homes = sorted(Path("C:/Program Files/Eclipse Adoptium").glob("jdk-17*"))
    if homes:
        return str(homes[-1])
    current = os.environ.get("JAVA_HOME", "")
    release = Path(current) / "release"
    if current and release.exists() and 'JAVA_VERSION="17' in release.read_text(encoding="utf-8"):
        return current
    fail("No se encontró un JDK 17 en C:/Program Files/Eclipse Adoptium ni en JAVA_HOME.")


def run_gradle(name: str, tasks: list[str]) -> tuple[int, str]:
    """Never pipe Gradle through `head` or `grep`: its exit code is lost and the build may be cut short."""
    wrapper = PROJECT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    log = STATE_DIR / f"{name}.log"
    started = time.time()
    limit = LIMITS_S[name.removesuffix("-2")]
    with log.open("wb") as output:
        process = subprocess.Popen(
            [str(wrapper), *tasks, "--init-script", str(TEST_LIMITS), "--parallel", "--continue", "--console=plain"],
            cwd=PROJECT, env={**os.environ, "JAVA_HOME": java_home()},
            stdin=subprocess.DEVNULL, stdout=output, stderr=subprocess.STDOUT,
        )
        try:
            code = process.wait(timeout=limit)
        except subprocess.TimeoutExpired:
            stop(process)
            code = TIMED_OUT
            print(f"[{name}] DETENIDO: pasó de {limit} s y normalmente tarda bastante menos. Algo se cuelga: no lo repitas "
                  "sin encontrar la causa.")
    print(f"[{name}] código {code}, {time.time() - started:.0f} s, registro: {log.as_posix()}")
    return code, log.read_text(encoding="utf-8", errors="replace")


def stop(process: subprocess.Popen) -> None:
    """Ends only this run: Gradle cancels the build when its client is gone, and its daemon goes on."""
    if os.name == "nt":
        subprocess.run(["taskkill", "/PID", str(process.pid), "/T", "/F"], capture_output=True, check=False)
    else:
        process.kill()
    process.wait()


def is_lint_race(log: str) -> bool:
    """In a cold build, lint may read what KSP or Hilt generate while it is replaced. Nothing to do with the code."""
    failed = set(re.findall(r"> Task (\S+) FAILED", log))
    return bool(failed) and all(":lintAnalyze" in task for task in failed) and (
        "Unexpected failure during lint analysis" in log and "FileNotFoundException" in log
        and re.search(r"byRounds|[\\/]build[\\/]+generated[\\/]", log) is not None
    )


def findings(log: str) -> list[str]:
    """Errors of the compiler, ktlint and detekt, once each: debug and release repeat them."""
    found = {}
    for line in log.splitlines():
        match = FINDING.match(line.strip())
        if match and not line.startswith("w: "):
            path = match[1].replace("\\", "/").split("/Sonus/Sonus/")[-1]
            # detekt repeats the whole path within the message.
            message = re.sub(r"'[^']*[\\/]([^'\\/]+\.kt)'", r"\1", match[4])
            found[f"{path}:{match[2]} {message}"] = None
    return list(found)


def failed_tests(log: str) -> list[str]:
    """Failures of the test tasks that failed in this run."""
    failures = {}
    for module, task in re.findall(r"> Task :(\S+):(test\w*) FAILED", log):
        results = PROJECT / module.replace(":", "/") / "build" / "test-results" / task
        for file in results.glob("*.xml"):
            for case in ElementTree.parse(file).iter("testcase"):
                failure = case.find("failure")
                if failure is None:
                    continue
                suite = case.get("classname", "").split(".")[-1]
                message = " / ".join((failure.get("message") or "").strip().splitlines()[:4])
                source = re.search(rf"\({re.escape(suite.split('$')[0])}\.kt:(\d+)\)", failure.text or "")
                place = f" (línea {source[1]})" if source else ""
                failures[f"{suite} > {case.get('name')}{place}: {message[:400]}"] = None
    return list(failures)


def report(log: str) -> None:
    problems = findings(log) + failed_tests(log)
    for problem in problems[:MAX_FINDINGS]:
        print(f"  - {problem}")
    if len(problems) > MAX_FINDINGS:
        print(f"  … y {len(problems) - MAX_FINDINGS} más en el registro")
    print("Tareas fallidas: " + (", ".join(dict.fromkeys(re.findall(r"> Task (\S+) FAILED", log))) or "ninguna"))
    if not problems:
        # A failure of another kind, like Android lint or Gradle itself.
        for block in re.findall(r"\* What went wrong:\n(.+?)\n\n", log.replace("\r\n", "\n"), re.DOTALL)[:5]:
            print("  " + block[:1500].replace("\n", "\n  "))
        if "What went wrong" not in log:
            print("  " + log[-1500:].replace("\n", "\n  "))


def unit_tests(module: str) -> str:
    is_android = (PROJECT / module / "src" / "main" / "AndroidManifest.xml").exists() or "android" in (
        PROJECT / module / "build.gradle.kts"
    ).read_text(encoding="utf-8")
    return f"{gradle_path(module)}:{'testDebugUnitTest' if is_android else 'test'}"


def instrumented_tests() -> list[str]:
    """They need a device, so they are only compiled."""
    return [
        f"{gradle_path(module)}:compileDebugAndroidTestKotlin"
        for module in modules()
        if any((PROJECT / module / "src" / "androidTest").rglob("*.kt"))
    ]


def instrumented_apks() -> list[str]:
    """What has to be installed on a device: `completo` only compiles these tests."""
    return [task.replace(":compileDebugAndroidTestKotlin", ":assembleDebugAndroidTest") for task in instrumented_tests()]


def print_apks() -> None:
    """With their time, to see that none is older than the last change."""
    for module in modules():
        for apk in sorted((PROJECT / module / "build" / "outputs" / "apk").rglob("*-debug*.apk")):
            built = time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(apk.stat().st_mtime))
            print(f"  {built}  {apk.as_posix()}")


def is_emulator_on() -> bool:
    try:
        return movil.is_on()
    except (OSError, SystemExit, subprocess.SubprocessError):
        return False  # Without the SDK at hand, there is nothing to tell.


def tasks_for(mode: str, changed: list[str]) -> list[str]:
    if mode == "apk":
        return [":app:assembleDebug", *instrumented_apks()]
    if mode == "completo":
        # The tests of the release variant are the same ones, over the same code.
        return ["check", "-x", "testReleaseUnitTest", ":app:assembleDebug", *instrumented_tests()]
    # Everyone uses the core: a new port function or error breaks the fakes and the exhaustive `when` of others.
    affected = modules() if any(module.startswith("core/") for module in changed) else changed
    detekt = [f"{gradle_path(module)}:detekt" for module in changed]
    return [":app:compileDebugKotlin", *map(unit_tests, affected), *detekt, *instrumented_tests()]


def main() -> int:
    stay_awake()
    mode = sys.argv[1] if len(sys.argv) > 1 else "rapido"
    if mode not in ("rapido", "completo", "apk") or len(sys.argv) > 2:
        fail("Uso: verificar.py [rapido|completo|apk]")
    STATE_DIR.mkdir(parents=True, exist_ok=True)
    if mode != "apk" and is_emulator_on():
        fail("Hay un emulador encendido y así tarda el triple. Apágalo antes: emulador.py apagar")
    changed = sorted({module for path in changed_files() if (module := module_of(path))})
    if mode == "rapido" and not changed:
        print("No hay módulos con cambios sin commit. Usa 'completo' para verificar todo.")
        return 0

    is_formatted = True
    if changed and mode != "apk":
        code, log = run_gradle("formato", [f"{gradle_path(module)}:ktlintFormat" for module in changed])
        if code != 0:
            # Goes on, so a single run shows everything there is to fix.
            is_formatted = False
            report(log)

    before = fingerprint()
    code, log = run_gradle(mode, tasks_for(mode, changed))
    if code != 0 and is_lint_race(log):
        print("Lint falló al leer una carpeta temporal de KSP, no por el código. Se repite una sola vez.")
        code, log = run_gradle(f"{mode}-2", tasks_for(mode, changed))
    if code != 0:
        report(log)
    if code != 0 or not is_formatted:
        print("RESULTADO: EN ROJO")
        return 1
    if fingerprint() != before:
        print("RESULTADO: SIN VALOR. El código cambió durante la verificación: repítela sin editar.")
        return 1
    if mode == "apk":
        APK_STAMP.write_text(json.dumps({"fingerprint": before}), encoding="utf-8")
        print_apks()
        print("RESULTADO: APK GENERADOS. No se ejecutó ninguna prueba.")
        return 0
    total, _ = test_totals()
    if mode == "completo":
        STAMP.write_text(json.dumps({"fingerprint": before, "tests": total}), encoding="utf-8")
        print(f"RESULTADO: EN VERDE. {total} pruebas unitarias en el proyecto, 0 fallos.")
    else:
        print(f"RESULTADO: EN VERDE en {', '.join(changed)}. Antes de cerrar falta 'completo'.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
