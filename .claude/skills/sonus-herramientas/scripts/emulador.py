"""Everything a story does in the emulator, with a limit of time.

Usage:
  python emulador.py encender                          starts it and installs the APKs of `verificar.py apk`
  python emulador.py instrumentadas [ClassTest ...]    runs the instrumented tests; without classes, all of them
  python emulador.py recorrer US-NNN walk.py           runs the cases that walk.py declares (see movil.py)
  python emulador.py medir US-NNN tocar|genero|artista|recuperar      times with 6 and with 5000 tracks
  python emulador.py apagar

`recorrer` and `medir` share 10 minutes per story. With `--ampliar "motivo"` they go on past them.
"""

import argparse
import json
import re
import runpy
import statistics
import subprocess
import sys
import time
from pathlib import Path

import movil
from common import PROJECT, STATE_DIR, fail, fingerprint, modules, stay_awake, story_id
from movil import FOLDER, PACKAGE, REMOTE, Failed, adb, center, close, label, launch, nodes, pause, see, seed, shell

AVD = "Medium_Phone_API_35"
STATE = FOLDER / "estado.json"
APK_STAMP = STATE_DIR / "apk.json"
BUDGET_S = 600
CALM_LOAD = 3.0
INSTRUMENTED_S = 180  # They take about one minute.
NOISY = ["com.android.vending", "com.google.android.gms", "com.google.android.googlequicksearchbox",
         "com.google.android.apps.messaging", "com.android.chrome", "com.google.android.as",
         "com.google.android.rkpdapp"]
# They already failed before this script existed. Remove them from here once they are fixed.
KNOWN_FAILURES = {"browseAlbumTracksAppliesTextFilter", "genresListVisibleGenresWithSentinelLast"}


def state() -> dict:
    return json.loads(STATE.read_text(encoding="utf-8")) if STATE.exists() else {}


def remember(**changes) -> None:
    FOLDER.mkdir(parents=True, exist_ok=True)
    STATE.write_text(json.dumps({**state(), **changes}), encoding="utf-8")


def apks() -> list[Path]:
    """The one of Sonus first."""
    found = [PROJECT / "app/build/outputs/apk/debug/app-debug.apk"]
    for module in modules():
        found += sorted((PROJECT / module / "build/outputs/apk/androidTest/debug").glob("*.apk"))
    return found


def boot() -> bool:
    """It takes about 40 s. Now and then it hangs while starting, and then this ends it."""
    FOLDER.mkdir(parents=True, exist_ok=True)
    with (FOLDER / "emulador.log").open("wb") as log:
        detached = getattr(subprocess, "DETACHED_PROCESS", 0) | getattr(subprocess, "CREATE_NEW_PROCESS_GROUP", 0)
        # -read-only: nothing done here stays in the virtual device. With less memory Android restarts itself.
        process = subprocess.Popen(
            [str(movil.sdk() / "emulator" / "emulator"), "-avd", AVD, "-read-only", "-no-snapshot", "-memory", "4096",
             "-cores", "6", "-no-boot-anim", "-no-window", "-no-audio"],
            stdout=log, stderr=log, stdin=subprocess.DEVNULL, creationflags=detached,
        )
    remember(ours=True)
    if movil.wait(lambda: adb("shell", "getprop sys.boot_completed", check=False).strip() == "1", 100):
        return True
    print("El emulador se quedó colgado al arrancar: se cierra.")
    if sys.platform == "win32":
        subprocess.run(["taskkill", "/PID", str(process.pid), "/T", "/F"], capture_output=True, check=False)
    else:
        process.kill()
    movil.wait(lambda: not movil.is_on(), 30)
    remember(ours=False)
    return False


def turn_on() -> None:
    stamp = json.loads(APK_STAMP.read_text(encoding="utf-8")) if APK_STAMP.exists() else {}
    if stamp.get("fingerprint") != fingerprint():
        fail("Los APK no son del código actual. Ejecuta antes: verificar.py apk")
    started = time.time()
    if movil.is_on():
        if not state().get("ours"):
            fail("Ya hay un emulador encendido que no inició este script. Ciérralo o pide permiso para usarlo.")
    else:
        if not boot() and not boot():
            fail(f"El emulador no arrancó en dos intentos; mira {FOLDER.as_posix()}/emulador.log")
        # Sonus does not use them, and they take the processor right after starting, or never leave it.
        for package in NOISY:
            movil.wait(lambda: "disabled" in shell(f"pm disable-user --user 0 {package}", check=False), 10)
        for scale in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"):
            shell(f"settings put global {scale} 0")
        # The ones of the system cover the buttons of the top.
        shell("settings put global heads_up_notifications_enabled 0")
    # With the computer busy, "System UI isn't responding" covers Sonus. `recorrer` finds its crashes in logcat.
    shell("settings put global hide_error_dialogs 1")
    for apk in apks():
        adb("install", "-r", "-t", "-g", apk)
    # A debug APK starts three times slower without this.
    shell(f"cmd package compile -m speed -f {PACKAGE}")
    shell(f"pm clear {PACKAGE}")
    shell(f"pm grant {PACKAGE} android.permission.POST_NOTIFICATIONS", check=False)
    launch()
    see("Continuar", limit=20)
    movil.push_audio()
    movil.keep_empty_database()
    print(f"ENCENDIDO en {time.time() - started:.0f} s, con {len(apks())} APK del código actual y datos vacíos.")


def turn_off() -> None:
    if not state().get("ours"):
        print("No hay ningún emulador iniciado por este script.")
        return
    if movil.is_on():
        adb("emu", "kill", check=False)
        movil.wait(lambda: not movil.is_on(), 30, "el emulador no se apagó")
    remember(ours=False)
    print("APAGADO.")


def run_instrumented(classes: list[str]) -> int:
    """Prints only the failures. A module without results is a failure too, not an empty success."""
    names, homes = {}, {}
    for module in modules():
        for file in (PROJECT / module / "src/androidTest").rglob("*Test.kt"):
            package = re.search(r"(?m)^package (\S+)", file.read_text(encoding="utf-8"))
            names[file.stem] = f"{package[1]}.{file.stem}"
            homes[file.stem] = PACKAGE + ("" if module == "app" else "." + module.replace("/", ".")) + ".test"
    unknown = [name for name in classes if name not in names]
    if unknown:
        fail(f"No existen: {', '.join(unknown)}")
    close()
    total, failures = 0, {}
    for home in sorted({homes[name] for name in classes or names}):
        only = ",".join(names[name] for name in classes if homes[name] == home)
        chosen = f"-e class {only}" if only else ""
        out = shell(f"am instrument -w {chosen} {home}/androidx.test.runner.AndroidJUnitRunner",
                    check=False, limit=INSTRUMENTED_S)
        count = re.search(r"OK \((\d+) test|Tests run: (\d+)", out)
        if not count:
            failures[f"{home}: no terminó"] = out.strip()[-600:]
            continue
        total += int(count[1] or count[2])
        for test, owner, detail in re.findall(r"(?ms)^\d+\) (\w+)\(([\w.]+)\)\n(.*?)(?=^\d+\) |^FAILURES)", out):
            failures[f"{owner.split('.')[-1]} > {test}"] = " / ".join(detail.strip().splitlines()[:4])[:400]
    known = [name for name in failures if name.split(" > ")[-1] in KNOWN_FAILURES]
    for name, detail in failures.items():
        if name not in known:
            print(f"  - {name}: {detail}")
    failed = len(failures) - len(known)
    print(f"INSTRUMENTADAS: {total} ejecutadas, {failed} fallos nuevos, {len(known)} ya conocidos.")
    return 1 if failed or not total else 0


def left(story: str, extended: str | None) -> float:
    used = state().get("used", {}).get(story, 0)
    if used >= BUDGET_S and not extended:
        fail(f"{story} ya gastó sus {BUDGET_S // 60} minutos de emulador. Anota lo que falta como pendiente en el "
             "dev-record, o sigue con --ampliar \"motivo\" si hay un fallo de Sonus a medio resolver.")
    return float("inf") if extended else BUDGET_S - used


def spend(story: str, started: float) -> str:
    used = {**state().get("used", {})}
    used[story] = used.get(story, 0) + time.time() - started
    remember(used=used)
    return f"{used[story] / 60:.1f} de {BUDGET_S // 60} min usados en {story}"


def walk(story: str, file: str, extended: str | None) -> int:
    """Goes on after a failure, so a single run shows them all."""
    end = time.time() + left(story, extended)
    movil.CASES.clear()
    runpy.run_path(file)
    if not movil.CASES:
        fail(f"{file} no declara ningún caso con @case.")
    started, failed, skipped = time.time(), [], []
    for name, library, sql, steps in movil.CASES:
        if time.time() > end:
            skipped.append(name)
            continue
        case_started = time.time()
        movil.deadline = case_started + movil.CASE_LIMIT_S
        problem = None
        try:
            shell("logcat -c", check=False)
            if library:
                seed(library, sql)
                launch()
            steps()
        except Exception as error:  # Whatever a walk does wrong must not hide the other cases.
            problem = f"{error}" if isinstance(error, Failed) else f"{type(error).__name__}: {error}"
        movil.deadline = None
        log = shell("logcat -d", check=False)
        crash = re.search(rf"FATAL EXCEPTION[^\n]*\n(?:[^\n]*{PACKAGE}[^\n]*\n)([^\n]*)", log)
        if crash:
            problem = f"Sonus se cerró: {crash[1][:300]}"
        print(f"{'FALLA' if problem else 'OK   '} {name} ({time.time() - case_started:.0f} s)", flush=True)
        if problem:
            failed.append(name)
            print(f"      {problem}")
            try:
                print(f"      En pantalla: {movil.texts()[:25]}\n      Captura: {movil.screenshot(name).as_posix()}")
            except Failed as error:
                print(f"      {error}")
    print(f"RECORRIDO: {len(movil.CASES) - len(failed) - len(skipped)} bien, {len(failed)} con fallos, "
          f"{len(skipped)} sin probar. {spend(story, started)}.")
    if skipped:
        print("Sin probar por el límite de tiempo, anótalos en el dev-record: " + "; ".join(skipped))
    return 1 if failed or skipped else 0


UNTIL = """
until dumpsys media_session | grep -A14 '{package}/androidx' | grep -qE 'state=({state})[(,]|\\{{state=({state})'; do
  [ $(($(date +%s%3N)-s)) -gt 15000 ] && echo 99999 && exit; done
echo $(($(date +%s%3N)-s))
"""


def until(state_name: str) -> str:
    return UNTIL.format(package=PACKAGE, state=state_name)


GROUPS = {"genero": ("Géneros", "UPDATE track SET genreId = 1, contentType = 'MUSIC'"),
          "artista": ("Artistas", "UPDATE track SET artistId = 1, contentType = 'MUSIC'")}
"""Tab that lists the group, and how all the tracks get into a single one."""


def open_group(name: str) -> None:
    """The only row of its tab."""
    movil.tab(GROUPS[name][0])
    movil.tap(" pistas  ›", exact=False)
    see("Reproducir en aleatorio")


def measure(story: str, what: str, extended: str | None) -> int:
    """The clock runs in the device, so adb does not count. The debug APK is slower than an installed application."""
    left(story, extended)
    started = time.time()
    movil.wait(lambda: float(shell("cat /proc/loadavg").split()[0]) < CALM_LOAD, 90)
    print(f"Carga del emulador: {shell('cat /proc/loadavg').split()[0]}")
    for library, titles in (("small", ["Alba", "Bruma", "Charla", "Duna", "Eco"]),
                            ("large", [f"Pista {number:04d}" for number in range(1, 6)])):
        seed(library, [GROUPS[what][1]] if what in GROUPS else ())
        launch()
        see(titles[0], limit=20)
        if what in GROUPS:
            open_group(what)
        times = []
        if what != "recuperar":
            for title in titles:
                x, y = center(see(title))
                times.append(int(shell(f"s=$(date +%s%3N); input tap {x} {y}" + until("PLAYING|3"))))
                pause()
                if any(label(node) == "Cola" for node in nodes()):
                    movil.back()
        else:
            movil.tap(titles[0])
            movil.expect(movil.playing(), "no suena")
            pause()
            for _ in range(4):
                close()
                time.sleep(1)
                command = f"s=$(date +%s%3N); am start -W -n {movil.ACTIVITY} >/dev/null"
                times.append(int(shell(command + until("PAUSED|2"))))
        size = "6 pistas" if library == "small" else "5000 pistas"
        rest = times[1:]
        middle = statistics.median(rest)
        print(f"{what}, {size}: primera {times[0]} ms; después, mediana {middle:.0f} ms {rest}", flush=True)
    print(f"MEDIDO. {spend(story, started)}. Compara 6 con 5000 pistas: el límite absoluto se confirma en un teléfono.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("encender")
    commands.add_parser("apagar")
    commands.add_parser("instrumentadas").add_argument("clases", nargs="*")
    walking = commands.add_parser("recorrer")
    walking.add_argument("historia")
    walking.add_argument("guion")
    measuring = commands.add_parser("medir")
    measuring.add_argument("historia")
    measuring.add_argument("que", choices=["tocar", "genero", "artista", "recuperar"])
    for limited in (walking, measuring):
        limited.add_argument("--ampliar", metavar="MOTIVO")
    args = parser.parse_args()
    stay_awake()
    try:
        if args.command == "encender":
            turn_on()
            return 0
        if args.command == "apagar":
            turn_off()
            return 0
        if not movil.is_on() or not state().get("ours"):
            fail("El emulador no está encendido. Ejecuta antes: emulador.py encender")
        if args.command == "instrumentadas":
            return run_instrumented(args.clases)
        if args.command == "recorrer":
            return walk(story_id(args.historia), args.guion, args.ampliar)
        return measure(story_id(args.historia), args.que, args.ampliar)
    except Failed as error:
        fail(str(error))


if __name__ == "__main__":
    sys.exit(main())
