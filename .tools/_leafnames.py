from collections import Counter
from figma_tree import parse

screens = parse()
names = Counter()
for name, root in screens.items():
    stack = [root]
    while stack:
        n = stack.pop()
        if n.tag == "frame" and not n.children:
            names[(n.w, n.h, n.name)] += 1
        stack.extend(n.children)
for k, v in names.most_common(60):
    print(v, k)
