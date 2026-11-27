"""Compare the vertical position of key views against the Figma reference."""
import re
import subprocess
import sys

SDK = r"C:\Users\thanh\AppData\Local\Android\Sdk"
ADB = SDK + r"\platform-tools\adb.exe"

# Logical (dp) tops measured from the Figma frame 3:3.
# The "Shop gần bạn" block has its origin at y=144, so its children are
# shifted by that amount to get absolute positions.
FIGMA = {
    "header": 0,
    "addressBar": 83,
    "heroTitle": 144,
    "chips": 206,
    "shopsTitle": 255,
    "shopCardOne": 289,
    "actionOrder": 465,
    "servicesTitle": 591,
    "serviceWashDry": 622,
    "activeOrder": 731,
    "bottomNav": 864,
}

WANTED = set(FIGMA)


def main() -> int:
    subprocess.run([ADB, "shell", "uiautomator", "dump", "/sdcard/ui.xml"],
                   capture_output=True)
    subprocess.run([ADB, "pull", "/sdcard/ui.xml", r"d:\build_tmp\ui.xml"],
                   capture_output=True)
    xml = open(r"d:\build_tmp\ui.xml", encoding="utf-8").read()

    found = {}
    for match in re.finditer(r"<node[^>]*>", xml):
        node = match.group(0)
        rid = re.search(r'resource-id="([^"]*)"', node)
        bounds = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
        if not rid or not bounds:
            continue
        name = rid.group(1).split("/")[-1]
        if name in WANTED and name not in found:
            found[name] = (int(bounds.group(2)), int(bounds.group(4)))

    # The emulator is 1024px wide at 420dpi -> 411dp, while the Figma frame is
    # 390dp wide, so positions are compared in dp after normalising the width.
    scale = 1024 / 411
    print(f"{'view':<16}{'figma dp':>10}{'app dp':>10}{'delta':>9}")
    for name, figma_top in FIGMA.items():
        if name not in found:
            print(f"{name:<16}{figma_top:>10}{'-':>10}{'-':>9}")
            continue
        top, _bottom = found[name]
        app_top = top / scale
        print(f"{name:<16}{figma_top:>10}{app_top:>10.0f}{app_top - figma_top:>+9.0f}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
