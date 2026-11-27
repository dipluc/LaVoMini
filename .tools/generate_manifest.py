"""Rewrite the Android manifest so that every generated screen is registered."""
import os
import sys

from figma_tree import parse
from gen_common import activity_class, feature_of, screen_key

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
MANIFEST = os.path.join(PROJECT, "app", "src", "main", "AndroidManifest.xml")

ENTRY = """        <activity
            android:name=".feature.{feature}.{cls}"
            android:exported="false"
            android:screenOrientation="portrait"
            android:windowSoftInputMode="adjustResize" />"""


def main() -> int:
    screens = parse()
    entries = []
    for name, root in screens.items():
        key = screen_key(name)
        cls = activity_class(name)
        feature = feature_of(name)
        entries.append(ENTRY.format(feature=feature, cls=cls))

    with open(MANIFEST, encoding="utf-8") as handle:
        manifest = handle.read()

    start = manifest.index("        <!-- ===== Generated screens ===== -->") \
        if "<!-- ===== Generated screens ===== -->" in manifest else None

    block = ("        <!-- ===== Generated screens ===== -->\n"
             + "\n".join(entries) + "\n")

    if start is not None:
        end = manifest.index("    </application>")
        manifest = manifest[:start] + block + manifest[end:]
    else:
        end = manifest.index("    </application>")
        manifest = manifest[:end] + block + manifest[end:]

    with open(MANIFEST, "w", encoding="utf-8") as handle:
        handle.write(manifest)
    print(f"{len(entries)} activities registered")
    return 0


if __name__ == "__main__":
    sys.exit(main())
