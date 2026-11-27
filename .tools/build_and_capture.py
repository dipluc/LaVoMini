"""Rebuild the app, install it on the emulator and capture a screenshot.

Usage:
    python build_and_capture.py <activity> <output-png> [logical-width]
"""
import os
import subprocess
import sys
import time

SDK = r"C:\Users\thanh\AppData\Local\Android\Sdk"
ADB = os.path.join(SDK, "platform-tools", "adb.exe")
PROJECT = r"d:\Áo Sạch"
PKG = "com.example.myapplication"
TMP = r"d:\build_tmp"


def run(cmd, cwd=None, env=None):
    return subprocess.run(cmd, cwd=cwd, env=env, capture_output=True, text=True)


def main() -> int:
    activity = sys.argv[1] if len(sys.argv) > 1 else ".feature.home.HomeActivity"
    output = sys.argv[2] if len(sys.argv) > 2 else os.path.join(TMP, "app_390.png")
    logical_width = int(sys.argv[3]) if len(sys.argv) > 3 else 390

    os.makedirs(TMP, exist_ok=True)
    env = dict(os.environ)
    env["JAVA_HOME"] = r"C:\Program Files\Android\Android Studio\jbr"

    result = run([r"d:\Áo Sạch\gradlew.bat", "assembleDebug", "--console=plain"],
                 cwd=PROJECT, env=env)
    tail = result.stdout.strip().splitlines()[-25:]
    print("\n".join(tail))
    if "BUILD SUCCESSFUL" not in result.stdout:
        print("BUILD FAILED")
        return 1

    apk = os.path.join(PROJECT, "app", "build", "outputs", "apk", "debug", "app-debug.apk")
    staged = os.path.join(TMP, "app.apk")
    # The project path contains non-ASCII characters, which adb install rejects,
    # so the APK is staged through an ASCII-only directory.
    import shutil
    shutil.copyfile(apk, staged)

    run([ADB, "install", "-r", staged])
    run([ADB, "shell", "am", "force-stop", PKG])
    run([ADB, "shell", "am", "start", f"{PKG}/{activity}"])
    time.sleep(5)

    run([ADB, "shell", "screencap", "-p", "/sdcard/cap.png"])
    run([ADB, "pull", "/sdcard/cap.png", os.path.join(TMP, "cap.png")])

    from PIL import Image
    im = Image.open(os.path.join(TMP, "cap.png")).convert("RGB")
    scale = im.width / logical_width
    resized = im.resize((logical_width, round(im.height / scale)), Image.LANCZOS)
    resized.save(output)
    print(f"captured {resized.size} -> {output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
