"""Download the Figma assets for the GiặtHub screens into res/drawable."""
import os
import subprocess
import sys

DST = r"d:\Áo Sạch\app\src\main\res\drawable"

ASSETS = {
    # raster illustrations
    "gh_map_bg": "https://www.figma.com/api/mcp/asset/dfc9326b-324a-48b9-a04d-014bbcf1ad00.png",
    "gh_progress_clock": "https://www.figma.com/api/mcp/asset/1d63a772-1ed1-412f-a648-e27f7c71bcad.png",
    "gh_shop_illustration": "https://www.figma.com/api/mcp/asset/065c00a3-ab6d-4eee-a723-f3e4c8fd982d.png",
    "gh_nav_home": "https://www.figma.com/api/mcp/asset/584f37ec-3ade-4063-8a3f-fa03d185241c.png",
    "gh_nav_orders": "https://www.figma.com/api/mcp/asset/944e3823-9dab-4ea1-ac2b-ceea33d23f8a.png",
    "gh_nav_notifications": "https://www.figma.com/api/mcp/asset/ea71bf4d-5b63-4e9e-b53a-5ef1b716ae28.png",
    "gh_nav_account": "https://www.figma.com/api/mcp/asset/82deeaf1-4dd5-47ec-a181-c25cfced192a.png",
    # vectors
    "gh_bell": "https://www.figma.com/api/mcp/asset/d2e3ad47-8269-4589-8c5e-303019197b91.svg",
    "gh_pin": "https://www.figma.com/api/mcp/asset/eaffabf6-d4bd-4ec9-a4d7-e25bfb886727.svg",
    "gh_chevron": "https://www.figma.com/api/mcp/asset/b1064c8c-9206-4782-b3ad-c6e8a943d3bb.svg",
    "gh_status_bar": "https://www.figma.com/api/mcp/asset/17686134-8f2f-4fbe-8534-2f2ebe9761fc.svg",
    "gh_chevron_1": "https://www.figma.com/api/mcp/asset/e7d6c939-88b9-4c9d-b025-e79498cfa4c5.svg",
    "gh_ground_shadow": "https://www.figma.com/api/mcp/asset/b7106a99-3bab-4710-b5ce-1fc4d7bafd6b.svg",
    "gh_washing_machine": "https://www.figma.com/api/mcp/asset/994ae416-eca8-4279-a219-94d81b8eafe3.svg",
    "gh_folded_towel": "https://www.figma.com/api/mcp/asset/c90331f5-bf2e-4006-8a11-22900cf336da.svg",
    "gh_ground_shadow_1": "https://www.figma.com/api/mcp/asset/5d312823-c5ce-4915-a623-1f9c4454c493.svg",
    "gh_washing_machine_1": "https://www.figma.com/api/mcp/asset/3b3d7352-7014-43fd-846d-862bce901f54.svg",
    "gh_folded_towel_1": "https://www.figma.com/api/mcp/asset/77760264-2237-477b-b88c-2d15bde5d889.svg",
    "gh_shirt": "https://www.figma.com/api/mcp/asset/6b93004c-47af-4e52-888d-145f41440c97.svg",
    "gh_bag": "https://www.figma.com/api/mcp/asset/66fa0939-b24d-4075-bd75-20ca53baa169.svg",
    "gh_shield": "https://www.figma.com/api/mcp/asset/3ad38ea1-632d-4b95-aab3-9b9d93b17ae3.svg",
}

os.makedirs(DST, exist_ok=True)
for name, url in ASSETS.items():
    ext = ".png" if url.endswith(".png") else ".svg"
    target = os.path.join(DST, name + ext)
    # remove any stale sibling with a different extension
    for other_ext in (".png", ".svg"):
        other = os.path.join(DST, name + other_ext)
        if other_ext != ext and os.path.exists(other):
            os.remove(other)
    if os.path.exists(target) and os.path.getsize(target) > 0:
        print("SKIP", name)
        continue
    r = subprocess.run(["curl.exe", "-f", "-L", "-o", target, url],
                       capture_output=True, text=True)
    print("OK" if r.returncode == 0 else "FAIL", name,
          os.path.getsize(target) if os.path.exists(target) else 0)
