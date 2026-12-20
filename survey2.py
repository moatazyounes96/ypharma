import os
import re

root = 'app/src/main/java/com/younes/pharmadex'
main = open(os.path.join(root, 'MainActivity.kt'), encoding='utf-8').read()

# alias -> real FQN, from the import list
alias = {}
for m in re.finditer(r'import\s+([\w.]+)\s+as\s+(\w+)', main):
    alias[m.group(2)] = m.group(1)

routes = []
for m in re.finditer(r'composable\("([^"]+)"\)\s*\{', main):
    route = m.group(1)
    block = main[m.end():m.end() + 1400]
    call = None
    for c in re.finditer(r'\b([A-Z][A-Za-z0-9_]*)\(', block):
        n = c.group(1)
        if n in ('NavHost', 'rememberNavController', 'LaunchedEffect', 'remember', 'Composable', 'Uri'):
            continue
        call = n
        break
    routes.append((route, call))

def metrics(fqn_or_file):
    """Find the file that declares the composable and count its token usage."""
    simple = fqn_or_file.split('.')[-1]
    for dirpath, _, names in os.walk(root):
        for n in names:
            if not n.endswith('.kt'):
                continue
            p = os.path.join(dirpath, n)
            s = open(p, encoding='utf-8').read()
            if re.search(r'fun\s+' + re.escape(simple) + r'\s*\(', s):
                return n, {
                    'tokens': len(re.findall(r'LocalAppTheme\.current|\btheme\.(bgSurface|textMain|textMuted|bgCard|accent|borderCard)', s)),
                    'newcomp': len(re.findall(r'\bDdCard\(|\bDdToolCard\(|\bddSt\(|\bYpType\.', s)),
                    'hard': len(re.findall(r'Color\(0x[0-9A-Fa-f]{8}\)', s)),
                    'ypc': len(re.findall(r'PdColor\.', s)),
                }
    return None, {}

print(f"{'route':34} {'call':22} {'fqn':52} {'file':30} tok new hard ypc")
for route, call in routes:
    fqn = alias.get(call, call or '')
    f, m = metrics(fqn) if fqn else (None, {})
    print(f"{route:34} {str(call):22} {fqn:52} {str(f):30} "
          f"{m.get('tokens',0):3} {m.get('newcomp',0):3} {m.get('hard',0):4} {m.get('ypc',0):3}")
