import glob
import re

files = glob.glob(r'D:\Áo Sạch\app\src\main\res\layout\activity_*.xml')
count = 0
for f in files:
    with open(f, 'r', encoding='utf-8') as handle:
        content = handle.read()
    new_content = re.sub(r'tools:context="\.(auth|customer|shipper|shop|staff|admin|ecosystem)\.', r'tools:context=".feature.\1.', content)
    if new_content != content:
        with open(f, 'w', encoding='utf-8') as handle:
            handle.write(new_content)
        count += 1
print(f'Fixed tools:context in {count} layout files.')
