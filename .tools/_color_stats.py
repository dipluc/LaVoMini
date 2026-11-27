from collections import Counter
from figma_tree import parse
from ref_colors import build_all

screens = parse()
fills, texts = build_all(screens)
c = Counter()
for key, m in fills.items():
    c.update(m.values())
print("--- fills")
for k, v in c.most_common(40):
    print(v, k)
t = Counter()
for key, m in texts.items():
    t.update(m.values())
print("--- text glyph colours")
for k, v in t.most_common(30):
    print(v, k)
