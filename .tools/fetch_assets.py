"""Download Figma MCP assets into res/drawable and convert SVGs to VectorDrawables.

Usage:
    python fetch_assets.py <name=url> [<name=url> ...]

SVG files are converted with svg2vd.py; PNG files are copied as-is. Existing
files are skipped unless --force is passed.
"""
import os
import shutil
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
DRAWABLE = os.path.join(PROJECT, "app", "src", "main", "res", "drawable")
SVG2VD = os.path.join(HERE, "svg2vd.py")


def fetch(name: str, url: str, force: bool) -> None:
    os.makedirs(DRAWABLE, exist_ok=True)
    is_png = url.endswith(".png")
    raw_ext = ".png" if is_png else ".svg"
    raw = os.path.join(DRAWABLE, name + raw_ext)

    # Drop a stale sibling from the other extension so the resource name does
    # not resolve to the wrong file.
    for other_ext in (".png", ".svg"):
        other = os.path.join(DRAWABLE, name + other_ext)
        if other_ext != raw_ext and os.path.exists(other):
            os.remove(other)

    if not force:
        if is_png:
            if os.path.exists(raw) and os.path.getsize(raw) > 0:
                print("SKIP", name)
                return
        else:
            final = os.path.join(DRAWABLE, name + ".xml")
            if os.path.exists(final) and os.path.getsize(final) > 0:
                print("SKIP", name)
                return

    result = subprocess.run(
        ["curl.exe", "-f", "-L", "-o", raw, url], capture_output=True, text=True)
    if result.returncode != 0:
        print("FAIL", name, result.stderr.strip()[:120])
        if os.path.exists(raw):
            os.remove(raw)
        return

    if is_png:
        print("OK  ", name, "(png)")
        return

    converted = os.path.join(DRAWABLE, name + ".xml")
    conv = subprocess.run([sys.executable, SVG2VD, raw, converted],
                          capture_output=True, text=True)
    os.remove(raw)
    if conv.returncode != 0:
        print("FAIL", name, conv.stderr.strip()[-200:])
        return
    print("OK  ", name, "(svg->vd)")


def main() -> int:
    args = sys.argv[1:]
    force = "--force" in args
    args = [a for a in args if a != "--force"]
    if not args:
        print(__doc__)
        return 1
    for item in args:
        if "=" not in item:
            print("skip malformed arg:", item)
            continue
        name, url = item.split("=", 1)
        fetch(name, url, force)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
