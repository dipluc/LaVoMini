from collections import Counter
from figma_tree import parse

screens = parse()
c = Counter()
shapes = Counter()
for name, root in screens.items():
    c[tuple(ch.name.split(" ")[0] for ch in root.children)] += 1
    for ch in root.children:
        for g in ch.children:
            shapes[g.name] += 1
for k, v in c.most_common():
    print(v, k)
print("---- shapes")
for k, v in shapes.most_common(40):
    print(v, repr(k))
