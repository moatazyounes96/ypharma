# Database rules

Read this before you touch the catalog database.

These rules exist because of one incident: between 24 and 26 November 2026 the Supabase
organisation used 14.3 GB of egress in three days, against a free plan that includes 5 GB
for the whole month. The org went over quota, and projects are restricted (HTTP 402) from
26 December 2026 unless the usage comes back inside the plan. Egress, not disk, is the
resource that gets an organisation restricted, and it is the one nobody watches.

Every rule below is written with the reason it exists. Follow the rule, and if a job seems
to need an exception, say so before you act.

## 1. Bulk loads, exports and dumps run inside the database

Use `COPY` on the server side, or a direct connection through the pooler. Never page whole
tables through the REST API.

- Right: `COPY (SELECT * FROM public.products) TO STDOUT WITH CSV HEADER` over the pooler,
  or `COPY public.products FROM STDIN` to load.
- Wrong: a loop of `GET /rest/v1/products?limit=1000&offset=...` to read or write a table,
  or a client that fetches a whole table to count or re-upload it.

Why: every byte that leaves the database counts as egress, including rows pulled through
REST to be processed somewhere else. A single REST page of 1,000 catalog rows is about
220 KB of JSON (43 KB on the wire with gzip); reading the 83,355-row catalog that way is
18.5 MB per pass, and a job that repeats it, or writes rows back the same way, reaches
gigabytes in a day. The 24-26 November burst is exactly this shape. A server-side `COPY`
moves the same data with no HTTP layer and no per-row overhead.

## 2. Backups and archives live off Supabase

Write every backup or archive to Google Drive or the site, verify it, and keep it there.
Never leave a backup table sitting inside the project.

- Verify means: the file opens, and its row count matches the live table, before anything
  else happens to the source.
- A 141 MB backup table inside a 500 MB database is also what pushes the database over its
  size limit, so a backup kept in place hurts twice.

## 3. Nothing is dropped or overwritten without a verified copy

Drops and destructive updates happen only after rule 2 is satisfied, and only when someone
with the authority asked for that specific drop. Deleting data is not a cleanup task you
give yourself.

## 4. The app reads its index as one static file

The catalog name index is published as one compressed file on the site with a small version
file next to it:

- `https://pharmadex.kineticegypt.com/names.v3.tsv.gz` (the index)
- `https://pharmadex.kineticegypt.com/names.version.txt` (the version check; `.json` is
  refused by the site with a 403)

The app checks the version, downloads the file once when it changed, and caches it. It does
not page the index out of REST. The price workers keep their KV cache (24 h) in front of
catalog reads, so a cache hit never reaches the database.

## 5. The free tier numbers, and what they mean in practice

| Limit | What it means here |
| --- | --- |
| 5 GB egress per cycle | The number that gets the org restricted. One REST paging pass over the catalog is ~18.5 MB; a daily job doing that is ~550 MB a cycle, and a few of them is the whole allowance. |
| 500 MB database | `products` alone is 366 MB. Audit logs, QA tables and backup copies do not fit next to it; they belong off Supabase (rule 2). |
| 1 GB file storage | No dumps, images or APKs in Supabase buckets. |
| One day of logs | You cannot reconstruct last month's traffic after the fact. If a question about egress matters, measure it while it is happening, or read the usage chart's daily bars. |

The current cycle runs 23 Nov to 23 Dec. Cached egress is billed separately and does not
count toward the 5 GB.

## 6. Credentials

- The database passwords and service keys are in the secrets file on his Google Drive,
  `pharmadex-keys-and-secrets-<date>.txt`. Read them from there.
- Passwords never go in a message, a chat, a commit or a document. If you must hand a
  password to a person, put it in the vault and send the vault link.
- Connect through the pooler: `aws-1-eu-west-1.pooler.supabase.com:5432`, user
  `postgres.<project-ref>`. The direct `db.<ref>.supabase.co` host is IPv6-only and will not
  answer from most machines.

## 7. The app never reads whole tables on a schedule

No client-side polling of a whole table, and no "refresh everything" timer. Anything the app
needs in bulk ships as the static index (rule 4) or comes from a cached worker response.
A phone that pulls a table every launch is the same mistake as a REST dump, repeated by
every install.

## Appendix: the shapes that are already in use

Dump one table to a gzipped file, server side:

```python
import gzip, psycopg2
conn = psycopg2.connect(host="aws-1-eu-west-1.pooler.supabase.com", port=5432,
                        user="postgres.<ref>", password=..., dbname="postgres")
with gzip.open("table.csv.gz", "wb") as f:
    with conn.cursor() as cur:
        cur.copy_expert("COPY (SELECT * FROM public.table) TO STDOUT WITH CSV HEADER", f)
```

Check it before you trust it: `gunzip -t file.csv.gz`, then count rows with
`zcat file.csv.gz | wc -l` (one more than the row count, for the header) and compare with
`select count(*) from public.table`.

Load it back the same way, in one transaction, with `COPY ... FROM STDIN`.

Publish the index: build the file from the catalog, write the version file with the row
count and the sha256, upload both to the site root, and check them over the public URL
(http 200, size and sha match, and the row count survives a `zcat | wc -l`).

## Source type and document id are separate fields (2026-12-08)

`dose_rule_source` now carries `source_type`, and it must stay separate from the document
identifier. Two classes exist:

- `leaflet_document` - a real document we hold or can name: an Egyptian leaflet (identified by
  its publisher line and EDA number), a DailyMed setid, an emc product id. The identifier goes
  in `setid` and, where there is one, the link in `url`.
- `catalogue_row_dosage_text` - the dosage sentence the catalogue carries on a product row, when
  the document itself was not located. It has **no** `setid`. The rows it covers are named in
  `publisher` and the note on the rule says the document was not located and that a leaflet, if
  one turns up, overrides the row text.

The approval gate `dose_rule_require_two_sources` counts a document id or an Egyptian leaflet
publisher as a document, and a `catalogue_row_dosage_text` row as a weaker source. Two
independent sources and two independent publishers are still required, so a rule cannot be
approved on row text alone.

Never put a fake document id in `setid` to satisfy the gate. A setid that is not a document
identifier makes the gate accept something it was built to refuse, and the next reader cannot
tell the two classes apart. This is the reason the column exists.

For the Neon build: carry source type and document id as two columns from the start, with the
gate reading the type rather than inferring it from which field happens to be filled.

## An ATC code is never inferred from inside the catalogue (2026-12-10)

**The rule: an `atc_code` may only come from an authoritative registration source. Do not infer one
from another row in this catalogue, however clean the match looks.**

Tried on 2026-12-10 and reverted the same hour, with 129 rows written and then cleared. Two
independent pieces of evidence killed it.

1. **The same product resolved to two different codes.** Product "Mirablad" exists on two rows. One
   resolved to `A10BD20` (combinations of oral blood glucose lowering drugs) and the other to
   `N05AH04` (diazepines). Both passed the rule that was supposed to make the match safe: a single
   code among coded products of the same record type, matched on registration number or on an
   identical ingredient-and-strength signature. Two twins produced two codes for one drug, so the
   uniqueness the rule tested was uniqueness per row, not uniqueness per product.

2. **41% of the only checkable rows contradicted their own group name.** Of the 129 coded rows, 58
   already carried a group name that could be compared with the code's WHO name. Three matched
   exactly, 31 shared a significant word, and **24 shared no word at all** - a row asserting
   `A10BD20` while its own group field said `Urologicals, urinary antispasmodics`. The other 71 rows
   had no name to check against, which is not the same as being right.

The reason the rule exists: a wrong ATC code is worse than a missing one. Missing means "we do not
know". Wrong means the app asserts a pharmacological class the product is not in, and a pharmacist
reading it has no way to tell.

**Related finding: `registration_no` is not a unique product key.** 6,186 pairs of rows share a
registration number across record types, 4,994 product-side rows over 4,969 numbers - 6,181 of them
cosmetic-to-drug. Cosmetics and biocides are numbered in their own series starting from small
integers (biocide seq 6933 is registration `97`) and the drug series overlaps them numerically, so a
mascara pairs with dasatinib. Anything that treats `registration_no` as unique - duplicate
resolution included - will be wrong. Evidence:
`/downloads/atc-backup/registration_no_shared_across_record_types_20261210.csv`.

What stays true from that attempt: 62,727 of 83,404 rows have no `atc_code`. 5,582 had a
catalogue-internal candidate, of which 480 survived a same-record-type test and 129 survived the
`match_status` filter, and all 129 are blank again. The rest of the 62,727 need a real registration
source, which is a sourcing decision with a cost, not a script.
