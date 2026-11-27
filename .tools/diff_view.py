"""Visualise where an app screenshot differs from its Figma reference.

Renders three panels for one screen:
  * the reference frame,
  * the app screenshot,
  * a diff heat map (pixels above the colour threshold are painted red).

The status bar is cropped from the app shot and the reference is re-scaled to
the frame's dp height, matching the comparison done by bulk_capture.py.

Usage:
    python diff_view.py SP03 [SP04 ...]
"""
import os
import sys

from PIL import Image, ImageChops, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
SHOT_DIR = os.path.join(PROJECT, ".shot")
REF_DIR = os.path.join(PROJECT, ".ref")
OUT_DIR = os.path.join(PROJECT, ".shot", "diff")

sys.path.insert(0, HERE)
from bulk_capture import FRAME_H  # noqa: E402

TOP = 24
THRESHOLD = 60


def load_pair(key):
    shot_path = os.path.join(SHOT_DIR, f"screen-{key}.png")
    ref = None
    for cand in (f"screen-{key}.png", f"screen-{key.lower()}.png"):
        p = os.path.join(REF_DIR, cand)
        if os.path.exists(p):
            ref = p
            break
    if ref is None:
        return None
    shot = Image.open(shot_path).convert("RGB")
    r = Image.open(ref).convert("RGB")
    if r.width != 390:
        r = r.resize((390, round(r.height * 390 / r.width)), Image.LANCZOS)
    frame_h = FRAME_H.get(key)
    if frame_h:
        r = r.resize((390, round(frame_h)), Image.LANCZOS)
    return shot, r


def heatmap(a, b):
    """Red overlay on pixels where the two crops differ beyond threshold."""
    diff = ImageChops.difference(a, b)
    data = diff.tobytes()
    mask = Image.new("L", a.size, 0)
    mask.putdata([
        255 if abs(data[i]) + abs(data[i + 1]) + abs(data[i + 2]) > THRESHOLD else 0
        for i in range(0, len(data), 3)
    ])
    out = a.copy()
    red = Image.new("RGB", a.size, (255, 0, 0))
    return Image.composite(red, out, mask)


def band_report(a, b, rows=20):
    """Percentage of differing pixels per horizontal band, to locate the area."""
    diff = ImageChops.difference(a, b)
    data = diff.tobytes()
    w, h = a.size
    out = []
    band = max(1, h // rows)
    for y0 in range(0, h, band):
        y1 = min(h, y0 + band)
        bad = 0
        total = 0
        for y in range(y0, y1):
            for x in range(w):
                i = (y * w + x) * 3
                total += 1
                if abs(data[i]) + abs(data[i + 1]) + abs(data[i + 2]) > THRESHOLD:
                    bad += 1
        out.append((y0, y1, 100.0 * bad / max(1, total)))
    return out


def render(key):
    pair = load_pair(key)
    if pair is None:
        print(key, "no reference")
        return
    shot, ref = pair
    hc = min(shot.height, ref.height - TOP)
    a_top = shot.crop((0, 0, 390, hc))
    b_top = ref.crop((0, TOP, 390, TOP + hc))

    heat = heatmap(a_top, b_top)
    canvas = Image.new("RGB", (390 * 3 + 20, hc + 20), (255, 255, 255))
    canvas.paste(b_top, (0, 0))
    canvas.paste(a_top, (400, 0))
    canvas.paste(heat, (800, 0))
    draw = ImageDraw.Draw(canvas)
    draw.text((5, hc + 5), "REFERENCE", fill=(0, 0, 0))
    draw.text((405, hc + 5), "APP", fill=(0, 0, 0))
    draw.text((805, hc + 5), "DIFF", fill=(200, 0, 0))

    os.makedirs(OUT_DIR, exist_ok=True)
    out = os.path.join(OUT_DIR, f"diff-{key}.png")
    canvas.save(out)
    print(key, "->", os.path.relpath(out, PROJECT), canvas.size)

    print("  bands (y0-y1 : %diff):")
    for y0, y1, pct in band_report(a_top, b_top):
        if pct > 1.0:
            print(f"    {y0:4d}-{y1:4d} : {pct:5.1f}%")


def main() -> int:
    for key in sys.argv[1:]:
        render(key)
    return 0


if __name__ == "__main__":
    sys.exit(main())
