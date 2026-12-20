# Dose rules: approval record

## Release switch

`clinical.dose_calc_release_switch` holds one row with status `approved` (14 Dec 2026). The app reads
it through **`api.dose_calc_status`** on the unified project, whose whole definition is
`SELECT status FROM clinical.dose_calc_release_switch s`; it returns one row and both anon and
authenticated have select on it. The app asks for it with `Accept-Profile: api`, so the `api` schema is
the one that matters - `public.dose_calc_status` and the older `public.meta.dose_calc_review` path are
not what this build reads.

The screen prints a dose only when the switch is on AND the ingredient's approval covers every one of
its rules. Otherwise it says "There is no reviewed dosing rule for this medicine" and prints no number.
When the switch cannot be read at all the screen says it could not check the release state, which is a
different sentence on purpose: a reader with no connection must not be told the rules are under review.

## Approvals

19 ingredients, 53 rules. All of them come from one instruction by the product owner, not from an
agent's clinical decision:

- Channel: WhatsApp, from his verified number +201010012564.
- Time: 2026-12-07 15:26 EET.
- Message: `wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA`.
- His words: "تمام اعتمد الجرعات" (approve the doses).
- Executed by: the agent, on that instruction.
- Cotrimoxazole was approved later the same afternoon, once its concentration basis was recorded
  (see below), on the go-ahead relayed by main at 15:30 EET.

Each row is stored in `public.dose_ingredient_approval` with the same provenance note; its rules
carry `review_status = 'approved'` and `reviewed_by = 'Moataz Younes'`. `dose_approval_public`
reports the newest `rules_version` among the ingredient's rules.

| ingredient | rules | version |
| --- | --- | --- |
| acyclovir | 2 | 2 |
| albendazole | 2 | 2 |
| amoxicillin | 3 | 2 |
| amoxicillin + clavulanic acid | 3 | 2 |
| azithromycin | 4 | 2 |
| cefdinir | 1 | 2 |
| cefixime | 2 | 2 |
| ceftriaxone | 2 | 2 |
| cephalexin | 3 | 2 |
| clarithromycin | 1 | 2 |
| famotidine | 5 | 2 |
| fluconazole | 1 | 2 |
| ibuprofen | 4 | 3 |
| metronidazole | 1 | 2 |
| ondansetron | 1 | 2 |
| oseltamivir | 9 | 2 |
| paracetamol (acetaminophen) | 7 | 4 |
| prednisolone | 1 | 2 |
| sulfamethoxazole + trimethoprim | 1 | 4 |
| **19 ingredients** | **53 rules** | |

## Editing a rule revokes its approval

`public.dose_rule` carries a BEFORE UPDATE trigger, `dose_rule_edit_reset`. Any edit that does not
itself change `review_status` sets the rule back to `pending`, bumps `rules_version`, clears the
ingredient approval fields and deletes the ingredient's row from `dose_ingredient_approval`. That is
deliberate: a rule that changes after approval is no longer the rule that was approved. To approve
after an edit, change `review_status` in the same statement (the trigger then leaves the version and
the approval rows alone) and insert the approval row again.

## Sulfamethoxazole + trimethoprim: which component the numbers belong to

Label, Dosage and Administration (setid 07da67b1-b50c-4471-8cde-8a119eb8c935):

> The recommended dose for children with urinary tract infections or acute otitis media is
> 40 mg/kg sulfamethoxazole and 8 mg/kg trimethoprim per 24 hours, given in two divided doses
> every 12 hours for 10 days.

The rule stores 8 mg/kg, the trimethoprim figure. That label is the tablet label and states no oral
suspension strength. The catalog states it per component, product 2499:

> Oral suspension: each 5 ml contains sulfamethoxazole micronized (D90 < 30 um) 200 mg +
> trimethoprim micronized (D90 < 30 um) 40 mg (40 mg/ml + 8 mg/ml).

So `dose_product_map.concentration_mg_per_ml` for the three suspension products (2499, 5807, 80928)
is 8 mg/mL, the trimethoprim concentration, matching the component the rule doses by. It was 40,
the sulfamethoxazole figure, which would have printed a volume five times too small.

Worked example, 16 kg child, two divided doses:

- label daily dose: 8 mg/kg x 16 kg = 128 mg trimethoprim (and 640 mg sulfamethoxazole)
- per dose, two doses: 64 mg trimethoprim
- volume at 8 mg/mL: 8 mL
- cross-check in sulfamethoxazole: 8 mL of a 40/200 mg per 5 mL suspension is 320 mg
  sulfamethoxazole per dose, 640 mg per day, exactly the label's 40 mg/kg/day at 16 kg.

The rule's note states on the card that the mg figures are trimethoprim and that the volume comes
from the trimethoprim concentration, so the two components are not confused.
