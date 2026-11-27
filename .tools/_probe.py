from PIL import Image
from measure import reference_path, sample_rect

OFF = 100  # content frame starts below the 100dp top bar
img = Image.open(reference_path("AUTH01")).convert("RGB")
spots = {
    "card hero": (16, 20 + OFF, 358, 306),
    "hero icon": (36, 40 + OFF, 112, 112),
    "title giat": (36, 144 + OFF, 318, 39),
    "label SDT": (16, 379 + OFF, 358, 17),
    "input SDT": (16, 402 + OFF, 358, 50),
    "button TTT": (16, 466 + OFF, 358, 48),
    "label email": (16, 559 + OFF, 358, 17),
    "input email": (16, 582 + OFF, 358, 50),
    "card MK": (16, 646 + OFF, 358, 73),
    "quên mk": (16, 733 + OFF, 358, 17),
    "footer bg": (0, 899, 390, 100),
    "btn footer": (16, 913, 358, 48),
}
for k, (x, y, w, h) in spots.items():
    print(f"{k:14s} {sample_rect(img, x, y, w, h)}")
