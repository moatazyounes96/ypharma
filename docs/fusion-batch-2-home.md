# Fusion batch 2: home and search filters

Where batch 1 left off: `ui/theme/FusionTokens.kt` (the sheet's colours) and
`ui/components/FusionComponents.kt` (card, section title, stat, price, availability bar, grade chip,
pill, LIVE badge, hairline, well, summary row) are in and compile. The dock already reads the tokens.

## Order of work, and why

1. **Market pulse LIVE card** - he asked for it by name and it is the only card with a data source we
   own. Data: `product_pack_price.price_date` and `product_price.price_date` in the medicines pack.
   Needs one function on `OfflineBundle` (next to `productsByCompany`, line ~851) returning the most
   recently dated rows, newest first, with name, price and date. The card flips through them.
   No "most searched": we do not collect it, and he agreed it stays out.
2. **Inline search results on home** - reuse `CatalogResultCard`'s row: name, strength, pack line,
   price via `FusionPrice`, availability via `FusionAvailabilityBar` (percent from
   `product_price_summary.availability_pct`, null draws nothing).
3. **Quick dose card** ("الأكثر استخداماً") - opens the dose calculator with the row it names.
4. **Tools strip with counts** - the counts that exist: dose rules 40,831, interaction pairs 510,090
   from the interactions part's own version file, category counts from `AtcGroups`. The mock's
   "15 أداة" does not exist; the count follows what the app has (nine).
5. **Companies row** - already exists as `HomeCompaniesSection`; restyle to the sheet.
6. **Recently viewed and recent searches** - no store exists today. Needs a small local record
   (searches typed, products opened). Empty state draws nothing, never a zero.
7. **Search filters block** - `CatalogFilters.kt`: add the match-type block (trade name, ingredient,
   company, dosage form) and the form chips, with reset and apply.

## Rules that bind this batch

- His drawing as written; no invented numbers. Where the mock has a figure we lack, show the real one
  or nothing.
- The offline badge on home currently says "Catalog ready" even when no pack is loaded (seen in the
  1.0.223 device frame). It should follow the pack's state; he was asked and has not answered.
- The catalogue count on home reads the loaded catalogue and is not drawn before it loads.
