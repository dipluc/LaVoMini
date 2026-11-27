import glob
import os
import re
import xml.etree.ElementTree as ET

RES_ROOT = r'D:\Áo Sạch\app\src\main\res'

# 1. Existing resources
drawables = set()
for f in glob.glob(os.path.join(RES_ROOT, 'drawable', '*')):
    base = os.path.splitext(os.path.basename(f))[0]
    drawables.add(base)
for f in glob.glob(os.path.join(RES_ROOT, 'mipmap*', '*')):
    base = os.path.splitext(os.path.basename(f))[0]
    drawables.add(base)

fonts = set()
for f in glob.glob(os.path.join(RES_ROOT, 'font', '*')):
    base = os.path.splitext(os.path.basename(f))[0]
    fonts.add(base)

def get_values_names(xml_path, tag):
    names = set()
    if os.path.exists(xml_path):
        tree = ET.parse(xml_path)
        for el in tree.getroot().findall(tag):
            n = el.attrib.get('name')
            if n:
                names.add(n)
    return names

colors = get_values_names(os.path.join(RES_ROOT, 'values', 'colors.xml'), 'color')
strings = get_values_names(os.path.join(RES_ROOT, 'values', 'strings.xml'), 'string')
dimens = get_values_names(os.path.join(RES_ROOT, 'values', 'dimens.xml'), 'dimen')

print(f'Known Resources: {len(drawables)} drawables, {len(fonts)} fonts, {len(colors)} colors, {len(strings)} strings, {len(dimens)} dimens.')

# 2. Check all layouts
layouts = glob.glob(os.path.join(RES_ROOT, 'layout', '*.xml'))
missing_drawables = set()
missing_colors = set()
missing_fonts = set()
missing_strings = set()
missing_dimens = set()

for layout in layouts:
    with open(layout, 'r', encoding='utf-8') as handle:
        txt = handle.read()
    for m in re.finditer(r'@drawable/([a-zA-Z0-9_]+)', txt):
        d = m.group(1)
        if d not in drawables:
            missing_drawables.add((os.path.basename(layout), d))
    for m in re.finditer(r'@color/([a-zA-Z0-9_]+)', txt):
        c = m.group(1)
        if c not in colors and not c.startswith('android:'):
            missing_colors.add((os.path.basename(layout), c))
    for m in re.finditer(r'@font/([a-zA-Z0-9_]+)', txt):
        fn = m.group(1)
        if fn not in fonts:
            missing_fonts.add((os.path.basename(layout), fn))
    for m in re.finditer(r'@string/([a-zA-Z0-9_]+)', txt):
        s = m.group(1)
        if s not in strings and not s.startswith('android:'):
            missing_strings.add((os.path.basename(layout), s))
    for m in re.finditer(r'@dimen/([a-zA-Z0-9_]+)', txt):
        dm = m.group(1)
        if dm not in dimens and not dm.startswith('android:'):
            missing_dimens.add((os.path.basename(layout), dm))

print(f'Missing drawables ({len(missing_drawables)}): {list(missing_drawables)[:10]}')
print(f'Missing colors ({len(missing_colors)}): {list(missing_colors)[:10]}')
print(f'Missing fonts ({len(missing_fonts)}): {list(missing_fonts)[:10]}')
print(f'Missing strings ({len(missing_strings)}): {list(missing_strings)[:10]}')
print(f'Missing dimens ({len(missing_dimens)}): {list(missing_dimens)[:10]}')
