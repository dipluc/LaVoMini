from collections import Counter
from figma_tree import parse

screens = parse()
foot = Counter()
top = Counter()
for name, root in screens.items():
    for ch in root.children:
        if ch.name.startswith("Hành động"):
            foot[(ch.h, len(ch.children))] += 1
            for c in ch.children:
                foot[("child", c.name.split(" ")[0], c.y)] += 1
        if ch.name.startswith("Nội dung"):
            top[("content", ch.h)] += 1
for k, v in foot.most_common(30):
    print(v, k)
print("---")
for k, v in top.most_common(10):
    print(v, k)
