"""Instance static font weights from a variable font using fontTools."""
import subprocess, sys, os

SRC = r"d:\Áo Sạch\.fonts\WorkSans-VF.ttf"
OUT = r"d:\Áo Sạch\.fonts"

WEIGHTS = {
    "WorkSans-Regular.ttf": 400,
    "WorkSans-Medium.ttf": 500,
    "WorkSans-SemiBold.ttf": 600,
}

for name, wght in WEIGHTS.items():
    dst = os.path.join(OUT, name)
    cmd = [
        sys.executable, "-m", "fontTools.varLib.instancer",
        SRC, f"wght={wght}", "-o", dst,
    ]
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode != 0:
        print("FAIL", name, r.stderr[-500:])
    else:
        print("OK", name, os.path.getsize(dst))
