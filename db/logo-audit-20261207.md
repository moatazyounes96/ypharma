# Logo audit, 7 December 2026

Read-only audit of `company_logo_lookup` and of the hosted logo files it points at.
Nothing in this file has been executed: no logo has been deleted, overwritten or re-uploaded.

## Scope and method

- 1,012 rows in `company_logo_lookup`, every one with a `logo_url`.
- All 1,012 URLs fetched: 1,012 of 1,012 return HTTP 200. No missing or empty images.
  (Building the URL as `/logos/<name_key>.png` produces false 404s because keys contain spaces
  and dots; the table's own `logo_url` is the authority.)
- All 1,012 are PNG. File size 901 B to 39.7 KB, median 14.3 KB. No image above 2,000 px on the
  long side.
- 464 distinct images behind the 1,012 rows: the duplication is aliases, not defects
  (English/Arabic spellings and spacing variants of the same company share one file).
- Photograph detection by distinct colour count: none of the 464 images is photo-like
  (all under 20,000 distinct colours). The hosted set is flat marks.

## Inspection passes

1. The 57 distinct images whose longest side is under 200 px - inspected visually.
2. The 66 distinct images with an aspect ratio above 4:1 - inspected visually.
3. A random sample of 40 of the remaining 348 distinct images (seed 7) - inspected visually.
4. Cross-company duplicate check: every group of keys sharing one image was tested for a shared
   distinguishing word. 27 groups looked unalike and all 27 turned out to be genuine aliases
   (bms / bristol-myers squibb / بريستول مايرز سكويب; gsk / glaxosmithkline; dbk / debeiky;
   el obour modern / el-obour / العبور الحديثة). No case of two different companies sharing a
   file was found.
5. Key-to-catalog match: all 1,012 name_keys matched against the 9,267 distinct manufacturer
   tails in `packages`. 1,001 match; 11 do not (listed below).

## Defects found this morning, 7 December 2026, 08:00 EET

The visibility column counts rows in `public.products` whose `manufacturer_en` lower-cases to
the name_key, i.e. products that rendered that image at the time of the count. Method: every
distinct `manufacturer_en` value (8,872 of them across 83,355 rows) matched against the 1,012
name_keys; 522 keys are in use and they cover 20,466 products. Counted read-only in the
Supabase SQL editor.

| name_key | what the image actually is | reason | products rendering it today |
| --- | --- | --- | --- |
| kahira | Chinese jewellery mark (尚晨珠宝) | not a logo, wrong company | 192 |
| up pharma | SLEEK HOSPITAL mark | not a logo, wrong company | 8 |
| emc | Dell EMC corporate mark (two different files) | not a logo, wrong company | 5 |
| startech | BRABUS car-tuning wordmark | not a logo, wrong company | 4 |
| shado | SHADOW HUNTERS film/game mark | not a logo, wrong company | 1 |
| aug pharma | BIOPLAX LIMITED mark | not a logo, wrong company | 139 |
| trendy | trendol Süperlig football league mark | not a logo, wrong company | 5 |
| ki | Kyiv city logo (КИЇВ) | not a logo, wrong company | 6 |
| bpl bio products lab. u.k | City of Boston seal | not a logo, wrong company | 3 |
| sphinx | SPHINX AND THE CURSED MUMMY film mark | not a logo, wrong company | 9 |
| k&m | K&M COMPUTER mark | not a logo, wrong company | 4 |
| alfa | Alfa Romeo badge | not a logo, wrong company | 4 |
| sejo | Sejong University mark | not a logo, wrong company | 3 |
| organic | Organic Letters journal mark | not a logo, wrong company | 7 |
| eba | eBay logo | not a logo, wrong company | 2 |
| ibm | IBM logo | not a logo, wrong company | 6 |
| healthy care | the LanoCare mark that belongs to the sanocare key | not a logo, wrong company | 7 |

### Unreadable

| name_key | what the image actually is | reason | products rendering it today |
| --- | --- | --- | --- |
| rexsol usa | a few pixels, illegible | unreadable | 24 |
| ego | a 256x26 banner reading "Welcome to ego, the science of healthy skin" | unreadable | 10 |
| vortex | 256x16 hairline wordmark | unreadable | 8 |

### Name mismatches

- `healthy care` / `سانوكير للصناعات الدوائية`: the Latin wordmark in the image reads LanoCare
  while the Arabic alias says SanoCare. The same image sits behind the `sanocare` key (11
  products), so healthy care (7 products) shows another company's mark.
- `al mottahedoon` / `المتحدون` (47 products): the image is a J PHARMA mark.

## Re-check of the live files, 7 December 2026, 14:00 EET

All 1,012 `logo_url` values fetched again and compared byte for byte with the copies inspected
this morning. 0 fetch errors.

- 967 rows unchanged: the files described above, still served exactly as they were.
- 22 rows, 12 distinct images, replaced during the day. Eleven of the twelve are now the
  correct company: kahira (Kahira Pharmaceuticals & Chemical Industries), aug pharma (AUG
  Pharma), bpl bio products lab. u.k (BPL Bio Products Laboratory), ibm (IBM Pharma), organic
  (Organic Pharma), sejo (Sejo Pharma), sphinx (Sphinx Pharmaceuticals Corporation), up pharma
  (UPE, Upper-Egypt Pharmaceutical Industries), trendy (Trendy), vortex (Vortex Pharma) and
  marvel (Marvel Pharma Group, not a defect this morning). The twelfth, al mottahedoon /
  المتحدون, now shows a J PHARMA "YOU FIRST" mark, so it is still the wrong company.
- 23 rows, 12 distinct images, now serve a 1x1 transparent PNG, meaning no logo at all: alfa,
  eba, emc, healthy care, hertz, k&m, ki, shado, startech, top pharm, ugc, united international,
  and their Arabic aliases (إبا, إمك, إي إم سي, سانوكير للصناعات الدوائية, هرتز, كيه أند إم,
  شادو فارما, ستارتتش, توب فارم, وجك, ونتيد إنترناشيونال). Eight of these were the
  wrong-company marks above; four (hertz, top pharm, ugc, united international) were correct
  this morning and are now blank.

Net result: none of the 17 wrong-company marks found this morning is still served as a wrong
mark. Nine were fixed by the replacement, eight are now blank. The only wrong-company mark
still live is al mottahedoon (47 products). Removing rows on the morning's list would now
delete correct logos or rows that are already blank, so nothing should be removed on it.

### Corrections to labels in this file

- "elba" is the key `eba` (alias `إبا`), 2 products. Its file is blank now.
- "epg" is the key `ego` (alias `إجو`), 10 products. Its file is the 256x26 banner described
  above, unchanged today.
- The illegible 16x16 file belongs to `rexsol usa` (24 products), unchanged today.

## Keys with no company behind them in the catalog

- فايس فارما إس.أيه ، ماكسيمو أغيري 14، 48940 ليوا، إسبانيا - a Spanish street address used as a key
- جران فيا كارلوس الثالث، 94 0802 8 برشلونة - a Barcelona street address used as a key
- d b k (almost certainly Debeiky spelled with spaces)
- up pharma, up, يو بي فارما (all three are UP Pharma; none matches a catalog tail)
- e.c.c, إ.ك.ك, k&m, كيه أند إم, ki

## Random sample of 40, per key

| name_key | image hash (first 10) | conclusion |
| --- | --- | --- |
| kirovest | ed775a2776 | mark matches the key |
| dr. kurt wolff | 9517ced27a | mark matches the key |
| napco | aca978d4f1 | mark matches the key |
| pharma wind | e355aa9207 | mark matches the key |
| amriya | 6e68dd366a | mark matches the key |
| atos | b67972a298 | mark matches the key |
| adwia | 76025ce933 | mark matches the key |
| biogen | 4d0d88acb2 | mark matches the key |
| medipha | 63c02c5f16 | mark matches the key |
| stada | 402ecacac0 | mark matches the key |
| arab caps | 974eccc95b | mark matches the key |
| provak international | 2467487c19 | mark matches the key |
| first international | a2c441d0e6 | mark matches the key |
| al hayat | f84e14e4e8 | mark matches the key |
| benostan | cee7f9fb11 | mark matches the key |
| optimed | bebc6a1f49 | mark matches the key |
| nutricia | bc5da257d3 | mark matches the key |
| astellas | 345d636a06 | mark matches the key |
| glenmark | 09d101400d | mark matches the key |
| bio care | 6d9de46187 | mark matches the key |
| sanofi | bd9abdee9e | mark matches the key |
| nycomed | a2c4ec6517 | mark matches the key |
| arab drug | 57962098d3 | mark matches the key |
| shado | f37a95c2f2 | not a logo for this key - SHADOW HUNTERS film/game mark |
| chemedica pharmaceutical swiss | f213d6211e | mark matches the key |
| ge healthcare as | 8c791a0cb3 | mark matches the key |
| united international | 2ad763811b | mark matches the key |
| uniswab | 391c1dd46a | mark matches the key |
| arax | 3e898ee626 | mark matches the key |
| solodex | 52150ff234 | mark matches the key |
| startech | dc718bef82 | not a logo for this key - BRABUS car-tuning wordmark |
| natco pharma | c9791fcdd0 | mark matches the key |
| andalous pharma | 333d425783 | mark matches the key |
| future | ef6612b11c | mark matches the key |
| amcomed | 1ced84a522 | mark matches the key |
| schwarz | 7dd009be48 | mark matches the key |
| cira | 0fdb1ed3b5 | mark matches the key |
| incandesce | 0c298f8c7f | mark matches the key |
| dawa egypt international | 325de53db7 | mark matches the key |
| salix pharma | 87b30ffa80 | mark matches the key |

## Not yet inspected

No hosted image is left uninspected: all 464 distinct images were looked at. The 37 bundled logos inside the app are a separate app change and were not touched., and the 37 bundled logos in the
app itself (a separate app change, not touched).


## Second visual batch, 40 more distinct images

Drawn at random (seed 11) from the 308 images left after the first three passes. 38 match their key;
two need a name check rather than a removal, both listed in the table below.

| name_key | image hash (first 10) | conclusion |
| --- | --- | --- |
| reckitt benckiser | dfceb63308 | mark matches the key |
| acm dermatological laboratories | 0ad318ffc5 | mark matches the key |
| pharma dar | f9c862b3bc | mark matches the key |
| vitabiotics | f5438c10c9 | mark matches the key |
| tabarak trade | 4f6ea95612 | mark matches the key |
| al mottahedoon | 554e28c532 | check the company: the image is a J PHARMA mark for a key that means "the united" |
| corden pharma s.p.a | 783b4595b9 | mark matches the key |
| f.hoffman la roche | 86776394e3 | mark matches the key |
| nork | 0a7dbdfddf | mark matches the key |
| pharma mix | 9dd46bb674 | mark matches the key |
| sanofi pasteur-france | 8b1f79c3e4 | mark matches the key |
| meta care | aee430940c | mark matches the key |
| queen pharm international | 1a483ac9b1 | mark matches the key |
| biotest pharma germany | bb70a34e8e | mark matches the key |
| internovo | b6bc029b6b | mark matches the key |
| leo pharma | 55254abf43 | mark matches the key |
| pharmed health care | 15f1e58977 | mark matches the key |
| ipc | 42f7b562f8 | mark matches the key |
| german red cross | 90f64e2b55 | mark matches the key |
| holland and barriet | 021b0061dd | mark matches the key |
| egyptian company of cosmetics | f7699b216c | mark matches the key |
| heldz | 75bc1c42ae | mark matches the key |
| hikma | 850ae39108 | mark matches the key |
| trend pharm | eadf88695e | mark matches the key |
| grand | 2b3953609a | mark matches the key |
| healthy care | f9530f5d1d | check the name: Latin wordmark reads LanoCare, the Arabic alias reads سانوكير (SanoCare) |
| medac | 50e67e403d | mark matches the key |
| pharma penta agro | c5fa5e1f99 | mark matches the key |
| elarabi medical | 75591cad67 | mark matches the key |
| misr | 47d44d10c0 | mark matches the key |
| pharmena | 023ad0dbba | mark matches the key |
| ibsa - switzerland | 66c3a3ce57 | mark matches the key |
| innovaka | c81a88108c | mark matches the key |
| top pharm incorporation | 78987bbb16 | mark matches the key |
| penta | 7ce472365a | mark matches the key |
| ateco | ddfb356a59 | mark matches the key |
| organopharma | 3affdc8791 | mark matches the key |
| cardinal | a6728be94a | mark matches the key |
| dawa | a353d41562 | mark matches the key |
| chemipharm | 742e1504b1 | mark matches the key |


## Third visual batch, 40 more distinct images

Drawn at random (seed 13) from the 268 images left. 36 match their key; four are wrong company and are
listed both here and in the defect table above.

| name_key | image hash (first 10) | conclusion |
| --- | --- | --- |
| borg | 6f21b5b2d8 | mark matches the key |
| becton, dickinson and | 308843f077 | mark matches the key |
| ferring | 68b3b6a9a1 | mark matches the key |
| alfacure | d643199065 | mark matches the key |
| thornton & ross | 96db8fd18a | mark matches the key |
| splendid | 8effffabde | mark matches the key |
| aug pharma | 7f52f39ee8 | wrong company - the image is a BIOPLAX LIMITED mark |
| laboratorio genove | 5948a24411 | mark matches the key |
| h.lundbeck a/s denmark | 3b297f1190 | mark matches the key |
| hi-pharm | e9357d9a7e | mark matches the key |
| alcon | 6b9156d7ac | mark matches the key |
| trendy | 7cf1c86b10 | wrong company - the image is the trendol Superlig football league mark |
| hospira inc.-uk | c083827e40 | mark matches the key |
| elhakim | 0e9c5df6e7 | mark matches the key |
| al kamal importing & marketing | bd61d8c98d | mark matches the key |
| leader cosmetics | eba062d11e | mark matches the key |
| jamjoom | d84485e005 | mark matches the key |
| u-richi | 3c28f51c42 | mark matches the key |
| ki | 8e0875c319 | wrong company - the image is the Kyiv city logo (КИЇВ) |
| veexia | 0f3416361c | mark matches the key |
| namaa egypt medical | 0984b01926 | mark matches the key |
| aspire | 0089f9390e | mark matches the key |
| unimack | b290732e17 | mark matches the key |
| elixir | 51090b98ec | mark matches the key |
| el fath | 722122d0d3 | mark matches the key |
| khufu | 715c0564a8 | mark matches the key |
| filaxis laboratories-argentine | 2e2296e435 | mark matches the key |
| pyramid | 07c6f47cd5 | mark matches the key |
| chiesi italy | 5b8bc70a31 | mark matches the key |
| western pharmaceuticals | ae9be9442d | mark matches the key |
| new boston | 6fc4c66ee7 | mark matches the key |
| dulex lab | 2c33d35103 | mark matches the key |
| pharco | 378f41dfc9 | mark matches the key |
| foltene laboratories | 37237c63f6 | mark matches the key |
| bpl bio products lab. u.k | 59c3204888 | wrong company - the image is the City of Boston seal, not a laboratory |
| ever neuro | e5e82123b3 | mark matches the key |
| stio life science | 8c8863d632 | mark matches the key |
| herbaland naturals | c552712931 | mark matches the key |
| high performance | 0f179c81ca | mark matches the key |
| floxia international sarl | 53e3d9513c | mark matches the key |


## Fourth visual batch, 40 more distinct images

Drawn at random (seed 17). All 40 match their key.

| name_key | image hash (first 10) | conclusion |
| --- | --- | --- |
| p&c labs | 6ab10029fa | mark matches the key |
| eisai europe | 7db742dc7e | mark matches the key |
| f. hoffmann-la roche | 504a27838c | mark matches the key |
| premier international | fcac18c9cb | mark matches the key |
| pharmacure | 3cf646bd15 | mark matches the key |
| weiser | da2451f657 | mark matches the key |
| norgine | 4746df163b | mark matches the key |
| advocure bio | a705b00c33 | mark matches the key |
| copad egypt for trade and | dd3f94799b | mark matches the key |
| advance | ca1faced7a | mark matches the key |
| medico | 8fe35dffcb | mark matches the key |
| medinza pharm | b034128f44 | mark matches the key |
| derma planet | 336503008e | mark matches the key |
| sato | 0493e89b76 | mark matches the key |
| pharma mart | 382b8a5901 | mark matches the key |
| pdrtc | 1d06861344 | mark matches the key |
| sun pharm | 1fc6eed5d5 | mark matches the key |
| tabuk pharmaceutical manufacturing | defc559870 | mark matches the key |
| next | 9ad7447189 | mark matches the key |
| el nasr | e366b6bc5e | mark matches the key |
| dubai | ff2d2da2fe | mark matches the key |
| biocapital | 45896cf25c | mark matches the key |
| cosmo pack | 536e8bf35a | mark matches the key |
| korea united | 2bcc5bef1d | mark matches the key |
| organix | ddcfa34363 | mark matches the key |
| vamira | 104db41306 | mark matches the key |
| boehringer ingelheim | 3ae53301a2 | mark matches the key |
| apipharma | 685195304e | mark matches the key |
| sanotact | 785f7b8281 | mark matches the key |
| atm | 123bc94432 | mark matches the key |
| panax | f6e5a2fa25 | mark matches the key |
| royal link | a4f85d447d | mark matches the key |
| acrostone | 7755ed0d9c | mark matches the key |
| med care | 996870dae7 | mark matches the key |
| badr | f6d6350ff6 | mark matches the key |
| globe international | f5a6bd414f | mark matches the key |
| koria green cross | 32c27aaa2c | mark matches the key |
| hoechst | a3545b9158 | mark matches the key |
| innovec | f706e86bcf | mark matches the key |
| egyptian pharmex | 6c46072929 | mark matches the key |


## Final sweep, the remaining 188 distinct images

The rest of the hosted set, inspected in five sheets. Seven more wrong-company marks turned up, plus one
note. Everything else matches its key.

| name_key | image hash (first 10) | conclusion |
| --- | --- | --- |
| rotabiogen | 6a824f11f6 | mark matches the key |
| lg life science ltd -korea | 97862ac15c | mark matches the key |
| cipla | 9a54e11825 | mark matches the key |
| sphinx | 60e56a9062 | wrong company - the image is the SPHINX AND THE CURSED MUMMY film mark |
| zeta | 629ea9b312 | mark matches the key |
| k&m | 525c5a31ca | wrong company - the image is K&M COMPUTER |
| international drug industries | c4f2e19b25 | mark matches the key |
| riva | 92c8639f61 | mark matches the key |
| biophar | e1f7fa3337 | mark matches the key |
| otsuka al obour | 510108ec9c | mark matches the key |
| eimc | 24507cd8c0 | mark matches the key |
| jedco | 592f05119a | mark matches the key |
| natrol | cee304e560 | mark matches the key |
| pharma dream | 6badfe84cf | mark matches the key |
| hope | afb4dbb2b8 | mark matches the key |
| tabuk medical | d9051c1a13 | mark matches the key |
| rilastil laboratori milano | 38143af0c8 | mark matches the key |
| pharma zone | ea1622d347 | mark matches the key |
| sfn | cf5c16ed67 | mark matches the key |
| marnys | 5b467788fe | mark matches the key |
| pioneer | 513a22b326 | mark matches the key |
| fresenius kabi | bc94020777 | mark matches the key |
| omega pharmaceutical and | 686fc606cf | mark matches the key |
| cipla ltd. - india | 64b81e203b | mark matches the key |
| takeda pharma | dbe4ddf3bf | mark matches the key |
| technocure | d2c83a2b81 | mark matches the key |
| hochster | e145a7aa99 | mark matches the key |
| reckitt benckiser healthcare | a2081d169b | mark matches the key |
| biopharm | be2986c253 | mark matches the key |
| bayer | c734d61183 | mark matches the key |
| talent pharma group | f9f99f26e2 | mark matches the key |
| gedeon richter | 7ad5db9bc2 | mark matches the key |
| alfa | 07cfdcabc7 | wrong company - the image is the Alfa Romeo badge |
| maddox | 5f70905e76 | mark matches the key |
| guerbet | 13dc61f841 | mark matches the key |
| sejo | d17706a214 | wrong company - the image is Sejong University |
| utopia | 630377c083 | mark matches the key |
| ego pharmaceuticals pty | 3bf05fd903 | mark matches the key |
| duomed | 79f6337e53 | mark matches the key |
| p.medex | 73fd1166ff | mark matches the key |
| servier egypt | b3ba673bd9 | mark matches the key |
| hygint | 1352043ac2 | mark matches the key |
| mylan s.a.s-france | 0aea1dfedd | mark matches the key |
| dbk | 40969c01fe | mark matches the key |
| sunny pharmaceutical | 59a62adf39 | mark matches the key |
| egypharma | be4771c068 | mark matches the key |
| mira international | 075e61c65e | mark matches the key |
| october pharma | 1a14fb4d5a | mark matches the key |
| sovalue | a552cc12d6 | mark matches the key |
| memphis | 79647781dc | mark matches the key |
| svr laboratoire dermatologique | 4cc0df7a20 | mark matches the key |
| salus | 4d2f1c2184 | mark matches the key |
| grünenthal | 1b19521c83 | mark matches the key |
| nerhadou international | 8b02bb6230 | mark matches the key |
| hetero labs | 2ef38dae91 | mark matches the key |
| xeedia | 9c6f5e01de | mark matches the key |
| msd merck sharp & dohme | a0cf9fedab | mark matches the key |
| abbott | 17829bfbeb | mark matches the key |
| merck sharp & dohme | 3f45f430bc | mark matches the key |
| alphabet | 76b7f36888 | mark matches the key |
| bme | d605393944 | mark matches the key |
| try me | 418eb134f4 | mark matches the key |
| avantic | 714866858c | mark matches the key |
| new chapter | b6d75bb16f | mark matches the key |
| wadi el neel benta | 81ef88a99e | mark matches the key |
| acm | 5d44ef0734 | mark matches the key |
| laboratoire dermatologique | 4691db338c | mark matches the key |
| ugp pharma | 398c5fde13 | mark matches the key |
| ecc | f3559ea207 | mark matches the key |
| organics | c82d7537cb | mark matches the key |
| phoenix marketing group | a1906bff1b | mark matches the key |
| organic | e731e33b03 | wrong company - the image is the Organic Letters journal mark |
| global advanced pharmaceuticals | c16d5dd8f7 | mark matches the key |
| pfizer | 91a5831830 | mark matches the key |
| pharmacon | 6997fc1b87 | mark matches the key |
| wyeth pharmaceuticals | 734042fb34 | mark matches the key |
| bioriginal international group | ed0a94982c | mark matches the key |
| gypto | 5e1995f85b | mark matches the key |
| eli lilly and | d801001c01 | mark matches the key |
| tabuk trading | 6244d2b679 | mark matches the key |
| servier | e65d8b2459 | mark matches the key |
| alza corporation-usa | 2061cd8038 | mark matches the key |
| unitrade | 916fd855b7 | mark matches the key |
| amoun | 982003bce3 | mark matches the key |
| zad | 927205ff4b | mark matches the key |
| marketova pharma health care | d315335b86 | mark matches the key |
| accord healthcare | 7239f5209e | mark matches the key |
| majestic biopharma | a4fae77a00 | mark matches the key |
| cid | 6dfaf23afe | mark matches the key |
| biofactor | d258f14fdb | mark matches the key |
| acdima international trading | 8b596a4300 | mark matches the key |
| vitalogy | 6f4c682481 | mark matches the key |
| gama pharm | d6c6ca28aa | mark matches the key |
| safe | 2cb64841a4 | mark matches the key |
| al rowad pharmaceutical industrial | 74a1f3906d | mark matches the key |
| csl behering-gmbh -germany | 770362aa25 | mark matches the key |
| geopharma | b2bf8a1056 | mark matches the key |
| rpg life science limited- india | f17dfeb347 | mark matches the key |
| brother | bcdc307943 | mark matches the key |
| aniva international | e00c74b3db | mark matches the key |
| janssen | 58ece2a9b5 | mark matches the key |
| mepaco | 6a02a5f548 | mark matches the key |
| beesline | db67f63abc | mark matches the key |
| paxal | 68fd896964 | mark matches the key |
| egyptian pharmaceutical trading | 80ceb9a1ed | mark matches the key |
| chemedica | f2af72b962 | mark matches the key |
| hepta | ecfb04a48e | mark matches the key |
| novo nordisk | ca401432f3 | mark matches the key |
| mundipharma | d048750f79 | mark matches the key |
| max muscle elite | 11c9b681eb | note - a supplement retail chain mark, not a manufacturer |
| aspin | ea0fd675f8 | mark matches the key |
| multipharma | df8fb1466c | mark matches the key |
| kempetro | 0c84fddd38 | mark matches the key |
| pharma net | 1cd9c32b5b | mark matches the key |
| bendalis | 1a8200b790 | mark matches the key |
| vichy laboratories | f867b65d9c | mark matches the key |
| treat international | 25bde18f85 | mark matches the key |
| pharmacare premium | 6aac542b8a | mark matches the key |
| geoxil | ead1690d49 | mark matches the key |
| multi-insight | 7af111da69 | mark matches the key |
| sedico | fbe74a9615 | mark matches the key |
| egyphar | 2eab0c11bf | mark matches the key |
| ibn sina | a1402f8c5c | mark matches the key |
| eba | 0428b5c56c | mark matches the key |
| optimum nutrition | 56e55bfb8f | mark matches the key |
| el-dawlia | afa5ac6056 | mark matches the key |
| apex pharma | 496fd1fe63 | mark matches the key |
| liptis | 7c16aa5ed4 | mark matches the key |
| inspire | 9ce5804cf9 | mark matches the key |
| inspire pharmaceutical company ipc | 8f487fe500 | mark matches the key |
| ugc | 3af780a626 | mark matches the key |
| nutrisynth for trade and distribution | e109736273 | mark matches the key |
| biovera | 3f985cc15a | mark matches the key |
| sabaa international | 6c8df82664 | mark matches the key |
| celgene corporation | 036271e1e8 | mark matches the key |
| ferrer internacional | d565af2b51 | mark matches the key |
| phytomed | d66e979c8c | mark matches the key |
| laboratoires expanscience-france | 3d6111982f | mark matches the key |
| protu | 161b383266 | mark matches the key |
| sanofi aventis | 2e25f668b7 | mark matches the key |
| el obour modern | 73a0c797d5 | mark matches the key |
| egyptian dutch | 09ab8ebd39 | mark matches the key |
| opella healthcare | 8285fc9e95 | mark matches the key |
| pfizer holding france | 8f10e681cd | mark matches the key |
| el-nile | 939abbaf29 | mark matches the key |
| parishia | 895ba2673f | mark matches the key |
| top pharm | 65926c81a3 | mark matches the key |
| sigma | f2e2cee0bf | mark matches the key |
| la roche-posay | 5628788ead | mark matches the key |
| international drug agency | 8a43c888b9 | mark matches the key |
| spimaco | d1f7fdec91 | mark matches the key |
| shefaa egypt | 6ad86e03ae | mark matches the key |
| ssk | 9c44fb3fc0 | mark matches the key |
| melano | 9358001316 | mark matches the key |
| genesis | fd616dcae6 | mark matches the key |
| el eman | d511b1677b | mark matches the key |
| menarini - von heyden | ddac841f9c | mark matches the key |
| sano | 6aa3fa184f | mark matches the key |
| allergan | a8b46b78e2 | mark matches the key |
| gsk | c32d3002bb | mark matches the key |
| aspin pharma ceutical | 2871126acc | mark matches the key |
| villa borghini s.r.l | 05ac16d973 | mark matches the key |
| nuxe laboratory | 91a17d3ee7 | mark matches the key |
| soficopharm | d24723f1eb | mark matches the key |
| pharmazad | 738931f325 | mark matches the key |
| advocure | a1d877139a | mark matches the key |
| now foods | 4e5388ddd7 | mark matches the key |
| pharma solutions | c96bb45cc2 | mark matches the key |
| the nile | 6b12bda2c5 | mark matches the key |
| boston health | edf8823108 | mark matches the key |
| akhnaton trading and distribution | b7639e5c65 | mark matches the key |
| orchidia | 10977487e6 | mark matches the key |
| skiva | 30d86fb3cd | mark matches the key |
| gennecs | 23174f1059 | mark matches the key |
| acino | d7412c1633 | mark matches the key |
| onco pharm | f09590a147 | mark matches the key |
| ibm | 4b0b001102 | wrong company - the image is the IBM logo |
| eli lilly | bd38ff5724 | mark matches the key |
| cura nova therapeutics | 61f5ee8acc | mark matches the key |
| medic science | cff43fbb53 | mark matches the key |
| prime | 2223004c74 | mark matches the key |
| merck | 847a0a0153 | mark matches the key |
| nutravia | bc029d825f | mark matches the key |
| kairos | 8ea9969477 | mark matches the key |
| sanocare | fc3c355eac | mark matches the key |
| actavis | ede6a65c89 | mark matches the key |
| biomed | fc615fb5a1 | mark matches the key |
| ivatherm srl | 62fffdc73c | mark matches the key |
