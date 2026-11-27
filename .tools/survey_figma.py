"""Survey the Figma dump: node-name vocabulary and per-screen structure."""
import collections
import re
import sys

DUMP = r"C:\Users\thanh\.cursor\projects\d-o-S-ch\agent-tools\c2bdb547-1f95-4294-b315-a27af9c2f1c9.txt"

xml = open(DUMP, encoding="utf-8").read()
NODE_RE = re.compile(
    r'<(frame|text|rounded-rectangle|vector) id="([^"]*)" name="([^"]*)"'
    r'(?: x="([^"]*)")?(?: y="([^"]*)")?(?: width="([^"]*)")?(?: height="([^"]*)")?')


def main() -> int:
    names = collections.Counter()
    screens = []
    for match in NODE_RE.finditer(xml):
        tag, _id, name, x, y, w, h = match.groups()
        names[name] += 1
        if tag == "frame" and re.match(r"^(AUTH|KH|SP|SHOP|NV|AD|ECO)\d+", name):
            screens.append((name, x, y, w, h))

    print(f"distinct names: {len(names)}\n")
    for name, count in names.most_common(80):
        print(f"{count:5}  {name[:70]}")

    print(f"\n=== screens ({len(screens)}) ===")
    for name, x, y, w, h in screens:
        print(f"{name:<40} {w}x{h}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
