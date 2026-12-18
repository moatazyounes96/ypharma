# CHANGES — fonts (pharmadex 0.1.49-fonts)

**Authority:** operator self-chat, 2026-11-29 00:34 —
*"عاوز اوحد الفونتات العربي والانجليزى العربي cairo والانجليزى كويك ساند وامسح الباقي من الكود ومن الملفات المرفقه"*

**Result:** the app now ships exactly **two font families** — **Cairo** for Arabic and **Quicksand**
for Latin/English — resolved from **6** `.ttf`. Every other family is removed from the code and from
the attached font files.

**How to apply:** this folder mirrors the source tree's relative paths. Copy each file below over the
same path in `pharmadex-0.1.48-src/` (or apply as a patch), then delete the files in section 2.
`pharmadex-0.1.48-src/` itself was not modified, so the change set stays reviewable as a clean diff.

---

## 1. Files changed

| # | Path | What changed |
|---|---|---|
| 1 | `app/src/main/java/com/younes/pharmadex/ui/theme/Tokens.kt` | **Core rewrite of `object PdFont`.** New `Cairo` = `FontFamily(Font(R.font.cairo_medium, W500), Font(R.font.cairo_semibold, W600), Font(R.font.cairo_bold, W700))`; new `Quicksand` = `FontFamily(Font(R.font.quicksand_medium, W500), Font(R.font.quicksand_semibold, W600), Font(R.font.quicksand_bold, W700))`. Added `Arabic = Cairo` alias (still needed by unchanged call sites). Added `fun defaultFor(language: AppLanguage) = if (language == AppLanguage.ENGLISH) Quicksand else Cairo`. **Removed** the merged `Ui` family, the `PriceNum` family, the `Rubik` alias, and the `TextStyle.rubik()` helper. `TextStyle.ar()` now resolves to `PdFont.Cairo`. Every `PdType.*` token now uses `PdFont.Quicksand`; `PdType.Price` is Quicksand Bold. No font-weight mapping points at a removed `.ttf` any more. |
| 2 | `app/src/main/java/com/younes/pharmadex/ui/screens2/SplashScreen.kt` | Dropped the `PlayfairItalic` family and the `Font`/`FontFamily` imports it needed. Plant title = `if (arabic) PdFont.Cairo else PdFont.Quicksand` with `fontStyle = FontStyle.Normal` (the italic face is gone). The `"from younes"` signature = `PdFont.Quicksand`. |
| 3 | `app/src/main/java/com/younes/pharmadex/ui/screens2/DetailScreen.kt` | The screen's `st()` text-style helper used the merged `PdFont.Ui`. It is now `@Composable` and reads a new private `LocalDetailFont` CompositionLocal, provided as `if (ar) PdFont.Cairo else PdFont.Quicksand` — the screen has its own AR/EN toggle independent of the app language, and `st()` styles **both** Arabic and English strings, so a hard-coded family would have rendered one language in the wrong face. Price number: `fontFamily = PdFont.PriceNum` → `PdFont.Quicksand` (Quicksand Bold), keeping `TextDirection.Ltr`. |
| 4 | `app/src/main/java/com/younes/pharmadex/MainActivity.kt` | `LocalTextStyle` provider: `PdFont.Ui` → `PdFont.defaultFor(lang)`, so the whole tree inherits the family of the active in-app language. |
| 5 | `app/src/main/java/com/younes/pharmadex/ui/theme/AppThemeEngine.kt` | Material typography: `val ff = PdFont.Ui` → `PdFont.defaultFor(AppSettings.language)` (observable, so the theme re-derives on a language switch). Added `import com.younes.pharmadex.AppSettings`; local `cairoTypography` renamed to `appTypography`; comment updated to state the two-family rule. |
| 6 | `app/src/test/java/com/younes/pharmadex/FontProposalShotTest.kt` | Dropped the external `/home/sandbox` `.ttf` paths and the raw `Typeface` loading. `propFonts` now lists only Cairo and Quicksand. |
| 7 | `app/src/main/java/com/younes/pharmadex/reminders/ui/AddEditPlanScreen.kt` | `.rubik()` → `.ar()` (1 site). |
| 8 | `app/src/main/java/com/younes/pharmadex/reminders/ui/AdherenceHistoryScreen.kt` | `.rubik()` → `.ar()` (1 site). |
| 9 | `app/src/main/java/com/younes/pharmadex/reminders/ui/BatteryOptimizationGuideScreen.kt` | `.rubik()` → `.ar()` (1 site). |
| 10 | `app/src/main/java/com/younes/pharmadex/reminders/ui/PlansListScreen.kt` | `.rubik()` → `.ar()` (1 site). |
| 11 | `app/src/main/java/com/younes/pharmadex/reminders/ui/ReminderSettingsScreen.kt` | `.rubik()` → `.ar()` (1 site). |
| 12 | `app/src/main/java/com/younes/pharmadex/reminders/ui/TodayDosesScreen.kt` | `.rubik()` → `.ar()` (2 sites). |
| 13 | `MANIFEST.md` | Font inventory reduced from 14 `.ttf` to the 6 Cairo/Quicksand files; the retired font licence file dropped from the file list and directory tree; dependent totals recomputed (114/115 source files, 25 non-carryable binary assets, 28 restored assets, Drive pack 144). |

### Deliberately NOT changed (verified correct as written)

Three files carry an `if (…) PdFont.Cairo else PdFont.Quicksand` / `if (enActive) …` expression that
looks inverted but is not — each pill renders the **other** language's glyph, so the family matches
the glyph, not the active language:

| Path | Line | Code | Verdict |
|---|---|---|---|
| `ui/components/Components.kt` | 127 | `text = if (enActive) "ع" else "EN"` / `fontFamily = if (enActive) PdFont.Cairo else PdFont.Quicksand` | correct — `enActive` shows the Arabic glyph, so Cairo |
| `ui/components/NewDesignComponents.kt` | 92 | `text = if (arabic) "EN" else "ع"` / `fontFamily = if (arabic) PdFont.Quicksand else PdFont.Cairo` | correct — `arabic` shows the Latin glyph, so Quicksand |
| `ui/screens2/LoginScreen.kt` | 164 | `text = if (arabic) "EN" else "ع"` / `fontFamily = if (arabic) PdFont.Quicksand else PdFont.Cairo` | correct — same reason |

`Components.kt` also keeps three `if (arabic) PdFont.Arabic else PdFont.Quicksand` sites (lines 249,
402, 457); `PdFont.Arabic` is aliased to `Cairo` precisely so those compile unchanged.

---

## 2. Files deleted

### 2a. Font binaries — trashed from the Drive folder `1WqWGtiwrg6yKuHIdnfZ17LE4L_4_7jbq` on 2026-11-29

These sat under `app/src/main/res/font/`:

| File | Drive file id | Bytes | Status |
|---|---|---|---|
| `ypui_bold.ttf` | `1PgMDgV4toBt7ZP-BZQBmPpKwmtc3Up4e` | 166576 | trashed |
| `ypui_medium.ttf` | `13c3xXzWM6sfI0eas6Bs4_DronVLX_gJw` | 166940 | trashed |
| `ypui_semibold.ttf` | `1bz7ou35ioANwzj06l3KN7tzX7QMJWBXC` | 166868 | trashed |
| `rubik_bold.ttf` | `1tDATO37CCRawJ92ocbagSTiVXMuWJCLa` | 175628 | trashed |
| `rubik_medium.ttf` | `1M3QBR7FmptvgI6pHrjPcGI4_7ssty-bI` | 175596 | trashed |
| `rubik_semibold.ttf` | `19AXecC2bvickC418euY1q5FHEfMRgCbZ` | 175600 | trashed |
| `space_grotesk_bold.ttf` | `15DpSByWsQ0HyOnab5zhdGD2d1dD0sAek` | 31928 | trashed |
| `playfair_italic.ttf` | `1O10vTVD2gMBRHIFr7BqBnuUEmzlJYsbf` | 278688 | trashed |

`gdrive_delete` moves to the Drive trash, so all eight are recoverable from the bin if needed.

### 2b. Licence file — delete from the tree when applying the patch

| File | Note |
|---|---|
| `assets/fonts/OFL-Rubik.txt` | 4384 bytes. The SIL OFL text for the Rubik family. Rubik is no longer used or shipped, so the licence text is no longer applicable and must be removed with the font. It is **not** in the Drive font folder (it lives under `assets/fonts/` in the source tree), so it could not be trashed by the Drive operation above; delete it from the tree when the patch is applied. |

### 2c. Fonts kept (unchanged, still present in Drive)

`cairo_bold.ttf` (`15hg_UeALZE9Nx7NryILCgCgUXaAeYopT`), `cairo_medium.ttf`
(`1P06DTtsL-IRkMxJ0Pa7yvsTFkxgq3BSy`), `cairo_semibold.ttf` (`1ra_XhuJjbRP0Zveal80tt3XOJI3iVGHs`),
`quicksand_bold.ttf` (`1T0HO6bkb4m8NPk5UXGeoe8avrSh69CwC`), `quicksand_medium.ttf`
(`18-BsZ_JcAg1eNmBORDPW0OUzEmkcFtRh`), `quicksand_semibold.ttf` (`17j2nhkQqsHIRtqjo9fFdA-WM3zv3__x9`).

---

## 3. Out of scope / untouched

- The **names catalog** (`data/NameIndex.kt`), the **network/cloud layer**
  (`data/CloudCatalogRepository.kt`, `data/CommunityApi.kt`, `data/SupabaseModels.kt`) and the
  **icon work** (`ui/components/PdIcons.kt`, `ui/components/PdLogo.kt`) — not modified.
- **No build or test run was performed.** There is no Android SDK, no Gradle distribution and no
  emulator in this environment, so `./gradlew assembleDebug` / `testDebugUnitTest` cannot run and the
  patch is **not** compile-verified. See `fonts-verification.md` for exactly what was and was not
  proven.
