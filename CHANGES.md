# pharmadex 0.1.46 — fixes applied after the deep source analysis (19 findings)

This pack is a **delta on top of `pharmadex-0.1.45-fixes`**. Every file here replaces the same path in
the repo, and for the files that also exist in the 0.1.45 pack this version already contains the
0.1.45 changes plus the 0.1.46 ones. Apply 0.1.45 first (or just use these files, which supersede
it), then this pack.

Nothing here has been compiled, run or tested: there is no Android SDK, no Gradle and no device on
the machine that produced it. See `BUILD-NOTES.md` for the verification the operator must run.

> **0.1.47 — offline catalog removed.** The bundled offline catalog and every symbol that loaded,
> imported or queried it are gone. The app is online-only: the cloud serves the catalog, and the
> only data kept on the device is the weekly names catalog (`data/NameIndex.kt`), which backs name
> search and product picking in reminders and on the Talk platform. F2 and F3 below are therefore
> **withdrawn**, not fixed. The file-by-file list is in `CHANGES-v19-removal.md`.

| uploaded file | goes to |
|---|---|
| app__build.gradle.kts | app/build.gradle.kts |
| app__src__main__java__com__younes__pharmadex__MainActivity.kt | app/src/main/java/com/younes/pharmadex/MainActivity.kt |
| app__src__main__java__com__younes__pharmadex__data__AuthStore.kt | app/src/main/java/com/younes/pharmadex/data/AuthStore.kt |
| app__src__main__java__com__younes__pharmadex__data__CloudCatalogRepository.kt | app/src/main/java/com/younes/pharmadex/data/CloudCatalogRepository.kt |
| app__src__main__java__com__younes__pharmadex__data__SupabaseModels.kt | app/src/main/java/com/younes/pharmadex/data/SupabaseModels.kt |
| app__src__main__java__com__younes__pharmadex__data__UserTierManager.kt | app/src/main/java/com/younes/pharmadex/data/UserTierManager.kt |
| app__src__main__java__com__younes__pharmadex__security__AntiScrapingGuard.kt | app/src/main/java/com/younes/pharmadex/security/AntiScrapingGuard.kt |
| app__src__main__java__com__younes__pharmadex__ui__screens2__DetailScreen.kt | app/src/main/java/com/younes/pharmadex/ui/screens2/DetailScreen.kt |
| app__src__main__java__com__younes__pharmadex__ui__screens2__LoginScreen.kt | app/src/main/java/com/younes/pharmadex/ui/screens2/LoginScreen.kt |
| app__src__main__java__com__younes__pharmadex__ui__screens2__SearchScreen.kt | app/src/main/java/com/younes/pharmadex/ui/screens2/SearchScreen.kt |
| app__src__main__java__com__younes__pharmadex__ui__theme__AppThemeEngine.kt | app/src/main/java/com/younes/pharmadex/ui/theme/AppThemeEngine.kt |
| app__src__main__java__com__younes__pharmadex__reminders__alarm__AlarmScheduler.kt | app/src/main/java/com/younes/pharmadex/reminders/alarm/AlarmScheduler.kt |
| app__src__main__java__com__younes__pharmadex__reminders__alarm__BootAndRebootReceiver.kt | app/src/main/java/com/younes/pharmadex/reminders/alarm/BootAndRebootReceiver.kt |
| app__src__main__java__com__younes__pharmadex__reminders__alarm__DoseActionReceiver.kt | app/src/main/java/com/younes/pharmadex/reminders/alarm/DoseActionReceiver.kt |
| app__src__main__java__com__younes__pharmadex__reminders__data__Entities.kt | app/src/main/java/com/younes/pharmadex/reminders/data/Entities.kt |
| app__src__main__java__com__younes__pharmadex__reminders__data__RemindersDatabase.kt | app/src/main/java/com/younes/pharmadex/reminders/data/RemindersDatabase.kt |
| app__src__main__java__com__younes__pharmadex__reminders__data__RemindersRepository.kt | app/src/main/java/com/younes/pharmadex/reminders/data/RemindersRepository.kt |
| app__src__main__java__com__younes__pharmadex__reminders__data__TypeConverters.kt | app/src/main/java/com/younes/pharmadex/reminders/data/TypeConverters.kt |
| app__src__main__java__com__younes__pharmadex__reminders__notification__NotificationHelper.kt | app/src/main/java/com/younes/pharmadex/reminders/notification/NotificationHelper.kt |
| app__src__main__java__com__younes__pharmadex__reminders__ui__AddEditPlanScreen.kt | app/src/main/java/com/younes/pharmadex/reminders/ui/AddEditPlanScreen.kt |
| app__src__main__java__com__younes__pharmadex__reminders__widget__NextDoseWidgetProvider.kt | app/src/main/java/com/younes/pharmadex/reminders/widget/NextDoseWidgetProvider.kt |
| app__src__test__java__com__younes__pharmadex__AuthFlowTest.kt | app/src/test/java/com/younes/pharmadex/AuthFlowTest.kt |
| app__src__test__java__com__younes__pharmadex__reminders__RemindersRepositoryTest.kt | app/src/test/java/com/younes/pharmadex/reminders/RemindersRepositoryTest.kt (NEW) |
| app__src__test__java__com__younes__pharmadex__reminders__ScheduleGenerationTest.kt | app/src/test/java/com/younes/pharmadex/reminders/ScheduleGenerationTest.kt |
| db__anti_scraping_policies_v2.sql | db/anti_scraping_policies_v2.sql |

`app/src/main/AndroidManifest.xml` is **not** in this pack: the manifest half of F4
(`android:exported="false"`, `LOCKED_BOOT_COMPLETED` removed) was already delivered in the 0.1.45
pack and is unchanged here. The receiver code half is in this pack.

Version: `versionCode = 47`, `versionName = "0.1.46"` (`app/build.gradle.kts:56-57`).

---

## Per-finding status

### F1 — interaction check compared three unrelated id spaces — **FIXED**

The cloud `packages.row_no` is no longer passed anywhere near the DDInter query. The id list is
resolved at the boundary and carried as a list of real ingredient ids.

- `data/SupabaseModels.kt:122-126` — `PackageDetail` gained
  `@SerialName("ingredient_ids") val ingredientIds: List<Long>? = null`. The detail request has no
  `select` list, so the column arrives with the row; `null` means "not mapped", never a row_no
  fallback.
- `ui/screens2/DetailScreen.kt:317` — the remind-me button now calls
  `onRemindMe(p.ingredientIds, p.tradeNameEn)` (was `p.rowNo`).
- `MainActivity.kt:208-221, 432-434` — the nav route is
  `add_reminder?ingredientIds={ingredientIds}&drugName={drugName}`; the list is comma-joined on the
  way out and parsed with `mapNotNull { it.toLongOrNull() }` on the way in, and passed to
  `AddEditPlanScreen(initialIngredientIds = …)`.
- `reminders/data/Entities.kt:69` — `MedicationPlan.drugId: Long?` → `ingredientIds: List<Long>?`
  (doc comment explains the old bug).
- `reminders/data/TypeConverters.kt:33-37` — `fromIngredientIds` / `toIngredientIds`, comma
  separated TEXT, null-safe.
- `reminders/data/RemindersDatabase.kt:52-107, 109` — Room `version = 3` with a registered
  `MIGRATION_2_3` (table rebuild of `medication_plan`: `drugId` dropped, nullable `ingredientIds
  TEXT` added, indices recreated). The old `drugId` values are deliberately **not** copied: a
  row_no is not an ingredient id, and carrying it over would keep the bug alive. Existing plans
  therefore come back with `ingredientIds = null` and the check reports "unavailable" until the
  plan is re-saved from a drug page.
- `reminders/data/RemindersRepository.kt:12-25, 264-283` — new `sealed class InteractionCheck`
  (`Ok(rows)` / `Failed(reason)` / `Unavailable`); `checkPotentialInteractions(newIngredientIds:
  List<Long>?)` reads `plan.ingredientIds`, returns `Unavailable` when the candidate has no ids,
  `Ok(emptyList())` when no other active plan carries ids, and `Failed(...)` when the lookup throws
  — the silent `catch { emptyList() }` is gone.
- `reminders/ui/AddEditPlanScreen.kt:72-80, 260, 331-345, 617` — the screen holds an
  `InteractionCheck`, renders the interaction card from `Ok.rows`, and renders a visible
  "interaction check could not run" card for `Failed`; the plan is saved with
  `ingredientIds = selectedIngredientIds`.

**Open dependency (server side, not code):** this relies on the cloud `packages` table actually
exposing an `ingredient_ids` column (bigint[]). If it does not exist yet, the field stays `null`,
the UI shows "unavailable" instead of a wrong warning, and the mapping has to be added to the
database. That is the honest state: no wrong warning, but no warning either until the column
exists. The alternative in the report (resolve the ids by name through a local ingredient search)
was not taken: it needed the bundled offline catalog, which has since been removed entirely, so the
ids must come from the cloud row.

### F2 — offline catalog could never open — **WITHDRAWN in 0.1.47 (the offline catalog is gone)**

The finding was that the bundled on-device catalog never opened because nothing called its
initialiser. The owner has since retired that catalog: the app is online-only, so there is no
bundled database to open, no state machine to report on, and no asset to ship.

- The loader, its state machine and its local search were removed.
- The `Db.init(applicationContext)` call and the comment that explained it were removed from
  `MainActivity.onCreate`.
- The `noCompress` rule for the compressed asset extension was removed from `app/build.gradle.kts`.
- The search empty state no longer reads a database state; it is a plain online-only empty state.

See `CHANGES-v19-removal.md`.

### F3 — the manual importer could leave `busy` stuck — **WITHDRAWN in 0.1.47 (the importer is gone)**

The finding was that a throw inside the import thread could leave the import button disabled for the
rest of the process. The importer, its engine and its settings entry point were removed with the
offline catalog, so there is no import button left to get stuck. The `try/catch/finally` fix is
moot.

### F4 — boot receiver ran for any broadcast — **FIXED**

- Manifest half (already in 0.1.45, unchanged): `android:exported="false"`, `LOCKED_BOOT_COMPLETED`
  removed from the intent filter.
- `reminders/alarm/BootAndRebootReceiver.kt:17-32` — `onReceive` now branches on the action and
  returns immediately for anything that is not `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`,
  `TIME_CHANGED` or `TIMEZONE_CHANGED`. The receiver is not direct-boot aware, so
  `LOCKED_BOOT_COMPLETED` is deliberately not handled (comment at `:21-24`).

### F5 — dose action could crash or lose the dose — **FIXED**

`reminders/alarm/DoseActionReceiver.kt:22-84` — the coroutine body has `catch (e: Exception)` before
`finally`, so a throw is logged instead of escaping and skipping `pendingResult.finish()`. The
notification is cancelled **after** the state change is persisted: a `persisted` flag is set only
after `markDoseTaken` / `markDoseSnoozed` / `markDoseSkipped` returns, and the cancel plus the
widget refresh happen inside `finally` under `if (persisted)`.

### F6 — widget never refreshed after a dose action — **FIXED**

- `reminders/widget/NextDoseWidgetProvider.kt:39-60` — new `companion fun refresh(context)` that
  enumerates the widget ids and re-renders each one (the old `updateAppWidget` helper is reused).
- `reminders/alarm/DoseActionReceiver.kt:78` — `NextDoseWidgetProvider.refresh(context)` after every
  persisted dose state change.
- `reminders/alarm/BootAndRebootReceiver.kt:63-66` — refresh after the `markDoseMissed` loop, when
  at least one dose was actually marked missed.

### F7 — destructive migration / no schema export — **FIXED**

- `app/build.gradle.kts:88-91` — `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`.
- `reminders/data/RemindersDatabase.kt:20-21, 109-112` — `exportSchema = true`, no
  `fallbackToDestructiveMigration()`, and both migrations registered:
  `addMigrations(MIGRATION_1_2, MIGRATION_2_3)`. `MIGRATION_1_2` (the pre-existing 1→2
  `rescheduledAt` column) is now an explicit registered object rather than an implicit gap.

**Action for the operator:** the first build writes `app/schemas/…/3.json`; commit it (and the 1/2
schemas if they are not in the repo yet). See `BUILD-NOTES.md`.

### F8 — auth surface — **FIXED**

- Tokens: `data/AuthStore.kt` stores access/refresh through `SecureStore` (Keystore AES-256/GCM,
  delivered in 0.1.45) instead of plain preferences.
- Logout: `signOut()` posts `/auth/v1/logout` with the refresh token, best-effort, before clearing
  the device session (0.1.45).
- `data/AuthStore.kt:25, 118-131` — `mapError` is split: `422` → `VALIDATION`, `401` →
  `SESSION_EXPIRED`, `400` → `VALIDATION`, `user_not_found` → `NOT_FOUND` (now reachable), and only
  `invalid_credentials` / "invalid login credentials" → `WRONG_PASSWORD`. The `weak`/"should be"
  branch still runs first so `422 + weak_password` stays `SHORT_PASSWORD`.
- `data/AuthStore.kt:79, 106-107` — `isVerified()` is implemented instead of hardcoded: the server's
  `user.app_metadata` (`verified: true`, or `role: "verified"`) is stored on login/refresh and read
  back; it is `false` when signed out. The badge in `ProfileScreen`/`SettingsScreen` therefore now
  reflects the server, and the test that locked the stub in was replaced.
- `ui/screens2/LoginScreen.kt:76-77` — `errText` gained the two new branches (it is an exhaustive
  `when`, so this was required to compile).
- `app/src/test/java/com/younes/pharmadex/AuthFlowTest.kt` — `loginFlows` now asserts
  `isVerified()` is false when the response carries no `app_metadata`; new `errorMappingIsSplit`
  and `verifiedComesFromServerMetadata` tests cover the split mapping and the metadata-driven badge.

### F9 — `enabled()` tautology — **FIXED; daily cap left OFF on purpose**

- `data/UserTierManager.kt:74` — `fun enabled(id: String): Boolean = row(id)?.optBoolean("enabled",
  true) ?: true`. The `(id == "free" || true)` tautology is gone; a missing row now means "enabled",
  which is the documented default, and the expression no longer pretends to compare the id.
- **Daily cap decision (explicit):** `ENFORCE_DAILY_LIMIT = false` is an **owner request** and is
  **unchanged** (`data/UserTierManager.kt:148-152`, with the comment saying so). Searches are still
  counted; the remote `enforce` flag from the admin dashboard still wins when present, so the cap
  can be switched on server-side without a new build. Making the cap real (server-side counting,
  not a client counter) is a product decision for the owner and is **not** done here.

### F10 — dose and snooze alarms shared identity — **FIXED**

`reminders/alarm/AlarmScheduler.kt:14-45` — distinct intent actions
`ACTION_DOSE_ALARM = "com.younes.pharmadex.action.DOSE_ALARM"` and
`ACTION_SNOOZE_ALARM = "com.younes.pharmadex.action.SNOOZE_ALARM"` are set on every alarm intent,
and every schedule/cancel path builds its `PendingIntent` through the same `doseIntent` /
`snoozeIntent` helpers, so the cancel path cannot drift from the schedule path. The 0.1.45 request
codes (high/low halves mixed, snooze range disjoint) are kept as a second line of defence.

### F11 — permanent infinite transition — **FIXED**

`ui/theme/AppThemeEngine.kt:190-240` — the 14-second `rememberInfiniteTransition` is now created by
`rememberBackgroundPhase(animate = bgs != 0 && !reduceMotion)`, i.e. only when a background style
that actually draws the phase is selected (style 0/1; style 2 draws nothing) and only when the
system animator duration scale is not 0. Reduced motion is read from
`Settings.Global.ANIMATOR_DURATION_SCALE` through `LocalContext`, so no experimental Compose API is
needed. When it is not animated the phase is a constant `0f`, which is what the static background
draws anyway.

### F12 — `USING (true)` policies and unguarded query paths — **FIXED in the app and in the SQL script; the script still has to be run by the owner**

- `db/anti_scraping_policies_v2.sql:81-120` — Part B1 replaces the v1 `USING (true)` policies with
  real predicates: `search_idx_public_categories` and `packages_public_categories` allow `SELECT`
  to `anon, authenticated` only for the four published categories and only for rows that carry a
  trade name. No write policy is created, so RLS denies writes. Part B2 (deny-by-default, drop the
  policies and revoke anon `SELECT`) stays commented out until the app reads through the
  `search_catalog` RPC.
- `security/AntiScrapingGuard.kt:26-100` — new documented bulk entry point
  `validateBulkRequest(requestedLimit)` with its own ceiling (1000), its own minimum interval
  (100 ms) and its own budget (120 requests / 10 s), separate from the interactive
  `validateRequest` (30 rows, 300 ms, 8 / 10 s). `validateRequest` is untouched.
- `data/CloudCatalogRepository.kt` — `searchStorage` and `lasaCandidates` now call
  `validateBulkRequest(limit)` and return an empty list when throttled; the name-index pager
  (`fetchAllNames`) calls `validateBulkRequest(1000)` per page and throws `IOException` when
  throttled. Together with the two paths that were already guarded (`search`,
  `fetchPackageDetail`), all five query paths now go through the guard.

**Honest limits:** the client guard is a speed bump — a modified client can skip it. The real
bound is the server-side policy, which is a script the owner must run in the Supabase SQL editor;
whether it has been run is not knowable from the source. The predicates bound *which rows* are
addressable, not *how many* requests a client may make; the request-rate half is the RPC/edge
function's job and is not in this repo.

### F13 — unencoded `category` in PostgREST paths — **FIXED**

`data/CloudCatalogRepository.kt:78-90` — `isKnownCategory(category)` (against the existing
`knownCategories`) and `private fun encodeCategory(category) = URLEncoder.encode(category, "UTF-8")`.
Both call sites the report named are encoded — `search()` at `:151` and `withShortForms()` at
`:209` — and the two other paths that interpolate a category are encoded and validated too
(`fetchPackageDetail()` at `:316`, `fetchCategoryCount()` at `:261`). An unknown category is
rejected before a request is built (`Resource.Error("Unknown catalog category.")` / `0`).

### F14 — string interpolation in the offline catalog's LASA query — **MOOT in 0.1.47**

The report refuted it as exploitable: the type came from a closed `when` over `EntityType` and the
entity id was a `Long` read from the database, so neither could carry SQL. It was a style problem,
not a vulnerability. The file that held that query was removed with the offline catalog, so there is
no code left to restyle.

### F15 — `RemindersDatabase` prepopulate re-entrancy — **REFUTED, no code change**

`Room.databaseBuilder(...).build()` does not open the database, `INSTANCE` is assigned before
`getInstance` returns, and `INSTANCE ?: synchronized(this)` short-circuits on a non-null instance,
so the callback cannot deadlock or create a second instance. The 0.1.45 pack had already removed
the re-entrant `getInstance()` call from the callback (it now sets a flag and inserts after
`INSTANCE` is assigned), which also removes the fire-and-forget crash the report mentions as the
real, smaller issue.

### F16 — notification id collisions — **FIXED**

`reminders/notification/NotificationHelper.kt:28-46, 95, 171` — dose notifications use
`doseNotificationId(eventId)` and refill warnings use `refillNotificationId(drugName)` in a
disjoint namespace (a refill id can no longer equal an event id, and the negative `hashCode()` case
is masked), so a refill warning cannot replace a dose notification. The three action buttons keep
their distinct intent actions (`ACTION_TAKE` / `ACTION_SNOOZE` / `ACTION_SKIP`) and their request
codes are now `(doseNotificationId(eventId) and 0x0FFFFFFF) or (index shl 28)` instead of
`notificationId * 10 + n`, which used to collide with another event's content `PendingIntent`.

### F17 — `MealInstruction` → notification text mapping — **REFUTED, no code change**

The enum raws are uppercase (`BEFORE_MEAL`, `AFTER_MEAL`, `WITH_MEAL`, `IRRELEVANT`) and
`getInstructionText` compares against exactly those strings, so the mapping works.

### F18 — reminder subsystem had no real tests — **FIXED**

- `app/src/test/java/com/younes/pharmadex/reminders/RemindersRepositoryTest.kt` (NEW) — Robolectric
  + in-memory Room, driving the real `RemindersRepository`: `generateRollingDoses` for
  `FIXED_TIMES` (4 rows for 2 times × 2 days), `EVERY_N_HOURS` (5 rows for interval 8 over a
  two-day window), `SPECIFIC_WEEKDAYS` (Monday-only mask → 2 rows, and every row's
  `DAY_OF_WEEK` is Monday), `AS_NEEDED` (0 rows), plan end date (only day 0 → 2 rows), idempotency
  (a second run adds nothing), adherence from stored rows (1 of 2 taken → 50 %), and the
  `ingredientIds` round-trip through the new TypeConverter. Interaction tests prove
  `checkPotentialInteractions` is called with the **ingredient ids** (`[11, 12] + [13]` reaches the
  lookup as `[11, 12, 13]`), that rows are passed through, that a missing candidate id is
  `Unavailable`, that "nothing else is taken" is `Ok(empty)` without a lookup, and that a throwing
  lookup is `Failed` rather than an empty list.
- `reminders/data/RemindersRepository.kt:26-33` — the DDInter lookup is an injectable constructor
  parameter, which is what makes the id assertion possible. In 0.1.47 its production default no
  longer reads the retired offline table: it throws, and `checkPotentialInteractions` turns that
  into `InteractionCheck.Failed`, so the UI says "the check could not run" instead of "no
  interactions". The injectable seam and every test above are unchanged.
- `app/src/test/java/com/younes/pharmadex/reminders/ScheduleGenerationTest.kt` — rewritten. The six
  self-asserting arithmetic tests (`assertEquals(16, (7 + 1) * 2)`, `24 / 8 == 3`, …) now run the
  real generator against in-memory Room and count the rows it wrote, including the midnight-crossing
  case (23:30 + 2 h → a real 01:30 row) and adherence (1 of 2 taken → 50 %).
- `app/build.gradle.kts:130-132` — two test-only dependencies added:
  `androidx.room:room-testing:2.6.1` (same version as the runtime) and
  `kotlinx-coroutines-test:1.8.1`. No production dependency was added.

### F19 — duplicated subsystems — **DOCUMENTED, NOT FIXED in this pass**

No restructuring was done, as instructed. The confirmed parts and their concrete cost:

- **Two colour systems — CONFIRMED.** `ui/theme/Tokens.kt` `object PdColor` reads global mutable
  state through getters, while `ui/theme/AppThemeEngine.kt` provides `PharmadexPalette` through
  `LocalAppTheme`. Cost: any composable using `PdColor` bypasses the `CompositionLocal`, so a
  preview, a screenshot test or a `provideTheme` override has no effect on it, and a palette change
  must be made twice or the app renders inconsistently. Fixing it means migrating every `PdColor`
  call site to `LocalAppTheme` — a wide, mechanical, screenshot-verifiable change, not a surgical
  one.
- **Catalog implemented twice — RESOLVED by removal in 0.1.47.** There used to be an offline SQLite
  implementation and a PostgREST one, each with its own search, detail and alternatives. The
  offline one is gone, so `CloudCatalogRepository.kt` is now the single source of truth for the
  catalog. The names catalog (`data/NameIndex.kt`) is a separate, deliberately local index for
  suggestions and product picking, not a second catalog.
- **Four independently constructed OkHttp clients — CONFIRMED.** `AuthStore`, `UserTierManager`,
  `CloudCatalogRepository`, `CommunityApi`. Cost: four timeout policies, four connection pools, no
  shared interceptor, so retry/auth-refresh/logging must be added four times. Fixing it means a
  shared client object plus a review of each timeout — small, but it touches auth and networking in
  the same release as F8, so it was left out.
- **Four hardcoded backend hosts — CONFIRMED.** Three Supabase projects plus
  `pharmadex.kineticegypt.com`. Cost: three key sets, three RLS configurations, three places to rotate
  a credential, and identity living on a different host from the data. Fixing it is an
  infrastructure migration, not a code change.
- **Two i18n systems / three component libraries — UNVERIFIED** in the report; nothing was changed
  on the strength of an unverified count.

---

## Not fixed here, and why

- **F1's server-side dependency** — the `packages.ingredient_ids` column must exist and be exposed
  for the interaction check to produce a warning at all. Until then the UI honestly says the check
  is unavailable. This is a database change, not an app change.
- **Interaction data source** — with the offline table gone there is no interaction source at all.
  The plan editor reports "the check could not run" and the Interactions screen says so explicitly.
  Wiring a cloud interaction service is the next step; it is not hidden behind an empty result.
- **F9's daily cap** — `ENFORCE_DAILY_LIMIT = false` stays, by owner request. Making the cap real
  needs server-side counting; that is a product decision.
- **F12's server half** — the SQL script must be run by the owner; the client guard is bypassable.
- **F19** — see above; restructuring was explicitly out of scope for this pass.
- **Build signing** — still no `signingConfigs`/`buildTypes`, so `assembleRelease` produces an
  unsigned APK. Unchanged from 0.1.45; an owner decision.

---

## 2026-11-29 — safe source fixes from `REVIEW-FINDINGS.md` (A1, A2, A3, B1, B2, B4, B9)

Applied in place to this tree. Nothing was built (no Gradle run) and nothing was downloaded; every
item below is a static text change, verified by re-reading the edited region afterwards. Only the
seven items listed here were touched: no glyph path geometry was redrawn, no icon val was added or
removed, and the launcher/brand colours (C1, C4) and the notification icon (C3) are unchanged.

### A1 — adaptive icon pointed at a `mipmap` resource that does not exist — FIXED
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml:4`
  - before: `<foreground android:drawable="@mipmap/ic_launcher_foreground"/>`
  - after:  `<foreground android:drawable="@drawable/ic_launcher_foreground"/>`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml:4` — same before/after.
- Why: `res/` has no `mipmap/ic_launcher_foreground` in any density bucket; the drawable exists at
  `res/drawable/ic_launcher_foreground.xml`. AAPT2 link failed on the old reference.

### A2 — `PdLogo.kt` referenced a drawable that does not exist — FIXED
- `app/src/main/java/com/younes/pharmadex/ui/components/PdLogo.kt:59`
  - before: `        painter = painterResource(id = R.drawable.pharmadex_y_logo),`
  - after:  `        painter = painterResource(id = R.drawable.pharmadex_logo_brand),`
- Why: no `pharmadex_y_logo` exists in `res/drawable/`; `pharmadex_logo_brand.xml` does, and is already
  the mark used by `PdWordmark` and `PdOfficialLogoImage` in the same file.
- Side effect to be aware of: `PdLogoY` is documented as a "pure standalone letter y", but the only
  existing brand asset is the full wordmark, so this call site now renders the wordmark. Drawing a
  dedicated "y" asset is a design decision and is deferred (see below).

### A3 — widget text was white on white — FIXED
- NEW `app/src/main/res/drawable/widget_background.xml`:
  ```xml
  <?xml version="1.0" encoding="utf-8"?>
  <shape xmlns:android="http://schemas.android.com/apk/res/android"
      android:shape="rectangle">
      <solid android:color="#FF1E293B" />
      <corners android:radius="16dp" />
  </shape>
  ```
- `app/src/main/res/layout/next_dose_widget_layout.xml:6`
  - before: `    android:background="@drawable/ic_launcher_background"`
  - after:  `    android:background="@drawable/widget_background"`
- Why: `ic_launcher_background.xml` is a solid `#FFFFFF` rectangle while `widget_title` (`:16`) and
  `widget_drug_name` (`:41`) are `#FFFFFF`, so both were invisible. The new dark slate background
  keeps the existing `#F2C94C` time and `#CBD5E1` details legible. No text colour was changed.

### B1 — `Scan` was the only glyph at a different stroke weight — FIXED
- `app/src/main/java/com/younes/pharmadex/ui/components/PdIcons.kt:54`
  - before: `    val Scan = yp("…M6.8,12 h10.4", 1.9f)`
  - after:  `    val Scan = yp("…M6.8,12 h10.4", 1.8f)`
- Path data unchanged; only the trailing stroke argument.

### B2 — redundant explicit stroke arguments — FIXED
- `PdIcons.kt:43` `val Calculator`
  - before: `…M8.5,17.5 h4.5", 1.8f)`
  - after:  `…M8.5,17.5 h4.5")`
- `PdIcons.kt:51` `val Fingerprint`
  - before: `…c0.1,1.7 0.5,3.3 1.1,4.8", 1.8f)`
  - after:  `…c0.1,1.7 0.5,3.3 1.1,4.8")`
- The `1.8f` default in `private fun yp(pathData: String, stroke: Float = 1.8f)` (`:19`) is now the
  single source of truth. No behaviour change.

### B4 — `DosageFormVisualizer.resolve` gave every dosage form the same teal badge — FIXED (visible colour change)
- `PdIcons.kt` `resolve()`: the `DosageForms.kindOf(text)` fallback ran *before* the keyword `when`,
  so any text containing `tab|cap|amp|vial|inj|infus|cream|syr|drop|inh|spray|supp|pwd|patch|gel|
  lotion|sol|oint` returned from `kindOf` first and the per-form colours inside the `when` were dead
  code.
- before (`:245-247`):
  ```kotlin
          DosageForms.kindOf(text)?.let { k -> return FormVisual(k.icon, k.en, k.ar, Color(0xFFE0F2F1), Color(0xFF00796B)) }
          // 2. Resolve by Pharmaceutical Form Keywords
          return when {
  ```
- after (`:245-246` and `:288-296`):
  ```kotlin
          // 2. Resolve by Pharmaceutical Form Keywords
          val byKeyword: FormVisual? = when {
              …
              // Tablets (أقراص) & Default
              else -> null
          }
          if (byKeyword != null) return byKeyword

          // 3. Fall back to the shared dosage-form rules (after the keyword chain, so per-form colours win)
          DosageForms.kindOf(text)?.let { k -> return FormVisual(k.icon, k.en, k.ar, Color(0xFFE0F2F1), Color(0xFF00796B)) }

          // 4. Default: tablet
          return FormVisual(PdIcons.Pill, "Tablet", "قرص", Color(0xFFEFF8F3), Color(0xFF0E9F66))
  ```
  The old `else -> { FormVisual(PdIcons.Pill, "Tablet", …) }` branch became `else -> null`, and that
  same tablet default is now the final `return` after the `kindOf` fallback.
- **Visible colour change:** ampoule/vial now renders on `#FFF3E0` with `#E65100` (was teal
  `#E0F2F1`/`#00796B`), injection on `#EDE7F6`/`#5E35B1`, syrup on `#FFF8E1`/`#F57F17`, drops on
  `#E1F5FE`/`#0288D1`, inhaler on `#F3E5F5`/`#7B1FA2`, sachet/powder on `#FBE9E7`/`#D84315`.
  Capsule and cream/gel keep the colours they already had (`#EFF8F3`/`#0E9F66` and
  `#E0F2F1`/`#00796B`). Text that matches no keyword still falls through to `kindOf` and then to the
  tablet default, so tablet rows are unchanged.
- The four category checks (`cosmetics`, `biocides`/`pesticides`, `disinfectants`, `biological`)
  still run first and are untouched.

### B9 — `Disinfectant` had a stray floating dot — FIXED
- `PdIcons.kt:114`
  - before: `…M11,12 v4 M9,14 h4 M6,6 a0.8,0.8 0 1 0 0.01,0 Z")`
  - after:  `…M11,12 v4 M9,14 h4")`
- The deleted sub-path was an `r0.8` circle at `(6,6)`, outside the bottle (`x6…18`, `y8…20.5`).

### Deferred — not applied, and why
- **B3** (14 icon vals with no call site) — deleting or wiring them is a product decision, and this
  pass was not allowed to add or remove icon vals.
- **B5** (rectal/vaginal route → `FormSuppository`) — depends on B6; the glyph is still a capsule
  look-alike, so switching to it would not read as a suppository yet.
- **B6, B7, B8, B10, B11, B12** — per-glyph redraws and new glyphs (`Blister`, `ThumbDown`). They
  need the operator's approval of `ICON-PROPOSAL.md` and are explicitly out of scope here.
- **B13, B14, B15** — render-dependent; they need a device pass before any change.
- **C1, C2, C3, C4, C5** — launcher/brand colours, adaptive safe-zone offset, notification
  silhouette and the three-marks problem: excluded by this pass (C1, C3 and C4 named explicitly).
- **A2 follow-up** — a dedicated "y" mark for `PdLogoY` would need a new vector asset, i.e. a design
  choice, so the existing wordmark is used instead.

### Verification
Every changed region was re-read after writing: `ic_launcher.xml:4`, `ic_launcher_round.xml:4`,
`PdLogo.kt:59` (file still 282 lines), `next_dose_widget_layout.xml:6`, `widget_background.xml`
(new, 5 lines), `PdIcons.kt:43, 51, 54, 114` and `resolve()` at `:245-296` (file 300 → 304 lines;
the +4 is the `byKeyword` guard, the two step comments and the final default return). No other line
of either Kotlin file differs from the pre-edit text. **Not compiled** — no Gradle run was made, so
the A1/A2 build fixes are confirmed statically only.

### Line-number note on A3
`REVIEW-FINDINGS.md` cites the two white widget text colours at `next_dose_widget_layout.xml:16`
and `:41`; in this tree they are actually at `:15` (`widget_title`) and `:37` (`widget_drug_name`).
The file is 50 lines before and after this edit and its only changed line is `:6` — confirmed by
diffing against the untouched copy at `pharmadex-0.1.47-src/app/src/main/res/layout/
next_dose_widget_layout.xml`, which is byte-identical apart from that one line.
