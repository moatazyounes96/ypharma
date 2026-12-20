# Font verification — pharmadex 0.1.49-fonts

Fresh grep pass over the **fixed output** (`pharmadex-0.1.49-fonts/`), run after every file was
written. Source tree `pharmadex-0.1.48-src/` was never modified.

**Environment limit — stated plainly:** there is **no Android SDK, no Gradle distribution and no
emulator** in this workspace. `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` were **not**
run and **cannot** be run here. This report therefore proves *reference-level* cleanliness by
inspection, **not** compilation. A build must be run by the operator before shipping.

---

## 1. Zero dangling references — PASS

Grep over the entire output folder, case-insensitive, literal:

| Query | Matches | Result |
|---|---|---|
| `ypui_` | **0** | PASS |
| `rubik` | **0** | PASS |
| `space_grotesk` | **0** | PASS |
| `playfair` | **0** | PASS |

Also checked, all zero:

| Query | Matches | Meaning |
|---|---|---|
| `Typeface` | **0** | no raw `android.graphics.Typeface` loading left (the external `.ttf` paths in the screenshot test are gone) |
| `R.font.` pointing at a removed file | **0** | all 6 `R.font.` references resolve to files that still exist (see §3) |

**Scope note.** The four queries above return zero across *every* file in the folder at the time of
the grep. This report and `CHANGES-fonts.md` necessarily name the deleted files — the task requires
the changelist to list them — so a whole-folder grep run *after* those two documents exist will show
hits confined to `CHANGES-fonts.md` and this file. Across all code and resources
(`app/**/*.kt`, `app/**/*.xml`, `*.kts`, `assets/**`) the count is zero, which is the claim that
matters: nothing in the app references a deleted font.

---

## 2. Exact usage counts

### Cairo family (Arabic)

| Item | File:line | Count |
|---|---|---|
| `Font(R.font.cairo_medium / cairo_semibold / cairo_bold, …)` | `Tokens.kt:132,133,134` | **3** |
| `PdFont.Cairo` references | `DetailScreen.kt:215`, `SplashScreen.kt:102`, `Tokens.kt:161`, `FontProposalShotTest.kt:42,62,67` | **6** |
| `PdFont.Arabic` alias → `Cairo` | defined `Tokens.kt:145` | **1** |
| `PdFont.Arabic` call sites (unchanged file) | `Components.kt:249,402,457` | **3** |
| `TextStyle.ar()` — definition | `Tokens.kt:159` | **1** |
| `TextStyle.ar()` — call sites | `AddEditPlanScreen.kt:108`, `AdherenceHistoryScreen.kt:86`, `BatteryOptimizationGuideScreen.kt:70`, `PlansListScreen.kt:67`, `ReminderSettingsScreen.kt:81`, `TodayDosesScreen.kt:139,147` | **7** |

Cairo-family touchpoints: **3 + 6 + 1 + 3 + 1 + 7 = 21**

### Quicksand family (Latin / English)

| Item | File:line | Count |
|---|---|---|
| `Font(R.font.quicksand_medium / quicksand_semibold / quicksand_bold, …)` | `Tokens.kt:139,140,141` | **3** |
| `PdFont.Quicksand` references | `DetailScreen.kt:54,215,317`; `SplashScreen.kt:102,132`; `Tokens.kt:144,166,168,170,172,174,176,178,180,182,186,188,190,192`; `FontProposalShotTest.kt:43,62,67,88` | **23** (22 code + 1 doc comment) |
| `PdType.*` tokens, all Quicksand | `Tokens.kt:166–192` — `ScreenTitle`, `DrugName`, `Price`, `SectionLabel`, `BodyStrong`, `BodyStrong16`, `Body`, `Secondary`, `Caption`, `Label`, `Chip`, `NavLabel`, `SheetTitle` | **13** |

Quicksand-family touchpoints: **3 + 22 + 13 = 38**

### Structural check

`FontFamily(` appears exactly **twice** in the whole output — `Tokens.kt:131` (`Cairo`) and
`Tokens.kt:138` (`Quicksand`). That is the definition of "exactly two families": there is no third
family constructor anywhere.

`DetailScreen.st()` resolves through exactly one CompositionLocal:
`fontFamily = LocalDetailFont.current` (`DetailScreen.kt:75`), provided at `DetailScreen.kt:215` as
`if (ar) PdFont.Cairo else PdFont.Quicksand`.

---

## 3. Drive font folder — PASS

Folder `1WqWGtiwrg6yKuHIdnfZ17LE4L_4_7jbq` (`pharmadex-0.1.48-missing-files/app/src/main/res/font`),
re-listed **after** the deletions. Exactly **6** files remain, all Cairo/Quicksand:

| # | File | Size | Mime |
|---|---|---|---|
| 1 | `cairo_bold.ttf` | 91664 | `application/x-font-ttf` |
| 2 | `cairo_medium.ttf` | 91676 | `font/ttf` |
| 3 | `cairo_semibold.ttf` | 91724 | `font/ttf` |
| 4 | `quicksand_bold.ttf` | 72916 | `font/ttf` |
| 5 | `quicksand_medium.ttf` | 73232 | `font/ttf` |
| 6 | `quicksand_semibold.ttf` | 73140 | `font/ttf` |

Before the operation the folder held **14** files. The 8 removed (`ypui_bold`, `ypui_medium`,
`ypui_semibold`, `rubik_bold`, `rubik_medium`, `rubik_semibold`, `space_grotesk_bold`,
`playfair_italic`) each returned `{"ok":true}` from `gdrive_delete` and are absent from the
post-delete listing. They are in the Drive **trash**, so recoverable if the operator changes their
mind. Ids are recorded in `CHANGES-fonts.md` §2a.

---

## 4. What was NOT resolved / still open

1. **No compile or test verification.** No Android SDK / Gradle / emulator exists here. The patch is
   reference-clean but has never been compiled. Treat a `./gradlew assembleDebug` + `testDebugUnitTest`
   run as a required next step.
2. **`assets/fonts/OFL-Rubik.txt` still exists in `pharmadex-0.1.48-src/`.** It is listed for deletion
   in `CHANGES-fonts.md` §2b, but the source tree is immutable under this task's constraints and the
   file is not in the Drive font folder, so it was **not** deleted from either location. It must be
   removed when the patch is applied, and the operator may also want to delete it from the Drive pack.
3. **`pharmadex-0.1.48-src/` still contains every old reference.** By design — the fix lives only in
   `pharmadex-0.1.49-fonts/` so the diff stays reviewable. A grep of the *source* tree will still find
   `PdFont.Ui`, `.rubik()`, `space_grotesk`, `playfair` until the patch is applied.
4. **BOTH-language mode (`AppLanguage.BOTH`) renders with Cairo.** `defaultFor()` maps only
   `ENGLISH` to Quicksand and sends `ARABIC` **and** `BOTH` to Cairo, because Cairo also carries
   Latin glyphs and a mixed screen must never fall back to a system font. Consequence: in BOTH mode,
   Latin text is Cairo rather than Quicksand. This is a deliberate trade-off, not an oversight — if
   the operator wants Latin-in-BOTH-mode to be Quicksand, that needs per-span family selection, which
   is a larger change than this font sweep.
5. **`Components.kt` / `NewDesignComponents.kt` / `LoginScreen.kt` were deliberately left unchanged.**
   Their language-toggle pills look inverted but are correct (each shows the *other* language's
   glyph); see `CHANGES-fonts.md` §1 for the per-line reasoning. `Components.kt` keeps three
   `PdFont.Arabic` call sites, which resolve to Cairo through the alias.
6. **Visual confirmation not possible.** No screenshots were captured; `FontProposalShotTest` now
   compares only Cairo vs Quicksand and will need Roborazzi + a device/emulator to run.
7. **Font file byte-integrity not re-verified.** The 6 retained `.ttf` were not downloaded and
   re-hashed; their Drive sizes match the pre-change listing, which is the only check available here.
