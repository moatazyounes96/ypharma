-- dose-0186: the six split empagliflozin with metformin rows join the family rule that already exists.
-- Rule 364 is approved, sourced from two Egyptian leaflets (Synjardy and Mellitofix Met), carries no
-- strength ratio and already serves 36 products, so writing per-pack rules here would duplicate an
-- approved rule. The pack ratio pattern from dose-0183 applies to families that have no rule yet; this
-- one has one, and the six rows below bind it.
update public.dose_product_map set rule_key='empagliflozin_metformin', rule_applies=true,
  form_note='Combination rule 364 already covers empagliflozin with metformin for every pack strength, so this row binds it rather than getting a per-pack rule of its own (dose-0186).'
 where product_id in (81146,81147,83129,83130,83131,83132);
select product_id, rule_key, rule_applies, strength_mg_per_unit, ingredient_count from public.dose_product_map where product_id in (81146,81147,83129,83130,83131,83132) order by 1;
