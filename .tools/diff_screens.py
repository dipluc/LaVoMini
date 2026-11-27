"""Side-by-side and diff report for the Figma reference vs the Android render."""
import sys

from PIL import Image, ImageChops

REF = r"d:\Áo Sạch\.ref\screen-01.png"
APP = r"d:\build_tmp\app_390.png"


def main() -> int:
    ref = Image.open(REF).convert("RGB")
    app = Image.open(APP).convert("RGB")

    height = min(ref.height, app.height)
    ref = ref.crop((0, 0, ref.width, height))
    app = app.crop((0, 0, app.width, height))

    print(f"reference {ref.size}   app {app.size}\n")

    # Structural comparison: where do large colour regions differ?
    diff = ImageChops.difference(ref, app).convert("L")
    w, h = diff.size
    px = diff.load()
    rows = []
    for y in range(h):
        strong = sum(1 for x in range(0, w, 4) if px[x, y] > 40)
        rows.append((y, strong))
    print("Rows with the largest structural differences (y, mismatched samples):")
    for y, count in sorted(rows, key=lambda r: -r[1])[:25]:
        print(f"  y={y:4d}  {count:4d}")

    total = sum(c for _, c in rows)
    samples = sum(1 for _ in rows) * (w // 4)
    print(f"\nmean structural mismatch: {100 * total / samples:.1f}%")

    diff.save(r"d:\build_tmp\diff.png")
    side = Image.new("RGB", (ref.width * 2 + 12, height), (255, 0, 0))
    side.paste(ref, (0, 0))
    side.paste(app, (ref.width + 12, 0))
    side.save(r"d:\build_tmp\side_by_side.png")
    print("wrote diff.png and side_by_side.png")
    return 0


if __name__ == "__main__":
    sys.exit(main())
