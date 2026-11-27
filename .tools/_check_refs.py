import json, os
from PIL import Image

REF = r"d:\Áo Sạch\.ref"
meta = json.load(open(r"d:\Áo Sạch\.tools\screens.json", encoding="utf-8"))
print(type(meta), len(meta))
items = list(meta.items())[:3] if isinstance(meta, dict) else meta[:3]
print(items)
for name in sorted(os.listdir(REF)):
    if not name.startswith("screen-") or not name.endswith(".png"):
        continue
    key = name[len("screen-"):-4]
    im = Image.open(os.path.join(REF, name))
    entry = meta.get(key) if isinstance(meta, dict) else None
    print(key, im.size, entry)
