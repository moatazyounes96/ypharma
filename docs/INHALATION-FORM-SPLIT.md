# Inhalation form split: order of work (staged 2026-12-08)

The map has one inhalation value and the gate has one `inhalation` filter, so a metered-dose
puff rule and a nebuliser solution rule are indistinguishable. Measured on the live data: the only
approved inhalation rule in the database is rule 316, salbutamol, unit strength 0.1 mg, "2 puffs
every 4 to 6 hours". Setting a 5 mg/2.5 mL nebuliser solution to `form_class = inhalation` makes it
match that rule, because the unit-strength gate applies only when `formClass == "solid"`. It would
print "2 puffs every 4 to 6 hours" for a nebule.

## The three steps, in this order

1. **Code branch** (staged, not compiled): `formAllowed` in
   `app/src/main/java/com/younes/pharmadex/data/ClinicalReference.kt` gains
   `inhalation_metered` and `inhalation_nebuliser`, and the generic `inhalation` filter now covers
   plain `inhalation` rows and `metered_dose_inhaler` rows, so nothing that works today stops
   working. Nothing here has been compiled: there is no Kotlin toolchain in the agent sandbox and
   no CI until the GitHub connection exists.
2. **Rule vocabulary** (staged, not applied): `dose-0197` widens the `dose_rule_form_filter_known`
   check constraint to allow the two new filters.
3. **Map values**: only after step 1 compiles, write `nebuliser_solution` and
   `metered_dose_inhaler` into `dose_product_map.form_class`. A map value with no code branch
   matches nothing and darkens the row, which fails closed but costs the product.

## What must not happen

Writing a new map value before the code branch ships, or writing a rule with a new filter before
the constraint change lands. Either one darkens rows that currently have a path to a dose.

## The chain is four steps, not two (main, 2026-12-08 14:59 EET)

Even after the code branch compiles and the constraint widens, the 29 nebuliser rows stay dark,
because the only nebuliser rules that ever existed were deleted at dose-0184 and no rule with the
nebuliser filter exists now. The chain is:

1. the `formAllowed` branch compiles;
2. `dose-0197` widens `dose_rule_form_filter_known`;
3. `nebuliser_solution` and `metered_dose_inhaler` are written into `dose_product_map.form_class`;
4. nebuliser rules are written from the leaflets.

Nothing in the chain is optional, and step 4 is the one that actually produces a dose. Someone
will read step 3 and think the split is finished; it is not.

## 1889 stays dark whatever happens

1889 is salbutamol with beclomethasone. Rule 316 is salbutamol only. Setting 1889 to
`metered_dose_inhaler` before a combination rule exists for it would print a salbutamol puff count
and silently drop the steroid, which is the same failure as the nebuliser one, one ingredient down.
