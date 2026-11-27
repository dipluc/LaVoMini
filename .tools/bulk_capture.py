"""Capture every generated screen on the emulator and diff vs Figma refs."""
import os
import subprocess
import sys
import time

from PIL import Image, ImageChops

SDK = r"C:\Users\thanh\AppData\Local\Android\Sdk"
ADB = os.path.join(SDK, "platform-tools", "adb.exe")
PROJECT = r"d:\Áo Sạch"
PKG = "com.example.myapplication"
TMP = r"d:\build_tmp"
SHOT_DIR = os.path.join(PROJECT, ".shot")
REF_DIR = os.path.join(PROJECT, ".ref")

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from figma_tree import parse
from gen_common import activity_class, package_of, screen_key

# Figma frame height per screen (dp) - the authoritative content height.
import json

with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "screens.json"),
          encoding="utf-8") as _f:
    FRAME_H = {s["key"]: int(round(s["height"])) for s in json.load(_f)}


def run(*args):
    return subprocess.run([ADB, *args], capture_output=True, text=True)


def shell(*args):
    return subprocess.run(
        [ADB, "shell", *args], capture_output=True, text=True, timeout=60
    )


def get_density():
    try:
        out = shell("wm", "density").stdout
        # e.g. "Physical density: 420"
        import re
        m = re.search(r"(\d+)\s*$", out.strip().splitlines()[-1])
        if m:
            return int(m.group(1))
    except Exception:
        pass
    return 420


def wait_focused(activity, timeout=25):
    """Wait until the given activity's own window is on top.

    mFocusedApp is already populated while the launch splash is showing, so
    it cannot be used to tell "the activity is up" from "the splash is up".
    Only mCurrentFocus names the window that is actually on top, and during
    the splash it is the application's starting window instead of the
    activity.
    """
    import re
    simple = activity.rsplit(".", 1)[-1]
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            out = shell("dumpsys", "window").stdout
        except Exception:
            time.sleep(1)
            continue
        m = re.search(r"mCurrentFocus=(.*)", out)
        if m and simple in m.group(1):
            return True
        time.sleep(0.5)
    return False


def activity_component(name):
    key = screen_key(name)
    return f"{PKG}/.feature.{package_of(name).rsplit('.', 1)[-1]}.{activity_class(name)}"


def main() -> int:
    limit = sys.argv[1:]
    os.makedirs(SHOT_DIR, exist_ok=True)
    os.makedirs(TMP, exist_ok=True)

    apk = os.path.join(PROJECT, "app", "build", "outputs", "apk", "debug", "app-debug.apk")
    import shutil
    staged = os.path.join(TMP, "app.apk")
    shutil.copyfile(apk, staged)
    print(run("install", "-r", staged).stdout.strip().splitlines()[-1:] )

    density = get_density()

    screens = parse()
    rows = []
    for name in screens:
        key = screen_key(name)
        if limit and key not in limit:
            continue
        comp = activity_component(name)
        shell("am", "force-stop", PKG)
        shell("input", "keyevent", "BACK")
        time.sleep(0.5)
        # Generated role screens must be capturable without depending on the
        # emulator's persisted session role.
        shell("am", "start", "-n", comp, "--ez", "debug_bypass_role", "true")
        focused = wait_focused(comp)
        time.sleep(2.5)
        shell("screencap", "-p", "/sdcard/cap.png")
        out = os.path.join(SHOT_DIR, f"screen-{key}.png")
        run("pull", "/sdcard/cap.png", out)

        # normalise to 390dp logical width, drop status-bar area
        im = Image.open(out).convert("RGB")
        # status bar ~ 24dp -> px = 24 * density / 160
        sb_px = round(24 * density / 160)
        im = im.crop((0, sb_px, im.width, im.height))
        scale = im.width / 390
        im = im.resize((390, round(im.height / scale)), Image.LANCZOS)
        im.save(out)

        ref = None
        for cand in (f"screen-{key}.png", f"screen-{key.lower()}.png"):
            p = os.path.join(REF_DIR, cand)
            if os.path.exists(p):
                ref = p
                break
        if ref is None:
            rows.append((key, "no-ref", "-"))
            print(key, "no ref")
            continue
        r = Image.open(ref).convert("RGB")
        if r.width != 390:
            r = r.resize((390, round(r.height * 390 / r.width)), Image.LANCZOS)
        # The Figma frame size (dp) is the source of truth: the reference PNG
        # may be exported at a different pixel width, so scale it back to the
        # frame's dp height before comparing.
        frame_h = FRAME_H.get(key)
        if frame_h:
            r = r.resize((390, round(frame_h)), Image.LANCZOS)
        # Shot has the system status bar cropped; the Figma ref keeps a
        # ~24px status area on top. Content is top-aligned with that
        # offset, the action footer is bottom-aligned.
        TOP = 24
        F = 100
        cs, cr = im.height - F, r.height - TOP - F
        hc = min(cs, cr)
        a_top = im.crop((0, 0, 390, hc))
        b_top = r.crop((0, TOP, 390, TOP + hc))
        a_bot = im.crop((0, im.height - F, 390, im.height))
        b_bot = r.crop((0, r.height - F, 390, r.height))
        bad, total = 0, 0
        for aa, bb in ((a_top, b_top), (a_bot, b_bot)):
            diff = ImageChops.difference(aa, bb)
            data = diff.tobytes()
            total += len(data) // 3
            bad += sum(
                1
                for i in range(0, len(data), 3)
                if abs(data[i]) + abs(data[i + 1]) + abs(data[i + 2]) > 60
            )
        pct = 100.0 * bad / max(1, total)
        rows.append((key, f"{pct:.1f}%", comp))
        print(f"{key:8s} {pct:5.1f}%  {comp}")

    print("\n=== summary ===")
    for key, pct, comp in rows:
        print(f"{key:8s} {pct:>7s}")
    bad = [r for r in rows if r[1] != "-" and float(r[1].rstrip("%")) > 30]
    print(f"\n{len(rows)} captured, {len(bad)} above 30% diff")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
