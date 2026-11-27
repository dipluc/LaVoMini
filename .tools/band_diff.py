"""Compare the reference and the render band by band.

Each band is scored on how many pixels differ strongly, so the layout drift of
individual sections becomes visible.
"""
import sys

from PIL import Image, ImageChops

REF = r"d:\Áo Sạch\.ref\screen-01.png"
APP = r"d:\build_tmp\app_390.png"

BANDS = [
    ("status bar", 0, 36),
    ("brand row", 40, 72),
    ("address bar", 76, 132),
    ("hero", 136, 200),
    ("filter chips", 200, 244),
    ("shops header", 244, 288),
    ("shop cards", 288, 450),
    ("quick actions", 450, 566),
    ("services title", 566, 600),
    ("service tiles", 600, 680),
    ("active order", 680, 740),
    ("footer", 740, 790),
    ("bottom nav", 790, 960),
]


def main() -> int:
    ref = Image.open(REF).convert("RGB")
    app = Image.open(APP).convert("RGB")
    w = min(ref.width, app.width)
    h = min(ref.height, app.height)
    ref = ref.crop((0, 0, w, h))
    app = app.crop((0, 0, w, h))

    print(f"{'band':<16}{'mismatch':>10}   worst rows")
    total_bad = 0
    total_px = 0
    for name, top, bottom in BANDS:
        top = max(0, min(top, h - 1))
        bottom = max(top + 1, min(bottom, h))
        r = ref.crop((0, top, w, bottom))
        a = app.crop((0, top, w, bottom))
        diff = ImageChops.difference(r, a).convert("L")
        px = diff.load()
        bad = 0
        row_scores = []
        for y in range(bottom - top):
            n = sum(1 for x in range(w) if px[x, y] > 40)
            row_scores.append((top + y, n))
            bad += n
        total_bad += bad
        total_px += w * (bottom - top)
        worst = sorted(row_scores, key=lambda t: -t[1])[:4]
        worst_txt = ", ".join(f"y={y}:{n}" for y, n in worst if n > 0)
        pct = 100 * bad / (w * (bottom - top))
        print(f"{name:<16}{pct:>9.1f}%   {worst_txt}")

    print(f"\noverall {100 * total_bad / total_px:.1f}%")
    return 0


if __name__ == "__main__":
    sys.exit(main())
