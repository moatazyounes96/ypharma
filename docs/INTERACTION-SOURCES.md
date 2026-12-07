# Drug-interaction data: which source is live, which is dormant

## Shipped source: Zenodo DailyMed-derived DDI v4 (CC BY 4.0)

- Record: doi:10.5281/zenodo.24099425, published 2026-11-10, version v4.
- Licence: CC BY 4.0. Commercial use is allowed. Attribution is required and is
  stored on every row (`source_name`, `source_version`, `source_date`) and shown
  on the interactions screen.
- What is loaded: 2,472 rows from `ypharma_interactions_zenodo_v4.csv` into
  `public.interaction_pair`. Two rows are stored with
  `status = 'rejected_self_moiety'` and excluded from every read: Perindopril +
  Perindopril arginine, and Salmeterol + Salmeterol xinafoate (the same active
  moiety under two salt spellings).
- `management` is blank on 1,877 of 2,470 rows. Blank means "no action stated in
  the label". The screen must render that sentence and never invent advice.
- `source_setid` is kept per row for provenance. The set ids in the v4 file do
  not resolve on DailyMed (39 of 40 sampled redirect to the homepage), so the
  screen links to a DailyMed search for the ingredient, labelled as a search
  link, not as the label itself.
- `low_evidence` is a nullable column. The v4 QA file that carries the flag was
  not part of the delivered set, so it is NULL until that file is loaded.
- The 77 class-level rows (`ypharma_interactions_class_level_zenodo_v4.csv`) are
  derived from ATC grouping, not from a source, and are NOT loaded or exposed.

## Dormant source: DDInter 2.0 in schema `ddi_eval` (CC BY-NC-SA 4.0)

- Loaded for evaluation only: `interaction_pairs` (35,265), `interaction_drugs`
  (1,939), `interaction_aliases` (2,369), `product_interaction_map` (18,241
  products). About 7.25 MB.
- Licence is CC BY-NC-SA 4.0: non-commercial only, share-alike. The app is
  non-commercial, but this data must not be shipped or wired without a decision
  recorded here first.
- State: **dormant and unwired.** Nothing in the app calls it. The read-only
  wrapper `public.product_interactions(bigint)` exists in the database and reads
  `ddi_eval`; it is not called by any screen. `anon` has no usage on the
  `ddi_eval` schema, so the raw tables are unreachable with the app key.
- Why it is kept: it covers 1,939 drugs against Zenodo's 639, so it may become a
  secondary source for the coverage gap, with its own attribution and its own
  three-state rendering. If that day comes, the share-alike obligation attaches
  to the derived data and has to be recorded before shipping.
- Do not ship it by accident: no screen, no bundle, no export may reference
  `ddi_eval` or `product_interactions` without updating this file first.
