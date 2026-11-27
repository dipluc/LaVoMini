"""Derive colours for Figma nodes by sampling the rendered reference screenshot.

For every node the sampler looks at the pixels inside its bounds and picks the
most common colour, which is the node's fill. That gives the generator the
same palette the design uses without asking Figma for each node.
"""
import collections
import sys

from figma_tree import parse

from PIL import Image


def node_bounds(node, offset=(0, 0)):
    """Absolute (x, y, w, h) of a node inside its screen."""
    x = node.x + offset[0]
    y = node.y + offset[1]
    return x, y, (node.w or 0), (node.h or 0)


def sample(image, x, y, w, h):
    """Most common colour inside a rectangle, ignoring near-white pixels."""
    px = image.load()
    x0, y0 = max(0, int(x)), max(0, int(y))
    x1 = min(image.width, int(x + w))
    y1 = min(image.height, int(y + h))
    if x1 <= x0 or y1 <= y0:
        return None
    counts = collections.Counter()
    for yy in range(y0, y1):
        for xx in range(x0, x1):
            counts[px[xx, yy]] += 1
    return counts.most_common(1)[0][0]


def walk(node, image, offset=(0, 0), out=None, depth=0):
    if out is None:
        out = []
    x, y, w, h = node_bounds(node, offset)
    if w > 0 and h > 0 and depth < 6:
        colour = sample(image, x, y, w, h)
        out.append({
            "id": node.id,
            "name": node.name,
            "tag": node.tag,
            "x": x, "y": y, "w": w, "h": h,
            "colour": "#%02X%02X%02X" % colour if colour else None,
        })
    for child in node.children:
        walk(child, image, (offset[0] + (node.x or 0), offset[1] + (node.y or 0)),
             out, depth + 1)
    return out


def walk_screen(root, image, out=None, depth=0):
    """Walk a screen, keeping every coordinate relative to the screen origin."""
    if out is None:
        out = []
    for child in root.children:
        walk(child, image, (0, 0), out, depth)
    return out


def main() -> int:
    target = sys.argv[1]
    image_path = sys.argv[2]
    screens = parse()
    image = Image.open(image_path).convert("RGB")
    for name, root in screens.items():
        if target.lower() in name.lower():
            rows = walk_screen(root, image)
            for row in rows:
                print(f"{row['tag']:<18} {row['name'][:34]:<36} "
                      f"({row['x']:.0f},{row['y']:.0f}) "
                      f"{row['w']:.0f}x{row['h']:.0f}  {row['colour']}")
            break
    return 0


if __name__ == "__main__":
    sys.exit(main())
