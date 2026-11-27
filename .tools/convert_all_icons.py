"""Convert the whole Green SM SVG icon library into Android VectorDrawables."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from svg2vd import convert_file  # noqa: E402
from sanitize_res_names import sanitize  # noqa: E402

SRC = r"c:\Users\thanh\Downloads\Green+SM_+Electric+Mobility_5.14.0_APKPure\extracted_icons\flutter_svg"
DST = r"d:\Áo Sạch\app\src\main\res\drawable"

# Prefer one canonical copy per file name; keep the first module that has it.
seen: dict[str, str] = {}
order: list[str] = []
for root, _dirs, files in os.walk(SRC):
    for name in sorted(files):
        if not name.endswith(".svg"):
            continue
        stem = os.path.splitext(name)[0]
        if stem in seen:
            continue
        seen[stem] = os.path.join(root, name)
        order.append(stem)

ok: list[str] = []
failed: list[tuple[str, list[str]]] = []
os.makedirs(DST, exist_ok=True)
# Start from a clean slate so a stale drawable can never survive a re-run.
for entry in os.listdir(DST):
    if entry.startswith("gsm_") and entry.endswith(".xml"):
        os.remove(os.path.join(DST, entry))

for stem in order:
    src = seen[stem]
    dst = os.path.join(DST, f"gsm_{sanitize(stem)}.xml")
    success, warnings = convert_file(src, dst)
    if success:
        ok.append(stem)
    else:
        failed.append((stem, warnings))

print(f"total={len(order)} converted={len(ok)} failed={len(failed)}")
for stem, warnings in failed:
    print("  FAIL", stem, "|", "; ".join(warnings)[:120])

with open(os.path.join(r"d:\Áo Sạch\.tools", "svg_failed.txt"), "w",
          encoding="utf-8") as fh:
    for stem, warnings in failed:
        fh.write(f"{stem}\t{'; '.join(warnings)}\n")
