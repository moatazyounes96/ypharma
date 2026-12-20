---
id: review-queue
type: workqueue
---
# The review, as a queue

One row per finding from the independent review (45). A finding is closed only when a frame or a
log line shows it, not when the code changed. `proof` names what shows it: a run id and frame, a
log line, or a query result.

Order is by what a user meets first: crashes and wrong data before cosmetic, and the dose,
interaction and leaflet paths before settings and account screens. Main set that order at 20:14.

| id | severity | finding | state | commit | proof |
|---|---|---|---|---|---|
| B-01 | Blocker | Root `MaterialTheme` omits `colorScheme`, breaking dark mode across all Material3 widgets | fixed, proof owed | ef890c0-ish |  |
| B-02 | Blocker | `DoseScreen` accepts Arabic-Indic digits from Android keyboards and fails numeric parsing | fixed, proof owed | 8b7a6d3 |  |
| B-03 | Blocker | `SearchIdxRow.id` collides at `rowNo == 0L` for v3 catalog products, crashing `LazyColumn` | fixed, proof owed | 8b7a6d3 |  |
| B-04 | Blocker | `DetailScreen` keys state on `rowNo` instead of `productId ?: rowNo`, mixing products and hitting `rowNo = 0` endpoints | fixed, proof owed | 8b7a6d3 |  |
| B-05 | Blocker | `RemindersRepository.generateWindowForPlan` enters an infinite loop / OOM on `intervalHours <= 0` | fixed, proof owed | 8b7a6d3 |  |
| B-06 | Blocker | `CloudCatalogRepository` and `NameIndex` reject/mismatch 3 of the 7 departments (`supplements`, `herbal`, `devices`) | fixed, proof owed | 8b7a6d3 |  |
| B-07 | Blocker | `MainActivity.handlePushIntent` ignores `"route" == "reminders"` from notifications and widget | fixed, proof owed | 5d8b4d7 |  |
| B-08 | Blocker | `AddEditPlanScreen` dose times (`FIXED_TIMES`) and weekday selection (`SPECIFIC_WEEKDAYS`) are non-editable static UI | open |  |  |
| H-01 | High | Alternatives sheet navigation hardcodes `"detail/drugs/$rn"`, breaking cosmetic and other-department items | open |  |  |
| H-02 | High | Unencoded route parameters in `MainActivity.kt` and broken `DR<code>` navigation from Community/Profile | open |  |  |
| H-03 | High | `AuthStore.refreshSession()` races on rotating refresh tokens, and `verifyOtp`/`loginWithRefresh` drop `phone` | open |  |  |
| H-04 | High | `LoginScreen` cancels signup avatar upload on navigation and skips avatar upload after OTP verification | open |  |  |
| H-05 | High | `DoseScreen` retains `liverRisk` across medicine switches and hardcodes `"drugs"` for leaflet lookup | open |  |  |
| H-06 | High | `SearchScreen` keeps stale results when query is cleared and puts trade name inside active-ingredient pill | open |  |  |
| H-07 | High | `CommunityScreen` / `ProfileScreen` cache ignores language & user, `editPost` leaves `version` stale, and delete error dialogs self-dismiss | open |  |  |
| H-08 | High | `PlansListScreen` deletes/pauses active plans without cancelling `AlarmManager` alarms or confirming deletion | open |  |  |
| H-09 | High | `EncryptedBackupManager` copies/overwrites a live Room WAL database on the main thread | open |  |  |
| H-10 | High | `ReminderSettingsScreen` snooze/meal settings are ephemeral state, and `BatteryOptimizationGuideScreen` never refreshes on resume | open |  |  |
| H-11 | High | `AlarmScheduler.scheduleSnoozeAlarm` lacks `SecurityException` catch on Android 12+ | open |  |  |
| H-12 | High | `DetailScreen` left-aligns Arabic titles (`TextAlign.End`), renders low-contrast header badges, and shows blank Arabic badge on unmapped categories | open |  |  |
| H-13 | High | Backend SQL schema/RLS defects: `new_catalog_views.sql`, `home-slides.sql`, and `anti_scraping_policies_v2.sql` | open |  |  |
| H-14 | High | `CommunityScreen` drug filter drops `drugId` by calling `feed2("drug")` instead of `feed("drug", drugId)` | open |  |  |
| M-01 | Medium | Home-screen widget hardcodes Arabic strings even when app/device is in English | open |  |  |
| M-02 | Medium | `RedesignedComponents` shows raw `category.uppercase()` in English and low-contrast dark-mode badges | open |  |  |
| M-03 | Medium | Arabic-Indic digits accepted then fail in `OtpCodeScreen`, `Countries`, `AddEditPlanScreen`; wrong RTL back arrow in OTP | open |  |  |
| M-04 | Medium | `SettingsScreen` dead `"Online status"` switch, unmirrored RTL `>` chevrons, 360dp BgStyle crowding, and Mint contrast | open |  |  |
| M-05 | Medium | `DmScreens` unimplemented `"groups"` filter & `+` button, silent send failure, hardcoded `"Today"`, and header truncation | open |  |  |
| M-06 | Medium | `LoginScreen` dead `"Remember me"` checkbox and 360dp avatar-grid horizontal clipping | open |  |  |
| M-07 | Medium | `DoseScreen` volume unit & range formatting and dangling ` · ` source separator; `InteractionsScreen` mixed RTL ingredient text | open |  |  |
| M-08 | Medium | `ClinicalReference` hardcodes English error strings surfaced directly in Arabic UI | open |  |  |
| M-09 | Medium | Sub-48dp touch targets and missing accessibility semantics across screens and components | open |  |  |
| M-10 | Medium | Screens and components using static light `PdColor.*` tokens instead of `LocalAppTheme.current` | open |  |  |
| M-11 | Medium | Schema/RPC drift between `db/talk/` SQL scripts and Android `CommunityApi` / `PostCreateScreen` | open |  |  |
| M-12 | Medium | Unmanaged `Thread` / `CoroutineScope` spawns and missing `goAsync()` in `NextDoseWidgetProvider` | open |  |  |
| M-13 | Medium | `UserIdentityRow` can push verified badge off-screen when names are long | open |  |  |
| M-14 | Medium | Clinical tools (`DoseScreen`, `InteractionsScreen`, `PostCreateScreen`, `AlternativesScreen`) query legacy shards only, missing v3-only / `biological` products | open |  |  |
| M-15 | Medium | PDF adherence report runs on main thread & hardcodes English; minor Arabic typo in `DetailScreen` | open |  |  |
| L-01 | Low | `HomeScreen` fetches category counts on every mount even though `categories` is unused | open |  |  |
| L-02 | Low | `AntiScrapingGuard` sends hardcoded stale version `"pharmadex-android-0.1.49"` | open |  |  |
| L-03 | Low | Unencoded query parameters in `ClinicalReference` and `PdCatalog` | open |  |  |
| L-04 | Low | Cloudflare `prices.js` runs live 5-shop fetches even on fresh cache hits; `cookieOf` misses valueless cookies | open |  |  |
| L-05 | Low | Silent exception swallowing in `DeviceCache`, `NextDoseWidgetProvider`, and `HomeScreen` | open |  |  |
| L-06 | Low | `MainActivity` `Scaffold` uses light `PdColor.Bg` and fires an unmanaged FCM token coroutine | open |  |  |
| L-07 | Low | `db/interaction/` & `db/` lack base DDL matching current `product_interactions_for` and clinical `dose_*_public` views | open |  |  |
| L-08 | Low | Duplicate legacy color definitions (`Ui.kt` `PdColors` alongside `Tokens.kt` `PdColor` and `AppThemeEngine`) | open |  |  |

## From the user's own report (frames only, no review id)

The style and the background styles. Proof is a run id plus the frames, and a pixel count from
`renders/frame_diff.py`. A row here closes on the frame that shows the pattern, not on the commit.

| id | finding | state | commit | proof |
|---|---|---|---|---|
| S-01 | The four background styles draw nothing. On Home in glass light, `plain` and `dots` were byte-identical (md5 5babdf3c) and `mesh` to `silk` to `plain` moved a mean of 0.02/255. | fixed, proof in | a0c6eb2, 233fa08, 9f45187, 9b7ed93 | run 48388481895 on 971c3dc: mesh vs silk on Home is 41.97% of pixels differ>8 at mean 8.01 in glass and 20.09%/3.79 in standard (was 0.01%/0.02), and the four frames show a blob mesh, contour lines, a dot grid and a flat sheet. `v3glass-after-971c3dc.png`. Before: run 48382328731 frames 07-10 and `v3glass-home-diff-x8.png`. |
| S-02 | The glass style is not applied to Home, and on Settings it lands as a flat grey-green sheet with washed card text rather than a glass surface. | Home fixed, Settings open | 9b7ed93 for Home | Home: run 48388481895 on 971c3dc, standard vs glass light 43.58% differ>8 at mean 7.81 (was 35.54%/3.61) and the frames differ visibly. Settings still open: run 48388481895, standard vs glass light 71.92% at mean 18.04, the same flat sheet as at 9f45187, no pattern behind it (`v3glass-settings-after-971c3dc.png`). |
| S-03 | A department chip tap must drop the keyboard itself and leave the list on screen. Two new assertions read straight after the tap, before the harness dismisses anything: `v3d_chip_kb_closed` and `v3d_chip_list_visible`. | proof owed | 2c0f6fa, harness 36947ea | needs a v3dept run on 36947ea |
| S-04 | The search suggestion panel stays open after a department chip is tapped, so a filtered result list and an unfiltered suggestion list are on screen at once. Frame 18 is the clearest: Biologicals selected, results correctly Biologicals (Abasaglar 3.64 mg first), and the panel still offering Augmentin 625 (Human Medicines), Avon, Alejon, Alfamed, Astra (Cosmetics) on top of it. Frame 13 is the same state with Herbal selected. Not the same finding as "suggestions ignore the chip": a global suggestion list is a defensible design, a panel that stays over the filtered list is not, because the screen answers the same question two ways and the louder answer is the wrong one. The app-side fix is to close the panel when a chip is taken; the harness-side fix is to refuse a tap outside its expected container, which removes the same trap from the other side. | fixed, proof owed | 780d4ce | The rule the user decided (main, 2026-12-10 14:30): the panel follows the query input, not the chip. A chip tap ends editing without touching the query, and the next keystroke brings the panel back. Unit proof: `SearchPanelDismissTest.chipTapClosesThePanelAndKeepsTheQueryAndTheResults` and `.theNextKeystrokeBringsThePanelBackOnTheSameText`. Frame proof owed: suite `v3s04` photographs the same screen before the chip tap, after it, and after one more keystroke. Original evidence: run 48406516663 (suite v3badges on d2d8af8): `full-sweep-out/13_v3g_herbal_suggest.png` and `18_v3g_biologicals_cards.png` |
| S-05 | Arabic name search returns nothing, on the web page and in the app alike. `search_idx` on `xxqtzwfiegbyzxysgnna` has no Arabic trade-name column at all: asking for it answers PostgREST `42703 column search_idx.trade_name_ar does not exist`. A query for `وارفارين` returns 0 rows (HTTP 200, `content-range */0`), while the English `warfarin` returns 2. The app's own filter covers only `trade_name_en`, `s_en` and `s_ar` (`CloudCatalogRepository.kt:244-246`), so it cannot match an Arabic name either. | open, data decision for the user | none | tested 2026-12-10 against the live project with the app's own publishable key: `search_idx?select=trade_name_ar` -> 42703; `or=(trade_name_en.ilike.*وارفارين*,s_en.ilike...,s_ar.ilike...)` -> 0 rows; same request for `warfarin` -> 2 rows (`row_no` 120 and 80308). Adding the column changes the app as much as the page. |
| S-06 | The `/drugs/` page cannot open a result: clicking a row answers "Could not open the item: database C answered 404", because the detail RPC the page calls (`rpc/demo_item`) does not exist on the live project (`PGRST202`, no function `public.demo_item`). The detail data itself is reachable: `packages?category=eq.<cat>&row_no=eq.<rn>` answers 200 on the same project and key, and `package_details` is 404. Search works again since 2026-12-10; the click-through does not. | open, not mine to fix without the word | none | measured 2026-12-10 on the live page: search `warfarin` returns 2 rows, clicking the first gives the 404 callout. `packages?select=*&limit=1` -> 200, `package_details?select=*&limit=1` -> 404, `rpc/demo_item` -> 404 `PGRST202`. |

## Ordered work queue

1. The frames from the runs in the emulator (chip row, badges, titles, leaflet sentence).
2. Dose, interaction and leaflet findings.
3. Crashes and wrong data.
4. Cosmetic, then settings and account screens.

## Ordered outside the review

- ingredient_ids: fix the whole chain and prove a reminder check answers instead of Unavailable.
- AppSettings.arabicIndicNumerals must actually apply in DoseScreen and Reminders.
- Delete the [SAMPLE] block in docs/home-slides/home-slides.sql.
- Restore must close and reset Room before writing over reminders.db (H-09).

## Not ours to change

- Arabic register (colloquial versus MSA): main is putting it to the user. Screens named: SettingsScreen, DoseScreen, I18n.kt, values-ar/strings.xml, the quota message in DetailScreen, DetailScreen.kt:1328.
- ENFORCE_DAILY_LIMIT stays false with its server override.
- The slider variant stays as shipped until the user picks.

## Verification ledger corrections (main, 20:15, from /downloads/antigravity-verification-6d072e96.md)

- **B-08 confirmed and worse than reported**: AddEditPlanScreen.kt:618-632 draws FIXED_TIMES dose times
  as plain Text chips with no click handler and no field, while EVERY_N_HOURS below has a text field.
  A daily plan's times cannot be edited after creation. Open, and it is the feature not working.
- **H-01 confirmed and fixed** (61dc293): MainActivity navigated every alternative to
  detail/drugs/$rn with the category hardcoded. Proof owed: a frame of an item opened from a
  non-drug department.
- **H-06 dropped, do not carry it**: SearchScreen.kt:85-95 clearing to an empty list under two
  characters with no category and no filter is the shipped behaviour, not a defect.
- **Crash claims from unsafe assertions dropped**: HomeScreen.kt:206, SearchScreen.kt:496,
  StorageScreen.kt:96 and the DetailScreen.kt:230 division are all guarded.
- **H-14 stays probable, not confirmed**: read the drug-filter call site before fixing; do not fix blind.
- **StorageScreen Arabic filter**: already fixed, and the pattern is the "English, labelled as English"
  tag from the detail page (ui/components/LanguageTag.kt), never a raw English fallback. Check for
  regression when touching that screen.

## Recorded as by design - do not reopen as defects

- **An empty query does not call `api.search`.** A chip tap with nothing typed is a browse of that
  department's recents, not a search: `api.search` with no text scans the whole department, cosmetics
  alone is 53,857 rows, and that call dies on a 57014 statement timeout after about forty seconds and
  comes back as a 500 the user would read as "the catalogue is down" (measured 2026-12-09).
  `PdCatalog.search` returns an empty list for a blank query on purpose.
- **A search with no chip selected fans out across all seven departments**, in parallel, then dedupes
  by `product_id` and keeps the best `rank_tier`. Verified 2026-12-10 against the live api with the
  app's own key: all seven department codes return rows (`drugs`, `cosmetics`, `supplements`, `herbal`,
  `biological`, `biocides`, `devices`), and every returned row carried the department that was asked
  for. No starvation and no leak, so this is coverage working, not a defect.
