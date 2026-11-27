"""Convert Figma-exported SVG assets into Android VectorDrawables."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from svg2vd import convert_file  # noqa: E402

SRC = r"d:\Áo Sạch\app\src\main\res\drawable"
DST = r"d:\Áo Sạch\app\src\main\res\drawable"

for name in sorted(os.listdir(SRC)):
    if not name.startswith("gh_") or not name.endswith(".svg"):
        continue
    src = os.path.join(SRC, name)
    dst = os.path.join(DST, os.path.splitext(name)[0] + ".xml")
    success, warnings = convert_file(src, dst)
    status = "OK" if success else "FAIL"
    print(status, name, "|", "; ".join(warnings)[:110])
