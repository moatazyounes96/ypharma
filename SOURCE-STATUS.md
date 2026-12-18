# SOURCE-STATUS — pharmadex 0.1.49 source

**This folder is the current pharmadex source tree, version 0.1.49.**

## What it is

- Base: the `pharmadex-0.1.48-src` tree (online-only product data, v19 local database removed,
  source fixes from `CHANGES.md`).
- **Font unification applied** — 12 files were replaced with their `pharmadex-0.1.49-fonts` versions:
  - `app/src/main/java/com/younes/pharmadex/MainActivity.kt`
  - `app/src/main/java/com/younes/pharmadex/ui/theme/Tokens.kt`
  - `app/src/main/java/com/younes/pharmadex/ui/theme/AppThemeEngine.kt`
  - `app/src/main/java/com/younes/pharmadex/ui/screens2/SplashScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/ui/screens2/DetailScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/AddEditPlanScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/AdherenceHistoryScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/BatteryOptimizationGuideScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/PlansListScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/ReminderSettingsScreen.kt`
  - `app/src/main/java/com/younes/pharmadex/reminders/ui/TodayDosesScreen.kt`
  - `app/src/test/java/com/younes/pharmadex/FontProposalShotTest.kt`

## Fonts

- **Cairo = Arabic, Quicksand = English.** Exactly two families, 6 `.ttf`.
- **Retired fonts are not included:** ypui (bold/medium/semibold), Rubik (bold/medium/semibold),
  Space Grotesk (bold), Playfair (italic) — 8 `.ttf` — and their licence text
  `assets/fonts/OFL-Rubik.txt`. Nothing from those families is in this folder.
- Patch documentation is included at the root: `CHANGES-fonts.md`, `fonts-verification.md`,
  `MANIFEST-0.1.49-fonts.md`.

## Binary assets — read this before a release build

The 6 Cairo/Quicksand `.ttf` and the other binary assets are **not** in this folder:

- `app/src/main/res/font/` — 6 `.ttf` (cairo_bold, cairo_medium, cairo_semibold,
  quicksand_bold, quicksand_medium, quicksand_semibold)
- `app/src/main/res/drawable-nodpi/` — 10 splash `.webp`
- `app/src/main/res/mipmap-{h,m,xh,xxh,xxxh}dpi/ic_launcher_foreground.png` — 5
- `app/src/main/res/drawable/` — 3 `.png` (pharmadex_logo, pharmadex_logo_light, pharmadex_y_logo)
- `design-assets/pharmadex-logo-user-provided.jpg`

Reason: the assembling workspace holds text files only; binary files could not be read back
byte-for-byte there, so they were not reproduced rather than risk silent corruption. They remain
available in the earlier Drive pack `pharmadex-0.1.48-src` and in the original source archive —
copy them in before building.

## Manifest note

`MANIFEST.md` is the 0.1.48-era manifest and describes the 14-font set. `MANIFEST-0.1.49-fonts.md`
is the manifest recomputed for this 0.1.49 tree (6 fonts, retired licence file removed) — prefer it.

## No build was run

**No build was run** — no `./gradlew assembleDebug`/`assembleRelease`, no APK/AAB, no unit tests.
This is source only, assembled from the two input trees above.

Assembled 2026-11-29 for the operator's request «ابعتلي اخر سورس كود».
