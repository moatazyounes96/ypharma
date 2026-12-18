# The device database

One SQLite file the phone downloads after login and searches offline. It replaces nothing on the
server: it is the catalogue, repacked small enough to sit on a phone.

| | |
| --- | --- |
| file | `catalogue.v1.db` |
| size on disk | 216,694,784 B (206.7 MiB) |
| download | `catalogue.v1.db.gz`, 62,350,602 B (59.5 MiB), gzip -9 |
| version | `2026121401` (same shape as the bundle: `yyyyMMddNN`) |
| built | 2026-12-14, from `pharmadex_catalogue_only.db` sha256 `691d1af6…876f2` |
| contents | 81,191 products · 148,311 product-ingredient links · 116,244 interaction pairs · 1,262 interaction texts · 281 dose rules |

## What is in it

`product`, `pack`, `product_ingredient`, `ingredient`, `company`, `atc_group`, `atc_index`,
`dosage_form`, `route`, `department`, `product_form_route`, `product_identifier`,
`product_composition_note`, `product_key`, `substance_key`, `substance_dictionary`,
`ingredient_base_map`, `dose_rule`, `dose_rule_alias`, `dose_rule_source`,
`product_dose_profile`, `home_slide`, `price_market`, `data_release`, `interaction_pair`,
`interaction_text`, and `build_info`.

Table names drop the source schema prefix (`catalog.`, `clinical.`, `content.`, `market.`) because
the app queries them without quoting. The full map is in `build_info.name_map` inside the file, so
the file explains itself.

## What was dropped, and why

- **`content.leaflet_section_text`** (528,572 cells, 1.14 GB). It exists only in the full build,
  which its own index calls "the optional data pack, not the one to bundle with the app".
- **`clinical.product_interaction`** (6.4 M rows, 105.7 MB). It is a cache, and a cache of a
  different question: its `partner` column is a *substance* id, so a row says "product × partner
  substance", while the app answers from ingredient pairs. The two disagree per product, measured
  on the same source: 1,841 against 2,183 for one product, 1,609 against 1,104 and 1,609 against
  1,365 for two others, and it covers 18,345 products against the pair path's 23,304. Shipping it
  would put a number on the screen that disagrees with the list under it. The app already uses the
  pair path, so the database matches what a user sees today. If the server's exact counts are ever
  wanted offline, that table is +105.7 MB on disk and the download impact has not been measured.
- **`clinical.interaction_rule`** (114,167 rows, 38.6 MB). Every one of its text tuples was checked
  against `interaction_pair`: 0 unmatched. It carried no text the pair table does not have, and
  dropping it also removed the most compressible bytes in the file, which is why the download is
  59.5 MiB rather than the 56.7 MiB first estimated.
- **`content.product_section`, `content.section`** — leaflet structure; the text it points at is
  server-side anyway.
- **`interaction_pair_moiety`, `moiety_group`** — editorial moiety mapping; no screen reads it.
- **Review/editorial columns** (`status`, `review_*`, `created_at`, `updated_at` where unused).

## Interaction text is stored once

116,244 pair rows carry only **1,262 distinct texts**. `interaction_text` holds each text once and
`interaction_pair` holds `(ingredient_a_id, ingredient_b_id, rule_id)`. That took the pair data
from 58 MB to a few MB.

## `data_release`

Rewritten at build time, because the published row still said `2026-12-09` with every count NULL:

```
data_release_id 4 · built_at 2026-12-14 17:30:45+00 · product_count 81,191 · section_count 0
rule_count 1,262 · pair_count 116,244 · search_checksum 72d6418…b8384 · is_current 1
```

`search_checksum` is the sha256 of `product_id|name_key|name_key_ar` for every product in
`product_id` order: two builds of the same data agree, and any changed row changes it. The updates
page reads `built_at` for the date and `build_info.version` for the version.

## How to rebuild

```bash
# 1. the source: reassemble the published parts (Drive folder 1A3WIAEpRszVbjdV8e6wZM-ox0Dgy3TtF)
cat pharmadex_catalogue_only.db.gz.part-* | gunzip > pharmadex_catalogue_only.db
sha256sum pharmadex_catalogue_only.db      # 691d1af669841d63802a0e30ca7672e30307ae03037c08e29ecbf8e4d79876f2

# 2. the build
./db/build_device_db.sh pharmadex_catalogue_only.db out/ 2026121401
# prints db_bytes, gz_bytes, gz_sha256, search_checksum
```

A from-CSV rebuild is not possible from this repo: the script that turned the 163 shards into the
source database is not here and not in the source folder (the database's own note names the
catalogue project it came from). That script is what a full rebuild would need.

## The version file

`catalogue.version.txt`, published next to the file, is the whole update protocol:

```json
{"version":2026121401,"bytes":62350602,"db_bytes":216694784,"sha256":"d1e9a3fa…334dab","built":"2026-12-14","products":81191,"pairs":116244,"dose_rules":281,"leaflet":false}
```

It is the same contract `bundle.version.txt` and `names.version.txt` already use: the phone asks
this ~200-byte file whether it needs a new copy, and pays for the 59.5 MiB only when the answer
changed. `bytes` is the gzip as published and `db_bytes` the file it unpacks to, which is what the
phone checks its free space against before it starts (the new file has to fit beside the old one
for the length of the swap). `sha256` is over the **gzip file as published**, so a truncated or swapped download is
discarded rather than opened.

Publish order matters: upload `catalogue.v1.db.gz` first, then write the version file. A version
file that names a file which is not there yet is the one failure mode that leaves phones retrying.

## The notification, and what the server has to write

He asked for the database to be "treated like the update in notifications". The client half is in
`data/NotifUpdateClear.kt` and `ui/screens2/NotifClassifier.kt`:

- a row with kind `data_update` (also `db_update`, `database_update`) draws with the update icon and
  tint, not as a grey system bell;
- the row is hidden once the phone holds the build it names. The build id has to appear in the
  title or body as `yyyyMMddNN`, and the row is left alone when the phone has no database yet
  (version 0), because then the row is the only pointer to the download;
- an app-update row is never judged by the database version, and a data row is never judged by the
  APK's version code. The two questions have different answers.

What is not built here: **the row itself**. Writing one when a build is published means inserting
into the production notifications table, which is his database, not ours. The contract for whoever
publishes the build is one insert:

```
kind:  'data_update'
title: 'قاعدة بيانات جديدة 2026121401'   -- the build id must be in the text
body:  the Arabic release note, if any
```

Until such a row exists, nothing in the app invents one: a new build is found by the version file
check, which is what actually delivers the data.

## The leaflet pack, and why it is blobs

He settled it on 14 Dec: nothing that needs the network, so the leaflet text ships too, as a third
versioned file. Measured on the 2026-12-14 data:

| form | on disk | gzip -9 (download) | read one product's leaflet |
| --- | ---: | ---: | ---: |
| plain rows `(product_id, section, lang, text)` | 1,220,673,536 B (1.14 GiB) | 311,782,678 B (297.3 MiB) | 0.04 ms |
| per-product zlib blob (shipped) | 333,295,616 B (317.8 MiB) | 316,132,832 B (301.5 MiB) | 0.11 ms |

Same download within 4 MiB, a third of the disk, and about 0.07 ms more per read on a desktop.
`db/build_leaflet_pack.py` writes it: one row per product, both languages inside the same blob, so
switching language is not a second read or a second download. 528,431 cells across 71,229 products;
9,962 of the 81,191 products have no leaflet text at all and get no row.

With all three files local, a fully offline install is:

| file | on disk | download |
| --- | ---: | ---: |
| `catalogue.static.v1.db` | 191,680,512 B | 58,904,753 B (56.2 MiB) |
| `catalogue.changing.v1.db` | 25,305,088 B | 3,778,091 B (3.6 MiB) |
| `leaflet.v1.db` | 333,295,616 B | 316,132,832 B (301.5 MiB) |
| **total** | **550,281,216 B (525 MiB)** | **378,815,676 B (361 MiB)** |

The static and changing files are built by `build_device_db.sh` today as one file; splitting them
is the next change, and the line between them is: static = product, pack, company, ATC, dosage
forms, routes, ingredients, identifiers, home slides; changing = interaction pairs and texts, dose
rules with their aliases and sources, product dose profiles, and prices. Prices are in the changing
file because a price edit is the most likely change that is not a catalogue change, and it should
not cost a phone 56 MiB.
