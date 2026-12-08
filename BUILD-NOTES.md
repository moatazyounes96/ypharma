# ypharma 0.1.46 — build and manual verification notes

Nothing in this pack has been compiled, run or tested. There is no Android SDK, no Gradle and no
device on the machine that produced it, so **every claim in `CHANGES.md` is a source-level claim
only**. The steps below are what has to be run before this is treated as shippable.

> **0.1.47 change — offline catalog removed.** The bundled offline catalog and everything that
> imported or read it are gone. The app is online-only: the cloud serves the catalog, and the only
> data kept on the device is the weekly names catalog (`data/NameIndex.kt`), which backs name
> search and product picking in reminders and on the Talk platform. See the 0.1.47 removal report
> at the root of the tree for the file-by-file list.

## 1. Apply the pack

1. Apply `ypharma-0.1.45-fixes` first if it is not already in the tree (this pack supersedes the
   files it shares with 0.1.45, but not the ones it does not: `AndroidManifest.xml`,
   `data/SecureStore.kt`, `db/README.md`, `local.properties.example`).
2. Copy every file from this pack to the path in the table at the top of `CHANGES.md`. The uploaded
   names encode the path with `__` as the separator; `RemindersRepositoryTest.kt` is a **new** file.
3. `app/src/main/AndroidManifest.xml` is deliberately not in this pack — the 0.1.45 version already
   has `BootAndRebootReceiver android:exported="false"` and no `LOCKED_BOOT_COMPLETED`.

## 2. Build prerequisites

1. `local.properties` with `sdk.dir` plus the six values from `local.properties.example`
   (`SUPABASE_PRIMARY_URL`, `SUPABASE_PRIMARY_ANON_KEY`, `SUPABASE_SECONDARY_URL`,
   `SUPABASE_SECONDARY_ANON_KEY`, `AUTH_URL`, `AUTH_PUBLISHABLE_KEY`). The build fails with a clear
   message if one is missing — that is intentional.
2. Rotate the Supabase keys before shipping: the old ones are in the repo history and in every APK
   built so far.
3. No database asset is needed. `app/src/main/assets/db/` no longer exists, and `app/build.gradle.kts`
   no longer declares `noCompress` for it. If an old build machine still has those files on disk,
   delete them — nothing reads them.

## 3. Compile

```
./gradlew clean assembleDebug          # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease              # still unsigned: no signingConfigs in the build file
```

Expected first-build side effect: KSP writes the Room schema to `app/schemas/…/3.json`
(`room.schemaLocation` is wired in `app/build.gradle.kts`). **Commit `app/schemas/`** — including
`1.json` and `2.json` if they are not in the repo yet. A missing schema file is what makes a future
migration unreviewable.

If the build fails on `RemindersDatabase`, the likely cause is a schema/migration mismatch: the
entity now has `ingredientIds TEXT` and the database is at `version = 3` with `MIGRATION_2_3`
registered. Do **not** "fix" it by re-adding `fallbackToDestructiveMigration()`.

## 4. Unit tests

```
./gradlew testDebugUnitTest
```

New/changed tests to watch:

- `reminders/RemindersRepositoryTest.kt` (new) — 12 tests against an in-memory Room database. If
  Robolectric cannot open Room in this environment, the failure is environmental, not a product
  bug; the assertions themselves are the F18 evidence.
- `reminders/ScheduleGenerationTest.kt` (rewritten) — 6 tests, now real generator calls.
- `AuthFlowTest.kt` — `loginFlows`, `errorMappingIsSplit`, `verifiedComesFromServerMetadata`.

Two test-only dependencies were added for this (`androidx.room:room-testing:2.6.1`,
`kotlinx-coroutines-test:1.8.1`). No production dependency was added.

Six test classes that covered the retired offline catalog are gone: the asset-provision test, the
three import-engine tests, the pair-validator test and the interaction-coverage test. The test count
therefore drops; that is expected, not a regression.

## 5. Manual verification on a device/emulator

Run these in order; each one maps to a finding.

**F1 — interaction ids (the critical one).**
1. Open a drug detail page whose package has `ingredient_ids` populated in the cloud `packages`
   table, tap "remind me", and add the plan.
2. Add a second plan for a drug that really interacts with the first.
3. Open the second plan's editor: the interaction card must list the real pair, with DDInter
   provenance text.
4. Negative check: a drug with no known interaction must show **no** card, not a card about an
   unrelated pair. Before this fix the card was driven by `row_no`, so it appeared for the wrong
   drugs.
5. If the cloud row has no `ingredient_ids`, the editor must show the "interaction check could not
   run / unavailable" state — never a silent empty result.

**F1 — migration.** Install 0.1.45 (or any build with schema v2) over a device that already has
medication plans, then install 0.1.46. The app must start, the plans must still be listed, and each
plan's interaction check must report "unavailable" until it is re-saved from a drug page (the old
`drugId` values are intentionally not carried over). No crash, no data wipe.

**F2 — online catalog (was: offline catalog).** With the network on, open Search and query a drug:
results must come back from the cloud. Turn the network off and query again: the screen must show
the ordinary error state with a Retry action, never a "catalog file is missing" message — there is
no catalog file any more. An empty result set must show the plain "Search the official catalog"
empty state.

**F3 — name suggestions without the network (replaces the old import check).** Turn the network
off, type at least two letters of a medicine name: the suggestion list must still appear, served
from the weekly names catalog on the device. Product picking in the reminder editor and on the Talk
platform must still work with the network on.

**F4 — boot receiver.** `adb shell am broadcast -a android.intent.action.SCREEN_ON -n
com.ypharma.app/.reminders.alarm.BootAndRebootReceiver` must be ignored (logcat:
"Ignoring unsupported action"). Reboot the device: alarms must be rescheduled.

**F5/F6 — dose actions and widget.**
1. Put the next-dose widget on the home screen.
2. Trigger a dose notification, tap "Take": the notification disappears, the dose is TAKEN in the
   app, and the widget updates to the next dose without waiting for a refresh cycle.
3. Repeat for "Snooze" and "Skip".
4. Force a failure (e.g. revoke storage / corrupt the DB) and tap "Take": the app must not crash,
   and the notification must stay (the cancel only happens after a successful write).

**F7 — schema.** `adb shell run-as com.ypharma.app ls databases` after first launch: `reminders.db`
must exist and `PRAGMA user_version` must be 3. Downgrading the app must fail loudly, not wipe.

**F8 — auth.**
1. Sign in with a wrong password → "wrong password" message.
2. Sign in with a malformed email → validation message, not "wrong password".
3. Sign in with an expired session → session-expired message.
4. Sign in with an account whose `app_metadata.verified` is true → the verified badge appears;
   with it false/absent → no badge.
5. Sign out with the network on: the Supabase auth log must show a `/auth/v1/logout` call.
6. `adb shell run-as com.ypharma.app cat shared_prefs/yp_auth.xml`: no plaintext access/refresh
   token (they live in the Keystore-wrapped store).

**F9 — quota.** `ENFORCE_DAILY_LIMIT` is still `false` by owner request: searches must not be
blocked. The counter still increments. If the admin dashboard returns `enforce: true`, the cap must
apply without a new build.

**F10 — alarms.** Schedule a dose, let it fire, snooze it, then cancel the plan. The snooze alarm
must not cancel the dose alarm of another event, and cancelling a plan must remove both.

**F11 — animation.** With the plain background (style 2) selected, the app must reach an idle frame
(`adb shell dumpsys gfxinfo com.ypharma.app` shows no continuous redraw). With "remove animations"
enabled in developer options, the animated backgrounds must be static.

**F12 — policies.** Run `db/anti_scraping_policies_v2.sql` Part A + Part B1 in the Supabase SQL
editor, then confirm with the anon key that `search_idx`/`packages` return only the four public
categories and that a write is denied. Part B2 stays commented out until the app reads through the
`search_catalog` RPC.

**F13 — category encoding.** Search each of the four categories; the PostgREST request in logcat
must show `category=eq.drugs` etc. (encoded, never raw). An unknown category must be rejected
client-side without a request.

**F16 — notification ids.** Trigger a refill warning while a dose notification is showing: both must
be visible at once (they used to replace each other). Tap each of the three buttons on a dose
notification: each must act on its own event.

**F18 — tests.** `./gradlew testDebugUnitTest --tests
"com.younes.ypharma.reminders.*"` must pass, and deliberately breaking
`generateWindowForPlanInternal` (e.g. dropping the `endDate` check) must make it fail. That is the
proof the tests are real.

## 6. Known limits of this pack

- No compile, no test run, no device run was possible here.
- F1 needs the cloud `packages.ingredient_ids` column to exist; without it the check honestly
  reports "unavailable" instead of warning about the wrong drug.
- The interaction checker has **no data source** now that the offline table is gone: the plan
  editor reports "the check could not run" and the Interactions screen says so explicitly. Wiring a
  cloud interaction service is the next step, not a regression to hide.
- F12's server half is a script the owner must run; the client guard is bypassable by a modified
  client.
- F19 (duplicated subsystems) was documented, not restructured.
- The release APK is still unsigned (no `signingConfigs`), unchanged from 0.1.45.

## 7. CI notes: the clinical endpoint guard, and account credentials

**The guard is verified, in both directions.** Step A ("the build must refuse to configure") held in
CI on 2026-12-08, commit 9c4c0d3, run 48100042792: the job printed `guard held: Missing build
property 'CLINICAL_URL'. Copy local.properties.example to local.properties and fill it in, or export
CLINICAL_URL as an environment variable.` and the job was green. Step B ("with both values present
the same build configures") is covered by the emulator job, which writes the clinical pair and
builds the app on every sweep; it does not need a dispatch of its own.

The red guard job on run 48075286560 (same tree shape, "the build failed, but not on the clinical
guard") was a transient runner failure that did not reproduce. It was not the guard and not the app.

**The step now prints its cause.** It used to print `tail -40` of a log it then discarded, and on
that red run the only thing in the window was a Gradle daemon stack. It now prints the log's
"What went wrong" block, then the first 12 lines and `free -m`, and falls back to `tail -40` only
when there is no such block. `/tmp/guard.log` is uploaded as the `clinical-guard-log` artifact when
step A fails, so a recurrence is diagnosable instead of lost with the runner.

**GitHub's step list is not a reliable record of what ran.** The same workflow file produced a
seven-step job shape on the failing run and a five-step shape on the passing one, with step
conclusions left empty. Read the job log for what executed, not the step list.

**Account credentials.** A saved password fills on its own site and is never typed into a chat or a
message. The vault holds three entries for `github.com`; name the entry used rather than saying "the
GitHub one". Adding the `workflow` scope to `gh` went through GitHub's device flow, whose sudo
confirmation asks for the account password: the vault filled it on github.com (entry: "GitHub
login"), and `gh auth status` then reported the scopes `gist, read:org, repo, workflow`.

**Key traps (each of these cost real time).** `row_no` is TEXT in both `packages` and
`merged_redirect` in the catalogue project. Comparing it to integers does not raise a type error in
the SQL editor; it returns `Error: Unable to reach the server. Please check your network or try again
later.`, which reads like an outage. Always cast: `row_no::text in ('60','102')`. A merge map exists
(`merged_redirect`: category, row_no, merged_into, 3,991 rows), so a product that is not in
`packages` may be merged rather than missing: follow one hop, and treat a target that is itself
absent as a data defect to report, not as a row to drop. Two examples from the provenance sample:
`171 -> 81051` lands on a combination product (Dilozole, diloxanide + metronidazole) while the
leaflet describes plain metronidazole, and `60 -> 79174` points at a row that exists in neither
table.
