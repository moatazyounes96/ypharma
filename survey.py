import os
import re

root = 'app/src/main/java/com/younes/pharmadex'
main = open(os.path.join(root, 'MainActivity.kt'), encoding='utf-8').read()

# route -> the first composable call inside its block
routes = []
for m in re.finditer(r'composable\("([^"]+)"\)\s*\{', main):
    route = m.group(1)
    start = m.end()
    block = main[start:start + 1400]
    call = None
    for c in re.finditer(r'\b([A-Z][A-Za-z0-9_]*)\(', block):
        name = c.group(1)
        if name in ('NavHost', 'rememberNavController', 'LaunchedEffect', 'remember', 'Composable'):
            continue
        call = name
        break
    routes.append((route, call))

# index every screen file's metrics
files = {}
for dirpath, _, names in os.walk(root):
    for n in names:
        if not n.endswith('.kt'):
            continue
        p = os.path.join(dirpath, n)
        s = open(p, encoding='utf-8').read()
        files[n] = {
            'path': p,
            'tokens': len(re.findall(r'LocalAppTheme\.current|\btheme\.(bgSurface|textMain|textMuted|bgCard|accent|borderCard)', s)),
            'newcomp': len(re.findall(r'\bDdCard\(|\bDdToolCard\(|\bddSt\(|\bDdMakerCard\(|\bYpType\.', s)),
            'hardcoded': len(re.findall(r'Color\(0x[0-9A-Fa-f]{8}\)', s)),
            'ypcolor': len(re.findall(r'PdColor\.', s)),
        }

def find_file(fn):
    for n, meta in files.items():
        s = open(meta['path'], encoding='utf-8').read()
        if re.search(r'fun\s+' + re.escape(fn) + r'\s*\(', s):
            return n
    return None

print(f"{'route':32} {'composable':28} {'file':34} {'tokens':>6} {'new':>4} {'hard':>5} {'ypc':>4}")
rows = []
for route, call in routes:
    f = find_file(call) if call else None
    m = files.get(f, {}) if f else {}
    print(f"{route:32} {str(call):28} {str(f):34} {m.get('tokens',0):>6} {m.get('newcomp',0):>4} {m.get('hardcoded',0):>5} {m.get('ypcolor',0):>4}")
    rows.append((route, call, f, m))
