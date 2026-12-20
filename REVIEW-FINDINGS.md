# pharmadex 0.1.48 — Remaining Source Issues (Review Findings)

**Scope:** issues still present in the attached source tree `pharmadex-0.1.48-src` (package `com.younes.pharmadex`), found while building the icon proposal. **Analysis only — no source file was modified and nothing was built.**
**Excluded by request:** the already-fixed v19 / Pharmadex items recorded in `CHANGES.md`. Nothing below repeats those.

**Verification legend**
- **CONFIRMED (static)** — provable from the source text alone; no device or build needed.
- **CONFIRMED (build)** — a static fact that will fail or misbehave at build/runtime; a build would demonstrate it.
- **NEEDS DEVICE** — a rendering/visual outcome that depends on the device or a render pass.

---

> **CURRENT-SOURCE WARNING (0.1.49):** This document is a legacy 0.1.48 review and is not authoritative for the current tree. Several findings below were already fixed before 0.1.49 (including launcher resource references, widget background, dosage-form fallback order, and the disinfectant path). See `FIXES-0.1.49.1.md` for the current repair pass and remaining integration blockers. Do not use the old summary as a list of confirmed current defects.

## A. Build-breaking / broken resource references

### A1. Adaptive icon points at a `mipmap` resource that does not exist — CONFIRMED (build)
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml:4` → `<foreground android:drawable="@mipmap/ic_launcher_foreground"/>`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml:4` → same reference
- **Fact:** `res/` contains only `drawable`, `layout`, `mipmap-anydpi-v26`, `values`, `values-ar`, `xml`. `res/drawable/` contains exactly four files: `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `pharmadex_logo_brand.xml`, `pharmadex_logo_splash.xml`. There is **no** `mipmap/ic_launcher_foreground` in any density bucket.
- **Effect:** AAPT2 link fails with "resource mipmap/ic_launcher_foreground not found".
- **Fix:** change both to `@drawable/ic_launcher_foreground`.

### A2. `PdLogo.kt` references a drawable that does not exist — CONFIRMED (build)
- `app/src/main/java/com/younes/pharmadex/ui/components/PdLogo.kt:59` → `painterResource(id = R.drawable.pharmadex_y_logo)`
- **Fact:** no `pharmadex_y_logo` exists in `res/drawable/` (see the four-file listing above) and there is no other `res` icon directory.
- **Effect:** unresolved reference, compile/link failure.
- **Fix:** point at `R.drawable.pharmadex_logo_brand` (the wordmark that does exist) or add the missing asset.

### A3. Widget text is white on a white background — CONFIRMED (static)
- `app/src/main/res/layout/next_dose_widget_layout.xml:6` → `android:background="@drawable/ic_launcher_background"`
- `app/src/main/res/drawable/ic_launcher_background.xml` → `<shape>` with solid `#FFFFFF`
- `next_dose_widget_layout.xml:16` → `widget_title` `android:textColor="#FFFFFF"`
- `next_dose_widget_layout.xml:41` → `widget_drug_name` `android:textColor="#FFFFFF"`
- **Effect:** the widget title and drug name are invisible. Only `widget_time` (`#F2C94C`, line 25) and `widget_details` (`#CBD5E1`, line 46) are legible.
- **Fix:** give the widget its own dark/gradient background drawable instead of reusing the launcher background.

---

## B. Icon-set correctness issues (the substance behind the proposal)

### B1. `Scan` is the only glyph at a different stroke weight — CONFIRMED (static)
- `app/src/main/java/com/younes/pharmadex/ui/components/PdIcons.kt` — `val Scan = yp("…", 1.9f)`
- Every other glyph uses the `1.8f` default. Breaks the single-weight rule stated at `PdIcons.kt:19-26`.
- **Fix:** `1.9f` → `1.8f`.

### B2. Redundant explicit stroke arguments — CONFIRMED (static)
- `PdIcons.kt` — `val Calculator = yp("…", 1.8f)` and `val Fingerprint = yp("…", 1.8f)`.
- No behaviour change; they just duplicate the default and invite drift.
- **Fix:** drop the second argument.

### B3. 14 of 76 icon vals have no call site — CONFIRMED (static)
- **UNUSED (11):** `ArrowOut`, `Bell`, `Menu`, `Scan`, `Globe`, `Info`, `Padlock`, `History`, `Medicines`, `Plus`, `Minus`
- **Aliases (3):** `Drugs = HumanMedicines`, `Dna = Biological`, `Biocides = Pesticides`
- Method: searched `app/src/main` for `PdIcons.<name>` and for imports of each name; zero matches for all 14.
- **Effect:** dead code; the alias names also suggest a category vocabulary that the UI never uses.
- **Fix:** delete, or wire the ones that fill a real gap — `Plus` for an add-plan FAB (the app has no add affordance), `Bell` for the reminders tab, `Padlock` for a secure/private state.

### B4. `DosageFormVisualizer.resolve` — most of its keyword branches are unreachable — CONFIRMED (static)
- `PdIcons.kt`, `resolve()`: after the four category checks, the first statement is
  `DosageForms.kindOf(text)?.let { k -> return FormVisual(k.icon, k.en, k.ar, Color(0xFFE0F2F1), Color(0xFF00796B)) }`
  and only *then* the `when { t.contains("amp") … }` chain.
- `DosageForms.kt` `rules` already match `amp|vial`, `inj|infus`, `cream`, `syr`, `drop`, `inh|spray`, `supp`, `pwd`, `patch`, `cap`, `tab`, `gel`, `lotion`, `sol`, `oint`.
- **Effect:** any text containing those keywords returns from `kindOf` first, so the `when` branches for ampoule, injection, cream/gel, syrup, drops, inhaler, sachet and capsule are **dead code**. Every dosage form therefore renders with the same teal badge (`0xFFE0F2F1` / `0xFF00796B`) and the per-form colours defined in the `when` (`0xFFFFF3E0`/`0xFFE65100` for ampoule, `0xFFEDE7F6`/`0xFF5E35B1` for injection, …) never appear.
- **Fix:** either move the `kindOf` fallback *after* the keyword `when`, or drop the `when` and put the per-form colours in `FormKind`.

### B5. Rectal/vaginal route is shown as a capsule — CONFIRMED (static)
- `PdIcons.kt` `routeIcon`: `t.contains("rectal") || t.contains("vagin") || t.contains("شرج") || t.contains("مهبل") -> PdIcons.Pill`
- A suppository is not a capsule; `PdIcons.FormSuppository` exists and is used by `FormKind.SUPPOSITORY`.
- **Fix:** map to `FormSuppository` (after fixing that glyph — see B6).

### B6. `FormSuppository` is visually identical to `Pill` — CONFIRMED (static)
- `PdIcons.kt` — `FormSuppository` is a horizontal capsule with a line; `Pill` is a 45° capsule with a divider. At the 16dp sizes used in the detail rows they are indistinguishable.
- **Fix:** vertical torpedo shape (spec in `ICON-PROPOSAL.md` row 70).

### B7. `packIcon` maps a blister/strip to a capsule — CONFIRMED (static)
- `PdIcons.kt` `packIcon`: `t.contains("blister") || t.contains("strip") || t.contains("شريط") || t.contains("بليستر") -> PdIcons.Pill`
- A blister strip is a flat perforated card, not a capsule. There is no blister glyph in the set.
- **Fix:** add a `Blister` glyph (rounded rect + a 2×3 grid of small circles) or accept `Package`.

### B8. Thumbs-down is a 180° rotation of thumbs-up — CONFIRMED (static)
- `CommunityScreen.kt:552,585` — the down-vote renders `PdIcons.Thumb` with `rotationZ = 180f`.
- **Effect:** the wrist cuff and the blade flip together, so the "down" state reads as an upside-down hand rather than a thumbs-down.
- **Fix:** add a dedicated `ThumbDown` val with mirrored geometry.

### B9. `Disinfectant` contains a stray, meaningless dot — CONFIRMED (static)
- `PdIcons.kt` — the path ends `M6,6 a0.8,0.8 0 1 0 0.01,0 Z`: a `r0.8` circle at `(6,6)`, floating outside the bottle (bottle spans `x6…18`, `y8…20.5`).
- **Fix:** delete that sub-path.

### B10. `Community`'s second figure is two hairline slivers — CONFIRMED (static)
- `PdIcons.kt` — `M21,20 v-1.5 a3.5,3.5 0 0 0 -2.6,-3.4` and `M16,4.2 a3.5,3.5 0 0 1 0,6.6`.
- Both are short open arcs with no body; at 24dp in the bottom nav they read as stray marks.
- **Fix:** proper half-head arc + one shoulder arc (proposal row 18).

### B11. Several glyphs are measurably off-centre or asymmetric — CONFIRMED (static, arithmetic on the path data)

| Glyph | Defect | Evidence |
|---|---|---|
| `Chart` | plot not centred: bars at `x8/12.5/17`, axis `x4…20` → left margin 4, right margin 7 | `M4,20 H20` vs `M17,16` |
| `FormChewable` | zigzag spans `x6.5…16.1`, centre 11.3 vs circle centre 12 | six 1.6 steps from 6.5 |
| `HumanMedicines` | score line `M12,16 h8` starts 4 units left of the tablet edge (`x11.5`), overshooting into the capsule | `r4.5` tablet at `(16,16)` |
| `Pharmacist` | cross centre `y13` vs body centre `y14` | body `y7…21`, cross `y10…16` |
| `User` | shoulder cubics not mirrored: `3.1,-7` vs `3.9,3.2` | one path, two `c` commands |
| `Doctor` | chest-piece reaches `y21`; tube ends `y21` → touches the grid edge | `M12,15 v3 … h1`, `a2,2` at `y21` |
| `Route` | upper lip halves not mirrored: `-3.5,-4` vs `-2.5,-2` | `c2.5,-3.5 6.5,-4` vs `c3,-2.5 7,-2` |
| `Globe` | both meridians use `+2.5` control offsets, so the left one bulges the wrong way | `c2.5,2.3 2.5,14.5 0,16.8` twice |
| `FormSolution` | walls `L5,19` and `L14,9` are not mirrored about `x12` | same path |
| `FormLotion` | body centre `12.5` but pump arm goes left to `x8.5` | `h7` body from `x9` |
| `Sachet` | only glyph using `y2…22`; every other glyph keeps `3…21` | `A2,2` at `y2` and `y22` |
| `Thermometer` | mercury line at `x12.1` in a stem centred on `x12` | `M12.1,9.5` |

### B12. Icon/function mismatches that a redraw should correct — CONFIRMED (static)
- `Strength` (lightning bolt) is used for "Dosage" at `DetailScreen.kt:327`; a bolt means power, not dose.
- `Molecule` (Erlenmeyer flask) is used for "active ingredient" at `NewDesignComponents.kt:302`; a flask means laboratory.
- `Route` (mouth) is the *default* for every unrecognised route in `routeIcon`, but a mouth only means oral — nasal, topical and ophthalmic each get their own glyph while any other route silently reads "by mouth".
- `Medicines` (capsule + `r3` dot) is unused and its dot carries no meaning; `HumanMedicines` already covers the concept.
- `History` duplicates `DoseClock` (both are a clock); only `DoseClock` is used.

### B13. `Search`/`Info`/`Globe`/`AlertCircle`/`DoseClock`/`Tablet`/`FormFcTablet` close circles with a 0.01-length arc — NEEDS DEVICE
- Pattern: `a R,R 0 1 0 0.01,0 Z` (e.g. `Search` = `M11,4 a7,7 0 1 0 0.01,0 Z`).
- Renders as a circle in Compose today, but the closing segment is a sub-0.01 hairline; whether a visible seam or a doubled cap appears at 16–24dp is a render question.
- **Fix:** two half-arcs (`a R,R 0 1 1 0,2R` + `a R,R 0 1 1 0,-2R`).

### B14. The `h0.01` dot trick is fragile — NEEDS DEVICE
- Used in `WarningTriangle`, `AlertCircle`, `Info`, `PriceTag`, `Company`, `FormOdt`, `FormSuspension`, `FormPowder`, `Disinfectant`.
- A zero-length segment renders as a dot only because of `StrokeCap.Round`; at very small sizes or under a renderer that drops zero-length sub-paths the dot disappears.
- **Fix:** one canonical dot token, applied consistently (proposal rule 5).

### B15. `Interactions` draws the Venn lens twice — NEEDS DEVICE
- `PdIcons.kt` — two complete `r5.7` circles whose overlap region therefore carries both strokes.
- **Effect:** the lens reads darker/thicker than the rest of the glyph at small sizes. Confirm visually before changing.

---

## C. Launcher / brand-asset issues

### C1. Launcher foreground is white on a white background — CONFIRMED (static)
- `res/drawable/ic_launcher_foreground.xml` — all three monogram paths use `#FFFFFF` strokes (stroke width 17).
- `res/drawable/ic_launcher_background.xml` — solid `#FFFFFF`.
- **Effect:** the adaptive icon shows a blank white tile.
- **Fix:** recolour the strokes to the brand mint/dark, or darken the background.

### C2. Launcher glyph sits high in the adaptive safe zone — NEEDS DEVICE
- `ic_launcher_foreground.xml` — group `scale 0.16`, `translate(13.04, 8.24)`. Painted bounds ≈ 55.8×33.4dp on a 108dp canvas, occupying `y8.24…41.6`.
- The adaptive-icon safe zone is a 66dp circle centred at `(54,54)`; the glyph's optical centre is near `y25`, i.e. in the top half.
- **Fix:** translate to `y ≈ 33.2` to centre it. Visual severity needs a render.

### C3. Notification small icon uses the 108dp adaptive foreground — NEEDS DEVICE
- `reminders/notification/NotificationHelper.kt:153` and `:180` → `.setSmallIcon(R.drawable.ic_launcher_foreground)`
- The drawable is a 108dp canvas whose glyph is scaled to 0.16 and offset. Android renders a small icon into a 24dp slot, so the glyph appears small and off-centre; a status-bar silhouette also wants a solid shape, not a 1-unit stroke.
- **Fix:** add a dedicated 24dp single-path white silhouette (`ic_notification.xml`) and use that.

### C4. Three different brand marks in one package — CONFIRMED (static)
- `design-assets/pharmadex-icon-light.svg` / `-dark.svg`: letter "y" (Quicksand 680px) + a realistic bandage with gradients, pattern fills and drop-shadows, 1024 viewBox.
- `res/drawable/ic_launcher_foreground.xml`: outline "yph" monogram, 108 viewBox.
- `res/drawable/pharmadex_logo_brand.xml` + `pharmadex_logo_splash.xml`: a filled "pharmadex" wordmark.
- **Effect:** the design source, the shipped launcher and the in-app logo are three unrelated marks.
- **Fix:** pick one mark; recommended is the outline monogram redrawn flat (no gradients/shadows) so it matches the `PdIcons` line-art.

### C5. `pharmadex_logo_brand.xml` intrinsic size is far larger than any use site — CONFIRMED (static)
- 1101×263dp with a group `translate(-101,-133)` and a nested `0.86` scale; consumed as a painter by `PdLogo.kt:219,235`, so it scales and works — but the file is a large stack of glyph outlines for a wordmark.
- **Fix (optional):** acceptable as-is; note only that it is fragile to edit and cannot be localised.

---

## D. Things I checked and found NOT to be problems

Recorded so they are not re-investigated:
- `next_dose_widget_layout.xml` contains **no** icon views — the icon findings do not apply to it beyond the background/text-colour issue in A3.
- `PlantBackdrop.kt` contains **no** `R.drawable` references, so there are no missing `splash_bg_*` assets there (an earlier working note suggesting otherwise was wrong and is retracted).
- The `yp()` builder itself is correct: `fill = null`, `StrokeCap.Round`, `StrokeJoin.Round`, 24×24 viewport, single path — the design language is consistently implemented; the defects above are in individual path data and in the assets around it.

---

## Summary

| Area | Count | Status |
|---|---|---|
| Broken resource references (A1, A2) | 3 sites | CONFIRMED (build) |
| Invisible widget text (A3) | 1 | CONFIRMED (static) |
| Icon-set defects (B1–B12) | 12 groups | CONFIRMED (static) |
| Render-dependent icon risks (B13–B15) | 3 | NEEDS DEVICE |
| Launcher/brand defects (C1–C5) | 5 | 3 static, 2 need device |

Highest priority, in order: **A1** and **A2** (build-breaking), then **A3** and **C1** (invisible UI), then **B4** (dead colour logic), then the per-glyph redraws in `ICON-PROPOSAL.md`.
