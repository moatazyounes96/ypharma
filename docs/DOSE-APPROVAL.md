# Dose rules: approval record

## Release switch

`public.meta.dose_calc_review` = `approved` (set 2026-12-07 15:29 EET, Africa/Cairo).
The app reads it through `public.dose_calc_status`. With the switch on and an ingredient's
approval row complete, the calculator prints a number. With either missing, the screen says
"There is no reviewed dosing rule for this medicine" and prints no number.

## Approvals

All 18 approvals below come from one instruction by the product owner, not from an agent's
clinical decision:

- Channel: WhatsApp, from his verified number +201010012564.
- Time: 2026-12-07 15:26 EET.
- Message: `wamid.HBgMMjAxMDEwMDEyNTY0FQIAEhgUM0FEQ0NBNjYzREZDOUZDQkM2ODAA`.
- His words: "تمام اعتمد الجرعات" (approve the doses).
- Executed by: the agent, on that instruction.
- Rules version approved: the per-ingredient version recorded in `dose_ingredient_approval`
  (v2 for all but paracetamol, which is v3), i.e. the version in the dose review file.

Each row below is stored in `public.dose_ingredient_approval` with the same provenance note,
and its rules carry `review_status = 'approved'`, `reviewed_by = 'Moataz Younes'`.

| ingredient | rules |
| --- | --- |
| acyclovir | 2 |
| albendazole | 2 |
| amoxicillin | 3 |
| amoxicillin + clavulanic acid | 3 |
| azithromycin | 4 |
| cefdinir | 1 |
| cefixime | 2 |
| ceftriaxone | 2 |
| cephalexin | 3 |
| clarithromycin | 1 |
| famotidine | 5 |
| fluconazole | 1 |
| ibuprofen | 4 |
| metronidazole | 1 |
| ondansetron | 1 |
| oseltamivir | 9 |
| paracetamol (acetaminophen) | 7 |
| prednisolone | 1 |
| **18 ingredients** | **52 rules** |

## Pending: sulfamethoxazole + trimethoprim (cotrimoxazole)

Not approved. The rule itself is written, but the label's mg/kg figure and the catalog's
concentration are on different components, so a volume cannot be printed from them.

Label, Dosage and Administration (setid 07da67b1-b50c-4471-8cde-8a119eb8c935):

> The recommended dose for children with urinary tract infections or acute otitis media is
> 40 mg/kg sulfamethoxazole and 8 mg/kg trimethoprim per 24 hours, given in two divided doses
> every 12 hours for 10 days.

The rule stores 8 mg/kg, i.e. the trimethoprim component. The same label states no oral
suspension strength at all: it is the tablet label (400/80 and 800/160 tablets).

The catalog states the suspension strength per component, product 2499:

> Oral suspension: each 5 ml contains sulfamethoxazole micronized (D90 < 30 um) 200 mg +
> trimethoprim micronized (D90 < 30 um) 40 mg (40 mg/ml + 8 mg/ml).

`dose_product_map.concentration_mg_per_ml` holds 40 for the three suspension products, which is
the sulfamethoxazole figure. Dividing a trimethoprim mg dose by a sulfamethoxazole mg/mL would
print a volume five times too small, so the ingredient stays pending until the concentration
basis is recorded per component.
