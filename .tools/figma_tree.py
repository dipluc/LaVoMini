"""Parse the Figma design dump into a tree of positioned nodes.

The dump contains one line per node with its id, name and absolute-ish
geometry. Frames nest by indentation, so the parser rebuilds the hierarchy and
resolves each child's position relative to its parent.
"""
import html
import json
import re
import sys

DUMP = r"C:\Users\thanh\.cursor\projects\d-o-S-ch\agent-tools\c2bdb547-1f95-4294-b315-a27af9c2f1c9.txt"

NODE_RE = re.compile(
    r'^\s*<(frame|text|rounded-rectangle|vector) id="([^"]*)" name="([^"]*)"'
    r'(?: x="([^"]*)")?(?: y="([^"]*)")?(?: width="([^"]*)")?(?: height="([^"]*)")?'
    r'(?: fill="([^"]*)")?(?: stroke="([^"]*)")?'
)
OPEN_TAG_RE = re.compile(r'<(frame|text|rounded-rectangle|vector)\b')
ATTRIBUTE_RE = re.compile(r'([\w-]+)="([^"]*)"')

SCREEN_RE = re.compile(r"^(AUTH|KH|SP|SHOP|NV|AD|ECO)\d+")


def to_float(value):
    if value is None:
        return None
    try:
        return float(value)
    except ValueError:
        return None


class Node:
    def __init__(self, tag, node_id, name, x, y, w, h, fill, stroke, depth):
        self.tag = tag
        self.id = node_id
        self.name = name
        self.x = x
        self.y = y
        self.w = w
        self.h = h
        self.fill = fill
        self.stroke = stroke
        self.depth = depth
        self.children = []

    def absolute(self):
        """Position of the node relative to the canvas."""
        return self.x, self.y

    def to_dict(self):
        return {
            "tag": self.tag,
            "id": self.id,
            "name": self.name,
            "x": self.x,
            "y": self.y,
            "w": self.w,
            "h": self.h,
            "fill": self.fill,
            "stroke": self.stroke,
            "children": [c.to_dict() for c in self.children],
        }


def parse(path=DUMP):
    """Return {screen_name: root_node} for every screen frame in the dump."""
    text = open(path, encoding="utf-8").read()
    screens = {}
    stack = []

    for match in OPEN_TAG_RE.finditer(text):
        start = match.start()
        end = text.find(">", match.end())
        if end < 0:
            continue
        tag_text = text[start:end + 1]
        attrs = dict(ATTRIBUTE_RE.findall(tag_text))
        if "id" not in attrs or "name" not in attrs:
            continue

        line_start = text.rfind("\n", 0, start) + 1
        indent = text[line_start:start]
        depth = len(indent) // 2
        name = html.unescape(attrs["name"])
        node = Node(match.group(1), attrs["id"], name,
                    to_float(attrs.get("x")), to_float(attrs.get("y")),
                    to_float(attrs.get("width")), to_float(attrs.get("height")),
                    attrs.get("fill"), attrs.get("stroke"), depth)

        while stack and stack[-1].depth >= depth:
            stack.pop()

        if stack:
            node.parent = stack[-1]
            stack[-1].children.append(node)
        else:
            node.parent = None

        if node.tag == "frame" and SCREEN_RE.match(name):
            screens[name] = node

        stack.append(node)

    return screens


if __name__ == "__main__":
    screens = parse()
    print(f"parsed {len(screens)} screens")
    if len(sys.argv) > 1:
        target = sys.argv[1]
        for name, root in screens.items():
            if target.lower() in name.lower():
                print(json.dumps(root.to_dict(), ensure_ascii=False, indent=2)[:4000])
