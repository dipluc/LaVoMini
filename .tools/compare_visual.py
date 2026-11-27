"""Compare the rendered Android screen against the Figma reference.

Both images are normalised to the same logical width so structural elements
(white cards, coloured blocks, the floating nav bar) can be matched by their
vertical band positions.
"""
import sys

from PIL import Image

REF = r"d:\Áo Sạch\.ref\screen-01.png"
APP = r"d:\build_tmp\shot01.png"


def bands(path: str, width: int = 390) -> list[tuple[int, int, str]]:
    """Return (top, bottom, label) bands detected down a vertical scanline."""
    im = Image.open(path).convert("RGB")
    scale = im.width / width
    x = int(im.width * 0.5)
    rows: list[tuple[int, str]] = []
    for y in range(0, im.height, max(1, scale // 2)):
        rows.append((y, im.getpixel((x, y))))

    out: list[tuple[int, int, str]] = []
    start = 0
    prev = rows[0][1]
    for y, colour in rows[1:]:
        if colour != prev:
            if y - start > 6 * scale:
                out.append((int(start / scale), int(y / scale), f"{prev}"))
            start = y
            prev = colour
    out.append((int(start / scale), int(rows[-1][0] / scale), f"{prev}"))
    return out


def main() -> int:
    ref = Image.open(REF).convert("RGB")
    app = Image.open(APP).convert("RGB")
    print(f"reference {ref.size}   app {app.size}")

    print("\n--- reference vertical bands (x = centre) ---")
    for top, bottom, colour in bands(REF):
        print(f"  {top:4d}-{bottom:4d}  {colour}")

    print("\n--- app vertical bands (x = centre) ---")
    for top, bottom, colour in bands(APP):
        print(f"  {top:4d}-{bottom:4d}  {colour}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
