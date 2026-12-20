-- dose-0197: STAGED, NOT APPLIED. Widens the rule-side form vocabulary so a rule can be written for a
-- nebuliser solution or a metered-dose inhaler as distinct from plain inhalation. Main's order of work
-- (2026-12-08 14:58 EET): code branch first, then map values, then any rule carrying the new filter.
-- The Kotlin branch this pairs with is staged in the same commit and has NOT been compiled: there is no
-- Kotlin toolchain in this sandbox and no CI until the GitHub connection exists. Do not apply this
-- constraint change and do not write a nebuliser_solution or metered_dose_inhaler value into
-- dose_product_map until that branch has compiled, because a map value with no code branch makes the row
-- match nothing and darkens it.
alter table public.dose_rule drop constraint if exists dose_rule_form_filter_known;
alter table public.dose_rule add constraint dose_rule_form_filter_known check (
  form_filter is not null and form_filter = any (array[
    'oral_any','oral_solid','oral_liquid','injection','inhalation','inhalation_metered','inhalation_nebuliser',
    'topical','ophthalmic','otic','rectal','vaginal'
  ])
);
