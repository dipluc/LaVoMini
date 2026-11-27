"""List every screen in the Figma dump with its node id and size."""
import json
import sys

from figma_tree import parse
from gen_common import screen_key

OUT = r"d:\Áo Sạch\.tools\screens.json"

screens = parse()
index = []
for name, root in screens.items():
    index.append({
        "key": screen_key(name),
        "name": name,
        "nodeId": root.id,
        "width": root.w,
        "height": root.h,
    })

index.sort(key=lambda s: s["key"])
with open(OUT, "w", encoding="utf-8") as handle:
    json.dump(index, handle, ensure_ascii=False, indent=2)

for item in index:
    print(f'{item["key"]:<8} {item["nodeId"]:<8} '
          f'{item["width"]:.0f}x{item["height"]:.0f}  {item["name"]}')
print(f"\n{len(index)} screens -> {OUT}")
