# Queue for the schema agent

Changes that need the catalogue project (`xxqtzwfiegbyzxysgnna`), not the app. Each item says what the
column holds today, because the person doing the work cannot see that from the DDL alone.

---

## 1. Split `public.products.description_en` / `description_ar` into a physical description and an indication

The detail page renders this column under one card. Main retitled that card to **About / نبذة** on
2026-12-09 19:49, because the column is free text and the card should say what it holds rather than what
we wish it held. The card title is the workaround; the column is the fix, and it is queued here for the
next day rather than the night of 2026-12-09 (the table is at about 85% of its cap and three other
changes were in flight).

**What the column actually contains, measured on 2026-12-09 19:48 (read-only, `public.products`):**

| bucket | rows | note |
|---|---|---|
| products in the table | 83,404 | |
| `description_en` present | 20,969 | 25.1% |
| `description_ar` present | 11,559 | |
| of the English ones, name a physical form | 18,979 | tablet, capsule, cream, film coated, drops, ... genuine shape values |
| English ones with no form word and 8+ words | 1,990 | 9.5% |
| ... of which postal addresses | 560 | the app already drops these |
| ... of which explicit indication phrasing | 36 | "for the treatment of", "used to treat", "is indicated for" |
| ... of which everything else | 1,394 | debossing text, marketing lines, routes, warnings |

**The number that matters is a lower bound, not a total.** Betaxolol's value is "Cardioselective beta1
blocker eye drops for glaucoma." — an indication, and it contains "eye drops", a form word. So it sits
outside the 1,990 and no vocabulary test can separate it from a real physical description. The column
mixes at least four kinds of text and cannot be sorted by keyword.

Proposal: two columns, `shape_description_en/ar` (physical: form, colour, markings, dimensions) and
`indication_en/ar` (what it is for), with the existing free text kept as-is until the split is reviewed.
The app then renders `shape_description` under the About card only when it is present, and an indication
card of its own when that is present.

## 2. `api.search` with an empty query

`api.search` with `dept` set and an empty query scans the whole department: cosmetics (53,857 rows) hit
SQLSTATE 57014 (statement timeout) and returned HTTP 500 after about forty seconds on 2026-12-09 18:57.
Either reject a blank query with a clear 400, or grow a paging path. The app refuses to send a blank
query now, so this is only reachable by a client that is not the app.
