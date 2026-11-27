"""Download a reference screenshot from a Figma asset URL into .ref/.

Usage:
    python fetch_reference.py <name> <url>
"""
import os
import subprocess
import sys

REF = r"d:\Áo Sạch\.ref"


def main() -> int:
    if len(sys.argv) < 3:
        print(__doc__)
        return 1
    name = sys.argv[1]
    url = sys.argv[2]
    os.makedirs(REF, exist_ok=True)
    target = os.path.join(REF, name + ".png")
    result = subprocess.run(
        ["curl.exe", "-f", "-L", "-o", target, url],
        capture_output=True, text=True)
    if result.returncode != 0:
        print("FAIL", name, result.stderr.strip()[:160])
        return 1
    print("OK", name, os.path.getsize(target), "bytes ->", target)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
