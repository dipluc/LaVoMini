import sys
from figma_tree import parse

screens = parse()
target = sys.argv[1]
for name, root in screens.items():
    if name.split(" ")[0] == target:
        def walk(n, d=0):
            print(" " * d + f"[{n.tag}] {n.name!r} x={n.x} y={n.y} w={n.w} h={n.h}")
            for c in n.children:
                walk(c, d + 2)
        walk(root)
        break
