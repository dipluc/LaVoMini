"""Check that each design element of the home screen is present in the render.

The reference frame is 390x960 logical px; the emulator renders at a different
density, so everything is compared in logical dp.
"""
from PIL import Image

REF = r"d:\Áo Sạch\.ref\screen-01.png"
APP = r"d:\build_tmp\shot01.png"
DENSITY = 420
DPI = 160

COLORS = {
    "brand_800": (7, 80, 88),
    "brand_100": (233, 250, 248),
    "mint_gradient": (232, 250, 248),
    "sand_gradient": (255, 249, 236),
    "nav_bar": (246, 249, 248),
    "chip_selected": (61, 75, 77),
}


def load(path: str) -> Image.Image:
    return Image.open(path).convert("RGB")


def find_colour(im: Image.Image, target, tolerance: int = 12):
    """Return (count, bbox) of pixels close to the target colour."""
    w, h = im.size
    px = im.load()
    min_x, min_y, max_x, max_y = w, h, 0, 0
    count = 0
    step = 1
    for y in range(0, h, step):
        for x in range(0, w, step):
            r, g, b = px[x, y]
            if (abs(r - target[0]) <= tolerance and abs(g - target[1]) <= tolerance
                    and abs(b - target[2]) <= tolerance):
                count += 1
                min_x = min(min_x, x)
                min_y = min(min_y, y)
                max_x = max(max_x, x)
                max_y = max(max_y, y)
    if count == 0:
        return 0, None
    return count, (min_x, min_y, max_x, max_y)


def main() -> int:
    ref = load(REF)
    app = load(APP)
    scale = app.width / DENSITY * DPI  # app pixels per logical dp

    print(f"reference: {ref.size}  (logical 390x960)")
    print(f"app:       {app.size}  (logical {app.width / DENSITY * DPI:.0f}"
          f"x{app.height / DENSITY * DPI:.0f} dp)\n")

    for name, colour in COLORS.items():
        r_count, r_bbox = find_colour(ref, colour)
        a_count, a_bbox = find_colour(app, colour)
        r_pos = (f"x{r_bbox[0]}-{r_bbox[2]} y{r_bbox[1]}-{r_bbox[3]}"
                 if r_bbox else "-")
        a_pos = (f"x{a_bbox[0] / scale:.0f}-{a_bbox[2] / scale:.0f} "
                 f"y{a_bbox[1] / scale:.0f}-{a_bbox[3] / scale:.0f}"
                 if a_bbox else "-")
        print(f"{name:16} ref n={r_count:<7} {r_pos}")
        print(f"{'':16} app n={a_count:<7} {a_pos}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
