from PIL import Image
from measure import reference_path

img = Image.open(reference_path("AUTH01")).convert("RGB")
img.save(r"d:\build_tmp\auth01_full.png")
img.crop((0, 100, 390, 480)).save(r"d:\build_tmp\auth01_a.png")
img.crop((0, 460, 390, 999)).save(r"d:\build_tmp\auth01_b.png")
print("ok")
