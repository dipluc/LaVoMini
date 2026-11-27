"""Report the vertical position of each key element in both images.

Detects elements by their distinctive colour and prints the logical y of the
top and bottom edge, so layout drift can be corrected precisely.
"""
import sys

from PIL import Image

REF = r"d:\Áo Sạch\.ref\screen-01.png"
APP = r"d:\build_tmp\app_390.png"

TARGETS = [
    ("chip selected (dark)", (61, 75, 77), 16),
    ("white card", (255, 255, 255), 6),
    ("brand text", (7, 80, 88), 18),
    ("mint gradient", (232, 250, 248), 10),
    ("sand gradient", (255, 249, 236), 10),
    ("nav bar surface", (246, 249, 248), 8),
    ("icon tile bg", (233, 250, 248), 10),
]


def profile(path: str):
    im = Image.open(path).convert("RGB")
    w, h = im.size
    px = im.load()
    out = {}
    for name, target, tol in TARGETS:
        # count matches per row
        rows = []
        for y in range(h):
            n = 0
            for x in range(0, w, 2):
                r, g, b = px[x, y]
                if (abs(r - target[0]) <= tol and abs(g - target[1]) <= tol
                        and abs(b - target[2]) <= tol):
                    n += 1
            rows.append(n)
        # group contiguous runs that are wide enough to be a real element
        runs = []
        start = None
        for y, n in enumerate(rows + [0]):
            wide = n >= 40
            if wide and start is None:
                start = y
            elif not wide and start is not None:
                if y - start >= 8:
                    runs.append((start, y))
                start = None
        out[name] = runs
    return out, im.size


def main() -> int:
    ref_runs, ref_size = profile(REF)
    app_runs, app_size = profile(APP)
    print(f"reference {ref_size}   app {app_size}\n")
    for name, _t, _tol in TARGETS:
        print(name)
        print(f"  ref: {ref_runs[name][:10]}")
        print(f"  app: {app_runs[name][:10]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
