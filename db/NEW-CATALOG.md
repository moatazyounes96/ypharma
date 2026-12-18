# New catalog database (Supabase project `pharmadex-drugs`)

The two old shard projects (eda-drugs-a, eda-drugs-b) were replaced by one project holding the new lean catalog.

- Tables: `products` (84,684 rows), `product_ingredients`, `product_packs`, `meta`. No direct anon access.
- `db/new_catalog_schema.sql` creates the tables. `db/new_catalog_views.sql` adds the search indexes and two compatibility views, `search_idx` and `packages`, with the column names the app already reads (`row_no` = `products.seq`). The anon key can only read those two views.
- The views map the singular categories `drug`, `cosmetic`, `biocide` to `drugs`, `cosmetics`, `biocides`. `supplement`, `herbal` and `device` are searchable without a category filter but have no home-screen tile yet.
- Long leaflet sections (dosage, warnings, adverse effects, pharmacology, pregnancy, overdose) were dropped on purpose to fit the free 500 MB limit. They show as empty in the app.
- Drug interactions are not loaded yet, so `rpc/check_interactions` does not exist and the app reports "check failed" for interactions.

## App config

Point both `SUPABASE_PRIMARY_URL` and `SUPABASE_SECONDARY_URL` at the new project, and both anon key secrets at its publishable key. The app detects the same URL and queries it once.

## Full leaflet sections (project `pharmadex-drugs-details`)

The long sections (dosage, warnings, adverse effects, interactions, pregnancy and lactation, overdose, pharmacology, EN and AR) live in a second project to stay under the free 500 MB limit. Texts are deduplicated into `leaflet_text` and referenced from `product_sections`; the anon-readable view `package_details` returns them per `row_no` (= `products.seq`). The app reads it when `DETAILS_URL` and `DETAILS_ANON_KEY` are set (optional repo secrets). See `db/details_schema.sql` and `db/details_views.sql`.
