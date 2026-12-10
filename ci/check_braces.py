import sys,re
bad=False
for f in sys.argv[1:]:
    s=open(f,encoding='utf-8').read()
    s=re.sub(r'"""(.|\n)*?"""','""',s)
    s=re.sub(r'"(\\.|[^"\\])*"','""',s)
    s=re.sub(r"'(\\.|[^'\\])'","' '",s)
    s=re.sub(r'//[^\n]*','',s)
    s=re.sub(r'/\*(.|\n)*?\*/','',s)
    d=0; mn=0
    for ch in s:
        if ch=='{': d+=1
        elif ch=='}':
            d-=1
            if d<0: mn=1
    print(('BAD  ' if (d or mn) else 'ok   '), f.split('/')[-1], 'depth', d)
    if d or mn: bad=True
sys.exit(1 if bad else 0)
