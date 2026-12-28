"""Helpers to drive Sonus in the emulator. A walk imports them all and declares its cases:

    from movil import *

    @case("QA-06 suena desde Todo")                      # the small library, just seeded, with Sonus open
    def _():
        tap("Eco")
        expect(playing(), "no suena")

    @case("QA-24 lista larga", library="large", sql=["UPDATE app_settings SET ..."])
    def _(): ...

Run it with `emulador.py recorrer US-NNN walk.py`. Nothing runs on import. Every wait has a limit.
"""

import os
import re
import sqlite3
import subprocess
import time
import wave
import xml.etree.ElementTree as ElementTree
from pathlib import Path

from common import PROJECT, STATE_DIR, fail

SERIAL = "emulator-5554"
PACKAGE = "com.estebancoloradogonzalez.sonus"
ACTIVITY = f"{PACKAGE}/.MainActivity"
FOLDER = STATE_DIR / "emulador"  # Screenshots, databases and logs. Ignored by git.
REMOTE = "/data/local/tmp"
AUDIO = f"file:///data/data/{PACKAGE}/files"
TRACK_SECONDS = 20
CASE_LIMIT_S = 90
SMALL = {"Alba": 1, "Bruma": 2, "Charla": 3, "Duna": 4, "Eco": 5, "Faro": 6}
"""1 Alba, 5 Eco: music. 2 Bruma, 4 Duna: undefined. 3 Charla: podcast, left at 0:10. 6 Faro: music, not playable.
All in the album Camino but Charla (none) and Duna (Arena). The playlist Viaje has Duna and Alba."""
TABS = ["Todo", "Música", "Podcasts", "Sin definir", "Géneros", "Artistas", "Álbumes", "Playlists"]

CASES = []
deadline = None


class Failed(Exception):
    """A step did not go as expected."""


def case(name, library="small", sql=()):
    """Declares a case. [sql] is run on the seeded [library]; with `library=None` it goes on where the last one ended."""
    def register(steps):
        CASES.append((name, library, sql, steps))
        return steps
    return register


def expect(condition, detail=""):
    if not condition:
        raise Failed(str(detail) or "no se cumple lo esperado")


# Device

# A server of its own, which only looks for this emulator: the shared one, at 5037, may be stuck, and then the emulator
# seems to hang while starting. Other sessions also use that one, so it is not restarted.
os.environ["ANDROID_ADB_SERVER_PORT"] = "5039"
os.environ["ADB_LOCAL_TRANSPORT_MAX_PORT"] = "5555"


def sdk():
    local = PROJECT / "local.properties"
    found = re.search(r"(?m)^sdk\.dir=(.+)$", local.read_text(encoding="utf-8")) if local.exists() else None
    path = found[1].strip().replace("\\:", ":").replace("\\\\", "/") if found else os.environ.get("ANDROID_HOME", "")
    if not Path(path or "?").exists():
        fail("No se encontró el SDK de Android en Sonus/local.properties ni en ANDROID_HOME.")
    return Path(path)


def adb(*args, check=True, binary=False, limit=60):
    if deadline and time.time() > deadline:
        raise Failed(f"el caso pasó de {CASE_LIMIT_S} s")
    tool = str(sdk() / "platform-tools" / "adb")
    try:
        done = subprocess.run([tool, "-s", SERIAL, *map(str, args)], capture_output=True, timeout=limit)
    except subprocess.TimeoutExpired as error:
        raise Failed(f"el emulador no respondió en {limit} s; apágalo y vuelve a encenderlo: {args}") from error
    if check and done.returncode != 0:
        raise Failed(f"adb {args}: {(done.stderr + done.stdout).decode(errors='replace').strip()[:400]}")
    return done.stdout if binary else done.stdout.decode("utf-8", errors="replace").replace("\r\n", "\n")


def shell(command, check=True, limit=60):
    return adb("shell", command, check=check, limit=limit)


def run_as(command):
    """A single command within the folder of Sonus, without quotes in it."""
    return shell(f"run-as {PACKAGE} sh -c '{command}'")


def is_on():
    tool = str(sdk() / "platform-tools" / "adb")
    listed = subprocess.run([tool, "devices"], capture_output=True, text=True, timeout=60, check=False).stdout
    return f"{SERIAL}\t" in listed


# Sonus

def close():
    """Like when the system kills it."""
    shell(f"am force-stop {PACKAGE}")


def launch():
    """Like tapping its icon, and waits until it is drawn. Without the action and the category it would stack another
    activity."""
    out = shell(f"am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n {ACTIVITY}")
    expect("Status: ok" in out, f"Sonus no se abrió: {out.strip()}")


def restart():
    close()
    launch()


def pull_database():
    """A copy of what is saved now."""
    FOLDER.mkdir(parents=True, exist_ok=True)
    for suffix in ("", "-wal", "-shm"):
        target = FOLDER / f"sonus.db{suffix}"
        target.unlink(missing_ok=True)
        data = adb("exec-out", "run-as", PACKAGE, "cat", f"databases/sonus.db{suffix}", check=False, binary=True)
        if data and not data.startswith((b"cat:", b"run-as:")):
            target.write_bytes(data)
    return FOLDER / "sonus.db"


def query(sql):
    database = sqlite3.connect(pull_database())
    try:
        return database.execute(sql).fetchall()
    finally:
        database.close()


def saved():
    """The saved session: tracks in the order they play, current track, position, repetition, shuffle and status."""
    rows = query(
        "SELECT q.trackId, s.positionMs, s.repeatMode, s.shuffleEnabled, s.resumeStatus "
        "FROM playback_state s LEFT JOIN queue_item q ON q.id = s.currentQueueItemId"
    )
    expect(rows, "la base no tiene playback_state")
    keys = ("track", "position", "repeat", "shuffle", "status")
    queue = [row[0] for row in query("SELECT trackId FROM queue_item ORDER BY playbackPosition")]
    return {"queue": queue, **dict(zip(keys, rows[0]))}


def media():
    """State and position that Android sees, or `None`. Other sessions, like the Bluetooth one, come before."""
    block = shell("dumpsys media_session").split(f"{PACKAGE}/androidx.media3.session", 1)
    found = re.search(r"state=PlaybackState \{state=(\w+)[^,]*, position=(\d+)", block[1]) if len(block) > 1 else None
    return (found[1], int(found[2])) if found else None


def playing(limit=6):
    """Whether it sounds, or is about to."""
    return bool(wait(lambda: (media() or ("",))[0] in ("PLAYING", "3"), limit))


def pause():
    """Right after it starts to sound, Android may not pass the key on yet. This one never resumes, so it is repeated."""
    def is_paused():
        shell("input keyevent 127")
        return bool(wait(lambda: (media() or ("",))[0] not in ("PLAYING", "3"), 1))
    wait(is_paused, 6, "no se pausó")


# Screen

def wait(condition, limit=6.0, failure=None):
    """What [condition] returns once it is true. After [limit] seconds, fails with [failure] or returns `None`."""
    end = time.time() + limit
    while True:
        value = condition()
        if value:
            return value
        if time.time() > end:
            break
        time.sleep(0.15)
    if failure:
        raise Failed(failure)
    return None


def nodes():
    """Every node on the screen. It cannot be read while something moves, so it tries again."""
    dump = f"{REMOTE}/ui.xml"
    for _ in range(8):
        # Deleted first: a failed dump would leave the previous one. Not in /sdcard: the folder picker would refresh.
        xml = shell(f"rm -f {dump}; uiautomator dump {dump} >/dev/null 2>&1; cat {dump}", check=False)
        if xml.startswith("<?xml"):
            return list(ElementTree.fromstring(xml).iter("node"))
        time.sleep(0.3)
    raise Failed("la pantalla no deja de moverse: no se pudo leer")


def label(node):
    return node.get("text") or node.get("content-desc") or ""


def texts():
    return [label(node) for node in nodes() if label(node)]


def bounds(node):
    return tuple(map(int, re.findall(r"\d+", node.get("bounds"))))


def center(node):
    left, top, right, bottom = bounds(node)
    return (left + right) // 2, (top + bottom) // 2


def find(text, exact=True):
    """The first node with [text], also as a description, or `None`. Fields are left out."""
    for node in nodes():
        if node.get("class") == "android.widget.EditText":
            continue
        for value in (node.get("text"), node.get("content-desc")):
            if value and (value == text if exact else text in value):
                return node
    return None


def shows(text, exact=True):
    """Whether [text] is on the screen now. Not `if find(...)`: Python takes a node without children for false."""
    return find(text, exact) is not None


def see(text, exact=True, limit=6.0):
    """Waits for [text]."""
    node = wait(lambda: (found := find(text, exact)) is not None and [found], limit)
    if not node:
        raise Failed(f"no aparece '{text}'")
    return node[0]


def tap(text, exact=True):
    shell("input tap {} {}".format(*center(see(text, exact))))


def tab(name):
    """Opens a tab of the library, scrolling their row if needed."""
    for start, end in ((900, 200), (900, 200), (200, 900), (200, 900), (200, 900)):
        for node in nodes():
            left, top, right, _ = bounds(node)
            if node.get("text") == name and top < 500 and right - left > 20:
                shell("input tap {} {}".format(*center(node)))
                time.sleep(0.4)
                return
        shell(f"input swipe {start} 340 {end} 340 200")
    raise Failed(f"no aparece la pestaña '{name}'")


def back():
    """Not right after choosing an option of a menu, which would take it: there, `tap` the button of the screen."""
    shell("input keyevent 4")
    time.sleep(0.4)


def write(text, field=0):
    """Fills a field with ASCII [text]. Android loses a letter now and then, so it is read again."""
    def fields():
        return [node for node in nodes() if node.get("class") == "android.widget.EditText"]
    for _ in range(3):
        target = fields()[field]
        shell("input tap {} {}".format(*center(target)))
        if target.get("text"):
            shell("input keyevent 123; input keyevent " + " ".join(["67"] * len(target.get("text"))))
        shell(f"input text '{text.replace(' ', '%s')}'")
        if wait(lambda: fields()[field].get("text") == text, 2):
            return
    raise Failed(f"no se pudo escribir '{text}'")


def drag(start, end, hold=0.0):
    """From one point to another, with the finger down for [hold] seconds first. Under 45 px it would be a tap."""
    expect(abs(start[0] - end[0]) + abs(start[1] - end[1]) >= 45, "un arrastre de menos de 45 px es un toque")
    shell("input motionevent DOWN {} {}".format(*start))
    time.sleep(hold)
    for step in range(1, 11):
        shell("input motionevent MOVE {} {}".format(*(a + (b - a) * step // 10 for a, b in zip(start, end))))
    shell("input motionevent UP {} {}".format(*end))


def rotate(landscape):
    """The setting of the system does not turn the screen, so it is checked."""
    shell(f"cmd window user-rotation lock {int(landscape)}")
    def is_turned():
        _, _, width, height = bounds(nodes()[1])
        return (width > height) == landscape
    wait(is_turned, 6, "la pantalla no giró")


def screenshot(name):
    path = FOLDER / f"{re.sub(r'[^A-Za-z0-9-]+', '_', name)}.png"
    path.write_bytes(adb("exec-out", "screencap", "-p", binary=True))
    return path


# Library

def push_audio():
    """Silent tracks of 20 s, which Sonus opens by their path. To scan files, use MP3 with ID3v2.3 tags instead."""
    source = FOLDER / "audio.wav"
    with wave.open(str(source), "wb") as audio:
        audio.setnchannels(1)
        audio.setsampwidth(2)
        audio.setframerate(8000)
        audio.writeframes(bytes(2 * 8000 * TRACK_SECONDS))
    adb("push", source, f"{REMOTE}/audio.wav")
    shell(f"chmod 644 {REMOTE}/audio.wav")
    run_as("mkdir -p files; for i in 1 2 3 4 5 6; do cp " + f"{REMOTE}/audio.wav files/t$i.wav; done")
    expect(run_as("ls files").count(".wav") == 6, "no se copiaron los seis audios")


def insert(database, table, **values):
    names = ", ".join(values)
    database.execute(f"INSERT INTO {table} ({names}) VALUES ({', '.join('?' * len(values))})", tuple(values.values()))


def insert_track(database, number, title, artist, album, genre, kind, place, availability="AVAILABLE"):
    insert(
        database, "track", id=number, uri=f"{AUDIO}/t{1 + (number - 1) % 6}.wav#{number}", title=title,
        artistId=artist, albumId=album, genreId=genre, sourceFolderId=1, contentType=kind, trackNumber=place,
        durationMs=TRACK_SECONDS * 1000, hasEmbeddedArtwork=0, availability=availability, fileLastModifiedMs=1,
        dateAddedMs=number,
    )


def fill_small(database):
    for number, name in ((20, "Los Andes"), (21, "Radio Local"), (22, "Nadia")):
        insert(database, "artist", id=number, name=name)
    for number, name in ((10, "Rock"), (11, "Entrevista"), (12, "Ambiental")):
        insert(database, "genre", id=number, name=name)
    insert(database, "album", id=30, name="Camino", artistId=20)
    insert(database, "album", id=31, name="Arena", artistId=22)
    insert_track(database, 1, "Alba", 20, 30, 10, "MUSIC", 2)
    insert_track(database, 2, "Bruma", 20, 30, 10, "UNKNOWN", 1)
    insert_track(database, 3, "Charla", 21, 1, 11, "PODCAST", None)
    insert_track(database, 4, "Duna", 22, 31, 12, "UNKNOWN", 1)
    insert_track(database, 5, "Eco", 20, 30, 10, "MUSIC", 3)
    insert_track(database, 6, "Faro", 20, 30, 10, "MUSIC", 4, "UNSUPPORTED")
    insert(database, "playback_progress", trackId=3, positionMs=10_000)
    database.execute("INSERT INTO playlist VALUES (1, 'Viaje', 1, 1)")
    database.executemany("INSERT INTO playlist_track VALUES (1, ?, ?)", [(4, 0), (1, 1)])


def fill_large(database, tracks=5000):
    for number in range(2, 302):
        insert(database, "artist", id=number, name=f"Artista {number:03d}")
    for number in range(2, 22):
        insert(database, "genre", id=number, name=f"Género {number:02d}")
    for number in range(2, 502):
        insert(database, "album", id=number, name=f"Álbum {number:03d}", artistId=2 + number % 300)
    kinds = ("MUSIC", "MUSIC", "UNKNOWN", "PODCAST")
    for number in range(1, tracks + 1):
        insert_track(database, number, f"Pista {number:04d}", 2 + number % 300, 2 + number % 500, 2 + number % 20,
                     kinds[number % 4], number % 12 + 1)


LIBRARIES = {"small": fill_small, "large": fill_large}


def keep_empty_database():
    """The one Sonus has just created, to seed each case from it."""
    close()
    empty = FOLDER / "vacia.db"
    database = sqlite3.connect(pull_database())
    try:
        copy = sqlite3.connect(empty)
        with copy:
            for table in ("queue_item", "playback_state", "app_settings"):
                database.execute(f"SELECT COUNT(*) FROM {table}")
            database.backup(copy)
        copy.close()
    finally:
        database.close()


def seed(library="small", sql=()):
    """Closes Sonus and replaces all it has saved with [library]. The session and the settings start as new."""
    close()
    path = FOLDER / "sembrada.db"
    path.write_bytes((FOLDER / "vacia.db").read_bytes())
    database = sqlite3.connect(path)
    try:
        for table in ("queue_item", "playback_progress", "playlist_track", "playlist", "track", "album", "artist",
                      "genre", "source_folder"):
            database.execute(f"DELETE FROM {table}")
        # Their only row must stay: Sonus updates it, but never creates it.
        for table in ("playback_state", "app_settings"):
            expect(database.execute(f"SELECT COUNT(*) FROM {table}").fetchone()[0] == 1, f"{table} no tiene su fila")
        database.execute("UPDATE app_settings SET onboardingCompleted = 1")
        database.execute(
            "INSERT INTO source_folder (id, treeUri, displayPath, dateAddedMs) VALUES "
            "(1, 'content://com.android.externalstorage.documents/tree/primary%3AMusic', 'Music', 1)"
        )
        insert(database, "artist", id=1, name="")
        insert(database, "genre", id=1, name="")
        insert(database, "album", id=1, name="", artistId=1)
        LIBRARIES[library](database)
        for statement in sql:
            database.execute(statement)
        database.commit()
        expect(not database.execute("PRAGMA foreign_key_check").fetchall(), "la base sembrada tiene claves rotas")
        database.execute("PRAGMA journal_mode = DELETE")
    finally:
        database.close()
    adb("push", path, f"{REMOTE}/sonus.db")
    shell(f"chmod 644 {REMOTE}/sonus.db")
    run_as(f"rm -f databases/sonus.db-wal databases/sonus.db-shm; cp {REMOTE}/sonus.db databases/sonus.db")
