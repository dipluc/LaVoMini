from PIL import Image
from measure import reference_path, sample_rect

img = Image.open(reference_path("AUTH01")).convert("RGB")
px = img.load()
# hero card starts at x=16,y=120 size 358x306
y = 120
print("row 120:", [px[x, y] for x in range(10, 45)])
fill = sample_rect(img, 16, 120, 358, 306)
print("fill", fill)
for x in range(14, 40):
    print(x, px[x, 120])
