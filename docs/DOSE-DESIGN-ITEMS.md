# Dose screen design items

Recorded, not implemented. Each one needs Moa to see a frame before any code lands.

## 1. Disjoint age bands: ask for the age instead of choosing a winner

Worked example, rules 194 and 195 on `amoxicillin_clavulanate`:

- 194: ratio 4:1, `oral_any`, age 3 months and up, 20-40 mg/kg/day of the amoxicillin component
  divided every 8 hours.
- 195: no ratio, `oral_any`, age 0 to 3 months, 30 mg/kg/day of the amoxicillin component divided
  every 12 hours.

Same `indication_key` (`bacterial_infection`), both `rule_scope = combination`, disjoint age bands.
For any patient with an age entered only one of them can match.

The double card comes from `DoseRule.matches` (`ClinicalReference.kt`): when `ageMonths` is null the
age test is skipped and the rule matches. With no age entered both rules survive the screen's filter
and both render.

So a winner-per-indication reduction is the wrong fix here: with an age it changes nothing, and
without one it would hide the newborn band from the person most likely to need it. What the screen
needs is a state that asks for the age when the surviving rules carry disjoint bands.

Requirement before code: a frame for the no-age case, reviewed by Moa.
