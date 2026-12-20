-- dose-0376: rebuild the dose profile for two amoxicillin-clavulanate suspensions whose ingredient rows were repaired
-- tonight by the repair agent, so they are now genuine two-substance products that the profile still classes as amoxicillin.
--
-- 2671 Megamox 400/57 per 5 ml: its leaflet states the 7:1 formulation by name and doses 25/3.6 to 45/6.4 mg/kg/day in two
-- divided doses, which is rule 425; rule 193 covers the same ratio at a different age floor.
-- 3207 Augmentin ES-600: its leaflet doses 90 mg/6.4 mg/kg/day in two doses, which is the 14:1 rule 383.
--
-- The repair agent proved in a rolled-back transaction that changing rule_key alone does nothing, because the combination
-- rules carry the clavulanate ingredient id and the profile carried amoxicillin's. So the rebuild is five columns together:
-- rule_key, ingredient_id, is_combo, ingredient_count and strength_ratio. The ratio here is taken from the leaflet's own
-- dosing line, not from a display total.
begin;

update clinical.product_dose_profile p
   set rule_key='amoxicillin_clavulanate',
       ingredient_id='7dcd85d4-08fd-4e4c-853d-6ab512ae4f20',
       is_combo=true,
       ingredient_count=2,
       strength_ratio='7:1'
  from catalog.product_identifier i
 where i.product_id=p.product_id and i.scheme='legacy_row_id' and i.value='2671'
   and (p.rule_key, coalesce(p.strength_ratio,''), coalesce(p.ingredient_id::text,'')) is distinct from
       ('amoxicillin_clavulanate','7:1','7dcd85d4-08fd-4e4c-853d-6ab512ae4f20');

update clinical.product_dose_profile p
   set rule_key='amoxicillin_clavulanate',
       ingredient_id='7dcd85d4-08fd-4e4c-853d-6ab512ae4f20',
       is_combo=true,
       ingredient_count=2,
       strength_ratio='14:1'
  from catalog.product_identifier i
 where i.product_id=p.product_id and i.scheme='legacy_row_id' and i.value='3207'
   and (p.rule_key, coalesce(p.strength_ratio,''), coalesce(p.ingredient_id::text,'')) is distinct from
       ('amoxicillin_clavulanate','14:1','7dcd85d4-08fd-4e4c-853d-6ab512ae4f20');

commit;

select i.value, pr.trade_name_en, p.rule_key, coalesce(p.strength_ratio,'-') ratio, p.is_combo, p.ingredient_count,
       (api.product_dose(p.product_id)->>'applies') applies,
       left(coalesce(api.product_dose(p.product_id)->'regimens'->0->>'freq_en', api.product_dose(p.product_id)->>'reason',''),60) shown
  from clinical.product_dose_profile p join catalog.product pr on pr.product_id=p.product_id
  join catalog.product_identifier i on i.product_id=p.product_id and i.scheme='legacy_row_id'
 where i.value in ('2671','3207') order by 1;
