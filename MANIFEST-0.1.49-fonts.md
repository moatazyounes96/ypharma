# pharmadex-0.1.48-src — MANIFEST

Generated for the operator instruction of 2026-11-28: *"اللي اقصده ان قاعدة v19 دى الغيها"* —
the pharmadex product database is **online-only** now. The only local data the app keeps is the
**names catalog** (weekly refresh) that backs name search and the product picker in reminders and Talk.

> **0.1.49 font revision.** This copy of the manifest accompanies the font unification patch in
> `pharmadex-0.1.49-fonts/`: the app now ships exactly two families — **Cairo** for Arabic and
> **Quicksand** for Latin/English — from 6 `.ttf`, and the other 8 font files and the retired font
> licence text are removed. The font entries and the file/pack totals below are recomputed for that
> patched tree; the patch itself, including the exact list of deleted files, is described in
> `pharmadex-0.1.49-fonts/CHANGES-fonts.md`.

## Totals

- **114 source files** in this tree (excluding this `MANIFEST.md`).
- **115 files** including this `MANIFEST.md`.
- Base tree: `pharmadex-0.1.47-src` (127 files) minus the 11 retired paths, minus
  `CHANGES-v19-removal.md`, minus the retired font licence file (removed in 0.1.49 — see
  *Deliberate omissions*) = 114.
- Every size below is the byte size of the file as stored in this tree (verified against the
  uploaded copies in Google Drive).

## Data access is online-only

**All product data access in this tree is online-only.** There is no bundled/offline product
database, no database import path, and no database asset of any kind in this tree. Every catalog
read goes through `app/src/main/java/com/younes/pharmadex/data/CloudCatalogRepository.kt` to the two
Supabase shards. The only locally persisted catalog data is the names catalog
(`app/src/main/java/com/younes/pharmadex/data/NameIndex.kt`), refreshed weekly, used for name search
and the product picker in reminders and Talk.

## All 11 retired paths are absent

The following 11 retired v19 offline-database paths **do not exist anywhere in this tree** — not as
files, not as empty placeholders, not as comment-only tombstones:

1. `app/src/main/java/com/younes/pharmadex/Db.kt` — **absent**
2. `app/src/main/java/com/younes/pharmadex/BundledDb.kt` — **absent**
3. `app/src/main/java/com/younes/pharmadex/DbImport.kt` — **absent**
4. `app/src/main/java/com/younes/pharmadex/ImportCore.kt` — **absent**
5. `app/src/test/java/com/younes/pharmadex/BundledDbProvisionTest.kt` — **absent**
6. `app/src/test/java/com/younes/pharmadex/ImportCoreTest.kt` — **absent**
7. `app/src/test/java/com/younes/pharmadex/ImportCoreSequentialTest.kt` — **absent**
8. `app/src/test/java/com/younes/pharmadex/ImportCoreRealPartsTest.kt` — **absent**
9. `app/src/test/java/com/younes/pharmadex/AndroidPairValidatorTest.kt` — **absent**
10. `app/src/test/java/com/younes/pharmadex/InteractionCoverageTest.kt` — **absent**
11. `db/build-offers-idx1.sh` — **absent**

Also absent, as required: every `*.dbgz` asset; every file or folder named `pharmadex-core-v19*` or
`pharmadex-offers-v19*`; and the folder `app/src/main/assets/db/` (the whole `app/src/main/assets/`
directory does not exist in this tree).

## Deliberate omissions (disclosed, not silent)

- **`CHANGES-v19-removal.md` is not carried over.** It is the removal report written against
  0.1.47 and it names the retired symbols; keeping it would leave those names in the shipped tree.
  It remains available in `pharmadex-0.1.47-src/CHANGES-v19-removal.md`.
- **25 binary assets from the original source could not be carried over.** The copy was performed
  with a text-only read/write toolchain: binary files cannot be read back byte-for-byte, so they
  were not reproduced rather than risk silent corruption. They are:
  - `app/src/main/res/font/` (6 `.ttf` — the whole font set of 0.1.49): cairo_bold, cairo_medium,
    cairo_semibold, quicksand_bold, quicksand_medium, quicksand_semibold
  - `app/src/main/res/drawable-nodpi/` (10 `.webp`): splash_bg_aloe_vera, splash_bg_calendula,
    splash_bg_chamomile, splash_bg_eucalyptus, splash_bg_ginger, splash_bg_lavender, splash_bg_mint,
    splash_bg_rosemary, splash_bg_sage, splash_bg_thyme
  - `app/src/main/res/mipmap-{h,m,xh,xxh,xxxh}dpi/ic_launcher_foreground.png` (5)
  - `app/src/main/res/drawable/` (3 `.png`): pharmadex_logo.png, pharmadex_logo_light.png, pharmadex_y_logo.png
  - `design-assets/pharmadex-logo-user-provided.jpg` (1)
  These must be copied from the original source archive before a release build.
- **One font licence file is not part of 0.1.49.** The family it covered is no longer used or
  shipped, so the licence text was removed with it (see `pharmadex-0.1.49-fonts/CHANGES-fonts.md`).
  The remaining fonts are Cairo and Quicksand, both under the SIL Open Font License.
- **3 browser-only vendor runtime files are not carried over**: `reference-design/support.js`,
  `reference-design/vendor/react.js`, `reference-design/vendor/react-dom.js`. `reference-design/README.md`
  itself describes them as "the runtime that renders the component in a browser; not part of the
  design". They are minified bundles, not Android build inputs.
- **`app_screens_preview.html`** (browser preview artifact, not a build input) is not carried over.

## File list (path — bytes)

```
app/build.gradle.kts — 5949
app/src/debug/AndroidManifest.xml — 254
app/src/main/AndroidManifest.xml — 3858
app/src/main/java/com/younes/pharmadex/I18n.kt — 15500
app/src/main/java/com/younes/pharmadex/MainActivity.kt — 21515
app/src/main/java/com/younes/pharmadex/Models.kt — 2494
app/src/main/java/com/younes/pharmadex/Recents.kt — 2601
app/src/main/java/com/younes/pharmadex/Ui.kt — 7425
app/src/main/java/com/younes/pharmadex/data/AuthStore.kt — 11759
app/src/main/java/com/younes/pharmadex/data/BiometricVault.kt — 4819
app/src/main/java/com/younes/pharmadex/data/CloudCatalogRepository.kt — 21520
app/src/main/java/com/younes/pharmadex/data/CommunityApi.kt — 5758
app/src/main/java/com/younes/pharmadex/data/NameIndex.kt — 5748
app/src/main/java/com/younes/pharmadex/data/SecureStore.kt — 3643
app/src/main/java/com/younes/pharmadex/data/SupabaseModels.kt — 8711
app/src/main/java/com/younes/pharmadex/data/UserTierManager.kt — 7077
app/src/main/java/com/younes/pharmadex/reminders/alarm/AlarmReceiver.kt — 1541
app/src/main/java/com/younes/pharmadex/reminders/alarm/AlarmScheduler.kt — 6185
app/src/main/java/com/younes/pharmadex/reminders/alarm/BootAndRebootReceiver.kt — 3382
app/src/main/java/com/younes/pharmadex/reminders/alarm/DailyDoseWindowWorker.kt — 2585
app/src/main/java/com/younes/pharmadex/reminders/alarm/DoseActionReceiver.kt — 4324
app/src/main/java/com/younes/pharmadex/reminders/backup/EncryptedBackupManager.kt — 3163
app/src/main/java/com/younes/pharmadex/reminders/data/Daos.kt — 5332
app/src/main/java/com/younes/pharmadex/reminders/data/Entities.kt — 5772
app/src/main/java/com/younes/pharmadex/reminders/data/RemindersDatabase.kt — 6346
app/src/main/java/com/younes/pharmadex/reminders/data/RemindersRepository.kt — 13458
app/src/main/java/com/younes/pharmadex/reminders/data/TypeConverters.kt — 1364
app/src/main/java/com/younes/pharmadex/reminders/export/MedicationReportPdfGenerator.kt — 6002
app/src/main/java/com/younes/pharmadex/reminders/notification/NotificationHelper.kt — 8777
app/src/main/java/com/younes/pharmadex/reminders/ui/AddEditPlanScreen.kt — 35307
app/src/main/java/com/younes/pharmadex/reminders/ui/AdherenceHistoryScreen.kt — 15599
app/src/main/java/com/younes/pharmadex/reminders/ui/BatteryOptimizationGuideScreen.kt — 10295
app/src/main/java/com/younes/pharmadex/reminders/ui/PlansListScreen.kt — 10344
app/src/main/java/com/younes/pharmadex/reminders/ui/ReminderSettingsScreen.kt — 19104
app/src/main/java/com/younes/pharmadex/reminders/ui/TodayDosesScreen.kt — 25824
app/src/main/java/com/younes/pharmadex/reminders/widget/NextDoseWidgetProvider.kt — 3857
app/src/main/java/com/younes/pharmadex/screens/Misc.kt — 1284
app/src/main/java/com/younes/pharmadex/security/AntiScrapingGuard.kt — 4926
app/src/main/java/com/younes/pharmadex/ui/components/Components.kt — 22493
app/src/main/java/com/younes/pharmadex/ui/components/DosageForms.kt — 6966
app/src/main/java/com/younes/pharmadex/ui/components/NewDesignComponents.kt — 18251
app/src/main/java/com/younes/pharmadex/ui/components/RedesignedComponents.kt — 15218
app/src/main/java/com/younes/pharmadex/ui/components/PdIcons.kt — 20676
app/src/main/java/com/younes/pharmadex/ui/components/PdLogo.kt — 8929
app/src/main/java/com/younes/pharmadex/ui/gallery/ComponentGallery.kt — 6360
app/src/main/java/com/younes/pharmadex/ui/screens2/AlternativesScreen.kt — 8863
app/src/main/java/com/younes/pharmadex/ui/screens2/CommunityScreen.kt — 39041
app/src/main/java/com/younes/pharmadex/ui/screens2/DetailScreen.kt — 40314
app/src/main/java/com/younes/pharmadex/ui/screens2/DoseScreen.kt — 2905
app/src/main/java/com/younes/pharmadex/ui/screens2/HomeScreen.kt — 9616
app/src/main/java/com/younes/pharmadex/ui/screens2/InteractionsScreen.kt — 3327
app/src/main/java/com/younes/pharmadex/ui/screens2/LasaPageScreen.kt — 6172
app/src/main/java/com/younes/pharmadex/ui/screens2/LasaSheet.kt — 11801
app/src/main/java/com/younes/pharmadex/ui/screens2/LoginScreen.kt — 35447
app/src/main/java/com/younes/pharmadex/ui/screens2/OffersScreen.kt — 2773
app/src/main/java/com/younes/pharmadex/ui/screens2/PlantBackdrop.kt — 4452
app/src/main/java/com/younes/pharmadex/ui/screens2/ProfileScreen.kt — 17336
app/src/main/java/com/younes/pharmadex/ui/screens2/SafetyScreen.kt — 6502
app/src/main/java/com/younes/pharmadex/ui/screens2/SearchScreen.kt — 20211
app/src/main/java/com/younes/pharmadex/ui/screens2/SettingsScreen.kt — 51271
app/src/main/java/com/younes/pharmadex/ui/screens2/SplashScreen.kt — 6128
app/src/main/java/com/younes/pharmadex/ui/screens2/StorageScreen.kt — 6041
app/src/main/java/com/younes/pharmadex/ui/theme/AppThemeEngine.kt — 11396
app/src/main/java/com/younes/pharmadex/ui/theme/Tokens.kt — 9844
app/src/main/res/drawable/ic_launcher_background.xml — 174
app/src/main/res/drawable/ic_launcher_foreground.xml — 1542
app/src/main/res/drawable/pharmadex_logo_brand.xml — 46899
app/src/main/res/drawable/pharmadex_logo_splash.xml — 46830
app/src/main/res/layout/next_dose_widget_layout.xml — 1663
app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml — 269
app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml — 269
app/src/main/res/values-ar/strings.xml — 8397
app/src/main/res/values/strings.xml — 6952
app/src/main/res/values/themes.xml — 337
app/src/main/res/xml/data_extraction_rules.xml — 258
app/src/main/res/xml/file_paths.xml — 97
app/src/main/res/xml/next_dose_widget_info.xml — 366
app/src/test/java/com/younes/pharmadex/AuthFlowTest.kt — 8622
app/src/test/java/com/younes/pharmadex/CardDarkTest.kt — 1659
app/src/test/java/com/younes/pharmadex/CloudDataMappingTest.kt — 6116
app/src/test/java/com/younes/pharmadex/CommCardTest.kt — 2024
app/src/test/java/com/younes/pharmadex/ComponentGalleryShotTest.kt — 962
app/src/test/java/com/younes/pharmadex/DetailInspectShotTest.kt — 6424
app/src/test/java/com/younes/pharmadex/DetailMockTest.kt — 2893
app/src/test/java/com/younes/pharmadex/FontProposalShotTest.kt — 5166
app/src/test/java/com/younes/pharmadex/PriceExtractionTest.kt — 1881
app/src/test/java/com/younes/pharmadex/ScreenShotMatrixTest.kt — 7208
app/src/test/java/com/younes/pharmadex/ScreenShotTest.kt — 4426
app/src/test/java/com/younes/pharmadex/SplashLoginShotTest.kt — 2768
app/src/test/java/com/younes/pharmadex/VisualReviewShotTest.kt — 12982
app/src/test/java/com/younes/pharmadex/reminders/RemindersRepositoryTest.kt — 11172
app/src/test/java/com/younes/pharmadex/reminders/ScheduleGenerationTest.kt — 6841
assets/icons/pharmadex-icon-source.svg — 2647
assets/icons/pharmadex-icon.svg — 646
build.gradle.kts — 322
BUILD-NOTES.md — 9867
BUILD_GUIDE.md — 3290
CHANGES.md — 24929
ci/generate-keystore.sh — 1421
ci/github-workflows/android.yml — 5926
db/anti_scraping_policies.sql — 2725
db/anti_scraping_policies_v2.sql — 6281
db/README.md — 1316
design-assets/pharmadex-icon-dark.svg — 1966
design-assets/pharmadex-icon-light.svg — 1959
gradle.properties — 229
gradle/wrapper/gradle-wrapper.properties — 250
gradlew — 193
gradlew.bat — 2749
local.properties.example — 817
README-ANDROID.md — 2077
reference-design/Main.dc.html — 7708
reference-design/README.md — 913
settings.gradle.kts — 260
```

## Directory tree

```
pharmadex-0.1.48-src/
├── MANIFEST.md
├── BUILD-NOTES.md, BUILD_GUIDE.md, CHANGES.md, README-ANDROID.md
├── build.gradle.kts, settings.gradle.kts, gradle.properties
├── gradlew, gradlew.bat, local.properties.example
├── gradle/wrapper/gradle-wrapper.properties
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── debug/AndroidManifest.xml
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/younes/pharmadex/  (5 root .kt + data/ 8 + reminders/ 20 + screens/ 1 + security/ 1 + ui/ 26)
│       │   └── res/  (drawable 4, layout 1, mipmap-anydpi-v26 2, values 2, values-ar 1, xml 3)
│       └── test/java/com/younes/pharmadex/  (13 .kt + reminders/ 2)
├── assets/  (icons/ 2 svg)
├── ci/  (generate-keystore.sh, github-workflows/android.yml)
├── db/  (README.md, anti_scraping_policies.sql, anti_scraping_policies_v2.sql)
├── design-assets/  (2 svg)
└── reference-design/  (Main.dc.html, README.md)
```

No `app/src/main/assets/` directory exists in this tree.

## Restored assets

The 28 files below were restored into this Drive pack on 2026-11-28 by streaming the original bytes
straight from the source archive (`gdrive_upload` with the archive path as `local_path` — no
re-encoding, no re-emission, no fabricated content). They are exactly the binary and browser-only
assets listed under *Deliberate omissions* above; that section describes the **local** tree, which
still cannot hold binary copies (text-only toolchain). The Drive pack now carries them, so the pack
is complete for a release build.

- `app/src/main/res/font/` — 5 `.ttf` (joining `cairo_bold.ttf`, already present → 6 total):
  cairo_medium, cairo_semibold, quicksand_bold, quicksand_medium, quicksand_semibold
- `app/src/main/res/drawable-nodpi/` — 10 `.webp`: splash_bg_aloe_vera, splash_bg_calendula,
  splash_bg_chamomile, splash_bg_eucalyptus, splash_bg_ginger, splash_bg_lavender, splash_bg_mint,
  splash_bg_rosemary, splash_bg_sage, splash_bg_thyme
- `app/src/main/res/mipmap-{h,m,xh,xxh,xxxh}dpi/ic_launcher_foreground.png` — 5
- `app/src/main/res/drawable/` — 3 `.png`: pharmadex_logo.png, pharmadex_logo_light.png,
  pharmadex_y_logo.png
- `design-assets/pharmadex-logo-user-provided.jpg` — 1
- `app_screens_preview.html` — 1 (pack root)
- `reference-design/support.js` — 1, and `reference-design/vendor/react.js`,
  `reference-design/vendor/react-dom.js` — 2

Drive pack totals after the 0.1.49 font removal: **144 files** = 115 source files + 28 restored
assets + this `MANIFEST.md`. (The 8 retired `.ttf` were trashed from the Drive font folder on
2026-11-29; the retired font licence text remains in the Drive pack until the operator deletes it.)
Local tree totals for the patched tree are 115 files. No retired v19 path was reintroduced:
all 11 remain absent, and no `*.dbgz`, `pharmadex-core-v19*` or `pharmadex-offers-v19*` file exists.
