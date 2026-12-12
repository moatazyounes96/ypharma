import pathlib,re,sys
root=pathlib.Path('app/src/test')
classes={}
class_re=re.compile(r'(?m)^(?:(abstract|open|internal|private)\s+)?class\s+(\w+)([^\n]*)')
for path in root.rglob('*.kt'):
    source=path.read_text()
    pkg=re.search(r'(?m)^package\s+([\w.]+)',source)
    if not pkg: continue
    source=re.sub(r'(?s)/\*.*?\*/|(?m://[^\n]*)','',source)
    ms=list(class_re.finditer(source))
    for i,m in enumerate(ms):
        body=source[m.start() : ms[i+1].start() if i+1<len(ms) else len(source)]
        abstract=m[1]=='abstract'
        inherits=re.search(r':\s*(\w+)\s*\(',m[3])
        capture=bool(re.search(r'\.capture(?:RoboImage|ToImage|ShotFrame)\s*\(|\b(?:RoborazziRule|Paparazzi)\s*\(|\.compress\(Bitmap\.CompressFormat\.PNG',body))
        test=bool(re.search(r'@Test\b',body))
        classes[m[2]]=(pkg[1],abstract,inherits[1] if inherits else None,capture,test)

def is_capture_class(name, seen=frozenset()):
    if name not in classes or name in seen:return False
    _,_,parent,capture,_=classes[name]
    return capture or is_capture_class(parent,seen|{name})

shots=sorted(f'{pkg}.{name}' for name,(pkg,abstract,_,_,test) in classes.items() if not abstract and test and is_capture_class(name))
assert len(shots)>=40, shots
print('\n'.join(shots))
