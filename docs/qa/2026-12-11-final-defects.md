# 1.0.254 QA, final defect list (2026-12-11)

APK under test: https://ypharma.kineticegypt.com/releases/ypharma-1254.apk
sha256 7636a595cfa61063abe18cbb45de7a1c66a1e2e78e201a90536ccc5f92fad5bf, versionCode 1254 read
from `out/install.txt`. Every line below says where the defect lives, what proved it, and whether it
is still open.

## App

| # | defect | location | evidence | status |
|---|---|---|---|---|
| A1 | Single-medicine card wording: with one medicine selected the card reads "The dataset covers 1 of this product's 1 active ingredient and records no interaction between them", where "between them" refers to one ingredient. | `InteractionsScreen` per-product card (`api.product_interactions_for`) | frame `out/02_f_int_two_after_1_imigran.png` (run 48719767253) | small copy defect, open; the build lane already has a change for this card |
| A1b | **The two-medicine interaction path works.** Closed with evidence, not an assumption: Coumadin + Ronecard renders `Warfarin + Amiodarone | Major`; Ketolac + Coumadin renders `Ketorolac Tromethamine + Warfarin | Major`; Metronidazole - DGP + Mebendazole renders `Metronidazol + Mebendazole | Moderate`; each with both chips, `Selected medicines (2)`, and the DDInter 2.0 attribution. No pair line was missing for any of them. | `api.interactions_for_products` via `InteractionsScreen` | run 48722688201 on the published 1.0.254, frames `out/02_f_int_pair_coumadin_ronecard_after_ronecard.png`, `out/05_f_int_pair_ketolac_coumadin_after_coumadin.png`, `out/08_f_int_pair_metronidazole_mebendazole_after_mebendazole.png` | closed, no action |
| A2 | An Arabic leaflet section that falls back to English carried no marker | `DetailScreen.LeafletAccordion` | the fallback rendered English text under an Arabic heading with nothing saying so | fixed on `qa/ingredient-key-fix` (`e8eb92a`): the section now carries an EN chip |
| A3 | "Similar medicines" was matched on the exact salt string, so a product lost every peer written with another salt spelling | `IngredientKey`, `CloudCatalogRepository.fetchSameIngredient`, `lookupTerm` | 1,489 rows in 208 spelling groups saw fewer peers than their substance has (ciprofloxacin 50 peers vs 33, quetiapine 36 vs 16, azithromycin 47 vs 11) | fixed on `qa/ingredient-key-fix` (`4430b23`), unit test `IngredientKeyTest` |

## Catalogue (data, not code)

| # | defect | size | evidence | status |
|---|---|---|---|---|
| C1 | Drug rows with no active ingredient at all | 757 | live `packages` view, 2026-12-11 06:44, all 23,755 drug rows read | open, handed to the build agent |
| C2 | Ingredient text carrying a leaked sentence fragment ("About", "Bottle", "Gram", "Pack units count", "AR text reads", "Likely dropped-decimal duplicate"…) | 75 rows where the fragment can be dropped safely, 38 rows where the whole field is a fragment and the leaflet is needed, 4 rows whose entire name is a comment, 2 rows needing review | `/downloads/junk-ingredient-candidates-20261211.csv`, from the same full read | open, handed to the build agent |
| C3 | Ingredient spellings split across salts, so peers are lost | 1,489 rows in 208 groups before the build agent's 302-row pass | measured over the full catalogue | the build agent's 302-row pass brought it to 0 rows losing a peer on the exact-string rule and 1 on the IngredientKey rule; 5 rows held (C4) |
| C4 | Five rows whose only change is word order (valproate sodium, benzoate sodium) | 5 | `ci/interaction_spelling.py` asked the live function the same question the app asks: row 181 "valproate Sodium" resolves to `['valproate']`, row 3223 "Sodium valproate" to `['sustained-release','valproate','valproic acid']`; 182 gives `['gastro-resistant']`, 54626 gives `['controlled-release','valproate']`. The resolver reads the whole row text, so the rename is not proven safe | held out of 1.0.255 by decision (main, 07:18) |
| C5 | Leaflet detail missing in Arabic | pharmacology, pregnancy/lactation and overdose are 0/105 in Arabic while dosage/warnings/adverse/interactions are 97-105/105 | details project `yslcjecgtq srbyvxklie`, view `package_details` | open, data work |

## Harness (mine; these are not app defects)

| # | what it was | how it was settled |
|---|---|---|
| H1 | 7 FAILs measured the Android launcher | the app had been left in the background; `dump()` now reads the foreground package and brings the app back (`f2e0913`) |
| H2 | 6 FAILs expected text the app does not contain | expectations rewritten from the shipped code (`5a95f32`) |
| H3 | 6 FAILs "could not open the drug page" | `ci/qa_diag_rowtap.py` on run 48714960095: the clickable ancestor View `[61,838,1019,1093]`, centre (540,965), opens the page ("Back / Human Medicines / Save product"). The earlier taps landed in the search EditText. Harness |
| H4 | 2 FAILs from a failed language switch | `lang_switch` writes the pref and reports FAILED; the Arabic legs after it ran against the English UI |
| H5 | 1 FAIL unverified (`interactions_notcovered`) | its frame does not show the pair it asserts |
| H6 | The 105-drug leg never ran | `qa.py` ran its own suite on import because SUITE was set; legs now clear SUITE (`67db1d9`) |
| H7 | The 105-drug leg then lost every drug before typing a search | `back_to_search()` pressed the BACK key from the home screen, which exits the app; it now taps the app's own Back control (`qa/bulk-fix`) |
