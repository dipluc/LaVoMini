"""Measure the rendering details of a Figma node from the reference screenshot.

The dump has geometry but no paint. Everything the generator needs about the
look of a node — its fill, the colour of its glyphs, the size of its type and
the radius of its corners — is therefore measured from the rendered design.
"""
import os

from PIL import Image

REF_DIR = r"d:\Áo Sạch\.ref"


def reference_path(key):
    """Path of the reference PNG for a screen key such as 'AUTH01'."""
    for name in (f"screen-{key}.png", f"screen-{key.lower()}.png"):
        path = os.path.join(REF_DIR, name)
        if os.path.exists(path):
            return path
    return None


def _histogram(image, x, y, w, h):
    """Count the colours inside a rectangle."""
    px = image.load()
    x0, y0 = max(0, int(x)), max(0, int(y))
    x1 = min(image.width, int(x + w))
    y1 = min(image.height, int(y + h))
    if x1 <= x0 or y1 <= y0:
        return {}
    counts = {}
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            colour = px[xx, yy]
            counts[colour] = counts.get(colour, 0) + 1
    return counts


def sample_rect(image, x, y, w, h):
    """Most common colour inside a rectangle."""
    counts = _histogram(image, x, y, w, h)
    if not counts:
        return None
    return max(counts.items(), key=lambda item: item[1])[0]


def luminance(colour):
    r, g, b = colour
    return (r * 299 + g * 587 + b * 114) / 1000


def hex_of(colour):
    if colour is None:
        return None
    return "#%02X%02X%02X" % colour


def sample_text_colour(image, x, y, w, h):
    """The glyph colour of a text node.

    The node's own background is its dominant colour; the glyphs are the
    pixels that differ from it. On a light background the glyphs are the
    darkest pixels, and the other way round.
    """
    counts = _histogram(image, x, y, w, h)
    if not counts:
        return None
    background = max(counts.items(), key=lambda item: item[1])[0]
    glyphs = [c for c in counts if c != background]
    if not glyphs:
        return None
    if luminance(background) > 140:
        return min(glyphs, key=luminance)
    return max(glyphs, key=luminance)


def estimate_radius(image, x, y, w, h, fill):
    """The corner radius of a rounded rectangle, measured in pixels."""
    if not w or not h or w < 4 or h < 4:
        return 0
    px = image.load()
    x0, y0 = int(x), int(y)
    x1 = min(image.width - 1, int(x + w) - 1)
    y1 = min(image.height - 1, int(y + h) - 1)
    if x1 <= x0 or y1 <= y0:
        return 0

    limit = min((x1 - x0) // 2, (y1 - y0) // 2)
    for offset in range(0, limit + 1):
        if px[x0 + offset, y0] == fill:
            return offset
    for offset in range(0, limit + 1):
        if px[x0 + offset, y1] == fill:
            return offset
    return 0


def measure_text(image, x, y, w, h):
    """Measure a text node: its glyph colour and the height of its ink."""
    counts = _histogram(image, x, y, w, h)
    if not counts:
        return None, 0
    background = max(counts.items(), key=lambda item: item[1])[0]
    colour = sample_text_colour(image, x, y, w, h)

    px = image.load()
    x0, y0 = max(0, int(x)), max(0, int(y))
    x1 = min(image.width, int(x + w))
    y1 = min(image.height, int(y + h))
    top, bottom = None, None
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            if px[xx, yy] != background:
                if top is None:
                    top = yy
                bottom = yy
                break
    ink = 0 if top is None else bottom - top + 1
    return colour, ink


class ScreenPixels:
    """Everything measured from one reference screenshot.

    The reference may have been rendered at a different width than the design
    frame, so every coordinate is scaled by the ratio between the two.
    """

    def __init__(self, path, design_width=390):
        self.image = Image.open(path).convert("RGB")
        self.scale = self.image.width / float(design_width) if design_width else 1.0
        self.fills = {}
        self.texts = {}
        self.radii = {}

    def _box(self, x, y, w, h):
        s = self.scale
        return (x * s, y * s, w * s, h * s)

    def fill(self, node, x, y):
        key = node.id
        if key not in self.fills:
            w, h = node.w or 0, node.h or 0
            if w > 0 and h > 0:
                bx, by, bw, bh = self._box(x, y, w, h)
                colour = sample_rect(self.image, bx, by, bw, bh)
            else:
                colour = None
            self.fills[key] = colour
        return self.fills[key]

    def radius(self, node, x, y, fill):
        key = node.id
        if key not in self.radii:
            bx, by, bw, bh = self._box(x, y, node.w or 0, node.h or 0)
            self.radii[key] = estimate_radius(self.image, bx, by, bw, bh, fill)
        return self.radii[key]

    def text(self, node, x, y):
        key = node.id
        if key not in self.texts:
            w, h = node.w or 0, node.h or 0
            if w > 0 and h > 0:
                bx, by, bw, bh = self._box(x, y, w, h)
                colour, ink = measure_text(self.image, bx, by, bw, bh)
            else:
                colour, ink = None, 0
            self.texts[key] = (colour, ink)
        return self.texts[key]
