-- dose-0196: main, 2026-12-08 14:47 EET: "take the three duplicate-salt rows and merge them now, since that
-- needs no ratio and it unblocks whatever comes next in that family ... Five liquid suspensions flagged
-- solid is a form defect of the class we have fixed twice today, and the merge to 80 mg amoxicillin
-- trihydrate per mL with 11.4 mg clavulanic acid per mL at 7:1 is a repair from the row's own figures."
-- Nothing is switched on here: every row below keeps rule_applies false until main has seen the simulation.
begin;
-- the three per-millilitre rows carry the same product's figures twice: 80 mg amoxicillin trihydrate and
-- 11.4 mg clavulanic acid per mL are the per-mL figures of a 400/57 suspension, 57 mg is its per-5-mL figure,
-- and a separate clavulanate potassium line holds the salt figure of the same 11.4 mg. Merge to two rows.
delete from public.product_ingredients
 where product_id in (58501,78733,79600) and ingredient_en ilike 'clavulanate potassium%';
update public.product_ingredients set strength_value = 11.4
 where product_id in (58501,78733,79600) and ingredient_en ilike 'clavulanic acid%' and strength_value::numeric = 57;
update public.dose_product_map set ingredient_count = 2, strength_ratio = '7:1',
  form_note = 'Merged 2026-12-08 (dose-0196): the duplicate clavulanate potassium line was dropped and the clavulanic acid figure corrected from 57 to 11.4 mg per mL, which is the per-mL figure of a 400/57 suspension (80 mg amoxicillin trihydrate per mL with 11.4 mg clavulanic acid per mL, 7:1). Stays dark pending the paediatric simulation.'
 where product_id in (58501,78733,79600);
-- five oral suspensions flagged solid, with the amoxicillin concentration set so a volume can render
update public.dose_product_map set form_class = 'liquid', concentration_mg_per_ml = 80,
  form_note = coalesce(nullif(form_note,'')||' ','')||'Form corrected 2026-12-08 (dose-0196) from solid to liquid: the row''s own strengths are per millilitre of an oral suspension (80 mg amoxicillin trihydrate per mL, 11.4 mg clavulanic acid per mL, 7:1). Amoxicillin concentration 80 mg per mL so a volume renders. Stays dark pending the paediatric simulation.'
 where product_id in (58501,78733,79600);
update public.dose_product_map set form_class = 'liquid', concentration_mg_per_ml = 40,
  form_note = 'Form corrected 2026-12-08 (dose-0196) from solid to liquid: the row''s own strengths are per 5 mL of a powder for oral suspension (amoxicillin 200 mg with clavulanic acid 28.5 mg per 5 mL, 7:1), which is 40 mg amoxicillin per mL. Stays dark pending the paediatric simulation.'
 where product_id = 61915;
update public.dose_product_map set form_class = 'liquid', concentration_mg_per_ml = 80,
  form_note = 'Form corrected 2026-12-08 (dose-0196) from solid to liquid: the row''s own strengths are per 5 mL of a powder for oral suspension (amoxicillin 400 mg with clavulanic acid 57 mg per 5 mL, 7:1), which is 80 mg amoxicillin per mL. Stays dark pending the paediatric simulation.'
 where product_id = 61916;
commit;
select form_class, count(*) from public.dose_product_map group by 1 order by 2 desc;
select product_id, rule_applies, form_class, strength_ratio, concentration_mg_per_ml, ingredient_count from public.dose_product_map where product_id in (58501,78733,79600,61915,61916) order by 1;
select product_id, position, ingredient_en, strength_value, strength_unit, per_amount from public.product_ingredients where product_id in (58501,78733,79600) order by 1,2;
