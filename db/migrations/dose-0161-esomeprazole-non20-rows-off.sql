-- dose-0161: every solid esomeprazole row whose stated strength is not 20 mg comes off.
-- Rules 241 (20 mg) and 242 (40 mg) both carry a null unit strength, so rule 241 wins every solid
-- esomeprazole row by id and prints 20 mg once daily - including 40 mg packs and 2.5 and 5 mg
-- sachets. Those rows are wrong numbers, not dark rows, so they come off until the gate and the
-- two rules' unit strengths land. The 20 mg rows stay: under 241 they print the right dose.
update public.dose_product_map set rule_applies = false,
  form_note = coalesce(nullif(form_note,'') || ' | ', '') ||
   'Switched off 2026-12-08: no rule matches its stated strength yet. Rules 241 and 242 both carry a null unit strength, so rule 241 (20 mg once daily) won this row by id and printed 20 mg for a pack that is not 20 mg. Comes back when the two rules carry their unit strengths and the resolver prefers a matching strength.'
 where rule_key='esomeprazole' and form_class='solid' and rule_applies
   and strength_mg_per_unit is not null and abs(strength_mg_per_unit-20) > 0.0001;

select count(*) as still_on_solid_esomeprazole from public.dose_product_map where rule_key='esomeprazole' and form_class='solid' and rule_applies;
select product_id, strength_mg_per_unit from public.dose_product_map where rule_key='esomeprazole' and form_class='solid' and rule_applies order by strength_mg_per_unit, product_id;
