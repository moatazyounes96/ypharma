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

## Defects found so far

| name_key | finding | reason |
| --- | --- | --- |
| kahira | Chinese jewellery mark (尚晨珠宝) | not a logo, wrong company |
| up pharma | SLEEK HOSPITAL mark | wrong company |
| emc | Dell EMC corporate mark (two different files) | wrong company |
| startech | BRABUS car-tuning wordmark | wrong company |
| shado | SHADOW HUNTERS film/game mark | wrong company |
| aug pharma | BIOPLAX LIMITED mark | wrong company |
| trendy | trendol Süperlig football league mark | wrong company |
| ki | Kyiv city logo (КИЇВ) | wrong company |
| bpl bio products lab. u.k | City of Boston seal | wrong company |
| rexol usa | a few pixels, illegible | unreadable |
| epg | mark shrunk into a 256x26 strip | unreadable |
| vortex | 256x16 hairline wordmark | unreadable |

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

The remaining ~228 distinct images outside the passes above, and the 37 bundled logos in the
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
