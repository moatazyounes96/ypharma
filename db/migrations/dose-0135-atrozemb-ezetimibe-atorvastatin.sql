-- dose-0135: four Atrozemb rows, keyed to the combination and corrected from salt to base.
--
-- EDA-31008 / EDA-31009 / EDA-35887 / EDA-35888 carry the same composition block:
--   Atrozemb 10/10 mg: atorvastatin calcium trihydrate 10.82 mg equiv. atorvastatin 10 mg + ezetimibe 10 mg
--   Atrozemb 10/20 mg: 21.64 mg equiv. 20 mg + ezetimibe 10 mg
--   Atrozemb 10/40 mg: 43.28 mg equiv. 40 mg + ezetimibe 10 mg
--   Atrozemb 10/80 mg: 86.56 mg equiv. 80 mg + ezetimibe 10 mg
-- All film-coated tablets. The four rows below carried the TRIIHYDRATE amount in the strength field
-- where the base belongs, and were keyed to plain atorvastatin.
--
-- Rule 381 (ezetimibe_atorvastatin, oral solid, approved) is written for the whole family:
-- "One tablet once daily: ezetimibe 10 mg with atorvastatin 10, 20, 40 or 80 mg, whichever strength
-- is dispensed" (source Atoreza), so no per-strength rule is needed.
--
-- Rows 6044 (10.82 -> 10), 6043 (21.64 -> 20), 6746 (43.28 -> 40), 6747 (86.56 -> 80).
-- 4544 carries the same salt shape but its catalogue leaflet does not name Atrozemb, so it is not
-- touched here and goes on the salt-shape measurement instead.

insert into public.product_ingredients (product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
select v.* from (values
 (6044, 1, 'Atorvastatin', null, '10', 'mg', 'tablet', 'leaflet composition line'),
 (6044, 2, 'Ezetimibe', null, '10', 'mg', 'tablet', 'leaflet composition line'),
 (6043, 1, 'Atorvastatin', null, '20', 'mg', 'tablet', 'leaflet composition line'),
 (6043, 2, 'Ezetimibe', null, '10', 'mg', 'tablet', 'leaflet composition line'),
 (6746, 1, 'Atorvastatin', null, '40', 'mg', 'tablet', 'leaflet composition line'),
 (6746, 2, 'Ezetimibe', null, '10', 'mg', 'tablet', 'leaflet composition line'),
 (6747, 1, 'Atorvastatin', null, '80', 'mg', 'tablet', 'leaflet composition line'),
 (6747, 2, 'Ezetimibe', null, '10', 'mg', 'tablet', 'leaflet composition line')
) as v(product_id, position, ingredient_en, ingredient_ar, strength_value, strength_unit, per_amount, origin)
where not exists (select 1 from public.product_ingredients pi where pi.product_id = v.product_id);

update public.dose_product_map set rule_key='ezetimibe_atorvastatin', strength_mg_per_unit=10, ingredient_count=2, is_combo=true, per_amount_text='tablet', rule_applies=true,
  form_note='Atorvastatin 10 mg with ezetimibe 10 mg per film-coated tablet (Atrozemb 10/10, EDA-31008). The row previously carried the trihydrate amount 10.82 mg in the strength field; corrected to the base 10 mg the leaflet states. Rule 381 covers the 10/20/40/80 family.' where product_id=6044;
update public.dose_product_map set rule_key='ezetimibe_atorvastatin', strength_mg_per_unit=20, ingredient_count=2, is_combo=true, per_amount_text='tablet', rule_applies=true,
  form_note='Atorvastatin 20 mg with ezetimibe 10 mg per film-coated tablet (Atrozemb 10/20, EDA-31009). The row previously carried the trihydrate amount 21.64 mg in the strength field; corrected to the base 20 mg the leaflet states.' where product_id=6043;
update public.dose_product_map set rule_key='ezetimibe_atorvastatin', strength_mg_per_unit=40, ingredient_count=2, is_combo=true, per_amount_text='tablet', rule_applies=true,
  form_note='Atorvastatin 40 mg with ezetimibe 10 mg per film-coated tablet (Atrozemb 10/40, EDA-35887). The row previously carried the trihydrate amount 43.28 mg in the strength field; corrected to the base 40 mg the leaflet states.' where product_id=6746;
update public.dose_product_map set rule_key='ezetimibe_atorvastatin', strength_mg_per_unit=80, ingredient_count=2, is_combo=true, per_amount_text='tablet', rule_applies=true,
  form_note='Atorvastatin 80 mg with ezetimibe 10 mg per film-coated tablet (Atrozemb 10/80, EDA-35888). The row previously carried the trihydrate amount 86.56 mg in the strength field; corrected to the base 80 mg the leaflet states.' where product_id=6747;

select product_id, rule_key, rule_applies, strength_mg_per_unit, ingredient_count from public.dose_product_map where product_id in (6043,6044,6746,6747) order by product_id;
