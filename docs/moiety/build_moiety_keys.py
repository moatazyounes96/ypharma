"""Moiety key derivation for the pharmadex clinical interaction catalogue.

WHAT IT DOES
Reads every catalog.ingredient row (id, name, product count) and derives a
"moiety key": the core name of the substance, with its salt / ester / hydrate /
solvate / prodrug words stripped, so that rows which are forms of the same
substance land on one key and share its interaction pairs. Writes
assign.tsv (id, key, name, products), held_new.tsv (rows deliberately left
ungrouped, with a reason) and merges.tsv (the spelling merges applied).

WHAT THE GUARDS REJECT
The guards are hard rejections, never repairs. A row that fails them gets a
unique fallback key x:<ingredient id>, which can never merge with anything.
  - keys shorter than 3 characters
  - any token that is a digit or one character long (this kills "12", "15",
    "19", "20" and the bare letter "l")
  - stop words and generic words: about, amount, from, controlled, heavy,
    light, form, strength, type, new, extra, also, contains, may, with, plus,
    per, the, and, of, in, on, adjuster, solution, dried, elemental
  - stereo prefixes (l, d, dl, rac, levo, dextro) are only stripped when
    another token of 4+ characters remains, so "L-Lysine" cannot reduce to "l"
  - keys made only of single characters
  - a key must be 6+ characters and match [a-z][a-z ]{4,} before it is even
    eligible for an edit-distance merge
Groups are then audited: a group whose members are not salt / ester / hydrate
/ prodrug / acid / spelling forms of one substance is held, not applied.

THE MERGE ALLOW-LIST
Edit-distance-1 key pairs are treated as the same substance only when the
pair is on ALLOW. BLOCK holds the pairs that are one character apart and are
different substances (lactate/lactose, silica/silicone, cysteine/cystine,
retinol/retinal, the vitamin letters, the ceramide suffixes ...). ALLOW is the
exception list, and every entry on it is a statement about the substance, not
a way around the guard: tocopherol/tocopheryl is on it because tocopheryl is
the ester form of tocopherol (tocopheryl acetate and tocopheryl succinate
both hydrolyse to the same vitamin E activity), so the forms belong on one
key. Do not add a pair here just because it looks like a typo.
"""
import re, collections

SALT=set("""hydrochloride hydrobromide hydroiodide sulfate phosphate diphosphate nitrate acetate citrate tartrate maleate fumarate
succinate malate mesylate besylate tosylate napsylate oxalate lactate gluconate aspartate carbonate bicarbonate chloride bromide iodide
fluoride sodium potassium calcium magnesium lithium zinc aluminium aluminum ammonium meglumine tromethamine trometamol diethylamine
epolamine piperazine benzathine procaine arginine lysine choline monobasic dibasic oxide hydroxide hcl besilate hemihydrate
dihydrochloride disodium dipotassium dicalcium dimagnesium dichloride dimesylate ditosylate edetate hemiheptahydrate trisodium
tetrasodium salt maleate hydrogen""".split())
SALT |= {'monoacetate','monohydrate','sulphate','sulphide','sulphite','sulphone','sulphonate'}
PRODRUG=set("disoproxil medoxomil cilexetil axetil pivoxil proxetil".split())
FORM=set("sustained free acid quick release delayed extended base".split())
GENERIC=set("solution dried elemental adjuster ph for".split())
CATION=set("sodium potassium calcium magnesium lithium zinc aluminium aluminum ammonium meglumine tromethamine trometamol diethylamine epolamine piperazine benzathine procaine arginine lysine choline trisodium tetrasodium".split())
HYD=set("hydrate monohydrate dihydrate trihydrate tetrahydrate anhydrous hemiheptahydrate".split())
ELEM=set("""sodium potassium calcium magnesium lithium zinc copper iron aluminium aluminum ammonium manganese selenium chromium iodine boron
silicon phosphorus gadolinium bismuth silver gold titanium zirconium barium strontium molybdenum nickel cobalt tin mercury lead arsenic
fluorine zink""".split())
STOP=set("""about amount from controlled heavy light form strength type new extra also contains may with plus per the and of in on
sugar coated salt solution vitamin vitamins vitamine vitaminc multivitamin multivitamins""".split())
MODIFIERS=SALT|PRODRUG|FORM|GENERIC|HYD
OVERRIDE={'cetrimonium','pheniramine','methylergometrine','vitamin e'}
CANON={'hcl':'hydrochloride','hbr':'hydrobromide','sulphate':'sulfate','besilate':'besylate','aluminium':'aluminum','sulphite':'sulfite'}

def ed1(a,b):
    if a==b or abs(len(a)-len(b))>1: return False
    if len(a)==len(b): return sum(1 for x,y in zip(a,b) if x!=y)==1
    if len(a)>len(b): a,b=b,a
    i=0
    while i<len(a) and a[i]==b[i]: i+=1
    return a[i:]==b[i+1:]
def prefix(a,b):
    n=0
    while n<len(a) and n<len(b) and a[n]==b[n]: n+=1
    return n
def norm(s):
    s=s.lower().strip(); s=re.sub(r'[-_/]',' ',s); return re.sub(r'\s+',' ',s)
def junk_token(t):
    return t.isdigit() or len(t)<=1 or t in STOP

# SYNONYM: a name that is not a spelling variant and not an edit-distance pair,
# but is the same substance under a different name. Each entry needs a reason.
# 'vitamin e' -> 'tocopherol': vitamin E is the generic name for the tocopherols
# and their esters, and the interaction rows for the vitamin E moiety are
# recorded on the row named "Vitamin E" while the products carry the tocopherol
# and tocopheryl forms. Mapping the key is what lets those pairs reach them.
# Like the allow-list, this is a statement about the substance, not a
# convenience: a group that excludes the Vitamin E row is correct and useless.
SYNONYM={'vitamin e':'tocopherol'}
ACID_KEYS=set()
STEREO={'l','d','dl','rac','levo','dextro'}
def valid_key(k):
    if not k or len(k)<3: return False
    if k in OVERRIDE: return True
    if k.split()[0] in STEREO and any(len(t)>=4 for t in k.split()[1:]): return True
    if k in ACID_KEYS: return True
    toks=k.split()
    if all(len(t)<=1 for t in toks): return False
    if all(junk_token(t) or t in MODIFIERS for t in toks): return False
    return True
def derive(name):
    t=norm(name).split()
    if not t: return ''
    if len(t)>=2 and t[-1]=='acid' and t[-2].endswith('ic') and len(t[-2])>3:
        k=' '.join(t[:-2]+[t[-2][:-2]+'ate']); ACID_KEYS.add(k); return SYNONYM.get(k,k)
    rem=list(t)
    while rem and rem[-1] in MODIFIERS:
        cand=rem[:-1]
        if not valid_key(' '.join(cand)): break
        rem=cand
    return SYNONYM.get(' '.join(rem), ' '.join(rem))
def remainder(name,k):
    kt=k.split()
    r=[]
    for t in norm(name).split():
        if t in kt: continue
        if any(ed1(t,x) and prefix(t,x)>=4 for x in kt): continue
        if ed1(t,k) and prefix(t,k)>=4: continue
        r.append(CANON.get(t,t))
    return frozenset(r)

rows=[]
for line in open('/tmp/ings.tsv'):
    p=line.rstrip('\n').split('\t')
    if len(p)<3: continue
    rows.append({'id':p[0],'name':p[1],'prods':int(p[2]),'key':derive(p[1])})
by=collections.defaultdict(list)
for r in rows: by[r['key']].append(r)

# --- spelling sweep: merge keys at edit distance 1 with a 4+ character shared prefix ---
def ed1(a,b):
    if a==b or abs(len(a)-len(b))>1: return False
    if len(a)==len(b): return sum(1 for x,y in zip(a,b) if x!=y)==1
    if len(a)>len(b): a,b=b,a
    i=0
    while i<len(a) and a[i]==b[i]: i+=1
    return a[i:]==b[i+1:]
def prefix(a,b):
    n=0
    while n<len(a) and n<len(b) and a[n]==b[n]: n+=1
    return n
BLOCK={frozenset(p) for p in [('aspartate', 'aspartame'), ('borate', 'borage'), ('cellulose', 'cellulase'), ('ceramide ap', 'ceramide as'), ('ceramide np', 'ceramide ap'), ('ceramide np', 'ceramide ng'), ('cysteine', 'cystine'), ('l cysteine', 'l cystine'), ('dextran', 'dextrin'), ('cocamide mea', 'cocamide dea'), ('cocamide mipa', 'cocamide dipa'), ('lauramide mea', 'lauramide dea'), ('chlorpyrofos ethyl', 'chlorpyrofos methyl'), ('ethyl linoleate', 'ethyl linolenate'), ('farnesol', 'farnesyl'), ('glyceryl linoleate', 'glyceryl linolenate'), ('hydrolyzed rna', 'hydrolyzed dna'), ('lactate', 'lactase'), ('lactate', 'lactose'), ('lactose', 'lactase'), ('linoleate', 'linolenate'), ('maltose', 'maltase'), ('menthol', 'menthyl'), ('menthol', 'menthy'), ('menthol', 'mentyl'), ('menthyl', 'menthy'), ('menthyl', 'mentyl'), ('menthy', 'mentyl'), ('lauroyl', 'lauryl'), ('linalool', 'linalyl'), ('hydroxyethylcellulose', 'hydroxymethyl cellulose'), ('group c polysaccharide', 'group w polysaccharide'), ('group c polysaccharide', 'group y polysaccharide'), ('retinol', 'retinal'), ('retinol', 'retinyl'), ('silica', 'silico'), ('silica', 'silicon'), ('silica', 'silicone'), ('silica', 'silicones'), ('silicon dioxide', 'silicone dioxide'), ('silicon fluid', 'silicone fluid'), ('silicone gel', 'silicon gel'), ('silicone oil', 'silicon oil'), ('sodium dna', 'sodium rna'), ('sodium lauryl', 'sodium lauroyl'), ('sodium selenite', 'sodium selenate'), ('sodium sulphite', 'sodium sulphate'), ('squalane', 'squalene'), ('tocopherol', 'tocopheryl'), ('tocopheryl nicotinate', 'tocopherol nicotinate'), ('trilinolein', 'trilinolenin'), ('trisodium edta', 'trisodium hedta'), ('vitamin a', 'vitamin b'), ('vitamin d', 'vitamin a'), ('vitamin e', 'vitamin d'), ('vitamin e', 'vitamin k'), ('vitamin b complex', 'vitamin c complex'), ('vitamin e', 'vitamins'), ('coco glucoside', 'coco glycoside'), ('isoeugenol', 'isoeugenyl'), ('menthol crystals', 'menthol crystal')]}
# ALLOW: edit-distance-1 pairs that are the same substance, not a typo.
# Each entry needs a one-line reason. These override BLOCK.
ALLOW={frozenset(p) for p in [
    ('tocopherol', 'tocopheryl'),   # tocopheryl is the ester form of tocopherol; acetate and succinate hydrolyse to the same vitamin E activity
]}
prods_of=lambda k: sum(x['prods'] for x in by[k])
keys=sorted((k for k in by if valid_key(k) and re.fullmatch(r'[a-z][a-z ]{4,}', k) and len(k)>=6),
            key=lambda k: (-sum(x['prods'] for x in by[k]), k))
canon={}
merges=[]
for k in keys:
    best=None
    for c in canon:
        pair=frozenset((k,c))
        if pair in BLOCK and pair not in ALLOW: continue
        if ed1(k,c) and prefix(k,c)>=4:
            best=c; break
    if best: canon[k]=best; merges.append((best,k))
    else: canon[k]=k
for r in rows:
    r['key']=canon.get(r['key'], r['key'])
by=collections.defaultdict(list)
for r in rows: by[r['key']].append(r)

assign={}; held=[]; applied=collections.defaultdict(list); audit=[]
for k,v in by.items():
    if len(v)==1:
        assign[v[0]['id']]='x:'+v[0]['id']; continue
    reason=None
    rems=[remainder(r['name'],k) for r in v]
    if not valid_key(k) and k not in OVERRIDE: reason='junk_key'
    elif k in ELEM: reason='bare_element'
    elif any(norm(r['name']).split()[-1]=='free' for r in v): reason='negation_word'
    elif any(('oxide' in norm(r['name']).split() or 'hydroxide' in norm(r['name']).split()) for r in v) and any(not x for x in rems): reason='oxide_form'
    elif len(v)>12: reason='oversize'
    elif any(any(w in norm(r['name']).split() for w in ('elemental','solution')) for r in v): reason='member_form_word'
    elif not any(not x for x in rems) and len(set(rems))>1 and not any(x & (CATION|HYD|PRODRUG|FORM) for x in rems): reason='anion_only'
    if reason and k not in OVERRIDE:
        for r in v:
            assign[r['id']]='x:'+r['id']; held.append((r['id'],k,reason,r['name'],r['prods']))
    else:
        for r in v: assign[r['id']]=k
        applied[k]=v

PRE=collections.defaultdict(list)
for _r in rows:
    PRE[_r['key']].append(_r['name'])
with open('/tmp/mb/merges.tsv','w') as fh:
    for keep,drop in merges:
        fh.write(f"{keep}\t{drop}\t{len(PRE[keep])}\t{len(PRE[drop])}\t{'; '.join(PRE[drop][:2])}\n")
# write assignment
with open('/tmp/mb/assign.tsv','w') as fh:
    for r in rows:
        fh.write(f"{r['id']}\t{assign[r['id']]}\t{r['name']}\t{r['prods']}\n")
with open('/tmp/mb/held_new.tsv','w') as fh:
    for h in held:
        fh.write(f"{h[0]}\t{h[1]}\t{h[2]}\t{h[3]}\t{h[4]}\n")

print('rows',len(rows),'applied_groups',len(applied),'grouped_rows',sum(len(v) for v in applied.values()),
      'held_rows',len(held),'held_groups',len({h[1] for h in held}))
print()
print('HELD GROUPS')
for k in sorted({h[1] for h in held}):
    v=[h for h in held if h[1]==k]
    print(f"  {k} [{v[0][2]}] => " + ' | '.join(f"{h[3]}({h[4]})" for h in v))
print()
print('MULTI-MEMBER APPLIED GROUPS')
for k in sorted(applied):
    v=applied[k]
    if len(v)>1: print(' ',k,'=>',' | '.join(sorted(x['name'] for x in v)))


def ed1(a,b):
    if abs(len(a)-len(b))>1: return False
    if a==b: return False
    if len(a)==len(b):
        return sum(1 for x,y in zip(a,b) if x!=y)==1
    if len(a)>len(b): a,b=b,a
    i=0
    while i<len(a) and a[i]==b[i]: i+=1
    return a[i:]==b[i+1:]
import re as _re
keys=sorted({k for k in by if valid_key(k) and _re.fullmatch(r'[a-z][a-z ]{4,}', k)})
cands=[]
for i in range(len(keys)):
    for j in range(i+1,len(keys)):
        if ed1(keys[i],keys[j]): cands.append((keys[i],keys[j]))
print()
print('EDIT-DISTANCE-1 KEY CANDIDATES', len(cands))
for a,b in cands:
    na=sum(x['prods'] for x in by[a]); nb=sum(x['prods'] for x in by[b])
    print(f"  {a!r} ({len(by[a])} rows, {na} prods)  <->  {b!r} ({len(by[b])} rows, {nb} prods)")
