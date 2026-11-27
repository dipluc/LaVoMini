"""Print a window of the raw Figma dump around a node id."""
import re
import sys

DUMP = r"C:\Users\thanh\.cursor\projects\d-o-S-ch\agent-tools\c2bdb547-1f95-4294-b315-a27af9c2f1c9.txt"

node_id = sys.argv[1] if len(sys.argv) > 1 else "5:2"
span = int(sys.argv[2]) if len(sys.argv) > 2 else 2500

xml = open(DUMP, encoding="utf-8").read()
index = xml.find('id="' + node_id + '"')
if index < 0:
    print("node not found")
    raise SystemExit(1)
print(xml[max(0, index - 300):index + span])
