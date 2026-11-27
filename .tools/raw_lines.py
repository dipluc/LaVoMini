"""Print the raw dump lines for a screen and its children."""
import re
import sys

DUMP = r"C:\Users\thanh\.cursor\projects\d-o-S-ch\agent-tools\c2bdb547-1f95-4294-b315-a27af9c2f1c9.txt"

target = sys.argv[1] if len(sys.argv) > 1 else "KH01"
lines = open(DUMP, encoding="utf-8").read().splitlines()

start = None
for index, line in enumerate(lines):
    if re.search(r'id="[^"]*" name="' + re.escape(target), line):
        start = index
        break
if start is None:
    print("not found")
    raise SystemExit(1)

for line in lines[start:start + 40]:
    print(line)
