from collections import Counter
from figma_tree import parse

screens = parse()
c = Counter()
per = {}
for name, root in screens.items():
    local = Counter()
    stack = [root]
    while stack:
        n = stack.pop()
        c[n.tag] += 1
        local[n.tag] += 1
        stack.extend(n.children)
    per[name] = local
print(c)
print("screens", len(screens))
for k in list(per)[:5]:
    print(k, per[k])
