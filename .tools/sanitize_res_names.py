"""Normalise VectorDrawable file names to valid Android resource names."""
import os
import re
import sys

DST = r"d:\Áo Sạch\app\src\main\res\drawable"


def sanitize(name: str) -> str:
    name = name.lower()
    name = re.sub(r"[^a-z0-9_]", "_", name)
    name = re.sub(r"_+", "_", name)
    return name.strip("_")


def main() -> int:
    renamed: list[tuple[str, str]] = []
    for entry in sorted(os.listdir(DST)):
        if not entry.endswith(".xml"):
            continue
        path = os.path.join(DST, entry)
        stem = os.path.splitext(entry)[0]
        clean = sanitize(stem)
        if clean == stem:
            continue
        target = os.path.join(DST, clean + ".xml")
        if os.path.exists(target):
            os.remove(path)
            continue
        os.rename(path, target)
        renamed.append((entry, clean + ".xml"))

    print(f"renamed={len(renamed)}")
    for old, new in renamed:
        print("  ", old, "->", new)
    return 0


if __name__ == "__main__":
    sys.exit(main())
