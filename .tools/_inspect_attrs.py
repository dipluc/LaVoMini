import re
DUMP = r"C:\Users\thanh\.cursor\projects\d-o-S-ch\agent-tools\c2bdb547-1f95-4294-b315-a27af9c2f1c9.txt"
lines = open(DUMP, encoding="utf-8").read().splitlines()
attrs = {}
for l in lines:
    for m in re.finditer(r'([a-zA-Z_]+)="([^"]*)"', l):
        attrs.setdefault(m.group(1), set()).add(m.group(2) if len(m.group(2)) < 40 else "...")
for k, v in attrs.items():
    print(k, len(v), list(v)[:12])
