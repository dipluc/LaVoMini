from collections import Counter
from figma_tree import parse
from gen_common import screen_key

screens = parse()
leaf_frames = 0
text_in_frames = 0
shapes = 0
names = Counter()
sizes = []
for name, root in screens.items():
    stack = [root]
    while stack:
        n = stack.pop()
        if n.tag == "frame":
            if not n.children:
                leaf_frames += 1
                sizes.append((n.w, n.h, n.name))
                names[n.name.split()[0][:14]] += 1
            elif all(c.tag == "text" for c in n.children):
                text_in_frames += 1
        elif n.tag == "rounded-rectangle":
            shapes += 1
        stack.extend(n.children)
print("leaf frames", leaf_frames)
print("text-only frames", text_in_frames)
print("shapes", shapes)
print("leaf name prefixes:", names.most_common(30))
print("sample sizes:", sizes[:20])
tiny = [s for s in sizes if s[0] and s[1] and (s[0] < 8 or s[1] < 8)]
print("tiny leaves", len(tiny), tiny[:10])
big = [s for s in sizes if s[0] and s[1] and (s[0] > 200 or s[1] > 200)]
print("big leaves", len(big), big[:20])
