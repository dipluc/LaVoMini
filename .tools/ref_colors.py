"""Load the reference screenshots and derive the fill colour of every node.

The Figma dump carries geometry but no paint information. Sampling the rendered
reference PNG inside each node's bounds recovers the colour the designer used,
which is what lets the generated layouts match the design.

Two kinds of colour are extracted:

``fills``
    the dominant (background) colour of a node's box, and
``texts``
    the colour of the glyphs inside a text node, i.e. the extreme colour that
    differs from the node's own background.
"""
import os

from PIL import Image

from figma_tree import parse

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


def sample_text_colour(image, x, y, w, h):
    """The glyph colour of a text node.

    The background of a text node is its dominant colour; the glyphs are the
    pixels that differ from it. When the background is light the glyphs are
    the darkest pixels, and the other way round.
    """
    counts = _histogram(image, x, y, w, h)
    if not counts:
        return None
    background = max(counts.items(), key=lambda item: item[1])[0]
    bg_lum = luminance(background)
    glyphs = [c for c in counts if c != background]
    if not glyphs:
        return None
    if bg_lum > 140:
        return min(glyphs, key=luminance)
    return max(glyphs, key=luminance)


def colours_for(root, image):
    """Map node id -> '#RRGGBB' for the fill of every node of a screen."""
    colours = {}

    def walk(node, offset_x, offset_y, depth):
        x = offset_x + (node.x or 0)
        y = offset_y + (node.y or 0)
        w, h = node.w or 0, node.h or 0
        if w > 0 and h > 0 and depth <= 6:
            colour = sample_rect(image, x, y, w, h)
            if colour:
                colours[node.id] = "#%02X%02X%02X" % colour
        for child in node.children:
            walk(child, x, y, depth + 1)

    # The root frame carries its canvas position; the screen itself starts at
    # the origin, so the walk begins there.
    walk(root, -(root.x or 0), -(root.y or 0), 0)
    return colours


def text_colours_for(root, image):
    """Map node id -> '#RRGGBB' for the glyph colour of every text node."""
    colours = {}

    def walk(node, offset_x, offset_y, depth):
        x = offset_x + (node.x or 0)
        y = offset_y + (node.y or 0)
        w, h = node.w or 0, node.h or 0
        if node.tag == "text" and w > 0 and h > 0:
            colour = sample_text_colour(image, x, y, w, h)
            if colour:
                colours[node.id] = "#%02X%02X%02X" % colour
        for child in node.children:
            walk(child, x, y, depth + 1)

    walk(root, -(root.x or 0), -(root.y or 0), 0)
    return colours


def build_colour_map(screens=None):
    """Return {screen_key: {node_id: colour}} for every screen with a reference."""
    screens = screens if screens is not None else parse()
    result = {}
    for name, root in screens.items():
        from gen_common import screen_key
        key = screen_key(name)
        path = reference_path(key)
        if not path:
            continue
        image = Image.open(path).convert("RGB")
        result[key] = colours_for(root, image)
    return result


def build_all(screens=None):
    """Return (fills, texts) colour maps for every screen with a reference."""
    screens = screens if screens is not None else parse()
    fills, texts = {}, {}
    for name, root in screens.items():
        from gen_common import screen_key
        key = screen_key(name)
        path = reference_path(key)
        if not path:
            continue
        image = Image.open(path).convert("RGB")
        fills[key] = colours_for(root, image)
        texts[key] = text_colours_for(root, image)
    return fills, texts
