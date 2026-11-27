from PIL import Image
from collections import Counter
from measure import reference_path

img = Image.open(reference_path("AUTH01")).convert("RGB")


def darkest_in(x, y, w, h, top=8):
    px = img.load()
    counts = Counter()
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            counts[px[xx, yy]] += 1
    items = counts.most_common()
    return items[:top]


for name, (x, y, w, h) in {
    "title GiaetHub": (36, 244, 318, 39),
    "subtitle": (36, 371, 318, 15),
    "label SDT": (16, 479, 358, 17),
    "input SDT": (16, 502, 358, 50),
    "quên mk": (16, 833, 358, 17),
    "terms": (16, 864, 358, 15),
    "footer link": (16, 970, 358, 15),
}.items():
    print(name, darkest_in(x, y, w, h, 6))
