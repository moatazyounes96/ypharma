# Interaction sourcing rule

Status: draft, written 2026-12-08 at the main agent's request. The owner has not yet approved it as
policy; until he does, it describes how the interaction data is already being handled and what any
future pair must satisfy.

This rule governs `public.interaction_pair` and everything the app says about interactions. It is the
counterpart of the dose sourcing rule, but it is not the same rule, because interaction data comes
from a different kind of source: reference datasets and label sentences, not Egyptian product
leaflets.

## The rule

1. **A pair must come from a named, versioned, licensed dataset.** Every row carries `source_name`,
   `source_version`, `source_date`, `source_url`, `source_licence` and `source_attribution`. A row
   that cannot name all of them does not ship.

2. **A pair must declare which kind of source it is, and the app must say so.**
   - `evidence_level = 'label-derived'`, `source_kind = 'label_via_dataset'`: the pair is extracted
     from an official label by a published dataset, and `citation` holds the label sentence.
   - `evidence_level = 'external-dataset'`, `source_kind = 'external_dataset'`: the pair is a curated
     dataset record, not label text.
   The two are never blended into one undifferentiated list, and a dataset note is never presented as
   a label sentence.

3. **Nothing is invented and nothing is inferred.** No pair is written from memory, from a mechanism,
   from a drug class, or by analogy to a similar molecule. No leaflet pair is manufactured to satisfy
   a two-document test, and no dataset row is duplicated to look like a second source.

4. **Absence is a gap, never safety.** No screen, string, icon, colour or ordering may let an empty
   result read as "these medicines are safe together". Every empty state says that the dataset
   records no interaction and that a missing record is a gap in the data. A product whose ingredients
   are unknown to the dataset is shown as non-coverage, not as a result.

5. **A pair with no action line says so.** A blank `management` field is never filled with advice and
   is never left silently blank: the screen states that no action is recorded for that interaction.

6. **The licence constrains what can ship, and it is part of the rule.**
   - DDInter 2.0 rows are CC BY-NC-SA 4.0: non-commercial use only, attribution required, share-alike
     on any adaptation. Zenodo label-derived rows are CC BY 4.0.
   - The 43,703 DDInter-derived rows ship under that licence on the strength of his own answer, given
     when he was asked directly whether DDInter could be used if the app stayed free and
     non-commercial: "الاستخدام كله مجانى" ("all use is free"), WhatsApp
     `wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0E5REY0NkVEOERGMkIzOEJDRjcA`, 2026-12-08 06:22:39 EET.
     Attribution is carried on every row.
   - The share-alike obligation is real and outstanding. The derived table has to be published under
     the same licence, with attribution, at a stable public location, and that location is not
     recorded yet. It goes on the line reserved for it in `docs/INTERACTION-SOURCES.md` when it is
     published; until that line names a URL the obligation is not discharged.
   - Standing condition: any commercial use, direct or indirect - a price, a subscription, an ad, a
     paid feature or bundle, a distribution deal - purges every DDInter-derived row before that
     release, by the procedure in `docs/INTERACTION-SOURCES.md`, and replaces it with a commercially
     licensed source. Hiding rows is not removing them.

7. **Rejections are recorded, not deleted silently.** Self-moiety pairs (a drug against another salt
   or ester of itself) carry `status = 'rejected_self_moiety'` and are excluded from every read. They
   are never presented as interactions.

8. **When a document and the database disagree, the database is the state of the data and the
   document is corrected the same day** by the agent that owns it. `docs/INTERACTION-SOURCES.md` is
   owned by the build agent.

## What this rule forbids, in practice

- Shipping a pair whose source is "various", "clinical practice", "known", or unnamed.
- Rendering a dataset record under a label heading, or a label sentence as a dataset note.
- Any empty or partial result that a reader could take as reassurance.
- Adding DDInter-derived rows to a build that charges, advertises, or sells anything.
- Filling a blank action line with invented advice.

## Known gaps against this rule, as read on 2026-12-08

These are recorded so that the rule is not mistaken for a description of the current state.

- All 2,504 live label-derived rows have `source_attribution` and `source_licence` empty, while all
  43,703 external rows carry both. Rule 1 is not met on the label side.
- 45,609 of 46,207 live pairs carry no action line (all 43,703 external pairs and 1,906 label pairs).
  Rule 5 is met by the screen, but the data behind it is thin.
- ~~The current read path, `public.product_interactions_for`, returns a pair only when both of its
  ingredients belong to the same product.~~ **Superseded 2026-12-11 07:40; the claim was wrong.** See
  "Correction, 2026-12-11" below. The read path compares two different products and always has since
  the selection path was written.

## Correction, 2026-12-11

The read-path bullet above was written from the single-product function's shape and was never
checked against the selection path. It is wrong, and the database settles it.

`api.interactions_for_products(bigint[])` takes the whole list of catalogue row numbers and answers
with the pairs whose two sides come from two different selected products. Called directly on
2026-12-11, with the live rows the app sends:

- Warfarin (row 74559, Coumadin) + Amiodarone (row 303, Ronecard) -> 1 pair, cross_product, major,
  DDInter 2.0, source_version "DDInter 2.0 CSV download 2026-12-07".
- Ketorolac (row 157, Ketolac) + Warfarin (row 74559) -> 1 pair, cross_product, major.
- Metronidazol (row 762) + Mebendazol (row 75) -> 1 pair, cross_product, moderate.
- Eight pairs drawn at random from `clinical.interaction_pair` and resolved to one product each:
  8 of 8 returned the pair.

So the two-medicine comparison works in the published build. A single selected medicine returns
zero pairs because a comparison needs two, which is correct behaviour and not a defect. The empty
sentence that a single medicine used to produce was a presentation gap, not a read-path one; the
screen now asks for the second medicine instead.

Rule 4 still binds, and it is what the presentation change serves: a bare severity is not a result,
and an empty state must never read as reassurance.
