# Drug-interaction data: sources, licences, and what the app may ship

This document is the licence record for the interaction data in the app. If it and the
database disagree, this document is wrong and must be fixed the same day.

## Source 1: Zenodo DailyMed-derived DDI v4 (CC BY 4.0)

- Record: doi:10.5281/zenodo.24099425, published 2026-11-10, version v4.
- Licence: CC BY 4.0. Commercial use allowed. Attribution required, stored on every
  row (`source_name`, `source_version`, `source_date`, `source_url`, `source_licence`,
  `source_attribution`) and shown on the interactions screen.
- Live rows: 2,513 in `public.interaction_pair` with
  `source_kind = 'label_via_dataset'`, `evidence_level = 'label-derived'`,
  `status = 'ok'`. 658 distinct ingredient names. Severity: 1,198 moderate,
  1,170 major, 116 minor, 29 contraindicated. These pairs are extracted from official
  labels by a published dataset, so the app labels them label-derived and quotes the
  label sentence.
- 43 of those rows were loaded after the source CSV
  `pharmadex_interactions_zenodo_v4.csv` (2,472 rows) was built, and the two self-moiety
  rows below were never loaded, which is why the table holds 2,513 and not 2,472.

## Source 2: DDInter 2.0 (CC BY-NC-SA 4.0)

- Dataset: DDInter 2.0, downloaded 2026-12-07 from the public CSV files on
  https://ddinter2.scbdd.com/download/.
- Citation: Tian Y, et al. DDInter 2.0: an enhanced drug interaction resource with
  expanded data coverage, new interaction types, and improved user interface.
  Nucleic Acids Research 2025;53(D1):D1356-D1362.
- Licence, quoted from the publisher's own terms page
  (https://ddinter2.scbdd.com/terms/, section "Data licensing", read 2026-12-08):

  > The DDInter data is made available under a Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International license. Except as otherwise provided in any additional terms for a service, you may print or download content from the services for your own personal, non-commercial, informational or scholarly use.

  So: attribution, non-commercial only, and share-alike on any adaptation.
- Live rows: 43,703 in `public.interaction_pair` with `source_kind = 'external_dataset'`,
  `evidence_level = 'external-dataset'`, `status = 'ok'`. These are curated dataset
  pairs, not label sentences: the app labels them "Dataset note (not from the label)"
  and never presents them as label text.
- Provenance of the copy we loaded: 43,703 rows exported 2026-12-08 to
  `/downloads/ddi-eval-export-2026-12-08.csv`, 10,011,689 bytes, SHA-256
  `66b5c1f9b1ecc29d75011a32e096e11dd8bcddd6587ed29de35a9c268d55de64`.

### Non-commercial use: the owner's decision

The app is published free, with no charge, advertising, subscription or paid tier.
The owner confirmed this in writing on 2026-12-08:

- Message: "الاستخدام كله مجانى" ("the whole use is free").
- WhatsApp message id `wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E5REY0NkVEOERGMkIzOEJDRjcA`,
  received 2026-12-08 06:22:39 EET.

That confirmation is what allows a NonCommercial dataset to ship inside the app. If the
app ever stops being free, see the trip-wire at the end of this document.

### Attribution the app must display

Every pair carries its own source line, and the screen shows the combined attribution
under the list. The exact strings:

- DDInter pair: `DDInter 2.0, Tian Y et al., Nucleic Acids Research 2025;53(D1):D1356-D1362, ddinter2.scbdd.com`
- Zenodo pair: `DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0`
- Screen footer (both sources): `DailyMed (FDA) via Zenodo DDI 2026, doi:10.5281/zenodo.24099425, CC BY 4.0. DDInter 2.0, Tian Y et al., Nucleic Acids Research 2025;53(D1):D1356-D1362, CC BY-NC-SA 4.0.`

Both strings live on the rows themselves (`source_attribution`) and in the read path's
`attribution` field, so the app cannot display a pair without its source.

### Share-alike: what it obliges and how we meet it

CC BY-NC-SA 4.0 requires that if we distribute an adaptation of the DDInter database,
the adaptation goes out under the same licence, with attribution. Our interaction table
is such an adaptation: their pairs, matched to our catalogue's ingredient spellings,
with our severity vocabulary and our per-pair source labelling.

How we meet it: we publish the derived interaction table itself, as a plain CSV of
ingredient pair, severity, mechanism, management, evidence level, source and licence,
under CC BY-NC-SA 4.0, with the attribution line above and a README carrying the licence
notice, at a stable public location. It is a derived table, not a copy of their raw
download files.

- Prepared file: `/downloads/interaction-dataset-export-2026-12-08.csv` plus
  `/downloads/interaction-dataset-export-2026-12-08-README.md` (licence notice and
  attribution).
- The prepared file holds 46,216 rows (2,513 label-derived, 43,703 dataset-derived),
  17,377,973 bytes, SHA-256
  `bebd3316450203e5c612918abffaa912e91e3380f93f37f2ee2d578bd8b89d17`.
- Public location: **pending the owner's choice of host.** Until a URL is recorded on this
  line the share-alike obligation is not yet discharged, and this line is the reminder.

## Trip-wire: any commercial use requires a purge first

The moment the app stops being free to the user - a price, a subscription, an ad, a paid
feature, a paid bundle, or a distribution deal - every DDInter-derived row must be gone
before that build ships. This is not a judgement call and it is not satisfied by hiding
the rows in the UI: reachable with the app's key is shipped.

The purge, exactly:

1. Delete the rows and confirm by reading rows, not counts:
   ```sql
   delete from public.interaction_pair where source_name = 'DDInter 2.0';
   select count(*) from public.interaction_pair where source_name = 'DDInter 2.0';  -- must be 0
   select count(*) from public.interaction_pair;                                    -- must equal the Zenodo count
   ```
2. Drop the dormant schema copy in the same maintenance window, so a later rebuild cannot
   resurrect it: schema `ddi_eval`, tables `interaction_pairs`, `interaction_drugs`,
   `interaction_aliases`, `product_interaction_map`.
3. Replace `public.product_interactions_for` with the version that filters
   `source_kind = 'label_via_dataset'` only, so the read path cannot return an external
   pair even if a row survives.
4. Remove the attribution and licence strings that name DDInter from the read path's
   `dataset`, `license` and `attribution` fields, and from the screen copy.
5. Verify with the app's own anon key, from outside the app: the interaction endpoint
   returns zero pairs whose `source_name` is `DDInter 2.0` for a set of products that
   previously returned them.
6. Record the date, the reason, and who ran it in this document.

Tables and objects involved: `public.interaction_pair` (both sources live here, told
apart by `source_name` / `source_kind`), the `ddi_eval` schema copy, and the
`public.product_interactions_for` read path.

## What the app says about coverage, and why it must not change

- A recorded pair is shown with its severity, its source, and its source's own words.
- No recorded pair for a product is never shown as safety. The screen states that the
  dataset covers N of the product's M ingredients and records no interaction between
  them, and that a missing record is a gap in the data.
- A product whose ingredients are absent from the dataset is shown as non-coverage, not
  as a result.
- A blank management line stays blank: "No action is stated in the dataset for this
  interaction."
- The two sources are never blended into one undifferentiated list: label pairs come
  first, external dataset pairs follow, and every pair names its source.

## The nine self-moiety pairs

Nine rows pair a drug with another salt or ester of itself (Clopidogrel + Clopidogrel
bisulfate, and eight more listed in `db/migrations/0001_self_moiety_pairs.sql`). They are
the same active moiety and must never render as an interaction. They are set to
`status = 'rejected_self_moiety'` by that migration and excluded from every read.
