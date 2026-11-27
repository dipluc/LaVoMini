"""Print the on-screen bounds of interesting views from a uiautomator dump."""
import re
import sys

WANTED = {
    "mapBackground", "mapVeil", "addressBar", "header", "pageFade", "main",
    "heroTitle", "chips", "shopCardOne", "actionOrder", "servicesTitle",
    "serviceWashDry", "activeOrder", "bottomNav", "contentScroll",
}

path = sys.argv[1] if len(sys.argv) > 1 else r"d:\build_tmp\ui.xml"
xml = open(path, encoding="utf-8").read()

for match in re.finditer(r"<node[^>]*>", xml):
    node = match.group(0)
    rid = re.search(r'resource-id="([^"]*)"', node)
    bounds = re.search(r'bounds="([^"]*)"', node)
    if not rid or not bounds:
        continue
    name = rid.group(1).split("/")[-1]
    if name in WANTED:
        print(f"{name:20} {bounds.group(1)}")
