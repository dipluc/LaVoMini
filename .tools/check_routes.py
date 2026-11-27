import re
import sys
sys.path.insert(0, r'D:\Áo Sạch\.tools')
from figma_tree import parse
from gen_common import screen_key

screens = set(screen_key(s) for s in parse())

with open(r'D:\Áo Sạch\app\src\main\java\com\example\myapplication\core\navigation\Flow.java', 'r', encoding='utf-8') as f:
    code = f.read()

matches = re.findall(r'\{"([A-Za-z0-9_]+)",\s*"([A-Za-z0-9_]+)"\}', code)
print(f'Total routes defined in Flow.ROUTES: {len(matches)}')

invalid_sources = [m[0] for m in matches if m[0] not in screens and m[0] != 'HOME']
invalid_targets = [m[1] for m in matches if m[1] not in screens and m[1] != 'HOME']

print(f'Invalid source keys ({len(invalid_sources)}): {invalid_sources}')
print(f'Invalid target keys ({len(invalid_targets)}): {invalid_targets}')
