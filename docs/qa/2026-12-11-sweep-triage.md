# Sweep 48673829201 on the published 1.0.254 — triage of the 27 FAILs

Run 48673829201, branch `qa/sweep-254`, commit `c5621dc`, APK `ypharma-1254.apk`
(sha256 7636a595…f5bf, versionCode 1254 confirmed from `out/install.txt`).
48 PASS, 27 FAIL, 21 SKIP. The 105-drug leg never started (harness bug, fixed in `a866841`).

Every FAIL below is classified as **app**, **harness** or **unverified**, with the evidence that
decided it. Nothing is left as a bare FAIL.

## 1. The app left the foreground (7 FAILs, harness)

`out/16_f13_ar_search_results.png`, `out/24..26_f18_home_before_cat.png`,
`out/99_f32_offline_results.png`, `out/100_f33_back_online.png` all show the Android launcher
("Apps list", "Go to Discover / Search apps, web, and more", "Voice Search"), not the app.

A back press on the app's home screen exits the app, and every dump after that read the launcher.
The legs then failed on screens they never saw.

| verdict | what it measured |
|---|---|
| cat_human | "tap did not leave home" while the window in front was the launcher |
| cat_cosmetics | "category chip not found at the top of the home" — on the app drawer |
| cat_biocides | same |
| cat_biological | same |
| offline_suggestions | searched for Panadol on the app drawer |
| offline_index_answers | "0 offline rows" — no screen to read |
| online_recovery | same |

Fixed in `f2e0913`: `dump()` reads the package name off the dump it already took and, when the app is
not the window in front, brings the app back and reads again instead of returning another app's nodes.

## 2. The harness expected text the app does not have (6 FAILs, harness)

| verdict | expected | app |
|---|---|---|
| home_categories | `OFFICIAL EDA CATEGORIES` / `الأقسام المعتمدة` | the string does not exist in the app; the home shows the department rail without that heading |
| home_category_grid | chips `cat_biocides`, `cat_biological` visible | `homeDepartments()` builds seven departments (drugs, cosmetics, supplements, herbal, biological, biocides, devices) in a rail that scrolls; only four fit on screen, so the harness must scroll the rail |
| int_pairs, int_cross_pair, int_cross_dedupe, int_cross_arabic | heading `Interactions between the medicines in your list` | that sentence is not in the app; the only similar string is "No interaction is recorded between the medicines in your list". The screens themselves work: they show "Selected medicines (2) … Amoxicillin + Warfarin | Moderate" |

## 3. Waiting on the row-tap diagnosis (6 FAILs)

`detail_en` ("row did not open"), `company_lamidine`, `company_label_control` ("could not open
Yasmin"), `tile_abbott_dark`, `tile_abbott_light`, `tile_light_dark` ("could not open Duphastone /
Oplex") all depend on opening a product page from a search result. The evidence so far is six tap
misses at two coordinates, one of which landed on a "Similar medicines" sheet instead of the page.

`ci/qa_diag_rowtap.py` answers this from the dump: it finds the node that is actually clickable, taps
its centre, re-reads the dump, keeps the raw dumps and frames in `out/rowtap*`, and then tries a
second route to a drug page. Classify these six when that run lands.

## 4. Language switch, and the Arabic search that depends on it (2 FAILs)

`lang_switch`: "no language control at the top of the drug page" — the drug page never opened in this
run, and `out/101_f_set_lang_ar.png` logs `language pref written: arabic FAILED`. So the Arabic legs
that followed ran against an English app.

`search_ar_names_arabic`: the frame it failed on (`out/15_f12_ar_search_suggest.png`) is the English
UI ("What are you looking for?"), so this is a consequence of the failed switch, not a separate
finding. Re-check both once the switch works.

## 5. Unverified (1 FAIL)

`interactions_notcovered` has no note in the report and its frame does not show the Polvomidine pair
it asserts. Needs a re-read from a run where the interactions screen is reached deliberately.
